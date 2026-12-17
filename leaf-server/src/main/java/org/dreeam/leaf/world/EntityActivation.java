package org.dreeam.leaf.world;

import ca.spottedleaf.moonrise.patches.chunk_system.level.entity.EntityLookup;
import io.papermc.paper.entity.activation.ActivationType;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.dreeam.leaf.config.modules.opt.DynamicActivationofBrain;
import org.dreeam.leaf.util.KDTree2D;
import org.dreeam.leaf.util.KDTree3D;

import java.util.Arrays;

public final class EntityActivation {
    private static final ActivationType[] ACTIVATION_TYPES = ActivationType.values();
    private static final ServerPlayer[] EMPTY_PLAYERS = {};

    private final ObjectArrayList<Entity> entityListCache = new ObjectArrayList<>();
    private final LongOpenHashSet chunks = new LongOpenHashSet();
    private final KDTree2D kdTree2 = new KDTree2D();
    private final KDTree3D kdTree3 = new KDTree3D();
    private final double[] ranges = new double[ACTIVATION_TYPES.length];
    private final double[][] coords2 = new double[2][];
    private final double[][] coords3 = new double[3][];
    private ServerPlayer[] playerSnapshot = EMPTY_PLAYERS;
    private int playerSnapshotSize;
    private double[] pxl = new double[0];
    private double[] pyl = new double[0];
    private double[] pzl = new double[0];
    private int[] indices = new int[0];

