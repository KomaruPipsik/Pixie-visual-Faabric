package com.custommusic.island;

import com.custommusic.platform.Platform;
import com.custommusic.Lang;
import com.custommusic.audio.MusicManager;
import com.custommusic.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

import java.util.ArrayDeque;
import java.util.Deque;

/** What the island has to say: notifications, the timer and the events that create them. */
public final class Island {
    public record Note(String icon, String title, String text, int color, long millis) {}

    private static final Deque<Note> queue = new ArrayDeque<>();
    private static Note current;
    private static long shownAt;

    private static long timerEnd;
    private static int timerTotal;

    private static boolean wasLow, wasDead;
    private static int totems = -1;
    private static String lastTrack = "";

    private Island() {}

    public static void initialize() {
        Platform.onPlayerChat((text, own) -> {
            if (!own) chat(text, true);
        });
        Platform.onGameMessage(text -> chat(text, false));
    }

    private static void chat(String text, boolean fromPlayer) {
        ModConfig cfg = ModConfig.get();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!cfg.mentionNotify || mc.player == null) return;
        String nick = mc.player.getName().getString();
        if (!Mentions.isMention(text, nick, cfg.mentionKeywords, fromPlayer)) return;
        push(new Note("@", Lang.isRu() ? "Тебя упомянули" : "You were mentioned", text, 0xFF5A9BFF, 4500));
        if (cfg.mentionSound) sound("block.note_block.pling", 1.6f, 1f);
    }

    public static void sound(String id, float pitch, float volume) {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.ui(
                SoundEvent.of(Identifier.ofVanilla(id)), pitch, volume));
    }

    public static void push(Note n) {
        if (!ModConfig.get().islandNotify) return;
        if (queue.size() >= 5) queue.pollFirst();
        queue.add(n);
    }

    /** The notification to show right now, or null. */
    public static Note current() {
        long now = System.currentTimeMillis();
        // A long notification is cut short when others are waiting.
        if (current != null) {
            long limit = queue.isEmpty() ? current.millis() : Math.min(current.millis(), 1800);
            if (now - shownAt > limit) current = null;
        }
        if (current == null && !queue.isEmpty()) {
            current = queue.poll();
            shownAt = now;
        }
        return current;
    }

    /** 0..1: how much of the current notification's time has passed. */
    public static float age() {
        return current == null ? 1f : Math.min(1f, (System.currentTimeMillis() - shownAt) / (float) current.millis());
    }

    public static void startTimer(int seconds) {
        timerTotal = seconds;
        timerEnd = System.currentTimeMillis() + seconds * 1000L;
        push(new Note("T", Lang.isRu() ? "Таймер запущен" : "Timer started", time(seconds), 0xFFFFB347, 1800));
    }

    public static void stopTimer() { timerEnd = 0; }
    public static boolean timerRunning() { return timerEnd > 0; }

    public static int timerLeft() {
        return timerEnd == 0 ? 0 : (int) Math.max(0, (timerEnd - System.currentTimeMillis() + 999) / 1000);
    }

    public static float timerProgress() {
        return timerTotal <= 0 ? 0 : Math.min(1f, timerLeft() / (float) timerTotal);
    }

    public static String time(int s) {
        return s >= 3600 ? String.format(java.util.Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
                : String.format(java.util.Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    public static void tick(MinecraftClient mc) {
        ModConfig cfg = ModConfig.get();
        boolean ru = Lang.isRu();
        if (timerEnd > 0 && System.currentTimeMillis() >= timerEnd) {
            timerEnd = 0;
            push(new Note("!", ru ? "Время вышло!" : "Time is up!", time(timerTotal), 0xFFFFB347, 5000));
            sound("block.note_block.bell", 1.2f, 1f);
        }

        String track = MusicManager.isPlaying() ? MusicManager.getCurrentTitle() : "";
        if (!track.isEmpty() && !track.equals(lastTrack) && cfg.notifyTrack) {
            push(new Note("♪", ru ? "Сейчас играет" : "Now playing", track, cfg.accent(), 2600));
        }
        if (!track.isEmpty()) lastTrack = track;

        var p = mc.player;
        if (p == null) {
            wasLow = wasDead = false;
            totems = -1;
            return;
        }
        float hp = p.getHealth();
        boolean dead = hp <= 0;
        if (dead && !wasDead && cfg.notifyDeath) {
            push(new Note("☠", ru ? "Ты погиб" : "You died",
                    "X " + (int) Math.floor(p.getX()) + "  Y " + (int) Math.floor(p.getY())
                            + "  Z " + (int) Math.floor(p.getZ()), 0xFFFF5A5A, 8000));
        }
        wasDead = dead;
        boolean low = !dead && hp <= 6;
        if (low && !wasLow && cfg.notifyLowHp) {
            push(new Note("♥", ru ? "Мало здоровья" : "Low health",
                    (ru ? "Осталось сердец: " : "Hearts left: ") + Math.round(hp) / 2f, 0xFFFF5A5A, 2500));
        }
        wasLow = low;

        int now = count(mc);
        // A totem that vanished while regeneration hearts appeared has just saved the player.
        if (totems >= 0 && now < totems && p.getAbsorptionAmount() > 0 && mc.currentScreen == null && cfg.notifyTotem) {
            push(new Note("✚", ru ? "Тотем сработал" : "Totem used",
                    (ru ? "Осталось: " : "Left: ") + now, 0xFFFFE14D, 3500));
        }
        totems = now;
    }

    private static int count(MinecraftClient mc) {
        var inv = mc.player.getInventory();
        int n = 0;
        for (int i = 0; i < 36; i++) {
            var s = inv.getStack(i);
            if (s.isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING)) n += s.getCount();
        }
        var off = mc.player.getOffHandStack();
        if (off.isOf(net.minecraft.item.Items.TOTEM_OF_UNDYING)) n += off.getCount();
        return n;
    }
}
