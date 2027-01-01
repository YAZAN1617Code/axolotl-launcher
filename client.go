// The optional Axolotl Client (Java mods, a small Bedrock pack) and the server list.
package main

import (
	"archive/zip"
	"bytes"
	"embed"
	"errors"
	"image"
	"image/color"
	"image/png"
	"os"
	"path/filepath"
	"regexp"
	"slices"
	"strings"
)

// The Axolotl Client is our own mod (source in mod/), built once for every game version it supports.
//
//go:embed clients
var clientJars embed.FS

// clientJar returns the client made for a loader and game version, if there is one.
// Quilt runs the Fabric client; "" is Fabric.
func clientJar(kind, version string) ([]byte, error) {
	if !plainVersion.MatchString(version) {
		return nil, errors.New("the client does not support this version")
	}
	switch kind {
	case "", "quilt":
		return clientJars.ReadFile("clients/" + version + ".jar")
	case "forge", "neoforge":
		return clientJars.ReadFile("clients/" + kind + "/" + version + ".jar")
	}
	return nil, errors.New("the client does not support this loader")
}

func hasClient(version string) bool {
	_, err := clientJar("", version)
	return err == nil
}

var plainVersion = regexp.MustCompile(`^[0-9]+(\.[0-9]+){1,2}$`)

// addClientMod installs one mod with what it needs, and undoes it all if something is missing.
func addClientMod(p Profile, name string) error {
	dir := gameDir(p.ID)
	before := installed(dir)
	err := installMod(p, name)
	if err != nil {
		for id, file := range installed(dir) {
			if before[id] == "" {
				removeFile("mod", p.ID, file)
			}
		}
	}
	return err
}

// boostMods raise frame rates; krypton tidies up the game's network code.
var boostMods = []string{"sodium", "lithium", "ferrite-core", "entityculling", "immediatelyfast", "krypton"}

func managedProfile(client, boost bool) (name string, mods []string) {
	switch {
	case client && boost:
		return "Axolotl + Boost", boostMods
	case boost:
		return "Axolotl Boost", boostMods
	}
	return "Axolotl", nil
}

// violetClient finds or makes the launcher's own profile for a version and
// fills it with the client and boost mods.
func violetClient(version string, client, boost, replay, capes bool) (string, []string, error) {
	name, mods := managedProfile(client, boost)
	if replay {
		name += " + Replay"
	}
	mu.Lock()
	i := slices.IndexFunc(cfg.Profiles, func(p Profile) bool { return p.Client && p.Version == version && p.Name == name })
	var p Profile
	if i >= 0 {
		p = cfg.Profiles[i]
	}
	mu.Unlock()
	if i < 0 {
		var loaders []struct{}
		if err := getJSON(fabricMeta+version, &loaders); err != nil || len(loaders) == 0 {
			return "", nil, errors.New("the client and boost need a version that Fabric supports, turn them off in Settings")
		}
		p = Profile{ID: newID(), Name: name, Version: version, Client: true}
		mu.Lock()
		cfg.Profiles = append(cfg.Profiles, p)
		mu.Unlock()
		save()
	}
	if client {
		if err := addOwnClient(p.ID, "", version); err != nil {
			return "", nil, err
		}
	}
	var skipped []string
	for _, name := range mods {
		if err := addClientMod(p, name); err != nil {
			skipped = append(skipped, name)
		}
	}
	if replay {
		skipped = append(skipped, addReplay(p)...)
	}
	skipped = append(skipped, fitCapes(p, capes)...)
	if client {
		skipped = append(skipped, fitExtras(p, true)...)
	}
	return p.ID, skipped, nil
}

// replayMods are other people's mods, downloaded from Modrinth: Flashback records
// and replays, and the last one lets it record the cosmetics of Essential.
var replayMods = []string{"flashback", "fabric-api", "essential", "flashback-essentials-compatibility"}

// addReplay installs them in order. Each needs the ones before it, and a mod
// whose needs are missing stops the game from starting, so it ends at a failure.
func addReplay(p Profile) []string {
	for i, name := range replayMods {
		if err := addClientMod(p, name); err != nil {
			return replayMods[i:]
		}
	}
	return nil
}

// capesMod is MinecraftCapes, someone else's mod, downloaded from Modrinth. It
// shows the capes people have put on minecraftcapes.net.
const capesMod = "minecraftcapes"

// capesWorks says where MinecraftCapes starts without breaking the game. Its
// Forge builds before 1.21.10 crash it, and so does its NeoForge build for 1.21.
func capesWorks(kind, version string) bool {
	switch kind {
	case "forge":
		return version == "1.21.10" || version == "1.21.11"
	case "neoforge":
		return version != "1.21" && strings.HasPrefix(version, "1.21")
	}
	return version == "1.21" || strings.HasPrefix(version, "1.21.")
}

