package com.custommusic.screen;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/** Draws the mod's own pictures from textures/gui. */
final class Tex {
    private static final Map<String, Identifier> IDS = new HashMap<>();

    private Tex() {}

    static void draw(DrawContext c, String name, int x, int y, int w, int h, int color,
                     int u, int v, int regionW, int regionH, int texW, int texH) {
        Identifier id = IDS.computeIfAbsent(name,
                n -> Identifier.of("custom_music_player", "textures/gui/" + n + ".png"));
        c.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, regionW, regionH, texW, texH, color);
    }

    /** A whole square picture of the given size in pixels. */
    static void square(DrawContext c, String name, int x, int y, int size, int pixels, int color) {
        draw(c, name, x, y, size, size, color, 0, 0, pixels, pixels, pixels, pixels);
    }
}
