package com.custommusic.cosmetic;

import java.util.ArrayList;
import java.util.List;

/**
 * A tiny mesh builder. Units are model pixels (1/16 of a block), y points down and the front of
 * the player is -z, like in the game's own entity models. No Minecraft classes here.
 */
public final class Mesh {
    public enum Anchor { HEAD, BODY, ROOT }

    /** v = 4 corners of {x, y, z, u, v}. */
    public record Quad(float[] v, int color) {}

    public final String texture;
    public final boolean glow;
    public final Anchor anchor;
    public final List<Quad> quads = new ArrayList<>();

    /** Current transform, a 3x4 matrix, row by row. */
    private float[] m = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
    private final List<float[]> stack = new ArrayList<>();

    public Mesh(Anchor anchor, String texture, boolean glow) {
        this.anchor = anchor;
        this.texture = texture;
        this.glow = glow;
    }

    public Mesh push() { stack.add(m.clone()); return this; }
    public Mesh pop() { m = stack.remove(stack.size() - 1); return this; }

    /** Forgets every move and turn. */
    public Mesh reset() {
        m = new float[]{1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
        return this;
    }

    private void mul(float[] b) {
        float[] r = new float[12];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 4; j++) {
                r[i * 4 + j] = m[i * 4] * b[j] + m[i * 4 + 1] * b[4 + j] + m[i * 4 + 2] * b[8 + j] + (j == 3 ? m[i * 4 + 3] : 0);
            }
        }
        m = r;
    }

    public Mesh move(float x, float y, float z) { mul(new float[]{1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z}); return this; }
    public Mesh scale(float x, float y, float z) { mul(new float[]{x, 0, 0, 0, 0, y, 0, 0, 0, 0, z, 0}); return this; }

    public Mesh rotX(float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        mul(new float[]{1, 0, 0, 0, 0, c, -s, 0, 0, s, c, 0});
        return this;
    }

    public Mesh rotY(float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        mul(new float[]{c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0});
        return this;
    }

    public Mesh rotZ(float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        mul(new float[]{c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0});
        return this;
    }

    /** Four corners in order, with their texture coordinates. */
    public Mesh quad(int color, float... p) {
        float[] v = new float[20];
        for (int i = 0; i < 4; i++) {
            float x = p[i * 5], y = p[i * 5 + 1], z = p[i * 5 + 2];
            v[i * 5] = m[0] * x + m[1] * y + m[2] * z + m[3];
            v[i * 5 + 1] = m[4] * x + m[5] * y + m[6] * z + m[7];
            v[i * 5 + 2] = m[8] * x + m[9] * y + m[10] * z + m[11];
            v[i * 5 + 3] = p[i * 5 + 3];
            v[i * 5 + 4] = p[i * 5 + 4];
        }
        quads.add(new Quad(v, color));
        return this;
    }

    /** Plain coloured face. */
    public Mesh face(int color, float x0, float y0, float z0, float x1, float y1, float z1,
                     float x2, float y2, float z2, float x3, float y3, float z3) {
        return quad(color, x0, y0, z0, 0, 0, x1, y1, z1, 0, 1, x2, y2, z2, 1, 1, x3, y3, z3, 1, 0);
    }

    public static int shade(int argb, float k) {
        int r = Math.min(255, Math.round(((argb >> 16) & 255) * k));
        int g = Math.min(255, Math.round(((argb >> 8) & 255) * k));
        int b = Math.min(255, Math.round((argb & 255) * k));
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    /** Box with slightly different shades on each side so it reads as 3D even when it glows. */
    public Mesh box(float cx, float cy, float cz, float sx, float sy, float sz, int color) {
        float x0 = cx - sx / 2, x1 = cx + sx / 2, y0 = cy - sy / 2, y1 = cy + sy / 2, z0 = cz - sz / 2, z1 = cz + sz / 2;
        face(color, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        face(shade(color, 0.75f), x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1);
        face(shade(color, 0.85f), x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0);
        face(shade(color, 0.85f), x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        face(shade(color, 1.12f), x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
        face(shade(color, 0.6f), x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        return this;
    }

    /** Diamond shape (two pyramids). */
    public Mesh gem(float cx, float cy, float cz, float r, float h, int color) {
        float[][] p = {{cx + r, cz}, {cx, cz + r}, {cx - r, cz}, {cx, cz - r}};
        for (int i = 0; i < 4; i++) {
            float[] a = p[i], b = p[(i + 1) % 4];
            float k = 0.7f + 0.15f * i;
            face(shade(color, k + 0.2f), cx, cy - h, cz, a[0], cy, a[1], b[0], cy, b[1], cx, cy - h, cz);
            face(shade(color, k - 0.1f), cx, cy + h, cz, b[0], cy, b[1], a[0], cy, a[1], cx, cy + h, cz);
        }
        return this;
    }

    /**
     * A surface of revolution around the y axis: rings of {radius, y, x offset, z offset}.
     * Good for cones, hats and discs.
     */
    public Mesh lathe(int sides, int color, float[]... rings) {
        for (int k = 0; k + 1 < rings.length; k++) {
            float[] a = rings[k], b = rings[k + 1];
            for (int i = 0; i < sides; i++) {
                double u = i * Math.PI * 2 / sides, w = (i + 1) * Math.PI * 2 / sides;
                int col = shade(color, 0.82f + 0.25f * (float) Math.sin(u + 0.8));
                face(col, a[2] + (float) Math.cos(u) * a[0], a[1], a[3] + (float) Math.sin(u) * a[0],
                        b[2] + (float) Math.cos(u) * b[0], b[1], b[3] + (float) Math.sin(u) * b[0],
                        b[2] + (float) Math.cos(w) * b[0], b[1], b[3] + (float) Math.sin(w) * b[0],
                        a[2] + (float) Math.cos(w) * a[0], a[1], a[3] + (float) Math.sin(w) * a[0]);
            }
        }
        return this;
    }

    /** Ring (torus) lying flat around the origin; colors are used segment by segment. */
    public Mesh torus(float radius, float tube, int around, int across, java.util.function.IntUnaryOperator color) {
        for (int i = 0; i < around; i++) {
            double a0 = i * Math.PI * 2 / around, a1 = (i + 1) * Math.PI * 2 / around;
            int base = color.applyAsInt(i);
            for (int j = 0; j < across; j++) {
                double b0 = j * Math.PI * 2 / across, b1 = (j + 1) * Math.PI * 2 / across;
                int col = shade(base, 0.9f - 0.25f * (float) Math.sin(b0 + 0.5));
                float[] p = ring(radius, tube, a0, b0), q = ring(radius, tube, a0, b1),
                        r = ring(radius, tube, a1, b1), s = ring(radius, tube, a1, b0);
                face(col, p[0], p[1], p[2], q[0], q[1], q[2], r[0], r[1], r[2], s[0], s[1], s[2]);
            }
        }
        return this;
    }

    private static float[] ring(float radius, float tube, double a, double b) {
        double r = radius + tube * Math.cos(b);
        return new float[]{(float) (r * Math.cos(a)), (float) (tube * Math.sin(b)), (float) (r * Math.sin(a))};
    }
}
