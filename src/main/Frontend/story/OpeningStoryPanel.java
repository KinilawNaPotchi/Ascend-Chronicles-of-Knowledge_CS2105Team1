
package Frontend.story;

import Frontend.utils.FontManager;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.net.URL;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

public final class OpeningStoryPanel extends JPanel {

    private static final Color PAPER = new Color(248, 239, 213);
    private static final Color INK = new Color(57, 43, 55);

    private static final String[][] LINES = {

            // Slide 1 - cutScenes1.png
            {
                    "Narrator: Beyond the boundaries of the known universe existed a being unlike any other."
            },

            // Slide 2 - cutScenes2.png
            {
                    "Narrator: A mind capable of understanding the very foundations of reality.",
                    "Narrator: To this being, the universe was an open book."
            },

            // Slide 3 - cutScenes4.png
            {
                    "Narrator: …But such knowledge did not go unnoticed.",
                    "Cosmic Arbiter: No single being should hold the knowledge to reshape existence."
            },

            // Slide 4 - cutScenes5.png
            {
                    "Narrator: Feeling what this knowledge could bring, the Cosmic Arbiter divided the being’s memories into three fragments."
            },

            // Slide 5 - cutScenes6.png
            {
                    "Narrator: Each fragment was scattered across a different dimension, entrusted to a guardian.",
                    "Narrator: With their memories shattered, even their identity began to disappear.",
                    "Narrator: And so, their consciousness wandered into a realm between worlds.",
                    "Narrator: Where forgotten memories await."
            },

            // Slide 6 - cutScenes7.png
            {
                    "Remnis: Ah… you’re finally awake.",
                    "Main Character: I remember a voice. Was it yours?",
                    "Remnis: Your memories are gone, and even your name has been lost.",
                    "Remnis: Tell me, what should I call you?"
            }
    };

    private final JLabel speaker = new JLabel();
    private final JTextArea dialogue = new JTextArea(3, 30);
    private final JButton next = new JButton("Next");

    private int slide;
    private int lineOnSlide;
    private long turnStart;
    private double turn = 1.0;

    // Stores the currently playing dialogue sound
    private Clip dialogueClip;

    private final Timer pageTimer = new Timer(16, event -> {
        long elapsed = System.nanoTime() - turnStart;
        turn = Math.min(1.0, elapsed / 600_000_000.0);

        if (turn == 1.0) {
            ((Timer) event.getSource()).stop();
            next.setEnabled(true);
        }

        repaint();
    });

