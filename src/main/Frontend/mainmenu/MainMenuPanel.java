package Frontend.mainmenu;

import Frontend.utils.FontManager;
import Frontend.utils.GameButton;
import Frontend.utils.MenuArtwork;
import javax.sound.sampled.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.prefs.Preferences;

public final class MainMenuPanel extends JPanel {
    private static final int PROFILE_ICON_SIZE = 80;
    private final MenuCharacter character = new MenuCharacter();
    private final MenuScenery scenery = MenuArtwork.OPENING != null && MenuArtwork.FOREGROUND != null
            ? new MenuScenery(MenuArtwork.OPENING, MenuArtwork.FOREGROUND) : null;

    // KAREN_ABOUT_US: Replace this text with Karen's finished introduction.
    private static final String ABOUT_US =
            "We are a team of four second-year Bachelor of Science in Computer Science students from Batangas State University. As aspiring developers, we aim to apply our knowledge and skills in programming and software development to create meaningful and engaging learning experiences. Through this project, we seek to combine education and technology by developing an interactive game that encourages learning and problem-solving in Mathematics, Science, and Programming.";

    // TEAM_POLICIES: Replace this text with your team's policies.
    private static final String POLICIES =
            "The system is intended for educational and recreational purposes. Users are expected to use the game responsibly and follow its intended functionality. All questions, challenges, and learning materials are designed to support knowledge development in Mathematics, Science, and Programming.\n" +
                    "\tThe project does not collect or require personal information, social media accounts, or online registration to access its features. Since the game operates offline, users are responsible for maintaining their own devices and ensuring that the system is used appropriately. Unauthorized modification, distribution, or misuse of the application is discouraged.\n";

    private final Preferences settings = Preferences.userRoot()
            .node("ascend/chronicles-of-knowledge/settings");

    private final JLabel username = new JLabel();
    private final JPanel footer = new JPanel(new BorderLayout());
    private final JButton playButton;
    private long lastFrame;
    private double sceneryTime;
    private final Timer animationTimer = new Timer(33, event -> {
        long now = System.nanoTime();
        double elapsed = Math.min(.1, (now - lastFrame) / 1e9);
        character.advance(elapsed);
        sceneryTime += elapsed;
        lastFrame = now;
        repaint();
    });
    private final Runnable onMusicChanged;
    private Clip click;
    private Clip back;
    private Clip typing;
    private Clip portalSelection;
    private boolean audioLoaded;

