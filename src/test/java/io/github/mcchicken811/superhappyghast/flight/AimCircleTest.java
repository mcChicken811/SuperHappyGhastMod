package io.github.mcchicken811.superhappyghast.flight;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AimCircleTest {
    /** Growth per notch at the circle's current size, measured over a tiny scroll. */
    private static double growthRate(AimCircle circle) {
        double before = circle.radius();
        circle.scroll(1.0E-6);
        return (circle.radius() - before) / 1.0E-6;
    }

    @Test
    void growsWithTheSquareRootOfItsRadius() {
        AimCircle circle = new AimCircle();
        double smallRadius = circle.radius();
        double small = growthRate(circle);
        circle.scroll(8.0);
        double largeRadius = circle.radius();
        double large = growthRate(circle);
        assertEquals(AimCircle.GROWTH * Math.sqrt(smallRadius), small, 1.0E-6);
        assertEquals(Math.sqrt(largeRadius / smallRadius), large / small, 1.0E-4);
    }

    @Test
    void staysWithinItsLimits() {
        AimCircle circle = new AimCircle();
        circle.scroll(1_000.0);
        assertEquals(AimCircle.MAX_RADIUS, circle.radius(), 1.0E-9);
        circle.scroll(-1_000.0);
        assertEquals(AimCircle.MIN_RADIUS, circle.radius(), 1.0E-9);
    }

    @Test
    void scrollingBackRestoresTheSize() {
        AimCircle circle = new AimCircle();
        circle.scroll(5.0);
        assertTrue(circle.radius() > AimCircle.DEFAULT_RADIUS);
        // In trackpad-sized pieces.
        for (int i = 0; i < 50; i++) {
            circle.scroll(-0.1);
        }
        assertEquals(AimCircle.DEFAULT_RADIUS, circle.radius(), 1.0E-9);
    }
}
