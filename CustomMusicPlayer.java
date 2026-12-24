package com.custommusic;

import com.custommusic.platform.Platform;
import com.custommusic.audio.MusicManager;
import com.custommusic.binds.BindManager;
import com.custommusic.config.ModConfig;
import com.custommusic.hud.DynamicIslandHud;
import com.custommusic.hud.HudManager;
import com.custommusic.visual.Cosmetics;
import com.custommusic.visual.Effects;
import com.custommusic.visual.Stats;
import com.custommusic.screen.MusicPlayerScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class CustomMusicPlayer {
    private static KeyBinding openMenu;
    private static KeyBinding playPause;
    private static KeyBinding nextTrack;
    private static KeyBinding previousTrack;
    private static KeyBinding toggleIsland;

    /** Called once by the loader-specific entry point. */
    public static void init() {
        ModConfig.load();
        MusicManager.initialize();

        KeyBinding.Category category = Platform.keyCategory(
                Identifier.of("custom_music_player", "main")
        );

        openMenu = Platform.key(new KeyBinding(
                "key.custom_music_player.open",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_M,
                category
        ));
        playPause = Platform.key(new KeyBinding(
                "key.custom_music_player.play_pause",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_P,
                category
        ));
        nextTrack = Platform.key(new KeyBinding(
                "key.custom_music_player.next",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                category
        ));
        previousTrack = Platform.key(new KeyBinding(
                "key.custom_music_player.previous",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                category
        ));

        toggleIsland = Platform.key(new KeyBinding(
                "key.custom_music_player.toggle_island",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                category
        ));

        KeyBinding zoomKey = Platform.key(new KeyBinding(
                "key.custom_music_player.zoom",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_C,
                category
        ));
        Effects.setZoomKey(zoomKey);

        KeyBinding markAdd = markKey("add", category), markDelete = markKey("delete", category),
                markBlock = markKey("block", category), markCorner = markKey("corner", category);

        com.custommusic.island.Island.initialize();
        com.custommusic.pvp.Pvp.initialize();
        com.custommusic.pvp.Packs.register();
        DynamicIslandHud.initialize();
        HudManager.initialize();
        Platform.onStopping(Effects::restoreFov);
        Platform.onStopping(client -> ModConfig.flush());
        com.custommusic.cosmetic.CosmeticFeature.register();
        com.custommusic.waypoint.WaypointRender.register();
        Platform.commands();
        com.custommusic.visual.Trails.register();
        com.custommusic.helpers.StickyShift.register();
        com.custommusic.screen.PixieTitleScreen.register();

        Platform.onTickEnd(client -> {
            while (openMenu.wasPressed()) {
                client.setScreen(client.currentScreen instanceof MusicPlayerScreen
                        ? null : new MusicPlayerScreen());
            }
            while (playPause.wasPressed()) MusicManager.togglePlayPause();
            while (nextTrack.wasPressed()) MusicManager.next();
            while (previousTrack.wasPressed()) MusicManager.previous();
            while (toggleIsland.wasPressed()) ModConfig.get().toggleIsland();
            BindManager.tick(client);
            com.custommusic.waypoint.Waypoints.tick(client);
            com.custommusic.visual.Trails.tick(client);
            while (markAdd.wasPressed()) {
                var mark = com.custommusic.waypoint.Waypoints.addLooking("");
                if (mark != null) say(client, mark.name);
            }
            while (markDelete.wasPressed()) {
                var mark = com.custommusic.waypoint.Waypoints.aimed();
                if (mark != null) {
                    com.custommusic.waypoint.Waypoints.delete(mark);
                    say(client, "× " + mark.name);
                }
            }
            while (markBlock.wasPressed()) say(client, com.custommusic.waypoint.Waypoints.paint());
            while (markCorner.wasPressed()) say(client, com.custommusic.waypoint.Waypoints.corner(""));
            Stats.tick(client);
            Effects.tick(client);
            Cosmetics.tick(client);
            com.custommusic.island.Island.tick(client);
            com.custommusic.pvp.Pvp.tick(client);
            com.custommusic.kits.Kits.tick(client);
            com.custommusic.visual.Awards.tick(client);
            ModConfig.saveIfNeeded();
            if (client.currentScreen instanceof MusicPlayerScreen menu && ModConfig.get().closeOnDamage
                    && client.player != null && client.player.hurtTime > 0 && menu.playing()) {
                client.setScreen(null);
            }
        });
    }

    private static KeyBinding markKey(String name, KeyBinding.Category category) {
        return Platform.key(new KeyBinding(
                "key.custom_music_player.mark_" + name, InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));
    }

    private static void say(net.minecraft.client.MinecraftClient client, String text) {
        if (client.player != null) client.player.sendMessage(net.minecraft.text.Text.literal("[Pixie] " + text), true);
    }
}
