package Frontend.battle;

import backend.battle.BattleManager.Effect;
import backend.battle.BattleManager.Skill;
import backend.battle.SaveManager;
import backend.model.Boss;
import backend.model.Category;
import backend.model.MainCharacter;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import static Frontend.battle.BattleArena.*;

/** Single-use battle card. Create and display on Swing's event thread. */
public final class BattlePanel extends JPanel {
    public enum Outcome { VICTORY, DEFEAT, LEFT }
    private enum Mode { DIALOGUE, READING, ANSWERING, RESOLVING, SKILLS, RESULT }
    final BattleArena arena;
    private final BattleSession session;
    private final Consumer<Outcome> onExit;
    private final Category category;
    private final int number;
    private final JLabel heading = label("", 17, MINT);
    private final JLabel choicesHeading = label("Actions", 16, GOLD);
    private final JLabel clock = label("", 18, GOLD);
    private final JTextArea prompt = new JTextArea();
    private final JPanel actions = new JPanel();
    private final JScrollPane answerScroll;
    private final Timer pulse;
    private final JButton leave;
    private CompletableFuture<Void> advance;
    private Mode mode = Mode.DIALOGUE;
    private Outcome outcome;
    private String bossName, heroName, question, lastAnswer, reward;
    private long clockOrigin, previewEnd;
    private boolean started, closed;
    private int turn;

