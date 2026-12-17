package org.dreeam.leaf.world;

import io.papermc.paper.configuration.WorldConfiguration;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.PatrollingMonster;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.level.entity.EntityTickList;
import net.minecraft.world.phys.Vec3;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.dreeam.leaf.util.KDTree3D;

import java.util.Arrays;
import java.util.Map;
import java.util.OptionalInt;
import java.util.function.Consumer;

public final class DespawnMap implements Consumer<Entity> {

    private static final MobCategory[] CATEGORIES = MobCategory.values();
    private static final ServerPlayer[] EMPTY_PLAYERS = {};

    private final KDTree3D tree = new KDTree3D();
    private final double[] hard = new double[CATEGORIES.length];
    private final double[] sort = new double[CATEGORIES.length];
    private final double[][] coords = new double[3][];
    private ServerPlayer[] playerSnapshot = EMPTY_PLAYERS;
    private int playerSnapshotSize;
    private double[] playerX = new double[0];
    private double[] playerY = new double[0];
    private double[] playerZ = new double[0];
    private int[] indices = new int[0];
    private boolean singlePlayer;
    private boolean difficultyIsPeaceful = true;

    public boolean tick(final ServerLevel world, final EntityTickList entityTickList) {
        if (!org.dreeam.leaf.config.modules.opt.OptimizeDespawn.enabled) {
            return false;
        }
        for (int i = 0; i < CATEGORIES.length; i++) {
            sort[i] = CATEGORIES[i].getNoDespawnDistance();
            hard[i] = CATEGORIES[i].getDespawnDistance();
        }
        boolean fallback = false;
        for (Map.Entry<MobCategory, WorldConfiguration.Entities.Spawning.DespawnRangePair> e : world.paperConfig().entities.spawning.despawnRanges.entrySet()) {
            OptionalInt softVertical = e.getValue().soft().verticalLimit.value();
            OptionalInt softHorizontal = e.getValue().soft().horizontalLimit.value();
            OptionalInt hardVertical = e.getValue().hard().verticalLimit.value();
            OptionalInt hardHorizontal = e.getValue().hard().horizontalLimit.value();
            if (softVertical.isPresent() && softHorizontal.isPresent() && softVertical.getAsInt() == softHorizontal.getAsInt()) {
                sort[e.getKey().ordinal()] = softVertical.getAsInt();
            } else if (softVertical.isPresent() || softHorizontal.isPresent()) {
                fallback = true;
            }
            if (hardVertical.isPresent() && hardHorizontal.isPresent() && hardVertical.getAsInt() == hardHorizontal.getAsInt()) {
                hard[e.getKey().ordinal()] = hardVertical.getAsInt();
            } else if (hardVertical.isPresent() || hardHorizontal.isPresent()) {
                fallback = true;
            }
        }

        this.difficultyIsPeaceful = world.getDifficulty() == Difficulty.PEACEFUL;

        if (fallback) {
            return false;
        }
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (sort[i] > 0.0) {
                sort[i] = sort[i] * sort[i];
            }
            if (hard[i] > 0.0) {
                hard[i] = hard[i] * hard[i];
            }
            if (sort[i] > hard[i]) {
                sort[i] = hard[i];
            }
        }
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
        int i = 0;
        try {
            for (int j = 0; j < playerCount; j++) {
                final ServerPlayer p = players[j];
                if (EntitySelector.PLAYER_AFFECTS_SPAWNING.test(p)) {
                    playerX[i] = p.getX();
                    playerY[i] = p.getY();
                    playerZ[i] = p.getZ();
                    i++;
                }
            }
        } finally {
            clearPlayerSnapshot(playerSnapshotSize);
        }
        this.singlePlayer = i == 1;
        if (!this.singlePlayer) {
            indices = grow(indices, i);
            coords[0] = playerX;
            coords[1] = playerY;
            coords[2] = playerZ;
            tree.build(coords, indices, i);
        }
        entityTickList.forEach(this);
        return true;
    }

    private void ensurePlayerSnapshotCapacity(int required) {
        if (playerSnapshot.length < required) {
            playerSnapshot = Arrays.copyOf(playerSnapshot, capacity(playerSnapshot.length, required));
        }
    }

    private void ensureCoordinateCapacity(int required) {
        if (playerX.length < required) {
            final int capacity = capacity(playerX.length, required);
            playerX = Arrays.copyOf(playerX, capacity);
            playerY = Arrays.copyOf(playerY, capacity);
            playerZ = Arrays.copyOf(playerZ, capacity);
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

    private boolean checkDespawn(final Entity entity) {
        EntityType<?> t = entity.getType();
        if (entity instanceof EnderDragon) {
            // [EnderDragon#checkDespawn()]
            return false;
        } else if (entity instanceof WitherBoss witherBoss) {
            // [WitherBoss#checkDespawn()]
            if (difficultyIsPeaceful && !t.isAllowedInPeaceful()) {
                return true;
            }
            witherBoss.noActionTime = 0;
            return false;
        } else if (entity instanceof final Mob mob) {
            // [Mob#checkDespawn()]
            if (difficultyIsPeaceful && !t.isAllowedInPeaceful()) {
                return true;
            }
            if (mob.isPersistenceRequired() || mob.requiresCustomPersistence()) {
                mob.noActionTime = 0;
                return false;
            }

            final int category = t.getCategory().ordinal();
            final double hardDist = this.hard[category];
            double maxDist = hardDist + 0.0001;
            if (mob instanceof PatrollingMonster) {
                // [PatrollingMonster#removeWhenFarAway]
                maxDist = Math.max(16384.0001, maxDist);
            }
            final Vec3 pos = mob.position;
            final double dist = this.singlePlayer
                ? KDTree3D.nearestSqrSinglePoint(pos.x, pos.y, pos.z, playerX[0], playerY[0], playerZ[0], maxDist)
                : this.tree.nearestSqr(pos.x, pos.y, pos.z, maxDist);
            if (dist == Double.POSITIVE_INFINITY) {
                return false;
            }
            if (dist > hardDist) {
                return mob.removeWhenFarAway(dist);
            }
            if (dist > this.sort[category]) {
                return mob.noActionTime > 600
                    && mob.getRandom().nextInt(800) == 0
                    && mob.removeWhenFarAway(dist);
            }
            mob.noActionTime = 0;
            return false;
        } else if (entity instanceof ShulkerBullet) {
            // [ShulkerBullet#checkDespawn()]
            return difficultyIsPeaceful;
        } else {
            // [Entity#checkDespawn()]
            return false;
        }
    }

    @Override
    public void accept(final Entity entity) {
        if (!entity.isRemoved() && checkDespawn(entity)) {
            entity.discard(EntityRemoveEvent.Cause.DESPAWN);
        }
    }
}
