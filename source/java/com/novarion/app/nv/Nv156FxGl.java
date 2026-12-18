package com.novarion.app.nv;

import android.opengl.GLES20;
import android.util.Log;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * NovarioN 1.23 r5 (fx, item 9): GLES 2 post-processing of the 14 new effects on the WHOLE composed frame.
 * Used by both the export (inside Nv121Export's EGL context, via {@link #take}) and the editor preview (own pbuffer context
 * in Nv156FxPv), with the same shaders (Nv156FxSh) and the same pass pipeline — preview == export, any size up to 4K.
 * GPU memory: two full-size RGBA targets (+ a small blur chain); no full-size Java bitmaps (no OOM risk at 4K).
 * Pipeline: begin() binds target A (the caller composes the frame into it) → end(): blur chain if needed → effect passes
 * ping-pong A/B → last pass into the destination framebuffer (0 = encoder surface in the export).
 */
public final class Nv156FxGl {
    static final String TAG = "Nv156FxGl";

    // ------------------------------------------------------------------ export hand-over (same worker thread)
    static final ThreadLocal<Nv156FxSet> ARMED = new ThreadLocal<Nv156FxSet>();

    /** Nv122Ed.export (worker thread, right before Nv121Export.run): settings of this export (copy; null/none = no effects). */
    public static void arm(Nv122Fx fx) {
        try {
            Nv156FxSet x = fx == null || fx.x == null ? null : fx.x.copy();
            if (x != null && !x.any()) x = null;
            if (x == null) ARMED.remove(); else ARMED.set(x);
        } catch (Throwable e) { ARMED.remove(); }
    }

    /**
     * Nv121Export.run (inside its EGL context, after glViewport): returns the post-processor for this export, or null when
     * nothing is armed / the GPU can't do it (then the export runs exactly as before). Consumes the armed settings, so a later
     * export on the same thread (e.g. Poster) never inherits them.
     */
    public static Nv156FxGl take(int W, int H) {
        Nv156FxSet x = ARMED.get();
        ARMED.remove();
        if (x == null || !x.any()) return null;
        try {
            Nv156FxGl g = new Nv156FxGl(W, H);
            if (!g.ok) { g.release(); return null; }
            g.set = x;
            return g;
        } catch (Throwable e) { Log.w(TAG, "take", e); return null; }
    }

    // ------------------------------------------------------------------ instance
    final int W, H;
    boolean ok;
    Nv156FxSet set;
    final int[] fbo = new int[2], tex = new int[2];
    int[] chainFbo = new int[0], chainTex = new int[0];
    int[][] chain = new int[0][];
    int blurFbo2, blurTex2;
    final int[] prog = new int[Nv156FxPure.N];
    final boolean[] progBad = new boolean[Nv156FxPure.N];
    int pCopy, pDown, pBlur;

    static final FloatBuffer POS = fb(new float[]{-1, -1, 1, -1, -1, 1, 1, 1});
    static final FloatBuffer UV = fb(new float[]{0, 0, 1, 0, 0, 1, 1, 1});
    /** Bitmap upload (row 0 = top) drawn upright into A: v flipped. */
    static final FloatBuffer UV_FLIP = fb(new float[]{0, 1, 1, 1, 0, 0, 1, 0});

