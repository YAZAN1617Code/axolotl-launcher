package main

import (
	"bytes"
	"image"
	"image/png"
	"path/filepath"
	"testing"
)

func TestSavedSkins(t *testing.T) {
	t.Setenv("XDG_CONFIG_HOME", t.TempDir())
	var b bytes.Buffer
	png.Encode(&b, image.NewNRGBA(image.Rect(0, 0, 64, 64)))
	if err := saveSkin("../../سكني", b.Bytes()); err != nil {
		t.Fatal(err)
	}
	if s := savedSkins(); len(s) != 1 || s[0].Name != "سكني" {
		t.Fatal(s)
	}
	if filepath.Dir(skinFile(`..\..\x`)) != filepath.Join(root(), "skins") || saveSkin("x", []byte("no")) == nil {
		t.Fatal("unsafe")
	}
}
