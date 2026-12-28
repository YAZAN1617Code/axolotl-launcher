package main

import (
	"bytes"
	"image"
	"image/png"
	"io"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
)

func TestSkinsAndCapes(t *testing.T) {
	var seen []string
	s := httptest.NewTLSServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		b, _ := io.ReadAll(r.Body)
		seen = append(seen, r.Method+" "+r.URL.Path+" "+r.Header.Get("Authorization"))
		if r.Method == "POST" && !strings.Contains(string(b), `name="variant"`) {
			w.WriteHeader(400)
		}
		w.Write([]byte(`{"capes":[{"id":"c","alias":"A","state":"ACTIVE","url":"http://textures.minecraft.net/x"}]}`))
	}))
	defer s.Close()
	client, mcProfile = s.Client(), s.URL
	var skin, big bytes.Buffer
	png.Encode(&skin, image.NewNRGBA(image.Rect(0, 0, 64, 64)))
	png.Encode(&big, image.NewNRGBA(image.Rect(0, 0, 128, 128)))
	if err := setSkin("t", "slim", skin.Bytes()); err != nil {
		t.Fatal(err)
	}
	if setSkin("t", "slim", big.Bytes()) == nil {
		t.Fatal("wrong size accepted")
	}
	list, err := capes("t")
	if err != nil || len(list) != 1 || !strings.HasPrefix(list[0].URL, "https://") {
		t.Fatal("capes", list, err)
	}
	if setCape("t", "c") != nil || setCape("t", "") != nil || len(seen) != 4 {
		t.Fatal(seen)
	}
}
