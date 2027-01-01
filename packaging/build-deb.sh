#!/bin/sh
# Builds dist/aquarium_<version>-1_amd64.deb, for Debian 13 (trixie) and what follows it.
# Needs dpkg-deb and a JDK. Run ./fetch-libs.sh and ./build.sh before.
set -e
cd "$(dirname "$0")/.."
version="$(cat VERSION)"
[ -n "$version" ] || { echo "VERSION is empty" >&2; exit 1; }
[ -f out/aquarium/Main.class ] || { echo "out/ is missing: run ./build.sh first" >&2; exit 1; }
ls lib/lwjgl-*.jar > /dev/null 2>&1 || { echo "lib/ is empty: run ./fetch-libs.sh first" >&2; exit 1; }
for tool in jar dpkg-deb gzip; do
    command -v "$tool" > /dev/null || { echo "$tool is missing" >&2; exit 1; }
done
stamp="${SOURCE_DATE_EPOCH:-$(git log -1 --format=%ct 2>/dev/null || date +%s)}"
work="$(mktemp -d "${TMPDIR:-/tmp}/aquarium-deb.XXXXXX")"
trap 'rm -rf "$work"' EXIT
root="$work/root"
share="$root/usr/share/aquarium"
doc="$root/usr/share/doc/aquarium"
mkdir -p "$share/lib" "$doc/licenses" "$root/usr/bin" "$root/usr/share/applications" "$root/usr/share/man/man1" \
    "$root/usr/share/icons/hicolor/scalable/apps" "$root/DEBIAN"

jar --create --file "$share/aquarium.jar" --date "$(date -u -d "@$stamp" +%Y-%m-%dT%H:%M:%SZ)" -C out .
cp lib/lwjgl-*.jar "$share/lib/"
install -m 755 packaging/aquarium "$root/usr/bin/aquarium"
install -m 644 packaging/aquarium.desktop "$root/usr/share/applications/aquarium.desktop"
install -m 644 packaging/aquarium.svg "$root/usr/share/icons/hicolor/scalable/apps/aquarium.svg"
for size in 48 128 256; do
    mkdir -p "$root/usr/share/icons/hicolor/${size}x${size}/apps"
    install -m 644 "packaging/icons/aquarium-$size.png" "$root/usr/share/icons/hicolor/${size}x${size}/apps/aquarium.png"
done
gzip -9n < packaging/aquarium.1 > "$root/usr/share/man/man1/aquarium.1.gz"
cp README.md NOTICE "$doc/"
cp licenses/* "$doc/licenses/"
{
    printf 'Format: https://www.debian.org/doc/packaging-manuals/copyright-format/1.0/\n'
    printf 'Upstream-Name: Aquarium\n'
    printf 'Source: https://github.com/ro0tf1sh/aquarium\n'
    printf 'Comment: The package contains LWJGL 3.4.3 unchanged. Its licence and the licences of the libraries built\n'
    printf ' into it are in the folder licenses next to this file, see also the file NOTICE.\n\n'
    printf 'Files: *\nCopyright: 2026 ro0tf1sh\nLicense: Expat\n'
    sed -n '/^Permission is hereby granted/,$p' LICENSE | sed 's/^$/./; s/^/ /'
} > "$doc/copyright"
{
    printf 'aquarium (%s-1) unstable; urgency=low\n\n  * Version %s.\n\n' "$version" "$version"
    printf ' -- ro0tf1sh <174520349+ro0tf1sh@users.noreply.github.com>  %s\n' "$(LC_ALL=C date -u -R -d "@$stamp")"
} | gzip -9n > "$doc/changelog.Debian.gz"

size="$(du -sk "$root/usr" | cut -f1)"
cat > "$root/DEBIAN/control" <<EOF
Package: aquarium
Version: $version-1
Architecture: amd64
Maintainer: ro0tf1sh <174520349+ro0tf1sh@users.noreply.github.com>
Installed-Size: $size
Depends: default-jre (>= 2:1.21) | java21-runtime
Recommends: pulseaudio-utils | pipewire-bin, libgl1, libegl1, libx11-6, libxrandr2, libxinerama1, libxcursor1, libxi6, libxkbcommon0, libwayland-client0, libwayland-cursor0, libwayland-egl1
Section: misc
Priority: optional
Homepage: https://github.com/ro0tf1sh/aquarium
Description: calm aquarium for the desktop
 A coral reef in three dimensions, grown anew at every start. Shoals, a dozen
 kinds of fish, jellyfish, garden eels and a crab live in it. Now and then a guest
 passes through (a whale, a shark, a turtle) or something from another
 era sinks to the ground. A cat cinema adds bright fish that flee from the
 pointer. The tank follows the time of day and can move with the music the
 computer plays. The graphics card draws the picture, which needs
 OpenGL 3.3; without it the program draws a simpler, flat tank in software.
EOF
chmod -R u=rwX,go=rX "$root"
find "$root" -exec touch -h -d "@$stamp" {} +
mkdir -p dist
dpkg-deb --root-owner-group --build "$root" "dist/aquarium_${version}-1_amd64.deb" > /dev/null
echo "built: dist/aquarium_${version}-1_amd64.deb"
