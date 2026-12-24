package com.custommusic.games;

import java.util.ArrayList;
import java.util.List;

/** "Grow on bounce": every hit against the wall makes the ball bigger until the arena is full. */
public final class GrowthGame extends Game {
    public static final float ARENA = 126f;
    public static final float GOAL = 0.75f;
    private static final float GRAVITY = 320f, MIN_SPEED = 130f;

    public static final class Ball {
        public float x, y, vx, vy, r = 5f;
        public int color;
        float wait;
    }

    public final boolean square;
    public boolean gravity = true, collisions = true;
    public int growth = 2;
    public int hits;
    public final List<Ball> balls = new ArrayList<>();
    private float soundWait;

    public GrowthGame(boolean square, long seed) {
        super(seed);
        this.square = square;
        addBall();
    }

    public void addBall() {
        if (balls.size() >= 6 || finished) return;
        Ball b = new Ball();
        double a = random.nextDouble() * Math.PI * 2;
        b.x = (random.nextFloat() - 0.5f) * 60;
        b.y = (random.nextFloat() - 0.5f) * 60;
        b.vx = (float) Math.cos(a) * 170;
        b.vy = (float) Math.sin(a) * 170;
        b.color = PALETTE[(balls.size() * 2 + 4) % PALETTE.length];
        balls.add(b);
    }

    /** Share of the arena covered by balls, 0..1. */
    public float fill() {
        float area = 0;
        for (Ball b : balls) area += (float) Math.PI * b.r * b.r;
        float total = square ? 4 * ARENA * ARENA : (float) Math.PI * ARENA * ARENA;
        return Math.min(1f, area / total);
    }

    public float biggest() {
        float m = 0;
        for (Ball b : balls) m = Math.max(m, b.r);
        return m;
    }

    @Override
    protected void step(float dt) {
        soundWait -= dt;
        if (finished) return;
        int sub = 4;
        float h = dt / sub;
        for (int s = 0; s < sub; s++) {
            for (Ball b : balls) {
                if (gravity) b.vy += GRAVITY * h;
                b.wait -= h;
                b.x += b.vx * h;
                b.y += b.vy * h;
            }
            if (collisions) collideBalls();
            for (Ball b : balls) walls(b);
        }
        if (fill() >= GOAL) {
            finished = true;
            confetti();
            sounds.add(new Sound("entity.player.levelup", 1f, 0.8f));
        }
    }

    private void walls(Ball b) {
        float limit = Math.max(0, ARENA - b.r);
        boolean hit = false;
        if (square) {
            if (Math.abs(b.x) > limit) {
                hit |= b.vx * b.x > 0;
                if (b.vx * b.x > 0) b.vx = -b.vx;
                b.x = Math.signum(b.x) * limit;
            }
            if (Math.abs(b.y) > limit) {
                hit |= b.vy * b.y > 0;
                if (b.vy * b.y > 0) b.vy = -b.vy;
                b.y = Math.signum(b.y) * limit;
            }
        } else {
            float d = (float) Math.hypot(b.x, b.y);
            if (d > limit && d > 0.001f) {
                float nx = b.x / d, ny = b.y / d, out = b.vx * nx + b.vy * ny;
                b.x = nx * limit;
                b.y = ny * limit;
                if (out > 0) {
                    b.vx -= 2 * out * nx;
                    b.vy -= 2 * out * ny;
                    hit = true;
                }
            }
        }
        if (!hit) return;
        float v = (float) Math.hypot(b.vx, b.vy);
        float turn = (random.nextFloat() - 0.5f) * 0.3f;
        float cos = (float) Math.cos(turn), sin = (float) Math.sin(turn);
        float vx = b.vx * cos - b.vy * sin, vy = b.vx * sin + b.vy * cos;
        float target = Math.max(MIN_SPEED, Math.min(300, v));
        if (v > 0.001f) {
            b.vx = vx / v * target;
            b.vy = vy / v * target;
        }
        if (b.wait > 0) return;
        b.wait = 0.08f;
        hits++;
        b.r = Math.min(ARENA, b.r + growth);
        if (soundWait <= 0) {
            // The bigger the ball, the lower and heavier the note.
            float pitch = 2f - 1.5f * Math.min(1f, b.r / ARENA);
            sounds.add(new Sound("block.note_block.harp", pitch, 0.5f));
            soundWait = 0.05f;
        }
        burst(b.x + b.x / (Math.abs(b.x) + 1) * b.r, b.y + b.y / (Math.abs(b.y) + 1) * b.r, b.color, 3, 40);
    }

    private void collideBalls() {
        for (int i = 0; i < balls.size(); i++) {
            for (int j = i + 1; j < balls.size(); j++) {
                Ball a = balls.get(i), b = balls.get(j);
                float dx = b.x - a.x, dy = b.y - a.y;
                float d = (float) Math.hypot(dx, dy), min = a.r + b.r;
                if (d >= min || d < 0.001f) continue;
                float nx = dx / d, ny = dy / d;
                float ma = a.r * a.r, mb = b.r * b.r;
                float push = min - d;
                a.x -= nx * push * mb / (ma + mb);
                a.y -= ny * push * mb / (ma + mb);
                b.x += nx * push * ma / (ma + mb);
                b.y += ny * push * ma / (ma + mb);
                float rel = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny;
                if (rel >= 0) continue;
                float imp = -2 * rel / (1 / ma + 1 / mb);
                a.vx -= imp / ma * nx;
                a.vy -= imp / ma * ny;
                b.vx += imp / mb * nx;
                b.vy += imp / mb * ny;
            }
        }
    }
}
