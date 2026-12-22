#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
if [[ ${1:-} == --jar ]]; then
    launch=(java -jar dist/games.jar)
else
    bash build-all.sh
    launch=(java -cp bin launcher.GamesLauncher)
fi
"${launch[@]}" --help > "$work/help"
grep -q -- '--cli' "$work/help"
printf '1\nn\nn\nWhite\nBlack\ne2 e4\nquit\n' | "${launch[@]}" chess --cli > "$work/chess"
grep -q 'Move history: 1. e4' "$work/chess"
printf 'a3 a4\nquit\n' | "${launch[@]}" shogi --cli > "$work/shogi"
grep -q "Gote's turn" "$work/shogi"
printf '9\nD4\npass\npass\naccept\naccept\n' | "${launch[@]}" go --cli > "$work/go"
grep -q 'Final score' "$work/go"
printf '' | "${launch[@]}" chess --cli > "$work/eof"
printf '' | "${launch[@]}" shogi --cli > "$work/eof"
printf '' | "${launch[@]}" go --cli > "$work/eof"
# ProcessBuilder can directly launch these executable fixtures on Unix.
case "$(uname -s)" in
    Linux|Darwin)
        printf '2\nn\nn\nWhite\nComputer\ne2 e4\nquit\n' | java "-Dgames.stockfish.path=$PWD/tests/regression/fake-opponent.sh" "${launch[@]:1}" chess --cli > "$work/computer"
        grep -q 'Move history: 1. e4 e5' "$work/computer"
        ;;
esac
echo 'PASS all three console launch paths, Go scoring and EOF'
