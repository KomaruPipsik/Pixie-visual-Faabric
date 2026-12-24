package com.custommusic.screen;

import com.custommusic.Lang;
import com.custommusic.config.ModConfig;
import com.custommusic.config.ModConfig.WidgetState;
import com.custommusic.hud.HudWidgets;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Lets the player drag HUD widgets around, resize them and switch them on/off. */
public final class HudEditorScreen extends Screen {
    private final Screen parent;
    private HudWidgets.Widget dragging;
    private double grabX, grabY;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("HUD editor"));
        this.parent = parent;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        var mc = client;
        int accent = ModConfig.get().accent();
        for (HudWidgets.Widget w : HudWidgets.ALL) {
            WidgetState st = w.state();
            int[] p = HudWidgets.pos(w, mc, true, width, height);
            boolean hover = mx >= p[0] && mx <= p[0] + p[2] && my >= p[1] && my <= p[1] + p[3];
            HudWidgets.drawAt(w, c, mc, true, p[0], p[1]);
            if (!st.enabled) c.fill(p[0], p[1], p[0] + p[2], p[1] + p[3], 0xA0000000);
            int col = w == dragging || hover ? accent : 0x66FFFFFF;
            c.fill(p[0] - 1, p[1] - 1, p[0] + p[2] + 1, p[1], col);
            c.fill(p[0] - 1, p[1] + p[3], p[0] + p[2] + 1, p[1] + p[3] + 1, col);
            c.fill(p[0] - 1, p[1], p[0], p[1] + p[3], col);
            c.fill(p[0] + p[2], p[1], p[0] + p[2] + 1, p[1] + p[3], col);
            c.drawText(textRenderer, Text.literal(Lang.tr(w.nameKey) + (st.enabled ? "" : "  [" + Lang.tr("off") + "]")),
                    p[0], Math.max(2, p[1] - 11), 0xFFFFFFFF, true);
        }
        String hint = Lang.tr("editor_hint");
        c.drawText(textRenderer, Text.literal(hint), (width - textRenderer.getWidth(hint)) / 2, height / 2 - 4, 0xFFFFFFFF, true);
    }

    private HudWidgets.Widget at(double mx, double my) {
        for (int i = HudWidgets.ALL.size() - 1; i >= 0; i--) {
            HudWidgets.Widget w = HudWidgets.ALL.get(i);
            int[] p = HudWidgets.pos(w, client, true, width, height);
            if (mx >= p[0] && mx <= p[0] + p[2] && my >= p[1] && my <= p[1] + p[3]) return w;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        HudWidgets.Widget w = at(click.x(), click.y());
        if (w == null) return super.mouseClicked(click, doubled);
        if (click.button() == 1) {
            WidgetState st = w.state();
            st.enabled = !st.enabled;
            ModConfig.save();
            return true;
        }
        if (click.button() == 0) {
            int[] p = HudWidgets.pos(w, client, true, width, height);
            dragging = w;
            grabX = click.x() - p[0];
            grabY = click.y() - p[1];
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragging != null && click.button() == 0) {
            WidgetState st = dragging.state();
            st.fx = (float) Math.max(0, Math.min(1, (click.x() - grabX) / width));
            st.fy = (float) Math.max(0, Math.min(1, (click.y() - grabY) / height));
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != null) {
            dragging = null;
            ModConfig.save();
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        HudWidgets.Widget w = at(mx, my);
        if (w == null) return super.mouseScrolled(mx, my, horizontal, vertical);
        WidgetState st = w.state();
        st.scale = Math.max(0.5f, Math.min(2.5f, st.scale + (float) Math.signum(vertical) * 0.1f));
        ModConfig.save();
        return true;
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }
}
