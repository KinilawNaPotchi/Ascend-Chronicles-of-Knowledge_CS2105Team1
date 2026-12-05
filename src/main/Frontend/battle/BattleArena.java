package Frontend.battle;

import Frontend.utils.BossArtwork;
import backend.battle.BattleManager.Status;
import backend.model.Boss;
import backend.model.MainCharacter;
import javax.imageio.ImageIO;
import javax.swing.JPanel;
import java.awt.*;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.AttributedString;
import java.text.BreakIterator;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Stages the fighters and their HUDs on opposing diagonals above the command panels. */
final class BattleArena extends JPanel {
    static final Color INK = new Color(18, 24, 45), PANEL = new Color(32, 44, 68),
            MINT = new Color(120, 242, 203), GOLD = new Color(255, 205, 116),
            LILAC = new Color(191, 166, 255), PALE = new Color(235, 243, 244);
    static final Font PIXEL = loadFont();
    static final Font BODY_FONT = PIXEL.deriveFont(32f);
    static final Font DIALOGUE_FONT = PIXEL.deriveFont(39f);
    private static final double FIGHTER_SCALE = 1.62;
    private static final double HERO_PLATFORM_VISIBLE_FRACTION = .35;
    private static final double PLATFORM_SCALE = .40;
    private static final double PLATFORM_INSET_FROM_FEET = .02;
    private static final double BOSS_PLATFORM_INSET_FROM_FEET = .05;
    private static final double HUD_SCALE = .8;
    private static final int HUD_WIDTH = 309, HUD_HEIGHT = 88;
    private static final Color HUD_SHADOW_COLOR = new Color(0x506860);
    private static final Polygon LOWER_RIGHT_SHADOW = new Polygon(
            new int[]{9, HUD_WIDTH - 10, HUD_WIDTH + 26, 24},
            new int[]{HUD_HEIGHT - 18, HUD_HEIGHT - 24, HUD_HEIGHT + 8, HUD_HEIGHT + 8}, 4);
    private static final Shape UPPER_LEFT_SHADOW = new AffineTransform(-1, 0, 0, -1, HUD_WIDTH, HUD_HEIGHT)
            .createTransformedShape(LOWER_RIGHT_SHADOW);
    private static final Font HUD_NAME = PIXEL.deriveFont(38f), HUD_HP = PIXEL.deriveFont(23f),
            HUD_CAPTION = PIXEL.deriveFont(15f);
    // The paints use a ten-unit vertical profile shared by the HP tube and charge meters.
    private static final float[] GLOSS_STOPS = {0f, .18f, .48f, .58f, .87f, 1f};
    private static final LinearGradientPaint HERO_HP_GLOSS = meterFinish(
            0xabf7b5, 0x6be68b, 0x30c856, 0x16a443, 0x117235, 0x43ba68);
    private static final LinearGradientPaint BOSS_HP_GLOSS = meterFinish(
            0xff9790, 0xff6961, 0xf03737, 0xcc1727, 0x971529, 0xdb4b4c);
    private static final LinearGradientPaint CHARGE_GLOSS = meterFinish(
            0xaff3ff, 0x71dcff, 0x29b6e9, 0x1196d0, 0x076aa6, 0x4abeeb);
    private static final LinearGradientPaint EMPTY_GLOSS = meterFinish(
            0x677686, 0x4b5868, 0x354250, 0x303c49, 0x394653, 0x63717e);
    private static final int HERO_HEIGHT = 126, BOSS_HEIGHT = 124;
    private static final long STARFIELD_TILE_NANOS = TimeUnit.SECONDS.toNanos(55);
    static final double IMPACT = .60;
    enum Motion { STAR, SIGIL, HEAL, PASSIVE, PROOF, STRIKE, FLAME, BURN, SHIELD, EXPIRE }
    private record Cue(Motion motion, boolean heroTarget, int amount, CompletableFuture<Void> done) {}
    private final ArrayDeque<Cue> pending = new ArrayDeque<>();
    private Cue cue;
    private long started;
    private boolean impacted;
    private final BossAttack bossAttack;
    private final BattleAudio audio;
    private final boolean finalBoss;
    private final BufferedImage background, bossSprite, platformSprite, healthFrame;
    private final BufferedImage heroSprite;
    private String heroName = "Traveler", bossName = "Guardian";
    private int heroHP, bossHP, heroMax, bossMax, skill, misses, special, burn, corruption;
    private int corruptionActivations;
    private boolean metersVisible;
    private double entranceProgress;
    private String dialogue;
    private int visibleTextEnd;
    private final BreakIterator characters = BreakIterator.getCharacterInstance();
    private BattleDeck deck;
    private BattleFinale finale;
    private BattleFinale.Line finaleLine;
    private long summaryStarted;

