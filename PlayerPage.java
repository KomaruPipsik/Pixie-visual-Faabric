package com.custommusic.screen;

import com.custommusic.Gfx;
import com.custommusic.Lang;
import com.custommusic.audio.MusicManager;
import com.custommusic.config.ModConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Music: search, favourites, playlists and the player itself. */
final class PlayerPage {
    private static final int ROWS = 5, ROW_H = 24, TOP = 84;
    static int scroll;
    private static boolean adding;
    private static long deleteAsked;
    private static int chipFirst;

    private PlayerPage() {}

    private static String l(String en, String ru) { return Lang.isRu() ? ru : en; }

    private static List<Integer> visible(String query) {
        ModConfig cfg = ModConfig.get();
        String list = adding ? "" : cfg.activeList;
        List<Path> tracks = MusicManager.getTracks();
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < tracks.size(); i++) {
            String file = MusicManager.fileName(tracks.get(i));
            if (MusicManager.inList(list, file) && (q.isEmpty() || file.toLowerCase(Locale.ROOT).contains(q))) out.add(i);
        }
        return out;
    }

    static void wheel(int dir) { scroll -= dir; }

    private static void select(String list) {
        ModConfig.get().activeList = list;
        ModConfig.save();
        adding = false;
        scroll = 0;
    }

    private static void create(MusicPlayerScreen s) {
        ModConfig cfg = ModConfig.get();
        String name = s.name.text().trim();
        if (name.isEmpty()) name = l("Playlist ", "Плейлист ") + (cfg.playlists.size() + 1);
        if (name.equals("*") || cfg.playlists.containsKey(name)) return;
        cfg.playlists.put(name, new ArrayList<>());
        cfg.activeList = name;
        ModConfig.save();
        s.name.widget.setText("");
        adding = true;
        scroll = 0;
        chipFirst = 1000; // jump to the new one
    }

    static void draw(DrawContext c, MusicPlayerScreen s) {
        ModConfig cfg = ModConfig.get();
        int accent = s.accent();
        boolean own = !cfg.activeList.isEmpty() && !cfg.activeList.equals("*");
        if (!own) adding = false;

        String folder = Lang.tr("folder"), refresh = Lang.tr("refresh");
        int fw = s.btnW(folder), rw = s.btnW(refresh);
        s.button(c, folder, 420 - fw, 10, fw, 18, false,
                () -> Util.getOperatingSystem().open(MusicManager.getMusicDirectory().toFile()));
        s.button(c, refresh, 414 - fw - rw, 10, rw, 18, false, MusicManager::scanMusic);

        s.field(s.search, 20, 38, 190);
        s.field(s.name, 220, 38, 106);
        s.button(c, l("+ Playlist", "+ Плейлист"), 332, 38, 108, 20, false, () -> create(s));

        // Chips: all, favourites, then the user's playlists.
        int x = 20;
        x += chip(c, s, l("All", "Все"), "", x) + 4;
        x += chip(c, s, "★", "*", x) + 4;
        List<String> names = new ArrayList<>(cfg.playlists.keySet());
        chipFirst = Math.max(0, Math.min(chipFirst, Math.max(0, names.size() - 3)));
        int right = own ? 292 : 420;
        if (chipFirst > 0) {
            x += s.button(c, "‹", x, 62, 14, 17, false, () -> chipFirst--) + 3;
        }
        int i = chipFirst;
        for (; i < names.size(); i++) {
            int w = Math.min(80, s.btnW(names.get(i)));
            if (x + w > right) break;
            x += chip(c, s, names.get(i), names.get(i), x) + 4;
        }
        if (i < names.size()) s.button(c, "›", x, 62, 14, 17, false, () -> chipFirst++);
        if (own) {
            String list = cfg.activeList;
            s.button(c, adding ? l("Done", "Готово") : l("+ Songs", "+ Песни"), 312, 62, 60, 17, adding, () -> {
                adding = !adding;
                scroll = 0;
            });
            boolean sure = System.currentTimeMillis() - deleteAsked < 3000;
            s.button(c, sure ? l("Sure?", "Точно?") : l("Delete", "Удалить"), 376, 62, 64, 17, sure, () -> {
                if (System.currentTimeMillis() - deleteAsked < 3000) {
                    cfg.playlists.remove(list);
                    select("");
                    deleteAsked = 0;
                } else {
                    deleteAsked = System.currentTimeMillis();
                }
            });
        }

        String query = s.search.text();
        List<Integer> shown = visible(query);
        int max = Math.max(0, shown.size() - ROWS);
        scroll = Math.max(0, Math.min(max, scroll));
        Gfx.rrect(c, 20, TOP, 420, 128, 6, s.th.card());
        if (shown.isEmpty()) {
            String msg = MusicManager.getTracks().isEmpty() ? Lang.tr("no_files")
                    : !query.isBlank() ? l("Nothing found", "Ничего не найдено")
                    : cfg.activeList.equals("*") ? l("Press ★ next to a song", "Нажми ★ рядом с песней")
                    : l("Press \"+ Songs\" to fill the playlist", "Нажми «+ Песни», чтобы добавить");
            s.center(c, s.fit(msg, 400), 230, TOP + 58, 0xFF999999);
        }

        List<Path> tracks = MusicManager.getTracks();
        boolean reorder = cfg.activeList.isEmpty() && query.isBlank();
        for (int row = scroll; row < Math.min(shown.size(), scroll + ROWS); row++) {
            int idx = shown.get(row);
            int ry = TOP + 5 + (row - scroll) * ROW_H;
            String file = MusicManager.fileName(tracks.get(idx));
            boolean selected = idx == MusicManager.getCurrentIndex();
            boolean hover = s.over(48, ry, 340, ROW_H - 2);
            if (selected) Gfx.rrect(c, 26, ry, 402, ROW_H - 2, 5, Gfx.alpha(accent, 0x30));
            else if (hover) Gfx.rrect(c, 26, ry, 402, ROW_H - 2, 5, s.th.btn());

            boolean fav = cfg.favorites.contains(file);
            s.txt(c, fav ? "★" : "☆", 34, ry + 7, fav ? 0xFFFFD24D : 0xFF666D7C);
            s.hit(28, ry, 18, ROW_H - 2, () -> MusicManager.toggleFavorite(file));

            String name = file.replaceFirst("(?i)\\.wav$", "");
            s.txt(c, s.fit(name, 320), 52, ry + 7, selected ? accent : 0xFFFFFFFF);
            s.hit(48, ry, 330, ROW_H - 2, () -> MusicManager.play(idx));

            if (adding) {
                boolean in = MusicManager.inList(cfg.activeList, file);
                s.button(c, in ? "✔" : "+", 402, ry + 3, 22, 16, in,
                        () -> MusicManager.toggleInPlaylist(cfg.activeList, file));
            } else if (reorder) {
                s.arrow(c, 388, ry + 4, true, idx > 0, () -> MusicManager.moveTrack(idx, idx - 1));
                s.arrow(c, 408, ry + 4, false, idx < tracks.size() - 1, () -> MusicManager.moveTrack(idx, idx + 1));
            } else if (own) {
                s.button(c, "✕", 402, ry + 3, 22, 16, false,
                        () -> MusicManager.toggleInPlaylist(cfg.activeList, file));
            }
        }
        if (shown.size() > ROWS) {
            int trackH = ROWS * ROW_H - 2;
            int thumbH = Math.max(12, trackH * ROWS / shown.size());
            int thumbY = TOP + 5 + (int) ((trackH - thumbH) * (scroll / (double) max));
            Gfx.rrect(c, 432, TOP + 5, 3, trackH, 1, 0xFF2D3340);
            Gfx.rrect(c, 432, thumbY, 3, thumbH, 1, 0xFF7A8294);
        }

        int by = 220, px = 32, pw = 396;
        Gfx.rrect(c, 20, by, 420, 84, 6, s.th.card());
        String title = MusicManager.getCurrentTitle().isBlank() ? Lang.tr("nothing") : MusicManager.getCurrentTitle();
        s.txt(c, s.fit(title, pw), px, by + 7, 0xFFFFFFFF);
        s.slider(c, px, by + 22, pw, MusicManager.getProgress(),
                (vx, vy) -> MusicManager.seek((float) ((vx - px) / pw)));
        s.txt(c, MusicManager.formatTime(MusicManager.getPosition()), px, by + 36, 0xFFAAAAAA);
        String dur = MusicManager.formatTime(MusicManager.getDuration());
        s.txt(c, dur, px + pw - s.width(dur), by + 36, 0xFFAAAAAA);

        int cy = by + 47, bx = px;
        bx += s.button(c, Lang.tr("prev"), bx, cy, s.btnW(Lang.tr("prev")), 18, false, MusicManager::previous) + 6;
        String pp = MusicManager.isPlaying() ? Lang.tr("pause") : Lang.tr("play");
        bx += s.button(c, pp, bx, cy, s.btnW(pp), 18, true, MusicManager::togglePlayPause) + 6;
        bx += s.button(c, Lang.tr("next"), bx, cy, s.btnW(Lang.tr("next")), 18, false, MusicManager::next) + 6;
        bx += s.button(c, Lang.tr("shuffle"), bx, cy, s.btnW(Lang.tr("shuffle")), 18,
                MusicManager.isShuffle(), MusicManager::toggleShuffle) + 6;
        s.button(c, Lang.tr("repeat"), bx, cy, s.btnW(Lang.tr("repeat")), 18,
                MusicManager.isRepeat(), MusicManager::toggleRepeat);

        int vy = by + 70;
        String vol = Lang.tr("volume");
        s.txt(c, vol, px, vy + 1, 0xFFAAAAAA);
        int vx0 = px + s.width(vol) + 10;
        s.slider(c, vx0, vy, 160, MusicManager.getVolume(),
                (vx, vy2) -> MusicManager.setVolume((float) ((vx - vx0) / 160)));
        s.txt(c, Math.round(MusicManager.getVolume() * 100) + "%", vx0 + 170, vy + 1, 0xFFAAAAAA);
    }

    private static int chip(DrawContext c, MusicPlayerScreen s, String label, String list, int x) {
        int w = Math.min(80, Math.max(22, s.btnW(label)));
        s.button(c, s.fit(label, w - 8), x, 62, w, 17, ModConfig.get().activeList.equals(list), () -> select(list));
        return w;
    }
}
