package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.deck.DeckView;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Predicts clicks on Happy Ghasts' blocks as the server will run them. */
@Mixin(MultiPlayerGameMode.class)
abstract class MultiPlayerGameModeMixin {
    // Blocks turn to the player as they look from the ghast.
    @WrapMethod(method = "useItemOn")
    private InteractionResult superhappyghast$useOnGhast(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
            Operation<InteractionResult> original) {
        return DeckView.during(player, hit.getBlockPos(), () -> original.call(player, hand, hit));
    }

    @ModifyExpressionValue(method = "performUseItemOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isSecondaryUseActive()Z"))
    private boolean superhappyghast$buildAgainstShow(boolean original, @Local(argsOnly = true) LocalPlayer player,
            @Local(argsOnly = true) BlockHitResult hit) {
        return original || GhastDeck.isOnlyForShow(player.level(), hit.getBlockPos());
    }
}
