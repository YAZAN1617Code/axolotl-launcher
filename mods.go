// Profiles, the Fabric mod loader, and mods from Modrinth.
package main

import (
	"crypto/rand"
	"encoding/hex"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"os"
	"path/filepath"
	"slices"
	"strings"
)

var (
	modrinth    = "https://api.modrinth.com/v2"
	fabricMeta  = "https://meta.fabricmc.net/v2/versions/loader/"
	fabricMaven = "https://maven.fabricmc.net/"
)

type Profile struct {
	ID, Name, Version, Loader string
	Client                    bool
	Kind                      string
}

// profile returns a copy of a saved profile.
func profile(id string) (Profile, bool) {
	mu.Lock()
	defer mu.Unlock()
	for _, p := range cfg.Profiles {
		if p.ID == id {
			return p, true
		}
	}
	return Profile{}, false
}

func addProfile(name, version, kind string) error {
	if !slices.Contains(loaderKinds, kind) {
		return errors.New("unknown mod loader")
	}
	name = strings.TrimSpace(name)
	if name == "" || version == "" {
		return errors.New("give the profile a name and a version")
	}
	id := newID()
	mu.Lock()
	cfg.Profiles = append(cfg.Profiles, Profile{ID: id, Name: name, Version: version, Kind: kind})
	cfg.Profile = id
	mu.Unlock()
	save()
	return nil
}

func newID() string {
	b := make([]byte, 6)
	rand.Read(b)
	return hex.EncodeToString(b)
}

// dropProfile removes a profile from the list. Its folder and worlds stay on disk.
func dropProfile(id string) {
	mu.Lock()
	cfg.Profiles = slices.DeleteFunc(cfg.Profiles, func(p Profile) bool { return p.ID == id })
	cfg.Profile = ""
	mu.Unlock()
	save()
}

func gameDir(id string) string {
	if p, ok := profile(id); ok {
		return filepath.Join(root(), "profiles", p.ID)
	}
	return filepath.Join(root(), "game")
}

type library struct{ Name, URL, SHA1 string }

type fabricProfile struct {
	MainClass string
	Arguments struct{ JVM, Game []string }
	Libraries []library
}

// mavenPath turns "group:name:version" into the file's place in a library folder.
func mavenPath(name string) (string, error) {
	p := strings.Split(name, ":")
	if len(p) != 3 {
		return "", errors.New("unexpected library name: " + name)
	}
	return strings.ReplaceAll(p[0], ".", "/") + "/" + p[1] + "/" + p[2] + "/" + p[1] + "-" + p[2] + ".jar", nil
}

func smallText(u string) (string, error) {
	res, err := client.Get(u)
	if err != nil {
		return "", err
	}
	defer res.Body.Close()
	b, err := io.ReadAll(io.LimitReader(res.Body, 200))
	if res.StatusCode != 200 {
		return "", fmt.Errorf("download failed (%d)", res.StatusCode)
	}
	return strings.TrimSpace(string(b)), err
}

// fabric looks up the loader for a game version and lists the files it needs.
func fabric(game, wanted, libDir string) (fp fabricProfile, todo []task, classpath []string, err error) {
	var loaders []struct {
		Loader struct {
			Version string
			Stable  bool
		}
	}
	if err = getJSON(fabricMeta+url.PathEscape(game), &loaders); err != nil || len(loaders) == 0 {
		err = errors.New("Fabric mods do not support Minecraft " + game)
		return
	}
	pick := loaders[0].Loader.Version
	for _, l := range loaders {
		if l.Loader.Stable {
			pick = l.Loader.Version
			break
		}
	}
	if wanted != "" {
		pick = wanted
	}
	if err = getJSON(fabricMeta+url.PathEscape(game)+"/"+url.PathEscape(pick)+"/profile/json", &fp); err != nil {
		return
	}
	todo, classpath, err = mavenFiles(fp.Libraries, fabricMaven, libDir)
	return
}

// mavenFiles lists the downloads for libraries given by name.
func mavenFiles(libs []library, fallback, libDir string) (todo []task, classpath []string, err error) {
	for _, l := range libs {
		rel, e := mavenPath(l.Name)
		if e != nil {
			return nil, nil, e
		}
		p, e := inside(libDir, rel)
		if e != nil {
			return nil, nil, e
		}
		base := l.URL
		if base == "" {
			base = fallback
		}
		u := strings.TrimSuffix(base, "/") + "/" + rel
		sum := l.SHA1
		if sum == "" {
			if sum, err = smallText(u + ".sha1"); err != nil {
				return
			}
		}
		todo = append(todo, task{u, p, sum})
		classpath = append(classpath, p)
	}
	return
}

