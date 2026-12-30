// Quilt, Forge and NeoForge. Fabric lives in mods.go.
package main

import (
	"archive/zip"
	"context"
	"encoding/json"
	"encoding/xml"
	"errors"
	"io"
	"net/url"
	"os"
	"os/exec"
	"path/filepath"
	"slices"
	"strconv"
	"strings"
	"time"
)

var quiltMeta = "https://meta.quiltmc.org/v3/versions/loader/"

const (
	neoMaven    = "https://maven.neoforged.net/releases/net/neoforged/neoforge/"
	forgeMaven  = "https://maven.minecraftforge.net/net/minecraftforge/forge/"
	forgePromos = "https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json"
)

var loaderKinds = []string{"", "quilt", "forge", "neoforge"} // "" is Fabric

func modLoaders(kind string) []string {
	switch kind {
	case "":
		return []string{"fabric"}
	case "quilt":
		return []string{"quilt", "fabric"}
	}
	return []string{kind}
}

// libKey names a library without its version, so a loader's copy can replace the game's.
func libKey(name string) string {
	p := strings.Split(name, ":")
	if len(p) < 3 {
		return name
	}
	return strings.Join(append([]string{p[0], p[1]}, p[3:]...), ":")
}

type loaded struct {
	fabricProfile
	id    string // set for Forge and NeoForge, which need their own copy of the game jar
	todo  []task
	paths []string
	keys  map[string]bool
}

func loaderFiles(p Profile, v Version, released, libDir string) (l loaded, err error) {
	l.keys = map[string]bool{}
	switch p.Kind {
	case "forge", "neoforge":
		if released < "2021-06" {
			return l, errors.New("Forge and NeoForge need Minecraft 1.17 or newer here")
		}
		return installer(p.Kind, v, libDir)
	case "quilt":
		var list []struct{ Loader struct{ Version string } }
		if err = getJSON(quiltMeta+url.PathEscape(v.ID), &list); err != nil || len(list) == 0 {
			return l, errors.New("Quilt does not support Minecraft " + v.ID)
		}
		all := make([]string, len(list))
		for i, e := range list {
			all[i] = e.Loader.Version
		}
		pick := newestLoader(all)
		if err = getJSON(quiltMeta+url.PathEscape(v.ID)+"/"+url.PathEscape(pick)+"/profile/json", &l.fabricProfile); err != nil {
			return
		}
		l.todo, l.paths, err = mavenFiles(l.Libraries, "https://maven.quiltmc.org/repository/release/", libDir)
	default:
		l.fabricProfile, l.todo, l.paths, err = fabric(v.ID, p.Loader, libDir)
	}
	for _, lib := range l.Libraries {
		l.keys[libKey(lib.Name)] = true
	}
	return
}

// newestLoader picks the highest finished version; the list is not in that order.
func newestLoader(all []string) string {
	number := func(v string) (n [3]int) {
		v, _, _ = strings.Cut(v, "-")
		for i, part := range strings.SplitN(v, ".", 3) {
			n[i], _ = strconv.Atoi(part)
		}
		return
	}
	best := func(betas bool) (pick string) {
		for _, v := range all {
			if strings.Contains(v, "-") != betas {
				continue
			}
			a, b := number(v), number(pick)
			if pick == "" || slices.Compare(a[:], b[:]) > 0 {
				pick = v
			}
		}
		return
	}
	if v := best(false); v != "" {
		return v
	}
	return best(true)
}

// neoPrefix is how NeoForge version numbers start for a game version.
func neoPrefix(game string) string {
	p := strings.Split(game, ".")
	if p[0] == "1" && len(p) >= 2 {
		if len(p) == 2 {
			return p[1] + ".0."
		}
		return p[1] + "." + p[2] + "."
	}
	if len(p) == 2 {
		return game + ".0."
	}
	return game + "."
}

// pickNeo takes the newest stable version from a list ordered oldest first.
func pickNeo(all []string, game string) string {
	best, beta := "", ""
	for _, v := range all {
		if !strings.HasPrefix(v, neoPrefix(game)) {
			continue
		}
		if strings.Contains(v, "-") {
			beta = v
		} else {
			best = v
		}
	}
	if best == "" {
		return beta
	}
	return best
}

