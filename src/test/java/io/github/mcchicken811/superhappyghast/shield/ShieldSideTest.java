package io.github.mcchicken811.superhappyghast.shield;

import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ShieldSideTest {
    @Test
    void mouthIsTheFrontMiddle() {
        assertEquals(ShieldSide.FRONT.slot(1), ShieldSide.MOUTH_SLOT);
        assertFalse(ShieldSide.mountable(ShieldSide.MOUTH_SLOT));
    }

    @Test
    void mountableSlotsSkipOnlyTheMouth() {
        int[] slots = IntStream.range(0, ShieldSide.MOUNTABLE).map(ShieldSide::mountableSlot).toArray();
        assertArrayEquals(new int[] {0, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11}, slots);
    }
}
