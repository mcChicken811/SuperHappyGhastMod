package io.github.mcchicken811.superhappyghast.client.mixin;

import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps vanilla from undoing what the player did to a Happy Ghast's blocks. It waits for block updates that never come,
 * because the ghast syncs its own blocks, which end a prediction.
 */
@Mixin(BlockStatePredictionHandler.class)
abstract class BlockStatePredictionHandlerMixin {
    @Inject(method = "retainKnownServerState", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$leaveToGhast(BlockPos pos, BlockState state, LocalPlayer player, CallbackInfo ci) {
        if (DeckRegion.at(player.level(), pos) != null) {
            ci.cancel();
        }
    }
}
