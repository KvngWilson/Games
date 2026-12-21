#!/usr/bin/env bash
# Compile into an isolated directory and propagate every test failure.
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")"
root=$PWD
version=1.10.1
jar=${JUNIT_JAR:-"$root/junit-platform-console-standalone-$version.jar"}
case "$jar" in /*) ;; *) jar="$root/$jar" ;; esac
if [[ ! -s "$jar" ]]; then
    url="https://repo.maven.apache.org/maven2/org/junit/platform/junit-platform-console-standalone/$version/junit-platform-console-standalone-$version.jar"
    temp=$(mktemp "${jar}.XXXXXX")
    trap 'rm -f -- "$temp"' EXIT
    curl --fail --location --silent --show-error --connect-timeout 10 --max-time 120 "$url" -o "$temp"
    mv -- "$temp" "$jar"
    trap - EXIT
fi
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
javac --release 21 -encoding UTF-8 -d "$work" common/*.java common/{chess,shogi,go}/*.java
status=0
for game in Chess Shogi Go; do
    echo "=== $game tests ==="
    classes="$work/$game-classes"
    mkdir -p "$classes"
    sources=("$game/$game/"*.java)
    if [[ -d "$game/$game/pieces" ]]; then sources+=("$game/$game/pieces/"*.java); fi
    if javac --release 21 -encoding UTF-8 -cp "$jar:$work" -d "$classes" "${sources[@]}" "$game/test/"*.java; then
        java -jar "$jar" execute --class-path "$classes:$work" --scan-class-path="$classes" --include-classname='.*Test' --fail-if-no-tests || status=1
    else
        status=1
    fi
done
exit "$status"
