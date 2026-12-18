package com.novarion.app.nv;

/**
 * NovarioN 1.12 vc49 task 13 (worker mix): Smart AutoMix — pure maths, no Android (unit-tested in qa149/mix).
 *  - Feat: streaming feature extractor (decimate to ~11-12 kHz, low band < 150 Hz, vocal band 300–3400 Hz on mid and side)
 *    -> one feature slot every 20 ms: energy all / low / vocal-mid / vocal-side.
 *  - Track: per-song slot arrays (absolute media slot index = ms / 20).
 *  - analyse(): BPM (onset autocorrelation 70–180 BPM, log-normal prior around 120), beat grid (phase + refined period),
 *    downbeat (strongest low band of the 4 beat phases), energy curve, vocal-activity estimate (centre-panned vocal band
 *    with syllabic modulation, adaptive threshold — an ESTIMATE), intro start, outro (last vocal, fade start, last sound).
 *  - plan(): transition start in the outgoing song, overlap in beats (16 if tempi match, else 8; 3–12 s), entry point in the
 *    incoming song (its first downbeat at/before the intro), curve by character, never fades out over the outgoing vocals.
 *  - gains() / alignDelta() / tailDrop(): ramp curves, beat-phase correction, online outro detection on first play.
 */
final class Nv149MixPure {
    private Nv149MixPure() {}

    static final int SLOT_MS = 20;
    static final int C_ORIG = 0, C_EQ = 1, C_FAST_IN = 2, C_SMOOTH = 3;

    // =================================================================== streaming features
    static final class Bq {
        double b0, b1, b2, a1, a2, z1, z2;
        float run(float x) {
            double y = b0 * x + z1;
            z1 = b1 * x - a1 * y + z2;
            z2 = b2 * x - a2 * y;
            return (float) y;
        }
        static Bq lp(double fs, double f) { return make(fs, f, true); }
        static Bq hp(double fs, double f) { return make(fs, f, false); }
        static Bq make(double fs, double f, boolean low) {
            double w = 2 * Math.PI * f / fs, cs = Math.cos(w), al = Math.sin(w) / (2 * 0.7071);
            double a0 = 1 + al;
            Bq q = new Bq();
            if (low) { q.b0 = (1 - cs) / 2 / a0; q.b1 = (1 - cs) / a0; q.b2 = q.b0; }
            else { q.b0 = (1 + cs) / 2 / a0; q.b1 = -(1 + cs) / a0; q.b2 = q.b0; }
            q.a1 = -2 * cs / a0; q.a2 = (1 - al) / a0;
            return q;
        }
    }

    interface Sink { void slot(float all, float low, float vm, float vs); }

    static final class Feat {
        final int rate, dec, perSlot;
        final Bq low, vmH, vmL, vsH, vsL;
        float accM, accS; int accN;
        double eAll, eLow, eVm, eVs; int inSlot;
        Feat(int rate) {
            this.rate = rate;
            dec = Math.max(1, Math.round(rate / 12000f));
            perSlot = Math.max(1, rate * SLOT_MS / 1000);
            double fs = rate / (double) dec;
            low = Bq.lp(fs, 150);
            vmH = Bq.hp(fs, 300); vmL = Bq.lp(fs, Math.min(3400, fs * 0.45));
            vsH = Bq.hp(fs, 300); vsL = Bq.lp(fs, Math.min(3400, fs * 0.45));
        }
        /** One input frame (mid = (l+r)/2, side = (l-r)/2, full scale ±1). */
        void add(float mid, float side, Sink out) {
            accM += mid; accS += side;
            if (++accN >= dec) {
                float m = accM / accN, s = accS / accN;
                accM = 0; accS = 0; accN = 0;
                eAll += m * m + s * s;
                float lo = low.run(m);
                eLow += lo * lo;
                float v1 = vmL.run(vmH.run(m)), v2 = vsL.run(vsH.run(s));
                eVm += v1 * v1; eVs += v2 * v2;
            }
            if (++inSlot >= perSlot) {
                double k = Math.max(1, perSlot / dec);
                out.slot((float) (eAll / k), (float) (eLow / k), (float) (eVm / k), (float) (eVs / k));
                eAll = eLow = eVm = eVs = 0; inSlot = 0;
            }
        }
        void resetPartial() { accM = accS = 0; accN = 0; eAll = eLow = eVm = eVs = 0; inSlot = 0; }
    }

    static final class Track {
        final String id; final int n; final long durMs;
        final float[] all, low, vm, vs; final boolean[] has;
        int filled;
        Track(String id, long durMs) {
            this.id = id; this.durMs = durMs;
            n = (int) Math.max(1, Math.min(60 * 60 * 1000L, durMs) / SLOT_MS + 1);
            all = new float[n]; low = new float[n]; vm = new float[n]; vs = new float[n]; has = new boolean[n];
        }
        void put(int i, float a, float l, float m, float s) {
            if (i < 0 || i >= n) return;
            all[i] = a; low[i] = l; vm[i] = m; vs[i] = s;
            if (!has[i]) { has[i] = true; filled++; }
        }
        int lastFilled() { for (int i = n - 1; i >= 0; i--) if (has[i]) return i; return -1; }
    }

    // =================================================================== analysis result
    static final class Result {
        String id;
        long durMs;
        float bpm, conf;            // 0 = unknown
        float beat0Ms, periodMs;    // beat grid: beat0 + k * period
        float down0Ms;              // a downbeat (bar = 4 beats)
        long introMs = -1, firstVocalMs = -1, lastVocalMs = -1, fadeStartMs = -1, lastSoundMs = -1, analysedToMs = -1; // 248
        boolean headOk, tailOk;
        float coverage;
        // 259 model pack: grid source (0 = DSP, 1 = Beat This! small0, 2 = final0)
        // + DSP key (root 0..11, -1 unknown). Old caches without these parse as DSP.
        int modelKind;
        int keyRoot = -1; boolean keyMinor; float keyConf;
        byte[] energy;              // 2 Hz, level dB rel. song ref (+60), 0..255
        byte[] vocal;               // 2 Hz, 0..255 vocal-activity estimate

