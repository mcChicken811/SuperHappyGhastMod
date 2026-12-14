package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.mcchicken811.superhappyghast.ChargedFireball;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;

/** Draws a {@link ChargedFireball} like vanilla's large fireball, scaled by the fireball's size. */
final class ChargedFireballRenderer extends ThrownItemRenderer<ChargedFireball> {
    // Vanilla draws its large fireball's item at three times normal size, at full brightness.
    private static final float VANILLA_ITEM_SCALE = 3.0F;
    private static final RenderStateDataKey<Float> SIZE =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":fireball_size");

    ChargedFireballRenderer(EntityRendererProvider.Context context) {
        super(context, VANILLA_ITEM_SCALE, true);
    }

    @Override
    public void extractRenderState(ChargedFireball entity, ThrownItemRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.setData(SIZE, entity.size());
    }

    @Override
    public void submit(ThrownItemRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState camera) {
        float size = state.getDataOrDefault(SIZE, 1.0F);
        poseStack.pushPose();
        // The hitbox grows from its bottom centre, the entity position, so scale the model around the same point.
        poseStack.scale(size, size, size);
        super.submit(state, poseStack, collector, camera);
        poseStack.popPose();
    }
}
