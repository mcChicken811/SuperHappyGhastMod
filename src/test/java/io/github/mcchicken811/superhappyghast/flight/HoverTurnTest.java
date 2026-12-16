package io.github.mcchicken811.superhappyghast.flight;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HoverTurnTest {
    private static final double EPSILON = 1.0E-6;

    private final HoverTurn turn = new HoverTurn();

    @Test
    void holdsTheHeadingWhileStill() {
        for (double look = 0.0; look < 720.0; look += 7.0) {
            turn.tick(false, 30.0, look, 1.0);
            assertEquals(30.0, turn.heading());
            assertEquals(0.0, turn.lead());
        }
    }

    @Test
    void movesAlongTheLookFromTheFirstTickWhileTheGhastTurns() {
        double heading = 0.0;
        double last = 0.0;
        for (int tick = 0; tick < 80; tick++) {
            turn.tick(true, heading, 170.0, 1.0);
            heading = turn.heading();
            assertEquals(170.0, heading + turn.lead(), EPSILON, "Tick " + tick);
            double step = heading - last;
            assertTrue(step >= 0.0 && step < 170.0 * HoverTurn.RATE, "It turned " + step + " in tick " + tick);
            if (tick == 0) {
                assertTrue(step < 5.0, "It started with a jerk of " + step);
            }
            last = heading;
        }
        assertEquals(170.0, heading, 1.0);
    }

    @Test
    void steersAsVanillaOnceTheGhastFacesThePilotsWay() {
        double heading = 0.0;
        for (int tick = 0; tick < 10; tick++) {
            turn.tick(true, heading, 0.0, 1.0);
        }
        // Then the pilot turns steadily. Vanilla moves the ghast along its heading, which lags behind.
        double vanilla = 0.0;
        for (int tick = 1; tick < 60; tick++) {
            double look = 3.0 * tick;
            turn.tick(true, heading, look, 1.0);
            heading = turn.heading();
            vanilla += (look - vanilla) * HoverTurn.RATE;
            // The turn's inertia makes a little difference at the start.
            assertEquals(vanilla, heading, 4.0);
            assertEquals(0.0, turn.lead(), EPSILON);
        }
        assertEquals(vanilla, heading, 0.5);
    }

    @Test
    void takesTheShortWayRound() {
        turn.tick(true, 170.0, -170.0, 1.0);
        assertTrue(turn.heading() > 170.0 && turn.heading() < 172.0);
        turn.tick(true, -350.0, 5.0, 1.0);
        assertTrue(turn.heading() < -349.5 && turn.heading() > -351.0, "Yaw can be any number of turns");
    }

    @Test
    void runsOnForAMomentAndThenStops() {
        for (double slowdown : new double[] {1.0, 3.0}) {
            turn.reset();
            double heading = 0.0;
            for (int tick = 0; tick < 10; tick++) {
                turn.tick(true, heading, 90.0, slowdown);
                heading = turn.heading();
            }
            double released = heading;
            double last = Double.MAX_VALUE;
            int ticks = 0;
            do {
                turn.tick(false, heading, 90.0, slowdown);
                assertTrue(turn.heading() - heading < last, "It should slow down");
                last = turn.heading() - heading;
                heading = turn.heading();
                assertEquals(0.0, turn.lead());
                ticks++;
            } while (last > 0.0);
            assertTrue(heading > released && heading - released < 10.0, "It ran on by " + (heading - released));
            assertTrue(ticks < 15 * slowdown, "It took " + ticks + " ticks to stop");
        }
    }

    @Test
    void aHeavyGhastTurnsSlowerAndDoesntSwingPast() {
        int[] needed = new int[3];
        double[] slowdowns = {1.0, 2.5, 12.0};
        for (int i = 0; i < slowdowns.length; i++) {
            turn.reset();
            double heading = 0.0;
            while (heading < 119.0) {
                turn.tick(true, heading, 120.0, slowdowns[i]);
                assertTrue(turn.heading() >= heading && turn.heading() <= 120.0, "It went to " + turn.heading());
                heading = turn.heading();
                needed[i]++;
            }
        }
        assertTrue(needed[0] < needed[1] && needed[1] < needed[2], "Heavier should be slower");
        assertEquals(2.5, (double) needed[1] / needed[0], 0.4);
    }
}
