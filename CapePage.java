package com.custommusic.screen;

import com.custommusic.Gfx;
import com.custommusic.Lang;
import com.custommusic.config.ModConfig;
import com.custommusic.cosmetic.CapeStore;
import com.custommusic.cosmetic.Models;
import com.custommusic.island.Island;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

import java.util.List;
import java.util.Locale;

/** Editor of the player's own cape: pick a picture, size it, animate it, and watch it on your skin. */
final class CapePage {
    private static List<String> files = List.of();
    private static long listedAt;

    private CapePage() {}

    private static String l(String en, String ru) { return Lang.isRu() ? ru : en; }

    static void draw(DrawContext c, MusicPlayerScreen s) {
        ModConfig cfg = ModConfig.get();
        int accent = s.accent();
        WardrobePage.stage(c, s);

        if (System.currentTimeMillis() - listedAt > 2000) {
            listedAt = System.currentTimeMillis();
            files = CapeStore.files();
        }

        int x = 174, w = 266;
        Gfx.rrect(c, x, 36, w, 42, 6, 0xC0161A25);
        int at = files.indexOf(cfg.capeFile);
        String name = cfg.capeFile.isEmpty() ? l("No picture chosen", "Картинка не выбрана") : cfg.capeFile;
        s.button(c, "<", x + 4, 40, 18, 18, false, () -> pick(cfg, at - 1));
        s.center(c, s.fit(name, w - 56), x + w / 2, 45, at >= 0 ? 0xFFFFFFFF : 0xFF9AA0AD);
        s.button(c, ">", x + w - 22, 40, 18, 18, false, () -> pick(cfg, at + 1));
        String info = !CapeStore.status().isEmpty() ? CapeStore.status()
                : files.size() + l(" pictures", " картинок") + (CapeStore.frames() > 1 ? " · " + CapeStore.frames() + l(" frames", " кадров") : "");
        s.center(c, s.fit(info, w - 10), x + w / 2, 65, 0xFF7E8596);

        s.button(c, l("Open folder", "Открыть папку"), x, 82, 90, 17, false, () -> {
            CapeStore.prepare();
            Util.getOperatingSystem().open(CapeStore.folder().toFile());
        });
        s.button(c, l("Reload", "Обновить"), x + 94, 82, 70, 17, false, () -> {
            CapeStore.reload();
            listedAt = 0;
        });
        boolean worn = cfg.cosCape == Models.OWN_CAPE;
        s.button(c, worn ? l("Worn", "Надет") : l("Wear it", "Надеть"), x + 168, 82, 98, 17, worn, () -> {
            cfg.setCosmetic(Models.Slot.CAPE, worn ? 0 : Models.OWN_CAPE);
            Island.sound("item.armor.equip_chain", 1.2f, 0.6f);
        });

        row(c, s, 104, l("Width", "Ширина"), cfg.capeWidth, 0.5f, 1.8f, v -> cfg.capeWidth = v);
        row(c, s, 120, l("Length", "Длина"), cfg.capeLength, 0.4f, 1.35f, v -> cfg.capeLength = v);
        row(c, s, 136, l("Wave size", "Сила волн"), cfg.capeWave, 0f, 3f, v -> cfg.capeWave = v);
        row(c, s, 152, l("Anim. speed", "Скорость"), cfg.capeSpeed, 0.2f, 3f, v -> cfg.capeSpeed = v);
        row(c, s, 168, l("Frames/s", "Кадров/с"), cfg.capeFps, 1f, 30f, v -> cfg.capeFps = Math.round(v));

        toggle(c, s, x, 188, l("Waves", "Волны"), cfg.capeWaves, () -> cfg.capeWaves = !cfg.capeWaves);
        toggle(c, s, x + 90, 188, l("Scroll", "Прокрутка"), cfg.capeScroll, () -> cfg.capeScroll = !cfg.capeScroll);
        toggle(c, s, x + 180, 188, l("Pulse", "Пульс"), cfg.capePulse, () -> cfg.capePulse = !cfg.capePulse);
        toggle(c, s, x, 208, l("Rainbow", "Радуга"), cfg.capeRainbow, () -> cfg.capeRainbow = !cfg.capeRainbow);
        toggle(c, s, x + 90, 208, l("Glitch", "Глитч"), cfg.capeGlitch, () -> cfg.capeGlitch = !cfg.capeGlitch);
        String[] fit = Lang.isRu() ? new String[]{"Обрезать", "Растянуть", "Целиком"} : new String[]{"Crop", "Stretch", "Whole"};
        toggle(c, s, x + 180, 208, fit[Math.floorMod(cfg.capeFit, 3)], false, () -> cfg.capeFit = (cfg.capeFit + 1) % 3);

        String[] help = Lang.isRu() ? new String[]{
                "PNG или JPG в папке — обычный плащ.",
                "GIF анимируется сам.",
                "Своя анимация: папка 1.png, 2.png…",
                "Лучший размер картинки: 160 × 256."
        } : new String[]{
                "A PNG or JPG in the folder is a still cape.",
                "A GIF animates by itself.",
                "Own animation: a folder 1.png, 2.png…",
                "Best picture size: 160 × 256."
        };
        for (int i = 0; i < help.length; i++) s.txt(c, s.fit(help[i], w), x, 234 + i * 12, 0xFF8A90A0);
        s.button(c, l("Reset settings", "Сбросить настройки"), x, 286, w, 17, false, () -> {
            cfg.capeWidth = cfg.capeLength = cfg.capeWave = cfg.capeSpeed = 1;
            cfg.capeWaves = true;
            cfg.capeScroll = cfg.capePulse = cfg.capeRainbow = cfg.capeGlitch = false;
            cfg.capeFps = 8;
            cfg.capeFit = 0;
            ModConfig.save();
        });
    }

    private static void pick(ModConfig cfg, int index) {
        if (files.isEmpty()) return;
        cfg.capeFile = files.get(Math.floorMod(index, files.size()));
        cfg.setCosmetic(Models.Slot.CAPE, Models.OWN_CAPE);
    }

    private interface Setter { void set(float v); }

    private static void row(DrawContext c, MusicPlayerScreen s, int y, String label, float value, float min, float max, Setter set) {
        s.txt(c, label, 174, y + 1, 0xFFD5D9E2);
        int sx = 250, sw = 146;
        s.slider(c, sx, y, sw, (value - min) / (max - min), (vx, vy) -> {
            float k = (float) Math.max(0, Math.min(1, (vx - sx) / sw));
            set.set(Math.round((min + k * (max - min)) * 20) / 20f);
            ModConfig.save();
        });
        s.txt(c, max > 10 ? String.valueOf(Math.round(value)) : String.format(Locale.ROOT, "%.2f", value), 406, y + 1, 0xFF9AA0AD);
    }

    private static void toggle(DrawContext c, MusicPlayerScreen s, int x, int y, String label, boolean on, Runnable flip) {
        s.button(c, label, x, y, 86, 17, on, () -> {
            flip.run();
            ModConfig.save();
        });
    }
}
