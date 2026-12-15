package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Which blocks a Happy Ghast can carry. Any block can stand on the deck unless it is too heavy, doesn't fit in one
 * block or is in {@link #CANNOT_PLACE}.
 */
public final class DeckRules {
    /** Blocks that are too heavy whatever their hardness. */
    public static final TagKey<Block> TOO_HEAVY = tag("happy_ghast_too_heavy");
    /** Blocks a ghast can carry whatever their hardness. */
    public static final TagKey<Block> CAN_CARRY = tag("happy_ghast_can_carry");
    /** Blocks that can't stand on the deck for other reasons, such as a dragon egg, which teleports away. */
    public static final TagKey<Block> CANNOT_PLACE = tag("happy_ghast_cannot_place");
    /** Blocks that are only for show on the deck. They can't be used and don't tick, such as TNT and spawners. */
    public static final TagKey<Block> INERT = tag("happy_ghast_inert");

    /** Blocks that count as small decorations whatever their shape. */
    public static final TagKey<Block> DECORATIONS = tag("happy_ghast_decorations");
    /** Blocks that never count as small decorations, such as banners, which look larger than their shape. */
    public static final TagKey<Block> NOT_DECORATIONS = tag("happy_ghast_not_decorations");

    /** Blocks this hard are too heavy: obsidian and everything harder. */
    public static final float HEAVY_HARDNESS = 50.0F;

    /**
     * The widest a small decoration's outline can be: 10 pixels, as a piglin's head. The gaps are 8 pixels wide, so the
     * widest reach a pixel into the blocks beside them.
     */
    public static final double DECORATION_WIDTH = 0.625;

    private static final double EPSILON = 1.0E-4;

    private DeckRules() {}

    private static TagKey<Block> tag(String name) {
        return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, name));
    }

    /**
     * Returns whether a block is too heavy for a ghast: unbreakable, as hard as obsidian, or tagged.
     *
     * @param state the block
     * @return true if a ghast can't lift it
     */
    public static boolean isTooHeavy(BlockState state) {
        if (state.is(CAN_CARRY)) {
            return false;
        }
        float hardness = state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        return state.is(TOO_HEAVY) || hardness < 0.0F || hardness >= HEAVY_HARDNESS;
    }

    /**
     * Returns whether a block fits within one block space, unlike a bed or a door.
     *
     * @param state the block
     * @return true if it is a single block that doesn't stick out
     */
    public static boolean isOneBlock(BlockState state) {
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || state.hasProperty(BlockStateProperties.BED_PART)) {
            return false;
        }
        VoxelShape shape = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        if (shape.isEmpty()) {
            return true;
        }
        AABB bounds = shape.bounds();
        return bounds.minX >= -EPSILON && bounds.minY >= -EPSILON && bounds.minZ >= -EPSILON
                && bounds.maxX <= 1.0 + EPSILON && bounds.maxY <= 1.0 + EPSILON && bounds.maxZ <= 1.0 + EPSILON;
    }

    /**
     * Returns whether a block is small enough for the gaps between the larger spots, such as a lantern, a skull or a
     * flower pot.
     *
     * @param state the block
     * @return true if its outline is narrow and stands in the middle, or it is tagged
     */
    public static boolean isDecoration(BlockState state) {
        if (state.is(NOT_DECORATIONS)) {
            return false;
        }
        if (state.is(DECORATIONS)) {
            return true;
        }
        VoxelShape shape = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        if (shape.isEmpty()) {
            return false;
        }
        // Vanilla shifts plants at random, but not on the deck.
        AABB bounds = shape.bounds().move(state.getOffset(BlockPos.ZERO).scale(-1.0));
        double reach = DECORATION_WIDTH / 2.0 + EPSILON;
        return bounds.minX >= 0.5 - reach && bounds.maxX <= 0.5 + reach
                && bounds.minZ >= 0.5 - reach && bounds.maxZ <= 0.5 + reach;
    }

    /**
     * Returns whether a block can stand on a spot.
     *
     * @param spot the spot
     * @param state the block
     * @return true if a ghast can carry it there
     */
    public static boolean fits(DeckSpot spot, BlockState state) {
        return !state.is(CANNOT_PLACE) && !isTooHeavy(state) && isOneBlock(state)
                && (!spot.small() || isDecoration(state));
    }
}
