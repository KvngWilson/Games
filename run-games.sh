#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")"
bash build-all.sh
exec java -cp bin launcher.GamesLauncher "$@"