    public MainMenuPanel(JButton playButton, Runnable onPlay, Runnable onMusicChanged) {
        this.playButton = playButton;
        this.onMusicChanged = onMusicChanged;
        setLayout(new BorderLayout(16, 16));
        setBackground(new Color(23, 29, 45));
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        // Scale the square portrait once and place it next to the saved username.
        BufferedImage portrait = MenuArtwork.load("placeholders/playerProfile.png");
        if (portrait != null) {
            Image scaled = portrait.getScaledInstance(PROFILE_ICON_SIZE, PROFILE_ICON_SIZE, Image.SCALE_REPLICATE);
            username.setIcon(new ImageIcon(scaled, "Player portrait"));
        }

        username.setForeground(new Color(15, 19, 49));
        username.setFont(FontManager.bold(26f));
        username.putClientProperty("html.disable", true);

        username.setIconTextGap(12);
        username.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));

        // Upper right: settings.
        JButton settingsButton = new GameButton("Settings");
        settingsButton.addActionListener(event -> {
            playClick();
            showSettings();
        });

        JPanel actions = row(FlowLayout.RIGHT);
        actions.add(settingsButton);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(username, BorderLayout.CENTER);
        top.add(actions, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JPanel title = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                // Center the title below the header. Side margins make it 15% smaller,
                // and the upper half of this panel keeps it clear of the bottom buttons.
                int margin = Math.round(getWidth() * 0.075f);
                int width = getWidth() - 2 * margin;
                int height = getHeight() / 2;
                Graphics header = g.create(margin, 0, width, height);
                MenuArtwork.drawTitle(header, width, height);
                header.dispose();
            }
        };
        title.setOpaque(false);
        title.getAccessibleContext().setAccessibleName("Ascend: Chronicles of Knowledge");
        add(title, BorderLayout.CENTER);

        // Bottom left: About Us. Bottom right: Play.
        JButton aboutButton = new GameButton("About Us");
        aboutButton.addActionListener(event -> {
            playClick();
            showText(this, "About Us", ABOUT_US);
        });

        playButton.addActionListener(event -> {
            playClick();
            onPlay.run();
        });

        footer.setOpaque(false);
        footer.add(aboutButton, BorderLayout.WEST);
        footer.add(playButton, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) {
                    lastFrame = System.nanoTime();
                    animationTimer.start();
                    loadAudio();
                } else {
                    animationTimer.stop();
                }
            }
        });
    }

    public void setPlayer(String name, int level) {
        username.setText(name);
        character.setLevel(level);
    }

    private static JPanel row(int alignment) {
        JPanel panel = new JPanel(new FlowLayout(alignment, 8, 0));
        panel.setOpaque(false);
        return panel;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();

        g.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
        );

        if (scenery != null) scenery.paint(g, getWidth(), getHeight(), sceneryTime);
        else MenuArtwork.drawCover(g, MenuArtwork.MENU, getWidth(), getHeight());

        Rectangle playBounds = SwingUtilities.convertRectangle(footer, playButton.getBounds(), this);
        character.paint(g, getHeight(), playBounds);

        g.dispose();
    }

    private void showSettings() {
        JPanel options = new JPanel(new GridLayout(0, 1, 0, 10));
        options.setOpaque(false);
        options.add(audioSwitch("Music", "musicEnabled"));
        options.add(audioSwitch("Sound effects", "soundEffectsEnabled"));

        JButton policiesButton = new GameButton("Policies");
        policiesButton.addActionListener(event -> {
            playClick();
            showText(policiesButton, "Policies", POLICIES);
        });
        options.add(policiesButton);

        JPanel centered = row(FlowLayout.CENTER);
        centered.add(options);
        showInfoDialog(this, "Settings", centered);
    }

    private JCheckBox audioSwitch(String label, String key) {
        boolean enabled = settings.getBoolean(key, true);
        JCheckBox toggle = new JCheckBox(label + (enabled ? " on" : " off"), enabled);
        toggle.setFont(toggle.getFont().deriveFont(24f));
        Icon check = UIManager.getIcon("CheckBox.icon");
        if (check != null && check.getIconWidth() > 0 && check.getIconHeight() > 0) {
            toggle.setIcon(new Icon() {
                public int getIconWidth() { return 20; }
                public int getIconHeight() { return 20; }
                public void paintIcon(Component c, Graphics graphics, int x, int y) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.translate(x, y);
                    g.scale(20.0 / check.getIconWidth(), 20.0 / check.getIconHeight());
                    check.paintIcon(c, g, 0, 0);
                    g.dispose();
                }
            });
        }
        toggle.setIconTextGap(8);
        toggle.setHorizontalAlignment(SwingConstants.CENTER);
        toggle.setContentAreaFilled(false);
        toggle.setOpaque(false);
        toggle.setForeground(new Color(31, 33, 29));

        toggle.addActionListener(event -> {
            boolean on = toggle.isSelected();
            settings.putBoolean(key, on);
            toggle.setText(label + (on ? " on" : " off"));

            if ("musicEnabled".equals(key)) {
                onMusicChanged.run();
            } else if (!on) {
                if (click != null) click.stop();
                if (back != null) back.stop();
                if (typing != null) typing.stop();
                if (portalSelection != null) portalSelection.stop();
            }

            playClick();
        });

        return toggle;
    }

    private void showText(Component owner, String heading, String message) {
        JTextArea text = new JTextArea(message, 4, 26);
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setCaretPosition(0);
        text.setOpaque(false);
        text.setForeground(new Color(31, 33, 29));
        text.setFont(FontManager.regular(22f));
        text.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        text.setFocusable(false);

        JScrollPane scroll = new JScrollPane(text);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        scroll.setPreferredSize(new Dimension(650, 285));
        showInfoDialog(owner, heading, scroll);
    }

    private static class InfoPanel extends JPanel {
        private static final BufferedImage FRAME = MenuArtwork.load("placeholders/infoContainer.png");

        InfoPanel() {
            super(new BorderLayout(0, 12));
            setBorder(BorderFactory.createEmptyBorder(38, 62, 38, 62));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (FRAME == null) return;
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            // Crop the transparent rim of infoContainer.png to fill the dialog.
            g.drawImage(FRAME, 0, 0, getWidth(), getHeight(), 237, 170, 2884, 2313, this);
            g.dispose();
        }
    }

    private void showInfoDialog(Component owner, String title, JComponent body) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(owner), title,
                Dialog.ModalityType.DOCUMENT_MODAL);
        dialog.setUndecorated(true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        InfoPanel frame = new InfoPanel();
        JLabel heading = new JLabel(title, SwingConstants.CENTER);
        heading.setFont(FontManager.bold(34f));
        heading.setForeground(new Color(57, 76, 25));
        heading.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        frame.add(heading, BorderLayout.NORTH);
        frame.add(body, BorderLayout.CENTER);

        JButton ok = new GameButton("OK");
        ok.addActionListener(event -> {
            playBackSound();
            dialog.dispose();
        });
        JPanel footer = row(FlowLayout.CENTER);
        footer.add(ok);
        frame.add(footer, BorderLayout.SOUTH);

        JPanel window = new JPanel(new BorderLayout());
        window.setOpaque(false);
        window.add(dialogBar(dialog), BorderLayout.NORTH);
        window.add(frame, BorderLayout.CENTER);
        dialog.setContentPane(window);
        dialog.getRootPane().setDefaultButton(ok);
        dialog.getRootPane().setBorder(BorderFactory.createEmptyBorder());
        frame.registerKeyboardAction(event -> dialog.dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    private JComponent dialogBar(JDialog dialog) {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(54, 72, 23));
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 4, 0, new Color(157, 190, 73)));
        bar.setPreferredSize(new Dimension(0, 42));

        JLabel brand = new JLabel("  ASCEND  /  CHRONICLES OF KNOWLEDGE");
        brand.setForeground(new Color(238, 244, 208));
        brand.setFont(FontManager.bold(17f));
        bar.add(brand, BorderLayout.CENTER);

        JButton close = new JButton("X");
        close.setFont(FontManager.bold(19f));
        close.setForeground(new Color(238, 244, 208));
        close.setBackground(new Color(54, 72, 23));
        close.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 16));
        close.setFocusPainted(false);
        close.setOpaque(true);
        close.setToolTipText("Close window");
        close.addActionListener(event -> dialog.dispose());
        bar.add(close, BorderLayout.EAST);

        MouseAdapter drag = new MouseAdapter() {
            private Point offset;

            @Override
            public void mousePressed(MouseEvent event) {
                Point screen = event.getLocationOnScreen();
                Point location = dialog.getLocation();
                offset = new Point(screen.x - location.x, screen.y - location.y);
            }

            @Override
            public void mouseDragged(MouseEvent event) {
                if (offset == null) return;
                Point screen = event.getLocationOnScreen();
                dialog.setLocation(screen.x - offset.x, screen.y - offset.y);
            }
        };
        bar.addMouseListener(drag);
        bar.addMouseMotionListener(drag);
        brand.addMouseListener(drag);
        brand.addMouseMotionListener(drag);
        return bar;
    }

    private void loadAudio() {
        if (audioLoaded) return;
        audioLoaded = true;

        click = loadClip(MainMenu.DEFAULT_BUTTON_SOUND);
        back = loadClip(MainMenu.BACK_BUTTON_SOUND);
        typing = loadClip("/sfx/menuSFX/typing.wav");
        portalSelection = loadClip("/sfx/menuSFX/portalSelection.wav");
    }

    static Clip loadClip(String path) {
        URL resource = MainMenuPanel.class.getResource(path);
        Clip clip = null;
        try {
            if (resource == null) {
                Path file = Path.of("resources", path.substring(1));
                if (!Files.isRegularFile(file)) return null;
                resource = file.toUri().toURL();
            }
            try (AudioInputStream stream = AudioSystem.getAudioInputStream(resource)) {
                clip = AudioSystem.getClip();
                clip.open(stream);
            }
            return clip;
        } catch (UnsupportedAudioFileException | IOException |
                 LineUnavailableException | IllegalArgumentException error) {
            if (clip != null) clip.close();
            System.err.println("Could not load " + path + ": " + error.getMessage());
            return null;
        }
    }

    boolean isMusicEnabled() {
        return settings.getBoolean("musicEnabled", true);
    }

    void playClick() {
        loadAudio();
        playEffect(click);
    }

    void playBackSound() {
        loadAudio();
        playEffect(back);
    }

    void playTypingSound() {
        loadAudio();
        playEffect(typing);
    }

    void playPortalSelectionSound() {
        loadAudio();
        playEffect(portalSelection);
    }

    private void playEffect(Clip effect) {
        if (effect != null && settings.getBoolean("soundEffectsEnabled", true)) {
            effect.stop();
            effect.setFramePosition(0);
            effect.start();
        }
    }


    @Override
    public void removeNotify() {
        if (click != null) click.close();
        if (back != null) back.close();
        if (typing != null) typing.close();

        click = null;
        back = null;
        typing = null;


        if (portalSelection != null) portalSelection.close();
        portalSelection = null;
        audioLoaded = false;
        super.removeNotify();
    }
}
