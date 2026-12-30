package main

import (
	"net/http"
	"net/http/httptest"
	"testing"
)

func TestTiers(t *testing.T) {
	s := httptest.NewTLSServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		switch r.URL.Path {
		case "/name/Steve_1":
			w.Write([]byte(`{"id":"0123456789abcdef0123456789abcdef","name":"Steve_1"}`))
		case "/ranked/01234567-89ab-cdef-0123-456789abcdef":
			w.Write([]byte(`{"data":{}}`))
		case "/v1/leaderboard/ranked/overall":
			w.Write([]byte(`{"entries":[]}`))
		default:
			w.WriteHeader(404)
		}
	}))
	defer s.Close()
	old, p, n, n2 := client.Transport, pvphq, nameLookup, nameLookup2
	client.Transport, pvphq, nameLookup, nameLookup2 = s.Client().Transport, s.URL+"/", s.URL+"/name/", s.URL+"/name/"
	defer func() { client.Transport, pvphq, nameLookup, nameLookup2 = old, p, n, n2 }()
	for _, name := range []string{"", "Steve_1"} {
		if _, err := tierInfo(name, "../x", "9"); err != nil {
			t.Fatal(name, err)
		}
	}
	for _, name := range []string{"nobody", "../a"} {
		if _, err := tierInfo(name, "sword", ""); err == nil {
			t.Fatal(name)
		}
	}
}
