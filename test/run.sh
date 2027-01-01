#!/bin/sh
# Checks of the ear, of the day in the tank and of the reef. No window, no sound. Pictures go to the folder given, else to a temporary one.
set -e
cd "$(dirname "$0")/.."
./build.sh
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
javac -Xlint:all -Werror -cp "out:lib/*" -d "$work/classes" test/SelfTest.java test/ReefTest.java
java -Djava.awt.headless=true -cp "$work/classes:out:lib/*" aquarium.SelfTest "${1:-$work/pictures}"
java -Djava.awt.headless=true -cp "$work/classes:out:lib/*" aquarium.ReefTest
