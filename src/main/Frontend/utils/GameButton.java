package Frontend.utils;

import javax.swing.*;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.io.File;
import java.net.URL;

public class GameButton extends JButton {
    private static final float LABEL_SIZE = 28f;
    private static final String IMAGE_PATH =
            "/assets/placeholders/buttonContainer.png";

    private static final ImageIcon FRAME = loadFrame();

    private static ImageIcon loadFrame() {
        URL resource = GameButton.class.getResource(IMAGE_PATH);
        if (resource != null) {
            return new ImageIcon(resource);
        }
        return new ImageIcon(new File("resources" + IMAGE_PATH).getPath());
    }

    public GameButton(String text) {
        super(text);
    }

    @Override
    public void updateUI() {
        setUI(new FrameUI());
    }

    // Swing also creates buttons for dialogs such as OK, Yes, and No.
    public static void installGameStyle() {
        UIManager.put("ButtonUI", FrameUI.class.getName());
        UIManager.put("OptionPanel.buttonFont", UIManager.getFont("Button.font").deriveFont(LABEL_SIZE));
    }

    public static void paintFrame(Graphics2D g, JComponent component) {
        if (FRAME.getIconWidth() > 0) {
            g.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
            );
            g.drawImage(
                    FRAME.getImage(), 0, 0,
                    component.getWidth(), component.getHeight(), component
            );
        } else {
            g.setColor(Color.LIGHT_GRAY);
            g.fillRect(0, 0, component.getWidth(), component.getHeight());
        }
    }

    public static class FrameUI extends BasicButtonUI {
        public static ComponentUI createUI(JComponent component) {
            return new FrameUI();
        }

        @Override
        protected void installDefaults(AbstractButton button) {
            super.installDefaults(button);
            button.setContentAreaFilled(false);
            button.setOpaque(false);
            button.setFont(button.getFont().deriveFont(LABEL_SIZE));
            button.setBorder(BorderFactory.createEmptyBorder(20, 48, 20, 48));
            button.setForeground(new Color(31, 33, 29));
            button.setRolloverEnabled(true);
        }

        @Override
        public Dimension getPreferredSize(JComponent component) {
            Dimension size = super.getPreferredSize(component);
            // Buttons with child components, such as wrapped battle answers, use their layout.
            if (size == null) return null;
            return new Dimension(Math.max(248, size.width), Math.max(80, size.height));
        }

        @Override
        public void paint(Graphics graphics, JComponent component) {
            AbstractButton button = (AbstractButton) component;
            Graphics2D g = (Graphics2D) graphics.create();

            if (button.getModel().isArmed() && button.getModel().isPressed()) {
                g.translate(0, 1);
            }

            if (!button.isEnabled()) {
                g.setComposite(AlphaComposite.SrcOver.derive(0.65f));
            }

            paintFrame(g, component);

            super.paint(g, component);

            if (button.isFocusPainted() && button.hasFocus()) {
                g.setColor(button.getForeground());
                g.drawRect(3, 3, button.getWidth() - 7, button.getHeight() - 7);
            }

            g.dispose();
        }
    }
}
