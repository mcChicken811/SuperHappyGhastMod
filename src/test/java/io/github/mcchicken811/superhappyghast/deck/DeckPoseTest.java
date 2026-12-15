package io.github.mcchicken811.superhappyghast.deck;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeckPoseTest {
    private static final Vec3 FEET = new Vec3(10.25, 64.0, -3.5);
    private static final AABB BLOCK = new AABB(1.0, 4.0, 1.0, 2.0, 5.0, 2.0);

    @Test
    void quarterTurnsAreExact() {
        assertEquals(List.of(new AABB(11.25, 68.0, -2.5, 12.25, 69.0, -1.5)), new DeckPose(FEET, 0.0).toWorld(BLOCK));
        // Facing west, the ghast's left is south.
        assertEquals(List.of(new AABB(8.25, 68.0, -2.5, 9.25, 69.0, -1.5)), new DeckPose(FEET, 90.0).toWorld(BLOCK));
        assertEquals(new DeckPose(FEET, 90.0).toWorld(BLOCK), new DeckPose(FEET, -270.00001).toWorld(BLOCK));
    }

    @Test
    void turnedBoxesKeepTheirPlaceAndSize() {
        for (double yaw = 5.0; yaw < 360.0; yaw += 20.0) {
            DeckPose pose = new DeckPose(FEET, yaw);
            List<AABB> slices = pose.toWorld(BLOCK);
            double area = slices.stream().mapToDouble(box -> box.getXsize() * box.getZsize()).sum();
            assertEquals(1.0, area, 0.1, "Area at yaw " + yaw);
            for (AABB slice : slices) {
                assertTrue(slice.getXsize() <= DeckPose.SLICE + 1.0E-9);
                Vec3 middle = pose.toLocal(slice.getCenter());
                assertTrue(BLOCK.inflate(0.01).contains(middle), "A slice is off at yaw " + yaw + ": " + middle);
            }
        }
    }

    @Test
    void pointsConvertIntoTheFrame() {
        Vec3 local = new DeckPose(FEET, 90.0).toLocal(new Vec3(8.75, 68.5, -2.0));
        assertEquals(new Vec3(1.5, 4.5, 1.5), local);
    }

    @Test
    void terrainStopsABoxWhereTheyMeet() {
        AABB box = new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0);
        AABB wall = new AABB(1.5, 0.0, 0.0, 2.5, 1.0, 1.0);
        assertEquals(0.5, DeckTerrain.limit(Direction.Axis.X, box, wall, 3.0));
        assertEquals(0.25, DeckTerrain.limit(Direction.Axis.X, box, wall, 0.25));
        assertEquals(-3.0, DeckTerrain.limit(Direction.Axis.X, box, wall, -3.0));
        assertEquals(3.0, DeckTerrain.limit(Direction.Axis.X, box.move(0.0, 1.0, 0.0), wall, 3.0), "It passes above");
        assertEquals(-0.5, DeckTerrain.limit(Direction.Axis.X, box.move(3.0, 0.0, 0.0), wall, -2.0));
    }

    @Test
    void aBoxThatTurnedIntoAWallStopsButCanLeave() {
        AABB box = new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 1.0);
        AABB touching = new AABB(0.9, 0.0, 0.0, 1.9, 1.0, 1.0);
        assertFalse(DeckTerrain.isDeep(box, touching));
        assertEquals(0.0, DeckTerrain.limit(Direction.Axis.X, box, touching, 1.0));
        assertEquals(-1.0, DeckTerrain.limit(Direction.Axis.X, box, touching, -1.0));
        assertEquals(1.0, DeckTerrain.limit(Direction.Axis.Z, box, touching, 1.0), "It slides along the wall");
        assertTrue(DeckTerrain.isDeep(box, new AABB(0.5, 0.0, 0.0, 1.5, 1.0, 1.0)));
        // A door is thinner than that, and still stops.
        AABB door = new AABB(0.0, 0.0, 0.0, 0.1875, 1.0, 1.0);
        assertEquals(0.3125, DeckTerrain.limit(Direction.Axis.Z, door.move(0.0, 0.0, -0.8125),
                new AABB(0.0, 0.0, 0.5, 1.0, 1.0, 1.5), 1.0));
    }
}
