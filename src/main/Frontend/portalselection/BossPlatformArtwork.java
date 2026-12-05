package Frontend.portalselection;

import backend.model.Category;
import Frontend.utils.PngArtwork;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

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
        return PngArtwork.load(path, 400);
    }
}
