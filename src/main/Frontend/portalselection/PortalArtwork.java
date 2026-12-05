package Frontend.portalselection;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

final class PortalArtwork {
    private PortalArtwork() {}

    static BufferedImage load(String path, int maxWidth) {
        URL url = PortalArtwork.class.getResource(path);
        if (url == null) {
            throw new IllegalStateException("Missing portal artwork " + path);
        }
        try (var stream = url.openStream();
             ImageInputStream input = ImageIO.createImageInputStream(stream)) {
            ImageReader reader = ImageIO.getImageReadersByFormatName("png").next();
            try {
                reader.setInput(input);
                ImageReadParam options = reader.getDefaultReadParam();
                int sample = Math.max(1, reader.getWidth(0) / maxWidth);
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
