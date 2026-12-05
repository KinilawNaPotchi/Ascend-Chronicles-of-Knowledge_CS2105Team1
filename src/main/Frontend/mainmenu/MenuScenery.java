package Frontend.mainmenu;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** A scrolling cloud bank behind the menu's hillside and portal. */
final class MenuScenery {
    private static final int WIDTH = 400, HEIGHT = 224;
    private static final int CLOUD_OVERLAP = 64;
    private final BufferedImage distantSky;
    private final BufferedImage cloudBank;
    private final BufferedImage hillside;
    private record Tuft(int x, int y, int height, Color shade) {}
    private final List<Tuft> grass = new ArrayList<>();

    MenuScenery(BufferedImage clouds, BufferedImage foreground) {
        BufferedImage cloudArt = menuLayer(clouds);
        int distantBlue = cloudArt.getRGB(0, 0);
        int skyBlue = cloudArt.getRGB(WIDTH * 3 / 4, 0);
        // This stretch of the distant blue silhouette has matching ends. Fill
        // its hidden base and lift the white cloud bank onto a transparent layer.
        distantSky = new BufferedImage(WIDTH / 2, HEIGHT, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                int color = cloudArt.getRGB(x, y);
                if (x >= WIDTH / 2) distantSky.setRGB(x - WIDTH / 2, y, color == skyBlue ? skyBlue : distantBlue);
                if (color == skyBlue || color == distantBlue) cloudArt.setRGB(x, y, 0);
            }
        }
        cloudBank = makeCloudLoop(cloudArt);
        hillside = menuLayer(foreground);

        Random scatter = new Random(37);
        for (int i = 0; i < 620; i++) {
            int x = scatter.nextInt(WIDTH), y = scatter.nextInt(HEIGHT);
            Color ground = new Color(hillside.getRGB(x, y), true);
            if (ground.getAlpha() > 0 && ground.getGreen() > ground.getRed() + 8
                    && ground.getRed() > ground.getBlue() + 35) {
                grass.add(new Tuft(x, y, 2 + scatter.nextInt(3), ground.darker()));
            }
        }
    }

    private static BufferedImage menuLayer(BufferedImage artwork) {
        BufferedImage layer = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = layer.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(artwork, 0, 0, WIDTH, HEIGHT, null);
        g.dispose();
        return layer;
    }

    private static BufferedImage makeCloudLoop(BufferedImage clouds) {
        int period = WIDTH - CLOUD_OVERLAP;
        BufferedImage tile = new BufferedImage(period, HEIGHT, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = tile.createGraphics();
        g.drawImage(clouds, 0, 0, null);
        // In the overlap, bring the two cloud outlines to the same height before
        // blending their shading. Both outer columns still meet their original neighbors.
        for (int x = 0; x < CLOUD_OVERLAP; x++) {
            int tail = period + x;
            int tailTop = cloudTop(clouds, tail);
            int headTop = cloudTop(clouds, x);
            double t = x / (double) (CLOUD_OVERLAP - 1);
            float blend = (float) (t * t * (3 - 2 * t));
            int top = Math.round(tailTop + (headTop - tailTop) * blend);
            g.setComposite(AlphaComposite.Src);
            drawCloudColumn(g, clouds, tail, tailTop, x, top);
            g.setComposite(AlphaComposite.SrcOver.derive(blend));
            drawCloudColumn(g, clouds, x, headTop, x, top);
        }
        g.dispose();
        return tile;
    }

    private static int cloudTop(BufferedImage clouds, int x) {
        int y = 0;
        while (y < HEIGHT && clouds.getRGB(x, y) == 0) y++;
        return y;
    }

    private static void drawCloudColumn(Graphics2D g, BufferedImage clouds, int srcX, int srcTop, int x, int top) {
        g.drawImage(clouds, x, 0, x + 1, top, srcX, 0, srcX + 1, srcTop, null);
        g.drawImage(clouds, x, top, x + 1, HEIGHT, srcX, srcTop, srcX + 1, HEIGHT, null);
    }

    void paint(Graphics2D graphics, int width, int height, double seconds) {
        double scale = Math.max(width / (double) WIDTH, height / (double) HEIGHT);
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate((width - WIDTH * scale) / 2, (height - HEIGHT * scale) / 2);
        g.scale(scale, scale);
        scroll(g, distantSky, seconds * 1.5);
        scroll(g, cloudBank, seconds * 4.5);
        g.drawImage(hillside, 0, 0, null);
        for (Tuft tuft : grass) {
            double gust = Math.sin(seconds * 1.8 - tuft.x * .055 + tuft.y * .03);
            int lean = (int) Math.round(1.6 * gust);
            g.setColor(tuft.shade);
            g.drawLine(tuft.x, tuft.y, tuft.x + lean, tuft.y - tuft.height);
            g.drawLine(tuft.x + 1, tuft.y, tuft.x + 2 + lean, tuft.y - tuft.height + 1);
        }
        g.dispose();
    }

    private static void scroll(Graphics2D scene, BufferedImage tile, double distance) {
        Graphics2D g = (Graphics2D) scene.create();
        g.translate(distance % tile.getWidth(), 0);
        for (int x = -tile.getWidth(); x < WIDTH; x += tile.getWidth()) {
            g.drawImage(tile, x, 0, null);
        }
        g.dispose();
    }
}
