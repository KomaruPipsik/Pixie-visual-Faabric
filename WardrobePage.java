package com.custommusic.screen;

import com.custommusic.Gfx;
import com.custommusic.Lang;
import com.custommusic.config.ModConfig;
import com.custommusic.cosmetic.CosmeticFeature;
import com.custommusic.cosmetic.Models;
import com.custommusic.island.Island;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Cosmetics: pick them from picture cards, tune them, and look at yourself from every side. */
final class WardrobePage {
    /** Slot numbers 0..7, plus the particle page. */
    private static final int PARTICLES = 8;
    private static int category;
    private static boolean autoSpin = true;
    private static boolean saving, tuning;
    private static float spin = 200;
    private static long last = System.nanoTime();

    private WardrobePage() {}

    private static String l(String en, String ru) { return Lang.isRu() ? ru : en; }

    /** The window with your skin, shared with the cape editor. */
    static void stage(DrawContext c, MusicPlayerScreen s) {
        ModConfig cfg = ModConfig.get();
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        if (autoSpin) spin = (spin + dt * 35) % 360;

        Gfx.rrect(c, 20, 38, 144, 265, 8, 0xC00E1018);
        Tex.square(c, "glow", 32, 190, 120, 64, Gfx.alpha(s.accent(), 0x55));
        s.drag(20, 38, 144, 214, (vx, vy) -> {
            autoSpin = false;
            spin = (float) (((vx - 92) * 2.8 + 360) % 360);
        });
        for (int i = 0; i < 3; i++) {
            int n = i;
            s.button(c, String.valueOf(i + 1), 26 + i * 25, 258, 22, 17, saving, () -> {
                if (saving) {
                    cfg.saveLook(n);
                    saving = false;
                    Island.sound("entity.experience_orb.pickup", 1.4f, 0.6f);
                } else {
                    cfg.wearLook(n);
                    Island.sound("item.armor.equip_chain", 1.2f, 0.6f);
                }
            });
        }
        s.button(c, saving ? l("Where?", "Куда?") : l("Save", "Сохр."), 102, 258, 56, 17, saving,
                () -> saving = !saving);
        s.button(c, autoSpin ? l("Spinning", "Крутится") : l("Spin", "Крутить"), 56, 280, 72, 17, autoSpin,
                () -> autoSpin = !autoSpin);
        if (!autoSpin) s.center(c, l("drag to turn", "тяни мышью"), 92, 44, 0xFF6F7585);
    }

    static void draw(DrawContext c, MusicPlayerScreen s) {
        ModConfig cfg = ModConfig.get();
        stage(c, s);

        String[] names = Lang.isRu()
                ? new String[]{"Нимб", "Крылья", "Шапка", "Плащ", "Питомец", "Аура", "Лицо", "Спина"}
                : new String[]{"Halo", "Wings", "Hat", "Cape", "Pet", "Aura", "Face", "Back"};
        for (int i = 0; i < names.length; i++) {
            int idx = i;
            s.button(c, names[i], 174 + (i % 4) * 67, 36 + (i / 4) * 20, 64, 17, category == i, () -> category = idx);
        }

        if (category == PARTICLES) particles(c, s, cfg);
        else if (tuning) tuning(c, s, cfg, Models.Slot.values()[category]);
        else cards(c, s, cfg, Models.Slot.values()[category]);

        s.button(c, l("Tune", "Настроить"), 174, 284, 66, 19, tuning && category != PARTICLES, () -> {
            tuning = !tuning || category == PARTICLES;
            if (category == PARTICLES) category = 0;
        });
        s.button(c, l("Random", "Случайный"), 243, 284, 66, 19, false, () -> {
            Random r = new Random();
            for (Models.Slot slot : Models.Slot.values()) {
                int count = Models.names(slot).length;
                if (slot == Models.Slot.CAPE && cfg.capeFile.isEmpty()) count--;
                cfg.setCosmetic(slot, r.nextInt(count + 1));
            }
            Island.sound("entity.player.levelup", 1.6f, 0.5f);
        });
        s.button(c, l("Take off", "Снять всё"), 312, 284, 62, 19, false, () -> {
            for (Models.Slot slot : Models.Slot.values()) cfg.setCosmetic(slot, 0);
        });
        s.button(c, l("Particles", "Частицы"), 377, 284, 63, 19, category == PARTICLES,
                () -> category = category == PARTICLES ? 0 : PARTICLES);
    }

