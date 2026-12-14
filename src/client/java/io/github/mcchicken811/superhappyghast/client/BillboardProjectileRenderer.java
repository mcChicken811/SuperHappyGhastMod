package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.mcchicken811.superhappyghast.SizedProjectile;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

/**
 * Draws a sized projectile as one full-bright square that faces the camera, as vanilla draws the dragon fireball.
 *
 * @param <T> the projectile type
 */
final class BillboardProjectileRenderer<T extends Entity & SizedProjectile> extends EntityRenderer<T, EntityRenderState> {
    private static final RenderStateDataKey<Float> SIZE =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":billboard_size");

    private final RenderType renderType;
    private final float baseScale;

    /**
     * Creates the renderer.
     *
     * @param context the renderer context
     * @param texture the square's texture
     * @param baseScale the square's width in blocks at size 1
     */
    BillboardProjectileRenderer(EntityRendererProvider.Context context, Identifier texture, float baseScale) {
        super(context);
        this.renderType = RenderTypes.entityCutout(texture);
        this.baseScale = baseScale;
    }

    @Override
    protected int getBlockLightLevel(T entity, BlockPos blockPos) {
        return 15;
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void extractRenderState(T entity, EntityRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.setData(SIZE, entity.size());
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState camera) {
        float scale = baseScale * state.getDataOrDefault(SIZE, 1.0F);
        poseStack.pushPose();
        poseStack.scale(scale, scale, scale);
        poseStack.rotate(camera.orientation);
        collector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> quad(state, pose, buffer, -1));
        if (state.outlineColor != 0 && renderType.outline().isPresent()) {
            collector.submitCustomGeometry(poseStack, renderType.outline().get(),
                    (pose, buffer) -> quad(state, pose, buffer, state.outlineColor));
        }
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    // The same square as vanilla's dragon fireball: centred, sitting a quarter of its height above the origin.
    private static void quad(EntityRenderState state, PoseStack.Pose pose, VertexConsumer buffer, int colour) {
        vertex(buffer, pose, state.lightCoords, 0.0F, 0, 0, 1, colour);
        vertex(buffer, pose, state.lightCoords, 1.0F, 0, 1, 1, colour);
        vertex(buffer, pose, state.lightCoords, 1.0F, 1, 1, 0, colour);
        vertex(buffer, pose, state.lightCoords, 0.0F, 1, 0, 0, colour);
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, int light, float x, int y, int u, int v,
            int colour) {
        buffer.addVertex(pose, x - 0.5F, y - 0.25F, 0.0F)
                .setColor(colour)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
