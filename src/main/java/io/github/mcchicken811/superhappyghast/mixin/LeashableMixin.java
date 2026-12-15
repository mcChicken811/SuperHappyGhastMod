package io.github.mcchicken811.superhappyghast.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.GhastFrame;
import io.github.mcchicken811.superhappyghast.flight.GhastFlight;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Pulls a boat or animal hanging from a tilted ghast toward the body's turned corners. Vanilla only turns by yaw. */
@Mixin(Leashable.class)
interface LeashableMixin {
    // The second turn is the holder's. The first is the hanging entity's own.
    @WrapOperation(method = "computeElasticInteraction", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/phys/Vec3;yRot(F)Lnet/minecraft/world/phys/Vec3;", ordinal = 1))
    private static Vec3 superhappyghast$pullTowardTiltedBody(Vec3 point, float radians, Operation<Vec3> original,
            @Local(argsOnly = true, ordinal = 1) Entity holder) {
        if (holder instanceof HappyGhast ghast && GhastFlight.attitude(ghast).active()) {
            return GhastFrame.fromFeet(ghast, point, GhastFrame.rotation(ghast));
        }
        return original.call(point, radians);
    }
}
