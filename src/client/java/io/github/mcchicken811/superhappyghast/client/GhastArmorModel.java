package io.github.mcchicken811.superhappyghast.client;

import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.animal.ghast.HappyGhastModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartNames;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.Identifier;

/**
 * Worn Happy Ghast armour: a shell around the body that stands off the skin and fits under the harness.
 *
 * <p>Sizes are in model pixels from the body's middle, a quarter of a block each. The skin is 8 and vanilla's harness
 * is 8 too, because vanilla squeezes a harnessed body to make room. Armour squeezes it further, so it needs no room
 * outside the harness, where blocks, riders and rockets are:
 *
 * <pre>
 *                      skin   armour        harness
 * harness              7.5                  8
 * armour               7.30   8.08 to 8.30
 * armour and harness   6.84   7.57 to 7.79  8
 * </pre>
 *
 * <p>The shell is three sheets thick. The outer one uses the top half of the texture. The others use the bottom half,
 * so edges show a rim and the inside is dark.
 *
 * <p>As vanilla does for horse armour and the ghast's ropes, this is another model layer for the body's own
 * {@link HappyGhastModel}, so the shell moves and shrinks with the skin.
 */
public final class GhastArmorModel {
    /** The shell's model layer. */
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "happy_ghast"), "armor");

    /** How much worn armour shrinks the body, on top of what a harness does. */
    public static final float SQUEEZE = 0.9125F;

    // What vanilla's model does under a harness.
    private static final float HARNESS_SQUEEZE = 0.9375F;
    // Before the squeeze.
    private static final float SKIN = 8.0F;
    private static final float STAND_OFF = 1.1F;
    private static final float THICKNESS = 0.25F;

    /**
     * How much larger the ropes are drawn over armour. They use the body's own model, 0.2 pixels larger than the skin,
     * which would put them inside the shell. This puts them halfway between the armour and the harness.
     */
    public static final float ROPES_SCALE = ((SKIN + STAND_OFF) * HARNESS_SQUEEZE * SQUEEZE + SKIN) / 2.0F
            / ((SKIN + 0.2F) * HARNESS_SQUEEZE * SQUEEZE);

    private GhastArmorModel() {}

    static void register() {
        ModelLayerRegistry.registerModelLayer(LAYER, GhastArmorModel::createLayer);
    }

    private static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        CubeListBuilder sheets = CubeListBuilder.create();
        sheet(sheets, 0, STAND_OFF);
        sheet(sheets, 32, STAND_OFF - THICKNESS / 2.0F);
        sheet(sheets, 32, STAND_OFF - THICKNESS);
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", sheets, PartPose.offset(0.0F, 16.0F, 0.0F));
        // The model needs its nine tentacles, but armour has none.
        for (int i = 0; i < 9; i++) {
            body.addOrReplaceChild(PartNames.tentacle(i), CubeListBuilder.create(), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64).apply(MeshTransformer.scaling(4.0F));
    }

    private static void sheet(CubeListBuilder sheets, int textureY, float standOff) {
        sheets.texOffs(0, textureY)
                .addBox(-SKIN, -SKIN, -SKIN, 2.0F * SKIN, 2.0F * SKIN, 2.0F * SKIN, new CubeDeformation(standOff));
    }
}