        int energyAt(long ms) { if (energy == null || energy.length == 0) return 0; int i = (int) Math.min(energy.length - 1, Math.max(0, ms / 500)); return energy[i] & 255; }
        int vocalAt(long ms) { if (vocal == null || vocal.length == 0) return 0; int i = (int) Math.min(vocal.length - 1, Math.max(0, ms / 500)); return vocal[i] & 255; }

        String ser() {
            StringBuilder b = new StringBuilder("v1");
            kv(b, "id", id == null ? "" : id.replace(";", "").replace("=", ""));
            kv(b, "dur", "" + durMs); kv(b, "bpm", "" + bpm); kv(b, "conf", "" + conf);
            kv(b, "b0", "" + beat0Ms); kv(b, "per", "" + periodMs); kv(b, "d0", "" + down0Ms);
            kv(b, "in", "" + introMs); kv(b, "fv", "" + firstVocalMs); kv(b, "lv", "" + lastVocalMs);
            kv(b, "fs", "" + fadeStartMs); kv(b, "ls", "" + lastSoundMs); kv(b, "at2", "" + analysedToMs);
            kv(b, "h", headOk ? "1" : "0"); kv(b, "t", tailOk ? "1" : "0"); kv(b, "cov", "" + coverage);
            kv(b, "mk", "" + modelKind); kv(b, "kr", "" + keyRoot); kv(b, "km", keyMinor ? "1" : "0"); kv(b, "kc", "" + keyConf);
            kv(b, "e", hex(energy)); kv(b, "vo", hex(vocal));
            return b.toString();
        }
        static void kv(StringBuilder b, String k, String v) { b.append(';').append(k).append('=').append(v); }

        static Result de(String s) {
            if (s == null || !s.startsWith("v1")) return null;
            try {
                Result r = new Result();
                for (String p : s.split(";")) {
                    int e = p.indexOf('=');
                    if (e <= 0) continue;
                    String k = p.substring(0, e), v = p.substring(e + 1);
                    if (k.equals("id")) r.id = v;
                    else if (k.equals("dur")) r.durMs = Long.parseLong(v);
                    else if (k.equals("bpm")) r.bpm = Float.parseFloat(v);
                    else if (k.equals("conf")) r.conf = Float.parseFloat(v);
                    else if (k.equals("b0")) r.beat0Ms = Float.parseFloat(v);
                    else if (k.equals("per")) r.periodMs = Float.parseFloat(v);
                    else if (k.equals("d0")) r.down0Ms = Float.parseFloat(v);
                    else if (k.equals("in")) r.introMs = Long.parseLong(v);
                    else if (k.equals("fv")) r.firstVocalMs = Long.parseLong(v);
                    else if (k.equals("lv")) r.lastVocalMs = Long.parseLong(v);
                    else if (k.equals("fs")) r.fadeStartMs = Long.parseLong(v);
                    else if (k.equals("ls")) r.lastSoundMs = Long.parseLong(v);
                    else if (k.equals("at2")) r.analysedToMs = Long.parseLong(v);
                    else if (k.equals("h")) r.headOk = v.equals("1");
                    else if (k.equals("t")) r.tailOk = v.equals("1");
                    else if (k.equals("cov")) r.coverage = Float.parseFloat(v);
                    else if (k.equals("mk")) r.modelKind = Integer.parseInt(v);
                    else if (k.equals("kr")) r.keyRoot = Integer.parseInt(v);
                    else if (k.equals("km")) r.keyMinor = v.equals("1");
                    else if (k.equals("kc")) r.keyConf = Float.parseFloat(v);
                    else if (k.equals("e")) r.energy = unhex(v);
                    else if (k.equals("vo")) r.vocal = unhex(v);
                }
                return r;
            } catch (Throwable t) { return null; }
        }
    }

    static String hex(byte[] b) {
        if (b == null) return "";
        char[] H = "0123456789abcdef".toCharArray();
        StringBuilder s = new StringBuilder(b.length * 2);
        for (byte x : b) { s.append(H[(x >> 4) & 15]).append(H[x & 15]); }
        return s.toString();
    }
    static byte[] unhex(String s) {
        if (s == null || s.length() < 2) return null;
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return b;
    }

    // =================================================================== analysis
    static float pct(float[] v, int cnt, float q) {
        if (cnt <= 0) return 0;
        float[] c = new float[cnt];
        System.arraycopy(v, 0, c, 0, cnt);
        java.util.Arrays.sort(c);
        return c[Math.max(0, Math.min(cnt - 1, (int) (q * (cnt - 1))))];
    }

    static float db(float e) { return (float) (10 * Math.log10(e + 1e-12)); }

