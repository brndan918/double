package org.doublemc.benchmark;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIntBiConsumer;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import org.openjdk.jmh.annotations.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
public class NatureSpawnBfsMergeBenchmark {
    private static final int[] EXPANSION_SIZES = {1, 5, 13, 29, 49, 81, 113, 149, 197};
    private static final long[][] OFFSETS = createOffsets();

    @State(Scope.Thread)
    public static class Workload {
        @Param({"1", "10", "100", "500"})
        public int players;

        @Param({"unique", "same-center", "clustered"})
        public String distribution;

        public LongArrayList[] centersByRadius;
        private long[][] originalCenters;
        public Long2IntOpenHashMap maxRadiusByCenter;
        public LongOpenHashSet seenCenters;
        public LongOpenHashSet chunks;

        @Setup(Level.Trial)
        public void setup() {
            centersByRadius = new LongArrayList[EXPANSION_SIZES.length];
            for (int i = 0; i < centersByRadius.length; i++) {
                centersByRadius[i] = new LongArrayList();
            }
            for (int i = 0; i < players; i++) {
                final int centerIndex = (i * 73) % players;
                final int x;
                final int z;
                switch (distribution) {
                    case "same-center" -> {
                        x = 0;
                        z = 0;
                    }
                    case "clustered" -> {
                        x = (centerIndex % 16) - 8;
                        z = (centerIndex / 16) - 8;
                    }
                    default -> {
                        x = centerIndex * 32;
                        z = centerIndex * 17;
                    }
                }
                centersByRadius[i % centersByRadius.length].add(chunkKey(x, z));
            }
            originalCenters = new long[centersByRadius.length][];
            for (int i = 0; i < centersByRadius.length; i++) {
                final LongArrayList centers = centersByRadius[i];
                originalCenters[i] = Arrays.copyOf(centers.elements(), centers.size());
            }
            maxRadiusByCenter = new Long2IntOpenHashMap();
            seenCenters = new LongOpenHashSet();
            chunks = new LongOpenHashSet();
            verifyEquivalentOutput();
        }

        @Setup(Level.Invocation)
        public void restoreCenterOrder() {
            for (int i = 0; i < centersByRadius.length; i++) {
                final LongArrayList centers = centersByRadius[i];
                centers.clear();
                centers.addElements(0, originalCenters[i]);
            }
        }

        private void verifyEquivalentOutput() {
            final LongOpenHashSet expected = new LongOpenHashSet();
            for (int radius = 0; radius < centersByRadius.length; radius++) {
                final LongArrayList centers = centersByRadius[radius];
                for (int i = 0; i < centers.size(); i++) {
                    expand(expected, centers.getLong(i), radius);
                }
            }

            final LongOpenHashSet actual = new LongOpenHashSet();
            final Long2IntOpenHashMap radii = new Long2IntOpenHashMap();
            for (int radius = 0; radius < centersByRadius.length; radius++) {
                final LongArrayList centers = centersByRadius[radius];
                for (int i = 0; i < centers.size(); i++) {
                    final long center = centers.getLong(i);
                    if (radius > radii.getOrDefault(center, -1)) {
                        radii.put(center, radius);
                    }
                }
            }
            final LongIterator centerIterator = radii.keySet().iterator();
            while (centerIterator.hasNext()) {
                final long center = centerIterator.nextLong();
                expand(actual, center, radii.get(center));
            }
            if (!expected.equals(actual)) {
                throw new IllegalStateException("Merged BFS output differs for " + players + " " + distribution);
            }

            final Long2IntOpenHashMap primitiveRadii = new Long2IntOpenHashMap();
            primitiveRadii.defaultReturnValue(-1);
            for (int radius = 0; radius < centersByRadius.length; radius++) {
                final LongArrayList centers = centersByRadius[radius];
                for (int i = 0; i < centers.size(); i++) {
                    final long center = centers.getLong(i);
                    final int previousRadius = primitiveRadii.putIfAbsent(center, radius);
                    if (previousRadius >= 0 && radius > previousRadius) {
                        primitiveRadii.put(center, radius);
                    }
                }
            }
            final LongOpenHashSet primitiveIterationOutput = new LongOpenHashSet();
            primitiveRadii.forEach((LongIntBiConsumer) (center, radius) -> expand(primitiveIterationOutput, center, radius));
            if (!expected.equals(primitiveIterationOutput)) {
                throw new IllegalStateException("Primitive iteration BFS output differs for " + players + " " + distribution);
            }

            final LongOpenHashSet descendingOutput = new LongOpenHashSet();
            final LongOpenHashSet uniqueCenters = new LongOpenHashSet();
            for (int radius = centersByRadius.length - 1; radius >= 0; radius--) {
                final LongArrayList centers = centersByRadius[radius];
                for (int i = 0; i < centers.size(); i++) {
                    final long center = centers.getLong(i);
                    if (uniqueCenters.add(center)) {
                        expand(descendingOutput, center, radius);
                    }
                }
            }
            if (!expected.equals(descendingOutput)) {
                throw new IllegalStateException("Descending BFS output differs for " + players + " " + distribution);
            }
        }
    }

