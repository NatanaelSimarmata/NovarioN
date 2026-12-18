package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * NovarioN 1.09 vc46 worker "fx": pure logic (no android.*), VM-tested in qa146/fx.
 *  (1) offline search RESULTS page: when the centred "Kamu sedang offline" card replaces the endless skeleton,
 *      when to probe the internet, when to re-run the same search automatically.
 *  (2) unified "Simpan N lagu" sheet / Import-from-file: dedupe, how each imported song is resolved, the gate that
 *      replaces Metrolist's old AddToPlaylistDialogOnline exactly once per opening.
 */
public final class Nv146FxPure {
    private Nv146FxPure() {}

    // ============================================================ (1) offline search results
    /** Grace time on a results page before a stuck (not loaded) search is checked with a probe. */
    public static final long GRACE_MS = 5000;
    /** Probe interval while waiting (card not shown yet). */
    public static final long PROBE_WAIT_MS = 4000;
    /** Probe interval while the card is shown (waiting for the internet to come back). */
    public static final long PROBE_CARD_MS = 3000;

    /** Results route of this build: "search/{query}". */
    public static boolean isResults(String route) { return route != null && route.startsWith("search/"); }

    /**
     * Centred card instead of the skeleton: no internet (offline confirmed, or the probe failed) and the results of this
     * page never loaded. Results that were already loaded keep the small 1.08 bottom card (no skeleton to replace).
     */
    public static boolean wantCenter(boolean offline, boolean unreachable, boolean loaded, boolean sheetOpen) {
        return (offline || unreachable) && !loaded && !sheetOpen;
    }

    /** Should a reachability probe start now? Never while confirmed offline (no network at all) or once loaded. */
    public static boolean needProbe(long now, long since, long lastProbe, boolean probing, boolean loaded, boolean offline, boolean centerShown) {
        if (loaded || probing || offline) return false;
        if (centerShown) return lastProbe < 0 || now - lastProbe >= PROBE_CARD_MS;
        return now - since >= GRACE_MS && (lastProbe < 0 || now - lastProbe >= PROBE_WAIT_MS);
    }

    /** Re-run the same search once: the card was shown, the network is back and a probe made after that succeeded. */
    public static boolean rerun(boolean centerWasShown, boolean offline, boolean probeOkAfterCard, boolean loaded) {
        return centerWasShown && !offline && probeOkAfterCard && !loaded;
    }

    /** Area of the centred card: bottom margin above the keyboard when open, else above bottom nav + mini player. */
    public static int areaBottom(int imePx, int basePx, int gapPx) { return Nv145FxPure.cardBottom(imePx, basePx, gapPx); }

    // ============================================================ (2) save / import
    /** Plain YouTube video id. */
    public static boolean isYtId(String s) { return s != null && s.matches("[A-Za-z0-9_-]{11}"); }

    public static final int KEEP = 0, SEARCH = 1, SKIP = 2;

    /** How one imported song (from an M3U/CSV file) becomes a playable song: own id (YouTube or local), or a search by title + artist. */
    public static int plan(String id, boolean isLocal, String title) {
        if (isLocal && id != null && id.length() > 0) return KEEP;
        if (isYtId(id)) return KEEP;
        if (title != null && title.trim().length() > 0) return SEARCH;
        return SKIP;
    }

    /** Search text "artist title" like the 1.16 link import (Nv116.match does the same with its own normalisation). */
    public static String query(String title, String artists) {
        String t = title == null ? "" : title.trim(), a = artists == null ? "" : artists.trim();
        return a.length() == 0 ? t : a + " " + t;
    }

    /** Ids without duplicates/empties, in order (nothing is added twice). */
    public static List<String> uniq(List<String> ids) { return Nv145FxPure.toAdd(null, ids); }

    /** Favorit result: how many were newly liked vs already liked. */
    public static String favKey(int added, int already) {
        if (added < 0) return "fx146_fail";
        if (added == 0 && already > 0) return "fx146_fav_all";
        if (added == 0) return "fx146_fail";
        return already > 0 ? "fx146_fav_skip" : "fx146_fav_ok";
    }

    /** New playlist name: the suggested one, else "Impor". */
    public static String name(String suggested) {
        String s = suggested == null ? "" : suggested.trim();
        if (s.length() == 0) return "Impor";
        int dot = s.lastIndexOf('.');
        if (dot > 0) {
            String ext = s.substring(dot + 1).toLowerCase(java.util.Locale.ROOT);
            if (ext.equals("m3u") || ext.equals("m3u8") || ext.equals("csv")) s = s.substring(0, dot).trim();
        }
        return s.length() == 0 ? "Impor" : s;
    }

    /**
     * Replaces Metrolist's AddToPlaylistDialogOnline (Import from file) once per opening. Main thread only.
     * PASS = draw the old dialog (fallback), HIDE = draw nothing (our sheet is up / waiting for songs), START = draw nothing
     * and open the NovarioN flow now.
     */
    public static final int PASS = 0, HIDE = 1, START = 2;

    public static final class Gate {
        boolean started;
        public int on(boolean visible, int size) {
            if (!visible) { started = false; return PASS; }
            if (started) return HIDE;
            if (size <= 0) return HIDE;
            started = true;
            return START;
        }
        /** The NovarioN flow could not open: let the old dialog draw (no feature lost). */
        public void failed() { started = false; }
        public boolean started() { return started; }
    }

    /** Resolution summary for the toast after matching file songs. */
    public static int missing(int total, int found) { return Math.max(0, total - found); }

    /** Helper for tests: ids of a set. */
    static Set<String> set(String... s) { Set<String> o = new HashSet<String>(); for (String x : s) o.add(x); return o; }
    static List<String> list(String... s) { List<String> o = new ArrayList<String>(); for (String x : s) o.add(x); return o; }
}
