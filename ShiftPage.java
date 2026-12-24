package com.custommusic.screen;

import com.custommusic.Gfx;
import com.custommusic.Lang;
import com.custommusic.config.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;

/** Settings of sticky Shift; more helpers will live next to it. */
final class ShiftPage {
    /** True while the page waits for a key to add. */
    static boolean capturing;

    private ShiftPage() {}

    private static String l(String en, String ru) { return Lang.isRu() ? ru : en; }

    static void add(int code) {
        ModConfig cfg = ModConfig.get();
        if (!cfg.shiftKeys.contains(code) && cfg.shiftKeys.size() < 6) cfg.shiftKeys.add(code);
        capturing = false;
        ModConfig.save();
    }

    private static String name(int code) {
        InputUtil.Key key = code <= -100 ? InputUtil.Type.MOUSE.createFromCode(-100 - code)
                : InputUtil.Type.KEYSYM.createFromCode(code);
        return key.getLocalizedText().getString();
    }

    static void draw(DrawContext c, MusicPlayerScreen s) {
        ModConfig cfg = ModConfig.get();
        s.txt(c, l("Sticky Shift", "Залипающий Shift"), 20, 40, s.accent());
        s.txt(c, l("In the inventory a click moves the stack as if Shift were held.",
                "В инвентаре клик переносит стак так, будто зажат Shift."), 20, 52, 0xFF9AA0AD);

        s.button(c, l("Enabled: ", "Функция: ") + (cfg.shiftEnabled ? l("ON", "ВКЛ") : l("OFF", "ВЫКЛ")), 20, 68, 206, 19, cfg.shiftEnabled, () -> {
            cfg.shiftEnabled = !cfg.shiftEnabled;
            ModConfig.save();
        });
        String[] modes = Lang.isRu() ? new String[]{"вкл/выкл клавишей", "пока держишь клавишу", "всегда"}
                : new String[]{"key switches it", "while key is held", "always"};
        s.button(c, l("Mode: ", "Режим: ") + modes[Math.floorMod(cfg.shiftMode, 3)], 234, 68, 206, 19, false, () -> {
            cfg.shiftMode = (cfg.shiftMode + 1) % 3;
            ModConfig.save();
        });

        s.txt(c, l("Keys (click a key to remove it):", "Клавиши (нажми на клавишу, чтобы убрать):"), 20, 96, 0xFFFFFFFF);
        int x = 20;
        for (int i = 0; i < cfg.shiftKeys.size(); i++) {
            int code = cfg.shiftKeys.get(i);
            String label = s.fit(name(code), 80) + "  ×";
            int w = s.btnW(label);
            if (x + w > 440) break;
            s.button(c, label, x, 108, w, 18, true, () -> {
                cfg.shiftKeys.remove(Integer.valueOf(code));
                ModConfig.save();
            });
            x += w + 5;
        }
        s.button(c, capturing ? l("Press a key or mouse button...", "Нажми клавишу или кнопку мыши...") : l("+ Add a key", "+ Добавить клавишу"),
                20, 132, 206, 19, capturing, () -> capturing = !capturing);

        s.txt(c, l("Where it works:", "Где работает:"), 20, 160, 0xFFFFFFFF);
        toggle(c, s, 20, l("Inventory", "Инвентарь"), cfg.shiftInventory, () -> cfg.shiftInventory = !cfg.shiftInventory);
        toggle(c, s, 162, l("Crafting table", "Верстак"), cfg.shiftCrafting, () -> cfg.shiftCrafting = !cfg.shiftCrafting);
        toggle(c, s, 304, l("Chests etc.", "Сундуки и др."), cfg.shiftContainers, () -> cfg.shiftContainers = !cfg.shiftContainers);
        s.button(c, l("Right button too: ", "И правая кнопка: ") + (cfg.shiftRight ? l("yes", "да") : l("no", "нет")), 20, 196, 206, 19, cfg.shiftRight, () -> {
            cfg.shiftRight = !cfg.shiftRight;
            ModConfig.save();
        });

        Gfx.rrect(c, 20, 224, 420, 52, 8, 0xB0161A25);
        s.txt(c, l("The keys work while an inventory is open. A SHIFT badge shows at the top.",
                "Клавиши работают при открытом инвентаре. Сверху виден значок SHIFT."), 28, 232, 0xFFD5D9E2);
        s.txt(c, l("Sweep with the button held to move many slots.", "Веди мышью с зажатой кнопкой — перенесёт всё подряд."), 28, 245, 0xFFD5D9E2);
        s.txt(c, l("With an item on the cursor clicks work as usual.", "Если предмет на курсоре, клики обычные."), 28, 258, 0xFFD5D9E2);
    }

    private static void toggle(DrawContext c, MusicPlayerScreen s, int x, String label, boolean on, Runnable flip) {
        s.button(c, label, x, 172, 136, 19, on, () -> {
            flip.run();
            ModConfig.save();
        });
    }
}
