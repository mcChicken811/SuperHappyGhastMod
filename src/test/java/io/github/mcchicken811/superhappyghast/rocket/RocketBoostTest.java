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

    private static void assertAngle(double expected, int ahead, int rise, float pitch) {
        assertEquals(expected, RocketBoost.angleFor(ahead, rise, pitch), 1.0E-3);
    }

    @Test
    void theKeysAndTheLookDecideTheDirection() {
        assertAngle(0.0, 1, 0, 0.0F);
        // Looking 30 degrees up and flying ahead climbs at 30 degrees. Flying backward goes the opposite way.
        assertAngle(30.0, 1, 0, -30.0F);
        assertAngle(-150.0, -1, 0, -30.0F);
        assertEquals(180.0, Math.abs(RocketBoost.angleFor(-1, 0, 0.0F)), 1.0E-3);
        // Rising and sinking alone are straight up and down, wherever the pilot looks.
        assertAngle(90.0, 0, 1, 20.0F);
        assertAngle(-90.0, 0, -1, -45.0F);
        // Together with flying ahead they tilt it, as they do the ghast's own movement.
        assertAngle(Math.toDegrees(Math.atan(0.5)), 1, 1, 0.0F);
    }

    @Test
    void withoutKeysItIsWhereThePilotLooks() {
        assertAngle(0.0, 0, 0, 0.0F);
        assertAngle(40.0, 0, 0, -40.0F);
        assertAngle(-90.0, 0, 0, 90.0F);
    }
}
