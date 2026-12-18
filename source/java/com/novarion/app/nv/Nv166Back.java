package com.novarion.app.nv;

import com.metrolist.music.ui.component.BottomSheetState;


public final class Nv166Back {
    private Nv166Back() {}


    public static boolean armed(BottomSheetState s) {
        if (s == null) return false;
        try {
            float progress = s.getProgress();


            if (progress > 0.02f) return true;
            float value = Float.NaN, upper = 0f;
            if (s.animatable != null) {
                Object v = s.animatable.getValue();
                if (v instanceof androidx.compose.ui.unit.Dp) value = ((androidx.compose.ui.unit.Dp) v).value;
                Object u = s.animatable.upperBound;
                if (u instanceof androidx.compose.ui.unit.Dp) upper = ((androidx.compose.ui.unit.Dp) u).value;
            }
            return Nv166BackPure.armed(progress, value, s.collapsedBound, upper);
        } catch (Throwable t) {
            return false;
        }
    }
}
