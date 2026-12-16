package org.dreeam.leaf.async;

import ca.spottedleaf.concurrentutil.executor.thread.BalancedPrioritisedThreadPool;
import ca.spottedleaf.moonrise.common.util.MoonriseCommon;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import net.minecraft.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.dreeam.leaf.config.modules.async.AsyncChunkGenerationCore;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.TimeUnit;

public final class FeatureCoreExecutors {

    private static final Logger LOGGER = LogManager.getLogger("Leaf");
    private static @Nullable BalancedPrioritisedThreadPool chunkGenerationPool;
    private static @Nullable BalancedPrioritisedThreadPool.OrderedStreamGroup chunkGenerationGroup;

    private FeatureCoreExecutors() {
    }

    public static BalancedPrioritisedThreadPool.OrderedStreamGroup.Queue createChunkGenerationQueue() {
        if (!AsyncChunkGenerationCore.enabled) {
            return MoonriseCommon.SERVER_GROUP.createExecutor();
        }

        synchronized (FeatureCoreExecutors.class) {
            if (chunkGenerationPool == null) {
                chunkGenerationPool = new BalancedPrioritisedThreadPool(
                    MoonriseCommon.WORKER_QUEUE_HOLD_TIME,
                    new ThreadFactoryBuilder()
                        .setNameFormat("Triple Chunk Generation Worker - %d")
                        .setPriority(Thread.NORM_PRIORITY - 1)
                        .setUncaughtExceptionHandler(Util::onThreadException)
                        .build()
                );
                chunkGenerationPool.adjustThreadCount(AsyncChunkGenerationCore.workerThreads);
                chunkGenerationGroup = chunkGenerationPool.createOrderedStreamGroup();
            }
            return chunkGenerationGroup.createExecutor();
        }
    }

    public static void shutdownChunkGeneration() {
        final BalancedPrioritisedThreadPool pool;
        synchronized (FeatureCoreExecutors.class) {
            pool = chunkGenerationPool;
            chunkGenerationPool = null;
            chunkGenerationGroup = null;
        }
        if (pool == null) {
            return;
        }

        LOGGER.info("Waiting for dedicated chunk generation workers to shut down...");
        pool.shutdown(false);
        if (!pool.join(TimeUnit.SECONDS.toMillis(60L))) {
            LOGGER.error("Dedicated chunk generation workers did not stop in time; halting the pool.");
            pool.halt(false);
        }
    }
}
