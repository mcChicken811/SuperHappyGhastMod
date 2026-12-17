package io.github.mcchicken811.superhappyghast.deck;

import net.minecraft.core.Direction;
import net.minecraft.world.level.CardinalLighting;
import org.joml.Quaterniond;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeckShadingTest {
    private static final CardinalLighting WORLD = CardinalLighting.DEFAULT;

    private static void expect(Quaterniond rotation, Direction face, float shade) {
        assertEquals(shade, DeckShading.turned(WORLD, rotation).byFace(face), 1.0E-5F, face + " after " + rotation);
    }

    @Test
    void aLevelBlockLooksAsInTheWorld() {
        for (Direction face : Direction.values()) {
            expect(new Quaterniond(), face, WORLD.byFace(face));
        }
    }

    @Test
    void facesTakeTheShadeOfWhereTheyPoint() {
        // A quarter turn swaps the sides and leaves the top.
        Quaterniond yaw = new Quaterniond().rotateY(Math.toRadians(90.0));
        expect(yaw, Direction.UP, WORLD.up());
        expect(yaw, Direction.NORTH, WORLD.west());
        expect(yaw, Direction.EAST, WORLD.north());
        // Upside down, the underside is bright.
        Quaterniond upsideDown = new Quaterniond().rotateZ(Math.PI);
        expect(upsideDown, Direction.DOWN, WORLD.up());
        expect(upsideDown, Direction.UP, WORLD.down());
        // Halfway between a north and a west side.
        expect(new Quaterniond().rotateY(Math.toRadians(45.0)), Direction.NORTH, (WORLD.north() + WORLD.west()) / 2.0F);
    }
}
