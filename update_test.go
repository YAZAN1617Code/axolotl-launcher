package main

import (
	"encoding/json"
	"os"
	"testing"
)

func TestPublishedRelease(t *testing.T) {
	var r release
	b, _ := os.ReadFile("/home/claude/violet-launcher/version.json")
	json.Unmarshal(b, &r)
	exe, _ := os.ReadFile("AxolotlLauncher.exe")
	if !r.signed(publicKey) || !r.matches(exe) {
		t.Fatal("good release rejected")
	}
	bad := r
	bad.Build++
	if bad.signed(publicKey) || r.matches(append(exe, 0)) {
		t.Fatal("tampered release accepted")
	}
	if fetch("http://example.com/x", "x", "") == nil {
		t.Fatal("unsafe download accepted")
	}
}
