// The normal Minecraft skins (Steve, Alex, ...), read from the player's own
// downloaded game files. The launcher does not ship Mojang's pictures.
package main

import (
	"archive/zip"
	"encoding/base64"
	"io"
	"os"
	"path/filepath"
	"slices"
	"strings"
)

var gameSkinNames = []string{"Steve", "Alex", "Ari", "Efe", "Kai", "Makena", "Noor", "Sunny", "Zuri"}

func gameSkins() []savedSkin {
	jars, _ := filepath.Glob(filepath.Join(root(), "versions", "*", "*.jar"))
	age := func(p string) int64 {
		if i, err := os.Stat(p); err == nil {
			return i.ModTime().UnixNano()
		}
		return 0
	}
	slices.SortFunc(jars, func(a, b string) int { return int(min(max(age(b)-age(a), -1), 1)) })
	best := []savedSkin{}
	for _, jar := range jars {
		if found := skinsIn(jar); len(found) > len(best) {
			best = found
		}
		if len(best) == len(gameSkinNames) {
			break
		}
	}
	return best
}

func skinsIn(jar string) []savedSkin {
	z, err := zip.OpenReader(jar)
	if err != nil {
		return nil
	}
	defer z.Close()
	files := map[string]*zip.File{}
	for _, f := range z.File {
		files[f.Name] = f
	}
	var out []savedSkin
	const dir = "assets/minecraft/textures/entity/"
	for _, name := range gameSkinNames {
		file, model := strings.ToLower(name), "wide"
		if name == "Alex" {
			model = "slim"
		}
		f := files[dir+"player/"+model+"/"+file+".png"]
		if f == nil {
			f = files[dir+file+".png"] // older versions
		}
		if f == nil || f.UncompressedSize64 > 200<<10 {
			continue
		}
		r, err := f.Open()
		if err != nil {
			continue
		}
		b, err := io.ReadAll(io.LimitReader(r, 200<<10))
		r.Close()
		if err == nil {
			out = append(out, savedSkin{name, "data:image/png;base64," + base64.StdEncoding.EncodeToString(b)})
		}
	}
	return out
}
