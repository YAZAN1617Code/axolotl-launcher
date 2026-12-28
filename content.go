// Resource packs, shaders and modpacks from Modrinth.
package main

import (
	"archive/zip"
	"encoding/json"
	"errors"
	"io"
	"net/url"
	"os"
	"path/filepath"
	"strings"
)

// kinds maps each content type to its folder and file ending.
var kinds = map[string]struct{ dir, ext string }{
	"mod":          {"mods", ".jar"},
	"resourcepack": {"resourcepacks", ".zip"},
	"shader":       {"shaderpacks", ".zip"},
}

func safeName(n, ext string) bool {
	return filepath.IsLocal(n) && !strings.ContainsAny(n, `/\:`) && strings.HasSuffix(strings.ToLower(n), ext)
}

// newest returns the latest file of a project that fits the filters.
func newest(project string, q url.Values) (modVersion, string, string, string, error) {
	var list []modVersion
	if err := modrinthJSON("/project/"+url.PathEscape(project)+"/version", q, &list); err != nil {
		return modVersion{}, "", "", "", err
	}
	if len(list) == 0 || len(list[0].Files) == 0 {
		return modVersion{}, "", "", "", errors.New("there is no file for this Minecraft version")
	}
	f := list[0].Files[0]
	for _, c := range list[0].Files {
		if c.Primary {
			f = c
		}
	}
	return list[0], f.URL, f.Filename, f.Hashes.SHA1, nil
}

func versionFilter(game string, loader string) url.Values {
	games, _ := json.Marshal([]string{game})
	q := url.Values{"game_versions": {string(games)}}
	if loader != "" {
		q.Set("loaders", `["`+loader+`"]`)
	}
	return q
}

// install puts one piece of content into the chosen profile, or the vanilla folder.
func install(kind, profileID, game, project, title string) error {
	p, modded := profile(profileID)
	if modded {
		game = p.Version
	}
	switch kind {
	case "modpack":
		return installPack(game, project, title)
	case "mod":
		if !modded {
			return errors.New("make a profile first")
		}
		return installMod(p, project)
	case "shader":
		if p.Kind == "forge" {
			return errors.New("shaders need a Fabric, Quilt or NeoForge profile")
		}
		if !modded {
			return errors.New("shaders need a mod profile")
		}
		// Iris is the mod that lets Fabric load shader packs.
		if err := installMod(p, "iris"); err != nil {
			return err
		}
	case "resourcepack":
	default:
		return errors.New("unknown content type")
	}
	say("Looking for the file...", 0)
	_, u, name, sum, err := newest(project, versionFilter(game, ""))
	if err != nil {
		return err
	}
	k := kinds[kind]
	if !safeName(name, k.ext) {
		return errors.New("refused a strange file name from Modrinth")
	}
	if err := fetchAll("Downloading", []task{{u, filepath.Join(gameDir(p.ID), k.dir, name), sum}}); err != nil {
		return err
	}
	say("Installed", 1)
	return nil
}

type packIndex struct {
	Files []struct {
		Path      string
		Hashes    struct{ SHA1 string }
		Downloads []string
		Env       struct{ Client string }
	}
	Dependencies map[string]string
}

// installPack downloads a .mrpack and turns it into a new profile.
func installPack(game, project, title string) error {
	say("Looking for the modpack...", 0)
	_, u, _, sum, err := newest(project, versionFilter(game, "fabric"))
	if err != nil {
		return err
	}
	pack := filepath.Join(root(), "packs", sum+".mrpack")
	if !isHash(sum) {
		return errors.New("this modpack cannot be verified")
	}
	if err := fetchAll("Downloading modpack", []task{{u, pack, sum}}); err != nil {
		return err
	}
	z, err := zip.OpenReader(pack)
	if err != nil {
		return err
	}
	defer z.Close()
	var index packIndex
	f, err := z.Open("modrinth.index.json")
	if err != nil {
		return errors.New("this file is not a modpack")
	}
	err = json.NewDecoder(io.LimitReader(f, 10<<20)).Decode(&index)
	f.Close()
	if err != nil {
		return err
	}
	mc, loader := index.Dependencies["minecraft"], index.Dependencies["fabric-loader"]
	if mc == "" || loader == "" {
		return errors.New("only Fabric modpacks are supported")
	}
	if title == "" {
		title = "Modpack"
	}
	p := Profile{ID: newID(), Name: title, Version: mc, Loader: loader}
	dir := filepath.Join(root(), "profiles", p.ID)
	var list []task
	for _, file := range index.Files {
		if file.Env.Client == "unsupported" || len(file.Downloads) == 0 {
			continue
		}
		path, err := inside(dir, file.Path)
		if err != nil {
			return err
		}
		list = append(list, task{file.Downloads[0], path, file.Hashes.SHA1})
	}
	if err := fetchAll("Downloading modpack files", list); err != nil {
		return err
	}
	left := int64(1 << 30)
	for _, prefix := range []string{"overrides/", "client-overrides/"} {
		for _, entry := range z.File {
			rel, ok := strings.CutPrefix(entry.Name, prefix)
			if !ok || rel == "" || entry.FileInfo().IsDir() {
				continue
			}
			path, err := inside(dir, rel)
			if err != nil {
				return err
			}
			in, err := entry.Open()
			if err != nil {
				return err
			}
			os.MkdirAll(filepath.Dir(path), 0o755)
			out, err := os.Create(path)
			if err != nil {
				in.Close()
				return err
			}
			n, err := io.Copy(out, io.LimitReader(in, left+1))
			in.Close()
			out.Close()
			if left -= n; err != nil || left < 0 {
				return errors.New("the modpack could not be unpacked")
			}
		}
	}
	mu.Lock()
	cfg.Profiles = append(cfg.Profiles, p)
	cfg.Profile = p.ID
	mu.Unlock()
	save()
	say("Modpack installed", 1)
	return nil
}

func files(kind, id string) []string {
	out := []string{}
	k, ok := kinds[kind]
	if !ok {
		return out
	}
	list, _ := os.ReadDir(filepath.Join(gameDir(id), k.dir))
	for _, f := range list {
		if safeName(f.Name(), k.ext) {
			out = append(out, f.Name())
		}
	}
	return out
}

func removeFile(kind, id, name string) {
	k, ok := kinds[kind]
	if !ok || !safeName(name, k.ext) {
		return
	}
	dir := gameDir(id)
	os.Remove(filepath.Join(dir, k.dir, name))
	have := installed(dir)
	for key, v := range have {
		if v == name {
			delete(have, key)
		}
	}
	saveInstalled(dir, have)
}
