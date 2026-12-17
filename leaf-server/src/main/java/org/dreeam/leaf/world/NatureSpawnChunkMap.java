package org.dreeam.leaf.world;

import ca.spottedleaf.moonrise.common.util.CoordinateUtils;
import com.destroystokyo.paper.event.entity.PlayerNaturallySpawnCreaturesEvent;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.chunk.LevelChunk;
import org.dreeam.leaf.util.KDTree3D;
import org.jspecify.annotations.NullMarked;

import java.util.Arrays;
import java.util.List;

@NullMarked
public final class NatureSpawnChunkMap {
    /// breadth-first search
    ///
    /// 0 4 12 28 48 80 112 148 196
    private static final long[][] TABLE_BFS = {
        {0L},
        {0L, 4294967295L, -4294967296L, 4294967296L, 1L},
        {0L, -1L, 4294967295L, 8589934591L, -4294967296L, 4294967296L, -4294967295L, 1L, 4294967297L, 4294967294L, -8589934592L, 8589934592L, 2L},
        {0L, -1L, 4294967295L, 8589934591L, -4294967296L, 4294967296L, -4294967295L, 1L, 4294967297L, -4294967298L, -2L, 4294967294L, -4294967297L, -8589934592L, 8589934590L, 12884901886L, 12884901887L, 8589934592L, -8589934591L, 8589934593L, -8589934590L, -4294967294L, 2L, 4294967298L, 8589934594L, 4294967293L, -12884901888L, 12884901888L, 3L},
        {0L, -1L, 4294967295L, 8589934591L, -4294967296L, 4294967296L, -4294967295L, 1L, 4294967297L, -4294967298L, -2L, 4294967294L, -4294967297L, -8589934592L, 8589934590L, 12884901886L, 12884901887L, 8589934592L, -8589934591L, 8589934593L, -8589934590L, -4294967294L, 2L, 4294967298L, 8589934594L, -4294967299L, -3L, -8589934594L, -8589934593L, 4294967293L, 8589934589L, -12884901888L, -12884901887L, 12884901885L, 17179869182L, 17179869183L, 12884901888L, 12884901889L, -12884901886L, 12884901890L, -8589934589L, -4294967293L, 3L, 4294967299L, 8589934595L, 4294967292L, -17179869184L, 17179869184L, 4L},
        {0L, -1L, 4294967295L, 8589934591L, -4294967296L, 4294967296L, -4294967295L, 1L, 4294967297L, -4294967298L, -2L, 4294967294L, -4294967297L, -8589934592L, 8589934590L, 12884901886L, 12884901887L, 8589934592L, -8589934591L, 8589934593L, -8589934590L, -4294967294L, 2L, 4294967298L, 8589934594L, -8589934595L, -4294967299L, -3L, -8589934594L, -8589934593L, 4294967293L, 8589934589L, -12884901888L, -12884901887L, 12884901885L, 17179869181L, 17179869182L, 17179869183L, 12884901888L, 12884901889L, -12884901886L, 12884901890L, -12884901885L, -8589934589L, -4294967293L, 3L, 4294967299L, 8589934595L, 12884901891L, -8589934596L, -4294967300L, -12884901891L, -12884901890L, -4L, 4294967292L, -12884901889L, -17179869184L, 8589934588L, 12884901884L, -17179869183L, -17179869182L, 17179869180L, 21474836477L, 21474836478L, 21474836479L, 17179869184L, 17179869185L, 17179869186L, -17179869181L, 17179869187L, -12884901884L, -8589934588L, -4294967292L, 4L, 4294967300L, 8589934596L, 12884901892L, 4294967291L, -21474836480L, 21474836480L, 5L},
        {0L, -1L, 4294967295L, 8589934591L, -4294967296L, 4294967296L, -4294967295L, 1L, 4294967297L, -4294967298L, -2L, 4294967294L, -4294967297L, -8589934592L, 8589934590L, 12884901886L, 12884901887L, 8589934592L, -8589934591L, 8589934593L, -8589934590L, -4294967294L, 2L, 4294967298L, 8589934594L, -8589934595L, -4294967299L, -3L, -8589934594L, -8589934593L, 4294967293L, 8589934589L, -12884901888L, -12884901887L, 12884901885L, 17179869181L, 17179869182L, 17179869183L, 12884901888L, 12884901889L, -12884901886L, 12884901890L, -12884901885L, -8589934589L, -4294967293L, 3L, 4294967299L, 8589934595L, 12884901891L, -12884901892L, -8589934596L, -4294967300L, -12884901891L, -12884901890L, -4L, 4294967292L, -12884901889L, -17179869184L, 8589934588L, 12884901884L, -17179869183L, -17179869182L, 17179869180L, 21474836476L, 21474836477L, 21474836478L, 21474836479L, 17179869184L, 17179869185L, 17179869186L, -17179869181L, 17179869187L, -17179869180L, -12884901884L, -8589934588L, -4294967292L, 4L, 4294967300L, 8589934596L, 12884901892L, 17179869188L, -8589934597L, -17179869187L, -4294967301L, -5L, -17179869186L, -17179869185L, 4294967291L, 8589934587L, -21474836480L, -21474836479L, 12884901883L, 17179869179L, -21474836478L, -21474836477L, 25769803773L, 25769803774L, 25769803775L, 21474836480L, 21474836481L, 21474836482L, 21474836483L, -12884901883L, -8589934587L, -4294967291L, 5L, 4294967301L, 8589934597L, 12884901893L, 4294967290L, -25769803776L, 25769803776L, 6L},
        {0L, -1L, 4294967295L, 8589934591L, -4294967296L, 4294967296L, -4294967295L, 1L, 4294967297L, -4294967298L, -2L, 4294967294L, -4294967297L, -8589934592L, 8589934590L, 12884901886L, 12884901887L, 8589934592L, -8589934591L, 8589934593L, -8589934590L, -4294967294L, 2L, 4294967298L, 8589934594L, -8589934595L, -4294967299L, -3L, -8589934594L, -8589934593L, 4294967293L, 8589934589L, -12884901888L, -12884901887L, 12884901885L, 17179869181L, 17179869182L, 17179869183L, 12884901888L, 12884901889L, -12884901886L, 12884901890L, -12884901885L, -8589934589L, -4294967293L, 3L, 4294967299L, 8589934595L, 12884901891L, -12884901892L, -8589934596L, -4294967300L, -12884901891L, -12884901890L, -4L, 4294967292L, -12884901889L, -17179869184L, 8589934588L, 12884901884L, -17179869183L, -17179869182L, 17179869180L, 21474836476L, 21474836477L, 21474836478L, 21474836479L, 17179869184L, 17179869185L, 17179869186L, -17179869181L, 17179869187L, -17179869180L, -12884901884L, -8589934588L, -4294967292L, 4L, 4294967300L, 8589934596L, 12884901892L, 17179869188L, -12884901893L, -8589934597L, -17179869188L, -17179869187L, -4294967301L, -5L, -17179869186L, -17179869185L, 4294967291L, 8589934587L, -21474836480L, -21474836479L, 12884901883L, 17179869179L, -21474836478L, -21474836477L, 21474836475L, 25769803772L, 25769803773L, 25769803774L, 25769803775L, 21474836480L, 21474836481L, 21474836482L, 21474836483L, -21474836476L, 21474836484L, -17179869179L, -12884901883L, -8589934587L, -4294967291L, 5L, 4294967301L, 8589934597L, 12884901893L, 17179869189L, -8589934598L, -4294967302L, -21474836483L, -21474836482L, -6L, 4294967290L, -21474836481L, -25769803776L, 8589934586L, 12884901882L, -25769803775L, -25769803774L, 17179869178L, -25769803773L, 30064771069L, 30064771070L, 30064771071L, 25769803776L, 25769803777L, 25769803778L, 25769803779L, -12884901882L, -8589934586L, -4294967290L, 6L, 4294967302L, 8589934598L, 12884901894L, 4294967289L, -30064771072L, 30064771072L, 7L},
        {0L, -1L, 4294967295L, 8589934591L, -4294967296L, 4294967296L, -4294967295L, 1L, 4294967297L, -4294967298L, -2L, 4294967294L, -4294967297L, -8589934592L, 8589934590L, 12884901886L, 12884901887L, 8589934592L, -8589934591L, 8589934593L, -8589934590L, -4294967294L, 2L, 4294967298L, 8589934594L, -8589934595L, -4294967299L, -3L, -8589934594L, -8589934593L, 4294967293L, 8589934589L, -12884901888L, -12884901887L, 12884901885L, 17179869181L, 17179869182L, 17179869183L, 12884901888L, 12884901889L, -12884901886L, 12884901890L, -12884901885L, -8589934589L, -4294967293L, 3L, 4294967299L, 8589934595L, 12884901891L, -12884901892L, -8589934596L, -4294967300L, -12884901891L, -12884901890L, -4L, 4294967292L, -12884901889L, -17179869184L, 8589934588L, 12884901884L, -17179869183L, -17179869182L, 17179869180L, 21474836476L, 21474836477L, 21474836478L, 21474836479L, 17179869184L, 17179869185L, 17179869186L, -17179869181L, 17179869187L, -17179869180L, -12884901884L, -8589934588L, -4294967292L, 4L, 4294967300L, 8589934596L, 12884901892L, 17179869188L, -17179869189L, -12884901893L, -8589934597L, -17179869188L, -17179869187L, -4294967301L, -5L, -17179869186L, -17179869185L, 4294967291L, 8589934587L, -21474836480L, -21474836479L, 12884901883L, 17179869179L, -21474836478L, -21474836477L, 21474836475L, 25769803771L, 25769803772L, 25769803773L, 25769803774L, 25769803775L, 21474836480L, 21474836481L, 21474836482L, 21474836483L, -21474836476L, 21474836484L, -21474836475L, -17179869179L, -12884901883L, -8589934587L, -4294967291L, 5L, 4294967301L, 8589934597L, 12884901893L, 17179869189L, 21474836485L, -17179869190L, -12884901894L, -21474836485L, -21474836484L, -8589934598L, -4294967302L, -21474836483L, -21474836482L, -6L, 4294967290L, -21474836481L, -25769803776L, 8589934586L, 12884901882L, -25769803775L, -25769803774L, 17179869178L, 21474836474L, -25769803773L, -25769803772L, 25769803770L, 30064771067L, 30064771068L, 30064771069L, 30064771070L, 30064771071L, 25769803776L, 25769803777L, 25769803778L, 25769803779L, 25769803780L, -25769803771L, 25769803781L, -21474836474L, -17179869178L, -12884901882L, -8589934586L, -4294967290L, 6L, 4294967302L, 8589934598L, 12884901894L, 17179869190L, 21474836486L, -8589934599L, -25769803779L, -4294967303L, -7L, -25769803778L, -25769803777L, 4294967289L, 8589934585L, -30064771072L, -30064771071L, 12884901881L, 17179869177L, -30064771070L, -30064771069L, 34359738365L, 34359738366L, 34359738367L, 30064771072L, 30064771073L, 30064771074L, 30064771075L, -12884901881L, -8589934585L, -4294967289L, 7L, 4294967303L, 8589934599L, 12884901895L, 4294967288L, -34359738368L, 34359738368L, 8L}
    };
    private static final int MAX_RADIUS = 8;
    private static final int SIZE_RADIUS = 9;
    private static final ServerPlayer[] EMPTY_PLAYERS = {};
    private static final double MAX_DIST = 16384.0001;

