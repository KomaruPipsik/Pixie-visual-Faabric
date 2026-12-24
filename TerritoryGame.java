package com.custommusic.games;

import java.util.ArrayList;
import java.util.List;

/** "Field battle": balls of 2 or 4 teams repaint enemy cells, one cell per hit. */
public final class TerritoryGame extends Game {
    public static final float SIDE = 260f;
    public static final int WALL = -1;
    public static final float TIME_LIMIT = 150f;
    private static final float SPEED = 120f;

    public static final class Ball {
        public float x, y, vx, vy, boost;
        public int team;
    }

    public final int n, teams;
    public final float cell;
    public final int[][] owner;
    public final boolean[][] gold;
    public final List<Ball> balls = new ArrayList<>();
    public int speed = 1;
    public int winner = -1;
    private float soundWait, goldWait = 4f;

    public TerritoryGame(int n, int teams, int perTeam, long seed) {
        super(seed);
        this.n = n;
        this.teams = teams == 4 ? 4 : 2;
        this.cell = SIDE / n;
        owner = new int[n][n];
        gold = new boolean[n][n];
        for (int x = 0; x < n; x++) {
            for (int y = 0; y < n; y++) {
                owner[x][y] = this.teams == 2 ? (x < n / 2 ? 0 : 1) : (x < n / 2 ? 0 : 1) + (y < n / 2 ? 0 : 2);
            }
        }
        // A few static obstacles, mirrored so no team gets a worse map.
        for (int i = 0; i < n / 6; i++) {
            int x = 1 + random.nextInt(n / 2 - 2), y = 1 + random.nextInt(n / 2 - 2);
            owner[x][y] = WALL;
            owner[n - 1 - x][y] = WALL;
            owner[x][n - 1 - y] = WALL;
            owner[n - 1 - x][n - 1 - y] = WALL;
        }
        for (int t = 0; t < this.teams; t++) {
            for (int i = 0; i < Math.max(1, Math.min(4, perTeam)); i++) spawn(t);
        }
    }

    private void spawn(int team) {
        Ball b = new Ball();
        b.team = team;
        for (int tries = 0; tries < 500; tries++) {
            int x = random.nextInt(n), y = random.nextInt(n);
            if (owner[x][y] != team) continue;
            b.x = (x + 0.5f) * cell;
            b.y = (y + 0.5f) * cell;
            break;
        }
        double a = Math.PI / 4 + random.nextInt(4) * Math.PI / 2 + (random.nextDouble() - 0.5) * 0.5;
        b.vx = (float) Math.cos(a) * SPEED;
        b.vy = (float) Math.sin(a) * SPEED;
        balls.add(b);
    }

    public int cells(int team) {
        int c = 0;
        for (int[] col : owner) for (int v : col) if (v == team) c++;
        return c;
    }

    public float percent(int team) {
        int total = 0;
        for (int[] col : owner) for (int v : col) if (v != WALL) total++;
        return total == 0 ? 0 : 100f * cells(team) / total;
    }

    public float radius() { return cell * 0.32f; }

    @Override
    protected void step(float dt) {
        if (finished) return;
        soundWait -= dt;
        goldWait -= dt;
        if (goldWait <= 0) {
            goldWait = 6f + random.nextFloat() * 5f;
            int x = random.nextInt(n), y = random.nextInt(n);
            if (owner[x][y] != WALL) gold[x][y] = true;
        }
        float total = dt * speed;
        int sub = Math.max(1, (int) Math.ceil(total * SPEED * 1.7f / (cell * 0.25f)));
        for (int s = 0; s < sub; s++) {
            for (Ball b : balls) move(b, total / sub);
        }
        balls.removeIf(b -> cells(b.team) == 0);

        for (int t = 0; t < teams; t++) if (percent(t) >= 99.999f) win(t);
        if (!finished && time >= TIME_LIMIT) {
            int lead = 0;
            for (int t = 1; t < teams; t++) if (cells(t) > cells(lead)) lead = t;
            win(lead);
        }
    }

    private void win(int team) {
        if (finished) return;
        finished = true;
        winner = team;
        confetti();
        sounds.add(new Sound("entity.player.levelup", 1f, 0.8f));
    }

    private void move(Ball b, float h) {
        b.boost = Math.max(0, b.boost - h);
        float k = b.boost > 0 ? 1.7f : 1f;
        axis(b, b.vx * k * h, true);
        axis(b, b.vy * k * h, false);
    }

    private void axis(Ball b, float d, boolean horizontal) {
        float r = radius();
        float pos = (horizontal ? b.x : b.y) + d;
        float edge = pos + Math.signum(d) * r;
        boolean blocked = edge < 0 || edge >= SIDE;
        if (!blocked) {
            int cx = (int) ((horizontal ? edge : b.x) / cell), cy = (int) ((horizontal ? b.y : edge) / cell);
            cx = Math.max(0, Math.min(n - 1, cx));
            cy = Math.max(0, Math.min(n - 1, cy));
            int o = owner[cx][cy];
            if (o != b.team) {
                blocked = true;
                if (o != WALL) paint(b, cx, cy); // strictly one cell per contact
            }
        }
        if (!blocked) {
            if (horizontal) b.x = pos;
            else b.y = pos;
            return;
        }
        if (horizontal) b.vx = -b.vx;
        else b.vy = -b.vy;
        float turn = (random.nextFloat() - 0.5f) * 0.18f;
        float cos = (float) Math.cos(turn), sin = (float) Math.sin(turn);
        float vx = b.vx * cos - b.vy * sin, vy = b.vx * sin + b.vy * cos;
        // Keep the flight away from perfectly flat or upright lines.
        double a = Math.atan2(vy, vx);
        double q = Math.abs(a % (Math.PI / 2));
        if (q < 0.25 || q > Math.PI / 2 - 0.25) a = Math.floor(a / (Math.PI / 2)) * (Math.PI / 2) + Math.PI / 4;
        b.vx = (float) Math.cos(a) * SPEED;
        b.vy = (float) Math.sin(a) * SPEED;
    }

    private void paint(Ball b, int x, int y) {
        owner[x][y] = b.team;
        if (gold[x][y]) {
            gold[x][y] = false;
            b.boost = 4f;
            sounds.add(new Sound("entity.experience_orb.pickup", 1.3f, 0.6f));
        } else if (soundWait <= 0) {
            sounds.add(new Sound("block.note_block.hat", 0.8f + b.team * 0.2f, 0.2f));
            soundWait = 0.08f;
        }
    }
}
