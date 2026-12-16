package io.github.mcchicken811.superhappyghast.shield;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShieldHealthTest {
    private static final double EPSILON = 1.0E-9;
    // Vanilla's axes disable a shield for 5 seconds.
    private static final int AXE = 100;

    @Test
    void theFifthStrikeBreaksTheShields() {
        ShieldHealth health = ShieldHealth.FULL;
        for (int strike = 1; strike <= 4; strike++) {
            health = health.struck(1_000L + strike * 20L, AXE);
            assertEquals(1.0 - strike / 5.0, health.at(1_000L + strike * 20L), EPSILON);
            assertFalse(health.broken(1_000L + strike * 20L));
        }
        health = health.struck(1_100L, AXE);
        assertEquals(0.0, health.at(1_100L));
        assertTrue(health.broken(1_100L));
    }

    @Test
    void brokenShieldsComeBackWhole() {
        ShieldHealth health = new ShieldHealth(0.1, 0L, 0).struck(50L, AXE);
        assertTrue(health.broken(149L));
        assertEquals(0.5, health.at(100L), EPSILON);
        // Nothing reaches them meanwhile.
        assertSame(health, health.struck(100L, AXE));
        assertSame(health, health.hit(100L));
        assertFalse(health.broken(150L));
        assertEquals(1.0, health.at(150L), EPSILON);
        assertEquals(0.8, health.struck(150L, AXE).at(150L), EPSILON);
    }

    @Test
    void healthRefillsOnceNothingHasHitForSixSeconds() {
        ShieldHealth health = ShieldHealth.FULL.struck(0L, AXE).struck(10L, AXE);
        assertEquals(0.6, health.at(10L + ShieldHealth.REST_TICKS), EPSILON);
        assertEquals(0.8, health.at(10L + ShieldHealth.REST_TICKS + 20), EPSILON);
        assertEquals(1.0, health.at(10L + ShieldHealth.REST_TICKS + 40), EPSILON);
        assertEquals(1.0, health.at(100_000L), EPSILON);
    }

    @Test
    void anyHitPutsOffTheRefill() {
        ShieldHealth health = ShieldHealth.FULL.struck(0L, AXE).struck(0L, AXE);
        // Just before it starts, and again when it is partly done.
        health = health.hit(119L);
        assertEquals(0.6, health.at(239L), EPSILON);
        health = health.hit(249L);
        assertEquals(0.7, health.at(249L), EPSILON);
        assertEquals(0.7, health.at(369L), EPSILON);
        assertEquals(0.71, health.at(370L), EPSILON);
    }
}