    public void activateEntities(ServerLevel world) {
        final int miscActivationRange = world.spigotConfig.miscActivationRange;
        final int raiderActivationRange = world.spigotConfig.raiderActivationRange;
        final int animalActivationRange = world.spigotConfig.animalActivationRange;
        final int monsterActivationRange = world.spigotConfig.monsterActivationRange;
        final int waterActivationRange = world.spigotConfig.waterActivationRange;
        final int flyingActivationRange = world.spigotConfig.flyingMonsterActivationRange;
        final int villagerActivationRange = world.spigotConfig.villagerActivationRange;

        world.wakeupInactiveRemainingAnimals = Math.min(world.wakeupInactiveRemainingAnimals + 1, world.spigotConfig.wakeUpInactiveAnimals);
        world.wakeupInactiveRemainingVillagers = Math.min(world.wakeupInactiveRemainingVillagers + 1, world.spigotConfig.wakeUpInactiveVillagers);
        world.wakeupInactiveRemainingMonsters = Math.min(world.wakeupInactiveRemainingMonsters + 1, world.spigotConfig.wakeUpInactiveMonsters);
        world.wakeupInactiveRemainingFlying = Math.min(world.wakeupInactiveRemainingFlying + 1, world.spigotConfig.wakeUpInactiveFlying);

        int maxRange = Math.max(monsterActivationRange, animalActivationRange);
        maxRange = Math.max(maxRange, raiderActivationRange);
        maxRange = Math.max(maxRange, miscActivationRange);
        maxRange = Math.max(maxRange, flyingActivationRange);
        maxRange = Math.max(maxRange, waterActivationRange);
        maxRange = Math.max(maxRange, villagerActivationRange);
        maxRange = Math.min((world.spigotConfig.simulationDistance << 4) - 8, maxRange);

        final double[] ranges = this.ranges;
        Arrays.fill(ranges, 0.0);
        ranges[ActivationType.WATER.ordinal()] = waterActivationRange;
        ranges[ActivationType.FLYING_MONSTER.ordinal()] = flyingActivationRange;
        ranges[ActivationType.VILLAGER.ordinal()] = villagerActivationRange;
        ranges[ActivationType.MONSTER.ordinal()] = monsterActivationRange;
        ranges[ActivationType.ANIMAL.ordinal()] = animalActivationRange;
        ranges[ActivationType.RAIDER.ordinal()] = raiderActivationRange;
        ranges[ActivationType.MISC.ordinal()] = miscActivationRange;
        for (int i = 0; i < ranges.length; i++) {
            if (ranges[i] > 0.0) {
                ranges[i] = ranges[i] * ranges[i];
            }
        }

        final long currentTick = MinecraftServer.currentTick; // cast to long
        final ObjectArrayList<Entity> entities = this.entityListCache;
        final LongOpenHashSet chunks = this.chunks;
        final ca.spottedleaf.moonrise.patches.chunk_system.level.entity.EntityLookup lookup = ((ca.spottedleaf.moonrise.patches.chunk_system.level.ChunkSystemLevel) world).moonrise$getEntityLookup();
        final KDTree2D kdTree2 = this.kdTree2;
        final KDTree3D kdTree3 = this.kdTree3;
        final boolean tickMarkers = world.paperConfig().entities.markers.tick;
        final boolean dab = DynamicActivationofBrain.enabled;
        int playerSize = 0;
        final int expectedPlayerCount = world.players().size();
        ensurePlayerSnapshotCapacity(expectedPlayerCount);
        final ServerPlayer[] previousPlayerSnapshot = this.playerSnapshot;
        final ServerPlayer[] players = world.players().toArray(previousPlayerSnapshot);
        if (players != previousPlayerSnapshot) {
            this.playerSnapshot = players;
        }
        final int playerCount = countPlayers(players);
        playerSnapshotSize = Math.max(playerSnapshotSize, playerCount);
        ensureCoordinateCapacity(playerCount);
        for (int i = 0; i < playerCount; i++) {
            final ServerPlayer p = players[i];
            p.activatedTick = currentTick;
            if (world.spigotConfig.ignoreSpectatorActivation && p.isSpectator()) {
                continue;
            }
            if (!world.purpurConfig.idleTimeoutTickNearbyEntities && p.isAfk()) {
                continue; // Purpur - AFK API
            }
            players[playerSize] = p;
            pxl[playerSize] = p.getX();
            pyl[playerSize] = p.getY();
            pzl[playerSize] = p.getZ();
            playerSize++;
        }

        if (playerSize == 0) {
            clearPlayerSnapshot(playerSnapshotSize);
            entities.clear();
            chunks.clear();
            return;
        }

        ensureCoordinateCapacity(playerSize);
        final boolean singlePlayer = playerSize == 1;
        if (!singlePlayer) {
            indices = grow(indices, playerSize);
            coords2[0] = pxl;
            coords2[1] = pzl;
            kdTree2.build(coords2, indices, playerSize);
            if (dab) {
                coords3[0] = pxl;
                coords3[1] = pyl;
                coords3[2] = pzl;
                kdTree3.build(coords3, indices, playerSize);
            }
        }

        final double worldHeight = world.getHeight();
        try {
            getEntities(world, players, playerSize, maxRange, worldHeight, lookup, chunks, entities);
        } finally {
            clearPlayerSnapshot(playerSnapshotSize);
        }
        final Object[] raw = entities.elements();
        final int size = entities.size();

        if (size != 0) {
            activateEntities(size,
                raw,
                tickMarkers,
                currentTick,
                ranges,
                kdTree2,
                dab,
                DynamicActivationofBrain.dontEnableIfInWater,
                kdTree3,
                DynamicActivationofBrain.startDistanceSquared,
                Math.pow(2.0, -DynamicActivationofBrain.activationDistanceMod),
                DynamicActivationofBrain.maximumActivationPrio,
                singlePlayer,
                pxl[0],
                pyl[0],
                pzl[0]
            );
        }
        entities.clear();
        chunks.clear();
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

    private static void activateEntities(
        int size,
        Object[] entities,
        boolean tickMarkers,
        long currentTick,
        double[] ranges,
        KDTree2D kdTree2,
        boolean dab,
        boolean dontEnableIfInWater,
        KDTree3D kdTree3,
        double startSq,
        double scale,
        int maxPriority,
        boolean singlePlayer,
        double singlePlayerX,
        double singlePlayerY,
        double singlePlayerZ
    ) {
        for (int i = 0; i < size; i++) {
            final Entity entity = (Entity) entities[i];
            if (!tickMarkers && entity instanceof Marker) {
                continue;
            }
            if (currentTick <= entity.activatedTick) {
                continue;
            }
            final Vec3 p = entity.position;
            if (entity.defaultActivationState) {
                entity.activatedTick = currentTick;
            } else {
                final double max = ranges[entity.activationType.ordinal()];
                final double near = singlePlayer
                    ? KDTree2D.nearestSqrSinglePoint(p.x, p.z, singlePlayerX, singlePlayerZ, max)
                    : kdTree2.nearestSqr(p.x, p.z, max);
                if (near != max) {
                    entity.activatedTick = currentTick;
                }
            }
            final int priority;
            if (dab
                && entity.getType().dabEnabled
                && (!dontEnableIfInWater || !entity.isInWater() || (entity instanceof WaterAnimal || (entity instanceof final LivingEntity livingEntity && livingEntity.canBreatheUnderwater())))) {
                final double distSq = singlePlayer
                    ? KDTree3D.nearestSqrSinglePoint(p.x, p.y, p.z, singlePlayerX, singlePlayerY, singlePlayerZ, 16384.0)
                    : kdTree3.nearestSqr(p.x, p.y, p.z, 16384.0);
                //noinspection MathClampMigration
                priority = distSq > startSq ? Math.min(maxPriority, Math.max((int) (distSq * scale), 1)) : 1;
            } else {
                priority = 1;
            }
            entity.activatedPriority = priority;
        }
    }

    private static void getEntities(ServerLevel world, ServerPlayer[] players, int playerSize, int maxRange, double worldHeight, EntityLookup lookup, LongOpenHashSet chunks, ObjectArrayList<Entity> entities) {
        for (int k = 0; k < playerSize; k++) {
            final ServerPlayer player = players[k];
            final AABB box = player.getBoundingBox().inflate(maxRange, worldHeight, maxRange);
            lookup.leaf$getEntities(box, chunks, entities);
            ca.spottedleaf.moonrise.common.PlatformHooks.get().addToGetEntities(world, null, box, null, entities);
        }
    }
}
