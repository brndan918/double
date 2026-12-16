package org.dreeam.leaf.config.modules.opt;

import org.dreeam.leaf.config.ConfigModule;
import org.dreeam.leaf.config.ConfigCategory;

public class OptimizeBlockEntities extends ConfigModule {

    public String basePath() {
        return ConfigCategory.PERF.basePath();
    }

    public static boolean enabled = true;

    @Override
    public void onLoaded() {
        // Transfer old config
        Boolean optimiseBlockEntities = globalConfig.getBoolean(basePath() + ".optimise-block-entities");
        if (optimiseBlockEntities != null) {
            enabled = optimiseBlockEntities;
        }

        enabled = globalConfig.getBoolean(basePath() + ".optimize-block-entities", enabled);
    }
}
