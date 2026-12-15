package io.github.mcchicken811.superhappyghast.flight;

import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlightModelTest {
    private static FlightModel south() {
        return new FlightModel(FlightAttitude.upright(0.0));
    }

    private static Vector3d axis(FlightModel flight, double x, double y, double z) {
        return flight.attitude().transform(new Vector3d(x, y, z));
    }

    private static void turn(FlightModel flight, FlightInput input, int ticks) {
        for (int i = 0; i < ticks; i++) {
            flight.turn(input);
        }
    }

    @Test
    void cursorRightAndDownTurnsTheNoseRightAndDown() {
        FlightModel right = south();
        turn(right, new FlightInput(0, 1, 0, 0, false), 10);
        // Facing south (+z), right is west (-x).
        assertTrue(axis(right, 0, 0, 1).x < -0.1);
        assertTrue(FlightAttitude.heading(right.attitude()) > 5.0);
        FlightModel down = south();
        turn(down, new FlightInput(1, 0, 0, 0, false), 10);
        assertTrue(axis(down, 0, 0, 1).y < -0.1);
        assertTrue(FlightAttitude.pitch(down.attitude()) > 5.0);
    }

    @Test
    void rollingRightDropsTheRightSideAndKeepsTheHeading() {
        FlightModel flight = south();
        turn(flight, new FlightInput(0, 0, 1, 0, false), 10);
        assertTrue(axis(flight, -1, 0, 0).y < -0.1);
        assertEquals(0.0, FlightAttitude.heading(flight.attitude()), 1.0E-6);
        assertEquals(1.0, axis(flight, 0, 0, 1).z, 1.0E-9);
    }

    @Test
    void loopsPastVerticalWithoutGimbalLock() {
        FlightModel flight = south();
        double turned = 0.0;
        double lowest = 1.0;
        while (turned < 360.0) {
            turned += flight.turn(new FlightInput(-1, 0, 0, 0, false));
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
        FlightModel flight = south();
        FlightInput pull = new FlightInput(-1, 0, 0, 0, false);
        double first = flight.turn(pull);
        double second = flight.turn(pull);
        assertTrue(first > 0.0 && first < second && second < FlightModel.MAX_PITCH);
        assertTrue(flight.turn(FlightInput.CRUISE) > 0.0);
    }

    @Test
    void fliesAlongItsFaceAtTheControlsSpeed() {
        assertEquals(FlightModel.CRUISE_SPEED, FlightModel.speed(0, false));
        assertEquals(FlightModel.THRUST_SPEED, FlightModel.speed(1, false));
        assertEquals(-FlightModel.REVERSE_SPEED, FlightModel.speed(-1, false));
        assertTrue(FlightModel.speed(1, true) > 2.0 * FlightModel.THRUST_SPEED);
        assertEquals(FlightModel.speed(1, true), FlightModel.speed(0, true));
        FlightModel east = new FlightModel(FlightAttitude.upright(-90.0));
        Vec3 velocity = Vec3.ZERO;
        for (int i = 0; i < 200; i++) {
            velocity = east.velocity(velocity, new FlightInput(0, 0, 0, 1, false), 2.0, Vec3.ZERO);
        }
        assertEquals(2.0 * FlightModel.THRUST_SPEED, velocity.x, 1.0E-6);
        assertEquals(0.0, velocity.y, 1.0E-9);
        assertEquals(0.0, velocity.z, 1.0E-6);
    }

    @Test
    void rocketsAddForwardSpeedButNoTurning() {
        FlightModel flight = south();
        Vec3 velocity = Vec3.ZERO;
        for (int i = 0; i < 60; i++) {
            velocity = flight.velocity(velocity, FlightInput.CRUISE, 1.0, new Vec3(0.0, 0.0, 1.2));
        }
        assertEquals(FlightModel.CRUISE_SPEED + 1.2, velocity.z, 1.0E-6);
        // Moving fast doesn't change how far a tick turns.
        assertEquals(south().turn(new FlightInput(0, 1, 0, 1, false)),
                flight.turn(new FlightInput(0, 1, 0, 1, false)));
    }
}
