package Frontend.titlescreen;

import Frontend.utils.FontManager;
import Frontend.utils.MenuArtwork;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class TitleScreenPanel extends JPanel {
    private final JLabel prompt = new JLabel("TAP ANYWHERE...", SwingConstants.RIGHT);
    private final Timer slide;
    private long startTime;
    private double progress;

    public TitleScreenPanel(Runnable onStart, Runnable onAdvance) {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));
        prompt.setFont(FontManager.bold(20f));
        prompt.setForeground(Color.BLACK);
        add(prompt, BorderLayout.SOUTH);
        getAccessibleContext().setAccessibleName("Ascend: Chronicles of Knowledge");

        slide = new Timer(16, event -> {
            progress = Math.min(1.0, (System.nanoTime() - startTime) / 850_000_000.0);
            repaint();
            if (progress >= 1.0) {
                ((Timer) event.getSource()).stop();
                onAdvance.run();
            }
        });

        Action advance = new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                if (slide.isRunning() || !isShowing()) return;
                onStart.run();
                startTime = System.nanoTime();
                prompt.setVisible(false);
                slide.start();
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
                slide.stop();
                progress = 0;
                prompt.setVisible(true);
            }
        });
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        MenuArtwork.drawCover(graphics, MenuArtwork.OPENING, getWidth(), getHeight());
        Graphics2D moving = (Graphics2D) graphics.create();
        double eased = progress * progress * (3 - 2 * progress);
        moving.translate(0, -(int) Math.round(eased * getHeight()));
        moving.clipRect(0, 0, getWidth(), getHeight());
        MenuArtwork.drawCover(moving, MenuArtwork.FOREGROUND, getWidth(), getHeight());
        MenuArtwork.drawTitle(moving, getWidth(), getHeight());
        moving.dispose();
    }
}
