package org.doublemc.benchmark;

import it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMaps;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
public class ComponentPatchLifecycleBenchmark {
    private final Object key = new Object();
    private final Optional<Object> value = Optional.of(new Object());
    private PatchLifecycle reusablePatch;
    private PatchLifecycle canonicalizedPatch;

    @Setup(Level.Trial)
    public void setup() {
        this.reusablePatch = new PatchLifecycle(this.key, this.value, false);
        this.canonicalizedPatch = new PatchLifecycle(this.key, this.value, true);
    }

    @Benchmark
    public void reusableEmptyPatchMutation() {
        this.reusablePatch.addThenRemove();
    }

    @Benchmark
    public void canonicalizedEmptyPatchMutation() {
        this.canonicalizedPatch.addThenRemove();
    }

    private static final class PatchLifecycle {
        private final Object key;
        private final Optional<Object> value;
        private final boolean canonicalizeEmpty;
        private Reference2ObjectMap<Object, Optional<Object>> patch =
            Reference2ObjectMaps.emptyMap();
        private boolean copyOnWrite = true;

        private PatchLifecycle(
            final Object key, final Optional<Object> value, final boolean canonicalizeEmpty
        ) {
            this.key = key;
            this.value = value;
            this.canonicalizeEmpty = canonicalizeEmpty;
        }

        private void addThenRemove() {
            if (this.copyOnWrite) {
                this.patch = new Reference2ObjectArrayMap<>(this.patch);
                this.copyOnWrite = false;
            }
            this.patch.put(this.key, this.value);
            this.patch.remove(this.key);
            if (this.canonicalizeEmpty && this.patch.isEmpty()) {
                this.patch = Reference2ObjectMaps.emptyMap();
                this.copyOnWrite = true;
            }
        }
    }
}
