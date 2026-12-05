package Frontend.battle;

import backend.battle.BattleManager.Effect;
import backend.battle.BattleManager.Skill;
import backend.battle.MatchSummary;
import backend.battle.SaveManager;
import backend.battle.Story;
import backend.model.Boss;
import backend.model.BossManager;
import backend.model.Category;
import backend.model.MainCharacter;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import static Frontend.battle.BattleArena.*;

/** Single-use battle card. Create and display on Swing's event thread. */
public final class BattlePanel extends JPanel {
    public enum Outcome { VICTORY, DEFEAT, LEFT, NEXT_LEVEL }
    private enum Mode { ENTRANCE, OPENING, READING, ANSWERING, RESOLVING, FEEDBACK, SKILLS, FINALE, SUMMARY, RESULT }
    private static final long ENTRANCE_NANOS = TimeUnit.MILLISECONDS.toNanos(1100);
    private static final long CHARACTER_INTERVAL = TimeUnit.MILLISECONDS.toNanos(32);
    // Give the full line the same three-second reading time as the terminal story.
    private static final long FULL_LINE_HOLD = TimeUnit.SECONDS.toNanos(3);
    private static final long ANSWER_RESULT_HOLD = TimeUnit.SECONDS.toNanos(3);
    private static final int HEADER_SIZE = 26;
    private static final Color TIMER_GREEN = new Color(17, 95, 45), TIMER_BLUE = new Color(21, 71, 150),
            TIMER_VIOLET = new Color(101, 40, 150), TIMER_RED = new Color(164, 33, 40);
    private static final Color STONE_TEXT = new Color(26, 31, 41);
    private static final Color STONE_ACCENT = new Color(44, 58, 29);
    final BattleArena arena;
    private final BattleAudio audio;
    private final BattleSession session;
    private final SaveManager saves;
    private final Consumer<Outcome> onExit;
    private final Boss boss;
    private final int number;
    private final int startingLevel;
    private final JLabel heading = label("", HEADER_SIZE, STONE_ACCENT);
    private final JLabel choicesHeading = label("Actions", HEADER_SIZE, STONE_ACCENT);
    private final JLabel readClock = timerLabel("Reading time remaining");
    private final JLabel answerClock = timerLabel("Answer time elapsed");
    private final JTextArea prompt = new JTextArea();
    private final JTextArea turnDetails = new JTextArea();
    private final AnswerVerdict verdict = new AnswerVerdict();
    private final CardLayout questionCards = new CardLayout();
    private final JPanel questionBody = new JPanel(questionCards);
    private final JPanel actions = new JPanel();
    private final JPanel actionPage = new JPanel(new GridBagLayout());
    private final JScrollPane answerScroll;
    private final JPanel top = new JPanel(new BorderLayout(14, 0));
    private final JPanel questionHeader = new JPanel(new BorderLayout(12, 0));
    private final BattleDeck deck;
    private final Timer pulse;
    private final JButton leave;
    private final List<BattleFinale.Line> closingLines = new ArrayList<>();
    private CompletableFuture<Void> advance;
    private CompletableFuture<Void> feedbackHold;
    private Mode mode = Mode.ENTRANCE;
    private Outcome outcome;
    private MatchSummary summary;
    private String bossName, heroName, question;
    private ShardCutscene shardCutscene;
    private long shardRevealAt;
    private long clockOrigin, previewEnd;
    private long entranceStarted, nextCharacterAt, lineHoldUntil, feedbackUntil;
    private boolean started, closed;
    private int turn;

