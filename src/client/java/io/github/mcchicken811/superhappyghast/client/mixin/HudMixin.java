package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.mcchicken811.superhappyghast.client.PilotCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Shows vanilla's crosshair in the pilot's third-person view, where nothing covers what it points at. */
@Mixin(Hud.class)
abstract class HudMixin {
    @ModifyExpressionValue(method = "extractCrosshair", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/CameraType;isFirstPerson()Z"))
    private boolean superhappyghast$crosshairForPilot(boolean original) {
        return original || PilotCamera.active(Minecraft.getInstance());
    }
}
