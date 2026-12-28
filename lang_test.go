package main

import (
	"strings"
	"testing"
)

func TestTranslations(t *testing.T) {
	keys := langLines("en.keys")
	list, _ := langFiles.ReadDir("lang")
	if len(list) != 21 {
		t.Fatal(len(list))
	}
	for _, f := range list {
		if n := len(langLines(f.Name())); strings.HasSuffix(f.Name(), ".txt") && n != len(keys) {
			t.Error(f.Name(), n, "lines, want", len(keys))
		}
	}
}