    public BattlePanel(Category category, int number, SaveManager saves, Consumer<Outcome> onExit) throws IOException {
        super(new BorderLayout());
        this.onExit = onExit;
        this.saves = saves;
        this.number = number;
        boss = new BossManager().getBoss(category, number);
        audio = new BattleAudio(boss);
        startingLevel = saves.accountExists() ? saves.currentPlayer().level() : 1;
        arena = new BattleArena(boss, number, startingLevel, audio);
        session = new BattleSession(this, saves);
        setPreferredSize(new Dimension(960, 580));
        setBackground(INK);

        top.setVisible(false);
        top.setBackground(INK); top.setBorder(new EmptyBorder(7, 14, 7, 12));
        String dimension = category.name().charAt(0) + category.name().substring(1).toLowerCase(Locale.ROOT);
        top.add(label(dimension + "   /   Guardian " + number, 19, PALE), BorderLayout.WEST);
        leave = new JButton("Leave");
        leave.setUI(new BasicButtonUI());
        styleButton(leave, this::exit);
        top.add(leave, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);
        add(arena, BorderLayout.CENTER);

        questionHeader.setOpaque(false);
        questionHeader.add(readClock, BorderLayout.WEST);
        questionHeader.add(heading, BorderLayout.CENTER);
        styleBody(prompt);
        styleBody(turnDetails);
        prompt.setMargin(new Insets(0,0,2,6));
        verdict.setForeground(STONE_TEXT);
        questionBody.setOpaque(false);
        questionBody.add(scroller(prompt), "question");
        questionBody.add(verdict, "verdict");
        // Bounds of the flat stone faces in the quarter-size PNGs, inside the moss and margins.
        var questionPanel = new BattleTextPanel("questionContainer.png", new Rectangle(32, 40, 736, 328),
                questionHeader, questionBody);
        actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
        actions.setOpaque(false);
        actionPage.setOpaque(false);
        GridBagConstraints rows = new GridBagConstraints();
        rows.weightx = 1;
        rows.fill = GridBagConstraints.HORIZONTAL;
        actionPage.add(actions, rows);
        answerScroll = scroller(actionPage);
        answerScroll.getViewport().addChangeListener(e -> resizeChoices());
        JPanel answerHeader = new JPanel();
        answerHeader.setLayout(new BoxLayout(answerHeader, BoxLayout.LINE_AXIS));
        answerHeader.setOpaque(false);
        choicesHeading.setMinimumSize(new Dimension(0, choicesHeading.getPreferredSize().height));
        answerHeader.add(choicesHeading);
        answerHeader.add(Box.createHorizontalStrut(6));
        answerHeader.add(answerClock);
        var choicesPanel = new BattleTextPanel("choicesContainer.png", new Rectangle(20, 40, 731, 553),
                answerHeader, answerScroll);
        deck = new BattleDeck(questionPanel, choicesPanel);
        deck.setVisible(false);
        arena.installDeck(deck);
        pulse = new Timer(24, e -> tick());
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) == 0) return;
            if (isShowing() && !started && !closed) {
                started = true;
                entranceStarted = System.nanoTime();
                pulse.start();
            } else if (!isShowing() && started) {
                close();
            }
        });
    }

    private void tick() {
        if (mode == Mode.SUMMARY) {
            arena.repaint();
            return;
        }
        long now = System.nanoTime();
        if (mode == Mode.FINALE && shardRevealAt != 0 && now - shardRevealAt >= 0) {
            audio.shardObtained();
            shardRevealAt = 0;
        }
        if (mode == Mode.FINALE && arena.finaleFinished(now)) {
            showSummary();
            return;
        }
        if (mode == Mode.ENTRANCE) {
            double progress = Math.min(1, (double) (now - entranceStarted) / ENTRANCE_NANOS);
            arena.setEntranceProgress(progress);
            if (progress == 1) {
                mode = Mode.OPENING;
                session.start(boss, number, entranceStarted);
            }
        } else if (mode == Mode.OPENING && advance != null) {
            if (lineHoldUntil == 0 && now - nextCharacterAt >= 0) {
                if (arena.revealCharacter()) lineHoldUntil = now + FULL_LINE_HOLD;
                nextCharacterAt = Math.max(now, nextCharacterAt + CHARACTER_INTERVAL);
            } else if (lineHoldUntil != 0 && now - lineHoldUntil >= 0) {
                advance.complete(null);
                advance = null;
            }
        }
        deck.tick(now);
        if (feedbackHold != null && now - feedbackUntil >= 0) {
            feedbackHold.complete(null);
            feedbackHold = null;
        }
        if (mode == Mode.ANSWERING) {
            for (Component c : actions.getComponents()) {
                if (c instanceof ChoiceButton b) b.updateHover(now);
            }
        }
        arena.tick();
        updateClock();
    }

    private static JScrollPane scroller(Component component) {
        JScrollPane pane = new JScrollPane(component, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pane.setBorder(null); pane.setOpaque(false); pane.getViewport().setOpaque(false);
        pane.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        pane.getVerticalScrollBar().setUnitIncrement(18);
        return pane;
    }

    private static JLabel label(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(PIXEL.deriveFont((float) size)); label.setForeground(color);
        return label;
    }

    private static JLabel timerLabel(String description) {
        JLabel timer = label("", 36, TIMER_RED);
        timer.setIcon(new Hourglass());
        timer.setOpaque(false);
        timer.setVisible(false);
        timer.getAccessibleContext().setAccessibleDescription(description);
        return timer;
    }

    private static void styleBody(JTextArea body) {
        body.setFont(BODY_FONT);
        body.setForeground(STONE_TEXT);
        body.setOpaque(false);
        body.setEditable(false);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
    }

    private static JButton button(String text, Runnable run) {
        JButton b = new JButton(text);
        styleButton(b, run);
        return b;
    }

    private static void styleButton(JButton b, Runnable run) {
        b.setFont(PIXEL.deriveFont(16f)); b.setForeground(PALE); b.setBackground(INK);
        b.setOpaque(true);
        b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,3,1,0,LILAC),
                new EmptyBorder(3,10,3,10)));
        b.addActionListener(e -> run.run());
    }

    void prepare(MainCharacter hero, Boss boss) {
        arena.prepare(hero, boss);
        bossName = boss.getName();
        heroName = hero.getName().isBlank() ? "Traveler" : hero.getName();
    }

    private void page(Mode next, String title, String body, String actionTitle) {
        mode = next;
        arena.setDialogue(null);
        top.setVisible(true);
        deck.setVisible(true);
        questionHeader.setVisible(next != Mode.FEEDBACK);
        questionCards.show(questionBody, next == Mode.FEEDBACK ? "verdict" : "question");
        JComponent answerBody = next == Mode.FEEDBACK ? turnDetails : actionPage;
        if (answerScroll.getViewport().getView() != answerBody) answerScroll.setViewportView(answerBody);
        answerScroll.setVisible(next != Mode.READING);
        answerScroll.getVerticalScrollBar().setValue(0);
        leave.setEnabled(next != Mode.RESOLVING && next != Mode.FEEDBACK && outcome == null);
        heading.setText(title); prompt.setText(body); prompt.setCaretPosition(0);
        choicesHeading.setText(actionTitle);
        actions.removeAll();
        if (actions.getLayout() instanceof ChoiceLayout) actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
        actions.revalidate(); actions.repaint();
        updateClock();
    }

    private JButton action(String caption, Runnable run) {
        JButton b = button(caption, run);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, b.getPreferredSize().height));
        addAction(b);
        return b;
    }

    private void addAction(JButton b) {
        b.setAlignmentX(LEFT_ALIGNMENT);
        actions.add(b); actions.add(Box.createVerticalStrut(3));
        actions.revalidate();
    }

    CompletableFuture<Void> dialogue(String text) {
        if (outcome != null) {
            // Collect both speakers before presenting the ending, including any shard award.
            // The encounter delivers the boss's closing line followed by the hero's reply.
            var speaker = closingLines.isEmpty() ? BattleAudio.Speaker.BOSS : BattleAudio.Speaker.HERO;
            closingLines.add(new BattleFinale.Line(text, speaker));
            return CompletableFuture.completedFuture(null);
        }
        audio.opening();
        audio.dialogue(dialogueSpeaker(text));
        advance = new CompletableFuture<>();
        arena.beginTyping(text);
        nextCharacterAt = System.nanoTime();
        lineHoldUntil = 0;
        return advance;
    }

    private BattleAudio.Speaker dialogueSpeaker(String text) {
        if (text.startsWith(heroName + ": ")) return BattleAudio.Speaker.HERO;
        if (text.startsWith(bossName + ": ")) return BattleAudio.Speaker.BOSS;
        return null;
    }

    void preview(String text) {
        turn++;
        arena.showMeters();
        question = text;
        previewEnd = 0;
        clockOrigin = System.nanoTime();
        page(Mode.READING, "Question " + turn, text, "");
        deck.slideIn(System.nanoTime());
    }

    void previewDeadline(long deadline) { previewEnd = deadline; updateClock(); }

    void answerPrompt(List<String> choices) {
        if (mode != Mode.ANSWERING) clockOrigin = System.nanoTime();
        page(Mode.ANSWERING, "Question " + turn, question, choices.isEmpty() ? "Answer" : "Choices");
        if (choices.isEmpty()) {
            JTextField input = new JTextField();
            input.setFont(BODY_FONT);
            actions.add(input);
            Runnable submit = () -> {
                if (input.getText().isBlank()) { input.requestFocusInWindow(); return; }
                answer(input.getText());
            };
            input.addActionListener(e -> submit.run());
            action("Submit answer", submit);
            input.requestFocusInWindow();
        } else {
            actions.setLayout(new ChoiceLayout());
            for (int i = 0; i < choices.size(); i++) {
                String key = String.valueOf((char) ('a'+i));
                ChoiceButton b = new ChoiceButton(key, choices.get(i), () -> answer(key));
                actions.add(b);
                if (i == 0) b.requestFocusInWindow();
            }
            resizeChoices();
        }
        actions.revalidate(); actions.repaint();
    }

    private void resizeChoices() {
        if (actions.getLayout() instanceof ChoiceLayout layout)
            layout.fit(actions, answerScroll.getViewport().getExtentSize());
    }

    private void answer(String value) {
        if (mode != Mode.ANSWERING || closed) return;
        long arrival = System.nanoTime();
        page(Mode.RESOLVING, heading.getText(), question, "Resolving answer");
        session.answer(value, arrival);
    }

    void skillPrompt() {
        arena.ready();
        page(Mode.SKILLS, "Skill ready", "Use your charge now or keep it for a later turn.", "Choose a skill");
        SkillButton heal = new SkillButton(Skill.HEAL, () -> skill(Skill.HEAL));
        addAction(heal);
        addAction(new SkillButton(Skill.DAMAGE, () -> skill(Skill.DAMAGE)));
        action("Skip", () -> skill(Skill.SKIP));
        heal.requestFocusInWindow();
    }

    private void skill(Skill choice) {
        if (mode != Mode.SKILLS || closed) return;
        page(Mode.RESOLVING, "Skill", choice == Skill.SKIP ? "Charge retained." : "Skill activated.", "Resolving turn");
        session.skill(choice);
    }

    record AnswerPresentation(CompletableFuture<Void> impact, CompletableFuture<Void> resultShown) {}

    AnswerPresentation attack(boolean correct, int damage) {
        audio.verdict(correct);
        String feedback = (correct ? bossName : heroName) + " loses " + damage + " HP.";
        verdict.setText(correct ? "Correct!" : "Incorrect.");
        page(Mode.FEEDBACK, "", "", "Turn details");
        turnDetails.setText(feedback);
        turnDetails.setCaretPosition(0);
        feedbackHold = new CompletableFuture<>();
        feedbackUntil = System.nanoTime() + ANSWER_RESULT_HOLD;
        return new AnswerPresentation(arena.animate(correct ? Motion.STAR : Motion.SIGIL, !correct, damage), feedbackHold);
    }

    CompletableFuture<Void> effect(Effect effect, int amount) {
        Motion motion;
        boolean onHero = false;
        String text;
        switch (effect) {
            case PASSIVE_HEAL -> { motion = Motion.PASSIVE; text = bossName + " recovers " + amount + " HP after two misses."; }
            case PROOF_BY_RECOVERY -> { motion = Motion.PROOF; text = bossName + " uses Proof by Recovery. +" + amount + " HP."; }
            case MC_HEAL -> { motion = Motion.HEAL; onHero = true; text = heroName + " heals " + amount + " HP."; }
            case MC_DAMAGE -> { motion = Motion.STRIKE; text = heroName + " strikes " + bossName + " for " + amount + " HP."; }
            case BURN_STARTED -> { motion = Motion.FLAME; onHero = true; arena.burn(amount); text = "Thermal Burn afflicts " + heroName + ". Lose 1 HP every 3 seconds of answer time."; }
            case BURN_DAMAGE -> { motion = Motion.BURN; onHero = true; text = "Thermal Burn   /   −" + amount + " HP"; }
            case BURN_ENDED -> { motion = Motion.EXPIRE; onHero = true; arena.burn(0); text = "Thermal Burn expired."; }
            case CORRUPTION_STARTED -> { motion = Motion.SHIELD; arena.corruption(amount); text = bossName + " activates Runtime Corruption. Each hit deals 3 damage for " + amount + " turns."; }
            case CORRUPTION_ENDED -> { motion = Motion.EXPIRE; arena.corruption(0); text = "Runtime Corruption expired."; }
            default -> throw new IllegalArgumentException("Unknown effect " + effect);
        }
        if (mode == Mode.OPENING) arena.setDialogue(text);
        else if (mode == Mode.ANSWERING) choicesHeading.setText("Your answer   /   " + text);
        else if (mode == Mode.FEEDBACK) {
            // A passive can fire after impact, while the question stone still shows the answer result.
            choicesHeading.setText("Battle effect");
            turnDetails.insert(text + "\n", 0);
            turnDetails.setCaretPosition(0);
        }
        else page(Mode.RESOLVING, "Battle effect", text, "Skill effect");
        return arena.animate(motion, onHero, amount);
    }

    void result(String boss, boolean won) {
        outcome = won ? Outcome.VICTORY : Outcome.DEFEAT;
        leave.setEnabled(false);
    }

    void shard(int newLevel, int collected, List<Story.Line> lines) {
        try {
            shardCutscene = new ShardCutscene(boss.getCategory(), collected, startingLevel, newLevel);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        closingLines.clear();
        for (var line : lines) {
            String speaker = line.speaker().equals("MC") ? heroName : line.speaker();
            var voice = switch (line.speaker()) {
                case "MC" -> BattleAudio.Speaker.HERO;
                case "Remnis", "The Cosmic Arbiter" -> BattleAudio.Speaker.GUARDIAN;
                default -> BattleAudio.Speaker.NARRATOR;
            };
            closingLines.add(new BattleFinale.Line(speaker + ": " + line.text(), voice));
        }
    }

    void finishResult(MatchSummary summary) {
        if (closed || this.summary != null) return;
        this.summary = summary;
        mode = Mode.FINALE;
        top.setVisible(false);
        deck.setVisible(false);
        long now = System.nanoTime();
        audio.finale(outcome == Outcome.VICTORY);
        if (shardCutscene != null) shardRevealAt = now + shardCutscene.revealTime();
        arena.showFinale(new BattleFinale(outcome == Outcome.VICTORY, shardCutscene, closingLines, now));
        revalidate();
    }

    private void showSummary() {
        mode = Mode.SUMMARY;
        audio.summary(outcome == Outcome.VICTORY);
        Runnable nextLevel = summary.victory() && !boss.isFinalBoss() ? () -> exit(Outcome.NEXT_LEVEL) : null;
        var results = new BattleSummaryPanel(bossName, number, summary, nextLevel, this::exit);
        arena.showSummary(results);
        revalidate();
        repaint();
        results.focusPrimaryAction();
        if (shardCutscene != null && shardCutscene.collected == 3) {
            try {
                saves.completeScene(Story.Scene.ENDING);
            } catch (UncheckedIOException error) {
                JOptionPane.showMessageDialog(this, error.getMessage(), "Could not save ending progress", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    void message(String title, String text) {
        audio.close();
        page(Mode.RESULT, title, text, "Encounter");
        action("Return", this::exit);
    }

    private void updateClock() {
        boolean reading = mode == Mode.READING, answering = mode == Mode.ANSWERING;
        readClock.setVisible(reading);
        answerClock.setVisible(answering);
        if (!reading && !answering) return;
        JLabel clock = reading ? readClock : answerClock;
        long now = System.nanoTime();
        long elapsed = Math.max(0, now - clockOrigin);
        clock.setForeground(reading
                ? (elapsed / TimeUnit.MILLISECONDS.toNanos(500) % 2 == 0 ? TIMER_RED : Color.WHITE)
                : answerTimerColor(elapsed));
        long seconds = reading ? Math.max(0, previewEnd - now + 999_999_999L) / 1_000_000_000L
                : TimeUnit.NANOSECONDS.toSeconds(elapsed);
        String time = reading && previewEnd == 0 ? "…" : "%d:%02d".formatted(seconds/60, seconds%60);
        clock.setText(time);
    }

    private static Color answerTimerColor(long elapsed) {
        if (elapsed <= TimeUnit.SECONDS.toNanos(10)) return TIMER_GREEN;
        if (elapsed <= TimeUnit.SECONDS.toNanos(30)) return TIMER_BLUE;
        if (elapsed <= TimeUnit.SECONDS.toNanos(60)) return TIMER_VIOLET;
        return TIMER_RED;
    }

    void leaveWindow() {
        if (mode == Mode.FINALE) showSummary();
        else if (leave.isEnabled() || mode == Mode.RESULT || mode == Mode.SUMMARY) exit();
    }

    private void exit() {
        exit(outcome == null ? Outcome.LEFT : outcome);
    }

    private void exit(Outcome destination) {
        if (closed) return;
        close();
        onExit.accept(destination);
    }

    private void close() {
        if (closed) return;
        closed = true;
        audio.close();
        pulse.stop(); session.close(); arena.cancel();
        if (feedbackHold != null) feedbackHold.cancel(false);
        if (advance != null) advance.cancel(false);
    }

    private static final class Hourglass implements Icon {
        public int getIconWidth() { return 18; }
        public int getIconHeight() { return 18; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            g.setColor(c.getForeground());
            g.fillRect(x+1,y,14,3); g.fillRect(x+1,y+15,14,3);
            for (int row=0; row<6; row++) {
                int inset = Math.min(row,5-row)*2;
                g.fillRect(x+3+inset,y+3+row*2,2,2);
                g.fillRect(x+11-inset,y+3+row*2,2,2);
            }
        }
    }
}
