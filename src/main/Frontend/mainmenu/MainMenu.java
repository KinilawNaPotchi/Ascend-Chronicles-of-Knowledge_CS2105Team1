package Frontend.mainmenu;

import Frontend.battle.BattlePanel;
import Frontend.battle.BattleScreen;
import Frontend.portalselection.BossSelectionPanel;
import Frontend.playerprofile.ProfileScreenPanel;
import Frontend.titlescreen.TitleScreenPanel;
import Frontend.portalselection.PortalSelectionPanel;
import Frontend.utils.FontManager;
import Frontend.utils.GameButton;
import Frontend.utils.MenuArtwork;
import Frontend.story.OpeningStoryPanel;
import backend.battle.SaveManager;
import backend.battle.Story;
import backend.model.Category;

import javax.sound.sampled.Clip;
import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.io.UncheckedIOException;
import java.util.prefs.Preferences;

public class MainMenu extends JFrame {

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
    private boolean battleOpen;

    private final JButton playButton = new GameButton("Play");
    private final JButton mathButton = new JButton("Mathematics");
    private final JButton continueButton = new GameButton("Continue");

    private final Preferences profile = Preferences.userRoot()
            .node("ascend/chronicles-of-knowledge/player");

    private final ProfileScreenPanel signupPanel;
    private final MainMenuPanel menuPanel;
    private final SaveManager saves = new SaveManager();
    private final BossSelectionPanel bossSelection;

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
            System.out.println("Could not load game icon. Checked: "
                    + logoFile.getAbsolutePath());
        }

        signupPanel = new ProfileScreenPanel(
                profile, saves,
                this::startGameFromSignup,
                this::backFromSignup
        );

        bossSelection = new BossSelectionPanel(this::backFromBosses, this::selectBoss);

        menuPanel = new MainMenuPanel(playButton, this::showPortalSelection, this::updateMusic);
        content.add(new TitleScreenPanel(menuPanel::playClick, this::openPlayerScreen), "title");
        content.add(new OpeningStoryPanel(this::finishOpeningStory, menuPanel::playTypingSound), "opening-story");
        content.add(createSavedPlayerScreen(), "saved-player");

        JPanel signupScene = createPlayerBackdrop(new BorderLayout());
        signupPanel.setOpaque(false);
        signupScene.add(signupPanel, BorderLayout.CENTER);
        content.add(signupScene, "signup");

        signupPanel.setTypingSound(menuPanel::playTypingSound);
        signupPanel.setConfirmationSounds(menuPanel::playClick, menuPanel::playBackSound);

        content.add(menuPanel, "menu");
        content.add(createPortalScreen(), "portals");
        content.add(bossSelection, "bosses");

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
        if (content.isShowing() && !battleOpen && menuPanel.isMusicEnabled()) {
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

    private void finishOpeningStory() {
        try {
            saves.completeScene(Story.Scene.INTRODUCTION);
        } catch (UncheckedIOException error) {
            showSaveError(error);
            return;
        }
        profile.putBoolean("openingStoryWatched", true);
        showMainMenu();
    }

    private void openPlayerScreen() {
        if (!saves.accountExists()) {
            String username = profile.get("username", "").trim();
            if (username.isEmpty()) {
                showSignupScreen();
                return;
            }
            try {
                saves.importMenuProfile(username, profile.getInt("age", 0), profile.getInt("mathBossesDefeated", 0));
            } catch (UncheckedIOException error) {
                showSaveError(error);
                return;
            }
        }
        screens.show(content, "saved-player");
        getRootPane().setDefaultButton(continueButton);
        SwingUtilities.invokeLater(continueButton::requestFocusInWindow);
    }

    private void showSignupScreen() {
        screens.show(content, "signup");
        getRootPane().setDefaultButton(null);
        SwingUtilities.invokeLater(signupPanel::focusUsername);
    }

    private JPanel createPlayerBackdrop(LayoutManager layout) {
        JPanel screen = new JPanel(layout) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);

                // Draw the clouds first, then the hill and portal above them.
                MenuArtwork.drawCover(g, MenuArtwork.OPENING, getWidth(), getHeight());
                MenuArtwork.drawCover(g, MenuArtwork.FOREGROUND, getWidth(), getHeight());
            }
        };

        screen.setBackground(TITLE_BACKGROUND);
        return screen;
    }

    private JPanel createSavedPlayerScreen() {
        JPanel screen = createPlayerBackdrop(new GridBagLayout());

        JPanel options = new JPanel();
        options.setOpaque(false);
        options.setLayout(new BoxLayout(options, BoxLayout.Y_AXIS));

        JPanel title = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                MenuArtwork.drawTitle(g, getWidth(), getHeight());
            }
        };
        title.setOpaque(false);
        title.setPreferredSize(new Dimension(900, 170));
        title.setMinimumSize(new Dimension(0, 170));
        title.setMaximumSize(title.getPreferredSize());
        title.getAccessibleContext().setAccessibleName("Ascend: Chronicles of Knowledge");
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        continueButton.addActionListener(event -> {
            menuPanel.playClick();
            showMainMenu();
        });

        JButton newGameButton = new GameButton("New Game");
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
        options.add(Box.createVerticalStrut(28));
        options.add(buttons);

        GridBagConstraints position = new GridBagConstraints();
        position.fill = GridBagConstraints.HORIZONTAL;
        position.weightx = 1;
        position.insets = new Insets(0, 16, 0, 16);
        screen.add(options, position);
        return screen;
    }

    private void startGameFromSignup() {
        screens.show(content, "opening-story");
        getRootPane().setDefaultButton(null);
    }

    private void backFromSignup() {
        menuPanel.playBackSound();

        if (!saves.accountExists()) {
            screens.show(content, "title");
            getRootPane().setDefaultButton(null);
        } else {
            openPlayerScreen();
        }
    }

    public void showMainMenu() {
        try {
            var player = saves.currentPlayer();
            if (player.characterName().isBlank()) saves.saveName(player.username());
            menuPanel.setPlayer(player.username(), player.level());
        } catch (UncheckedIOException error) {
            showSaveError(error);
            return;
        }
        screens.show(content, "menu");
        getRootPane().setDefaultButton(playButton);
        SwingUtilities.invokeLater(playButton::requestFocusInWindow);
    }

    private JPanel createPortalScreen() {
        return new PortalSelectionPanel(
                mathButton,
                menuPanel::playPortalSelectionSound,
                () -> showBosses(Category.MATHEMATICS),
                () -> showBosses(Category.SCIENCE),
                () -> showBosses(Category.PROGRAMMING),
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

    private void backFromBosses() {
        menuPanel.playBackSound();
        showPortalSelection();
    }

    private void showBosses(Category category) {
        try {
            bossSelection.showCategory(category, saves.progress(category));
        } catch (UncheckedIOException error) {
            JOptionPane.showMessageDialog(this, error.getMessage(), "Boss selection", JOptionPane.ERROR_MESSAGE);
            return;
        }
        screens.show(content, "bosses");
        getRootPane().setDefaultButton(null);
        bossSelection.focusCurrentBoss();
    }

    private void selectBoss(Category category, int bossNumber) {
        menuPanel.playPortalSelectionSound();
        battleOpen = true;
        updateMusic();
        try {
            BattleScreen.open(this, category, bossNumber, saves, outcome -> {
                if (outcome == BattlePanel.Outcome.LEFT) showBosses(category);
            });
        } finally {
            battleOpen = false;
            updateMusic();
        }
    }

    private void showSaveError(UncheckedIOException error) {
        JOptionPane.showMessageDialog(this, error.getMessage(), "Player save", JOptionPane.ERROR_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FontManager.applyGlobalFont();

            new MainMenu().setVisible(true);
        });
    }
}
