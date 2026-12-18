package com.novarion.app.nv;

/**
 * NovarioN 1.08 (vc45) task 6: pure loop math for the 3 live themes (no Android types -> VM-testable).
 * Every motion is a function of u = t / T (0..1). Positions use frac(x0 + k*u) with INTEGER k and angles/phases use
 * 2*pi*(m*u) with INTEGER m, so state(u = 1) == state(u = 0) exactly: the loop has no visible restart.
 * Wrap points of frac() always land outside the visible area (ranges are extended by a margin), so no particle pops.
 * Coordinates are normalised: x 0..1 = screen width, y 0..1 = screen height.
 */
public final class Nv145ThMath {
    private Nv145ThMath() {}

    public static final int K_ALAM = 1, K_SPACE = 2, K_AURORA = 3;
    /** Loop periods in seconds. */
    public static final float T_ALAM = 12f, T_SPACE = 24f, T_AURORA = 20f;
    public static final double TAU = Math.PI * 2.0;

    public static final int N_LEAF = 22, N_GRASS = 70, N_STAR = 120, N_AST = 5, N_AUR = 3, N_FLY = 10;

    public static float period(int kind) { return kind == K_ALAM ? T_ALAM : kind == K_SPACE ? T_SPACE : T_AURORA; }

    public static double frac(double x) { return x - Math.floor(x); }

    /** Deterministic pseudo random 0..1 for (index, salt). */
    public static double rnd(int i, int salt) {
        long h = (i * 0x9E3779B97F4A7C15L) ^ (salt * 0xC2B2AE3D27D4EB4FL) ^ 0x165667B19E3779F9L;
        h ^= (h >>> 33); h *= 0xFF51AFD7ED558CCDL; h ^= (h >>> 33); h *= 0xC4CEB9FE1A85EC53L; h ^= (h >>> 33);
        return ((h >>> 11) & ((1L << 53) - 1)) / (double) (1L << 53);
    }

    static int irange(int i, int salt, int lo, int hi) { return lo + (int) Math.floor(rnd(i, salt) * (hi - lo + 1) - 1e-12); }

    /** u for a time in ms (wraps every period). */
    public static double u(long ms, int kind) {
        double T = period(kind) * 1000.0;
        return frac(ms / T);
    }

    // ------------------------------------------------------------------ Alam
    /** Leaf: out = {x, y, angle(rad), size(0..1), flip(-1..1), hueIdx}. Falls 1 screen per loop (y range -0.12..1.12). */
    public static void leaf(int i, double u, double shift, double[] out) {
        double x0 = rnd(i, 1), y0 = rnd(i, 2);
        int kx = irange(i, 3, 0, 1);          // 0 or 1 sideways wraps per loop
        int ks = irange(i, 4, 1, 3);          // sway frequency
        int kr = irange(i, 5, 1, 2) * (rnd(i, 6) < 0.5 ? -1 : 1);
        double ph = rnd(i, 7) * TAU;
        double sway = 0.05 * Math.sin(TAU * ks * u + ph);
        out[0] = -0.12 + 1.24 * frac(x0 + kx * u + shift) + sway;
        out[1] = -0.12 + 1.24 * frac(y0 + u);
        out[2] = rnd(i, 8) * TAU + TAU * kr * u + 0.6 * Math.sin(TAU * ks * u + ph);
        out[3] = 0.55 + 0.45 * rnd(i, 9);
        out[4] = Math.cos(TAU * irange(i, 10, 1, 2) * u + ph);   // 3D flutter (x scale)
        out[5] = irange(i, 11, 0, 3);
    }

    /** Grass blade: out = {x, height, bend}. bend = sway angle in rad, periodic. */
    public static void grass(int j, double u, double shift, double[] out) {
        double x = frac((j + rnd(j, 21) * 0.8) / N_GRASS + shift * 0.5);
        int m = irange(j, 22, 1, 2);
        double ph = rnd(j, 23) * TAU;
        // travelling gust: phase moves with x so the wind visibly rolls across the meadow (still integer in u)
        double gust = Math.sin(TAU * (u - x * 0.9)) * 0.5 + 0.5;
        out[0] = x;
        out[1] = 0.10 + 0.12 * rnd(j, 24);
        out[2] = 0.10 * Math.sin(TAU * m * u + ph) + 0.22 * gust * gust;
    }

    /** Firefly/pollen glow: out = {x, y, alpha}. */
    public static void fly(int i, double u, double shift, double[] out) {
        int kx = irange(i, 31, 1, 2), ky = irange(i, 32, 1, 3);
        double ph = rnd(i, 33) * TAU;
        out[0] = frac(rnd(i, 34) + 0.06 * Math.sin(TAU * kx * u + ph) + shift);
        out[1] = 0.55 + 0.30 * rnd(i, 35) + 0.04 * Math.sin(TAU * ky * u + ph * 1.3);
        double a = Math.sin(TAU * irange(i, 36, 1, 3) * u + ph);
        out[2] = Math.max(0, a);
    }

