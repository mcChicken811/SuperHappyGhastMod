package io.github.mcchicken811.superhappyghast.flee;

import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FleeFlightTest {
    private static FleeFlight south() {
        return new FleeFlight(FleeAttitude.upright(0.0));
    }

    private static Vector3d axis(FleeFlight flight, double x, double y, double z) {
        return flight.attitude().transform(new Vector3d(x, y, z));
    }

    private static void turn(FleeFlight flight, FleeInput input, int ticks) {
        for (int i = 0; i < ticks; i++) {
            flight.turn(input);
        }
    }

    @Test
    void cursorRightAndDownTurnsTheNoseRightAndDown() {
        FleeFlight right = south();
        turn(right, new FleeInput(0, 1, 0, 0, false), 10);
        // Facing south (+z), right is west (-x).
        assertTrue(axis(right, 0, 0, 1).x < -0.1);
        assertTrue(FleeAttitude.heading(right.attitude()) > 5.0);
        FleeFlight down = south();
        turn(down, new FleeInput(1, 0, 0, 0, false), 10);
        assertTrue(axis(down, 0, 0, 1).y < -0.1);
        assertTrue(FleeAttitude.pitch(down.attitude()) > 5.0);
    }

    @Test
    void rollingRightDropsTheRightSideAndKeepsTheHeading() {
        FleeFlight flight = south();
        turn(flight, new FleeInput(0, 0, 1, 0, false), 10);
        assertTrue(axis(flight, -1, 0, 0).y < -0.1);
        assertEquals(0.0, FleeAttitude.heading(flight.attitude()), 1.0E-6);
        assertEquals(1.0, axis(flight, 0, 0, 1).z, 1.0E-9);
    }

    @Test
    void loopsPastVerticalWithoutGimbalLock() {
        FleeFlight flight = south();
        double turned = 0.0;
        double lowest = 1.0;
        while (turned < 360.0) {
            turned += flight.turn(new FleeInput(-1, 0, 0, 0, false));
            lowest = Math.min(lowest, axis(flight, 0, 1, 0).y);
            // A pure loop never leaves its plane.
            assertEquals(0.0, axis(flight, 0, 0, 1).x, 1.0E-9);
        }
        assertTrue(lowest < -0.99, "The loop should pass upside down");
        assertTrue(axis(flight, 0, 1, 0).y > 0.99, "A full loop should end upright");
        assertEquals(1.0, flight.attitude().lengthSquared(), 1.0E-9);
    }

    @Test
    void turningEasesInAndOut() {
        FleeFlight flight = south();
        FleeInput pull = new FleeInput(-1, 0, 0, 0, false);
        double first = flight.turn(pull);
        double second = flight.turn(pull);
        assertTrue(first > 0.0 && first < second && second < FleeFlight.MAX_PITCH);
        assertTrue(flight.turn(FleeInput.CRUISE) > 0.0);
    }

    @Test
    void fliesAlongItsFaceAtTheControlsSpeed() {
        assertEquals(FleeFlight.CRUISE_SPEED, FleeFlight.speed(0, false));
        assertEquals(FleeFlight.THRUST_SPEED, FleeFlight.speed(1, false));
        assertEquals(-FleeFlight.REVERSE_SPEED, FleeFlight.speed(-1, false));
        assertTrue(FleeFlight.speed(1, true) > 2.0 * FleeFlight.THRUST_SPEED);
        assertEquals(FleeFlight.speed(1, true), FleeFlight.speed(0, true));
        FleeFlight east = new FleeFlight(FleeAttitude.upright(-90.0));
        Vec3 velocity = Vec3.ZERO;
        for (int i = 0; i < 200; i++) {
            velocity = east.velocity(velocity, new FleeInput(0, 0, 0, 1, false), 2.0);
        }
        assertEquals(2.0 * FleeFlight.THRUST_SPEED, velocity.x, 1.0E-6);
        assertEquals(0.0, velocity.y, 1.0E-9);
        assertEquals(0.0, velocity.z, 1.0E-6);
    }
}
