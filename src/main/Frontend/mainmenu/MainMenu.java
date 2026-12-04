package Frontend.mainmenu;

import Frontend.mathportal.MathPortalPanel;
import Frontend.playerprofile.ProfileScreenPanel;
import Frontend.titlescreen.TitleScreenPanel;
import Frontend.portalselection.PortalSelectionPanel;
import Frontend.utils.FontManager;
import Frontend.utils.GameButton;
import Frontend.utils.MenuArtwork;
import Frontend.story.OpeningStoryPanel;

import javax.sound.sampled.Clip;
import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.util.prefs.Preferences;

public class  MainMenu extends JFrame {

    static final String DEFAULT_BUTTON_SOUND = "/sfx/menuSFX/buttonDefault.wav";
    static final String BACK_BUTTON_SOUND = "/sfx/menuSFX/buttonBack.wav";

    // The WAV's tail crossfades into its first 2.7 seconds (44,100 frames per second).
    // Play the intro on launch, then wrap to the frame immediately after the blended intro.
    private static final int MENU_MUSIC_LOOP_START_FRAME = 119_070;

    private static final Color MENU_BACKGROUND = new Color(19, 24, 46);
    private static final Color TITLE_BACKGROUND = new Color(15, 19, 49);

    private final CardLayout screens = new CardLayout();
    private final JPanel content = new JPanel(screens);
    private Clip menuMusic;

    private final JButton playButton = new JButton("Play");
    private final JButton mathButton = new JButton("Mathematics");
    private final JButton continueButton = new JButton("Continue");

    private final Preferences profile = Preferences.userRoot()
            .node("ascend/chronicles-of-knowledge/player");

    private final ProfileScreenPanel signupPanel;
    private final MainMenuPanel menuPanel;
    private final MathPortalPanel mathPortalPanel;

