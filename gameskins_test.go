package main

import (
	"archive/zip"
	"os"
	"path/filepath"
	"testing"
)

func TestGameSkins(t *testing.T) {
	t.Setenv("XDG_CONFIG_HOME", t.TempDir())
	if len(gameSkins()) != 0 {
		t.Fatal("skins without a game")
	}
	dir := filepath.Join(root(), "versions", "1.21")
	os.MkdirAll(dir, 0o700)
	f, _ := os.Create(filepath.Join(dir, "1.21.jar"))
	z := zip.NewWriter(f)
	for _, n := range []string{"wide/steve", "slim/alex"} {
		w, _ := z.Create("assets/minecraft/textures/entity/player/" + n + ".png")
		w.Write([]byte("png"))
	}
	z.Close()
	f.Close()
	if s := gameSkins(); len(s) != 2 || s[0].Name != "Steve" || s[1].Name != "Alex" {
		t.Fatal(s)
	}
}
