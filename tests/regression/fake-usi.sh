#!/usr/bin/env bash
while IFS= read -r line; do
    case "$line" in
        usi) printf '%s\n' 'id name RegressionUSI' usiok ;;
        isready) printf '%s\n' readyok ;;
        'position sfen '*) position="$line" ;;
        'go '*)
            [[ $position == 'position sfen '* ]] || exit 2
            printf '%s\n' 'info depth 10 score cp 20 pv 7g7f' 'bestmove 7g7f' ;;
        quit) exit 0 ;;
    esac
done
