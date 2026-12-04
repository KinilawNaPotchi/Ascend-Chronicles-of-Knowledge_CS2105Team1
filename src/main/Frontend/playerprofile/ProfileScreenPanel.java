package Frontend.playerprofile;

import Frontend.utils.GameButton;
import Frontend.utils.MenuArtwork;
import backend.battle.SaveManager;
import java.io.UncheckedIOException;
import javax.swing.*;
import java.awt.*;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

public class ProfileScreenPanel extends JPanel {
    private final JTextField usernameField = new JTextField(20);
    private final JComboBox<String> genderField = new JComboBox<>(
            new String[]{"Female", "Male"}
    );
    private final JTextField ageField = new JTextField(20);

    public ProfileScreenPanel(Preferences profile, SaveManager saves, Runnable onStart, Runnable onBack) {
        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        setBackground(new Color(15, 19, 49));

        // Keep the fields and buttons together so a wider title does not stretch the form.
        JPanel page = new JPanel();
        page.setOpaque(false);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));

        JPanel title = createTitlePanel();

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setAlignmentX(Component.CENTER_ALIGNMENT);

        addField(form, 0, "Username", usernameField);
        addField(form, 1, "Gender", genderField);
        addField(form, 2, "Age", ageField);

        JButton startButton = new GameButton("Start Game");
        startButton.addActionListener(event -> saveProfile(profile, saves, onStart));
        ageField.addActionListener(event -> startButton.doClick());

        JButton backButton = new GameButton("Back");
        backButton.addActionListener(event -> onBack.run());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Returning players can go back without replacing their saved profile.
        buttons.add(backButton);
        addHierarchyListener(event -> {
            if (isShowing()) backButton.setVisible(saves.accountExists());
        });
        buttons.add(startButton);

        page.add(form);
        page.add(Box.createVerticalStrut(20));
        page.add(buttons);
        // Give the logo the space above the form. This row shrinks on shorter windows.
        GridBagConstraints row = new GridBagConstraints();
        row.gridx = 0;
        row.gridy = 0;
        row.weightx = 1;
        row.weighty = 1;
        row.fill = GridBagConstraints.BOTH;
        add(title, row);

        row.gridy = 1;
        row.weighty = 0;
        row.fill = GridBagConstraints.NONE;
        add(page, row);

        row.gridy = 2;
        row.weighty = 0.6;
        add(Box.createVerticalGlue(), row);
    }

    private JPanel createTitlePanel() {
        JPanel title = new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                // Fit the logo to this area while preserving its aspect ratio.
                int width = Math.min(getWidth(), 1040);
                Graphics centered = graphics.create((getWidth() - width) / 2, 0, width, getHeight());
                MenuArtwork.drawTitle(centered, width, getHeight());
                centered.dispose();
            }
        };
        title.setOpaque(false);
        title.setPreferredSize(new Dimension(1040, 180));
        title.setMinimumSize(new Dimension(0, 0));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.getAccessibleContext().setAccessibleName("Ascend: Chronicles of Knowledge");
        return title;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        // MainMenu can supply a shared backdrop by making this panel transparent.
        if (isOpaque()) {
            MenuArtwork.drawCover(g, MenuArtwork.MENU, getWidth(), getHeight());
        }
    }

    private void addField(JPanel form, int row, String text, JComponent field) {
        JLabel label = new JLabel(text);
        label.setForeground(getBackground());
        label.setLabelFor(field);

        // Give each field two grid rows, one for its label and one for the control.
        GridBagConstraints labelPosition = new GridBagConstraints();
        labelPosition.gridx = 0;
        labelPosition.gridy = row * 2;
        labelPosition.anchor = GridBagConstraints.LINE_START;
        labelPosition.insets = new Insets(8, 0, 4, 0);
        form.add(label, labelPosition);

        GridBagConstraints fieldPosition = new GridBagConstraints();
        fieldPosition.gridx = 0;
        fieldPosition.gridy = row * 2 + 1;
        fieldPosition.weightx = 1;
        fieldPosition.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, fieldPosition);
    }

    public void focusUsername() {
        SwingUtilities.invokeLater(usernameField::requestFocusInWindow);
    }

    public void setTypingSound(Runnable playSound) {
        // Only printable keystrokes play the typing sound.
        KeyAdapter typingListener = new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent event) {
                if (!Character.isISOControl(event.getKeyChar())) {
                    playSound.run();
                }
            }
        };

        usernameField.addKeyListener(typingListener);
        ageField.addKeyListener(typingListener);
    }

    private void saveProfile(Preferences profile, SaveManager saves, Runnable onStart) {
        String username = usernameField.getText().trim();
        if (username.isEmpty() || username.length() > 24) {
            JOptionPane.showMessageDialog(this, "Enter a username with 1 to 24 characters.");
            focusUsername();
            return;
        }

        int age;
        try {
            age = Integer.parseInt(ageField.getText().trim());
        } catch (NumberFormatException exception) {
            age = 0;
        }
        if (age < 1 || age > 120) {
            JOptionPane.showMessageDialog(this, "Enter a whole-number age from 1 to 120.");
            ageField.requestFocusInWindow();
            return;
        }

        boolean replace = saves.accountExists();
        if (replace || !profile.get("username", "").isEmpty()) {
            int choice = JOptionPane.showConfirmDialog(
                    this,
                    "Start a new game and replace your current player and boss progress?",
                    "New Game",
                    JOptionPane.YES_NO_OPTION
            );
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }

        try {
            saves.newGame(username, age, username, replace);
        } catch (UncheckedIOException error) {
            JOptionPane.showMessageDialog(this, error.getMessage(), "Player save", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            profile.put("username", username);
            profile.put("gender", (String) genderField.getSelectedItem());
            profile.putInt("age", age);
            profile.remove("mathBossesDefeated");
            profile.flush();
        } catch (BackingStoreException | SecurityException exception) {
            JOptionPane.showMessageDialog(this, "Your game was saved. The menu preferences could not be saved.");
        }

        // Reset the form and advance only after the preferences have been saved.
        usernameField.setText("");
        genderField.setSelectedIndex(0);
        ageField.setText("");
        onStart.run();
    }
}