    private static void cards(DrawContext c, MusicPlayerScreen s, ModConfig cfg, Models.Slot slot) {
        String[][] names = Models.names(slot);
        int accent = s.accent();
        for (int i = 0; i <= names.length; i++) {
            int style = i;
            int x = 174 + (i % 4) * 67, y = 80 + (i / 4) * 100;
            boolean sel = cfg.cosmetic(slot) == style;
            boolean hover = s.over(x, y, 64, 96);
            int top = hover ? y - 2 : y;
            Gfx.rrect(c, x, top, 64, 96, 8, sel ? accent : hover ? Gfx.alpha(accent, 0x80) : 0x28FFFFFF);
            Gfx.rrect(c, x + 1, top + 1, 62, 94, 7, 0xF0161A25);
            if (sel) Gfx.rrect(c, x + 1, top + 1, 62, 94, 7, Gfx.alpha(accent, 0x28));
            String name;
            if (style == 0) {
                name = l("None", "Нет");
                for (int k = -10; k <= 10; k++) {
                    c.fill(x + 32 + k, top + 40 + k, x + 34 + k, top + 42 + k, 0xFF596070);
                    c.fill(x + 32 + k, top + 40 - k, x + 34 + k, top + 42 - k, 0xFF596070);
                }
            } else {
                name = names[style - 1][Lang.isRu() ? 1 : 0];
                Tex.square(c, "thumb_" + slot.name().toLowerCase(Locale.ROOT) + "_" + style, x + 1, top + 12, 62, 128, 0xFFFFFFFF);
            }
            s.center(c, s.fit(name, 62), x + 32, top + 83, sel ? accent : 0xFFD5D9E2);
            s.hit(x, y, 64, 96, () -> {
                cfg.setCosmetic(slot, style);
                Island.sound("item.armor.equip_chain", 1.2f, 0.6f);
            });
        }
    }

    private static void tuning(DrawContext c, MusicPlayerScreen s, ModConfig cfg, Models.Slot slot) {
        int i = slot.ordinal();
        row(c, s, 92, l("Size", "Размер"), cfg.cosScale[i], 0.5f, 1.8f, v -> cfg.cosScale[i] = v);
        row(c, s, 116, l("Height", "Высота"), cfg.cosHeight[i], -6f, 6f, v -> cfg.cosHeight[i] = v);
        row(c, s, 140, l("Speed", "Скорость"), cfg.cosSpeed[i], 0f, 3f, v -> cfg.cosSpeed[i] = v);
        s.txt(c, l("Colour", "Цвет"), 174, 168, 0xFFD5D9E2);
        for (int k = 0; k < CosmeticFeature.TINTS.length; k++) {
            int idx = k;
            int x = 174 + k * 29;
            if (cfg.cosTint[i] == k) Gfx.rrect(c, x - 2, 180, 27, 24, 6, 0xFFFFFFFF);
            Gfx.rrect(c, x, 182, 23, 20, 5, CosmeticFeature.TINTS[k]);
            if (k == 0) s.center(c, "–", x + 12, 188, 0xFF10131A);
            s.hit(x, 182, 23, 20, () -> {
                cfg.cosTint[i] = idx;
                ModConfig.save();
            });
        }
        s.button(c, l("Reset this one", "Сбросить"), 250, 220, 114, 19, false, () -> {
            cfg.cosScale[i] = 1;
            cfg.cosHeight[i] = 0;
            cfg.cosSpeed[i] = 1;
            cfg.cosTint[i] = 0;
            ModConfig.save();
        });
        s.center(c, l("Changes show in the preview and in the game", "Изменения видны в превью и в игре"), 307, 252, 0xFF8A90A0);
    }

    private interface Setter { void set(float v); }

    private static void row(DrawContext c, MusicPlayerScreen s, int y, String label, float value, float min, float max, Setter set) {
        s.txt(c, label, 174, y + 1, 0xFFD5D9E2);
        int sx = 240, sw = 156;
        s.slider(c, sx, y, sw, (value - min) / (max - min), (vx, vy) -> {
            float k = (float) Math.max(0, Math.min(1, (vx - sx) / sw));
            set.set(Math.round((min + k * (max - min)) * 20) / 20f);
            ModConfig.save();
        });
        s.txt(c, String.format(Locale.ROOT, "%.2f", value), 406, y + 1, 0xFF9AA0AD);
    }

    private static void particles(DrawContext c, MusicPlayerScreen s, ModConfig cfg) {
        List<Pages.Opt> list = Pages.cosmetics(cfg);
        for (int i = 0; i < list.size(); i++) {
            Pages.Opt o = list.get(i);
            s.button(c, o.label(), 200, 90 + i * 26, 214, 21, o.on(), o.click());
        }
        s.center(c, l("Particles trail behind you in the world.", "Частицы тянутся за тобой в мире."), 307, 204, 0xFF8A90A0);
    }

    /** Draws your skin (with everything on) inside the preview window; called in real screen pixels. */
    static void preview(DrawContext c, double ox, double oy, double scale, boolean cape) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        var renderer = mc.getEntityRenderDispatcher().getRenderer(mc.player);
        EntityRenderState state = renderer.getAndUpdateRenderState(mc.player, 1f);
        state.light = 0xF000F0;
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState living) {
            living.bodyYaw = 180 + spin;
            living.relativeHeadYaw = 0;
            living.pitch = 0;
        }
        // Come closer for things worn on the head.
        boolean head = !cape && (category == 0 || category == 2 || category == 6);
        float size = (head ? 78 : !cape && category == 1 ? 46 : 58) * (float) scale;
        Vector3f offset = new Vector3f(0, state.height * (head ? 0.86f : 0.52f), 0);
        int x0 = (int) (ox + (MusicPlayerScreen.SIDE + 20) * scale), y0 = (int) (oy + 52 * scale);
        int x1 = (int) (ox + (MusicPlayerScreen.SIDE + 164) * scale), y1 = (int) (oy + 254 * scale);
        c.addEntity(state, size, offset, new Quaternionf().rotationZ((float) Math.PI), new Quaternionf(), x0, y0, x1, y1);
    }
}
