package io.github.mcchicken811.superhappyghast.flight;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChaseMotionTest {
    // For a bare ghast at 70 degrees.
    private static final PilotView PLACE = new PilotView(0.0, 2.4, 20.0);
    private static final Vector3d EYES = new Vector3d();
    private static final double HALF_HEIGHT = Math.tan(Math.toRadians(35.0));

    /** A ghast flown by its controls, with the camera behind it. */
    private static final class Flight {
        final FlightModel model;
        final ChaseMotion motion = new ChaseMotion();
        Vec3 velocity = Vec3.ZERO;
        private Quaterniond before = new Quaterniond();

        Flight(Quaterniondc attitude) {
            model = new FlightModel(attitude);
        }

        void fly(int ticks, double pitch, double yaw, int roll, int throttle, boolean boost) {
            for (int i = 0; i < ticks; i++) {
                FlightInput input = new FlightInput(pitch, yaw, roll, throttle, 0, boost);
                before = new Quaterniond(model.attitude());
                model.turn(input);
                velocity = model.velocity(velocity, input, 1.0, 0.1, Vec3.ZERO);
                motion.tick(ChaseMotion.turnBetween(before, model.attitude()).mul(-1.0, 1.0, -1.0),
                        new Vector3d(velocity.x, velocity.y, velocity.z));
            }
        }

        Quaterniond followed() {
            return new Quaterniond(model.attitude()).rotateY(Math.PI);
        }

        Quaterniond view() {
            return followed().mul(motion.turn(1.0));
        }

        PilotView place() {
            return motion.place(PLACE, EYES, followed(), 1.0);
        }

        /** Where the pilot's eyes are on screen, right and up of the centre, in halves of the screen's height. */
        Vector3d eyesOnScreen() {
            PilotView place = place();
            return new Vector3d(-place.right() / place.back() / HALF_HEIGHT, -place.up() / place.back() / HALF_HEIGHT, 0.0);
        }

        /** A direction in the ghast's frame, as the camera sees it. */
        Vector3d seen(double left, double up, double forward) {
            return view().transformInverse(model.attitude().transform(new Vector3d(left, up, forward)));
        }
    }

    private static final double REST = -PLACE.up() / PLACE.back() / HALF_HEIGHT;

    @Test
    void atRestTheCameraStandsAtItsUsualPlace() {
        Flight flight = new Flight(FlightAttitude.upright(30.0));
        Vector3d at = flight.eyesOnScreen();
        assertEquals(0.0, at.x, 1.0E-9);
        assertEquals(REST, at.y, 1.0E-9);
        assertEquals(0.0, ChaseMotion.turnBetween(flight.followed(), flight.view()).length(), 1.0E-9);
    }

    @Test
    void aTurningGhastFacesAndMovesIntoTheTurn() {
        for (double yaw : new double[] {1.0, -1.0}) {
            Flight flight = new Flight(FlightAttitude.upright(-70.0));
            flight.fly(40, 0.0, yaw, 0, 0, false);
            // Its face points to that side, by the delay times the turning speed.
            Vector3d face = flight.seen(0.0, 0.0, 1.0);
            assertEquals(yaw * FlightModel.MAX_YAW * ChaseMotion.TURN_TICKS, Math.toDegrees(Math.atan2(face.x, -face.z)), 0.8);
            double shift = flight.eyesOnScreen().x * yaw;
            assertTrue(shift > 0.12 && shift < 0.3, "It moved by " + shift);
        }
    }

    @Test
    void aBoostedTurnStillMovesTheGhastIntoIt() {
        Flight flight = new Flight(new Quaterniond());
        flight.fly(60, 0.0, 0.0, 0, 1, true);
        flight.fly(40, 0.0, 1.0, 0, 1, true);
        assertTrue(flight.eyesOnScreen().x > 0.05, "It moved by " + flight.eyesOnScreen().x);
    }

    @Test
    void aPitchingGhastMovesTheSameWayUpAndDown() {
        Flight up = new Flight(new Quaterniond());
        up.fly(40, -1.0, 0.0, 0, 0, false);
        assertTrue(up.seen(0.0, 0.0, 1.0).y > 0.15);
        assertTrue(up.eyesOnScreen().y > REST + 0.05, "Nose up should move it up, to " + up.eyesOnScreen().y);
        Flight down = new Flight(new Quaterniond());
        down.fly(40, 1.0, 0.0, 0, 0, false);
        assertTrue(down.eyesOnScreen().y < REST - 0.05, "Nose down should move it down, to " + down.eyesOnScreen().y);
    }

    @Test
    void aRollingGhastTurnsOnTheSpot() {
        Flight flight = new Flight(new Quaterniond());
        flight.fly(40, 0.0, 0.0, 1, 0, false);
        Vector3d right = flight.seen(-1.0, 0.0, 0.0);
        double rolled = Math.toDegrees(Math.atan2(-right.y, right.x));
        assertTrue(rolled > 17.0 && rolled < 23.0, "Its right side should be down, by " + rolled);
        assertEquals(REST, flight.eyesOnScreen().y, 0.03);
        assertEquals(0.0, flight.eyesOnScreen().x, 0.03);
    }

    @Test
    void aRollingGhastStaysInTheMiddleWithItsBuild() {
        // Below the eyes for a bare ghast, and high above them for one with a tower.
        for (Vector3d middle : new Vector3d[] {new Vector3d(0.0, -3.2, 1.5), new Vector3d(1.0, 8.0, 1.5)}) {
            Flight flight = new Flight(new Quaterniond());
            flight.fly(40, 0.0, 0.0, 1, 0, false);
            PilotView place = flight.motion.place(new PilotView(middle.x, middle.y, 25.0), middle, flight.followed(), 1.0);
            Vector3d seen = flight.motion.turn(1.0).transformInverse(new Vector3d(middle))
                    .sub(place.right(), place.up(), place.back());
            assertEquals(0.0, seen.x, 0.05);
            assertEquals(0.0, seen.y, 0.05);
        }
    }

    @Test
    void aBoostPullsTheCameraBackAndBrakingBringsItCloser() {
        Flight flight = new Flight(new Quaterniond());
        flight.fly(60, 0.0, 0.0, 0, 1, true);
        double boosted = flight.place().back();
        assertTrue(boosted > 23.0 && boosted < PLACE.back() + ChaseMotion.MAX_TRAIL, "A boost took it to " + boosted);
        flight.fly(60, 0.0, 0.0, 0, -1, false);
        assertTrue(flight.place().back() < PLACE.back(), "Backing up took it to " + flight.place().back());
        // Near the ghast it moves less.
        Flight near = new Flight(new Quaterniond());
        near.fly(60, 0.0, 0.0, 0, 1, true);
        PilotView close = near.motion.place(new PilotView(0.0, 1.0, 7.0), EYES, near.followed(), 1.0);
        assertTrue(close.back() < 9.0, "Up close, a boost took it to " + close.back());
    }

    @Test
    void everyManoeuvreComesToRestWithoutSwingingPast() {
        Flight flight = new Flight(new Quaterniond());
        flight.fly(30, -0.7, 0.7, 1, 1, true);
        Vector3d start = ChaseMotion.turnBetween(flight.followed(), flight.view());
        assertTrue(start.length() > 10.0 && start.length() < ChaseMotion.MAX_TURN);
        double last = start.length() + 1.0;
        for (int tick = 0; tick < 60; tick++) {
            flight.fly(1, 0.0, 0.0, 0, 0, false);
            double behind = ChaseMotion.turnBetween(flight.followed(), flight.view()).length();
            assertTrue(behind <= last, "The view fell further behind after the turn, by " + behind);
            last = behind;
        }
        assertEquals(0.0, last, 0.01);
        // Cruising keeps it a little further back than at a standstill.
        assertEquals(PLACE.back() + FlightModel.CRUISE_SPEED * ChaseMotion.TRAIL_TICKS, flight.place().back(), 0.05);
        assertEquals(0.0, flight.place().right(), 0.05);
    }

    @Test
    void theGhastStaysOnScreenInTheWildestFlight() {
        Flight flight = new Flight(new Quaterniond());
        for (int i = 0; i < 400; i++) {
            double angle = i * 0.13;
            flight.fly(1, Math.sin(angle), Math.cos(angle), i / 20 % 3 - 1, 1, i % 90 < 60);
            Vector3d at = flight.eyesOnScreen();
            assertTrue(Math.abs(at.x) < 0.5 && at.y > -0.7 && at.y < 0.1, "The ghast went to " + at);
        }
    }

    @Test
    void aTeleportDoesntMoveTheCameraOnScreen() {
        ChaseMotion motion = new ChaseMotion();
        motion.tick(new Vector3d(), new Vector3d(300.0, 0.0, 0.0));
        assertEquals(PLACE.back(), motion.place(PLACE, EYES, new Quaterniond(), 1.0).back(), 1.0E-9);
        assertEquals(0.0, motion.place(PLACE, EYES, new Quaterniond(), 1.0).right(), 1.0E-9);
    }

    @Test
    void turnsAreMeasuredTheShortWayRound() {
        Quaterniond from = FlightAttitude.upright(170.0);
        Vector3d turn = ChaseMotion.turnBetween(from, FlightAttitude.upright(-170.0));
        assertEquals(-20.0, turn.y, 1.0E-9);
        assertEquals(20.0, turn.length(), 1.0E-9);
    }
}
