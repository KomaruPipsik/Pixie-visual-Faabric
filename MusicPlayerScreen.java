package com.custommusic.screen;

import com.custommusic.Gfx;
import com.custommusic.Lang;
import com.custommusic.audio.MusicManager;
import com.custommusic.config.ModConfig;
import com.custommusic.config.ModConfig.IslandPosition;
import com.custommusic.binds.BindManager;
import com.custommusic.config.Theme;
import com.custommusic.hud.DynamicIslandHud;
import com.custommusic.hud.HudWidgets;
import com.custommusic.island.Island;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.ItemStack;
import com.custommusic.profile.ProfileManager;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The whole UI is laid out in a fixed "virtual" W x H space and then scaled down to fit
 * the window, so it always fits on screen at any GUI scale.
 */
public final class MusicPlayerScreen extends Screen {
    enum Tab { HOME, PLAYER, SETTINGS, NOTIFY, HUD, WIDGETS, CROSSHAIR, EFFECTS, COSMETICS, WORLD, PVP, KITS, GAMES, THEMES, OPTIMIZE, BINDS, PROFILE, CAPE, WAYPOINTS, SHIFT }

    /** The sections in the rail; each holds one or several pages. */
    enum Group {
        HOME(Tab.HOME), MUSIC(Tab.PLAYER), LOOK(Tab.COSMETICS, Tab.CAPE, Tab.THEMES),
        SCREEN(Tab.HUD, Tab.WIDGETS, Tab.SETTINGS, Tab.NOTIFY), COMBAT(Tab.CROSSHAIR, Tab.PVP, Tab.EFFECTS),
        WORLD(Tab.WAYPOINTS, Tab.WORLD), HELPERS(Tab.SHIFT, Tab.BINDS, Tab.KITS), GAMES(Tab.GAMES),
        SYSTEM(Tab.OPTIMIZE, Tab.PROFILE);

        final Tab[] tabs;

        Group(Tab... tabs) { this.tabs = tabs; }

        static Group of(Tab t) {
            for (Group g : values()) for (Tab x : g.tabs) if (x == t) return g;
            return HOME;
        }
    }

    static String groupName(Group g) {
        boolean ru = Lang.isRu();
        return switch (g) {
            case HOME -> ru ? "Главная" : "Home";
            case MUSIC -> ru ? "Музыка" : "Music";
            case LOOK -> ru ? "Внешний вид" : "Looks";
            case SCREEN -> ru ? "Экран" : "Screen";
            case COMBAT -> ru ? "Бой" : "Combat";
            case WORLD -> ru ? "Мир и метки" : "World";
            case HELPERS -> ru ? "Помощники" : "Helpers";
            case GAMES -> ru ? "Мини-игры" : "Mini games";
            case SYSTEM -> ru ? "Система" : "System";
        };
    }

    /** A group opens on the page that was used last. */
    void openGroup(Group g) {
        Tab t = lastInGroup.getOrDefault(g, g.tabs[0]);
        setTab(t);
    }

    /** A text field that pages place in virtual coordinates. */
    static final class Field {
        TextFieldWidget widget;
        boolean used;
        int x, y, w;
        String text() { return widget == null ? "" : widget.getText(); }
    }

    interface Drag { void accept(double vx, double vy); }

    private record Hit(int x, int y, int w, int h, Runnable click, Drag drag) {
        boolean contains(double px, double py) {
            return px >= x && px <= x + w && py >= y && py <= y + h;
        }
    }

    /** Sidebar width and content width. */
    static final int SIDE = 62;
    private static final int CW = 460;
    static final int W = SIDE + CW, H = 320;
    private static final int[] PRESETS = {
            0xFF42D6A4, 0xFF5A9BFF, 0xFFFF8C42,
            0xFFFF5E87, 0xFFB77AFF, 0xFFFFFFFF
    };

    private static boolean openedBefore;
    private static final java.util.Map<Group, Tab> lastInGroup = new java.util.EnumMap<>(Group.class);
    /** How far each button has lit up under the mouse. */
    private final java.util.Map<String, Float> hoverGlow = new java.util.HashMap<>();
    private String hovered = "", hoveredBefore = "";
    private long tabAt;

    private Tab tab;
    private TextFieldWidget hexField, scriptField;
    private final Field hex = new Field(), script = new Field(), words = new Field();
    final Field search = new Field(), name = new Field();
    private final Field[] fields = {hex, script, words, search, name};
    Theme th = Theme.ALL[0];
    private long openedAt;
    private int selBind;
    private int bindScroll;
    private int selWidget;
    private boolean capturing;

    private final List<Hit> hits = new ArrayList<>();
    private Hit active;
    private String railTip;
    private int railTipY;
    private double ox, oy, s = 1;
    private double mvx, mvy;

    public MusicPlayerScreen() {
        super(Text.literal("Pixie Visual"));
        ModConfig cfg = ModConfig.get();
        tab = Tab.HOME;
        // The first opening of a game session shows the main screen, later ones return where you were.
        if (openedBefore && !cfg.alwaysHome) {
            for (Tab t : Tab.values()) if (t.name().equals(cfg.lastTab)) tab = t;
        }
        openedBefore = true;
    }

    private TextFieldWidget makeField(Field f, int max, String placeholder) {
        TextFieldWidget w = new TextFieldWidget(textRenderer, 0, 0, 100, 20, Text.literal(placeholder));
        w.setMaxLength(max);
        w.setPlaceholder(Text.literal(placeholder));
        w.setVisible(false);
        f.widget = w;
        addDrawableChild(w);
        return w;
    }

