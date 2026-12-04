package Frontend.utils;

import javax.swing.ImageIcon;
import java.awt.Graphics;
import java.net.URL;

public final class MenuArtwork {
    public static final ImageIcon OPENING = load("/assets/backgrounds/openingBg.png");
    public static final ImageIcon FOREGROUND = load("/assets/backgrounds/pregameFrontBg.png");
    public static final ImageIcon MENU = load("/assets/backgrounds/mainMenuBg.png");
    private static final ImageIcon TITLE = load("/assets/placeholders/GameTitle.png");

    private MenuArtwork() {}

    private static ImageIcon load(String path) {
        URL resource = MenuArtwork.class.getResource(path);
        return resource == null ? new ImageIcon("resources" + path) : new ImageIcon(resource);
    }

    public static void drawCover(Graphics graphics, ImageIcon image, int width, int height) {
        drawCentered(graphics, image, width, height, true);
    }

    public static void drawTitle(Graphics graphics, int width, int height) {
        drawCentered(graphics, TITLE, width, height, false);
    }

    private static void drawCentered(Graphics graphics, ImageIcon image, int width, int height, boolean cover) {
        int imageWidth = image.getIconWidth();
        int imageHeight = image.getIconHeight();
        if (imageWidth <= 0 || imageHeight <= 0 || width <= 0 || height <= 0) return;

        double scaleX = (double) width / imageWidth;
        double scaleY = (double) height / imageHeight;
        double scale = cover ? Math.max(scaleX, scaleY) : Math.min(scaleX, scaleY);
        int drawnWidth = (int) Math.round(imageWidth * scale);
        int drawnHeight = (int) Math.round(imageHeight * scale);
        graphics.drawImage(image.getImage(), (width - drawnWidth) / 2, (height - drawnHeight) / 2,
                drawnWidth, drawnHeight, null);
    }
}
