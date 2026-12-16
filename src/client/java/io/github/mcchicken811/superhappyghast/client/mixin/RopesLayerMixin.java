package io.github.mcchicken811.superhappyghast.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.mcchicken811.superhappyghast.client.GhastArmorClient;
import io.github.mcchicken811.superhappyghast.client.GhastArmorModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RopesLayer;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Draws the ropes of a ghast that holds a lead around its armour instead of under it. */
@Mixin(RopesLayer.class)
abstract class RopesLayerMixin {
    // The body's middle below the model's origin, in blocks: 16 pixels, scaled by 4 about 24.016 pixels.
    @Unique
    private static final float BODY_MIDDLE = (24.016F + 4.0F * (16.0F - 24.016F)) / 16.0F;

    @WrapMethod(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;I"
            + "Lnet/minecraft/client/renderer/entity/state/HappyGhastRenderState;FF)V")
    private void superhappyghast$overArmor(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords,
            HappyGhastRenderState state, float yRot, float xRot, Operation<Void> original) {
        boolean armored = GhastArmorClient.wearsArmor(state);
        if (armored) {
            poseStack.pushPose();
            poseStack.translate(0.0F, BODY_MIDDLE, 0.0F);
            poseStack.scale(GhastArmorModel.ROPES_SCALE, GhastArmorModel.ROPES_SCALE, GhastArmorModel.ROPES_SCALE);
            poseStack.translate(0.0F, -BODY_MIDDLE, 0.0F);
        }
        original.call(poseStack, collector, lightCoords, state, yRot, xRot);
        if (armored) {
            poseStack.popPose();
        }
    }
}
