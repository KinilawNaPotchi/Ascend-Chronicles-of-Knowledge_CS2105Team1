package Frontend.portalselection;

import backend.model.Category;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.io.IOException;

final class BossPlatformArtwork {
    private final BufferedImage portrait;
    private final BufferedImage silhouette;
    private final BufferedImage stonePlatform;

    BossPlatformArtwork(Category category, int number) {
        String subject = category.portalName();
        String platform = "/assets/bossPlatform/boss" + subject + number;
        boolean separatePlatform = subject.equals("Math") && number == 3;
        portrait = loadSprite(separatePlatform
                ? "/assets/boss/bossMath3.png" : platform + "Platform.png");
        silhouette = number > 1 ? loadSprite(platform + "SilhouettePlatform.png") : null;
        stonePlatform = separatePlatform
                ? loadSprite("/assets/placeholders/charactersPlatformContainer.png") : null;

    }

    void paint(Graphics2D g, boolean revealed) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        if (revealed && stonePlatform != null) {
            g.drawImage(stonePlatform, 9, 78, 162, 64, null);
            g.drawImage(portrait, 32, 3, 116, 105, null);
        } else {
            g.drawImage(revealed ? portrait : silhouette, 2, 2, 176, 156, null);
        }
    }

    private static BufferedImage loadSprite(String path) {
        URL url = BossPlatformArtwork.class.getResource(path);
        if (url == null) {
            throw new IllegalStateException("Missing portal artwork " + path);
        }
        try (var stream = url.openStream();
             ImageInputStream input = ImageIO.createImageInputStream(stream)) {
            ImageReader reader = ImageIO.getImageReadersByFormatName("png").next();
            try {
                reader.setInput(input);
                ImageReadParam options = reader.getDefaultReadParam();
                int sample = Math.max(1, reader.getWidth(0) / 400);
                options.setSourceSubsampling(sample, sample, 0, 0);
                return reader.read(0, options);
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load portal artwork " + path, exception);
        }
    }
}
