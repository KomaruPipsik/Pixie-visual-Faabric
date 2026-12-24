package com.custommusic.visual;

import net.minecraft.client.MinecraftClient;

/** Counters for the current game session (only what the player does himself). */
public final class Stats {
    private static final long START = System.currentTimeMillis();
    private static int hits, kills, combo, bestCombo;
    private static float damage;
    private static double distance, lastX, lastZ;
    private static boolean hasPos, wasHurt;
    private static long lastHitAt, hurtAt, killAt;
    private static String killName = "";

    private Stats() {}

    public static void tick(MinecraftClient mc) {
        var p = mc.player;
        if (p == null) {
            hasPos = false;
            return;
        }
        if (hasPos) {
            double d = Math.hypot(p.getX() - lastX, p.getZ() - lastZ);
            if (d < 8) distance += d; // bigger jumps are teleports
        }
        lastX = p.getX();
        lastZ = p.getZ();
        hasPos = true;

        boolean hurt = p.hurtTime > 0;
        if (hurt && !wasHurt) {
            hurtAt = System.currentTimeMillis();
            combo = 0;
        }
        wasHurt = hurt;
        if (System.currentTimeMillis() - lastHitAt > 3000) combo = 0;
    }

    static void hit(float dmg) {
        long now = System.currentTimeMillis();
        combo = now - lastHitAt < 3000 ? combo + 1 : 1;
        bestCombo = Math.max(bestCombo, combo);
        lastHitAt = now;
        hits++;
        damage += dmg;
    }

    static void kill(String name) {
        kills++;
        killName = name;
        killAt = System.currentTimeMillis();
    }

    public static long playSeconds() { return (System.currentTimeMillis() - START) / 1000; }
    public static int hits() { return hits; }
    public static int kills() { return kills; }
    public static int combo() { return combo; }
    public static int bestCombo() { return bestCombo; }
    public static float damage() { return damage; }
    public static double distance() { return distance; }
    public static long lastHitAt() { return lastHitAt; }
    public static long hurtAt() { return hurtAt; }
    public static long killAt() { return killAt; }
    public static String killName() { return killName; }
}
