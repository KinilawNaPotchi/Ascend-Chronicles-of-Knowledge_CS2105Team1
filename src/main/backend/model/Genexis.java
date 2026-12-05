package backend.model;

import java.time.Duration;

public final class Genexis extends FinalBoss {
    public Genexis() {
        super("GENEXIS", Category.SCIENCE, Trigger.FIVE_MISSED_ANSWERS);
    }

    /** Thermal Burn damages the player every three seconds of answer time. */
    @Override
    public void useSpecialSkill(SkillEffects effects) {
        effects.burnPlayer(1, Duration.ofSeconds(3), 20);
    }
}
