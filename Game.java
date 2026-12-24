package com.custommusic.games;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Shared parts of the mini games. Pure logic, coordinates relative to the centre of a square field. */
public abstract class Game {
    /** Half of the field size. */
    public static final float HALF = 134f;

    public static final class Spark {
        public float x, y, vx, vy, life;
        public int color;
    }

    /** A sound the screen should play: note block instrument and pitch. */
    public record Sound(String id, float pitch, float volume) {}

    public final List<Spark> sparks = new ArrayList<>();
    public final List<Sound> sounds = new ArrayList<>();
    protected final Random random;
    public float shake;
    public float flash;
    public float time;
    public boolean finished;

    protected Game(long seed) { random = new Random(seed); }

    public static final int[] PALETTE = {0xFFFF5E87, 0xFFFFB347, 0xFFFFE14D, 0xFF5CFF6A, 0xFF4DE8FF, 0xFF8A7BFF};

    public void update(float dt) {
        dt = Math.min(0.05f, Math.max(0f, dt));
        if (!finished) time += dt;
        shake = Math.max(0, shake - dt * 14f);
        flash = Math.max(0, flash - dt * 2f);
        for (int i = sparks.size() - 1; i >= 0; i--) {
            Spark s = sparks.get(i);
            s.life -= dt;
            s.x += s.vx * dt;
            s.y += s.vy * dt;
            s.vy += 160 * dt;
            if (s.life <= 0) sparks.remove(i);
        }
        step(dt);
    }

    protected abstract void step(float dt);

    protected void burst(float x, float y, int color, int n, float speed) {
        for (int i = 0; i < n && sparks.size() < 320; i++) {
            Spark s = new Spark();
            double a = random.nextDouble() * Math.PI * 2;
            float v = speed * (0.3f + random.nextFloat());
            s.x = x;
            s.y = y;
            s.vx = (float) Math.cos(a) * v;
            s.vy = (float) Math.sin(a) * v - speed * 0.3f;
            s.life = 0.4f + random.nextFloat() * 0.7f;
            s.color = color;
            sparks.add(s);
        }
    }

    protected void confetti() {
        for (int i = 0; i < 26; i++) {
            burst((random.nextFloat() - 0.5f) * HALF * 1.6f, (random.nextFloat() - 0.7f) * HALF,
                    PALETTE[i % PALETTE.length], 8, 90);
        }
        flash = 1f;
    }
}
