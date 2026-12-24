package com.custommusic.screen;

import net.minecraft.client.gui.DrawContext;

/** Menu icons: one strip of 48x48 white pictures, in the order of the Tab enum, tinted when drawn. */
final class Icons {
    private static final int CELL = 48, COUNT = 20;

    private Icons() {}

    static void draw(DrawContext c, MusicPlayerScreen.Tab tab, int x, int y, int size, int color) {
        Tex.draw(c, "icons", x, y, size, size, color, tab.ordinal() * CELL, 0, CELL, CELL, CELL * COUNT, CELL);
    }
}
