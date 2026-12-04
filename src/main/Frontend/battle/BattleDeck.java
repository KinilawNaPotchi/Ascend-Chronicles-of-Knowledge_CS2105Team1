package Frontend.battle;

import javax.swing.JPanel;
import java.awt.Dimension;

/** Two adjoining command panels across the bottom of the arena. */
final class BattleDeck extends JPanel {
    private static final long SLIDE_NANOS = 420_000_000L;
    private final BattleTextPanel question;
    private final BattleTextPanel choices;
    private long slideStarted;
    private double slideRemaining;

    BattleDeck(BattleTextPanel question, BattleTextPanel choices) {
        super(null);
        this.question = question;
        this.choices = choices;
        setOpaque(false);
        add(question);
        add(choices);
    }

    void slideIn(long now) {
        slideStarted = now;
        slideRemaining = 1;
        doLayout();
        repaint();
    }

    void tick(long now) {
        if (slideRemaining == 0) return;
        double remaining = Math.max(0, 1 - (double) (now - slideStarted) / SLIDE_NANOS);
        slideRemaining = remaining * remaining;
        doLayout();
        repaint();
    }

    @Override public Dimension getPreferredSize() {
        if (getParent() == null) return super.getPreferredSize();
        return new Dimension(getParent().getWidth(), heightForArena(getParent().getHeight()));
    }

    static int heightForArena(int height) {
        // Leave room for the timer and two rows of choices when the window is short.
        return (int) Math.round(Math.min(height * .44, Math.max(164, height * .29)));
    }

    double faceTopAtRest() { return getHeight() * .02; }

    @Override public void doLayout() {
        double height = getHeight() * .94;
        double left = getWidth() * .015;
        double seam = Math.max(3, getWidth() * .005);
        double panelWidth = getWidth() - 2 * left - seam;
        double questionWidth = panelWidth * .65;
        // Start partway down so the question can be read from the first frame.
        int slideOffset = (int) Math.round(height * 0.28 * slideRemaining);
        double top = faceTopAtRest() + slideOffset;
        question.placeFace(left, top, questionWidth, height);
        choices.placeFace(left + questionWidth + seam, top, panelWidth - questionWidth, height);
    }

    // The transparent margins of the exported images can overlap.
    @Override public boolean isOptimizedDrawingEnabled() { return false; }
}
