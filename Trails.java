package com.custommusic.visual;

import com.custommusic.platform.Platform;
import com.custommusic.config.ModConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Glowing trails behind your arrows and ender pearls, and an arc behind your sword. */
public final class Trails {
    /** 0 follows the menu colour, the last entry is a rainbow. */
    public static final int[] COLORS = {0, 0xFFFFFFFF, 0xFFFF5E87, 0xFF5AD8FF, 0xFFFFD166, 1};
    private static final int LENGTH = 24;

    private static final class Path {
        final Deque<Vec3d> points = new ArrayDeque<>();
        boolean alive;
    }

    private static final Map<Integer, Path> paths = new HashMap<>();
    private static long swingAt;
    private static float lastSwing;

    private Trails() {}

    public static void register() {
        Platform.onWorldDraw(() -> {
            try {
                draw();
            } catch (IllegalStateException e) {
                // the game is not accepting shapes right now; never crash over a decoration
            }
        });
    }

    public static void tick(MinecraftClient mc) {
        ModConfig cfg = ModConfig.get();
        if (mc.player == null || mc.world == null) {
            paths.clear();
            return;
        }
        for (Path p : paths.values()) p.alive = false;
        for (Entity e : mc.world.getEntities()) {
            boolean arrow = cfg.trailArrows && e instanceof PersistentProjectileEntity a && a.getOwner() == mc.player;
            boolean pearl = cfg.trailPearls && e instanceof EnderPearlEntity b && b.getOwner() == mc.player;
            if (!arrow && !pearl) continue;
            Path p = paths.computeIfAbsent(e.getId(), k -> new Path());
            Vec3d now = e.getLerpedPos(1f);
            Vec3d last = p.points.peekLast();
            if (last == null || last.squaredDistanceTo(now) > 0.01) {
                p.points.addLast(now);
                p.alive = true;
            }
        }
        // a trail shrinks away once its arrow stops or disappears
        for (Iterator<Path> it = paths.values().iterator(); it.hasNext(); ) {
            Path p = it.next();
            while (p.points.size() > LENGTH) p.points.removeFirst();
            if (!p.alive && !p.points.isEmpty()) p.points.removeFirst();
            if (p.points.isEmpty()) it.remove();
        }
    }

    private static int color(float k) {
        ModConfig cfg = ModConfig.get();
        int c = COLORS[Math.floorMod(cfg.trailColor, COLORS.length)];
        if (c == 0) return cfg.accent();
        if (c != 1) return c;
        int[] rainbow = {0xFFFF5E87, 0xFFFF9A4D, 0xFFFFE14D, 0xFF5CFF8A, 0xFF4DE8FF, 0xFF7B8CFF, 0xFFC27BFF};
        return rainbow[(int) (k * rainbow.length + System.currentTimeMillis() / 90) % rainbow.length];
    }

    private static void draw() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        for (Path p : paths.values()) {
            Vec3d prev = null;
            int i = 0, n = p.points.size();
            for (Vec3d point : p.points) {
                if (prev != null) {
                    float k = i / (float) n;
                    int c = (color(k) & 0xFFFFFF) | ((int) (60 + 195 * k) << 24);
                    GizmoDrawing.line(prev, point, c, 1 + 5 * k);
                }
                prev = point;
                i++;
            }
        }
        if (ModConfig.get().trailSword) sword(mc);
    }

    private static void sword(MinecraftClient mc) {
        var stack = mc.player.getMainHandStack();
        String id = stack.isEmpty() ? "" : Registries.ITEM.getId(stack.getItem()).getPath();
        float swing = mc.player.getHandSwingProgress(1f);
        if (swing > 0 && lastSwing == 0 && (id.endsWith("_sword") || id.endsWith("_axe") || id.equals("mace"))) {
            swingAt = System.currentTimeMillis();
        }
        lastSwing = swing;
        float age = (System.currentTimeMillis() - swingAt) / 260f;
        if (age >= 1) return;

        // an arc in front of the player, from upper right to lower left
        Vec3d eye = mc.player.getCameraPosVec(1f), forward = mc.player.getRotationVec(1f);
        Vec3d right = forward.crossProduct(new Vec3d(0, 1, 0));
        right = right.lengthSquared() < 1e-4 ? new Vec3d(1, 0, 0) : right.normalize();
        Vec3d up = right.crossProduct(forward).normalize();
        float head = Math.min(1, age * 1.6f), tail = Math.max(0, age * 1.6f - 0.6f);
        int steps = 10;
        for (int i = 0; i < steps; i++) {
            float a = tail + (head - tail) * i / steps, b = tail + (head - tail) * (i + 1) / steps;
            if (b <= a) continue;
            float k = (i + 1) / (float) steps;
            int c = (color(k) & 0xFFFFFF) | ((int) (150 * k * (1 - age * 0.5f)) << 24);
            GizmoDrawing.quad(arc(eye, forward, right, up, a, 1.05), arc(eye, forward, right, up, a, 1.5),
                    arc(eye, forward, right, up, b, 1.5), arc(eye, forward, right, up, b, 1.05), DrawStyle.filled(c));
        }
    }

    private static Vec3d arc(Vec3d eye, Vec3d forward, Vec3d right, Vec3d up, float k, double radius) {
        double a = Math.toRadians(70 - 140 * k);
        return eye.add(forward.multiply(Math.cos(a) * radius))
                .add(right.multiply(Math.sin(a) * radius))
                .add(up.multiply(-0.25 + (0.5 - k) * 0.7));
    }
}