    BattleArena(Boss boss, int tier, int heroLevel, BattleAudio audio) throws IOException {
        this.audio = audio;
        finalBoss = boss.isFinalBoss();
        bossAttack = BossAttack.forBoss(boss);
        background = loadImage(switch (boss.getCategory()) {
            case MATHEMATICS -> "backgrounds/mathBattleBg.png";
            case SCIENCE -> "backgrounds/scienceBattleBg.png";
            case PROGRAMMING -> "backgrounds/programmingBattleBg.png";
        });
        heroSprite = loadHeroSprite(heroLevel, true);
        try {
            bossSprite = BossArtwork.portrait(boss.getCategory(), tier);
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
        String platformFile = "charactersPlatformContainer.png";
        platformSprite = trimSprite(BattleTextPanel.loadArtwork(platformFile), platformFile);
        healthFrame = loadHealthFrame();
        setOpaque(true);
    }

    static BufferedImage loadHeroSprite(int level, boolean battlePose) throws IOException {
        String stage = switch (level) {
            case 1 -> "firstStage";
            case 2 -> "secondStage";
            case 3 -> "thirdStage";
            case 4 -> "finalStage";
            default -> throw new IllegalArgumentException("Unknown hero level: " + level);
        };
        String file = stage + (battlePose ? "Battle.png" : ".png");
        return BossArtwork.readSprite(Path.of("resources/assets/mainCharacter", file));
    }

    private static Font loadFont() {
        String asset = "fonts/CozetteVector.ttf";
        var bundled = BattleArena.class.getResource(asset);
        try (var stream = bundled != null ? bundled.openStream()
                : Files.newInputStream(Path.of("src/main/Frontend/battle", asset))) {
            return Font.createFont(Font.TRUETYPE_FONT, stream);
        } catch (IOException | FontFormatException e) {
            return new Font(Font.MONOSPACED, Font.BOLD, 16);
        }
    }

    private static BufferedImage loadHealthFrame() throws IOException {
        BufferedImage source = BattleTextPanel.loadArtwork("healthbarContainer.png");
        int h = source.getHeight(), w = (int) Math.round((double) HUD_WIDTH * h / HUD_HEIGHT);
        BufferedImage frame = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = frame.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        // Keep the heart and both ends of the 800 x 448 stone at their original proportions.
        int left = 244, right = 164, srcRight = source.getWidth() - right;
        g.drawImage(source, 0, 0, left, h, 0, 0, left, h, null);
        g.drawImage(source, left, 0, w - right, h, left, 0, srcRight, h, null);
        g.drawImage(source, w - right, 0, w, h, srcRight, 0, source.getWidth(), h, null);
        g.dispose();
        return frame;
    }

    private static BufferedImage loadImage(String file) throws IOException {
        var path = Path.of("resources/assets", file);
        BufferedImage image = ImageIO.read(path.toFile());
        if (image == null) throw new IOException("Cannot decode " + path);
        return image;
    }

    private static BufferedImage trimSprite(BufferedImage image, String file) throws IOException {
        // Anchor the visible artwork rather than the export's transparent margin.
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
        if (right < left) throw new IOException("Sprite is fully transparent: " + file);
        return image.getSubimage(left, top, right - left + 1, bottom - top + 1);
    }

    void prepare(MainCharacter hero, Boss boss) {
        heroName = hero.getName().isBlank() ? "Traveler" : hero.getName();
        bossName = boss.getName();
        heroHP = hero.getCurrentHP(); heroMax = hero.getMaxHP();
        bossHP = boss.getCurrentHP(); bossMax = boss.getMaxHP();
    }

    void status(Status s) {
        heroHP = s.characterHP(); bossHP = s.bossHP();
        skill = s.skill(); misses = s.misses(); special = s.special();
        burn = s.burnTicksLeft(); corruption = s.corruptionTurns();
    }

    void setEntranceProgress(double progress) { entranceProgress = progress; }

    void showMeters() { metersVisible = true; }

    void installDeck(BattleDeck deck) {
        this.deck = deck;
        setLayout(new BorderLayout());
        add(deck, BorderLayout.SOUTH);
    }

    void setDialogue(String text) {
        dialogue = text;
        visibleTextEnd = text == null ? 0 : text.length();
        getAccessibleContext().setAccessibleDescription(text);
        repaint();
    }

    void beginTyping(String text) {
        setDialogue(text);
        characters.setText(text);
        visibleTextEnd = characters.first();
    }

    void showFinale(BattleFinale finale) {
        this.finale = finale;
        setDialogue(null);
        updateFinaleLine(finale.dialogueAt(System.nanoTime()));
        getAccessibleContext().setAccessibleName(finale.title());
    }

    boolean finaleFinished(long now) {
        return finale != null && finale.finished(now);
    }

    private void updateFinaleLine(BattleFinale.Line line) {
        if (line == finaleLine) return;
        finaleLine = line;
        setDialogue(line == null ? null : line.caption());
        audio.dialogue(line == null ? null : line.speaker());
    }

    void showSummary(BattleSummaryPanel results) {
        summaryStarted = System.nanoTime();
        finale = null;
        updateFinaleLine(null);
        metersVisible = false;
        setDialogue(null);
        getAccessibleContext().setAccessibleName("Match summary");
        add(results, BorderLayout.CENTER);
    }

    /** Reveal one whole character, including any combining marks. */
    boolean revealCharacter() {
        int end = characters.next();
        if (end != BreakIterator.DONE) visibleTextEnd = end;
        return visibleTextEnd == dialogue.length();
    }

    void ready() { skill = 3; misses = 0; }
    void corruption(int turns) {
        corruption = turns;
        if (turns > 0) corruptionActivations++;
    }
    void burn(int ticks) {
        burn = ticks;
        if (ticks > 0) special = 0;
    }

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
        if (cue != null) audio.launch(cue.motion());
    }