    @Override
    protected void init() {
        if (openedAt == 0) openedAt = Util.getMeasuringTimeMs();
        String keepSearch = search.text(), keepName = name.text();
        ModConfig cfg = ModConfig.get();
        boolean ru = Lang.isRu();

        hexField = makeField(hex, 7, "#42D6A4");
        hexField.setText(String.format("#%06X", cfg.accentColor & 0xFFFFFF));
        hexField.setChangedListener(t -> ModConfig.setAccentHex(t));

        scriptField = makeField(script, 400, "item:spear; use; wait:3; restore");
        loadScriptField();
        scriptField.setChangedListener(t -> {
            ModConfig.BindData b = curBind();
            if (b != null) {
                b.script = t;
                ModConfig.save();
            }
        });

        TextFieldWidget w = makeField(words, 120, ru ? "клан, прозвище" : "clan, nickname");
        w.setText(cfg.mentionKeywords);
        w.setChangedListener(t -> {
            ModConfig.get().mentionKeywords = t;
            ModConfig.save();
        });
        makeField(search, 40, ru ? "Поиск..." : "Search...").setText(keepSearch);
        makeField(name, 24, ru ? "Название" : "Name").setText(keepName);
    }

    private void loadScriptField() {
        if (scriptField == null) return;
        ModConfig.BindData b = curBind();
        scriptField.setText(b == null ? "" : b.script);
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        // In 1.21.6+ Screen.render() already calls renderBackground(), and the blur may only be
        // applied once per frame, so the UI is drawn here instead of in render().
        super.renderBackground(c, mx, my, delta);

        th = Theme.cur();
        float t = Math.min(1f, (Util.getMeasuringTimeMs() - openedAt) / 180f);
        float ease = 1f - (float) Math.pow(1f - t, 3);
        double base = Math.max(0.3, Math.min(1.0, Math.min((width - 12.0) / W, (height - 12.0) / H)));
        s = base * (0.92 + 0.08 * ease);
        ox = (width - W * s) / 2.0;
        oy = (height - H * s) / 2.0;
        mvx = (mx - ox) / s;
        mvy = (my - oy) / s;
        hits.clear();
        if (!hovered.isEmpty() && !hovered.equals(hoveredBefore) && ModConfig.get().menuSounds) {
            Island.sound("block.note_block.hat", 1.8f, 0.12f);
        }
        hoveredBefore = hovered;
        hovered = "";
        for (Field f : fields) f.used = false;

        Matrix3x2fStack m = c.getMatrices();
        m.pushMatrix();
        m.translate((float) ox, (float) oy);
        m.scale((float) s, (float) s);
        try {
            drawUi(c);
        } finally {
            m.popMatrix();
        }

        // The skin is drawn in real screen coordinates.
        if (tab == Tab.HOME && client.player != null) {
            InventoryScreen.drawEntity(c, (int) (ox + (W / 2 - 40) * s), (int) (oy + 92 * s),
                    (int) (ox + (W / 2 + 40) * s), (int) (oy + 220 * s), (int) Math.round(52 * s), 0.0625f,
                    mx, my, client.player);
        }
        if (tab == Tab.COSMETICS) WardrobePage.preview(c, ox, oy, s, false);
        if (tab == Tab.CAPE) WardrobePage.preview(c, ox, oy, s, true);
        for (Field f : fields) place(f);
    }

    private void place(Field f) {
        TextFieldWidget w = f.widget;
        w.setVisible(f.used);
        if (!f.used) {
            if (w.isFocused()) w.setFocused(false);
            return;
        }
        w.setX((int) Math.round(ox + f.x * s));
        w.setY((int) Math.round(oy + (f.y + 9) * s - 10));
        w.setWidth(Math.max(40, (int) Math.round(f.w * s)));
    }

    /** Called by pages that need a text field this frame. */
    void field(Field f, int x, int y, int w) {
        f.used = true;
        f.x = x;
        f.y = y;
        f.w = w;
    }

    static String tabName(Tab t) {
        boolean ru = Lang.isRu();
        return switch (t) {
            case HOME -> ru ? "Главная" : "Home";
            case NOTIFY -> ru ? "Уведомления" : "Notifications";
            case PVP -> "PvP";
            case KITS -> ru ? "Наборы" : "Kits";
            case GAMES -> ru ? "Мини-игры" : "Mini games";
            case PLAYER -> ru ? "Музыка" : "Music";
            case SETTINGS -> ru ? "Остров" : "Island";
            case HUD -> "HUD";
            case WIDGETS -> ru ? "Виджеты" : "Widgets";
            case CROSSHAIR -> ru ? "Прицел и удары" : "Combat visuals";
            case EFFECTS -> ru ? "Эффекты" : "Effects";
            case COSMETICS -> ru ? "Гардероб" : "Wardrobe";
            case WORLD -> ru ? "Мир" : "World";
            case THEMES -> ru ? "Темы" : "Themes";
            case OPTIMIZE -> ru ? "Оптимизация" : "Performance";
            case BINDS -> ru ? "Бинды" : "Binds";
            case CAPE -> ru ? "Свой плащ" : "My cape";
            case WAYPOINTS -> ru ? "Метки" : "Marks";
            case SHIFT -> "Shift";
            case PROFILE -> ru ? "Профиль" : "Profile";
        };
    }

