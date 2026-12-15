package io.github.mcchicken811.superhappyghast.seat;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static io.github.mcchicken811.superhappyghast.seat.SeatChoice.BACK;
import static io.github.mcchicken811.superhappyghast.seat.SeatChoice.FRONT;
import static io.github.mcchicken811.superhappyghast.seat.SeatChoice.LEFT;
import static io.github.mcchicken811.superhappyghast.seat.SeatChoice.RIGHT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeatChoiceTest {
    private static final UUID ALEX = new UUID(1, 1);
    private static final UUID SAM = new UUID(2, 2);

    @Test
    void clickedSidePicksItsSeat() {
        assertEquals(FRONT, SeatChoice.seatFor(0.5, 2.0));
        assertEquals(BACK, SeatChoice.seatFor(-0.5, -2.0));
        assertEquals(LEFT, SeatChoice.seatFor(2.0, 1.0));
        assertEquals(RIGHT, SeatChoice.seatFor(-2.0, -1.0));
    }

    @Test
    void seatsStayPutAndFillFrontFirst() {
        SeatMap seats = SeatMap.EMPTY.with(ALEX, BACK);
        assertEquals(FRONT, seats.firstFree());
        assertFalse(seats.isFree(BACK));
        seats = seats.with(SAM, FRONT).without(SAM);
        assertEquals(BACK, seats.seatOf(ALEX));
        assertEquals(-1, seats.seatOf(SAM));
        assertTrue(seats.isFree(FRONT));
        for (int seat = 0; seat < SeatChoice.SEATS; seat++) {
            seats = seats.with(new UUID(9, seat), seat);
        }
        assertEquals(-1, seats.firstFree());
    }
}
