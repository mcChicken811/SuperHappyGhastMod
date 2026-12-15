package io.github.mcchicken811.superhappyghast.flight;

import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlightCursorTest {
    // Long enough for the cursor to reach its target.
    private static final double SETTLED = 5.0;
    @Test
    void staysWhereItIsDraggedWithinItsLimit() {
        FlightCursor cursor = new FlightCursor();
        cursor.drag(FlightCursor.REACH_DEGREES / 2.0, 0.0);
        cursor.follow(SETTLED);
        assertEquals(0.5, cursor.x(), 1.0E-9);
        assertTrue(cursor.yawInput() > 0.3 && cursor.yawInput() < 0.5);
        cursor.drag(1_000.0, 1_000.0);
        cursor.follow(SETTLED);
        assertEquals(1.0, Math.hypot(cursor.x(), cursor.y()), 1.0E-9);
        assertEquals(1.0, Math.hypot(cursor.yawInput(), cursor.pitchInput()), 1.0E-9);
        cursor.centre();
        assertEquals(0.0, cursor.x());
        assertEquals(0.0, cursor.yawInput());
    }

    @Test
    void smallOffsetsFlyStraight() {
        FlightCursor cursor = new FlightCursor();
        cursor.drag(FlightCursor.REACH_DEGREES * FlightCursor.DEAD_ZONE * 0.9, 0.0);
        cursor.follow(SETTLED);
        assertEquals(0.0, cursor.yawInput());
    }

    @Test
    void pointsThroughItsPlaceOnScreen() {
        FlightCursor cursor = new FlightCursor();
        Vector3d ahead = cursor.direction(70.0);
        assertEquals(1.0, ahead.z, 1.0E-9);
        // At the limit it is drawn 0.3 of the screen's height from the centre, 0.6 of the way to the top edge.
        cursor.drag(0.0, -1_000.0);
        cursor.follow(SETTLED);
        Vector3d up = cursor.direction(90.0);
        assertEquals(0.6, up.y / up.z, 1.0E-9);
        assertEquals(0.0, up.x, 1.0E-9);
        // Right on screen is the ghast's right, which is -x.
        cursor.centre();
        cursor.drag(1_000.0, 0.0);
        cursor.follow(SETTLED);
        assertTrue(cursor.direction(90.0).x < -0.5);
        // Zooming in narrows the angle.
        assertTrue(cursor.direction(30.0).x > cursor.direction(90.0).x);
    }

    @Test
    void followsTheMouseWithoutJumpingOrOvershooting() {
        FlightCursor cursor = new FlightCursor();
        cursor.drag(FlightCursor.REACH_DEGREES * 0.5, 0.0);
        assertEquals(0.0, cursor.x(), "Dragging alone should not move the cursor");
        double last = 0.0;
        for (int frame = 0; frame < 120; frame++) {
            cursor.follow(1.0 / 60.0);
            assertTrue(cursor.x() >= last && cursor.x() <= 0.5, "Frame " + frame + " at " + cursor.x());
            last = cursor.x();
        }
        assertEquals(0.5, last, 1.0E-3);
    }

    @Test
    void largeFlicksArriveSoonerThanSmallCorrections() {
        // Share of the way covered after a twentieth of a second.
        double small = shareCovered(0.1);
        double large = shareCovered(1.0);
        assertTrue(small > 0.3 && small < 0.5, "Small correction covered " + small);
        assertTrue(large > 0.65, "Large flick covered " + large);
    }

    private static double shareCovered(double distance) {
        FlightCursor cursor = new FlightCursor();
        cursor.drag(FlightCursor.REACH_DEGREES * distance, 0.0);
        cursor.follow(0.05);
        return cursor.x() / distance;
    }

    @Test
    void smoothsOutATremblingHand() {
        FlightCursor cursor = new FlightCursor();
        double tremor = 0.02;
        for (int frame = 0; frame < 60; frame++) {
            cursor.drag(FlightCursor.REACH_DEGREES * (frame % 2 == 0 ? tremor : -tremor), 0.0);
            cursor.follow(1.0 / 60.0);
        }
        // The mouse swings by the full tremor every frame. The cursor should hardly leave the middle of it.
        assertTrue(Math.abs(cursor.x() - tremor / 2.0) < tremor / 8.0, "Still trembling at " + cursor.x());
    }

    @Test
    void feelsTheSameAtAnyFrameRate() {
        double[] at = new double[3];
        int[] frameRates = {30, 60, 240};
        for (int i = 0; i < frameRates.length; i++) {
            FlightCursor cursor = new FlightCursor();
            cursor.drag(FlightCursor.REACH_DEGREES * 0.8, 0.0);
            for (int frame = 0; frame < frameRates[i] / 10; frame++) {
                cursor.follow(1.0 / frameRates[i]);
            }
            at[i] = cursor.x();
        }
        assertEquals(at[2], at[0], 0.005);
        assertEquals(at[2], at[1], 0.005);
    }
}
