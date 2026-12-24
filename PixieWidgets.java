package com.custommusic.hud;

import com.custommusic.Gfx;
import com.custommusic.Lang;
import com.custommusic.config.ModConfig;
import com.custommusic.visual.Stats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Locale;

/** Extra Pixie Visual widgets. */
final class PixieWidgets {
    private PixieWidgets() {}

    static void register(List<HudWidgets.Widget> all) {
        all.add(new Watermark());
        all.add(new Compass());
        all.add(new Target());
        all.add(new Vitals());
        all.add(new Counters());
        all.add(new Session());
        all.add(new FpsGraph());
    }

    private static int accent() { return ModConfig.get().accent(); }

    private static void text(DrawContext c, MinecraftClient mc, String s, int x, int y, int color) {
        c.drawText(mc.textRenderer, Text.literal(s), x, y, color, true);
    }

    private static void bar(DrawContext c, int x, int y, int w, float v, int color) {
        Gfx.rrect(c, x, y, w, 4, 2, 0x70505868);
        int f = Math.round(w * Math.max(0, Math.min(1, v)));
        if (f > 0) Gfx.rrect(c, x, y, Math.max(2, f), 4, 2, color);
    }

    private static final class Watermark extends HudWidgets.Widget {
        Watermark() { super("watermark", "w_watermark", true, 0.99f, 0.02f); }

        private String tail(MinecraftClient mc) { return "  |  " + mc.getCurrentFps() + " FPS"; }

        @Override public int w(MinecraftClient mc, boolean sample) {
            return mc.textRenderer.getWidth("✦ Pixie Visual" + tail(mc)) + 16;
        }
        @Override public int h(MinecraftClient mc, boolean sample) { return 18; }

        @Override public void draw(DrawContext c, MinecraftClient mc, boolean sample) {
            HudWidgets.box(c, 0, 0, w(mc, sample), 18);
            int x = 8;
            String name = "✦ Pixie Visual";
            long t = System.currentTimeMillis();
            int base = accent();
            for (int i = 0; i < name.length(); i++) {
                String ch = String.valueOf(name.charAt(i));
                float mix = 0.5f + 0.5f * (float) Math.sin(t / 350.0 - i * 0.45);
                text(c, mc, ch, x, 5, lerp(base, 0xFFFFFFFF, mix * 0.75f));
                x += mc.textRenderer.getWidth(ch);
            }
            text(c, mc, tail(mc), x, 5, 0xFFB8BECB);
        }