    private final LongArrayList[] centersByRadius;
    private final Long2IntOpenHashMap maxRadiusByCenter = new Long2IntOpenHashMap();
    private final LongSet set;
    private final KDTree3D tree;
    private final double[][] coords = new double[3][];
    private ServerPlayer[] playerSnapshot = EMPTY_PLAYERS;
    private int playerSnapshotSize;
    private double[] pxl = new double[0];
    private double[] pyl = new double[0];
    private double[] pzl = new double[0];
    private int[] indices = new int[0];
    private boolean ready;

    private static final class LongSet extends LongOpenHashSet {
        private long[] key() {
            return this.key;
        }

        private boolean containsNull() {
            return this.containsNull;
        }

        private int n() {
            return this.n;
        }
    }

    public NatureSpawnChunkMap() {
        this.centersByRadius = new LongArrayList[SIZE_RADIUS];
        for (int i = 0; i < SIZE_RADIUS; i++) {
            this.centersByRadius[i] = new LongArrayList();
        }
        this.set = new LongSet();
        this.tree = new KDTree3D();
        this.ready = false;
    }

    public void clear() {
        if (!this.ready) {
            return;
        }
        for (final LongArrayList center : this.centersByRadius) {
            center.clear();
        }
        this.maxRadiusByCenter.clear();
        this.set.clear();
        this.ready = false;
    }

