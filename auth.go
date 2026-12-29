package main

import (
	"bytes"
	"crypto/rand"
	"crypto/sha256"
	"encoding/base64"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"slices"
	"time"
)

type Session struct {
	Name, UUID, Token, XUID string
	Expires                 time.Time
}

const ms = "https://login.microsoftonline.com/consumers/oauth2/v2.0/"

func call(method, u, contentType, bearer string, body []byte, out any) (int, error) {
	req, err := http.NewRequest(method, u, bytes.NewReader(body))
	if err != nil {
		return 0, err
	}
	req.Header.Set("Content-Type", contentType)
	req.Header.Set("Accept", "application/json")
	if bearer != "" {
		req.Header.Set("Authorization", "Bearer "+bearer)
	}
	res, err := client.Do(req)
	if err != nil {
		return 0, err
	}
	defer res.Body.Close()
	b, _ := io.ReadAll(res.Body)
	json.Unmarshal(b, out)
	return res.StatusCode, nil
}

type msToken struct {
	Access  string `json:"access_token"`
	Refresh string `json:"refresh_token"`
	Error   string `json:"error"`
}

func form(u string, v url.Values, out any) error {
	_, err := call("POST", u, "application/x-www-form-urlencoded", "", []byte(v.Encode()), out)
	return err
}

// builtinClientID is the launcher's own Microsoft app ID. Once set, players only press Sign in.
const builtinClientID = "1ead9a3e-814a-40e8-b5ab-f918ba49ac4d"

var callback = make(chan url.Values, 1)
var loginState string

func clientID() string {
	if builtinClientID != "" {
		return builtinClientID
	}
	mu.Lock()
	defer mu.Unlock()
	return cfg.ClientID
}

func random() string {
	b := make([]byte, 32)
	rand.Read(b)
	return base64.RawURLEncoding.EncodeToString(b)
}

// login opens Microsoft's own sign-in page and waits for it to send the player back.
func login() error {
	id := clientID()
	if id == "" {
		return errors.New("the launcher has no Microsoft app ID yet")
	}
	verifier, state := random(), random()
	sum := sha256.Sum256([]byte(verifier))
	mu.Lock()
	loginState = state
	redirect := redirectURL
	mu.Unlock()
	select {
	case <-callback:
	default:
	}
	say("Finish signing in on the Microsoft page", 0)
	browse(ms + "authorize?" + url.Values{"client_id": {id}, "response_type": {"code"}, "redirect_uri": {redirect},
		"scope": {"XboxLive.signin offline_access"}, "state": {state}, "prompt": {"select_account"},
		"code_challenge": {base64.RawURLEncoding.EncodeToString(sum[:])}, "code_challenge_method": {"S256"}}.Encode())
	select {
	case q := <-callback:
		if q.Get("code") == "" {
			return errors.New("sign-in was cancelled")
		}
		var t msToken
		if err := form(ms+"token", url.Values{"client_id": {id}, "code": {q.Get("code")}, "redirect_uri": {redirect},
			"code_verifier": {verifier}, "grant_type": {"authorization_code"}}, &t); err != nil {
			return err
		}
		if t.Access == "" {
			return errors.New("Microsoft sign-in failed: " + t.Error)
		}
		return minecraft(t)
	case <-time.After(5 * time.Minute):
		return errors.New("sign-in took too long, try again")
	}
}

func refresh() error {
	mu.Lock()
	r := ""
	for _, a := range cfg.Accounts {
		if a.ID == cfg.Account {
			r = a.Refresh
		}
	}
	mu.Unlock()
	id := clientID()
	say("Signing in...", 0)
	var t msToken
	if err := form(ms+"token", url.Values{"client_id": {id}, "refresh_token": {r}, "grant_type": {"refresh_token"}}, &t); err != nil {
		return err
	}
	if t.Access == "" {
		return errors.New("please sign in again")
	}
	return minecraft(t)
}

// minecraft swaps a Microsoft token for Xbox, then Minecraft, then reads the profile.
func minecraft(t msToken) error {
	type xbox struct {
		Token  string
		Claims struct {
			Xui []struct{ Uhs, Xid string } `json:"xui"`
		} `json:"DisplayClaims"`
	}
	post := func(u string, body, out any) error {
		b, _ := json.Marshal(body)
		s, err := call("POST", u, "application/json", "", b, out)
		if err == nil && s != 200 {
			err = fmt.Errorf("sign-in step failed (%d)", s)
			if s == 403 {
				err = errors.New("your Client ID is not approved for the Minecraft API yet")
			}
		}
		return err
	}
	var xbl, xsts xbox
	if err := post("https://user.auth.xboxlive.com/user/authenticate", map[string]any{
		"Properties":   map[string]any{"AuthMethod": "RPS", "SiteName": "user.auth.xboxlive.com", "RpsTicket": "d=" + t.Access},
		"RelyingParty": "http://auth.xboxlive.com", "TokenType": "JWT"}, &xbl); err != nil {
		return err
	}
	if err := post("https://xsts.auth.xboxlive.com/xsts/authorize", map[string]any{
		"Properties":   map[string]any{"SandboxId": "RETAIL", "UserTokens": []string{xbl.Token}},
		"RelyingParty": "rp://api.minecraftservices.com/", "TokenType": "JWT"}, &xsts); err != nil {
		return err
	}
	if len(xsts.Claims.Xui) == 0 {
		return errors.New("this account has no Xbox profile")
	}
	var mc struct {
		Token   string `json:"access_token"`
		Expires int    `json:"expires_in"`
	}
	if err := post("https://api.minecraftservices.com/authentication/login_with_xbox",
		map[string]any{"identityToken": "XBL3.0 x=" + xsts.Claims.Xui[0].Uhs + ";" + xsts.Token}, &mc); err != nil {
		return err
	}
	var p struct{ ID, Name string }
	s, err := call("GET", "https://api.minecraftservices.com/minecraft/profile", "application/json", mc.Token, nil, &p)
	if err != nil {
		return err
	}
	if s != 200 || p.Name == "" {
		return errors.New("this account does not own Minecraft: Java Edition")
	}
	mu.Lock()
	session = &Session{p.Name, p.ID, mc.Token, xsts.Claims.Xui[0].Xid, time.Now().Add(time.Duration(mc.Expires) * time.Second)}
	acc := Account{p.ID, p.Name, t.Refresh}
	if i := slices.IndexFunc(cfg.Accounts, func(a Account) bool { return a.ID == p.ID }); i >= 0 {
		cfg.Accounts[i] = acc
	} else {
		cfg.Accounts = append(cfg.Accounts, acc)
	}
	cfg.Account = p.ID
	mu.Unlock()
	save()
	say("Signed in as "+p.Name, 0)
	return nil
}

// selectAccount switches the player. An empty id means no account, which plays the demo.
func selectAccount(id string) {
	mu.Lock()
	if busy || (id != "" && !slices.ContainsFunc(cfg.Accounts, func(a Account) bool { return a.ID == id })) {
		mu.Unlock()
		return
	}
	cfg.Account, session = id, nil
	mu.Unlock()
	save()
	if id != "" {
		job(refresh)
	}
}

func removeAccount() {
	mu.Lock()
	if busy {
		mu.Unlock()
		return
	}
	cfg.Accounts = slices.DeleteFunc(cfg.Accounts, func(a Account) bool { return a.ID == cfg.Account })
	cfg.Account, session = "", nil
	mu.Unlock()
	save()
}