    private void drawUi(DrawContext c) {
        Gfx.rrect(c, -1, -1, W + 2, H + 2, 13, Gfx.alpha(accent(), 0x60));
        Gfx.rrect(c, 0, 0, W, H, 12, th.panel());
        // the painted sky, faint behind the pages and bright on the main screen
        Tex.draw(c, "home_bg", 0, 0, W, H, tab == Tab.HOME ? 0xFFFFFFFF : 0x48FFFFFF, 0, 0, W, H, W, H);
        if (tab == Tab.HOME) {
            HomePage.draw(c, this, openedAt);
            button(c, "X", W - 28, 10, 18, 18, false, this::close);
            return;
        }
        drawRail(c);
        button(c, "X", W - 28, 10, 18, 18, false, this::close);

        // Pages are drawn in their own coordinate space to the right of the rail.
        int first = hits.size();
        Matrix3x2fStack m = c.getMatrices();
        m.pushMatrix();
        float in = Math.min(1f, (Util.getMeasuringTimeMs() - tabAt) / 160f);
        float slide = (1 - in) * (1 - in) * 22;
        m.translate(SIDE + slide, 0);
        mvx -= SIDE;
        try {
            drawPage(c);
        } finally {
            mvx += SIDE;
            m.popMatrix();
        }
        for (int i = first; i < hits.size(); i++) {
            Hit h = hits.get(i);
            Drag d = h.drag();
            Drag shifted = d == null ? null : (vx, vy) -> d.accept(vx - SIDE, vy);
            hits.set(i, new Hit(h.x() + SIDE, h.y(), h.w(), h.h(), h.click(), shifted));
        }
        for (Field f : fields) if (f.used) f.x += SIDE;
    }

    /** Narrow column of icons; the name of the hovered one pops out next to it. */
    private void drawRail(DrawContext c) {
        Gfx.rrect(c, 4, 4, SIDE - 6, H - 8, 10, th.card());
        Group[] groups = Group.values();
        Group current = Group.of(tab);
        Group hovered = null;
        int tipY = 0;
        for (int i = 0; i < groups.length; i++) {
            final Group g = groups[i];
            int x = 17, y = 10 + i * 34, size = 28;
            boolean sel = current == g;
            boolean hover = inside(mvx, mvy, x, y, size, size);
            if (hover) this.hovered = "rail" + i;
            float k = glow("rail" + i, hover);
            if (sel) Gfx.rrect(c, x, y, size, size, 9, accent());
            else if (k > 0.02f) Gfx.rrect(c, x, y, size, size, 9, Gfx.alpha(accent(), (int) (k * 0x48)));
            int icon = 18 + Math.round(k * 2);
            Icons.draw(c, g == Group.HOME ? Tab.HOME : g.tabs[0], x + (size - icon) / 2, y + (size - icon) / 2, icon,
                    sel ? 0xFF10131A : hover ? accent() : 0xFFB9C0CF);
            hits.add(new Hit(x, y, size, size, () -> openGroup(g), null));
            if (hover) {
                hovered = g;
                tipY = y + size / 2 - 7;
            }
        }
        if (hovered != null) {
            // drawn after the page so nothing covers it
            railTip = groupName(hovered);
            railTipY = tipY;
        } else {
            railTip = null;
        }
    }

    private void drawPage(DrawContext c) {
        drawHeader(c);

        ModConfig cfg = ModConfig.get();
        switch (tab) {
            case HOME -> {}
            case PLAYER -> PlayerPage.draw(c, this);
            case SETTINGS -> drawSettings(c);
            case NOTIFY -> drawNotify(c, cfg);
            case HUD -> drawOptions(c, Pages.hud(cfg, () -> client.setScreen(new HudEditorScreen(this))));
            case WIDGETS -> drawWidgets(c);
            case CROSSHAIR -> drawOptions(c, Pages.crosshair(cfg));
            case EFFECTS -> drawOptions(c, Pages.effects(cfg));
            case COSMETICS -> WardrobePage.draw(c, this);
            case WORLD -> drawOptions(c, Pages.world(cfg));
            case PVP -> drawPvp(c, cfg);
            case KITS -> KitsPage.draw(c, this);
            case GAMES -> GamesPage.draw(c, this);
            case THEMES -> drawOptions(c, Pages.themes(cfg));
            case OPTIMIZE -> {
                drawOptions(c, Pages.optimize(cfg));
                boolean ru = Lang.isRu();
                txt(c, ru ? "Для большого прироста FPS поставь ещё моды Sodium и Lithium."
                        : "For a big FPS gain also install the Sodium and Lithium mods.", 20, 110, 0xFF9AA0AD);
                txt(c, "FPS: " + client.getCurrentFps(), 20, 126, accent());
            }
            case BINDS -> drawBinds(c);
            case PROFILE -> drawProfile(c);
            case CAPE -> CapePage.draw(c, this);
            case WAYPOINTS -> WaypointPage.draw(c, this);
            case SHIFT -> ShiftPage.draw(c, this);
        }
        if (railTip != null) {
            int tw = width(railTip) + 14;
            Gfx.rrect(c, 1, railTipY - 1, tw + 2, 17, 6, accent());
            Gfx.rrect(c, 2, railTipY, tw, 15, 5, 0xFF10131A);
            txt(c, railTip, 9, railTipY + 4, 0xFFFFFFFF);
        }
    }

    /** The page title, or the pages of the group as small tabs. */
    private void drawHeader(DrawContext c) {
        Group group = Group.of(tab);
        if (group.tabs.length == 1) {
            Icons.draw(c, tab, 20, 11, 16, accent());
            txt(c, tabName(tab), 42, 16, 0xFFFFFFFF);
            c.fill(20, 30, 42 + width(tabName(tab)), 32, accent());
            return;
        }
        int x = 20;
        for (Tab t : group.tabs) {
            String label = tabName(t);
            int w = width(label) + 28;
            boolean sel = t == tab;
            boolean hover = inside(mvx, mvy, x, 10, w, 20);
            if (hover) hovered = "head" + t;
            float k = glow("head" + t, hover);
            Gfx.rrect(c, x, 10, w, 20, 8, sel ? accent() : Gfx.alpha(0xFFFFFFFF, 0x16 + (int) (k * 0x28)));
            Icons.draw(c, t, x + 6, 14, 12, sel ? 0xFF10131A : 0xFFB9C0CF);
            txt(c, label, x + 22, 16, sel ? 0xFF10131A : 0xFFFFFFFF);
            hits.add(new Hit(x, 10, w, 20, () -> setTab(t), null));
            x += w + 5;
        }
    }

