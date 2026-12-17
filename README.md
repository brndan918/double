# Double

Double is an experimental Minecraft 26.2 dedicated-server fork based on Leaf and Paper. It is an independent development project, not an official release of Leaf, PaperMC, or Mojang.

> [!WARNING]
> The GitHub prerelease is an experimental development snapshot, not a stable production release. Production compatibility and end-to-end performance have not been established. Patch provenance and license review are still in progress; review the applicable upstream licenses before redistributing. Do not use it with a production server or your only copy of a world.

## Project status

- Minecraft: 26.2
- Java: 25
- Server source: Leaf/Paper patch workflow, with Double-specific patches
- Distribution: GitHub prereleases for development snapshots; no stable release or update service

## What Double changes

The changes below describe code present in this source snapshot. Some target allocation or work reduction, but no overall TPS, MSPT, heap, or GC improvement is claimed without representative server-load measurements.

### Performance-oriented changes

- **Compact block-state data and component patches (0333):** stores the fixed face-support cache in a packed value and shares empty item-component patch maps with copy-on-write behavior.
- **Bounded entity queries and fewer repeated scans (0337–0340):** applies target filters during entity lookup, avoids duplicate nearby-villager scans, reuses an immutable empty result for chunks without spawn candidates, and replaces the glider-durability stream/list with fixed-array passes.
- **Reusable calculation buffers:** reuses per-world scratch buffers in entity-activation, despawn, and natural-spawn paths; KD-tree construction uses reusable primitive-array stacks. The associated Leaf optimization settings remain disabled by default.
- **Single-player distance queries:** when the corresponding experimental feature is enabled, entity activation and despawning bypass KD-tree construction and traversal if exactly one eligible player is present, using the same squared-distance and FMA semantics. Multi-player behavior is unchanged; no live-server TPS/MSPT improvement is claimed.
- **Goal-selector storage (0249):** checks for a duplicate goal before growing the backing array.
- **Bukkit inventory mutations (Paper server 0084):** reuses one contents snapshot during each add/remove operation instead of repeatedly rebuilding it. Regression tests cover the updated behavior.
- **Bounded BitSet pooling (0166):** retains at most four BitSets per thread and bypasses pooling for requests larger than 65,536 bits. Returned sets are cleared; regression tests and diagnostic counters cover the pool.
- **Optional distant mob-look suppression (0339):** can stop mobs from acquiring or retaining distant look targets. It is disabled by default; it does not freeze navigation or body movement.
- **Bounded player-spawn search work (0341):** keeps at most eight candidates in flight while consuming results in the original candidate order. This changes scheduling; no live-server latency improvement is claimed.
- **Skip unnecessary random-tick work (0343):** skips the random-tick path only when every chunk section contains air and the chunk has no block entities.

Most general server behavior and optimization infrastructure is inherited from Leaf and Paper. Experimental inherited features such as asynchronous mob-spawn counting and the density-function compiler remain disabled by default.

### Stability and data-pack hardening

- Bounds or validates selected extreme values and work loops, including explosion radii, tree and block-column generation, trade counts, bonus-loot rounds, recursive feature placement, and nested loot evaluation. Binomial loot calculations also short-circuit zero- and one-probability cases; arbitrary large trial counts are not generally bounded by that fast path.
- Handles selected invalid or edge-case data safely, including stale damage-source references, tick-counter wraparound, villager restock values, empty sound-effect lists, non-finite knockback vectors, and inconsistent POI indexes.
- Detects cycles in structure-template-pool fallback references during registry validation.

These safeguards can change the handling of malformed or extreme data packs; they are not a promise that every resource-exhaustion or recursion issue is fixed.

### Behavior and correctness fixes

- Preserves the general matcher for special shapeless recipes while retaining the vanilla fast path for ordinary ingredients (0334).
- Passes explicit removal causes through entity-removal paths (0335).

## Benchmark evidence

Completed isolated measurements for patch 0333 found a 32-byte reduction in the JOL reachable size of the face-support cache representation (56 to 24 bytes). A component-map lifecycle model measured about 120 bytes/op when canonicalizing after each mutation versus about 0 bytes/op when reusing the owned empty map. Timing confidence intervals overlap; these are isolated representation/model results, not full-server heap, GC, TPS, or MSPT measurements. See [the recorded benchmark results](benchmarks/RESULTS-2026-11-13.md).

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
- [Isolated benchmark results](benchmarks/RESULTS-2026-11-13.md)
- [Implemented optimizations (Traditional Chinese)](docs/IMPLEMENTED-OPTIMIZATIONS-ZH.md)
- [Unvalidated performance research and BFS experiments (Traditional Chinese)](docs/PERFORMANCE-RESEARCH-ZH.md)
- [Contributing](CONTRIBUTING.md)

The operations guide includes historical validation details for earlier snapshots; use the results above for this source snapshot.

## License and attribution

Double derives from Leaf and Paper and contains components under different upstream licenses. Review [LICENSE.md](LICENSE.md) and the patch source records before redistribution. The provenance and license review is incomplete, including review of patches that may derive from GPL-licensed upstream code.

---

## 繁體中文摘要

Double 是以 Leaf／Paper 為基礎、目標為 Minecraft 26.2 的實驗性伺服器核心。已實作的效能改動包括壓縮 block-state cache、重用空元件 map、減少重複 entity／villager 掃描、對應實驗性功能啟用時使用單一合資格玩家距離查詢 fast path、限制 spawn 搜尋並行工作，以及同中心的自然生成 BFS 合併。完整項目、適用條件與量測限制見[已實作的效能優化](docs/IMPLEMENTED-OPTIMIZATIONS-ZH.md)；另外也有尚未實作的研究候選清單。

已完成的 0333 隔離基準顯示：face-support cache 表示法的 JOL 可達大小由 56 bytes 降至 24 bytes；元件 map 模型在重用空 map 時約為 0 bytes/op，而每次 mutation 後 canonicalize 約為 120 bytes/op。這些結果不是完整伺服器的 TPS、MSPT、heap 或 GC 數據，因此不宣稱整體效能提升。0341 將出生點搜尋改為最多八個候選並行，維持原結果順序；沒有伺服器延遲效益宣稱。

完整測試目前為 20,861 項、0 失敗、0 錯誤、19 項略過；尚未證明整體 TPS／MSPT 提升、外掛相容性或正式世界遷移安全。來源與授權審查完成前，請勿將此開發版本當成正式發行版或散布二進位檔。
