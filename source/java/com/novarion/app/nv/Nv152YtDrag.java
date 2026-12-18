package com.novarion.app.nv;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewParent;

/**
 * 1.23 vc23 worker "yt" (C5b, Nova 21:58 "Ya benar"): drag for the two floating tiles — the YouTube tile on music Beranda
 * and the NovarioN return tile inside the YouTube mode. A tap still opens (performClick -> the tile's own click listener);
 * a move beyond the touch slop drags the tile; on release it is clamped inside the allowed area ("snap inside the screen")
 * and its position is stored as fractions of the free area (prefs, survives restarts / rotation / other screen sizes).
 * There is no remove / dismiss gesture at all: the tile can never leave the screen.
 * Positions are translationX/Y of a view laid out at the top-left of its parent.
 */
final class Nv152YtDrag implements View.OnTouchListener {
    /** Allowed translation range {minX, maxX, minY, maxY} in the parent's coordinates (computed on demand: sizes change). */
    interface Bounds { int[] get(View v); }

    final View v; final String kx, ky; final Bounds bounds;
    final float slop;
    float downX, downY, startTx, startTy, baseZ;
    boolean down, dragging;

    Nv152YtDrag(View v, String kx, String ky, Bounds b) {
        this.v = v; this.kx = kx; this.ky = ky; this.bounds = b;
        slop = ViewConfiguration.get(v.getContext()).getScaledTouchSlop() * 1.2f;
        v.setOnTouchListener(this);
    }

    /** true when the user has dragged this tile before (the caller then uses position() instead of its automatic default). */
    boolean saved() {
        try { return Nv152Yt.prefs().getFloat(kx, -1f) >= 0f && Nv152Yt.prefs().getFloat(ky, -1f) >= 0f; } catch (Throwable t) { return false; }
    }

    boolean busy() { return down; }

    /** Apply the stored position (clamped to the current bounds). No-op when never dragged or while the finger is down. */
    boolean apply() {
        if (down || !saved()) return false;
        int[] b = bounds.get(v);
        if (b == null) return false;
        float fx = Nv152Yt.prefs().getFloat(kx, 0f), fy = Nv152Yt.prefs().getFloat(ky, 0f);
        v.setTranslationX(Nv152YtPure.fromFrac(fx, b[0], b[1]));
        v.setTranslationY(Nv152YtPure.fromFrac(fy, b[2], b[3]));
        return true;
    }

    @Override public boolean onTouch(View view, MotionEvent e) {
        try {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    down = true; dragging = false;
                    downX = e.getRawX(); downY = e.getRawY();
                    startTx = v.getTranslationX(); startTy = v.getTranslationY();
                    baseZ = v.getTranslationZ();
                    v.animate().cancel();
                    v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(80).start();
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    if (!down) return true;
                    float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                    if (!dragging && Nv152YtPure.isDrag(dx, dy, slop)) {
                        dragging = true;
                        ViewParent pp = v.getParent();
                        if (pp != null) pp.requestDisallowInterceptTouchEvent(true);
                        v.animate().cancel();
                        v.animate().scaleX(1.08f).scaleY(1.08f).setDuration(90).start();
                        v.setTranslationZ(baseZ + Nv140UiKit.dp(v.getContext(), 6));
                    }
                    if (dragging) {
                        int[] b = bounds.get(v);
                        float tx = startTx + dx, ty = startTy + dy;
                        if (b != null) {   // follow the finger, softly limited at the edges
                            tx = Nv152YtPure.clamp(Math.round(tx), b[0] - 24, b[1] + 24);
                            ty = Nv152YtPure.clamp(Math.round(ty), b[2] - 24, b[3] + 24);
                        }
                        v.setTranslationX(tx); v.setTranslationY(ty);
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    boolean wasDrag = dragging, tap = e.getActionMasked() == MotionEvent.ACTION_UP && !dragging && down;
                    down = false; dragging = false;
                    v.animate().cancel();
                    if (wasDrag) {
                        int[] b = bounds.get(v);
                        int tx = Math.round(v.getTranslationX()), ty = Math.round(v.getTranslationY());
                        if (b != null) {
                            tx = Nv152YtPure.clamp(tx, b[0], b[1]);
                            ty = Nv152YtPure.clamp(ty, b[2], b[3]);
                            try {
                                Nv152Yt.prefs().edit().putFloat(kx, Nv152YtPure.toFrac(tx, b[0], b[1])).putFloat(ky, Nv152YtPure.toFrac(ty, b[2], b[3])).apply();
                            } catch (Throwable ignored) {}
                        }
                        v.setTranslationZ(baseZ);
                        v.animate().translationX(tx).translationY(ty).scaleX(1f).scaleY(1f).setDuration(160).start();
                    } else {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                        if (tap) v.performClick();
                    }
                    return true;
                }
                default: return true;
            }
        } catch (Throwable t) { down = false; dragging = false; return false; }
    }
}
