package com.novarion.app.nv;

/**
 * NovarioN 1.08 vc45 (worker di): Dynamic Island art — island pill body, expanded card background, glowing edges,
 * emblem orb, waveform, themed progress thumb and control icons for the 10 looks (Yin-Yang, Meleleh, Dinamis, Neon,
 * Runtutan Tingkat 3/4/5/7; 257: Tingkat 6 Kristal Es + Tingkat 8 White Holes looks deleted). Procedural (Canvas-style vector drawing, own NovarioN design after Nova's mockups);
 * the flame emblems use Nova's own Runtutan video frames (assets nv134) through Nv145DiG.emblem.
 * Pure Java over Nv145DiG — rendered on Android by Nv145DiCanvas and on the VM (qa145/di) by an AWT surface.
 * t = seconds (float, monotonic). All motion is periodic so nothing ever "jumps".
 */
final class Nv145DiArt {
    private Nv145DiArt() {}

    static final float TAU = (float) (Math.PI * 2);

    // ================================================================== palettes
    static final class Pal {
        int b0, b1, b2;          // base gradient (top-left -> bottom-right), b2 = deep shade
        int a0, a1, a2;          // accents (ribbons, progress), a2 = highlight
        int e0, e1;              // edge colours
        int txt2;                // secondary text tint
        Pal(int b0, int b1, int b2, int a0, int a1, int a2, int e0, int e1, int txt2) {
            this.b0 = b0; this.b1 = b1; this.b2 = b2; this.a0 = a0; this.a1 = a1; this.a2 = a2; this.e0 = e0; this.e1 = e1; this.txt2 = txt2;
        }
    }

    // r14-perf: pal() is called by every DI sub-view on every frame (~30 fps x up to 6 views) and
    // allocated a fresh Pal each time; Pal is never mutated after construction, so cache per theme.
    private static final Pal[] PALS = new Pal[24];
    // r18-perf: constant gradient-position / edge arrays hoisted (were allocated per frame in
    // body/edge/glowSpot). Gradient constructors copy positions; these are never mutated.
    private static final float[] POS_BODY = {0f, 0.55f, 1f};
    private static final float[] POS_SCRIM = {0f, 0.5f, 1f};
    private static final float[] POS_BAND = {0f, 0.18f, 0.80f, 1f};
    private static final float[] POS_GLOW = {0f, 0.45f, 1f};
    private static final float[] POS_RIM_NEON = {0f, 0.25f, 0.5f, 0.75f, 1f};
    private static final float[] POS_RIM = {0f, 0.36f, 0.42f, 0.48f, 0.62f, 1f};
    private static final float[] EDGE_W_DIN = {9f, 5f, 2.5f}, EDGE_W_NEON = {8f, 4f, 2f}, EDGE_W = {6f, 3f};
    private static final float[] EDGE_A_DIN = {0.10f, 0.20f, 0.42f}, EDGE_A_NEON = {0.12f, 0.22f, 0.40f}, EDGE_A = {0.10f, 0.22f};

    static Pal pal(int th) {
        int i = th >= 0 && th < PALS.length ? th : PALS.length - 1;
        Pal p = PALS[i];
        if (p == null) { p = makePal(th); PALS[i] = p; }
        return p;
    }

    private static Pal makePal(int th) {
        switch (th) {
            case Nv145DiPure.TH_OMBAK:   return new Pal(0xFF031B33, 0xFF06395E, 0xFF010A18, 0xFF19C3E6, 0xFF1FE0C3, 0xFFE6FBFF, 0xFF3FD8FF, 0xFF7FF5E0, 0xFFBFE6F2);   // 1.23 Ombak (deep ocean / teal / cyan / foam)
            case Nv145DiPure.TH_DINAMIS: return new Pal(0xFF000000, 0xFF050505, 0xFF000000, 0xFFFFFFFF, 0xFFD9D9D9, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFBDBDBD);
            case Nv145DiPure.TH_NEON:    return new Pal(0xFF07051A, 0xFF120A2E, 0xFF020108, 0xFF00E5FF, 0xFFFF2BD6, 0xFFE9FDFF, 0xFF00E5FF, 0xFFFF2BD6, 0xFFB9C7FF);
            case 13: return new Pal(0xFF2A1607, 0xFF3D230B, 0xFF120902, 0xFFFFB347, 0xFFFFD27A, 0xFFFFF1C9, 0xFFFFC266, 0xFFFFE3A3, 0xFFF0D2A6);   // Nyala Lilin
            case 14: return new Pal(0xFF3A0705, 0xFF5E1206, 0xFF1A0202, 0xFFFF4D1F, 0xFFFFA43A, 0xFFFFE2B0, 0xFFFF5A2A, 0xFFFFA347, 0xFFFFC2A6);   // Gelombang Api
            case 15: return new Pal(0xFF16073A, 0xFF2E0F6B, 0xFF07021A, 0xFF9D5CFF, 0xFFC99BFF, 0xFFF2E8FF, 0xFFA26BFF, 0xFFE0C8FF, 0xFFD3C2FF);   // Api Petir
            case 17: return new Pal(0xFF0B0803, 0xFF1C1406, 0xFF050301, 0xFFFFC23D, 0xFFFFE08A, 0xFFFFF6D6, 0xFFFFC94D, 0xFFFFE9A8, 0xFFEBD9A8);   // Mahkota Emas (1.19 desain Nova: kartu hitam)
            default: return new Pal(0xFF0F0E20, 0xFF201D3D, 0xFF06050F, 0xFFC9B8FF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFE4DBFF, 0xFF9C8CFF, 0xFFC9C2E6);  // Yin-Yang
        }
    }

    static int a(int c, float f) {
        int al = Math.round(((c >>> 24) & 255) * Math.max(0f, Math.min(1f, f)));
        return (al << 24) | (c & 0x00FFFFFF);
    }

    static int mix(int x, int y, float f) {
        f = Math.max(0f, Math.min(1f, f));
        int aa = (x >>> 24) & 255, ar = (x >> 16) & 255, ag = (x >> 8) & 255, ab = x & 255;
        int ba = (y >>> 24) & 255, br = (y >> 16) & 255, bg = (y >> 8) & 255, bb = y & 255;
        return (Math.round(aa + (ba - aa) * f) << 24) | (Math.round(ar + (br - ar) * f) << 16) | (Math.round(ag + (bg - ag) * f) << 8) | Math.round(ab + (bb - ab) * f);
    }

    static float sn(float x) { return (float) Math.sin(x); }
    static float cs(float x) { return (float) Math.cos(x); }
    static float fr(float x) { return x - (float) Math.floor(x); }

