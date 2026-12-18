package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


public final class Nv153FixDlPure {
    private Nv153FixDlPure() {}


    public static final String DL_WHERE_S = "s.isDownloaded = 1";

    public static final String DL_WHERE = "isDownloaded = 1";

    public static final String CACHED_WHERE_S = "s.isDownloaded = 0 AND s.dateDownload IS NOT NULL AND (s.isLocal = 0 OR s.isLocal IS NULL)";


    public static final int K_NONE = 0, K_DOWNLOAD = 1, K_CACHED = 2;

    public static int kind(boolean isDownloaded, boolean hasDateDownload) {
        if (isDownloaded) return K_DOWNLOAD;
        if (hasDateDownload) return K_CACHED;
        return K_NONE;
    }


    public static List<String> heal(Collection<String> completed, Collection<String> rowsNotDownloaded) {
        List<String> out = new ArrayList<String>();
        if (completed == null || rowsNotDownloaded == null) return out;
        Set<String> done = new HashSet<String>(completed);
        Set<String> seen = new HashSet<String>();
        for (String id : rowsNotDownloaded) if (id != null && done.contains(id) && seen.add(id)) out.add(id);
        return out;
    }


    public static boolean cachedUsable(long contentLength, boolean wholeCached) {
        return contentLength > 0 && wholeCached;
    }


    public static List<String> mergeOffline(List<String> downloads, List<String> cached) {
        List<String> out = new ArrayList<String>();
        Set<String> seen = new HashSet<String>();
        if (downloads != null) for (String id : downloads) if (id != null && seen.add(id)) out.add(id);
        if (cached != null) for (String id : cached) if (id != null && seen.add(id)) out.add(id);
        return out;
    }
}
