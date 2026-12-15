package io.github.mcchicken811.superhappyghast.flight;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static io.github.mcchicken811.superhappyghast.flight.AimSway.STEADY_TICKS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AimSwayTest {
    @Test
    void shrinksWhileTheAimHoldsAndThenStaysSteady() {
        AimSway sway = new AimSway(new Random(1));
        double last = sway.reach();
        assertEquals(AimSway.START, last);
        for (int tick = 0; tick < STEADY_TICKS; tick++) {
            assertTrue(Math.hypot(sway.x(), sway.y()) <= sway.reach() + 1.0E-9, "Outside its reach");
            sway.tick();
            assertTrue(sway.reach() < last);
            last = sway.reach();
        }
        assertEquals(0.0, Math.hypot(sway.x(), sway.y()));
        sway.tick();
        assertEquals(0.0, sway.reach());
    }

    @Test
    void restartsAtFullStrength() {
        AimSway sway = new AimSway(new Random(2));
        for (int tick = 0; tick < 30; tick++) {
            sway.tick();
        }
        assertTrue(sway.reach() < AimSway.START / 2.0);
        sway.restart();
        assertEquals(AimSway.START, sway.reach());
    }

    @Test
    void wandersSmoothlyAndDifferentlyEachTime() {
        double average = 0.0;
        for (int seed = 0; seed < 200; seed++) {
            AimSway sway = new AimSway(new Random(seed));
            average += Math.hypot(sway.x(), sway.y()) / 200.0;
            double x = sway.x();
            for (int tick = 0; tick < STEADY_TICKS; tick++) {
                sway.tick();
                assertTrue(Math.abs(sway.x() - x) < 0.5, "Jumped by " + (sway.x() - x));
                x = sway.x();
            }
        }
        // Points spread evenly over a circle lie two thirds of the way out on average.
        assertEquals(AimSway.START * 2.0 / 3.0, average, 0.05);
    }
}
