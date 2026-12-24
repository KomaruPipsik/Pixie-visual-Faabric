package com.custommusic.waypoint;

import com.custommusic.platform.Platform;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import net.minecraft.world.debug.gizmo.TextGizmo;

/** Shows the marks in the world with the game's own shape drawing. */
public final class WaypointRender {
    private WaypointRender() {}

    public static void register() {
        Platform.onWorldDraw(() -> {
            try {
                draw();
            } catch (IllegalStateException e) {
                // the game is not accepting shapes right now; never crash over a decoration
            }
        });
    }

    private static void draw() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.hudHidden || !Waypoints.showAll()) return;
        String dim = Waypoints.dim();
        Vec3d eye = mc.player.getCameraPosVec(1f);
        boolean through = Waypoints.through();
        for (Waypoints.Mark m : Waypoints.here()) {
            if (!m.visible || !m.dim.equals(dim)) continue;
            Vec3d center = Waypoints.center(m);
            double dist = center.distanceTo(eye);
            if (Waypoints.range() > 0 && dist > Waypoints.range()) continue;
            int color = Waypoints.COLORS[Math.floorMod(m.color, Waypoints.COLORS.length)];
            DrawStyle style = DrawStyle.filledAndStroked(color, 2.5f, (color & 0xFFFFFF) | 0x38000000);

            if (m.type == Waypoints.BLOCKS) {
                for (int[] b : m.blocks) box(new Box(b[0], b[1], b[2], b[0] + 1, b[1] + 1, b[2] + 1).expand(0.005), style, through);
            } else {
                box(new Box(Math.min(m.x, m.x2), Math.min(m.y, m.y2), Math.min(m.z, m.z2),
                        Math.max(m.x, m.x2) + 1, Math.max(m.y, m.y2) + 1, Math.max(m.z, m.z2) + 1).expand(0.005), style, through);
            }
            if (m.beam) {
                box(new Box(center.x - 0.1, center.y + 0.5, center.z - 0.1, center.x + 0.1, center.y + 256, center.z + 0.1),
                        DrawStyle.filled((color & 0xFFFFFF) | 0x70000000), false);
            }
            if (Waypoints.labels()) {
                String text = m.name + (Waypoints.distance() ? "  " + Math.round(dist) + (com.custommusic.Lang.isRu() ? " м" : " m") : "");
                // far labels are brought closer so they stay readable
                Vec3d top = center.add(0, 1.3, 0);
                Vec3d to = top.subtract(eye);
                double len = to.length();
                double shown = Math.min(len, 12);
                Vec3d at = len < 0.001 ? top : eye.add(to.multiply(shown / len));
                float scale = (float) Math.max(0.25, shown * 0.05);
                GizmoDrawing.text(text, at, TextGizmo.Style.centered(color).scaled(scale)).ignoreOcclusion();
            }
        }
    }

    private static void box(Box box, DrawStyle style, boolean through) {
        var gizmo = GizmoDrawing.box(box, style);
        if (through) gizmo.ignoreOcclusion();
    }
}
