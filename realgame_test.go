package main

import (
	"fmt"
	"os"
	"path/filepath"
	"strings"
	"testing"
	"time"
)

// TestRealGame installs a loader the way the launcher does, starts the real
// game with the client and lets the client check itself. Only the build machine
// runs it, with AX_VERSION and AX_KIND set.
func TestRealGame(t *testing.T) {
	version, kind := os.Getenv("AX_VERSION"), os.Getenv("AX_KIND")
	if version == "" {
		t.Skip("only on the build machine")
	}
	osName, javaOverride = "linux", os.Getenv("AX_JAVA")
	cfg.RAM = 3
	cfg.Profiles = []Profile{{ID: "check", Version: version, Kind: kind}}
	jar, err := os.ReadFile(os.Getenv("AX_CLIENT"))
	if err != nil {
		t.Fatal(err)
	}
	dir := gameDir("check")
	os.MkdirAll(filepath.Join(dir, "mods"), 0o755)
	os.WriteFile(filepath.Join(dir, "mods", "axolotl-client.jar"), jar, 0o644)
	os.WriteFile(filepath.Join(dir, "options.txt"), []byte("onboardAccessibility:false\n"), 0o644)
	if os.Getenv("AX_REPLAY") != "" {
		t.Log("AXOLOTL replay mods skipped:", addReplay(cfg.Profiles[0]))
	}
	t.Log("AXOLOTL capes mod skipped:", fitCapes(cfg.Profiles[0], capesWorks(kind, version)))
	t.Log("AXOLOTL extra mods skipped:", fitExtras(cfg.Profiles[0], true))
	var missed []string
	for _, name := range boostMods {
		if err := addClientMod(cfg.Profiles[0], name); err != nil {
			missed = append(missed, name)
		}
	}
	t.Log("AXOLOTL boost mods skipped:", missed)
	os.Setenv("AXOLOTL_CHECK", "1")
	// with other people's mods in, only our own hooks are judged
	if true {
		os.Setenv("AXOLOTL_CHECK", "replay")
	}
	// a loader that stops at an error window would wait forever: show what it said
	stuck := time.AfterFunc(6*time.Minute, func() {
		log, _ := os.ReadFile(filepath.Join(root(), "last-game-log.txt"))
		for _, line := range strings.Split(string(log), "\n") {
			if strings.Contains(line, "rror") || strings.Contains(line, "Exception") || strings.Contains(line, "Caused by") || strings.Contains(line, "requires") {
				fmt.Println("Exception:", line[:min(len(line), 340)])
			}
		}
		fmt.Println("Exception: stuck, log ends:", string(log[max(0, len(log)-1200):]))
		os.Exit(1)
	})
	defer stuck.Stop()
	err = play(version, "check", "", nil)
	log, _ := os.ReadFile(filepath.Join(root(), "last-game-log.txt"))
	for _, line := range strings.Split(string(log), "\n") {
		if strings.Contains(line, "AXOLOTL") || strings.Contains(line, "apply failed") || strings.Contains(line, "Caused by") ||
			strings.Contains(line, "Injection") || strings.Contains(line, "Exception:") || strings.Contains(line, "/FATAL") {
			t.Log(line[:min(len(line), 400)])
		}
	}
	if err != nil {
		t.Log(err)
		if b, e := os.ReadFile(filepath.Join(root(), "installer-log.txt")); e == nil {
			t.Log(string(b[max(0, len(b)-1500):]))
		}
	}
	// the last two pictures the client took: its main menu, then the HUD being arranged
	if to := os.Getenv("AX_SHOT"); to != "" {
		if shots, _ := filepath.Glob(filepath.Join(dir, "screenshots", "*.png")); len(shots) > 1 {
			names := []string{to, strings.TrimSuffix(to, ".png") + "-hud.png"}
			// with a world to look at, the last picture is of that
			if os.Getenv("AXOLOTL_WORLD") != "" && len(shots) > 2 {
				names = append(names, strings.TrimSuffix(to, ".png")+"-world.png")
			}
			for i, name := range names {
				b, _ := os.ReadFile(shots[len(shots)-len(names)+i])
				os.WriteFile(name, b, 0o644)
			}
		}
	}
	if !strings.Contains(string(log), "AXOLOTL CHECK PASSED") {
		t.Log(string(log[max(0, len(log)-2500):]))
		t.Fatal("the client did not pass in the real game")
	}
}
