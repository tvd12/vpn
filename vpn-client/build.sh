#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

NAME="vpn-client"
VERSION="${VERSION:-$(awk -F'"' '/^\tversion +=/ {print $2}' cmd/vpn-client/main.go)}"
TARGETS="${TARGETS:-linux/amd64 linux/arm64 darwin/amd64 darwin/arm64 windows/amd64}"

rm -rf dist
mkdir -p dist

for target in $TARGETS; do
    os="${target%/*}"
    arch="${target#*/}"
    output="dist/${NAME}-${VERSION}-${os}-${arch}"
    if [ "$os" = "windows" ]; then
        output="${output}.exe"
    fi
    echo "build ${output}"
    CGO_ENABLED=0 GOOS="$os" GOARCH="$arch" go build -trimpath -ldflags "-s -w" -o "$output" ./cmd/vpn-client
done
