#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

NAME="vpn-client"
TOOL_VERSION="$(awk -F'"' '/^  "version": / {print $4}' tool.json)"
CODE_VERSION="$(awk -F'"' '/^\tversion +=/ {print $2}' cmd/vpn-client/main.go)"
VERSION="${VERSION:-$TOOL_VERSION}"
TARGETS="${TARGETS:-linux/amd64 linux/arm64 darwin/amd64 darwin/arm64 windows/amd64 windows/arm64}"

WINTUN_VERSION="0.14.1"
WINTUN_SHA256="07c256185d6ee3652e09fa55c0b673e2624b565e02c4b9091c79ca7d2f24ef51"
WINTUN_ZIP=".cache/wintun-${WINTUN_VERSION}.zip"
WINTUN_DIR="internal/wintunfile"

if [ "$VERSION" != "$TOOL_VERSION" ] || [ "$VERSION" != "$CODE_VERSION" ]; then
    echo "version mismatch: VERSION=${VERSION}, tool.json=${TOOL_VERSION}, main.go=${CODE_VERSION}" >&2
    exit 1
fi

sha256_of() {
    if command -v shasum >/dev/null 2>&1; then
        shasum -a 256 "$1" | awk '{print $1}'
    else
        sha256sum "$1" | awk '{print $1}'
    fi
}

fetch_wintun() {
    if [ ! -f "$WINTUN_ZIP" ]; then
        mkdir -p .cache
        echo "download wintun ${WINTUN_VERSION}"
        curl -fsSL -o "${WINTUN_ZIP}.tmp" "https://www.wintun.net/builds/wintun-${WINTUN_VERSION}.zip"
        mv "${WINTUN_ZIP}.tmp" "$WINTUN_ZIP"
    fi
    if [ "$(sha256_of "$WINTUN_ZIP")" != "$WINTUN_SHA256" ]; then
        rm -f "$WINTUN_ZIP"
        echo "the wintun zip does not match its sha256, stop" >&2
        exit 1
    fi
}

prepare_wintun() {
    unzip -p "$WINTUN_ZIP" "wintun/bin/$1/wintun.dll" > "${WINTUN_DIR}/wintun.dll"
    unzip -p "$WINTUN_ZIP" "wintun/LICENSE.txt" > "${WINTUN_DIR}/wintun-LICENSE.txt"
}

rm -rf dist
mkdir -p dist

for target in $TARGETS; do
    os="${target%/*}"
    arch="${target#*/}"
    output="dist/${NAME}-${VERSION}-${os}-${arch}"
    if [ "$os" = "windows" ]; then
        output="${output}.exe"
        fetch_wintun
        prepare_wintun "$arch"
    fi
    echo "build ${output}"
    CGO_ENABLED=0 GOOS="$os" GOARCH="$arch" go build -trimpath -ldflags "-s -w" -o "$output" ./cmd/vpn-client
done

rm -f "${WINTUN_DIR}/wintun.dll" "${WINTUN_DIR}/wintun-LICENSE.txt"

zip -q -X -j "dist/${NAME}-${VERSION}.zip" dist/${NAME}-${VERSION}-* tool.json
echo "bundle dist/${NAME}-${VERSION}.zip"
