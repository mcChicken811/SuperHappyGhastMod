package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.mcchicken811.superhappyghast.ShootFireballPayload;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.charge.ChargeIndicator;
import io.github.mcchicken811.superhappyghast.shield.GhastShields;
import io.github.mcchicken811.superhappyghast.shield.ShieldGuard;
import io.github.mcchicken811.superhappyghast.shield.ShieldHealth;
import io.github.mcchicken811.superhappyghast.shield.ShieldMounts;
import io.github.mcchicken811.superhappyghast.shield.ShieldSide;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.animal.ghast.HappyGhastModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.HappyGhastRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Draws a Happy Ghast's mounted shields with vanilla's item renderer, so they look exactly like a player's shield,
 * patterns, glint and resource packs included.
 *
 * <p>Lowered, the shields hang around the bottom of the body outside the armour, tilted to face slightly upward.
 * Raised, they rise to just below the middle of each side and press flat against it. A shield that blocks something
 * swings out on its top edge and back.
 */
public final class GhastShieldsClient {
    private static final RenderStateDataKey<ShieldRenderData> SHIELDS =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":shields");

    private GhastShieldsClient() {}

    static void register() {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (type == EntityTypes.HAPPY_GHAST && renderer instanceof HappyGhastRenderer ghastRenderer) {
                helper.register(new ShieldLayer(ghastRenderer));
            }
        });
    }

    /**
     * Returns the health of the pilot's shields, for display while they hold them up or until broken ones are back.
     *
     * @param client the game client
     * @return the health, or null when there is nothing to show
     */
    static @Nullable ChargeIndicator healthShown(Minecraft client) {
        HappyGhast ghast = client.player != null ? ShootFireballPayload.frontSeatMount(client.player) : null;
        if (ghast == null) {
            return null;
        }
        ShieldHealth health = GhastShields.health(ghast);
        long now = ghast.level().getGameTime();
        return RiderControls.holdsShields(client) || health.broken(now) ? new Health((float) health.at(now)) : null;
    }

    private record Health(float charge) implements ChargeIndicator {
        @Override
        public boolean coolingDown() {
            return false;
        }

        // Also worth showing empty, or beside waypoints.
        @Override
        public boolean active() {
            return true;
        }

        @Override
        public boolean orange() {
            return true;
        }
    }

    /**
     * Copies a ghast's shields and their pose into its render state.
     *
     * @param ghast the ghast
     * @param state its render state
     * @param partialTick the frame's partial tick
     */
    public static void extract(HappyGhast ghast, HappyGhastRenderState state, float partialTick) {
        ShieldRenderData data = state.getData(SHIELDS);
        if (data == null) {
            data = new ShieldRenderData();
            state.setData(SHIELDS, data);
        }
        ItemModelResolver resolver = Minecraft.getInstance().getItemModelResolver();
        ShieldMounts mounts = GhastShields.mounts(ghast);
        ShieldGuard guard = GhastShields.guard(ghast);
        double time = ghast.level().getGameTime() + (double) partialTick;
        data.raise = (float) guard.progress(time);
        for (int slot = 0; slot < ShieldSide.SLOTS; slot++) {
            ItemStack stack = mounts.get(slot);
            if (stack.isEmpty()) {
                data.items[slot].clear();
            } else {
                resolver.updateForLiving(data.items[slot], stack, ItemDisplayContext.NONE, ghast);
            }
            data.recoil[slot] = (float) guard.recoil(time, slot);
        }
    }

    /** The shields to draw for one ghast, reused frame to frame. */
    private static final class ShieldRenderData {
        final ItemStackRenderState[] items = new ItemStackRenderState[ShieldSide.SLOTS];
        final float[] recoil = new float[ShieldSide.SLOTS];
        float raise;

        ShieldRenderData() {
            for (int slot = 0; slot < items.length; slot++) {
                items[slot] = new ItemStackRenderState();
            }
        }
    }

    private static final class ShieldLayer extends RenderLayer<HappyGhastRenderState, HappyGhastModel> {
        // All positions are in the body's model pixels: the body is a 16-pixel cube centred on the origin, +x is the
        // ghast's left, -z its face and +y down. The model draws each pixel a quarter of a block wide.
        private static final float BODY_HALF = 8.0F;
        private static final float SPACING = 16.0F / 3.0F;
        // Lowered shields hang in front of the bottom of the body and the armour's skirt.
        private static final float LOWERED_Y = 5.0F;
        // Raised shields sit a little below the side's centre.
        private static final float RAISED_Y = 2.3F;
        private static final float LOWERED_GAP = 0.6F;
        private static final float RAISED_GAP = 0.25F;
        private static final float LOWERED_TILT = 20.0F;
        // A hit knocks the shield's bottom out on its top edge, and back. It stays outside the body.
        private static final float RECOIL_DEPTH = 0.15F;
        private static final float RECOIL_SWING = 25.0F;
        // A vanilla shield is 22 pixels tall at 16 per block. This draws it about 2.25 blocks tall.
        private static final float SHIELD_SCALE = 6.555F;
        private static final float HALF_HEIGHT = 11.0F / 16.0F * SHIELD_SCALE;

        ShieldLayer(RenderLayerParent<HappyGhastRenderState, HappyGhastModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords,
                HappyGhastRenderState state, float yRot, float xRot) {
            ShieldRenderData data = state.getData(SHIELDS);
            if (state.isBaby || data == null) {
                return;
            }
            ModelPart root = getParentModel().root();
            poseStack.pushPose();
            root.translateAndRotate(poseStack);
            root.getChild("body").translateAndRotate(poseStack);
            if (GhastArmorClient.wearsArmor(state)) {
                // Armour only shrinks the skin. The shields keep their place, which is outside the armour too.
                float scale = 1.0F / GhastArmorModel.SQUEEZE;
                poseStack.scale(scale, scale, scale);
            }
            poseStack.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
            float raise = smoothstep(data.raise);
            for (int slot = 0; slot < ShieldSide.SLOTS; slot++) {
                if (!data.items[slot].isEmpty()) {
                    poseStack.pushPose();
                    placeShield(poseStack, slot, raise, data.recoil[slot]);
                    data.items[slot].submit(poseStack, collector, lightCoords, OverlayTexture.NO_OVERLAY,
                            state.outlineColor);
                    poseStack.popPose();
                }
            }
            poseStack.popPose();
        }

        private static void placeShield(PoseStack poseStack, int slot, float raise, float recoil) {
            ShieldSide side = ShieldSide.of(slot);
            // Position 0 is on the ghast's left for the front and back, and at the front for the sides.
            float along = (1 - ShieldSide.position(slot)) * SPACING;
            float out = BODY_HALF + Mth.lerp(raise, LOWERED_GAP, RAISED_GAP);
            float tilt = Mth.lerp(raise, LOWERED_TILT, 0.0F);
            if (recoil >= 0.0F) {
                float knock = Mth.sin(recoil * Mth.PI);
                out -= RECOIL_DEPTH * knock;
                tilt += RECOIL_SWING * knock;
            }
            float y = Mth.lerp(raise, LOWERED_Y, RAISED_Y);
            switch (side) {
                case FRONT -> poseStack.translate(along, y, -out);
                case BACK -> poseStack.translate(along, y, out);
                case LEFT -> poseStack.translate(out, y, -along);
                case RIGHT -> poseStack.translate(-out, y, -along);
            }
            // Turn the shield to face out of its side. Facing -z is the front.
            float yaw = switch (side) {
                case FRONT -> 0.0F;
                case BACK -> 180.0F;
                case LEFT -> -90.0F;
                case RIGHT -> 90.0F;
            };
            poseStack.rotateDegrees(Axis.YP, yaw);
            // Swing the bottom out on the top edge, tipping the face upward.
            poseStack.translate(0.0F, -HALF_HEIGHT, 0.0F);
            poseStack.rotateDegrees(Axis.XP, -tilt);
            poseStack.translate(0.0F, HALF_HEIGHT, 0.0F);
            // Draw the item's +z face and +y top as this frame's -z and -y.
            poseStack.scale(SHIELD_SCALE, SHIELD_SCALE, SHIELD_SCALE);
            poseStack.rotateDegrees(Axis.XP, 180.0F);
            // Item models draw from a corner half a unit off their centre. Centre the shield on this point.
            poseStack.translate(0.5F, 0.5F, 0.5F);
        }

        private static float smoothstep(float t) {
            return t * t * (3.0F - 2.0F * t);
        }
    }
}
