package io.github.mcchicken811.superhappyghast.client;

import java.util.HashMap;
import java.util.Map;

/**
 * Paints a sleeping, snoring face onto a Happy Ghast texture sheet, keeping vanilla's layout and colours.
 *
 * <p>The face is drawn on a 32 by 32 grid, the front face of vanilla's 128-pixel sheet, and scaled to the sheet's
 * resolution. Only the eyes and mouth change: the eyes become relaxed closed lids that dip in the middle, and the mouth
 * opens and closes as the ghast breathes. Every colour comes from the face itself: its skin, its darkest feature
 * colour, and the in-between shades vanilla uses around its eyes and mouth. So a resource pack's colours carry through.
 *
 * <p>Pixels are ARGB. The class has no game dependencies, so it can be checked outside the game.
 */
final class SnoringFacePainter {
    /** How many mouth frames there are, from closed to wide open. */
    static final int FRAMES = 3;

    // The body cube's front face, in model units of the 64-unit-wide sheet.
    private static final int FACE_MIN = 16;
    private static final int FACE_UNITS = 16;
    // The grid the face is drawn on: two pixels per model unit, as in vanilla's sheet.
    private static final int GRID = 32;

    // Where vanilla's features are, on the grid, to clear them first.
    private static final int EYES_TOP = 10;
    private static final int EYES_BOTTOM = 12;
    private static final int EYES_LEFT = 4;
    private static final int EYES_RIGHT = 27;
    private static final int MOUTH_TOP = 22;
    private static final int MOUTH_BOTTOM = 27;
    private static final int MOUTH_LEFT = 9;
    private static final int MOUTH_RIGHT = 22;

    // The left eye as closed lids that dip in the middle. The right eye mirrors it. 'e' is the darkest feature colour,
    // 'f' its edge and 'c' a soft shade, as in vanilla's own eyes. Rows start at EYES_TOP and columns at EYE_LEFT.
    private static final int EYE_LEFT = 5;
    private static final String[] EYE = {
        "fe....ef",
        "cfeeeefc",
        "..cccc..",
    };

    // The mouth in each frame, centred under the eyes as vanilla's: a relaxed, barely open mouth, a small "o" and a
    // wide "O". Rows start at MOUTH_TOP and columns at MOUTH_COLUMN.
    private static final int MOUTH_COLUMN = 12;
    private static final String[][] MOUTHS = {
        {
            "........",
            "........",
            ".feeeef.",
            "..cccc..",
        },
        {
            "........",
            "..cffc..",
            ".feeeef.",
            ".feeeef.",
            "..cffc..",
        },
        {
            "..cffc..",
            ".feeeef.",
            "feeeeeef",
            "feeeeeef",
            ".feeeef.",
            "..cffc..",
        },
    };

    private SnoringFacePainter() {}

    /**
     * Paints one frame of the snoring face.
     *
     * @param source ARGB pixels of a Happy Ghast sheet, 64 model units wide
     * @param width sheet width in pixels
     * @param height sheet height in pixels
     * @param frame the mouth frame, from 0 (closed) to {@link #FRAMES} - 1 (wide open)
     * @return the repainted pixels
     */
    static int[] paint(int[] source, int width, int height, int frame) {
        if (frame < 0 || frame >= FRAMES) {
            throw new IllegalArgumentException("No mouth frame " + frame);
        }
        int[] out = source.clone();
        int scale = Math.max(1, width / 64);
        int faceX = FACE_MIN * scale;
        int faceY = FACE_MIN * scale;
        int faceSize = FACE_UNITS * scale;
        if (faceY + faceSize > height) {
            return out;
        }
        Palette palette = Palette.of(source, width, faceX, faceY, faceSize);
        char[][] face = draw(frame);
        for (int y = 0; y < faceSize; y++) {
            for (int x = 0; x < faceSize; x++) {
                // Each sheet pixel takes the grid cell it falls in, so any resolution gets the same face.
                char cell = face[y * GRID / faceSize][x * GRID / faceSize];
                int index = (faceY + y) * width + faceX + x;
                if (cell != ' ' && alpha(source[index]) != 0) {
                    out[index] = (source[index] & 0xFF000000) | (palette.colour(cell) & 0xFFFFFF);
                }
            }
        }
        return out;
    }

