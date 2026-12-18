package com.novarion.app.nv;

import android.view.animation.Interpolator;

/**
 * NovarioN 1.23 r18-perf (worker C, NOTES-169-perf.md): shared spring interpolator for
 * Dynamic Island expand/collapse, top-panel grow and snap-back. One stateless instance
 * (no per-animation allocation); maths in Nv169PerfPure.springEase.
 */
public final class Nv169Perf {
    private Nv169Perf() {}

    public static final Interpolator SPRING = new Interpolator() {
        @Override public float getInterpolation(float t) { return Nv169PerfPure.springEase(t); }
    };
}