    /** Deterministic pseudo random 0..1 for particle seeds. */
    static float rnd(int i, int k) {
        int h = i * 374761393 + k * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    // ================================================================== body
    /**
     * Pill (card=false) or expanded card (card=true) body with all effects and the glowing edge.
     * energy 0..1 = how "alive" (1 while playing, eases to ~0.35 when paused).
     */
    static void body(Nv145DiG g, float w, float h, float r, int th, float t, boolean card, float energy, float dp) {
        if (w <= 0 || h <= 0) return;
        Pal p = pal(th);
        g.save();
        g.clipRRect(0, 0, w, h, r);
        g.linear(0, 0, w, h, new int[]{p.b0, p.b1, p.b2}, POS_BODY);   // r18-perf
        g.fill(); g.rect(0, 0, w, h);
        float tt = t * (0.35f + 0.65f * energy);
        switch (th) {
            case Nv145DiPure.TH_OMBAK: ombak(g, w, h, tt, card, p, dp); break;
            case Nv145DiPure.TH_DINAMIS: dinamis(g, w, h, tt, card, p, dp, energy); break;
            case Nv145DiPure.TH_NEON: neon(g, w, h, tt, card, p, dp); break;
            case 13: ribbons(g, w, h, tt, card, p, dp, 3, 0.9f); embers(g, w, h, tt, card, p, dp, card ? 16 : 9, 0.10f); glowSpot(g, w * 0.78f, h * 0.45f, h * (card ? 0.9f : 1.6f), p.a1, 0.30f); break;
            case 14: ribbons(g, w, h, tt * 1.4f, card, p, dp, 4, 1.25f); embers(g, w, h, tt * 1.5f, card, p, dp, card ? 26 : 14, 0.16f); glowSpot(g, w * 0.8f, h * 0.6f, h * (card ? 1.0f : 1.8f), p.a0, 0.35f); break;
            case 15: ribbons(g, w, h, tt, card, p, dp, 3, 1.0f); lightning(g, w, h, t, card, p, dp); sparkles(g, w, h, tt, card, p.a2, dp, card ? 10 : 6); break;
            case 17: mahkota(g, w, h, tt, card, p, dp); break;   // 1.19 desain Nova: gelombang sutra emas + debu emas
            default: yinyangBg(g, w, h, tt, card, p, dp); break;
        }
        // text scrim on the card (title / artist / lyrics stay readable over every effect)
        if (card && th != Nv145DiPure.TH_DINAMIS) {
            float k = (h * 0.75f) / (w * 0.85f);   // elliptical soft scrim around the text block
            g.save();
            g.scale(1f, k, 0f, 0f);
            g.radial(w * 0.30f, h * 0.22f / k, w * 0.85f, new int[]{a(p.b2, 0.62f), a(p.b2, 0.42f), a(p.b2, 0f)}, POS_SCRIM);   // r18-perf
            g.fill(); g.rect(0, 0, w, h / k);
            g.restore();
        }
        // 1.23 C20b: text scrim on the pill (225 x 45 = 5:1, the ornaments run behind the title and the remaining time):
        // a soft horizontal band from the orb to the waveform, same zones as Nv152DiPure (orb 0.80 h, wave 0.48 h, pad 0.30 h)
        if (!card && th != Nv145DiPure.TH_DINAMIS && w > h * 2.4f) {
            float x0 = h * 0.70f, x1 = Math.max(x0 + h, w - h * 0.62f);
            float al = th == Nv145DiPure.TH_OMBAK || th == Nv145DiPure.TH_NEON ? 0.30f : 0.55f;
            g.linear(x0, 0, x1, 0, new int[]{a(p.b2, 0f), a(p.b2, al), a(p.b2, al), a(p.b2, 0f)}, POS_BAND);   // r18-perf
            g.fill(); g.rect(x0, 0, x1, h);
        }
        // glass sheen
        g.linear(0, 0, 0, h * 0.6f, new int[]{0x1CFFFFFF, 0x00FFFFFF}, null);
        g.fill(); g.rect(0, 0, w, h * 0.6f);
        g.restore();
        edge(g, w, h, r, th, t, card, p, dp, energy);
    }

    static void glowSpot(Nv145DiG g, float cx, float cy, float rad, int col, float al) {
        g.radial(cx, cy, Math.max(1f, rad), new int[]{a(col, al), a(col, al * 0.35f), a(col, 0f)}, POS_GLOW);   // r18-perf
        g.fill(); g.circle(cx, cy, rad);
    }

    // ---------------------------------------------------------------- glowing edge
    static void edge(Nv145DiG g, float w, float h, float r, int th, float t, boolean card, Pal p, float dp, float energy) {
        boolean din = th == Nv145DiPure.TH_DINAMIS, neon = th == Nv145DiPure.TH_NEON;
        // inner glow (drawn inside the clip so it never leaves the window)
        g.save();
        g.clipRRect(0, 0, w, h, r);
        float[] ws = din ? EDGE_W_DIN : neon ? EDGE_W_NEON : EDGE_W;   // r18-perf
        float[] al = din ? EDGE_A_DIN : neon ? EDGE_A_NEON : EDGE_A;   // r18-perf
        float breathe = din ? 0.75f + 0.25f * sn(t * 1.6f) * energy + 0.25f * (1f - energy) * 0f : 1f;
        for (int i = 0; i < ws.length; i++) {
            float sw = ws[i] * dp;
            int c = neon ? mix(p.e0, p.e1, 0.5f + 0.5f * sn(t * 0.8f)) : p.e0;
            g.color(a(c, al[i] * breathe));
            g.stroke(sw);
            g.rrect(0, 0, w, h, r);
        }
        g.restore();
        // crisp rim with a travelling highlight
        float sw = (din || neon ? 1.6f : 1.2f) * dp;
        float i = sw / 2f;
        float rot = (t * (din ? 70f : neon ? 50f : 36f)) % 360f;
        int c0 = p.e0, c1 = p.e1;
        int[] cols = neon
                ? new int[]{c0, c1, c0, c1, c0}
                : new int[]{a(c0, din ? 0.55f : 0.35f), a(c1, din ? 0.75f : 0.55f), 0xFFFFFFFF, a(c1, din ? 0.75f : 0.55f), a(c0, din ? 0.55f : 0.35f), a(c0, din ? 0.55f : 0.3f)};
        float[] pos = neon ? POS_RIM_NEON : POS_RIM;   // r18-perf
        g.sweep(w / 2f, h / 2f, rot, cols, pos);
        g.stroke(sw);
        g.rrect(i, i, w - i, h - i, Math.max(0f, r - i));
        if (th == 17) {          // thin gold hairline inside for Mahkota Emas
            g.color(a(0xFFFFD27A, 0.35f));
            g.stroke(0.8f * dp);
            float j = sw + 1.6f * dp;
            g.rrect(j, j, w - j, h - j, Math.max(0f, r - j));
        }
    }

    // ---------------------------------------------------------------- flowing energy ribbons (Runtutan)
    static void ribbons(Nv145DiG g, float w, float h, float t, boolean card, Pal p, float dp, int n, float amp) {
        Nv145DiG.P path = new Nv145DiG.P();
        int seg = card ? 36 : 28;
        for (int k = 0; k < n; k++) {
            float ph = k * 2.1f, sp = 0.55f + 0.18f * k;
            float cy = h * (card ? 0.55f + 0.12f * sn(k * 1.7f) : 0.5f);
            float A = h * (card ? 0.20f : 0.30f) * amp * (0.8f + 0.25f * sn(k + t * 0.3f));
            float thick = h * (card ? 0.05f : 0.12f) * (1f + 0.4f * sn(t * 0.9f + k));
            path.reset();
            float x0 = w * (card ? 0.22f : 0.38f), x1 = w * 1.02f;
            for (int i = 0; i <= seg; i++) {
                float u = i / (float) seg, x = x0 + (x1 - x0) * u;
                float env = sn(u * (float) Math.PI) * 0.85f + 0.15f;
                float y = cy + A * env * sn(u * TAU * (0.9f + 0.15f * k) - t * sp * 2.2f + ph);
                if (i == 0) path.moveTo(x, y - thick * env); else path.lineTo(x, y - thick * env);
            }
            for (int i = seg; i >= 0; i--) {
                float u = i / (float) seg, x = x0 + (x1 - x0) * u;
                float env = sn(u * (float) Math.PI) * 0.85f + 0.15f;
                float y = cy + A * env * sn(u * TAU * (0.9f + 0.15f * k) - t * sp * 2.2f + ph + 0.35f);
                path.lineTo(x, y + thick * env);
            }
            path.close();
            int c = k % 2 == 0 ? p.a0 : p.a1;
            float ia = card ? 0.55f : 1f;
            g.linear(x0, 0, x1, 0, new int[]{a(c, 0f), a(c, 0.55f * ia), a(p.a2, 0.9f * ia), a(c, 0.45f * ia), a(c, 0f)}, new float[]{0f, 0.35f, 0.62f, 0.85f, 1f});
            g.fill();
            g.path(path);
        }
        // fine bright strands
        for (int k = 0; k < (card ? 3 : 2); k++) {
            path.reset();
            float cy = h * (card ? 0.5f : 0.5f), A = h * (card ? 0.26f : 0.34f);
            for (int i = 0; i <= seg; i++) {
                float u = i / (float) seg, x = w * (card ? 0.25f : 0.40f) + w * (card ? 0.77f : 0.62f) * u;
                float env = sn(u * (float) Math.PI);
                float y = cy + A * env * sn(u * TAU * 1.3f + t * (1.1f + k * 0.3f) + k * 2.4f);
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            g.linear(w * 0.18f, 0, w, 0, new int[]{a(p.a2, 0f), a(p.a2, 0.8f), a(p.a2, 0f)}, null);
            g.stroke(Math.max(0.8f, 0.9f * dp));
            g.path(path);
        }
    }

    static void embers(Nv145DiG g, float w, float h, float t, boolean card, Pal p, float dp, int n, float speed) {
        for (int i = 0; i < n; i++) {
            float x0 = rnd(i, 1), sp = speed * (0.6f + rnd(i, 2)), ph = rnd(i, 3);
            float u = fr(t * sp + ph);
            float x = w * (0.2f + 0.8f * x0) + sn(t * (1f + rnd(i, 4)) + i) * 4f * dp;
            float y = h * (1.05f - 1.1f * u);
            float fade = sn(u * (float) Math.PI);
            float rr = (0.7f + 1.3f * rnd(i, 5)) * dp * (card ? 1f : 0.8f);
            g.color(a(p.a0, 0.25f * fade)); g.fill(); g.circle(x, y, rr * 3f);
            g.color(a(p.a2, 0.9f * fade)); g.circle(x, y, rr);
        }
    }

    static void star4(Nv145DiG g, float x, float y, float r, int col) {
        Nv145DiG.P s = new Nv145DiG.P();
        float k = r * 0.22f;
        s.moveTo(x, y - r).quadTo(x + k, y - k, x + r, y).quadTo(x + k, y + k, x, y + r).quadTo(x - k, y + k, x - r, y).quadTo(x - k, y - k, x, y - r).close();
        g.color(col); g.fill(); g.path(s);
    }

    static void sparkles(Nv145DiG g, float w, float h, float t, boolean card, int col, float dp, int n) {
        for (int i = 0; i < n; i++) {
            float x = w * (0.12f + 0.86f * rnd(i, 11)), y = h * (0.1f + 0.8f * rnd(i, 12));
            float tw = Math.max(0f, sn(t * (1.2f + 1.8f * rnd(i, 13)) + i * 1.3f));
            float r = (card ? 3.2f : 2.4f) * dp * (0.5f + 0.5f * rnd(i, 14)) * (0.4f + 0.6f * tw);
            if (tw < 0.05f) continue;
            g.color(a(col, 0.18f * tw)); g.fill(); g.circle(x, y, r * 1.6f);
            star4(g, x, y, r, a(col, 0.95f * tw));
        }
    }

    static void stars(Nv145DiG g, float w, float h, float t, boolean card, float dp, int n) {
        for (int i = 0; i < n; i++) {
            float x = w * rnd(i, 21), y = h * rnd(i, 22);
            float tw = 0.35f + 0.65f * Math.max(0f, sn(t * (0.8f + 2f * rnd(i, 23)) + i));
            g.color(a(0xFFFFFFFF, 0.75f * tw)); g.fill();
            g.circle(x, y, (0.35f + 0.75f * rnd(i, 24)) * dp);
        }
    }

    // ---------------------------------------------------------------- Yin-Yang (mockup 1): galaxy swirl + pearl liquid wave
    static void yinyangBg(Nv145DiG g, float w, float h, float t, boolean card, Pal p, float dp) {
        stars(g, w, h, t, card, dp, card ? 34 : 16);
        float cx = w * (card ? 0.70f : 0.62f), cy = h * 0.52f;
        glowSpot(g, cx, cy, card ? h * 0.85f : h * 1.6f, 0xFF8F7BFF, 0.28f);
        Nv145DiG.P path = new Nv145DiG.P();
        // galaxy orbits
        for (int k = 0; k < 6; k++) {
            float rx = (card ? w * 0.14f : w * 0.10f) + k * (card ? w * 0.075f : w * 0.06f);
            float ry = Math.min(rx * 0.30f, card ? h * 0.55f : h * 0.62f);
            float rot = -10f + k * 1.5f;
            float start = (t * (26f - k * 3f) + k * 57f) % 360f;
            path.reset();
            path.ellipseArc(cx, cy, rx, ry, rot, start, 210f, 40, true);
            int c = k % 2 == 0 ? 0xFFE7DEFF : 0xFFA996FF;
            g.sweep(cx, cy, start + rot, new int[]{a(c, 0f), a(c, 0.7f), a(0xFFFFFFFF, 0.9f), a(c, 0f), a(c, 0f)}, new float[]{0f, 0.35f, 0.55f, 0.62f, 1f});
            g.stroke((k == 2 ? 1.6f : 1.0f) * dp);
            g.path(path);
        }
        // pearl liquid wave (white silk band across the right half)
        float x0 = w * (card ? 0.45f : 0.40f), x1 = w * 1.02f;
        int seg = 40;
        path.reset();
        for (int i = 0; i <= seg; i++) {
            float u = i / (float) seg, x = x0 + (x1 - x0) * u;
            float y = h * (card ? 0.62f : 0.70f) - h * (card ? 0.30f : 0.42f) * sn(u * (float) Math.PI * 1.15f + 0.2f) * (0.85f + 0.15f * sn(t * 0.9f + u * 4f));
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        for (int i = seg; i >= 0; i--) {
            float u = i / (float) seg, x = x0 + (x1 - x0) * u;
            float y = h * (card ? 0.80f : 0.98f) - h * (card ? 0.16f : 0.22f) * sn(u * (float) Math.PI * 1.1f + 0.5f + 0.25f * sn(t * 0.7f));
            path.lineTo(x, y);
        }
        path.close();
        if (card) g.linear(x0, 0, x1, 0, new int[]{0x00FFFFFF, 0x55F4F0FF, 0x99FFFFFF, 0x66CFC4FF, 0x1AB7A8FF}, new float[]{0f, 0.3f, 0.6f, 0.82f, 1f});
        else g.linear(x0, 0, x1, 0, new int[]{0x00FFFFFF, 0x99F4F0FF, 0xDDFFFFFF, 0x88CFC4FF, 0x22B7A8FF}, new float[]{0f, 0.25f, 0.5f, 0.78f, 1f});
        g.fill(); g.path(path);
        // silk highlight strand
        path.reset();
        for (int i = 0; i <= seg; i++) {
            float u = i / (float) seg, x = x0 + (x1 - x0) * u;
            float y = h * (card ? 0.66f : 0.76f) - h * (card ? 0.26f : 0.36f) * sn(u * (float) Math.PI * 1.12f + 0.3f) * (0.9f + 0.1f * sn(t * 1.3f + u * 5f));
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        g.linear(x0, 0, x1, 0, new int[]{0x00FFFFFF, 0xFFFFFFFF, 0x00FFFFFF}, null);
        g.stroke(1.1f * dp); g.path(path);
        // constellation lines on the card (mockup)
        if (card) {
            float[][] pts = {{0.04f, 0.18f}, {0.16f, 0.06f}, {0.30f, 0.12f}, {0.04f, 0.86f}, {0.18f, 0.95f}, {0.92f, 0.08f}, {0.98f, 0.40f}, {0.90f, 0.94f}};
            int[][] ln = {{0, 1}, {1, 2}, {3, 4}, {5, 6}, {6, 7}};
            g.color(0x22FFFFFF); g.stroke(0.7f * dp);
            for (int[] l : ln) g.line(w * pts[l[0]][0], h * pts[l[0]][1], w * pts[l[1]][0], h * pts[l[1]][1]);
            g.fill(); g.color(0x55FFFFFF);
            for (float[] q : pts) g.circle(w * q[0], h * q[1], 1.3f * dp);
        }
        sparkles(g, w, h, t, card, 0xFFFFFFFF, dp, card ? 8 : 5);
    }

    // ---------------------------------------------------------------- Ombak (1.23 C22, replaces Meleleh): ocean water
    /** Surface height of wave band k (0 = front .. 2 = back) at u = x / w; the same formula as qa152/di/proto_pil.py. */
    static float waveY(float u, float h, float t, int k, boolean card) {
        float base = h * ((card ? 0.60f : 0.64f) + (card ? 0.10f : 0.09f) * k);
        float amp = h * ((card ? 0.06f : 0.085f) - 0.012f * k);
        float ph = t * (1.3f - 0.25f * k) + k * 1.7f;
        return base + amp * sn(u * TAU * (1.25f + 0.35f * k) - ph) + amp * 0.35f * sn(u * TAU * 2.9f + ph * 1.6f);
    }

    /** Deep ocean body: drifting caustic light, 3 wave bands (back -> front), a bright crest with foam riding on it,
     *  rising bubbles. Everything periodic in t. */
    static void ombak(Nv145DiG g, float w, float h, float t, boolean card, Pal p, float dp) {
        // caustic light from above
        int nb = card ? 5 : 4;
        for (int i = 0; i < nb; i++) {
            float cx = w * (0.15f + 0.8f * fr(i * 0.37f + 0.03f * t * (0.7f + 0.2f * i)));
            float cy = h * (card ? 0.22f : 0.30f) + h * 0.12f * sn(t * 0.6f + i * 1.3f);
            float rad = card ? h * 0.42f : h * 0.95f;
            glowSpot(g, cx, cy, rad, i % 2 == 0 ? p.a0 : p.a1, card ? 0.16f : 0.22f);
        }
        if (card) {   // soft light rays from the surface
            Nv145DiG.P r = new Nv145DiG.P();
            for (int i = 0; i < 4; i++) {
                float x = w * (0.20f + 0.22f * i) + w * 0.03f * sn(t * 0.4f + i), sw = w * 0.05f;
                r.reset();
                r.moveTo(x - sw, 0).lineTo(x + sw, 0).lineTo(x + sw * 3.2f, h * 0.75f).lineTo(x - sw * 0.6f, h * 0.75f).close();
                g.linear(0, 0, 0, h * 0.75f, new int[]{a(p.a2, 0.10f + 0.04f * sn(t + i)), a(p.a2, 0f)}, null);
                g.fill(); g.path(r);
            }
        }
        Nv145DiG.P path = new Nv145DiG.P();
        int seg = card ? 48 : 36;
        int[] cols = {mix(p.b1, 0xFF1690D0, 0.65f), p.a0, p.a1};
        float[] al = {0.88f, 0.38f, 0.26f};
        for (int k = 2; k >= 0; k--) {
            path.reset();
            for (int i = 0; i <= seg; i++) {
                float u = i / (float) seg, x = w * u, y = waveY(u, h, t, k, card);
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            path.lineTo(w, h).lineTo(0, h).close();
            float top = h * (card ? 0.50f : 0.50f);
            g.linear(0, top, 0, h, new int[]{a(cols[k], al[k]), a(mix(cols[k], p.b2, 0.45f), al[k])}, null);
            g.fill(); g.path(path);
        }
        // crest of the front wave + glow
        path.reset();
        for (int i = 0; i <= seg; i++) {
            float u = i / (float) seg, x = w * u, y = waveY(u, h, t, 0, card);
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        g.color(a(p.a1, 0.30f)); g.stroke(3.2f * dp); g.path(path);
        g.linear(0, 0, w, 0, new int[]{a(p.a2, 0.35f), a(p.a2, 0.95f), a(p.a2, 0.55f), a(p.a2, 0.95f), a(p.a2, 0.35f)}, null);
        g.stroke(1.15f * dp); g.path(path);
        // foam riding on the crest
        int nf = card ? 16 : 10;
        g.fill();
        for (int i = 0; i < nf; i++) {
            float u = fr(i * 0.071f + rnd(i, 71) * 0.4f + 0.05f * t * (0.6f + 0.25f * (i % 3)));
            float x = u * w, y = waveY(u, h, t, 0, card) - 0.9f * dp;
            float rr = (0.7f + 0.55f * (i % 3)) * dp;
            float tw = 0.55f + 0.45f * sn(t * 2.1f + i * 1.7f);
            g.color(a(p.a2, 0.85f * tw)); g.circle(x, y, rr);
        }
        // rising bubbles
        int nbb = card ? 9 : 5;
        for (int i = 0; i < nbb; i++) {
            float u = fr(t * 0.12f * (0.6f + 0.2f * (i % 4)) + i * 0.27f);
            float x = w * (0.12f + 0.84f * fr(i * 0.618f)) + sn(t * 1.4f + i) * 2f * dp, y = h * (1.0f - 0.92f * u);
            float rr = (0.9f + 0.45f * (i % 3)) * dp, fade = sn(u * (float) Math.PI);
            g.color(a(p.a2, 0.55f * fade)); g.stroke(0.8f * dp); g.circle(x, y, rr);
        }
        g.fill();
    }

    // ---------------------------------------------------------------- Dinamis: pure black, white light
    static void dinamis(Nv145DiG g, float w, float h, float t, boolean card, Pal p, float dp, float energy) {
        if (card) {
            g.radial(w * 0.5f, -h * 0.2f, w * 0.7f, new int[]{0x16FFFFFF, 0x00FFFFFF}, null);
            g.fill(); g.rect(0, 0, w, h);
        }
    }

    // ---------------------------------------------------------------- Neon: synthwave tube light + grid
    static void neon(Nv145DiG g, float w, float h, float t, boolean card, Pal p, float dp) {
        if (card) {
            float hz = h * 0.58f, vx = w * 0.5f;
            g.linear(0, hz, 0, h, new int[]{a(p.a1, 0.18f), a(p.a1, 0.02f)}, null);
            g.fill(); g.rect(0, hz, w, h);
            g.color(a(p.a1, 0.35f)); g.stroke(0.8f * dp);
            for (int i = -8; i <= 8; i++) g.line(vx + i * w * 0.03f, hz, vx + i * w * 0.16f, h);
            for (int i = 0; i < 6; i++) {
                float u = fr(i / 6f + t * 0.12f);
                float y = hz + (h - hz) * u * u;
                g.color(a(p.a1, 0.08f + 0.35f * u)); g.line(0, y, w, y);
            }
            g.color(a(p.a0, 0.55f)); g.stroke(1.2f * dp); g.line(0, hz, w, hz);
            glowSpot(g, w * 0.5f, hz, h * 0.45f, p.a1, 0.35f);
        }
        // scanning light band
        float u = fr(t * 0.22f);
        float x = -w * 0.3f + w * 1.6f * u;
        g.linear(x - w * 0.18f, 0, x + w * 0.18f, 0, new int[]{a(p.a0, 0f), a(p.a0, 0.22f), a(p.a1, 0f)}, null);
        g.fill(); g.rect(Math.max(0, x - w * 0.18f), 0, Math.min(w, x + w * 0.18f), h);
        sparkles(g, w, h, t, card, p.a2, dp, card ? 6 : 3);
    }

    // ---------------------------------------------------------------- Api Petir lightning
    static void lightning(Nv145DiG g, float w, float h, float t, boolean card, Pal p, float dp) {
        Nv145DiG.P path = new Nv145DiG.P();
        int bolts = card ? 3 : 2;
        for (int b = 0; b < bolts; b++) {
            float rate = 0.9f + 0.35f * b;
            float tt = t * rate + b * 0.37f;
            int seed = (int) Math.floor(tt);
            float life = tt - seed;
            float flash = life < 0.45f ? (1f - life / 0.45f) : 0f;
            if (flash <= 0.01f) continue;
            path.reset();
            boolean horiz = !card || rnd(seed, b + 90) > 0.5f;
            float x = horiz ? w * (0.15f + 0.2f * rnd(seed, b + 51)) : w * (0.35f + 0.6f * rnd(seed, b + 52));
            float y = horiz ? h * (0.2f + 0.6f * rnd(seed, b + 53)) : 0;
            path.moveTo(x, y);
            int segs = 9;
            for (int i = 1; i <= segs; i++) {
                if (horiz) { x += w * 0.75f / segs; y = h * (0.15f + 0.7f * rnd(seed * 31 + i, b + 54)); }
                else { y += h / segs; x += (rnd(seed * 17 + i, b + 55) - 0.5f) * w * 0.10f; }
                path.lineTo(x, y);
            }
            if (card) flash *= 0.7f;
            g.color(a(p.a0, 0.30f * flash)); g.stroke(6f * dp); g.path(path);
            g.color(a(p.a1, 0.65f * flash)); g.stroke(2.4f * dp); g.path(path);
            g.color(a(0xFFFFFFFF, 0.95f * flash)); g.stroke(0.9f * dp); g.path(path);
        }
    }

    // ---------------------------------------------------------------- Mahkota Emas
    static void rays(Nv145DiG g, float w, float h, float t, boolean card, Pal p, float dp) {
        float cx = w * (card ? 0.76f : 0.72f), cy = h * (card ? 0.30f : 0.5f);
        float L = Math.max(w, h) * 0.9f;
        Nv145DiG.P path = new Nv145DiG.P();
        int n = 12;
        for (int i = 0; i < n; i++) {
            float ang = (i * TAU / n) + t * 0.12f;
            float spread = 0.06f + 0.03f * sn(t * 0.9f + i);
            path.reset();
            path.moveTo(cx, cy).lineTo(cx + cs(ang - spread) * L, cy + sn(ang - spread) * L).lineTo(cx + cs(ang + spread) * L, cy + sn(ang + spread) * L).close();
            g.radial(cx, cy, L, new int[]{a(p.a1, 0.30f), a(p.a0, 0.08f), a(p.a0, 0f)}, new float[]{0f, 0.4f, 1f});
            g.fill(); g.path(path);
        }
        glowSpot(g, cx, cy, card ? h * 0.6f : h * 1.4f, p.a2, 0.40f);
    }

    /** 1.19 Mahkota Emas (desain Nova 22:25): kartu hitam, gelombang sutra emas mengalir melintasi
     *  kartu, debu emas berkilau beterbangan. Pratinjau pil sama, lebih rapat. */
    static void mahkota(Nv145DiG g, float w, float h, float t, boolean card, Pal p, float dp) {
        glowSpot(g, w * 0.62f, h * 0.72f, card ? h * 0.85f : h * 1.5f, p.a0, 0.20f);
        glowSpot(g, w * 0.18f, h * 0.30f, card ? h * 0.55f : h * 1.1f, p.a1, 0.12f);
        Nv145DiG.P path = new Nv145DiG.P();
        int seg = card ? 56 : 40, bands = card ? 4 : 3;
        for (int k = bands - 1; k >= 0; k--) {
            float cy = h * ((card ? 0.50f : 0.46f) + 0.085f * k);
            float A = h * ((card ? 0.17f : 0.24f) - 0.02f * k);
            float thick = h * (card ? 0.16f : 0.22f) * (1f - 0.13f * k);
            float ph = t * (0.55f + 0.13f * k) + k * 1.9f;
            path.reset();
            for (int i = 0; i <= seg; i++) {
                float u = i / (float) seg, x = -w * 0.04f + w * 1.08f * u;
                float y = cy + A * sn(u * TAU * 1.05f - ph) + A * 0.35f * sn(u * TAU * 2.3f + ph * 1.4f);
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            for (int i = seg; i >= 0; i--) {
                float u = i / (float) seg, x = -w * 0.04f + w * 1.08f * u;
                float y = cy + thick + A * sn(u * TAU * 1.05f - ph + 0.55f) + A * 0.35f * sn(u * TAU * 2.3f + ph * 1.4f);
                path.lineTo(x, y);
            }
            path.close();
            float al = 0.34f - 0.055f * k;
            g.linear(0, cy - A, 0, cy + thick + A, new int[]{a(p.a1, 0f), a(p.a0, al), a(p.a2, al * 0.85f), a(p.a0, 0f)},
                    new float[]{0f, 0.38f, 0.62f, 1f});
            g.fill(); g.path(path);
        }
        // bright silk strands riding the waves
        for (int k = 0; k < (card ? 5 : 3); k++) {
            float cy = h * ((card ? 0.48f : 0.44f) + 0.075f * k);
            float A = h * (card ? 0.17f : 0.24f);
            float ph = t * (0.55f + 0.11f * k) + k * 1.7f;
            path.reset();
            for (int i = 0; i <= seg; i++) {
                float u = i / (float) seg, x = -w * 0.04f + w * 1.08f * u;
                float y = cy + A * sn(u * TAU * 1.05f - ph) + A * 0.35f * sn(u * TAU * 2.3f + ph * 1.4f);
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            g.linear(0, 0, w, 0, new int[]{a(p.a2, 0f), a(p.a2, 0.75f), a(p.a1, 0.9f), a(p.a2, 0f)},
                    new float[]{0f, 0.35f, 0.65f, 1f});
            g.stroke(Math.max(0.8f, 1.0f * dp));
            g.path(path);
        }
        // gold dust drifting up, twinkling
        int n = card ? 52 : 26;
        g.fill();
        for (int i = 0; i < n; i++) {
            float u = fr(t * (0.030f + 0.045f * rnd(i, 81)) + rnd(i, 82));
            float x = w * rnd(i, 83) + sn(t * 0.7f + i * 1.7f) * 6f * dp;
            float y = h * (1.04f - 1.12f * u);
            float fade = sn(u * (float) Math.PI);
            float tw = 0.55f + 0.45f * sn(t * (1.5f + 2f * rnd(i, 84)) + i);
            float rr = (0.55f + 1.25f * rnd(i, 85)) * dp * (card ? 1f : 0.8f);
            g.color(a(p.a0, 0.22f * fade * tw)); g.circle(x, y, rr * 3f);
            g.color(a(p.a2, 0.92f * fade * tw)); g.circle(x, y, rr);
        }
        sparkles(g, w, h, t, card, p.a2, dp, card ? 12 : 7);
    }

    /** Gold crown (orb Mahkota Emas th17). s = height. */
    static void crown(Nv145DiG g, float cx, float cy, float s, Pal p, float t, float al) {
        float w2 = s * 0.85f, top = cy - s * 0.45f, base = cy + s * 0.32f;
        Nv145DiG.P path = new Nv145DiG.P();
        path.moveTo(cx - w2, base).lineTo(cx - w2 * 1.05f, top + s * 0.18f).lineTo(cx - w2 * 0.55f, cy - s * 0.02f)
                .lineTo(cx - w2 * 0.30f, top).lineTo(cx, cy - s * 0.12f).lineTo(cx + w2 * 0.30f, top)
                .lineTo(cx + w2 * 0.55f, cy - s * 0.02f).lineTo(cx + w2 * 1.05f, top + s * 0.18f).lineTo(cx + w2, base).close();
        glowSpot(g, cx, cy, s * 1.2f, 0xFFFFD27A, 0.35f * al);
        g.alpha(al);
        g.linear(cx, top, cx, base, new int[]{0xFFFFF4C2, 0xFFFFC94D, 0xFFB57A12}, new float[]{0f, 0.5f, 1f});
        g.fill(); g.path(path);
        g.linear(cx - w2, 0, cx + w2, 0, new int[]{0xFFC48A1E, 0xFFFFE9A8, 0xFFC48A1E}, null);
        g.rrect(cx - w2 * 1.02f, base - s * 0.02f, cx + w2 * 1.02f, base + s * 0.16f, s * 0.05f);
        float[] gx = {-0.30f, 0f, 0.30f};
        for (int i = 0; i < 3; i++) {
            float tw = 0.7f + 0.3f * sn(t * 2f + i);
            g.color(a(0xFFE0113A, tw));   // 1.19 permata merah (desain Nova)
            g.circle(cx + w2 * gx[i], base + s * 0.07f, s * 0.045f);
        }
        g.color(0xFFFFF6D6);
        g.circle(cx - w2 * 0.30f, top, s * 0.05f); g.circle(cx + w2 * 0.30f, top, s * 0.05f);
        g.circle(cx - w2 * 1.05f, top + s * 0.18f, s * 0.04f); g.circle(cx + w2 * 1.05f, top + s * 0.18f, s * 0.04f);
        g.alpha(1f);
    }

    // ================================================================== emblem orb
    /** Round emblem at (cx, cy) radius r. Dinamis draws only a ring (the cover shows through). */
    static void orb(Nv145DiG g, float cx, float cy, float r, int th, float t, float dp) {
        Pal p = pal(th);
        if (th == Nv145DiPure.TH_DINAMIS) {
            g.color(0xCCFFFFFF); g.stroke(1.2f * dp); g.circle(cx, cy, r - 0.6f * dp);
            return;
        }
        glowSpot(g, cx, cy, r * 1.45f, p.e0, 0.45f);
        if (th == 17) {   // 1.19 desain Nova: mahkota emas permata merah di lingkaran sampul
            g.radial(cx, cy, r, new int[]{0xFF2A1D07, 0xFF120B02}, null);
            g.fill(); g.circle(cx, cy, r);
            g.save(); g.clipCircle(cx, cy, r);
            mahkota(g, cx + r, cy + r, t, false, p, dp);
            g.restore();
            crown(g, cx, cy + r * 0.06f, r * 1.18f, p, t, 1f);
            g.color(a(p.e0, 0.95f)); g.stroke(Math.max(1f, r * 0.06f)); g.circle(cx, cy, r - r * 0.03f);
        } else if (th >= 13 && th <= 15) {
            g.color(0xFF140C08); g.fill(); g.circle(cx, cy, r);
            g.save(); g.clipCircle(cx, cy, r);
            float s = r * 1.30f;
            g.emblem(th - 10, cx - s, cy - s, cx + s, cy + s, false);
            g.restore();
        } else if (th == Nv145DiPure.TH_OMBAK) {   // 1.23: water drop over a little sea filling the orb
            g.radial(cx - r * 0.3f, cy - r * 0.4f, r * 1.5f, new int[]{0xFF1B5C93, 0xFF07284F, 0xFF020E22}, new float[]{0f, 0.55f, 1f});
            g.fill(); g.circle(cx, cy, r);
            g.save(); g.clipCircle(cx, cy, r);
            Nv145DiG.P s = new Nv145DiG.P();
            for (int i = 0; i <= 16; i++) {
                float u = i / 16f, x = cx - r + 2 * r * u;
                float y = cy + r * 0.28f + r * 0.09f * sn(u * TAU * 1.1f - t * 2.2f);
                if (i == 0) s.moveTo(x, y); else s.lineTo(x, y);
            }
            s.lineTo(cx + r, cy + r).lineTo(cx - r, cy + r).close();
            g.linear(cx, cy, cx, cy + r, new int[]{p.a0, 0xFF0B5E99}, null);
            g.path(s);
            g.restore();
            float k = r * 0.50f, bob = sn(t * 1.6f) * r * 0.03f, dy = cy - r * 0.12f + bob;
            Nv145DiG.P d = new Nv145DiG.P();
            d.moveTo(cx, dy - k * 1.15f).cubicTo(cx + k * 0.25f, dy - k * 0.6f, cx + k * 0.82f, dy - k * 0.05f, cx + k * 0.82f, dy + k * 0.38f)
                    .cubicTo(cx + k * 0.82f, dy + k * 0.88f, cx + k * 0.42f, dy + k * 1.15f, cx, dy + k * 1.15f)
                    .cubicTo(cx - k * 0.42f, dy + k * 1.15f, cx - k * 0.82f, dy + k * 0.88f, cx - k * 0.82f, dy + k * 0.38f)
                    .cubicTo(cx - k * 0.82f, dy - k * 0.05f, cx - k * 0.25f, dy - k * 0.6f, cx, dy - k * 1.15f).close();
            g.linear(cx, dy - k, cx, dy + k, new int[]{0xFFFFFFFF, p.a2, 0xFF8FE6FF}, new float[]{0f, 0.45f, 1f});
            g.fill(); g.path(d);
            g.color(0xCC7AD7FF); g.circle(cx - k * 0.32f, dy + k * 0.42f, k * 0.17f);
            g.color(a(p.e1, 0.9f)); g.stroke(Math.max(1f, r * 0.07f)); g.circle(cx, cy, r - r * 0.035f);
        } else if (th == Nv145DiPure.TH_NEON) {
            g.color(0xFF06040F); g.fill(); g.circle(cx, cy, r);
            g.sweep(cx, cy, (t * 90f) % 360f, new int[]{p.a0, p.a1, p.a0}, null);
            g.stroke(2.4f * dp); g.circle(cx, cy, r - 1.6f * dp);
            // neon note
            float u = r * 0.36f;
            g.color(a(p.a1, 0.35f)); g.stroke(3.6f * dp);
            noteStroke(g, cx, cy, u);
            g.color(0xFFFFE6FA); g.stroke(1.3f * dp);
            noteStroke(g, cx, cy, u);
        } else {
            yinyang(g, cx, cy, r, (t * 24f) % 360f);
        }
    }

    static void noteStroke(Nv145DiG g, float cx, float cy, float u) {
        g.oval(cx - u * 1.35f, cy + u * 0.35f, cx - u * 0.15f, cy + u * 1.15f);
        g.line(cx - u * 0.2f, cy + u * 0.7f, cx - u * 0.2f, cy - u * 1.2f);
        g.line(cx - u * 0.2f, cy - u * 1.2f, cx + u * 1.0f, cy - u * 0.75f);
    }

    /** Classic yin-yang (white = yang) rotated by deg, with a soft pearl rim. */
    static void yinyang(Nv145DiG g, float cx, float cy, float r, float deg) {
        g.save();
        g.rotate(deg, cx, cy);
        g.color(0xFFF7F4FF); g.fill(); g.circle(cx, cy, r);
        Nv145DiG.P half = new Nv145DiG.P();
        half.ellipseArc(cx, cy, r, r, 0f, -90f, 180f, 28, true).close();   // right half
        g.color(0xFF0B0A16); g.path(half);
        g.color(0xFFF7F4FF); g.circle(cx, cy - r / 2f, r / 2f);
        g.color(0xFF0B0A16); g.circle(cx, cy + r / 2f, r / 2f);
        g.color(0xFF0B0A16); g.circle(cx, cy - r / 2f, r * 0.14f);
        g.color(0xFFF7F4FF); g.circle(cx, cy + r / 2f, r * 0.14f);
        g.restore();
        g.radial(cx - r * 0.35f, cy - r * 0.35f, r * 1.2f, new int[]{0x33FFFFFF, 0x00FFFFFF}, null);
        g.fill(); g.circle(cx, cy, r);
        g.sweep(cx, cy, deg, new int[]{0xFFB9A8FF, 0xFFFFFFFF, 0xFF8F7BFF, 0xFFB9A8FF}, null);
        g.stroke(Math.max(1f, r * 0.07f)); g.circle(cx, cy, r);
    }

    // ================================================================== waveform
    static final float[] WAVE = {0.32f, 0.5f, 0.72f, 0.55f, 1f, 0.6f, 0.78f, 0.5f, 0.3f};

    static void wave(Nv145DiG g, float w, float h, int th, float t, float energy, float dp) {
        Pal p = pal(th);
        int n = WAVE.length;
        float bw = w / (n * 1.8f), gap = (w - n * bw) / (n - 1);
        if (th == Nv145DiPure.TH_OMBAK) {   // 1.23: ripple waveform — a travelling swell runs through the bars, foam caps on top
            for (int i = 0; i < n; i++) {
                float s = 0.5f + 0.5f * sn(i * 0.8f - t * 5f);
                float bh = Math.max(bw, h * (0.22f + 0.72f * s * (0.3f + 0.7f * energy)));
                float x = i * (bw + gap), y0 = (h - bh) / 2f;
                g.linear(0, y0, 0, y0 + bh, new int[]{mix(p.a1, p.a2, s), p.a0, mix(p.a0, 0xFF0B5E99, 0.4f)}, new float[]{0f, 0.5f, 1f});
                g.fill(); g.rrect(x, y0, x + bw, y0 + bh, bw / 2f);
                g.color(a(p.a2, 0.6f + 0.4f * s)); g.circle(x + bw / 2f, y0 + bw / 2f, bw * 0.42f);
            }
            return;
        }
        g.linear(0, 0, w, 0, th == Nv145DiPure.TH_NEON ? new int[]{p.a0, p.a1} : new int[]{p.a1, p.a2, p.a1}, null);
        g.fill();
        for (int i = 0; i < n; i++) {
            float s = 0.55f + 0.45f * sn(t * (4.2f + i * 0.9f) + i * 1.7f) * sn(t * (1.7f + i * 0.4f) + i);
            float bh = Math.max(bw, h * WAVE[i] * (0.25f + 0.75f * energy * (0.45f + 0.55f * s)));
            float x = i * (bw + gap);
            g.rrect(x, (h - bh) / 2f, x + bw, (h + bh) / 2f, bw / 2f);
        }
    }

    // ================================================================== progress
    /** Track + gradient fill + themed thumb. thin = pill bottom line (fill only). */
    static void progress(Nv145DiG g, float w, float h, int th, float frac, float t, boolean thin, float dp) {
        Pal p = pal(th);
        frac = Math.max(0f, Math.min(1f, frac));
        if (thin) {
            float inset = h * 6f, x1 = inset + (w - 2 * inset) * frac;
            g.linear(inset, 0, Math.max(inset + 1, x1), 0, new int[]{a(p.a0, 0.7f), p.a2}, null);
            g.fill(); g.rrect(inset, 0, Math.max(inset + h, x1), h, h / 2f);
            return;
        }
        float th2 = 3.2f * dp, cy = h / 2f, R = Math.min(h / 2f, 7.5f * dp);
        float l = R, rr = w - R, x = l + (rr - l) * frac;
        g.color(0x33FFFFFF); g.fill(); g.rrect(l, cy - th2 / 2f, rr, cy + th2 / 2f, th2 / 2f);
        if (x > l + 1) {
            g.color(a(p.a0, 0.25f)); g.rrect(l, cy - th2 * 1.3f, x, cy + th2 * 1.3f, th2 * 1.3f);
            g.linear(l, 0, x, 0, new int[]{a(p.a0, 0.85f), p.a2}, null);
            g.rrect(l, cy - th2 / 2f, x, cy + th2 / 2f, th2 / 2f);
        }
        thumb(g, x, cy, R, th, t, dp);
    }

    static void thumb(Nv145DiG g, float x, float y, float R, int th, float t, float dp) {
        Pal p = pal(th);
        glowSpot(g, x, y, R * 2.0f, p.e0, 0.55f);
        if (th == Nv145DiPure.TH_YINYANG) { yinyang(g, x, y, R * 0.92f, (t * 60f) % 360f); return; }
        if (th == Nv145DiPure.TH_OMBAK) {   // 1.23: water-drop thumb
            Nv145DiG.P d = new Nv145DiG.P();
            float k = R * 0.85f;
            d.moveTo(x, y - k * 1.15f).cubicTo(x + k * 0.3f, y - k * 0.55f, x + k * 0.8f, y, x + k * 0.8f, y + k * 0.3f)
                    .cubicTo(x + k * 0.8f, y + k * 0.8f, x + k * 0.4f, y + k * 1.0f, x, y + k * 1.0f)
                    .cubicTo(x - k * 0.4f, y + k * 1.0f, x - k * 0.8f, y + k * 0.8f, x - k * 0.8f, y + k * 0.3f)
                    .cubicTo(x - k * 0.8f, y, x - k * 0.3f, y - k * 0.55f, x, y - k * 1.15f).close();
            g.linear(x, y - k, x, y + k, new int[]{0xFFFFFFFF, p.a0}, null); g.fill(); g.path(d);
            g.color(0xAAFFFFFF); g.circle(x - k * 0.3f, y + k * 0.35f, k * 0.16f);
            return;
        }
        g.color(p.a2); g.fill(); g.circle(x, y, R * 0.62f);
        g.color(a(p.a0, 0.9f)); g.stroke(1.4f * dp); g.circle(x, y, R * 0.82f);
    }

    // ================================================================== icons (white, on dark bodies)
    static final int IC_PREV = 0, IC_PLAY = 1, IC_PAUSE = 2, IC_NEXT = 3, IC_AI = 5, IC_LYR = 6;

    /** glass: 0 none, 1 glass circle, 2 glass pill (play/pause). */
    static void icon(Nv145DiG g, float w, float h, int kind, int glass, int th, float t, float dp) {
        Pal p = pal(th);
        float cx = w / 2f, cy = h / 2f, s = Math.min(w, h);
        if (glass == 1) {
            float r = s / 2f - dp;
            g.radial(cx, cy - r * 0.4f, r * 1.4f, new int[]{0x40FFFFFF, 0x14FFFFFF}, null);
            g.fill(); g.circle(cx, cy, r);
            g.color(a(p.e1, 0.55f)); g.stroke(1f * dp); g.circle(cx, cy, r);
        } else if (glass == 2) {
            float hw = Math.min(w / 2f - dp, s * 0.9f), hh = h / 2f - dp;
            g.linear(0, cy - hh, 0, cy + hh, new int[]{0x45FFFFFF, 0x12FFFFFF}, null);
            g.fill(); g.rrect(cx - hw, cy - hh, cx + hw, cy + hh, hh);
            g.color(a(p.e1, 0.6f)); g.stroke(1f * dp); g.rrect(cx - hw, cy - hh, cx + hw, cy + hh, hh);
        }
        float u = s * (glass == 0 ? 0.18f : 0.16f);
        Nv145DiG.P q = new Nv145DiG.P();
        g.color(0xFFFFFFFF); g.fill();
        switch (kind) {
            case IC_PLAY:
                q.moveTo(cx - u * 0.8f, cy - u * 1.15f).lineTo(cx + u * 1.2f, cy).lineTo(cx - u * 0.8f, cy + u * 1.15f).close();
                g.path(q); break;
            case IC_PAUSE:
                g.rrect(cx - u * 0.95f, cy - u * 1.1f, cx - u * 0.3f, cy + u * 1.1f, u * 0.22f);
                g.rrect(cx + u * 0.3f, cy - u * 1.1f, cx + u * 0.95f, cy + u * 1.1f, u * 0.22f);
                break;
            case IC_PREV: case IC_NEXT: {
                float d = kind == IC_NEXT ? 1f : -1f;
                q.moveTo(cx - d * u * 0.95f, cy - u).lineTo(cx + d * u * 0.55f, cy).lineTo(cx - d * u * 0.95f, cy + u).close();
                g.path(q);
                float bx = cx + d * u * 0.78f;
                g.rrect(bx - u * 0.17f, cy - u, bx + u * 0.17f, cy + u, u * 0.1f);
                break; }
            case IC_AI: {
                float r = u * 1.35f, k = r * 0.2f;
                q.moveTo(cx, cy - r).quadTo(cx + k, cy - k, cx + r, cy).quadTo(cx + k, cy + k, cx, cy + r).quadTo(cx - k, cy + k, cx - r, cy).quadTo(cx - k, cy - k, cx, cy - r).close();
                g.linear(cx - r, cy - r, cx + r, cy + r, new int[]{0xFF8FE8FF, 0xFFC7A6FF, 0xFFFFB3DE}, null);
                g.path(q);
                star4(g, cx + r * 0.85f, cy - r * 0.8f, r * 0.32f, 0xFFFFE08A);
                break; }
            case IC_LYR: {   // 1.10 vc47: lyrics icon = music note + text lines (was a chat bubble)
                float nx = cx - u * 0.75f, hr = u * 0.42f;           // note head centre x / radius
                float hy = cy + u * 0.72f, top = cy - u * 1.15f;
                g.color(0xFFFFFFFF); g.fill();
                g.oval(nx - hr * 1.2f, hy - hr * 0.85f, nx + hr * 0.75f, hy + hr * 0.85f);
                g.rect(nx + hr * 0.45f, top, nx + hr * 0.75f, hy);
                q.moveTo(nx + hr * 0.75f, top).quadTo(nx + hr * 2.1f, top + u * 0.35f, nx + hr * 1.7f, top + u * 0.95f)
                        .quadTo(nx + hr * 1.6f, top + u * 0.55f, nx + hr * 0.75f, top + u * 0.5f).close();
                g.path(q);
                g.stroke(1.3f * dp);
                float lx = cx + u * 0.05f;
                g.line(lx, cy - u * 0.75f, cx + u * 1.3f, cy - u * 0.75f);
                g.line(lx, cy, cx + u * 1.3f, cy);
                g.line(lx, cy + u * 0.75f, cx + u * 0.85f, cy + u * 0.75f);
                break; }
        }
    }

    // ================================================================== battery (1.23 C19, Tempel samping card)
    /** Battery glyph, h = body height; state 0 normal / 1 low / 2 charging (bolt); pct < 0 = unknown (outline only). */
    static void battery(Nv145DiG g, float x, float y, float h, int pct, int state, int th, float dp) {
        Pal p = pal(th);
        float w = h * 1.9f, sw = Math.max(0.9f * dp, h * 0.12f), r = h * 0.24f;
        g.color(0xEEFFFFFF); g.stroke(sw); g.rrect(x + sw / 2f, y + sw / 2f, x + w - sw / 2f, y + h - sw / 2f, r);
        g.fill(); g.rrect(x + w + sw * 0.4f, y + h * 0.30f, x + w + sw * 0.4f + h * 0.16f, y + h * 0.70f, h * 0.06f);
        if (pct >= 0) {
            float in = sw + Math.max(0.6f * dp, h * 0.08f), fw = (w - 2 * in) * Math.max(0.06f, pct / 100f);
            int c = state == 1 ? 0xFFFF5A5F : state == 2 ? 0xFF6BF0A0 : th == Nv145DiPure.TH_DINAMIS ? 0xFFFFFFFF : mix(p.a2, 0xFF6BF0A0, 0.65f);
            g.color(c); g.rrect(x + in, y + in, x + in + fw, y + h - in, r * 0.5f);
        }
        if (state == 2) {   // charging bolt over the middle
            Nv145DiG.P q = new Nv145DiG.P();
            float cx = x + w / 2f, cy = y + h / 2f, u = h * 0.42f;
            q.moveTo(cx + u * 0.15f, cy - u).lineTo(cx - u * 0.55f, cy + u * 0.12f).lineTo(cx - u * 0.02f, cy + u * 0.12f)
                    .lineTo(cx - u * 0.18f, cy + u).lineTo(cx + u * 0.55f, cy - u * 0.15f).lineTo(cx + u * 0.02f, cy - u * 0.15f).close();
            g.color(0xFF0A1A12); g.stroke(sw * 0.9f); g.path(q);
            g.color(0xFFFFFFFF); g.fill(); g.path(q);
        }
    }

    // ================================================================== lock badge (settings chips)
    static void lock(Nv145DiG g, float cx, float cy, float s, int col, float dp) {
        g.color(col); g.stroke(Math.max(1.2f, s * 0.13f));
        Nv145DiG.P q = new Nv145DiG.P();
        q.ellipseArc(cx, cy - s * 0.05f, s * 0.28f, s * 0.32f, 0f, 180f, 180f, 16, true);
        g.path(q);
        g.fill(); g.rrect(cx - s * 0.42f, cy - s * 0.05f, cx + s * 0.42f, cy + s * 0.5f, s * 0.1f);
    }
}
