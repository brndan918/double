# Double

Double is an experimental Minecraft 26.2 server fork based on Leaf and Paper. It is an independent development project and is not an official release of Leaf, PaperMC, or Mojang.

> [!WARNING]
> Double is under development. It has no official download or update channel, and production compatibility and performance have not been established. Source provenance and license review are still in progress; this repository is not a release or permission to redistribute builds. Do not use it with a production server or your only copy of a world.

## Status

The current branch targets Minecraft 26.2 and Java 25. The project is based on upstream Leaf and Paper patch workflows; see [the operations and test guide](docs/DOUBLE-OPERATIONS-ZH.md) for the current validation status, known limitations, and safe testing and rollback procedures.

## Build and test

Build from a Git checkout; downloading a source ZIP is not supported because the build requires Git metadata. Install JDK 25, then run:

```bash
./gradlew applyAllPatches
./gradlew :leaf-server:test
./gradlew :leaf-server:assemble
```

On Windows, use `.\gradlew.bat` in place of `./gradlew`. Build outputs are written under `leaf-server/build/`.

## Contributing

Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request. Changes based on upstream work must include clear source and license information; see [patch source tracking](patches/tracking/SOURCE_TRACKING.md).

## License and attribution

Double is derived from Leaf and Paper and includes components with different upstream licenses. Review [LICENSE.md](LICENSE.md) and [NOTICE.md](NOTICE.md); do not assume every file is under the same license. A complete provenance and license review is still required before publishing releases or binaries.