    /** Analyse whatever part of the song is in t. durMs = song length. */
    static Result analyse(Track t, long durMs) {
        Result r = new Result();
        r.id = t.id; r.durMs = durMs;
        int n = Math.min(t.n, (int) (durMs / SLOT_MS) + 1);
        if (n < 10 || t.filled < 50) { r.coverage = t.filled / (float) Math.max(1, n); return r; }
        r.coverage = Math.min(1f, t.filled / (float) n);
        int lf = t.lastFilled(); r.analysedToMs = lf < 0 ? -1 : (long) lf * SLOT_MS; // 248: how far analysis really reached
        // levels
        float[] L = new float[n];
        float[] tmp = new float[n]; int cnt = 0;
        for (int i = 0; i < n; i++) if (t.has[i]) { L[i] = db(t.all[i]); tmp[cnt++] = L[i]; }
        float ref = pct(tmp, cnt, 0.9f), med = pct(tmp, cnt, 0.5f);
        float silent = Math.max(ref - 38f, -75f);
        // head / tail coverage
        int head = 0; for (int i = 0; i < Math.min(n, 50); i++) if (t.has[i]) head++;
        int tail = 0; for (int i = Math.max(0, n - 75); i < n - 25 && i >= 0; i++) if (t.has[i]) tail++;
        r.headOk = head >= 40;
        r.tailOk = tail >= 40;
        if (r.headOk) { for (int i = 0; i < n; i++) if (t.has[i] && L[i] > silent) { r.introMs = (long) i * SLOT_MS; break; } }
        int lastIdx = -1;
        for (int i = n - 1; i >= 0; i--) if (t.has[i] && L[i] > silent) { lastIdx = i; break; }
        if (r.tailOk && lastIdx >= 0) r.lastSoundMs = (long) lastIdx * SLOT_MS;
        // onset envelope
        float[] o = new float[n];
        for (int i = 1; i < n; i++) {
            if (!t.has[i] || !t.has[i - 1]) continue;
            float d1 = db(t.low[i]) - db(t.low[i - 1]);
            float d2 = db(t.vm[i] + t.vs[i]) - db(t.vm[i - 1] + t.vs[i - 1]);
            float d3 = L[i] - L[i - 1];
            if (L[i] < silent) continue;
            o[i] = 1.5f * Math.max(0, d1) + Math.max(0, d2) + 0.5f * Math.max(0, d3);
        }
        // remove local mean (±0.5 s) and clip
        float[] oc = new float[n];
        double run = 0; int W = 25;
        for (int i = 0; i < Math.min(n, W); i++) run += o[i];
        for (int i = 0; i < n; i++) {
            int a = i - W, b = i + W;
            if (b < n) run += o[b];
            if (a - 1 >= 0) run -= o[a - 1];
            int span = Math.min(n - 1, b) - Math.max(0, a) + 1;
            oc[i] = Math.max(0f, o[i] - (float) (run / span));
        }
        beats(r, oc, t.low, t.has, n);
        vocals(r, t, L, silent, n);
        // energy curve 2 Hz
        int m = (n + 24) / 25;
        r.energy = new byte[m];
        for (int k = 0; k < m; k++) {
            double s = 0; int c = 0;
            for (int i = k * 25; i < Math.min(n, k * 25 + 25); i++) if (t.has[i]) { s += t.all[i]; c++; }
            float lv = c == 0 ? -99 : db((float) (s / c)) - ref;
            r.energy[k] = (byte) Math.max(0, Math.min(255, Math.round((lv + 60f) * 4f)));
        }
        // fade start (needs tail): latest-starting run, after the last vocal, where the 1 s level stays <= med - 6 dB
        if (r.tailOk && lastIdx > 0) {
            float[] sm = new float[n];
            for (int i = 0; i < n; i++) {
                double s = 0; int c = 0;
                for (int j = Math.max(0, i - 25); j <= Math.min(n - 1, i + 25); j++) if (t.has[j]) { s += t.all[j]; c++; }
                sm[i] = c == 0 ? -99 : db((float) (s / c));
            }
            int lim = Math.max(0, lastIdx - 45000 / SLOT_MS);
            int fs = -1;
            float thr = med - 4f;
            float peakAfter = -999;
            for (int i = lastIdx; i >= lim; i--) {
                if (!t.has[i]) break;
                if (sm[i] > thr) break;
                if (sm[i] + 1.5f < peakAfter) break;   // level was rising towards the end -> not a fade
                peakAfter = Math.max(peakAfter, sm[i]);
                fs = i;
            }
            if (fs > 0 && lastIdx - fs >= 2000 / SLOT_MS) {
                long fms = (long) fs * SLOT_MS;
                if (r.lastVocalMs < 0 || fms > r.lastVocalMs) r.fadeStartMs = fms;
            }
        }
        return r;
    }

    static void beats(Result r, float[] o, float[] low, boolean[] has, int n) {
        int lagMin = 16, lagMax = 44;   // 187..68 BPM at 50 Hz
        if (n < lagMax * 6) return;
        double[] R = new double[lagMax * 2 + 2];
        for (int L = lagMin; L < R.length; L++) {
            double s = 0;
            for (int i = L; i < n; i++) s += o[i] * o[i - L];
            R[L] = s;
        }
        double best = -1; int bl = 0;
        double mean = 0; int mc = 0;
        for (int L = lagMin; L <= lagMax; L++) {
            double bpm = 3000.0 / L;
            double prior = Math.exp(-0.5 * Math.pow(Math.log(bpm / 120.0) / Math.log(2) / 0.9, 2));
            double s = (R[L] + 0.5 * R[Math.min(R.length - 1, 2 * L)]) * prior;
            mean += s; mc++;
            if (s > best) { best = s; bl = L; }
        }
        if (bl == 0 || best <= 0) return;
        mean /= mc;
        // parabolic refinement
        double lag = bl;
        if (bl > lagMin && bl < lagMax) {
            double y0 = R[bl - 1], y1 = R[bl], y2 = R[bl + 1], den = y0 - 2 * y1 + y2;
            if (den < 0) lag = bl + 0.5 * (y0 - y2) / den;
        }
        // joint period / phase search (period ±1.2 %, phase 0.25 slot)
        double bestS = -1, bp = lag, bph = 0;
        for (int k = -60; k <= 60; k++) {
            double P = lag * (1 + k * 0.0002);
            for (double ph = 0; ph < P; ph += 0.25) {
                double s = 0;
                for (double x = ph; x < n - 1; x += P) {
                    int i = (int) x; double f = x - i;
                    s += o[i] * (1 - f) + o[i + 1] * f;
                }
                if (s > bestS) { bestS = s; bp = P; bph = ph; }
            }
        }
        r.periodMs = (float) (bp * SLOT_MS);
        r.bpm = (float) (60000.0 / r.periodMs);
        r.beat0Ms = (float) (bph * SLOT_MS);
        r.conf = (float) Math.max(0, Math.min(1, (best - mean) / (best + 1e-9)));
        // downbeat: strongest low band among the 4 beat phases
        double[] lb = new double[4];
        int b = 0;
        for (double x = bph; x < n; x += bp, b++) {
            int i = (int) Math.round(x);
            if (i < n && has[i]) lb[b & 3] += low[i] + (i + 1 < n ? low[i + 1] : 0);
        }
        int j = 0; for (int k = 1; k < 4; k++) if (lb[k] > lb[j]) j = k;
        r.down0Ms = (float) ((bph + j * bp) * SLOT_MS);
    }

