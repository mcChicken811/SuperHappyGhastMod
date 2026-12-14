package io.github.mcchicken811.superhappyghast.client;

/**
 * Repaints a Happy Ghast texture sheet in a new material while keeping vanilla's layout and shading.
 *
 * <p>The body takes the colours of a 16 by 16 material tile, one tile pixel per model unit, so each face shows the
 * tile once. The ghast's own stripes survive as darker or lighter lines. The eyes and mouth on the front face become
 * dark rims around a glow: on the idle face the grey lines glow, and on the shooting face the red centres do.
 *
 * <p>Pixels are ARGB. The class has no game dependencies so it can be checked outside the game.
 */
final class GhastSkinPainter {
    // The body cube's front face, in model units of the 64-unit-wide sheet.
    private static final int FACE_MIN = 16;
    private static final int FACE_MAX = 32;
    // Vanilla's lightest body colour, which maps to the plain tile colour.
    private static final float BODY_LUMINANCE = 0.94F;

    private GhastSkinPainter() {}

    /**
     * How stripes show on the new material.
     */
    enum Stripes {
        /** Stripes darken the tile, for light materials such as bone. */
        DARKER,
        /** Stripes lighten the tile, for dark materials such as dragon scales. */
        LIGHTER
    }

    /**
     * A material and its face colours.
     *
     * @param tile 256 ARGB pixels of the 16 by 16 body material, row by row
     * @param stripes how vanilla's stripes show on the material
     * @param stripeColour the colour stripes blend toward when they lighten the tile
     * @param rim the colour of eye and mouth outlines
     * @param glowDark the dimmest glow inside the eyes and mouth
     * @param glowBright the brightest glow inside the eyes and mouth
     */
    record Style(int[] tile, Stripes stripes, int stripeColour, int rim, int glowDark, int glowBright) {
        Style {
            if (tile.length != 256) {
                throw new IllegalArgumentException("The material tile must be 16 by 16 pixels");
            }
        }
    }

    /**
     * Repaints a sheet.
     *
     * @param source ARGB pixels of a Happy Ghast sheet, 64 model units wide
     * @param width sheet width in pixels
     * @param height sheet height in pixels
     * @param style the material and face colours
     * @param shootingFace whether the sheet has the Ghast's shooting face, whose red centres glow
     * @return the repainted pixels
     */
    static int[] paint(int[] source, int width, int height, Style style, boolean shootingFace) {
        int scale = Math.max(1, width / 64);
        boolean[] features = new boolean[source.length];
        for (int y = FACE_MIN * scale; y < Math.min(height, FACE_MAX * scale); y++) {
            for (int x = FACE_MIN * scale; x < Math.min(width, FACE_MAX * scale); x++) {
                features[y * width + x] = alpha(source[y * width + x]) != 0 && isFeature(source[y * width + x]);
            }
        }
        int[] out = new int[source.length];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = source[y * width + x];
                if (alpha(argb) == 0) {
                    continue;
                }
                int painted;
                if (features[y * width + x]) {
                    painted = feature(argb, style, shootingFace);
                } else if (!shootingFace && touchesFeature(features, width, height, x, y)) {
                    // The idle face has no outlines of its own, so give its glowing lines a dark rim.
                    painted = style.rim;
                } else {
                    painted = body(argb, x / scale, y / scale, style);
                }
                out[y * width + x] = (alpha(argb) << 24) | (painted & 0xFFFFFF);
            }
        }
        return out;
    }

    private static boolean touchesFeature(boolean[] features, int width, int height, int x, int y) {
        return (x > 0 && features[y * width + x - 1]) || (x + 1 < width && features[y * width + x + 1])
                || (y > 0 && features[(y - 1) * width + x]) || (y + 1 < height && features[(y + 1) * width + x]);
    }

    /**
     * Turns warm flame colours into soul fire blue, keeping brightness and leaving greys alone.
     *
     * @param source ARGB pixels, such as the fire charge item
     * @return the recoloured pixels
     */
    static int[] soulFlame(int[] source) {
        int[] out = new int[source.length];
        for (int i = 0; i < source.length; i++) {
            int argb = source[i];
            int r = red(argb);
            int g = green(argb);
            int b = blue(argb);
            int max = Math.max(r, Math.max(g, b));
            int min = Math.min(r, Math.min(g, b));
            if (max == 0 || r <= b || (max - min) < 40) {
                out[i] = argb;
                continue;
            }
            // Soul fire runs from deep teal to pale cyan. Brighter flame pixels become paler.
            float value = max / 255.0F;
            float saturation = (max - min) / (float) max;
            int deep = rgb(0, Math.round(150 * value), Math.round(190 * value));
            int pale = rgb(Math.round(140 * value), Math.round(250 * value), 255);
            out[i] = (alpha(argb) << 24) | (lerp(pale, deep, saturation) & 0xFFFFFF);
        }
        return out;
    }

    private static boolean isFeature(int argb) {
        return red(argb) + green(argb) + blue(argb) < 600;
    }

    private static int feature(int argb, Style style, boolean shootingFace) {
        int r = red(argb);
        float grey = (r + green(argb) + blue(argb)) / 3.0F;
        if (shootingFace) {
            if (r > green(argb) + 60 && r > blue(argb) + 60) {
                return lerp(style.glowDark, style.glowBright, clamp((r - 150) / 105.0F));
            }
            return scale(style.rim, grey / 86.0F);
        }
        // The idle face draws its closed eyes and smile as grey lines with lighter edges.
        return grey < 130.0F ? style.glowBright : style.glowDark;
    }

    private static int body(int argb, int u, int v, Style style) {
        int tile = style.tile[Math.floorMod(v, 16) * 16 + Math.floorMod(u, 16)];
        float shade = clamp(luminance(argb) / BODY_LUMINANCE);
        if (style.stripes == Stripes.DARKER) {
            return scale(tile, (float) Math.pow(shade, 3.5));
        }
        return lerp(tile, style.stripeColour, clamp((1.0F - shade) * 3.0F));
    }

    private static float luminance(int argb) {
        return (0.299F * red(argb) + 0.587F * green(argb) + 0.114F * blue(argb)) / 255.0F;
    }

    private static int lerp(int from, int to, float t) {
        return rgb(red(from) + Math.round((red(to) - red(from)) * t),
                green(from) + Math.round((green(to) - green(from)) * t),
                blue(from) + Math.round((blue(to) - blue(from)) * t));
    }

    private static int scale(int rgb, float factor) {
        return rgb(Math.round(red(rgb) * factor), Math.round(green(rgb) * factor), Math.round(blue(rgb) * factor));
    }

    private static int rgb(int r, int g, int b) {
        return (clampByte(r) << 16) | (clampByte(g) << 8) | clampByte(b);
    }

    private static int clampByte(int value) {
        return Math.clamp(value, 0, 255);
    }

    private static float clamp(float value) {
        return Math.clamp(value, 0.0F, 1.0F);
    }

    private static int alpha(int argb) {
        return argb >>> 24;
    }

    private static int red(int argb) {
        return (argb >> 16) & 0xFF;
    }

    private static int green(int argb) {
        return (argb >> 8) & 0xFF;
    }

    private static int blue(int argb) {
        return argb & 0xFF;
    }
}
