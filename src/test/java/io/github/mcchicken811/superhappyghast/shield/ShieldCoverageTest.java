package io.github.mcchicken811.superhappyghast.shield;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShieldCoverageTest {
    private static final double HALF = 2.0;

    @Test
    void headingPicksTheSideHit() {
        // Moving toward the ghast's back means coming at its face, and so on.
        assertEquals(ShieldSide.FRONT.slot(1), ShieldCoverage.slotFor(0, 3, 0, -1, 0, HALF));
        assertEquals(ShieldSide.BACK.slot(1), ShieldCoverage.slotFor(0, -3, 0, 1, 0, HALF));
        assertEquals(ShieldSide.LEFT.slot(1), ShieldCoverage.slotFor(3, 0, -1, 0, 0, HALF));
        assertEquals(ShieldSide.RIGHT.slot(1), ShieldCoverage.slotFor(-3, 0, 1, 0, 0, HALF));
    }

    @Test
    void positionAlongTheSidePicksOneOfThree() {
        // Front and back count from the ghast's left. The sides count from the front.
        assertEquals(ShieldSide.FRONT.slot(0), ShieldCoverage.slotFor(1.5, 3, 0, -1, 0, HALF));
        assertEquals(ShieldSide.FRONT.slot(2), ShieldCoverage.slotFor(-1.5, 3, 0, -1, 0, HALF));
        assertEquals(ShieldSide.BACK.slot(0), ShieldCoverage.slotFor(1.5, -3, 0, 1, 0, HALF));
        assertEquals(ShieldSide.LEFT.slot(0), ShieldCoverage.slotFor(3, 1.5, -1, 0, 0, HALF));
        assertEquals(ShieldSide.RIGHT.slot(2), ShieldCoverage.slotFor(-3, -1.5, 1, 0, 0, HALF));
        // The thirds split at a third of the half width.
        assertEquals(ShieldSide.FRONT.slot(1), ShieldCoverage.slotFor(0.6, 3, 0, -1, 0, HALF));
        assertEquals(ShieldSide.FRONT.slot(0), ShieldCoverage.slotFor(0.7, 3, 0, -1, 0, HALF));
    }

    @Test
    void diagonalHeadingsGoToTheStrongerAxis() {
        assertEquals(ShieldSide.FRONT.slot(1), ShieldCoverage.slotFor(0, 3, -0.5, -1, 0, HALF));
        assertEquals(ShieldSide.LEFT.slot(1), ShieldCoverage.slotFor(3, 0, -1, -0.5, 0, HALF));
    }

    @Test
    void steepShotsHitTheUncoveredTopOrBottom() {
        assertEquals(-1, ShieldCoverage.slotFor(0, 0, 0, 0, -1, HALF));
        assertEquals(-1, ShieldCoverage.slotFor(0, 3, 0, -0.2, 1, HALF));
        // 60 degrees up from below is still covered.
        assertEquals(ShieldSide.FRONT.slot(1), ShieldCoverage.slotFor(0, 3, 0, -0.5, 0.866, HALF));
        assertEquals(-1, ShieldCoverage.slotFor(0, 3, 0, 0, 0, HALF));
    }

    @Test
    void attackersHitTheSideTheyStandAt() {
        assertEquals(ShieldSide.FRONT.slot(0), ShieldCoverage.slotFrom(1.5, 2.5, -2, HALF, HALF, false));
        assertEquals(ShieldSide.FRONT.slot(1), ShieldCoverage.slotFrom(0.2, 4, -2, HALF, HALF, false));
        assertEquals(ShieldSide.BACK.slot(2), ShieldCoverage.slotFrom(-1.5, -2.5, 0, HALF, HALF, false));
        assertEquals(ShieldSide.LEFT.slot(2), ShieldCoverage.slotFrom(2.5, -1.5, 0, HALF, HALF, false));
        assertEquals(ShieldSide.RIGHT.slot(0), ShieldCoverage.slotFrom(-9, 6, 0, HALF, HALF, false));
        // Beside a ghast that stands at an angle, someone can be over a corner of its turned body.
        assertEquals(ShieldSide.FRONT.slot(0), ShieldCoverage.slotFrom(1.5, 1.9, -2, HALF, HALF, true));
    }

    @Test
    void attackersOnTopOrUnderneathAreNotCovered() {
        assertEquals(-1, ShieldCoverage.slotFrom(1.5, 1, 2, HALF, HALF, false));
        assertEquals(-1, ShieldCoverage.slotFrom(0, -1.9, -3.5, HALF, HALF, false));
        assertEquals(-1, ShieldCoverage.slotFrom(2.5, 0, -20, HALF, HALF, false));
        assertEquals(-1, ShieldCoverage.slotFrom(0, 0, 0, HALF, HALF, false));
        // On the ground beside a ghast that hovers a little above it.
        assertEquals(ShieldSide.LEFT.slot(1), ShieldCoverage.slotFrom(2.5, 0, -4, HALF, HALF, false));
    }
}
