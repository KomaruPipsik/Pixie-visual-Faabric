package com.custommusic.visual;

import com.custommusic.Gfx;
import com.custommusic.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Client-side visual effects: damage numbers, hit/jump particles, zoom, no rain. */
public final class Effects {
    private static final Random RANDOM = new Random();

    private static final class Number {
        final String text;
        final float dx;
        final long born;
        final boolean big;
        Number(String text, float dx, boolean big) {
            this.text = text; this.dx = dx; this.big = big; this.born = System.currentTimeMillis();
        }
    }

    private static final List<Number> numbers = new ArrayList<>();
    private static final Map<UUID, float[]> lastHealth = new HashMap<>(); // {health, tickStamp}
    private static long tickCount;
    private static long hitFlashAt;
    private static boolean wasOnGround = true;
    private static LivingEntity victim;
    private static long victimAt;
    private static final ArrayDeque<Long> leftClicks = new ArrayDeque<>();
    private static final ArrayDeque<Long> rightClicks = new ArrayDeque<>();
    private static boolean lastLeft, lastRight;

    // zoom
    private static KeyBinding zoomKey;
    private static boolean zooming;
    private static int originalFov;
    private static float currentFov;

    private Effects() {}

    public static void setZoomKey(KeyBinding k) { zoomKey = k; }

    /** 0..1, 1 right after a hit. */
    public static float hitFlash() {
        float t = (System.currentTimeMillis() - hitFlashAt) / 250f;
        return t >= 1f ? 0f : 1f - t;
    }

    public static void tick(MinecraftClient mc) {
        tickCount++;
        ModConfig cfg = ModConfig.get();
        tickZoom(mc, cfg);
        tickClicks(mc);
        if (mc.player == null || mc.world == null) return;

        if (cfg.noRain) {
            mc.world.setRainGradient(0f);
            mc.world.setThunderGradient(0f);
        }

        if (victim != null) {
            if (System.currentTimeMillis() - victimAt > 3000) {
                victim = null;
            } else if (victim.isDead() || victim.getHealth() <= 0) {
                Stats.kill(victim.getDisplayName().getString());
                killEffect(mc, cfg, victim);
                Awards.kill();
                victim = null;
            }
        }

        { // hits are tracked for damage numbers, stats, combo and kill popups
            Entity t = mc.targetedEntity;
            if (t instanceof LivingEntity le && le != mc.player) {
                float h = le.getHealth();
                float[] prev = lastHealth.get(le.getUuid());
                if (prev != null && tickCount - (long) prev[1] <= 20 && h < prev[0] - 0.01f) {
                    float dmg = prev[0] - h;
                    onHit(mc, cfg, le, dmg);
                }
                lastHealth.put(le.getUuid(), new float[]{h, tickCount});
                if (lastHealth.size() > 64) lastHealth.clear();
            }
        }

        if (cfg.jumpParticles) {
            boolean ground = mc.player.isOnGround();
            if (wasOnGround && !ground && mc.player.getVelocity().y > 0.2) {
                for (int i = 0; i < 6; i++) {
                    mc.particleManager.addParticle(ParticleTypes.CLOUD,
                            mc.player.getX() + (RANDOM.nextDouble() - 0.5) * 0.6, mc.player.getY() + 0.1,
                            mc.player.getZ() + (RANDOM.nextDouble() - 0.5) * 0.6, 0, 0.02, 0);
                }
            }
            wasOnGround = ground;
        }
    }