    public MainMenu() {
        super("Ascend: Chronicles of Knowledge");

        String logoPath = "/assets/placeholders/GAMELOGO.png";
        java.net.URL logoUrl = MainMenu.class.getResource(logoPath);

        java.io.File logoFile = new java.io.File("resources" + logoPath);
        ImageIcon logo = (logoUrl != null)
                ? new ImageIcon(logoUrl)
                : new ImageIcon(logoFile.getAbsolutePath());

        if (logo.getIconWidth() > 0 && logo.getIconHeight() > 0) {
            setIconImage(logo.getImage());
            System.out.println("Game window icon loaded.");
        } else {
            System.out.println("Could not load game icon. Checked: " + logoFile.getAbsolutePath());
        }

        signupPanel = new ProfileScreenPanel(
                profile,
                this::startGameFromSignup,
                this::backFromSignup
        );

        mathPortalPanel = new MathPortalPanel(
                profile,
                this::backFromMathPortal,
                this::selectMathBoss
        );

        content.add(new TitleScreenPanel(this::playTitleClick, this::openPlayerScreen), "title");
        content.add(new OpeningStoryPanel(this::finishOpeningStory), "opening-story");
        content.add(createSavedPlayerScreen(), "saved-player");
        content.add(signupPanel, "signup");
        menuPanel = new MainMenuPanel(profile, playButton, this::showPortalSelection, this::updateMusic);
        signupPanel.setTypingSound(menuPanel::playTypingSound);
        content.add(menuPanel, "menu");
        content.add(createPortalScreen(), "portals");
        content.add(mathPortalPanel, "math");

        setContentPane(content);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(720, 420));
        setSize(960, 540);
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        screens.show(content, "title");
        // All cards share this container. It stays visible behind the Settings and
        // Policies dialogs, so opening either dialog lets the same music loop continue.
        content.addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                updateMusic();
            }
        });
    }

    private void updateMusic() {
        if (content.isShowing() && menuPanel.isMusicEnabled()) {
            if (menuMusic == null) {
                menuMusic = MainMenuPanel.loadClip("/sfx/menuSFX/mainMenu-bgm.wav");
                if (menuMusic != null) {
                    menuMusic.setLoopPoints(MENU_MUSIC_LOOP_START_FRAME, -1);
                }
            }
            if (menuMusic != null && !menuMusic.isRunning()) {
                menuMusic.loop(Clip.LOOP_CONTINUOUSLY);
            }
        } else if (menuMusic != null) {
            menuMusic.stop();
            if (!content.isShowing()) {
                menuMusic.close();
                menuMusic = null;
            }
        }
    }

    // Called when the player taps the title screen.
    private void playTitleClick() {
        menuPanel.playClick();
    }

    private void finishOpeningStory() {
        profile.putBoolean("openingStoryWatched", true);
        showMainMenu();
    }

    private void openPlayerScreen() {
        String username = profile.get("username", "").trim();

        if (username.isEmpty()) {
            showSignupScreen();
        } else {
            screens.show(content, "saved-player");
            getRootPane().setDefaultButton(continueButton);
            SwingUtilities.invokeLater(continueButton::requestFocusInWindow);
        }
    }

    private void showSignupScreen() {
        screens.show(content, "signup");
        getRootPane().setDefaultButton(null);
        SwingUtilities.invokeLater(signupPanel::focusUsername);
    }

    private JPanel createSavedPlayerScreen() {
        JPanel screen = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                MenuArtwork.drawCover(g, MenuArtwork.OPENING, getWidth(), getHeight());
            }
        };
        screen.setBackground(TITLE_BACKGROUND);

        JPanel options = new JPanel();
        options.setOpaque(false);
        options.setLayout(new BoxLayout(options, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("ASCEND");
        title.setFont(FontManager.bold(48f));
        title.setForeground(TITLE_BACKGROUND);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Chronicles of Knowledge");
        subtitle.setFont(FontManager.regular(20f));
        subtitle.setForeground(TITLE_BACKGROUND);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        continueButton.addActionListener(event -> {
            menuPanel.playClick();
            showMainMenu();
        });

        JButton newGameButton = new JButton("New Game");
        newGameButton.addActionListener(event -> {
            menuPanel.playClick();
            showSignupScreen();
        });

        JPanel buttons = new JPanel(new GridLayout(0, 1, 0, 12));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.CENTER_ALIGNMENT);
        buttons.add(continueButton);
        buttons.add(newGameButton);
        buttons.setMaximumSize(buttons.getPreferredSize());

        options.add(title);
        options.add(subtitle);
        options.add(Box.createVerticalStrut(28));
        options.add(buttons);

        screen.add(options);
        return screen;
    }
    private void startGameFromSignup() {
        menuPanel.playClick();
        screens.show(content, "opening-story");
        getRootPane().setDefaultButton(null);
    }

    private void backFromSignup() {
        menuPanel.playBackSound();

        if (profile.get("username", "").trim().isEmpty()) {
            screens.show(content, "title");
            getRootPane().setDefaultButton(null);
        } else {
            openPlayerScreen();
        }
    }

    private void showMainMenu() {
        screens.show(content, "menu");
        getRootPane().setDefaultButton(playButton);
        SwingUtilities.invokeLater(playButton::requestFocusInWindow);
    }

    private JPanel createPortalScreen() {
        return new PortalSelectionPanel(
                mathButton,
                menuPanel::playPortalSelectionSound,
                this::showMathPortal,
                () -> JOptionPane.showMessageDialog(this, "The Science portal is coming soon."),
                () -> JOptionPane.showMessageDialog(this, "The Programming portal is coming soon."),
                () -> {
                    menuPanel.playBackSound();
                    showMainMenu();
                }
        );
    }

    private void showPortalSelection() {
        screens.show(content, "portals");
        getRootPane().setDefaultButton(null);
        SwingUtilities.invokeLater(mathButton::requestFocusInWindow);
    }

    private void backFromMathPortal() {
        menuPanel.playBackSound();
        showPortalSelection();
    }

    private void showMathPortal() {
        screens.show(content, "math");
        getRootPane().setDefaultButton(null);
        SwingUtilities.invokeLater(mathPortalPanel::focusCurrentBoss);
    }

    private void selectMathBoss(int bossNumber) {
        menuPanel.playPortalSelectionSound();
        // MATH_BATTLE: Open the selected boss battle here.
        // Record a victory only after the battle screen reports a win.
        JOptionPane.showMessageDialog(
                this,
                "Selected Math Boss " + bossNumber,
                "Mathematics Portal",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {

            // Apply Pixelify Sans throughout the game
            FontManager.applyGlobalFont();
            GameButton.installGameStyle();

            new MainMenu().setVisible(true);
        });
    }
}
