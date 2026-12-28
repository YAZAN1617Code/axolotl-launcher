package main

import (
	"crypto/sha1"
	"fmt"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
)

func TestModsAndFabric(t *testing.T) {
	t.Setenv("XDG_CONFIG_HOME", t.TempDir())
	body := []byte("jar")
	sum := fmt.Sprintf("%x", sha1.Sum(body))
	var base string
	s := httptest.NewTLSServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		p := r.URL.Path
		file := func(name, dep string) {
			fmt.Fprintf(w, `[{"files":[{"url":"%s/f/%s","filename":"%s","primary":true,"hashes":{"sha1":"%s"}}],"dependencies":[%s]}]`, base, name, name, sum, dep)
		}
		switch {
		case p == "/project/a/version":
			file("a.jar", `{"project_id":"b","dependency_type":"required"}`)
		case p == "/project/b/version":
			file("b.jar", "")
		case p == "/project/evil/version":
			file("../evil.jar", "")
		case p == "/loader/1.21":
			fmt.Fprint(w, `[{"loader":{"version":"9","stable":true}}]`)
		case p == "/loader/1.21/9/profile/json":
			fmt.Fprintf(w, `{"mainClass":"Knot","libraries":[{"name":"net.x:y:1","url":"%s/m/"}]}`, base)
		case strings.HasSuffix(p, ".sha1"):
			fmt.Fprint(w, sum)
		default:
			w.Write(body)
		}
	}))
	defer s.Close()
	base, client = s.URL, s.Client()
	modrinth, fabricMeta = base, base+"/loader/"
	if err := addProfile("test", "1.21", ""); err != nil {
		t.Fatal(err)
	}
	p, _ := profile(cfg.Profile)
	if err := installMod(p, "a"); err != nil {
		t.Fatal(err)
	}
	if got := files("mod", p.ID); len(got) != 2 {
		t.Fatal("want mod and its dependency, got", got)
	}
	if installMod(p, "evil") == nil {
		t.Fatal("path trick accepted")
	}
	removeFile("mod", p.ID, "a.jar")
	if len(files("mod", p.ID)) != 1 {
		t.Fatal("remove failed")
	}
	fp, todo, cp, err := fabric("1.21", "", t.TempDir())
	if err != nil || fp.MainClass != "Knot" || len(cp) != 1 || fetchAll("x", todo) != nil {
		t.Fatal("fabric failed", err)
	}
}
