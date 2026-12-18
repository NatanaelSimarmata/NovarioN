package com.novarion.app.nv;

import android.app.Activity;
import com.novarion.app.nv.Nv140Yt.*;


public final class Nv140YtUi {
    private Nv140YtUi() {}

    public static void openMode(Activity a) { Nv140YtMode.open(a); }
    public static void closeMode(Activity a) { Nv140YtMode.close(a); }

    public static void openVideo(Activity a, String videoId, Video hint) { Nv140YtWatch.open(a, videoId, hint); }

    public static void openShorts(Activity a, Video start) { Nv140YtWatch.openShorts(a, start); }

    public static void openFile(Activity a, java.io.File f, String title) { Nv140YtWatch.openFile(a, f, title); }

    public static void openChannel(Activity a, String channelId) { Nv140YtMode.openChannel(a, channelId); }

    public static void download(Activity a, Video v) { Nv140YtDl.showSheet(a, v); }


    public static DlMeta dlMeta(android.content.Context c, String videoId) { return Nv140YtDl.meta(c, videoId); }

    public static DlMeta dlMetaForFile(android.content.Context c, java.io.File f) { return Nv140YtDl.metaForFile(c, f); }

    public static void dlRefreshMeta(android.content.Context c, Details d) { Nv140YtDl.refreshMeta(c, d); }

    public static void openJoin(Activity a, String channelId, String joinUrl) { Nv140YtMode.openJoin(a, channelId, joinUrl); }

    public static boolean miniShowing() { return Nv140YtWatch.miniShowing(); }
}
