package Frontend.utils;

import backend.model.Category;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Shared, tightly cropped pixel portraits for the portal and the battlefield. */
public final class BossArtwork {
    private static final Map<String, BufferedImage> portraits = new HashMap<>();

    private BossArtwork() {}

    public static BufferedImage portrait(Category category, int tier) {
        String dimension = switch (category) {
            case MATHEMATICS -> "Math";
            case SCIENCE -> "Science";
            case PROGRAMMING -> "Programming";
        };
        String file = "boss/boss" + dimension + tier + ".png";
        return portraits.computeIfAbsent(file, key -> {
            Path path = Path.of("resources/assets", key);
            if (category == Category.PROGRAMMING && tier > 1 && Files.notExists(path)) {
                return programmingPortrait(tier);
            }
            try {
                return readSprite(path);
            } catch (IOException error) {
                throw new UncheckedIOException("Could not load " + path, error);
            }
        });
    }

    public static BufferedImage readSprite(Path path) throws IOException {
        // The source exports are up to 3200 pixels wide. Decode at the scale used by the UI.
        try (var input = ImageIO.createImageInputStream(path.toFile())) {
            if (input == null) throw new IOException("Missing sprite: " + path);
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IOException("Invalid sprite: " + path);
            var reader = readers.next();
            try {
                reader.setInput(input);
                int stride = Math.max(1, Math.min(reader.getWidth(0), reader.getHeight(0)) / 800);
                var options = reader.getDefaultReadParam();
                options.setSourceSubsampling(stride, stride, 0, 0);
                BufferedImage image = reader.read(0, options);
                int left = image.getWidth(), top = image.getHeight(), right = -1, bottom = -1;
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        if ((image.getRGB(x, y) >>> 24) == 0) continue;
                        left = Math.min(left, x); right = Math.max(right, x);
                        top = Math.min(top, y); bottom = y;
                    }
                }
                if (right < left) throw new IOException("Empty sprite: " + path);
                return image.getSubimage(left, top, right - left + 1, bottom - top + 1);
            } finally {
                reader.dispose();
            }
        }
    }

    private static BufferedImage programmingPortrait(int tier) {
        // HaluGen's fractured hologram and ChatWise's armored terminal.
        String[] rows = tier == 2 ? new String[]{
                "      C          ", "     CCP      P  ", "    CLLPP   PP   ",
                "   CLLLMPP PP    ", "  CLLLMMMPP   CC ", " CCMMMDDMMPP     ",
                "CCMDWWDDWWMPP   P", " CCDDDCCDDPP  PP ", "   CMMDDMMP      ",
                "    CLMMMMP  CC  ", "   CC LMMMP      ", "       PMPP      ",
                "      C PP   P   ", "         P       "
        } : new String[]{
                "  L      WW      L  ", "  LL     WW     LL  ", "   LL   LLLL   LL   ",
                "  CLLLLLLLLLLLLLLC  ", " CCMMMMMMMMMMMMMMCC ", " CPLDDDDDDDDDDDDLPC ",
                " CPLDCCCDDDDCCCDLPC ", " CPLDDDCCDDCCDDDLPC ", " CPLDDDDDDDDDDDDLPC ",
                " CPLDDDDCCCCDDDDLPC ", " CCPMMMMMMMMMMMMPCC ", "  CCLLLLLLLLLLLLCC  ",
                " CCDDMMMWWWWMMMDDCC ", "CPDDDMMPWWWWPMMDDDPC", "CPDDDMPPPWWPPPMDDDPC",
                " CPPDPPPPPPPPPPDPPC ", "  CPPC PPPPPP CPPC  ", "   CC   CPPPC  CC   ",
                "         CPC        ", "          C         "
        };
        int width = 0;
        for (String row : rows) width = Math.max(width, row.length());
        BufferedImage image = new BufferedImage(width, rows.length, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                int color = switch (rows[y].charAt(x)) {
                    case 'W' -> 0xfffff2c2;
                    case 'L' -> 0xffc8baff;
                    case 'M' -> 0xff826cc9;
                    case 'P' -> 0xff53386f;
                    case 'C' -> 0xff5de5db;
                    case 'D' -> 0xff202844;
                    default -> 0;
                };
                image.setRGB(x, y, color);
            }
        }
        return image;
    }
}
