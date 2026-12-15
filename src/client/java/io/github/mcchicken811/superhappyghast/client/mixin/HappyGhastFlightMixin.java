package io.github.mcchicken811.superhappyghast.client.mixin;

import io.github.mcchicken811.superhappyghast.client.FlightControls;
import io.github.mcchicken811.superhappyghast.client.GhastRocketsClient;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Flies the ghast this client's player pilots in fly mode, in place of vanilla's steering and movement, stops it
 * before they get off, and adds rocket boosts.
 */
@Mixin(HappyGhast.class)
abstract class HappyGhastFlightMixin {
    @Inject(method = "tickRidden", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$steerFlying(Player controller, Vec3 riddenInput, CallbackInfo ci) {
        HappyGhast ghast = (HappyGhast) (Object) this;
        if (FlightControls.flies(ghast)) {
            FlightControls.steer(ghast);
            ci.cancel();
        }
    }

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$moveFlying(Vec3 input, CallbackInfo ci) {
        HappyGhast ghast = (HappyGhast) (Object) this;
        if (FlightControls.flies(ghast)) {
            FlightControls.move(ghast);
            ci.cancel();
        } else if (FlightControls.isLeaving(ghast)) {
            FlightControls.brake(ghast);
            ci.cancel();
        } else {
            GhastRocketsClient.pushHovering(ghast, input);
        }
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void superhappyghast$tickRockets(CallbackInfo ci) {
        HappyGhast ghast = (HappyGhast) (Object) this;
        if (ghast.level().isClientSide()) {
            GhastRocketsClient.tick(ghast);
        }
    }
}