func modrinthJSON(path string, q url.Values, out any) error {
	req, err := http.NewRequest("GET", modrinth+path+"?"+q.Encode(), nil)
	if err != nil {
		return err
	}
	req.Header.Set("User-Agent", "YAZAN1617code/violet-launcher")
	res, err := client.Do(req)
	if err != nil {
		return errors.New("cannot reach Modrinth")
	}
	defer res.Body.Close()
	if res.StatusCode != 200 {
		return fmt.Errorf("Modrinth answered %d", res.StatusCode)
	}
	return json.NewDecoder(res.Body).Decode(out)
}

type hit struct {
	ID          string   `json:"project_id"`
	Title       string   `json:"title"`
	Description string   `json:"description"`
	Icon        string   `json:"icon_url"`
	Author      string   `json:"author"`
	Downloads   int      `json:"downloads"`
	Follows     int      `json:"follows"`
	Categories  []string `json:"categories"`
}

func search(kind, query, game, loader string) ([]hit, error) {
	f := [][]string{{"project_type:" + kind}, {"versions:" + game}}
	if kind == "mod" || kind == "modpack" {
		if kind == "modpack" {
			loader = ""
		}
		var any []string
		for _, l := range modLoaders(loader) {
			any = append(any, "categories:"+l)
		}
		f = append(f, any)
	}
	facets, _ := json.Marshal(f)
	var r struct{ Hits []hit }
	order := "relevance"
	if len([]rune(query)) < 3 {
		order = "downloads"
	}
	limit := "20"
	if query != "" {
		limit = "100"
	}
	err := modrinthJSON("/search", url.Values{"query": {query}, "facets": {string(facets)}, "limit": {limit}, "index": {order}}, &r)
	return r.Hits, err
}

type modVersion struct {
	Project string `json:"project_id"`
	Files   []struct {
		URL, Filename string
		Primary       bool
		Hashes        struct{ SHA1 string }
	}
	Dependencies []struct {
		Project string `json:"project_id"`
		Type    string `json:"dependency_type"`
	}
}

// installed maps a Modrinth project to the file it put in the mods folder.
func installed(dir string) map[string]string {
	m := map[string]string{}
	if b, err := os.ReadFile(filepath.Join(dir, "mods.json")); err == nil {
		json.Unmarshal(b, &m)
	}
	return m
}

func saveInstalled(dir string, m map[string]string) error {
	b, _ := json.Marshal(m)
	return os.WriteFile(filepath.Join(dir, "mods.json"), b, 0o644)
}

// installMod downloads a mod and every other mod it requires.
func installMod(p Profile, project string) error {
	dir := gameDir(p.ID)
	if err := os.MkdirAll(filepath.Join(dir, "mods"), 0o755); err != nil {
		return err
	}
	have := installed(dir)
	queue := []string{project}
	seen := map[string]bool{}
	for len(queue) > 0 {
		id := queue[0]
		queue = queue[1:]
		if seen[id] || id == "" || (have[id] != "" && exists(filepath.Join(dir, "mods", have[id]))) {
			continue
		}
		seen[id] = true
		say("Looking for the mod...", 0)
		var list []modVersion
		loaders, _ := json.Marshal(modLoaders(p.Kind))
		games, _ := json.Marshal([]string{p.Version})
		if err := modrinthJSON("/project/"+url.PathEscape(id)+"/version",
			url.Values{"loaders": {string(loaders)}, "game_versions": {string(games)}}, &list); err != nil {
			return err
		}
		if len(list) == 0 || len(list[0].Files) == 0 {
			return errors.New("a required mod has no file for Minecraft " + p.Version)
		}
		f := list[0].Files[0]
		for _, c := range list[0].Files {
			if c.Primary {
				f = c
			}
		}
		if !safeName(f.Filename, ".jar") {
			return errors.New("refused a strange file name from Modrinth")
		}
		if err := fetchAll("Downloading mod", []task{{f.URL, filepath.Join(dir, "mods", f.Filename), f.Hashes.SHA1}}); err != nil {
			return err
		}
		have[id] = f.Filename
		if err := saveInstalled(dir, have); err != nil {
			return err
		}
		for _, d := range list[0].Dependencies {
			if d.Type == "required" {
				queue = append(queue, d.Project)
			}
		}
	}
	say("Mod installed", 1)
	return nil
}

func exists(p string) bool {
	_, err := os.Stat(p)
	return err == nil
}
