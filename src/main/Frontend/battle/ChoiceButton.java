package Frontend.battle;

import javax.swing.JButton;
import java.awt.*;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A fixed-size hit target. Only the text changes size during rollover. */
final class ChoiceButton extends JButton {
    private static final float HOVER_SCALE = 1.07f;
    private static final long FADE_NANOS = 170_000_000L;
    private static final int SIDE_PAD = 9, VERTICAL_PAD = 3;
    private final List<TextLayout> lines = new ArrayList<>();
    private final String[] paragraphs;
    private final int singleLineWidth;
    private int measuredWidth, measuredHeight;
    private float textHeight, hover;
    private long lastTick;

    ChoiceButton(String key, String text, Runnable submit) {
        super(key.toUpperCase(Locale.ROOT) + ". " + text);
        setFont(BattleArena.BODY_FONT);
        paragraphs = getText().split("\\R", -1);
        var context = getFontMetrics(getFont()).getFontRenderContext();
        singleLineWidth = paragraphs.length == 1
                ? 2 * SIDE_PAD + (int) Math.ceil(new TextLayout(getText(), getFont(), context).getAdvance() * HOVER_SCALE)
                : Integer.MAX_VALUE;
        setForeground(Color.BLACK);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        getAccessibleContext().setAccessibleName(getText());
        addActionListener(e -> submit.run());
    }

    int singleLineWidth() { return singleLineWidth; }

    int heightAtWidth(int width) {
        if (width == measuredWidth) return measuredHeight;
        measuredWidth = width;
        // Wrap once at the largest drawing size, including room for the shadow.
        float available = Math.max(1, (width - 2 * SIDE_PAD) / HOVER_SCALE);
        var context = getFontMetrics(getFont()).getFontRenderContext();
        lines.clear();
        textHeight = 0;
        for (String paragraph : paragraphs) {
            AttributedString text = new AttributedString(paragraph.isEmpty() ? " " : paragraph);
            text.addAttribute(TextAttribute.FONT, getFont());
            var iterator = text.getIterator();
            var wrap = new LineBreakMeasurer(iterator, context);
            while (wrap.getPosition() < iterator.getEndIndex()) {
                TextLayout line = wrap.nextLayout(available);
                lines.add(line);
                textHeight += line.getAscent() + line.getDescent() + line.getLeading();
            }
        }
        measuredHeight = (int) Math.ceil(textHeight * HOVER_SCALE) + 2 * VERTICAL_PAD;
        return measuredHeight;
    }

    void updateHover(long now) {
        float step = lastTick == 0 ? 0 : (float) (now - lastTick) / FADE_NANOS;
        lastTick = now;
        float next = getModel().isRollover() ? Math.min(1, hover + step) : Math.max(0, hover - step);
        if (hover != next) {
            hover = next;
            repaint();
        }
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (isFocusOwner() && !getModel().isRollover()) {
            int mid = getHeight() / 2;
            g.setColor(Color.BLACK);
            g.fillPolygon(new int[]{1, 5, 1}, new int[]{mid - 3, mid, mid + 3}, 3);
        }
        float blend = hover * hover * (3 - 2 * hover);
        float scale = 1 + (HOVER_SCALE - 1) * blend;
        g.translate(getWidth() / 2.0, (getHeight() - textHeight * scale) / 2);
        g.scale(scale, scale);
        int shade = Math.round(255 * blend);
        Color ink = new Color(shade, shade, shade);
        Color shadow = new Color(12, 16, 24, Math.round(235 * blend));
        float baseline = 0;
        for (TextLayout line : lines) {
            baseline += line.getAscent();
            float x = -line.getVisibleAdvance() / 2;
            if (hover > 0) {
                g.setColor(shadow);
                line.draw(g, x + 1.5f, baseline + 2);
            }
            g.setColor(ink);
            line.draw(g, x, baseline);
            baseline += line.getDescent() + line.getLeading();
        }
        g.dispose();
    }
}
