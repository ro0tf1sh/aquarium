#!/bin/sh
# Checks of the ear and of the day in the tank. No window, no sound. Pictures go to the folder given, else to a temporary one.
set -e
cd "$(dirname "$0")/.."
./build.sh
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
javac -Xlint:all -Werror -cp "out:lib/*" -d "$work/classes" test/SelfTest.java
java -Djava.awt.headless=true -cp "$work/classes:out:lib/*" aquarium.SelfTest "${1:-$work/pictures}"
