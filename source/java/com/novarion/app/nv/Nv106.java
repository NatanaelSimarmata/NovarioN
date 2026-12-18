package com.novarion.app.nv;

import android.content.Context;
import android.util.Log;

import org.json.JSONObject;

import java.util.List;

/**
 * NovarioN 1.06.
 *  (1) app language: NvCtx.lang() follows the in-app language setting (DataStore "appLanguage", default English),
 *      not the device / application-context locale. hl of every NovarioN request + all NovarioN Home row titles follow it.
 *  (3) Explore (NvDiscover / NvDiscoverView) is global: market "US" (international) for requests,
 *      charts = YouTube Music Global charts (formData "ZZ"); Home keeps following the content country.
 */
public final class Nv106 {
    private Nv106() {}

    // ------------------------------------------------------------------ (1) app language
    static volatile String cached;
    static volatile long cachedAt;

    /** "en" | "id" | "fr" | "hu" | "ja" | "zh"; null = let NvCtx fall back to its old logic. */
    public static String lang() {
        long now = System.currentTimeMillis();
        String c = cached;
        if (c != null && now - cachedAt < 2000L) return c;
        try {
            Context ctx = NvCtx.ctx();
            if (ctx == null) return c;
            String v = NvPrefs.string(ctx, "appLanguage");
            String r = norm(v);
            cached = r; cachedAt = now;
            return r;
        } catch (Throwable t) {
            return c;
        }
    }

    /** App-language codes are id, en-GB, en, ja, hu, zh-HK, fr; anything else / unset = English (app default). */
    static String norm(String v) {
        if (v == null) return "en";
        String s = v.trim();
        if (s.startsWith("id") || s.startsWith("in")) return "id";
        if (s.startsWith("fr")) return "fr";
        if (s.startsWith("hu")) return "hu";
        if (s.startsWith("ja")) return "ja";
        if (s.startsWith("zh")) return "zh";
        return "en";
    }

    // ------------------------------------------------------------------ (3) global Explore
    public static final String EXPLORE_GL = "US";   // request market (YouTube needs a real country in the context)
    public static final String GLOBAL_CHARTS = "ZZ"; // YouTube Music "Global" charts
    static final ThreadLocal<String> OVR = new ThreadLocal<String>();

    public static String exploreGl() { return EXPLORE_GL; }

    /** Patched into NvCtx.gl(): non-null while an Explore request runs on this thread. */
    public static String glOverride() { return OVR.get(); }

    public static JSONObject browse(String id, String params, String form) throws Exception {
        String prev = OVR.get();
        OVR.set(EXPLORE_GL);
        try {
            if (form != null && "FEmusic_charts".equals(id)) form = GLOBAL_CHARTS;
            return NvYtm.browse(id, params, form);
        } finally { restore(prev); }
    }

    public static JSONObject browseHl(String id, String params, String hl) throws Exception {
        String prev = OVR.get();
        OVR.set(EXPLORE_GL);
        try { return NvYtm.browseHl(id, params, hl); } finally { restore(prev); }
    }

    public static List searchPlaylists(String q, boolean b) throws Exception {
        String prev = OVR.get();
        OVR.set(EXPLORE_GL);
        try { return NvYtm.searchPlaylists(q, b); } finally { restore(prev); }
    }

    public static List searchSongs(String q) throws Exception {
        String prev = OVR.get();
        OVR.set(EXPLORE_GL);
        try { return NvYtm.searchSongs(q); } finally { restore(prev); }
    }

    public static List tracks(String id) throws Exception {
        String prev = OVR.get();
        OVR.set(EXPLORE_GL);
        try { return NvYtm.tracks(id); } finally { restore(prev); }
    }

    static void restore(String prev) {
        if (prev == null) OVR.remove(); else OVR.set(prev);
    }

    static void log(String m) { try { Log.i(NvCtx.TAG, "106 " + m); } catch (Throwable ignored) {} }
}
