package com.custommusic.pvp;

import com.custommusic.platform.Platform;
import com.custommusic.Gfx;
import com.custommusic.Lang;
import com.custommusic.config.ModConfig;
import com.custommusic.island.Island;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

import java.util.Locale;
import java.util.Random;

/** Combat helpers that only show information: shield break, mace fall and cooldown rings. */
public final class Pvp {
    private static final Random RANDOM = new Random();

    private static LivingEntity shieldTarget;
    private static int shieldTicks;
    private static long brokeAt;

    private static double peakY;
    private static boolean falling;
    private static float fallen, toGround;

    private static boolean pearlWas, shieldWas;
    private static long pearlAt, shieldAt;

    private Pvp() {}

    public static void initialize() {
        Platform.onAttack((player, entity) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (player == mc.player && entity instanceof LivingEntity le && le.isBlocking()
                    && player.getMainHandStack().getItem() instanceof AxeItem) {
                shieldTarget = le;
                shieldTicks = 8;
            }
        });
    }

    public static void tick(MinecraftClient mc) {
        var p = mc.player;
        if (p == null || mc.world == null) {
            shieldTarget = null;
            falling = false;
            fallen = 0;
            return;
        }
        ModConfig cfg = ModConfig.get();

        // The enemy stopped blocking right after our axe hit: the shield is disabled.
        if (shieldTarget != null) {
            if (!shieldTarget.isBlocking() && shieldTarget.isAlive()) {
                if (cfg.shieldBreakFx) shieldBroken(mc, shieldTarget);
                shieldTarget = null;
            } else if (--shieldTicks <= 0) {
                shieldTarget = null;
            }
        }

        boolean air = !p.isOnGround() && !p.isTouchingWater() && !p.isClimbing() && !p.isGliding()
                && !p.getAbilities().flying;
        if (!air) {
            falling = false;
            fallen = 0;
        } else {
            if (!falling || p.getY() > peakY) peakY = p.getY();
            falling = true;
            fallen = (float) (peakY - p.getY());
        }
        toGround = 0;
        if (air && cfg.maceMeter && holdsMace(p.getMainHandStack())) toGround = distanceToGround(mc);
    }

    private static boolean holdsMace(ItemStack s) { return s.isOf(Items.MACE); }

    private static float distanceToGround(MinecraftClient mc) {
        var p = mc.player;
        for (int i = 0; i < 128; i++) {
            BlockPos pos = BlockPos.ofFloored(p.getX(), p.getY() - i, p.getZ());
            var state = mc.world.getBlockState(pos);
            if (!state.getCollisionShape(mc.world, pos).isEmpty() || !state.getFluidState().isEmpty()) {
                return (float) Math.max(0, p.getY() - (pos.getY() + 1));
            }
        }
        return -1;
    }

    private static void shieldBroken(MinecraftClient mc, LivingEntity le) {
        brokeAt = System.currentTimeMillis();
        Island.sound("item.shield.break", 1f, 1f);
        Island.sound("block.note_block.bell", 1.8f, 0.8f);
        for (int i = 0; i < 24; i++) {
            mc.particleManager.addParticle(i % 2 == 0 ? ParticleTypes.CRIT : ParticleTypes.END_ROD,
                    le.getX(), le.getBodyY(0.6), le.getZ(),
                    (RANDOM.nextDouble() - 0.5) * 0.8, RANDOM.nextDouble() * 0.4, (RANDOM.nextDouble() - 0.5) * 0.8);
        }
        Island.push(new Island.Note("✖", Lang.isRu() ? "Щит сломан!" : "Shield broken!",
                le.getDisplayName().getString(), 0xFFFFB347, 2000));
    }

    /** Extra damage of a mace smash after falling the given number of blocks (without density). */
    public static float maceBonus(float blocks) {
        if (blocks <= 1.5f) return 0;
        if (blocks <= 3) return 4 * blocks;
        if (blocks <= 8) return 12 + 2 * (blocks - 3);
        return 22 + (blocks - 8);
    }

    public static void render(DrawContext c, MinecraftClient mc) {
        var p = mc.player;
        if (p == null || mc.currentScreen != null) return;
        ModConfig cfg = ModConfig.get();
        int cx = c.getScaledWindowWidth() / 2, cy = c.getScaledWindowHeight() / 2;
        boolean ru = Lang.isRu();

        if (cfg.shieldBreakFx && brokeAt > 0) {
            float age = (System.currentTimeMillis() - brokeAt) / 5000f; // the shield stays disabled 5 s
            if (age >= 1) {
                brokeAt = 0;
            } else {
                if (age < 0.12f) ring(c, cx, cy, 8 + Math.round(age * 300), 1f, Gfx.alpha(0xFFB347, 0xD0 - (int) (age * 1500)));
                String t = (ru ? "Щит врага: " : "Enemy shield: ")
                        + String.format(Locale.ROOT, "%.1f", 5 * (1 - age)) + (ru ? "с" : "s");
                c.drawText(mc.textRenderer, Text.literal(t), cx - mc.textRenderer.getWidth(t) / 2, cy - 32, 0xFFFFB347, true);
            }
        }

        if (cfg.maceMeter && falling && fallen > 0.5f && holdsMace(p.getMainHandStack())) {
            float total = toGround >= 0 ? fallen + toGround : fallen;
            String now = "▼ " + String.format(Locale.ROOT, "%.1f", fallen) + (ru ? " бл.  ~" : " bl.  ~")
                    + Math.round(6 + maceBonus(fallen)) + (ru ? " урона" : " dmg");
            int col = fallen > 1.5f ? 0xFFFF6B6B : 0xFFBBBBBB;
            c.drawText(mc.textRenderer, Text.literal(now), cx + 20, cy - 4, col, true);
            if (toGround > 1) {
                String end = (ru ? "у земли: " : "at ground: ") + Math.round(total) + (ru ? " бл. ~" : " bl. ~")
                        + Math.round(6 + maceBonus(total));
                c.drawText(mc.textRenderer, Text.literal(end), cx + 20, cy + 7, 0xFF9AA0AD, true);
            }
        }

        if (cfg.cooldownRings) cooldowns(c, mc, cx, cy);
    }

    private static void cooldowns(DrawContext c, MinecraftClient mc, int cx, int cy) {
        var manager = mc.player.getItemCooldownManager();
        long now = System.currentTimeMillis();

        float pearl = manager.getCooldownProgress(new ItemStack(Items.ENDER_PEARL), 0f);
        if (pearl > 0) {
            ring(c, cx - 22, cy, 7, pearl, 0xFF35E0C0);
            c.fill(cx - 24, cy - 2, cx - 20, cy + 2, 0xFF12806C);
            pearlWas = true;
        } else if (pearlWas) {
            pearlWas = false;
            pearlAt = now;
        }

        float shield = manager.getCooldownProgress(new ItemStack(Items.SHIELD), 0f);
        if (shield > 0) {
            ring(c, cx, cy - 20, 7, shield, 0xFFFF8C42);
            String t = String.format(Locale.ROOT, "%.1f", shield * 5);
            c.drawText(mc.textRenderer, Text.literal(t), cx + 11, cy - 24, 0xFFFF8C42, true);
            shieldWas = true;
        } else if (shieldWas) {
            shieldWas = false;
            shieldAt = now;
        }
        // Short flash when something is ready again.
        if (now - pearlAt < 350) ring(c, cx - 22, cy, 7 + (int) ((now - pearlAt) / 60), 1f, 0x9035E0C0);
        if (now - shieldAt < 350) ring(c, cx, cy - 20, 7 + (int) ((now - shieldAt) / 60), 1f, 0x90FF8C42);

        float charge = mc.player.getAttackCooldownProgress(0f);
        if (charge < 1f) {
            c.fill(cx - 10, cy + 12, cx + 11, cy + 15, 0x80000000);
            c.fill(cx - 9, cy + 13, cx - 9 + Math.round(19 * charge), cy + 14,
                    charge > 0.9f ? 0xFF5CFF6A : 0xFFFFFFFF);
        }
    }

    /** Arc of a circle; part = 0..1 of the full turn, clockwise from the top. */
    private static void ring(DrawContext c, int cx, int cy, int r, float part, int color) {
        int steps = Math.max(12, (int) (r * 5.5f));
        for (int i = 0; i < Math.round(steps * part); i++) {
            double a = i * Math.PI * 2 / steps - Math.PI / 2;
            int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
            c.fill(x, y, x + 2, y + 2, color);
        }
    }
}