    ///  empty => `POSITIVE_INFINITY`
    public double nearest(final ServerLevel world, final double x, final double y, final double z) {
        if (ready) {
            return tree.nearestSqr(x, y, z, MAX_DIST);
        } else {
            Player player = world.getNearestPlayer(x, y, z, -1.0, world.purpurConfig.mobSpawningIgnoreCreativePlayers);
            return player == null ? Double.POSITIVE_INFINITY : player.distanceToSqr(x, y, z);
        }
    }

    public void tick(final ServerLevel world, final List<LevelChunk> out) {
        final ServerPlayer[] players = initPlayer(world);
        try {
            buildBfs();
            buildKdTree(world.purpurConfig.mobSpawningIgnoreCreativePlayers, players, countPlayers(players));
        } finally {
            clearPlayerSnapshot(playerSnapshotSize);
        }
        collectSpawningChunks(world.getChunkSource().fullChunksNonSync, this.set, out);
        this.ready = true;
    }

    private void buildBfs() {
        int singleRadius = -1;
        for (int radius = 0; radius < this.centersByRadius.length; radius++) {
            if (this.centersByRadius[radius].isEmpty()) {
                continue;
            }
            if (singleRadius >= 0) {
                singleRadius = -2;
                break;
            }
            singleRadius = radius;
        }
        if (singleRadius >= 0) {
            this.maxRadiusByCenter.clear();
            buildBfs(singleRadius);
            return;
        }
        if (singleRadius == -1) {
            this.maxRadiusByCenter.clear();
            return;
        }
        buildMergedBfs(this.centersByRadius, this.maxRadiusByCenter, this.set);
    }

