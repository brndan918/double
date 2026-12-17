# Double core microbenchmarks

This isolated JMH project measures data-structure changes without Minecraft
startup, block-state initialization, world generation, or server tick behavior.
The face-support benchmark compares indexed `boolean[]` access with a packed
`long` bit test over identical pre-generated lookup sequences. The
component-patch benchmark compares reuse of an empty mutable patch map with
returning it to a shared immutable empty map after each add/remove cycle.
`NatureSpawnBfsMergeBenchmark` compares per-radius center sorting/expansion
with grouping each chunk center to its maximum radius before expansion. The
optimized path retains per-radius sorting when only one radius bucket is
populated, since there can be no cross-radius merge in that case. It covers 1,
10, 100, and 500 players under unique, same-center, and clustered distributions;
JMH reports allocation (`gc.alloc.rate.norm`). Expanded-center and BFS-offset
counts are derived exactly from deterministic benchmark inputs and recorded
alongside the timing results.

Run from the repository root with Java 25:

```powershell
.\gradlew.bat -p .\benchmarks jmh
.\gradlew.bat -p .\benchmarks footprint
```

The configured Gradle `jmh` task uses three forks, five 1-second warmup
iterations and eight 1-second measurement iterations with a fixed 2 GiB heap
and the GC profiler. Its JSON output is written to
`benchmarks/build/results/face-support-jmh.json` (the filename is retained from
the initial benchmark suite). The footprint program uses JOL and reports
shallow and reachable sizes for the isolated cache and component-patch
representations; those sizes are not estimates of total server heap savings.

Treat a difference as evidence about this specific lookup representation only.
Repeat on the target deployment hardware and use server/world workload
measurements before claiming an end-to-end benefit.

See [RESULTS-2026-11-13.md](./RESULTS-2026-11-13.md) for the recorded
counterbalanced runs, component-map allocation tradeoff, and current
provisional decisions.

Run only the natural-spawn comparison with the same fork, warmup, measurement,
and GC-profiler settings:

```powershell
.\gradlew.bat -p .\benchmarks jmhJar
java -jar .\benchmarks\build\libs\double-core-benchmarks-jmh.jar NatureSpawnBfsMergeBenchmark `
  -wi 5 -i 8 -f 3 -w 1s -r 1s -prof gc -rf json `
  -rff .\benchmarks\results\nature-spawn-bfs-jmh.json
```

The BFS benchmark uses synthetic nested offset sets with the production table's
cardinalities (1, 5, 13, 29, 49, 81, 113, 149, 197). It measures aggregation
and set-insertion costs, not the exact spatial layout of production offsets or
server tick performance. `NatureSpawnChunkMapTest` compares the optimized and
per-player expansions against the actual production offset table.

The recorded run in `results/nature-spawn-bfs-jmh.json` used JMH 1.37 on JDK
25.0.4 with three forks, five 1-second warmups, eight 1-second measurements,
and the GC profiler. Negative change means the merged path was faster:

| Players | Layout | Per-radius (ns/op) | Merged (ns/op) | Change |
|---:|:---|---:|---:|---:|
| 1 | unique | 70.0 | 39.0 | -44.2% |
| 1 | same-center | 96.6 | 35.3 | -63.4% |
| 1 | clustered | 69.8 | 45.4 | -35.0% |
| 10 | unique | 10,780.5 | 5,793.9 | -46.3% |
| 10 | same-center | 3,706.6 | 1,823.6 | -50.8% |
| 10 | clustered | 5,516.7 | 3,495.0 | -36.6% |
| 100 | unique | 93,940.8 | 79,483.8 | -15.4% |
| 100 | same-center | 3,603.4 | 1,580.6 | -56.1% |
| 100 | clustered | 26,420.8 | 27,902.7 | +5.6% |
| 500 | unique | 746,756.6 | 794,825.5 | +6.4% |
| 500 | same-center | 3,815.8 | 1,997.6 | -47.6% |
| 500 | clustered | 291,086.1 | 312,099.6 | +7.2% |

For 10, 100, and 500 players sharing one center, the implementation reduces
expanded centers from 9 to 1 and offset insertions from 637 to 197. Unique and
clustered inputs have no cross-radius duplicate centers, so insertion counts
are unchanged; their higher-player timings are mixed. The merged benchmark
also reports about 40 B/op for multi-radius cases versus near-zero baseline
allocation. JMH confidence intervals are wide for several cases, and these
synthetic measurements do not establish an end-to-end server benefit.
