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
            turn.tick(false, 30.0, look);
            assertEquals(30.0, turn.heading());
            assertEquals(0.0, turn.lead());
        }
    }

    @Test
    void movesAlongTheLookFromTheFirstTickWhileTheGhastTurns() {
        double heading = 0.0;
        double last = 0.0;
        for (int tick = 0; tick < 80; tick++) {
            turn.tick(true, heading, 170.0);
            heading = turn.heading();
            assertEquals(170.0, heading + turn.lead(), EPSILON, "Tick " + tick);
            double step = heading - last;
            assertTrue(step >= 0.0 && step < 170.0 * HoverTurn.RATE, "It turned " + step + " in tick " + tick);
            if (tick == 0) {
                assertTrue(step < 3.0, "It started with a jerk of " + step);
            }
            last = heading;
        }
        assertEquals(170.0, heading, 1.0);
    }

    @Test
    void steersAsVanillaOnceTheGhastFacesThePilotsWay() {
        double heading = 0.0;
        for (int tick = 0; tick < 10; tick++) {
            turn.tick(true, heading, 0.0);
        }
        // Then the pilot turns steadily. Vanilla moves the ghast along its heading, which lags behind.
        double vanilla = 0.0;
        for (int tick = 1; tick < 60; tick++) {
            double look = 3.0 * tick;
            turn.tick(true, heading, look);
            heading = turn.heading();
            vanilla += (look - vanilla) * HoverTurn.RATE;
            assertEquals(vanilla, heading, EPSILON);
            assertEquals(0.0, turn.lead(), EPSILON);
        }
    }

    @Test
    void takesTheShortWayRound() {
        turn.tick(true, 170.0, -170.0);
        assertTrue(turn.heading() > 170.0 && turn.heading() < 172.0);
        turn.tick(true, -350.0, 5.0);
        assertTrue(turn.heading() < -349.5 && turn.heading() > -351.0, "Yaw can be any number of turns");
    }

    @Test
    void stopsAtOnce() {
        turn.tick(true, 0.0, 90.0);
        double heading = turn.heading();
        turn.tick(false, heading, 90.0);
        assertEquals(heading, turn.heading());
        assertEquals(0.0, turn.lead());
    }
}
