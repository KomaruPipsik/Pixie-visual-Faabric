package com.custommusic.visual;

import com.custommusic.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.ParticleEffect;

/** Particle cosmetics around your own player. Only you can see them. */
public final class Cosmetics {
    private static int ticks;
    private static double lastX, lastZ;
    private static boolean wasOnGround = true;
    private static float fall;

    private Cosmetics() {}

    /** index 1.. ; 0 means off. */
    public static ParticleEffect type(int index) {
        return switch (index) {
            case 1 -> ParticleTypes.FLAME;
            case 2 -> ParticleTypes.HEART;
            case 3 -> ParticleTypes.NOTE;
            case 4 -> ParticleTypes.END_ROD;
            case 5 -> ParticleTypes.CHERRY_LEAVES;
            case 6 -> ParticleTypes.HAPPY_VILLAGER;
            case 7 -> ParticleTypes.SOUL_FIRE_FLAME;
            default -> ParticleTypes.ENCHANT;
        };
    }

    public static final int TYPES = 9; // including "off"

    public static void tick(MinecraftClient mc) {
        var p = mc.player;
        if (p == null || mc.world == null) return;
        ModConfig cfg = ModConfig.get();
        ticks++;
        int every = cfg.ecoMode ? 4 : 2;

        boolean moving = Math.hypot(p.getX() - lastX, p.getZ() - lastZ) > 0.08;
        lastX = p.getX();
        lastZ = p.getZ();

        if (cfg.trail > 0 && moving && ticks % every == 0) {
            mc.particleManager.addParticle(type(cfg.trail), p.getX(), p.getY() + 0.15, p.getZ(), 0, 0.01, 0);
        }
        if (cfg.halo > 0 && ticks % every == 0) {
            double a = ticks * 0.3;
            mc.particleManager.addParticle(type(cfg.halo), p.getX() + Math.cos(a) * 0.55, p.getY() + 2.15,
                    p.getZ() + Math.sin(a) * 0.55, 0, 0, 0);
        }

        boolean ground = p.isOnGround();
        if (!ground) fall = Math.min(fall, (float) p.getVelocity().y);
        if (cfg.landParticles && ground && !wasOnGround && fall < -0.4f) {
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                mc.particleManager.addParticle(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.1, p.getZ(),
                        Math.cos(a) * 0.15, 0.01, Math.sin(a) * 0.15);
            }
        }
        if (ground) fall = 0;
        wasOnGround = ground;
    }
}
