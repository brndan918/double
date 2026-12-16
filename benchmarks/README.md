# Double core microbenchmarks

This isolated JMH project measures two data-structure changes from feature
patch 0333. The face-support benchmark compares the prior indexed `boolean[]`
access with the patched packed-`long` bit test over identical pre-generated
cache and support-index sequences, with working sets of 1, 64, and 4096 cache
entries. The component-patch benchmark compares reusing an empty mutable patch
map with returning it to a shared immutable empty map after each add/remove
cycle. These benchmarks do not include Minecraft startup, block-state
initialization, world generation, or server tick behavior.

Run from the repository root with Java 25:

```powershell
.\gradlew.bat -p .\benchmarks jmh
.\gradlew.bat -p .\benchmarks footprint
```

JMH uses three forks, five 1-second warmup iterations and eight 1-second
measurement iterations with a fixed 2 GiB heap and the GC profiler. JSON output
is written to `benchmarks/build/results/face-support-jmh.json`. The footprint
program uses JOL and reports shallow and reachable sizes for the isolated cache
and component-patch representations; those sizes are not estimates of total
server heap savings.

Treat a difference as evidence about this specific lookup representation only.
Repeat on the target deployment hardware and use server/world workload
measurements before claiming an end-to-end benefit.

See [RESULTS-2026-11-13.md](./RESULTS-2026-11-13.md) for the recorded
counterbalanced runs, component-map allocation tradeoff, and current
provisional decisions.