    private float glow(String id, boolean hover) {
        float now = hoverGlow.getOrDefault(id, 0f);
        now += ((hover ? 1 : 0) - now) * 0.22f;
        hoverGlow.put(id, now);
        return now;
    }

    private void drawNotify(DrawContext c, ModConfig cfg) {
        boolean ru = Lang.isRu();
        drawOptions(c, Pages.notify(cfg));
        txt(c, ru ? "Ещё слова, на которые реагировать (через запятую):"
                : "More words to react to (comma separated):", 20, 148, 0xFFAAAAAA);
        field(words, 20, 160, 420);

        txt(c, ru ? "Таймер на острове" : "Island timer", 20, 196, accent());
        int[] secs = {30, 60, 180, 300, 600};
        String[] labels = ru ? new String[]{"30 с", "1 мин", "3 мин", "5 мин", "10 мин"}
                : new String[]{"30 s", "1 min", "3 min", "5 min", "10 min"};
        for (int i = 0; i < secs.length; i++) {
            int sec = secs[i];
            button(c, labels[i], 20 + i * 62, 210, 58, 20, false, () -> Island.startTimer(sec));
        }
        button(c, ru ? "Стоп" : "Stop", 332, 210, 58, 20, Island.timerRunning(), Island::stopTimer);
        if (Island.timerRunning()) txt(c, Island.time(Island.timerLeft()), 398, 216, 0xFFFFB347);
    }

    private void drawPvp(DrawContext c, ModConfig cfg) {
        boolean ru = Lang.isRu();
        drawOptions(c, Pages.pvp(cfg));
        String[] lines = ru ? new String[]{
                "Низкий огонь и маленький щит перезагружают ресурсы (пара секунд).",
                "Низкий огонь виден и на горящих блоках.",
                "Щит врага: сигнал, когда после твоего удара топором он опустил щит.",
                "Урон булавы — без учёта брони и чар.",
                "На некоторых серверах помощники запрещены — проверь правила."
        } : new String[]{
                "Low fire and small shield reload resources (a few seconds).",
                "Low fire also changes burning blocks.",
                "Enemy shield: signals when he drops it after your axe hit.",
                "Mace damage ignores armour and enchantments.",
                "Some servers forbid helpers - check their rules."
        };
        for (int i = 0; i < lines.length; i++) txt(c, lines[i], 20, 132 + i * 13, 0xFF8A90A0);
    }

    /** Two columns of buttons and sliders; the hovered one explains itself at the bottom. */
    private void drawOptions(DrawContext c, List<Pages.Opt> options) {
        String help = "";
        for (int i = 0; i < options.size(); i++) {
            Pages.Opt o = options.get(i);
            int x = 20 + (i % 2) * 213, y = 40 + (i / 2) * 24, w = 207;
            if (inside(mvx, mvy, x, y, w, 20)) help = o.hint();
            if (o.slide() == null) {
                button(c, o.label(), x, y, w, 20, o.on(), o.click());
            } else {
                Gfx.rrect(c, x, y, w, 20, 4, th.btn());
                txt(c, textRenderer.trimToWidth(o.label(), 108), x + 8, y + 6, 0xFFFFFFFF);
                int sx = x + 120, sw = 76;
                slider(c, sx, y + 5, sw, o.value(), (vx, vy) -> o.slide().accept((vx - sx) / sw));
            }
        }
        if (!help.isEmpty()) txt(c, textRenderer.trimToWidth(help, CW - 40), 20, H - 26, 0xFF9AA0AD);
    }

    /** True while a mini game is on screen. */
    public boolean playing() { return tab == Tab.GAMES; }

    void setTab(Tab t) {
        if (tab != t) tabAt = Util.getMeasuringTimeMs();
        tab = t;
        lastInGroup.put(Group.of(t), t);
        ShiftPage.capturing = false;
        capturing = false;
        for (Field f : fields) f.widget.setFocused(false);
        setFocused(null);
        ModConfig.get().lastTab = t.name();
        ModConfig.save();
        if (t == Tab.BINDS) loadScriptField();
    }

    private void drawSettings(DrawContext c) {
        ModConfig cfg = ModConfig.get();

        // ---- left column
        int lx = 20, lw = 200;
        txt(c, Lang.tr("accent"), lx, 66, 0xFFFFFFFF);
        for (int i = 0; i < PRESETS.length; i++) {
            final int color = PRESETS[i];
            int px = lx + i * 34;
            boolean sel = (cfg.accentColor & 0xFFFFFF) == (color & 0xFFFFFF);
            if (sel) Gfx.rrect(c, px - 2, 79, 30, 24, 5, 0xFFFFFFFF);
            Gfx.rrect(c, px, 81, 26, 20, 4, color);
            hits.add(new Hit(px, 81, 26, 20, () -> {
                cfg.accentColor = color;
                ModConfig.save();
                hexField.setText(String.format("#%06X", color & 0xFFFFFF));
            }, null));
        }
        txt(c, "HEX", lx, 114, 0xFFAAAAAA);
        field(hex, lx + 34, 108, 150);

        txt(c, Lang.tr("transparency"), lx, 136, 0xFFFFFFFF);
        slider(c, lx, 150, lw, cfg.alpha, (vx, vy) -> cfg.setAlpha((float) ((vx - lx) / lw)));
        txt(c, Lang.tr("island_scale"), lx, 172, 0xFFFFFFFF);
        slider(c, lx, 186, lw, (cfg.scale - 0.5f) / 1.5f,
                (vx, vy) -> cfg.setScale(0.5f + (float) ((vx - lx) / lw) * 1.5f));

        button(c, Lang.tr("show_island") + ": " + onOff(cfg.showIsland), lx, 214, lw, 18,
                cfg.showIsland, cfg::toggleIsland);
        button(c, Lang.tr("show_paused") + ": " + onOff(cfg.showOnPause), lx, 238, lw, 18,
                cfg.showOnPause, cfg::toggleShowOnPause);
        String mode = switch (cfg.language) {
            case "en" -> "English";
            case "ru" -> "Русский";
            default -> Lang.tr("lang_auto");
        };
        button(c, Lang.tr("language") + ": " + mode, lx, 262, lw, 18, false, cfg::cycleLanguage);

        // ---- right column
        int rx = 240;
        txt(c, Lang.tr("position"), rx, 66, 0xFFFFFFFF);
        IslandPosition[] order = {
                IslandPosition.TOP_LEFT, IslandPosition.TOP_CENTER, IslandPosition.TOP_RIGHT,
                IslandPosition.BOTTOM_LEFT, IslandPosition.BOTTOM_CENTER, IslandPosition.BOTTOM_RIGHT
        };
        String[] keys = {"pos_top_left", "pos_top_center", "pos_top_right",
                "pos_bottom_left", "pos_bottom_center", "pos_bottom_right"};
        for (int i = 0; i < 6; i++) {
            final IslandPosition p = order[i];
            int bx = rx + (i / 3) * 102, by = 80 + (i % 3) * 22;
            button(c, Lang.tr(keys[i]), bx, by, 98, 18, cfg.position == p, () -> cfg.setPosition(p));
        }

        txt(c, Lang.tr("custom_hint"), rx, 150, 0xFFAAAAAA);
        drawMap(c, cfg, rx, 164);
    }

