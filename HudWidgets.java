package com.custommusic.hud;

import com.custommusic.Gfx;
import com.custommusic.Lang;
import com.custommusic.audio.MusicManager;
import com.custommusic.audio.Visualizer;
import com.custommusic.config.ModConfig;
import com.custommusic.config.ModConfig.WidgetState;
import com.custommusic.config.Theme;
import com.custommusic.visual.Effects;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import org.joml.Matrix3x2fStack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Draggable HUD widgets: visualizer, keystrokes, info, potions, armor. */
public final class HudWidgets {
    public abstract static class Widget {
        public final String id, nameKey;
        final boolean defEnabled;
        final float defFx, defFy;

        Widget(String id, String nameKey, boolean defEnabled, float defFx, float defFy) {
            this.id = id;
            this.nameKey = nameKey;
            this.defEnabled = defEnabled;
            this.defFx = defFx;
            this.defFy = defFy;
        }

        /** Back to default position, size, opacity and background. */
        public void resetState() {
            WidgetState st = state();
            st.fx = defFx;
            st.fy = defFy;
            st.scale = 1f;
            st.opacity = 1f;
            st.background = true;
        }

        public WidgetState state() {
            return ModConfig.get().widget(id, defEnabled, defFx, defFy);
        }

        public abstract int w(MinecraftClient mc, boolean sample);
        public abstract int h(MinecraftClient mc, boolean sample);
        public abstract void draw(DrawContext c, MinecraftClient mc, boolean sample);

        /** In the live HUD a widget may have nothing to show (e.g. no potion effects). */
        public boolean hasContent(MinecraftClient mc) { return true; }
    }

    public static final List<Widget> ALL = new ArrayList<>();
    private static Widget current;

    static {
        ALL.add(new VisualizerWidget());
        ALL.add(new KeysWidget());
        ALL.add(new InfoWidget());
        ALL.add(new PotionsWidget());
        ALL.add(new ArmorWidget());
        PixieWidgets.register(ALL);
    }

    private HudWidgets() {}

    public static Widget byId(String id) {
        for (Widget w : ALL) if (w.id.equals(id)) return w;
        return null;
    }

    /** Top-left position of a widget in scaled GUI pixels. */
    public static int[] pos(Widget w, MinecraftClient mc, boolean sample, int sw, int sh) {
        WidgetState st = w.state();
        int ww = Math.round(w.w(mc, sample) * st.scale), hh = Math.round(w.h(mc, sample) * st.scale);
        int x = Math.max(0, Math.min(Math.max(0, sw - ww), Math.round(st.fx * sw)));
        int y = Math.max(0, Math.min(Math.max(0, sh - hh), Math.round(st.fy * sh)));
        return new int[]{x, y, ww, hh};
    }

    public static void drawAt(Widget w, DrawContext c, MinecraftClient mc, boolean sample, int x, int y) {
        Matrix3x2fStack m = c.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        float s = w.state().scale;
        m.scale(s, s);
        current = w;
        try {
            w.draw(c, mc, sample);
        } finally {
            m.popMatrix();
            current = null;
        }
    }

    public static void renderAll(DrawContext c, MinecraftClient mc) {
        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        for (Widget w : ALL) {
            if (!w.state().enabled || !w.hasContent(mc)) continue;
            int[] p = pos(w, mc, false, sw, sh);
            drawAt(w, c, mc, false, p[0], p[1]);
        }
    }

    private static int accent() { return ModConfig.get().accent(); }

    /** Background colour of the widget that is being drawn (respects its opacity / background switch). */
    static int bg() {
        int base = ModConfig.get().background();
        if (current == null) return base;
        WidgetState st = current.state();
        if (!st.background) return 0;
        int a = Math.round(((base >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, st.opacity)));
        return (a << 24) | (base & 0xFFFFFF);
    }

