package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.armor.GhastArmor;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.animal.ghast.HappyGhastModel;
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
 * on {@link GhastArmorModel}, which stands off the skin and stays inside the harness, and dyed leather works as it does
 * for horses. {@code scripts/GhastArmorArt.java} draws the textures.
 */
public final class GhastArmorClient {
    /** Render state slot for the armour the ghast wears. */
    public static final RenderStateDataKey<ItemStack> ARMOR =
            RenderStateDataKey.create(() -> SuperHappyGhast.MOD_ID + ":armor");

    private GhastArmorClient() {}

    static void register() {
        GhastArmorModel.register();
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (type == EntityTypes.HAPPY_GHAST && renderer instanceof HappyGhastRenderer ghastRenderer) {
                helper.register(new SimpleEquipmentLayer<HappyGhastRenderState, HappyGhastModel, HappyGhastModel>(
                        ghastRenderer, context.getEquipmentRenderer(), EquipmentClientInfo.LayerType.HAPPY_GHAST_BODY,
                        state -> state.getDataOrDefault(ARMOR, ItemStack.EMPTY),
                        new HappyGhastModel(context.bakeLayer(GhastArmorModel.LAYER)), null));
            }
        });
    }

    /**
     * Returns whether a ghast is drawn in Happy Ghast armour, which its body shrinks to fit. Commands can put other
     * items in the slot, which aren't drawn.
     *
     * @param state the ghast's render state
     * @return true for an adult in armour
     */
    public static boolean wearsArmor(HappyGhastRenderState state) {
        return !state.isBaby && state.getDataOrDefault(ARMOR, ItemStack.EMPTY).is(GhastArmor.TAG);
    }
}
