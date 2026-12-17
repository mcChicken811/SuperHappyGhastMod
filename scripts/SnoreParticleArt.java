import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Draws the "Z" particle that a sleeping Happy Ghast snores out, which is checked in as an ordinary PNG file.
 *
 * <p>Run {@code java scripts/SnoreParticleArt.java} from the repository root after changing it. The art is original. It
 * follows vanilla's particles since 1.14, such as the heart and the note: 8 by 8 pixels, light from the top left, a
 * few flat tones that shift toward blue in the shadow, and no outline or noise.
 */
class SnoreParticleArt {
    private static final String FILE = "src/client/resources/assets/superhappyghast/textures/particle/snore.png";

    // 'h' highlight, 'l' light, 'b' base and 's' shadow. A thick top bar, a diagonal lit on its left, and a bottom bar
    // whose underside is in shadow.
    private static final String[] Z = {
            "hhhhhhh.",
            "bbbbbls.",
            "....lbs.",
            "...lbs..",
            "..lbs...",
            ".lbs....",
            "lhhhhhh.",
            "bssssss.",
    };

    public static void main(String[] args) throws IOException {
        BufferedImage image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int rgb = switch (Z[y].charAt(x)) {
                    case 'h' -> 0xF7FAFF;
                    case 'l' -> 0xE1E8F2;
                    case 'b' -> 0xBCC7D8;
                    case 's' -> 0x7E8CA6;
                    default -> -1;
                };
                image.setRGB(x, y, rgb < 0 ? 0 : 0xFF000000 | rgb);
            }
        }
        File file = new File(FILE);
        file.getParentFile().mkdirs();
        ImageIO.write(image, "png", file);
    }
}
