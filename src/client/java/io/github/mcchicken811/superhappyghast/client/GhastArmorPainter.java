package io.github.mcchicken811.superhappyghast.client;

import java.util.Arrays;

/**
 * Paints worn Happy Ghast armour onto the ghast body's 64 by 64 texture layout, one pixel per model unit.
 *
 * <p>The armour is a plated cap: a full top plate, plates down the upper sides and back, and a brow and cheek guards
 * on the front that leave the face open. The underside and the tentacles' corner of the sheet stay clear. Colours
 * come from a five-tone palette taken from the material's vanilla armour texture.
 *
 * <p>Pixels are ARGB. The class has no game dependencies so it can be checked outside the game.
 */
final class GhastArmorPainter {
    /** Sheet size in pixels, one per model unit of the body's 64 by 64 layout. */
    static final int SIZE = 64;

    // Palette slots, darkest to brightest.
    private static final int OUTLINE = 0;
    private static final int SHADOW = 1;
    private static final int BASE = 2;
    private static final int HIGHLIGHT = 3;
    private static final int BRIGHT = 4;

    // Rows of plating on the sides, and of the brow on the front.
    private static final int SIDE_ROWS = 10;
    private static final int BROW_ROWS = 4;
    private static final int CHEEK_WIDTH = 2;

    private GhastArmorPainter() {}

    /**
     * Picks a five-tone palette from a material texture: its median, light and brightest colours, plus darker
     * shades of the median for shadows and outlines.
     *
     * @param argb the material texture's pixels
     * @return outline, shadow, base, highlight and bright colours, as RGB
     */
    static int[] palette(int[] argb) {
        int[] opaque = Arrays.stream(argb).filter(pixel -> (pixel >>> 24) > 0).toArray();
        if (opaque.length == 0) {
            return new int[] {0x303030, 0x707070, 0xA0A0A0, 0xC8C8C8, 0xF0F0F0};
        }
        Integer[] sorted = Arrays.stream(opaque).boxed()
                .sorted((a, b) -> Float.compare(luminance(a), luminance(b))).toArray(Integer[]::new);
        int base = quantile(sorted, 0.5F);
        // Darken the base for shadows and outlines, so light materials such as iron still show edges.
        return new int[] {darken(base, 0.45F), darken(base, 0.72F), base, quantile(sorted, 0.8F),
                quantile(sorted, 0.97F)};
    }

    private static int quantile(Integer[] sortedByLuminance, float fraction) {
        return sortedByLuminance[Math.min(sortedByLuminance.length - 1, (int) (fraction * sortedByLuminance.length))]
                & 0xFFFFFF;
    }

    private static int darken(int rgb, float factor) {
        int r = Math.round(((rgb >> 16) & 0xFF) * factor);
        int g = Math.round(((rgb >> 8) & 0xFF) * factor);
        int b = Math.round((rgb & 0xFF) * factor);
        return (r << 16) | (g << 8) | b;
    }

    /**
     * Paints the armour sheet.
     *
     * @param palette outline, shadow, base, highlight and bright colours
     * @param mesh whether plates show a chainmail mesh
     * @return {@value #SIZE} by {@value #SIZE} ARGB pixels
     */
    static int[] paint(int[] palette, boolean mesh) {
        int[] out = new int[SIZE * SIZE];
        // The body cube's faces are 16 by 16. Their corners follow vanilla's box texture layout.
        topPlate(out, palette, mesh, 16, 0);
        for (int faceU : new int[] {0, 32, 48}) {
            sidePlate(out, palette, mesh, faceU, 16);
        }
        frontGuard(out, palette, mesh, 16, 16);
        return out;
    }

    private static void topPlate(int[] out, int[] palette, boolean mesh, int u0, int v0) {
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int tone;
                if (x == 0 || y == 0 || x == 15 || y == 15) {
                    tone = OUTLINE;
                } else if (x == 1 || y == 1) {
                    tone = HIGHLIGHT;
                } else if (x == 14 || y == 14) {
                    tone = SHADOW;
                } else if (isRivet(x, y)) {
                    tone = SHADOW;
                } else {
                    tone = plate(x, y, mesh);
                }
                set(out, u0 + x, v0 + y, palette[tone]);
            }
        }
    }

    private static void sidePlate(int[] out, int[] palette, boolean mesh, int u0, int v0) {
        for (int y = 0; y < SIDE_ROWS; y++) {
            for (int x = 0; x < 16; x++) {
                int tone;
                if (y == SIDE_ROWS - 1) {
                    tone = OUTLINE;
                } else if (y == 0) {
                    tone = BRIGHT;
                } else if (y == SIDE_ROWS - 2) {
                    tone = SHADOW;
                } else if (y == 4 && (x == 3 || x == 12)) {
                    tone = SHADOW;
                } else {
                    tone = plate(x, y, mesh);
                }
                set(out, u0 + x, v0 + y, palette[tone]);
            }
        }
    }

    private static void frontGuard(int[] out, int[] palette, boolean mesh, int u0, int v0) {
        for (int y = 0; y < SIDE_ROWS; y++) {
            for (int x = 0; x < 16; x++) {
                boolean brow = y < BROW_ROWS;
                boolean cheek = x < CHEEK_WIDTH || x >= 16 - CHEEK_WIDTH;
                if (!brow && !cheek) {
                    continue;
                }
                int tone;
                if (y == 0) {
                    tone = BRIGHT;
                } else if ((brow && y == BROW_ROWS - 1 && !cheek) || y == SIDE_ROWS - 1
                        || (!brow && (x == CHEEK_WIDTH - 1 || x == 16 - CHEEK_WIDTH))) {
                    tone = OUTLINE;
                } else {
                    tone = plate(x, y, mesh);
                }
                set(out, u0 + x, v0 + y, palette[tone]);
            }
        }
    }

    private static boolean isRivet(int x, int y) {
        return (x == 3 || x == 12) && (y == 3 || y == 12);
    }

    private static int plate(int x, int y, boolean mesh) {
        return mesh && ((x + y) & 1) == 1 ? SHADOW : BASE;
    }

    private static void set(int[] out, int x, int y, int rgb) {
        out[y * SIZE + x] = 0xFF000000 | rgb;
    }

    private static float luminance(int argb) {
        return 0.299F * ((argb >> 16) & 0xFF) + 0.587F * ((argb >> 8) & 0xFF) + 0.114F * (argb & 0xFF);
    }
}