    static void vocals(Result r, Track t, float[] L, float silent, int n) {
        float[] sc = new float[n];
        float[] tmp = new float[n]; int cnt = 0;
        for (int i = 0; i < n; i++) {
            if (!t.has[i] || L[i] < silent + 8) continue;
            float vm = t.vm[i], vs = t.vs[i], all = t.all[i] + 1e-12f;
            float centre = vm / (vm + vs + 1e-12f), share = vm / all;
            sc[i] = centre * share;
        }
        // syllabic modulation: std of vocal-band dB over ±0.3 s
        float[] mod = new float[n];
        for (int i = 0; i < n; i++) {
            if (sc[i] <= 0) continue;
            double s = 0, s2 = 0; int c = 0;
            for (int j = Math.max(0, i - 15); j <= Math.min(n - 1, i + 15); j++) if (t.has[j]) { float d = db(t.vm[j]); s += d; s2 += d * d; c++; }
            if (c > 3) { double m = s / c; mod[i] = (float) Math.sqrt(Math.max(0, s2 / c - m * m)); }
        }
        float[] v = new float[n];
        for (int i = 0; i < n; i++) {
            if (sc[i] <= 0) continue;
            float mf = Math.min(1.5f, Math.max(0.2f, (mod[i] - 1.5f) / 4f));
            v[i] = sc[i] * mf;
            tmp[cnt++] = v[i];
        }
        if (cnt < 100) return;
        float p10 = pct(tmp, cnt, 0.1f), p50 = pct(tmp, cnt, 0.5f), p90 = pct(tmp, cnt, 0.9f);
        // smooth 0.5 s
        float[] s = new float[n];
        double run = 0;
        for (int i = 0; i < n; i++) {
            run += v[i];
            if (i >= 25) run -= v[i - 25];
            s[i] = (float) (run / Math.min(25, i + 1));
        }
        int m2 = (n + 24) / 25;
        r.vocal = new byte[m2];
        for (int k = 0; k < m2; k++) {
            float x = s[Math.min(n - 1, k * 25 + 12)];
            r.vocal[k] = (byte) Math.max(0, Math.min(255, Math.round(255 * x / Math.max(1e-9f, p90 * 1.2f))));
        }
        if (p90 < p10 * 1.8f || p90 <= 0) return;   // flat distribution -> no clear vocal part (instrumental / unclear)
        float thr = p10 + (p90 - p10) * 0.35f;   // vocals usually cover > 50 % of a song -> not a median rule
        boolean[] on = new boolean[n];
        for (int i = 0; i < n; i++) on[i] = s[i] > thr;
        // close gaps < 0.6 s, drop runs < 0.4 s
        int gap = 30, minRun = 20;
        int last = -1;
        for (int i = 0; i < n; i++) if (on[i]) { if (last >= 0 && i - last > 1 && i - last <= gap) for (int k = last; k < i; k++) on[k] = true; last = i; }
        for (int i = 0; i < n; ) {
            if (!on[i]) { i++; continue; }
            int j = i; while (j < n && on[j]) j++;
            if (j - i < minRun) for (int k = i; k < j; k++) on[k] = false;
            i = j;
        }
        for (int i = 0; i < n; i++) if (on[i]) { if (r.headOk || i > 0) r.firstVocalMs = Math.max(0, (long) (i - 12) * SLOT_MS); break; }
        for (int i = n - 1; i >= 0; i--) if (on[i]) { r.lastVocalMs = (long) i * SLOT_MS; break; }
        if (!r.headOk) r.firstVocalMs = -1;
        // 248: lastVocal kept even without tail coverage (live analysis); plan() only cuts when analysedToMs nears the end
    }

    // =================================================================== plan
    static final class Plan {
        long startMs, overlapMs, entryMs;
        int curve = C_EQ, beats;
        boolean smart;
        // 1.32: fromId identifies the outgoing song this plan belongs to, so a stale
        // plan from the previous song can never arm (or cancel) the next transition.
        String fromId, nextId, why = "";
        boolean same(Plan o) {
            return o != null && Math.abs(o.startMs - startMs) < 150 && Math.abs(o.overlapMs - overlapMs) < 150
                    && Math.abs(o.entryMs - entryMs) < 60 && o.curve == curve
                    && eq(o.fromId, fromId) && eq(o.nextId, nextId);
        }
        static boolean eq(String a, String b) { return a == null ? b == null : a.equals(b); }
        @Override public String toString() { return "start=" + startMs + " ov=" + overlapMs + " entry=" + entryMs + " beats=" + beats + " curve=" + curve + " smart=" + smart + " " + why; }
    }

    static boolean similarTempo(float a, float b) {
        if (a <= 0 || b <= 0) return false;
        float[] k = {1f, 2f, 0.5f};
        for (float f : k) { float r = a / (b * f); if (r > 0.96f && r < 1.04f) return true; }
        return false;
    }

