package com.custommusic.cosmetic;

import com.custommusic.cosmetic.Mesh.Anchor;

import java.util.ArrayList;
import java.util.List;

/**
 * Wings built from real parts: bones, single feathers, membranes and crystals. They fold while you
 * stand, open and beat harder when you run, and spread wide in the air.
 */
final class Wings {
    private static final String WHITE = "white";

    private Wings() {}

    static List<Mesh> build(int style, float t, Pose pose, int accent) {
        float air = pose.air(), move = pose.move();
        float open = Math.min(1, 0.22f + move * 0.45f + air * 0.8f);
        float speed = style == 3 ? 5f : style == 4 ? 15f : 2.2f;
        float beat = (float) Math.sin(t * (speed + air * speed * 0.9f + move * speed * 0.5f));
        float amp = 0.10f + move * 0.14f + air * 0.30f;
        List<Mesh> out = new ArrayList<>();
        for (Mesh m : parts(style)) out.add(m);
        for (int side = -1; side <= 1; side += 2) {
            for (Mesh m : out) {
                m.reset().move(side * 1.3f, 3.2f, 2.5f).scale(side, 1, 1)
                        .rotY(-(0.78f - open * 0.42f + beat * amp))
                        .rotZ(-beat * amp * 0.35f);
            }
            switch (style) {
                case 1 -> feathered(out.get(0), out.get(1), open, t, false);
                case 2 -> demon(out.get(0), out.get(1), open);
                case 3 -> butterfly(out.get(0), beat);
                case 4 -> pixie(out.get(0), t, beat, accent);
                case 5 -> {
                    feathered(out.get(0), out.get(1), open, t, true);
                    embers(out.get(1), t, side);
                }
                case 6 -> crystal(out.get(0), out.get(1), open, t);
                default -> cyber(out.get(0), out.get(1), open, t, accent);
            }
        }
        return out;
    }

    private static List<Mesh> parts(int style) {
        return switch (style) {
            case 1 -> List.of(new Mesh(Anchor.BODY, "feather", false), new Mesh(Anchor.BODY, WHITE, false));
            case 2 -> List.of(new Mesh(Anchor.BODY, "membrane", false), new Mesh(Anchor.BODY, WHITE, false));
            case 3 -> List.of(new Mesh(Anchor.BODY, "wing_butterfly", false));
            case 4 -> List.of(new Mesh(Anchor.BODY, "petal", true));
            case 5 -> List.of(new Mesh(Anchor.BODY, "feather", true), new Mesh(Anchor.BODY, WHITE, true));
            case 6 -> List.of(new Mesh(Anchor.BODY, WHITE, true), new Mesh(Anchor.BODY, "glow", true));
            default -> List.of(new Mesh(Anchor.BODY, WHITE, true), new Mesh(Anchor.BODY, "glow", true));
        };
    }

    private static float mix(float a, float b, float k) { return a + (b - a) * k; }

    /** Shoulder, elbow, wrist and tip, between the folded and the spread shape. */
    private static float[][] bone(float open) {
        float[][] folded = {{0, 0}, {4, -5.5f}, {6, -1}, {7, 5}};
        float[][] spread = {{0, 0}, {6, -6.5f}, {13, -8}, {20, -5}};
        float[][] out = new float[4][2];
        for (int i = 0; i < 4; i++) {
            out[i][0] = mix(folded[i][0], spread[i][0], open);
            out[i][1] = mix(folded[i][1], spread[i][1], open);
        }
        return out;
    }

    /** Point at k (0..1) along the bone. */
    private static float[] along(float[][] b, float k) {
        float x = Math.max(0, Math.min(0.999f, k)) * 3;
        int i = (int) x;
        return new float[]{mix(b[i][0], b[i + 1][0], x - i), mix(b[i][1], b[i + 1][1], x - i)};
    }

    /** One flat piece of the texture from a root point, angle in degrees (0 = outward, 90 = down). */
    static void blade(Mesh m, int color, float x, float y, float z, float deg, float len, float wid, float tipZ) {
        double a = Math.toRadians(deg);
        float ux = (float) Math.cos(a), uy = (float) Math.sin(a), vx = -uy * wid / 2, vy = ux * wid / 2;
        float ex = x + ux * len, ey = y + uy * len;
        m.quad(color, x + vx, y + vy, z, 0, 0, ex + vx, ey + vy, z + tipZ, 0, 1,
                ex - vx, ey - vy, z + tipZ, 1, 1, x - vx, y - vy, z, 1, 0);
    }

