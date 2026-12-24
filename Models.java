package com.custommusic.cosmetic;

import com.custommusic.cosmetic.Mesh.Anchor;

import java.util.List;

/** All the Pixie cosmetics, built in code and animated by time (seconds). */
public final class Models {
    public enum Slot { HALO, WINGS, HAT, CAPE, PET, AURA, FACE, BACK }

    /** The cape style that shows the player's own picture. */
    public static final int OWN_CAPE = 6;

    private static final String WHITE = "white";
    private static final int[] RAINBOW = {0xFFFF5E87, 0xFFFF9A4D, 0xFFFFE14D, 0xFF5CFF8A, 0xFF4DE8FF, 0xFF7B8CFF, 0xFFC27BFF};

    private Models() {}

    /** Names (English, Russian) of the styles of a slot; style numbers start at 1. */
    public static String[][] names(Slot s) {
        return switch (s) {
            case HALO -> new String[][]{{"Golden", "Золотой"}, {"Neon", "Неоновый"}, {"Rainbow", "Радужный"}, {"Sun", "Солнце"}, {"Crystals", "Кристаллы"}};
            case WINGS -> new String[][]{{"Angel", "Ангел"}, {"Demon", "Демон"}, {"Butterfly", "Бабочка"}, {"Pixie", "Пикси"}, {"Phoenix", "Феникс"}, {"Crystal", "Кристаллы"}, {"Cyber", "Кибер"}};
            case HAT -> new String[][]{{"Crown", "Корона"}, {"Horns", "Рога"}, {"Cat ears", "Ушки"}, {"Witch", "Ведьма"}, {"Santa", "Санта"}};
            case CAPE -> new String[][]{{"Galaxy", "Галактика"}, {"Sakura", "Сакура"}, {"Flame", "Пламя"}, {"Pixie", "Пикси"}, {"Matrix", "Матрица"}, {"My own", "Свой"}};
            case PET -> new String[][]{{"Pixie", "Пикси"}, {"Ghost", "Призрак"}, {"Slime", "Слайм"}, {"Kitten", "Котик"}, {"Dragon", "Дракончик"}};
            case AURA -> new String[][]{{"Runes", "Руны"}, {"Sakura", "Сакура"}, {"Tech", "Кибер"}};
            case FACE -> new String[][]{{"Fox mask", "Маска лисы"}, {"Glasses", "Очки"}, {"Headphones", "Наушники"}};
            case BACK -> new String[][]{{"Backpack", "Рюкзак"}, {"Katana", "Катана"}, {"Jetpack", "Джетпак"}};
        };
    }

    /**
     * @param style  1-based; 0 draws nothing
     * @param t      time in seconds
     * @param pose   what the player is doing
     * @param accent the menu colour, used by some styles
     */
    public static List<Mesh> build(Slot slot, int style, float t, Pose pose, int accent) {
        if (style < 1 || style > names(slot).length) return List.of();
        return switch (slot) {
            case HALO -> halo(style, t, accent);
            case WINGS -> Wings.build(style, t, pose, accent);
            case HAT -> hat(style, t);
            case CAPE -> cape(style, t, pose);
            case PET -> pet(style, t, accent);
            case AURA -> aura(style, t, accent);
            case FACE -> Extras.face(style, t, accent);
            case BACK -> Extras.back(style, t, accent);
        };
    }

    // ------------------------------------------------------------------ halo

