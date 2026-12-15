package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.deck.Deck;
import io.github.mcchicken811.superhappyghast.deck.DeckFixture;
import io.github.mcchicken811.superhappyghast.deck.DeckSpot;
import io.github.mcchicken811.superhappyghast.deck.GhastDeck;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.animal.ghast.HappyGhastModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.HappyGhastRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws deck fixtures on Happy Ghasts with vanilla's item renderer, so a chest looks like a chest item, and lets the
 * crosshair aim at fixtures, which stand above the ghast's hitbox.
 */
public final class GhastDeckClient {
    private static final RenderStateDataKey<DeckRenderData> DECK =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":deck");

    private GhastDeckClient() {}

    static void register() {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (type == EntityTypes.HAPPY_GHAST && renderer instanceof HappyGhastRenderer ghastRenderer) {
                helper.register(new DeckLayer(ghastRenderer));
            }
        });
    }

    /**
     * Copies a ghast's fixtures into its render state.
     *
     * @param ghast the ghast
     * @param state its render state
     */
    public static void extract(HappyGhast ghast, HappyGhastRenderState state) {
        DeckRenderData data = state.getData(DECK);
        if (data == null) {
            data = new DeckRenderData();
            state.setData(DECK, data);
        }
        Deck deck = GhastDeck.deck(ghast);
        // Fixtures turn with the ghast's yaw, as its seats do, which can lag its drawn body.
        data.yaw = ghast.getYRot();
        for (DeckSpot spot : DeckSpot.values()) {
            DeckFixture fixture = deck.get(spot);
            ItemStackRenderState item = data.items[spot.ordinal()];
            if (fixture == null) {
                item.clear();
            } else {
                Minecraft.getInstance().getItemModelResolver().updateForLiving(item, fixture.item(),
                        ItemDisplayContext.NONE, ghast);
                data.facing[spot.ordinal()] = fixture.facing();
            }
        }
    }

    /**
     * Returns a hit on the nearest deck fixture along the crosshair, if it is nearer than what the crosshair hit.
     *
     * @param player this client's player
     * @param camera the camera entity
     * @param partialTick the frame's partial tick
     * @param current what vanilla's crosshair hit
     * @return a hit on the ghast at the fixture, or null to keep {@code current}
     */
    public static @Nullable HitResult pick(LocalPlayer player, Entity camera, float partialTick, HitResult current) {
        double range = player.entityInteractionRange();
        Vec3 from = camera.getEyePosition(partialTick);
        Vec3 to = from.add(camera.getViewVector(partialTick).scale(range));
        double nearest = current.getType() == HitResult.Type.MISS ? range * range
                : current.getLocation().distanceToSqr(from);
        EntityHitResult best = null;
        for (HappyGhast ghast : player.level().getEntities(EntityTypes.HAPPY_GHAST,
                camera.getBoundingBox().inflate(range + 4.0), ghast -> !GhastDeck.deck(ghast).fixtures().isEmpty())) {
            Vec3 hit = GhastDeck.clipFixtures(ghast, from, to);
            if (hit != null && hit.distanceToSqr(from) < nearest) {
                nearest = hit.distanceToSqr(from);
                best = new EntityHitResult(ghast, hit);
            }
        }
        return best;
    }

    private static final class DeckRenderData {
        final ItemStackRenderState[] items = new ItemStackRenderState[DeckSpot.values().length];
        final int[] facing = new int[DeckSpot.values().length];
        float yaw;

        DeckRenderData() {
            for (int i = 0; i < items.length; i++) {
                items[i] = new ItemStackRenderState();
            }
        }
    }

    private static final class DeckLayer extends RenderLayer<HappyGhastRenderState, HappyGhastModel> {
        // The model's origin sits this far above the feet, with +y pointing down.
        private static final float MODEL_ORIGIN = 1.501F;
        // A block item draws centred half a block above its base, so its bottom rests on the top.
        private static final double ITEM_CENTRE = DeckSpot.TOP + 0.5;

        DeckLayer(RenderLayerParent<HappyGhastRenderState, HappyGhastModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords,
                HappyGhastRenderState state, float yRot, float xRot) {
            DeckRenderData data = state.getData(DECK);
            if (state.isBaby || data == null) {
                return;
            }
            for (DeckSpot spot : DeckSpot.values()) {
                ItemStackRenderState item = data.items[spot.ordinal()];
                if (item.isEmpty()) {
                    continue;
                }
                poseStack.pushPose();
                // Model space mirrors x and y, so a model turn of (yaw - body) turns the world by (body - yaw).
                poseStack.rotateDegrees(Axis.YP, data.yaw - state.bodyRot);
                // Model x is the ghast's left, y is down from the origin, and -z is its face.
                poseStack.translate(spot.left(), MODEL_ORIGIN - ITEM_CENTRE, -spot.forward());
                // Quarter turns toward the ghast's left, mirrored like the yaw above.
                poseStack.rotateDegrees(Axis.YP, -90.0F * data.facing[spot.ordinal()]);
                // Draw the item upright, with its front toward the ghast's face at facing 0.
                poseStack.rotateDegrees(Axis.XP, 180.0F);
                item.submit(poseStack, collector, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
                poseStack.popPose();
            }
        }
    }
}
