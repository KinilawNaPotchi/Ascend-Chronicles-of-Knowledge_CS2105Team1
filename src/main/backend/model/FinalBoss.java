package backend.model;

import java.time.Duration;

public abstract class FinalBoss extends Boss {
    public enum Trigger { FIVE_MISSED_ANSWERS, BATTLE_START_AND_HALF_HP }

    /** Effects that a final boss can apply to the current battle. */
    public interface SkillEffects {
        void healBoss(int minHP, int maxHP);
        void burnPlayer(int damagePerTick, Duration interval, int ticks);
        void fixBossDamagePerHit(int damage, int turns);
    }

    private final Trigger skillTrigger;

    protected FinalBoss(String name, Category category, Trigger skillTrigger) {
        super(name, 100, category, true);
        this.skillTrigger = skillTrigger;
    }

    public final Trigger skillTrigger() {
        return skillTrigger;
    }

    public abstract void useSpecialSkill(SkillEffects effects);
}
