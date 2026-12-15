package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.deck.DeckCell;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Lets players break deck blocks, although their cells are above the world's height limit. */
@Mixin(ServerPlayerGameMode.class)
abstract class ServerPlayerGameModeMixin {
    @ModifyVariable(method = "handleBlockBreakAction", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int superhappyghast$breakAboveLimit(int maxY, @Local(argsOnly = true) BlockPos pos) {
        return DeckCell.inCells(pos.getY()) ? Integer.MAX_VALUE : maxY;
    }
}
