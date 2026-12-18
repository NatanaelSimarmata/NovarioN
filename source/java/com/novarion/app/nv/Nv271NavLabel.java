package com.novarion.app.nv;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Build;
import android.util.DisplayMetrics;
import java.lang.reflect.Method;
import java.util.HashMap;


public final class Nv271NavLabel {
    private Nv271NavLabel() {}

    static final float MAX_SP = 10f;
    static final float MIN_SP = 6f;

    static final float DEFAULT_FACTOR = 1.0625f;

    static final float SAFETY = 1.03f;

    private static final HashMap<String, Float> CACHE = new HashMap<>();
    private static Object jakarta;
    private static boolean jakartaTried;


    static float slotDp(float screenDp) {
        float slot = (screenDp - 24f - 8f) / 5f - 2f;
        return slot < 24f ? 24f : slot;
    }


    static float composeScreenDp(float systemScreenDp, float factor) {
        float f = factor > 0.5f && factor < 2f ? factor : DEFAULT_FACTOR;
        return systemScreenDp / f;
    }


    static float appFactor() {
        try {
            float f = Nv157Set.density();
            if (f > 0.5f && f < 2f) return f;
        } catch (Throwable ignored) {}
        return DEFAULT_FACTOR;
    }


    static float fit(float widthDpAt10, float slotDp) {
        if (!(widthDpAt10 > 0f) || widthDpAt10 <= slotDp) return MAX_SP;
        float sp = MAX_SP * slotDp / widthDpAt10;
        sp = (float) (Math.floor(sp * 20f) / 20f);
        if (sp < MIN_SP) return MIN_SP;
        return sp > MAX_SP ? MAX_SP : sp;
    }


    static float lengthSp(String text) {
        int n = text == null ? 0 : text.length();
        if (n <= 7) return 10f;
        if (n <= 9) return 9.5f;
        if (n <= 11) return 9f;
        return 8.5f;
    }


    static float fallbackSp(String text, float factor) {
        float f = factor > 0.5f && factor < 2f ? factor : DEFAULT_FACTOR;
        float sp = lengthSp(text) * DEFAULT_FACTOR / f;
        if (sp < MIN_SP) return MIN_SP;
        return sp > MAX_SP ? MAX_SP : sp;
    }

    private static Typeface jakarta600() {
        if (jakartaTried) return (Typeface) jakarta;
        jakartaTried = true;
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Method m = at.getMethod("currentApplication");
            Context ctx = (Context) m.invoke(null);
            if (ctx != null) {
                int id = ctx.getResources().getIdentifier(
                        "plus_jakarta_sans", "font", ctx.getPackageName());
                if (id != 0) {
                    Typeface f = ctx.getResources().getFont(id);
                    if (f != null) {
                        jakarta = Build.VERSION.SDK_INT >= 28
                                ? Typeface.create(f, 600, false)
                                : Typeface.create(f, Typeface.BOLD);
                    }
                }
            }
        } catch (Throwable ignored) {}
        return (Typeface) jakarta;
    }


    public static float sp(String text) {
        float factor = appFactor();
        try {
            if (text == null || text.length() == 0) return MAX_SP;
            DisplayMetrics dm = Resources.getSystem().getDisplayMetrics();
            float density = dm.density > 0f ? dm.density : 1f;
            float scaled = dm.scaledDensity > 0f ? dm.scaledDensity : density;

            float screenDp = composeScreenDp(dm.widthPixels / density, factor);
            String key = text + '|' + Math.round(screenDp) + '|' + Math.round(scaled * 100f)
                    + '|' + Math.round(factor * 1000f);
            synchronized (CACHE) {
                Float hit = CACHE.get(key);
                if (hit != null) return hit.floatValue();
            }
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setTextSize(MAX_SP * scaled);
            float w = 0f;
            Typeface j = jakarta600();
            if (j != null) {
                p.setTypeface(j);
                w = Math.max(w, p.measureText(text));
            }
            p.setTypeface(Typeface.DEFAULT_BOLD);
            w = Math.max(w, p.measureText(text));
            float widthDpAt10 = w / density * SAFETY;
            float sp = fit(widthDpAt10, slotDp(screenDp));
            synchronized (CACHE) { CACHE.put(key, Float.valueOf(sp)); }
            return sp;
        } catch (Throwable t) {
            return fallbackSp(text, factor);
        }
    }
}
