package main

import (
	"archive/zip"
	"os"
	"path/filepath"
	"testing"
)

func TestLoaders(t *testing.T) {
	for game, want := range map[string]string{"1.21": "21.0.", "1.21.1": "21.1.", "26.1": "26.1.0.", "26.1.2": "26.1.2."} {
		if neoPrefix(game) != want {
			t.Fatal(game, neoPrefix(game))
		}
	}
	if v := pickNeo([]string{"21.1.1", "21.1.9", "21.1.10-beta", "21.10.1"}, "1.21.1"); v != "21.1.9" {
		t.Fatal(v)
	}
	if libKey("a:b:1") != libKey("a:b:2") || libKey("a:b:1:natives") == libKey("a:b:1") {
		t.Fatal("library keys")
	}
	for _, id := range []string{"forge-1", "../out"} {
		jar := filepath.Join(t.TempDir(), "i.jar")
		f, _ := os.Create(jar)
		z := zip.NewWriter(f)
		w, _ := z.Create("version.json")
		w.Write([]byte(`{"id":"` + id + `","mainClass":"M"}`))
		z.Close()
		f.Close()
		if _, err := profileIn(jar); (err == nil) != (id == "forge-1") {
			t.Fatal(id, err)
		}
	}
}
