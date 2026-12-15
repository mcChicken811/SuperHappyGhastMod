package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Applies the rules for building on a Happy Ghast once vanilla has worked out which block goes where. */
@Mixin(BlockItem.class)
abstract class BlockItemMixin {
    @WrapOperation(method = "place", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/BlockItem;placeBlock("
                    + "Lnet/minecraft/world/item/context/BlockPlaceContext;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean superhappyghast$askGhast(BlockItem item, BlockPlaceContext context, BlockState state,
            Operation<Boolean> original) {
        return GhastDeck.mayPlace(context, state) && original.call(item, context, state);
    }
}