    public BattlePanel(Category category, int number, SaveManager saves, Consumer<Outcome> onExit) throws IOException {
        super(new BorderLayout());
        this.onExit = onExit;
        this.category = category;
        this.number = number;
        arena = new BattleArena(category);
        session = new BattleSession(this, saves);
        setPreferredSize(new Dimension(960, 580));
        setBackground(INK);

        JPanel top = new JPanel(new BorderLayout(14, 0));
        top.setBackground(INK); top.setBorder(new EmptyBorder(7, 14, 7, 12));
        String dimension = category.name().charAt(0) + category.name().substring(1).toLowerCase(Locale.ROOT);
        top.add(label(dimension + "   /   Guardian " + number, 19, PALE), BorderLayout.WEST);
        clock.setIcon(new Hourglass());
        clock.setHorizontalAlignment(SwingConstants.RIGHT);
        top.add(clock, BorderLayout.CENTER);
        leave = button("Leave", this::exit);
        top.add(leave, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);
        add(arena, BorderLayout.CENTER);

        JPanel deck = new JPanel(new GridLayout(1, 2, 4, 0));
        deck.setBackground(MINT.darker());
        deck.setBorder(BorderFactory.createMatteBorder(3, 0, 0, 0, MINT));
        deck.setPreferredSize(new Dimension(0, 180));
        prompt.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 17));
        prompt.setForeground(PALE); prompt.setBackground(PANEL);
        prompt.setEditable(false); prompt.setLineWrap(true); prompt.setWrapStyleWord(true);
        prompt.setMargin(new Insets(0,0,2,6));
        deck.add(section(heading, scroller(prompt)));
        actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
        actions.setBackground(PANEL);
        JPanel actionPage = new JPanel(new BorderLayout());
        actionPage.setBackground(PANEL); actionPage.add(actions, BorderLayout.NORTH);
        answerScroll = scroller(actionPage);
        answerScroll.getViewport().addChangeListener(e -> resizeChoices());
        deck.add(section(choicesHeading, answerScroll));
        add(deck, BorderLayout.SOUTH);
        pulse = new Timer(24, e -> { arena.tick(); updateClock(); });
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) == 0) return;
            if (isShowing() && !started && !closed) {
                started = true;
                pulse.start();
                session.start(this.category, this.number);
            } else if (!isShowing() && started) {
                close();
            }
        });
    }

    private static JPanel section(JLabel title, Component body) {
        JPanel box = new JPanel(new BorderLayout(0, 8));
        box.setBackground(PANEL); box.setBorder(new EmptyBorder(10,16,10,12));
        box.add(title, BorderLayout.NORTH); box.add(body, BorderLayout.CENTER);
        return box;
    }

    private static JScrollPane scroller(Component component) {
        JScrollPane pane = new JScrollPane(component, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        pane.setBorder(null); pane.getViewport().setBackground(PANEL);
        pane.getVerticalScrollBar().setUnitIncrement(18);
        return pane;
    }

    private static JLabel label(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(PIXEL.deriveFont((float) size)); label.setForeground(color);
        return label;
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
        leave.setEnabled(next != Mode.RESOLVING && outcome == null);
        heading.setText(title); prompt.setText(body); prompt.setCaretPosition(0);
        choicesHeading.setText(actionTitle);
        actions.removeAll(); actions.revalidate(); actions.repaint();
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
        page(Mode.DIALOGUE, outcome == null ? "Encounter" : resultTitle(), text, "Dialogue");
        advance = new CompletableFuture<>();
        var line = advance;
        action("Continue", () -> {
            if (!line.isDone()) { actions.removeAll(); actions.repaint(); line.complete(null); }
        }).requestFocusInWindow();
        return line;
    }

    void preview(String text) {
        turn++;
        question = text;
        previewEnd = 0;
        page(Mode.READING, "Turn " + turn + "   /   Question", text, "Reading phase");
        actions.add(label("Choices appear after reading.", 16, PALE));
        if (lastAnswer != null) {
            actions.add(Box.createVerticalStrut(10));
            JTextArea recap = new JTextArea(lastAnswer);
            recap.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
            recap.setForeground(PALE); recap.setOpaque(false);
            recap.setLineWrap(true); recap.setWrapStyleWord(true); recap.setEditable(false);
            actions.add(recap);
        }
    }

    void previewDeadline(long deadline) { previewEnd = deadline; updateClock(); }

    void answerPrompt(List<String> choices) {
        if (mode != Mode.ANSWERING) clockOrigin = System.nanoTime();
        page(Mode.ANSWERING, "Turn " + turn + "   /   Question", question, "Your answer");
        if (choices.isEmpty()) {
            JTextField input = new JTextField();
            input.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
            actions.add(input);
            Runnable submit = () -> {
                if (input.getText().isBlank()) { input.requestFocusInWindow(); return; }
                answer(input.getText());
            };
            input.addActionListener(e -> submit.run());
            action("Submit answer", submit);
            input.requestFocusInWindow();
        } else {
            for (int i = 0; i < choices.size(); i++) {
                String key = String.valueOf((char) ('a'+i));
                ChoiceButton b = new ChoiceButton(key, choices.get(i), () -> answer(key));
                addAction(b);
                if (i == 0) b.requestFocusInWindow();
            }
            resizeChoices();
        }
        actions.revalidate(); actions.repaint();
    }

    private void resizeChoices() {
        int width = answerScroll.getViewport().getExtentSize().width;
        boolean changed = false;
        if (width > 0) for (Component c : actions.getComponents()) {
            if (c instanceof ChoiceButton choice && choice.fit(width)) changed = true;
        }
        if (changed) {
            actions.invalidate();
            actions.revalidate();
        }
    }

    private static final class ChoiceButton extends JButton {
        private final JLabel letter;
        private final JTextArea words = new JTextArea() {
            @Override public boolean contains(int x, int y) { return false; }
        };
        private int measuredWidth;

        ChoiceButton(String key, String text, Runnable submit) {
            styleButton(this, submit);
            setLayout(new BorderLayout(8, 0));
            letter = label(key.toUpperCase(Locale.ROOT), 16, GOLD);
            add(letter, BorderLayout.WEST);
            words.setForeground(PALE); words.setOpaque(false);
            words.setEditable(false); words.setFocusable(false);
            words.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
            words.setLineWrap(true); words.setWrapStyleWord(true); words.setText(text);
            add(words, BorderLayout.CENTER);
            getAccessibleContext().setAccessibleName(key + ". " + text);
        }

        boolean fit(int width) {
            if (measuredWidth == width) return false;
            measuredWidth = width;
            Insets edge = getInsets();
            int available = width - edge.left - edge.right - letter.getPreferredSize().width - 8;
            words.setSize(Math.max(1, available), Short.MAX_VALUE);
            int height = edge.top + edge.bottom + Math.max(words.getPreferredSize().height, letter.getPreferredSize().height);
            setPreferredSize(new Dimension(1, height));
            setMinimumSize(new Dimension(1, height));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
            return true;
        }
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
        action("Heal", () -> skill(Skill.HEAL)).requestFocusInWindow();
        action("Damage", () -> skill(Skill.DAMAGE));
        action("Skip", () -> skill(Skill.SKIP));
    }

    private void skill(Skill choice) {
        if (mode != Mode.SKILLS || closed) return;
        page(Mode.RESOLVING, "Skill", choice == Skill.SKIP ? "Charge retained." : "Skill activated.", "Resolving turn");
        session.skill(choice);
    }

    CompletableFuture<Void> attack(boolean correct, String solution, int damage) {
        String feedback = correct ? bossName + " loses " + damage + " HP."
                : "The answer was " + solution + ". " + heroName + " loses " + damage + " HP.";
        lastAnswer = (correct ? "Correct. " : "Incorrect. ") + feedback;
        page(Mode.RESOLVING, correct ? "Correct" : "Incorrect", feedback, "Attack");
        return arena.animate(correct ? Motion.STAR : Motion.SIGIL, !correct, damage);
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
            case BURN_STARTED -> { motion = Motion.FLAME; onHero = true; arena.burn(true); text = "Thermal Burn afflicts " + heroName + "."; }
            case BURN_DAMAGE -> { motion = Motion.BURN; onHero = true; text = "Thermal Burn   /   −" + amount + " HP"; }
            case BURN_ENDED -> { motion = Motion.EXPIRE; onHero = true; arena.burn(false); text = "Thermal Burn expired."; }
            case CORRUPTION_STARTED -> { motion = Motion.SHIELD; arena.corruption(amount); text = bossName + " activates Runtime Corruption for " + amount + " turns."; }
            case CORRUPTION_ENDED -> { motion = Motion.EXPIRE; arena.corruption(0); text = "Runtime Corruption expired."; }
            default -> throw new IllegalArgumentException("Unknown effect " + effect);
        }
        if (mode == Mode.ANSWERING) choicesHeading.setText("Your answer   /   " + text);
        else page(Mode.RESOLVING, "Battle effect", text, "Skill effect");
        return arena.animate(motion, onHero, amount);
    }

    void result(String boss, boolean won) {
        outcome = won ? Outcome.VICTORY : Outcome.DEFEAT;
        leave.setEnabled(false);
    }

    private String resultTitle() { return outcome == Outcome.VICTORY ? "Victory" : "Defeat"; }

    void shard(int level) { reward = "Shard obtained. You reached level " + level + "!"; }

    void finishResult() {
        if (outcome == null) return;
        String summary = outcome == Outcome.VICTORY ? "You defeated " + bossName + "!" : bossName + " defeated you.";
        page(Mode.RESULT, resultTitle(), reward == null ? summary : summary + "\n" + reward, "Encounter complete");
        action("Return", this::exit).requestFocusInWindow();
    }

    void message(String title, String text) {
        page(Mode.RESULT, title, text, "Encounter");
        action("Return", this::exit);
    }

    private void updateClock() {
        boolean reading = mode == Mode.READING, answering = mode == Mode.ANSWERING;
        clock.setVisible(reading || answering);
        if (!clock.isVisible()) return;
        long now = System.nanoTime();
        long seconds = reading ? Math.max(0, previewEnd - now + 999_999_999L) / 1_000_000_000L
                : Math.max(0, now - clockOrigin) / 1_000_000_000L;
        String time = reading && previewEnd == 0 ? "…" : "%d:%02d".formatted(seconds/60, seconds%60);
        clock.setText((reading ? "Read  " : "Answer  ") + time);
    }

    void leaveWindow() { if (leave.isEnabled() || mode == Mode.RESULT) exit(); }

    private void exit() {
        if (closed) return;
        close();
        onExit.accept(outcome == null ? Outcome.LEFT : outcome);
    }

    private void close() {
        if (closed) return;
        closed = true;
        pulse.stop(); session.close(); arena.cancel();
        if (advance != null) advance.cancel(false);
    }

    private static final class Hourglass implements Icon {
        public int getIconWidth() { return 18; }
        public int getIconHeight() { return 18; }
        public void paintIcon(Component c, Graphics g, int x, int y) {
            g.setColor(GOLD);
            g.fillRect(x+1,y,14,3); g.fillRect(x+1,y+15,14,3);
            for (int row=0; row<6; row++) {
                int inset = Math.min(row,5-row)*2;
                g.fillRect(x+3+inset,y+3+row*2,2,2);
                g.fillRect(x+11-inset,y+3+row*2,2,2);
            }
        }
    }
}
