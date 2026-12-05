package Frontend.battle;

import backend.model.Boss;
import javax.sound.sampled.*;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.prefs.Preferences;

/** Audio owned by one encounter. The Swing thread only dispatches cues. */
final class BattleAudio {
    enum Speaker { HERO, BOSS, GUARDIAN, NARRATOR }
    private enum Theme {
        MATH("math", "infinitra", "starProjectile", "star_ultimate", "lesser_boss_celestial_hit", "celestial_hit"),
        SCIENCE("science", "genexis", "missile-default", "missile-ulti", "lesser_boss_robot_hit", "sciBoss_hit"),
        PROGRAMMING("programming", "chatwise", "error_projectile", "error_ultimate", "lesser_ai_hit", "ai_hit");

        final String folder, music, voice, projectile, ultimate, lesserHit, finalHit;

        Theme(String subject, String voice, String projectile, String ultimate, String lesserHit, String finalHit) {
            folder = subject + "BattleSFX/";
            music = folder + subject + "FinalBoss-bgm.mp3";
            this.voice = folder + voice;
            this.projectile = folder + projectile;
            this.ultimate = folder + ultimate;
            this.lesserHit = folder + lesserHit;
            this.finalHit = folder + finalHit;
        }
    }

    private final Theme theme;
    private final boolean finalBoss;
    private final Preferences settings = Preferences.userRoot().node("ascend/chronicles-of-knowledge/settings");
    private final Map<String, Clip> clips = new HashMap<>();
    private Clip dialogueClip;
    private final ExecutorService effects = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Battle sound effects");
        thread.setDaemon(true);
        return thread;
    });
    private boolean started;
    private volatile boolean musicStopped, closed;

    BattleAudio(Boss boss) {
        finalBoss = boss.isFinalBoss();
        theme = switch (boss.getCategory()) {
            case MATHEMATICS -> Theme.MATH;
            case SCIENCE -> Theme.SCIENCE;
            case PROGRAMMING -> Theme.PROGRAMMING;
        };
    }

    void opening() {
        if (started || closed) return;
        started = true;
        if (finalBoss) play(theme.voice + "_intro");
        if (settings.getBoolean("musicEnabled", true)) {
            Thread music = new Thread(this::loopMusic, "Battle music");
            music.setDaemon(true);
            music.start();
        }
    }

    void verdict(boolean correct) { play(correct ? "correct" : "wrong"); }

    void launch(BattleArena.Motion motion) {
        switch (motion) {
            case SIGIL -> play(theme.projectile);
            case PROOF, FLAME, SHIELD -> play(theme.ultimate);
            case STAR -> play(Theme.MATH.projectile);
            case STRIKE -> play(Theme.MATH.ultimate);
            default -> { }
        }
    }

    void impact(BattleArena.Motion motion) {
        switch (motion) {
            case STAR, STRIKE -> play(finalBoss ? theme.finalHit : theme.lesserHit);
            case SIGIL, BURN -> play("mcBattleSFX/mc-hit");
            case HEAL -> play("mcBattleSFX/mcHeal");
            case PASSIVE, PROOF -> play("boss_heal");
            default -> { }
        }
    }

    void finale(boolean playerWon) {
        musicStopped = true;
        if (finalBoss) play(theme.voice + (playerWon ? "_defeat" : "_win"));
        else resultSound(playerWon);
    }

    void summary(boolean playerWon) {
        if (finalBoss) resultSound(playerWon);
    }

    private void resultSound(boolean won) { play(won ? "gamewin" : "gameDefeat"); }
    void shardObtained() { play("fragmentObtained"); }

    void dialogue(Speaker speaker) {
        if (closed) return;
        effects.execute(() -> {
            if (dialogueClip != null) {
                dialogueClip.stop();
                dialogueClip = null;
            }
            if (closed || speaker == null || !settings.getBoolean("soundEffectsEnabled", true)) return;
            String name = switch (speaker) {
                case HERO -> "mcDialogue";
                case BOSS -> finalBoss ? "finalBossesDialogue" : "lesserBossesDialogue";
                case GUARDIAN -> "guardianEntitydialogue";
                case NARRATOR -> "narratorBlip";
            };
            dialogueClip = playClip("dialogueBlip/" + name);
        });
    }

    private static URL resource(String file) throws IOException {
        String path = "/sfx/" + file;
        URL url = BattleAudio.class.getResource(path);
        return url != null ? url : Path.of("resources" + path).toUri().toURL();
    }

    private void play(String name) {
        if (closed || !settings.getBoolean("soundEffectsEnabled", true)) return;
        effects.execute(() -> {
            if (!closed) playClip("battleSFX/" + name);
        });
    }

    private Clip playClip(String name) {
        if (!clips.containsKey(name)) clips.put(name, loadEffect(name));
        Clip clip = clips.get(name);
        if (clip != null && !closed) {
            clip.stop();
            clip.setFramePosition(0);
            clip.start();
        }
        return clip;
    }

    private static Clip loadEffect(String name) {
        Clip clip = null;
        try (AudioInputStream input = AudioSystem.getAudioInputStream(resource(name + ".wav"))) {
            clip = AudioSystem.getClip();
            clip.open(input);
            return clip;
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException | IllegalArgumentException e) {
            if (clip != null) clip.close();
            System.err.println("Could not play " + name + ": " + e.getMessage());
            return null;
        }
    }

    private void loopMusic() {
        String file = finalBoss ? theme.music : "lesserboss-bgm.mp3";
        byte[] buffer = new byte[4096];
        try {
            URL track = resource("battleSFX/" + file);
            while (!musicStopped) {
                try (AudioInputStream input = AudioSystem.getAudioInputStream(track)) {
                    AudioFormat source = input.getFormat();
                    AudioFormat pcm = new AudioFormat(source.getSampleRate(), 16, source.getChannels(), true, false);
                    try (AudioInputStream decoded = AudioSystem.getAudioInputStream(pcm, input);
                         SourceDataLine output = AudioSystem.getSourceDataLine(pcm)) {
                        output.open(pcm);
                        if (output.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                            FloatControl gain = (FloatControl) output.getControl(FloatControl.Type.MASTER_GAIN);
                            gain.setValue(Math.max(gain.getMinimum(), -14f));
                        }
                        output.start();
                        int size;
                        while (!musicStopped && (size = decoded.read(buffer)) >= 0) {
                            output.write(buffer, 0, size);
                        }
                        if (!musicStopped) output.drain();
                        output.stop();
                        output.flush();
                    }
                }
            }
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException | IllegalArgumentException e) {
            System.err.println("Could not play " + file + ": " + e.getMessage());
        }
    }

    void close() {
        if (closed) return;
        closed = true;
        musicStopped = true;
        effects.execute(() -> {
            for (Clip clip : clips.values()) {
                if (clip != null) clip.close();
            }
            clips.clear();
        });
        effects.shutdown();
    }
}
