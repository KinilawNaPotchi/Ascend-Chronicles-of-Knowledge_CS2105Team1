package backend.battle;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Story {
    public enum Scene { INTRODUCTION, ENDING, NONE }
    public record Line(String speaker, String text, boolean asksForName) {
        public Line(String text, boolean asksForName) { this("", text, asksForName); }
    }

    public static List<Line> lines(Scene scene) {
        return switch (scene) {
            case INTRODUCTION -> readLines(List.of("Opening", "Introduction"));
            case ENDING -> readLines(List.of("Ending"));
            case NONE -> List.of();
        };
    }

    public static List<Line> shardLines(int collected) {
        return switch (collected) {
            case 1 -> readLines(List.of("First shard"));
            case 2 -> readLines(List.of("Second shard"));
            case 3 -> lines(Scene.ENDING);
            default -> throw new IllegalArgumentException("Unknown shard count: " + collected);
        };
    }

    private static List<Line> readLines(List<String> types) {
        List<Line> lines = new ArrayList<>();
        Path file = Path.of("resources", "text", "game-dialogue.json");
        try (Reader reader = Files.newBufferedReader(file)) {
            var entries = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("dialogues");
            for (String type : types) {
                for (JsonElement entry : entries) {
                    JsonObject line = entry.getAsJsonObject();
                    if (type.equals(line.get("dialogueType").getAsString())) {
                        boolean asks = type.equals("Introduction") && line.get("dialogueId").getAsString().equals("D009");
                        lines.add(new Line(line.get("character").getAsString(), line.get("text").getAsString(), asks));
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load " + file, e);
        }
        if (lines.isEmpty()) throw new IllegalStateException("No dialogue for " + types);
        return List.copyOf(lines);
    }
}
