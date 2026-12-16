package org.dreeam.leaf.config.modules.opt;

import org.dreeam.leaf.config.ConfigModule;
import org.dreeam.leaf.config.ConfigCategory;

public class EntityGoal extends ConfigModule {

    public String basePath() {
        return ConfigCategory.PERF.basePath() + ".entity-goal";
    }

    public static int chanceTarget = -1; // only all <= 10
    public static int chanceFollowParent = -1;
    public static int chanceAvoidEntity = -1;
    public static int chanceTempt = -1;
    public static int chanceEndermanLookForPlayer = -1;
    public static int suppressLookBeyondDistance = -1;

    @Override
    public void onLoaded() {
        String path = basePath() + ".start-tick-chance";
        chanceTarget = globalConfig.getInt(path + ".nearest-attackable-target", -1);
        chanceFollowParent = globalConfig.getInt(path + ".follow-parent", -1);
        chanceAvoidEntity = globalConfig.getInt(path + ".avoid-entity", -1);
        chanceTempt = globalConfig.getInt(path + ".temptation", -1);
        chanceEndermanLookForPlayer = globalConfig.getInt(path + ".enderman-look-for-player", -1);
        suppressLookBeyondDistance = globalConfig.getInt(basePath() + ".suppress-look-beyond-distance", suppressLookBeyondDistance,
            globalConfig.pickStringRegionBased("""
                Stop mobs from looking at players or other positions when the nearest non-spectator player
                is farther away than this many blocks. Negative values disable this behavior.""",
                """
                生物距最近的非旁觀者玩家超過此格數時，停止注視玩家或其他位置。負值停用此功能。"""));

        // expect nearest_attackable_target
        if (chanceFollowParent < 1) {
            chanceFollowParent = 1;
        } else {
            chanceFollowParent *= 2;
        }
        if (chanceAvoidEntity < 1) {
            chanceAvoidEntity = 1;
        } else {
            chanceAvoidEntity *= 2;
        }
        if (chanceTempt < 1) {
            chanceTempt = 1;
        } else {
            chanceTempt *= 2;
        }
        if (chanceEndermanLookForPlayer < 1) {
            chanceEndermanLookForPlayer = 1;
        } else {
            chanceEndermanLookForPlayer *= 2;
        }
    }
}
