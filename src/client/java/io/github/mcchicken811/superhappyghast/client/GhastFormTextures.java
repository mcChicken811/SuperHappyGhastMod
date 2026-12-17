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
 * <p>The bone and dragon ghasts are vanilla's Happy Ghast with each of its tones swapped for one of theirs, by
 * {@link GhastSkinPainter}: ivory warming to ochre in the shadows, and the Ender Dragon's charcoal. Their idle faces
 * stay faint as vanilla's, and their shooting faces glow in soul blue or dragon purple. Every form also has a snoring
 * face in {@link SnoringFacePainter#FRAMES} frames, for while it sleeps. Building them from the client's resources
 * follows resource packs and ships no Mojang art.
 */
public final class GhastFormTextures {
    /** The soul fireball: the fire charge recoloured to soul fire. */
    public static final Identifier SOUL_FIREBALL = id("soul_fireball");

    private static final Identifier HAPPY_GHAST = Identifier.withDefaultNamespace("textures/entity/ghast/happy_ghast.png");
    private static final Identifier FIRE_CHARGE = Identifier.withDefaultNamespace("textures/item/fire_charge.png");

    private static final Map<GhastForm, Skin> SKINS = new EnumMap<>(GhastForm.class);

    // The normal form's snoring frames. The other forms keep theirs in their skin.
    private static final Identifier[] SNORING = snoring("happy_ghast");

    static {
        // Ivory that warms toward ochre in the shadows, with carved stripes. The glow is the soul lantern's flame,
        // the idle lines a faint grey teal, and the sockets the bone's own browns.
        SKINS.put(GhastForm.BONE, new Skin("bone", new GhastSkinPainter.Style(
                0xF7F4E6, 0xEAE4CE, 0xDFD8BE, 0xD1C8A8, 0xBBAE88, 0xF7F4E6, 0xF7F4E6,
                0xC4FDFF, 0x6DEDF1, 0x5F9C96, 0x93BDB2,
                0x2E2A22, 0x4C4535, 0x6E6450, 0x968B6F)));
        // The Ender Dragon's charcoal with a little violet, its stripes catching the light like scales. The glow is the
        // dragon's eye purple, the idle lines a muted violet, and the sockets near black.
        SKINS.put(GhastForm.DRAGON, new Skin("dragon", new GhastSkinPainter.Style(
                0x433C4C, 0x2A2630, 0x25212B, 0x1F1C25, 0x3A3344, 0x151218, 0x3A3344,
                0xF3C4FF, 0xE079FA, 0x8E5AA3, 0x64466F,
                0x0C0A0F, 0x151119, 0x1D1823, 0x29222F)));
    }

    private GhastFormTextures() {}

    static void register() {
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            TextureManager textures = client.getTextureManager();
            SKINS.values().forEach(skin -> {
                textures.registerProvider(skin.idle, new SkinProvider(skin, false, -1));
                textures.registerProvider(skin.shooting, new SkinProvider(skin, true, -1));
                for (int frame = 0; frame < SnoringFacePainter.FRAMES; frame++) {
                    textures.registerProvider(skin.snoring[frame], new SkinProvider(skin, false, frame));
                }
            });
            for (int frame = 0; frame < SnoringFacePainter.FRAMES; frame++) {
                textures.registerProvider(SNORING[frame], new SnoringProvider(frame));
            }
            textures.registerProvider(SOUL_FIREBALL, new SoulFlameProvider());
        });
    }

    /**
     * Returns the texture for an adult ghast's form and face.
     *
     * @param form the ghast's form
     * @param shooting whether it shows its shooting face
     * @param snoreFrame the frame of its snoring face while it sleeps, or -1 while it is awake
     * @return the texture, or null for the vanilla idle texture
     */
    public static @Nullable Identifier texture(GhastForm form, boolean shooting, int snoreFrame) {
        Skin skin = SKINS.get(form);
        boolean snoring = snoreFrame >= 0 && snoreFrame < SnoringFacePainter.FRAMES && !shooting;
        if (skin == null) {
            return snoring ? SNORING[snoreFrame] : shooting ? HappyGhastShootingFace.TEXTURE : null;
        }
        return snoring ? skin.snoring[snoreFrame] : shooting ? skin.shooting : skin.idle;
    }

    private static Identifier[] snoring(String name) {
        Identifier[] frames = new Identifier[SnoringFacePainter.FRAMES];
        for (int frame = 0; frame < frames.length; frame++) {
            frames[frame] = id(name + "_snoring_" + frame);
        }
        return frames;
    }

    // Vanilla's sheet with the snoring face.
    private static TextureContents snoringSheet(ResourceManager resources, int frame) throws IOException {
        try (TextureContents base = TextureContents.load(resources, HAPPY_GHAST)) {
            NativeImage image = base.image();
            return withPixels(base,
                    SnoringFacePainter.paint(pixels(image), image.getWidth(), image.getHeight(), frame));
        }
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(SuperHappyGhast.MOD_ID, "textures/entity/" + name + ".png");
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

    private record Skin(Identifier idle, Identifier shooting, Identifier[] snoring, GhastSkinPainter.Style style) {
        Skin(String name, GhastSkinPainter.Style style) {
            this(id("happy_ghast_" + name), id("happy_ghast_" + name + "_shooting"),
                    GhastFormTextures.snoring("happy_ghast_" + name), style);
        }
    }

    private static final class SkinProvider extends TextureProvider2d {
        private final Skin skin;
        private final boolean shooting;
        private final int snoreFrame;

        SkinProvider(Skin skin, boolean shooting, int snoreFrame) {
            this.skin = skin;
            this.shooting = shooting;
            this.snoreFrame = snoreFrame;
        }

        @Override
        public TextureContents prepareState(ResourceManager resources, Identifier identifier) throws IOException {
            GhastSkinPainter.Style style = skin.style;
            // The snoring face is drawn in vanilla's greys first, so its eyes and mouth stay faint as the idle face's.
            try (TextureContents base = shooting ? HappyGhastShootingFace.shootingSheet(resources)
                    : snoreFrame >= 0 ? snoringSheet(resources, snoreFrame)
                    : TextureContents.load(resources, HAPPY_GHAST)) {
                NativeImage image = base.image();
                return withPixels(base, GhastSkinPainter.paint(pixels(image), image.getWidth(), image.getHeight(),
                        style, shooting));
            }
        }
    }

    private static final class SnoringProvider extends TextureProvider2d {
        private final int frame;

        SnoringProvider(int frame) {
            this.frame = frame;
        }

        @Override
        public TextureContents prepareState(ResourceManager resources, Identifier identifier) throws IOException {
            return snoringSheet(resources, frame);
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
