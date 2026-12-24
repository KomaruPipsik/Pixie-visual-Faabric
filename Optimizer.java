package com.custommusic.visual;

import com.custommusic.config.ModConfig;
import net.minecraft.client.MinecraftClient;

/** One-click lighter graphics settings, with a way back. Uses only normal game options. */
public final class Optimizer {
    private Optimizer() {}

    public static void boost() {
        ModConfig cfg = ModConfig.get();
        var o = MinecraftClient.getInstance().options;
        if (cfg.boosted) return;
        cfg.bkView = o.getViewDistance().getValue();
        cfg.bkSim = o.getSimulationDistance().getValue();
        cfg.bkBiome = o.getBiomeBlendRadius().getValue();
        cfg.bkShadows = o.getEntityShadows().getValue();
        cfg.bkVsync = o.getEnableVsync().getValue();
        cfg.bkEntity = o.getEntityDistanceScaling().getValue();
        cfg.bkEco = cfg.ecoMode;

        o.getViewDistance().setValue(Math.min(cfg.bkView, 8));
        o.getSimulationDistance().setValue(Math.min(cfg.bkSim, 6));
        o.getBiomeBlendRadius().setValue(0);
        o.getEntityShadows().setValue(false);
        o.getEnableVsync().setValue(false);
        o.getEntityDistanceScaling().setValue(Math.min(cfg.bkEntity, 0.75));
        o.write();
        cfg.ecoMode = true;
        cfg.boosted = true;
        ModConfig.save();
    }

    public static void restore() {
        ModConfig cfg = ModConfig.get();
        var o = MinecraftClient.getInstance().options;
        if (!cfg.boosted) return;
        o.getViewDistance().setValue(cfg.bkView);
        o.getSimulationDistance().setValue(cfg.bkSim);
        o.getBiomeBlendRadius().setValue(cfg.bkBiome);
        o.getEntityShadows().setValue(cfg.bkShadows);
        o.getEnableVsync().setValue(cfg.bkVsync);
        o.getEntityDistanceScaling().setValue(cfg.bkEntity);
        o.write();
        cfg.ecoMode = cfg.bkEco;
        cfg.boosted = false;
        ModConfig.save();
    }
}
