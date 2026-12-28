package main

import (
	"encoding/json"
	"net/http"
	"os"
	"os/exec"
	"runtime"
	"time"
)

// build goes up by one with every published version.
const build = 1

const updates = "https://raw.githubusercontent.com/YAZAN1617code/violet-launcher/main/"

// selfUpdate replaces this program with a newer one and reports whether it started it.
// Any problem just leaves the current version running.
func selfUpdate() bool {
	if runtime.GOOS != "windows" {
		return false
	}
	self, err := os.Executable()
	if err != nil {
		return false
	}
	os.Remove(self + ".old")
	quick := &http.Client{Timeout: 5 * time.Second}
	res, err := quick.Get(updates + "version.json")
	if err != nil {
		return false
	}
	defer res.Body.Close()
	var v struct {
		Build int
		SHA1  string
	}
	if res.StatusCode != 200 || json.NewDecoder(res.Body).Decode(&v) != nil || v.Build <= build || len(v.SHA1) != 40 {
		return false
	}
	if fetch(updates+"VioletLauncher.exe?v="+v.SHA1, self+".new", v.SHA1) != nil {
		return false
	}
	if os.Rename(self, self+".old") != nil {
		return false
	}
	if os.Rename(self+".new", self) != nil || exec.Command(self).Start() != nil {
		os.Rename(self+".old", self)
		return false
	}
	return true
}
