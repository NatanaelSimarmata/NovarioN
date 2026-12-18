package com.novarion.app.nv;

import android.util.Log;
import androidx.compose.material3.ColorScheme;
import androidx.compose.material3.ContentColorKt;
import androidx.compose.material3.MaterialThemeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.GapComposer;
import androidx.compose.runtime.ProvidedValue;
import androidx.compose.runtime.Stack;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.graphics.Color;
import java.lang.ref.WeakReference;
import kotlin.Unit;
import kotlin.jvm.functions.Function2;
import kotlin.jvm.functions.Function3;

/**
 * NovarioN 1.01 vc38 (task 2, worker "di"): Antrean (queue sheet) readable in every theme.
 *
 * Root cause: 1.19 (patch119 task 7) forced the queue sheet BACKGROUND to the dark Kabut Batu colour (Nv119Ui.qBg), but the
 * CONTENT of the sheet still took its colours from the app theme: header "Antrean" (Text without colour -> LocalContentColor),
 * subtitle / artists / durations (colorScheme.onSurfaceVariant), titles (colorScheme.onSurface), toolbar strip
 * (onSurface x 0.66), ⋮ and drag handles (LocalContentColor / onSurfaceVariant). With a light theme (Krem, Bawaan terang,
 * Emas Cahaya Bintang, ...) these are dark => dark text on a dark sheet. Only the playing row (lighter qActive) stayed legible.
 *
 * Fix: the expanded queue content lambda (QueueKt$$ExternalSyntheticLambda1, the last ComposableLambdaImpl passed to
 * BottomSheet) is wrapped so that it runs inside CompositionLocalProvider(LocalContentColor = qOn,
 * MaterialTheme = same typography/shapes/motion + a Kabut-Batu dark ColorScheme). Everything in the sheet reads colours from
 * there, so it is readable whatever the app theme is. Accents (primary/secondary/tertiary/error) keep the theme hue but are
 * lightened until they reach >= 3:1 on the sheet. The collapsed queue bar of the player is NOT wrapped (it sits on the player).
 */
public final class Nv138Queue {
    private Nv138Queue() {}

    static final String TAG = "NovarioN";
    static final int KEY = 0x4E763138; // own restart-group key

    static final int BG = 0xFF1B222B, ON = 0xFFF1F4F8, ON2 = 0xFFC3CEDA;

    // ------------------------------------------------------------------ wrapper (stable identity per original lambda)
    private static WeakReference<ComposableLambdaImpl> lastOrig;
    private static ComposableLambdaImpl lastWrap;

    /** smali hook right before BottomSheet(...) in Queue-TBEEUPw: content lambda -> themed content lambda. */
    public static ComposableLambdaImpl wrap(ComposableLambdaImpl orig) {
        if (orig == null) return null;
        try {
            WeakReference<ComposableLambdaImpl> lo = lastOrig;
            if (lo != null && lo.get() == orig && lastWrap != null) return lastWrap;
            ComposableLambdaImpl w = new ComposableLambdaImpl(true, KEY, new Block(orig));
            lastOrig = new WeakReference<ComposableLambdaImpl>(orig);
            lastWrap = w;
            return w;
        } catch (Throwable t) {
            Log.w(TAG, "138 queue wrap", t);
            return orig;
        }
    }

    static final class Block implements Function3 {
        final ComposableLambdaImpl orig;
        Block(ComposableLambdaImpl o) { orig = o; }

        public Object invoke(final Object scope, Object composer, Object changed) {
            final Composer c = (Composer) composer;
            ProvidedValue[] pv = null;
            try {
                Object v = ((GapComposer) c).consume(MaterialThemeKt._localMaterialTheme);
                pv = new ProvidedValue[]{
                        ContentColorKt.LocalContentColor.defaultProvidedValue$runtime(color(ON)),
                        MaterialThemeKt._localMaterialTheme.defaultProvidedValue$runtime(values(v))
                };
            } catch (Throwable t) { Log.w(TAG, "138 queue values", t); }
            if (pv == null) { orig.invoke(scope, c, 0); return Unit.INSTANCE; }
            Stack.CompositionLocalProvider(pv, new Function2() {
                public Object invoke(Object cc, Object i) {
                    orig.invoke(scope, (Composer) cc, 0); // 0 = "uncertain": never skips wrongly
                    return Unit.INSTANCE;
                }
            }, c, 0);
            return Unit.INSTANCE;
        }
    }

    // ------------------------------------------------------------------ dark Kabut Batu scheme (cached per source)
    // MaterialTheme$Values / Color(long) are not visible to javac via cp.jar (outer class / synthetic ctor) -> reflection, cached.
    private static Object srcV, outV;
    private static ColorScheme srcS, outS;
    private static java.lang.reflect.Constructor<?> vCtor, cCtor;
    private static java.lang.reflect.Field fCs, fTy, fSh, fMo;
    private static Object onColor;

