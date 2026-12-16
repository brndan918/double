package org.dreeam.leaf.util;

import org.dreeam.leaf.config.modules.async.AsyncMobSpawning;
import org.dreeam.leaf.config.modules.opt.DensityFunctionCompiler;
import org.dreeam.leaf.util.cache.CachedOrNewBitsGetter;

/**
 * Read-only view of Double's optional optimization switches and bounded counters.
 *
 * <p>The snapshot holds a fixed set of fields. It contains no player, world, or per-tick
 * data and is meant to be read on demand, not logged every tick.</p>
 *
 * <p>The feature flags report the configured values. They do not report whether a feature
 * has since fallen back at runtime.</p>
 */
public final class DoubleDiagnostics {

    private DoubleDiagnostics() {
    }

    /**
     * @param asyncMobSpawningConfigured     configured value of {@code async-mob-spawning.enabled}
     * @param densityFunctionCompilerConfigured configured value of {@code density-function-compiler.enabled}
     * @param densityFunctionCompilerStats  cumulative DFC compilation and fallback counters
     * @param bitSetPool                     cumulative counters for the thread-local BitSet pool
     */
    public record Snapshot(
        boolean asyncMobSpawningConfigured,
        boolean densityFunctionCompilerConfigured,
        DensityFunctionCompiler.CompilationStats densityFunctionCompilerStats,
        CachedOrNewBitsGetter.PoolStats bitSetPool
    ) {

        /**
         * Single-line summary with a fixed set of keys, suitable for an operator command or a
         * one-time startup line.
         */
        public String toSummary() {
            return "double-diagnostics"
                + " async-mob-spawning=" + onOff(this.asyncMobSpawningConfigured)
                + " density-function-compiler=" + onOff(this.densityFunctionCompilerConfigured)
                + " density-function-compiler.compile-successes=" + this.densityFunctionCompilerStats.successes()
                + " density-function-compiler.compile-failures=" + this.densityFunctionCompilerStats.failures()
                + " density-function-compiler.fallbacks=" + this.densityFunctionCompilerStats.fallbacks()
                + " bitset-pool.hits=" + this.bitSetPool.hits()
                + " bitset-pool.misses=" + this.bitSetPool.misses()
                + " bitset-pool.bypasses=" + this.bitSetPool.bypasses()
                + " bitset-pool.dropped-releases=" + this.bitSetPool.droppedReleases()
                + " bitset-pool.duplicate-releases=" + this.bitSetPool.duplicateReleases();
        }

        private static String onOff(boolean value) {
            return value ? "on" : "off";
        }
    }

    public static Snapshot snapshot() {
        return new Snapshot(
            AsyncMobSpawning.enabled,
            DensityFunctionCompiler.enabled,
            DensityFunctionCompiler.compilationStats(),
            CachedOrNewBitsGetter.poolStats()
        );
    }
}
