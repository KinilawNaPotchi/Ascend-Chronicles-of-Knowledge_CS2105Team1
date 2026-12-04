package Frontend.portalselection;

import Frontend.utils.BossArtwork;
import Frontend.utils.GameButton;
import backend.battle.SaveManager.BossProgress;
import backend.model.BossManager;
import backend.model.Category;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.function.BiConsumer;

public final class BossSelectionPanel extends JPanel {
    private static final Color SKY = new Color(15, 19, 49);
    private static final Color SILHOUETTE = new Color(62, 62, 85);
    private final JLabel title = new JLabel("", SwingConstants.CENTER);
    private final BossManager roster = new BossManager();
    private final BossMap map;
    private Category category;
    private BossProgress progress = new BossProgress(1);
    private double animationTime;

    public BossSelectionPanel(Runnable onBack, BiConsumer<Category, Integer> onBossSelected) {
        super(new BorderLayout());
        setBackground(SKY);
        setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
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

        Timer floatTimer = new Timer(32, event -> {
            animationTime += 0.045;
            map.positionPlatforms();
            map.repaint();
        });
        addHierarchyListener(event -> {
            if (isShowing()) floatTimer.start();
            else floatTimer.stop();
        });
    }

    public void showCategory(Category next, BossProgress progress) {
        if (category != next) {
            var bosses = roster.getBosses(next);
            for (int index = 0; index < bosses.size(); index++) {
                map.bosses[index].setBoss(next, bosses.get(index).getName());
            }
            category = next;
        }
        this.progress = progress;
        String dimension = switch (category) {
            case MATHEMATICS -> "Mathematics";
            case SCIENCE -> "Science";
            case PROGRAMMING -> "Programming";
        };
        title.setText(dimension + " Dimension");
        map.updateBosses();
    }

    public void focusCurrentBoss() {
        SwingUtilities.invokeLater(map.bosses[progress.highestUnlocked() - 1]::requestFocusInWindow);
    }

    private class BossMap extends JPanel {
        private final BossButton[] bosses = new BossButton[3];

        BossMap(BiConsumer<Category, Integer> onBossSelected) {
            setLayout(null);
            setBackground(SKY);

            for (int index = 0; index < bosses.length; index++) {
                int bossNumber = index + 1;
                BossButton boss = new BossButton(bossNumber);
                boss.addActionListener(event -> onBossSelected.accept(category, bossNumber));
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
                boolean revealed = progress.allows(boss.number);
                boolean cleared = boss.number <= progress.cleared();

                boss.setEnabled(revealed);
                String label = "Tier " + boss.number + " · " + (revealed ? boss.name : "Locked");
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

            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setStroke(new BasicStroke(3f));

            for (int index = 0; index < bosses.length - 1; index++) {
                Rectangle from = bosses[index].getBounds();
                Rectangle to = bosses[index + 1].getBounds();

                g.setColor(progress.cleared() > index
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
        private BufferedImage portrait;
        private String name;
        private BufferedImage shadow;

        BossButton(int number) {
            this.number = number;

            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
        }

        void setBoss(Category category, String bossName) {
            name = bossName;
            portrait = BossArtwork.portrait(category, number);
            shadow = new BufferedImage(portrait.getWidth(), portrait.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = shadow.createGraphics();
            g.drawImage(portrait, 0, 0, null);
            g.setComposite(AlphaComposite.SrcIn);
            g.setColor(SILHOUETTE);
            g.fillRect(0, 0, shadow.getWidth(), shadow.getHeight());
            g.dispose();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.scale(getWidth() / 180.0, getHeight() / 180.0);

            boolean revealed = progress.allows(number);
            boolean cleared = number <= progress.cleared();

            // Floating island: pointed rock underneath an oval platform.
            Path2D rock = new Path2D.Double();
            rock.moveTo(20, 111);
            rock.lineTo(44, 137);
            rock.lineTo(68, 132);
            rock.lineTo(88, 150);
            rock.lineTo(111, 134);
            rock.lineTo(132, 138);
            rock.lineTo(160, 111);
            rock.closePath();
            g.setColor(new Color(62, 56, 103));
            g.fill(rock);

            g.setColor(new Color(130, 127, 184));
            g.fillOval(19, 96, 142, 32);
            g.setColor(cleared ? new Color(121, 232, 182) : new Color(189, 199, 255));
            g.drawOval(19, 96, 142, 32);

            if (portrait != null) {
                BufferedImage image = revealed ? portrait : shadow;
                double scale = Math.min(108.0 / image.getWidth(), 88.0 / image.getHeight());
                int w = (int) Math.round(image.getWidth() * scale);
                int h = (int) Math.round(image.getHeight() * scale);
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g.drawImage(image, (180 - w) / 2, 105 - h, w, h, this);
            }

            String label = revealed ? name : "Locked";
            g.setFont(getFont().deriveFont(Font.PLAIN, 12f));
            String tier = "Tier " + number + (cleared ? " · Cleared" : "");
            g.setColor(cleared ? new Color(121, 232, 182) : new Color(189, 199, 255));
            g.drawString(tier, (180 - g.getFontMetrics().stringWidth(tier)) / 2, 149);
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

}
