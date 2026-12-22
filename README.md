# Games

Java desktop and console versions of Chess, Shogi and Go.

## Getting started

Install a full JDK 21 (including javac and jar) and Bash. From the repository root:

```bash
bash build-all.sh
java -cp bin launcher.GamesLauncher chess
java -cp bin launcher.GamesLauncher shogi --cli
java -cp bin launcher.GamesLauncher go --cli
bash run-games.sh
```

With no arguments, the shell wrapper builds and opens the same Swing game chooser as the packaged launcher. The launcher accepts `chess`, `shogi`, `go`, `--help`, `--version`, and `--replay FILE`. Append `--cli` to a game for the console interface. Swing requires a graphical desktop.

## Gameplay

- Chess console: play moves such as `e2 e4`, use `history`, `time`, `draw`, `resign` or `quit`. Optional promotion selection and engine-controlled Black are supported. Analysis mode accepts a FEN.
- Shogi console: move using `a3 a4`, drop using `P* a4`, or resign/quit. Promotion and hand rules are checked.
- Go console: use coordinates such as `D4`, pass, resign or quit. After two passes, mark dead groups with `DEAD D4`, accept the score with `ACCEPT`, or resume play with `RESUME`. Both players must accept an unchanged proposal. Swing offers equivalent actions.

Chess and Shogi support local engine subprocesses. Install engines separately and set their executable paths as described in [BUILDING.md](BUILDING.md). Analysis features are local and intended for casual/assisted play.

### Go configuration

```bash
java -Dgames.go.ko=POSITIONAL_SUPERKO -Dgames.go.scoring=AREA -Dgames.go.komi=7.5 -cp bin launcher.GamesLauncher go --cli
```

Defaults: simple ko, territory scoring, 6.5 komi. Scoring uses agreed dead groups, not an automated life-and-death solver.

### Game records

Swing has a Save record action. Console users can configure a record destination before starting, which will be written on normal exit.

```bash
java -Dgames.record.path=game.record -cp bin launcher.GamesLauncher chess --cli
java -cp bin launcher.GamesLauncher --replay game.record
```

The native UTF-8 record format replays validated actions and preserves Chess promotion choices, Shogi drops and Go scoring decisions. Replay displays the reconstructed position; it is not a GUI resume workflow and does not restore running clocks or authenticate historical timeout claims.

For opt-in local rating persistence, set `-Dgames.chess.ratings.path=/path/to/chess-ratings.v1` or `-Dgames.shogi.ratings.path=/path/to/shogi-ratings.v1` (Shogi GUI). Legacy Java-serialized data is not auto-migrated.

## Verify and package

```bash
bash run-regression-tests.sh
bash scripts/smoke-console.sh
mvn -B -ntp clean verify
bash scripts/package-release.sh --jar
bash scripts/smoke-console.sh --jar
java -jar dist/games.jar --help
```

See [ARCHITECTURE.md](ARCHITECTURE.md), [BUILDING.md](BUILDING.md), [TESTING.md](TESTING.md), [CHANGELOG.md](CHANGELOG.md) and [RELEASE.md](RELEASE.md).

## License

See [LICENSE](LICENSE). External engines and artwork retain their own licensing terms.
