package Frontend.battle;

import backend.model.Category;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.concurrent.TimeUnit;

/** The three pieces share the mirror's outline so they fit together on the final award. */
final class ShardCutscene {
    private static final Polygon MIRROR = new Polygon(new int[]{-26,26,50,50,26,-26,-50,-50},
            new int[]{-64,-64,-40,36,62,62,36,-40}, 8);
    private static final Color RIM = new Color(255, 216, 143);
    private enum Piece {
        MATH(0xbb93ff, -118, -27, new int[]{-26,0,2,-8,-50,-50}, new int[]{-64,-64,-16,4,28,-40}),
        SCIENCE(0x79e9df, 118, -27, new int[]{0,26,50,50,10,-8,2}, new int[]{-64,-64,-40,28,18,4,-16}),
        CODE(0xffb486, 0, 86, new int[]{-50,-8,10,50,50,26,-26,-50}, new int[]{28,4,18,28,36,62,62,36});

        final Color glass;
        final Polygon shape;
        final int dx, dy;

        Piece(int rgb, int dx, int dy, int[] x, int[] y) {
            glass = new Color(rgb);
            shape = new Polygon(x, y, x.length);
            this.dx = dx;
            this.dy = dy;
        }

        void paint(Graphics2D g) {
            g.setPaint(new GradientPaint(-26, -40, Color.WHITE, 22, 42, glass.darker()));
            g.fillPolygon(shape);
            Rectangle bounds = shape.getBounds();
            Graphics2D glint = (Graphics2D) g.create();
            glint.clip(shape);
            glint.setColor(new Color(255, 255, 255, 100));
            glint.setStroke(new BasicStroke(5));
            glint.drawLine(bounds.x, bounds.y + bounds.height, bounds.x + bounds.width, bounds.y);
            glint.dispose();
            g.setColor(glass);
            g.setStroke(new BasicStroke(3));
            g.drawPolygon(shape);
        }
    }

    private final Piece awarded;
    final int collected;

    ShardCutscene(Category category, int collected) {
        this.collected = collected;
        awarded = switch (category) {
            case MATHEMATICS -> Piece.MATH;
            case SCIENCE -> Piece.SCIENCE;
            case PROGRAMMING -> Piece.CODE;
        };
    }

    long revealTime() { return TimeUnit.MILLISECONDS.toNanos(collected == 3 ? 3600 : 2400); }

    String title() { return collected == 3 ? "Mirror restored" : "Memory shard " + collected + " of 3"; }

    void paint(Graphics2D g, int width, int height, long elapsed, BufferedImage hero) {
        double seconds = elapsed / 1e9;
        g.setColor(new Color(13, 13, 36, 225));
        g.fillRect(0, 0, width, height);
        g.translate(width * .5, height * .36);
        double scale = Math.min(width / 565.0, height / 360.0);
        g.scale(scale, scale);
        for (int i = 0; i < 42; i++) {
            int x = (i * 137) % 569 - 284, y = (i * 73) % 231 - 115;
            int alpha = (int) (80 + 50 * Math.sin(seconds * 1.6 + i));
            g.setColor(new Color(205, 219, 255, alpha));
            g.fillRect(x, y, i % 4 == 0 ? 3 : 1, 1);
            if (i % 4 == 0) g.fillRect(x + 1, y - 1, 1, 3);
        }
        if (collected == 3) paintAssembly(g, seconds);
        else paintCollection(g, seconds, hero);
        if (elapsed >= revealTime()) {
            g.setColor(RIM);
            g.setFont(BattleArena.PIXEL.deriveFont(25f));
            String title = title();
            g.drawString(title, -g.getFontMetrics().stringWidth(title) / 2, 91);
        }
    }

    private void paintCollection(Graphics2D g, double seconds, BufferedImage hero) {
        int w = 114 * hero.getWidth() / hero.getHeight();
        g.drawImage(hero, -53 - w / 2, -52, w, 114, null);
        double travel = ease((seconds - .35) / 1.45);
        Graphics2D fragment = (Graphics2D) g.create();
        fragment.translate(94 - 98 * travel, -22 + 29 * travel - 24 * Math.sin(Math.PI * travel) + 2 * Math.sin(seconds * 2));
        fragment.rotate((1 - travel) * .7);
        fragment.scale(.5, .5);
        Rectangle bounds = awarded.shape.getBounds();
        fragment.translate(-bounds.getCenterX(), -bounds.getCenterY());
        awarded.paint(fragment);
        fragment.dispose();
        double burst = (seconds - 1.65) / .75;
        if (burst > 0 && burst < 1) {
            g.setColor(new Color(255, 235, 190, (int)(210 * (1 - burst))));
            for (int i = 0; i < 10; i++) {
                double angle = i * Math.PI / 5;
                int r = (int) (14 + burst * 35);
                g.fillRect(-4 + (int)(r * Math.cos(angle)), 7 + (int)(r * Math.sin(angle)), 3, 3);
            }
        }
    }

    private static void paintAssembly(Graphics2D g, double seconds) {
        double apart = 1 - ease((seconds - .45) / 1.8);
        for (Piece piece : Piece.values()) {
            Graphics2D part = (Graphics2D) g.create();
            part.translate(piece.dx * apart, piece.dy * apart);
            part.rotate(apart * (piece == Piece.SCIENCE ? -.4 : .4));
            piece.paint(part);
            part.dispose();
        }
        double joined = ease((seconds - 2.25) / .85);
        if (joined == 0) return;
        Graphics2D mirror = (Graphics2D) g.create();
        mirror.setComposite(AlphaComposite.SrcOver.derive((float) joined));
        mirror.setPaint(new GradientPaint(-39, -55, new Color(192, 240, 255), 31, 56, new Color(64, 75, 145)));
        mirror.fillPolygon(MIRROR);
        Graphics2D reflection = (Graphics2D) mirror.create();
        reflection.clip(MIRROR);
        int shine = -50 + (int)(14 * Math.sin(seconds));
        reflection.setColor(new Color(239, 253, 255, 145));
        reflection.setStroke(new BasicStroke(13));
        reflection.drawLine(shine, 68, shine + 99, -68);
        reflection.setStroke(new BasicStroke(3));
        reflection.drawLine(shine + 14, 68, shine + 113, -68);
        reflection.dispose();
        mirror.setStroke(new BasicStroke(7));
        mirror.setColor(RIM.darker());
        mirror.drawPolygon(MIRROR);
        mirror.setStroke(new BasicStroke(3));
        mirror.setColor(RIM);
        mirror.drawPolygon(MIRROR);
        mirror.dispose();
    }

    private static double ease(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }
}
