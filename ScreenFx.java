package com.custommusic.visual;

import com.custommusic.Lang;
import com.custommusic.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.Random;

/** 2D screen effects: ambient particles, vignette, warnings and popups. */
public final class ScreenFx {
    private static final int MAX = 90;
    private static final float[] px = new float[MAX], py = new float[MAX], sp = new float[MAX], ph = new float[MAX];
    private static long lastNs = System.nanoTime();
    private static final EquipmentSlot[] CHECK = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND
    };

    static {
        Random r = new Random(7);
        for (int i = 0; i < MAX; i++) {
            px[i] = r.nextFloat();
            py[i] = r.nextFloat();
            sp[i] = 0.4f + r.nextFloat() * 0.8f;
            ph[i] = r.nextFloat() * 6.28f;
        }
    }

    private ScreenFx() {}

    public static void render(DrawContext c, MinecraftClient mc) {
        ModConfig cfg = ModConfig.get();
        var p = mc.player;
        if (p == null) return;
        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        long nowNs = System.nanoTime();
        float dt = Math.min(0.1f, (nowNs - lastNs) / 1e9f);
        lastNs = nowNs;
        long now = System.currentTimeMillis();

        if (cfg.ambient > 0 && !cfg.ecoMode) particles(c, cfg, sw, sh, dt, now);
        if (cfg.vignette) edges(c, sw, sh, 0x000000, 0.55f, 24);

        if (cfg.damageFlash) {
            float f = 1f - (now - Stats.hurtAt()) / 450f;
            if (f > 0 && f <= 1) edges(c, sw, sh, 0xE0202A, 0.6f * f, 20);
        }

        int line = sh / 2 + 34;
        if (cfg.lowHpWarn && p.getHealth() <= 6 && p.getHealth() > 0) {
            float pulse = 0.5f + 0.5f * (float) Math.sin(now / 160.0);
            edges(c, sw, sh, 0xC00010, 0.25f + 0.3f * pulse, 16);
            line = center(c, mc, Lang.isRu() ? "Мало здоровья!" : "Low health!", sw, line, 0xFFFF5A5A);
        }
        if (cfg.foodWarn && p.getHungerManager().getFoodLevel() <= 6) {
            line = center(c, mc, Lang.isRu() ? "Пора поесть" : "Time to eat", sw, line, 0xFFFFB347);
        }
        if (cfg.durabilityWarn) {
            for (EquipmentSlot slot : CHECK) {
                ItemStack st = p.getEquippedStack(slot);
                if (st.isEmpty() || !st.isDamageable()) continue;
                int left = st.getMaxDamage() - st.getDamage();
                if (left * 10 < st.getMaxDamage()) {
                    String msg = (Lang.isRu() ? "Ломается: " : "Breaking: ") + st.getName().getString() + " (" + left + ")";
                    line = center(c, mc, msg, sw, line, 0xFFFFD24D);
                }
            }
        }

        if (cfg.comboCounter && Stats.combo() >= 2) {
            float fade = 1f - (now - Stats.lastHitAt()) / 3000f;
            if (fade > 0) {
                String t = "x" + Stats.combo() + " COMBO";
                int a = Math.max(16, (int) (255 * Math.min(1f, fade * 2)));
                c.drawText(mc.textRenderer, Text.literal(t), sw / 2 + 16, sh / 2 + 10,
                        (a << 24) | (cfg.accent() & 0xFFFFFF), true);
            }
        }
        if (cfg.killEffect) {
            float age = (now - Stats.killAt()) / 1600f;
            if (age >= 0 && age < 1) {
                int a = Math.max(16, (int) (255 * (1 - age * age)));
                String t = "✦ " + (Lang.isRu() ? "Убит: " : "Killed: ") + Stats.killName() + " ✦";
                center(c, mc, t, sw, sh / 2 - 46 - (int) (age * 12), (a << 24) | (cfg.accent() & 0xFFFFFF));
                if (age < 0.25f) edges(c, sw, sh, cfg.accent() & 0xFFFFFF, 0.35f * (1 - age * 4), 14);
            }
        }
    }

    private static int center(DrawContext c, MinecraftClient mc, String t, int sw, int y, int color) {
        c.drawText(mc.textRenderer, Text.literal(t), (sw - mc.textRenderer.getWidth(t)) / 2, y, color, true);
        return y + 11;
    }

    private static void edges(DrawContext c, int sw, int sh, int rgb, float strength, int size) {
        // 2px strips: half the draw calls of 1px lines
        for (int i = 0; i < size; i += 2) {
            int a = (int) (strength * 255 * (1f - i / (float) size));
            if (a < 3) break;
            int col = (Math.min(255, a) << 24) | (rgb & 0xFFFFFF);
            c.fill(0, i, sw, i + 2, col);
            c.fill(0, sh - i - 2, sw, sh - i, col);
            c.fill(i, i + 2, i + 2, sh - i - 2, col);
            c.fill(sw - i - 2, i + 2, sw - i, sh - i - 2, col);
        }
    }

    private static void particles(DrawContext c, ModConfig cfg, int sw, int sh, float dt, long now) {
        int n = 10 + Math.round(cfg.ambientAmount * (MAX - 10));
        float time = (now % 1_000_000L) / 1000f;
        for (int i = 0; i < n; i++) {
            float wave = (float) Math.sin(time * sp[i] + ph[i]);
            switch (cfg.ambient) {
                case 1 -> { // snow
                    py[i] += dt * 0.07f * sp[i];
                    px[i] += dt * 0.012f * wave;
                }
                case 2 -> { // sakura
                    py[i] += dt * 0.055f * sp[i];
                    px[i] += dt * (0.02f + 0.03f * wave);
                }
                case 4 -> { // fireflies
                    py[i] += dt * 0.02f * wave;
                    px[i] += dt * 0.02f * (float) Math.cos(time * 0.7f * sp[i] + ph[i]);
                }
                default -> {}
            }
            if (py[i] > 1) py[i] -= 1;
            if (py[i] < 0) py[i] += 1;
            if (px[i] > 1) px[i] -= 1;
            if (px[i] < 0) px[i] += 1;

            int x = (int) (px[i] * sw), y = (int) (py[i] * sh);
            switch (cfg.ambient) {
                case 1 -> c.fill(x, y, x + (sp[i] > 0.9f ? 2 : 1), y + (sp[i] > 0.9f ? 2 : 1), 0xB0FFFFFF);
                case 2 -> {
                    c.fill(x, y, x + 3, y + 2, 0xB0FFA6C9);
                    c.fill(x + 1, y + 2, x + 3, y + 3, 0x90FF7FB0);
                }
                case 3 -> { // stars
                    int a = 40 + (int) (170 * (0.5f + 0.5f * wave));
                    int col = (a << 24) | (cfg.accent() & 0xFFFFFF);
                    c.fill(x - 1, y, x + 2, y + 1, col);
                    c.fill(x, y - 1, x + 1, y + 2, col);
                }
                default -> {
                    int a = 60 + (int) (160 * (0.5f + 0.5f * wave));
                    c.fill(x, y, x + 2, y + 2, (a << 24) | 0xC8FF5A);
                }
            }
        }
    }
}
