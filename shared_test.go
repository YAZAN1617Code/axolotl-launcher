package main

import (
	"os"
	"path/filepath"
	"strings"
	"testing"
)

func TestSettingsFollowThePlayer(t *testing.T) {
	t.Setenv("XDG_CONFIG_HOME", t.TempDir())
	t.Setenv("AppData", t.TempDir())
	a, b := filepath.Join(root(), "profiles", "a"), filepath.Join(root(), "profiles", "b")
	write := func(path, text string) {
		os.MkdirAll(filepath.Dir(path), 0o755)
		os.WriteFile(path, []byte(text), 0o644)
	}
	read := func(path string) string { x, _ := os.ReadFile(path); return string(x) }
	write(filepath.Join(a, "options.txt"), "version:4000\nfov:0.5\nkey_key.jump:key.keyboard.space\nresourcePacks:[\"x\"]\n")
	write(filepath.Join(a, "config", "axolotl.properties"), "#c\nfps.on=false\n")
	share(a, "2025-01")
	// a new profile gets everything
	share(b, "2025-01")
	got := read(filepath.Join(b, "options.txt"))
	if !strings.HasPrefix(got, "version:4000\n") || !strings.Contains(got, "key_key.jump:key.keyboard.space") || strings.Contains(got, "resourcePacks") {
		t.Fatal(got)
	}
	if !strings.Contains(read(filepath.Join(b, "config", "axolotl.properties")), "fps.on=false") {
		t.Fatal("client choices were not shared")
	}
	// a change made in the second reaches the first, which keeps its own version and packs
	write(filepath.Join(b, "options.txt"), "version:3000\nfov:0.9\nkey_key.jump:key.keyboard.j\n")
	share(a, "2025-01")
	got = read(filepath.Join(a, "options.txt"))
	for _, want := range []string{"version:4000", "fov:0.9", "key.keyboard.j", "resourcePacks"} {
		if !strings.Contains(got, want) {
			t.Fatal(want, "missing in", got)
		}
	}
	// very old games are left alone
	old := filepath.Join(root(), "profiles", "old")
	share(old, "2014-05")
	if exists(filepath.Join(old, "options.txt")) {
		t.Fatal("an old game was given new settings")
	}
}
