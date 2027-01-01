// Axolotl Launcher: a small Minecraft: Java Edition launcher for Windows.
package main

import (
	"crypto/rand"
	_ "embed"
	"encoding/hex"
	"encoding/json"
	"fmt"
	"io"
	"net"
	"net/http"
	"os"
	"os/exec"
	"path/filepath"
	"runtime"
	"slices"
	"strconv"
	"strings"
	"sync"
	"time"
)

//go:embed ui.html
var page string

//go:embed icon.png
var icon []byte

//go:embed logo.png
var logo []byte

//go:embed font.ttf
var font []byte

var assets = map[string]int64{"background": 10 << 20, "music": 20 << 20}

type Account struct{ ID, Name, Refresh string }

type Config struct {
	ClientID, Version string
	Account           string
	Prefs             string
	Accounts          []Account
	Profile           string
	Profiles          []Profile
	Servers           []Server
	Client            bool
	Boost             bool
	// add Flashback and what goes with it
	Replay     bool
	NoCapes    bool // MinecraftCapes is added unless the player turns it off
	RAM        int
	Fullscreen bool
}

var (
	mu      sync.Mutex
	cfg     = Config{RAM: 2, Servers: []Server{{"Hypixel", "mc.hypixel.net"}}}
	session *Session
	status  = "Ready"
	// a newer version is in place and waits for the next start
	updated     bool
	progress    float64
	busy        bool
	redirectURL string
	lastSeen    = time.Now()
)

func root() string {
	d, err := os.UserConfigDir()
	if err != nil {
		d = "."
	}
	return filepath.Join(d, "VioletLauncher")
}

func save() {
	mu.Lock()
	c := cfg
	mu.Unlock()
	c.Accounts = slices.Clone(c.Accounts)
	for i := range c.Accounts {
		c.Accounts[i].Refresh = protect(c.Accounts[i].Refresh)
	}
	b, _ := json.Marshal(c)
	os.MkdirAll(root(), 0o700)
	os.WriteFile(filepath.Join(root(), "settings.json"), b, 0o600)
}

func say(s string, p float64) {
	mu.Lock()
	status, progress = s, p
	mu.Unlock()
}

// job runs one long task at a time and shows any error in the window.
func job(f func() error) {
	mu.Lock()
	if busy {
		mu.Unlock()
		return
	}
	busy = true
	mu.Unlock()
	go func() {
		err := f()
		mu.Lock()
		busy = false
		if err != nil {
			status, progress = "Problem: "+err.Error(), 0
		}
		mu.Unlock()
	}()
}

func open(url string) {
	if runtime.GOOS != "windows" {
		fmt.Println(url)
		return
	}
	for _, base := range []string{os.Getenv("ProgramFiles(x86)"), os.Getenv("ProgramFiles")} {
		edge := filepath.Join(base, "Microsoft", "Edge", "Application", "msedge.exe")
		if _, err := os.Stat(edge); err == nil {
			if exec.Command(edge, "--app="+url, "--window-size=1100,700", "--autoplay-policy=no-user-gesture-required").Start() == nil {
				return
			}
		}
	}
	exec.Command("rundll32", "url.dll,FileProtocolHandler", url).Start()
}

// browse uses the normal browser, where the player may already be signed in to Microsoft.
func browse(url string) {
	if runtime.GOOS != "windows" {
		fmt.Println(url)
		return
	}
	exec.Command("rundll32", "url.dll,FileProtocolHandler", url).Start()
}

