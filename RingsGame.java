package com.custommusic.games;

import java.util.ArrayList;
import java.util.List;

/** "Escape the rings": balls bounce inside rotating rings and break them through the hole. */
public final class RingsGame extends Game {
    public static final float INNER = 20f, OUTER = 126f;
    private static final float GRAVITY = 260f, MIN_SPEED = 110f, MAX_SPEED = 260f;
    /** Semitones of the three scales. */
    private static final int[][] SCALES = {{0, 2, 4, 7, 9}, {0, 2, 3, 5, 7, 8, 10}, {0, 2, 4, 5, 7, 9, 11}};

    public static final class Ball {
        public float x, y, vx, vy;
        public int color;
        public final float[] trail = new float[24];
        public boolean gone;
        float trailClock;
    }

    public final int count;
    public final float ballRadius;
    public int scale;
    public int first; // innermost ring that is still whole
    public int combo, bestCombo, breaks;
    public final List<Ball> balls = new ArrayList<>();
    private final float[] angle, speed;
    private float sinceBreak, soundWait;

    public RingsGame(int rings, int scale, long seed) {
        super(seed);
        this.count = Math.max(8, Math.min(24, rings));
        this.scale = scale;
        this.ballRadius = count > 18 ? 2f : 2.6f;
        angle = new float[count];
        speed = new float[count];
        for (int i = 0; i < count; i++) {
            angle[i] = random.nextFloat() * 6.283f;
            speed[i] = (i % 2 == 0 ? 1 : -1) * (0.3f + random.nextFloat() * 0.9f);
        }
        addBall();
    }

    public void addBall() {
        if (balls.size() >= 12 || finished) return;
        Ball b = new Ball();
        double a = random.nextDouble() * Math.PI * 2;
        b.vx = (float) Math.cos(a) * MIN_SPEED;
        b.vy = (float) Math.sin(a) * MIN_SPEED;
        b.color = PALETTE[balls.size() % PALETTE.length];
        for (int i = 0; i < b.trail.length; i += 2) {
            b.trail[i] = b.x;
            b.trail[i + 1] = b.y;
        }
        balls.add(b);
    }

    public float radius(int ring) { return INNER + ring * (OUTER - INNER) / (count - 1); }

    public float ringAngle(int ring) { return angle[ring]; }

    /** Angular width of the hole; inner rings need a wider one. */
    public float gap(int ring) { return Math.max(0.55f, ballRadius * 6f / radius(ring)); }

    public boolean inGap(int ring, float x, float y) {
        double d = Math.atan2(y, x) - angle[ring];
        d = Math.atan2(Math.sin(d), Math.cos(d));
        return Math.abs(d) < gap(ring) / 2;
    }

    public int ringColor(int ring) { return PALETTE[ring % PALETTE.length]; }

    @Override
    protected void step(float dt) {
        for (int i = 0; i < count; i++) angle[i] = (angle[i] + speed[i] * dt) % 6.2832f;
        sinceBreak += dt;
        soundWait -= dt;
        if (sinceBreak > 6f) combo = 0;

        int sub = 4;
        float h = dt / sub;
        for (Ball b : balls) {
            if (b.gone) continue;
            for (int s = 0; s < sub; s++) {
                b.vy += GRAVITY * h;
                b.x += b.vx * h;
                b.y += b.vy * h;
                if (first < count) collide(b);
            }
            b.trailClock += dt;
            if (b.trailClock >= 0.016f) {
                b.trailClock = 0;
                System.arraycopy(b.trail, 0, b.trail, 2, b.trail.length - 2);
                b.trail[0] = b.x;
                b.trail[1] = b.y;
            }
            if (first >= count && (Math.abs(b.x) > HALF || Math.abs(b.y) > HALF)) b.gone = true;
        }
        if (!finished && first >= count && balls.stream().allMatch(b -> b.gone)) {
            finished = true;
            confetti();
            sounds.add(new Sound("entity.player.levelup", 1f, 0.8f));
        }
    }

    private void collide(Ball b) {
        float dist = (float) Math.hypot(b.x, b.y);
        float limit = radius(first) - ballRadius;
        if (dist < limit || dist < 0.001f) return;
        float nx = b.x / dist, ny = b.y / dist;
        float out = b.vx * nx + b.vy * ny;
        if (inGap(first, b.x, b.y) && out > 0) {
            breakRing();
            return;
        }
        b.x = nx * limit;
        b.y = ny * limit;
        if (out <= 0) return;
        b.vx -= 2 * out * nx;
        b.vy -= 2 * out * ny;
        // A small random turn so the ball never gets stuck in a loop.
        float turn = (random.nextFloat() - 0.5f) * 0.35f;
        float cos = (float) Math.cos(turn), sin = (float) Math.sin(turn);
        float vx = b.vx * cos - b.vy * sin, vy = b.vx * sin + b.vy * cos;
        float v = (float) Math.hypot(vx, vy);
        float target = Math.max(MIN_SPEED + random.nextFloat() * 70f, Math.min(MAX_SPEED, v));
        b.vx = vx / v * target;
        b.vy = vy / v * target;
        if (soundWait <= 0) {
            sounds.add(new Sound("block.note_block.hat", 1.4f, 0.15f));
            soundWait = 0.07f;
        }
    }

    private void breakRing() {
        float r = radius(first);
        int color = ringColor(first);
        for (int i = 0; i < 36; i++) {
            double a = i * Math.PI * 2 / 36;
            burst((float) Math.cos(a) * r, (float) Math.sin(a) * r, color, 2, 45);
        }
        first++;
        breaks++;
        combo = sinceBreak <= 6f ? combo + 1 : 1;
        bestCombo = Math.max(bestCombo, combo);
        sinceBreak = 0;
        shake = 3f;
        sounds.add(new Sound("block.note_block.bell", pitch(scale, combo - 1), 0.6f));
    }

    /** n-th step of the scale as a playback pitch, two octaves and then over again. */
    public static float pitch(int scale, int n) {
        int[] s = SCALES[Math.floorMod(scale, SCALES.length)];
        int i = Math.floorMod(n, s.length * 2);
        int semi = s[i % s.length] + 12 * (i / s.length);
        return (float) Math.pow(2, (semi - 12) / 12.0);
    }
}
