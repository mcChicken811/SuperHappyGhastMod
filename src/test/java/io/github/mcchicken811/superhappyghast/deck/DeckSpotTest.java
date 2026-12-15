package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static io.github.mcchicken811.superhappyghast.deck.DeckSpot.EDGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DeckSpotTest {
    @Test
    void sevenSpotsRingTheTopExceptThePilotsSeat() {
        assertEquals(7, DeckSpot.values().length);
        assertNull(DeckSpot.nearest(0.0, EDGE), "The front middle is the pilot's seat");
        assertNull(DeckSpot.nearest(0.2, 1.2));
        assertEquals(DeckSpot.FRONT_LEFT, DeckSpot.nearest(1.4, 1.6));
        assertEquals(DeckSpot.BACK, DeckSpot.nearest(0.1, -2.0));
        assertEquals(DeckSpot.RIGHT, DeckSpot.nearest(-2.0, 0.3));
    }

    @Test
    void sideMiddlesStandOnTheirSeats() {
        assertEquals(DeckSpot.LEFT, DeckSpot.onSeat(SeatChoice.LEFT));
        assertEquals(DeckSpot.BACK, DeckSpot.onSeat(SeatChoice.BACK));
        assertEquals(DeckSpot.RIGHT, DeckSpot.onSeat(SeatChoice.RIGHT));
        assertNull(DeckSpot.onSeat(SeatChoice.FRONT));
        assertEquals(-1, DeckSpot.FRONT_LEFT.seat());
    }

    @Test
    void blocksFillTheirSpotAndConvertBack() {
        for (DeckSpot spot : DeckSpot.values()) {
            Vec3 centre = spot.fromBlock(new Vec3(0.5, 0.0, 0.5));
            assertEquals(new Vec3(spot.left(), DeckSpot.TOP, spot.forward()), centre);
            assertEquals(new Vec3(0.5, 0.0, 0.5), spot.toBlock(centre));
        }
        // A block's east is the ghast's left, and its south is out of the ghast's face.
        Vec3 corner = DeckSpot.FRONT_LEFT.fromBlock(new Vec3(1.0, 1.0, 1.0));
        assertEquals(new Vec3(2.0, DeckSpot.TOP + 1.0, 2.0), corner);
    }
}
