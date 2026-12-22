#!/usr/bin/env bash
while IFS= read -r line; do
    case "$line" in
        uci) printf '%s\n' 'id name RegressionOpponent' uciok ;;
        isready) printf '%s\n' readyok ;;
        'go '*) printf '%s\n' 'info depth 10 score cp 42 pv e7e5' 'bestmove e7e5' ;;
        quit) exit 0 ;;
    esac
done
