package com.custommusic.pvp;

import com.custommusic.platform.Platform;
import com.custommusic.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.text.Text;

/** Low fire and small shield are two tiny resource packs shipped inside the mod. */
public final class Packs {
    private static final String LOW_FIRE = Platform.packId("low_fire");
    private static final String SMALL_SHIELD = Platform.packId("small_shield");

    private Packs() {}

    public static void register() {
        Platform.builtinPack("low_fire", Text.literal("Pixie: low fire"));
        Platform.builtinPack("small_shield", Text.literal("Pixie: small shield"));
    }

    /** Turns the packs on or off to match the settings; the game reloads its textures if anything changed. */
    public static void apply() {
        MinecraftClient mc = MinecraftClient.getInstance();
        ModConfig cfg = ModConfig.get();
        ResourcePackManager manager = mc.getResourcePackManager();
        boolean changed = set(manager, LOW_FIRE, cfg.lowFire);
        changed |= set(manager, SMALL_SHIELD, cfg.smallShield);
        if (changed) mc.options.refreshResourcePacks(manager);
    }

    private static boolean set(ResourcePackManager manager, String id, boolean on) {
        if (manager.getEnabledIds().contains(id) == on) return false;
        return on ? manager.enable(id) : manager.disable(id);
    }
}
