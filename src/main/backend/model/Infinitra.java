package backend.model;

public final class Infinitra extends FinalBoss {
    public Infinitra() {
        super("Infinitra", Category.MATHEMATICS, Trigger.FIVE_MISSED_ANSWERS);
    }

    /** Proof by Recovery restores a random amount of the boss's HP. */
    @Override
    public void useSpecialSkill(SkillEffects effects) {
        effects.healBoss(10, 15);
    }
}
