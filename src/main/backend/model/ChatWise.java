package backend.model;

public final class ChatWise extends FinalBoss {
    public ChatWise() {
        super("ChatWise", Category.PROGRAMMING, Trigger.BATTLE_START_AND_HALF_HP);
    }

    /** Runtime Corruption makes each hit on ChatWise deal exactly 3 damage for 3 turns. */
    @Override
    public void useSpecialSkill(SkillEffects effects) {
        effects.fixBossDamagePerHit(3, 3);
    }
}
