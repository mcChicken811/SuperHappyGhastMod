package io.github.mcchicken811.superhappyghast.client;

/**
 * Repaints a Happy Ghast texture sheet in a form's colours while keeping every pixel of vanilla's drawing.
 *
 * <p>Each of vanilla's tones is swapped for one of the form's, so the shapes, shading and resolution stay exactly as
 * Mojang drew them, in the style of Minecraft's textures since 1.14: a short ramp of flat tones lit from the top
 * left, whose hue shifts toward the shadows, and no noise. Vanilla's warm stripes become grooves with a lit lower
 * edge. On the front face, the idle face's grey lines stay faint, a few shades off the skin as vanilla's are, and the
 * shooting face's red eyes and mouth glow in the form's colour inside sockets of its darkest tones.
 *
 * <p>Pixels are ARGB. The class has no game dependencies so it can be checked outside the game.
 */
final class GhastSkinPainter {
    // The body cube's front face, in model units of the 64-unit-wide sheet.
    private static final int FACE_MIN = 16;
    private static final int FACE_MAX = 32;
    // Vanilla's body tones, by luminance out of 255: its highlight, its skin and its lighter shade. Anything lighter
    // than the highlight is the shooting face's white lips, and anything darker than the shade is the deeper shade.
    private static final int LIPS = 0xFD;
    private static final int HIGHLIGHT = 0xF5;
    private static final int SKIN = 0xEE;
    private static final int LIGHT_SHADE = 0xE1;
    // The shooting face's sockets, darkest first: vanilla's 0x31, 0x56, 0x73 and 0x9D greys.
    private static final int SOCKET_DEEP = 0x40;
    private static final int SOCKET_DARK = 0x60;
    private static final int SOCKET_MID = 0x80;

    private GhastSkinPainter() {}

    /**
     * A form's tones, each standing for one of vanilla's.
     *
     * @param highlight for vanilla's lightest tone, on the edges facing the light
     * @param skin for vanilla's skin
     * @param lightShade for vanilla's lighter shade
     * @param shade for vanilla's deeper shade
     * @param stripe for vanilla's warm stripes, brows and belly
     * @param stripeEdge the lit edge under each stripe, which makes it a groove
     * @param lips for the white lips around the shooting face's mouth
     * @param glowCore the brightest glow, at the middle of the shooting face's eyes and mouth
     * @param glowLight the rest of that glow
     * @param faintDark the idle face's darker lines
     * @param faintLight the idle face's lighter lines
     * @param socketDeep the deepest of the shooting face's sockets
     * @param socketDark the next socket tone
     * @param socketMid the next socket tone
     * @param socketLight the lightest socket tone, at the edges
     */
    record Style(int highlight, int skin, int lightShade, int shade, int stripe, int stripeEdge, int lips,
            int glowCore, int glowLight, int faintDark, int faintLight,
            int socketDeep, int socketDark, int socketMid, int socketLight) {}

    /**
     * Repaints a sheet.
     *
     * @param source ARGB pixels of a Happy Ghast sheet, 64 model units wide
     * @param width sheet width in pixels
     * @param height sheet height in pixels
     * @param style the form's tones
     * @param shootingFace whether the sheet has the Ghast's shooting face, whose red eyes and mouth glow
     * @return the repainted pixels
     */
    static int[] paint(int[] source, int width, int height, Style style, boolean shootingFace) {
        int scale = Math.max(1, width / 64);
        int[] out = new int[source.length];
        boolean[] feature = new boolean[source.length];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int index = y * width + x;
                int argb = source[index];
                if (alpha(argb) == 0) {
                    continue;
                }
                boolean onFace = x >= FACE_MIN * scale && x < FACE_MAX * scale && y >= FACE_MIN * scale
                        && y < FACE_MAX * scale;
                int painted;
                if (onFace && isRed(argb)) {
                    painted = red(argb) >= 0xF0 ? style.glowCore : style.glowLight;
                    feature[index] = true;
                } else if (onFace && isDark(argb)) {
                    painted = shootingFace ? socket(argb, style)
                            : luminance(argb) < SOCKET_MID ? style.faintDark : style.faintLight;
                    feature[index] = true;
                } else {
                    painted = body(argb, style);
                }
                out[index] = (alpha(argb) << 24) | (painted & 0xFFFFFF);
            }
        }
        // Stripes are grooves lit from above: the skin right under one catches the light.
        for (int y = 1; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int index = y * width + x;
                int above = source[index - width];
                if (alpha(source[index]) != 0 && !feature[index] && !isStripe(source[index])
                        && alpha(above) != 0 && isStripe(above) && !feature[index - width]) {
                    out[index] = (alpha(source[index]) << 24) | (style.stripeEdge & 0xFFFFFF);
                }
            }
        }
        return out;
    }

    private static int body(int argb, Style style) {
        if (isStripe(argb)) {
            return style.stripe;
        }
        int luminance = luminance(argb);
        if (luminance >= LIPS) {
            return style.lips;
        }
        if (luminance >= HIGHLIGHT) {
            return style.highlight;
        }
        if (luminance >= SKIN) {
            return style.skin;
        }
        return luminance >= LIGHT_SHADE ? style.lightShade : style.shade;
    }

    private static int socket(int argb, Style style) {
        int luminance = luminance(argb);
        if (luminance < SOCKET_DEEP) {
            return style.socketDeep;
        }
        if (luminance < SOCKET_DARK) {
            return style.socketDark;
        }
        return luminance < SOCKET_MID ? style.socketMid : style.socketLight;
    }

    // Vanilla's stripes, brows and belly are its only warm tones, a little pinker than its greys.
    private static boolean isStripe(int argb) {
        return red(argb) - blue(argb) >= 8 && red(argb) < 0xF0 && !isDark(argb) && !isRed(argb);
    }

    private static boolean isRed(int argb) {
        return red(argb) > green(argb) + 60 && red(argb) > blue(argb) + 60;
    }

    private static boolean isDark(int argb) {
        return red(argb) + green(argb) + blue(argb) < 600;
    }

    private static int luminance(int argb) {
        return Math.round(0.299F * red(argb) + 0.587F * green(argb) + 0.114F * blue(argb));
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

    private static int lerp(int from, int to, float t) {
        return rgb(red(from) + Math.round((red(to) - red(from)) * t),
                green(from) + Math.round((green(to) - green(from)) * t),
                blue(from) + Math.round((blue(to) - blue(from)) * t));
    }

    private static int rgb(int r, int g, int b) {
        return (clampByte(r) << 16) | (clampByte(g) << 8) | clampByte(b);
    }

    private static int clampByte(int value) {
        return Math.clamp(value, 0, 255);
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