    static long nextGrid(float g0, float per, long t) {
        if (per <= 0) return t;
        double k = Math.ceil((t - g0) / per);
        return Math.round(g0 + k * per);
    }
    static long prevGrid(float g0, float per, long t) {
        if (per <= 0) return t;
        double k = Math.floor((t - g0) / per);
        return Math.round(g0 + k * per);
    }

    /** a = outgoing (may be null), b = incoming (may be null), fbMs = plain crossfade length for the fallback. */
    static Plan plan(Result a, long durA, Result b, long fbMs, long nowMs) {
        return plan(a, durA, b, fbMs, nowMs, 0);
    }

    /**
     * 1.32 Smart AutoMix levels (Nova tes 1.31: Seimbang/Tinggi/Ultra terasa sama,
     * cut terlalu dekat akhir lagu). Level 0 Seimbang = the plan below, unchanged.
     * Level 1 Tinggi = vocal + energy mix point (refineLvl). Level 2 Ultra =
     * structure + vocal + energy + 8-bar phrase exit/entry (refineLvl, deeper).
     * Higher levels only use analysis that really exists; without it they honestly
     * fall back to the Seimbang plan instead of inventing a mix point.
     */
    static Plan plan(Result a, long durA, Result b, long fbMs, long nowMs, int level) {
        Plan p = new Plan();
        fbMs = Math.max(1000, Math.min(12000, fbMs));
        boolean bOk = b != null && b.headOk;
        if (a == null || a.bpm <= 0 || a.periodMs <= 0 || durA <= 0) {
            // 248: no tempo analysis must not mean no intro/outro cut (Teardrop first play)
            p.overlapMs = fbMs; p.startMs = durA - fbMs; p.entryMs = entry248(b, fbMs);
            p.curve = C_EQ; p.smart = false; p.why = "fallback";
            // 1.32: Tinggi/Ultra also cut a known long outro here (vocal analysis can
            // exist without a tempo), with a lower long-outro threshold than Seimbang.
            long cut = level >= 1 ? outroCutLvl(a, durA, 2000, level >= 2 ? 6000 : 8000)
                    : outroCut248(a, durA, 2000);
            if (cut > 0 && cut < p.startMs) { p.startMs = cut; p.why += level >= 1 ? " lvl-exit" : " long-outro-cut"; }
            if (level >= 1 && bOk) entryVocalLvl(p, b, level, null);
            if (p.startMs < nowMs + 500) p.startMs = nowMs + 500;
            return p;
        }
        p.smart = true;
        float beat = a.periodMs, bar = beat * 4;
        long endA = a.tailOk && a.lastSoundMs > 0 ? Math.min(durA, a.lastSoundMs + 150) : durA;
        boolean sim = b != null && similarTempo(a.bpm, b.bpm);
        int beats = sim ? 16 : 8;
        while (beats > 4 && beats * beat > 12000) beats /= 2;
        long ov = Math.max(3000, Math.min(12000, Math.round(beats * beat)));
        long start = endA - ov;
        StringBuilder why = new StringBuilder(sim ? "tempo-match" : "tempo-differs");
        if (a.tailOk && a.fadeStartMs > 0 && a.fadeStartMs < start) {
            start = Math.max(a.fadeStartMs, endA - 12000);
            why.append(" fade");
        }
        if (a.lastVocalMs > 0 && a.lastVocalMs + 250 > start) {
            start = a.lastVocalMs + 250;
            why.append(" after-vocal");
        }
        // 247 Smart AutoMix pintar (Nova: Teardrop intro/outro sangat panjang):
        // outro instrumental panjang setelah vokal terakhir jangan dibiarkan
        // berlarut — mulai mix tepat setelah vokal terakhir (+1 bar napas),
        // snap downbeat di bawah tetap berlaku. Hanya bila analisis tail ada.
        long cut248 = outroCut248(a, endA, Math.round(bar));
        if (cut248 > 0 && cut248 < start) { start = cut248; why.append(" long-outro-cut"); }
        else if (a.tailOk && a.fadeStartMs > 0 && endA - a.fadeStartMs > 15000 && a.fadeStartMs < start) {
            start = a.fadeStartMs;
            why.append(" long-fade-cut");
        }
        // snap to the bar grid (else beat grid) of the outgoing song
        long s2 = nextGrid(a.down0Ms, bar, start);
        if (s2 + 2500 > endA) s2 = nextGrid(a.beat0Ms, beat, start);
        if (s2 + 2000 > endA) s2 = start;
        start = s2;
        ov = Math.min(ov, endA - start);
        if (ov < 2500) { ov = Math.min(2500, Math.max(1500, durA - start)); why.append(" short"); }
        // entry in the incoming song: its downbeat at/before the intro (else beat, else intro)
        long entry = 0;
        if (bOk) {
            long in = Math.max(0, b.introMs);
            if (b.periodMs > 0) {
                long e = prevGrid(b.down0Ms, b.periodMs * 4, in + 30);
                if (e < 0 || in - e > b.periodMs * 4) e = prevGrid(b.beat0Ms, b.periodMs, in + 30);
                entry = Math.max(0, e);
            } else entry = in;
            // 247: intro panjang (vokal inti jauh dari awal, mis. Teardrop)
            // jangan diputar utuh — masuk dekat bagian inti: entry digeser
            // ke downbeat sebelum vokal pertama dikurangi lead overlap,
            // supaya vokal tiba saat mix selesai. Tanpa vokal jelas, pakai
            // lonjakan energi pertama (>= -6 dB ref) sebagai inti.
            long core = core248(b); // 248 sustained vocal, not first loud intro hit
            if (core > 0 && core - entry > 12000) { // 248
                long want = core - ov;
                long e2 = b.periodMs > 0 ? prevGrid(b.down0Ms, b.periodMs * 4, want + 30) : want;
                if (e2 < entry || core - e2 > ov + b.periodMs * 4) e2 = b.periodMs > 0 ? prevGrid(b.beat0Ms, b.periodMs, want + 30) : want;
                if (e2 > entry) { entry = e2; why.append(" long-intro-skip"); }
            }
            if (b.firstVocalMs > 0 && b.firstVocalMs - entry < ov) {   // incoming vocals: arrive at full volume, not over A
                ov = Math.max(2500, b.firstVocalMs - entry - 200);
                why.append(" before-B-vocal");
            }
        }
        // curve by character
        int eA = a.energyAt(start), eB = bOk ? b.energyAt(entry + 1000) : 0;
        if (a.tailOk && a.fadeStartMs > 0 && start + ov > a.fadeStartMs) p.curve = C_FAST_IN;
        else if (eA >= 216 && eB >= 208) p.curve = C_EQ;        // both loud (>= -6 / -8 dB of their ref)
        else p.curve = C_SMOOTH;
        if (start < nowMs + 500) start = nowMs + 500;
        p.startMs = start; p.overlapMs = ov; p.entryMs = entry; p.beats = beats;
        if (level >= 1) refineLvl(p, a, endA, b, bOk, nowMs, level, why);
        p.why = why.toString();
        return p;
    }

