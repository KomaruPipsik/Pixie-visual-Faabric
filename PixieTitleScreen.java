package com.custommusic.screen;

import com.custommusic.platform.Platform;
import com.custommusic.Gfx;
import com.custommusic.Lang;
import com.custommusic.audio.MusicManager;
import com.custommusic.audio.Visualizer;
import com.custommusic.config.ModConfig;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.text.Text;
import org.joml.Matrix3x2fStack;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/** Pixie's own main menu: painted sky, your face, the music player and big buttons. */
public final class PixieTitleScreen extends Screen {
    private static final int W = 420, H = 250;
    /** Set when the player asks for the ordinary menu; lasts until the game is closed. */
    private static boolean vanilla;

    private record Button(int x, int y, int w, int h, Runnable click) {}

    private final List<Button> buttons = new ArrayList<>();
    private final float[] glow = new float[16];
    private Supplier<SkinTextures> skin;
    private double s = 1, ox, oy, mx, my;

    private PixieTitleScreen() {
        super(Text.literal("Pixie Visual"));
    }

    public static void register() {
        // swapped between ticks: changing screens while one is still being set up is not safe
        Platform.onTickEnd(client -> {
            if (!vanilla && client.currentScreen instanceof TitleScreen && ModConfig.get().customTitle) {
                client.setScreen(new PixieTitleScreen());
            }
        });
    }

    private static String l(String en, String ru) { return Lang.isRu() ? ru : en; }

    @Override
    protected void init() {
        if (skin == null) skin = client.getSkinProvider().supplySkinTextures(client.getGameProfile(), false);
    }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        int accent = ModConfig.get().accent();
        // the sky covers the whole window
        Tex.draw(c, "home_bg", 0, 0, width, height, 0xFFFFFFFF, 12, 12, 498, 296, 522, 320);
        long now = System.currentTimeMillis();
        Random r = new Random(4);
        for (int i = 0; i < 70; i++) {
            int x = r.nextInt(Math.max(1, width)), y0 = r.nextInt(Math.max(1, height));
            int speed = 3 + r.nextInt(12);
            int y = Math.floorMod(y0 - (int) (now / 1000.0 * speed), Math.max(1, height));
            int a = 40 + (int) (100 * (0.5 + 0.5 * Math.sin(now / 600.0 + i)));
            c.fill(x, y, x + 1 + i % 2, y + 1 + i % 2, (a << 24) | (i % 5 == 0 ? accent & 0xFFFFFF : 0xFFFFFF));
        }
        float beat = 0;
        if (MusicManager.isPlaying()) {
            Visualizer.update();
            beat = Visualizer.beat();
            for (int i = 0; i < 48; i++) {
                int bw = width / 48 + 1;
                int bh = (int) (beat * 26 * (0.5 + 0.5 * Math.sin(now / 180.0 + i * 0.7)));
                c.fill(i * bw, height - bh, i * bw + bw - 2, height, Gfx.alpha(accent, 0x70));
            }
        }

        s = Math.min(1.25, Math.min((width - 8.0) / W, (height - 8.0) / H));
        ox = (width - W * s) / 2;
        oy = (height - H * s) / 2;
        mx = (mouseX - ox) / s;
        my = (mouseY - oy) / s;
        buttons.clear();
        Matrix3x2fStack m = c.getMatrices();
        m.pushMatrix();
        m.translate((float) ox, (float) oy);
        m.scale((float) s, (float) s);

        m.pushMatrix();
        m.translate(W / 2f, 8);
        m.scale(2.6f, 2.6f);
        center(c, "✦ Pixie Visual ✦", 0, 0, accent);
        m.popMatrix();
        int hour = LocalTime.now().getHour();
        String hello = hour < 5 ? l("Good night", "Доброй ночи") : hour < 12 ? l("Good morning", "Доброе утро")
                : hour < 18 ? l("Good afternoon", "Добрый день") : l("Good evening", "Добрый вечер");
        center(c, hello + ", " + client.getSession().getUsername(), W / 2, 36, 0xFFC8CEDB);

