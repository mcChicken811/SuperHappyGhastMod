import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import javax.imageio.ImageIO;

/**
 * Draws the Happy Ghast armour's item icons and worn textures, which are checked in as ordinary PNG files.
 *
 * <p>Run {@code java scripts/GhastArmorArt.java} from the repository root after changing it. The art is original. It
 * follows the conventions of Minecraft's textures since 1.14: light from the top left, a ramp of seven tones whose hue
 * shifts toward the shadows, coloured outlines and no noise.
 */
class GhastArmorArt {
    private static final String TEXTURES = "src/client/resources/assets/superhappyghast/textures/";
    private static final int CLEAR = -1;

    /** Each material's tones: outline, deep shadow, shadow, base, light, highlight and glint. */
    enum Material {
        LEATHER(0x5A5A5A, 0x7C7C7C, 0x989898, 0xB4B4B4, 0xCACACA, 0xDDDDDD, 0xEFEFEF),
        COPPER(0x4A2013, 0x77361F, 0x9C4E31, 0xC5603F, 0xE27852, 0xFA9A80, 0xFDD4CB),
        CHAINMAIL(0x3F4147, 0x5D5F66, 0x7C7E85, 0x9C9EA4, 0xBBBDC2, 0xD9DADE, 0xF6F7F9),
        IRON(0x58585F, 0x7F7F87, 0xA3A3A9, 0xC1C1C4, 0xD8D8D9, 0xEDEDED, 0xFFFFFF),
        GOLD(0x6A380A, 0x985710, 0xC67F14, 0xE8AE1A, 0xF4D23B, 0xFDF27A, 0xFFFCD6),
        DIAMOND(0x0C4346, 0x14767A, 0x1C9F9A, 0x2AC6B8, 0x4AEAD6, 0xA4FBEA, 0xF2FFFC),
        NETHERITE(0x150F11, 0x241B1D, 0x342B2D, 0x443A3E, 0x544A50, 0x6D626A, 0x8E838E);

        final int[] tones;

        Material(int... tones) {
            this.tones = tones;
        }

        String file() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static void main(String[] args) throws IOException {
        for (Material material : Material.values()) {
            write("item/" + material.file() + "_happy_ghast_armor", icon(material));
            write("entity/equipment/happy_ghast_body/" + material.file(), new Worn(material).paint());
        }
        write("item/leather_happy_ghast_armor_overlay", leatherIconStraps());
        write("entity/equipment/happy_ghast_body/leather_overlay", Worn.leatherStraps());
    }

    private static void write(String name, BufferedImage image) throws IOException {
        File file = new File(TEXTURES + name + ".png");
        file.getParentFile().mkdirs();
        ImageIO.write(image, "png", file);
    }

    // ---- Item icons: the armour as a hollow block seen from its front corner, like vanilla's nautilus armour. ----

    // Digits are tones. 'i' and 'j' are the inside, seen through the opening for the face.
    private static final String[] ICON = {
            "......1111......",
            "....11455411....",
            "..114556544311..",
            ".14456654433321.",
            "1455554443333221",
            "1344455443332221",
            "1334445653322221",
            "1311334554322221",
            "131ii11353222211",
            "131iii1353221121",
            "131jii1352113221",
            "131jji1341322221",
            "0121jj1343222221",
            ".011..0142222110",
            "......01322110..",
            ".......00000....",
    };
    // Netherite's heavier rim and nose guard.
    private static final String[] NETHERITE_ICON = {
            "......1111......",
            "....11455411....",
            "..114456443311..",
            ".14445654433221.",
            "1444554433332221",
            "1554444433322221",
            "1455544553222221",
            "1314455653222221",
            "131i145553222211",
            "131ii15453221121",
            "131ji14452113221",
            "1311j14441322221",
            "0121114432222221",
            ".01211442222210.",
            "..000.04221100..",
            ".......0000.....",
    };