    static Object color(int argb) throws Exception {
        if (onColor != null) return onColor;
        if (cCtor == null) { cCtor = Color.class.getDeclaredConstructor(long.class); cCtor.setAccessible(true); }
        onColor = cCtor.newInstance(NvTheme.c(argb));
        return onColor;
    }

    static Object values(Object v) throws Exception {
        if (v == null) throw new IllegalStateException("no MaterialTheme");
        if (v == srcV && outV != null) return outV;
        if (vCtor == null) {
            Class<?> k = v.getClass();
            fCs = k.getDeclaredField("colorScheme"); fTy = k.getDeclaredField("typography");
            fSh = k.getDeclaredField("shapes"); fMo = k.getDeclaredField("motionScheme");
            fCs.setAccessible(true); fTy.setAccessible(true); fSh.setAccessible(true); fMo.setAccessible(true);
            vCtor = k.getDeclaredConstructor(fCs.getType(), fTy.getType(), fSh.getType(), fMo.getType());
            vCtor.setAccessible(true);
        }
        Object o = vCtor.newInstance(scheme((ColorScheme) fCs.get(v)), fTy.get(v), fSh.get(v), fMo.get(v));
        srcV = v; outV = o;
        return o;
    }

    static int a(long c) { return NvTheme.argb(c); }
    static long L(int argb) { return NvTheme.c(argb | 0xFF000000); }

    static double lum(int c) { return Nv119Ui.rl(c | 0xFF000000); }
    static double contrast(int x, int y) {
        double l1 = lum(x), l2 = lum(y);
        return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
    }

    /** theme accent lightened (towards white) until >= min contrast on the sheet background. */
    static int accent(int c, double min) {
        c |= 0xFF000000;
        for (int i = 0; i < 12 && contrast(c, BG) < min; i++) c = NvBg.mix(c, 0xFFFFFFFF, 0.18f) | 0xFF000000;
        return c;
    }
    static int onOf(int c) { return contrast(0xFF101418, c) >= contrast(0xFFFFFFFF, c) ? 0xFF101418 : 0xFFFFFFFF; }

    static ColorScheme scheme(ColorScheme s) {
        if (s == null) return null;
        if (s == srcS && outS != null) return outS;
        int pr = accent(a(s.primary), 3.0), se = accent(a(s.secondary), 3.0), te = accent(a(s.tertiary), 3.0), er = accent(a(s.error), 3.0);
        int prC = NvBg.mix(pr, BG, 0.62f) | 0xFF000000, seC = 0xFF34414F, teC = NvBg.mix(te, BG, 0.62f) | 0xFF000000, erC = NvBg.mix(er, BG, 0.62f) | 0xFF000000;
        ColorScheme o = new ColorScheme(
                L(pr), L(onOf(pr)), L(prC), L(ON), L(a(s.primary)),          // primary, onPrimary, primaryContainer, onPrimaryContainer, inversePrimary
                L(se), L(onOf(se)), L(seC), L(ON),                            // secondary, onSecondary, secondaryContainer, onSecondaryContainer
                L(te), L(onOf(te)), L(teC), L(ON),                            // tertiary, onTertiary, tertiaryContainer, onTertiaryContainer
                L(BG), L(ON),                                                 // background, onBackground
                L(BG), L(ON), L(0xFF2A3441), L(ON2),                          // surface, onSurface, surfaceVariant, onSurfaceVariant
                L(pr), L(ON), L(BG),                                          // surfaceTint, inverseSurface, inverseOnSurface
                L(er), L(onOf(er)), L(erC), L(ON),                            // error, onError, errorContainer, onErrorContainer
                L(0xFF8A97A6), L(0xFF3E4A58), s.scrim,                        // outline, outlineVariant, scrim
                L(0xFF3A4757), L(0xFF161C23),                                 // surfaceBright, surfaceDim
                L(0xFF243039), L(0xFF2B3744), L(0xFF34414F), L(0xFF1F2731), L(0xFF151B22), // containers: -, High, Highest, Low, Lowest
                s.primaryFixed, s.primaryFixedDim, s.onPrimaryFixed, s.onPrimaryFixedVariant,
                s.secondaryFixed, s.secondaryFixedDim, s.onSecondaryFixed, s.onSecondaryFixedVariant,
                s.tertiaryFixed, s.tertiaryFixedDim, s.onTertiaryFixed, s.onTertiaryFixedVariant);
        srcS = s; outS = o;
        return o;
    }
}