        // your face in a glowing frame
        int face = 96, fx = 30, fy = 70;
        Tex.square(c, "glow", fx - 40, fy - 40, face + 80, 64, Gfx.alpha(accent, 0x90 + (int) (beat * 80)));
        Gfx.rrect(c, fx - 5, fy - 5, face + 10, face + 10, 10, accent);
        Gfx.rrect(c, fx - 3, fy - 3, face + 6, face + 6, 8, 0xFF10131A);
        PlayerSkinDrawer.draw(c, skin.get(), fx, fy, face, 0xFFFFFFFF);

        // mini player under the face
        Gfx.rrect(c, 14, 182, 128, 44, 10, 0xC0141822);
        String title = MusicManager.getCurrentTitle().isBlank() ? l("Silence", "Тишина") : MusicManager.getCurrentTitle();
        center(c, textRenderer.trimToWidth(title, 118), 78, 188, 0xFFD5D9E2);
        button(c, 0, "<<", 24, 201, 30, 18, MusicManager::previous);
        button(c, 1, MusicManager.isPlaying() ? "||" : ">", 63, 201, 30, 18, MusicManager::togglePlayPause);
        button(c, 2, ">>", 102, 201, 30, 18, MusicManager::next);

        button(c, 3, l("Singleplayer", "Одиночная игра"), 170, 68, 230, 30, () -> client.setScreen(new SelectWorldScreen(this)));
        button(c, 4, l("Multiplayer", "Сетевая игра"), 170, 104, 230, 30, () -> client.setScreen(new MultiplayerScreen(this)));
        button(c, 5, l("Settings", "Настройки"), 170, 140, 112, 26, () -> client.setScreen(new OptionsScreen(this, client.options)));
        button(c, 6, l("Music folder", "Папка музыки"), 288, 140, 112, 26, () -> {
            net.minecraft.util.Util.getOperatingSystem().open(client.runDirectory.toPath().resolve("custom_music").toFile());
        });
        button(c, 7, l("Ordinary menu", "Обычное меню"), 170, 172, 112, 26, () -> {
            vanilla = true;
            client.setScreen(new TitleScreen(false));
        });
        button(c, 8, l("Quit", "Выйти"), 288, 172, 112, 26, client::scheduleStop);
        m.popMatrix();
    }

    private void center(DrawContext c, String text, int x, int y, int color) {
        c.drawText(textRenderer, Text.literal(text), x - textRenderer.getWidth(text) / 2, y, color, true);
    }

    private void button(DrawContext c, int id, String label, int x, int y, int w, int h, Runnable click) {
        boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
        glow[id] += ((hover ? 1 : 0) - glow[id]) * 0.25f;
        int accent = ModConfig.get().accent();
        int grow = Math.round(glow[id] * 3);
        Gfx.rrect(c, x - grow, y, w + grow * 2, h, 9, Gfx.alpha(accent, 0x40 + (int) (glow[id] * 0xA0)));
        Gfx.rrect(c, x - grow + 1, y + 1, w + grow * 2 - 2, h - 2, 8, 0xE6151A26);
        Gfx.rrect(c, x - grow + 1, y + 1, w + grow * 2 - 2, h - 2, 8, Gfx.alpha(accent, (int) (glow[id] * 0x48)));
        center(c, label, x + w / 2, y + h / 2 - 4, hover ? 0xFFFFFFFF : 0xFFD5D9E2);
        buttons.add(new Button(x, y, w, h, click));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double vx = (click.x() - ox) / s, vy = (click.y() - oy) / s;
        for (Button b : buttons) {
            if (vx >= b.x() && vx <= b.x() + b.w() && vy >= b.y() && vy <= b.y() + b.h()) {
                com.custommusic.island.Island.sound("ui.button.click", 1.2f, 0.5f);
                b.click().run();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
