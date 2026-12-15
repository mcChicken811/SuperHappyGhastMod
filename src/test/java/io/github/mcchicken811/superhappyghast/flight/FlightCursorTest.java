package io.github.mcchicken811.superhappyghast.flight;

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
}