    // ------------------------------------------------------------------ Bintang-bintang & Asteroid
    /** Star: out = {x, y, alpha 0..1, size 0..1}. */
    public static void star(int i, double u, double shift, double[] out) {
        out[0] = frac(rnd(i, 41) + shift * (0.3 + 0.7 * rnd(i, 45)));
        out[1] = rnd(i, 42);
        double base = 0.35 + 0.45 * rnd(i, 43);
        int m = irange(i, 44, 1, 4);
        double tw = Math.sin(TAU * m * u + rnd(i, 46) * TAU);
        out[2] = clamp01(base + 0.40 * tw * (rnd(i, 47) < 0.6 ? 1 : 0.35));
        out[3] = rnd(i, 48);
    }

    /** Asteroid: out = {x, y, angle, size}. Crosses once per loop along a shallow diagonal; x range -0.3..1.3. */
    public static void asteroid(int i, double u, double shift, double[] out) {
        double x0 = (i + 0.35 * rnd(i, 51)) / N_AST;   // phases spread evenly -> asteroids never bunch up
        int dir = (i % 2 == 0) ? 1 : -1;
        double p = frac(x0 + dir * u);
        double x = -0.3 + 1.6 * p;
        out[0] = x + shift * 0.15;
        out[1] = 0.12 + 0.70 * rnd(i, 52) + (x - 0.5) * 0.18 * (rnd(i, 53) - 0.5);
        out[2] = rnd(i, 54) * TAU + TAU * irange(i, 55, 1, 2) * (rnd(i, 56) < 0.5 ? -1 : 1) * u;
        out[3] = 0.4 + 0.6 * rnd(i, 57);
    }

    /** Shooting star: out = {x, y, alpha}. One streak per loop at a seeded moment; alpha 0 at both ends (no pop). */
    public static void meteor2(int i, double u, double[] out) {
        double start = rnd(i, 61), len = 0.06;      // visible for 6 % of the loop
        double d = frac(u - start);                  // 0 at start, periodic
        if (d > len) { out[2] = 0; out[0] = -1; out[1] = -1; return; }
        double k = d / len;                          // 0..1
        double x0 = 0.15 + 0.7 * rnd(i, 62), y0 = 0.05 + 0.35 * rnd(i, 63);
        out[0] = x0 + 0.30 * k;
        out[1] = y0 + 0.16 * k;
        out[2] = Math.sin(Math.PI * k);              // 0 at both ends -> no pop
    }

    // ------------------------------------------------------------------ Aurora
    /** Curtain r top edge (normalised y) at screen x. */
    public static double auroraTop(int r, double x, double u, double shift) {
        double xs = x + shift * 0.4;
        double base = 0.16 + 0.10 * r;
        int n1 = 1 + (r % 2), n2 = 1;
        return base
                + 0.050 * Math.sin(TAU * (1.3 * xs + n1 * u) + r * 1.7)
                + 0.016 * Math.sin(TAU * (2.1 * xs - n2 * u) + r * 0.9)
                + 0.005 * Math.sin(TAU * (5.0 * xs + 2 * u) + r * 2.3);
    }

    /** Curtain r brightness 0..1 at x (flowing folds). */
    public static double auroraInt(int r, double x, double u, double shift) {
        double xs = x + shift * 0.4;
        int n = 1 + r;
        double a = 0.5 + 0.5 * Math.sin(TAU * (2.2 * xs - n * u) + r * 2.1);
        double b = 0.5 + 0.5 * Math.sin(TAU * (5.3 * xs + u) + r);
        double env = Math.sin(Math.PI * clamp01(x)) * 0.6 + 0.4;
        return clamp01((0.25 + 0.75 * a * (0.55 + 0.45 * b)) * env);
    }

    /** Curtain r ray length (normalised). */
    public static double auroraLen(int r, double x, double u, double shift) {
        double xs = x + shift * 0.4;
        return 0.18 + 0.04 * r + 0.04 * Math.sin(TAU * (2.5 * xs + (r + 1) * u) + r * 0.7);
    }

    /** Green (0) .. violet (1) mix for curtain r at x. */
    public static double auroraHue(int r, double x, double u, double shift) {
        double xs = x + shift * 0.4;
        return clamp01(0.5 + 0.5 * Math.sin(TAU * (0.8 * xs + u) + r * 1.4) * (r == 0 ? 0.5 : 1.0));
    }

    public static double clamp01(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

    /** Generic sampler used by the VM test: the full visual state of particle i of a kind at u (flattened). */
    public static double[] state(int kind, int i, double u, double shift) {
        double[] o = new double[6];
        if (kind == K_ALAM) {
            int which = i % 3;
            if (which == 0) leaf(i / 3, u, shift, o);
            else if (which == 1) grass(i / 3, u, shift, o);
            else fly(i / 3, u, shift, o);
        } else if (kind == K_SPACE) {
            int which = i % 3;
            if (which == 0) star(i / 3, u, shift, o);
            else if (which == 1) asteroid(i / 3, u, shift, o);
            else meteor2(i / 3, u, o);
        } else {
            int r = i % N_AUR;
            double x = (i / N_AUR) / 40.0;
            o[0] = auroraTop(r, x, u, shift); o[1] = auroraInt(r, x, u, shift);
            o[2] = auroraLen(r, x, u, shift); o[3] = auroraHue(r, x, u, shift);
        }
        return o;
    }
}