// fitCapes puts MinecraftCapes into a profile, or takes out the copy put there
// here when it is not wanted. It names the mod when that one could not be added.
func fitCapes(p Profile, want bool) []string {
	if want {
		if err := addClientMod(p, capesMod); err != nil {
			return []string{capesMod}
		}
	} else if file := installed(gameDir(p.ID))[capesMod]; file != "" {
		removeFile("mod", p.ID, file)
	}
	return nil
}

// extraMods are mods by other people that come with the client: food values on
// the hunger bar, a tidier F3 screen and a look inside shulker boxes.
var extraMods = []string{"appleskin", "betterf3", "shulkerboxtooltip"}

// fitExtras puts them into a profile, or takes out the copies put there here. It
// names the ones that could not be added.
func fitExtras(p Profile, want bool) (missed []string) {
	for _, name := range extraMods {
		if want {
			if err := addClientMod(p, name); err != nil {
				missed = append(missed, name)
			}
		} else if file := installed(gameDir(p.ID))[name]; file != "" {
			removeFile("mod", p.ID, file)
		}
	}
	return missed
}

// fitClient puts the client into a profile, or takes it out when it is not wanted.
func fitClient(id, kind, version string, want bool) error {
	if _, err := clientJar(kind, version); want && err == nil {
		return addOwnClient(id, kind, version)
	}
	err := os.Remove(filepath.Join(gameDir(id), "mods", "axolotl-client.jar"))
	if errors.Is(err, os.ErrNotExist) {
		return nil
	}
	return err
}

// addOwnClient writes the current Axolotl Client into a profile's mods folder.
func addOwnClient(id, kind, version string) error {
	jar, err := clientJar(kind, version)
	if err != nil {
		return err
	}
	dir := filepath.Join(gameDir(id), "mods")
	if err := os.MkdirAll(dir, 0o700); err != nil {
		return err
	}
	return os.WriteFile(filepath.Join(dir, "axolotl-client.jar"), jar, 0o644)
}

// bedrockPack writes a resource pack with a violet crosshair, which Bedrock imports when opened.
func bedrockPack() (string, error) {
	img := image.NewNRGBA(image.Rect(0, 0, 16, 16))
	violet := color.NRGBA{192, 132, 252, 255}
	for i := 3; i < 13; i++ {
		if i < 7 || i > 8 {
			for _, w := range []int{7, 8} {
				img.Set(i, w, violet)
				img.Set(w, i, violet)
			}
		}
	}
	var icon bytes.Buffer
	png.Encode(&icon, img)
	manifest := `{"format_version":2,"header":{"name":"Axolotl Client","description":"Purple crosshair","uuid":"6f1c1f0e-9a2b-4c55-9b7e-2f0a51c9d101","version":[1,0,0],"min_engine_version":[1,20,0]},"modules":[{"type":"resources","uuid":"6f1c1f0e-9a2b-4c55-9b7e-2f0a51c9d102","version":[1,0,0]}]}`
	var out bytes.Buffer
	z := zip.NewWriter(&out)
	for name, data := range map[string][]byte{"manifest.json": []byte(manifest), "pack_icon.png": icon.Bytes(), "textures/ui/cross_hair.png": icon.Bytes()} {
		w, err := z.Create(name)
		if err != nil {
			return "", err
		}
		w.Write(data)
	}
	if err := z.Close(); err != nil {
		return "", err
	}
	path := filepath.Join(root(), "VioletClient.mcpack")
	os.MkdirAll(root(), 0o700)
	return path, os.WriteFile(path, out.Bytes(), 0o644)
}

// playBedrock opens Bedrock, importing the client pack the first time if the player wants it.
func playBedrock() {
	mu.Lock()
	want := cfg.Client
	mu.Unlock()
	done := filepath.Join(root(), "bedrock-pack-added")
	if want && !exists(done) {
		if path, err := bedrockPack(); err == nil {
			browse(path)
			os.WriteFile(done, nil, 0o600)
			say("Turn the pack on in Bedrock: Settings, Global Resources", 0)
			return
		}
	}
	browse("minecraft://")
}

type Server struct{ Name, Address string }

var address = regexp.MustCompile(`^[A-Za-z0-9][A-Za-z0-9.-]{0,252}(:[0-9]{1,5})?$`)

func addServer(name, addr string) error {
	name, addr = strings.TrimSpace(name), strings.TrimSpace(addr)
	if !address.MatchString(addr) {
		return errors.New("that server address is not valid")
	}
	if name == "" {
		name = addr
	}
	mu.Lock()
	cfg.Servers = append(cfg.Servers, Server{name, addr})
	mu.Unlock()
	save()
	return nil
}

func removeServer(addr string) {
	mu.Lock()
	cfg.Servers = slices.DeleteFunc(cfg.Servers, func(s Server) bool { return s.Address == addr })
	mu.Unlock()
	save()
}

// joinArgs tells the game to connect straight to a server.
func joinArgs(addr, released string) []string {
	if released >= "2023-06" {
		return []string{"--quickPlayMultiplayer", addr}
	}
	host, port, found := strings.Cut(addr, ":")
	if !found {
		port = "25565"
	}
	return []string{"--server", host, "--port", port}
}
