package com.custommusic.visual;

import com.custommusic.config.ModConfig;
import com.custommusic.hud.HudWidgets;

import java.util.Set;

/** Ready-made sets of visuals: 0 minimal, 1 PvP, 2 cinematic, 3 everything. */
public final class Presets {
    private Presets() {}

    public static void apply(int preset) {
        ModConfig cfg = ModConfig.get();
        Set<String> on = switch (preset) {
            case 0 -> Set.of("info");
            case 1 -> Set.of("watermark", "info", "keys", "target", "armor", "potions", "counters");
            case 2 -> Set.of("visualizer");
            default -> Set.of("watermark", "visualizer", "keys", "info", "potions", "armor", "compass",
                    "target", "vitals", "counters", "session", "graph");
        };
        for (HudWidgets.Widget w : HudWidgets.ALL) w.state().enabled = on.contains(w.id);

        boolean pvp = preset == 1 || preset == 3;
        boolean fancy = preset == 2 || preset == 3;
        cfg.customCrosshair = pvp;
        cfg.customHotbar = preset != 0;
        cfg.damageNumbers = pvp;
        cfg.hitParticles = pvp;
        cfg.comboCounter = pvp;
        cfg.killEffect = preset != 0;
        cfg.lowHpWarn = true;
        cfg.durabilityWarn = true;
        cfg.damageFlash = preset != 0;
        cfg.beatGlow = fancy;
        cfg.vignette = preset == 2;
        cfg.ambient = fancy ? 3 : 0;
        cfg.jumpParticles = preset == 3;
        cfg.landParticles = preset == 3;
        ModConfig.save();
    }
}
