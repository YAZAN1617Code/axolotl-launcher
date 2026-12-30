package main

import (
	"archive/zip"
	"path/filepath"
	"reflect"
	"testing"
)

func TestClientExtras(t *testing.T) {
	t.Setenv("XDG_CONFIG_HOME", t.TempDir())
	p, err := bedrockPack()
	if err != nil {
		t.Fatal(err)
	}
	z, err := zip.OpenReader(p)
	if err != nil || len(z.File) != 3 {
		t.Fatal("bad pack", err)
	}
	z.Close()
	for _, bad := range []string{"", "a b", "--x", "x.com:99999999", "a;calc"} {
		if addServer("x", bad) == nil {
			t.Fatal("accepted", bad)
		}
	}
	if !reflect.DeepEqual(joinArgs("a.com", "2020-01"), []string{"--server", "a.com", "--port", "25565"}) {
		t.Fatal("join args")
	}
}

func TestManagedProfiles(t *testing.T) {
	t.Setenv("XDG_CONFIG_HOME", t.TempDir())
	a, x := managedProfile(true, false)
	b, y := managedProfile(false, true)
	c, z := managedProfile(true, true)
	if a == b || b == c || a == c || len(x) != 0 || len(y) != len(boostMods) || len(z) != len(y) {
		t.Fatal("profiles mixed up")
	}
	cfg.Profiles = []Profile{{ID: "abc", Version: "1.21.11", Client: true}}
	defer func() { cfg.Profiles = nil }()
	if err := addOwnClient("abc", "", "1.21.11"); err != nil {
		t.Fatal(err)
	}
	z2, err := zip.OpenReader(filepath.Join(gameDir("abc"), "mods", "axolotl-client.jar"))
	if err != nil {
		t.Fatal(err)
	}
	z2.Close()
}