    static void box(DrawContext c, int x, int y, int w, int h) {
        int col = bg();
        if ((col >>> 24) == 0) return;
        ModConfig cfg = ModConfig.get();
        if (cfg.hudBorder) Gfx.rrect(c, x - 1, y - 1, w + 2, h + 2, cfg.hudRadius + 1, Gfx.alpha(cfg.accent(), 0xB0));
        Gfx.rrect(c, x, y, w, h, cfg.hudRadius, col);
    }

    // ------------------------------------------------------------ visualizer
    private static final class VisualizerWidget extends Widget {
        VisualizerWidget() { super("visualizer", "w_visualizer", true, 0.02f, 0.80f); }

        @Override public int w(MinecraftClient mc, boolean sample) { return 200; }
        @Override public int h(MinecraftClient mc, boolean sample) { return 54; }

        @Override
        public void draw(DrawContext c, MinecraftClient mc, boolean sample) {
            Visualizer.update();
            box(c, 0, 0, 200, 54);
            int style = ModConfig.get().visStyle;
            int n = Visualizer.BANDS;
            float bw = 184f / n;
            int base = style == 1 ? 27 : 47;
            for (int i = 0; i < n; i++) {
                float v = sample && !MusicManager.isPlaying()
                        ? 0.25f + 0.5f * (float) Math.abs(Math.sin(i * 0.7)) : Visualizer.band(i);
                int x = 8 + Math.round(i * bw);
                int bar = Math.max(1, Math.round(v * (style == 1 ? 20 : 40)));
                int color = Gfx.alpha(accent(), 0xFF);
                if (style == 2) {
                    int y = base - bar;
                    c.fill(x, y, x + Math.max(2, (int) bw - 1), y + 3, color);
                } else if (style == 1) {
                    c.fill(x, base - bar, x + Math.max(2, (int) bw - 1), base + bar, color);
                } else {
                    c.fill(x, base - bar, x + Math.max(2, (int) bw - 1), base, color);
                }
            }
        }
    }

    // ------------------------------------------------------------ keystrokes
    private static final class KeysWidget extends Widget {
        KeysWidget() { super("keys", "w_keys", true, 0.02f, 0.52f); }

        @Override public int w(MinecraftClient mc, boolean sample) { return 72; }
        @Override public int h(MinecraftClient mc, boolean sample) { return 84; }

        private void key(DrawContext c, MinecraftClient mc, String label, int x, int y, int w, int h, boolean down) {
            int kc = down ? Gfx.alpha(accent(), 0xC0) : bg();
            if ((kc >>> 24) != 0) Gfx.rrect(c, x, y, w, h, 4, kc);
            int tw = mc.textRenderer.getWidth(label);
            c.drawText(mc.textRenderer, Text.literal(label), x + (w - tw) / 2, y + (h - 8) / 2 + 1,
                    down ? 0xFF101010 : 0xFFFFFFFF, true);
        }

        @Override
        public void draw(DrawContext c, MinecraftClient mc, boolean sample) {
            var o = mc.options;
            boolean live = !sample;
            key(c, mc, "W", 25, 0, 22, 22, live && o.forwardKey.isPressed());
            key(c, mc, "A", 0, 24, 22, 22, live && o.leftKey.isPressed());
            key(c, mc, "S", 25, 24, 22, 22, live && o.backKey.isPressed());
            key(c, mc, "D", 50, 24, 22, 22, live && o.rightKey.isPressed());
            key(c, mc, "LMB", 0, 48, 35, 16, live && o.attackKey.isPressed());
            key(c, mc, "RMB", 37, 48, 35, 16, live && o.useKey.isPressed());
            key(c, mc, "SPACE", 0, 66, 72, 16, live && o.jumpKey.isPressed());
        }
    }

    // ------------------------------------------------------------ info
    private static final class InfoWidget extends Widget {
        InfoWidget() { super("info", "w_info", true, 0.01f, 0.02f); }

        private List<String> cache;
        private long cacheAt;

