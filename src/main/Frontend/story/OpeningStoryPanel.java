package Frontend.story;

import Frontend.utils.FontManager;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.net.URL;

public final class OpeningStoryPanel extends JPanel {

    private static final Color PAPER = new Color(248, 239, 213);
    private static final Color INK = new Color(57, 43, 55);

    private static final String[][] LINES = {
            {"Narrator: Beyond the boundaries of the known universe existed a being unlike any other."},
            {"Narrator: A mind capable of understanding the very foundations of reality.",
                    "Narrator: To this being, the universe was an open book."},
            {"Narrator: …But such knowledge did not go unnoticed.",
                    "Cosmic Arbiter: No single being should hold the knowledge to reshape existence."},
            {"Narrator: Feeling what this knowledge could bring, the Cosmic Arbiter divided the being’s memories into three fragments."},
            {"Narrator: Each fragment was scattered across a different dimension, entrusted to a guardian."},
            {"Narrator: With their memories shattered, even their identity began to disappear."},
            {"Narrator: And so, their consciousness wandered into a realm between worlds.",
                    "Narrator: Where forgotten memories await."},
            {"Remnis: Ah… you’re finally awake."},
            {"Main Character: I remember a voice. Was it yours?"},
            {"Remnis: Your memories are gone, and even your name has been lost."},
            {"Remnis: Tell me, what should I call you?"}
    };

    private final JLabel speaker = new JLabel();
    private final JTextArea dialogue = new JTextArea(3, 30);
    private final JButton next = new JButton("Next");

    private int slide;
    private int lineOnSlide;
    private long turnStart;
    private double turn = 1.0;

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

        speaker.setFont(FontManager.bold(18f));
        speaker.setForeground(new Color(98, 69, 121));

        dialogue.setFont(FontManager.regular(21f));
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
            playTypingSound.run();
        });

        JPanel footer = new JPanel(new BorderLayout(18, 0));
        footer.setBackground(PAPER);
        footer.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));
        footer.add(dialogueBox, BorderLayout.CENTER);
        footer.add(next, BorderLayout.EAST);

        add(footer, BorderLayout.SOUTH);
        reset();
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
                reset();
                playTypingSound.run();
            }
        });
    }

    public void reset() {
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

    // This class draws the current slide and the parchment page turn.
    private final class Scene extends JPanel {

        // ANDENG: Put the seven slideshow drawings in resources/assets/story/.
        // Use a 960 x 450 canvas and the exact filenames below.
        // Each page stays blank until you add its drawing.
        private final Image[] scenes = {
                art("01-stars.png"),       // Star field
                art("02-knowledge.png"),   // Main character studying the universe
                art("03-arbiter.png"),     // Cosmic Arbiter appears
                art("04-fragments.png"),   // Memories split into three fragments
                art("05-portals.png"),     // Fragments enter the three portals
                art("06-spirit.png"),      // Main character loses physical form
                art("07-realm.png")        // Spirit enters the Consciousness Realm
        };

        // ANDENG: Put both transparent portrait PNGs in the same story folder.
        // Main character faces right. Remnis faces left.
        // The panel automatically enlarges the character who is speaking.
        private final Image hero = art("main-character.png");
        private final Image remnis = art("remnis.png");

        private Image art(String filename) {
            URL resource = OpeningStoryPanel.class.getResource(
                    "/assets/story/" + filename
            );

            if (resource != null) {
                return new ImageIcon(resource).getImage();
            }

            File file = new File("resources/assets/story", filename);
            return file.isFile() ? new ImageIcon(file.getPath()).getImage() : null;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);

            Graphics2D g = (Graphics2D) graphics.create();
            int width = getWidth();
            int height = getHeight();

            g.setColor(PAPER);
            g.fillRect(0, 0, width, height);

            int edge = (int) Math.round(width * (1.0 - turn));

            if (turn < 1.0) {
                drawPage(g, slide - 1, 0, edge);
            }

            drawPage(g, slide, edge, width);

            if (turn < 1.0) {
                drawScroll(g, edge, width, height);
            }

            g.dispose();
        }

        private void drawPage(Graphics2D source, int pageIndex, int left, int right) {
            Graphics2D g = (Graphics2D) source.create();
            g.clipRect(left, 0, right - left, getHeight());

            double scale = Math.min(getWidth() / 320.0, getHeight() / 150.0);
            g.translate(
                    (getWidth() - 320 * scale) / 2,
                    (getHeight() - 150 * scale) / 2
            );
            g.scale(scale, scale);

            if (pageIndex < scenes.length) {
                Image illustration = scenes[pageIndex];
                if (illustration != null) {
                    g.drawImage(illustration, 0, 0, 320, 150, this);
                }
            } else {
                boolean heroSpeaking = LINES[pageIndex][0].startsWith("Main Character: ");
                drawPortrait(g, hero, 72, heroSpeaking);
                drawPortrait(g, remnis, 248, !heroSpeaking);
            }

            g.dispose();
        }

        private void drawScroll(Graphics2D g, int edge, int width, int height) {
            int radius = Math.max(8, width / 48);
            int top = 10;
            int bottom = height - 11;

            g.setPaint(new GradientPaint(
                    edge - radius, 0, new Color(165, 139, 107),
                    edge + radius, 0, PAPER
            ));
            g.fillRoundRect(
                    edge - radius, top, 2 * radius, bottom - top, radius, radius
            );

            g.setColor(INK);
            g.drawRoundRect(
                    edge - radius, top, 2 * radius, bottom - top, radius, radius
            );

            for (int y : new int[]{top, bottom - radius}) {
                g.setColor(PAPER);
                g.fillOval(edge - radius, y, 2 * radius, radius);

                g.setColor(INK);
                g.drawOval(edge - radius, y, 2 * radius, radius);
                g.drawArc(
                        edge - radius / 2, y + radius / 4,
                        radius, radius / 2, 15, 245
                );
            }
        }

        private void drawPortrait(Graphics2D g, Image image, int centerX, boolean speaking) {
            if (image == null) {
                return;
            }

            int width = image.getWidth(this);
            int height = image.getHeight(this);

            if (width <= 0 || height <= 0) {
                return;
            }

            double maxHeight = speaking ? 122.0 : 72.0;
            double maxWidth = speaking ? 135.0 : 80.0;
            double scale = Math.min(maxHeight / height, maxWidth / width);

            int drawWidth = (int) Math.round(width * scale);
            int drawHeight = (int) Math.round(height * scale);

            g.drawImage(
                    image,
                    centerX - drawWidth / 2, 143 - drawHeight,
                    drawWidth, drawHeight,
                    this
            );
        }
    }
}
