package com.novarion.app.nv;

import android.view.animation.Interpolator;


public final class Nv169Perf {
    private Nv169Perf() {}

    public static final Interpolator SPRING = new Interpolator() {
        @Override public float getInterpolation(float t) { return Nv169PerfPure.springEase(t); }
    };
}
