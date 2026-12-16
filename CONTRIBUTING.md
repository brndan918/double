# Contributing to Double

Double is an experimental Minecraft 26.2 server fork based on Leaf and Paper. Contributions are welcome, but please keep changes focused and avoid presenting unverified behavior, compatibility, or performance as established.

## Before opening a pull request

- Search existing issues and pull requests before starting substantial work.
- For bug reports, include the exact Double commit or build, Java version, operating system, reproduction steps, and relevant sanitized logs.
- For behavior that differs from upstream, explain how it behaves on the corresponding Paper or Leaf build.
- Do not include player data, credentials, private server details, or unsanitized production logs.

## Build and test

Use a Git checkout and JDK 25. The build needs Git metadata and is not supported from a downloaded source archive.

```bash
./gradlew applyAllPatches
./gradlew :leaf-server:test
./gradlew :leaf-server:assemble
```

On Windows, run the same tasks with `.\gradlew.bat`.

## Patch and attribution requirements

This project uses the upstream Paperweight patch workflow. Keep changes in the appropriate API or server patch set and follow the existing patch format; do not submit generated build output.

For code or designs derived from another project, identify the upstream project, source location or commit, applicable license, and any required notices. Do not copy code unless its license permits inclusion and redistribution in this project. If provenance or license compatibility is unclear, stop and ask maintainers before submitting it. See [patch source tracking](patches/tracking/SOURCE_TRACKING.md).

## Pull requests

Keep each pull request focused. Describe the problem and approach, list the tasks you ran and their results, and call out any behavior or configuration changes. Include tests for behavior changes where practical. Do not claim performance improvements without reproducible measurements.

Pull requests may be revised or declined if they do not include adequate test evidence, provenance, or licensing information.