func main() {
	go func() {
		if selfUpdate() {
			mu.Lock()
			updated = true
			mu.Unlock()
		}
	}()
	if b, err := os.ReadFile(filepath.Join(root(), "settings.json")); err == nil {
		json.Unmarshal(b, &cfg)
		for i := range cfg.Accounts {
			cfg.Accounts[i].Refresh = unprotect(cfg.Accounts[i].Refresh)
		}
	}
	k := make([]byte, 16)
	rand.Read(k)
	key := hex.EncodeToString(k)
	l, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		return
	}
	host := l.Addr().String()
	_, port, _ := net.SplitHostPort(host)
	redirectURL = "http://localhost:" + port

	h := func(w http.ResponseWriter, r *http.Request) {
		if r.Host == "localhost:"+port && r.URL.Path == "/" {
			q := r.URL.Query()
			mu.Lock()
			ok := loginState != "" && q.Get("state") == loginState
			if ok {
				loginState = ""
			}
			mu.Unlock()
			if !ok {
				http.Error(w, "forbidden", 403)
				return
			}
			callback <- q
			w.Header().Set("Content-Type", "text/html; charset=utf-8")
			fmt.Fprint(w, "<h2>Done. Close this tab and go back to Axolotl Launcher.</h2>")
			return
		}
		if r.Host != host {
			http.Error(w, "forbidden", 403)
			return
		}
		if r.URL.Path == "/" {
			if r.URL.Query().Get("k") != key {
				http.Error(w, "forbidden", 403)
				return
			}
			w.Header().Set("Content-Security-Policy", "default-src 'none'; img-src 'self' data: blob: https://cdn.modrinth.com https://textures.minecraft.net; font-src 'self'; media-src 'self' blob:; style-src 'unsafe-inline'; script-src 'unsafe-inline'; connect-src 'self' data:; frame-ancestors 'none'")
			w.Header().Set("Referrer-Policy", "no-referrer")
			w.Header().Set("Content-Type", "text/html; charset=utf-8")
			fmt.Fprint(w, strings.ReplaceAll(strings.Replace(page, "__LANGS__", translations(), 1), "__KEY__", key))
			return
		}
		if n, ok := strings.CutPrefix(r.URL.Path, "/panorama/"); ok && r.URL.Query().Get("k") == key {
			face, err := strconv.Atoi(n)
			if b := panoramaFace(face); err == nil && b != nil {
				w.Header().Set("Content-Type", "image/png")
				w.Write(b)
			} else {
				http.NotFound(w, r)
			}
			return
		}
		if name, ok := strings.CutPrefix(r.URL.Path, "/asset/"); ok && r.URL.Query().Get("k") == key && assets[name] > 0 {
			http.ServeFile(w, r, filepath.Join(root(), name))
			return
		}
		if (r.URL.Path == "/api/face" || r.URL.Path == "/api/playerskin") && r.URL.Query().Get("k") == key {
			id := r.URL.Query().Get("id")
			if r.URL.Path == "/api/face" {
				mu.Lock()
				id = cfg.Account
				mu.Unlock()
			}
			if b, err := skinOf(id); err == nil {
				w.Header().Set("Content-Type", "image/png")
				w.Write(b)
			} else {
				http.NotFound(w, r)
			}
			return
		}
		if r.URL.Path == "/icon.png" && r.URL.Query().Get("k") == key {
			w.Header().Set("Content-Type", "image/png")
			w.Write(icon)
			return
		}
		if r.URL.Path == "/logo.png" && r.URL.Query().Get("k") == key {
			w.Header().Set("Content-Type", "image/png")
			w.Write(logo)
			return
		}
		if r.URL.Path == "/font.ttf" && r.URL.Query().Get("k") == key {
			w.Header().Set("Content-Type", "font/ttf")
			w.Write(font)
			return
		}
		if r.Header.Get("X-Key") != key {
			http.Error(w, "forbidden", 403)
			return
		}
		mu.Lock()
		lastSeen = time.Now()
		mu.Unlock()
		if r.URL.Path == "/api/tier" {
			q := r.URL.Query()
			if v, err := tierInfo(q.Get("name"), q.Get("ladder"), q.Get("page")); err == nil {
				json.NewEncoder(w).Encode(v)
			} else {
				http.Error(w, err.Error(), 400)
			}
			return
		}
		if r.URL.Path == "/api/skins/add" {
			data, err := io.ReadAll(io.LimitReader(r.Body, 200<<10+1))
			if err == nil {
				err = saveSkin(r.URL.Query().Get("name"), data)
			}
			if err != nil {
				http.Error(w, err.Error(), 400)
			}
			return
		}
		if r.URL.Path == "/api/skin" {
			data, err := io.ReadAll(io.LimitReader(r.Body, 200<<10+1))
			if err == nil {
				var t string
				if t, err = token(); err == nil {
					err = setSkin(t, r.URL.Query().Get("variant"), data)
				}
			}
			if err != nil {
				http.Error(w, err.Error(), 400)
			}
			return
		}
		var in struct {
			Name, Profile, Query, Project, File, Account, Kind, Title, Prefs, Server, Address, Cape string
			Client                                                                                  bool
			Boost                                                                                   bool
			Replay                                                                                  bool
			Capes                                                                                   bool

			Version, ClientID string
			RAM               int
			Fullscreen        bool
		}
		json.NewDecoder(r.Body).Decode(&in)
		switch r.URL.Path {
		case "/api/versions":
			v, err := releases()
			if err != nil {
				http.Error(w, err.Error(), 502)
				return
			}
			json.NewEncoder(w).Encode(v)
			return
		case "/api/bedrock":
			playBedrock()
		case "/api/client":
			mu.Lock()
			cfg.Client, cfg.Boost, cfg.Replay, cfg.NoCapes = in.Client, in.Boost, in.Replay, !in.Capes
			mu.Unlock()
			save()
		case "/api/server/add":
			if err := addServer(in.Name, in.Address); err != nil {
				http.Error(w, err.Error(), 400)
				return
			}
		case "/api/capes", "/api/cape":
			t, err := token()
			if err == nil && r.URL.Path == "/api/cape" {
				err = setCape(t, in.Cape)
			}
			var list []Cape
			if err == nil {
				list, err = capes(t)
			}
			if err != nil {
				http.Error(w, err.Error(), 400)
				return
			}
			json.NewEncoder(w).Encode(list)
			return
		case "/api/skins/delete":
			os.Remove(skinFile(in.Name))
		case "/api/skins/game":
			json.NewEncoder(w).Encode(gameSkins())
			return
		case "/api/skins":
			json.NewEncoder(w).Encode(savedSkins())
			return
		case "/api/server/ping":
			ms, err := ping(in.Address)
			if err != nil {
				http.Error(w, err.Error(), 502)
				return
			}
			json.NewEncoder(w).Encode(ms)
			return
		case "/api/server/remove":
			removeServer(in.Address)
		case "/api/bedrock/store":
			browse("ms-windows-store://pdp/?productid=9NBLGGH2JHXJ")
		case "/api/prefs":
			mu.Lock()
			cfg.Prefs = in.Prefs
			mu.Unlock()
			save()
		case "/api/profile/new":
			if err := addProfile(in.Name, in.Version, in.Kind); err != nil {
				http.Error(w, err.Error(), 400)
				return
			}
		case "/api/profile/select":
			mu.Lock()
			cfg.Profile = in.Profile
			mu.Unlock()
			save()
		case "/api/profile/delete":
			dropProfile(in.Profile)
		case "/api/search":
			game := in.Version
			if p, ok := profile(in.Profile); ok && in.Kind != "modpack" {
				game = p.Version
			}
			if _, ok := kinds[in.Kind]; !ok && in.Kind != "modpack" {
				http.Error(w, "unknown content type", 400)
				return
			}
			p, _ := profile(in.Profile)
			hits, err := search(in.Kind, in.Query, game, p.Kind)
			if err != nil {
				http.Error(w, err.Error(), 502)
				return
			}
			json.NewEncoder(w).Encode(hits)
			return
		case "/api/install":
			v := in
			job(func() error { return install(v.Kind, v.Profile, v.Version, v.Project, v.Title) })
		case "/api/files":
			json.NewEncoder(w).Encode(files(in.Kind, in.Profile))
			return
		case "/api/remove":
			mu.Lock()
			working := busy
			mu.Unlock()
			if !working {
				removeFile(in.Kind, in.Profile, in.File)
			}
		case "/api/play":
			mu.Lock()
			cfg.RAM, cfg.Profile = min(max(in.RAM, 1), 16), in.Profile
			if in.Profile == "" {
				cfg.Version = in.Version
			}
			cfg.Fullscreen = in.Fullscreen
			mu.Unlock()
			save()
			p, modded := profile(in.Profile)
			if modded {
				in.Version = p.Version
			}
			if in.Server != "" && !address.MatchString(in.Server) {
				http.Error(w, "bad server address", 400)
				return
			}
			version, server, id := in.Version, in.Server, p.ID
			mu.Lock()
			client, boost, replay, capes := cfg.Client, cfg.Boost, cfg.Replay, !cfg.NoCapes
			mu.Unlock()
			job(func() error {
				var skipped []string
				// other versions start without our client
				client = client && hasClient(version)
				kind := ""
				if modded {
					kind = p.Kind
				}
				capes = capes && capesWorks(kind, version)
				// the player's own profiles get the client too, whatever their loader
				if modded {
					if err := fitClient(p.ID, p.Kind, version, client); err != nil {
						return err
					}
					skipped = append(fitCapes(p, capes), fitExtras(p, client)...)
				}
				if !modded && (client || boost || replay || capes) {
					made, missed, err := violetClient(version, client, boost, replay, capes)
					switch {
					case err == nil:
						id, skipped = made, missed
					case client || boost || replay:
						return err
					}
				}
				return play(version, id, server, skipped)
			})
		case "/api/login":
			mu.Lock()
			if in.ClientID != "" {
				cfg.ClientID = strings.TrimSpace(in.ClientID)
			}
			mu.Unlock()
			save()
			job(login)
		case "/api/account/select":
			selectAccount(in.Account)
		case "/api/logout":
			removeAccount()
		case "/api/folder":
			dir := gameDir(in.Profile)
			os.MkdirAll(dir, 0o755)
			exec.Command("explorer", dir).Start()
		}
		mu.Lock()
		defer mu.Unlock()
		accounts := []map[string]string{}
		name := ""
		for _, a := range cfg.Accounts {
			accounts = append(accounts, map[string]string{"id": a.ID, "name": a.Name})
			if a.ID == cfg.Account {
				name = a.Name
			}
		}
		shown := status
		if updated && !busy && shown == "Ready" {
			shown = "Update installed. Open the launcher again."
		}
		json.NewEncoder(w).Encode(map[string]any{"build": build, "servers": cfg.Servers, "client": cfg.Client, "boost": cfg.Boost, "replay": cfg.Replay, "capes": !cfg.NoCapes, "prefs": cfg.Prefs, "profiles": cfg.Profiles, "profile": cfg.Profile, "status": shown, "progress": progress, "busy": busy,
			"needID": builtinClientID == "" && cfg.ClientID == "", "name": name, "accounts": accounts, "account": cfg.Account, "version": cfg.Version, "ram": cfg.RAM, "fullscreen": cfg.Fullscreen})
	}

	if cfg.Account != "" {
		job(refresh)
	}
	go func() {
		for range time.Tick(10 * time.Second) {
			mu.Lock()
			idle := !busy && time.Since(lastSeen) > 3*time.Minute
			mu.Unlock()
			if idle {
				os.Exit(0)
			}
		}
	}()
	open("http://" + host + "/?k=" + key)
	http.Serve(l, http.HandlerFunc(h))
}
