package org.dreeam.leaf.world;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

import java.util.function.Predicate;

public final class LookGoalSuppression {

    private static final Predicate<Entity> ELIGIBLE_PLAYERS =
        EntitySelector.NO_SPECTATORS.and(EntitySelector.ENTITY_STILL_ALIVE);

    private LookGoalSuppression() {
    }

    public static boolean shouldSuppress(Mob mob, int maxDistance) {
        if (maxDistance < 0) {
            return false;
        }

        Player nearestPlayer = mob.level().getNearestPlayer(
            mob.getX(),
            mob.getY(),
            mob.getZ(),
            -1.0,
            ELIGIBLE_PLAYERS
        );
        if (nearestPlayer == null) {
            return true;
        }

        return isBeyondDistance(
            nearestPlayer.getX() - mob.getX(),
            nearestPlayer.getY() - mob.getY(),
            nearestPlayer.getZ() - mob.getZ(),
            maxDistance
        );
    }

    static boolean isBeyondDistance(double dx, double dy, double dz, int maxDistance) {
        if (maxDistance < 0) {
            return false;
        }

        double distanceSquared = dx * dx + dy * dy + dz * dz;
        double maxDistanceSquared = (double) maxDistance * maxDistance;
        return distanceSquared > maxDistanceSquared;
    }
}
