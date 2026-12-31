package main

import (
	"archive/zip"
	"crypto/sha1"
	"encoding/hex"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net/http"
	"os"
	"os/exec"
	"path/filepath"
	"runtime/debug"
	"strings"
	"sync"
	"time"
)

// The build machine tries real installs on Linux with its own Java; players are on Windows.
var (
	osName       = "windows"
	javaOverride string
)

var client = &http.Client{Transport: transport(), Timeout: 15 * time.Minute, CheckRedirect: httpsOnly}

// transport keeps enough connections open for the parallel downloads.
func transport() http.RoundTripper {
	t := http.DefaultTransport.(*http.Transport).Clone()
	t.MaxIdleConnsPerHost = 32
	return t
}

func httpsOnly(r *http.Request, via []*http.Request) error {
	if r.URL.Scheme != "https" || len(via) > 5 {
		return errors.New("unsafe redirect")
	}
	return nil
}

const manifestURL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
const javaURL = "https://launchermeta.mojang.com/v1/products/java-runtime/2ec0cc96c44e5a76b9c8b7c39df7210883d12871/all.json"

type File struct {
	Path, SHA1, URL string
	ID              string
}

type Rule struct {
	Action   string
	OS       *struct{ Name, Arch, Version string }
	Features map[string]bool
}

type Release struct {
	ID, Type, URL, ReleaseTime, SHA1 string
}

type Version struct {
	ID, Type, MainClass, Assets string
	AssetIndex                  File
	Downloads                   struct{ Client File }
	JavaVersion                 struct{ Component string }
	MinecraftArguments          string
	Arguments                   struct{ Game, JVM []json.RawMessage }
	Libraries                   []struct {
		Name      string
		Rules     []Rule
		Natives   map[string]string
		Downloads struct {
			Artifact    *File
			Classifiers map[string]File
		}
	}
}

func getJSON(u string, out any) error {
	res, err := client.Get(u)
	if err != nil {
		return errors.New("no internet connection to Mojang")
	}
	defer res.Body.Close()
	if res.StatusCode != 200 {
		return fmt.Errorf("download failed (%d)", res.StatusCode)
	}
	return json.NewDecoder(res.Body).Decode(out)
}

func releases() ([]Release, error) {
	var m struct{ Versions []Release }
	if err := getJSON(manifestURL, &m); err != nil {
		return nil, err
	}
	var out []Release
	for _, v := range m.Versions {
		if v.Type == "release" && v.ReleaseTime >= "2013-10" {
			out = append(out, v)
		}
	}
	return out, nil
}

func hashOK(path, want string) bool {
	f, err := os.Open(path)
	if err != nil {
		return false
	}
	defer f.Close()
	h := sha1.New()
	io.Copy(h, f)
	return hex.EncodeToString(h.Sum(nil)) == want
}

// fetch downloads a file once and checks that it arrived undamaged.
func fetch(u, path, sum string) error {
	if isHash(sum) && hashOK(path, sum) {
		return nil
	}
	if !strings.HasPrefix(u, "https://") || !isHash(sum) {
		return errors.New("refused an unverifiable download: " + filepath.Base(path))
	}
	if hashOK(path, sum) {
		return nil
	}
	os.MkdirAll(filepath.Dir(path), 0o755)
	var last error
	for try := 0; try < 3; try++ {
		res, err := client.Get(u)
		if err != nil {
			last = err
			continue
		}
		f, err := os.Create(path + ".part")
		if err != nil {
			res.Body.Close()
			return err
		}
		_, err = io.Copy(f, res.Body)
		res.Body.Close()
		f.Close()
		if err == nil && res.StatusCode == 200 && hashOK(path+".part", sum) {
			return os.Rename(path+".part", path)
		}
		last = errors.New("a download was damaged: " + filepath.Base(path))
	}
	return last
}

func isHash(s string) bool {
	b, err := hex.DecodeString(s)
	return err == nil && len(b) == sha1.Size
}

