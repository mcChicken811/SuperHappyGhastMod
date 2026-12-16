package io.github.mcchicken811.superhappyghast.flight;

import io.github.mcchicken811.superhappyghast.inertia.BodyMass;
import io.github.mcchicken811.superhappyghast.inertia.Handling;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlightModelTest {
    private static final double RISE = FlightModel.riseSpeed(0.05);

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
        turn(right, new FlightInput(0, 1, 0, 0, 0, false), 10);
        // Facing south (+z), right is west (-x).
        assertTrue(axis(right, 0, 0, 1).x < -0.1);
        assertTrue(FlightAttitude.heading(right.attitude()) > 5.0);
        FlightModel down = south();
        turn(down, new FlightInput(1, 0, 0, 0, 0, false), 10);
        assertTrue(axis(down, 0, 0, 1).y < -0.1);
        assertTrue(FlightAttitude.pitch(down.attitude()) > 5.0);
    }

    @Test
    void rollingRightDropsTheRightSideAndKeepsTheHeading() {
        FlightModel flight = south();
        turn(flight, new FlightInput(0, 0, 1, 0, 0, false), 10);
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
            turned += flight.turn(new FlightInput(-1, 0, 0, 0, 0, false));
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
        FlightInput pull = new FlightInput(-1, 0, 0, 0, 0, false);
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
            velocity = east.velocity(velocity, new FlightInput(0, 0, 0, 1, 0, false), 2.0, RISE, Vec3.ZERO);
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
            velocity = flight.velocity(velocity, FlightInput.CRUISE, 1.0, RISE, new Vec3(0.0, 0.0, 1.2));
        }
        assertEquals(FlightModel.CRUISE_SPEED + 1.2, velocity.z, 1.0E-6);
        // Moving fast doesn't change how far a tick turns.
        assertEquals(south().turn(new FlightInput(0, 1, 0, 1, 0, false)),
                flight.turn(new FlightInput(0, 1, 0, 1, 0, false)));
    }

    /** The velocity after flying long enough with these controls, without turning. */
    private static Vec3 settled(FlightModel flight, FlightInput input) {
        Vec3 velocity = Vec3.ZERO;
        for (int i = 0; i < 200; i++) {
            velocity = flight.velocity(velocity, input, 1.0, RISE, Vec3.ZERO);
        }
        return velocity;
    }

    @Test
    void risesAndSinksAlongItsOwnUpDirection() {
        FlightInput rise = new FlightInput(0, 0, 0, 1, 1, false);
        FlightInput sink = new FlightInput(0, 0, 0, 0, -1, false);
        Vec3 level = settled(south(), rise);
        assertEquals(RISE, level.y, 1.0E-6);
        assertEquals(FlightModel.THRUST_SPEED, level.z, 1.0E-6);
        assertEquals(-RISE, settled(south(), sink).y, 1.0E-6);
        // Upside down, descending goes up in the world.
        FlightModel flipped = new FlightModel(FlightAttitude.upright(0.0).rotateZ(Math.PI));
        assertEquals(RISE, settled(flipped, sink).y, 1.0E-6);
        // Rolled a quarter turn to the right and facing south, up points west.
        FlightModel rolled = new FlightModel(FlightAttitude.upright(0.0).rotateZ(Math.PI / 2.0));
        assertEquals(-RISE, settled(rolled, rise).x, 1.0E-6);
    }

    @Test
    void risesAFifthFasterThanHoveringWhateverElseItDoes() {
        // Hover mode, tick by tick as vanilla moves a ghast with a flying speed of 0.05 and jump held.
        double hover = 0.0;
        for (int i = 0; i < 200; i++) {
            hover = hover * 0.91 + 0.5 * 3.9 * 0.05 * 0.05 * 5.0 / 3.0;
        }
        assertEquals(1.2 * hover, RISE, 1.0E-6);
        // The boost and the throttle leave it alone.
        for (int throttle = -1; throttle <= 1; throttle++) {
            for (boolean boost : new boolean[] {false, true}) {
                assertEquals(RISE, settled(south(), new FlightInput(0, 0, 0, throttle, 1, boost)).y, 1.0E-6);
            }
        }
    }

    @Test
    void aBareGhastFliesAsBeforeItHadInertia() {
        FlightModel flight = south();
        FlightInput input = new FlightInput(-0.6, 0.8, 1, 1, 0, true);
        Vector3d rate = new Vector3d();
        Vec3 before = new Vec3(0.1, 0.2, -0.3);
        Vec3 now = before;
        for (int tick = 0; tick < 100; tick++) {
            // What the model did: it closed a fixed share of the gap.
            rate.lerp(new Vector3d(-0.6 * FlightModel.MAX_PITCH, -0.8 * FlightModel.MAX_YAW, FlightModel.MAX_ROLL), 0.25);
            assertEquals(rate.length(), flight.turn(input), 1.0E-9);
            Vector3d wanted = axis(flight, 0.0, 0.0, FlightModel.speed(1, true));
            before = before.lerp(new Vec3(wanted.x, wanted.y, wanted.z), 0.12);
            now = flight.velocity(now, input, 1.0, RISE, Vec3.ZERO);
            assertEquals(0.0, before.distanceTo(now), 1.0E-9);
        }
    }

    @Test
    void aLoadSlowsChangesButNotTheTopSpeed() {
        BodyMass load = BodyMass.BARE;
        for (int i = 0; i < 50; i++) {
            // Stone in five layers.
            load = load.with(2_500.0, i % 10 % 4 - 1.5, 2.5 + i / 10, i % 10 / 4 - 1.0);
        }
        FlightModel loaded = south();
        loaded.carry(new Handling(load));
        FlightInput ahead = new FlightInput(0, 1, 0, 1, 0, false);
        FlightModel bare = south();
        assertTrue(loaded.turn(ahead) < 0.7 * bare.turn(ahead));
        FlightInput straight = new FlightInput(0, 0, 0, 1, 0, false);
        FlightModel level = south();
        level.carry(new Handling(load));
        Vec3 first = level.velocity(Vec3.ZERO, straight, 1.0, RISE, Vec3.ZERO);
        assertTrue(first.z < 0.6 * south().velocity(Vec3.ZERO, straight, 1.0, RISE, Vec3.ZERO).z);
        // Five times as heavy, so it needs longer than the others here.
        Vec3 velocity = Vec3.ZERO;
        for (int i = 0; i < 1_000; i++) {
            velocity = level.velocity(velocity, straight, 1.0, RISE, Vec3.ZERO);
        }
        assertEquals(FlightModel.THRUST_SPEED, velocity.z, 1.0E-3);
        // It keeps turning at the same rate in the end too.
        double rate = 0.0;
        for (int i = 0; i < 1_000; i++) {
            rate = loaded.turn(ahead);
        }
        assertEquals(FlightModel.MAX_YAW, rate, 1.0E-3);
    }

    private static Handling lopsided() {
        BodyMass body = BodyMass.BARE;
        // A wooden plank to the left and up.
        for (int i = 0; i < 12; i++) {
            body = body.with(500.0, 1.5 + i, 2.5, -0.5);
        }
        return new Handling(body);
    }

    private static Vec3 centreOfMass(FlightModel flight, Handling load, Vec3 middle) {
        Vector3d centre = flight.attitude().transform(load.body().centre());
        return middle.add(centre.x, centre.y, centre.z);
    }

    @Test
    void aLopsidedGhastTurnsAboutItsCentreOfMass() {
        FlightModel flight = south();
        Handling load = lopsided();
        flight.carry(load);
        FlightInput turning = new FlightInput(0.5, 1, 1, 1, 0, false);
        Vec3 velocity = Vec3.ZERO;
        Vec3 middle = Vec3.ZERO;
        double swung = 0.0;
        for (int tick = 0; tick < 200; tick++) {
            Vec3 before = centreOfMass(flight, load, middle);
            flight.turn(turning);
            velocity = flight.velocity(velocity, turning, 1.0, RISE, Vec3.ZERO);
            middle = middle.add(velocity).add(flight.swing());
            // The force alone moves the centre of mass. The middle of the body goes round it.
            assertEquals(0.0, centreOfMass(flight, load, middle).subtract(before).distanceTo(velocity), 1.0E-9);
            swung = Math.max(swung, flight.swing().length());
        }
        assertTrue(swung > 0.02, "The body should swing visibly, but moved at most " + swung + " in a tick");
        FlightModel even = south();
        even.turn(turning);
        assertEquals(0.0, even.swing().length());
    }

    @Test
    void aBlockPlacedInATurnDoesntJoltTheBody() {
        FlightModel flight = south();
        FlightInput turning = new FlightInput(0, 1, 0, 1, 0, false);
        Vec3 velocity = Vec3.ZERO;
        for (int tick = 0; tick < 100; tick++) {
            flight.turn(turning);
            velocity = flight.velocity(velocity, turning, 1.0, RISE, Vec3.ZERO);
        }
        Vec3 middleBefore = velocity.add(flight.swing());
        velocity = velocity.add(flight.carry(lopsided()));
        flight.turn(turning);
        velocity = flight.velocity(velocity, turning, 1.0, RISE, Vec3.ZERO);
        // At this turn rate the centre of mass alone would jump by 0.06.
        assertEquals(0.0, velocity.add(flight.swing()).distanceTo(middleBefore), 0.03);
    }
}
