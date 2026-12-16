package org.dreeam.leaf.world;

import org.bukkit.support.environment.LeafTest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@LeafTest
class LookGoalSuppressionTest {

    @Test
    void distanceThresholdIsInclusiveAndUsesThreeDimensions() {
        assertFalse(LookGoalSuppression.isBeyondDistance(10.0, 0.0, 0.0, 10));
        assertTrue(LookGoalSuppression.isBeyondDistance(10.01, 0.0, 0.0, 10));
        assertTrue(LookGoalSuppression.isBeyondDistance(0.0, 0.0, 10.01, 10));
    }

    @Test
    void negativeDistanceDisablesSuppression() {
        assertFalse(LookGoalSuppression.isBeyondDistance(100.0, 100.0, 100.0, -1));
    }
}
