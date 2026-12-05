package Frontend.battle;

import java.awt.*;
import static Frontend.battle.BattleArena.IMPACT;

/** Backdrop particles stay behind the fighters. Ability effects are anchored to the affected fighter. */
final class FinalBossEffects {
    private static final double TURN = Math.PI * 2;

    private FinalBossEffects() {}

    static void atmosphere(Graphics2D scene, BossAttack attack, double width, double height,
                           double seconds, double intensity) {
        Graphics2D g = (Graphics2D) scene.create();
        g.setColor(attack.light);
        g.setComposite(AlphaComposite.SrcOver.derive((float) (.22 + .28 * intensity)));
        int count = 16 + (int) (16 * intensity);
        for (int i = 0; i < count; i++) {
            double phase = (seconds * (.05 + (i % 3) * .014) + i * .38197) % 1;
            int x = (int) ((i * .61803 % 1) * width);
            int y = (int) (height * phase);
            switch (attack) {
                case INFINITY -> {
                    x += (int) (16 * Math.sin(phase * TURN));
                    int r = 2 + i % 4;
                    g.drawLine(x-r, y, x, y-r);
                    g.drawLine(x, y-r, x+r, y);
                    g.drawLine(x+r, y, x, y+r);
                    g.drawLine(x, y+r, x-r, y);
                }
                case PLASMA -> {
                    x += (int) (12 * Math.sin(phase * TURN + i));
                    int rise = (int) height - y;
                    g.fillRect(x, rise, 2 + i % 3, 4 + i % 7);
                }
                case GLITCH -> {
                    g.fillRect(x, y, 6 + i % 12, 2);
                    g.fillRect(x + 4, y + 4, 2, 2);
                }
                default -> throw new IllegalArgumentException("Expected a final guardian");
            }
        }
        g.dispose();
    }

    static void proof(Graphics2D scene, double t, int x, int y) {
        Graphics2D g = (Graphics2D) scene.create();
        g.translate(x, y);
        g.rotate(t * 1.2);
        int r = (int) (14 + 52 * Math.abs(1 - t / IMPACT));
        g.setComposite(AlphaComposite.SrcOver.derive((float) Math.sin(Math.PI * t)));
        for (int ring = 0; ring < 2; ring++) {
            g.setColor(ring == 0 ? BossAttack.INFINITY.light : BattleArena.MINT);
            g.setStroke(new BasicStroke(2));
            g.drawRect(-r, -r, r * 2, r * 2);
            for (int i = 0; i < 4; i++) {
                g.fillRect(r-4, r-1, 9, 3);
                g.fillRect(r-1, r-4, 3, 9);
                g.rotate(Math.PI / 2);
            }
            g.rotate(Math.PI / 4);
        }
        g.dispose();
    }

    static void thermalWave(Graphics2D scene, double t, int bx, int by, int hx, int hy) {
        Graphics2D g = (Graphics2D) scene.create();
        for (int i = 8; i >= 0; i--) {
            double p = (t - .026 * i) / IMPACT;
            if (p < 0 || p > 1) continue;
            int x = (int) (bx + (hx - bx) * p);
            int y = (int) (by + (hy - by) * p - 32 * Math.sin(Math.PI * p));
            int r = 15 - i;
            int spread = (int) (16 * Math.sin(Math.PI * p * 4));
            for (int side = -1; side <= 1; side += 2) {
                int cy = y + side * spread;
                g.setColor(BossAttack.PLASMA.edge);
                g.fillOval(x-r, cy-r, 2*r, 2*r);
                g.setColor(BossAttack.PLASMA.light);
                g.fillOval(x-r/2, cy-r/2, r, r);
            }
        }
        g.dispose();
    }

    static void embers(Graphics2D g, int x, int y, double seconds) {
        for (int i = 0; i < 10; i++) {
            double rise = (seconds * .65 + i * .37) % 1;
            int px = x + (i * 13 % 61) - 30 + (int) (4 * Math.sin(rise * TURN));
            int py = y + 45 - (int) (rise * 91);
            g.setColor(BossAttack.PLASMA.edge);
            g.fillRect(px, py, 5, 8);
            g.setColor(BossAttack.PLASMA.light);
            g.fillRect(px + 1, py + 4, 3, 3);
        }
    }

    static void firewall(Graphics2D scene, int x, int y, int width, int height, double phase) {
        Graphics2D g = (Graphics2D) scene.create();
        g.translate(x, y);
        g.scale(width / 100.0, height / 100.0);
        g.rotate(phase);
        g.setStroke(new BasicStroke(2));
        for (int i = 0; i < 6; i++) {
            g.setColor(BossAttack.GLITCH.light);
            g.drawArc(-52, -52, 104, 104, 4, 42);
            g.setColor(BossAttack.GLITCH.edge);
            g.fillRect(48, -7, 7, 4);
            g.rotate(TURN / 6);
        }
        g.dispose();
    }
}
