package com.custommusic.audio;

import com.custommusic.platform.Platform;
import com.custommusic.Lang;
import com.custommusic.config.ModConfig;

import javax.sound.sampled.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

public final class MusicManager {
    private static final Path MUSIC_DIR = Platform.gameDir().resolve("custom_music");
    private static final ScheduledExecutorService AUDIO = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "CustomMusic-Audio");
        t.setDaemon(true);
        return t;
    });

    private static volatile List<Path> tracks = List.of();
    private static volatile String title = "";
    private static volatile boolean playing;
    private static volatile boolean paused;
    private static volatile long positionUs;
    private static volatile long durationUs;
    private static volatile int currentIndex = -1;
    private static volatile Path currentPath;
    private static volatile short[] pcm;
    private static volatile int sampleRate;
    private static volatile long posStampNs = System.nanoTime();
    private static volatile float volume = 0.75f;
    private static volatile boolean shuffle;
    private static volatile boolean repeat;

    // Accessed only from AUDIO thread.
    private static Clip clip;
    private static final Random RANDOM = new Random();

    private MusicManager() {}

    public static void initialize() {
        ModConfig c = ModConfig.get();
        volume = c.volume;
        shuffle = c.shuffle;
        repeat = c.repeat;
        try {
            Files.createDirectories(MUSIC_DIR);
        } catch (IOException e) {
            e.printStackTrace();
        }
        scanMusic();
        AUDIO.scheduleAtFixedRate(MusicManager::pollPlayback, 50, 50, TimeUnit.MILLISECONDS);
    }

    public static Path getMusicDirectory() { return MUSIC_DIR; }
    public static List<Path> getTracks() { return tracks; }
    public static String getCurrentTitle() { return title; }
    public static boolean isPlaying() { return playing; }
    public static boolean isPaused() { return paused; }
    public static boolean isShuffle() { return shuffle; }
    public static boolean isRepeat() { return repeat; }
    public static int getCurrentIndex() { return currentIndex; }
    public static long getPosition() { return positionUs; }
    public static short[] getPcm() { return pcm; }
    public static int getSampleRate() { return sampleRate; }

    /** Position extrapolated between the 50 ms polls, for smooth visuals. */
    public static long getSmoothPositionUs() {
        long p = positionUs;
        if (playing) p += (System.nanoTime() - posStampNs) / 1000L;
        return durationUs > 0 ? Math.min(p, durationUs) : p;
    }

    /** Re-reads volume / shuffle / repeat after the config was replaced (profile import). */
    public static void reloadFromConfig() {
        ModConfig c = ModConfig.get();
        volume = c.volume;
        shuffle = c.shuffle;
        repeat = c.repeat;
        AUDIO.execute(MusicManager::applyVolume);
    }
    public static long getDuration() { return durationUs; }
    public static float getVolume() { return volume; }

    public static float getProgress() {
        return durationUs <= 0 ? 0f : Math.max(0f, Math.min(1f, (float) positionUs / durationUs));
    }

    public static void scanMusic() {
        AUDIO.execute(() -> {
            try {
                Files.createDirectories(MUSIC_DIR);
                List<Path> found;
                try (var stream = Files.list(MUSIC_DIR)) {
                    found = stream.filter(Files::isRegularFile)
                            .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".wav"))
                            .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
                            .toList();
                }
                // Apply the order saved by the user; new files go to the end.
                Map<String, Path> byName = new LinkedHashMap<>();
                for (Path p : found) byName.put(p.getFileName().toString(), p);
                List<Path> ordered = new ArrayList<>();
                List<String> saved = ModConfig.get().trackOrder;
                if (saved != null) {
                    for (String name : saved) {
                        Path p = byName.remove(name);
                        if (p != null) ordered.add(p);
                    }
                }
                ordered.addAll(byName.values());
                tracks = List.copyOf(ordered);
                currentIndex = currentPath == null ? -1 : tracks.indexOf(currentPath);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    /** Moves a track in the playlist (from -> to) and saves the new order. */
    public static void moveTrack(int from, int to) {
        AUDIO.execute(() -> {
            List<Path> list = new ArrayList<>(tracks);
            if (from < 0 || from >= list.size() || to < 0 || to >= list.size() || from == to) return;
            Path moved = list.remove(from);
            list.add(to, moved);
            tracks = List.copyOf(list);
            currentIndex = currentPath == null ? -1 : tracks.indexOf(currentPath);
            List<String> names = new ArrayList<>();
            for (Path p : tracks) names.add(p.getFileName().toString());
            ModConfig.get().trackOrder = names;
            ModConfig.save();
        });
    }

    public static void play(int index) {
        AUDIO.execute(() -> playInternal(index));
    }

    private static void playInternal(int index) {
        if (index < 0 || index >= tracks.size()) return;
        closeClip();
        Path file = tracks.get(index);
        try (AudioInputStream input = AudioSystem.getAudioInputStream(file.toFile())) {
            Clip next = AudioSystem.getClip();
            next.open(input);
            clip = next;
            currentIndex = index;
            currentPath = file;
            title = file.getFileName().toString().replaceFirst("(?i)\\.wav$", "");
            durationUs = next.getMicrosecondLength();
            positionUs = 0;
            applyVolume();
            loadPcm(file);
            next.start();
            posStampNs = System.nanoTime();
            playing = true;
            paused = false;
        } catch (UnsupportedAudioFileException | IOException | LineUnavailableException e) {
            title = Lang.tr("cannot_play") + file.getFileName();
            playing = false;
            paused = false;
            e.printStackTrace();
        }
    }

    private static void loadPcm(Path file) {
        pcm = null;
        try (AudioInputStream in = AudioSystem.getAudioInputStream(file.toFile())) {
            AudioFormat src = in.getFormat();
            int ch = Math.max(1, src.getChannels());
            AudioFormat dst = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, src.getSampleRate(),
                    16, ch, ch * 2, src.getSampleRate(), false);
            try (AudioInputStream conv = AudioSystem.getAudioInputStream(dst, in)) {
                byte[] data = conv.readAllBytes();
                int frames = data.length / (2 * ch);
                short[] mono = new short[frames];
                for (int f = 0; f < frames; f++) {
                    int sum = 0;
                    for (int c = 0; c < ch; c++) {
                        int idx = (f * ch + c) * 2;
                        sum += (short) ((data[idx] & 0xFF) | (data[idx + 1] << 8));
                    }
                    mono[f] = (short) (sum / ch);
                }
                sampleRate = (int) src.getSampleRate();
                pcm = mono;
            }
        } catch (Exception | OutOfMemoryError e) {
            pcm = null;
        }
    }

    public static void togglePlayPause() {
        AUDIO.execute(() -> {
            if (clip == null) {
                List<Integer> q = queue();
                if (currentIndex >= 0) playInternal(currentIndex);
                else if (!q.isEmpty()) playInternal(q.get(0));
                return;
            }
            if (clip.isRunning()) {
                clip.stop();
                paused = true;
                playing = false;
            } else {
                clip.start();
                paused = false;
                playing = true;
            }
        });
    }

    public static void next() {
        AUDIO.execute(MusicManager::nextInternal);
    }

    private static void nextInternal() {
        if (tracks.isEmpty()) return;
        List<Integer> q = queue();
        int next = -1;
        if (shuffle && q.size() > 1) {
            do { next = q.get(RANDOM.nextInt(q.size())); } while (next == currentIndex);
        } else {
            for (int i : q) {
                if (i > currentIndex) { next = i; break; }
            }
            if (next < 0 && repeat && !q.isEmpty()) next = q.get(0);
        }
        if (next >= 0) playInternal(next);
        else {
            closeClip();
            title = "";
            currentIndex = -1;
            currentPath = null;
            positionUs = durationUs = 0;
        }
    }

    public static void previous() {
        AUDIO.execute(() -> {
            if (tracks.isEmpty()) return;
            if (clip != null && clip.getMicrosecondPosition() > 3_000_000) {
                clip.setMicrosecondPosition(0);
                return;
            }
            List<Integer> q = queue();
            if (q.isEmpty()) return;
            int prev = -1;
            if (shuffle && q.size() > 1) {
                prev = q.get(RANDOM.nextInt(q.size()));
            } else {
                for (int i : q) if (i < currentIndex) prev = i;
                if (prev < 0) prev = repeat ? q.get(q.size() - 1) : q.get(0);
            }
            playInternal(prev);
        });
    }

    // ------------------------------------------------------------ playlists
    // The active list: "" = all tracks, "*" = favourites, otherwise a playlist name.

    public static String fileName(Path p) { return p.getFileName().toString(); }

    public static boolean inList(String list, String file) {
        ModConfig c = ModConfig.get();
        if (list.isEmpty()) return true;
        if (list.equals("*")) return c.favorites.contains(file);
        List<String> l = c.playlists.get(list);
        return l != null && l.contains(file);
    }

    /** Indices of the tracks that next / previous / shuffle walk through. */
    public static List<Integer> queue() {
        List<Path> all = tracks;
        String list = ModConfig.get().activeList;
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) if (inList(list, fileName(all.get(i)))) out.add(i);
        if (out.isEmpty()) for (int i = 0; i < all.size(); i++) out.add(i);
        return out;
    }

    public static void toggleFavorite(String file) {
        List<String> f = ModConfig.get().favorites;
        if (!f.remove(file)) f.add(file);
        ModConfig.save();
    }

    public static void toggleInPlaylist(String list, String file) {
        List<String> l = ModConfig.get().playlists.get(list);
        if (l == null) return;
        if (!l.remove(file)) l.add(file);
        ModConfig.save();
    }

    public static void seek(float progress) {
        float p = Math.max(0f, Math.min(1f, progress));
        AUDIO.execute(() -> {
            if (clip != null && durationUs > 0) {
                long target = (long) (durationUs * p);
                clip.setMicrosecondPosition(target);
                positionUs = target;
                posStampNs = System.nanoTime();
            }
        });
    }

    public static void setVolume(float value) {
        volume = Math.max(0f, Math.min(1f, value));
        ModConfig.get().volume = volume;
        ModConfig.save();
        AUDIO.execute(MusicManager::applyVolume);
    }

    public static void toggleShuffle() {
        shuffle = !shuffle;
        ModConfig.get().shuffle = shuffle;
        ModConfig.save();
    }

    public static void toggleRepeat() {
        repeat = !repeat;
        ModConfig.get().repeat = repeat;
        ModConfig.save();
    }

    private static void applyVolume() {
        if (clip == null || !clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
        float db = volume <= 0.0001f ? gain.getMinimum() : 20f * (float) Math.log10(volume);
        gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
    }

    private static void pollPlayback() {
        if (clip == null) return;
        try {
            positionUs = clip.getMicrosecondPosition();
            posStampNs = System.nanoTime();
            if (!clip.isRunning() && !paused && playing && durationUs > 0
                    && positionUs >= durationUs - 100_000) {
                nextInternal();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void closeClip() {
        if (clip != null) {
            try { clip.stop(); clip.close(); } catch (Exception ignored) {}
            clip = null;
        }
        playing = false;
        paused = false;
        pcm = null;
    }

    public static void stop() {
        AUDIO.execute(() -> {
            closeClip();
            title = "";
            positionUs = durationUs = 0;
            currentIndex = -1;
            currentPath = null;
        });
    }

    public static String formatTime(long microseconds) {
        long seconds = Math.max(0, microseconds / 1_000_000);
        return String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
    }

    public static void shutdown() {
        AUDIO.execute(MusicManager::closeClip);
        AUDIO.shutdown();
    }
}
