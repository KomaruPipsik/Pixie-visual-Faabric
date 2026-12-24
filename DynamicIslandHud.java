package com.custommusic.hud;

import com.custommusic.platform.Platform;
import com.custommusic.Gfx;
import com.custommusic.Lang;
import com.custommusic.audio.MusicManager;
import com.custommusic.audio.Visualizer;
import com.custommusic.config.ModConfig;
import com.custommusic.island.Island;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2fStack;

public final class DynamicIslandHud {
    /** Island size in unscaled units. */
    public static final int ISLAND_W = 200, ISLAND_H = 36;
    private static float animation;
    private static long lastTime = System.currentTimeMillis();

    private DynamicIslandHud() {}

    public static void initialize() {
        Platform.hud(Identifier.of("custom_music_player", "dynamic_island"), DynamicIslandHud::render);
    }

    /** Returns {x, y, w, h} of the island in scaled GUI pixels. */
    public static int[] bounds(ModConfig config, int sw, int sh) {
        int w = Math.round(ISLAND_W * config.scale);
        int h = Math.round(ISLAND_H * config.scale);
        int x, y;
        switch (config.position) {
            case TOP_LEFT -> { x = 12; y = 12; }
            case TOP_RIGHT -> { x = sw - w - 12; y = 12; }
            case BOTTOM_CENTER -> { x = (sw - w) / 2; y = sh - h - 20; }
            case BOTTOM_LEFT -> { x = 12; y = sh - h - 20; }
            case BOTTOM_RIGHT -> { x = sw - w - 12; y = sh - h - 20; }
            case CUSTOM -> {
                x = (sw - w) / 2 + config.offsetX;
                y = 12 + config.offsetY;
            }
            default -> { x = (sw - w) / 2; y = 12; }
        }
        x = Math.max(0, Math.min(sw - w, x));
        y = Math.max(0, Math.min(sh - h, y));
        return new int[]{x, y, w, h};
    }

    private static float width = ISLAND_H, pop;
    private static Island.Note shown;

    private static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ModConfig config = ModConfig.get();
        if (client.player == null || client.options.hudHidden) return;

        // Priority: a notification, then music, then a running timer.
        Island.Note note = Island.current();
        boolean music = config.showIsland && client.currentScreen == null &&
                (MusicManager.isPlaying() || (config.showOnPause && MusicManager.isPaused()));
        boolean timer = config.showIsland && client.currentScreen == null && Island.timerRunning();
        boolean target = note != null || music || timer;

        long now = System.currentTimeMillis();
        float delta = Math.min(3f, Math.max(0.1f, (now - lastTime) / 16f));
        lastTime = now;
        animation += ((target ? 1f : 0f) - animation) * Math.min(1f, 0.18f * delta);
        if (note != shown) {
            if (note != null) pop = 1f; // a little bounce when something new arrives
            shown = note;
        }
        pop *= (float) Math.pow(0.9, delta);
        if (animation < 0.01f) {
            animation = 0;
            width = ISLAND_H;
            return;
        }

        float want = note != null ? 236 : music ? ISLAND_W : timer ? 92 : ISLAND_H;
        width += (want - width) * Math.min(1f, 0.22f * delta);

        int[] b = bounds(config, context.getScaledWindowWidth(), context.getScaledWindowHeight());
        Visualizer.update();
        float s = config.scale * (1f + (note == null ? 0.05f * Visualizer.beat() : 0) + 0.09f * pop);
        float e = 1f - (float) Math.pow(1f - animation, 3);

        int vw = Math.max(ISLAND_H, Math.round(width * e));
        boolean bottom = config.position.name().startsWith("BOTTOM");
        float slide = (1f - animation) * 12f * (bottom ? 1 : -1);
        float px = b[0] + (b[2] - vw * s) / 2f;
        px = Math.max(1, Math.min(context.getScaledWindowWidth() - vw * s - 1, px));
        float py = b[1] + slide;

