package io.github.mcchicken811.superhappyghast.flight;

import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import static io.github.mcchicken811.superhappyghast.flight.FlightAttitude.RECOVERY_TICKS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlightAttitudeTest {
    private static double degreesBetween(Quaterniondc from, Quaterniondc to) {
        return Math.toDegrees(2.0 * Math.acos(Math.min(1.0, Math.abs(from.dot(to)))));
    }

    @Test
    void followsThePilotsAttitudeFromLevel() {
        FlightAttitude attitude = new FlightAttitude();
        attitude.tick(null, 30.0, 1.0, FlightAttitude.RECOVERY_TICKS);
        assertFalse(attitude.active());
        Quaterniond rolled = FlightAttitude.upright(30.0).rotateZ(1.0);
        attitude.tick(rolled, 30.0, 1.0, FlightAttitude.RECOVERY_TICKS);
        assertTrue(attitude.active() && attitude.flying());
        assertEquals(0.0, degreesBetween(FlightAttitude.upright(30.0), attitude.rotation(0.0)), 1.0E-3);
        assertEquals(0.0, degreesBetween(rolled, attitude.rotation(1.0)), 1.0E-3);
    }

    @Test
    void levelsOutSmoothlyWhileItsYawKeepsTurning() {
        FlightAttitude attitude = new FlightAttitude();
        // Rolled upside down, the longest way back.
        attitude.tick(FlightAttitude.upright(0.0).rotateZ(Math.PI * 0.95), 0.0, 1.0, FlightAttitude.RECOVERY_TICKS);
        double largestStep = 0.0;
        double yaw = 0.0;
        for (int i = 0; i < RECOVERY_TICKS; i++) {
            yaw += 1.0;
            attitude.tick(null, yaw, 1.0, FlightAttitude.RECOVERY_TICKS);
            assertTrue(attitude.active());
            assertFalse(attitude.flying());
            largestStep = Math.max(largestStep, degreesBetween(attitude.rotation(0.0), attitude.rotation(1.0)));
        }
        assertTrue(largestStep < 15.0, "Levelling out jumped " + largestStep + " degrees in a tick");
        assertEquals(0.0, degreesBetween(FlightAttitude.upright(yaw), attitude.rotation()), 1.0E-3);
        attitude.tick(null, yaw, 1.0, FlightAttitude.RECOVERY_TICKS);
        assertFalse(attitude.active());
    }

    @Test
    void thePilotsOwnAttitudeBeatsTheSyncedOne() {
        FlightAttitude attitude = new FlightAttitude();
        Quaterniond own = FlightAttitude.upright(0.0).rotateX(0.5);
        attitude.pilot(true, own);
        assertTrue(attitude.pilotFlies());
        attitude.tick(FlightAttitude.upright(90.0), 0.0, 0.5, FlightAttitude.RECOVERY_TICKS);
        assertEquals(0.0, degreesBetween(own, attitude.rotation()), 1.0E-3);
        // Letting go starts levelling out at once, even while the server still reports flying.
        attitude.pilot(true, null);
        attitude.tick(FlightAttitude.upright(90.0), 0.0, 0.5, FlightAttitude.RECOVERY_TICKS);
        assertFalse(attitude.flying());
    }

    @Test
    void headingHoldsThroughVertical() {
        assertEquals(40.0, FlightAttitude.heading(FlightAttitude.upright(40.0)), 1.0E-6);
        assertEquals(40.0, FlightAttitude.heading(FlightAttitude.upright(40.0).rotateX(Math.PI / 2.0)), 1.0E-6);
        assertEquals(40.0, FlightAttitude.heading(FlightAttitude.upright(40.0).rotateX(-Math.PI / 2.0)), 1.0E-6);
        assertEquals(90.0, FlightAttitude.pitch(FlightAttitude.upright(40.0).rotateX(Math.PI / 2.0)), 1.0E-3);
    }

    @Test
    void bodyFrameMatchesMinecraftsYaw() {
        // Yaw 90 faces west, with the left side to the south.
        Quaterniond west = FlightAttitude.upright(90.0);
        assertEquals(-1.0, west.transform(new Vector3d(0, 0, 1)).x, 1.0E-9);
        assertEquals(1.0, west.transform(new Vector3d(1, 0, 0)).z, 1.0E-9);
    }

    @Test
    void aLoadedGhastLevelsOutMoreSlowly() {
        FlightAttitude attitude = new FlightAttitude();
        attitude.tick(FlightAttitude.upright(0.0).rotateZ(1.5), 0.0, 1.0, 45);
        int ticks = 0;
        while (attitude.active()) {
            // A block broken meanwhile doesn't make it jump.
            attitude.tick(null, 0.0, 1.0, ticks == 0 ? 45 : 20);
            ticks++;
        }
        assertEquals(46, ticks);
    }

    @Test
    void theUpcomingRotationIsTheOneThatComes() {
        FlightAttitude attitude = new FlightAttitude();
        assertEquals(0.0, angle(attitude.upcoming(30.0, 25), FlightAttitude.upright(30.0)), 1.0E-9);
        attitude.tick(FlightAttitude.upright(0.0).rotateX(1.0).rotateZ(2.0), 0.0, 1.0, 25);
        double yaw = 0.0;
        for (int tick = 0; tick < 30; tick++) {
            yaw += 2.0;
            var upcoming = attitude.upcoming(yaw, 25);
            attitude.tick(null, yaw, 1.0, 25);
            var came = attitude.active() ? attitude.rotation() : FlightAttitude.upright(yaw);
            assertEquals(0.0, angle(upcoming, came), 1.0E-6, "Tick " + tick);
        }
    }

    private static double angle(org.joml.Quaterniondc a, org.joml.Quaterniondc b) {
        return 1.0 - Math.abs(a.dot(b));
    }
}
