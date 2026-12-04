package Frontend.battle;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.swing.*;
import javax.swing.border.AbstractBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

/** The stone face is the alignment guide. Moss and transparent padding extend beyond it. */
final class BattleTextPanel extends JPanel {
    private final BufferedImage stone;
    private final Rectangle face;

    BattleTextPanel(String filename, Rectangle face, JComponent heading, JComponent content) throws IOException {
        super(new BorderLayout(0, 5));
        this.face = face;
        stone = loadArtwork(filename);
        setOpaque(false);
        setBorder(new AbstractBorder() {
            @Override public Insets getBorderInsets(Component c, Insets insets) {
                double sx = (double) c.getWidth() / stone.getWidth();
                double sy = (double) c.getHeight() / stone.getHeight();
                int side = (int) Math.round(face.width * 0.08 * sx);
                int end = (int) Math.round(face.height * 0.065 * sy);
                insets.set((int) Math.round(face.y * sy) + end,
                        (int) Math.round(face.x * sx) + side,
                        (int) Math.round((stone.getHeight() - face.y - face.height) * sy) + end,
                        (int) Math.round((stone.getWidth() - face.x - face.width) * sx) + side);
                return insets;
            }
        });
        add(heading, BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);
    }

    static BufferedImage loadArtwork(String filename) throws IOException {
        Path path = Path.of("resources/assets/placeholders", filename);
        try (var stream = ImageIO.createImageInputStream(path.toFile())) {
            if (stream == null) throw new IOException("Cannot open " + path);
            ImageReader reader = ImageIO.getImageReadersByFormatName("png").next();
            try {
                reader.setInput(stream);
                var params = reader.getDefaultReadParam();
                // These 3200 px exports are drawn as small UI frames.
                params.setSourceSubsampling(4, 4, 0, 0);
                return reader.read(0, params);
            } finally {
                reader.dispose();
            }
        }
    }

    void placeFace(double left, double top, double width, double height) {
        double sx = width / face.width, sy = height / face.height;
        setBounds((int) Math.round(left - face.x * sx), (int) Math.round(top - face.y * sy),
                (int) Math.round(stone.getWidth() * sx), (int) Math.round(stone.getHeight() * sy));
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(stone, 0, 0, getWidth(), getHeight(), null);
        g.dispose();
    }
}
