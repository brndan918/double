package org.dreeam.leaf.config.modules.async;

import org.dreeam.leaf.config.ConfigCategory;
import org.dreeam.leaf.config.ConfigModule;
import org.dreeam.leaf.config.LeafConfig;

public class AsyncChunkGenerationCore extends ConfigModule {

    private static final int MAX_WORKER_THREADS = 8;
    private static boolean initialized;

    public static boolean enabled = false;
    public static int workerThreads = 0;

    public String basePath() {
        return ConfigCategory.ASYNC.basePath() + ".chunk-generation-core";
    }

    @Override
    public void onLoaded() {
        globalConfig.addCommentRegionBased(basePath(), """
                Run parallel-safe chunk generation on a dedicated worker pool instead of sharing the server chunk worker pool.
                Disabled by default; enabling it changes worker scheduling and increases total worker threads.
                """, """
                將可平行生成的區塊工作改由專用執行緒池執行，不與伺服器一般區塊工作共用執行緒。
                預設關閉；啟用會改變工作排程並增加伺服器工作執行緒總數。
                """);

        if (initialized) {
            globalConfig.getConfigSection(basePath());
            return;
        }
        initialized = true;

        enabled = globalConfig.getBoolean(basePath() + ".enabled", enabled);
        workerThreads = globalConfig.getInt(basePath() + ".worker-threads", workerThreads);
        if (workerThreads <= 0) {
            workerThreads = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() / 4));
        }
        workerThreads = Math.min(workerThreads, MAX_WORKER_THREADS);

        if (enabled) {
            LeafConfig.LOGGER.info("Using {} dedicated threads for chunk generation", workerThreads);
        }
    }
}