    // =================================================================== 1.32 levels Tinggi / Ultra
    /** Average of a 2 Hz curve (energy or vocal) over [fromMs, toMs]; -1 when unknown. */
    static int avgCurve(byte[] c, long fromMs, long toMs) {
        if (c == null || c.length == 0) return -1;
        int i0 = (int) Math.max(0, fromMs / 500), i1 = (int) Math.min(c.length - 1, Math.max(fromMs, toMs) / 500);
        long s = 0; int n = 0;
        for (int i = i0; i <= i1; i++) { s += c[i] & 255; n++; }
        return n == 0 ? -1 : (int) (s / n);
    }

    /**
     * End (ms) of the last sustained vocal run in the 2 Hz vocal curve
     * (>= 1.5 s at >= 140/255), or -1. Complements lastVocalMs, which comes from
     * the adaptive threshold in vocals() and can end a phrase early.
     */
    static long lastSustainedVocal(Result a) {
        if (a == null || a.vocal == null) return -1;
        int run = 0; long last = -1;
        for (int k = 0; k < a.vocal.length; k++) {
            if ((a.vocal[k] & 255) >= 140) { if (++run >= 3) last = (k + 1) * 500L; }
            else run = 0;
        }
        return last;
    }

    /** True when a's last-vocal point can be trusted as the FINAL vocal (analysis reached the end). */
    static boolean tailKnown(Result a, long endA) {
        return a != null && (a.tailOk || (a.analysedToMs > 0 && a.analysedToMs >= endA - 6000));
    }

