// Skins the player saved on this computer.
package main

import (
	"bytes"
	"encoding/base64"
	"errors"
	"image/png"
	"os"
	"path/filepath"
	"regexp"
	"strings"
)

var notName = regexp.MustCompile(`[^\p{L}\p{N} _-]+`)

type savedSkin struct{ Name, Data string }

func skinFile(name string) string {
	name = strings.TrimSpace(notName.ReplaceAllString(name, ""))
	if r := []rune(name); len(r) > 40 {
		name = string(r[:40])
	}
	if name == "" {
		name = "skin"
	}
	return filepath.Join(root(), "skins", name+".png")
}

func saveSkin(name string, data []byte) error {
	c, err := png.DecodeConfig(bytes.NewReader(data))
	if err != nil || c.Width != 64 || (c.Height != 64 && c.Height != 32) || len(data) > 200<<10 {
		return errors.New("a skin must be a 64x64 PNG picture")
	}
	path := skinFile(name)
	os.MkdirAll(filepath.Dir(path), 0o700)
	return os.WriteFile(path, data, 0o600)
}

func savedSkins() []savedSkin {
	out := []savedSkin{}
	dir := filepath.Join(root(), "skins")
	list, _ := os.ReadDir(dir)
	for _, f := range list {
		name, ok := strings.CutSuffix(f.Name(), ".png")
		if !ok {
			continue
		}
		if b, err := os.ReadFile(filepath.Join(dir, f.Name())); err == nil && len(b) <= 200<<10 {
			out = append(out, savedSkin{name, "data:image/png;base64," + base64.StdEncoding.EncodeToString(b)})
		}
	}
	return out
}
