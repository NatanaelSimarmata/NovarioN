package com.novarion.app.nv;

import android.util.Log;
import androidx.media3.common.MediaItem;


public final class Nv160Pl {
    private Nv160Pl() {}


    public static void noteItem(MediaItem item) {
        try {
            if (item == null || item.mediaId == null || item.mediaId.length() == 0) return;
            boolean changed = !item.mediaId.equals(Nv152Aq.curId);
            Nv152Aq.curId = item.mediaId;
            Nv152Aq.ensureListener();
            if (changed) Nv152Aq.refreshCurrent();
            Nv308Like.ensureOnPlay(item);
        } catch (Throwable t) { Log.w("Nv160Pl", "noteItem", t); }
    }
}
