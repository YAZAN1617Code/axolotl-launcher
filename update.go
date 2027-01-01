package main

import (
	"crypto/ed25519"
	"crypto/sha256"
	"encoding/base64"
	"encoding/hex"
	"encoding/json"
	"fmt"
	"io"
	"net/http"
	"os"
	"runtime"
	"time"
)

// build goes up by one with every published version.
const build = 46

const updates = "https://raw.githubusercontent.com/YAZAN1617Code/axolotl-launcher/main/"

type release struct {
	Build                   int
	SHA1, SHA256, Signature string
}

// signed accepts a release only if it was signed with the private key, which is not on GitHub.
func (r release) signed(key string) bool {
	k, err1 := base64.StdEncoding.DecodeString(key)
	sig, err2 := base64.StdEncoding.DecodeString(r.Signature)
	return err1 == nil && err2 == nil && len(k) == ed25519.PublicKeySize &&
		ed25519.Verify(k, []byte(fmt.Sprintf("violet:%d:%s", r.Build, r.SHA256)), sig)
}

func (r release) matches(data []byte) bool {
	sum := sha256.Sum256(data)
	return hex.EncodeToString(sum[:]) == r.SHA256
}

// selfUpdate puts a newer program in the place of this one and reports whether it
// did; the new one runs from the next start. It works beside the open window, so
// opening never waits for it. Any problem just leaves the current version.
func selfUpdate() bool {
	if runtime.GOOS != "windows" {
		return false
	}
	self, err := os.Executable()
	if err != nil {
		return false
	}
	os.Remove(self + ".old")
	quick := &http.Client{Timeout: 15 * time.Second, CheckRedirect: httpsOnly}
	res, err := quick.Get(updates + "version.json")
	if err != nil {
		return false
	}
	defer res.Body.Close()
	var v release
	if res.StatusCode != 200 || json.NewDecoder(res.Body).Decode(&v) != nil || v.Build <= build || !v.signed(publicKey) {
		return false
	}
	exe, err := client.Get(updates + "AxolotlLauncher.exe?v=" + v.SHA256)
	if err != nil {
		return false
	}
	defer exe.Body.Close()
	data, err := io.ReadAll(io.LimitReader(exe.Body, 50<<20))
	if err != nil || exe.StatusCode != 200 || !v.matches(data) || os.WriteFile(self+".new", data, 0o755) != nil {
		return false
	}
	if os.Rename(self, self+".old") != nil {
		return false
	}
	if os.Rename(self+".new", self) != nil {
		os.Rename(self+".old", self)
		return false
	}
	return true
}
