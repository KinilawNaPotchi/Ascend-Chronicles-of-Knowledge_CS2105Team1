package Frontend.battle;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import static Frontend.battle.BattleArena.IMPACT;

/** Pixel-art projectiles, sampled from the arena clock so smoke can outlive the shot. */
final class HeroProjectile {
    private static final double LAUNCH = .16;
    private static final Color TEAL = new Color(0x268c9d), AMBER = new Color(0xef753b);
    private static final Polygon STAR = new Polygon(new int[]{0, 4, 15, 4, 0, -4, -15, -4},
            new int[]{-15, -4, 0, 4, 15, 4, 0, -4}, 8);
    private static final Polygon COMET = new Polygon(new int[]{24, 3, -27, -17, -48, -17, -29, 3},
            new int[]{0, -12, -15, -6, 0, 6, 14, 11}, 8);

    private HeroProjectile() {}

    static void paint(Graphics2D scene, double t, int hx, int hy, int bx, int by, boolean charged) {
        Graphics2D g = (Graphics2D) scene.create();
        Color light = charged ? BattleArena.GOLD : BattleArena.MINT;
        Color shadow = charged ? AMBER : TEAL;
        double flight = (t - LAUNCH) / (IMPACT - LAUNCH);
        int dx = bx - hx, dy = by - hy;
        double arc = charged ? 12 : 32;

        // Each puff stays at its emission point and drifts upward as the head moves on.
        int emissions = charged ? 24 : 16;
        for (int i = 0; i < emissions; i++) {
            double along = (double) i / emissions;
            double age = (flight - along) / (charged ? .52 : .40);
            if (age < 0 || age >= 1) continue;
            int x = hx + (int) Math.round(dx * along);
            int y = hy + (int) Math.round(dy * along - arc * Math.sin(Math.PI * along)
                    - age * 13 + Math.sin(i * 2.4) * (2 + 7 * age));
            int size = (int) ((charged ? 13 : 8) + 8 * age);
            g.setComposite(AlphaComposite.SrcOver.derive((float) (.78 * (1 - age))));
            g.setColor(shadow);
            g.fillRoundRect(x - size / 2, y - size / 2, size, size, 5, 5);
            g.setColor(light);
            g.fillRect(x, y - size / 2, size / 2, size / 3);
            g.fillRect(x - 3, y + size / 2 + i % 5, 3, 3);
        }
        g.setComposite(AlphaComposite.SrcOver);
        if (t < IMPACT) {
            double along = Math.max(0, flight);
            g.translate(hx + dx * along, hy + dy * along - arc * Math.sin(Math.PI * along));
            g.rotate(Math.atan2(dy - Math.PI * arc * Math.cos(Math.PI * along), dx));
            if (t < LAUNCH) {
                double charge = t / LAUNCH;
                if (charged) {
                    int radius = (int) (34 - 17 * charge);
                    g.setColor(light);
                    g.setStroke(new BasicStroke(2));
                    g.drawOval(-radius, -radius, 2 * radius, 2 * radius);
                }
                double scale = .3 + .7 * charge;
                g.scale(scale, scale);
            }
            Polygon shape = charged ? COMET : STAR;
            g.setColor(shadow);
            g.fillPolygon(shape);
            g.scale(.76, .70);
            g.setColor(light);
            g.fillPolygon(shape);
            g.scale(.70, .52);
            g.setColor(Color.WHITE);
            g.fillPolygon(shape);
        } else if (charged) {
            double burst = (t - IMPACT) / (1 - IMPACT);
            g.translate(bx, by);
            g.setComposite(AlphaComposite.SrcOver.derive((float) (1 - burst)));
            int radius = (int) (10 + 48 * Math.sqrt(burst));
            g.setColor(light);
            g.setStroke(new BasicStroke((float) (1 + 4 * (1 - burst))));
            g.drawOval(-radius, -radius, radius * 2, radius * 2);
            g.setColor(Color.WHITE);
            for (int i = 0; i < 8; i++) {
                g.fillRect(radius + 3, -1, (int) (4 + 16 * (1 - burst)), 3);
                g.rotate(Math.PI / 4);
            }
        }
        g.dispose();
    }
}
