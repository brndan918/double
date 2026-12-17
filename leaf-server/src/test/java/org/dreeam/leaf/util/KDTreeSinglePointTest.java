package org.dreeam.leaf.util;

import org.bukkit.support.environment.LeafTest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@LeafTest
class KDTreeSinglePointTest {

    @Test
    void twoDimensionalSinglePointMatchesTreeDistanceAndBounds() {
        final double[][] coords = {{-128.25}, {73.5}};
        final KDTree2D tree = new KDTree2D();
        tree.build(coords, new int[1]);
        final double exactDistance = square(coords[0][0] - 12.75) + square(coords[1][0] + 9.5);

        assertMatches2D(tree, coords, 12.75, -9.5, 0.0);
        assertMatches2D(tree, coords, 12.75, -9.5, Math.nextDown(exactDistance));
        assertMatches2D(tree, coords, 12.75, -9.5, exactDistance);
        assertMatches2D(tree, coords, 12.75, -9.5, Math.nextUp(exactDistance));
        assertMatches2D(tree, coords, -128.25, 73.5, Double.POSITIVE_INFINITY);
    }

    @Test
    void threeDimensionalSinglePointMatchesTreeDistanceAndBounds() {
        final double[][] coords = {{-128.25}, {73.5}, {2048.125}};
        final KDTree3D tree = new KDTree3D();
        tree.build(coords, new int[1]);
        final double exactDistance = square(coords[0][0] - 12.75)
            + square(coords[1][0] + 9.5)
            + square(coords[2][0] - 2048.5);

        assertMatches3D(tree, coords, 12.75, -9.5, 2048.5, 0.0);
        assertMatches3D(tree, coords, 12.75, -9.5, 2048.5, Math.nextDown(exactDistance));
        assertMatches3D(tree, coords, 12.75, -9.5, 2048.5, exactDistance);
        assertMatches3D(tree, coords, 12.75, -9.5, 2048.5, Math.nextUp(exactDistance));
        assertMatches3D(tree, coords, -128.25, 73.5, 2048.125, Double.POSITIVE_INFINITY);
    }

    private static void assertMatches2D(KDTree2D tree, double[][] coords, double tx, double ty, double bound) {
        assertEquals(
            tree.nearestSqr(tx, ty, bound),
            KDTree2D.nearestSqrSinglePoint(tx, ty, coords[0][0], coords[1][0], bound),
            0.0
        );
    }

    private static void assertMatches3D(KDTree3D tree, double[][] coords, double tx, double ty, double tz, double bound) {
        assertEquals(
            tree.nearestSqr(tx, ty, tz, bound),
            KDTree3D.nearestSqrSinglePoint(tx, ty, tz, coords[0][0], coords[1][0], coords[2][0], bound),
            0.0
        );
    }

    private static double square(double value) {
        return value * value;
    }
}
