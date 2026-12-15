package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.client.HoverSteering;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Holds the heading of the hovering ghast this client's player pilots, except while they move it. */
@Mixin(HappyGhast.class)
abstract class HappyGhastHoverMixin {
    @ModifyReturnValue(method = "getRiddenInput", at = @At("RETURN"))
    private Vec3 superhappyghast$moveAlongLook(Vec3 original, @Local(argsOnly = true) Player controller) {
        return HoverSteering.input((HappyGhast) (Object) this, controller, original);
    }

    @Inject(method = "tickRidden", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$holdHeading(Player controller, Vec3 riddenInput, CallbackInfo ci) {
        if (HoverSteering.steer((HappyGhast) (Object) this, controller)) {
            ci.cancel();
        }
    }
}
