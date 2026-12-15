package io.github.mcchicken811.superhappyghast.client.mixin;

import io.github.mcchicken811.superhappyghast.client.GhastDeckClient;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets the crosshair aim at fixtures on a Happy Ghast's deck. They stand above the ghast's hitbox, so vanilla's
 * crosshair would look straight through them. A hit on a fixture counts as a hit on the ghast at that point.
 */
@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
    @Inject(method = "raycastHitResult", at = @At("RETURN"), cancellable = true)
    private void superhappyghast$aimAtDeck(float partialTick, Entity camera, CallbackInfoReturnable<HitResult> cir) {
        HitResult deck = GhastDeckClient.pick((LocalPlayer) (Object) this, camera, partialTick, cir.getReturnValue());
        if (deck != null) {
            cir.setReturnValue(deck);
        }
    }
}
