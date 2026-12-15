package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.mcchicken811.superhappyghast.client.GhastDeckClient;
import io.github.mcchicken811.superhappyghast.deck.DeckRegion;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.state.level.TransientBlockRenderState;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the crosshair's outline around a deck block where it is on the ghast. */
@Mixin(LevelRenderer.class)
abstract class LevelRendererMixin {
    @WrapOperation(method = "submitBlockOutline", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V"))
    private void superhappyghast$outlineOnGhast(PoseStack poseStack, double x, double y, double z,
            Operation<Void> original, @Local(argsOnly = true) LevelRenderState state, @Local BlockPos pos) {
        if (!GhastDeckClient.moveToBlock(poseStack, pos, state.cameraRenderState.pos)) {
            original.call(poseStack, x, y, z);
        }
    }

    // Sand that settles on a ghast. Vanilla shows it until its section is redrawn, which a region never is.
    @Inject(method = "addTransientBlock", at = @At("HEAD"), cancellable = true)
    private void superhappyghast$skipTransientBlock(long pos, TransientBlockRenderState state, CallbackInfo ci) {
        if (DeckRegion.inRegions(BlockPos.getY(pos))) {
            ci.cancel();
        }
    }
}