    public Nv156FxGl(int W, int H) {
        this.W = W; this.H = H;
        int[] mx = new int[1];
        GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, mx, 0);
        if (!Nv156FxPure.fits(W, H, mx[0] <= 0 ? 4096 : mx[0])) { Log.w(TAG, "frame " + W + "x" + H + " > max texture " + mx[0]); return; }
        for (int i = 0; i < 2; i++) { int[] r = target(W, H); if (r == null) { ok = false; return; } fbo[i] = r[0]; tex[i] = r[1]; }
        pCopy = program(Nv156FxSh.fsCopy());
        ok = pCopy != 0;
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
    }

    static FloatBuffer fb(float[] a) {
        FloatBuffer b = ByteBuffer.allocateDirect(a.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        b.put(a).position(0); return b;
    }

    static int[] target(int w, int h) {
        int[] t = new int[1], f = new int[1];
        GLES20.glGenTextures(1, t, 0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t[0]);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null);
        GLES20.glGenFramebuffers(1, f, 0);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, f[0]);
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, t[0], 0);
        int st = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0);
        if (st != GLES20.GL_FRAMEBUFFER_COMPLETE || GLES20.glGetError() == GLES20.GL_OUT_OF_MEMORY) {
            Log.w(TAG, "fbo " + w + "x" + h + " status " + st);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
            GLES20.glDeleteFramebuffers(1, f, 0); GLES20.glDeleteTextures(1, t, 0);
            return null;
        }
        return new int[]{f[0], t[0]};
    }

    static int shader(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src); GLES20.glCompileShader(s);
        int[] ok = new int[1]; GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) { Log.w(TAG, "shader: " + GLES20.glGetShaderInfoLog(s)); GLES20.glDeleteShader(s); return 0; }
        return s;
    }

    /** 0 when the program doesn't compile/link on this GPU (that effect is then skipped, the frame still goes out). */
    static int program(String fs) {
        int v = shader(GLES20.GL_VERTEX_SHADER, Nv156FxSh.VS), f = shader(GLES20.GL_FRAGMENT_SHADER, fs);
        if (v == 0 || f == 0) return 0;
        int p = GLES20.glCreateProgram();
        GLES20.glAttachShader(p, v); GLES20.glAttachShader(p, f);
        GLES20.glLinkProgram(p);
        GLES20.glDeleteShader(v); GLES20.glDeleteShader(f);
        int[] ok = new int[1]; GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0);
        if (ok[0] == 0) { Log.w(TAG, "link: " + GLES20.glGetProgramInfoLog(p)); GLES20.glDeleteProgram(p); return 0; }
        return p;
    }

    int fx(int id) {
        if (progBad[id]) return 0;
        if (prog[id] == 0) { prog[id] = program(Nv156FxSh.fs(id)); if (prog[id] == 0) progBad[id] = true; }
        return prog[id];
    }

    /** Export: the caller composes the frame into target A from here on (same viewport W×H). */
    public void begin() {
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fbo[0]);
        GLES20.glViewport(0, 0, W, H);
    }

    /** Preview: puts a bitmap texture (row 0 = top) upright into A. */
    public void loadUpright(int srcTex) {
        begin();
        GLES20.glDisable(GLES20.GL_BLEND);
        draw(pCopy, srcTex, 0, UV_FLIP, W, H, 0, 0);
    }

    /** Export: applies the effects of {@link #set} at time ms and writes the result into framebuffer dst (0 = encoder). */
    public void end(long ms) { end(ms, set, 0); }

    /** Applies settings x (any enabled ids, render order) at video time ms; result in dst. Restores fb dst, viewport, unit 0. */
    public void end(long ms, Nv156FxSet x, int dst) {
        try {
            GLES20.glDisable(GLES20.GL_BLEND);
            int[] plan = x == null ? new int[0] : Nv156FxPure.plan(x.on);
            float T = Nv156FxPure.seconds(ms);
            int blur = Nv156FxPure.planNeedsBlur(plan) ? blur(tex[0]) : 0;
            int in = 0;
            // drop effects whose program failed (frame is never lost)
            int n = 0; for (int id : plan) if (fx(id) != 0) n++;
            if (n == 0) { GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, dst); GLES20.glViewport(0, 0, W, H); draw(pCopy, tex[0], 0, UV, W, H, 0, 0); }
            int k = 0;
            for (int id : plan) {
                int p = fx(id);
                if (p == 0) continue;
                boolean last = ++k == n;
                int out = last ? dst : fbo[1 - in];
                GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, out);
                GLES20.glViewport(0, 0, W, H);
                draw(p, tex[in], blur != 0 ? blur : tex[in], UV, W, H, T, x.amt[id]);
                if (!last) in = 1 - in;
            }
        } catch (Throwable e) {
            Log.w(TAG, "end", e);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, dst); GLES20.glViewport(0, 0, W, H);
            draw(pCopy, tex[0], 0, UV, W, H, 0, 0);
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, dst);
        GLES20.glViewport(0, 0, W, H);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1); GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
    }

    /** Small blurred copy of texture src (W×H): halving chain to short side 270 px, then 9-tap H + V. Returns its texture. */
    int blur(int src) {
        if (chain.length == 0) {
            chain = Nv156FxPure.downChain(W, H);
            chainFbo = new int[chain.length]; chainTex = new int[chain.length];
            for (int i = 0; i < chain.length; i++) { int[] r = target(chain[i][0], chain[i][1]); if (r == null) { chain = new int[0][]; return 0; } chainFbo[i] = r[0]; chainTex[i] = r[1]; }
            int[] last = chain[chain.length - 1];
            int[] r2 = target(last[0], last[1]); if (r2 == null) { chain = new int[0][]; return 0; }
            blurFbo2 = r2[0]; blurTex2 = r2[1];
            pDown = program(Nv156FxSh.fsDown()); pBlur = program(Nv156FxSh.fsBlur());
        }
        if (pDown == 0 || pBlur == 0) return 0;
        int cur = src, cw = W, ch = H;
        for (int i = 0; i < chain.length; i++) {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, chainFbo[i]);
            GLES20.glViewport(0, 0, chain[i][0], chain[i][1]);
            drawR(pDown, cur, cw, ch, 0, 0);
            cur = chainTex[i]; cw = chain[i][0]; ch = chain[i][1];
        }
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, blurFbo2);
        drawR(pBlur, cur, cw, ch, 0f, 1f);   // K = 1 (x), T = 0 → horizontal  (uniform order: K, T)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, chainFbo[chain.length - 1]);
        drawR(pBlur, blurTex2, cw, ch, 1f, 0f);   // vertical
        return chainTex[chain.length - 1];
    }

    /** Pass with R = (rw, rh), T = t, K = k. Note argument order of the blur calls: t then k. */
    void drawR(int p, int src, int rw, int rh, float t, float k) {
        // blur: horizontal = K 1 / T 0 ; called as drawR(p, src, w, h, T, K)
        draw(p, src, 0, UV, rw, rh, t, k);
    }

    void draw(int p, int s, int b, FloatBuffer uv, int rw, int rh, float T, float K) {
        GLES20.glUseProgram(p);
        int aPos = GLES20.glGetAttribLocation(p, "aPos"), aTex = GLES20.glGetAttribLocation(p, "aTex");
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 0, POS);
        GLES20.glEnableVertexAttribArray(aTex);
        GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 0, uv);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE1);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, b != 0 ? b : s);
        GLES20.glUniform1i(GLES20.glGetUniformLocation(p, "b"), 1);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, s);
        GLES20.glUniform1i(GLES20.glGetUniformLocation(p, "s"), 0);
        GLES20.glUniform2f(GLES20.glGetUniformLocation(p, "R"), rw, rh);
        GLES20.glUniform1f(GLES20.glGetUniformLocation(p, "T"), T);
        GLES20.glUniform1f(GLES20.glGetUniformLocation(p, "K"), K);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
    }

    public void release() {
        try {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
            for (int i = 0; i < 2; i++) { if (fbo[i] != 0) GLES20.glDeleteFramebuffers(1, fbo, i); if (tex[i] != 0) GLES20.glDeleteTextures(1, tex, i); }
            if (chainFbo.length > 0) { GLES20.glDeleteFramebuffers(chainFbo.length, chainFbo, 0); GLES20.glDeleteTextures(chainTex.length, chainTex, 0); }
            if (blurFbo2 != 0) { GLES20.glDeleteFramebuffers(1, new int[]{blurFbo2}, 0); GLES20.glDeleteTextures(1, new int[]{blurTex2}, 0); }
            for (int p : prog) if (p != 0) GLES20.glDeleteProgram(p);
            if (pCopy != 0) GLES20.glDeleteProgram(pCopy);
            if (pDown != 0) GLES20.glDeleteProgram(pDown);
            if (pBlur != 0) GLES20.glDeleteProgram(pBlur);
        } catch (Throwable ignored) {}
        ok = false;
    }
}
