# Double

Double is an experimental Minecraft 26.2 dedicated-server fork based on Leaf and Paper. It is an independent development project, not an official release of Leaf, PaperMC, or Mojang.

> [!WARNING]
> Double is a development snapshot with no official download or update channel. Production compatibility and end-to-end performance have not been established. Patch provenance and license review are still in progress; this repository is not permission to redistribute binaries. Do not use it with a production server or your only copy of a world.

## Project status

- Minecraft: 26.2
- Java: 25
- Server source: Leaf/Paper patch workflow, with Double-specific patches
- Distribution: no official release or update service

## What Double changes

The changes below describe code present in this source snapshot. Some target allocation or work reduction, but no overall TPS, MSPT, heap, or GC improvement is claimed without representative server-load measurements.

### Performance-oriented changes

- **Compact block-state data and component patches (0333):** stores the fixed face-support cache in a packed value and shares empty item-component patch maps with copy-on-write behavior.
- **Bounded entity queries and fewer repeated scans (0337–0340):** adds limited-result entity queries, avoids duplicate nearby-villager scans, and reduces selected intermediate entity and spawn-list allocations.
- **Optional distant mob-look suppression (0339):** can stop mobs from acquiring or retaining distant look targets. It is disabled by default; it does not freeze navigation or body movement.
- **Bounded player-spawn search work (0341):** keeps at most eight spawn candidates in flight while processing results in the original candidate order.
- **Skip unnecessary random-tick work (0343):** skips the random-tick path only when every chunk section contains air and the chunk has no block entities.

Most general server behavior and optimization infrastructure is inherited from Leaf and Paper. Experimental inherited features such as asynchronous mob-spawn counting and the density-function compiler remain disabled by default.

### Stability and data-pack hardening

- Bounds or validates selected extreme values and work loops, including explosion radii, tree and block-column generation, trade counts, bonus-loot rounds, recursive feature placement, and nested loot evaluation.
- Handles selected invalid or edge-case data safely, including villager restock values, empty sound-effect lists, non-finite knockback vectors, and inconsistent POI indexes.
- Detects cycles in structure-template-pool fallback references during registry validation.

These safeguards can change the handling of malformed or extreme data packs; they are not a promise that every resource-exhaustion or recursion issue is fixed.

### Behavior and correctness fixes

- Preserves the general matcher for special shapeless recipes while retaining the vanilla fast path for ordinary ingredients (0334).
- Passes explicit removal causes through entity-removal paths (0335).

## Bug-research scope

A separate Minecraft bug-research note was reviewed while preparing this summary. It is a candidate and investigation list, not proof that every listed report reproduces on Minecraft 26.2. Several entries concern later game versions, and many remain unimplemented or unverified. This README only describes changes present in the current patch series; it does not claim that every referenced upstream bug is fixed.

## Validation

For this source snapshot, patch application and server assembly succeeded. The full server test suite completed with **20,861 tests, 0 failures, 0 errors, and 19 skipped**. This verifies the build and automated tests only; it does not certify Paper-plugin compatibility, world migration or recovery, long-running concurrency, or production performance.

## Build and test

Build from a Git checkout; source ZIPs are not supported because the build requires Git metadata. Install JDK 25, then run:

```bash
./gradlew applyAllPatches
./gradlew :leaf-server:test
./gradlew :leaf-server:assemble
```

On Windows, use `.\gradlew.bat` in place of `./gradlew`. The runnable server JAR is written to `leaf-server/build/libs/double-server-26.2.jar`.

## Documentation

- [Safe testing, operation, and rollback](docs/DOUBLE-OPERATIONS-ZH.md)
- [Upstream update and validation process](docs/DOUBLE-UPSTREAM-UPDATE-ZH.md)
- [Patch source and license tracking](patches/tracking/SOURCE_TRACKING.md)
- [Contributing](CONTRIBUTING.md)

The operations guide includes historical validation details for earlier snapshots; use the results above for this source snapshot.

## License and attribution

Double derives from Leaf and Paper and contains components under different upstream licenses. Review [LICENSE.md](LICENSE.md) and the patch source records before redistribution. The provenance and license review is incomplete, including review of patches that may derive from GPL-licensed upstream code.

---

## 繁體中文摘要

Double 是以 Leaf／Paper 為基礎、目標為 Minecraft 26.2 的實驗性伺服器核心。這份版本包含資料結構與配置量調整、實體查詢與村民掃描最佳化、受限的玩家出生點搜尋，以及空區塊隨機刻處理；也加入部分資料包極端輸入、遞迴與無效資料的防護。

研究文件列出的問題不等於都已在 26.2 重現或修復。完整測試目前為 20,861 項、0 失敗、0 錯誤、19 項略過；尚未證明整體 TPS／MSPT 提升、外掛相容性或正式世界遷移安全。來源與授權審查完成前，請勿將此開發版本當成正式發行版或散布二進位檔。
