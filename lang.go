// Interface translations: one text per line, in the order of lang/en.keys.
package main

import (
	"embed"
	"encoding/json"
	"strings"
)

//go:embed lang
var langFiles embed.FS

func langLines(name string) []string {
	b, _ := langFiles.ReadFile("lang/" + name)
	return strings.Split(strings.TrimSpace(strings.ReplaceAll(string(b), "\r", "")), "\n")
}

func translations() string {
	keys, all := langLines("en.keys"), map[string]map[string]string{}
	list, _ := langFiles.ReadDir("lang")
	for _, f := range list {
		code, ok := strings.CutSuffix(f.Name(), ".txt")
		if !ok {
			continue
		}
		m := map[string]string{}
		for i, line := range langLines(f.Name()) {
			if i < len(keys) {
				m[keys[i]] = line
			}
		}
		all[code] = m
	}
	b, _ := json.Marshal(all) // escapes < > & so it is safe inside <script>
	return string(b)
}
