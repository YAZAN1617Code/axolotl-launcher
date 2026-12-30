package main

import "testing"

func TestNewestLoader(t *testing.T) {
	if got := newestLoader([]string{"0.24.0", "0.30.0-beta.1", "0.29.2", "0.9.0"}); got != "0.29.2" {
		t.Fatal(got)
	}
	if got := newestLoader([]string{"1.0.0-beta.1"}); got != "1.0.0-beta.1" {
		t.Fatal(got)
	}
}
