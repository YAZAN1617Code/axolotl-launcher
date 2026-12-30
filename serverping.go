package main

import (
	"errors"
	"net"
	"strconv"
	"strings"
	"time"
)

// ping says how many milliseconds it takes to reach a server from this computer.
func ping(addr string) (int64, error) {
	if !address.MatchString(addr) {
		return 0, errors.New("that server address is not valid")
	}
	host, port, found := strings.Cut(addr, ":")
	if !found {
		port = "25565"
		// many servers point their name at another machine with an SRV record
		if _, records, err := net.LookupSRV("minecraft", "tcp", host); err == nil && len(records) > 0 {
			host, port = strings.TrimSuffix(records[0].Target, "."), strconv.Itoa(int(records[0].Port))
		}
	}
	// the name is looked up first, so that only the way there is timed
	ips, err := net.LookupHost(host)
	if err != nil || len(ips) == 0 {
		return 0, errors.New("that server cannot be found")
	}
	start := time.Now()
	c, err := net.DialTimeout("tcp", net.JoinHostPort(ips[0], port), 3*time.Second)
	if err != nil {
		return 0, err
	}
	defer c.Close()
	return time.Since(start).Milliseconds(), nil
}
