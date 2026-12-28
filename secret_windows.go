package main

import (
	"encoding/base64"
	"syscall"
	"unsafe"
)

type blob struct {
	size uint32
	data *byte
}

// dpapi uses Windows' own encryption, tied to the signed-in Windows user.
func dpapi(name string, in []byte) []byte {
	if len(in) == 0 {
		return nil
	}
	src := blob{uint32(len(in)), &in[0]}
	var out blob
	ok, _, _ := syscall.NewLazyDLL("crypt32.dll").NewProc(name).Call(
		uintptr(unsafe.Pointer(&src)), 0, 0, 0, 0, 1, uintptr(unsafe.Pointer(&out)))
	if ok == 0 {
		return nil
	}
	defer syscall.LocalFree(syscall.Handle(unsafe.Pointer(out.data)))
	return append([]byte(nil), unsafe.Slice(out.data, out.size)...)
}

func protect(s string) string {
	return base64.StdEncoding.EncodeToString(dpapi("CryptProtectData", []byte(s)))
}

func unprotect(s string) string {
	b, _ := base64.StdEncoding.DecodeString(s)
	return string(dpapi("CryptUnprotectData", b))
}
