package io.github.mcchicken811.superhappyghast.rocket;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RocketBoostTest {
    @Test
    void longerFusesBurnLonger() {
        assertEquals(30, RocketBoost.durationFor(1));
        assertEquals(50, RocketBoost.durationFor(3));
        RocketBoost boost = new RocketBoost(100L, 30, 0.0F);
        assertTrue(boost.burning(129L));
        assertFalse(boost.burning(130L));
    }

    @Test
    void anglesRunFromForwardThroughUpToBackward() {
        assertEquals(0.0F, RocketBoost.angleOf(0.0, 1.0));
        assertEquals(90.0F, RocketBoost.angleOf(1.0, 0.0));
        assertEquals(-45.0F, RocketBoost.angleOf(-1.0, 1.0), 1.0E-4F);
        assertEquals(180.0F, Math.abs(RocketBoost.angleOf(0.0, -1.0)));
    }
}