    /** A square bar between two points. */
    static void rod(Mesh m, int color, float x0, float y0, float z0, float x1, float y1, float z1, float r0, float r1) {
        float dx = x1 - x0, dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        float nx = len < 0.001f ? 1 : -dy / len, ny = len < 0.001f ? 0 : dx / len;
        float[][] a = {{x0 + nx * r0, y0 + ny * r0, z0}, {x0, y0, z0 + r0}, {x0 - nx * r0, y0 - ny * r0, z0}, {x0, y0, z0 - r0}};
        float[][] b = {{x1 + nx * r1, y1 + ny * r1, z1}, {x1, y1, z1 + r1}, {x1 - nx * r1, y1 - ny * r1, z1}, {x1, y1, z1 - r1}};
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            m.face(Mesh.shade(color, 0.75f + i * 0.13f), a[i][0], a[i][1], a[i][2], b[i][0], b[i][1], b[i][2],
                    b[j][0], b[j][1], b[j][2], a[j][0], a[j][1], a[j][2]);
        }
    }

    private static void feathered(Mesh feathers, Mesh bones, float open, float t, boolean fire) {
        float[][] b = bone(open);
        // long flight feathers, then the middle row, then the small ones on top
        int[] count = {15, 13, 12};
        float[] from = {0.08f, 0.04f, 0f};
        float[] lenIn = {10, 7, 4}, lenOut = {17, 9, 5};
        float[] wid = {3.4f, 3.1f, 2.7f};
        for (int row = 0; row < 3; row++) {
            for (int i = 0; i < count[row]; i++) {
                float k = from[row] + (1 - from[row]) * i / (count[row] - 1f);
                float[] p = along(b, k);
                float outer = Math.max(0, (k - 0.45f) / 0.55f);
                float deg = mix(mix(96, 100, k), 94 - outer * outer * 78, open) - row * 2;
                float flutter = (float) Math.sin(t * 2.6f + i * 0.55f) * (0.8f + row * 0.6f);
                float len = mix(lenIn[row], lenOut[row], k) * (fire ? 1.08f + 0.1f * (float) Math.sin(t * 9 + i * 2.1f) : 1);
                int color;
                if (fire) {
                    int[] c = {0xFFE8361C, 0xFFFF8A1F, 0xFFFFD84A};
                    color = Mesh.shade(c[row], 0.92f + 0.16f * (i % 2));
                } else {
                    int[] c = {0xFFE4ECFF, 0xFFF3F6FF, 0xFFFFFFFF};
                    color = Mesh.shade(c[row], i % 2 == 0 ? 1f : 0.96f);
                }
                float z = row * 0.45f + (i % 2) * 0.07f + i * 0.012f;
                blade(feathers, color, p[0], p[1] - 0.4f, z, deg + flutter, len, wid[row], 0.25f);
            }
        }
        int edge = fire ? 0xFFFFB02E : 0xFFF4F7FF;
        for (int i = 0; i < 3; i++) {
            rod(bones, edge, b[i][0], b[i][1], 1.25f, b[i + 1][0], b[i + 1][1], 1.25f, 1.15f - i * 0.25f, 0.9f - i * 0.25f);
        }
    }

    private static void embers(Mesh m, float t, int side) {
        for (int i = 0; i < 7; i++) {
            float life = (t * 0.7f + i * 0.143f + (side > 0 ? 0.07f : 0)) % 1f;
            float r = 0.55f * (1 - life);
            m.gem(5 + i * 2.1f + (float) Math.sin(t * 3 + i) * 1.2f, 9 - life * 17, 0.5f, r, r * 1.6f,
                    i % 2 == 0 ? 0xFFFFC23A : 0xFFFF6A1F);
        }
    }

    private static void demon(Mesh skin, Mesh bones, float open) {
        float[] shoulder = {0, 0};
        float[] elbow = {mix(3.5f, 7, open), mix(-6, -7, open)};
        float[] wrist = {mix(5.5f, 13, open), mix(-9, -9.5f, open)};
        float[][] folded = {{7.5f, 3}, {6.5f, 9}, {4.5f, 12}, {1.5f, 12}};
        float[][] spread = {{23, -4}, {20, 6}, {13, 11}, {5, 11}};
        float[][] tips = new float[4][2];
        for (int i = 0; i < 4; i++) {
            tips[i][0] = mix(folded[i][0], spread[i][0], open);
            tips[i][1] = mix(folded[i][1], spread[i][1], open);
        }
        int bone = 0xFF2A0A12, flesh = 0xFFB01E36;
        for (int i = 0; i < 3; i++) { // skin stretched between the fingers, with a scalloped edge
            float[] a = tips[i], c = tips[i + 1];
            float mx = (a[0] + c[0]) / 2 * 0.82f + wrist[0] * 0.18f, my = (a[1] + c[1]) / 2 * 0.82f + wrist[1] * 0.18f;
            web(skin, Mesh.shade(flesh, 1 - i * 0.08f), wrist, a, new float[]{mx, my});
            web(skin, Mesh.shade(flesh, 0.92f - i * 0.08f), wrist, new float[]{mx, my}, c);
        }
        web(skin, Mesh.shade(flesh, 0.72f), wrist, tips[3], shoulder);
        web(skin, Mesh.shade(flesh, 0.88f), shoulder, elbow, wrist);
        rod(bones, bone, shoulder[0], shoulder[1], 0.2f, elbow[0], elbow[1], 0.2f, 1.15f, 0.9f);
        rod(bones, bone, elbow[0], elbow[1], 0.2f, wrist[0], wrist[1], 0.2f, 0.9f, 0.7f);
        for (float[] tip : tips) {
            float kx = (wrist[0] + tip[0]) / 2 + 0.7f, ky = (wrist[1] + tip[1]) / 2 - 0.9f;
            rod(bones, bone, wrist[0], wrist[1], 0.15f, kx, ky, 0.15f, 0.55f, 0.4f);
            rod(bones, bone, kx, ky, 0.15f, tip[0], tip[1], 0.1f, 0.4f, 0.12f);
        }
        rod(bones, 0xFFF0E4D0, wrist[0], wrist[1], 0.2f, wrist[0] + 1.3f, wrist[1] - 3.2f, 0.2f, 0.6f, 0.05f);
    }

    private static void web(Mesh m, int color, float[] a, float[] b, float[] c) {
        m.quad(color, a[0], a[1], 0, a[0] / 24, (a[1] + 12) / 28, b[0], b[1], 0.1f, b[0] / 24, (b[1] + 12) / 28,
                c[0], c[1], 0.1f, c[0] / 24, (c[1] + 12) / 28, a[0], a[1], 0, a[0] / 24, (a[1] + 12) / 28);
    }

    /** The picture bent into a curve, so the wing has volume. */
    private static void butterfly(Mesh m, float beat) {
        int cols = 8;
        float size = 21, top = -10, bottom = 11;
        for (int layer = 0; layer < 2; layer++) {
            for (int i = 0; i < cols; i++) {
                float u0 = i / (float) cols, u1 = (i + 1) / (float) cols;
                float z0 = curve(u0, beat) - layer * 0.35f, z1 = curve(u1, beat) - layer * 0.35f;
                float k = layer == 0 ? 1 : 0.86f;
                int color = layer == 0 ? 0xFFFFFFFF : 0x90FFFFFF;
                m.quad(color, u0 * size * k, top * k, z0, u0, 0, u0 * size * k, bottom * k, z0 * 0.6f, u0, 1,
                        u1 * size * k, bottom * k, z1 * 0.6f, u1, 1, u1 * size * k, top * k, z1, u1, 0);
            }
        }
    }

    private static float curve(float u, float beat) {
        return (float) Math.sin(u * Math.PI) * 2.6f + u * u * beat * 5f;
    }

    private static void pixie(Mesh m, float t, float beat, int accent) {
        float[][] petals = {{-48, 19, 6.4f}, {-12, 16, 5.4f}, {26, 12.5f, 4.4f}, {58, 9, 3.2f}};
        for (int i = 0; i < petals.length; i++) {
            m.push().rotY((float) Math.sin(t * 15 - i * 0.9f) * 0.22f);
            int color = i % 2 == 0 ? 0xF0C8F6FF : 0xF0FFD6F4;
            blade(m, color, 0, i * 0.7f - 0.5f, i * 0.2f, petals[i][0] + beat * 4, petals[i][1], petals[i][2], 1.2f);
            blade(m, (accent & 0xFFFFFF) | 0x80000000, 0, i * 0.7f - 0.5f, i * 0.2f + 0.15f,
                    petals[i][0] + beat * 4, petals[i][1] * 0.6f, petals[i][2] * 0.55f, 0.6f);
            m.pop();
        }
    }

    private static void crystal(Mesh m, Mesh glow, float open, float t) {
        int[] c = {0xF07BE8FF, 0xF09AB8FF, 0xF0C79BFF, 0xF0FF9BE0};
        for (int i = 0; i < 7; i++) {
            float deg = mix(62 + i * 7, -52 + i * 21, open);
            float dist = mix(2.5f, 5.5f, open) + (float) Math.sin(t * 2 + i * 1.3f) * 0.6f;
            float len = 5.8f - Math.abs(i - 2) * 0.75f;
            double a = Math.toRadians(deg);
            float x = (float) Math.cos(a) * (dist + len), y = (float) Math.sin(a) * (dist + len) - 1;
            m.push().move(x, y, i * 0.15f).rotZ((float) (a - Math.PI / 2));
            m.gem(0, 0, 0, 1.25f, len, c[i % 4]);
            m.pop();
            float s = 4.5f;
            glow.quad((c[i % 4] & 0xFFFFFF) | 0x58000000, x - s, y - s, -0.3f, 0, 0, x - s, y + s, -0.3f, 0, 1,
                    x + s, y + s, -0.3f, 1, 1, x + s, y - s, -0.3f, 1, 0);
        }
        for (int i = 0; i < 5; i++) { // inner ring of small shards
            double a = Math.toRadians(mix(70 + i * 8, -35 + i * 24, open));
            float r = 4.5f + (float) Math.sin(t * 2.4 + i * 2) * 0.4f;
            m.push().move((float) Math.cos(a) * r, (float) Math.sin(a) * r, 0.8f).rotZ((float) (a - Math.PI / 2));
            m.gem(0, 0, 0, 0.6f, 1.8f, 0xF0FFFFFF);
            m.pop();
        }
    }

    private static void cyber(Mesh m, Mesh glow, float open, float t, int accent) {
        float[][] b = bone(open);
        int metal = 0xFF3A4152;
        for (int i = 0; i < 3; i++) {
            rod(m, metal, b[i][0], b[i][1], 0.4f, b[i + 1][0], b[i + 1][1], 0.4f, 1.0f, 0.75f);
            m.gem(b[i + 1][0], b[i + 1][1], 0.4f, 1.0f, 1.0f, accent);
        }
        for (int i = 0; i < 8; i++) {
            float k = 0.18f + 0.82f * i / 7f;
            float[] p = along(b, k);
            float deg = mix(92, 100 - k * k * 82, open);
            float len = 6 + k * 9;
            double a = Math.toRadians(deg);
            float ux = (float) Math.cos(a), uy = (float) Math.sin(a);
            float sx = p[0] + ux * 1.6f, sy = p[1] + uy * 1.6f;
            float pulse = 0.85f + 0.25f * (float) Math.sin(t * 5 - i * 0.7f);
            rod(m, metal, p[0], p[1], 0.3f, sx, sy, 0.3f, 0.55f, 0.55f);
            rod(m, Mesh.shade(accent, pulse), sx, sy, 0.3f, sx + ux * len * 0.72f, sy + uy * len * 0.72f, 0.3f, 0.7f, 0.5f);
            rod(m, 0xFFFFFFFF, sx + ux * len * 0.72f, sy + uy * len * 0.72f, 0.3f, sx + ux * len, sy + uy * len, 0.3f, 0.5f, 0.02f);
            blade(glow, (accent & 0xFFFFFF) | 0x50000000, sx, sy, -0.2f, deg, len, 5.5f, 0);
        }
    }
}