    private void buildBfs(final int index) {
        final LongArrayList list = this.centersByRadius[index];
        final int size = deduplicate(list);
        final long[] raw = list.elements();
        for (int i = 0; i < size; i++) {
            addBfsChunks(this.set, raw[i], index);
        }
    }

    private static int deduplicate(final LongArrayList list) {
        final int count = list.size();
        if (count == 0) {
            return 0;
        }
        list.unstableSort(null);
        final long[] raw = list.elements();
        int size = 0;
        for (int i = 1; i < count; i++) {
            final long current = raw[i];
            if (current != raw[size]) {
                raw[++size] = current;
            }
        }
        return size + 1;
    }

    static void buildMergedBfs(final LongArrayList[] centersByRadius,
                               final Long2IntOpenHashMap maxRadiusByCenter,
                               final LongOpenHashSet chunks) {
        maxRadiusByCenter.clear();
        for (int radius = 0; radius < centersByRadius.length; radius++) {
            final LongArrayList centers = centersByRadius[radius];
            final long[] raw = centers.elements();
            for (int i = 0, size = centers.size(); i < size; i++) {
                final long center = raw[i];
                if (radius > maxRadiusByCenter.getOrDefault(center, -1)) {
                    maxRadiusByCenter.put(center, radius);
                }
            }
        }

        final LongIterator centers = maxRadiusByCenter.keySet().iterator();
        while (centers.hasNext()) {
            final long center = centers.nextLong();
            addBfsChunks(chunks, center, maxRadiusByCenter.get(center));
        }
    }

    static void addBfsChunks(final LongOpenHashSet chunks, final long center, final int radius) {
        final int cx = CoordinateUtils.getChunkX(center);
        final int cz = CoordinateUtils.getChunkZ(center);
        for (final long offset : TABLE_BFS[radius]) {
            final int dx = CoordinateUtils.getChunkX(offset);
            final int dz = CoordinateUtils.getChunkZ(offset);
            chunks.add(CoordinateUtils.getChunkKey(cx + dx, cz + dz));
        }
    }