    /** A show on the spot where your opponent fell. */
    private static void killEffect(MinecraftClient mc, ModConfig cfg, LivingEntity le) {
        double x = le.getX(), y = le.getY(), z = le.getZ();
        for (int i = 0; i < 60 && cfg.killFx > 0; i++) {
            double a = i * 0.7, rx = (RANDOM.nextDouble() - 0.5), rz = (RANDOM.nextDouble() - 0.5);
            switch (cfg.killFx) {
                case 1 -> mc.particleManager.addParticle(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK,
                        x + rx * 0.3, y + i * 0.1, z + rz * 0.3, 0, 0.02, 0);
                case 2 -> mc.particleManager.addParticle(ParticleTypes.HEART,
                        x + rx * 2, y + 0.3 + RANDOM.nextDouble() * 1.8, z + rz * 2, 0, 0.1, 0);
                case 3 -> mc.particleManager.addParticle(ParticleTypes.FIREWORK, x, y + 1.2, z,
                        rx * 0.7, (RANDOM.nextDouble() - 0.3) * 0.5, rz * 0.7);
                default -> mc.particleManager.addParticle(ParticleTypes.SOUL,
                        x + Math.cos(a) * 0.7, y + i * 0.03, z + Math.sin(a) * 0.7, 0, 0.08, 0);
            }
        }
    }

    private static void tickClicks(MinecraftClient mc) {
        if (mc.options == null) return;
        boolean l = mc.currentScreen == null && mc.options.attackKey.isPressed();
        boolean r = mc.currentScreen == null && mc.options.useKey.isPressed();
        long now = System.currentTimeMillis();
        if (l && !lastLeft) leftClicks.add(now);
        if (r && !lastRight) rightClicks.add(now);
        lastLeft = l;
        lastRight = r;
    }

    private static int count(ArrayDeque<Long> q) {
        long now = System.currentTimeMillis();
        while (!q.isEmpty() && now - q.peekFirst() > 1000) q.pollFirst();
        return q.size();
    }

    public static int cpsLeft() { return count(leftClicks); }
    public static int cpsRight() { return count(rightClicks); }

    private static void onHit(MinecraftClient mc, ModConfig cfg, LivingEntity le, float dmg) {
        hitFlashAt = System.currentTimeMillis();
        victim = le;
        victimAt = hitFlashAt;
        Stats.hit(dmg);
        if (cfg.hitSound > 0 && mc.player != null) {
            var sound = switch (cfg.hitSound) {
                case 1 -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
                case 2 -> SoundEvents.ENTITY_ARROW_HIT_PLAYER;
                default -> SoundEvents.ENTITY_ITEM_PICKUP;
            };
            mc.player.playSound(sound, 0.6f, 1.2f + RANDOM.nextFloat() * 0.3f);
        }
        if (cfg.damageNumbers) {
            String txt = String.format(Locale.ROOT, "%.1f", dmg);
            if (txt.endsWith(".0")) txt = txt.substring(0, txt.length() - 2);
            numbers.add(new Number("-" + txt, (RANDOM.nextFloat() - 0.5f) * 50f, dmg >= 6f));
            if (numbers.size() > 12) numbers.remove(0);
        }
        if (cfg.hitParticles) {
            for (int i = 0; i < 8; i++) {
                mc.particleManager.addParticle(cfg.hitParticleType == 0 ? ParticleTypes.CRIT : Cosmetics.type(cfg.hitParticleType),
                        le.getX() + (RANDOM.nextDouble() - 0.5) * 0.6, le.getBodyY(0.5) + (RANDOM.nextDouble() - 0.5) * 0.5,
                        le.getZ() + (RANDOM.nextDouble() - 0.5) * 0.6,
                        (RANDOM.nextDouble() - 0.5) * 0.4, RANDOM.nextDouble() * 0.3, (RANDOM.nextDouble() - 0.5) * 0.4);
            }
        }
    }

    private static void tickZoom(MinecraftClient mc, ModConfig cfg) {
        if (mc.options == null) return;
        boolean want = cfg.zoomEnabled && zoomKey != null && mc.currentScreen == null && zoomKey.isPressed();
        if (want) {
            if (!zooming) {
                zooming = true;
                originalFov = mc.options.getFov().getValue();
                currentFov = originalFov;
            }
            currentFov += (cfg.zoomFov - currentFov) * 0.4f;
            mc.options.getFov().setValue(Math.round(currentFov));
        } else if (zooming) {
            currentFov += (originalFov - currentFov) * 0.4f;
            if (Math.abs(originalFov - currentFov) < 1.5f) {
                zooming = false;
                mc.options.getFov().setValue(originalFov);
            } else {
                mc.options.getFov().setValue(Math.round(currentFov));
            }
        }
    }

