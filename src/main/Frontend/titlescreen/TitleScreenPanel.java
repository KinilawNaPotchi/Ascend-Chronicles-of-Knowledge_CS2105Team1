package Frontend.titlescreen;

import Frontend.utils.FontManager;
import Frontend.utils.MenuArtwork;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class TitleScreenPanel extends JPanel {
    private static final long TRANSITION_NANOS = 1_100_000_000L;

    private final JLabel prompt = new JLabel("TAP ANYWHERE...", SwingConstants.RIGHT);
    private final Timer animation;
    private long startedAt;
    private double progress;

    public TitleScreenPanel(Runnable onStart, Runnable onAdvance) {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));
        prompt.setFont(FontManager.bold(20f));
        prompt.setForeground(Color.BLACK);
        add(prompt, BorderLayout.SOUTH);
        getAccessibleContext().setAccessibleName("Ascend: Chronicles of Knowledge");

        animation = new Timer(16, event -> {
            progress = Math.min(1.0, (System.nanoTime() - startedAt) / (double) TRANSITION_NANOS);
            if (progress >= 1.0) {
                ((Timer) event.getSource()).stop();
                onAdvance.run();
            } else {
                repaint();
            }
        });

        Action advance = new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                if (!isShowing() || animation.isRunning()) return;
                onStart.run();
                startedAt = System.nanoTime();
                prompt.setVisible(false);
                animation.start();
            }
        };
        MouseAdapter tap = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event)) advance.actionPerformed(null);
            }
        };
        addMouseListener(tap);
        prompt.addMouseListener(tap);
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ENTER"), "advance");
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("SPACE"), "advance");
        getActionMap().put("advance", advance);

        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing()) {
                animation.stop();
                progress = 0;
                prompt.setVisible(true);
            }
        });
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        int width = getWidth();
        int height = getHeight();
        MenuArtwork.drawCover(graphics, MenuArtwork.OPENING, width, height);

        double eased = progress * progress * (3.0 - 2.0 * progress);
        if (progress > 0) {
            Graphics2D hill = (Graphics2D) graphics.create();
            hill.setComposite(AlphaComposite.SrcOver.derive((float) eased));
            hill.translate(Math.round(width * 0.08 * (1.0 - eased)),
                    Math.round(height * 0.32 * (1.0 - eased)));
            MenuArtwork.drawCover(hill, MenuArtwork.FOREGROUND, width, height);
            hill.dispose();
        }

        Graphics2D title = (Graphics2D) graphics.create();
        title.setComposite(AlphaComposite.SrcOver.derive((float) (1.0 - eased)));
        MenuArtwork.drawTitle(title, width, height);
        title.dispose();
    }
}