    void tick() {
        if (finale != null) {
            updateFinaleLine(finale.dialogueAt(System.nanoTime()));
        }
        if (cue != null) {
            double t = fraction();
            if (!impacted && t >= IMPACT) {
                impacted = true;
                audio.impact(cue.motion());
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
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        double backgroundScale = Math.max((double) getWidth() / background.getWidth(),
                (double) getHeight() / background.getHeight());
        int backgroundWidth = (int) Math.ceil(background.getWidth() * backgroundScale);
        int backgroundHeight = (int) Math.ceil(background.getHeight() * backgroundScale);
        int backgroundTop = (getHeight() - backgroundHeight) / 2;
        if (summaryStarted != 0) {
            paintDriftingSky(g, backgroundWidth, backgroundHeight, backgroundTop, System.nanoTime() - summaryStarted);
            g.dispose();
            return;
        }
        g.drawImage(background, (getWidth() - backgroundWidth) / 2, backgroundTop, backgroundWidth, backgroundHeight, null);
        if (finale != null && finale.hasShard()) {
            finale.paint(g, getWidth(), getHeight(), System.nanoTime(), heroSprite);
            g.dispose();
            if (visibleTextEnd > 0) paintDialogue(graphics, getHeight() * .64);
            return;
        }
        boolean commandsVisible = deck != null && deck.isVisible();
        int fieldHeight = getHeight() - (commandsVisible ? deck.getHeight() : BattleDeck.heightForArena(getHeight()));
        // Size the art independently of the command strip so moving the panels doesn't enlarge the fighters.
        double artHeight = commandsVisible ? Math.max(getHeight() * .47, getHeight() - 285) : getHeight();
        double scale = Math.min(getWidth() / 840.0, artHeight / 246.0);
        double bossHudHeight = (HUD_HEIGHT + (finalBoss ? 32 : 0)) * HUD_SCALE;
        double stageMinimum = commandsVisible
                ? (BOSS_HEIGHT * FIGHTER_SCALE + 12 + bossHudHeight) / .975
                : HERO_HEIGHT * FIGHTER_SCALE + 20;
        scale = Math.min(scale, fieldHeight / stageMinimum);
        if (scale <= 0) { g.dispose(); return; }
        g.scale(scale, scale);
        double width = getWidth() / scale, height = fieldHeight / scale;
        int heroX = (int) Math.round(width * .30), bossX = (int) Math.round(width * .75);
        double heroHeight = HERO_HEIGHT * FIGHTER_SCALE;
        int platformWidth = (int)(width * .50);
        double platformDepth = platformWidth * PLATFORM_SCALE * platformSprite.getHeight() / platformSprite.getWidth();
        // Show the top of the foreground stone above the question panel.
        int heroBase = commandsVisible
                ? (int) Math.round(height + deck.faceTopAtRest() / scale
                        - platformDepth * HERO_PLATFORM_VISIBLE_FRACTION + heroHeight * PLATFORM_INSET_FROM_FEET)
                : (int) Math.round(Math.min(height * .98, height - 7));
        // Reserve the standard platform footprint so raising the boss's stone doesn't move the fighter.
        double bossHeight = BOSS_HEIGHT * FIGHTER_SCALE;
        double belowFeet = platformDepth - bossHeight * PLATFORM_INSET_FROM_FEET;
        double bossFloor = (commandsVisible ? height * .975 - bossHudHeight : height) - 6;
        double bossFit = Math.max(0, Math.min(1, (bossFloor - 5) / (bossHeight + belowFeet)));
        double bossAspect = (double) bossSprite.getWidth() / bossSprite.getHeight();
        int drawnBossHeight = Math.max(1, (int) Math.min(BOSS_HEIGHT * bossFit, width * .42 / (FIGHTER_SCALE * bossAspect)));
        int bossPlatformWidth = Math.max(1, (int) Math.floor(platformWidth * bossFit));
        int bossBase = (int) Math.round(Math.max(drawnBossHeight * FIGHTER_SCALE + 5,
                Math.min(height * .61, bossFloor - belowFeet * bossFit)));

        double t = cue == null ? 0 : fraction();
        boolean attack = cue != null && switch (cue.motion()) { case STAR, SIGIL, STRIKE -> true; default -> false; };
        double lunge = attack && t < .30 ? Math.sin(Math.PI * t / .30) : 0;
        double recoil = attack && t >= IMPACT
                ? Math.sin((t - IMPACT) * Math.PI * 8) * (1 - t) * 27 : 0;
        boolean targetHero = cue != null && cue.heroTarget();
        int hx = heroX + (int)(targetHero ? -recoil : 15 * lunge);
        int bx = bossX + (int)(targetHero ? -15 * lunge : recoil);
        if (entranceProgress < 1) {
            double remaining = (1 - entranceProgress) * (1 - entranceProgress);
            double clearance = Math.max(80, platformWidth * PLATFORM_SCALE / 2 + 1);
            hx -= (int) Math.round((heroX + clearance) * remaining);
            bx += (int) Math.round((width - bossX + clearance) * remaining);
        }
        double idle = System.nanoTime() / 420_000_000.0;
        int heroFeet = heroBase + (int)(Math.sin(idle) * 2);
        int bossFeet = bossBase + (int)(Math.cos(idle) * 2);
        int bossCenterY = bossFeet - (int)(drawnBossHeight * FIGHTER_SCALE / 2);
        int heroCenterY = (int) Math.round(heroFeet - heroHeight / 2);
        double seconds = System.nanoTime() / 1e9;
        if (finalBoss && finale == null) {
            double intensity = bossMax == 0 ? 0 : 1 - bossHP / (double) bossMax;
            FinalBossEffects.atmosphere(g, bossAttack, width, height, seconds, intensity);
        }
        fighter(g, bossSprite, bx, bossFeet, drawnBossHeight, bossPlatformWidth, BOSS_PLATFORM_INSET_FROM_FEET);
        double heroPlatformBottom = fighter(g, heroSprite, hx, heroFeet, HERO_HEIGHT, platformWidth, PLATFORM_INSET_FROM_FEET);
        if (corruption > 0 && finale == null) {
            int shieldHeight = (int) (drawnBossHeight * FIGHTER_SCALE + 8);
            FinalBossEffects.firewall(g, bx, bossCenterY, (int)(shieldHeight * bossAspect) + 10, shieldHeight, seconds * .6);
        }
        if (burn > 0 && finale == null) FinalBossEffects.embers(g, hx, heroCenterY, seconds);
        if (cue != null) drawEffect(g, t, hx, heroCenterY, bx, bossCenterY, attack);
        if ((metersVisible && dialogue == null || cue != null && cue.motion() == Motion.SHIELD) && finale == null) {
            double inset = width * .058;
            double hudBottom = height * .975;
            double heroHudLimit = heroBase - heroHeight - HUD_SCALE * HUD_HEIGHT - 6;
            int heroHudY = (int) Math.max(8, Math.min(height * .14, heroHudLimit) - 5);
            if (metersVisible) hud(g, (int) inset, heroHudY, true);
            hud(g, (int)(width - inset - HUD_WIDTH * HUD_SCALE), (int)(hudBottom - bossHudHeight), false);
        }
        g.dispose();
        if (finale != null) finale.paint(graphics, getWidth(), getHeight(), System.nanoTime(), heroSprite);
        // Keep the text steady while the platform bobs with the idle sprite.
        if (visibleTextEnd > 0) paintDialogue(graphics, (heroPlatformBottom + heroBase - heroFeet) * scale);
    }

    private void paintDriftingSky(Graphics2D g, int width, int height, int top, long elapsedNanos) {
        if (width <= 0) return;
        long offset = (width - getWidth()) / 2 + Math.round(width * (elapsedNanos / (double) STARFIELD_TILE_NANOS));
        boolean mirrored = (offset / width) % 2 != 0;
        // Adjacent copies meet at the same edge of the PNG, even when the view is resized.
        for (int x = -(int)(offset % width); x < getWidth(); x += width) {
            int from = mirrored ? background.getWidth() : 0;
            int to = mirrored ? 0 : background.getWidth();
            g.drawImage(background, x, top, x + width, top + height,
                    from, 0, to, background.getHeight(), null);
            mirrored = !mirrored;
        }
    }

    private void paintDialogue(Graphics graphics, double platformBottom) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        AttributedString text = new AttributedString(dialogue);
        text.addAttribute(TextAttribute.FONT, DIALOGUE_FONT);
        var wrap = new LineBreakMeasurer(text.getIterator(), g.getFontRenderContext());
        var lines = new ArrayList<TextLayout>();
        float blockHeight = 0;
        float width = Math.max(1, Math.min(900, getWidth() - 48));
        while (wrap.getPosition() < dialogue.length()) {
            TextLayout line = wrap.nextLayout(width);
            lines.add(line);
            blockHeight += line.getAscent() + line.getDescent() + line.getLeading();
        }
        // Wrap and position the full line first so already-visible words never move as typing proceeds.
        float y = (float) ((platformBottom + getHeight() - blockHeight) / 2);
        y = Math.max(8, Math.min(y, getHeight() - 8 - blockHeight));
        int start = 0;
        for (TextLayout line : lines) {
            if (start >= visibleTextEnd) break;
            float x = (getWidth() - line.getAdvance()) / 2;
            y += line.getAscent();
            int end = start + line.getCharacterCount();
            TextLayout visible = end <= visibleTextEnd ? line : new TextLayout(
                    dialogue.substring(start, visibleTextEnd), DIALOGUE_FONT, g.getFontRenderContext());
            g.setColor(INK);
            visible.draw(g, x + 2, y + 2);
            g.setColor(PALE);
            visible.draw(g, x, y);
            y += line.getDescent() + line.getLeading();
            start = end;
        }
        g.dispose();
    }

    private int platform(Graphics2D g, int top, int width) {
        int w = Math.max(1, (int) Math.round(width * PLATFORM_SCALE));
        int h = Math.max(1, (int) Math.round((double) w * platformSprite.getHeight() / platformSprite.getWidth()));
        g.drawImage(platformSprite, -w / 2, top, w, h, null);
        return top + h;
    }

    private double fighter(Graphics2D scene, BufferedImage sprite, int x, int base, int h, int platformWidth,
                           double platformInsetFromFeet) {
        Graphics2D g = (Graphics2D) scene.create();
        g.translate(x, base);
        int platformTop = (int) Math.round(-h * FIGHTER_SCALE * platformInsetFromFeet);
        int platformBottom = platform(g, platformTop, platformWidth);
        g.scale(FIGHTER_SCALE, FIGHTER_SCALE);
        int w = h * sprite.getWidth() / sprite.getHeight();
        g.drawImage(sprite, -w/2, -h, w, h, null);
        g.dispose();
        return base + platformBottom;
    }

    private void hud(Graphics2D scene, int x, int y, boolean hero) {
        Graphics2D g = (Graphics2D) scene.create();
        g.translate(x, y);
        g.scale(HUD_SCALE, HUD_SCALE);
        int hp = hero ? heroHP : bossHP, max = hero ? heroMax : bossMax;
        g.setColor(HUD_SHADOW_COLOR);
        g.fill(hero ? LOWER_RIGHT_SHADOW : UPPER_LEFT_SHADOW);
        g.drawImage(healthFrame, 0, 0, HUD_WIDTH, HUD_HEIGHT, null);
        // These bounds sit inside the carved stone rim, immediately to the right of the heart.
        glossyMeter(g, 43, 63, 244, 11, hp, max, hero ? HERO_HP_GLOSS : BOSS_HP_GLOSS, false);

        g.setColor(Color.BLACK);
        g.setFont(HUD_HP);
        String life = hp + "/" + max + " HP";
        int hpX = 291 - g.getFontMetrics().stringWidth(life);
        g.drawString(life, hpX, 29);
        String name = hero ? heroName : bossName;
        int nameWidth = hpX - 23;
        int naturalWidth = g.getFontMetrics(HUD_NAME).stringWidth(name);
        Font nameFont = naturalWidth > nameWidth
                ? HUD_NAME.deriveFont(Math.max(20f, HUD_NAME.getSize2D() * nameWidth / naturalWidth)) : HUD_NAME;
        // Pixel-font advances round to whole pixels. Leave enough room for the full boss name.
        while (nameFont.getSize2D() > 20 && g.getFontMetrics(nameFont).stringWidth(name) > nameWidth) {
            nameFont = nameFont.deriveFont(Math.max(20f, nameFont.getSize2D() - 1));
        }
        g.setFont(nameFont);
        FontMetrics metrics = g.getFontMetrics();
        if (metrics.stringWidth(name) > nameWidth) {
            int end = 0, limit = nameWidth - metrics.stringWidth("…");
            while (end < name.length()) {
                int next = name.offsetByCodePoints(end, 1);
                if (metrics.stringWidth(name.substring(0, next)) > limit) break;
                end = next;
            }
            name = name.substring(0, end) + "…";
        }
        g.drawString(name, 16, 35);

        g.setFont(HUD_CAPTION);
        if (hero) {
            charge(g, 174, skill, 3);
            g.setColor(new Color(0x473487));
            g.fillPolygon(new int[]{281,283,288,283,281,279,274,279},
                    new int[]{45,50,52,54,59,54,52,50}, 8);
            if (burn > 0) {
                g.setColor(new Color(0x802d18));
                g.drawString("Thermal Burn · " + burn + " ticks", 16, 54);
            }
        } else {
            charge(g, 174, misses, 2);
            g.setColor(new Color(0x08743b));
            g.fillRect(279, 47, 4, 11);
            g.fillRect(275, 51, 12, 3);
            if (finalBoss) specialMeter(g);
        }
        g.dispose();
    }

    private static void charge(Graphics2D g, int x, int value, int max) {
        glossyMeter(g, x, 47, 96, 9, value, max, CHARGE_GLOSS, true);
    }

    private void specialMeter(Graphics2D g) {
        boolean recovering = cue != null && cue.motion() == Motion.PROOF;
        int value = recovering ? 5 : special;
        int capacity = 5;
        String label, counter;
        switch (bossAttack) {
            case INFINITY -> {
                label = "Proof by Recovery";
                counter = recovering ? "Healing" : value + "/5 misses";
            }
            case PLASMA -> {
                label = "Thermal Burn";
                counter = (burn > 0 ? burn + " ticks  " : "") + value + "/5 misses";
            }
            case GLITCH -> {
                label = "Runtime Corruption";
                value = corruption;
                capacity = 3;
                counter = corruption + (corruption == 1 ? " turn" : " turns");
                if (corruption == 0) counter = corruptionActivations < 2 ? "At 50 HP" : "Spent";
            }
            default -> throw new IllegalStateException("Expected a final guardian");
        }
        g.setColor(INK);
        g.fillRoundRect(10, 82, HUD_WIDTH - 20, 36, 7, 7);
        g.setColor(bossAttack.edge);
        g.drawRoundRect(10, 82, HUD_WIDTH - 20, 36, 7, 7);
        g.setFont(HUD_HP);
        g.setColor(PALE);
        g.drawString(label, 17, 101);
        g.setFont(HUD_CAPTION);
        g.setColor(bossAttack.light);
        g.drawString(counter, 291 - g.getFontMetrics().stringWidth(counter), 101);
        glossyMeter(g, 17, 106, 274, 7, value, capacity, bossAttack.edge, true);
    }

    private static LinearGradientPaint meterFinish(int... colors) {
        Color[] bands = new Color[colors.length];
        for (int i = 0; i < colors.length; i++) bands[i] = new Color(colors[i]);
        return new LinearGradientPaint(0, 0, 0, 10, GLOSS_STOPS, bands);
    }

    private static void glossyMeter(Graphics2D scene, int x, int y, int width, int height,
                                    int value, int capacity, Paint finish, boolean segmented) {
        Graphics2D g = (Graphics2D) scene.create();
        g.translate(x, y);
        g.scale(1, height / 10.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(INK);
        g.fillRoundRect(0, 0, width, 10, 9, 9);
        g.setPaint(EMPTY_GLOSS);
        g.fillRoundRect(1, 1, width - 2, 8, 7, 7);
        double fraction = capacity > 0 ? Math.max(0, Math.min(1, (double) value / capacity)) : 0;
        double fill = (width - 2) * fraction;
        if (fill > 0) {
            g.setPaint(finish);
            g.fill(new RoundRectangle2D.Double(1, 1, fill, 8, Math.min(fill, 7), 7));
            g.setColor(new Color(255, 255, 255, 170));
            if (fill > 7) g.fill(new RoundRectangle2D.Double(4, 2, fill - 6, 1.2, 2, 1.2));
        }
        if (segmented) {
            g.setColor(new Color(0xc6c6c6));
            for (int i = 1; i < capacity; i++) {
                int divider = (int) Math.round(1 + (width - 2) * i / (double) capacity);
                g.fillRect(divider - 1, 0, 2, 10);
            }
        }
        g.dispose();
    }

    private void drawEffect(Graphics2D g, double t, int hx, int hy, int bx, int by, boolean attack) {
        boolean hero = cue.heroTarget();
        int x = hero ? hx : bx, y = hero ? hy : by;
        Color color = switch (cue.motion()) {
            case STAR, HEAL -> MINT;
            case SIGIL, PROOF, SHIELD -> bossAttack.light;
            case PASSIVE -> LILAC;
            case BURN, FLAME -> new Color(255, 135, 91);
            case EXPIRE -> PALE;
            default -> GOLD;
        };
        g.setColor(color);
        switch (cue.motion()) {
            case SIGIL -> bossAttack.paint(g, t, bx, by, hx, hy);
            case STAR, STRIKE -> HeroProjectile.paint(g, t, hx, hy, bx, by, cue.motion() == Motion.STRIKE);
            case PROOF -> FinalBossEffects.proof(g, t, bx, by);
            case FLAME -> FinalBossEffects.thermalWave(g, t, bx, by, hx, hy);
            case SHIELD -> {
                int size = (int) (24 + 96 * t);
                FinalBossEffects.firewall(g, bx, by, size, size, t * 2);
            }
            default -> { }
        }
        if ((attack || cue.motion() == Motion.FLAME || cue.motion() == Motion.PROOF) && t < IMPACT) return;
        if (cue.motion() != Motion.SIGIL) {
            int radius = (int)(12 + 39 * (attack ? (t-IMPACT)/(1-IMPACT) : t));
            for (int i=0; i<8; i++) {
                int dx = (int)(radius * Math.cos(i*Math.PI/4)), dy = (int)(radius * Math.sin(i*Math.PI/4));
                g.fillRect(x+dx-2,y+dy-2,5,5);
                if (cue.motion() == Motion.HEAL || cue.motion() == Motion.PASSIVE || cue.motion() == Motion.PROOF) {
                    g.fillRect(x+dx-5,y+dy,11,2);
                    g.fillRect(x+dx,y+dy-5,2,11);
                }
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
