#!/usr/bin/env python3
"""199: Back delay port from build-1.20e patch192_b (never entered 1.15b/c).
Root cause there: hardware layer first rendered on the collapse frame +
kickAfter(60) full controller step mid-spring. Port: pre-warm layer while
settled-expanded, followStepSkip during the collapse spring, keep layer when
settling back to full, free it at mini. Back elsewhere untouched."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if old not in s and new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK199', name)

edit('Nv189BPure.java', [(
    "    public static boolean freezeFace(boolean following, boolean dragging) {",
    """    /** 199 (port 192): while the overlay rides the collapse spring, the
     *  controller step must not bind/invalidate (Now.read + Face redraw
     *  starved the spring = Back delay). Follow loop owns translation. */
    public static boolean followStepSkip(boolean following, boolean dragging, float sheetProgress) {
        return following && !dragging && sheetProgress > 0.02f;
    }

    public static boolean freezeFace(boolean following, boolean dragging) {""")])

edit('Nv145Pl.java', [
    ("""        boolean land = a.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;""",
     """        // 199 (port 192): no bind/invalidate while riding the Back spring.
        if (Nv189BPure.followStepSkip(following, dragging, pr)) return 50;
        boolean land = a.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;"""),
    ("""                v.setActive(true);
                // 1.15: guard runs its full window from return, not one-shot""",
     """                v.setActive(true);
                // 199 (port 192): pre-warm hardware layer while settled-expanded
                // so Back collapse only translates it (first layer render used
                // to happen on the collapse frame = perceived delay).
                if (alpha >= 1f && !dragging && !following
                        && v.centerMode != Nv145PlPure.CENTER_VIDEO
                        && v.getLayerType() != View.LAYER_TYPE_HARDWARE)
                    v.setLayerType(View.LAYER_TYPE_HARDWARE, null);
                // 1.15: guard runs its full window from return, not one-shot"""),
    ("""            if (v != null && v.getVisibility() != View.GONE) {
                v.setActive(false);
                v.setVisibility(View.GONE);
                v.setTranslationY(0f);
            }""",
     """            if (v != null && v.getVisibility() != View.GONE) {
                v.setActive(false);
                v.setVisibility(View.GONE);
                v.setTranslationY(0f);
                if (!following && v.getLayerType() != View.LAYER_TYPE_NONE)
                    v.setLayerType(View.LAYER_TYPE_NONE, null);   // 199: free layer at mini
            }"""),
])

edit('Nv145PlView.java', [(
    """                if (pr >= 0.999f) setTranslationY(0f);
                if (getLayerType() != View.LAYER_TYPE_NONE) setLayerType(View.LAYER_TYPE_NONE, null);""",
    """                if (pr >= 0.999f) setTranslationY(0f);
                // 199 (port 192): keep pre-warmed layer when settled back at
                // full (next Back translates only); controller frees at mini.
                if (pr < 0.5f && getLayerType() != View.LAYER_TYPE_NONE)
                    setLayerType(View.LAYER_TYPE_NONE, null);""")])
print('done')
