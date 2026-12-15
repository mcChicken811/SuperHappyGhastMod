package io.github.mcchicken811.superhappyghast.flight;

import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlightCursorTest {
    @Test
    void staysWhereItIsDraggedWithinItsLimit() {
        FlightCursor cursor = new FlightCursor();
        cursor.drag(FlightCursor.REACH_DEGREES / 2.0, 0.0);
        assertEquals(0.5, cursor.x(), 1.0E-9);
        assertTrue(cursor.yawInput() > 0.3 && cursor.yawInput() < 0.5);
        cursor.drag(1_000.0, 1_000.0);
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
        assertEquals(0.0, cursor.yawInput());
    }

    @Test
    void pointsThroughItsPlaceOnScreen() {
        FlightCursor cursor = new FlightCursor();
        Vector3d ahead = cursor.direction(70.0);
        assertEquals(1.0, ahead.z, 1.0E-9);
        // At the limit it is drawn 0.3 of the screen's height from the centre, 0.6 of the way to the top edge.
        cursor.drag(0.0, -1_000.0);
        Vector3d up = cursor.direction(90.0);
        assertEquals(0.6, up.y / up.z, 1.0E-9);
        assertEquals(0.0, up.x, 1.0E-9);
        // Right on screen is the ghast's right, which is -x.
        cursor.centre();
        cursor.drag(1_000.0, 0.0);
        assertTrue(cursor.direction(90.0).x < -0.5);
        // Zooming in narrows the angle.
        assertTrue(cursor.direction(30.0).x > cursor.direction(90.0).x);
    }
}