        Matrix3x2fStack m = context.getMatrices();
        m.pushMatrix();
        m.translate(px, py);
        m.scale(s, s);
        try {
            if (note != null) drawNote(context, client, config, vw, note);
            else if (music || !timer) draw(context, client, config, vw, now);
            else drawTimer(context, client, config, vw);
        } finally {
            m.popMatrix();
        }
    }

    private static void drawNote(DrawContext c, MinecraftClient client, ModConfig config, int vw, Island.Note n) {
        Gfx.rrect(c, 0, 0, vw, ISLAND_H, ISLAND_H / 2, config.background());
        if (vw < 120) return;
        Gfx.rrect(c, 6, 6, 24, 24, 12, Gfx.alpha(n.color(), 0x40));
        c.drawText(client.textRenderer, Text.literal(n.icon()),
                18 - client.textRenderer.getWidth(n.icon()) / 2, 14, n.color(), false);
        int textW = vw - 38 - 14;
        c.drawText(client.textRenderer, Text.literal(client.textRenderer.trimToWidth(n.title(), textW)),
                38, 7, n.color(), false);
        c.drawText(client.textRenderer, Text.literal(client.textRenderer.trimToWidth(n.text(), textW)),
                38, 19, 0xFFFFFFFF, false);
        int bar = Math.round(textW * (1f - Island.age()));
        if (bar > 1) c.fill(38, 31, 38 + bar, 32, Gfx.alpha(n.color(), 0x90));
    }

    private static void drawTimer(DrawContext c, MinecraftClient client, ModConfig config, int vw) {
        Gfx.rrect(c, 0, 0, vw, ISLAND_H, ISLAND_H / 2, config.background());
        if (vw < 70) return;
        String t = Island.time(Island.timerLeft());
        c.drawText(client.textRenderer, Text.literal(t), (vw - client.textRenderer.getWidth(t)) / 2, 11, 0xFFFFFFFF, false);
        int w = vw - 28;
        Gfx.rrect(c, 14, 25, w, 3, 1, 0x55808080);
        Gfx.rrect(c, 14, 25, Math.max(3, Math.round(w * Island.timerProgress())), 3, 1, 0xFFFFB347);
    }

    private static void draw(DrawContext c, MinecraftClient client, ModConfig config, int vw, long now) {
        int h = ISLAND_H;
        int accent = config.accent();
        Gfx.rrect(c, 0, 0, vw, h, h / 2, config.background());

        if (vw < ISLAND_W * 0.85f) return;
        if (Island.timerRunning()) {
            String t = Island.time(Island.timerLeft());
            c.drawText(client.textRenderer, Text.literal(t), vw - 14 - client.textRenderer.getWidth(t), 18, 0xFFFFB347, false);
        }

        // Round icon with animated equalizer bars.
        Gfx.rrect(c, 6, 6, 24, 24, 12, Gfx.alpha(accent, 0x38));
        boolean playing = MusicManager.isPlaying();
        for (int i = 0; i < 4; i++) {
            float lvl = Visualizer.range(2 + i * 6, 8 + i * 6);
            int bar = playing ? 4 + Math.round(lvl * 16f) : 4;
            int bx = 9 + i * 5;
            c.fill(bx, 18 - bar / 2, bx + 3, 18 + (bar + 1) / 2, accent);
        }

        int textX = 38;
        int textW = vw - textX - 14;
        String name = MusicManager.getCurrentTitle();
        if (name.isBlank()) name = Lang.tr("default_title");
        c.drawText(client.textRenderer, Text.literal(client.textRenderer.trimToWidth(name, textW)),
                textX, 7, 0xFFFFFFFF, false);

        String time = MusicManager.formatTime(MusicManager.getPosition()) + " / "
                + MusicManager.formatTime(MusicManager.getDuration());
        c.drawText(client.textRenderer, Text.literal(time), textX, 18, 0xFF9AA0AD, false);

        int barW = vw - textX - 14;
        Gfx.rrect(c, textX, 29, barW, 2, 1, 0x55808080);
        int filled = (int) (barW * MusicManager.getProgress());
        if (filled > 0) Gfx.rrect(c, textX, 29, Math.max(2, filled), 2, 1, accent);
    }
}
