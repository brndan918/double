package org.dreeam.leaf.world;

import ca.spottedleaf.moonrise.common.util.CoordinateUtils;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import org.bukkit.support.environment.LeafTest;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

@LeafTest
class NatureSpawnChunkMapTest {

    @Test
    void largestRadiusCoversDuplicateAndOverlappingCenters() {
        final LongArrayList[] centersByRadius = new LongArrayList[9];
        for (int radius = 0; radius < centersByRadius.length; radius++) {
            centersByRadius[radius] = new LongArrayList();
            centersByRadius[radius].add(CoordinateUtils.getChunkKey(0, 0));
            centersByRadius[radius].add(CoordinateUtils.getChunkKey(1, 0));
        }

        final LongOpenHashSet expected = new LongOpenHashSet();
        for (int radius = 0; radius < centersByRadius.length; radius++) {
            for (long center : centersByRadius[radius]) {
                NatureSpawnChunkMap.addBfsChunks(expected, center, radius);
            }
        }

        final LongOpenHashSet actual = new LongOpenHashSet();
        NatureSpawnChunkMap.buildMergedBfs(centersByRadius, new Long2IntOpenHashMap(), actual);
        assertEquals(expected, actual);
    }

    @Test
    void mergedBfsMatchesPerPlayerExpansionForRandomizedInputs() {
        final Random random = new Random(0x5EEDB5L);
        final Long2IntOpenHashMap maxRadiusByCenter = new Long2IntOpenHashMap();
        for (int iteration = 0; iteration < 500; iteration++) {
            final LongArrayList[] centersByRadius = new LongArrayList[9];
            for (int radius = 0; radius < centersByRadius.length; radius++) {
                centersByRadius[radius] = new LongArrayList();
            }

            final int count = random.nextInt(101);
            for (int i = 0; i < count; i++) {
                final int x = random.nextInt(21) - 10;
                final int z = random.nextInt(21) - 10;
                final int radius = random.nextInt(9);
                centersByRadius[radius].add(CoordinateUtils.getChunkKey(x, z));
            }

            final LongOpenHashSet expected = new LongOpenHashSet();
            for (int radius = 0; radius < centersByRadius.length; radius++) {
                final LongArrayList centers = centersByRadius[radius];
                for (int i = 0; i < centers.size(); i++) {
                    NatureSpawnChunkMap.addBfsChunks(expected, centers.getLong(i), radius);
                }
            }

            final LongOpenHashSet actual = new LongOpenHashSet();
            NatureSpawnChunkMap.buildMergedBfs(centersByRadius, maxRadiusByCenter, actual);
            assertEquals(expected, actual, "iteration " + iteration);
        }
    }

    @Test
    void radiusValidationPreservesNegativeSkipAndMaximumClamp() {
        assertEquals(-1, NatureSpawnChunkMap.normalizeRadius(-3));
        assertEquals(0, NatureSpawnChunkMap.normalizeRadius(0));
        assertEquals(8, NatureSpawnChunkMap.normalizeRadius(8));
        assertEquals(8, NatureSpawnChunkMap.normalizeRadius(9));
    }
}
