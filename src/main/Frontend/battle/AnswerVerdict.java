package Frontend.battle;

import javax.swing.JLabel;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.TextLayout;
import java.awt.geom.Rectangle2D;

/** Centers the visible letters on the question stone, including when the window is narrow. */
final class AnswerVerdict extends JLabel {
    AnswerVerdict() {
        setFont(BattleArena.BODY_FONT.deriveFont(BattleArena.BODY_FONT.getSize2D() * 4));
    }

    @Override protected void paintComponent(Graphics graphics) {
        if (getText().isEmpty() || getWidth() <= 0 || getHeight() <= 0) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        TextLayout text = new TextLayout(getText(), getFont(), g.getFontRenderContext());
        Rectangle2D ink = text.getBounds();
        double scale = Math.min(1, Math.min(getWidth() / ink.getWidth(), getHeight() / ink.getHeight()));
        g.translate(getWidth() / 2.0, getHeight() / 2.0);
        g.scale(scale, scale);
        g.setColor(getForeground());
        text.draw(g, (float) -ink.getCenterX(), (float) -ink.getCenterY());
        g.dispose();
    }
}
