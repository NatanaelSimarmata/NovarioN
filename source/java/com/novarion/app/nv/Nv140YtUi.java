package com.novarion.app.nv;

import android.app.Activity;
import com.novarion.app.nv.Nv140Yt.*;

/** 1.03 vc40 — cross-worker UI entry points (coordinator-owned stub; each method forwards to its owner). */
public final class Nv140YtUi {
    private Nv140YtUi() {}
    /** Open the YouTube mode (worker "ui": Nv140YtMode). Guests / no Google -> Tautkan prompt. */
    public static void openMode(Activity a) { Nv140YtMode.open(a); }
    public static void closeMode(Activity a) { Nv140YtMode.close(a); }
    /** Watch page (worker "player": Nv140YtWatch). hint may be null. */
    public static void openVideo(Activity a, String videoId, Video hint) { Nv140YtWatch.open(a, videoId, hint); }
    /** Shorts player starting at a short (worker "player"). */
    public static void openShorts(Activity a, Video start) { Nv140YtWatch.openShorts(a, start); }
    /** Offline file (worker "player"). */
    public static void openFile(Activity a, java.io.File f, String title) { Nv140YtWatch.openFile(a, f, title); }
    /** Channel page (worker "ui"). */
    public static void openChannel(Activity a, String channelId) { Nv140YtMode.openChannel(a, channelId); }
    /** Download sheet (worker "dl": Nv140YtDl). */
    public static void download(Activity a, Video v) { Nv140YtDl.showSheet(a, v); }
    // ---- added by coordinator vc41
    /** Saved metadata of a downloaded video (worker "dl"); null if none. Fast (local), any thread. */
    public static DlMeta dlMeta(android.content.Context c, String videoId) { return Nv140YtDl.meta(c, videoId); }
    /** Same, looked up by downloaded file (offline page). */
    public static DlMeta dlMetaForFile(android.content.Context c, java.io.File f) { return Nv140YtDl.metaForFile(c, f); }
    /** Watch page calls this (bg thread) after details load: stores metadata if this video is downloaded but lacks it (old 1.03 downloads). */
    public static void dlRefreshMeta(android.content.Context c, Details d) { Nv140YtDl.refreshMeta(c, d); }
    /** Open the channel's official join (membership) page: YouTube app, else browser. */
    public static void openJoin(Activity a, String channelId, String joinUrl) { Nv140YtMode.openJoin(a, channelId, joinUrl); }
    /** Is a mini player currently shown (worker "watch")? */
    public static boolean miniShowing() { return Nv140YtWatch.miniShowing(); }
}
