package Frontend.battle;

import Frontend.utils.PngArtwork;
import backend.model.Category;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

/** The three pieces share the mirror's outline so they fit together on the final award. */
final class ShardCutscene {
    private static final BufferedImage MIRROR = loadShard("completeShards.png");
    private static final Color RIM = new Color(255, 216, 143);
    private static final int MIRROR_SIZE = 150;

    private enum Piece {
        MATH("mathShards.png", 118, -27),
        SCIENCE("scienceShards.png", -118, -27),
        CODE("programmingShards.png", 0, 86);

        final BufferedImage image;
        final int dx, dy;

        Piece(String filename, int dx, int dy) {
            image = loadShard(filename);
            this.dx = dx;
            this.dy = dy;
        }
    }

    private static BufferedImage loadShard(String filename) {
        return PngArtwork.load("/assets/shards/" + filename, 400);
    }

    private final Piece awarded;
    private final BufferedImage originalHero;
    private final BufferedImage evolvedHero;
    private final int newLevel;
    final int collected;

    ShardCutscene(Category category, int collected, int startingLevel, int newLevel) throws IOException {
        this.collected = collected;
        boolean levelsUp = newLevel > startingLevel;
        originalHero = levelsUp ? BattleArena.loadHeroSprite(startingLevel, false) : null;
        evolvedHero = levelsUp ? BattleArena.loadHeroSprite(newLevel, false) : null;
        this.newLevel = newLevel;
        awarded = switch (category) {
            case MATHEMATICS -> Piece.MATH;
            case SCIENCE -> Piece.SCIENCE;
            case PROGRAMMING -> Piece.CODE;
        };
    }

    long revealTime() { return TimeUnit.MILLISECONDS.toNanos(collected == 3 ? 3600 : 2400); }

    private long transformationStart() { return revealTime() + TimeUnit.MILLISECONDS.toNanos(900); }

    long dialogueStart() {
        return evolvedHero == null ? revealTime() : transformationStart() + TimeUnit.MILLISECONDS.toNanos(3000);
    }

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
        if (evolvedHero != null && elapsed >= transformationStart()) {
            paintTransformation(g, (elapsed - transformationStart()) / 1e9);
            return;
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

    private void paintTransformation(Graphics2D g, double seconds) {
        int height = 136, top = -height / 2;
        int oldWidth = height * originalHero.getWidth() / originalHero.getHeight();
        int newWidth = height * evolvedHero.getWidth() / evolvedHero.getHeight();
        int halfWidth = Math.max(oldWidth, newWidth) / 2 + 8;
        double progress = ease((seconds - .45) / 1.4);
        int edge = top + (int)Math.round(height * (1 - progress));
        // The rising band reveals the new form from the feet up.
        Graphics2D above = (Graphics2D) g.create();
        above.clipRect(-halfWidth, top, 2 * halfWidth, edge - top);
        above.drawImage(originalHero, -oldWidth / 2, top, oldWidth, height, null);
        above.dispose();
        Graphics2D below = (Graphics2D) g.create();
        below.clipRect(-halfWidth, edge, 2 * halfWidth, top + height - edge);
        below.drawImage(evolvedHero, -newWidth / 2, top, newWidth, height, null);
        below.dispose();

        if (progress > 0 && progress < 1) {
            g.setColor(new Color(255, 216, 143, 70));
            g.fillOval(-halfWidth, edge - 5, 2 * halfWidth, 10);
            g.setColor(RIM);
            g.fillOval(-halfWidth, edge - 1, 2 * halfWidth, 3);
        }
        if (progress == 1) {
            g.setColor(RIM);
            g.setFont(BattleArena.PIXEL.deriveFont(25f));
            String caption = "Level " + newLevel;
            g.drawString(caption, -g.getFontMetrics().stringWidth(caption) / 2, 91);
        }
    }

    private void paintCollection(Graphics2D g, double seconds, BufferedImage hero) {
        int w = 114 * hero.getWidth() / hero.getHeight();
        g.drawImage(hero, -53 - w / 2, -52, w, 114, null);
        double travel = ease((seconds - .35) / 1.45);
        Graphics2D fragment = (Graphics2D) g.create();
        fragment.translate(94 - 98 * travel, -22 + 29 * travel - 24 * Math.sin(Math.PI * travel) + 2 * Math.sin(seconds * 2));
        fragment.rotate((1 - travel) * .7);
        fragment.drawImage(awarded.image, -50, -50, 100, 100, null);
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
        double joined = ease((seconds - 2.25) / .85);
        int origin = -MIRROR_SIZE / 2;
        if (joined < 1) {
            for (Piece piece : Piece.values()) {
                Graphics2D part = (Graphics2D) g.create();
                part.setComposite(AlphaComposite.SrcOver.derive((float) (1 - joined)));
                part.translate(piece.dx * apart, piece.dy * apart);
                part.rotate(apart * (piece == Piece.SCIENCE ? -.4 : .4));
                // The transparent canvases align the pieces when their origins meet.
                part.drawImage(piece.image, origin, origin, MIRROR_SIZE, MIRROR_SIZE, null);
                part.dispose();
            }
        }
        if (joined == 0) return;
        Graphics2D mirror = (Graphics2D) g.create();
        mirror.setComposite(AlphaComposite.SrcOver.derive((float) joined));
        mirror.drawImage(MIRROR, origin, origin, MIRROR_SIZE, MIRROR_SIZE, null);
        mirror.dispose();
    }

    private static double ease(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }
}
