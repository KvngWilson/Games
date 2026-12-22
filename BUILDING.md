# Build and operation

Required: full JDK 21, Bash, Git. Maven is required for the Maven/JUnit/JaCoCo path; it is not required for the dependency-free regressions. Native application packaging requires jpackage on the target OS. On Windows use Git Bash (the fixture-driven shell regressions are supported on Linux/macOS; CI runs them on Linux).

```bash
java -version
javac -version
bash build-all.sh
bash run-regression-tests.sh
mvn -B -ntp clean verify
bash scripts/package-release.sh --jar
```

The isolated shell build compiles common, all games and the launcher into bin. Maven modules retain the original source layout. To use an existing standalone JUnit JAR: `JUNIT_JAR=/path/to/junit.jar bash run-tests.sh`.

Engine executables are not bundled. Configure Chess using `-Dgames.stockfish.path=/path/to/stockfish`, Shogi using `-Dgames.shogi.engine.path=/path/to/engine`, and `-Dgames.engine.timeout.ms=30000`. A missing engine must not prevent local human play. Engine evaluation is optional.

Packaging uses the host JDK and creates an unsigned app image with the bundled runtime. See RELEASE.md for caveats.
