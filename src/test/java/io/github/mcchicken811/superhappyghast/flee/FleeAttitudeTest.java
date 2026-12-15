package io.github.mcchicken811.superhappyghast.flee;

import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import static io.github.mcchicken811.superhappyghast.flee.FleeAttitude.RECOVERY_TICKS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FleeAttitudeTest {
    private static double degreesBetween(Quaterniondc from, Quaterniondc to) {
        return Math.toDegrees(2.0 * Math.acos(Math.min(1.0, Math.abs(from.dot(to)))));
    }

    @Test
    void followsTheFleeingAttitudeFromLevel() {
        FleeAttitude attitude = new FleeAttitude();
        attitude.tick(null, 30.0, 1.0);
        assertFalse(attitude.active());
        Quaterniond rolled = FleeAttitude.upright(30.0).rotateZ(1.0);
        attitude.tick(rolled, 30.0, 1.0);
        assertTrue(attitude.active() && attitude.fleeing());
        assertEquals(0.0, degreesBetween(FleeAttitude.upright(30.0), attitude.rotation(0.0)), 1.0E-3);
        assertEquals(0.0, degreesBetween(rolled, attitude.rotation(1.0)), 1.0E-3);
    }

    @Test
    void levelsOutSmoothlyWhileItsYawKeepsTurning() {
        FleeAttitude attitude = new FleeAttitude();
        // Rolled upside down, the longest way back.
        attitude.tick(FleeAttitude.upright(0.0).rotateZ(Math.PI * 0.95), 0.0, 1.0);
        double largestStep = 0.0;
        double yaw = 0.0;
        for (int i = 0; i < RECOVERY_TICKS; i++) {
            yaw += 1.0;
            attitude.tick(null, yaw, 1.0);
            assertTrue(attitude.active());
            assertFalse(attitude.fleeing());
            largestStep = Math.max(largestStep, degreesBetween(attitude.rotation(0.0), attitude.rotation(1.0)));
        }
        assertTrue(largestStep < 15.0, "Levelling out jumped " + largestStep + " degrees in a tick");
        assertEquals(0.0, degreesBetween(FleeAttitude.upright(yaw), attitude.rotation()), 1.0E-3);
        attitude.tick(null, yaw, 1.0);
        assertFalse(attitude.active());
    }

    @Test
    void thePilotsOwnAttitudeBeatsTheSyncedOne() {
        FleeAttitude attitude = new FleeAttitude();
        Quaterniond own = FleeAttitude.upright(0.0).rotateX(0.5);
        attitude.pilot(true, own);
        assertTrue(attitude.pilotFlees());
        attitude.tick(FleeAttitude.upright(90.0), 0.0, 0.5);
        assertEquals(0.0, degreesBetween(own, attitude.rotation()), 1.0E-3);
        // Letting go starts levelling out at once, even while the server still reports fleeing.
        attitude.pilot(true, null);
        attitude.tick(FleeAttitude.upright(90.0), 0.0, 0.5);
        assertFalse(attitude.fleeing());
    }

    @Test
    void headingHoldsThroughVertical() {
        assertEquals(40.0, FleeAttitude.heading(FleeAttitude.upright(40.0)), 1.0E-6);
        assertEquals(40.0, FleeAttitude.heading(FleeAttitude.upright(40.0).rotateX(Math.PI / 2.0)), 1.0E-6);
        assertEquals(40.0, FleeAttitude.heading(FleeAttitude.upright(40.0).rotateX(-Math.PI / 2.0)), 1.0E-6);
        assertEquals(90.0, FleeAttitude.pitch(FleeAttitude.upright(40.0).rotateX(Math.PI / 2.0)), 1.0E-3);
    }

    @Test
    void bodyFrameMatchesMinecraftsYaw() {
        // Yaw 90 faces west, with the left side to the south.
        Quaterniond west = FleeAttitude.upright(90.0);
        assertEquals(-1.0, west.transform(new Vector3d(0, 0, 1)).x, 1.0E-9);
        assertEquals(1.0, west.transform(new Vector3d(1, 0, 0)).z, 1.0E-9);
    }
}
