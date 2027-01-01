#!/bin/sh
set -e
cd "$(dirname "$0")"
rm -rf out
mkdir -p out/aquarium
javac -Xlint:all -Werror -cp "lib/*" -d out src/aquarium/*.java
cp -r src/aquarium/shaders out/aquarium/