    /** A miniature of the screen: click it to put the island anywhere. */
    private void drawMap(DrawContext c, ModConfig cfg, int mx0, int my0) {
        double f = Math.min(200.0 / width, 108.0 / height);
        int mw = (int) (width * f), mh = (int) (height * f);
        Gfx.rrect(c, mx0 - 1, my0 - 1, mw + 2, mh + 2, 3, 0xFF3A4152);
        c.fill(mx0, my0, mx0 + mw, my0 + mh, 0xFF0F1117);

        int[] b = DynamicIslandHud.bounds(cfg, width, height);
        int ix = mx0 + (int) (b[0] * f), iy = my0 + (int) (b[1] * f);
        int iw = Math.max(6, (int) (b[2] * f)), ih = Math.max(3, (int) (b[3] * f));
        Gfx.rrect(c, ix, iy, iw, ih, ih / 2, accent());

        final double ff = f;
        hits.add(new Hit(mx0, my0, mw, mh, () -> {}, (vx, vy) -> {
            double gx = (vx - mx0) / ff, gy = (vy - my0) / ff;
            int ww = Math.round(DynamicIslandHud.ISLAND_W * cfg.scale);
            int hh = Math.round(DynamicIslandHud.ISLAND_H * cfg.scale);
            int offX = (int) Math.round(gx - width / 2.0);
            int offY = (int) Math.round(gy - hh / 2.0 - 12);
            offX = Math.max(-(width - ww) / 2, Math.min((width - ww) / 2, offX));
            offY = Math.max(-12, Math.min(height - hh - 12, offY));
            cfg.setOffset(offX, offY);
        }));
    }

    private String onOffLabel(String key, boolean v) { return Lang.tr(key) + ": " + onOff(v); }

    private void toggleBtn(DrawContext c, String key, boolean v, int x, int y, int w, Runnable r) {
        button(c, onOffLabel(key, v), x, y, w, 18, v, () -> { r.run(); ModConfig.save(); });
    }

