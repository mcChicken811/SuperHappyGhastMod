package io.github.mcchicken811.superhappyghast.mixin;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Asks a block item what it would place, which vanilla keeps to itself, to outline it on a deck beforehand. */
@Mixin(BlockItem.class)
public interface BlockItemAccessor {
    /**
     * Returns the block that the item would place, turned and shaped for its surroundings.
     *
     * @param context where and how it would be placed
     * @return the block, or null if it can't go there
     */
    @Invoker("getPlacementState")
    @Nullable BlockState superhappyghast$placementState(BlockPlaceContext context);
}
