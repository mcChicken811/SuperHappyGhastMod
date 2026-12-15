package io.github.mcchicken811.superhappyghast.flee;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FleeRulesTest {
    private static final FleeStamina HALF = new FleeStamina(0.5, 100L);

    @Test
    void theMultiplierScalesTheDrain() {
        assertEquals(0.4, new FleeRules(false, 1.0).drain(HALF, 0.1, 101L).level(), 1.0E-9);
        assertEquals(0.3, new FleeRules(false, 2.0).drain(HALF, 0.1, 101L).level(), 1.0E-9);
        assertEquals(0.45, new FleeRules(false, 0.5).drain(HALF, 0.1, 101L).level(), 1.0E-9);
    }

    @Test
    void zeroMeansStaminaNeverMatters() {
        FleeRules free = new FleeRules(false, 0.0);
        FleeStamina empty = new FleeStamina(0.0, 100L);
        assertTrue(free.canStart(0.0));
        assertFalse(free.exhausted(empty));
        assertEquals(empty, free.drain(empty, 0.1, 101L));
        assertFalse(FleeRules.DEFAULT.canStart(0.0));
        assertTrue(FleeRules.DEFAULT.exhausted(empty));
    }
}
