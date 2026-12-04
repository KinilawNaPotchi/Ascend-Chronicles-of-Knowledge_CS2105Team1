package Frontend.portalselection;

import backend.model.Category;
import java.util.Locale;

import Frontend.utils.GameButton;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageReadParam;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import java.awt.image.BufferedImage;
import java.net.URL;
import java.util.function.IntConsumer;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

public class BossPortalPanel extends JPanel {
    private final String subject;
    private final String progressKey;

    private static final Color SKY = new Color(15, 19, 49);

    private final Preferences profile;
    private final BossMap map;
    private final Timer floatTimer;
    private int defeated;
    private double animationTime;

    public BossPortalPanel(Category category, Preferences profile, Runnable onBack, IntConsumer onBossSelected) {
        this.profile = profile;
        subject = category.portalName();
        progressKey = subject.toLowerCase(Locale.ROOT) + "BossesDefeated";

        setLayout(new BorderLayout());
        setBackground(SKY);
        setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        JLabel title = new JLabel(subject + " Dimension", SwingConstants.CENTER);
        title.setForeground(Color.WHITE);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 34f));
        add(title, BorderLayout.NORTH);

        map = new BossMap(onBossSelected);
        add(map, BorderLayout.CENTER);

        JButton back = new GameButton("Back");
        back.addActionListener(event -> onBack.run());

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        footer.setOpaque(false);
        footer.add(back);
        add(footer, BorderLayout.SOUTH);

        floatTimer = new Timer(32, event -> {
            animationTime += 0.045;
            map.positionPlatforms();
            map.repaint();
        });

        // Animate only while the player is looking at this portal.
        addHierarchyListener(event -> {
            if (isShowing()) {
                refreshProgress();
                floatTimer.start();
            } else {
                floatTimer.stop();
            }
        });

        refreshProgress();
    }

    private void refreshProgress() {
        defeated = Math.max(0, Math.min(3, profile.getInt(progressKey, 0)));
        map.updateBosses();
    }

    public void focusCurrentBoss() {
        refreshProgress();
        int index = Math.min(defeated, 2);
        SwingUtilities.invokeLater(map.bosses[index]::requestFocusInWindow);
    }

    // Call this only after the battle reports a victory.
    // bossNumber is 1, 2, or 3.
    public void recordBossVictory(int bossNumber) {
        refreshProgress();

        if (bossNumber < 1 || bossNumber > 3 || bossNumber != defeated + 1) {
            return;
        }

        profile.putInt(progressKey, bossNumber);
        try {
            profile.flush();
        } catch (BackingStoreException exception) {
            JOptionPane.showMessageDialog(this,
                    "Your victory counts for this session, but the game could not confirm the save.");
        }

        refreshProgress();
    }

    private class BossMap extends JPanel {
        private final BossButton[] bosses = new BossButton[3];

        // MATH BACKGROUND PLACEHOLDER: Endrea can add math-background.png here.
        private final ImageIcon background = subject.equals("Math") ? loadArt("/assets/ui/math-portal/math-background.png") : null;

        BossMap(IntConsumer onBossSelected) {
            setLayout(null);
            setBackground(SKY);

            for (int index = 0; index < bosses.length; index++) {
                int bossNumber = index + 1;
                BossButton boss = new BossButton(bossNumber);
                boss.addActionListener(event -> onBossSelected.accept(bossNumber));
                bosses[index] = boss;
                add(boss);
            }

            addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent event) {
                    positionPlatforms();
                }
            });
        }

        void updateBosses() {
            for (BossButton boss : bosses) {
                boolean revealed = boss.number <= defeated + 1;
                boolean cleared = boss.number <= defeated;

                boss.setEnabled(revealed);
                String label = revealed ? "Boss " + boss.number : "Hidden boss";
                if (cleared) {
                    label += " (cleared)";
                }
                boss.getAccessibleContext().setAccessibleName(label);
                boss.setToolTipText(revealed ? label : "Defeat the previous boss to reveal this one.");
            }
            repaint();
        }

        void positionPlatforms() {
            int width = getWidth();
            int height = getHeight();
            int size = Math.min(190, Math.min(width / 4, height / 2));
            if (size < 1) {
                return;
            }

            for (int index = 0; index < bosses.length; index++) {
                double xFraction = 0.18 + index * 0.32;
                double yFraction = index == 1 ? 0.34 : 0.66;
                int bob = (int) Math.round(5 * Math.sin(animationTime + index * 1.6));

                int x = (int) (width * xFraction) - size / 2;
                int y = (int) (height * yFraction) - size / 2 + bob;
                bosses[index].setBounds(x, y, size, size);
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();

            if (background != null) {
                g.drawImage(background.getImage(), 0, 0, getWidth(), getHeight(), this);
            }

            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setStroke(new BasicStroke(3f));

            for (int index = 0; index < bosses.length - 1; index++) {
                Rectangle from = bosses[index].getBounds();
                Rectangle to = bosses[index + 1].getBounds();

                g.setColor(defeated > index
                        ? new Color(157, 183, 255)
                        : new Color(83, 88, 126));

                g.drawLine(from.x + from.width / 2, from.y + from.height * 2 / 3,
                        to.x + to.width / 2, to.y + to.height * 2 / 3);
            }
            g.dispose();
        }
    }

    private class BossButton extends JButton {
        private final int number;
        private final BufferedImage portrait;
        private final BufferedImage silhouette;
        private final BufferedImage stonePlatform;

        BossButton(int number) {
            this.number = number;
            String platform = "/assets/bossPlatform/boss" + subject + number;
            boolean separatePlatform = subject.equals("Math") && number == 3;
            portrait = loadSprite(separatePlatform
                    ? "/assets/boss/bossMath3.png" : platform + "Platform.png");
            silhouette = number > 1 ? loadSprite(platform + "SilhouettePlatform.png") : null;
            stonePlatform = separatePlatform
                    ? loadSprite("/assets/placeholders/charactersPlatformContainer.png") : null;

            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.scale(getWidth() / 180.0, getHeight() / 180.0);

            boolean revealed = number <= defeated + 1;
            boolean cleared = number <= defeated;

            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            if (revealed && stonePlatform != null) {
                g.drawImage(stonePlatform, 9, 78, 162, 64, this);
                g.drawImage(portrait, 32, 3, 116, 105, this);
            } else {
                g.drawImage(revealed ? portrait : silhouette, 2, 2, 176, 156, this);
            }

            String label = revealed ? "Boss " + number : "???";
            if (cleared) {
                label += " • Cleared";
            }
            g.setFont(getFont().deriveFont(Font.BOLD, 14f));
            g.setColor(Color.WHITE);
            int textWidth = g.getFontMetrics().stringWidth(label);
            g.drawString(label, (180 - textWidth) / 2, 169);

            if (isFocusOwner() || (isEnabled() && getModel().isRollover())) {
                g.setColor(new Color(251, 209, 109));
                g.setStroke(new BasicStroke(2f));
                g.drawRoundRect(4, 4, 171, 171, 18, 18);
            }
            g.dispose();
        }
    }

    private static ImageIcon loadArt(String filename) {
        URL resource = BossPortalPanel.class.getResource(filename);
        if (resource == null) {
            return null;
        }

        ImageIcon icon = new ImageIcon(resource);
        return icon.getIconWidth() > 0 && icon.getIconHeight() > 0 ? icon : null;
    }

    private static BufferedImage loadSprite(String path) {
        URL url = BossPortalPanel.class.getResource(path);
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
