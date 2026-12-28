#!/bin/sh
cd "$(dirname "$0")"
exec java -cp "out:lib/*" aquarium.Main "$@"
