# Testing

## Local verification

```bash
bash build-all.sh
bash run-regression-tests.sh
bash scripts/smoke-console.sh
mvn -B -ntp clean verify
bash scripts/package-release.sh --jar
bash scripts/smoke-console.sh --jar
```

The dependency-free suite covers Chess perft, king safety, castling, en passant, Shogi drops and repetition, Go ko and scoring, engine process deadlines, clock behavior, FEN/SFEN/SGF, authoritative session turn/terminal behavior, native record replay including underpromotion, score agreement and idempotent Elo updates. It uses fake engines, not installed Stockfish/YaneuraOu.

The smoke script starts all three console games, verifies Chess moves, Shogi turn transitions, and Go score agreement, and tests EOF handling. It works with the compiled launcher or packaged JAR.

Maven runs module JUnit tests and writes JaCoCo reports under target/site/jacoco; CI uploads reports even on failure. The JUnit suite requires its dependencies. No numeric coverage target is asserted until measured.

## Manual release gate

- Launch all Swing applications on a graphical desktop; verify board refresh, labels, modal clock expiration, resignation, draw and scoring controls.
- Verify real UCI/USI executables, analysis cancellation and graceful failure.
- Save records, replay them and reject malformed inputs.
- Test packaged native images on their respective OSes.
- Validate edge cases according to the chosen Chess, Shogi and Go rule sets.

A passing focused suite does not establish full tournament conformance.
