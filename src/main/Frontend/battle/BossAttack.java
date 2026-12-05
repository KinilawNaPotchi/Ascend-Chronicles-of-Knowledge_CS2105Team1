package Frontend.battle;

import backend.model.Boss;
import java.awt.*;
import java.awt.geom.Path2D;
import static Frontend.battle.BattleArena.IMPACT;

/** The two early guardians in a dimension share a shot. Each final guardian has its own. */
enum BossAttack {
    PRISM(0x8871f0, 0xffe399), ARC(0x008da6, 0xafffff), PACKET(0x108868, 0xb0ffb3),
    INFINITY(0xac69ef, 0xffe1ff), PLASMA(0xe65634, 0xffec81), GLITCH(0xc543aa, 0x91ffef);

    final Color edge, light;
    private static final Polygon DIAMOND = new Polygon(new int[]{-15, 0, 15, 0}, new int[]{0, -13, 0, 13}, 4);
    private static final Polygon LIGHTNING = new Polygon(new int[]{-23,-4,-8,21,3,7},
            new int[]{4,-9,-2,-5,9,2}, 6);

    BossAttack(int edge, int light) {
        this.edge = new Color(edge);
        this.light = new Color(light);
    }

    static BossAttack forBoss(Boss boss) {
        return switch (boss.getCategory()) {
            case MATHEMATICS -> boss.isFinalBoss() ? INFINITY : PRISM;
            case SCIENCE -> boss.isFinalBoss() ? PLASMA : ARC;
            case PROGRAMMING -> boss.isFinalBoss() ? GLITCH : PACKET;
        };
    }

    void paint(Graphics2D scene, double t, int bx, int by, int hx, int hy) {
        Graphics2D g = (Graphics2D) scene.create();
        g.setStroke(new BasicStroke(2));
        double flight = (t - .14) / (IMPACT - .14);
        for (int i = 5; i >= 0; i--) {
            double p = flight - i * .043;
            if (p > 1 || (p < 0 && i > 0)) continue;
            p = Math.max(0, p);
            double arc = Math.sin(Math.PI * p);
            double offset = switch (this) {
                case PRISM -> -26 * arc;
                case ARC -> 10 * Math.sin(6 * Math.PI * p) * arc;
                case PACKET -> 8 * Math.signum(Math.sin(4 * Math.PI * p)) * arc;
                case INFINITY -> 24 * Math.sin(2 * Math.PI * p);
                case PLASMA -> -44 * arc;
                case GLITCH -> 18 * Math.sin(8 * Math.PI * p) * arc;
            };
            Graphics2D shot = (Graphics2D) g.create();
            shot.translate(bx + (hx - bx) * p, by + (hy - by) * p + offset);
            double size = (1 - i * .14) * (t < .14 ? .35 + .65 * t / .14 : 1);
            shot.scale(size, size);
            shot.setComposite(AlphaComposite.SrcOver.derive(i == 0 ? 1f : (6 - i) * .095f));
            glyph(shot, t);
            shot.dispose();
        }
        if (t >= IMPACT) {
            double burst = (t - IMPACT) / (1 - IMPACT);
            g.translate(hx, hy);
            g.setComposite(AlphaComposite.SrcOver.derive((float) (1 - burst)));
            int radius = (int) (8 + 32 * Math.sqrt(burst));
            for (int i = 0; i < 6; i++) {
                Graphics2D shard = (Graphics2D) g.create();
                shard.rotate(i * Math.PI / 3);
                shard.translate(radius, 0);
                shard.scale(.55 - .25 * burst, .43);
                glyph(shard, t);
                shard.dispose();
            }
        }
        g.dispose();
    }

    private void glyph(Graphics2D g, double t) {
        g.setColor(edge);
        switch (this) {
            case PRISM -> {
                g.rotate(t * 8);
                g.fillPolygon(DIAMOND);
                g.setColor(light);
                g.drawPolygon(DIAMOND);
                g.drawLine(-13, 0, 13, 0);
                g.drawLine(0, -11, 0, 11);
            }
            case ARC -> {
                g.fillPolygon(LIGHTNING);
                g.setColor(light);
                g.drawPolygon(LIGHTNING);
                g.drawLine(-12, 1, 8, -2);
            }
            case PACKET -> {
                g.fillRect(-15, -10, 30, 20);
                g.setColor(light);
                g.drawRect(-15, -10, 30, 20);
                g.drawLine(-9, -4, -4, 0);
                g.drawLine(-4, 0, -9, 4);
                g.fillRect(0, 3, 8, 2);
            }
            case INFINITY -> {
                g.rotate(.35 * Math.sin(t * 10));
                Path2D loop = new Path2D.Double();
                loop.moveTo(0, 0);
                loop.curveTo(-29, -34, -29, 34, 0, 0);
                loop.curveTo(29, -34, 29, 34, 0, 0);
                g.setStroke(new BasicStroke(8));
                g.draw(loop);
                g.setColor(light);
                g.setStroke(new BasicStroke(3));
                g.draw(loop);
            }
            case PLASMA -> {
                g.fillOval(-16, -16, 32, 32);
                g.rotate(t * 10);
                g.setColor(light);
                g.fillOval(-9, -9, 18, 18);
                for (int i = 0; i < 3; i++) {
                    g.drawArc(-23, -21, 46, 42, 10, 68);
                    g.rotate(2 * Math.PI / 3);
                }
                g.setColor(Color.WHITE);
                g.fillRect(-4, -4, 8, 8);
            }
            case GLITCH -> {
                for (int i = -2; i <= 2; i++) {
                    int x = (int) (5 * Math.sin(t * 29 + i)) + Math.abs(i) * 5;
                    int width = 35 - Math.abs(i) * 7;
                    g.setColor(edge);
                    g.fillRect(x - 20, i * 5, width, 4);
                    g.setColor(light);
                    g.fillRect(x - 22, i * 5 - 1, 7, 3);
                }
            }
        }
    }
}
