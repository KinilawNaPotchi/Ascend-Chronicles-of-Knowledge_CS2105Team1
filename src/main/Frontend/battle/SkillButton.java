package Frontend.battle;

import backend.battle.BattleManager.Skill;
import javax.swing.JButton;
import java.awt.*;

/** A stepped stone key with a two-tone pixel icon for each charged skill. */
final class SkillButton extends JButton {
    private static final String[] POTION = {
            "   ++++   ", "    ##    ", "    ##    ", "   +  +   ",
            "  +    +  ", " +######+ ", " +##++##+ ", " +#++++#+ ",
            " +##++##+ ", "  +####+  ", "   ++++   "};
    private static final String[] BLADE = {
            "        ++", "       +#+", "      +##+", "     +##+ ",
            "    +##+  ", " + +##+   ", "  +##+    ", "   ++     ",
            "  ## +    ", " ##   +   ", "++        "};
    private final Color rim, face;
    private final String[] icon;

    SkillButton(Skill skill, Runnable use) {
        super(skill == Skill.HEAL ? "Heal" : "Damage");
        boolean heal = skill == Skill.HEAL;
        rim = heal ? new Color(117, 242, 157) : new Color(255, 127, 112);
        face = heal ? new Color(27, 80, 62) : new Color(103, 40, 53);
        icon = heal ? POTION : BLADE;
        setFont(BattleArena.PIXEL.deriveFont(26f));
        setForeground(BattleArena.PALE);
        setContentAreaFilled(false);
        setOpaque(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(132, 39));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 39));
        addActionListener(e -> use.run());
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        int w = getWidth(), h = getHeight();
        boolean pressed = getModel().isPressed() && getModel().isArmed();
        boolean lit = getModel().isRollover() || isFocusOwner();
        g.setColor(BattleArena.INK);
        g.fillRect(0, 5, w, h-10);
        g.fillRect(5, 0, w-10, h);
        g.translate(0, pressed ? 2 : 0);
        g.setColor(face);
        g.fillRect(3, 6, w-6, h-15);
        g.fillRect(7, 3, w-14, h-9);
        g.setColor(lit ? Color.WHITE : rim);
        g.fillRect(7, 2, w-14, 2);
        g.fillRect(3, 5, 3, h-14);
        g.fillRect(w-6, 5, 3, h-14);
        for (int i=0; i<3; i++) g.fillRect(w-12-i*5, h-9, 3, 3);
        FontMetrics fm = g.getFontMetrics();
        int x = (w - 28 - fm.stringWidth(getText())) / 2;
        int y = (h - icon.length * 2) / 2 - 1;
        for (int row=0; row<icon.length; row++) {
            for (int col=0; col<icon[row].length(); col++) {
                char pixel = icon[row].charAt(col);
                if (pixel == ' ') continue;
                g.setColor(pixel == '+' ? Color.WHITE : rim);
                g.fillRect(x+col*2, y+row*2, 2, 2);
            }
        }
        g.setColor(getForeground());
        g.drawString(getText(), x+28, (h-fm.getHeight())/2+fm.getAscent()-1);
        g.dispose();
    }
}
