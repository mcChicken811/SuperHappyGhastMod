package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.armor.GhastArmor;
import io.github.mcchicken811.superhappyghast.armor.GhastArmorMaterial;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.animal.ghast.HappyGhastModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.renderer.entity.HappyGhastRenderer;
import net.minecraft.client.renderer.entity.layers.SimpleEquipmentLayer;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;

/**
 * Draws Happy Ghast armour: the worn textures and the render layer.
 *
 * <p>Each material's equipment asset points at a {@code happy_ghast_body} texture that is painted at run time in the
 * colours of the material's vanilla armour, so resource packs carry through. Vanilla's equipment layer draws it on a
 * copy of the ghast's body, slightly larger than the body and slightly smaller than the harness. The harness stays
 * visible on top, and dyed leather works as it does for horses.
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
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            for (GhastArmorMaterial material : GhastArmorMaterial.values()) {
                client.getTextureManager().registerProvider(wornTexture(material), new WornTextureProvider(material));
            }
        });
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

    /**
     * Returns where the equipment layer looks for a material's worn texture.
     *
     * @param material the armour material
     * @return the texture id named by the material's equipment asset
     */
    static Identifier wornTexture(GhastArmorMaterial material) {
        return GhastArmor.asset(material).identifier().withPath(path ->
                "textures/entity/equipment/" + EquipmentClientInfo.LayerType.HAPPY_GHAST_BODY.getSerializedName()
                        + "/" + material.getSerializedName() + ".png");
    }

    private static final class WornTextureProvider extends TextureProvider2d {
        private final GhastArmorMaterial material;

        WornTextureProvider(GhastArmorMaterial material) {
            this.material = material;
        }

        @Override
        public TextureContents prepareState(ResourceManager resources, Identifier identifier) throws IOException {
            Identifier vanilla = Identifier.withDefaultNamespace(
                    "textures/entity/equipment/humanoid/" + material.vanilla().assetId().identifier().getPath() + ".png");
            int[] palette;
            try (TextureContents source = TextureContents.load(resources, vanilla)) {
                NativeImage image = source.image();
                int[] pixels = new int[image.getWidth() * image.getHeight()];
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        pixels[y * image.getWidth() + x] = image.getPixel(x, y);
                    }
                }
                palette = GhastArmorPainter.palette(pixels);
            }
            int[] painted = GhastArmorPainter.paint(palette, material == GhastArmorMaterial.CHAINMAIL);
            NativeImage sheet = new NativeImage(GhastArmorPainter.SIZE, GhastArmorPainter.SIZE, true);
            for (int y = 0; y < GhastArmorPainter.SIZE; y++) {
                for (int x = 0; x < GhastArmorPainter.SIZE; x++) {
                    sheet.setPixel(x, y, painted[y * GhastArmorPainter.SIZE + x]);
                }
            }
            return new TextureContents(sheet, (TextureMetadataSection) null);
        }
    }
}
