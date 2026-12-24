package com.custommusic.screen;

import com.custommusic.Gfx;
import com.custommusic.Lang;
import com.custommusic.config.ModConfig;
import com.custommusic.kits.Kits;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Named inventory layouts: remember, arrange back, show what is missing. */
final class KitsPage {
    private static int selected, first;
    private static long deleteAsked, saveAsked;

    private KitsPage() {}

    private static String l(String en, String ru) { return Lang.isRu() ? ru : en; }

    static void wheel(int dir) { first -= dir; }

    static void draw(DrawContext c, MusicPlayerScreen s) {
        ModConfig cfg = ModConfig.get();
        int accent = s.accent();
        var kits = cfg.kits;
        selected = Math.max(0, Math.min(kits.size() - 1, selected));

        s.field(s.name, 20, 40, 150);
        s.button(c, l("+ Remember inventory", "+ Запомнить инвентарь"), 20, 64, 150, 20, true, () -> {
            ModConfig.Kit kit = new ModConfig.Kit();
            String name = s.name.text().trim();
            kit.name = name.isEmpty() ? l("Kit ", "Набор ") + (kits.size() + 1) : name;
            kits.add(kit);
            if (Kits.save(kit) == 0) {
                kits.remove(kit); // nothing to remember
                ModConfig.save();
                return;
            }
            selected = kits.size() - 1;
            first = selected;
            s.name.widget.setText("");
            Kits.report.clear();
        });

        int rows = 9;
        first = Math.max(0, Math.min(first, Math.max(0, kits.size() - rows)));
        for (int i = first; i < Math.min(kits.size(), first + rows); i++) {
            int idx = i, y = 90 + (i - first) * 22;
            s.button(c, s.fit(kits.get(i).name, 130), 20, y, 150, 19, i == selected, () -> {
                selected = idx;
                Kits.report.clear();
            });
        }

        if (kits.isEmpty()) {
            String[] help = Lang.isRu() ? new String[]{
                    "1. Разложи вещи, как тебе удобно.",
                    "2. Напиши название (например PvP)",
                    "    и нажми «Запомнить».",
                    "3. Потом кнопка «Расставить»",
                    "    вернёт всё на свои места.",
                    "Чего не хватит — напишет здесь."
            } : new String[]{
                    "1. Arrange your items as you like.",
                    "2. Type a name (for example PvP)",
                    "    and press \"Remember\".",
                    "3. Later the \"Arrange\" button",
                    "    puts everything back.",
                    "Missing items are listed here."
            };
            for (int i = 0; i < help.length; i++) s.txt(c, help[i], 190, 70 + i * 14, 0xFFB5BBC8);
            return;
        }

        ModConfig.Kit kit = kits.get(selected);
        s.txt(c, s.fit(kit.name, 170), 186, 42, accent);
        Gfx.rrect(c, 182, 54, 170, 112, 6, s.th.card());
        ModConfig.KitSlot[] by = new ModConfig.KitSlot[41];
        for (var k : kit.slots) by[k.slot] = k;
        // top row: helmet, chest, legs, boots and off hand
        int[] top = {39, 38, 37, 36, 40};
        for (int i = 0; i < top.length; i++) cell(c, s, by[top[i]], top[i], 186 + i * 18 + (i == 4 ? 8 : 0), 58);
        for (int i = 9; i < 36; i++) cell(c, s, by[i], i, 186 + (i % 9) * 18, 82 + (i / 9 - 1) * 18);
        for (int i = 0; i < 9; i++) cell(c, s, by[i], i, 186 + i * 18, 144);

        s.button(c, Kits.busy() ? l("Working...", "Расставляю...") : l("Arrange", "Расставить"), 360, 54, 80, 30, true,
                () -> {
                    if (!Kits.busy()) Kits.arrange(kit);
                });
        boolean again = System.currentTimeMillis() - saveAsked < 3000;
        s.button(c, again ? l("Sure?", "Точно?") : l("Re-save", "Перезаписать"), 360, 90, 80, 20, again, () -> {
            if (System.currentTimeMillis() - saveAsked < 3000) {
                Kits.save(kit);
                saveAsked = 0;
            } else {
                saveAsked = System.currentTimeMillis();
            }
        });
        boolean sure = System.currentTimeMillis() - deleteAsked < 3000;
        s.button(c, sure ? l("Sure?", "Точно?") : l("Delete", "Удалить"), 360, 114, 80, 20, sure, () -> {
            if (System.currentTimeMillis() - deleteAsked < 3000) {
                kits.remove(kit);
                ModConfig.save();
                deleteAsked = 0;
            } else {
                deleteAsked = System.currentTimeMillis();
            }
        });

        List<String> lines = new ArrayList<>(Kits.reportKit.equals(kit.name) && !Kits.report.isEmpty()
                ? Kits.report : Kits.missing(kit));
        int y = 172;
        s.txt(c, lines.isEmpty() ? l("Everything is here", "Всё на месте, ничего не потеряно")
                : l("Missing:", "Не хватает:"), 186, y, lines.isEmpty() ? 0xFF5CFF6A : 0xFFFFB347);
        for (int i = 0; i < Math.min(lines.size(), 9); i++) {
            String line = i == 8 && lines.size() > 9 ? "... +" + (lines.size() - 8) : lines.get(i);
            s.txt(c, s.fit(line, 252), 186, y + 13 + i * 12, 0xFFD5D9E2);
        }
    }

    private static void cell(DrawContext c, MusicPlayerScreen s, ModConfig.KitSlot k, int slot, int x, int y) {
        ItemStack have = s.inventoryStack(slot);
        boolean bad = k != null && (have == null || have.isEmpty()
                || !Registries.ITEM.getId(have.getItem()).toString().equals(k.id) || have.getCount() < k.count);
        Gfx.rrect(c, x, y, 17, 17, 3, bad ? 0xFF4A2227 : 0xFF262B38);
        if (k == null) return;
        Identifier id = Identifier.tryParse(k.id);
        if (id == null) return;
        ItemStack stack = new ItemStack(Registries.ITEM.get(id), Math.max(1, k.count));
        c.drawItem(stack, x, y);
        c.drawStackOverlay(s.font(), stack, x, y);
    }
}
