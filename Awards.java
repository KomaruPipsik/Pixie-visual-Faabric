package com.custommusic.visual;

import com.custommusic.Lang;
import com.custommusic.config.ModConfig;
import com.custommusic.island.Island;
import net.minecraft.client.MinecraftClient;

/** Kill streaks and the mod's own little awards, both announced on the island. */
public final class Awards {
    private static int streak;
    private static int ticks;
    private static boolean wasDead;

    private Awards() {}

    private static String l(String en, String ru) { return Lang.isRu() ? ru : en; }

    static void kill() {
        streak++;
        if (streak < 2 || !ModConfig.get().streaks) return;
        String title = switch (streak) {
            case 2 -> l("Double kill!", "Двойное убийство!");
            case 3 -> l("Triple kill!", "Тройное убийство!");
            case 4 -> l("Rampage!", "Разгром!");
            default -> l("Unstoppable!", "Неудержим!");
        };
        Island.push(new Island.Note("⚔", title, l("Streak: ", "Серия: ") + streak, 0xFFFF6B6B, 3000));
        Island.sound("entity.player.levelup", Math.min(2f, 0.8f + streak * 0.2f), 0.8f);
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null) return;
        boolean dead = mc.player.isDead();
        if (dead && !wasDead) streak = 0;
        wasDead = dead;
        if (++ticks % 20 != 0) return;

        long minutes = Stats.playSeconds() / 60;
        give(0, Stats.kills() >= 1, l("First blood", "Первая кровь"));
        give(1, Stats.kills() >= 10, l("Hunter: 10 kills", "Охотник: 10 убийств"));
        give(2, Stats.bestCombo() >= 10, l("Combo master: 10 hits", "Мастер комбо: 10 ударов"));
        give(3, Stats.damage() >= 500, l("Heavy hand: 500 damage", "Тяжёлая рука: 500 урона"));
        give(4, Stats.distance() >= 1000, l("Traveller: 1 km", "Путешественник: 1 км"));
        give(5, Stats.distance() >= 10000, l("Explorer: 10 km", "Первопроходец: 10 км"));
        give(6, minutes >= 60, l("One hour in game", "Час в игре"));
        give(7, minutes >= 180, l("Three hours. Drink some water", "Три часа. Выпей воды"));
        ModConfig cfg = ModConfig.get();
        give(8, cfg.cosHalo > 0 && cfg.cosWings > 0, l("Angel look", "Ангельский образ"));
        give(9, cfg.cosHat > 0 && cfg.cosCape > 0 && cfg.cosPet > 0 && cfg.cosAura > 0,
                l("Fashion icon", "Модник"));
    }

    public static final int COUNT = 10;

    /** How many awards have been earned so far. */
    public static int earned() { return Integer.bitCount(ModConfig.get().awards); }

    private static void give(int bit, boolean done, String title) {
        ModConfig cfg = ModConfig.get();
        if (!done || (cfg.awards & (1 << bit)) != 0) return;
        cfg.awards |= 1 << bit;
        ModConfig.save();
        Island.push(new Island.Note("★", l("Award unlocked", "Новая награда"), title, 0xFFFFD166, 4000));
        Island.sound("entity.experience_orb.pickup", 1f, 0.8f);
    }
}
