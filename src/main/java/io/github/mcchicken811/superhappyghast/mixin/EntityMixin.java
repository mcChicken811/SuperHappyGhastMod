package io.github.mcchicken811.superhappyghast.mixin;

import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Puts the eyes of a tilted ghast's pilot where they are drawn, above their seat along the ghast's up direction.
 * Everything they aim, reach or throw starts from there, on both sides.
 */
@Mixin(Entity.class)
abstract class EntityMixin {
    @Inject(method = "getEyePosition()Lnet/minecraft/world/phys/Vec3;", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$tiltedEyes(CallbackInfoReturnable<Vec3> cir) {
        if ((Object) this instanceof Player player && GhastFlight.isTiltedPilot(player)) {
            cir.setReturnValue(GhastFlight.tiltedEye(player, 1.0F));
        }
    }

    @Inject(method = "getEyePosition(F)Lnet/minecraft/world/phys/Vec3;", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$tiltedEyesBetweenTicks(float partialTick, CallbackInfoReturnable<Vec3> cir) {
        if ((Object) this instanceof Player player && GhastFlight.isTiltedPilot(player)) {
            cir.setReturnValue(GhastFlight.tiltedEye(player, partialTick));
        }
    }

    @Inject(method = "getEyeY", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$tiltedEyeHeight(CallbackInfoReturnable<Double> cir) {
        if ((Object) this instanceof Player player && GhastFlight.isTiltedPilot(player)) {
            cir.setReturnValue(GhastFlight.tiltedEye(player, 1.0F).y);
        }
    }
}
