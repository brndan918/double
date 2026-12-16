package org.dreeam.leaf.config;

import org.bukkit.support.environment.LeafTest;
import org.dreeam.leaf.config.modules.opt.DensityFunctionCompiler;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@LeafTest
class ConfigModuleClassFilterTest {

    @Test
    void onlyConcreteConfigModulesAreInitialized() {
        assertTrue(ConfigModule.isModuleClass(DensityFunctionCompiler.class));
        assertFalse(ConfigModule.isModuleClass(DensityFunctionCompiler.CompilationStats.class));
    }
}
