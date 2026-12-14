#!/bin/sh
# Installs the pinned JetBrains Runtime (JBR) used by `./gradlew runClientHotswap`.
# Everything stays inside this project under .gradle/jbr/. Nothing global is changed.
# See docs/code-base-setup.md#hotswap-code-changes.
set -eu

version=25.0.5.1
build=b635.117

case "$(uname -s)-$(uname -m)" in
    Darwin-arm64)
        platform=osx-aarch64
        sha512=3466265df5ebd5267a999d834ed2aa0fda88bc205101f755f1485b0a478198780f271909e2260d6ca1ebef3ccfd553b3312f3c7ab82ed409aea569921531c138
        ;;
    Darwin-x86_64)
        platform=osx-x64
        sha512=a457cb67956ac1c44e86fbb9874e0c3c3ee4f52a40c44295c5ab9664e1581ee2ebf91ca61a35ff8efeeef33ce3bb86c2490deb8a8a36b35cb2373999d66bb6e3
        ;;
    *)
        echo "This script supports macOS only. Install JBR $version ($build) inside the project" >&2
        echo "and pass -Photswap_jbr_home=<its Java home> to Gradle." >&2
        exit 1
        ;;
esac

name="jbrsdk-$version-$platform-$build"
root="$(cd "$(dirname "$0")/.." && pwd)/.gradle/jbr"
archive="$root/download/$name.tar.gz"

if [ ! -x "$root/$name/Contents/Home/bin/java" ]; then
    mkdir -p "$root/download"
    if [ ! -f "$archive" ]; then
        curl -fsSL --remove-on-error -o "$archive" \
            "https://cache-redirector.jetbrains.com/intellij-jbr/$name.tar.gz"
    fi
    printf '%s  %s\n' "$sha512" "$archive" | shasum -a 512 -c -
    rm -rf "${root:?}/$name"
    tar -xzf "$archive" -C "$root"
    rm -f "$archive"
fi

ln -sfn "$name" "$root/current"
"$root/current/Contents/Home/bin/java" -XX:+AllowEnhancedClassRedefinition -version
echo "JBR ready at .gradle/jbr/current/Contents/Home"
