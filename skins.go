// Skins and capes, through Minecraft's own profile service.
package main

import (
	"bytes"
	"encoding/json"
	"errors"
	"fmt"
	"image/png"
	"mime/multipart"
	"net/textproto"
	"strings"
	"time"
)

var mcProfile = "https://api.minecraftservices.com/minecraft/profile"

type Cape struct {
	ID, State, URL, Alias string
}

// token returns a fresh Minecraft token for the chosen account.
func token() (string, error) {
	mu.Lock()
	s, account := session, cfg.Account
	mu.Unlock()
	if account == "" {
		return "", errors.New("sign in to change your skin or cape")
	}
	if s == nil || time.Now().After(s.Expires) {
		if err := refresh(); err != nil {
			return "", err
		}
		mu.Lock()
		s = session
		mu.Unlock()
	}
	return s.Token, nil
}

func capes(bearer string) ([]Cape, error) {
	var p struct{ Capes []Cape }
	status, err := call("GET", mcProfile, "application/json", bearer, nil, &p)
	if err == nil && status != 200 {
		err = fmt.Errorf("Minecraft answered %d", status)
	}
	for i := range p.Capes {
		p.Capes[i].URL = strings.Replace(p.Capes[i].URL, "http://", "https://", 1)
	}
	return p.Capes, err
}

// setCape wears a cape the account owns, or none when id is empty.
func setCape(bearer, id string) error {
	method, body := "DELETE", []byte(nil)
	if id != "" {
		method = "PUT"
		body, _ = json.Marshal(map[string]string{"capeId": id})
	}
	var out any
	status, err := call(method, mcProfile+"/capes/active", "application/json", bearer, body, &out)
	if err == nil && status >= 300 {
		err = fmt.Errorf("the cape could not be changed (%d)", status)
	}
	return err
}

func setSkin(bearer, variant string, data []byte) error {
	c, err := png.DecodeConfig(bytes.NewReader(data))
	if err != nil || c.Width != 64 || (c.Height != 64 && c.Height != 32) || len(data) > 200<<10 {
		return errors.New("a skin must be a 64x64 PNG picture")
	}
	if variant != "slim" {
		variant = "classic"
	}
	var body bytes.Buffer
	w := multipart.NewWriter(&body)
	w.WriteField("variant", variant)
	h := textproto.MIMEHeader{}
	h.Set("Content-Disposition", `form-data; name="file"; filename="skin.png"`)
	h.Set("Content-Type", "image/png")
	part, err := w.CreatePart(h)
	if err != nil {
		return err
	}
	part.Write(data)
	w.Close()
	var out any
	status, err := call("POST", mcProfile+"/skins", w.FormDataContentType(), bearer, body.Bytes(), &out)
	if err == nil && status >= 300 {
		err = fmt.Errorf("the skin could not be changed (%d)", status)
	}
	return err
}
