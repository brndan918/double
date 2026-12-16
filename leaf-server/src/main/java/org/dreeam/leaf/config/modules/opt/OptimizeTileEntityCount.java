package org.dreeam.leaf.config.modules.opt;

import org.dreeam.leaf.config.ConfigCategory;
import org.dreeam.leaf.config.ConfigModule;

public class OptimizeTileEntityCount extends ConfigModule {

    public String basePath() {
        return ConfigCategory.PERF.basePath();
    }

    public static boolean enabled = false;

    @Override
    public void onLoaded() {
        enabled = globalConfig.getBoolean(basePath() + ".optimize-tile-entity-count", enabled, globalConfig.pickStringRegionBased("""
                Use the number of currently ticking block entities for World#getTileEntityCount instead of scanning visible chunks. This may exclude loaded block entities that are not currently ticking.""",
            """
                使用当前正在 tick 的方块实体数量作为 World#getTileEntityCount 的值，而不扫描可见区块。这可能会遗漏已加载但当前不参与 tick 的方块实体。"""));
    }
}
