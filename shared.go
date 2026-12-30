// The player's own settings and controls follow them from profile to profile:
// only the mods differ.
package main

import (
	"os"
	"path/filepath"
	"slices"
	"strings"
)

// Files of "name<separator>value" lines, merged setting by setting so that an
// older game does not erase what only a newer one knows.
var sharedLines = []struct{ file, sep string }{{"options.txt", ":"}, {"config/axolotl.properties", "="}}

// Files taken whole.
var sharedWhole = []string{"servers.dat", "hotbar.nbt"}

// Settings that belong to one folder or one version.
var ownSettings = map[string]bool{"version": true, "resourcePacks": true, "incompatibleResourcePacks": true}

func sharedDir() string { return filepath.Join(root(), "shared") }

func readLines(path, sep string) (keys []string, values map[string]string) {
	values = map[string]string{}
	b, err := os.ReadFile(path)
	if err != nil {
		return
	}
	for _, line := range strings.Split(strings.ReplaceAll(string(b), "\r", ""), "\n") {
		k, v, ok := strings.Cut(line, sep)
		if !ok || strings.HasPrefix(line, "#") {
			continue
		}
		if _, seen := values[k]; !seen {
			keys = append(keys, k)
		}
		values[k] = v
	}
	return
}

// overlay writes the settings of from over those in to; keep says which of them count.
func overlay(from, to, sep string, keep func(string) bool) error {
	keys, values := readLines(to, sep)
	newKeys, newValues := readLines(from, sep)
	if len(newKeys) == 0 {
		return nil
	}
	for _, k := range newKeys {
		if !keep(k) {
			continue
		}
		if _, have := values[k]; !have {
			keys = append(keys, k)
		}
		values[k] = newValues[k]
	}
	// the game wants its version before anything it may have to convert
	if i := slices.Index(keys, "version"); i > 0 {
		keys = slices.Insert(slices.Delete(keys, i, i+1), 0, "version")
	}
	var out strings.Builder
	for _, k := range keys {
		out.WriteString(k + sep + values[k] + "\n")
	}
	os.MkdirAll(filepath.Dir(to), 0o755)
	return os.WriteFile(to, []byte(out.String()), 0o644)
}

func copyFile(from, to string) {
	if b, err := os.ReadFile(from); err == nil {
		os.MkdirAll(filepath.Dir(to), 0o755)
		os.WriteFile(to, b, 0o644)
	}
}

// collect takes what the player changed while playing in a folder.
func collect(dir string) {
	for _, f := range sharedLines {
		overlay(filepath.Join(dir, f.file), filepath.Join(sharedDir(), f.file), f.sep, func(k string) bool { return true })
	}
	for _, f := range sharedWhole {
		copyFile(filepath.Join(dir, f), filepath.Join(sharedDir(), f))
	}
}

// hand gives the player's settings to the folder about to be played.
func hand(dir string) {
	for _, f := range sharedLines {
		from, to := filepath.Join(sharedDir(), f.file), filepath.Join(dir, f.file)
		fresh := !exists(to)
		overlay(from, to, f.sep, func(k string) bool { return !ownSettings[k] || fresh && k == "version" })
	}
	for _, f := range sharedWhole {
		copyFile(filepath.Join(sharedDir(), f), filepath.Join(dir, f))
	}
}

// lastPlayedIn finds the folder whose settings were saved most recently.
func lastPlayedIn() (best string) {
	var newest int64
	dirs, _ := filepath.Glob(filepath.Join(root(), "profiles", "*"))
	for _, dir := range append(dirs, filepath.Join(root(), "game")) {
		if i, err := os.Stat(filepath.Join(dir, "options.txt")); err == nil && i.ModTime().UnixNano() > newest {
			best, newest = dir, i.ModTime().UnixNano()
		}
	}
	return
}

// share runs before every start. Games before 1.13 name their keys differently, so they keep to themselves.
func share(dir, released string) {
	if released < "2018-07" {
		return
	}
	note := filepath.Join(sharedDir(), "last.txt")
	last := ""
	if b, err := os.ReadFile(note); err == nil && filepath.IsLocal(string(b)) {
		last = filepath.Join(root(), string(b))
	} else {
		last = lastPlayedIn()
	}
	if last != "" {
		collect(last)
	}
	hand(dir)
	if rel, err := filepath.Rel(root(), dir); err == nil {
		os.MkdirAll(sharedDir(), 0o755)
		os.WriteFile(note, []byte(rel), 0o644)
	}
}
