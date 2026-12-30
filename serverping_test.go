package main

import (
	"net"
	"testing"
)

func TestPing(t *testing.T) {
	l, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		t.Fatal(err)
	}
	defer l.Close()
	if ms, err := ping(l.Addr().String()); err != nil || ms < 0 {
		t.Fatal(ms, err)
	}
	if _, err := ping("http://bad address"); err == nil {
		t.Fatal("a bad address was accepted")
	}
}

func TestClientVersions(t *testing.T) {
	for _, v := range []string{"1.21", "1.21.4", "1.21.11"} {
		if !hasClient(v) {
			t.Fatal("no client for", v)
		}
	}
	for _, v := range []string{"1.20.1", "../1.21", ""} {
		if hasClient(v) {
			t.Fatal("a client was offered for", v)
		}
	}
}

func TestClientForEveryLoader(t *testing.T) {
	for _, kind := range loaderKinds {
		for _, v := range []string{"1.21", "1.21.4", "1.21.11"} {
			if _, err := clientJar(kind, v); err != nil {
				t.Fatal("no client for", kind, v)
			}
		}
	}
}
