# Games stabilization release candidate

## Build and launch

Requires JDK 21. `bash scripts/package-release.sh --jar` creates `dist/games.jar`. Run `java -jar dist/games.jar` to choose a game, or pass `chess`, `shogi` or `go`. `--version` and `--help` are headless smoke tests.

`bash scripts/package-release.sh --app-image` creates an OS-native application image with its bundled runtime (not an installer). Build it on the target OS. The packaging workflow gates builds on regression and Maven checks and uploads platform-specific archives. External engines, optional chess piece artwork and opening databases are not bundled. Install engines separately and configure their paths where supported. Images are unsigned and not notarized. A `v*` tag triggers the workflow; artifacts are not automatically published as a GitHub Release.

## Current scope and outstanding work

- Clocks: single-period Byoyomi and Fischer expiration fixed; legacy controllers and shared timers remain separate implementations. Full tournament time adjudication, including time forfeiture during promotion dialogs, is not established.
- Engines: response deadlines, process cleanup and serialized concrete UCI/USI requests; GUI position evaluation runs in a worker. Engine startup is still synchronous; hard write deadlines, a complete cancellation/recovery state machine and GTP/KataGo integration remain outstanding. Real external engines must be tested.
- Rules: explicit Chess promotion, Shogi fourfold repetition/perpetual check, optional Go positional superko and area/territory scoring. FIDE claim-versus-automatic draw rules and comprehensive dead-position adjudication remain incomplete. Go default interfaces retain simple ko, territory scoring and 6.5 komi; agreed-dead-group and configurable rules APIs are not wired into the UI. Shogi entering-king adjudication remains outstanding.
- Architecture: Go session and shared Shogi move application are integrated; Chess and Shogi full session migration, rating/profile/history consolidation, and immutable game state remain future work.
- Build: Maven reactor retains source locations. Maven/JaCoCo/Surefire require dependencies and have not been executed in the offline environment. No Maven wrapper or measured coverage gates are claimed. Original JUnit tests may need updates to reflect corrected rule semantics.
- Formats: FEN/SFEN syntax and position codecs, restricted canonical SGF mainline replay, bounded UTF-8 file API. General SGF parser, PGN SAN, KIF and CSA codecs, GUI save/load and full game replay UI remain outstanding. FEN/SFEN loading does not verify historical reachability.
- Release: Linux app image can be built locally; other platform images, GUI interactions, real engine integration, signing and remote CI remain unverified.

Run `bash build-all.sh`, `bash run-regression-tests.sh`, and `mvn -B -ntp clean verify` before promoting a candidate. Do not interpret the passing focused regressions as exhaustive game-rule conformance.
