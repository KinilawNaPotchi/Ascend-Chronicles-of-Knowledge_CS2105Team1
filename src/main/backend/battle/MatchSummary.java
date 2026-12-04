package backend.battle;

import java.time.Duration;
import java.util.Map;

/** The result at the end of combat, before closing dialogue and rewards. */
public record MatchSummary(boolean victory, Duration elapsed, Map<QuestionDifficulty, Score> scores) {
    public record Score(int correct, int answered) {}

    public MatchSummary {
        scores = Map.copyOf(scores);
    }

    public int totalAnswered() {
        return scores.values().stream().mapToInt(Score::answered).sum();
    }
}
