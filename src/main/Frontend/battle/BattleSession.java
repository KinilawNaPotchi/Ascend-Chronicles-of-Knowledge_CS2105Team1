package Frontend.battle;

import backend.battle.BattleManager;
import backend.battle.BattleResourceManager;
import backend.battle.MatchSummary;
import backend.battle.SaveManager;
import backend.model.Boss;
import backend.model.BossManager;
import backend.model.Category;
import backend.model.MainCharacter;

import javax.swing.SwingUtilities;
import java.util.List;
import java.util.concurrent.*;

/** One owner for BattleManager. Presentation can finish between turns without blocking Swing. */
final class BattleSession implements BattleManager.BattleView {
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "ascend-battle");
        thread.setDaemon(true);
        return thread;
    });
    private final BattlePanel panel;
    private final SaveManager saves;
    private final BattleManager battle;
    private ScheduledFuture<?> deadline;
    private boolean resolvingAnswer;
    private CompletableFuture<Void> resultShown;

    BattleSession(BattlePanel panel, SaveManager saves) {
        this.panel = panel;
        this.saves = saves;
        battle = new BattleManager(new BattleResourceManager(), saves);
    }

    void start(Category category, int number, long entranceStarted) {
        command(() -> {
            if (!saves.accountExists()) {
                ui(() -> panel.message("Player save required", "Create a player in TerminalGame, then open this encounter again."));
                return;
            }
            var player = saves.currentPlayer();
            Boss boss = new BossManager().getBoss(category, number);
            var hero = new MainCharacter(player.characterName(), player.level());
            ui(() -> panel.prepare(hero, boss));
            if (!battle.startBattle(category, number, this, entranceStarted)) {
                ui(() -> panel.message("Encounter locked", "Defeat the previous guardian in this dimension first."));
            }
        });
    }

    void answer(String text, long enteredAt) {
        command(() -> battle.submitAnswer(text, enteredAt));
    }

    void skill(BattleManager.Skill skill) {
        command(() -> battle.chooseSkill(skill));
    }

    private void command(Runnable action) {
        worker.execute(() -> runCommand(action));
    }

    private void runCommand(Runnable action) {
        try {
            if (deadline != null) deadline.cancel(false);
            action.run();
            if (worker.isShutdown()) return;
            long delay = battle.nanosUntilUpdate();
            if (delay != Long.MAX_VALUE && !worker.isShutdown()) {
                long due = System.nanoTime() + delay;
                if (battle.getPhase() == BattleManager.Phase.PREVIEW) ui(() -> panel.previewDeadline(due));
                deadline = worker.schedule(() -> runCommand(battle::updateTime),
                        Math.max(0, due - System.nanoTime()), TimeUnit.NANOSECONDS);
            }
        } catch (CancellationException ignored) {
            // Closing the screen releases any pending presentation.
        } catch (RuntimeException failure) {
            battle.leaveBattle();
            if (!worker.isShutdown()) ui(() -> panel.message("Encounter interrupted", failure.toString()));
        }
    }

    void close() {
        worker.execute(() -> {
            if (deadline != null) deadline.cancel(false);
            battle.leaveBattle();
        });
        worker.shutdown();
    }

    private <T> T onScreen(Callable<T> action) {
        FutureTask<T> task = new FutureTask<>(() -> {
            if (worker.isShutdown()) throw new CancellationException();
            return action.call();
        });
        SwingUtilities.invokeLater(task);
        return await(task);
    }

    private void ui(Runnable action) {
        onScreen(() -> { action.run(); return null; });
    }

    private static <T> T await(Future<T> task) {
        try {
            return task.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CancellationException();
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException runtime) throw runtime;
            throw new IllegalStateException(e.getCause());
        }
    }

    @Override public void showDialogue(String text) {
        await(onScreen(() -> panel.dialogue(text)));
    }

    @Override public void showStatus(BattleManager.Status status) {
        ui(() -> panel.arena.status(status));
    }

    @Override public void showPreview(String question) {
        finishAnswerPresentation();
        resolvingAnswer = false;
        ui(() -> panel.preview(question));
    }

    @Override public void showAnswerPrompt(List<String> choices) {
        ui(() -> panel.answerPrompt(choices));
    }

    @Override public void showSkillPrompt() {
        finishAnswerPresentation();
        ui(panel::skillPrompt);
    }

    @Override public void showAnswerResult(BattleManager.AnswerResult result, BattleManager.BattleQuestion q, int damage) {
        if (result == BattleManager.AnswerResult.INVALID_CHOICE) {
            ui(() -> panel.answerPrompt(q.choices()));
            return;
        }
        resolvingAnswer = true;
        var presentation = onScreen(() -> panel.attack(result == BattleManager.AnswerResult.CORRECT, q.answer(), damage));
        resultShown = presentation.resultShown();
        await(presentation.impact());
    }

    private void finishAnswerPresentation() {
        if (resultShown != null) {
            await(resultShown);
            resultShown = null;
        }
    }

    @Override public void showEffect(BattleManager.Effect effect, int amount) {
        // Live burn ticks accrue during answer entry. Their animations must never hold up input.
        var animation = onScreen(() -> panel.effect(effect, amount));
        if (battle.getPhase() != BattleManager.Phase.ANSWER || resolvingAnswer) {
            await(animation);
        }
    }

    @Override public void showBattleEnd(String boss, boolean won) {
        finishAnswerPresentation();
        ui(() -> panel.result(boss, won));
    }

    @Override public void showShard(int level) {
        ui(() -> panel.shard(level));
    }

    @Override public void showMatchSummary(MatchSummary summary) {
        ui(() -> panel.finishResult(summary));
    }
}
