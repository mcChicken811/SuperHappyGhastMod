package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.mcchicken811.superhappyghast.SizedProjectile;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/**
 * Draws a sized projectile as one full-bright square that faces the camera, as vanilla draws the dragon fireball.
 *
 * <p>A burning projectile normally shows vanilla's orange flames. When given flame sprites, this renderer draws the
 * same flames with those sprites instead, such as soul fire's blue flames.
 *
 * @param <T> the projectile type
 */
final class BillboardProjectileRenderer<T extends Entity & SizedProjectile> extends EntityRenderer<T, EntityRenderState> {
    private static final RenderStateDataKey<Float> SIZE =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":billboard_size");
    private static final RenderStateDataKey<Boolean> BURNING =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":billboard_burning");
    private static final RenderType FLAMES = RenderTypes.entityCutoutCull(TextureAtlas.LOCATION_BLOCKS);

    /** Soul fire's two flame frames, for projectiles that burn blue. */
    static final FlameSprites SOUL_FIRE = new FlameSprites(Sheets.BLOCKS_MAPPER.defaultNamespaceApply("soul_fire_0"),
            Sheets.BLOCKS_MAPPER.defaultNamespaceApply("soul_fire_1"));

    private final RenderType renderType;
    private final float baseScale;
    private final @Nullable FlameSprites flames;

    /**
     * Creates the renderer.
     *
     * @param context the renderer context
     * @param texture the square's texture
     * @param baseScale the square's width in blocks at size 1
     */
    BillboardProjectileRenderer(EntityRendererProvider.Context context, Identifier texture, float baseScale) {
        this(context, texture, baseScale, null);
    }

    /**
     * Creates the renderer with its own burning flames.
     *
     * @param context the renderer context
     * @param texture the square's texture
     * @param baseScale the square's width in blocks at size 1
     * @param flames the flame frames to show while burning, or null for vanilla's orange flames
     */
    BillboardProjectileRenderer(EntityRendererProvider.Context context, Identifier texture, float baseScale,
            @Nullable FlameSprites flames) {
        super(context);
        this.renderType = RenderTypes.entityCutout(texture);
        this.baseScale = baseScale;
        this.flames = flames;
    }

    /**
     * Two block-atlas flame frames, drawn alternately up the entity as vanilla's burning overlay is.
     *
     * @param first the first frame
     * @param second the second frame
     */
    record FlameSprites(SpriteId first, SpriteId second) {}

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
        // Draw our own flames instead of vanilla's orange ones.
        state.setData(BURNING, flames != null && state.displayFireAnimation);
        if (flames != null) {
            state.displayFireAnimation = false;
        }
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
        if (flames != null && state.getDataOrDefault(BURNING, false)) {
            submitFlames(state, poseStack, collector, camera, flames);
        }
        super.submit(state, poseStack, collector, camera);
    }

    // Mirrors vanilla's burning overlay: stacked flame quads facing the camera around the yaw axis.
    private static void submitFlames(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
            CameraRenderState camera, FlameSprites flames) {
        AtlasManager atlases = Minecraft.getInstance().getAtlasManager();
        TextureAtlasSprite first = atlases.get(flames.first());
        TextureAtlasSprite second = atlases.get(flames.second());
        float scale = state.boundingBoxWidth * 1.4F;
        float height = state.boundingBoxHeight / scale;
        int light = LightCoordsUtil.withBlock(state.lightCoords, 15);
        poseStack.pushPose();
        poseStack.scale(scale, scale, scale);
        poseStack.rotate(Mth.rotationAroundAxis(Mth.Y_AXIS, camera.orientation, new Quaternionf()));
        poseStack.translate(0.0F, 0.0F, 0.3F - (int) height * 0.02F);
        collector.submitCustomGeometry(poseStack, FLAMES, (pose, buffer) -> {
            float halfWidth = 0.5F;
            float y = 0.0F;
            float z = 0.0F;
            int layer = 0;
            for (float left = height; left > 0.0F; left -= 0.45F) {
                TextureAtlasSprite sprite = layer % 2 == 0 ? first : second;
                float u0 = sprite.getU0();
                float u1 = sprite.getU1();
                if (layer / 2 % 2 == 0) {
                    float swap = u1;
                    u1 = u0;
                    u0 = swap;
                }
                flameVertex(pose, buffer, -halfWidth, -y, z, u1, sprite.getV1(), light);
                flameVertex(pose, buffer, halfWidth, -y, z, u0, sprite.getV1(), light);
                flameVertex(pose, buffer, halfWidth, 1.4F - y, z, u0, sprite.getV0(), light);
                flameVertex(pose, buffer, -halfWidth, 1.4F - y, z, u1, sprite.getV0(), light);
                y -= 0.45F;
                halfWidth *= 0.9F;
                z -= 0.03F;
                layer++;
            }
        });
        poseStack.popPose();
    }

    private static void flameVertex(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float u,
            float v, int light) {
        buffer.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setUv1(0, 10).setLight(light)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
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
