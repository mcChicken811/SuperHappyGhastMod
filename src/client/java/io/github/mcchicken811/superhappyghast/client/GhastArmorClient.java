package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.animal.ghast.HappyGhastModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.renderer.entity.HappyGhastRenderer;
import net.minecraft.client.renderer.entity.layers.SimpleEquipmentLayer;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;

/**
 * Draws worn Happy Ghast armour.
 *
 * <p>Each material's equipment asset points at a {@code happy_ghast_body} texture. Vanilla's equipment layer draws it
 * on a copy of the ghast's body, slightly larger than the body and slightly smaller than the harness. The harness stays
 * visible on top, and dyed leather works as it does for horses. {@code scripts/GhastArmorArt.java} draws the textures.
 */
public final class GhastArmorClient {
    /** Render state slot for the armour the ghast wears. */
    public static final RenderStateDataKey<ItemStack> ARMOR =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":armor");

    // In model pixels before the body's four-times scale. A harnessed body shrinks to 93.75%, so this keeps the
    // armour between the body (8 units from the centre) and the harness (8 units, unshrunk).
    private static final float ARMOR_INFLATION = 0.1F;

    private GhastArmorClient() {}

    static void register() {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (type == EntityTypes.HAPPY_GHAST && renderer instanceof HappyGhastRenderer ghastRenderer) {
                HappyGhastModel armorModel = new HappyGhastModel(
                        HappyGhastModel.createBodyLayer(false, new CubeDeformation(ARMOR_INFLATION)).bakeRoot());
                helper.register(new SimpleEquipmentLayer<HappyGhastRenderState, HappyGhastModel, HappyGhastModel>(
                        ghastRenderer, context.getEquipmentRenderer(), EquipmentClientInfo.LayerType.HAPPY_GHAST_BODY,
                        state -> state.getDataOrDefault(ARMOR, ItemStack.EMPTY), armorModel, null));
            }
        });
    }
}
