#!/bin/sh
set -e
cd "$(dirname "$0")"
rm -rf out
mkdir -p out
javac -Xlint:all -Werror -d out src/aquarium/*.java
