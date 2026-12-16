package io.github.mcchicken811.superhappyghast.flight;

import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CameraLagTest {
    private static final double TICKS = 4.0;
    private static final double LIMIT = 10.0;

    private static Vector3d ahead(double blocks) {
        return new Vector3d(0.0, 0.0, blocks);
    }

    @Test
    void trailsASteadyMovementByTheSameNumberOfTicksOfIt() {
        CameraLag lag = new CameraLag(TICKS, LIMIT);
        double last = 0.0;
        for (int tick = 0; tick < 40; tick++) {
            lag.tick(ahead(0.5));
            double gap = -lag.at(1.0).z;
            assertTrue(gap > last - 1.0E-9, "The gap should only grow");
            last = gap;
        }
        assertEquals(0.5 * TICKS, last, 0.01);
    }

    @Test
    void comesToRestWithoutSwingingPast() {
        CameraLag lag = new CameraLag(TICKS, LIMIT);
        for (int tick = 0; tick < 20; tick++) {
            lag.tick(ahead(1.0));
        }
        double last = -lag.at(1.0).z;
        for (int tick = 0; tick < 30; tick++) {
            lag.tick(ahead(0.0));
            double gap = -lag.at(1.0).z;
            assertTrue(gap >= 0.0 && gap < last, "The gap went from " + last + " to " + gap);
            last = gap;
        }
        assertTrue(last < 0.01, "It should have caught up, but is still " + last + " behind");
    }

    /** Follows the same speeding up and stopping at a frame rate and returns the camera's path, every twentieth second. */
    private static double[] path(int framesPerSecond) {
        CameraLag lag = new CameraLag(TICKS, LIMIT);
        double[] path = new double[40];
        double followed = 0.0;
        double speed = 0.0;
        int tick = 0;
        for (int frame = 0; tick < path.length; frame++) {
            double now = frame * 20.0 / framesPerSecond;
            while (tick < path.length && now >= tick - 1.0E-9) {
                followed += speed;
                speed = tick < 20 ? Math.min(1.2, speed + 0.1) : 0.0;
                lag.tick(ahead(speed));
                path[tick++] = followed + lag.at(0.0).z;
            }
            // Drawing a frame must not change anything.
            lag.at(now - tick + 1.0);
        }
        return path;
    }

    @Test
    void theFrameRateMakesNoDifference() {
        double[] expected = path(240);
        for (int framesPerSecond : new int[] {30, 60, 144}) {
            double[] path = path(framesPerSecond);
            for (int tick = 0; tick < path.length; tick++) {
                assertEquals(expected[tick], path[tick], 1.0E-9, framesPerSecond + " frames a second, tick " + tick);
            }
        }
    }

    @Test
    void itsSpeedNeverJumps() {
        CameraLag lag = new CameraLag(TICKS, 1_000.0);
        double step = 1.0 / 12.0;
        double at = 0.0;
        double followed = 0.0;
        double lastSpeed = 0.0;
        for (int tick = 0; tick < 30; tick++) {
            // Starts and stops dead, unlike a ghast.
            double moved = tick >= 5 && tick < 15 ? 1.0 : 0.0;
            lag.tick(ahead(moved));
            for (int frame = 1; frame <= 12; frame++) {
                double now = followed + moved * frame * step + lag.at(frame * step).z;
                double speed = (now - at) / step;
                assertTrue(Math.abs(speed - lastSpeed) < 0.03, "The speed jumped from " + lastSpeed + " to " + speed);
                at = now;
                lastSpeed = speed;
            }
            followed += moved;
        }
    }

    @Test
    void neverGoesPastTheLimit() {
        CameraLag lag = new CameraLag(TICKS, LIMIT);
        double last = 0.0;
        for (int tick = 0; tick < 60; tick++) {
            lag.tick(ahead(9.0));
            double gap = -lag.at(1.0).z;
            assertTrue(gap < LIMIT && gap >= last, "The gap is " + gap);
            last = gap;
        }
        assertTrue(last > LIMIT * 0.95, "It should come close to the limit, not " + last);
        lag.reset();
        assertEquals(0.0, lag.at(0.5).length());
    }
}
