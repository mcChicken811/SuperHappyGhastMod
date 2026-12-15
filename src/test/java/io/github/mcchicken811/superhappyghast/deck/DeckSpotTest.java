package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.seat.SeatChoice;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static io.github.mcchicken811.superhappyghast.deck.DeckSpot.EDGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeckSpotTest {
    @Test
    void sevenSpotsRingTheTopExceptThePilotsSeat() {
        assertEquals(7, Arrays.stream(DeckSpot.values()).filter(spot -> !spot.small()).count());
        assertNull(DeckSpot.nearest(0.0, EDGE, false), "The front middle is the pilot's seat");
        assertNull(DeckSpot.nearest(0.2, 1.2, false));
        assertEquals(DeckSpot.FRONT_LEFT, DeckSpot.nearest(1.4, 1.6, false));
        assertEquals(DeckSpot.BACK, DeckSpot.nearest(0.1, -2.0, false));
        assertEquals(DeckSpot.RIGHT, DeckSpot.nearest(-2.0, 0.3, false));
    }

    @Test
    void decorationsAlsoFitTheGapsBetweenFullBlocks() {
        assertEquals(8, Arrays.stream(DeckSpot.values()).filter(DeckSpot::small).count());
        assertEquals(DeckSpot.GAP_FRONT_LEFT, DeckSpot.nearest(0.7, 1.6, true));
        assertEquals(DeckSpot.FRONT_LEFT, DeckSpot.nearest(0.8, 1.6, false), "A full block doesn't fit in a gap");
        assertEquals(DeckSpot.GAP_RIGHT_BACK, DeckSpot.nearest(-1.4, -0.8, true));
        assertEquals(DeckSpot.BACK, DeckSpot.nearest(0.1, -1.5, true), "Decorations fit the large spots too");
        assertNull(DeckSpot.nearest(0.1, 1.5, true), "The pilot's seat takes no decoration");
        // Each gap is half a block wide, between the edges of the full blocks beside it.
        for (DeckSpot gap : DeckSpot.values()) {
            for (DeckSpot other : DeckSpot.values()) {
                double apart = Math.max(Math.abs(gap.left() - other.left()), Math.abs(gap.forward() - other.forward()));
                if (gap.small() && gap != other) {
                    assertTrue(apart >= (other.small() ? 0.5 : 0.75), gap + " overlaps " + other);
                }
            }
        }
    }

    @Test
    void gapsHaveTheSpaceBetweenTheBlocksBesideThem() {
        assertEquals(new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0), DeckSpot.LEFT.space().bounds());
        for (DeckSpot gap : DeckSpot.values()) {
            AABB space = gap.space().bounds().move(gap.fromBlock(Vec3.ZERO));
            assertTrue(space.minX >= -2.0 && space.maxX <= 2.0 && space.minZ >= -2.0 && space.maxZ <= 2.0,
                    gap + " sticks out");
            for (DeckSpot other : DeckSpot.values()) {
                assertTrue(gap == other || !space.intersects(other.space().bounds().move(other.fromBlock(Vec3.ZERO))),
                        gap + " overlaps " + other);
            }
        }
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