        /** Text is rebuilt 10 times a second, not several times every frame. */
        private List<String> lines(MinecraftClient mc, boolean sample) {
            if (sample) return build(mc, true);
            long now = System.currentTimeMillis();
            if (cache == null || now - cacheAt > 100) {
                cache = build(mc, false);
                cacheAt = now;
            }
            return cache;
        }

        private List<String> build(MinecraftClient mc, boolean sample) {
            ModConfig cfg = ModConfig.get();
            boolean live = !sample && mc.player != null && mc.world != null;
            var p = mc.player;
            List<String> l = new ArrayList<>();

            if (cfg.infoFps) l.add(Lang.tr("fps") + ": " + mc.getCurrentFps());
            if (cfg.infoPing) {
                String v = "42 ms";
                if (live) {
                    PlayerListEntry e = mc.getNetworkHandler() == null ? null
                            : mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
                    v = e == null ? null : e.getLatency() + " ms";
                }
                if (v != null) l.add(Lang.tr("ping") + ": " + v);
            }
            if (cfg.infoXyz) {
                l.add(live ? String.format(Locale.ROOT, "XYZ: %.0f %.0f %.0f", p.getX(), p.getY(), p.getZ())
                        : "XYZ: 100 64 -200");
            }
            if (cfg.infoBiome) {
                String biome = live ? mc.world.getBiome(p.getBlockPos()).getKey()
                        .map(k -> k.getValue().getPath()).orElse("?") : "plains";
                l.add(Lang.tr("biome") + ": " + biome);
            }
            if (cfg.infoDir) {
                String d = Lang.tr("n");
                if (live) {
                    float yaw = ((p.getYaw() % 360) + 360) % 360;
                    String[] names = {"s", "w", "n", "e"};
                    d = Lang.tr(names[Math.round(yaw / 90f) % 4]);
                }
                l.add(Lang.tr("dir") + ": " + d);
            }
            if (cfg.infoTime) {
                String t = "12:00";
                if (live) {
                    long tt = (mc.world.getTimeOfDay() % 24000 + 24000) % 24000;
                    t = String.format(Locale.ROOT, "%02d:%02d", (tt / 1000 + 6) % 24, tt % 1000 * 60 / 1000);
                }
                l.add(Lang.tr("time") + ": " + t);
            }
            if (cfg.infoSpeed) {
                double v = live ? Math.hypot(p.getVelocity().x, p.getVelocity().z) * 20 : 4.3;
                l.add(String.format(Locale.ROOT, "%s: %.1f b/s", Lang.tr("speed"), v));
            }
            if (cfg.infoRam) {
                Runtime rt = Runtime.getRuntime();
                long used = (rt.totalMemory() - rt.freeMemory()) >> 20, max = rt.maxMemory() >> 20;
                l.add(String.format(Locale.ROOT, "%s: %d/%d MB", Lang.tr("ram"), used, max));
            }
            if (cfg.infoCps) {
                l.add(live ? "CPS: " + Effects.cpsLeft() + " | " + Effects.cpsRight() : "CPS: 5 | 2");
            }
            if (cfg.infoClock) {
                l.add(Lang.tr("clock") + ": " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
            }
            if (sample && l.isEmpty()) l.add("...");
            return l;
        }

        @Override public boolean hasContent(MinecraftClient mc) { return !lines(mc, false).isEmpty(); }

        @Override
        public int w(MinecraftClient mc, boolean sample) {
            int m = 0;
            for (String s : lines(mc, sample)) m = Math.max(m, mc.textRenderer.getWidth(s));
            return m + 16;
        }

        @Override public int h(MinecraftClient mc, boolean sample) { return lines(mc, sample).size() * 11 + 8; }

        @Override
        public void draw(DrawContext c, MinecraftClient mc, boolean sample) {
            List<String> l = lines(mc, sample);
            box(c, 0, 0, w(mc, sample), h(mc, sample));
            for (int i = 0; i < l.size(); i++) {
                c.drawText(mc.textRenderer, Text.literal(l.get(i)), 8, 5 + i * 11, i == 0 ? accent() : 0xFFFFFFFF, true);
            }
        }
    }

