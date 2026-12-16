package org.dreeam.leaf.config.modules.async;

import org.dreeam.leaf.config.ConfigModule;
import org.dreeam.leaf.config.ConfigCategory;
import org.dreeam.leaf.config.LeafConfig;

public class AsyncMobSpawning extends ConfigModule {

    private static final int MAX_WORKER_THREADS = 8;

    public String basePath() {
        return ConfigCategory.ASYNC.basePath() + ".async-mob-spawning";
    }

    public static boolean enabled = false;
    public static int workerThreads = 0;
    private static boolean asyncMobSpawningInitialized;

    @Override
    public void onLoaded() {
        globalConfig.addCommentRegionBased(basePath(), """
                Whether to enable asynchronous mob-spawn count calculations.
                This does not spawn mobs asynchronously; it offloads immutable count calculations to worker threads.
                It is disabled by default in Double because gameplay, plugin, and concurrency behavior
                have not been verified. Explicitly enabling it may change natural mob counts.""",
            """
                是否启用异步生物生成数量计算.
                此功能不会异步生成生物，而是把不可变计数资料交由后台线程计算。
                由于Double尚未验证游戏行为、插件兼容和并发安全，默认关闭。
                手动启用可能改变自然生成数量.""");

        // This prevents us from changing the value during a reload.
        if (asyncMobSpawningInitialized) {
            globalConfig.getConfigSection(basePath());
            return;
        }
        asyncMobSpawningInitialized = true;

        enabled = globalConfig.getBoolean(basePath() + ".enabled", enabled);
        workerThreads = globalConfig.getInt(basePath() + ".worker-threads", workerThreads);
        if (workerThreads <= 0) {
            workerThreads = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() / 4));
        }
        workerThreads = Math.min(workerThreads, MAX_WORKER_THREADS);

        if (enabled) {
            LeafConfig.LOGGER.info("Using {} dedicated threads for mob-spawn counting", workerThreads);
        }
    }
}