    private void drawWidgets(DrawContext c) {
        ModConfig cfg = ModConfig.get();
        var all = HudWidgets.ALL;
        selWidget = Math.max(0, Math.min(all.size() - 1, selWidget));

        for (int i = 0; i < all.size(); i++) {
            final int idx = i;
            HudWidgets.Widget wd = all.get(i);
            int ry = 40 + i * 20;
            boolean sel = i == selWidget;
            Gfx.rrect(c, 20, ry, 150, 18, 5, sel ? Gfx.alpha(accent(), 0x40) : th.card());
            String nm = textRenderer.trimToWidth(Lang.tr(wd.nameKey), 112);
            txt(c, nm, 28, ry + 5, wd.state().enabled ? (sel ? accent() : 0xFFFFFFFF) : 0xFF666666);
            c.fill(158, ry + 6, 164, ry + 12, wd.state().enabled ? accent() : 0xFF444444);
            hits.add(new Hit(20, ry, 150, 18, () -> selWidget = idx, null));
        }
        button(c, Lang.tr("widget_reset_all"), 20, 40 + all.size() * 20 + 4, 150, 18, false, () -> {
            for (HudWidgets.Widget w : HudWidgets.ALL) w.resetState();
            ModConfig.save();
        });

        HudWidgets.Widget wd = all.get(selWidget);
        var st = wd.state();
        int rx = 186, rw = 254;
        txt(c, Lang.tr(wd.nameKey), rx, 64, accent());
        toggleBtn(c, "bind_enabled", st.enabled, rx, 78, rw, () -> st.enabled = !st.enabled);

        int sx = rx + 78, sw = 120;
        txt(c, Lang.tr("widget_size"), rx, 106, 0xFFFFFFFF);
        slider(c, sx, 105, sw, (st.scale - 0.5f) / 2f, (vx, vy) -> {
            float v = (float) Math.max(0, Math.min(1, (vx - sx) / sw));
            st.scale = Math.round((0.5f + v * 2f) * 20f) / 20f;
            ModConfig.save();
        });
        txt(c, String.format(java.util.Locale.ROOT, "%.2fx", st.scale), sx + sw + 12, 106, 0xFFAAAAAA);

        txt(c, Lang.tr("widget_opacity"), rx, 128, 0xFFFFFFFF);
        slider(c, sx, 127, sw, st.opacity, (vx, vy) -> {
            st.opacity = (float) Math.max(0, Math.min(1, (vx - sx) / sw));
            ModConfig.save();
        });
        txt(c, Math.round(st.opacity * 100) + "%", sx + sw + 12, 128, 0xFFAAAAAA);

        toggleBtn(c, "widget_bg", st.background, rx, 150, 124, () -> st.background = !st.background);
        button(c, Lang.tr("widget_reset"), rx + 130, 150, 124, 18, false, () -> { wd.resetState(); ModConfig.save(); });

        if (wd.id.equals("info")) {
            txt(c, Lang.tr("info_lines"), rx, 178, 0xFFAAAAAA);
            String[] keys = {"fps", "ping", "info_xyz", "biome", "dir", "time", "speed", "ram", "cps", "clock"};
            Runnable[] acts = {
                    () -> cfg.infoFps = !cfg.infoFps, () -> cfg.infoPing = !cfg.infoPing,
                    () -> cfg.infoXyz = !cfg.infoXyz, () -> cfg.infoBiome = !cfg.infoBiome,
                    () -> cfg.infoDir = !cfg.infoDir, () -> cfg.infoTime = !cfg.infoTime,
                    () -> cfg.infoSpeed = !cfg.infoSpeed, () -> cfg.infoRam = !cfg.infoRam,
                    () -> cfg.infoCps = !cfg.infoCps, () -> cfg.infoClock = !cfg.infoClock};
            boolean[] vals = {cfg.infoFps, cfg.infoPing, cfg.infoXyz, cfg.infoBiome, cfg.infoDir,
                    cfg.infoTime, cfg.infoSpeed, cfg.infoRam, cfg.infoCps, cfg.infoClock};
            for (int i = 0; i < keys.length; i++) {
                toggleBtn(c, keys[i], vals[i], rx + (i % 2) * 130, 192 + (i / 2) * 20, 124, acts[i]);
            }
        } else {
            button(c, Lang.tr("edit_hud"), rx, 186, rw, 20, false,
                    () -> client.setScreen(new HudEditorScreen(this)));
        }
    }

    private ModConfig.BindData curBind() {
        var l = ModConfig.get().binds;
        return selBind >= 0 && selBind < l.size() ? l.get(selBind) : null;
    }

    private static final int BIND_ROWS = 9;

    private void drawBinds(DrawContext c) {
        ModConfig cfg = ModConfig.get();
        var list = cfg.binds;
        selBind = Math.max(0, Math.min(list.size() - 1, selBind));
        bindScroll = Math.max(0, Math.min(Math.max(0, list.size() - BIND_ROWS), bindScroll));

        for (int i = bindScroll; i < Math.min(list.size(), bindScroll + BIND_ROWS); i++) {
            final int idx = i;
            ModConfig.BindData bd = list.get(i);
            int ry = 62 + (i - bindScroll) * 22;
            boolean sel = i == selBind;
            Gfx.rrect(c, 20, ry, 130, 20, 5, sel ? Gfx.alpha(accent(), 0x40) : th.card());
            txt(c, (i + 1) + ".", 28, ry + 6, 0xFF777D8B);
            txt(c, textRenderer.trimToWidth(BindManager.keyName(bd), 74), 46, ry + 6,
                    bd.enabled ? (sel ? accent() : 0xFFFFFFFF) : 0xFF666666);
            c.fill(138, ry + 8, 144, ry + 14, bd.enabled ? accent() : 0xFF444444);
            hits.add(new Hit(20, ry, 130, 20, () -> {
                selBind = idx;
                capturing = false;
                loadScriptField();
            }, null));
        }
        if (list.size() > BIND_ROWS) {
            int trackH = BIND_ROWS * 22 - 2;
            int thumbH = Math.max(12, trackH * BIND_ROWS / list.size());
            int maxS = list.size() - BIND_ROWS;
            int thumbY = 62 + (int) ((trackH - thumbH) * (bindScroll / (double) maxS));
            Gfx.rrect(c, 153, 62, 3, trackH, 1, 0xFF2D3340);
            Gfx.rrect(c, 153, thumbY, 3, thumbH, 1, 0xFF7A8294);
        }
        button(c, Lang.tr("bind_new"), 20, 62 + BIND_ROWS * 22 + 2, 130, 18, false, () -> {
            list.add(new ModConfig.BindData());
            selBind = list.size() - 1;
            bindScroll = Math.max(0, list.size() - BIND_ROWS);
            capturing = false;
            ModConfig.save();
            loadScriptField();
        });

        int rx = 166, rw = 274;
        final ModConfig.BindData b = curBind();
        if (b == null) {
            txt(c, textRenderer.trimToWidth(Lang.tr("bind_none_yet"), rw), rx, 70, 0xFF888888);
            return;
        }

        txt(c, Lang.tr("bind_slot") + " " + (selBind + 1), rx, 64, accent());
        String keyLabel = Lang.tr("bind_key") + ": " + (capturing ? Lang.tr("bind_press") : BindManager.keyName(b));
        button(c, keyLabel, rx, 78, 150, 18, capturing, () -> capturing = true);
        button(c, onOffLabel("bind_enabled", b.enabled), rx + 156, 78, rw - 156, 18, b.enabled,
                () -> { b.enabled = !b.enabled; ModConfig.save(); });

        txt(c, Lang.tr("bind_script"), rx, 106, 0xFFFFFFFF);
        field(script, rx, 118, rw);

        String[] err = new String[1];
        var steps = BindManager.parse(b.script, err);
        int statusW = rw - 104;
        if (err[0] != null) txt(c, textRenderer.trimToWidth(err[0], statusW), rx, 146, 0xFFFF6B6B);
        else if (steps.isEmpty()) txt(c, Lang.tr("bind_empty"), rx, 146, 0xFF888888);
        else txt(c, String.format(Lang.tr("bind_ok"), steps.size()), rx, 146, accent());
        button(c, Lang.tr("bind_delete"), rx + rw - 96, 142, 96, 18, false, () -> {
            list.remove(b);
            selBind = Math.max(0, Math.min(list.size() - 1, selBind));
            capturing = false;
            ModConfig.save();
            loadScriptField();
        });

        txt(c, Lang.tr("bind_add"), rx, 168, 0xFFAAAAAA);
        int x = rx;
        x += addBtn(c, "bind_item", "item:", x, 182) + 5;
        x += addBtn(c, "bind_slotn", "slot:1", x, 182) + 5;
        x += addBtn(c, "bind_use", "use", x, 182) + 5;
        addBtn(c, "bind_wait", "wait:3", x, 182);
        x = rx;
        x += addBtn(c, "bind_restore", "restore", x, 204) + 5;
        x += addBtn(c, "bind_music", "music:next", x, 204) + 5;
        x += addBtn(c, "bind_island", "island", x, 204) + 5;
        button(c, Lang.tr("bind_clear"), x, 204, btnW(Lang.tr("bind_clear")), 18, false, () -> {
            scriptField.setText("");
            scriptField.setFocused(false);
        });

        for (int i = 0; i < 4; i++) {
            txt(c, textRenderer.trimToWidth(Lang.tr("bind_help" + (i + 1)), rw), rx, 230 + i * 12, 0xFF8A90A0);
        }
    }