    /** Must be called when the game closes so the zoomed FOV is not saved into options.txt. */
    public static void restoreFov(MinecraftClient mc) {
        if (zooming && mc.options != null) {
            mc.options.getFov().setValue(originalFov);
            zooming = false;
        }
    }

    /** Floating damage numbers near the crosshair. */
    public static void renderNumbers(DrawContext c, MinecraftClient mc) {
        if (numbers.isEmpty()) return;
        int cx = c.getScaledWindowWidth() / 2, cy = c.getScaledWindowHeight() / 2;
        long now = System.currentTimeMillis();
        for (Iterator<Number> it = numbers.iterator(); it.hasNext(); ) {
            Number n = it.next();
            float age = (now - n.born) / 900f;
            if (age >= 1f) { it.remove(); continue; }
            int alpha = (int) (255 * (1f - age * age));
            if (alpha < 12) continue;
            float rise = 8 + age * 26;
            float scale = n.big ? 1.5f : 1.0f;
            var m = c.getMatrices();
            m.pushMatrix();
            m.translate(cx + 14 + n.dx * 0.4f, cy - rise);
            m.scale(scale, scale);
            int color = (alpha << 24) | (n.big ? 0xFF4D4D : 0xFFD24D);
            c.drawText(mc.textRenderer, Text.literal(n.text), 0, 0, color, true);
            m.popMatrix();
        }
    }

    public static final int CROSSHAIRS = 6;
    private static final int[] COLORS = {0, 0xFFFFFFFF, 0xFFFF4D4D, 0xFF5CFF6A, 0xFF4DE8FF, 0xFFFFE14D};

    /** Custom crosshair; also draws the red hit marker. */
    public static void renderCrosshair(DrawContext c, float beat) {
        ModConfig cfg = ModConfig.get();
        MinecraftClient mc = MinecraftClient.getInstance();
        int color = Math.floorMod(cfg.crosshairColor, COLORS.length);
        int col = color == 0 ? cfg.accent() : COLORS[color];
        int pulse = Math.round(beat * 3);
        if (cfg.crosshairDynamic && mc.player != null) {
            var v = mc.player.getVelocity();
            pulse += (int) Math.min(4, Math.hypot(v.x, v.z) * 14);
        }
        var m = c.getMatrices();
        m.pushMatrix();
        m.translate(c.getScaledWindowWidth() / 2f, c.getScaledWindowHeight() / 2f);
        m.scale(cfg.crosshairSize, cfg.crosshairSize);
        switch (Math.floorMod(cfg.crosshairStyle, CROSSHAIRS)) {
            case 0 -> { // dot
                int r = 1 + (pulse > 2 ? 1 : 0);
                c.fill(-r, -r, r + 1, r + 1, col);
            }
            case 1 -> { // gap cross
                int gap = 3 + pulse, len = 5;
                c.fill(-gap - len, 0, -gap, 1, col);
                c.fill(gap + 1, 0, gap + len + 1, 1, col);
                c.fill(0, -gap - len, 1, -gap, col);
                c.fill(0, gap + 1, 1, gap + len + 1, col);
            }
            case 2 -> { // ring
                int r = 5 + pulse;
                for (int a = 0; a < 360; a += 12) {
                    double rad = Math.toRadians(a);
                    int x = (int) Math.round(Math.cos(rad) * r), y = (int) Math.round(Math.sin(rad) * r);
                    c.fill(x, y, x + 1, y + 1, col);
                }
                c.fill(0, 0, 1, 1, col);
            }
            case 3 -> { // plus
                int len = 6 + pulse;
                c.fill(-len, 0, len + 1, 1, col);
                c.fill(0, -len, 1, len + 1, col);
            }
            case 4 -> { // chevron
                for (int i = 0; i < 6; i++) {
                    c.fill(-i - pulse / 2, i, -i - pulse / 2 + 2, i + 1, col);
                    c.fill(i + pulse / 2 - 1, i, i + pulse / 2 + 1, i + 1, col);
                }
            }
            default -> { // corners
                int r = 5 + pulse, l = 3;
                c.fill(-r, -r, -r + l, -r + 1, col); c.fill(-r, -r, -r + 1, -r + l, col);
                c.fill(r - l + 1, -r, r + 1, -r + 1, col); c.fill(r, -r, r + 1, -r + l, col);
                c.fill(-r, r, -r + l, r + 1, col); c.fill(-r, r - l + 1, -r + 1, r + 1, col);
                c.fill(r - l + 1, r, r + 1, r + 1, col); c.fill(r, r - l + 1, r + 1, r + 1, col);
                c.fill(0, 0, 1, 1, col);
            }
        }
        float f = cfg.hitMarker ? hitFlash() : 0;
        if (f > 0) {
            int hc = ((int) (255 * f) << 24) | 0xFF4D4D;
            int d = 5 + Math.round((1f - f) * 4);
            for (int i = 3; i <= d; i++) {
                c.fill(-i, -i, -i + 1, -i + 1, hc);
                c.fill(i, -i, i + 1, -i + 1, hc);
                c.fill(-i, i, -i + 1, i + 1, hc);
                c.fill(i, i, i + 1, i + 1, hc);
            }
        }
        m.popMatrix();
    }

