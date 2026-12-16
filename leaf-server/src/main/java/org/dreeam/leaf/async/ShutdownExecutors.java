package org.dreeam.leaf.async;

import net.minecraft.server.MinecraftServer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.dreeam.leaf.async.path.AsyncPathProcessor;
import org.dreeam.leaf.async.tracker.AsyncTracker;

import java.util.concurrent.TimeUnit;

public class ShutdownExecutors {

    public static final Logger LOGGER = LogManager.getLogger("Leaf");

    public static void shutdown(MinecraftServer server) {
        if (server.mobSpawnExecutor != null) {
            LOGGER.info("Waiting for mob spawning workers to shut down...");
            server.mobSpawnExecutor.shutdown();
            try {
                if (!server.mobSpawnExecutor.awaitTermination(3L, TimeUnit.SECONDS)) {
                    LOGGER.warn("Mob spawning workers did not stop in time; cancelling queued work.");
                    server.mobSpawnExecutor.shutdownNow();
                }
            } catch (InterruptedException exception) {
                server.mobSpawnExecutor.shutdownNow();
                Thread.currentThread().interrupt();
                LOGGER.warn("Interrupted while waiting for mob spawning workers to shut down.", exception);
            }
        }

        FeatureCoreExecutors.shutdownChunkGeneration();

        if (AsyncPlayerDataSaving.IO_POOL != null) {
            LOGGER.info("Waiting for player I/O executor to shutdown...");
            AsyncPlayerDataSaving.IO_POOL.shutdown();
            try {
                AsyncPlayerDataSaving.IO_POOL.awaitTermination(60L, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
            }
        }

        if (AsyncTracker.TRACKER_EXECUTOR != null) {
            LOGGER.info("Waiting for entity tracker executor to shutdown...");
            AsyncTracker.TRACKER_EXECUTOR.shutdown();
            try {
                AsyncTracker.TRACKER_EXECUTOR.join(10_000L);
            } catch (InterruptedException ignored) {
            }
        }

        if (AsyncPathProcessor.PATH_PROCESSING_EXECUTOR != null) {
            LOGGER.info("Waiting for mob pathfinding executor to shutdown...");
            AsyncPathProcessor.PATH_PROCESSING_EXECUTOR.shutdown();
            try {
                AsyncPathProcessor.PATH_PROCESSING_EXECUTOR.awaitTermination(10L, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
            }
        }
    }
}
