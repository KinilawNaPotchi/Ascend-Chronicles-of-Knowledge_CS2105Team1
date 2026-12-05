package Frontend.battle;

import java.awt.*;
import java.awt.font.TextLayout;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** One continuous ending, with the encounter's closing lines timed to the animation. */
final class BattleFinale {
    record Line(String caption, BattleAudio.Speaker speaker) {}

    private static final long LINE_TIME = TimeUnit.MILLISECONDS.toNanos(2400);
    private static final Color EMBER = new Color(255, 112, 107);
    private final boolean victory;
    private final ShardCutscene shard;
    private final List<Line> dialogue;
    private final long[] lineEnds;
    private final long started;

    BattleFinale(boolean victory, ShardCutscene shard, List<Line> dialogue, long started) {
        this.victory = victory;
        this.shard = shard;
        this.dialogue = List.copyOf(dialogue);
        this.started = started;
        lineEnds = new long[dialogue.size()];
        long end = shard == null ? 0 : shard.dialogueStart();
        for (int i = 0; i < lineEnds.length; i++) {
            long readingTime = TimeUnit.MILLISECONDS.toNanos(950L + dialogue.get(i).caption().length() * 55L);
            end += shard == null ? LINE_TIME : Math.max(LINE_TIME, readingTime);
            lineEnds[i] = end;
        }
    }

    String title() {
        if (shard != null) return shard.title();
        return victory ? "VICTORY" : "DEFEAT";
    }

    boolean hasShard() { return shard != null; }

    Line dialogueAt(long now) {
        long elapsed = now - started;
        if (shard != null && elapsed < shard.dialogueStart()) return null;
        for (int i = 0; i < lineEnds.length; i++) {
            if (elapsed < lineEnds[i]) return dialogue.get(i);
        }
        return null;
    }

    boolean finished(long now) {
        if (lineEnds.length > 0) return now - started >= lineEnds[lineEnds.length - 1];
        return now - started >= (shard == null ? LINE_TIME : shard.dialogueStart() + LINE_TIME);
    }

    void paint(Graphics graphics, int width, int height, long now, BufferedImage hero) {
        Graphics2D g = (Graphics2D) graphics.create();
        if (shard != null) {
            shard.paint(g, width, height, now - started, hero);
            g.dispose();
            return;
        }
        double seconds = Math.max(0, (now - started) / 1e9);
        double enter = Math.min(1, seconds / .43);
        Color accent = victory ? BattleArena.GOLD : EMBER;
        g.setColor(new Color(12, 14, 33, (int)(162 * enter)));
        g.fillRect(0, 0, width, height);
        double scale = Math.min(width / 640.0, height / 380.0);
        g.translate(width / 2.0, height * .39);
        g.scale(scale, scale);
        if (victory) drawStarburst(g, seconds);
        else drawFallingShards(g, seconds);

        double settle = (1-enter)*(1-enter);
        double offsetX = victory ? 0 : Math.sin(enter * Math.PI * 5) * 12 * settle;
        g.translate(offsetX, (victory ? 26 : -34) * settle);
        double zoom = victory ? 1 - .30 * settle : 1 + .22 * settle;
        g.scale(zoom, zoom);
        g.setColor(accent);
        if (victory) {
            g.fillPolygon(new int[]{-19,-9,0,9,19,15,-15}, new int[]{-71,-63,-77,-63,-71,-54,-54}, 7);
            g.fillRect(-15,-51,30,3);
        } else {
            g.fillPolygon(new int[]{-19,-3,0,-7,-2,-12},new int[]{-77,-69,-63,-63,-56,-60},6);
            g.fillPolygon(new int[]{4,19,14,2,8,2},new int[]{-67,-77,-60,-51,-61,-61},6);
        }
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        TextLayout title = new TextLayout(title(), BattleArena.PIXEL.deriveFont(106f), g.getFontRenderContext());
        Rectangle2D ink = title.getBounds();
        float x = (float)-ink.getCenterX(), y = (float)-ink.getCenterY();
        g.setColor(BattleArena.INK); title.draw(g, x+3, y+7);
        g.setColor(accent); title.draw(g, x, y+3);
        g.setColor(victory ? new Color(255, 247, 200) : new Color(255, 219, 211));
        title.draw(g, x, y);
        int line = (int)(140 * enter);
        g.setColor(accent);
        g.fillRect(-line-13, 49, line, 2);
        g.fillRect(13, 49, line, 2);
        g.fillRect(-3, 47, 6, 6);
        g.dispose();
    }

    private static void drawStarburst(Graphics2D g, double seconds) {
        for (int i=0; i<30; i++) {
            double phase = (seconds * .61 + (i%5)*.16) % 1;
            double angle = i * Math.PI * 2 / 30;
            int x = (int)(Math.cos(angle)*(84 + 215*phase));
            int y = (int)(Math.sin(angle)*(46 + 99*phase));
            int arm = 2 + (int)(4*Math.sin(Math.PI*phase));
            g.setColor(i%3==0 ? BattleArena.MINT : BattleArena.GOLD);
            g.fillRect(x-arm,y-1,2*arm+1,3);
            g.fillRect(x-1,y-arm,3,2*arm+1);
        }
    }

    private static void drawFallingShards(Graphics2D g, double seconds) {
        for (int i=0; i<32; i++) {
            double phase = (seconds * .48 + i*.37) % 1;
            int x = (i*97)%610 - 305 + (int)(phase*14);
            int y = -145 + (int)(phase*phase*320);
            g.setColor(i%3==0 ? EMBER : new Color(167, 67, 86));
            g.fillRect(x,y,3,8);
            g.fillRect(x-2,y+5,3,6);
        }
    }
}
