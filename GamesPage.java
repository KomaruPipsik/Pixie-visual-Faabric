package com.custommusic.screen;

import com.custommusic.Gfx;
import com.custommusic.Lang;
import com.custommusic.config.ModConfig;
import com.custommusic.games.Game;
import com.custommusic.games.GrowthGame;
import com.custommusic.games.RingsGame;
import com.custommusic.games.TerritoryGame;
import com.custommusic.island.Island;
import net.minecraft.client.gui.DrawContext;
import org.joml.Matrix3x2fStack;

/** Three little games for the time you spend waiting. They keep running where you left them. */
final class GamesPage {
    private static final int FX = 20, FY = 54, SIZE = 260;
    private static final String[] TEAMS_RU = {"Красные", "Голубые", "Жёлтые", "Зелёные"};
    private static final String[] TEAMS_EN = {"Red", "Blue", "Yellow", "Green"};
    private static final int[] TEAM_COLORS = {0xFFFF5E6E, 0xFF4DA8FF, 0xFFFFD24D, 0xFF52D975};

    private static int which;
    private static boolean sound = true;
    private static RingsGame rings;
    private static GrowthGame growth;
    private static TerritoryGame field;
    private static long last = System.nanoTime();

    private GamesPage() {}

    private static String l(String en, String ru) { return Lang.isRu() ? ru : en; }

    private static long seed() { return System.nanoTime(); }

    private static void newRings() {
        ModConfig cfg = ModConfig.get();
        rings = new RingsGame(cfg.ringCount, cfg.ringScale, seed());
    }

    private static void newGrowth() {
        ModConfig cfg = ModConfig.get();
        growth = new GrowthGame(cfg.growthSquare, seed());
        growth.growth = cfg.growthStep;
    }

    private static void newField() {
        ModConfig cfg = ModConfig.get();
        int speed = field == null ? 1 : field.speed;
        field = new TerritoryGame(cfg.fieldSize, cfg.fieldTeams, cfg.fieldBalls, seed());
        field.speed = speed;
    }

    static void draw(DrawContext c, MusicPlayerScreen s) {
        if (rings == null) newRings();
        if (growth == null) newGrowth();
        if (field == null) newField();

        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        Game game = which == 0 ? rings : which == 1 ? growth : field;
        game.update(dt);
        if (sound) {
            int n = 0;
            for (Game.Sound snd : game.sounds) {
                if (n++ < 3) Island.sound(snd.id(), snd.pitch(), snd.volume());
            }
        }
        game.sounds.clear();

        String[] names = {l("Ring escape", "Побег из колец"), l("Grow on bounce", "Рост при отскоке"),
                l("Field battle", "Битва полей")};
        for (int i = 0; i < 3; i++) {
            int idx = i;
            s.button(c, names[i], 20 + i * 112, 34, 108, 17, which == i, () -> which = idx);
        }
        s.button(c, sound ? l("Sound ✔", "Звук ✔") : l("Sound ✖", "Звук ✖"), 372, 34, 68, 17, sound,
                () -> sound = !sound);

        Gfx.rrect(c, FX, FY, SIZE, SIZE, 8, 0xFF0C0E14);
        Matrix3x2fStack m = c.getMatrices();
        float k = SIZE / (Game.HALF * 2);
        int sx = 0, sy = 0;
        if (game.shake > 0) {
            sx = (int) Math.round(Math.sin(now / 1.3e7) * game.shake);
            sy = (int) Math.round(Math.cos(now / 0.9e7) * game.shake);
        }
        m.pushMatrix();
        m.translate(FX + SIZE / 2f + sx, FY + SIZE / 2f + sy);
        m.scale(k / 2, k / 2); // draw in half units for smoother circles
        if (which == 0) drawRings(c);
        else if (which == 1) drawGrowth(c);
        else drawField(c);
        for (Game.Spark p : game.sparks) {
            if (Math.abs(p.x) > Game.HALF - 2 || Math.abs(p.y) > Game.HALF - 2) continue;
            int x = Math.round(p.x * 2), y = Math.round(p.y * 2);
            c.fill(x, y, x + 4, y + 4, Gfx.alpha(p.color, Math.min(255, 40 + (int) (p.life * 300))));
        }
        m.popMatrix();
        if (game.flash > 0.02f) Gfx.rrect(c, FX, FY, SIZE, SIZE, 8, Gfx.alpha(0xFFFFFF, (int) (game.flash * 90)));

        if (which == 0) ringsPanel(c, s);
        else if (which == 1) growthPanel(c, s);
        else fieldPanel(c, s);
    }

