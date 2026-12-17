package io.github.mcchicken811.superhappyghast.client.mixin;

import io.github.mcchicken811.superhappyghast.client.FlightAim;
import io.github.mcchicken811.superhappyghast.client.FlightCamera;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.mcchicken811.superhappyghast.client.DeckSleepers;
import io.github.mcchicken811.superhappyghast.client.FlightControls;
import io.github.mcchicken811.superhappyghast.client.PilotCamera;
import io.github.mcchicken811.superhappyghast.flight.PilotView;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes the pilot's view to the ghast in fly mode, including the roll vanilla's camera has no setting for, and places
 * their third-person camera.
 */
@Mixin(Camera.class)
// Vanilla initializes the shadowed fields.
@SuppressWarnings("NullAway.Init")
abstract class CameraMixin {
    @Shadow
    @Final
    private static Vector3fc FORWARDS;
    @Shadow
    @Final
    private static Vector3fc UP;
    @Shadow
    @Final
    private static Vector3fc LEFT;
    @Shadow
    private @Nullable Entity entity;
    @Shadow
    private Vec3 position;
    @Shadow
    @Final
    private Vector3f forwards;
    @Shadow
    @Final
    private Vector3f up;
    @Shadow
    @Final
    private Vector3f left;
    @Shadow
    @Final
    private Quaternionf rotation;
    @Shadow
    private float eyeHeight;
    @Shadow
    private float eyeHeightOld;

    @Shadow
    protected abstract void setPosition(Vec3 position);

    // After vanilla places the camera at the entity's eyes, and before third person moves it back along the view.
    @Inject(method = "alignWithEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;setPosition(DDD)V", shift = At.Shift.AFTER))
    private void superhappyghast$cockpitView(float partialTicks, CallbackInfo ci) {
        Entity followed = entity;
        if (followed == null) {
            return;
        }
        setPosition(position.add(FlightCamera.eyeShift(followed, Mth.lerp(partialTicks, eyeHeightOld, eyeHeight),
                partialTicks)));
        Vec3 inBed = DeckSleepers.eyes(followed, Mth.lerp(partialTicks, eyeHeightOld, eyeHeight), partialTicks);
        if (inBed != null) {
            setPosition(inBed);
        }
        FlightAim.seenFrom(position);
        superhappyghast$turn(FlightCamera.rotation(followed, partialTicks));
    }

    // The front view turns round to face the player, by yaw and pitch alone. Keep the roll.
    @Inject(method = "alignWithEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 2, shift = At.Shift.AFTER))
    private void superhappyghast$frontView(float partialTicks, CallbackInfo ci) {
        Quaterniond view = entity != null ? FlightCamera.rotation(entity, partialTicks) : null;
        superhappyghast$turn(view != null ? view.rotateY(Math.PI) : null);
    }

    // Vanilla looks along the bed, as it points in the ghast's region.
    @Inject(method = "alignWithEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 3, shift = At.Shift.AFTER))
    private void superhappyghast$viewFromBed(float partialTicks, CallbackInfo ci) {
        superhappyghast$turn(entity != null ? DeckSleepers.view(entity, partialTicks) : null);
    }

    // Moved across first and then back, so vanilla's check for walls still applies.
    @WrapOperation(method = "alignWithEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float superhappyghast$pilotView(Camera camera, float distance, Operation<Float> original,
            @Local(argsOnly = true) float partialTicks) {
        Entity followed = entity;
        PilotView view = PilotCamera.follow(followed, position, new Quaterniond(rotation), distance, partialTicks);
        if (view == null || followed == null) {
            return original.call(camera, distance);
        }
        Vec3 across = new Vec3(left).scale(-view.right()).add(new Vec3(up).scale(view.up()));
        setPosition(position.add(PilotCamera.room(followed, position, across)));
        return original.call(camera, (float) view.back());
    }

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void superhappyghast$aimThroughCross(float partialTicks, CallbackInfo ci) {
        FlightControls.lookThroughCross(partialTicks);
    }

    // Vanilla's setRotation has just run, so its cached matrices are already marked stale.
    @Unique
    private void superhappyghast$turn(@Nullable Quaterniond view) {
        if (view != null) {
            rotation.set(view);
            FORWARDS.rotate(rotation, forwards);
            UP.rotate(rotation, up);
            LEFT.rotate(rotation, left);
        }
    }
}
