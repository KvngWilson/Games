# Games 0.3.0

Build with a complete Java 21 JDK. The release workflow validates the Java source on Linux and creates native app images on Linux, macOS and Windows. Portable JAR smoke tests run on each packaging host. Artifacts are uploaded to GitHub Actions; tags do not automatically publish a public release.

```bash
bash scripts/package-release.sh --jar
bash scripts/smoke-console.sh --jar
bash scripts/package-release.sh --app-image
```

The app image is not a signed installer. Distribute only after running native GUI and real engine smoke checks. Engines, artwork and opening data are not bundled by default.

## Known limitations

- Chess supports current-position 50-move/threefold claims and automatic fivefold/75-move draws. Prospective draw claims, full dead-position and insufficient-mating-material timeout adjudication are not complete.
- Shogi entering-king adjudication and complete KIF/CSA import are not implemented.
- Go requires joint dead-group agreement; specialized rule-set variations and ko adjudication beyond configured simple/positional superko are not implemented.
- Native game records reconstruct position and result; they do not preserve live clock timestamps or provide a GUI resume workflow. PGN movetext and KIFU displays are not general import/export parsers. The unused CSA formatter was removed. Canonical SGF is limited.
- Shared player ratings are local and optional. Versioned rating text stores replace Java object deserialization; legacy serialized data is not auto-migrated. Rating storage is not an authenticated account database.
- Live GUI, real external engine and native image checks must be run on a suitable host. No production service or online multiplayer is included.
