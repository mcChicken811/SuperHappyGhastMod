package io.github.mcchicken811.superhappyghast.mixin;

import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps a hovering ghast on the heading its pilot's client sends, on the server and for other players. Vanilla also turns
 * it toward the pilot's look there, which the pilot's client may not be doing.
 */
@Mixin(HappyGhast.class)
abstract class HappyGhastFollowMixin {
    @Inject(method = "tickRidden", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$followPilotsClient(Player controller, Vec3 riddenInput, CallbackInfo ci) {
        HappyGhast ghast = (HappyGhast) (Object) this;
        if (!ghast.canSimulateMovement() && !GhastFlight.inFlyMode(ghast)) {
            ghast.yBodyRot = ghast.getYRot();
            ghast.yHeadRot = ghast.getYRot();
            ci.cancel();
        }
    }
}
