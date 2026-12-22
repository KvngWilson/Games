#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")"
# Compile in isolation so stale classes cannot hide missing sources or failed compilation.
work=$(mktemp -d "$PWD/.build-XXXXXX")
trap 'rm -rf -- "$work"' EXIT
javac --release 21 -encoding UTF-8 -d "$work" common/*.java common/{chess,shogi,go}/*.java
for game in Chess Shogi Go; do
    sources=("$game/$game/"*.java)
    if [[ -d "$game/$game/pieces" ]]; then sources+=("$game/$game/pieces/"*.java); fi
    javac --release 21 -encoding UTF-8 -cp "$work" -d "$work" "${sources[@]}"
    echo "Compiled $game"
done
javac --release 21 -encoding UTF-8 -cp "$work" -d "$work" launcher/GamesLauncher.java
# Only replace the previous build after every compilation succeeds.
rm -rf -- bin
mv -- "$work" bin
echo 'Build completed successfully (Java 21)'