type task struct{ url, path, sum string }

func fetchAll(label string, list []task) error {
	var wg sync.WaitGroup
	var m sync.Mutex
	var first error
	done := 0
	gate := make(chan struct{}, 32)
	for _, t := range list {
		wg.Add(1)
		gate <- struct{}{}
		go func(t task) {
			defer wg.Done()
			err := fetch(t.url, t.path, t.sum)
			m.Lock()
			done++
			if err != nil && first == nil {
				first = err
			}
			say(fmt.Sprintf("%s %d/%d", label, done, len(list)), float64(done)/float64(len(list)))
			m.Unlock()
			<-gate
		}(t)
	}
	wg.Wait()
	return first
}

// inside joins a path from a download list, refusing anything that leaves the folder.
func inside(dir, rel string) (string, error) {
	if !filepath.IsLocal(filepath.FromSlash(rel)) {
		return "", errors.New("unsafe file path: " + rel)
	}
	return filepath.Join(dir, filepath.FromSlash(rel)), nil
}

func allowed(rules []Rule, demo bool) bool {
	ok := len(rules) == 0
	for _, r := range rules {
		match := true
		if r.OS != nil {
			if r.OS.Name != "" && r.OS.Name != osName {
				match = false
			}
			if r.OS.Arch == "x86" || r.OS.Arch == "arm64" {
				match = false
			}
		}
		for k, v := range r.Features {
			if (k == "is_demo_user" && demo) != v {
				match = false
			}
		}
		if match {
			ok = r.Action == "allow"
		}
	}
	return ok
}

func arguments(raw []json.RawMessage, demo bool) []string {
	var out []string
	for _, r := range raw {
		var s string
		if json.Unmarshal(r, &s) == nil {
			out = append(out, s)
			continue
		}
		var a struct {
			Rules []Rule
			Value json.RawMessage
		}
		json.Unmarshal(r, &a)
		if !allowed(a.Rules, demo) {
			continue
		}
		var many []string
		if json.Unmarshal(a.Value, &s) == nil {
			out = append(out, s)
		} else if json.Unmarshal(a.Value, &many) == nil {
			out = append(out, many...)
		}
	}
	return out
}

func unzipDLLs(jar, dir string) error {
	z, err := zip.OpenReader(jar)
	if err != nil {
		return err
	}
	defer z.Close()
	for _, f := range z.File {
		if !strings.HasSuffix(f.Name, ".dll") {
			continue
		}
		in, err := f.Open()
		if err != nil {
			return err
		}
		out, err := os.Create(filepath.Join(dir, filepath.Base(f.Name)))
		if err == nil {
			_, err = io.Copy(out, in)
			out.Close()
		}
		in.Close()
		if err != nil {
			return err
		}
	}
	return nil
}

func java(component string) (string, error) {
	if javaOverride != "" {
		return javaOverride, nil
	}
	if component == "" {
		component = "jre-legacy"
	}
	var all map[string]map[string][]struct{ Manifest File }
	if err := getJSON(javaURL, &all); err != nil {
		return "", err
	}
	found := all["windows-x64"][component]
	if len(found) == 0 {
		return "", errors.New("no Java available for this version")
	}
	var m struct {
		Files map[string]struct {
			Type      string
			Downloads struct{ Raw File }
		}
	}
	if err := getJSON(found[0].Manifest.URL, &m); err != nil {
		return "", err
	}
	dir := filepath.Join(root(), "java", component)
	var list []task
	for name, f := range m.Files {
		if f.Type != "file" {
			continue
		}
		p, err := inside(dir, name)
		if err != nil {
			return "", err
		}
		list = append(list, task{f.Downloads.Raw.URL, p, f.Downloads.Raw.SHA1})
	}
	return filepath.Join(dir, "bin", "javaw.exe"), fetchAll("Getting Java", list)
}

