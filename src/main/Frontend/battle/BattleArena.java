package Frontend.battle;

import backend.battle.BattleManager.Status;
import backend.model.Boss;
import backend.model.Category;
import backend.model.MainCharacter;
import javax.imageio.ImageIO;
import javax.swing.JPanel;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.concurrent.CompletableFuture;

/** The battlefield uses a fixed drawing grid. HUDs and actors share the same coordinate space. */
final class BattleArena extends JPanel {
    static final Color INK = new Color(18, 24, 45), PANEL = new Color(32, 44, 68),
            MINT = new Color(120, 242, 203), GOLD = new Color(255, 205, 116),
            LILAC = new Color(191, 166, 255), PALE = new Color(235, 243, 244);
    static final Font PIXEL = loadFont();
    enum Motion { STAR, SIGIL, HEAL, PASSIVE, PROOF, STRIKE, FLAME, BURN, SHIELD, EXPIRE }
    private record Cue(Motion motion, boolean heroTarget, int amount, CompletableFuture<Void> done) {}
    private final ArrayDeque<Cue> pending = new ArrayDeque<>();
    private Cue cue;
    private long started;
    private boolean impacted;
    private final Category category;
    private final BufferedImage heroSprite, bossSprite;
    private String heroName = "Traveler", bossName = "Guardian";
    private int heroHP, bossHP, heroMax, bossMax, skill, misses, special, burn, corruption;
    private boolean hasSpecial, initialized, burning, corruptionBoss;

    BattleArena(Category category) throws IOException {
        this.category = category;
        heroSprite = sprite("mainCharacter/firstStageBattle.png");
        bossSprite = category == Category.MATHEMATICS ? sprite("boss/bossMathIntegral.png") : null;
        setOpaque(true);
    }

    private static Font loadFont() {
        try {
            return Font.createFont(Font.TRUETYPE_FONT, Path.of("resources/assets/fonts/PixelifySans-Medium.ttf").toFile());
        } catch (IOException | FontFormatException e) {
            return new Font(Font.MONOSPACED, Font.BOLD, 16);
        }
    }

    private static BufferedImage sprite(String file) throws IOException {
        var path = Path.of("resources/assets", file);
        BufferedImage image = ImageIO.read(path.toFile());
        if (image == null) throw new IOException("Cannot decode " + path);
        // Both exports have a large transparent margin. Trim only fully transparent pixels.
        int left = image.getWidth(), top = image.getHeight(), right = -1, bottom = -1;
        int[] row = new int[image.getWidth()];
        for (int y = 0; y < image.getHeight(); y++) {
            image.getRGB(0, y, row.length, 1, row, 0, row.length);
            for (int x = 0; x < row.length; x++) {
                if ((row[x] >>> 24) != 0) {
                    left = Math.min(left, x); right = Math.max(right, x);
                    top = Math.min(top, y); bottom = y;
                }
            }
        }
        if (right < left) throw new IOException("Sprite is fully transparent: " + path);
        return image.getSubimage(left, top, right - left + 1, bottom - top + 1);
    }

    void prepare(MainCharacter hero, Boss boss) {
        heroName = hero.getName().isBlank() ? "Traveler" : hero.getName();
        bossName = boss.getName();
        heroHP = hero.getCurrentHP(); heroMax = hero.getMaxHP();
        bossHP = boss.getCurrentHP(); bossMax = boss.getMaxHP();
        hasSpecial = boss.isFinalBoss() && category != Category.PROGRAMMING;
        corruptionBoss = boss.isFinalBoss() && category == Category.PROGRAMMING;
        initialized = true;
    }

    void status(Status s) {
        heroHP = s.characterHP(); bossHP = s.bossHP();
        skill = s.skill(); misses = s.misses(); special = s.special();
        hasSpecial = s.hasSpecialMeter(); burn = s.burnTicksLeft(); corruption = s.corruptionTurns();
        burning = burn > 0;
    }

    void ready() { skill = 3; misses = 0; }
    void corruption(int turns) { corruption = turns; }
    void burn(boolean active) { burning = active; burn = -1; }

    CompletableFuture<Void> animate(Motion motion, boolean heroTarget, int amount) {
        var next = new Cue(motion, heroTarget, amount, new CompletableFuture<>());
        if (motion == Motion.BURN) {
            // The backend can deliver several overdue ticks before its final status snapshot.
            heroHP -= amount;
            if (burn > 0) burn--;
        }
        pending.add(next);
        if (cue == null) nextCue();
        return next.done();
    }

    private void nextCue() {
        cue = pending.poll();
        started = System.nanoTime();
        impacted = false;
    }

    void tick() {
        if (cue != null) {
            double t = fraction();
            if (!impacted && t >= .60) {
                impacted = true;
                switch (cue.motion()) {
                    case STAR, STRIKE -> bossHP -= cue.amount();
                    case SIGIL -> heroHP -= cue.amount();
                    case PASSIVE, PROOF -> bossHP += cue.amount();
                    case HEAL -> heroHP += cue.amount();
                    default -> { }
                }
            }
            if (t >= 1) {
                var done = cue.done();
                nextCue();
                done.complete(null);
            }
        }
        repaint();
    }

