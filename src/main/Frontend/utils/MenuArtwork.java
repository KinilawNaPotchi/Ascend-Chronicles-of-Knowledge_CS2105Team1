
package Frontend.utils;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;

public final class MenuArtwork {

    public static final BufferedImage OPENING =
            load("backgrounds/openingBg.png");

    public static final BufferedImage FOREGROUND =
            load("backgrounds/pregameFrontBg.png");

    public static final BufferedImage MENU =
            load("backgrounds/mainMenuBg.png");

    public static final BufferedImage BOSS_PORTAL =
            load("backgrounds/bossPortalBg.png");

    private static final BufferedImage TITLE =
            load("placeholders/GameTitle.png");

    private MenuArtwork() {}

    private static BufferedImage load(String path) {
        URL resource = MenuArtwork.class.getResource(
                "/assets/" + path
        );

        try {
            return resource != null
                    ? ImageIO.read(resource)
                    : ImageIO.read(
                    Path.of("resources", "assets", path).toFile()
            );
        } catch (IOException error) {
            System.err.println(
                    "Could not load " + path + ": " + error.getMessage()
            );
            return null;
        }
    }

    // Supports BufferedImage artwork
    public static void drawCover(
            Graphics g, BufferedImage image,
            int width, int height
    ) {
        if (image == null) return;

        drawCentered(
                g, image,
                image.getWidth(), image.getHeight(),
                width, height, true
        );
    }

    // Supports ImageIcon artwork from main
    public static void drawCover(
            Graphics g, ImageIcon image,
            int width, int height
    ) {
        if (image == null) return;

        drawCentered(
                g, image.getImage(),
                image.getIconWidth(), image.getIconHeight(),
                width, height, true
        );
    }

    // Shared image scaling method
    private static void drawCentered(
            Graphics g, Image image,
            int imageWidth, int imageHeight,
            int width, int height, boolean cover
    ) {
        if (imageWidth <= 0 || imageHeight <= 0
                || width <= 0 || height <= 0) {
            return;
        }

        double scaleX = (double) width / imageWidth;
        double scaleY = (double) height / imageHeight;

        double scale = cover
                ? Math.max(scaleX, scaleY)
                : Math.min(scaleX, scaleY);

        int drawnWidth =
                (int) Math.round(imageWidth * scale);

        int drawnHeight =
                (int) Math.round(imageHeight * scale);

        g.drawImage(
                image,
                (width - drawnWidth) / 2,
                (height - drawnHeight) / 2,
                drawnWidth,
                drawnHeight,
                null
        );
    }

    // Customized game title sizing
    public static void drawTitle(
            Graphics g, int width, int height
    ) {
        if (width <= 0 || height <= 0) return;

        if (TITLE == null) {
            String text = "Ascend: Chronicles of Knowledge";

            g.setColor(Color.BLACK);

            g.drawString(
                    text,
                    (width - g.getFontMetrics()
                            .stringWidth(text)) / 2,
                    height / 2
            );

            return;
        }

        // Original transparent artwork: 2000 x 1120
        Rectangle letters =
                new Rectangle(500, 490, 1080, 190);

        // Fallback if the title artwork dimensions change
        if (TITLE.getWidth() < letters.x + letters.width
                || TITLE.getHeight() < letters.y + letters.height) {

            drawCentered(
                    g, TITLE,
                    TITLE.getWidth(), TITLE.getHeight(),
                    width, height, false
            );

            return;
        }

        double scale = Math.min(
                width * 0.76 / letters.width,
                height * 0.80 / letters.height
        );

        int w = (int) Math.round(letters.width * scale);
        int h = (int) Math.round(letters.height * scale);

        int x = (width - w) / 2;
        int y = (height - h) / 2;

        g.drawImage(
                TITLE,
                x, y, x + w, y + h,
                letters.x, letters.y,
                letters.x + letters.width,
                letters.y + letters.height,
                null
        );
    }
}