        private static int lerp(int a, int b, float t) {
            int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * t);
            int g = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * t);
            int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
            return 0xFF000000 | (r << 16) | (g << 8) | bl;
        }
    }

    private static final class Compass extends HudWidgets.Widget {
        Compass() { super("compass", "w_compass", false, 0.35f, 0.14f); }

        @Override public int w(MinecraftClient mc, boolean sample) { return 190; }
        @Override public int h(MinecraftClient mc, boolean sample) { return 22; }

        @Override public void draw(DrawContext c, MinecraftClient mc, boolean sample) {
            HudWidgets.box(c, 0, 0, 190, 22);
            float yaw = mc.player == null || sample ? 180f : mc.player.getYaw();
            for (int deg = 0; deg < 360; deg += 15) {
                float diff = ((deg - yaw) % 360 + 540) % 360 - 180;
                if (Math.abs(diff) > 86) continue;
                int x = 95 + Math.round(diff);
                if (deg % 90 == 0) {
                    String key = switch (deg) { case 0 -> "s"; case 90 -> "w"; case 180 -> "n"; default -> "e"; };
                    String l = Lang.tr(key);
                    text(c, mc, l, x - mc.textRenderer.getWidth(l) / 2, 6, deg == 180 ? accent() : 0xFFFFFFFF);
                } else {
                    c.fill(x, 8, x + 1, deg % 45 == 0 ? 15 : 12, 0x99FFFFFF);
                }
            }
            c.fill(95, 17, 96, 21, accent());
        }
    }

    private static final class Target extends HudWidgets.Widget {
        private LivingEntity last;
        private long seenAt;
        private float shown;

        Target() { super("target", "w_target", true, 0.56f, 0.56f); }

        private LivingEntity target(MinecraftClient mc) {
            if (mc.targetedEntity instanceof LivingEntity le) {
                last = le;
                seenAt = System.currentTimeMillis();
            }
            if (last != null && (System.currentTimeMillis() - seenAt > 1500 || last.isRemoved())) last = null;
            return last;
        }

        @Override public boolean hasContent(MinecraftClient mc) { return target(mc) != null; }
        @Override public int w(MinecraftClient mc, boolean sample) { return 140; }
        @Override public int h(MinecraftClient mc, boolean sample) { return 40; }

        @Override public void draw(DrawContext c, MinecraftClient mc, boolean sample) {
            LivingEntity le = sample ? null : target(mc);
            String name = le == null ? "Steve" : le.getDisplayName().getString();
            float hp = le == null ? 14 : le.getHealth(), max = le == null ? 20 : Math.max(1, le.getMaxHealth());
            float ratio = Math.max(0, Math.min(1, hp / max));
            shown += (ratio - shown) * 0.15f;
            HudWidgets.box(c, 0, 0, 140, 40);
            text(c, mc, mc.textRenderer.trimToWidth(name, 124), 8, 6, 0xFFFFFFFF);
            String info = String.format(Locale.ROOT, "%.1f HP", hp);
            if (le != null && mc.player != null) info += String.format(Locale.ROOT, "  %.1fm", mc.player.distanceTo(le));
            text(c, mc, info, 8, 18, 0xFFB8BECB);
            int col = ratio > 0.5f ? 0xFF6CE08A : ratio > 0.25f ? 0xFFFFC857 : 0xFFFF5E5E;
            bar(c, 8, 31, 124, shown, col);
        }
    }

    private static final class Vitals extends HudWidgets.Widget {
        Vitals() { super("vitals", "w_vitals", false, 0.02f, 0.36f); }

        @Override public int w(MinecraftClient mc, boolean sample) { return 120; }
        @Override public int h(MinecraftClient mc, boolean sample) { return 62; }

        @Override public void draw(DrawContext c, MinecraftClient mc, boolean sample) {
            var p = mc.player;
            if (sample) p = null;
            float hp = p == null ? 17 : p.getHealth() + p.getAbsorptionAmount();
            float max = p == null ? 20 : p.getMaxHealth();
            int food = p == null ? 18 : p.getHungerManager().getFoodLevel();
            int armor = p == null ? 15 : p.getArmor();
            int lvl = p == null ? 30 : p.experienceLevel;
            float xp = p == null ? 0.6f : p.experienceProgress;
            HudWidgets.box(c, 0, 0, 120, 62);
            row(c, mc, 6, "HP " + Math.round(hp), hp / max, 0xFFFF5E6E);
            row(c, mc, 20, (Lang.isRu() ? "Еда " : "Food ") + food, food / 20f, 0xFFFFB347);
            row(c, mc, 34, (Lang.isRu() ? "Броня " : "Armor ") + armor, armor / 20f, 0xFF6FB7FF);
            row(c, mc, 48, "XP " + lvl, xp, 0xFF8CF05A);
        }

        private void row(DrawContext c, MinecraftClient mc, int y, String label, float v, int color) {
            text(c, mc, label, 6, y, 0xFFFFFFFF);
            bar(c, 66, y + 2, 48, v, color);
        }
    }

    private static final class Counters extends HudWidgets.Widget {
        private ItemStack[] icons;

        Counters() { super("counters", "w_counters", false, 0.84f, 0.88f); }

        @Override public int w(MinecraftClient mc, boolean sample) { return 100; }
        @Override public int h(MinecraftClient mc, boolean sample) { return 34; }

        private static int count(MinecraftClient mc, Item a, Item b) {
            var inv = mc.player.getInventory();
            int n = 0;
            for (int i = 0; i < inv.size(); i++) {
                ItemStack s = inv.getStack(i);
                if (s.isOf(a) || (b != null && s.isOf(b))) n += s.getCount();
            }
            return n;
        }

        @Override public void draw(DrawContext c, MinecraftClient mc, boolean sample) {
            HudWidgets.box(c, 0, 0, 100, 34);
            if (mc.player == null) return;
            if (icons == null) {
                icons = new ItemStack[]{new ItemStack(Items.TOTEM_OF_UNDYING), new ItemStack(Items.GOLDEN_APPLE),
                        new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.ARROW)};
            }
            int[] n = {count(mc, Items.TOTEM_OF_UNDYING, null), count(mc, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE),
                    count(mc, Items.ENDER_PEARL, null), count(mc, Items.ARROW, null)};
            for (int i = 0; i < 4; i++) {
                int x = 4 + i * 24;
                c.drawItem(icons[i], x, 3);
                String s = String.valueOf(n[i]);
                text(c, mc, s, x + 8 - mc.textRenderer.getWidth(s) / 2, 22, n[i] == 0 ? 0xFF777D8B : 0xFFFFFFFF);
            }
        }
    }

    private static final class Session extends HudWidgets.Widget {
        Session() { super("session", "w_session", false, 0.84f, 0.14f); }

        @Override public int w(MinecraftClient mc, boolean sample) { return 112; }
        @Override public int h(MinecraftClient mc, boolean sample) { return 76; }

        @Override public void draw(DrawContext c, MinecraftClient mc, boolean sample) {
            boolean ru = Lang.isRu();
            long t = Stats.playSeconds();
            String[] l = {
                    (ru ? "В игре: " : "Played: ") + String.format(Locale.ROOT, "%d:%02d:%02d", t / 3600, t / 60 % 60, t % 60),
                    (ru ? "Пройдено: " : "Walked: ") + (long) Stats.distance() + (ru ? " м" : " m"),
                    (ru ? "Ударов: " : "Hits: ") + Stats.hits(),
                    (ru ? "Урон: " : "Damage: ") + Math.round(Stats.damage()),
                    (ru ? "Убийств: " : "Kills: ") + Stats.kills(),
                    (ru ? "Лучшее комбо: " : "Best combo: ") + Stats.bestCombo()};
            HudWidgets.box(c, 0, 0, 112, 76);
            for (int i = 0; i < l.length; i++) text(c, mc, l[i], 6, 5 + i * 11, i == 0 ? accent() : 0xFFFFFFFF);
        }
    }

    private static final class FpsGraph extends HudWidgets.Widget {
        private final int[] history = new int[60];
        private long sampledAt;
        private int head;

        FpsGraph() { super("graph", "w_graph", false, 0.84f, 0.44f); }

        @Override public int w(MinecraftClient mc, boolean sample) { return 132; }
        @Override public int h(MinecraftClient mc, boolean sample) { return 52; }

        @Override public void draw(DrawContext c, MinecraftClient mc, boolean sample) {
            long now = System.currentTimeMillis();
            if (now - sampledAt >= 250) {
                sampledAt = now;
                history[head] = mc.getCurrentFps();
                head = (head + 1) % history.length;
            }
            int max = 30, min = Integer.MAX_VALUE, sum = 0, n = 0;
            for (int v : history) {
                if (v <= 0) continue;
                max = Math.max(max, v);
                min = Math.min(min, v);
                sum += v;
                n++;
            }
            HudWidgets.box(c, 0, 0, 132, 52);
            text(c, mc, "FPS " + mc.getCurrentFps(), 6, 4, accent());
            if (n > 0) text(c, mc, "min " + min + " avg " + sum / n, 56, 4, 0xFFB8BECB);
            for (int i = 0; i < history.length; i++) {
                int v = history[(head + i) % history.length];
                if (v <= 0) continue;
                int hh = Math.max(1, v * 30 / max);
                c.fill(6 + i * 2, 47 - hh, 7 + i * 2, 47, Gfx.alpha(accent(), 0xD0));
            }
        }
    }
}
