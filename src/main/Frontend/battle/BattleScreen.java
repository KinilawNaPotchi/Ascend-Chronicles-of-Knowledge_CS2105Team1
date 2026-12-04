package Frontend.battle;

import backend.battle.SaveManager;
import Frontend.utils.GameButton;
import backend.model.Category;
import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.Locale;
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
        GameButton.installGameStyle();
        JDialog window = new JDialog(owner, "Ascend • Guardian encounter", Dialog.ModalityType.DOCUMENT_MODAL);
        try {
            BattlePanel panel = new BattlePanel(category, bossNumber, saves, outcome -> {
                window.dispose();
                onExit.accept(outcome);
            });
            window.setContentPane(panel);
            window.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            window.addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent e) { panel.leaveWindow(); }
            });
            window.setMinimumSize(new Dimension(720, 440));
            window.pack();
            window.setLocationRelativeTo(owner);
            window.setVisible(true);
        } catch (IOException e) {
            window.dispose();
            JOptionPane.showMessageDialog(owner, e.getMessage(), "Battle artwork", JOptionPane.ERROR_MESSAGE);
            onExit.accept(BattlePanel.Outcome.LEFT);
        }
    }

    public static void main(String[] args) {
        Category category = args.length > 0 ? Category.valueOf(args[0].toUpperCase(Locale.ROOT)) : Category.MATHEMATICS;
        int number = args.length > 1 ? Integer.parseInt(args[1]) : 1;
        open(null, category, number, new SaveManager(), outcome -> {});
    }
}