    private int addBtn(DrawContext c, String labelKey, String snippet, int x, int y) {
        String label = Lang.tr(labelKey);
        return button(c, label, x, y, btnW(label), 18, false, () -> {
            String cur = scriptField.getText().trim();
            if (!cur.isEmpty() && !cur.endsWith(";")) cur += ";";
            scriptField.setText((cur.isEmpty() ? "" : cur + " ") + snippet);
        });
    }

    private void drawProfile(DrawContext c) {
        int x = 20, w = 300;
        txt(c, Lang.tr("profile_title"), x, 66, accent());
        txt(c, Lang.tr("profile_help1"), x, 84, 0xFFAAAAAA);
        txt(c, Lang.tr("profile_help2"), x, 96, 0xFFFFFFFF);
        txt(c, Lang.tr("profile_help3"), x, 108, 0xFFAAAAAA);

        boolean busy = ProfileManager.isBusy();
        button(c, Lang.tr("export_all"), x, 132, w, 20, false, () -> { if (!busy) ProfileManager.exportProfile(true); });
        button(c, Lang.tr("export_settings"), x, 158, w, 20, false, () -> { if (!busy) ProfileManager.exportProfile(false); });
        button(c, Lang.tr("import"), x, 184, w, 20, false, () -> { if (!busy) ProfileManager.importProfile(); });
        button(c, Lang.tr("open_game_dir"), x, 210, w, 20, false,
                () -> Util.getOperatingSystem().open(ProfileManager.FILE.getParent().toFile()));

        String st = ProfileManager.getStatus();
        if (!st.isEmpty()) {
            boolean bad = st.startsWith(Lang.tr("st_error")) || st.equals(Lang.tr("st_missing"));
            txt(c, textRenderer.trimToWidth(st, CW - 40), x, 244, bad ? 0xFFFF6B6B : accent());
        }
    }

    // ------------------------------------------------------------------ widgets

    private String onOff(boolean v) { return Lang.tr(v ? "on" : "off"); }

    int btnW(String label) { return textRenderer.getWidth(label) + 16; }

    int width(String str) { return textRenderer.getWidth(str); }

    String fit(String str, int w) { return textRenderer.trimToWidth(str, w); }

    TextRenderer font() { return textRenderer; }

    void txt(DrawContext c, String str, int x, int y, int color) {
        c.drawText(textRenderer, Text.literal(str), x, y, color, false);
    }

    void center(DrawContext c, String str, int x, int y, int color) {
        txt(c, str, x - width(str) / 2, y, color);
    }

    int accent() { return ModConfig.get().accent(); }

    double mx() { return mvx; }
    double my() { return mvy; }

    boolean over(int x, int y, int w, int h) { return inside(mvx, mvy, x, y, w, h); }

    void drag(int x, int y, int w, int h, Drag drag) { hits.add(new Hit(x, y, w, h, () -> {}, drag)); }

    void hit(int x, int y, int w, int h, Runnable click) { hits.add(new Hit(x, y, w, h, click, null)); }

    String nick() { return client.player != null ? client.player.getName().getString() : "Player"; }

    ItemStack inventoryStack(int slot) {
        return client.player == null ? null : client.player.getInventory().getStack(slot);
    }

