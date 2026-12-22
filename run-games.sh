#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")"
bash build-all.sh
if (( $# )); then exec java -cp bin launcher.GamesLauncher "$@"; fi
printf '%s\n' '1) Chess console' '2) Chess GUI' '3) Shogi console' '4) Shogi GUI' '5) Go console' '6) Go GUI' '7) Launch all GUIs' '8) Exit'
read -r -p 'Select an option: ' choice || exit 0
case "$choice" in
    1) exec java -cp bin launcher.GamesLauncher chess --cli ;;
    2) exec java -cp bin launcher.GamesLauncher chess ;;
    3) exec java -cp bin launcher.GamesLauncher shogi --cli ;;
    4) exec java -cp bin launcher.GamesLauncher shogi ;;
    5) exec java -cp bin launcher.GamesLauncher go --cli ;;
    6) exec java -cp bin launcher.GamesLauncher go ;;
    7) for game in chess shogi go; do java -cp bin launcher.GamesLauncher "$game" & done; wait ;;
    8) exit 0 ;;
    *) echo 'Invalid option' >&2; exit 2 ;;
esac