    // ------------------------------------------------------------ potions
    private static final class PotionsWidget extends Widget {
        PotionsWidget() { super("potions", "w_potions", false, 0.84f, 0.30f); }

        private List<String> lines(MinecraftClient mc, boolean sample) {
            List<String> l = new ArrayList<>();
            if (sample || mc.player == null) {
                l.add("Speed II  1:30");
                l.add("Strength  0:45");
                return l;
            }
            for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                String name = e.getEffectType().value().getName().getString();
                String lvl = e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "";
                String time = "**";
                if (!e.isInfinite()) {
                    int sec = e.getDuration() / 20;
                    time = String.format(Locale.ROOT, "%d:%02d", sec / 60, sec % 60);
                }
                l.add(name + lvl + "  " + time);
            }
            return l;
        }

        @Override public boolean hasContent(MinecraftClient mc) {
            return mc.player != null && !mc.player.getStatusEffects().isEmpty();
        }

        @Override
        public int w(MinecraftClient mc, boolean sample) {
            int m = 0;
            for (String s : lines(mc, sample)) m = Math.max(m, mc.textRenderer.getWidth(s));
            return m + 16;
        }

        @Override public int h(MinecraftClient mc, boolean sample) { return lines(mc, sample).size() * 11 + 8; }

        @Override
        public void draw(DrawContext c, MinecraftClient mc, boolean sample) {
            List<String> l = lines(mc, sample);
            box(c, 0, 0, w(mc, sample), h(mc, sample));
            for (int i = 0; i < l.size(); i++) {
                c.drawText(mc.textRenderer, Text.literal(l.get(i)), 8, 5 + i * 11, 0xFFFFFFFF, false);
            }
        }
    }

    // ------------------------------------------------------------ armor
    private static final class ArmorWidget extends Widget {
        private static final EquipmentSlot[] SLOTS = {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND
        };

        ArmorWidget() { super("armor", "w_armor", false, 0.88f, 0.58f); }

        private List<ItemStack> stacks(MinecraftClient mc) {
            List<ItemStack> l = new ArrayList<>();
            if (mc.player == null) return l;
            for (EquipmentSlot s : SLOTS) {
                ItemStack st = mc.player.getEquippedStack(s);
                if (!st.isEmpty()) l.add(st);
            }
            return l;
        }

        @Override public boolean hasContent(MinecraftClient mc) { return !stacks(mc).isEmpty(); }
        @Override public int w(MinecraftClient mc, boolean sample) { return 64; }
        @Override public int h(MinecraftClient mc, boolean sample) {
            return Math.max(1, sample ? 5 : stacks(mc).size()) * 18 + 6;
        }

        @Override
        public void draw(DrawContext c, MinecraftClient mc, boolean sample) {
            box(c, 0, 0, 64, h(mc, sample));
            List<ItemStack> l = stacks(mc);
            for (int i = 0; i < l.size(); i++) {
                ItemStack st = l.get(i);
                int y = 4 + i * 18;
                c.drawItem(st, 5, y);
                if (st.isDamageable()) {
                    int max = st.getMaxDamage();
                    int pct = (max - st.getDamage()) * 100 / Math.max(1, max);
                    int col = pct > 50 ? 0xFF7BE08A : pct > 20 ? 0xFFFFC857 : 0xFFFF5E5E;
                    c.drawText(mc.textRenderer, Text.literal(pct + "%"), 26, y + 4, col, false);
                } else {
                    c.drawText(mc.textRenderer, Text.literal("x" + st.getCount()), 26, y + 4, 0xFFFFFFFF, false);
                }
            }
        }
    }

    /** Used by the editor to colour outlines. */
    public static int themeAccent() { return Theme.cur().accent(); }
}
