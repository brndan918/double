package net.minecraft.world.level;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.MobCategory;
import org.bukkit.support.environment.LeafTest;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;

@LeafTest
class NaturalSpawnerAsyncTest {

    @Test
    void parallelSnapshotAggregationMatchesSequentialAggregation() {
        List<NaturalSpawner.SpawnCountInput> inputs = List.of(
            new NaturalSpawner.SpawnCountInput(new BlockPos(1, 64, 1), ChunkPos.pack(0, 0), MobCategory.MONSTER, 0.25),
            new NaturalSpawner.SpawnCountInput(new BlockPos(2, 64, 2), ChunkPos.pack(0, 0), MobCategory.MONSTER, 0.5),
            new NaturalSpawner.SpawnCountInput(new BlockPos(17, 64, 1), ChunkPos.pack(1, 0), MobCategory.CREATURE, 1.0),
            new NaturalSpawner.SpawnCountInput(new BlockPos(33, 64, 1), ChunkPos.pack(2, 0), MobCategory.MONSTER, 0.0),
            new NaturalSpawner.SpawnCountInput(new BlockPos(34, 64, 1), ChunkPos.pack(2, 0), MobCategory.AMBIENT, 0.75)
        );
        NaturalSpawner.SpawnState expected = NaturalSpawner.createStateFromSnapshots(42, inputs);

        ExecutorService executor = Executors.newFixedThreadPool(3);
        try {
            NaturalSpawner.SpawnState actual = NaturalSpawner.createStateAsync(42, inputs, executor, 3).join();

            assertEquals(expected.getSpawnableChunkCount(), actual.getSpawnableChunkCount());
            assertEquals(expected.getMobCategoryCounts(), actual.getMobCategoryCounts());
            assertChunkCapsEqual(expected.chunkCap, actual.chunkCap);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void emptySnapshotProducesStateWithoutSubmittingWorkerTasks() {
        NaturalSpawner.SpawnState state = NaturalSpawner.createStateAsync(7, List.of(), command -> {
            throw new AssertionError("An empty snapshot must not submit work");
        }, 4).join();

        assertEquals(7, state.getSpawnableChunkCount());
        assertEquals(0, state.getMobCategoryCounts().size());
        assertEquals(0, state.chunkCap.size());
    }

    @Test
    void mergingPotentialChargesPreservesInputOrder() {
        BlockPos first = new BlockPos(1, 64, 1);
        BlockPos second = new BlockPos(8, 64, 1);
        BlockPos target = new BlockPos(4, 64, 1);
        PotentialCalculator expected = new PotentialCalculator();
        expected.addCharge(first, 0.25);
        expected.addCharge(second, 0.75);

        PotentialCalculator merged = new PotentialCalculator();
        merged.addCharge(first, 0.25);
        PotentialCalculator nextPartition = new PotentialCalculator();
        nextPartition.addCharge(second, 0.75);
        merged.addChargesFrom(nextPartition);

        assertEquals(expected.getPotentialEnergyChange(target, 1.0), merged.getPotentialEnergyChange(target, 1.0));
    }

    private static void assertChunkCapsEqual(
        it.unimi.dsi.fastutil.longs.Long2ObjectMap<int[]> expected,
        it.unimi.dsi.fastutil.longs.Long2ObjectMap<int[]> actual
    ) {
        assertEquals(expected.size(), actual.size());
        for (Long2ObjectMap.Entry<int[]> entry : expected.long2ObjectEntrySet()) {
            int[] actualCounts = actual.get(entry.getLongKey());
            if (actualCounts == null) {
                throw new AssertionError("Missing chunk cap for " + entry.getLongKey());
            }
            assertEquals(toList(entry.getValue()), toList(actualCounts));
        }
    }

    private static List<Integer> toList(int[] values) {
        List<Integer> result = new ArrayList<>(values.length);
        for (int value : values) {
            result.add(value);
        }
        return result;
    }
}
