// PvPHQ tiers (pvphq.com) and the signed-in player's skin picture.
package main

import (
	"encoding/base64"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net/http"
	"regexp"
	"slices"
	"strings"
	"time"
)

var (
	pvphq      = "https://pvphq.com/api/"
	nameLookup = "https://api.mojang.com/users/profiles/minecraft/"
	sessionURL = "https://sessionserver.mojang.com/session/minecraft/profile/"
	playerName = regexp.MustCompile(`^[A-Za-z0-9_]{1,16}$`)
	ladders    = []string{"overall", "sword", "axe", "uhc", "vanilla", "mace", "spear_mace", "cart", "pot", "netherite_pot", "smp", "diamond_smp"}
)

func getBytes(u string, limit int64) ([]byte, int, error) {
	quick := &http.Client{Transport: client.Transport, Timeout: 10 * time.Second, CheckRedirect: httpsOnly}
	req, err := http.NewRequest("GET", u, nil)
	if err != nil {
		return nil, 0, err
	}
	req.Header.Set("User-Agent", "AxolotlLauncher")
	res, err := quick.Do(req)
	if err != nil {
		return nil, 0, err
	}
	defer res.Body.Close()
	b, err := io.ReadAll(io.LimitReader(res.Body, limit))
	return b, res.StatusCode, err
}

// tierInfo returns one player's ranked stats, or the top players of a mode
// when no name is given.
func tierInfo(name, ladder string) (any, error) {
	if !slices.Contains(ladders, ladder) {
		ladder = "overall"
	}
	u := pvphq + "v1/leaderboard/ranked/" + ladder + "?page=0&size=25"
	found := ""
	if name != "" {
		var who struct{ ID, Name string }
		if !playerName.MatchString(name) {
			return nil, errors.New("Nothing found.")
		}
		b, status, err := getBytes(nameLookup+name, 1<<16)
		if err != nil {
			return nil, err
		}
		if status != 200 || json.Unmarshal(b, &who) != nil || len(who.ID) != 32 || strings.Trim(who.ID, "0123456789abcdef") != "" {
			return nil, errors.New("Nothing found.")
		}
		id := who.ID
		u = pvphq + "ranked/" + id[:8] + "-" + id[8:12] + "-" + id[12:16] + "-" + id[16:20] + "-" + id[20:]
		found = who.Name
	}
	b, status, err := getBytes(u, 2<<20)
	if err != nil {
		return nil, err
	}
	if status == 404 {
		return nil, errors.New("Nothing found.")
	}
	var reply map[string]any
	if status != 200 || json.Unmarshal(b, &reply) != nil {
		return nil, fmt.Errorf("PvPHQ answered %d", status)
	}
	return map[string]any{"name": found, "reply": reply}, nil
}

var faces = map[string][]byte{} // by account, guarded by mu

// accountSkin downloads the skin the signed-in account is wearing.
func accountSkin() ([]byte, error) {
	mu.Lock()
	id := cfg.Account
	have := faces[id]
	mu.Unlock()
	if have != nil {
		return have, nil
	}
	if id == "" || strings.Trim(strings.ReplaceAll(id, "-", ""), "0123456789abcdef") != "" {
		return nil, errors.New("no account")
	}
	var p struct {
		Properties []struct{ Name, Value string }
	}
	b, status, err := getBytes(sessionURL+id, 1<<16)
	if err != nil || status != 200 || json.Unmarshal(b, &p) != nil {
		return nil, errors.New("the skin is not available")
	}
	for _, prop := range p.Properties {
		if prop.Name != "textures" {
			continue
		}
		var t struct {
			Textures struct{ SKIN struct{ URL string } }
		}
		raw, err := base64.StdEncoding.DecodeString(prop.Value)
		if err != nil || json.Unmarshal(raw, &t) != nil {
			break
		}
		u := strings.Replace(t.Textures.SKIN.URL, "http://", "https://", 1)
		if !strings.HasPrefix(u, "https://textures.minecraft.net/") {
			break
		}
		if png, status, err := getBytes(u, 200<<10); err == nil && status == 200 {
			mu.Lock()
			faces[id] = png
			mu.Unlock()
			return png, nil
		}
	}
	return nil, errors.New("the skin is not available")
}