    public OpeningStoryPanel(Runnable onFinished, Runnable playTypingSound) {
        super(new BorderLayout());

        setBackground(PAPER);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(12, 16, 12, 16),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(INK, 3),
                        BorderFactory.createEmptyBorder(7, 7, 7, 7)
                )
        ));

        add(new Scene(), BorderLayout.CENTER);

        speaker.setFont(FontManager.bold(24f));
        speaker.setForeground(new Color(98, 69, 121));

        dialogue.setFont(FontManager.regular(26f));
        dialogue.setForeground(INK);
        dialogue.setOpaque(false);
        dialogue.setEditable(false);
        dialogue.setLineWrap(true);
        dialogue.setWrapStyleWord(true);

        JPanel dialogueBox = new JPanel(new BorderLayout(0, 4));
        dialogueBox.setOpaque(false);
        dialogueBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(146, 123, 160), 2),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)
        ));

        dialogueBox.add(speaker, BorderLayout.NORTH);
        dialogueBox.add(dialogue, BorderLayout.CENTER);

        next.setFont(FontManager.bold(next.getFont().getSize2D()));

        next.addActionListener(event -> {
            if (lineOnSlide + 1 < LINES[slide].length) {
                lineOnSlide++;

            } else if (slide == LINES.length - 1) {

                // Stop dialogue sound before leaving
                stopDialogueSound();

                onFinished.run();
                return;

            } else {
                slide++;
                lineOnSlide = 0;
                turn = 0.0;
                turnStart = System.nanoTime();
                next.setEnabled(false);
                pageTimer.start();
            }

            refresh();

            // Play the current speaker's dialogue sound
            playDialogueSound();
        });

        JPanel footer = new JPanel(new BorderLayout(18, 0));
        footer.setBackground(PAPER);
        footer.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));
        footer.add(dialogueBox, BorderLayout.CENTER);
        footer.add(next, BorderLayout.EAST);

        add(footer, BorderLayout.SOUTH);
        reset();

        addHierarchyListener(event -> {
            if ((event.getChangeFlags()
                    & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0) {

                if (isShowing()) {
                    reset();

                    // Play the first narrator dialogue sound
                    playDialogueSound();

                } else {

                    // Stop audio when the panel is hidden
                    stopDialogueSound();
                }
            }
        });
    }

    public void reset() {
        stopDialogueSound();

        pageTimer.stop();
        slide = 0;
        lineOnSlide = 0;
        turn = 1.0;
        next.setEnabled(true);
        refresh();
    }

    public void focusNext() {
        next.requestFocusInWindow();
    }

    private void refresh() {
        String line = LINES[slide][lineOnSlide];
        int separator = line.indexOf(": ");

        speaker.setText(line.substring(0, separator));
        dialogue.setText(line.substring(separator + 2));

        next.setText(slide == LINES.length - 1 ? "Continue" : "Next");
        repaint();
    }

    // ==========================================
    // SPEAKER-SPECIFIC DIALOGUE SOUNDS
    // ==========================================

    private void playDialogueSound() {

        // Prevent overlapping dialogue sounds
        stopDialogueSound();

        String currentSpeaker = speaker.getText();

        // Assign a sound depending on the current speaker
        String filename = switch (currentSpeaker) {
            case "Narrator" -> "narratorBlip.wav";
            case "Main Character" -> "mcDialogue.wav";
            case "Remnis" -> "guardianEntitydialogue.wav";
            case "Cosmic Arbiter" -> "lesserBossesDialogue.wav";
            default -> null;
        };

        if (filename == null) {
            return;
        }

        try {

            // Load audio from the resources folder
            URL resource = OpeningStoryPanel.class.getResource(
                    "/sfx/dialogueBlip/" + filename
            );

            // Fallback if the resource cannot be found
            if (resource == null) {

                File file = new File(
                        "resources/sfx/dialogueBlip",
                        filename
                );

                if (file.isFile()) {
                    resource = file.toURI().toURL();
                }
            }

            // Check whether the sound file exists
            if (resource == null) {
                System.out.println(
                        "Dialogue sound not found: " + filename
                );
                return;
            }

            // Load and play the WAV file
            try (AudioInputStream audioStream =
                         AudioSystem.getAudioInputStream(resource)) {

                dialogueClip = AudioSystem.getClip();
                dialogueClip.open(audioStream);
                dialogueClip.setFramePosition(0);
                dialogueClip.start();
            }

        } catch (Exception e) {

            stopDialogueSound();

            System.out.println(
                    "Failed to play dialogue sound: " + filename
            );

            e.printStackTrace();
        }
    }

    // Stop and release the previous dialogue sound
    private void stopDialogueSound() {

        if (dialogueClip != null) {
            dialogueClip.stop();
            dialogueClip.close();
            dialogueClip = null;
        }
    }

    // ==========================================
    // SLIDESHOW AND PAGE-TURN ANIMATION
    // ==========================================

    private final class Scene extends JPanel {

        private final Image[] scenes = {
                art("cutScenes1.png"),
                art("cutScenes2.png"),
                art("cutScenes4.png"),
                art("cutScenes5.png"),
                art("cutScenes6.png"),
                art("cutScenes7.png")
        };

        private Image art(String filename) {

            URL resource = OpeningStoryPanel.class.getResource(
                    "/assets/cutScenes/" + filename
            );

            if (resource != null) {
                return new ImageIcon(resource).getImage();
            }

            File file = new File(
                    "resources/assets/cutScenes",
                    filename
            );

            return file.isFile()
                    ? new ImageIcon(file.getPath()).getImage()
                    : null;
        }

        @Override
        protected void paintComponent(Graphics graphics) {

            super.paintComponent(graphics);

            Graphics2D g = (Graphics2D) graphics.create();

            int width = getWidth();
            int height = getHeight();

            g.setColor(PAPER);
            g.fillRect(0, 0, width, height);

            int edge = (int) Math.round(
                    width * (1.0 - turn)
            );

            if (turn < 1.0) {
                drawPage(g, slide - 1, 0, edge);
            }

            drawPage(g, slide, edge, width);

            if (turn < 1.0) {
                drawScroll(g, edge, width, height);
            }

            g.dispose();
        }

        private void drawPage(
                Graphics2D source,
                int pageIndex,
                int left,
                int right
        ) {

            Graphics2D g = (Graphics2D) source.create();

            g.clipRect(left, 0, right - left, getHeight());

            double scale = Math.min(
                    getWidth() / 320.0,
                    getHeight() / 150.0
            );

            g.translate(
                    (getWidth() - 320 * scale) / 2,
                    (getHeight() - 150 * scale) / 2
            );

            g.scale(scale, scale);

            if (pageIndex >= 0 && pageIndex < scenes.length) {

                Image illustration = scenes[pageIndex];

                if (illustration != null) {
                    g.drawImage(
                            illustration,
                            0, 0, 320, 150,
                            this
                    );
                }
            }

            g.dispose();
        }

        private void drawScroll(
                Graphics2D g,
                int edge,
                int width,
                int height
        ) {

            int radius = Math.max(8, width / 48);
            int top = 10;
            int bottom = height - 11;

            g.setPaint(new GradientPaint(
                    edge - radius, 0,
                    new Color(165, 139, 107),
                    edge + radius, 0,
                    PAPER
            ));

            g.fillRoundRect(
                    edge - radius,
                    top,
                    2 * radius,
                    bottom - top,
                    radius,
                    radius
            );

            g.setColor(INK);

            g.drawRoundRect(
                    edge - radius,
                    top,
                    2 * radius,
                    bottom - top,
                    radius,
                    radius
            );

            for (int y : new int[]{top, bottom - radius}) {

                g.setColor(PAPER);

                g.fillOval(
                        edge - radius,
                        y,
                        2 * radius,
                        radius
                );

                g.setColor(INK);

                g.drawOval(
                        edge - radius,
                        y,
                        2 * radius,
                        radius
                );

                g.drawArc(
                        edge - radius / 2,
                        y + radius / 4,
                        radius,
                        radius / 2,
                        15,
                        245
                );
            }
        }
    }
}
