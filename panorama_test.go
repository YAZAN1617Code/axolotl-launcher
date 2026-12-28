package main

import (
	"archive/zip"
	"os"
	"path/filepath"
	"strconv"
	"testing"
)

func TestPanorama(t *testing.T) {
	t.Setenv("XDG_CONFIG_HOME", t.TempDir())
	if panoramaFace(0) != nil {
		t.Fatal("picture without a game")
	}
	dir := filepath.Join(root(), "versions", "1.21")
	os.MkdirAll(dir, 0o700)
	f, _ := os.Create(filepath.Join(dir, "1.21.jar"))
	z := zip.NewWriter(f)
	for i := range 6 {
		w, _ := z.Create("assets/minecraft/textures/gui/title/background/panorama_" + strconv.Itoa(i) + ".png")
		w.Write([]byte(strconv.Itoa(i)))
	}
	z.Close()
	f.Close()
	if string(panoramaFace(4)) != "4" || panoramaFace(6) != nil {
		t.Fatal("wrong face")
	}
}
