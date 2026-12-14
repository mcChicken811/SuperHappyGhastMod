package io.github.mcchicken811.superhappyghast.client.mixin;

import io.github.mcchicken811.superhappyghast.client.HappyGhastShootingFace;
import net.minecraft.client.renderer.entity.HappyGhastRenderer;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Swaps an adult Happy Ghast's texture for the shooting face while it fires. */
@Mixin(HappyGhastRenderer.class)
abstract class HappyGhastRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/animal/happyghast/HappyGhast;"
            + "Lnet/minecraft/client/renderer/entity/state/HappyGhastRenderState;F)V", at = @At("TAIL"))
    private void superhappyghast$extractShooting(HappyGhast ghast, HappyGhastRenderState state, float partialTicks,
            CallbackInfo ci) {
        // Render states can be reused, so write the flag every frame.
        state.setData(HappyGhastShootingFace.SHOOTING, HappyGhastShootingFace.isShooting(ghast));
    }

    @Inject(method = "getTextureLocation(Lnet/minecraft/client/renderer/entity/state/HappyGhastRenderState;)"
            + "Lnet/minecraft/resources/Identifier;", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$shootingTexture(HappyGhastRenderState state, CallbackInfoReturnable<Identifier> cir) {
        if (!state.isBaby && state.getDataOrDefault(HappyGhastShootingFace.SHOOTING, false)) {
            cir.setReturnValue(HappyGhastShootingFace.TEXTURE);
        }
    }
}