    private static void dot(DrawContext c, float cx, float cy, float r, int color) {
        int x0 = Math.round(cx * 2), y0 = Math.round(cy * 2), rr = Math.max(1, Math.round(r * 2));
        int step = rr > 60 ? 3 : 1;
        for (int y = -rr; y < rr; y += step) {
            double mid = y + step / 2.0;
            int w = (int) Math.round(Math.sqrt(Math.max(0, rr * (double) rr - mid * mid)));
            c.fill(x0 - w, y0 + y, x0 + w, y0 + Math.min(rr, y + step), color);
        }
    }

    private static void circleLine(DrawContext c, float r, int color, int thick, float gapAt, float gap) {
        int steps = Math.max(24, (int) (r * 6.283f / 2.2f));
        for (int i = 0; i < steps; i++) {
            float a = i * 6.2832f / steps;
            if (gap > 0) {
                double d = Math.atan2(Math.sin(a - gapAt), Math.cos(a - gapAt));
                if (Math.abs(d) < gap / 2) continue;
            }
            int x = (int) Math.round(Math.cos(a) * r * 2), y = (int) Math.round(Math.sin(a) * r * 2);
            c.fill(x - thick / 2, y - thick / 2, x - thick / 2 + thick, y - thick / 2 + thick, color);
        }
    }

    private static void drawRings(DrawContext c) {
        for (int i = rings.first; i < rings.count; i++) {
            int color = i == rings.first ? rings.ringColor(i) : Gfx.alpha(rings.ringColor(i), 0x90);
            circleLine(c, rings.radius(i), color, i == rings.first ? 4 : 3, rings.ringAngle(i), rings.gap(i));
        }
        for (RingsGame.Ball b : rings.balls) {
            if (b.gone) continue;
            for (int i = b.trail.length - 2; i >= 2; i -= 2) {
                float q = 1f - i / (float) b.trail.length;
                if (Math.abs(b.trail[i]) < Game.HALF && Math.abs(b.trail[i + 1]) < Game.HALF) {
                    dot(c, b.trail[i], b.trail[i + 1], rings.ballRadius * q, Gfx.alpha(b.color, (int) (150 * q)));
                }
            }
            dot(c, b.x, b.y, rings.ballRadius + 0.6f, b.color);
        }
    }

    private static void drawGrowth(DrawContext c) {
        float a = GrowthGame.ARENA;
        if (growth.square) {
            int e = Math.round(a * 2);
            c.fill(-e - 3, -e - 3, e + 3, -e, 0xFF8A94AD);
            c.fill(-e - 3, e, e + 3, e + 3, 0xFF8A94AD);
            c.fill(-e - 3, -e, -e, e, 0xFF8A94AD);
            c.fill(e, -e, e + 3, e, 0xFF8A94AD);
        } else {
            circleLine(c, a + 1, 0xFF8A94AD, 4, 0, 0);
        }
        for (GrowthGame.Ball b : growth.balls) {
            dot(c, b.x, b.y, b.r, Gfx.alpha(b.color, 0xE0));
            dot(c, b.x - b.r * 0.3f, b.y - b.r * 0.3f, b.r * 0.25f, 0x60FFFFFF);
        }
    }

