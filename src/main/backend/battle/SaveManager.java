package backend.battle;

import backend.model.Category;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.*;
import java.util.EnumSet;
import java.util.UUID;

public class SaveManager {
    private static final int MAX_LEVEL = 4;
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path folder;
    private final Path playerFile;
    private UUID activeId;

    public SaveManager() { this(Path.of("saves")); }

    public SaveManager(Path folder) {
        this.folder = folder;
        playerFile = folder.resolve("player.json");
    }

    public static class Player {
        private UUID saveId;
        private String username;
        private int age;
        private String characterName = "";
        private int level = 1;
        private boolean introductionComplete;
        private boolean endingShown;
        // Older saves kept clears here. Also used briefly to commit a level reward
        // and its progress update safely across the two save files.
        private EnumSet<Category> defeatedFinalBosses;
        private transient JsonObject bossProgress;

        public UUID saveId() { return saveId; }
        public String username() { return username; }
        public String characterName() { return characterName; }
        public int level() { return level; }

        private int collectedShards() {
            int count = 0;
            for (Category category : Category.values()) {
                if (bossProgress.get(category.name()).getAsInt() == 4) count++;
            }
            return count;
        }

        public Story.Scene pendingScene() {
            if (!introductionComplete) return Story.Scene.INTRODUCTION;
            if (collectedShards() == Category.values().length && !endingShown) return Story.Scene.ENDING;
            return Story.Scene.NONE;
        }
    }

    public boolean accountExists() { return Files.isRegularFile(playerFile); }

    public Player newGame(String username, int age, String name, boolean replace) {
        return locked(() -> {
            if (!replace && Files.exists(playerFile)) throw new FileAlreadyExistsException(playerFile.toString());
            return createPlayer(username, age, name, 0);
        });
    }

    /** Adopt a preferences-only menu profile when there is no shared save yet. */
    public Player importMenuProfile(String username, int age, int mathCleared) {
        return locked(() -> Files.exists(playerFile) ? loadPlayer()
                : createPlayer(username, age, username, Math.max(0, Math.min(3, mathCleared))));
    }

    private Player createPlayer(String username, int age, String name, int mathCleared) throws IOException {
        Player player = new Player();
        player.username = username;
        player.age = age;
        player.characterName = name == null ? "" : name.strip();
        if (mathCleared == 3) {
            player.level = 2;
        }
        initialize(player, mathCleared);
        return player;
    }

    private void initialize(Player player, int mathCleared) throws IOException {
        player.saveId = UUID.randomUUID();
        JsonObject unlocks = new JsonObject();
        for (Category category : Category.values()) unlocks.addProperty(category.name(), 1);
        unlocks.addProperty(Category.MATHEMATICS.name(), mathCleared + 1);
        player.bossProgress = unlocks;
        // Publish the new player only after their own progress file exists.
        write(progressFile(player), unlocks);
        write(playerFile, player);
        activeId = player.saveId;
    }

    private Path progressFile(Player player) {
        return folder.resolve(player.saveId.toString()).resolve("boss-progress.json");
    }

    public Player currentPlayer() { return locked(this::loadPlayer); }

    private Player loadPlayer() throws IOException {
        Player player = JSON.fromJson(Files.readString(playerFile), Player.class);
        if (player == null) throw new IOException("Empty player save");
        if (activeId != null && !activeId.equals(player.saveId)) throw new IOException("The active save has changed");
        if (player.characterName == null) player.characterName = "";
        player.level = Math.max(1, Math.min(MAX_LEVEL, player.level));
        if (player.saveId == null) initialize(player, 0); // Original username/age/characterName format.
        else player.bossProgress = readUnlocks(player);
        if (player.defeatedFinalBosses != null) finishPendingClears(player);
        activeId = player.saveId;
        return player;
    }

    public void saveName(String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Enter a character name.");
        locked(() -> {
            Player player = loadPlayer();
            if (player.characterName.isBlank()) {
                player.characterName = name.strip();
                write(playerFile, player);
            }
            return player;
        });
    }

    public void completeScene(Story.Scene scene) {
        locked(() -> {
            Player player = loadPlayer();
            if (scene == Story.Scene.NONE || scene != player.pendingScene()) return player;
            if (scene == Story.Scene.INTRODUCTION) {
                if (player.characterName.isBlank()) throw new IllegalStateException("A character name is required");
                player.introductionComplete = true;
            } else {
                player.endingShown = true;
            }
            write(playerFile, player);
            return player;
        });
    }

    public record BossProgress(int stage) {
        public BossProgress {
            if (stage < 1 || stage > 4) throw new IllegalArgumentException("Boss progress must be 1 through 4");
        }
        public int highestUnlocked() { return Math.min(stage, 3); }
        public boolean allows(int bossNumber) { return bossNumber >= 1 && bossNumber <= highestUnlocked(); }
        public int cleared() { return stage - 1; }
    }

    public BossProgress progress(Category category) {
        return locked(() -> {
            Player player = loadPlayer();
            return new BossProgress(player.bossProgress.get(category.name()).getAsInt());
        });
    }

    private JsonObject readUnlocks(Player player) throws IOException {
        return JSON.fromJson(Files.readString(progressFile(player)), JsonObject.class);
    }

    private void finishPendingClears(Player player) throws IOException {
        for (Category category : player.defeatedFinalBosses) {
            player.bossProgress.addProperty(category.name(), 4);
        }
        if (!player.defeatedFinalBosses.isEmpty()) write(progressFile(player), player.bossProgress);
        player.defeatedFinalBosses = null;
        write(playerFile, player);
    }

    public record Victory(boolean shardAwarded, int level, int collectedShards) {}

    public Victory recordVictory(UUID saveId, Category category, int bossNumber) {
        return locked(() -> {
            Player player = loadPlayer();
            if (!player.saveId.equals(saveId)) throw new IOException("This battle belongs to a different save");
            BossProgress progress = new BossProgress(player.bossProgress.get(category.name()).getAsInt());
            if (!progress.allows(bossNumber)) throw new IllegalArgumentException("Boss is locked");
            if (bossNumber != progress.stage()) return new Victory(false, player.level, player.collectedShards());
            if (bossNumber == 3) {
                player.level = Math.min(MAX_LEVEL, player.level + 1);
                player.defeatedFinalBosses = EnumSet.of(category);
                write(playerFile, player);
                finishPendingClears(player);
            } else {
                player.bossProgress.addProperty(category.name(), bossNumber + 1);
                write(progressFile(player), player.bossProgress);
            }
            return new Victory(bossNumber == 3, player.level, player.collectedShards());
        });
    }

    private static void write(Path path, Object value) throws IOException {
        Files.createDirectories(path.getParent());
        Path pending = Files.createTempFile(path.getParent(), "save-", ".tmp");
        try {
            Files.writeString(pending, JSON.toJson(value) + System.lineSeparator());
            Files.move(pending, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(pending);
        }
    }

    private interface SaveOperation<T> { T run() throws IOException; }

    private <T> T locked(SaveOperation<T> operation) {
        // Serialize read-modify-write operations across controllers and game processes.
        synchronized (SaveManager.class) {
            try {
                Files.createDirectories(folder);
                try (FileChannel channel = FileChannel.open(folder.resolve("player.lock"),
                        StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                     FileLock lock = channel.lock()) {
                    return operation.run();
                }
            } catch (IOException e) {
                throw new UncheckedIOException("Could not access player save: " + e.getMessage(), e);
            }
        }
    }
}
