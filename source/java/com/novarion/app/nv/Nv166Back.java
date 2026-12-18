package com.novarion.app.nv;

import com.metrolist.music.ui.component.BottomSheetState;

/**
 * NovarioN 1.23 r15 worker C: Back-shrink gate called from patched smali
 * (patch166_back.py, BottomSheetKt.BottomSheet). PUBLIC class + method: called cross-package
 * from com.metrolist.music.ui.component. See Nv166BackPure / NOTES-166-back.md.
 *
 * Reads the sheet value through Animatable.getValue() (a real public method returning Dp),
 * never through the Kotlin-mangled getValue-D9Ej5fM() whose underscore spelling in r14
 * (getValue_D9Ej5fM) did not exist at runtime and silently killed the fallback.
 */
public final class Nv166Back {
    private Nv166Back() {}

    /** BottomSheet BackHandler enabled: sheet visibly above the mini anchor, any display size. */
    public static boolean armed(BottomSheetState s) {
        if (s == null) return false;
        try {
            float progress = s.getProgress();
            // r17-perf (gating only, same verdict): progress in the armed band
            // decides alone (Nv166BackPure.armed), so skip the animatable
            // snapshot-state read + Dp unbox on every BottomSheet recompose.
            // The raw value is still read in the adjusting window (progress 0).
            if (progress > 0.02f) return true;   // r18-169: progress > 1 (bounds-shrink overshoot) arms too
            float value = Float.NaN, upper = 0f;
            if (s.animatable != null) {
                Object v = s.animatable.getValue();
                if (v instanceof androidx.compose.ui.unit.Dp) value = ((androidx.compose.ui.unit.Dp) v).value;
                Object u = s.animatable.upperBound;
                if (u instanceof androidx.compose.ui.unit.Dp) upper = ((androidx.compose.ui.unit.Dp) u).value;
            }
            return Nv166BackPure.armed(progress, value, s.collapsedBound, upper);
        } catch (Throwable t) {
            return false;   // never crash composition from the gate; old behaviour as fallback
        }
    }
}
