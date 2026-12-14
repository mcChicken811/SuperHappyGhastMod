package io.github.mcchicken811.superhappyghast.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.mcchicken811.superhappyghast.SuperHappyGhast;
import io.github.mcchicken811.superhappyghast.form.GhastForm;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

/**
 * Textures for each ghast form and the soul fireball, built at run time from vanilla textures.
 *
 * <p>The bone ghast takes the bone block's material and the dragon ghast the Ender Dragon's scales. Both keep the
 * Happy Ghast's layout and stripes, with glowing eyes and mouth in soul blue or dragon purple. Building them from the
 * client's resources follows resource packs and ships no Mojang art.
 */
public final class GhastFormTextures {
    /** The soul fireball: the fire charge recoloured to soul fire. */
    public static final Identifier SOUL_FIREBALL = id("soul_fireball");

    private static final Identifier HAPPY_GHAST = Identifier.withDefaultNamespace("textures/entity/ghast/happy_ghast.png");
    private static final Identifier BONE_BLOCK = Identifier.withDefaultNamespace("textures/block/bone_block_side.png");
    private static final Identifier DRAGON = Identifier.withDefaultNamespace("textures/entity/enderdragon/dragon.png");
    private static final Identifier FIRE_CHARGE = Identifier.withDefaultNamespace("textures/item/fire_charge.png");

    private static final Map<GhastForm, Skin> SKINS = new EnumMap<>(GhastForm.class);

    static {
        // Colours: soul fire's teal and cyan, and the Ender Dragon's eye magenta.
        SKINS.put(GhastForm.BONE, new Skin("bone", resources -> new GhastSkinPainter.Style(
                tile(resources, BONE_BLOCK, 0, 0, 16), GhastSkinPainter.Stripes.DARKER, 0,
                0x1A1D24, 0x1287B5, 0x7AF4FF)));
        // A 16 by 16 patch of the dragon's body scales, in its 256-pixel texture.
        SKINS.put(GhastForm.DRAGON, new Skin("dragon", resources -> new GhastSkinPainter.Style(
                tile(resources, DRAGON, 16, 66, 256), GhastSkinPainter.Stripes.LIGHTER, 0x4A3D55,
                0x08060B, 0x8A00C0, 0xE079FA)));
    }

    private GhastFormTextures() {}

    static void register() {
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            TextureManager textures = client.getTextureManager();
            SKINS.values().forEach(skin -> {
                textures.registerProvider(skin.idle, new SkinProvider(skin, false));
                textures.registerProvider(skin.shooting, new SkinProvider(skin, true));
            });
            textures.registerProvider(SOUL_FIREBALL, new SoulFlameProvider());
        });
    }

    /**
     * Returns the texture for an adult ghast's form and face.
     *
     * @param form the ghast's form
     * @param shooting whether it shows its shooting face
     * @return the texture, or null for the vanilla idle texture
     */
    public static @Nullable Identifier texture(GhastForm form, boolean shooting) {
        Skin skin = SKINS.get(form);
        if (skin == null) {
            return shooting ? HappyGhastShootingFace.TEXTURE : null;
        }
        return shooting ? skin.shooting : skin.idle;
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "textures/entity/" + name + ".png");
    }

    // Reads a 16 by 16 tile, scaled for resource packs that use a higher resolution than vanilla.
    private static int[] tile(ResourceManager resources, Identifier texture, int x, int y, int vanillaWidth)
            throws IOException {
        try (TextureContents contents = TextureContents.load(resources, texture)) {
            NativeImage image = contents.image();
            int step = Math.max(1, image.getWidth() / vanillaWidth);
            int[] tile = new int[256];
            for (int j = 0; j < 16; j++) {
                for (int i = 0; i < 16; i++) {
                    tile[j * 16 + i] = image.getPixel((x + i) * step, (y + j) * step);
                }
            }
            return tile;
        }
    }

    private static int[] pixels(NativeImage image) {
        int width = image.getWidth();
        int[] pixels = new int[width * image.getHeight()];
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < width; x++) {
                pixels[y * width + x] = image.getPixel(x, y);
            }
        }
        return pixels;
    }

    private static TextureContents withPixels(TextureContents source, int[] pixels) {
        NativeImage image = source.image();
        NativeImage painted = new NativeImage(image.format(), image.getWidth(), image.getHeight(), true);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                painted.setPixel(x, y, pixels[y * image.getWidth() + x]);
            }
        }
        return new TextureContents(painted, source.metadata());
    }

    @FunctionalInterface
    private interface StyleSource {
        GhastSkinPainter.Style load(ResourceManager resources) throws IOException;
    }

    private record Skin(Identifier idle, Identifier shooting, StyleSource style) {
        Skin(String name, StyleSource style) {
            this(id("happy_ghast_" + name), id("happy_ghast_" + name + "_shooting"), style);
        }
    }

    private static final class SkinProvider extends TextureProvider2d {
        private final Skin skin;
        private final boolean shooting;

        SkinProvider(Skin skin, boolean shooting) {
            this.skin = skin;
            this.shooting = shooting;
        }

        @Override
        public TextureContents prepareState(ResourceManager resources, Identifier identifier) throws IOException {
            GhastSkinPainter.Style style = skin.style.load(resources);
            try (TextureContents base = shooting ? HappyGhastShootingFace.shootingSheet(resources)
                    : TextureContents.load(resources, HAPPY_GHAST)) {
                NativeImage image = base.image();
                return withPixels(base, GhastSkinPainter.paint(pixels(image), image.getWidth(), image.getHeight(),
                        style, shooting));
            }
        }
    }

    private static final class SoulFlameProvider extends TextureProvider2d {
        @Override
        public TextureContents prepareState(ResourceManager resources, Identifier identifier) throws IOException {
            try (TextureContents charge = TextureContents.load(resources, FIRE_CHARGE)) {
                return withPixels(charge, GhastSkinPainter.soulFlame(pixels(charge.image())));
            }
        }
    }
}
