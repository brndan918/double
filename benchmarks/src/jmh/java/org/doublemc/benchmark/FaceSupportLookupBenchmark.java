package org.doublemc.benchmark;

import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OperationsPerInvocation;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 8, time = 1)
public class FaceSupportLookupBenchmark {
    private static final int OPERATIONS = 256;
    private static final int INPUTS = 1 << 16;
    private static final int SUPPORT_TYPES = 3;
    private static final int DIRECTIONS = 6;

    @Param({"1", "64", "4096"})
    public int cacheCount;

    private BooleanArrayCache[] booleanArrayCaches;
    private PackedLongCache[] packedLongCaches;
    private int[] cacheIndices;
    private int[] supportIndices;
    private int cursor;

    @Setup(Level.Trial)
    public void setup() {
        this.booleanArrayCaches = new BooleanArrayCache[this.cacheCount];
        this.packedLongCaches = new PackedLongCache[this.cacheCount];
        long seed = 0xD0B1E26L;
        for (int cacheIndex = 0; cacheIndex < this.cacheCount; cacheIndex++) {
            long bits = 0L;
            boolean[] values = new boolean[DIRECTIONS * SUPPORT_TYPES];
            for (int supportIndex = 0; supportIndex < values.length; supportIndex++) {
                seed ^= seed << 13;
                seed ^= seed >>> 7;
                seed ^= seed << 17;
                values[supportIndex] = (seed & 1L) != 0L;
                if (values[supportIndex]) {
                    bits |= 1L << supportIndex;
                }
            }
            this.booleanArrayCaches[cacheIndex] = new BooleanArrayCache(values);
            this.packedLongCaches[cacheIndex] = new PackedLongCache(bits);
        }

        this.cacheIndices = new int[INPUTS];
        this.supportIndices = new int[INPUTS];
        for (int index = 0; index < INPUTS; index++) {
            seed ^= seed << 13;
            seed ^= seed >>> 7;
            seed ^= seed << 17;
            this.cacheIndices[index] = (int) seed & (this.cacheCount - 1);
            this.supportIndices[index] = (int) ((seed >>> 8) % (DIRECTIONS * SUPPORT_TYPES));
        }
    }

    @Benchmark
    @OperationsPerInvocation(OPERATIONS)
    public int booleanArrayLookup() {
        int result = 0;
        int offset = this.cursor;
        for (int index = 0; index < OPERATIONS; index++) {
            int input = (offset + index) & (INPUTS - 1);
            result += this.booleanArrayCaches[this.cacheIndices[input]].get(this.supportIndices[input]) ? 1 : 0;
        }
        this.cursor = (offset + OPERATIONS) & (INPUTS - 1);
        return result;
    }

    @Benchmark
    @OperationsPerInvocation(OPERATIONS)
    public int packedLongLookup() {
        int result = 0;
        int offset = this.cursor;
        for (int index = 0; index < OPERATIONS; index++) {
            int input = (offset + index) & (INPUTS - 1);
            result += this.packedLongCaches[this.cacheIndices[input]].get(this.supportIndices[input]) ? 1 : 0;
        }
        this.cursor = (offset + OPERATIONS) & (INPUTS - 1);
        return result;
    }

    static final class BooleanArrayCache {
        private final boolean[] faceSturdy;

        BooleanArrayCache(final boolean[] faceSturdy) {
            this.faceSturdy = faceSturdy;
        }

        boolean get(final int index) {
            return this.faceSturdy[index];
        }
    }

    static final class PackedLongCache {
        private final long faceSturdy;

        PackedLongCache(final long faceSturdy) {
            this.faceSturdy = faceSturdy;
        }

        boolean get(final int index) {
            return (this.faceSturdy & 1L << index) != 0L;
        }
    }
}