    void cancel() {
        if (cue != null) cue.done().cancel(false);
        pending.forEach(next -> next.done().cancel(false));
        pending.clear();
        cue = null;
    }

    private double fraction() {
        return Math.min(1, (System.nanoTime() - started) / 950_000_000.0);
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setPaint(new GradientPaint(0, 0, new Color(33, 32, 72), 0, getHeight(), new Color(45, 87, 106)));
        g.fillRect(0, 0, getWidth(), getHeight());
        double scale = Math.min(getWidth() / 840.0, getHeight() / 246.0);
        g.translate((getWidth() - 840 * scale) / 2, (getHeight() - 246 * scale) / 2);
        g.scale(scale, scale);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        for (int i = 0; i < 66; i++) {
            int x = (i * 137 + 31) % 840, y = (i * 67 + i * i) % 193;
            g.setColor(i % 5 == 0 ? LILAC : new Color(122, 146, 179));
            g.fillRect(x, y, 2, 2);
            if (i % 9 == 0) { g.fillRect(x - 2, y, 6, 2); g.fillRect(x, y - 2, 2, 6); }
        }
        g.setColor(new Color(70, 101, 126));
        for (int x = -700; x < 1500; x += 90) g.drawLine(420 + (x - 420) / 6, 149, x, 246);
        for (int y : new int[]{149, 155, 168, 191, 225}) g.drawLine(0, y, 840, y);
        platform(g, 628, 139, 192, LILAC);
        platform(g, 217, 231, 259, MINT);

        double t = cue == null ? 0 : fraction();
        boolean attack = cue != null && switch (cue.motion()) { case STAR, SIGIL, STRIKE -> true; default -> false; };
        double lunge = attack && t < .30 ? Math.sin(Math.PI * t / .30) : 0;
        double recoil = attack && t >= .60 ? Math.sin((t - .60) * Math.PI * 8) * (1 - t) * 27 : 0;
        boolean targetHero = cue != null && cue.heroTarget();
        int hx = 217 + (int)(targetHero ? -recoil : 15 * lunge);
        int bx = 628 + (int)(targetHero ? -15 * lunge : recoil);
        double idle = System.nanoTime() / 420_000_000.0;
        fighter(g, heroSprite, hx, 228 + (int)(Math.sin(idle) * 2), 126);
        fighter(g, bossSprite, bx, 136 + (int)(Math.cos(idle) * 2), 124);
        if (initialized) {
            hud(g, 16, 9, false);
            hud(g, 505, 150, true);
        }
        if (cue != null) drawEffect(g, t, hx, bx, attack);
        g.dispose();
    }

    private void platform(Graphics2D g, int x, int y, int width, Color rim) {
        int half = width / 2;
        Polygon top = new Polygon(new int[]{x-half,x-half+22,x+half-22,x+half,x+half-20,x-half+20},
                new int[]{y-4,y-13,y-13,y-4,y+4,y+4}, 6);
        g.setColor(INK); g.fillPolygon(top);
        g.translate(0, -4); g.setColor(new Color(63, 76, 110)); g.fillPolygon(top);
        g.setColor(rim); g.drawPolygon(top); g.translate(0, 4);
    }

    private void fighter(Graphics2D g, BufferedImage sprite, int x, int base, int h) {
        if (sprite != null) {
            int w = h * sprite.getWidth() / sprite.getHeight();
            g.drawImage(sprite, x-w/2, base-h, w, h, null);
        } else {
            g.setColor(LILAC);
            g.fillPolygon(new int[]{x,x+35,x+23,x,x-23,x-35},
                    new int[]{base-h,base-79,base-24,base,base-24,base-79},6);
            g.setColor(INK); g.fillRect(x-15,base-67,30,7);
            g.setColor(GOLD); g.fillRect(x-4,base-67,8,7);
        }
    }

