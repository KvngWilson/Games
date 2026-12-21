#!/usr/bin/env bash
while IFS= read -r line; do
    case "$line" in
        uci) printf '%s\n' 'id name RegressionFake' uciok ;;
        isready) printf '%s\n' readyok ;;
        'go '*) printf '%s\n' 'bestmove e2e4' ;;
        quit) exit 0 ;;
    esac
done