    @Benchmark
    public int expandEachRadius(Workload workload) {
        workload.chunks.clear();
        for (int radius = 0; radius < workload.centersByRadius.length; radius++) {
            expandUniqueRadius(workload, radius);
        }
        return workload.chunks.size();
    }

    @Benchmark
    public int expandMaxRadiusOnce(Workload workload) {
        workload.chunks.clear();
        int singleRadius = -1;
        boolean multipleRadii = false;
        for (int radius = 0; radius < workload.centersByRadius.length; radius++) {
            if (workload.centersByRadius[radius].isEmpty()) {
                continue;
            }
            if (singleRadius >= 0) {
                multipleRadii = true;
                break;
            }
            singleRadius = radius;
        }
        if (!multipleRadii) {
            if (singleRadius >= 0) {
                expandUniqueRadius(workload, singleRadius);
            }
            return workload.chunks.size();
        }

        final Long2IntOpenHashMap radii = workload.maxRadiusByCenter;
        radii.clear();
        for (int radius = 0; radius < workload.centersByRadius.length; radius++) {
            final LongArrayList centers = workload.centersByRadius[radius];
            final long[] raw = centers.elements();
            for (int i = 0, size = centers.size(); i < size; i++) {
                final long center = raw[i];
                if (radius > radii.getOrDefault(center, -1)) {
                    radii.put(center, radius);
                }
            }
        }
        final LongIterator centers = radii.keySet().iterator();
        while (centers.hasNext()) {
            final long center = centers.nextLong();
            final int radius = radii.get(center);
            expand(workload.chunks, center, radius);
        }
        return workload.chunks.size();
    }

    @Benchmark
    public int expandMaxRadiusPrimitiveIteration(Workload workload) {
        workload.chunks.clear();
        int singleRadius = -1;
        boolean multipleRadii = false;
        for (int radius = 0; radius < workload.centersByRadius.length; radius++) {
            if (workload.centersByRadius[radius].isEmpty()) {
                continue;
            }
            if (singleRadius >= 0) {
                multipleRadii = true;
                break;
            }
            singleRadius = radius;
        }
        if (!multipleRadii) {
            if (singleRadius >= 0) {
                expandUniqueRadius(workload, singleRadius);
            }
            return workload.chunks.size();
        }

        final Long2IntOpenHashMap radii = workload.maxRadiusByCenter;
        radii.clear();
        radii.defaultReturnValue(-1);
        for (int radius = 0; radius < workload.centersByRadius.length; radius++) {
            final LongArrayList centers = workload.centersByRadius[radius];
            final long[] raw = centers.elements();
            for (int i = 0, size = centers.size(); i < size; i++) {
                final long center = raw[i];
                final int previousRadius = radii.putIfAbsent(center, radius);
                if (previousRadius >= 0 && radius > previousRadius) {
                    radii.put(center, radius);
                }
            }
        }
        radii.forEach((LongIntBiConsumer) (center, radius) -> expand(workload.chunks, center, radius));
        return workload.chunks.size();
    }

    @Benchmark
    public int expandMaxRadiusDescending(Workload workload) {
        workload.chunks.clear();
        workload.seenCenters.clear();
        for (int radius = workload.centersByRadius.length - 1; radius >= 0; radius--) {
            final LongArrayList centers = workload.centersByRadius[radius];
            final long[] raw = centers.elements();
            for (int i = 0, size = centers.size(); i < size; i++) {
                final long center = raw[i];
                if (workload.seenCenters.add(center)) {
                    expand(workload.chunks, center, radius);
                }
            }
        }
        return workload.chunks.size();
    }

    private static void expandUniqueRadius(Workload workload, int radius) {
        final LongArrayList centers = workload.centersByRadius[radius];
        centers.unstableSort(null);
        final long[] raw = centers.elements();
        long previous = 0L;
        boolean hasPrevious = false;
        for (int i = 0, size = centers.size(); i < size; i++) {
            final long center = raw[i];
            if (hasPrevious && center == previous) {
                continue;
            }
            expand(workload.chunks, center, radius);
            previous = center;
            hasPrevious = true;
        }
    }

    private static void expand(LongOpenHashSet chunks, long center, int radius) {
        final int x = (int) (center >> 32);
        final int z = (int) center;
        for (long offset : OFFSETS[radius]) {
            chunks.add(chunkKey(x + (int) (offset >> 32), z + (int) offset));
        }
    }

    private static long[][] createOffsets() {
        final List<Long> offsets = new ArrayList<>(EXPANSION_SIZES[EXPANSION_SIZES.length - 1]);
        offsets.add(chunkKey(0, 0));
        for (int radius = 1; offsets.size() < EXPANSION_SIZES[EXPANSION_SIZES.length - 1]; radius++) {
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) == radius) {
                        offsets.add(chunkKey(x, z));
                    }
                }
            }
        }
        final long[][] result = new long[EXPANSION_SIZES.length][];
        for (int radius = 0; radius < result.length; radius++) {
            result[radius] = new long[EXPANSION_SIZES[radius]];
            for (int i = 0; i < result[radius].length; i++) {
                result[radius][i] = offsets.get(i);
            }
        }
        return result;
    }

    private static long chunkKey(int x, int z) {
        return ((long) x << 32) | (z & 0xFFFFFFFFL);
    }
}