    private static float selAnim = -1f;

    /** Custom hotbar; returns false when it can't be drawn (caller then draws the vanilla one). */
    public static boolean renderHotbar(DrawContext c, MinecraftClient mc) {
        var p = mc.player;
        if (p == null || p.isSpectator()) return false;
        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        int x0 = sw / 2 - 91, y0 = sh - 22;
        ModConfig cfg = ModConfig.get();
        Gfx.rrect(c, x0, y0, 182, 22, 8, cfg.background());

        int sel = p.getInventory().getSelectedSlot();
        if (selAnim < 0) selAnim = sel;
        selAnim += (sel - selAnim) * 0.35f;
        int selX = x0 + 1 + Math.round(selAnim * 20f);
        Gfx.rrect(c, selX, y0 + 1, 20, 20, 7, Gfx.alpha(cfg.accent(), 0x70));
        Gfx.rrect(c, selX, y0 + 18, 20, 2, 1, cfg.accent());

        for (int i = 0; i < 9; i++) {
            var st = p.getInventory().getStack(i);
            if (st.isEmpty()) continue;
            int ix = x0 + 3 + i * 20, iy = y0 + 3;
            c.drawItem(st, ix, iy);
            c.drawStackOverlay(mc.textRenderer, st, ix, iy);
        }
        var off = p.getOffHandStack();
        if (!off.isEmpty()) {
            Gfx.rrect(c, x0 - 28, y0, 22, 22, 8, cfg.background());
            c.drawItem(off, x0 - 25, y0 + 3);
            c.drawStackOverlay(mc.textRenderer, off, x0 - 25, y0 + 3);
        }
        return true;
    }

    /** Soft coloured glow on the screen edges that pulses on every beat. */
    public static void renderBeatGlow(DrawContext c, float beat) {
        if (beat < 0.03f) return;
        int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
        int col = ModConfig.get().accent();
        for (int i = 0; i < 10; i++) {
            int a = (int) (beat * 0.38f * 255 * (1f - i / 10f));
            if (a < 3) break;
            int cc = (a << 24) | (col & 0xFFFFFF);
            c.fill(0, i, sw, i + 1, cc);
            c.fill(0, sh - i - 1, sw, sh - i, cc);
            c.fill(i, i + 1, i + 1, sh - i - 1, cc);
            c.fill(sw - i - 1, i + 1, sw - i, sh - i - 1, cc);
        }
    }
}
