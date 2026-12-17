package io.github.mcchicken811.superhappyghast.deck;

import net.minecraft.core.Direction;
import net.minecraft.world.level.CardinalLighting;
import org.joml.Quaterniondc;
import org.joml.Vector3d;

/** Vanilla's fixed shading of block faces, such as dark undersides, for blocks that are turned with a ghast. */
public final class DeckShading {
    private DeckShading() {}

    /**
     * Returns how dark each face of a turned block is. A face between two of the world's directions gets a mix of their
     * shades.
     *
     * @param world the shading of faces that point along the world's axes
     * @param rotation the turn from the block to the world
     * @return the shading of the turned block's faces
     */
    public static CardinalLighting turned(CardinalLighting world, Quaterniondc rotation) {
        return new CardinalLighting(shade(world, rotation, Direction.DOWN), shade(world, rotation, Direction.UP),
                shade(world, rotation, Direction.NORTH), shade(world, rotation, Direction.SOUTH),
                shade(world, rotation, Direction.WEST), shade(world, rotation, Direction.EAST));
    }

    private static float shade(CardinalLighting world, Quaterniondc rotation, Direction face) {
        Vector3d normal = rotation.transform(new Vector3d(face.getStepX(), face.getStepY(), face.getStepZ()));
        // Ask byFace, because Iris answers there for shader packs that shade faces themselves.
        return (float) (normal.x * normal.x * world.byFace(normal.x > 0.0 ? Direction.EAST : Direction.WEST)
                + normal.y * normal.y * world.byFace(normal.y > 0.0 ? Direction.UP : Direction.DOWN)
                + normal.z * normal.z * world.byFace(normal.z > 0.0 ? Direction.SOUTH : Direction.NORTH));
    }
}
