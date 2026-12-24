package com.custommusic.screen;

import com.custommusic.Gfx;
import com.custommusic.Lang;
import com.custommusic.audio.MusicManager;
import com.custommusic.audio.Visualizer;
import com.custommusic.config.ModConfig;
import com.custommusic.visual.Stats;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix3x2fStack;

import java.time.LocalTime;
import java.util.Random;

/** The main screen: the player's skin in the middle and the sections orbiting around it. */
final class HomePage {
    private static final int CX = MusicPlayerScreen.W / 2, CY = 167, RX = 208, RY = 105;
    private static final float[][] STARS = new float[60][3];
    private static final float[][] CONFETTI = new float[40][4];
    private static double spin;
    private static long last = System.nanoTime();
    private static long partyAt;
    private static int tip = -1;

    static {
        Random r = new Random(11);
        for (float[] s : STARS) {
            s[0] = 8 + r.nextFloat() * (MusicPlayerScreen.W - 16);
            s[1] = 8 + r.nextFloat() * (MusicPlayerScreen.H - 16);
            s[2] = r.nextFloat() * 6.28f;
        }
    }

    private HomePage() {}

    private static String l(String en, String ru) { return Lang.isRu() ? ru : en; }

    static void draw(DrawContext c, MusicPlayerScreen s, long openedAt) {
        ModConfig cfg = ModConfig.get();
        int accent = s.accent();
        long now = System.currentTimeMillis();
        long ns = System.nanoTime();
        double dt = Math.min(0.05, (ns - last) / 1e9);
        last = ns;
        double mx = s.mx(), my = s.my();

        for (float[] st : STARS) {
            int a = 30 + (int) (90 * (0.5 + 0.5 * Math.sin(now / 700.0 + st[2])));
            c.fill((int) st[0], (int) st[1], (int) st[0] + 1, (int) st[1] + 1, (a << 24) | 0xFFFFFF);
        }

        s.txt(c, "✦ Pixie Visual", 14, 13, accent);
        s.txt(c, "★ " + l("awards ", "наград ") + com.custommusic.visual.Awards.earned() + "/" + com.custommusic.visual.Awards.COUNT, 14, 27, 0xFFFFD166);
        int hour = LocalTime.now().getHour();
        String hello = hour < 5 ? l("Good night", "Доброй ночи") : hour < 12 ? l("Good morning", "Доброе утро")
                : hour < 18 ? l("Good afternoon", "Добрый день") : l("Good evening", "Добрый вечер");
        s.center(c, hello, CX, 11, 0xFF9AA0AD);
        Matrix3x2fStack m = c.getMatrices();
        m.pushMatrix();
        m.translate(CX, 23);
        m.scale(1.7f, 1.7f);
        s.center(c, s.nick(), 0, 0, 0xFFFFFFFF);
        m.popMatrix();

        // Glowing pedestal under the skin; it breathes with the music.
        float beat = 0;
        if (MusicManager.isPlaying()) {
            Visualizer.update();
            beat = Visualizer.beat();
        }
        for (int i = 0; i < 3; i++) {
            int rw = 44 - i * 11 + Math.round(beat * 10);
            int rh = Math.max(3, rw / 4);
            Gfx.rrect(c, CX - rw, 220 - rh / 2, rw * 2, rh, rh / 2, Gfx.alpha(accent, 0x22 + i * 0x22));
        }

        MusicPlayerScreen.Group[] groups = MusicPlayerScreen.Group.values();
        int n = groups.length - 1;
        int hovered = -1;
        int[] ox = new int[n], oy = new int[n];
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < n; i++) {
                double a = spin + i * Math.PI * 2 / n - Math.PI / 2;
                // Fly out from the centre one after another when the menu opens.
                float t = Math.max(0, Math.min(1, (now - openedAt - i * 22) / 320f));
                float e = 1 - (1 - t) * (1 - t) * (1 - t);
                ox[i] = CX + (int) Math.round(Math.cos(a) * RX * e);
                oy[i] = CY + (int) Math.round(Math.sin(a) * RY * e);
                if (pass == 0 && Math.hypot(mx - ox[i], my - oy[i]) <= 17) hovered = i;
            }
        }
        if (hovered < 0) spin += dt * 0.045; // the ring stands still while you aim at it

        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            for (int k = 1; k < 6; k++) {
                int x = ox[i] + (ox[j] - ox[i]) * k / 6, y = oy[i] + (oy[j] - oy[i]) * k / 6;
                c.fill(x, y, x + 1, y + 1, Gfx.alpha(accent, 0x50));
            }
        }
        if (hovered >= 0) {
            for (int k = 3; k < 22; k++) {
                int x = CX + (ox[hovered] - CX) * k / 22, y = CY + (oy[hovered] - CY) * k / 22;
                if (Math.abs(x - CX) < 36 && Math.abs(y - CY) < 68) continue;
                int off = (int) ((now / 90 + k) % 3);
                if (off == 0) c.fill(x - 1, y - 1, x + 2, y + 2, accent);
            }
        }

        for (int i = 0; i < n; i++) {
            MusicPlayerScreen.Group group = groups[i + 1];
            boolean hov = hovered == i;
            int r = hov ? 21 : 17;
            int bob = (int) Math.round(Math.sin(now / 500.0 + i * 1.3) * 1.2);
            int x = ox[i], y = oy[i] + bob;
            if (hov) Tex.square(c, "glow", x - r * 2, y - r * 2, r * 4, 64, Gfx.alpha(accent, 0xD0));
            Tex.square(c, "orb", x - r, y - r, r * 2, 64, hov ? accent : Gfx.alpha(com.custommusic.cosmetic.Mesh.shade(accent, 0.8f), 0xF0));
            int size = hov ? 24 : 19;
            Icons.draw(c, group.tabs[0], x - size / 2, y - size / 2, size, 0xFFFFFFFF);
            s.hit(ox[i] - 17, oy[i] - 17, 34, 34, () -> s.openGroup(group));
        }

        if (hovered >= 0) {
            MusicPlayerScreen.Group group = groups[hovered + 1];
            s.center(c, MusicPlayerScreen.groupName(group), CX, 229, accent);
            s.center(c, describe(group), CX, 240, 0xFF9AA0AD);
        } else if (tip >= 0) {
            s.center(c, tips()[tip], CX, 235, 0xFFFFE7A8);
        } else {
            s.center(c, l("Pick a planet", "Выбери раздел на орбите"), CX, 235, 0xFF6F7585);
        }

        // Clicking the character throws confetti and shows a tip.
        s.hit(CX - 32, 96, 64, 122, () -> {
            partyAt = System.currentTimeMillis();
            tip = (tip + 1) % tips().length;
            Random r = new Random();
            for (float[] p : CONFETTI) {
                double a = r.nextDouble() * Math.PI * 2, v = 30 + r.nextDouble() * 90;
                p[0] = (float) (Math.cos(a) * v);
                p[1] = (float) (Math.sin(a) * v) - 40;
                p[2] = r.nextInt(6);
                p[3] = 1 + r.nextInt(2);
            }
            com.custommusic.island.Island.sound("entity.experience_orb.pickup", 0.9f + r.nextFloat() * 0.6f, 0.6f);
        });
        float age = (now - partyAt) / 1000f;
        if (age < 1f) {
            for (float[] p : CONFETTI) {
                int x = (int) (CX + p[0] * age), y = (int) (150 + p[1] * age + 90 * age * age);
                int col = com.custommusic.games.Game.PALETTE[(int) p[2]];
                c.fill(x, y, x + 1 + (int) p[3], y + 2, Gfx.alpha(col, MathHelper.clamp((int) (255 * (1 - age)), 8, 255)));
            }
        }

        // Bottom line: session, mini player, what to open first.
        int min = (int) (Stats.playSeconds() / 60);
        s.txt(c, l("In game: ", "В игре: ") + min + l(" min · kills: ", " мин · убийств: ") + Stats.kills(),
                14, 300, 0xFF6F7585);
        int bx = CX - 80;
        Gfx.rrect(c, bx, 292, 160, 22, 11, 0xFF191D27);
        s.button(c, "<<", bx + 3, 295, 20, 16, false, MusicManager::previous);
        s.button(c, MusicManager.isPlaying() ? "||" : ">", bx + 25, 295, 20, 16, true, MusicManager::togglePlayPause);
        s.button(c, ">>", bx + 47, 295, 20, 16, false, MusicManager::next);
        String title = MusicManager.getCurrentTitle().isBlank() ? l("Silence", "Тишина") : MusicManager.getCurrentTitle();
        s.txt(c, s.fit(title, 84), bx + 72, 299, 0xFFD5D9E2);
        String mode = cfg.alwaysHome ? l("Start: home", "Старт: главный") : l("Start: last", "Старт: где был");
        s.button(c, mode, MusicPlayerScreen.W - 112, 294, 100, 18, false, () -> {
            cfg.alwaysHome = !cfg.alwaysHome;
            ModConfig.save();
        });
    }

    private static String[] tips() {
        return Lang.isRu() ? new String[]{
                "Наборы запоминают, что где лежит",
                "Ждёшь кого-то? Загляни в игры",
                "Таймер можно повесить на бинд: timer:60",
                "Звёздочка добавляет песню в избранное",
                "Булава в руке покажет урон с высоты"
        } : new String[]{
                "Kits remember where everything lies",
                "Waiting for someone? Try the games",
                "A bind can start a timer: timer:60",
                "The star adds a song to favourites",
                "Hold a mace to see the fall damage"
        };
    }

    private static String describe(MusicPlayerScreen.Group g) {
        return switch (g) {
            case HOME -> "";
            case MUSIC -> l("songs and playlists", "песни и плейлисты");
            case LOOK -> l("wardrobe, own cape, colours", "гардероб, свой плащ, цвета");
            case SCREEN -> l("HUD, island, notifications", "HUD, остров, уведомления");
            case COMBAT -> l("crosshair, PvP, effects", "прицел, PvP, эффекты");
            case WORLD -> l("marks, trails, zoom", "метки, следы, зум");
            case HELPERS -> l("Shift, binds, kits", "Shift, бинды, наборы");
            case GAMES -> l("three games to wait with", "три игры, пока ждёшь");
            case SYSTEM -> l("FPS and settings transfer", "FPS и перенос настроек");
        };
    }
}
