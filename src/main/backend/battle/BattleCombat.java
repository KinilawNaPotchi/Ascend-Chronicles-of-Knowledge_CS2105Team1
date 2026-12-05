package backend.battle;

import backend.battle.BattleManager.BattleView;
import backend.battle.BattleManager.Effect;
import backend.battle.BattleManager.Skill;
import backend.battle.BattleManager.Status;
import backend.model.FinalBoss;
import backend.model.FinalBoss.Trigger;
import java.time.Duration;
import java.util.Random;
import static java.util.concurrent.TimeUnit.SECONDS;

/** HP, meters and effects for one battle. All time amounts are in nanoseconds. */
final class BattleCombat implements FinalBoss.SkillEffects {
    private static final int FULL_SPECIAL_METER = 5;
    private final BattleHealth health;
    private final FinalBoss finalBoss;
    private final Random random;
    private final BattleView view;
    private int skill;
    private int misses;
    private int special;
    private int burnTicksLeft;
    private int burnDamage;
    private long burnInterval;
    private long timeToTick;
    private int corruptionTurns;
    private int corruptedDamage;
    private boolean crossedHalfHP;
    private boolean corruptionQueued;

    BattleCombat(BattleHealth health, Random random, BattleView view) {
        this.health = health;
        this.finalBoss = health.finalBoss();
        this.random = random;
        this.view = view;
        if (triggersOn(Trigger.BATTLE_START_AND_HALF_HP)) {
            finalBoss.useSpecialSkill(this);
        }
    }

    private boolean triggersOn(Trigger trigger) {
        return finalBoss != null && finalBoss.skillTrigger() == trigger;
    }

    Status status(String characterName) {
        return new Status(characterName, health.getMainCharacterHP(), health.getBossName(),
                health.getBossHP(), skill, misses, triggersOn(Trigger.FIVE_MISSED_ANSWERS),
                special, burnTicksLeft, corruptionTurns);
    }

    int dealAnswerDamage(boolean correct, long elapsed) {
        if (!correct) return health.damageMainCharacter(10);
        int damage;
        if (elapsed <= SECONDS.toNanos(10)) {
            damage = 10;
        } else if (elapsed <= SECONDS.toNanos(30)) {
            damage = random.nextInt(7, 10);
        } else if (elapsed <= SECONDS.toNanos(60)) {
            damage = random.nextInt(4, 7);
        } else {
            damage = 3;
        }
        return damageBoss(damage);
    }

    private int damageBoss(int amount) {
        int before = health.getBossHP();
        int lost = health.damageBoss(corruptionTurns > 0 ? corruptedDamage : amount);
        if (triggersOn(Trigger.BATTLE_START_AND_HALF_HP) && !crossedHalfHP && before > 50 && health.getBossHP() <= 50) {
            crossedHalfHP = true;
            corruptionQueued = true;
        }
        return lost;
    }

    void updateMeters(boolean correct) {
        if (correct) {
            misses = 0;
            skill = Math.min(3, skill + 1);
            return;
        }
        if (!skillReady()) skill = 0;
        misses++;
        if (triggersOn(Trigger.FIVE_MISSED_ANSWERS)) {
            special = Math.min(FULL_SPECIAL_METER, special + 1);
        }
        if (health.isBattleOver()) return;
        if (misses == 2) {
            misses = 0;
            view.showEffect(Effect.PASSIVE_HEAL, health.healBoss(5));
        }
        useChargedSkillIfReady();
    }

    private void useChargedSkillIfReady() {
        if (special == FULL_SPECIAL_METER && burnTicksLeft == 0) {
            special = 0;
            finalBoss.useSpecialSkill(this);
        }
    }

    boolean skillReady() {
        return skill == 3;
    }

    void useSkill(Skill choice) {
        if (choice == Skill.SKIP) return;
        skill = 0;
        int amount = random.nextInt(10, 16);
        if (choice == Skill.HEAL) {
            view.showEffect(Effect.MC_HEAL, health.healMainCharacter(amount));
        } else {
            view.showEffect(Effect.MC_DAMAGE, damageBoss(amount));
        }
    }

    void finishTurn() {
        if (corruptionTurns > 0) {
            corruptionTurns--;
            if (corruptionTurns == 0) {
                view.showEffect(Effect.CORRUPTION_ENDED, 0);
            }
        }
        if (corruptionQueued && corruptionTurns == 0 && !health.isBattleOver()) {
            corruptionQueued = false;
            finalBoss.useSpecialSkill(this);
        }
    }

    @Override
    public void healBoss(int minHP, int maxHP) {
        int recovered = health.healBoss(random.nextInt(minHP, maxHP + 1));
        view.showEffect(Effect.PROOF_BY_RECOVERY, recovered);
    }

    @Override
    public void fixBossDamagePerHit(int damage, int turns) {
        corruptedDamage = damage;
        corruptionTurns = turns;
        view.showEffect(Effect.CORRUPTION_STARTED, corruptionTurns);
    }

    @Override
    public void burnPlayer(int damagePerTick, Duration interval, int ticks) {
        burnDamage = damagePerTick;
        burnTicksLeft = ticks;
        burnInterval = interval.toNanos();
        timeToTick = burnInterval;
        view.showEffect(Effect.BURN_STARTED, burnTicksLeft);
    }

    long nanosUntilTick() {
        return burnTicksLeft == 0 ? Long.MAX_VALUE : timeToTick;
    }

    void advanceBurn(long elapsed) {
        // A delayed UI update can cover several ticks, even the start of a queued burn.
        while (burnTicksLeft > 0 && elapsed >= timeToTick) {
            elapsed -= timeToTick;
            timeToTick = burnInterval;
            burnTicksLeft--;
            view.showEffect(Effect.BURN_DAMAGE, health.damageMainCharacter(burnDamage));
            if (burnTicksLeft == 0) view.showEffect(Effect.BURN_ENDED, 0);
            if (health.isBattleOver()) return;
            if (burnTicksLeft == 0) useChargedSkillIfReady();
        }
        if (burnTicksLeft > 0) timeToTick -= elapsed;
    }
}
