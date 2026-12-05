package Frontend.battle;

import Frontend.mainmenu.MainMenu;
import Frontend.utils.FontManager;
import backend.battle.SaveManager;
import backend.model.Category;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/** Standalone entry and the window that a portal's boss-selection callback can open. */
public final class BattleScreen {
    private BattleScreen() {}

    public static void open(Window owner, Category category, int bossNumber, SaveManager saves,
                            Consumer<BattlePanel.Outcome> onExit) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> open(owner, category, bossNumber, saves, onExit));
            return;
        }
        BattlePanel.Outcome outcome;
        int tier = bossNumber;
        do {
            outcome = showEncounter(owner, category, tier++, saves);
        } while (outcome == BattlePanel.Outcome.NEXT_LEVEL);
        onExit.accept(outcome);
        if (outcome != BattlePanel.Outcome.LEFT) returnToMainMenu(owner);
    }

    private static BattlePanel.Outcome showEncounter(Window owner, Category category, int bossNumber, SaveManager saves) {
        GraphicsConfiguration screen = owner != null ? owner.getGraphicsConfiguration()
                : GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration();
        JDialog window = new JDialog(owner, "Ascend • Guardian encounter", Dialog.ModalityType.DOCUMENT_MODAL, screen);
        window.setUndecorated(true);
        var result = new AtomicReference<>(BattlePanel.Outcome.LEFT);
        try {
            BattlePanel panel = new BattlePanel(category, bossNumber, saves, outcome -> {
                result.set(outcome);
                window.dispose();
            });
            window.setContentPane(panel);
            window.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            window.addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent e) { panel.leaveWindow(); }
            });
            JRootPane root = window.getRootPane();
            root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "leaveBattle");
            root.getActionMap().put("leaveBattle", new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) { panel.leaveWindow(); }
            });
            window.setBounds(screen.getBounds());
            window.setVisible(true);
        } catch (IOException e) {
            window.dispose();
            JOptionPane.showMessageDialog(owner, e.getMessage(), "Battle artwork", JOptionPane.ERROR_MESSAGE);
        }
        return result.get();
    }

    private static void returnToMainMenu(Window owner) {
        for (Window window = owner; window != null; window = window.getOwner()) {
            if (window instanceof MainMenu menu) {
                menu.showMainMenu();
                menu.setVisible(true);
                menu.toFront();
                return;
            }
        }
        FontManager.applyGlobalFont();
        MainMenu menu = new MainMenu();
        menu.showMainMenu();
        menu.setVisible(true);
    }

    public static void main(String[] args) {
        Category category = args.length > 0 ? Category.valueOf(args[0].toUpperCase(Locale.ROOT)) : Category.MATHEMATICS;
        int number = args.length > 1 ? Integer.parseInt(args[1]) : 1;
        open(null, category, number, new SaveManager(), outcome -> {});
    }
}
