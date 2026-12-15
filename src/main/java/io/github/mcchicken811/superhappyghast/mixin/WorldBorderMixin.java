package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps a small world border from stopping players using deck blocks, whose regions lie outside it. */
@Mixin(WorldBorder.class)
abstract class WorldBorderMixin {
    @ModifyReturnValue(method = "isWithinBounds(Lnet/minecraft/core/BlockPos;)Z", at = @At("RETURN"))
    private boolean superhappyghast$includeDecks(boolean original, BlockPos pos) {
        return original || DeckRegion.inRegions(pos.getY());
    }
}
