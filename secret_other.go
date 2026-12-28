//go:build !windows

package main

// Other systems are only used for testing, so nothing is saved there.
func protect(string) string   { return "" }
func unprotect(string) string { return "" }
