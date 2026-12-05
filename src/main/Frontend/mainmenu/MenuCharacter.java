package Frontend.mainmenu;

import Frontend.utils.MenuArtwork;
import Frontend.utils.HeroArtwork;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.concurrent.ThreadLocalRandom;

/** The menu spirit moves on a short, invisible ledge above the footer. */
final class MenuCharacter {
    private enum Motion { REST, PEEK, SHUFFLE, WIGGLE, DOUBLE_HOP }
    private static final Motion[] GESTURES = {Motion.PEEK, Motion.SHUFFLE, Motion.WIGGLE, Motion.DOUBLE_HOP};
    private int level;
    private int feetY;
    private BufferedImage openEyes, closedEyes;
    private Motion motion = Motion.REST;
    private Motion lastGesture = Motion.REST;
    private double elapsed, duration = 1.1, breathPhase;
    private double position = .5, destination = .5;
    private int leanDirection = -1;
    private double blinkIn = 1.6;

    void setLevel(int nextLevel) {
        if (level == nextLevel && openEyes != null) return;
        BufferedImage source = MenuArtwork.load(HeroArtwork.path(nextLevel, false));
        if (source == null) {
            openEyes = closedEyes = null;
            return;
        }
        openEyes = new BufferedImage(300, 300, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = openEyes.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(source, 0, 0, 300, 300, null);
        g.dispose();
        level = nextLevel;
        feetY = 100;
        for (int y = 299; y >= 0; y--) {
            boolean visible = false;
            for (int x = 0; x < 300 && !visible; x++) visible = (openEyes.getRGB(x, y) >>> 24) > 127;
            if (visible) {
                feetY = (y + 3) / 3;
                break;
            }
        }

        closedEyes = new BufferedImage(300, 300, BufferedImage.TYPE_INT_ARGB);
        g = closedEyes.createGraphics();
        g.drawImage(openEyes, 0, 0, null);
        g.scale(3, 3);
        // Eye positions in the original portraits, expressed on a 100-unit canvas.
        int left = level == 1 ? 34 : level == 4 ? 41 : 40;
        int right = level == 1 ? 48 : level == 4 ? 57 : 51;
        int top = level == 4 ? 41 : 32;
        drawClosedEye(g, left, top);
        drawClosedEye(g, right, top);
        g.dispose();
    }

    private void drawClosedEye(Graphics2D g, int x, int y) {
        // Extend the neighboring cheek pixels over each eye to keep its own skin shading.
        int cheekX = (x - 2) * 3;
        g.drawImage(openEyes, x - 1, y - 1, x + 4, y + 12,
                cheekX, (y - 1) * 3, cheekX + 1, (y + 12) * 3, null);
        g.setColor(new Color(openEyes.getRGB((x + 1) * 3, (y + 5) * 3), true));
        g.fillRect(x, y + 6, 4, 2);
    }

    void advance(double seconds) {
        blinkIn -= seconds;
        if (blinkIn <= -.14) blinkIn = ThreadLocalRandom.current().nextDouble(1.8, 4.8);
        breathPhase = (breathPhase + seconds * 2.6) % (2 * Math.PI);
        elapsed += seconds;
        while (elapsed >= duration) {
            elapsed -= duration;
            nextMotion();
        }
    }

    private void nextMotion() {
        var random = ThreadLocalRandom.current();
        if (motion != Motion.REST) {
            position = destination;
            motion = Motion.REST;
            duration = random.nextDouble(1.0, 2.6);
            return;
        }
        do {
            motion = GESTURES[random.nextInt(GESTURES.length)];
        } while (motion == lastGesture);
        lastGesture = motion;
        leanDirection = random.nextBoolean() ? 1 : -1;
        duration = random.nextDouble(1.15, 1.65);
        if (motion == Motion.SHUFFLE) {
            double distance = random.nextDouble(.25, .48);
            double target = position + leanDirection * distance;
            if (target < 0 || target > 1) leanDirection = -leanDirection;
            destination = position + leanDirection * distance;
        }
    }

    void paint(Graphics2D g, int panelHeight, Rectangle playBounds) {
        if (openEyes == null || playBounds.isEmpty()) return;
        double size = Math.min(225, panelHeight * .375);
        double scale = size / 100;
        // Allow room at both ends for the widest portrait to lean around its feet.
        double pathWidth = Math.max(0, Math.min(playBounds.width * .5, playBounds.width - size * .92));
        double ground = playBounds.y - Math.ceil(4 * scale);
        double phase = elapsed / duration;
        double pulse = Math.sin(Math.PI * phase);
        double envelope = pulse * pulse;
        double alongLedge = position;
        double lift = 0, tilt = 0;
        double squash = .018 * Math.sin(breathPhase);
        switch (motion) {
            case PEEK -> tilt = leanDirection * .15 * envelope;
            case WIGGLE -> {
                double sway = Math.sin(4 * Math.PI * phase) * envelope;
                tilt = leanDirection * .13 * sway;
                squash += .05 * Math.abs(sway);
            }
            case SHUFFLE -> {
                alongLedge += (destination - position) * phase * phase * (3 - 2 * phase);
                double steps = Math.sin(3 * Math.PI * phase);
                lift = 3.5 * steps * steps;
                tilt = leanDirection * .07 * Math.sin(6 * Math.PI * phase) * envelope;
            }
            case DOUBLE_HOP -> {
                // Give each hop a crouch, an airborne arc and a soft landing.
                boolean first = phase < .55;
                double beat = first ? phase / .55 : (phase - .55) / .45;
                double air = arc(beat, .21, .78);
                lift = air * (first ? 16 : 10);
                squash += .09 * arc(beat, 0, .21) + .08 * arc(beat, .78, 1) - .035 * air;
                tilt = leanDirection * (first ? .07 : -.05) * air;
            }
            case REST -> { }
        }
        double x = playBounds.getCenterX() + (alongLedge - .5) * pathWidth;

        Graphics2D pose = (Graphics2D) g.create();
        pose.translate(x, ground);
        pose.scale(scale, scale);
        pose.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int radius = (int) Math.round(20 - .35 * lift);
        pose.setColor(new Color(24, 27, 49, (int) (44 - lift)));
        pose.fillOval(-radius, -3, 2 * radius, 6);
        pose.fillOval(-radius * 2 / 3, -2, radius * 4 / 3, 4);

        pose.translate(0, -lift);
        pose.rotate(tilt);
        pose.scale(1 + squash * .6, 1 - squash);
        pose.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        pose.drawImage(blinkIn <= 0 ? closedEyes : openEyes, -50, -feetY, 100, 100, null);
        pose.dispose();
    }

    private static double arc(double time, double start, double end) {
        double t = (time - start) / (end - start);
        return Math.max(0, 4 * t * (1 - t));
    }
}
