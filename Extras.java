package com.custommusic.cosmetic;

import com.custommusic.cosmetic.Mesh.Anchor;

import java.util.List;

/** Face and back accessories and the two walking pets. */
final class Extras {
    private static final String WHITE = "white";

    private Extras() {}

    static List<Mesh> face(int style, float t, int accent) {
        Mesh m = new Mesh(Anchor.HEAD, WHITE, false);
        Mesh lit = new Mesh(Anchor.HEAD, WHITE, true);
        switch (style) {
            case 1 -> { // fox mask on the front
                int white = 0xFFF6F2EC, red = 0xFFD8323C;
                m.box(0, -3.4f, -4.35f, 7.6f, 5.2f, 0.6f, white);
                m.box(0, -1.2f, -5.0f, 3.2f, 2.0f, 1.2f, white);
                m.box(0, -1.7f, -5.65f, 1.0f, 0.7f, 0.3f, 0xFF201820);
                for (int side = -1; side <= 1; side += 2) {
                    m.push().scale(side, 1, 1);
                    m.face(white, 1.4f, -5.8f, -4.4f, 3.0f, -9.0f, -4.4f, 3.0f, -9.0f, -4.4f, 3.9f, -5.8f, -4.4f);
                    m.face(red, 2.2f, -6.0f, -4.5f, 3.0f, -7.8f, -4.5f, 3.0f, -7.8f, -4.5f, 3.3f, -6.0f, -4.5f);
                    m.box(1.9f, -4.1f, -4.72f, 1.8f, 0.7f, 0.2f, 0xFF201820);
                    m.box(2.6f, -4.8f, -4.72f, 1.2f, 0.45f, 0.2f, red);
                    m.box(3.1f, -2.4f, -4.72f, 0.5f, 1.6f, 0.2f, red);
                    m.pop();
                }
                m.gem(0, -5.4f, -4.8f, 0.55f, 0.8f, red);
            }
            case 2 -> { // glasses
                int frame = 0xFF15151C;
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 2f, -3.6f, -4.45f, 3.2f, 1.9f, 0.35f, frame);
                    lit.box(side * 2f, -3.6f, -4.66f, 2.4f, 1.1f, 0.08f, accent);
                    lit.box(side * 1.5f, -3.85f, -4.73f, 0.6f, 0.3f, 0.04f, 0xFFFFFFFF);
                    m.box(side * 4.3f, -3.9f, -2.2f, 0.3f, 0.5f, 4.6f, frame);
                }
                m.box(0, -3.9f, -4.45f, 0.9f, 0.45f, 0.3f, frame);
            }
            default -> { // headphones
                int dark = 0xFF2A2E3A;
                m.box(0, -9.1f, 0, 8.8f, 0.9f, 1.8f, dark);
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 4.6f, -6.8f, 0, 0.8f, 4.2f, 1.3f, dark);
                    m.box(side * 4.9f, -4.1f, 0, 1.3f, 3.6f, 3.4f, dark);
                    float beat = 1 + Math.max(0, (float) Math.sin(t * 7)) * 0.15f;
                    lit.box(side * 5.65f, -4.1f, 0, 0.25f, 2.2f * beat, 2.0f * beat, accent);
                }
            }
        }
        return List.of(m, lit);
    }

    static List<Mesh> back(int style, float t, int accent) {
        Mesh m = new Mesh(Anchor.BODY, WHITE, false);
        Mesh lit = new Mesh(Anchor.BODY, WHITE, true);
        switch (style) {
            case 1 -> { // backpack
                int leather = 0xFF8A5A34;
                m.box(0, 6.2f, 3.9f, 6.6f, 8.2f, 3.4f, leather);
                m.box(0, 3.2f, 4.1f, 7.0f, 2.6f, 3.6f, Mesh.shade(leather, 1.18f));
                m.box(0, 8.4f, 5.9f, 4.4f, 3.0f, 0.9f, Mesh.shade(leather, 0.85f));
                m.box(0, 4.3f, 6.0f, 1.0f, 1.2f, 0.3f, 0xFFFFD24D);
                m.box(0, 1.2f, 3.9f, 7.4f, 1.6f, 2.0f, 0xFFB84A4A);
                for (int side = -1; side <= 1; side += 2) m.box(side * 2.6f, 3.4f, -2.25f, 1.0f, 6.6f, 0.2f, 0xFF4A2F1C);
                lit.gem(3.9f, 8, 4.4f, 0.7f, 1.1f, accent);
            }
            case 2 -> { // katana across the back
                m.push().move(0, 6, 3.0f).rotZ(0.72f);
                m.box(0, 1.5f, 0, 1.6f, 15, 0.9f, 0xFF7A1824);
                m.box(0, -2.5f, 0, 1.8f, 0.6f, 1.1f, 0xFFFFD24D);
                m.box(0, 9.2f, 0, 1.8f, 0.8f, 1.1f, 0xFFFFD24D);
                m.box(0, -6.5f, 0, 3.4f, 0.7f, 1.6f, 0xFFFFC928);
                for (int i = 0; i < 5; i++) {
                    m.box(0, -7.6f - i * 0.95f, 0, 1.2f, 0.95f, 0.9f, i % 2 == 0 ? 0xFF1C1C24 : 0xFFE8E0D0);
                }
                lit.gem(0, -12.9f, 0, 0.8f, 0.9f, accent);
                m.pop();
            }
            default -> { // jetpack
                int steel = 0xFFB8C0D0;
                m.box(0, 5.5f, 3.0f, 3.0f, 6.0f, 1.6f, 0xFF3A4152);
                for (int side = -1; side <= 1; side += 2) {
                    m.box(side * 2.4f, 5.8f, 3.9f, 2.8f, 8.0f, 2.8f, steel);
                    m.gem(side * 2.4f, 1.8f, 3.9f, 1.5f, 1.8f, 0xFFD8323C);
                    m.box(side * 2.4f, 10.4f, 3.9f, 2.0f, 1.2f, 2.0f, 0xFF3A4152);
                    float f = 2.6f + (float) Math.sin(t * 23 + side) * 0.8f;
                    lit.gem(side * 2.4f, 11.2f + f * 0.6f, 3.9f, 0.95f, f, 0xF0FF9A2E);
                    lit.gem(side * 2.4f, 11.0f + f * 0.35f, 3.9f, 0.55f, f * 0.6f, 0xFFFFF0A0);
                }
                lit.box(0, 4.0f, 3.9f, 1.4f, 1.4f, 0.3f, accent);
            }
        }
        return List.of(m, lit);
    }

    /** Cat on a little cloud (kind 4) or a baby dragon (kind 5). Placed by the caller. */
    static void animal(Mesh m, Mesh eyes, int kind, float t) {
        float wag = (float) Math.sin(t * 4);
        if (kind == 4) {
            int fur = 0xFFFFA64D;
            m.box(0, 1.0f, 0.8f, 3.0f, 2.6f, 4.2f, fur);
            m.box(0, -1.0f, -1.8f, 3.8f, 3.2f, 3.0f, fur);
            for (int side = -1; side <= 1; side += 2) {
                m.gem(side * 1.4f, -3.0f, -1.8f, 0.8f, 1.0f, fur);
                eyes.box(side * 0.85f, -1.3f, -3.35f, 0.7f, 0.9f, 0.1f, 0xFF205038);
                m.box(side * 1.0f, 2.8f, -0.6f, 0.9f, 1.2f, 0.9f, 0xFFFFFFFF);
                m.box(side * 1.0f, 2.8f, 2.2f, 0.9f, 1.2f, 0.9f, 0xFFFFFFFF);
            }
            eyes.box(0, -0.3f, -3.36f, 0.5f, 0.35f, 0.1f, 0xFFFF7BA0);
            float x = 0, y = 0.2f;
            for (int i = 0; i < 4; i++) {
                x += (float) Math.sin(t * 3 + i * 0.6f) * 0.45f;
                y -= 0.75f;
                m.box(x, y, 3.2f + i * 0.45f, 0.9f, 1.0f, 0.9f, i == 3 ? 0xFFFFFFFF : fur);
            }
            for (int i = -1; i <= 1; i++) m.gem(i * 1.9f, 4.3f, 0.5f, 1.9f, 1.0f, 0xF0FFFFFF);
        } else {
            int skin = 0xFF5AC86A, belly = 0xFFFFE08A;
            m.box(0, 0.8f, 0.6f, 2.8f, 3.0f, 3.4f, skin);
            m.box(0, 1.4f, -1.2f, 2.0f, 2.0f, 0.3f, belly);
            m.box(0, -1.8f, -1.6f, 3.2f, 2.8f, 2.8f, skin);
            m.box(0, -1.2f, -3.5f, 2.2f, 1.4f, 1.2f, Mesh.shade(skin, 1.1f));
            for (int side = -1; side <= 1; side += 2) {
                m.gem(side * 1.1f, -3.8f, -0.9f, 0.45f, 1.1f, belly);
                eyes.box(side * 0.8f, -2.2f, -3.05f, 0.7f, 0.8f, 0.1f, 0xFF201830);
                m.box(side * 1.2f, 2.8f, 0, 0.9f, 1.2f, 0.9f, skin);
                m.push().move(side * 1.3f, -0.2f, 0.8f).scale(side, 1, 1).rotZ((float) Math.sin(t * 8) * 0.55f);
                m.face(0xFF3E9C50, 0, 0, 0, 2.5f, -2.8f, 0, 5.2f, -1.8f, 0, 3.6f, 0.2f, 0);
                m.face(0xFFFF9A5A, 0, 0, 0, 3.6f, 0.2f, 0, 3.0f, 1.6f, 0, 1.4f, 0.8f, 0);
                m.pop();
            }
            for (int i = 0; i < 5; i++) {
                float s = 1.6f - i * 0.25f;
                m.box((float) Math.sin(t * 4 - i * 0.8f) * i * 0.3f, 1.6f + i * 0.15f, 2.6f + i * 0.9f, s, s, 1.0f, skin);
            }
            m.gem((float) Math.sin(t * 4 - 4) * 1.5f, 2.2f, 7.4f, 0.8f, 0.8f, belly);
            float puff = (t * 0.6f) % 1f;
            if (puff < 0.45f) eyes.gem(0, -1.0f, -4.6f - puff * 5, 0.3f + puff, 0.3f + puff, wag > 0 ? 0xF0FF9A2E : 0xF0FFD84A);
        }
    }
}
