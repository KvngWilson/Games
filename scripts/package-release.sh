#!/usr/bin/env bash
# Create a portable jar and, optionally, a native app image for this host OS.
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
mode=${1:---jar}
case "$mode" in --jar|--app-image) ;; *) echo "Usage: $0 [--jar|--app-image]" >&2; exit 2;; esac
bash build-all.sh
javac --release 21 -encoding UTF-8 -cp bin -d bin launcher/GamesLauncher.java
mkdir -p dist
jar --create --file dist/games.jar --main-class launcher.GamesLauncher -C bin .
java -jar dist/games.jar --version
if [[ "$mode" == --app-image ]]; then
    staging=$(mktemp -d)
    trap 'rm -rf -- "$staging"' EXIT
    cp dist/games.jar "$staging/"
    # Do not silently remove an existing release image.
    if [[ -e dist/Games || -e dist/Games.app ]]; then echo 'Remove or archive the existing native image before rebuilding.' >&2; exit 1; fi
    jpackage --type app-image --name Games --app-version 0.3.0 --input "$staging" \
        --dest dist --main-jar games.jar --main-class launcher.GamesLauncher
fi