    private static BufferedImage icon(Material material) {
        String[] rows = material == Material.NETHERITE ? NETHERITE_ICON : ICON;
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                char pixel = rows[y].charAt(x);
                if (pixel == '.') {
                    continue;
                }
                if (pixel == 'i' || pixel == 'j') {
                    set(image, x, y, darken(material.tones[0], pixel == 'i' ? 0.75 : 0.5));
                    continue;
                }
                int tone = pixel - '0';
                if (material == Material.CHAINMAIL && tone >= 2 && tone <= 5 && y > 2) {
                    tone = Math.clamp(tone + ((x + y) % 2 == 0 ? 1 : -1), 1, 6);
                }
                set(image, x, y, material.tones[tone]);
            }
        }
        return image;
    }

    private static final int[] STRAP = {0x3A2313, 0x54341C, 0x7A4D29, 0x9A6638};
    private static final int[] BUCKLE = {0x8A8A90, 0xD6D6D8};

    // A strap over the right side, with a buckle.
    private static BufferedImage leatherIconStraps() {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        String[] rows = {
                "", "", "...........3", "...........32", "............32", "............32", "............21",
                "...........21", "...........21", "...........ab", "...........ba", "...........21", "...........21",
                "...........10", "", ""};
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                char pixel = rows[y].charAt(x);
                if (pixel == 'a' || pixel == 'b') {
                    set(image, x, y, BUCKLE[pixel == 'a' ? 1 : 0]);
                } else if (pixel != '.') {
                    set(image, x, y, STRAP[pixel - '0']);
                }
            }
        }
        return image;
    }

    // ---- Worn textures: 128 by 128, two pixels per model unit, as vanilla's ghast and harness. ----
    // The top half is the armour's outside and the bottom half, laid out the same way, its inside. GhastArmorModel draws
    // the two a little apart, so the armour has a thickness.

    private static final class Worn {
        // Each face of the body is this many pixels across.
        private static final int FACE = 32;
        // How far down the inside is from the outside.
        private static final int LINING = 64;
        // The first row below the harness's hem on the sides and the back.
        private static final int BELOW_HARNESS = 21;

        private final Material material;
        private final int[][] tones = new int[128][128];
        // Pixels without an inside, because they are too fine to have a thickness.
        private final boolean[][] thin = new boolean[LINING][128];
        private final BufferedImage image = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        // Corner of the face being drawn.
        private int left;
        private int top;

        Worn(Material material) {
            this.material = material;
            for (int[] row : tones) {
                java.util.Arrays.fill(row, CLEAR);
            }
        }

        BufferedImage paint() {
            face(32, 0);
            crown();
            face(0, 32);
            side();
            face(64, 32);
            side();
            face(96, 32);
            side();
            spine();
            face(32, 32);
            front();
            for (int y = 0; y < 128; y++) {
                for (int x = 0; x < 128; x++) {
                    if (tones[y][x] != CLEAR) {
                        set(image, x, y, colour(tones[y][x]));
                    }
                }
            }
            accents();
            lining();
            return image;
        }

        // The same cut-outs as the outside, dark within and a little lighter along the edges.
        private void lining() {
            int inside = darken(material.tones[0], 0.8);
            for (int y = 0; y < LINING; y++) {
                for (int x = 0; x < 128; x++) {
                    if (solid(x, y)) {
                        set(image, x, y + LINING, onEdge(x, y) ? material.tones[1] : inside);
                    }
                }
            }
        }

        private boolean solid(int x, int y) {
            return tones[y][x] != CLEAR && !thin[y][x];
        }

        // Whether a pixel borders an opening. The four sides go all the way round.
        private boolean onEdge(int x, int y) {
            boolean side = y >= FACE;
            return side && (!solid((x + 1) % 128, y) || !solid((x + 127) % 128, y)
                    || y + 1 == LINING || !solid(x, y + 1));
        }

        // Outlines are softer on worn armour than on icons, as in vanilla.
        private int colour(int tone) {
            return tone == 0 ? blend(material.tones[0], material.tones[1]) : material.tones[tone];
        }

        private void face(int left, int top) {
            this.left = left;
            this.top = top;
        }

        private void tone(int x, int y, int tone) {
            if (x >= 0 && x < FACE && y >= 0 && y < FACE) {
                tones[top + y][left + x] = tone;
            }
        }

        private int at(int x, int y) {
            return x >= 0 && x < FACE && y >= 0 && y < FACE ? tones[top + y][left + x] : CLEAR;
        }

        /** A plate lit from the top left, with a seam below and to its right. */
        private void plate(int x0, int y0, int x1, int y1) {
            int width = x1 - x0;
            int height = y1 - y0;
            for (int y = y0; y <= y1; y++) {
                for (int x = x0; x <= x1; x++) {
                    int tone = 3;
                    if (y == y1 || x == x1) {
                        tone = 1;
                    } else if (y == y1 - 1 || x == x1 - 1) {
                        tone = 2;
                    } else if (y == y0) {
                        tone = x < x0 + (width * 2) / 3 ? 5 : 4;
                    } else if (x == x0) {
                        tone = y < y0 + height / 2 ? 5 : 4;
                    } else if ((x - x0) + (y - y0) * 2 <= Math.min(width, 9)) {
                        tone = 4;
                    }
                    tone(x, y, tone);
                }
            }
            // A glint near the lit corner.
            if (width >= 6 && height >= 5) {
                tone(x0 + 1, y0 + 1, 6);
                tone(x0 + 2, y0 + 1, 6);
                tone(x0 + 1, y0 + 2, 5);
            }
        }

        private void rivet(int x, int y) {
            tone(x, y, 6);
            tone(x + 1, y, 2);
            tone(x, y + 1, 2);
            tone(x + 1, y + 1, 1);
        }

        // The top: a raised ridge from front to back between three rows of plates, inside a rim.
        private void crown() {
            for (int row = 0; row < 3; row++) {
                int y0 = row == 0 ? 1 : row * 10 + 1;
                int y1 = row == 2 ? 30 : y0 + 9;
                plate(1, y0, 12, y1);
                plate(19, y0, 30, y1);
            }
            for (int i = 0; i < FACE; i++) {
                tone(i, 0, i % 31 == 0 ? 2 : 4);
                tone(0, i, 4);
                tone(31, i, 2);
                tone(i, 31, 3);
            }
            for (int y = 0; y < FACE; y++) {
                int[] ridge = {1, 5, 4, 4, 2, 1};
                for (int i = 0; i < ridge.length; i++) {
                    tone(13 + i, y, y % 8 == 7 && i > 0 && i < 5 ? 2 : y % 8 == 0 && i == 1 ? 6 : ridge[i]);
                }
            }
            if (material != Material.CHAINMAIL && material != Material.LEATHER) {
                for (int y : new int[] {8, 18, 27}) {
                    rivet(9, y - 1);
                    rivet(27, y - 1);
                }
            }
        }

        // A side or the back: a shoulder band, three plates, and a scalloped skirt that shows below the harness.
        private void side() {
            plate(0, 0, 31, 6);
            plate(0, 7, 10, 18);
            plate(11, 7, 20, 18);
            plate(21, 7, 31, 18);
            skirt();
            if (material != Material.LEATHER) {
                rivet(3, 3);
                rivet(27, 3);
            }
        }

        // Four separate flaps, with the skin showing between them and at the corners.
        private void skirt() {
            int[] length = {1, 6, 7, 8, 8, 7, 6, 1};
            for (int flap = 0; flap < 4; flap++) {
                for (int i = 0; i < 8; i++) {
                    int x = flap * 8 + i;
                    int bottom = 19 + length[i];
                    for (int y = 19; y <= bottom; y++) {
                        int tone = 3;
                        if (y == 19) {
                            tone = 1;
                        } else if (y == bottom) {
                            tone = 0;
                        } else if (y == bottom - 1) {
                            tone = i < 4 ? 5 : 4;
                        } else if (i == 6) {
                            tone = 1;
                        } else if (i == 1) {
                            tone = 5;
                        } else if (i == 5 || y == bottom - 2) {
                            tone = 2;
                        } else if (i == 2 && y <= 22) {
                            tone = 4;
                        }
                        tone(x, y, tone);
                    }
                }
                if (material != Material.LEATHER) {
                    tone(flap * 8 + 3, 22, 6);
                    tone(flap * 8 + 4, 22, 1);
                    tone(flap * 8 + 3, 23, 1);
                }
            }
        }

        // A ridge down the middle of the back, continuing the crown's.
        private void spine() {
            int[] ridge = {1, 5, 4, 4, 2, 1};
            for (int y = 0; y < 19; y++) {
                for (int i = 0; i < ridge.length; i++) {
                    tone(13 + i, y, y % 6 == 5 && i > 0 && i < 5 ? 2 : y % 6 == 0 && i == 1 ? 6 : ridge[i]);
                }
            }
        }

        // The brow, its point between the eyes, and guards down the cheeks. The eyes and the mouth stay clear.
        private void front() {
            // Right edge of the left guard for each row below the brow, mirrored on the right.
            int[] guard = {5, 4, 4, 4, 4, 4, 5, 6, 7, 7, 8, 8, 8, 7, 7, 6, 5, 3};
            for (int x = 0; x < FACE; x++) {
                int fromMiddle = Math.abs(2 * x - 31);
                int bottom = fromMiddle <= 1 ? 12 : fromMiddle <= 3 ? 10 : fromMiddle <= 5 ? 8 : fromMiddle < 15 ? 7 : 8;
                for (int y = 0; y <= bottom; y++) {
                    int tone = 3;
                    if (y == bottom) {
                        tone = 0;
                    } else if (y == bottom - 1) {
                        tone = x < 16 ? 5 : 4;
                    } else if (y == bottom - 2) {
                        tone = 2;
                    } else if (y == 0) {
                        tone = x < 20 ? 5 : 4;
                    } else if (y <= 2 && x < 12) {
                        tone = 4;
                    }
                    tone(x, y, tone);
                }
            }
            for (int row = 0; row < guard.length; row++) {
                int y = 8 + row;
                int edge = guard[row];
                int next = row + 1 < guard.length ? guard[row + 1] : -1;
                // Below the harness the guards stand apart from the skirts round the corner.
                int corner = y >= BELOW_HARNESS ? 1 : 0;
                for (int i = corner; i <= edge; i++) {
                    boolean rim = i == edge || i > next || corner > 0 && i == corner;
                    boolean inner = i == edge - 1 || i == next;
                    int leftTone = rim ? 0 : inner ? 5 : i == 0 ? 4 : i == edge - 2 ? 2 : 3;
                    int rightTone = rim ? 0 : inner ? 4 : i == 0 ? 2 : i == edge - 2 ? 2 : 3;
                    tone(i, y, leftTone);
                    tone(31 - i, y, rightTone);
                }
            }
            // The crown's ridge runs down the brow.
            int[] ridge = {1, 5, 4, 4, 2, 1};
            for (int y = 0; y < 6; y++) {
                for (int i = 0; i < ridge.length; i++) {
                    tone(13 + i, y, ridge[i]);
                }
            }
            if (material != Material.LEATHER) {
                rivet(4, 3);
                rivet(26, 3);
                rivet(3, 18);
                rivet(27, 18);
            }
        }

        // What sets each material apart.
        private void accents() {
            switch (material) {
                case CHAINMAIL -> mesh();
                case COPPER -> verdigris();
                case GOLD -> gem(0xC3262B, 0xF06A5A, 0x7A1016);
                case DIAMOND -> facets();
                default -> { }
            }
        }

        // Rings with gaps between them, framed by the solid rims.
        private void mesh() {
            int[][] rings = {{5, 3, 1, CLEAR}, {3, CLEAR, 1, 4}, {1, CLEAR, 5, 3}, {1, 4, 3, CLEAR}};
            int[][] areas = {{33, 1, 44, 30}, {51, 1, 62, 30}, {0, 39, 31, 50}, {64, 39, 95, 50}, {96, 39, 108, 50},
                    {115, 39, 127, 50}, {0, 52, 31, 56}, {64, 52, 127, 56}, {33, 34, 44, 36}, {51, 34, 62, 36}};
            for (int[] area : areas) {
                for (int y = area[1]; y <= area[3]; y++) {
                    for (int x = area[0]; x <= area[2]; x++) {
                        if (tones[y][x] == CLEAR) {
                            continue;
                        }
                        thin[y][x] = true;
                        int ring = rings[y & 3][x & 3];
                        image.setRGB(x, y, ring == CLEAR ? 0 : 0xFF000000 | material.tones[ring]);
                    }
                }
            }
        }

        // Verdigris gathered in the seams of copper.
        private void verdigris() {
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 128; x++) {
                    // Short runs where seams meet, below each plate's corner.
                    if (tones[y][x] == 1 && (y % 32 == 18 || y % 32 == 6) && x % 11 < 4) {
                        set(image, x, y, x % 11 < 2 ? 0x5DA088 : 0x3F7A68);
                    }
                }
            }
        }

        // A lozenge on the brow.
        private void gem(int base, int light, int dark) {
            String[] rows = {"..dd..", ".dlbd.", "dlbbbd", "dbbbdd", ".dbdd.", "..dd.."};
            for (int y = 0; y < rows.length; y++) {
                for (int x = 0; x < 6; x++) {
                    char pixel = rows[y].charAt(x);
                    if (pixel != '.') {
                        set(image, 32 + 13 + x, 32 + 1 + y, pixel == 'd' ? dark : pixel == 'l' ? light : base);
                    }
                }
            }
        }

        // Diagonal breaks across the plates, as on a cut stone.
        private void facets() {
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 128; x++) {
                    int tone = tones[y][x];
                    if (tone == 3 && (x + y) % 11 < 2) {
                        set(image, x, y, material.tones[4]);
                    } else if (tone == 3 && (x + y) % 11 == 2) {
                        set(image, x, y, material.tones[2]);
                    }
                }
            }
        }

        /** Brown straps and buckles for the leather armour, which keep their colour when it is dyed. */
        static BufferedImage leatherStraps() {
            BufferedImage image = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
            for (int face : new int[] {0, 64, 96}) {
                for (int strap : new int[] {7, 23}) {
                    for (int y = 0; y < 24; y++) {
                        set(image, face + strap, 32 + y, STRAP[3]);
                        set(image, face + strap + 1, 32 + y, STRAP[2]);
                        set(image, face + strap + 2, 32 + y, STRAP[y == 23 ? 0 : 1]);
                    }
                    for (int i = 0; i < 12; i++) {
                        int x = i % 4;
                        int y = i / 4;
                        boolean hole = y == 1 && (x == 1 || x == 2);
                        set(image, face + strap - 1 + x + (x == 3 ? 1 : 0), 32 + 20 + y,
                                hole ? STRAP[0] : BUCKLE[x == 0 || y == 0 ? 1 : 0]);
                    }
                }
            }
            // Stitches along the brow.
            for (int x = 34; x < 62; x += 4) {
                set(image, x, 36, STRAP[3]);
                set(image, x + 1, 36, STRAP[1]);
            }
            return image;
        }
    }

    private static void set(BufferedImage image, int x, int y, int rgb) {
        image.setRGB(x, y, 0xFF000000 | rgb);
    }

    private static int blend(int a, int b) {
        return ((a & 0xFEFEFE) >> 1) + ((b & 0xFEFEFE) >> 1);
    }

    private static int darken(int rgb, double factor) {
        return (int) ((rgb >> 16 & 0xFF) * factor) << 16 | (int) ((rgb >> 8 & 0xFF) * factor) << 8
                | (int) ((rgb & 0xFF) * factor);
    }
}
