package Frontend.mathportal;

import Frontend.portalselection.BossPortalPanel;
import backend.model.Category;
import java.util.function.IntConsumer;
import java.util.prefs.Preferences;

public class MathPortalPanel extends BossPortalPanel {
    public static final String PROGRESS_KEY = "mathBossesDefeated";

    public MathPortalPanel(Preferences profile, Runnable onBack, IntConsumer onBossSelected) {
        super(Category.MATHEMATICS, profile, onBack, onBossSelected);
    }
}