func installerURL(kind, game string) (string, error) {
	missing := errors.New(kind + " does not support Minecraft " + game)
	if kind == "neoforge" {
		res, err := client.Get(neoMaven + "maven-metadata.xml")
		if err != nil {
			return "", err
		}
		defer res.Body.Close()
		var m struct {
			Versions []string `xml:"versioning>versions>version"`
		}
		if err := xml.NewDecoder(io.LimitReader(res.Body, 5<<20)).Decode(&m); err != nil {
			return "", err
		}
		v := pickNeo(m.Versions, game)
		if v == "" {
			return "", missing
		}
		return neoMaven + url.PathEscape(v) + "/neoforge-" + url.PathEscape(v) + "-installer.jar", nil
	}
	var p struct{ Promos map[string]string }
	if err := getJSON(forgePromos, &p); err != nil {
		return "", err
	}
	v := p.Promos[game+"-recommended"]
	if v == "" {
		v = p.Promos[game+"-latest"]
	}
	if v == "" {
		return "", missing
	}
	full := url.PathEscape(game + "-" + v)
	return forgeMaven + full + "/forge-" + full + "-installer.jar", nil
}

type packed struct {
	ID, MainClass string
	Arguments     struct{ Game, JVM []json.RawMessage }
	Libraries     []struct {
		Name      string
		Downloads struct{ Artifact *File }
	}
}

// profileIn reads the version description packed inside an installer.
func profileIn(jar string) (v packed, err error) {
	z, err := zip.OpenReader(jar)
	if err != nil {
		return
	}
	defer z.Close()
	f, err := z.Open("version.json")
	if err != nil {
		return
	}
	defer f.Close()
	err = json.NewDecoder(io.LimitReader(f, 5<<20)).Decode(&v)
	if err == nil && (v.ID == "" || !filepath.IsLocal(v.ID) || strings.ContainsAny(v.ID, `/\`)) {
		err = errors.New("unexpected installer contents")
	}
	return
}

// installer runs the official Forge or NeoForge installer once, then reads what it made.
func installer(kind string, v Version, libDir string) (l loaded, err error) {
	l.keys = map[string]bool{}
	base := root()
	note := filepath.Join(base, "loaders", kind+"-"+v.ID+".txt")
	jar := ""
	if b, e := os.ReadFile(note); e == nil {
		jar = filepath.Join(base, "loaders", filepath.Base(string(b)))
	}
	if !exists(jar) {
		say("Looking for "+kind+"...", 0)
		u, e := installerURL(kind, v.ID)
		if e != nil {
			return l, e
		}
		sum, e := smallText(u + ".sha1")
		if e != nil {
			return l, e
		}
		jar = filepath.Join(base, "loaders", filepath.Base(u))
		if err = fetchAll("Downloading "+kind, []task{{u, jar, sum}}); err != nil {
			return
		}
	}
	info, err := profileIn(jar)
	if err != nil {
		return
	}
	done := filepath.Join(base, "versions", info.ID, "installed")
	if !exists(done) {
		javaw, e := java(v.JavaVersion.Component)
		if e != nil {
			return l, e
		}
		// The installers refuse to run unless this file exists.
		profiles := filepath.Join(base, "launcher_profiles.json")
		if !exists(profiles) {
			os.WriteFile(profiles, []byte(`{"profiles":{}}`), 0o644)
		}
		log, e := os.Create(filepath.Join(base, "installer-log.txt"))
		if e != nil {
			return l, e
		}
		defer log.Close()
		say("Installing "+kind+", this takes a few minutes...", 0)
		ctx, stop := context.WithTimeout(context.Background(), 20*time.Minute)
		defer stop()
		cmd := exec.CommandContext(ctx, javaw, "-Djava.awt.headless=true", "-jar", jar, "--installClient", base)
		cmd.Dir, cmd.Stdout, cmd.Stderr = filepath.Dir(jar), log, log
		if cmd.Run() != nil {
			return l, errors.New(kind + " could not be installed. See installer-log.txt")
		}
		os.MkdirAll(filepath.Dir(done), 0o755)
		os.WriteFile(done, nil, 0o644)
		os.WriteFile(note, []byte(filepath.Base(jar)), 0o644)
	}
	l.id, l.MainClass = info.ID, info.MainClass
	l.Arguments.JVM, l.Arguments.Game = arguments(info.Arguments.JVM, false), arguments(info.Arguments.Game, false)
	for _, lib := range info.Libraries {
		a := lib.Downloads.Artifact
		if a == nil {
			continue
		}
		p, e := inside(libDir, a.Path)
		if e != nil {
			return l, e
		}
		key := libKey(lib.Name)
		if l.keys[key] {
			continue
		}
		l.keys[key] = true
		l.paths = append(l.paths, p)
		if a.URL != "" {
			l.todo = append(l.todo, task{a.URL, p, a.SHA1})
		} else if !exists(p) {
			os.Remove(done)
			return l, errors.New(kind + " files are missing, press PLAY again")
		}
	}
	return
}
