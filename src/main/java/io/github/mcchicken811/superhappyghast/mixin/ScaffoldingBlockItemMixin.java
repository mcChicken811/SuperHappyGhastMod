package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ScaffoldingBlockItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets scaffolding extend on a Happy Ghast, although its region is above the world's height limit. */
@Mixin(ScaffoldingBlockItem.class)
abstract class ScaffoldingBlockItemMixin {
    @ModifyExpressionValue(method = "updatePlacementContext", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;isInWorldBounds(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean superhappyghast$extendOnGhast(boolean original,
            @Local BlockPos.MutableBlockPos placementPos) {
        return original || DeckRegion.inRegions(placementPos.getY());
    }
}
