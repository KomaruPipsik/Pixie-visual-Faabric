package com.custommusic;

import net.minecraft.client.gui.DrawContext;

public final class Gfx {
    private Gfx() {}

    /** Filled rectangle with properly rounded corners. */
    public static void rrect(DrawContext c, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) {
            c.fill(x, y, x + w, y + h, color);
            return;
        }
        c.fill(x, y + r, x + w, y + h - r, color);
        int[] insets = insets(r);
        for (int i = 0; i < r; i++) {
            int inset = insets[i];
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
    }

    private static final int[][] INSETS = new int[65][];

    /** Corner shape for a radius, worked out once. */
    private static int[] insets(int r) {
        int[] out = r < INSETS.length ? INSETS[r] : null;
        if (out != null) return out;
        out = new int[r];
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            out[i] = (int) Math.round(r - Math.sqrt(Math.max(0, r * (double) r - dy * dy)));
        }
        if (r < INSETS.length) INSETS[r] = out;
        return out;
    }

    public static int alpha(int color, int a) {
        return (a << 24) | (color & 0xFFFFFF);
    }
}
