package Frontend.utils;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;

public final class MenuArtwork {
    public static final BufferedImage OPENING = load("backgrounds/openingBg.png");
    public static final BufferedImage FOREGROUND = load("backgrounds/pregameFrontBg.png");
    public static final BufferedImage MENU = load("backgrounds/mainMenuBg.png");
    private static final BufferedImage TITLE = load("placeholders/GameTitle.png");

    private MenuArtwork() {}

    private static BufferedImage load(String path) {
        URL resource = MenuArtwork.class.getResource("/assets/" + path);
        try {
            return resource != null ? ImageIO.read(resource)
                    : ImageIO.read(Path.of("resources", "assets", path).toFile());
        } catch (IOException error) {
            System.err.println("Could not load " + path + ": " + error.getMessage());
            return null;
        }
    }

    public static void drawCover(Graphics g, BufferedImage image, int width, int height) {
        if (image == null) return;
        double scale = Math.max((double) width / image.getWidth(), (double) height / image.getHeight());
        int w = (int) Math.ceil(image.getWidth() * scale);
        int h = (int) Math.ceil(image.getHeight() * scale);
        g.drawImage(image, (width - w) / 2, (height - h) / 2, w, h, null);
    }

    public static void drawTitle(Graphics g, int width, int height) {
        if (TITLE == null) {
            String text = "Ascend: Chronicles of Knowledge";
            g.setColor(Color.BLACK);
            g.drawString(text, (width - g.getFontMetrics().stringWidth(text)) / 2, height / 2);
            return;
        }
        // The lettering occupies this rectangle inside the transparent 2000 x 1120 artwork.
        Rectangle letters = new Rectangle(500, 490, 1080, 190);
        double scale = Math.min(width * 0.76 / letters.width, height * 0.80 / letters.height);
        int w = (int) Math.round(letters.width * scale);
        int h = (int) Math.round(letters.height * scale);
        int x = (width - w) / 2, y = (height - h) / 2;
        g.drawImage(TITLE, x, y, x + w, y + h, letters.x, letters.y,
                letters.x + letters.width, letters.y + letters.height, null);
    }
}
