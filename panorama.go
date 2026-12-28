// Minecraft's title screen background, read from the player's own game files.
package main

import (
	"archive/zip"
	"io"
	"os"
	"path/filepath"
	"slices"
	"strconv"
)

// panoramaFace returns one of the six pictures (0-5) from the newest game that
// has all of them, or nil.
func panoramaFace(face int) []byte {
	if face < 0 || face > 5 {
		return nil
	}
	jars, _ := filepath.Glob(filepath.Join(root(), "versions", "*", "*.jar"))
	age := func(p string) int64 {
		if i, err := os.Stat(p); err == nil {
			return i.ModTime().UnixNano()
		}
		return 0
	}
	slices.SortFunc(jars, func(a, b string) int { return int(min(max(age(b)-age(a), -1), 1)) })
	for _, jar := range jars {
		if b := faceIn(jar, face); b != nil {
			return b
		}
	}
	return nil
}

func faceIn(jar string, face int) []byte {
	z, err := zip.OpenReader(jar)
	if err != nil {
		return nil
	}
	defer z.Close()
	const limit = 8 << 20
	var want *zip.File
	found := 0
	for _, f := range z.File {
		for i := range 6 {
			if f.Name == "assets/minecraft/textures/gui/title/background/panorama_"+strconv.Itoa(i)+".png" && f.UncompressedSize64 <= limit {
				found++
				if i == face {
					want = f
				}
			}
		}
	}
	if found != 6 {
		return nil
	}
	r, err := want.Open()
	if err != nil {
		return nil
	}
	defer r.Close()
	b, err := io.ReadAll(io.LimitReader(r, limit))
	if err != nil {
		return nil
	}
	return b
}
