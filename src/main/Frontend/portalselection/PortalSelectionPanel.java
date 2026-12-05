package Frontend.portalselection;

import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.net.URL;
import Frontend.utils.FontManager;
import Frontend.utils.GameButton;
import Frontend.utils.MenuArtwork;
import Frontend.utils.PngArtwork;
import java.awt.image.BufferedImage;

public final class PortalSelectionPanel extends JPanel {

    private static final Color BACKGROUND = new Color(15, 19, 49);
    private static final Color PATH_COLOR = new Color(78, 84, 120);
    private static final Color FOCUS_COLOR = new Color(255, 209, 86);

    private static final String ART = "/assets/ui/portal-selection/";

    private final BufferedImage mainBackground =
            PngArtwork.load("/assets/backgrounds/portalSelectionBg.png", 1600);

    // ANDENG_TITLE_BACKGROUND:
    // Add the transparent title background using this filename.
    private final Image titleBackground =
            loadImage("title-background.png");

    private final JButton[] portals;
    private final Runnable playPortalSound;
    private final Timer floatTimer;
    private double phase;

    public PortalSelectionPanel(
            JButton mathButton,
            Runnable playPortalSound,
            Runnable onMath,
            Runnable onScience,
            Runnable onProgramming,
            Runnable onBack
    ) {

        this.playPortalSound = playPortalSound;
        setLayout(new BorderLayout());
        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        // ==========================================
        // PORTAL TITLE
        // ==========================================

        JLabel heading = new JLabel(
                "Choose Your Portal",
                SwingConstants.CENTER
        );

        heading.setForeground(Color.BLACK);
        heading.setFont(FontManager.bold(36f));
        heading.setOpaque(false);

        // ANDENG_TITLE_BACKGROUND:
        // Reserved space for the title artwork.
        JPanel titlePanel = new JPanel(new GridBagLayout()) {

            @Override
            protected void paintComponent(Graphics graphics) {

                super.paintComponent(graphics);

                if (titleBackground != null) {

                    Graphics2D g =
                            (Graphics2D) graphics.create();

                    g.setRenderingHint(
                            RenderingHints.KEY_INTERPOLATION,
                            RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
                    );

                    int artWidth = Math.min(600, getWidth());
                    int artHeight = 100;

                    int x = (getWidth() - artWidth) / 2;
                    int y = (getHeight() - artHeight) / 2;

                    g.drawImage(
                            titleBackground,
                            x, y,
                            artWidth, artHeight,
                            this
                    );

                    g.dispose();
                }
            }
        };

        titlePanel.setOpaque(false);

        // Reserved title area.
        titlePanel.setPreferredSize(new Dimension(0, 150));

        titlePanel.add(heading);

        add(titlePanel, BorderLayout.NORTH);

        // ==========================================
        // PORTAL BUTTONS
        // ==========================================

        JButton scienceButton = new JButton("Science");
        JButton programmingButton = new JButton("Programming");

        portals = new JButton[]{
                mathButton,
                scienceButton,
                programmingButton
        };

        configurePortal(mathButton, "mathPortal.png", onMath);
        configurePortal(scienceButton, "sciencePortal.png", onScience);
        configurePortal(programmingButton, "programmingPortal.png", onProgramming);

        IslandMap map = new IslandMap();
        add(map, BorderLayout.CENTER);

        // ==========================================
        // BACK BUTTON
        // ==========================================

        JButton back = new GameButton("Back");

        back.setFont(FontManager.regular(back.getFont().getSize2D()));
        back.addActionListener(event -> onBack.run());

        JPanel footer = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 0, 0)
        );

        footer.setOpaque(false);
        footer.add(back);

        add(footer, BorderLayout.SOUTH);

        // ==========================================
        // FLOATING ANIMATION
        // ==========================================

        floatTimer = new Timer(40, event -> {

            phase += 0.065;

            map.doLayout();
            map.repaint();
        });

        // Animate only while this screen is visible.

        addHierarchyListener(event -> {

            if ((event.getChangeFlags()
                    & HierarchyEvent.SHOWING_CHANGED) != 0) {

                if (isShowing()) {
                    floatTimer.start();
                } else {
                    floatTimer.stop();
                }
            }
        });
    }

    // ==========================================
    // IMAGE LOADER
    // ==========================================

    private static Image loadImage(String filename) {

        URL url = PortalSelectionPanel.class
                .getResource(ART + filename);

        return url == null
                ? null
                : new ImageIcon(url).getImage();
    }

    // ==========================================
    // MAIN BACKGROUND
    // ==========================================

    @Override
    protected void paintComponent(Graphics graphics) {

        super.paintComponent(graphics);

        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        MenuArtwork.drawCover(g, mainBackground, getWidth(), getHeight());
        g.dispose();
    }

    // ==========================================
    // CONFIGURE PORTALS
    // ==========================================

    private void configurePortal(
            JButton button,
            String filename,
            Runnable action
    ) {

        // The floating island icon supplies this button's artwork.
        button.setUI(new BasicButtonUI() {
            @Override
            protected void paintText(Graphics g, AbstractButton button, Rectangle bounds, String text) {
                g.setColor(BACKGROUND);
                g.fillRoundRect(bounds.x - 4, bounds.y, bounds.width + 8, bounds.height, 6, 6);
                super.paintText(g, button, bounds, text);
            }
        });
        button.setFont(FontManager.bold(20f));
        button.setForeground(Color.WHITE);

        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);

        button.setBorder(
                BorderFactory.createEmptyBorder(4, 4, 4, 4)
        );

        button.setHorizontalTextPosition(
                SwingConstants.CENTER
        );

        button.setVerticalTextPosition(
                SwingConstants.BOTTOM
        );

        button.setIconTextGap(3);

        button.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
        );

        BufferedImage portal = PngArtwork.load("/assets/portal/" + filename, 320);
        button.putClientProperty("portalArtwork", portal);

        button.addActionListener(event -> {
            playPortalSound.run();
            action.run();
        });
    }

    // ==========================================
    // FLOATING ISLAND MAP
    // ==========================================

    private final class IslandMap extends JPanel {

        IslandMap() {

            setLayout(null);
            setOpaque(false);

            for (JButton portal : portals) {
                add(portal);
            }
        }

        @Override
        public void doLayout() {

            int width = getWidth();
            int height = getHeight();

            int tileWidth = Math.min(216, width * 3 / 10);
            int tileHeight = Math.min(236, height);

            for (int i = 0; i < portals.length; i++) {
                JButton portal = portals[i];
                Insets insets = portal.getInsets();
                int labelHeight = portal.getFontMetrics(portal.getFont()).getHeight();
                int size = Math.max(1, Math.min(192, Math.min(
                        tileWidth - insets.left - insets.right,
                        tileHeight - insets.top - insets.bottom - labelHeight - portal.getIconTextGap())));
                if (portal.getIcon() == null || portal.getIcon().getIconWidth() != size) {
                    Image artwork = (Image) portal.getClientProperty("portalArtwork");
                    portal.setIcon(new ImageIcon(artwork.getScaledInstance(size, size, Image.SCALE_REPLICATE)));
                }

                // Left and right islands sit lower
                // than the middle island.

                int centerX =
                        (int) (width * (0.18 + i * 0.32));

                double row = i == 1 ? 0.32 : 0.76;

                int bob = (int) Math.round(
                        4 * Math.sin(phase + i * 1.3)
                );

                int y =
                        (int) ((height - tileHeight) * row)
                                + bob;

                portals[i].setBounds(
                        centerX - tileWidth / 2,
                        Math.max(
                                0,
                                Math.min(y, height - tileHeight)
                        ),
                        tileWidth,
                        tileHeight
                );
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {

            super.paintComponent(graphics);

            Graphics2D g =
                    (Graphics2D) graphics.create();

            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );

            // Draw paths behind the floating platforms.

            g.setColor(PATH_COLOR);
            g.setStroke(new BasicStroke(3));

            for (int i = 1; i < portals.length; i++) {

                Rectangle left =
                        portals[i - 1].getBounds();

                Rectangle right =
                        portals[i].getBounds();

                g.drawLine(
                        left.x + left.width / 2,
                        left.y + left.height / 2 + 8,
                        right.x + right.width / 2,
                        right.y + right.height / 2 + 8
                );
            }

            // Gold frame for keyboard focus or mouse hover.

            g.setColor(FOCUS_COLOR);
            g.setStroke(new BasicStroke(2));

            for (JButton portal : portals) {

                if (portal.isFocusOwner()
                        || portal.getModel().isRollover()) {

                    Rectangle r = portal.getBounds();

                    g.drawRoundRect(
                            r.x + 2,
                            r.y + 2,
                            r.width - 5,
                            r.height - 5,
                            12, 12
                    );
                }
            }

            g.dispose();
        }
    }

}