    /**
     * Tinggi/Ultra refinement of the Seimbang plan p, from real analysis only.
     * Exit: after the final vocal phrase (bar boundary for Tinggi, 8-bar phrase
     * boundary anchored on the downbeat grid for Ultra) instead of waiting for
     * end-overlap, provided the outro after the vocal is long enough and the
     * energy curve shows no later climax that would be cut off. Overlap/curve:
     * vocal + energy at the exit and (when known) at the incoming entry.
     * Entry: incoming vocal arrives at/after the end of the ramp.
     */
    static void refineLvl(Plan p, Result a, long endA, Result b, boolean bOk,
                          long nowMs, int level, StringBuilder why) {
        long bar = Math.max(500, Math.round(a.periodMs * 4));
        long lv = a.lastVocalMs;
        long sustained = lastSustainedVocal(a);
        if (sustained > lv) lv = sustained;
        long anchor = -1;
        if (tailKnown(a, endA) && lv > 0) anchor = lv + bar;              // one bar of breath after the last vocal
        if (a.tailOk && a.fadeStartMs > 0) {
            long fadeCand = a.fadeStartMs + bar / 2;
            if (anchor < 0 || fadeCand < anchor) anchor = fadeCand;       // mix into the fade, not after it
        }
        if (anchor > 0 && a.energy != null) {
            // Structure guard (Ultra relies on it, Tinggi too): a much louder section
            // later in the outro is a climax/chorus return, not a dying outro — do not
            // cut before it. Energy scale is 4 units per dB, so +48 = 12 dB louder.
            int eAnchor = avgCurve(a.energy, anchor, anchor + p.overlapMs);
            int ePeak = -1; long peakMs = -1;
            int k0 = (int) Math.max(0, anchor / 500);
            for (int k = k0; k < a.energy.length; k++) {
                int e = a.energy[k] & 255;
                if (e > ePeak) { ePeak = e; peakMs = k * 500L; }
            }
            if (eAnchor >= 0 && ePeak > eAnchor + 48 && peakMs > anchor + p.overlapMs + 4000) {
                anchor = -2;   // known tail, but a later climax must not be cut
                why.append(" lvl-energy-rise");
            }
        }
        long minOutro = level >= 2 ? 6000 : 8000;
        if (anchor > 0 && endA - (lv > 0 ? lv : anchor) >= minOutro) {
            long cand;
            if (lv <= 0) {
                cand = anchor;   // fade-only anchor: no vocal phrase to snap to
                why.append(level >= 2 ? " ultra-fade-exit" : " tinggi-fade-exit");
            } else if (level >= 2) {
                // 8-bar phrase boundary on the real downbeat grid (the old code used
                // startMs % phrase, i.e. phrases anchored at 0:00, not at the music),
                // preferring the boundary just after the vocal over waiting a phrase.
                long phrase = bar * 8;
                long prev = prevGrid(a.down0Ms, phrase, anchor);
                long next = nextGrid(a.down0Ms, phrase, anchor);
                if (prev >= lv + 500) cand = prev;
                else if (next - anchor <= bar * 2) cand = next;
                else cand = barSnap(a, anchor, lv, bar);
                why.append(" ultra-phrase-exit");
            } else {
                cand = barSnap(a, anchor, lv, bar);
                why.append(" tinggi-exit");
            }
            if (cand + 2500 > endA) cand = anchor;
            if (cand < p.startMs) {
                p.startMs = cand;
                // Overlap stays a musical length (8/16 beats); it is NOT stretched to
                // fill the whole outro, so the transition finishes well before the
                // outgoing song would have ended.
                long ovBeats = Math.round((p.beats > 0 ? p.beats : 8) * a.periodMs);
                p.overlapMs = Math.max(3000, Math.min(level >= 2 ? 14000 : 12000, ovBeats));
                p.overlapMs = Math.min(p.overlapMs, Math.max(2500, endA - p.startMs));
            }
        } else if (anchor == -1) {
            why.append(" lvl-no-tail-analysis");   // honest: exit stays Seimbang
        }
        // Vocal + energy at the mix point -> overlap length and curve. This runs even
        // when the incoming song has no analysis yet (the old code required a AND b,
        // so on a first play Tinggi/Ultra were identical to Seimbang).
        int vOut = avgCurve(a.vocal, p.startMs, p.startMs + 2000);
        int eOut = avgCurve(a.energy, p.startMs, p.startMs + 2000);
        int vIn = bOk ? avgCurve(b.vocal, p.entryMs, p.entryMs + 2000) : -1;
        int eIn = bOk ? avgCurve(b.energy, p.entryMs, p.entryMs + 2000) : -1;
        if (vOut > 150 && vIn > 150) {                       // both singing: firmer, shorter handover
            p.overlapMs = Math.max(2000, p.overlapMs / 2);
            p.curve = C_FAST_IN;
            why.append(" lvl-both-vocal");
        } else if (vOut >= 0 && vOut < 110 && (vIn < 0 || vIn < 110)
                && (eIn < 0 || eOut < 0 || Math.abs(eOut - eIn) < 40)) {
            // No vocals and matched (or unknown incoming) energy: longer blend,
            // starting at the same exit point so the vocal breath is not eaten.
            // Ultra blends longer than Tinggi (structure-aware, up to 14 s).
            p.overlapMs = Math.min(level >= 2 ? 14000 : 12000, p.overlapMs + (level >= 2 ? 4000 : 2000));
            p.overlapMs = Math.min(p.overlapMs, Math.max(2500, endA - p.startMs));
            if (p.curve != C_FAST_IN) p.curve = C_SMOOTH;
            why.append(" lvl-blend");
        } else if (eOut >= 0 && eOut < 160) {                // quiet outro: bring the next song in firmly
            p.curve = C_FAST_IN;
            why.append(" lvl-quiet-outro");
        }
        // 259 harmonic key (DSP chroma, only when both songs really have a key):
        // a clash gets a shorter, firmer handover so the dissonant overlap is brief;
        // a great match may blend longer. Unknown key = no change, never guessed.
        if (bOk) {
            int kc = Nv259BeatPure.keyCompat(a.keyRoot, a.keyMinor, a.keyConf, b.keyRoot, b.keyMinor, b.keyConf);
            if (kc == 0) {
                p.overlapMs = Math.max(2500, p.overlapMs * 3 / 5);
                p.curve = C_FAST_IN;
                why.append(" key-clash");
            } else if (kc == 2 && p.curve != C_FAST_IN) {
                p.overlapMs = Math.min(level >= 2 ? 14000 : 12000, p.overlapMs + 2000);
                p.overlapMs = Math.min(p.overlapMs, Math.max(2500, endA - p.startMs));
                why.append(" key-match");
            }
        }
        if (bOk) entryVocalLvl(p, b, level, why);
        if (p.startMs < nowMs + 400) {
            // The musical exit was discovered late (live analysis only knows the tail
            // near the end): start now instead of at the old near-the-end point.
            // Nv149Mix arms this immediately; pos() clamps it into the future.
            p.startMs = nowMs + 400;
            if (endA > p.startMs) p.overlapMs = Math.min(p.overlapMs, Math.max(2000, endA - p.startMs));
            why.append(" lvl-late-exit");
        }
    }

    /** Bar boundary at/just after the last vocal: previous bar if it clears the vocal, else next bar. */
    static long barSnap(Result a, long anchor, long lv, long bar) {
        long prev = prevGrid(a.down0Ms, bar, anchor);
        if (prev >= lv + 500) return prev;
        long next = nextGrid(a.down0Ms, bar, anchor);
        return next - anchor <= bar ? next : anchor;
    }

    /**
     * Incoming entry so its first vocal arrives at/after the ramp ends, by moving the
     * entry point (downbeat-snapped) instead of only shrinking the overlap. Ultra
     * additionally prefers an 8-bar phrase boundary for a long-intro entry.
     * why may be null (fallback path).
     */
    static void entryVocalLvl(Plan p, Result b, int level, StringBuilder why) {
        if (b == null || b.firstVocalMs <= 0) return;
        long want = b.firstVocalMs - p.overlapMs;            // entry that lands the vocal at ramp end
        if (want > p.entryMs + 500) {
            long e = b.periodMs > 0 ? prevGrid(b.down0Ms, b.periodMs * 4, want + 30) : want;
            if (e > p.entryMs) {
                p.entryMs = e;
                if (why != null) why.append(" lvl-entry-vocal");
            }
        } else if (want < p.entryMs - 500 && want >= 0) {
            long e = b.periodMs > 0 ? prevGrid(b.down0Ms, b.periodMs * 4, want + 30) : want;
            if (e >= 0 && e < p.entryMs) {
                p.entryMs = e;
                if (why != null) why.append(" lvl-entry-vocal");
            }
        }
        if (level >= 2 && b.periodMs > 0 && p.entryMs > b.periodMs * 32) {
            long phrase = Math.round(b.periodMs * 32);       // 8 bars
            long next = nextGrid(b.down0Ms, phrase, p.entryMs);
            if (next - p.entryMs <= b.periodMs * 8 && b.firstVocalMs - next >= 1000) {
                p.entryMs = next;
                if (why != null) why.append(" ultra-entry-phrase");
            }
        }
    }

