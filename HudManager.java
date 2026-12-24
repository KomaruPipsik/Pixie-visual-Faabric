package com.custommusic.hud;

import com.custommusic.platform.Platform;
import com.custommusic.audio.Visualizer;
import com.custommusic.config.ModConfig;
import com.custommusic.visual.Effects;
import com.custommusic.visual.ScreenFx;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

public final class HudManager {
    private HudManager() {}

    public static void initialize() {
        Platform.hud(Identifier.of("custom_music_player", "widgets"), HudManager::renderWidgets);

        Platform.crosshair(context -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!ModConfig.get().customCrosshair || !mc.options.getPerspective().isFirstPerson()) return false;
            Visualizer.update();
            Effects.renderCrosshair(context, Visualizer.beat());
            return true;
        });

        Platform.hotbar(context -> ModConfig.get().customHotbar
                && Effects.renderHotbar(context, MinecraftClient.getInstance()));
    }

    private static void renderWidgets(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        ModConfig cfg = ModConfig.get();
        Visualizer.update();
        ScreenFx.render(c, mc);
        if (cfg.beatGlow && !cfg.ecoMode && com.custommusic.audio.MusicManager.isPlaying()) {
            Effects.renderBeatGlow(c, Visualizer.beat());
        }
        HudWidgets.renderAll(c, mc);
        Effects.renderNumbers(c, mc);
        com.custommusic.pvp.Pvp.render(c, mc);
        Alerts.render(c, mc);
    }
}