    private static void drawField(DrawContext c) {
        TerritoryGame g = field;
        int half = Math.round(TerritoryGame.SIDE); // SIDE / 2 in half units
        float u = g.cell * 2;
        for (int x = 0; x < g.n; x++) {
            for (int y = 0; y < g.n; y++) {
                int x0 = Math.round(x * u) - half, y0 = Math.round(y * u) - half;
                int x1 = Math.round((x + 1) * u) - half, y1 = Math.round((y + 1) * u) - half;
                int o = g.owner[x][y];
                int col = o == TerritoryGame.WALL ? 0xFF596070 : Gfx.alpha(TEAM_COLORS[o], 0xB0);
                c.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, col); // the gap is the dark frame
                if (g.gold[x][y]) {
                    c.fill(x0 + 4, y0 + 4, x1 - 4, y1 - 4, 0xFFFFE14D);
                    c.fill(x0 + 7, y0 + 7, x1 - 7, y1 - 7, 0xFFFFF7C2);
                }
            }
        }
        for (TerritoryGame.Ball b : g.balls) {
            float x = b.x - TerritoryGame.SIDE / 2, y = b.y - TerritoryGame.SIDE / 2;
            dot(c, x, y, g.radius() + 1.2f, b.boost > 0 ? 0xFFFFE14D : 0xFF10131A);
            dot(c, x, y, g.radius(), 0xFFFFFFFF);
            dot(c, x, y, g.radius() * 0.55f, TEAM_COLORS[b.team]);
        }
    }

    private static final int PX = 290, PW = 150;

    private static void ringsPanel(DrawContext c, MusicPlayerScreen s) {
        ModConfig cfg = ModConfig.get();
        s.txt(c, l("Combo x", "Комбо x") + rings.combo, PX, 60, s.accent());
        s.txt(c, l("Best x", "Рекорд x") + rings.bestCombo, PX, 74, 0xFFAAAAAA);
        s.txt(c, l("Rings left: ", "Колец осталось: ") + (rings.count - rings.first), PX, 88, 0xFFD5D9E2);
        s.button(c, l("+ Ball", "+ Шарик") + " (" + rings.balls.size() + ")", PX, 106, PW, 22, true, rings::addBall);
        s.txt(c, l("Rings", "Колец") + ": " + cfg.ringCount, PX, 142, 0xFFD5D9E2);
        s.button(c, "-", PX + 100, 137, 22, 18, false, () -> ringCount(-2));
        s.button(c, "+", PX + 128, 137, 22, 18, false, () -> ringCount(2));
        String[] scales = Lang.isRu() ? new String[]{"пентатоника", "минор", "мажор"}
                : new String[]{"pentatonic", "minor", "major"};
        s.button(c, l("Scale: ", "Гамма: ") + scales[Math.floorMod(cfg.ringScale, 3)], PX, 162, PW, 20, false, () -> {
            cfg.ringScale = (cfg.ringScale + 1) % 3;
            rings.scale = cfg.ringScale;
            ModConfig.save();
        });
        s.button(c, l("Restart", "Заново"), PX, 188, PW, 20, false, GamesPage::newRings);
        if (rings.finished) {
            s.txt(c, l("All balls are free!", "Все шарики на свободе!"), PX, 222, 0xFF5CFF6A);
            s.txt(c, l("Time: ", "Время: ") + Math.round(rings.time) + l("s", " с"), PX, 236, 0xFFD5D9E2);
        }
    }

    private static void ringCount(int d) {
        ModConfig cfg = ModConfig.get();
        cfg.ringCount = Math.max(8, Math.min(24, cfg.ringCount + d));
        ModConfig.save();
        newRings();
    }

    private static void growthPanel(DrawContext c, MusicPlayerScreen s) {
        ModConfig cfg = ModConfig.get();
        s.txt(c, l("Filled: ", "Заполнено: ") + Math.round(growth.fill() * 100) + "% / "
                + Math.round(GrowthGame.GOAL * 100) + "%", PX, 60, s.accent());
        Gfx.rrect(c, PX, 72, PW, 4, 2, 0xFF2D3340);
        Gfx.rrect(c, PX, 72, Math.max(2, Math.round(PW * Math.min(1, growth.fill() / GrowthGame.GOAL))), 4, 2, s.accent());
        s.txt(c, l("Hits: ", "Ударов: ") + growth.hits, PX, 84, 0xFFD5D9E2);
        s.txt(c, l("Radius: ", "Радиус: ") + Math.round(growth.biggest()), PX, 96, 0xFFD5D9E2);
        s.txt(c, l("Time: ", "Время: ") + Math.round(growth.time) + l("s", " с"), PX, 108, 0xFFD5D9E2);
        s.button(c, l("+ Ball", "+ Шарик") + " (" + growth.balls.size() + ")", PX, 124, PW, 20, true, growth::addBall);
        s.button(c, l("Growth: +", "Рост: +") + cfg.growthStep + "px", PX, 148, PW, 20, false, () -> {
            cfg.growthStep = cfg.growthStep % 3 + 1;
            growth.growth = cfg.growthStep;
            ModConfig.save();
        });
        s.button(c, l("Gravity: ", "Гравитация: ") + Lang.tr(growth.gravity ? "on" : "off"), PX, 172, PW, 20,
                growth.gravity, () -> growth.gravity = !growth.gravity);
        s.button(c, l("Collisions: ", "Столкновения: ") + Lang.tr(growth.collisions ? "on" : "off"), PX, 196, PW, 20,
                growth.collisions, () -> growth.collisions = !growth.collisions);
        s.button(c, cfg.growthSquare ? l("Arena: square", "Арена: квадрат") : l("Arena: circle", "Арена: круг"),
                PX, 220, PW, 20, false, () -> {
                    cfg.growthSquare = !cfg.growthSquare;
                    ModConfig.save();
                    newGrowth();
                });
        s.button(c, l("Restart", "Заново"), PX, 244, PW, 20, false, GamesPage::newGrowth);
        if (growth.finished) s.txt(c, l("Arena filled!", "Арена заполнена!"), PX, 276, 0xFF5CFF6A);
    }

    private static void fieldPanel(DrawContext c, MusicPlayerScreen s) {
        ModConfig cfg = ModConfig.get();
        String[] names = Lang.isRu() ? TEAMS_RU : TEAMS_EN;
        for (int t = 0; t < field.teams; t++) {
            int y = 58 + t * 13;
            c.fill(PX, y, PX + 8, y + 8, TEAM_COLORS[t]);
            s.txt(c, names[t], PX + 12, y, 0xFFD5D9E2);
            String pc = Math.round(field.percent(t)) + "%";
            s.txt(c, pc, PX + PW - s.width(pc), y, TEAM_COLORS[t]);
        }
        int left = Math.max(0, Math.round(TerritoryGame.TIME_LIMIT - field.time));
        s.txt(c, field.finished ? l("Winner: ", "Победили ") + names[field.winner] : l("Left: ", "Осталось: ")
                + Island.time(left), PX, 114, field.finished ? TEAM_COLORS[field.winner] : 0xFFAAAAAA);
        s.button(c, l("Speed x", "Скорость x") + field.speed, PX, 130, PW, 20, field.speed > 1,
                () -> field.speed = field.speed == 4 ? 1 : field.speed * 2);
        s.button(c, l("Teams: ", "Команд: ") + cfg.fieldTeams, PX, 154, PW, 20, false, () -> {
            cfg.fieldTeams = cfg.fieldTeams == 2 ? 4 : 2;
            ModConfig.save();
            newField();
        });
        s.button(c, l("Balls per team: ", "Шаров в команде: ") + cfg.fieldBalls, PX, 178, PW, 20, false, () -> {
            cfg.fieldBalls = cfg.fieldBalls % 4 + 1;
            ModConfig.save();
            newField();
        });
        s.button(c, l("Field: ", "Поле: ") + cfg.fieldSize + "×" + cfg.fieldSize, PX, 202, PW, 20, false, () -> {
            cfg.fieldSize = cfg.fieldSize == 16 ? 20 : cfg.fieldSize == 20 ? 24 : 16;
            ModConfig.save();
            newField();
        });
        s.button(c, l("Restart", "Заново"), PX, 226, PW, 20, false, GamesPage::newField);
    }
}
