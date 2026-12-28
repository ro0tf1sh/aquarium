#!/bin/sh
# Fetches the graphics library (LWJGL, BSD-3-Clause) into lib/ and checks every file against its pinned SHA-256.
set -e
cd "$(dirname "$0")"
mkdir -p lib
V=3.4.3
B=https://repo1.maven.org/maven2/org/lwjgl
while read -r sum file; do
    m=${file%%-$V*}
    [ -f "lib/$file" ] || curl -fsS -o "lib/$file" "$B/$m/$V/$file"
    echo "$sum  lib/$file" | sha256sum -c -
done <<'EOF'
46eeca5471833c3cf5da3c1da015b41e3bb3eb16dd3da03f366886da10096751 lwjgl-3.4.3.jar
d719e545a6db4ea87eb64d55630ba628755572bb5b56d51a1548347b5354cadb lwjgl-3.4.3-natives-linux.jar
2a60dbe93711632129a2ce6aa7e073aa58fa5450a88cde48a6af0a4dfeed606d lwjgl-glfw-3.4.3.jar
aa25296d8fc96355acf0b69eb39083e98c881a204950a708a0c47ab1be34a5d4 lwjgl-glfw-3.4.3-natives-linux.jar
ee560986daef10003c6e2b01738f1489c033897d47949aabf39802a0ecf87c9a lwjgl-nanovg-3.4.3.jar
937d445517ad2bae802d2f68f5ef9b1f38b52f23bb1089e3bce2a14eb598b8ce lwjgl-nanovg-3.4.3-natives-linux.jar
a92cf30f25b6fb6066f3508511f83c5c4fe2a0cff14fc2e7373bc1f6c726374f lwjgl-opengl-3.4.3.jar
4056e81c1174201f63e980f76b9955746c0f13d712e4d30ee02c38ae6bccd4ce lwjgl-opengl-3.4.3-natives-linux.jar
EOF
