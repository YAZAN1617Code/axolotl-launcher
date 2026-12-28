package main

import (
	"archive/zip"
	"bytes"
	"crypto/sha1"
	"fmt"
	"net/http"
	"net/http/httptest"
	"os"
	"path/filepath"
	"testing"
)

func TestModpack(t *testing.T) {
	t.Setenv("XDG_CONFIG_HOME", t.TempDir())
	var base, override string
	build := func() []byte {
		var b bytes.Buffer
		z := zip.NewWriter(&b)
		w, _ := z.Create("modrinth.index.json")
		fmt.Fprintf(w, `{"dependencies":{"minecraft":"1.21","fabric-loader":"9"},"files":[{"path":"mods/a.jar","hashes":{"sha1":"%x"},"downloads":["%s/a"]}]}`, sha1.Sum([]byte("jar")), base)
		w, _ = z.Create(override)
		w.Write([]byte("cfg"))
		z.Close()
		return b.Bytes()
	}
	var pack []byte
	s := httptest.NewTLSServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		switch r.URL.Path {
		case "/project/p/version":
			fmt.Fprintf(w, `[{"files":[{"url":"%s/pack","filename":"p.mrpack","hashes":{"sha1":"%x"}}]}]`, base, sha1.Sum(pack))
		case "/pack":
			w.Write(pack)
		default:
			w.Write([]byte("jar"))
		}
	}))
	defer s.Close()
	base, client, modrinth = s.URL, s.Client(), s.URL

	override = "overrides/config/x.txt"
	pack = build()
	if err := installPack("1.21", "p", "Pack"); err != nil {
		t.Fatal(err)
	}
	dir := gameDir(cfg.Profile)
	if !exists(filepath.Join(dir, "mods", "a.jar")) || !exists(filepath.Join(dir, "config", "x.txt")) {
		t.Fatal("pack files missing")
	}
	override = "overrides/../../../escape.txt"
	pack = build()
	if installPack("1.21", "p", "Bad") == nil {
		t.Fatal("path trick accepted")
	}
	if _, err := os.Stat(filepath.Join(root(), "escape.txt")); err == nil {
		t.Fatal("escaped")
	}
}