    // 248: outro cut point, or -1. Trusts lastVocal only when analysis reached near the end
    // (cached full play or live analysis in the final seconds) — root cause of Teardrop not
    // cutting: tailOk only becomes true in the last ~1.5 s, after the plan was already locked.
    static long outroCut248(Result a, long endA, long breathMs) {
        return outroCutLvl(a, endA, breathMs, 12000);   // outro >12 s after last vocal = long
    }

    /** 1.32: outro cut with a level-dependent long-outro threshold (Seimbang 12 s, Tinggi 8 s, Ultra 6 s). */
    static long outroCutLvl(Result a, long endA, long breathMs, long minOutroMs) {
        if (a == null || endA <= 0) return -1;
        long lv = a.lastVocalMs;
        long sustained = lastSustainedVocal(a);
        if (sustained > lv) lv = sustained;
        if (lv <= 0) return -1;
        if (!tailKnown(a, endA)) return -1;
        if (endA - lv <= minOutroMs) return -1;
        return lv + Math.max(1000, breathMs);
    }

    // 248: entry point skipping a long intro, from vocal/energy analysis of the incoming song.
    static long entry248(Result b, long ov) {
        if (b == null || !b.headOk) return 0;
        long entry = Math.max(0, b.introMs);
        long core = core248(b);
        if (core > 0 && core - entry > 12000) {
            long want = core - ov;
            long e2 = b.periodMs > 0 ? prevGrid(b.down0Ms, b.periodMs * 4, want + 30) : want;
            if (e2 > entry) entry = e2;
        }
        return entry;
    }

    // 248: first sustained vocal activity (2 Hz vocal curve, >=3 s above half scale), else firstVocal.
    static long core248(Result b) {
        if (b == null) return -1;
        if (b.vocal != null) {
            int run = 0;
            for (int k = 0; k < b.vocal.length; k++) {
                if ((b.vocal[k] & 255) >= 128) { if (++run >= 6) return Math.max(0, (k - 5) * 500L); }
                else run = 0;
            }
        }
        if (b.firstVocalMs > 0) return b.firstVocalMs;
        if (b.energy != null) for (int k = 0; k < b.energy.length; k++) if ((b.energy[k] & 255) >= 216) return k * 500L;
        return -1;
    }

    /** {out, in} gains for ramp step i of n (i = 0..n). */
    static float[] gains(int i, int n, int curve) {
        float t = n <= 0 ? 1f : Math.max(0f, Math.min(1f, i / (float) n));
        switch (curve) {
            case C_EQ: return new float[]{(float) Math.cos(t * Math.PI / 2), (float) Math.sin(t * Math.PI / 2)};
            case C_FAST_IN: return new float[]{1f - t, (float) Math.sqrt(Math.sin(t * Math.PI / 2))};
            case C_SMOOTH: { float s = t * t * (3 - 2 * t); return new float[]{(float) Math.sqrt(1 - s), (float) Math.sqrt(s)}; }
            default: { float o = (1 - t) * (1 - t); return new float[]{o, 1 - o}; }
        }
    }

    /** ms to add to the incoming position so its beat phase matches the outgoing one (0 = leave it). */
    static long alignDelta(Result a, long posA, Result b, long posB) {
        if (a == null || b == null || a.periodMs <= 0 || b.periodMs <= 0) return 0;
        if (!similarTempo(a.bpm, b.bpm) || a.conf < 0.08f || b.conf < 0.08f) return 0;
        double fa = frac((posA - a.beat0Ms) / a.periodMs), fb = frac((posB - b.beat0Ms) / b.periodMs);
        double d = fa - fb;
        if (d > 0.5) d -= 1; if (d < -0.5) d += 1;
        long ms = Math.round(d * b.periodMs);
        return Math.abs(ms) < 25 ? 0 : ms;
    }
    static double frac(double x) { return x - Math.floor(x); }

    /**
     * Online outro on a first play (no tail known yet): true (only in the last 25 s) when the last 3 s are >= 8 dB below the song's median level
     * so far, still falling vs the 3 s before, and the vocal band no longer dominant. upto = last analysed slot.
     */
    static boolean tailDrop(Track t, int upto, long durMs) {
        if (t == null || upto < 1500 || (durMs - (long) upto * SLOT_MS) > 25000) return false;
        float[] tmp = new float[upto]; int c = 0;
        for (int i = 0; i < upto; i++) if (t.has[i]) tmp[c++] = db(t.all[i]);
        if (c < 1000) return false;
        float med = pct(tmp, c, 0.5f);
        double s = 0, s0 = 0; int k = 0, k0 = 0; double vm = 0, va = 0;
        for (int i = Math.max(0, upto - 150); i <= upto; i++) if (t.has[i]) { s += t.all[i]; k++; }
        for (int i = Math.max(0, upto - 300); i < upto - 150; i++) if (t.has[i]) { s0 += t.all[i]; k0++; }
        for (int i = Math.max(0, upto - 200); i <= upto; i++) if (t.has[i]) { vm += t.vm[i]; va += t.all[i]; }
        if (k < 100 || k0 < 100) return false;
        float lv = db((float) (s / k)), lv0 = db((float) (s0 / k0));
        boolean quietVocal = va <= 0 || vm / (va + 1e-12) < 0.5;   // vocal band no longer dominant
        return lv <= med - 8f && lv < lv0 - 1f && quietVocal;      // quiet AND still falling (a fade, not a breakdown)
    }
}
