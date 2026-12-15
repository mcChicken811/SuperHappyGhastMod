package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.deck.DeckGrid;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets pistons on a Happy Ghast push its blocks, although its region is above the world's height limit. They can't
 * move its body, or push a block too far from it.
 */
@Mixin(PistonBaseBlock.class)
abstract class PistonBaseBlockMixin {
    @ModifyExpressionValue(method = "isPushable", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getMaxY()I"))
    private static int superhappyghast$noLimitOnGhast(int maxY, @Local(argsOnly = true) BlockPos pos) {
        return DeckRegion.inRegions(pos.getY()) ? Integer.MAX_VALUE : maxY;
    }

    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private static void superhappyghast$stayOnGhast(BlockState state, Level level, BlockPos pos, Direction direction,
            boolean allowDestroyable, Direction connectionDirection, CallbackInfoReturnable<Boolean> cir) {
        DeckRegion region = DeckRegion.at(level, pos);
        if (region != null && !state.isAir() && (!DeckGrid.canHold(region.cell(pos))
                || !DeckGrid.canHold(region.cell(pos.relative(direction))))) {
            cir.setReturnValue(false);
        }
    }
}