    /** Pill button: lifts and gets a passing glint under the mouse, lights up when switched on. */
    int button(DrawContext c, String label, int x, int y, int w, int h, boolean on, Runnable click) {
        boolean hover = inside(mvx, mvy, x, y, w, h);
        String id = x + ":" + y + ":" + tab;
        if (hover) hovered = id;
        float k = glow(id, hover);
        int accent = accent();
        int r = Math.min(9, h / 2);
        int lift = hover ? 1 : 0;
        if (k > 0.05f) Gfx.rrect(c, x - 1, y - 1, w + 2, h + 2, r + 1, Gfx.alpha(accent, (int) (k * 0x58)));
        int by = y - lift;
        Gfx.rrect(c, x, by, w, h, r, on ? Gfx.alpha(accent, 0xB0) : hover ? Gfx.alpha(accent, 0x70) : 0x30FFFFFF);
        Gfx.rrect(c, x + 1, by + 1, w - 2, h - 2, r - 1, hover ? th.btnHover() : th.btn());
        if (on) Gfx.rrect(c, x + 1, by + 1, w - 2, h - 2, r - 1, Gfx.alpha(accent, 0x38));
        if (on && w >= 40) c.fill(x + r, by + h - 2, x + w - r, by + h - 1, accent);
        if (hover && w > 30) {
            int glint = x + r + (int) ((System.currentTimeMillis() / 6) % Math.max(1, w - 2 * r - 6));
            c.fill(glint, by + 2, glint + 3, by + h - 2, 0x18FFFFFF);
            c.fill(glint + 5, by + 2, glint + 6, by + h - 2, 0x14FFFFFF);
        }
        int color = on ? 0xFFFFFFFF : hover ? 0xFFFFFFFF : 0xFFD5D9E2;
        int tw = textRenderer.getWidth(label);
        if (tw > w - 6) {
            float shrink = (w - 6f) / tw;
            Matrix3x2fStack m = c.getMatrices();
            m.pushMatrix();
            m.translate(x + w / 2f, by + h / 2f);
            m.scale(shrink, shrink);
            m.translate(-tw / 2f, -4f);
            c.drawText(textRenderer, Text.literal(label), 0, 0, color, false);
            m.popMatrix();
        } else {
            c.drawText(textRenderer, Text.literal(label), x + (w - tw) / 2, by + (h - 8) / 2 + 1, color, false);
        }
        hits.add(new Hit(x, y, w, h, click, null));
        return w;
    }

    /** Small triangle button used to reorder tracks. */
    void arrow(DrawContext c, int x, int y, boolean up, boolean enabled, Runnable click) {
        boolean hover = enabled && inside(mvx, mvy, x, y, 16, 14);
        if (hover) Gfx.rrect(c, x, y, 16, 14, 3, 0xFF3A4152);
        int color = !enabled ? 0xFF3C4250 : hover ? accent() : 0xFFB5BBC8;
        int cx = x + 8, cy = y + 7;
        for (int k = 0; k < 5; k++) {
            int row = up ? cy - 3 + k : cy + 3 - k;
            c.fill(cx - k, row, cx + k + 1, row + 1, color);
        }
        if (enabled) hits.add(new Hit(x, y, 16, 14, click, null));
    }

    void slider(DrawContext c, int x, int y, int w, float value, Drag drag) {
        float v = Math.max(0f, Math.min(1f, value));
        Gfx.rrect(c, x, y + 3, w, 4, 2, 0xFF454B5A);
        int fill = (int) (w * v);
        if (fill > 0) Gfx.rrect(c, x, y + 3, Math.max(4, fill), 4, 2, accent());
        Gfx.rrect(c, x + fill - 4, y, 8, 10, 4, 0xFFFFFFFF);
        hits.add(new Hit(x - 4, y - 3, w + 8, 16, () -> {}, drag));
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (ShiftPage.capturing && click.button() >= 2) {
            ShiftPage.add(-100 - click.button());
            return true;
        }
        if (capturing) {
            // Any mouse button except the left one can be bound (right, middle, side buttons...).
            capturing = false;
            int btn = click.button();
            ModConfig.BindData cb = curBind();
            if (btn >= 1 && cb != null) BindManager.setMouseButton(cb, btn);
            return true;
        }
        if (click.button() != 0) return super.mouseClicked(click, doubled);

        TextFieldWidget target = null;
        for (Field f : fields) {
            if (target == null && f.widget.isVisible() && f.widget.mouseClicked(click, doubled)) target = f.widget;
        }
        for (Field f : fields) f.widget.setFocused(false);
        if (target != null) {
            target.setFocused(true);
            setFocused(target);
            return true;
        }
        setFocused(null);

        double vx = (click.x() - ox) / s, vy = (click.y() - oy) / s;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (h.contains(vx, vy)) {
                h.click().run();
                if (h.drag() != null) {
                    active = h;
                    h.drag().accept(vx, vy);
                }
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (click.button() != 0) return super.mouseDragged(click, dx, dy);
        if (active != null) {
            active.drag().accept((click.x() - ox) / s, (click.y() - oy) / s);
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        active = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean charTyped(CharInput input) {
        for (Field f : fields) {
            if (f.widget.isVisible() && f.widget.isFocused()) return f.widget.charTyped(input);
        }
        return super.charTyped(input);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (ShiftPage.capturing) {
            if (key == 256) ShiftPage.capturing = false;
            else ShiftPage.add(key);
            return true;
        }
        if (capturing) {
            if (key == 256) { // ESC cancels
                capturing = false;
            } else {
                ModConfig.BindData cb = curBind();
                if (cb != null) BindManager.setKey(cb, key == 259 || key == 261 ? -1 : key); // Backspace/Delete clear
                capturing = false;
            }
            return true;
        }
        for (Field field : fields) {
            TextFieldWidget f = field.widget;
            if (f.isVisible() && f.isFocused()) {
                if (key == 256) {
                    f.setFocused(false);
                    return true;
                }
                return f.keyPressed(input);
            }
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (tab == Tab.PLAYER) {
            PlayerPage.wheel((int) Math.signum(vertical));
            return true;
        }
        if (tab == Tab.WAYPOINTS) {
            WaypointPage.wheel((int) Math.signum(vertical));
            return true;
        }
        if (tab == Tab.KITS) {
            KitsPage.wheel((int) Math.signum(vertical));
            return true;
        }
        if (tab == Tab.BINDS) {
            int max = Math.max(0, ModConfig.get().binds.size() - BIND_ROWS);
            bindScroll = Math.max(0, Math.min(max, bindScroll - (int) Math.signum(vertical)));
            return true;
        }
        return super.mouseScrolled(mx, my, horizontal, vertical);
    }

    @Override
    public boolean shouldPause() { return false; }
}
