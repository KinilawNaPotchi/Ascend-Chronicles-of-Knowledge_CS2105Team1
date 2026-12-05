package Frontend.utils;

/** Both portraits of a stage share the same base filename. */
public final class HeroArtwork {
    private HeroArtwork() {}

    public static String path(int level, boolean battlePose) {
        String stage = switch (level) {
            case 1 -> "firstStage";
            case 2 -> "secondStage";
            case 3 -> "thirdStage";
            case 4 -> "finalStage";
            default -> throw new IllegalArgumentException("Unknown hero level: " + level);
        };
        return "mainCharacter/" + stage + (battlePose ? "Battle.png" : ".png");
    }
}
