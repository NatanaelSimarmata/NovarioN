package com.novarion.app.nv;


final class Nv153DiTopArt {

    private static final float[] POS_PANEL = {0f, 0.55f, 1f};
    private static final Nv145DiG.P SQUIG_Q = new Nv145DiG.P();
    private Nv153DiTopArt() {}

    static final float K = 0.5523f;


    static Nv145DiG.P outline(Nv145DiG.P p, float w, float h, float f, float rb, boolean open) {
        float L = f, R = w - f;
        rb = Math.max(0f, Math.min(rb, Math.min((R - L) / 2f, h - f)));
        p.reset();
        if (open) p.moveTo(0, 0); else { p.moveTo(0, 0); p.lineTo(w, 0); }
        if (open) {

            p.cubicTo(f * K, 0, L, f - f * K, L, f);
            p.lineTo(L, h - rb);
            p.cubicTo(L, h - rb + rb * K, L + rb - rb * K, h, L + rb, h);
            p.lineTo(R - rb, h);
            p.cubicTo(R - rb + rb * K, h, R, h - rb + rb * K, R, h - rb);
            p.lineTo(R, f);
            p.cubicTo(R, f - f * K, w - f * K, 0, w, 0);
            return p;
        }

        p.cubicTo(w - f * K, 0, R, f - f * K, R, f);
        p.lineTo(R, h - rb);
        p.cubicTo(R, h - rb + rb * K, R - rb + rb * K, h, R - rb, h);
        p.lineTo(L + rb, h);
        p.cubicTo(L + rb - rb * K, h, L, h - rb + rb * K, L, h - rb);
        p.lineTo(L, f);
        p.cubicTo(L, f - f * K, f * K, 0, 0, 0);
        p.close();
        return p;
    }


    static Nv145DiG.P fillets(Nv145DiG.P p, float w, float f) {
        float L = f, R = w - f;
        p.reset();
        p.moveTo(0, 0).lineTo(L + 1, 0).lineTo(L + 1, f).lineTo(L, f).cubicTo(L, f - f * K, f * K, 0, 0, 0).close();
        p.moveTo(w, 0).cubicTo(w - f * K, 0, R, f - f * K, R, f).lineTo(R - 1, f).lineTo(R - 1, 0).close();
        return p;
    }

    final static class Cache { final Nv145DiG.P a = new Nv145DiG.P(), b = new Nv145DiG.P(); }


    static void panel(Nv145DiG g, Cache c, float w, float h, float f, float rb, int th, float t, float energy, float dp) {
        if (w <= 2 * f || h <= f) return;
        Nv145DiArt.Pal p = Nv145DiArt.pal(th);
        float bw = w - 2 * f;

        g.color(0x40000000); g.stroke(4f * dp);
        g.path(outline(c.a, w, h, f, rb, true));

        g.linear(f, -rb, f + bw, h, new int[]{p.b0, p.b1, p.b2}, POS_PANEL);
        g.fill(); g.path(fillets(c.b, w, f));

        g.save();
        g.translate(f, -rb);
        Nv145DiArt.body(g, bw, h + rb, rb, th, t, true, energy, dp);
        g.restore();

        boolean din = th == Nv145DiPure.TH_DINAMIS, neon = th == Nv145DiPure.TH_NEON;
        float sw = (din || neon ? 1.6f : 1.2f) * dp;
        g.color(Nv145DiArt.a(p.e0, din ? 0.75f : 0.6f)); g.stroke(sw);
        Nv145DiG.P q = c.b;
        q.reset();
        q.moveTo(0, sw / 2f).cubicTo(f * K, sw / 2f, f - sw / 2f, f - f * K, f - sw / 2f, f + 1);
        g.path(q);
        q.reset();
        q.moveTo(w, sw / 2f).cubicTo(w - f * K, sw / 2f, w - f + sw / 2f, f - f * K, w - f + sw / 2f, f + 1);
        g.path(q);
        if (din) {
            g.color(0x22FFFFFF); g.stroke(5f * dp);
            q.reset(); q.moveTo(0, 0).cubicTo(f * K, 0, f, f - f * K, f, f + 2); g.path(q);
            q.reset(); q.moveTo(w, 0).cubicTo(w - f * K, 0, w - f, f - f * K, w - f, f + 2); g.path(q);
        }
    }


    static void pill(Nv145DiG g, float w, float h, int th, float t, float dp) {
        Nv145DiArt.Pal p = Nv145DiArt.pal(th);
        float r = h / 2f;
        g.color(0xFF000000); g.fill(); g.rrect(0, 0, w, h, r);
        g.linear(0, 0, 0, h, new int[]{0x14FFFFFF, 0x00FFFFFF}, null); g.fill(); g.rrect(0, 0, w, h * 0.5f, Math.min(r, h * 0.25f));
        float sw = 1f * dp;
        g.color(Nv145DiArt.a(th == Nv145DiPure.TH_DINAMIS ? 0xFFFFFFFF : p.e0, 0.30f)); g.stroke(sw);
        g.rrect(sw / 2f, sw / 2f, w - sw / 2f, h - sw / 2f, r - sw / 2f);
    }


    static void squiggle(Nv145DiG g, float w, float h, int th, float t, float energy, float dp) {
        Nv145DiArt.Pal p = Nv145DiArt.pal(th);
        Nv145DiG.P q = SQUIG_Q; q.reset();
        int seg = 24;
        float amp = h * 0.32f, ph = t * 3.2f * (0.3f + 0.7f * energy);
        for (int i = 0; i <= seg; i++) {
            float u = i / (float) seg, x = dp + (w - 2 * dp) * u;
            float y = h / 2f + amp * (float) Math.sin(u * Math.PI * 2.2 + ph) * (0.55f + 0.45f * (float) Math.sin(u * Math.PI));
            if (i == 0) q.moveTo(x, y); else q.lineTo(x, y);
        }
        g.color(Nv145DiArt.a(th == Nv145DiPure.TH_DINAMIS ? 0xFFFFFFFF : p.a0, 0.35f)); g.stroke(4.5f * dp); g.path(q);
        g.color(th == Nv145DiPure.TH_DINAMIS ? 0xFFFFFFFF : p.a0); g.stroke(2.2f * dp); g.path(q);
    }
}
