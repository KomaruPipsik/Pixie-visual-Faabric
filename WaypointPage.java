package com.custommusic.screen;

import com.custommusic.Gfx;
import com.custommusic.Lang;
import com.custommusic.waypoint.Waypoints;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

/** List of marks on the left, everything about the chosen one on the right. */
final class WaypointPage {
    private static final int ROWS = 8;
    private static Waypoints.Mark selected;
    private static Waypoints.Mark named;
    private static int scroll;
    private static String message = "";

    private WaypointPage() {}

    private static String l(String en, String ru) { return Lang.isRu() ? ru : en; }

    static void wheel(int dir) { scroll -= dir; }

    static void draw(DrawContext c, MusicPlayerScreen s) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) {
            s.txt(c, l("Enter a world first.", "Сначала зайди в мир."), 20, 50, 0xFF9AA0AD);
            return;
        }
        List<Waypoints.Mark> marks = Waypoints.here();
        if (selected != null && !marks.contains(selected)) selected = null;
        if (selected == null && !marks.isEmpty()) selected = marks.get(marks.size() - 1);
        int accent = s.accent();

        s.button(c, l("+ Where I look", "+ Куда смотрю"), 20, 36, 104, 17, true, () -> done(Waypoints.addLooking("")));
        s.button(c, l("+ Where I stand", "+ Где стою"), 128, 36, 100, 17, false, () -> done(Waypoints.addHere("")));
        s.button(c, Waypoints.cornerPending() ? l("Corner B", "Угол B") : l("Area: A", "Область: A"), 232, 36, 90, 17,
                Waypoints.cornerPending(), () -> message = Waypoints.corner(""));
        s.button(c, l("+ This block", "+ Этот блок"), 326, 36, 90, 17, false, () -> message = Waypoints.paint());

        scroll = Math.max(0, Math.min(Math.max(0, marks.size() - ROWS), scroll));
        if (marks.isEmpty()) s.txt(c, l("No marks yet", "Меток пока нет"), 24, 66, 0xFF7E8596);
        for (int i = scroll; i < Math.min(marks.size(), scroll + ROWS); i++) {
            Waypoints.Mark m = marks.get(i);
            int y = 58 + (i - scroll) * 20;
            Gfx.rrect(c, 20, y, 148, 18, 5, m == selected ? Gfx.alpha(accent, 0x50) : 0xC0161A25);
            Gfx.rrect(c, 25, y + 5, 8, 8, 4, Waypoints.COLORS[Math.floorMod(m.color, Waypoints.COLORS.length)]);
            s.txt(c, s.fit(m.name, 126), 38, y + 5, m.visible ? 0xFFFFFFFF : 0xFF666C7A);
            s.hit(20, y, 148, 18, () -> selected = m);
        }

        Waypoints.Mark m = selected;
        int x = 178, w = 262;
        if (m != null) {
            if (named != m) {
                named = m;
                s.name.widget.setText(m.name);
            }
            s.field(s.name, x, 58, w - 66);
            s.button(c, l("Rename", "Назвать"), x + w - 62, 58, 62, 18, false, () -> {
                if (!s.name.text().isBlank()) {
                    m.name = s.name.text().trim();
                    Waypoints.save();
                }
            });
            String type = m.type == Waypoints.POINT ? l("Point", "Точка") : m.type == Waypoints.AREA ? l("Area", "Область") : l("Blocks", "Блоки");
            boolean sameDim = m.dim.equals(Waypoints.dim());
            String dist = sameDim && mc.player != null
                    ? " · " + Math.round(Waypoints.center(m).distanceTo(mc.player.getCameraPosVec(1f))) + l(" m", " м") : " · " + m.dim;
            s.txt(c, s.fit(type + " · " + Waypoints.size(m) + dist, w), x, 82, 0xFF9AA0AD);

            for (int k = 0; k < Waypoints.COLORS.length; k++) {
                int idx = k, cx = x + k * 33;
                if (m.color == k) Gfx.rrect(c, cx - 2, 93, 31, 18, 5, 0xFFFFFFFF);
                Gfx.rrect(c, cx, 95, 27, 14, 4, Waypoints.COLORS[k]);
                s.hit(cx, 95, 27, 14, () -> {
                    m.color = idx;
                    Waypoints.save();
                });
            }
            s.button(c, m.visible ? l("Shown", "Видна") : l("Hidden", "Скрыта"), x, 115, 84, 17, m.visible, () -> {
                m.visible = !m.visible;
                Waypoints.save();
            });
            s.button(c, l("Beam", "Луч"), x + 89, 115, 84, 17, m.beam, () -> {
                m.beam = !m.beam;
                Waypoints.save();
            });
            s.button(c, l("Move to aim", "Перенести"), x + 178, 115, 84, 17, false, () -> Waypoints.moveToLooking(m));
            if (m.type != Waypoints.BLOCKS) {
                s.txt(c, l("Size:", "Размер:"), x, 141, 0xFFD5D9E2);
                String[] axes = {"X", "Y", "Z"};
                for (int a = 0; a < 3; a++) {
                    int axis = a, bx = x + 50 + a * 72;
                    s.button(c, "–", bx, 137, 20, 17, false, () -> Waypoints.grow(m, axis, -1));
                    s.center(c, axes[a], bx + 30, 141, 0xFFFFFFFF);
                    s.button(c, "+", bx + 40, 137, 20, 17, false, () -> Waypoints.grow(m, axis, 1));
                }
            }
            s.button(c, l("Copy coordinates", "Копировать коорд."), x, 160, 128, 17, false, () -> {
                mc.keyboard.setClipboard(m.x + " " + m.y + " " + m.z);
                message = l("Copied", "Скопировано");
            });
            s.button(c, l("Delete", "Удалить"), x + 134, 160, 128, 17, false, () -> Waypoints.delete(m));
        }

        s.txt(c, s.fit(message, 420), 20, 222, accent);
        toggle(c, s, 20, 236, l("All marks", "Все метки"), Waypoints.showAll(), Waypoints::toggleShowAll);
        toggle(c, s, 162, 236, l("Through walls", "Сквозь стены"), Waypoints.through(), Waypoints::toggleThrough);
        toggle(c, s, 304, 236, l("Names", "Названия"), Waypoints.labels(), Waypoints::toggleLabels);
        toggle(c, s, 20, 256, l("Distance", "Расстояние"), Waypoints.distance(), Waypoints::toggleDistance);
        toggle(c, s, 162, 256, l("Death mark", "Метка смерти"), Waypoints.deathMark(), Waypoints::toggleDeathMark);
        String range = Waypoints.range() == 0 ? l("any", "любая") : Waypoints.range() + "";
        s.button(c, l("Range: ", "Дальность: ") + range, 304, 256, 136, 17, false, Waypoints::cycleRange);
        s.txt(c, l("Commands: /pm add, here, area, block, del, list", "Команды: /pm add, here, area, block, del, list"), 20, 280, 0xFF8A90A0);
        s.txt(c, l("Keys: Options → Controls → Pixie", "Клавиши: Настройки → Управление → Pixie"), 20, 292, 0xFF8A90A0);
    }

    private static void done(Waypoints.Mark m) {
        if (m == null) message = l("Look at a block", "Наведись на блок");
        else {
            selected = m;
            message = l("Created: ", "Создана: ") + m.name;
        }
    }

    private static void toggle(DrawContext c, MusicPlayerScreen s, int x, int y, String label, boolean on, Runnable flip) {
        s.button(c, label, x, y, 136, 17, on, flip);
    }
}