func play(id, profileID, server string, skipped []string) error {
	mu.Lock()
	signedIn := session != nil || cfg.Account != ""
	mu.Unlock()
	if server != "" && !signedIn {
		return errors.New("sign in to join servers, the demo cannot")
	}
	mu.Lock()
	s, ram, full, account := session, cfg.RAM, cfg.Fullscreen, cfg.Account
	mu.Unlock()
	if account != "" && (s == nil || time.Now().After(s.Expires)) {
		if err := refresh(); err != nil {
			return err
		}
		mu.Lock()
		s = session
		mu.Unlock()
	}
	demo := s == nil
	if demo {
		s = &Session{Name: "Player", UUID: "00000000000000000000000000000000", Token: "0", XUID: "0"}
	}
	say("Preparing...", 0)
	list, err := releases()
	if err != nil {
		return err
	}
	var rel *Release
	for i := range list {
		if list[i].ID == id {
			rel = &list[i]
		}
	}
	if rel == nil {
		return errors.New("choose a version")
	}
	base := root()
	jsonPath := filepath.Join(base, "versions", rel.ID, rel.ID+".json")
	if err := fetch(rel.URL, jsonPath, rel.SHA1); err != nil {
		return err
	}
	b, err := os.ReadFile(jsonPath)
	if err != nil {
		return err
	}
	var v Version
	if err := json.Unmarshal(b, &v); err != nil {
		return err
	}
	for _, name := range []string{v.ID, v.AssetIndex.ID} {
		if !filepath.IsLocal(name) {
			return errors.New("unsafe name in version file")
		}
	}
	jar := filepath.Join(base, "versions", v.ID, v.ID+".jar")
	libDir := filepath.Join(base, "libraries")
	natives := filepath.Join(base, "versions", v.ID, "natives")
	os.MkdirAll(natives, 0o755)
	todo := []task{{v.Downloads.Client.URL, jar, v.Downloads.Client.SHA1}}
	var classpath, zips []string
	var loader loaded
	if p, modded := profile(profileID); modded {
		if loader, err = loaderFiles(p, v, rel.ReleaseTime, libDir); err != nil {
			return err
		}
	}
	for _, l := range v.Libraries {
		if loader.keys[libKey(l.Name)] {
			continue
		}
		if !allowed(l.Rules, demo) {
			continue
		}
		if a := l.Downloads.Artifact; a != nil {
			p, err := inside(libDir, a.Path)
			if err != nil {
				return err
			}
			todo = append(todo, task{a.URL, p, a.SHA1})
			classpath = append(classpath, p)
		}
		if key := l.Natives[osName]; key != "" {
			if n, ok := l.Downloads.Classifiers[strings.Replace(key, "${arch}", "64", 1)]; ok {
				p, err := inside(libDir, n.Path)
				if err != nil {
					return err
				}
				todo = append(todo, task{n.URL, p, n.SHA1})
				zips = append(zips, p)
			}
		}
	}
	todo, classpath = append(todo, loader.todo...), append(loader.paths, classpath...)
	if err := fetchAll("Getting game files", todo); err != nil {
		return err
	}
	for _, z := range zips {
		if err := unzipDLLs(z, natives); err != nil {
			return err
		}
	}

	assets := filepath.Join(base, "assets")
	index := filepath.Join(assets, "indexes", v.AssetIndex.ID+".json")
	if err := fetch(v.AssetIndex.URL, index, v.AssetIndex.SHA1); err != nil {
		return err
	}
	var idx struct {
		Virtual bool
		Objects map[string]struct{ Hash string }
	}
	ib, err := os.ReadFile(index)
	if err != nil {
		return err
	}
	if err := json.Unmarshal(ib, &idx); err != nil {
		return err
	}
	todo = nil
	seen := map[string]bool{}
	for _, o := range idx.Objects {
		if !isHash(o.Hash) || seen[o.Hash] {
			continue
		}
		seen[o.Hash] = true
		two := o.Hash[:2]
		todo = append(todo, task{"https://resources.download.minecraft.net/" + two + "/" + o.Hash,
			filepath.Join(assets, "objects", two, o.Hash), o.Hash})
	}
	if err := fetchAll("Getting sounds and textures", todo); err != nil {
		return err
	}
	virtual := filepath.Join(assets, "virtual", v.AssetIndex.ID)
	if idx.Virtual {
		for name, o := range idx.Objects {
			p, err := inside(virtual, name)
			if err != nil || !isHash(o.Hash) {
				continue
			}
			data, err := os.ReadFile(filepath.Join(assets, "objects", o.Hash[:2], o.Hash))
			if err == nil {
				os.MkdirAll(filepath.Dir(p), 0o755)
				os.WriteFile(p, data, 0o644)
			}
		}
	}

	javaw, err := java(v.JavaVersion.Component)
	if err != nil {
		return err
	}
	game := gameDir(profileID)
	os.MkdirAll(game, 0o755)
	share(game, rel.ReleaseTime)
	name := v.ID
	if loader.id != "" {
		name = loader.id
		data, err := os.ReadFile(jar)
		if err != nil {
			return err
		}
		jar = filepath.Join(base, "versions", name, name+".jar")
		if err := os.WriteFile(jar, data, 0o644); err != nil {
			return err
		}
	}
	classpath = append(classpath, jar)
	fill := strings.NewReplacer(
		"${auth_player_name}", s.Name, "${version_name}", name, "${game_directory}", game,
		"${assets_root}", assets, "${game_assets}", virtual, "${assets_index_name}", v.AssetIndex.ID,
		"${auth_uuid}", s.UUID, "${auth_access_token}", s.Token, "${auth_session}", s.Token,
		"${auth_xuid}", s.XUID, "${clientid}", "0", "${user_type}", "msa", "${user_properties}", "{}",
		"${version_type}", v.Type, "${natives_directory}", natives, "${launcher_name}", "AxolotlLauncher",
		"${launcher_version}", "1.0", "${classpath}", strings.Join(classpath, string(os.PathListSeparator)),
		"${library_directory}", libDir, "${classpath_separator}", string(os.PathListSeparator))

	args := []string{fmt.Sprintf("-Xmx%dG", ram), "-Dlog4j2.formatMsgNoLookups=true"}
	var gameArgs []string
	if v.MinecraftArguments != "" {
		args = append(args, "-Djava.library.path="+natives, "-cp", "${classpath}")
		gameArgs = strings.Fields(v.MinecraftArguments)
		if demo {
			gameArgs = append(gameArgs, "--demo")
		}
	} else {
		args = append(args, arguments(v.Arguments.JVM, demo)...)
		gameArgs = arguments(v.Arguments.Game, demo)
	}
	if full {
		gameArgs = append(gameArgs, "--fullscreen")
	}
	mainClass := v.MainClass
	if loader.MainClass != "" {
		mainClass = loader.MainClass
		args = append(args, loader.Arguments.JVM...)
		gameArgs = append(gameArgs, loader.Arguments.Game...)
	}
	if server != "" {
		gameArgs = append(gameArgs, joinArgs(server, rel.ReleaseTime)...)
	}
	args = append(append(args, mainClass), gameArgs...)
	for i := range args {
		args[i] = fill.Replace(args[i])
	}

	log, err := os.Create(filepath.Join(base, "last-game-log.txt"))
	if err != nil {
		return err
	}
	cmd := exec.Command(javaw, args...)
	cmd.Dir, cmd.Stdout, cmd.Stderr = game, log, log
	if err := cmd.Start(); err != nil {
		log.Close()
		return err
	}
	if len(skipped) > 0 {
		say("Minecraft is running. Not available for this version: "+strings.Join(skipped, ", "), 1)
	} else {
		say("Minecraft is running", 1)
	}
	debug.FreeOSMemory() // the game needs the memory more than we do
	err = cmd.Wait()
	log.Close()
	if err != nil {
		return errors.New("the game closed with an error. See last-game-log.txt")
	}
	say("Ready", 0)
	return nil
}