    /**
     * Draws one frame on the grid: 's' for skin where vanilla's features are cleared, 'e', 'f' and 'c' for the new
     * features, and a space where vanilla's face stays.
     *
     * @param frame the mouth frame
     * @return the grid, by row
     */
    static char[][] draw(int frame) {
        char[][] face = new char[GRID][GRID];
        for (char[] row : face) {
            java.util.Arrays.fill(row, ' ');
        }
        fill(face, EYES_LEFT, EYES_TOP, EYES_RIGHT, EYES_BOTTOM, 's');
        fill(face, MOUTH_LEFT, MOUTH_TOP, MOUTH_RIGHT, MOUTH_BOTTOM, 's');
        for (int row = 0; row < EYE.length; row++) {
            for (int column = 0; column < EYE[row].length(); column++) {
                char cell = EYE[row].charAt(column);
                if (cell != '.') {
                    face[EYES_TOP + row][EYE_LEFT + column] = cell;
                    face[EYES_TOP + row][GRID - 1 - EYE_LEFT - column] = cell;
                }
            }
        }
        String[] mouth = MOUTHS[frame];
        for (int row = 0; row < mouth.length; row++) {
            for (int column = 0; column < mouth[row].length(); column++) {
                char cell = mouth[row].charAt(column);
                if (cell != '.') {
                    face[MOUTH_TOP + row][MOUTH_COLUMN + column] = cell;
                }
            }
        }
        return face;
    }

    private static void fill(char[][] face, int left, int top, int right, int bottom, char cell) {
        for (int y = top; y <= bottom; y++) {
            for (int x = left; x <= right; x++) {
                face[y][x] = cell;
            }
        }
    }

    /**
     * The face's own colours: its skin, its darkest feature colour, and the face colours nearest to vanilla's edge and
     * shade between the two.
     */
    record Palette(int skin, int dark, int edge, int shade) {
        static Palette of(int[] source, int width, int faceX, int faceY, int faceSize) {
            Map<Integer, Integer> counts = new HashMap<>();
            for (int y = faceY; y < faceY + faceSize; y++) {
                for (int x = faceX; x < faceX + faceSize; x++) {
                    int argb = source[y * width + x];
                    if (alpha(argb) != 0) {
                        counts.merge(argb & 0xFFFFFF, 1, Integer::sum);
                    }
                }
            }
            int skin = counts.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey)
                    .orElse(0xF0F0F0);
            int dark = counts.keySet().stream().min((a, b) -> Float.compare(luminance(a), luminance(b)))
                    .orElse(0x737373);
            return new Palette(skin, dark, nearest(counts, lerp(dark, skin, 0.35F)),
                    nearest(counts, lerp(dark, skin, 0.85F)));
        }

        int colour(char cell) {
            return switch (cell) {
                case 'e' -> dark;
                case 'f' -> edge;
                case 'c' -> shade;
                default -> skin;
            };
        }

        // The face's own colour closest to a wanted one, if one is close, so the face keeps the pack's palette.
        private static int nearest(Map<Integer, Integer> colours, int wanted) {
            int best = wanted;
            int bestDistance = 24 * 24 * 3;
            for (int colour : colours.keySet()) {
                int dr = red(colour) - red(wanted);
                int dg = green(colour) - green(wanted);
                int db = blue(colour) - blue(wanted);
                int distance = dr * dr + dg * dg + db * db;
                if (distance < bestDistance) {
                    best = colour;
                    bestDistance = distance;
                }
            }
            return best;
        }
    }

    private static float luminance(int rgb) {
        return 0.299F * red(rgb) + 0.587F * green(rgb) + 0.114F * blue(rgb);
    }

    private static int lerp(int from, int to, float t) {
        return (Math.round(red(from) + (red(to) - red(from)) * t) << 16)
                | (Math.round(green(from) + (green(to) - green(from)) * t) << 8)
                | Math.round(blue(from) + (blue(to) - blue(from)) * t);
    }

    private static int alpha(int argb) {
        return argb >>> 24;
    }

    private static int red(int rgb) {
        return (rgb >> 16) & 0xFF;
    }

    private static int green(int rgb) {
        return (rgb >> 8) & 0xFF;
    }

    private static int blue(int rgb) {
        return rgb & 0xFF;
    }
}