    private static List<Mesh> halo(int style, float t, int accent) {
        Mesh m = new Mesh(Anchor.HEAD, WHITE, true);
        Mesh glow = new Mesh(Anchor.HEAD, "glow", true);
        float y = -12.2f + (float) Math.sin(t * 2.2) * 0.35f;
        m.move(0, y, 0).rotX(0.14f);
        int tint = 0x70FFD24D;
        switch (style) {
            case 1 -> m.torus(4.3f, 0.6f, 24, 6, i -> 0xFFFFD24D);
            case 2 -> {
                m.torus(4.6f, 0.34f, 28, 5, i -> accent);
                m.push().move(0, -0.9f, 0).rotZ((float) Math.sin(t * 1.4) * 0.16f);
                m.torus(3.2f, 0.26f, 24, 5, i -> Mesh.shade(accent, 1.35f));
                m.pop();
                tint = (accent & 0xFFFFFF) | 0x70000000;
            }
            case 3 -> {
                m.rotY(t * 0.9f).torus(4.4f, 0.6f, 28, 6, i -> RAINBOW[(i / 4) % RAINBOW.length]);
                tint = 0x50FFFFFF;
            }
            case 4 -> {
                m.torus(3.9f, 0.55f, 24, 6, i -> 0xFFFFB830);
                m.rotY(t * 0.8f);
                for (int i = 0; i < 8; i++) {
                    float len = i % 2 == 0 ? 3.0f : 1.8f;
                    m.push().rotY((float) (i * Math.PI / 4));
                    m.face(0xFFFFE680, 4.8f, 0, -0.7f, 4.8f + len, 0, 0, 4.8f + len, 0, 0, 4.8f, 0, 0.7f);
                    m.face(0xFFFFC840, 4.8f, -0.45f, 0, 4.8f + len, 0, 0, 4.8f + len, 0, 0, 4.8f, 0.45f, 0);
                    m.pop();
                }
                tint = 0x80FFB830;
            }
            default -> {
                int[] c = {0xFF7BE8FF, 0xFFFF8FD0, 0xFFB79BFF};
                m.rotY(t * 1.1f);
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3;
                    float x = (float) Math.cos(a) * 5.4f, z = (float) Math.sin(a) * 5.4f;
                    m.gem(x, (float) Math.sin(t * 3 + i * 1.7) * 0.7f, z, 0.75f, 1.5f, c[i % 3]);
                }
                m.torus(5.4f, 0.09f, 30, 4, i -> 0xC0FFFFFF);
                tint = 0x50B79BFF;
            }
        }
        sprite(glow, tint, 0, y, 0, 8.5f);
        return List.of(m, glow);
    }

    /** Soft glow: a flat disc plus two crossed upright planes. */
    private static void sprite(Mesh m, int color, float x, float y, float z, float r) {
        m.quad(color, x - r, y, z - r, 0, 0, x - r, y, z + r, 0, 1, x + r, y, z + r, 1, 1, x + r, y, z - r, 1, 0);
        float h = r * 0.45f;
        m.quad(color, x - r, y - h, z, 0, 0, x - r, y + h, z, 0, 1, x + r, y + h, z, 1, 1, x + r, y - h, z, 1, 0);
        m.quad(color, x, y - h, z - r, 0, 0, x, y + h, z - r, 0, 1, x, y + h, z + r, 1, 1, x, y - h, z + r, 1, 0);
    }

    // ------------------------------------------------------------------ hats

    private static List<Mesh> hat(int style, float t) {
        Mesh m = new Mesh(Anchor.HEAD, WHITE, false);
        switch (style) {
            case 1 -> { // crown
                int gold = 0xFFFFC928;
                float e = 4.6f;
                m.box(0, -8.9f, -e, 2 * e + 0.8f, 1.8f, 0.8f, gold);
                m.box(0, -8.9f, e, 2 * e + 0.8f, 1.8f, 0.8f, gold);
                m.box(-e, -8.9f, 0, 0.8f, 1.8f, 2 * e - 0.8f, gold);
                m.box(e, -8.9f, 0, 0.8f, 1.8f, 2 * e - 0.8f, gold);
                for (int side = 0; side < 4; side++) {
                    m.push().rotY((float) (side * Math.PI / 2));
                    for (int i = -1; i <= 0; i++) {
                        float h = i == 0 ? 3.4f : 2.4f, x = i * e;
                        m.face(Mesh.shade(gold, 1.1f), x - 1.3f, -9.8f, -e, x, -9.8f - h, -e, x, -9.8f - h, -e, x + 1.3f, -9.8f, -e);
                        m.gem(x, -9.8f - h - 0.5f, -e, 0.45f, 0.6f, 0xFFFFF2B0);
                    }
                    m.gem(0, -8.9f, -e - 0.6f, 0.75f, 0.85f, side % 2 == 0 ? 0xFFFF3B5C : 0xFF3BA8FF);
                    m.pop();
                }
            }
            case 2 -> { // horns
                for (int side = -1; side <= 1; side += 2) {
                    m.push().scale(side, 1, 1).move(2.6f, -7.8f, -1.6f);
                    float w = 2.2f;
                    for (int i = 0; i < 6; i++) {
                        m.rotZ(-0.02f + i * 0.02f);
                        m.move(0.55f - i * 0.12f, -0.75f - i * 0.05f, 0);
                        m.box(0, 0, 0, w, 1.3f, w, i < 4 ? Mesh.shade(0xFF6E1420, 1 + i * 0.18f) : 0xFFF2E2D0);
                        w *= 0.82f;
                    }
                    m.pop();
                }
            }
            case 3 -> { // cat ears
                for (int side = -1; side <= 1; side += 2) {
                    float twitch = (float) Math.max(0, Math.sin(t * 1.3 + side) - 0.93) * 2.5f;
                    m.push().scale(side, 1, 1).move(2.8f, -8.2f, -0.5f).rotZ(0.22f + twitch);
                    int fur = 0xFF2E2A36;
                    m.face(fur, -2.2f, 0, -1, 0.2f, -4.2f, 0, 0.2f, -4.2f, 0, 2.2f, 0, -1);
                    m.face(Mesh.shade(fur, 0.8f), 2.2f, 0, 1, 0.2f, -4.2f, 0, 0.2f, -4.2f, 0, -2.2f, 0, 1);
                    m.face(Mesh.shade(fur, 1.2f), -2.2f, 0, 1, 0.2f, -4.2f, 0, 0.2f, -4.2f, 0, -2.2f, 0, -1);
                    m.face(Mesh.shade(fur, 1.1f), 2.2f, 0, -1, 0.2f, -4.2f, 0, 0.2f, -4.2f, 0, 2.2f, 0, 1);
                    m.face(0xFFFF9AC0, -1.2f, -0.1f, -1.1f, 0.15f, -2.7f, -0.55f, 0.15f, -2.7f, -0.55f, 1.3f, -0.1f, -1.1f);
                    m.pop();
                }
            }
            case 4 -> { // witch hat
                float sway = (float) Math.sin(t * 1.6) * 0.3f;
                int cloth = 0xFF4A2A78;
                m.lathe(18, Mesh.shade(cloth, 0.9f), new float[]{7.8f, -8.1f, 0, 0}, new float[]{4.3f, -8.7f, 0, 0});
                m.lathe(18, cloth, new float[]{4.7f, -8.4f, 0, 0}, new float[]{3.6f, -11.4f, 0, 0},
                        new float[]{2.4f, -14f, 0.2f, 0.4f}, new float[]{1.3f, -16.2f, 0.9f + sway * 0.5f, 1.2f},
                        new float[]{0.1f, -17.4f, 2.6f + sway, 2.4f});
                m.lathe(18, 0xFFFFC928, new float[]{4.85f, -8.5f, 0, 0}, new float[]{4.45f, -9.7f, 0, 0});
                m.gem(0, -9.2f, -4.9f, 0.8f, 0.9f, 0xFF6CFFD0);
            }
            default -> { // santa
                float sway = (float) Math.sin(t * 2.0) * 0.25f;
                int red = 0xFFE02A36;
                m.lathe(16, red, new float[]{4.8f, -8.2f, 0, 0}, new float[]{3.8f, -10.8f, 0, 0},
                        new float[]{2.6f, -12.8f, 0.8f, 0.3f}, new float[]{1.6f, -13.6f, 2.8f, 0.8f},
                        new float[]{0.9f, -12.6f, 4.8f + sway, 1.2f}, new float[]{0.5f, -10.8f, 5.8f + sway, 1.4f});
                m.push().move(0, -8.3f, 0);
                m.torus(4.9f, 0.95f, 20, 6, i -> i % 2 == 0 ? 0xFFFFFFFF : 0xFFEDF0F5);
                m.pop();
                m.gem(5.9f + sway, -9.9f, 1.4f, 1.3f, 1.3f, 0xFFFFFFFF);
                m.push().move(5.9f + sway, -9.9f, 1.4f).rotY(0.78f).box(0, 0, 0, 1.6f, 1.6f, 1.6f, 0xFFF6F8FC).pop();
            }
        }
        return List.of(m);
    }

    // ------------------------------------------------------------------ cape

    /** A cloth made of small pieces: it bends, ripples and lifts when you run or fall. */
    private static List<Mesh> cape(int style, float t, Pose pose) {
        Pose.CapeLook look = style == OWN_CAPE ? pose.cape() : null;
        String tex = style == OWN_CAPE ? look != null ? look.texture() : "cape_pixie"
                : new String[]{"cape_galaxy", "cape_sakura", "cape_flame", "cape_pixie", "cape_matrix"}[style - 1];
        Mesh m = new Mesh(Anchor.BODY, tex, false);
        float move = pose.move(), air = pose.air();
        float length = look == null ? 17 : 17 * look.length();
        float half = look == null ? 4.6f : 4.6f * look.width();
        float waveAmount = look == null ? 1 : look.waves() ? look.wave() : 0;
        float pace = look == null ? 1 : look.speed();
        float scroll = look != null && look.scroll() ? (t * 0.12f * pace) % 1f : 0;
        int rows = 14, cols = 6;
        float step = length / rows;
        float[][][] p = new float[rows + 1][cols + 1][3];
        float y = 0.1f, z = 2.35f;
        for (int r = 0; r <= rows; r++) {
            float k = r / (float) rows;
            float phase = t * (2.4f + move * 6) * pace - r * 0.55f;
            for (int c = 0; c <= cols; c++) {
                float u = c / (float) cols, side = u * 2 - 1;
                float ripple = (float) Math.sin(phase + u * 2.6f) * (0.28f + move * 0.9f + air * 0.6f) * k * waveAmount;
                float wrap = side * side * 0.55f * (1 - k * 0.4f); // the edges curl a little around the body
                p[r][c][0] = side * (half + r * 0.085f);
                p[r][c][1] = y;
                p[r][c][2] = z + ripple + wrap;
            }
            float bend = 0.07f + move * 0.9f * (0.55f + k * 0.6f) + air * 0.75f * k
                    + (float) Math.sin(phase) * (0.03f + move * 0.12f) * k * waveAmount;
            y += (float) Math.cos(bend) * step;
            z += (float) Math.sin(bend) * step;
        }
        for (int r = 0; r < rows; r++) {
            int color = 0xFFFFFFFF;
            if (look != null && look.pulse()) color = Mesh.shade(color, 0.72f + 0.28f * (float) Math.sin(t * 3 * pace));
            if (look != null && look.rainbow()) color = rainbow(t * 0.25f * pace + r * 0.05f);
            float shift = 0;
            if (look != null && look.glitch() && Math.sin(t * 13 * pace + r * 7.7) > 0.93) shift = 0.6f;
            float v0 = r / (float) rows + scroll, v1 = (r + 1) / (float) rows + scroll;
            if (v0 >= 1) {
                v0 -= 1;
                v1 -= 1;
            }
            for (int c = 0; c < cols; c++) {
                float u0 = c / (float) cols, u1 = (c + 1) / (float) cols;
                float[] a = p[r][c], b = p[r + 1][c], d = p[r + 1][c + 1], e = p[r][c + 1];
                if (v1 > 1.0001f) { // the picture starts again in the middle of this piece
                    float cut = (1 - v0) / (v1 - v0);
                    float[] ab = lerp(a, b, cut), ed = lerp(e, d, cut);
                    piece(m, color, shift, a, ab, ed, e, u0, u1, v0, 1);
                    piece(m, color, shift, ab, b, d, ed, u0, u1, 0, v1 - 1);
                } else {
                    piece(m, color, shift, a, b, d, e, u0, u1, v0, v1);
                }
            }
        }
        return List.of(m);
    }

    private static float[] lerp(float[] a, float[] b, float k) {
        return new float[]{a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k};
    }

    private static void piece(Mesh m, int color, float dx, float[] a, float[] b, float[] c, float[] d,
                              float u0, float u1, float v0, float v1) {
        m.quad(color, a[0] + dx, a[1], a[2], u0, v0, b[0] + dx, b[1], b[2], u0, v1,
                c[0] + dx, c[1], c[2], u1, v1, d[0] + dx, d[1], d[2], u1, v0);
    }

    private static int rainbow(float k) {
        float f = (k - (float) Math.floor(k)) * RAINBOW.length;
        return RAINBOW[(int) f % RAINBOW.length];
    }

    // ------------------------------------------------------------------ pet

    private static List<Mesh> pet(int style, float t, int accent) {
        String face = new String[]{"pet_pixie", "pet_ghost", "pet_slime", "white", "white"}[style - 1];
        int body = new int[]{0xFFBEFFE8, 0xFFECF0FF, 0xFF8CE678, 0xFFFFA64D, 0xFF5AC86A}[style - 1];
        Mesh solid = new Mesh(Anchor.ROOT, WHITE, true);
        Mesh front = new Mesh(Anchor.ROOT, face, true);
        Mesh wing = new Mesh(Anchor.ROOT, "petal", true);
        Mesh glow = new Mesh(Anchor.ROOT, "glow", true);

        float orbit = t * 0.9f;
        float x = (float) Math.cos(orbit) * 12f, z = (float) Math.sin(orbit) * 9f;
        float y = -1.5f + (float) Math.sin(t * 3) * 1.1f;
        float squash = style == 3 ? 1 + (float) Math.sin(t * 6) * 0.14f : 1;
        float s = 4.2f;

        for (Mesh m : List.of(solid, front, wing)) m.move(x, y, z).scale(1 / squash, squash, 1 / squash);
        if (style >= 4) { // animals look where they fly
            float turn = (float) Math.atan2(Math.sin(orbit) * 12, Math.cos(orbit) * 9);
            solid.rotY(turn * 0.35f);
            front.rotY(turn * 0.35f);
            Extras.animal(solid, front, style, t);
            sprite(glow, (body & 0xFFFFFF) | 0x40000000, x, y, z, 6.5f);
            return List.of(solid, front, glow);
        }
        solid.box(0, 0, 0.05f, s, s, s - 0.1f, body);
        float h = s / 2;
        front.quad(0xFFFFFFFF, -h, -h, -h - 0.02f, 0, 0, -h, h, -h - 0.02f, 0, 1, h, h, -h - 0.02f, 1, 1, h, -h, -h - 0.02f, 1, 0);
        if (style == 1) {
            float flap = (float) Math.sin(t * 18) * 0.45f;
            for (int side = -1; side <= 1; side += 2) {
                wing.push().move(side * h, 0, 0.8f).scale(side, 1, 1).rotY(-0.5f - flap);
                Wings.blade(wing, 0xFFD8FFF4, 0, 0, 0, -30, 6.4f, 2.8f, 0);
                Wings.blade(wing, 0xFFD8FFF4, 0, 0.6f, 0.1f, 28, 5f, 2.2f, 0);
                wing.pop();
            }
        } else if (style == 2) {
            for (int i = 0; i < 4; i++) { // ragged hem
                float drop = 1.2f + (float) Math.sin(t * 5 + i * 1.6f) * 0.5f;
                solid.box(-h + 0.55f + i * 1.03f, h + drop / 2, 0, 0.9f, drop, s - 0.6f, Mesh.shade(body, 0.93f));
            }
        } else {
            solid.gem(0, -h - 1.2f, 0, 0.7f, 0.9f, 0xFFD8FF9A);
        }
        sprite(glow, (body & 0xFFFFFF) | 0x60000000, x, y, z, 6.5f);
        solid.reset(); // the trail is placed in the player's own space
        for (int i = 1; i <= 5; i++) { // sparkle trail
            float a = orbit - i * 0.22f;
            float r = 0.55f - i * 0.08f;
            solid.gem((float) Math.cos(a) * 12f, -1.5f + (float) Math.sin((t - i * 0.25f) * 3) * 1.1f + i * 0.3f,
                    (float) Math.sin(a) * 9f, r, r * 1.4f, i % 2 == 0 ? accent : 0xFFFFFFFF);
        }
        return List.of(solid, front, wing, glow);
    }

    // ------------------------------------------------------------------ aura

    private static List<Mesh> aura(int style, float t, int accent) {
        String tex = new String[]{"aura_rune", "aura_sakura", "aura_tech"}[style - 1];
        int color = style == 1 ? accent : style == 2 ? 0xFFFF9AC4 : 0xFF4DE8FF;
        Mesh ring = new Mesh(Anchor.ROOT, tex, true);
        Mesh glow = new Mesh(Anchor.ROOT, "glow", true);
        float pulse = 1 + (float) Math.sin(t * 2.5) * 0.05f;
        float r = 15 * pulse;
        ring.move(0, 23.8f, 0).rotY(t * 0.6f);
        ring.quad(color, -r, 0, -r, 0, 0, -r, 0, r, 0, 1, r, 0, r, 1, 1, r, 0, -r, 1, 0);
        ring.move(0, -0.25f, 0).rotY(-t * 1.5f);
        float q = r * 0.55f;
        ring.quad((color & 0xFFFFFF) | 0xA0000000, -q, 0, -q, 0, 0, -q, 0, q, 0, 1, q, 0, q, 1, 1, q, 0, -q, 1, 0);
        float gr = 17;
        glow.quad((color & 0xFFFFFF) | 0x55000000, -gr, 23.9f, -gr, 0, 0, -gr, 23.9f, gr, 0, 1, gr, 23.9f, gr, 1, 1, gr, 23.9f, -gr, 1, 0);
        for (int i = 0; i < 8; i++) { // motes rising from the circle
            float life = (t * 0.45f + i / 8f) % 1f;
            double a = i * 2.4 + t * 0.7;
            float x = (float) Math.cos(a) * 9.5f, z = (float) Math.sin(a) * 9.5f, y = 23.5f - life * 16;
            float s = 1.4f * (1 - life);
            glow.quad((color & 0xFFFFFF) | 0xFF000000, x - s, y - s, z, 0, 0, x - s, y + s, z, 0, 1, x + s, y + s, z, 1, 1, x + s, y - s, z, 1, 0);
            glow.quad((color & 0xFFFFFF) | 0xFF000000, x, y - s, z - s, 0, 0, x, y + s, z - s, 0, 1, x, y + s, z + s, 1, 1, x, y - s, z + s, 1, 0);
        }
        return List.of(glow, ring);
    }
}
