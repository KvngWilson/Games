#!/usr/bin/env bash
# No network, third-party engine, GUI display or JUnit required.
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")"
classes=$(mktemp -d)
trap 'rm -rf -- "$classes"' EXIT
javac --release 21 -encoding UTF-8 -d "$classes" common/*.java common/{chess,shogi,go}/*.java \
    Chess/Chess/*.java Chess/Chess/pieces/*.java Shogi/Shogi/*.java Shogi/Shogi/pieces/*.java Go/Go/*.java \
    tests/regression/*.java
java -cp "$classes" RegressionSuite "$PWD/tests/regression/fake-stockfish.sh"

java -cp "$classes" ClockRegression

java -cp "$classes" EngineRegression "$PWD/tests/regression/silent-engine.sh" "$PWD/tests/regression/blocked-engine.sh"

java -cp "$classes" RulesRegression

java -cp "$classes" SessionRegression

java -cp "$classes" FormatRegression

java -cp "$classes" PhaseOneRegression
