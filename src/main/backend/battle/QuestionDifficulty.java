package backend.battle;

import java.util.List;

public enum QuestionDifficulty {
    EASY("Easy"), NORMAL("Normal"), DIFFICULT("Difficult");

    private final String label;

    QuestionDifficulty(String label) { this.label = label; }

    public String label() { return label; }

    /** Eligible banks in ascending difficulty, shared by question selection and match results. */
    public static List<QuestionDifficulty> forBoss(int tier) {
        return switch (tier) {
            case 1 -> List.of(EASY);
            case 2 -> List.of(EASY, NORMAL);
            case 3 -> List.of(NORMAL, DIFFICULT);
            default -> throw new IllegalArgumentException("Invalid boss number: " + tier);
        };
    }

    static QuestionDifficulty ofQuestion(int id) {
        return switch (id / 100 % 10) {
            case 1 -> EASY;
            case 2 -> NORMAL;
            case 3 -> DIFFICULT;
            default -> throw new IllegalArgumentException("Unknown difficulty for question " + id);
        };
    }
}
