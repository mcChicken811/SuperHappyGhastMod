package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.mcchicken811.superhappyghast.client.FlightControls;
import io.github.mcchicken811.superhappyghast.client.PilotCamera;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.ScrollWheelHandler;
import net.minecraft.client.player.LocalPlayer;
import org.joml.Vector2i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * In fly mode, drags the flight cursor with the mouse instead of turning the view. The wheel zooms the pilot's
 * third-person camera, or resizes the cursor's circle in fly mode, instead of switching items.
 */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    // Vanilla has already applied the sensitivity and inversion options.
    @WrapWithCondition(method = "turnPlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private boolean superhappyghast$dragFlightCursor(LocalPlayer player, double x, double y) {
        return !FlightControls.dragCursor(x, y);
    }

    // Every frame, even with a screen open, so the cursor settles where it was dragged.
    @Inject(method = "handleAccumulatedMovement", at = @At("RETURN"))
    private void superhappyghast$followMouse(CallbackInfo ci) {
        FlightControls.followMouse();
    }

    // Before vanilla rounds the scroll to whole steps, so trackpads zoom and resize smoothly. No steps are left to switch
    // items with.
    @WrapOperation(method = "onScroll", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/ScrollWheelHandler;onMouseScroll(DD)Lorg/joml/Vector2i;"))
    private Vector2i superhappyghast$scrollForPilot(ScrollWheelHandler wheel, double x, double y,
            Operation<Vector2i> original) {
        return PilotCamera.scroll(x, y) || FlightControls.scrollCircle(x, y) ? new Vector2i() : original.call(wheel, x, y);
    }
}
