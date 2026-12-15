package io.github.mcchicken811.superhappyghast.deck;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.List;

/** Which blocks players can place on a Happy Ghast: any that aren't too heavy or in {@link #CANNOT_PLACE}. */
public final class DeckRules {
    /** Blocks that are too heavy whatever their hardness. */
    public static final TagKey<Block> TOO_HEAVY = tag("happy_ghast_too_heavy");
    /** Blocks a ghast can carry whatever their hardness. */
    public static final TagKey<Block> CAN_CARRY = tag("happy_ghast_can_carry");
    /** Blocks that can't stand on a ghast for other reasons, such as a dragon egg, which teleports away. */
    public static final TagKey<Block> CANNOT_PLACE = tag("happy_ghast_cannot_place");
    /** Blocks that are only for show on a ghast. They can't be used and don't tick, such as TNT, spawners and beds. */
    public static final TagKey<Block> INERT = tag("happy_ghast_inert");

    /** Blocks this hard are too heavy: obsidian and everything harder. */
    public static final float HEAVY_HARDNESS = 50.0F;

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
     * Returns every position that placing a block fills, such as both halves of a door.
     *
     * @param state the half that the item places first
     * @param pos its position
     * @return the positions, that one first
     */
    static List<BlockPos> positions(BlockState state, BlockPos pos) {
        if (state.getValueOrElse(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER)
                == DoubleBlockHalf.LOWER) {
            return List.of(pos, pos.above());
        }
        if (state.getValueOrElse(BlockStateProperties.BED_PART, BedPart.HEAD) == BedPart.FOOT) {
            return List.of(pos, pos.relative(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
        }
        return List.of(pos);
    }
}
