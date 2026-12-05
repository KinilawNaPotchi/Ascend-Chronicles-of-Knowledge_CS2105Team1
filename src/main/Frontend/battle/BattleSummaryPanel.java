package Frontend.battle;

import backend.battle.MatchSummary;
import backend.battle.QuestionDifficulty;

import javax.swing.*;
import javax.swing.plaf.basic.BasicLabelUI;
import java.awt.*;
import java.time.Duration;

final class BattleSummaryPanel extends JPanel {
    private static final double CARD_SCALE = 2.0;
    private static final int OUTER_MARGIN = 16;
    private static final BasicLabelUI RESULT_TEXT = new BasicLabelUI() {
        @Override protected void paintEnabledText(JLabel label, Graphics g, String text, int x, int y) {
            g.setColor(new Color(15, 10, 22));
            g.drawString(text, x + 1, y + 1);
            super.paintEnabledText(label, g, text, x, y);
        }
    };
    private final Color accent;
    private final Color atmosphere;
    private final Color glassTint;
    private final JButton primaryAction;
    private final JPanel card = new JPanel() {
        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            paintFrame(graphics, getWidth(), getHeight());
        }
    };

    BattleSummaryPanel(String bossName, int bossTier, MatchSummary summary, Runnable nextLevel, Runnable returnToMenu) {
        super(null);
        setOpaque(false);
        boolean won = summary.victory();
        accent = won ? BattleArena.GOLD : new Color(255, 139, 128);
        Color detail = won ? new Color(255, 232, 184) : new Color(255, 202, 192);
        atmosphere = won ? new Color(248, 172, 59, 46) : new Color(226, 57, 65, 48);
        glassTint = won ? new Color(48, 32, 25, 192) : new Color(52, 22, 36, 192);
        card.setOpaque(false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(14, 28, 14, 28));

        card.add(line(label("Match summary", 32, detail), label(bossName, 32, detail)));
        JLabel title = label(won ? "VICTORY" : "DEFEAT", 84, accent);
        title.setIcon(new Shard(won, accent, detail));
        title.setIconTextGap(14);
        card.add(title);
        card.add(gap(8));

        JPanel totals = new JPanel(new GridLayout(1, 2, 24, 0));
        totals.setOpaque(false);
        totals.setAlignmentX(LEFT_ALIGNMENT);
        totals.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, new Color(255, 255, 255, 72)));
        totals.add(metric("Match time", formatTime(summary.elapsed()), detail));
        totals.add(metric("Questions answered", Integer.toString(summary.totalAnswered()), detail));
        card.add(totals);
        card.add(gap(10));
        card.add(line(label("Difficulty", 38, detail), label("Correct / answered", 38, detail)));
        for (QuestionDifficulty difficulty : QuestionDifficulty.forBoss(bossTier)) {
            var score = summary.scores().get(difficulty);
            JLabel count = label(score.correct() + " / " + score.answered(), 46, accent);
            card.add(line(label(difficulty.label(), 46, detail), count));
        }
        card.add(gap(14));

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        footer.setOpaque(false);
        footer.setAlignmentX(LEFT_ALIGNMENT);
        JButton mainMenu = actionButton("Main Menu", returnToMenu, won);
        if (nextLevel != null) {
            primaryAction = actionButton("Next Level", nextLevel, won);
            footer.add(primaryAction);
        } else {
            primaryAction = mainMenu;
        }
        footer.add(mainMenu);
        card.add(footer);
        add(card);
    }

    private JButton actionButton(String text, Runnable action, boolean won) {
        JButton button = new JButton(text);
        button.setFont(BattleArena.PIXEL.deriveFont(32f));
        button.setForeground(accent);
        button.setBackground(won ? new Color(56, 43, 27) : new Color(56, 29, 39));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(accent),
                BorderFactory.createEmptyBorder(4, 16, 4, 16)));
        button.addActionListener(e -> action.run());
        return button;
    }

    @Override public void doLayout() {
        Dimension base = card.getPreferredSize();
        int availableWidth = Math.max(0, getWidth() - 2 * OUTER_MARGIN);
        int availableHeight = Math.max(0, getHeight() - 2 * OUTER_MARGIN);
        double scale = Math.min(CARD_SCALE,
                Math.min((double) availableWidth / base.width, (double) availableHeight / base.height));
        int width = (int) Math.round(base.width * scale);
        int height = (int) Math.round(base.height * scale);
        card.setBounds((getWidth() - width) / 2, (getHeight() - height) / 2, width, height);
    }

    private static Box.Filler gap(int height) {
        Dimension preferred = new Dimension(0, height);
        return new Box.Filler(new Dimension(), preferred, preferred);
    }

    private static JPanel line(JComponent left, JComponent right) {
        JPanel line = new JPanel(new BorderLayout(24, 0));
        line.setOpaque(false);
        line.setAlignmentX(LEFT_ALIGNMENT);
        line.add(left, BorderLayout.WEST);
        line.add(right, BorderLayout.EAST);
        return line;
    }

    private JPanel metric(String caption, String value, Color detail) {
        JPanel metric = new JPanel();
        metric.setOpaque(false);
        metric.setLayout(new BoxLayout(metric, BoxLayout.Y_AXIS));
        metric.setBorder(BorderFactory.createEmptyBorder(4, 2, 4, 2));
        metric.add(label(caption, 30, detail));
        metric.add(label(value, 46, accent));
        return metric;
    }

    private static JLabel label(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setUI(RESULT_TEXT);
        label.setFont(BattleArena.PIXEL.deriveFont((float) size));
        label.setForeground(color);
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    /** A faceted shard on victory; the same shard splits into two pieces on defeat. */
    private record Shard(boolean whole, Color accent, Color light) implements Icon {
        public int getIconWidth() { return 39; }
        public int getIconHeight() { return 42; }

        public void paintIcon(Component c, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.translate(x, y);
            g.scale(2, 2);
            g.setColor(light);
            g.fillPolygon(new int[]{9, 3, 5, 9, 8, 10}, new int[]{1, 8, 13, 18, 12, 9}, 6);
            if (!whole) g.translate(2, 2);
            g.setColor(accent);
            g.fillPolygon(new int[]{9, 15, 13, 9, 8, 10}, new int[]{1, 8, 13, 18, 12, 9}, 6);
            g.setColor(accent.darker());
            g.fillPolygon(new int[]{15, 13, 9, 11}, new int[]{8, 13, 18, 11}, 4);
            g.dispose();
        }
    }

    private static String formatTime(Duration time) {
        if (time.toHours() > 0) {
            return "%d:%02d:%02d".formatted(time.toHours(), time.toMinutesPart(), time.toSecondsPart());
        }
        return "%d:%02d".formatted(time.toMinutes(), time.toSecondsPart());
    }

    void focusPrimaryAction() {
        JRootPane root = getRootPane();
        if (root != null) root.setDefaultButton(primaryAction);
        primaryAction.requestFocusInWindow();
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setPaint(new GradientPaint(0, 0, atmosphere, getWidth(), getHeight(), new Color(16, 12, 26, 28)));
        g.fillRect(0, 0, getWidth(), getHeight());
        g.dispose();
    }

    private void paintFrame(Graphics graphics, int width, int height) {
        Graphics2D g = (Graphics2D) graphics.create();
        int w = width - 1, h = height - 1, cut = 12;
        Polygon rim = new Polygon(new int[]{cut, w-cut, w, w, w-cut, cut, 0, 0},
                new int[]{0, 0, cut, h-cut, h, h, h-cut, cut}, 8);
        g.setPaint(new GradientPaint(0, 0, glassTint,
                w, h, new Color(16, 14, 26, 182)));
        g.fillPolygon(rim);
        g.setColor(accent);
        g.drawPolygon(rim);
        // Short edge inlays leave the center of the frame open to the star field.
        g.fillRect(cut + 4, 3, 40, 2);
        g.fillRect(w - cut - 44, h - 4, 40, 2);
        g.fillRect(3, cut + 4, 2, 16);
        g.fillRect(w - 4, h - cut - 20, 2, 16);
        g.dispose();
    }
}
