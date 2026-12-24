package com.custommusic.audio;

/** Real-time spectrum analysis of the track that is currently playing. */
public final class Visualizer {
    public static final int BANDS = 32;
    private static final int N = 1024;

    private static final float[] bands = new float[BANDS];
    private static final float[] target = new float[BANDS];
    private static final double[] re = new double[N];
    private static final double[] im = new double[N];
    private static final double[] window = new double[N];
    private static float beat;
    private static float bassAvg;
    private static long lastNs = System.nanoTime();
    private static long lastBeatNs;

    static {
        for (int i = 0; i < N; i++) window[i] = 0.5 - 0.5 * Math.cos(2 * Math.PI * i / (N - 1));
    }

    private Visualizer() {}

    public static float band(int i) { return bands[Math.max(0, Math.min(BANDS - 1, i))]; }

    /** Average of bands [from, to). */
    public static float range(int from, int to) {
        float s = 0;
        for (int i = from; i < to; i++) s += bands[i];
        return s / Math.max(1, to - from);
    }

    /** 1.0 right after a beat, fading to 0. */
    public static float beat() { return beat; }

    /** Call once per rendered frame (it is cheap to call several times). */
    public static synchronized void update() {
        long now = System.nanoTime();
        float dt = (now - lastNs) / 1e9f;
        // eco mode: analyse 30 times a second instead of every frame
        if (dt < (com.custommusic.config.ModConfig.get().ecoMode ? 0.033f : 0.008f)) return;
        lastNs = now;
        dt = Math.min(dt, 0.1f);

        short[] pcm = MusicManager.getPcm();
        int rate = MusicManager.getSampleRate();
        boolean live = MusicManager.isPlaying() && pcm != null && pcm.length > N && rate > 0;

        java.util.Arrays.fill(target, 0f);
        if (live) {
            long pos = MusicManager.getSmoothPositionUs();
            int start = (int) (pos * rate / 1_000_000L) - N / 2;
            start = Math.max(0, Math.min(pcm.length - N, start));
            for (int i = 0; i < N; i++) {
                re[i] = pcm[start + i] / 32768.0 * window[i];
                im[i] = 0;
            }
            fft();
            double fMin = 40, fMax = Math.min(16000, rate / 2.0 - 1);
            for (int b = 0; b < BANDS; b++) {
                double f0 = fMin * Math.pow(fMax / fMin, b / (double) BANDS);
                double f1 = fMin * Math.pow(fMax / fMin, (b + 1) / (double) BANDS);
                int lo = (int) Math.floor(f0 * N / rate);
                int hi = Math.max(lo + 1, (int) Math.ceil(f1 * N / rate));
                hi = Math.min(hi, N / 2);
                lo = Math.min(lo, hi - 1);
                double sum = 0;
                for (int k = lo; k < hi; k++) sum += Math.hypot(re[k], im[k]);
                double mag = sum / (hi - lo) / N;
                double db = 20 * Math.log10(mag + 1e-9);
                // light tilt so highs are not always flat
                double v = (db + 78 + b * 0.35) / 55.0;
                target[b] = (float) Math.max(0, Math.min(1, v));
            }
        }

        for (int b = 0; b < BANDS; b++) {
            if (target[b] > bands[b]) bands[b] += (target[b] - bands[b]) * Math.min(1f, dt * 22f);
            else bands[b] = Math.max(target[b], bands[b] - dt * 1.6f);
        }

        float bass = range(0, 5);
        bassAvg += (bass - bassAvg) * Math.min(1f, dt * 2f);
        if (live && bass > bassAvg + 0.07f && bass > 0.3f && now - lastBeatNs > 150_000_000L) {
            beat = 1f;
            lastBeatNs = now;
        } else {
            beat = Math.max(0f, beat - dt * 3.5f);
        }
    }

    private static void fft() {
        int n = N;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) j ^= bit;
            j ^= bit;
            if (i < j) {
                double t = re[i]; re[i] = re[j]; re[j] = t;
                t = im[i]; im[i] = im[j]; im[j] = t;
            }
        }
        for (int len = 2; len <= n; len <<= 1) {
            double ang = -2 * Math.PI / len;
            double wr = Math.cos(ang), wi = Math.sin(ang);
            for (int i = 0; i < n; i += len) {
                double cr = 1, ci = 0;
                for (int k = 0; k < len / 2; k++) {
                    int a = i + k, b = i + k + len / 2;
                    double xr = re[b] * cr - im[b] * ci;
                    double xi = re[b] * ci + im[b] * cr;
                    re[b] = re[a] - xr; im[b] = im[a] - xi;
                    re[a] += xr; im[a] += xi;
                    double ncr = cr * wr - ci * wi;
                    ci = cr * wi + ci * wr;
                    cr = ncr;
                }
            }
        }
    }
}
