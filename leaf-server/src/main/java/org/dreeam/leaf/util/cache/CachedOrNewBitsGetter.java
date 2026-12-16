package org.dreeam.leaf.util.cache;

import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.concurrent.atomic.LongAdder;

public class CachedOrNewBitsGetter {

    private static final int MAX_CACHED_BITSETS_PER_THREAD = 4;
    private static final int MAX_CACHED_BITSET_SIZE = 1 << 16;
    private static final ThreadLocal<ArrayDeque<BitSet>> BITSETS =
        ThreadLocal.withInitial(() -> new ArrayDeque<>(MAX_CACHED_BITSETS_PER_THREAD));

    // Process-wide counters for diagnostics only. LongAdder keeps updates cheap when
    // several worldgen threads hit the pool at once. Each counter is a fixed field,
    // so the metric set cannot grow with workload.
    private static final LongAdder HITS = new LongAdder();
    private static final LongAdder MISSES = new LongAdder();
    private static final LongAdder BYPASSES = new LongAdder();
    private static final LongAdder DROPPED_RELEASES = new LongAdder();
    private static final LongAdder DUPLICATE_RELEASES = new LongAdder();

    private CachedOrNewBitsGetter() {
    }

    /**
     * Point-in-time copy of the pool counters. Counts are cumulative since process start.
     *
     * @param hits              requests served from a thread-local idle pool
     * @param misses            poolable requests that had to allocate because the pool was empty
     * @param bypasses          requests larger than the pooling limit, always freshly allocated
     * @param droppedReleases   released sets discarded because they were oversized or the pool was full
     * @param duplicateReleases releases ignored because the set was already idle in the pool
     */
    public record PoolStats(long hits, long misses, long bypasses, long droppedReleases, long duplicateReleases) {
    }

    public static PoolStats poolStats() {
        return new PoolStats(
            HITS.sum(),
            MISSES.sum(),
            BYPASSES.sum(),
            DROPPED_RELEASES.sum(),
            DUPLICATE_RELEASES.sum()
        );
    }

    public static BitSet getCachedOrNewBitSet(int bits) {
        if (bits < 0) {
            throw new IllegalArgumentException("nbits < 0: " + bits);
        }
        if (bits > MAX_CACHED_BITSET_SIZE) {
            BYPASSES.increment();
            return new BitSet(bits);
        }

        BitSet bitSet = BITSETS.get().pollLast();
        if (bitSet == null) {
            MISSES.increment();
            return new BitSet(bits);
        }

        HITS.increment();
        bitSet.clear();
        return bitSet;
    }

    public static void releaseBitSet(BitSet bitSet) {
        bitSet.clear();
        if (bitSet.size() > MAX_CACHED_BITSET_SIZE) {
            DROPPED_RELEASES.increment();
            return;
        }

        ArrayDeque<BitSet> bitSets = BITSETS.get();
        if (bitSets.size() >= MAX_CACHED_BITSETS_PER_THREAD) {
            DROPPED_RELEASES.increment();
            return;
        }
        for (BitSet cached : bitSets) {
            if (cached == bitSet) {
                DUPLICATE_RELEASES.increment();
                return;
            }
        }
        bitSets.addLast(bitSet);
    }
}