    private ServerPlayer[] initPlayer(final ServerLevel world) {
        final int expectedPlayerCount = world.players().size();
        ensurePlayerSnapshotCapacity(expectedPlayerCount);
        final ServerPlayer[] previousPlayerSnapshot = this.playerSnapshot;
        final ServerPlayer[] players = world.players().toArray(previousPlayerSnapshot);
        if (players != previousPlayerSnapshot) {
            this.playerSnapshot = players;
        }
        final int playerCount = countPlayers(players);
        playerSnapshotSize = Math.max(playerSnapshotSize, playerCount);
        for (int i = 0; i < playerCount; i++) {
            final ServerPlayer player = players[i];
            if (player.isSpectator()) {
                continue;
            }
            PlayerNaturallySpawnCreaturesEvent event = player.playerNaturallySpawnedEvent;
            if (event == null || event.isCancelled()) {
                continue;
            }
            int range = normalizeRadius(event.getSpawnRadius());
            if (range < 0) {
                continue;
            }
            this.centersByRadius[range].add(player.chunkPosition().longKey());
        }
        return players;
    }

    static int normalizeRadius(final int radius) {
        return radius < 0 ? -1 : Math.min(radius, MAX_RADIUS);
    }

    private void buildKdTree(final boolean ignoreCreativePlayers, final ServerPlayer[] players, final int playerCount) {
        ensureCoordinateCapacity(playerCount);
        int i = 0;
        for (int playerIndex = 0; playerIndex < playerCount; playerIndex++) {
            final ServerPlayer p = players[playerIndex];
            if (!p.isSpectator() && !(ignoreCreativePlayers && p.isCreative())) {
                pxl[i] = p.getX();
                pyl[i] = p.getY();
                pzl[i] = p.getZ();
                i++;
            }
        }
        indices = grow(indices, i);
        coords[0] = pxl;
        coords[1] = pyl;
        coords[2] = pzl;
        this.tree.build(coords, indices, i);
    }

    private void ensurePlayerSnapshotCapacity(int required) {
        if (playerSnapshot.length < required) {
            playerSnapshot = Arrays.copyOf(playerSnapshot, capacity(playerSnapshot.length, required));
        }
    }

    private void ensureCoordinateCapacity(int required) {
        if (pxl.length < required) {
            final int capacity = capacity(pxl.length, required);
            pxl = Arrays.copyOf(pxl, capacity);
            pyl = Arrays.copyOf(pyl, capacity);
            pzl = Arrays.copyOf(pzl, capacity);
        }
    }

    private static int[] grow(int[] values, int required) {
        return values.length < required ? Arrays.copyOf(values, capacity(values.length, required)) : values;
    }

    private static int capacity(int current, int required) {
        final int grown = Math.max(8, current + (current >> 1));
        return Math.max(grown, required);
    }

    private static int countPlayers(ServerPlayer[] players) {
        int count = 0;
        while (count < players.length && players[count] != null) {
            count++;
        }
        return count;
    }

    private void clearPlayerSnapshot(int used) {
        Arrays.fill(playerSnapshot, 0, Math.min(used, playerSnapshot.length), null);
        playerSnapshotSize = 0;
    }

    private static void collectSpawningChunks(final ChunkCache<LevelChunk> chunks,
                                              final LongSet set,
                                              final List<LevelChunk> out) {
        long[] key = set.key();
        int n = set.n();
        if (set.containsNull()) {
            LevelChunk chunk = chunks.getMiss(key[n]);
            if (chunk != null && chunk.moonrise$getChunkHolder().getChunkStatus().isOrAfter(FullChunkStatus.ENTITY_TICKING)) {
                out.add(chunk);
            }
        }
        for (int pos = n; pos-- != 0; ) {
            if ((key[pos]) != 0L) {
                LevelChunk chunk = chunks.getMiss(key[pos]);
                if (chunk != null && chunk.moonrise$getChunkHolder().getChunkStatus().isOrAfter(FullChunkStatus.ENTITY_TICKING)) {
                    out.add(chunk);
                }
            }
        }
    }
}