    private void hud(Graphics2D g, int x, int y, boolean hero) {
        g.translate(x, y);
        Color accent = hero ? MINT : LILAC;
        Polygon plate = new Polygon(new int[]{0,8,309,309,301,0}, new int[]{8,0,0,80,88,88}, 6);
        g.setColor(INK); g.fillPolygon(plate); g.setColor(accent); g.drawPolygon(plate);
        g.fillRect(0, 16, 4, 49);
        int hp = hero ? heroHP : bossHP, max = hero ? heroMax : bossMax;
        g.setFont(PIXEL.deriveFont(17f)); g.setColor(PALE);
        Shape clip = g.getClip(); g.clipRect(13, 1, 175, 23);
        g.drawString(hero ? heroName : bossName, 14, 21); g.setClip(clip);
        String life = hp + "/" + max + " HP";
        g.setFont(PIXEL.deriveFont(14f));
        g.drawString(life, 294-g.getFontMetrics().stringWidth(life),20);
        meter(g, 14, 28, 280, 7, hp, max, hp <= max / 4 ? GOLD : accent);
        if (hero) {
            charge(g, 44, skill == 3 ? "Skill ready" : "Skill charge", skill, 3, MINT);
            g.setColor(burning ? GOLD : PALE);
            String status = burn < 0 ? "Thermal Burn" : "Thermal Burn  /  " + burn + " ticks left";
            g.drawString(burning ? status : "Status  /  Clear", 14, 77);
        } else {
            charge(g, 44, "Recovery passive", misses, 2, LILAC);
            if (hasSpecial) charge(g, 65, special == 5 ? "Special ready" : "Special charge", special, 5, GOLD);
            else {
                g.setColor(corruption > 0 ? GOLD : PALE);
                String passive = corruptionBoss ? "Corruption  /  Dormant" : "Heals after two misses";
                g.drawString(corruption > 0 ? "Corruption  /  " + corruption + " turns" : passive, 14, 78);
            }
        }
        g.translate(-x,-y);
    }

    private void charge(Graphics2D g, int y, String title, int value, int max, Color color) {
        g.setColor(PALE); g.drawString(title + "  " + value + "/" + max, 14, y+10);
        for (int i = 0; i < max; i++) {
            g.setColor(i < value ? color : PANEL.brighter()); g.fillRect(198+i*19,y,15,9);
        }
    }

    private void meter(Graphics2D g, int x, int y, int w, int h, int n, int max, Color color) {
        g.setColor(PANEL.brighter()); g.fillRect(x,y,w,h);
        g.setColor(color); g.fillRect(x,y,w*n/max,h);
        g.setColor(INK); for (int i=1; i<10; i++) g.fillRect(x+w*i/10,y,1,h);
    }

    private void drawEffect(Graphics2D g, double t, int hx, int bx, boolean attack) {
        boolean hero = cue.heroTarget();
        int x = hero ? hx : bx, y = hero ? 148 : 70;
        Color color = switch (cue.motion()) {
            case STAR, HEAL -> MINT;
            case PASSIVE, SHIELD -> LILAC;
            case BURN, FLAME -> new Color(255, 135, 91);
            case EXPIRE -> PALE;
            default -> GOLD;
        };
        g.setColor(color);
        if (attack && t < .60) {
            double travel = Math.max(0, (t - .16) / .44);
            int fromX = hero ? bx : hx, fromY = hero ? 70 : 148;
            int px = fromX + (int)((x-fromX)*travel), py = fromY + (int)((y-fromY)*travel);
            if (hero) {
                g.setFont(new Font(Font.SERIF, Font.BOLD, 35));
                g.drawString(category == Category.MATHEMATICS ? "∫" : "ϟ", px-8, py+10);
                g.drawRect(px-17, py-17, 34, 34);
            } else if (cue.motion() == Motion.STRIKE) {
                for (int i = -1; i <= 1; i++) {
                    int offset = 8 * i;
                    g.fillPolygon(new int[]{px-32,px+12,px-8}, new int[]{py+offset+8,py+offset-4,py+offset+7},3);
                }
            } else {
                for (int i = 3; i >= 0; i--) g.fillRect(px-8*i,py+2*i,8-i,8-i);
                g.fillPolygon(new int[]{px,px+5,px+15,px+5,px,px-5,px-15,px-5},
                        new int[]{py-16,py-5,py,py+5,py+16,py+5,py,py-5},8);
            }
        } else {
            int radius = (int)(12 + 39 * (attack ? (t-.60)/.40 : t));
            for (int i=0; i<8; i++) {
                int dx = (int)(radius * Math.cos(i*Math.PI/4)), dy = (int)(radius * Math.sin(i*Math.PI/4));
                g.fillRect(x+dx-2,y+dy-2,5,5);
                if (cue.motion() == Motion.HEAL || cue.motion() == Motion.PASSIVE || cue.motion() == Motion.PROOF) {
                    g.fillRect(x+dx-5,y+dy,11,2);
                    g.fillRect(x+dx,y+dy-5,2,11);
                }
            }
            String mark = switch (cue.motion()) {
                case HEAL, PASSIVE, PROOF -> "+" + cue.amount();
                case STAR, SIGIL, STRIKE, BURN -> "−" + cue.amount();
                case FLAME -> "BURN";
                case SHIELD -> "SHIELD";
                case EXPIRE -> "CLEAR";
            };
            g.setFont(PIXEL.deriveFont(22f));
            int tx = x-g.getFontMetrics().stringWidth(mark)/2, ty = y-12-(int)(t*16);
            g.setColor(INK); g.drawString(mark,tx+2,ty+2); g.setColor(color); g.drawString(mark,tx,ty);
        }
    }
}
