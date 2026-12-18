package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.metrolist.music.utils.StreakRecoveries;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

import kotlin.Unit;
import kotlin.jvm.functions.Function0;

/**
 * NovarioN 1.02 vc39 tasks 5 + 6 (Nova 2026-12-10 00:01 / 00:02).
 *  (5) more guest locks (guest = Nv137Guest.isGuest(), read live from prefs -> unlocks right after "Tautkan dengan Google",
 *      no restart): Buat Proyek (Poster / Video / Galeri Template / saved projects), Simpan ke perangkat (song menu +
 *      Smart Download "Penyimpanan Internal" = Music/NovarioN), Recap Tahunan (Beranda card, Statistik entry, Pratinjau),
 *      Runtutan &amp; Pencapaian (gallery sheet). Each tap shows the vc37 "Perlu akun Google" dialog with "Tautkan dengan Google".
 *      In-app offline downloads (Unduh / Smart Download into the app) stay allowed.
 *  (6) guest Runtutan is not counted: the listening-day list and the stored recoveries that ListeningStreakManager combines
 *      are emptied while guest (streak 0, no recoveries, tier 0 = no flame anywhere). When a guest links Google, the link
 *      day (local epoch day, same rule as the manager: local wall-clock ms / 86400000) is saved in nv139_from and only
 *      days >= that day count (first active day after linking = day 1). Accounts that never were guests on this install
 *      (Nova, existing Google users, Google login on a new install) have no nv139_from -> streak untouched.
 */
public final class Nv139Guest {
    private Nv139Guest() {}

    static final String TAG = "Nv139Guest";
    static final String K_FROM = "nv139_from";

    static {
        try {
            Nv105T.p("gs139_proj", "Buat Proyek", "Buat Proyek", "Buat Proyek", "Buat Proyek", "Buat Proyek", "Buat Proyek");
            Nv105T.p("gs139_save", "Save to device", "Simpan ke perangkat", "Enregistrer sur l'appareil", "Mentés az eszközre", "端末に保存", "儲存到裝置");
            Nv105T.p("gs139_int", "Internal storage (Music/NovarioN)", "Penyimpanan Internal (Music/NovarioN)", "Stockage interne (Music/NovarioN)",
                    "Belső tárhely (Music/NovarioN)", "内部ストレージ (Music/NovarioN)", "內部儲存空間 (Music/NovarioN)");
            Nv105T.p("gs139_recap", "Recap Tahunan", "Recap Tahunan", "Recap Tahunan", "Recap Tahunan", "Recap Tahunan", "Recap Tahunan");
            Nv105T.p("gs139_streak", "Runtutan & Pencapaian", "Runtutan & Pencapaian", "Runtutan & Pencapaian", "Runtutan & Pencapaian", "Runtutan & Pencapaian", "Runtutan & Pencapaian");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }
    static SharedPreferences prefs() { return NvCtx.prefs(); }

    // ================================================================== (5) locks — true = blocked (dialog shown), caller stops
    public static boolean blockProject(Context c) { return Nv137Guest.block(c, t("gs139_proj")); }
    public static boolean blockSave(Context c) { return Nv137Guest.block(c, t("gs139_save")); }
    public static boolean blockInternal(Context c) { return Nv137Guest.block(c, t("gs139_int")); }
    public static boolean blockRecap(Context c) { return Nv137Guest.block(c, t("gs139_recap")); }
    /** For every entry point of the Runtutan &amp; Pencapaian screen (incl. the new (¡) button of the account menu). */
    public static boolean blockRuntutan(Context c) { return Nv137Guest.block(c, t("gs139_streak")); }

    /** Replaces the gallery IconButton onClick of ListeningStreakCard (was RecapStoryKt lambda #3: state = TRUE). */
    public static Function0 galleryOpen(final Object state) {
        return new Function0() {
            public Object invoke() {
                try {
                    if (blockRuntutan(NvCtx.activity())) return Unit.INSTANCE;
                    ((androidx.compose.runtime.MutableState) state).setValue(Boolean.TRUE);
                } catch (Throwable t) { Log.w(TAG, "gallery open", t); }
                return Unit.INSTANCE;
            }
        };
    }

    // ================================================================== (6) Runtutan only for Google accounts
    /** For the Beranda flame ("home" worker) and anything else that shows a flame: false = guest, show none. */
    public static boolean streakAllowed() {
        try { return !Nv137Guest.isGuest(); } catch (Throwable t) { return true; }
    }

    /** Local epoch day (ListeningStreakManager day rule: local wall-clock time / 86400000). */
    static long today() {
        long now = System.currentTimeMillis();
        return Math.floorDiv(now + TimeZone.getDefault().getOffset(now), 86400000L);
    }

    /** First counted day after a guest linked Google on this install; 0 = no limit. */
    public static long startDay() {
        try { return prefs().getLong(K_FROM, 0L); } catch (Throwable t) { return 0L; }
    }

    /** Sync worker: call when an existing account's Runtutan is restored from the server (server data wins). */
    public static void clearStart() {
        try { prefs().edit().remove(K_FROM).apply(); } catch (Throwable ignored) {}
    }

    /** From Nv137Guest.linked(), BEFORE the guest flag is cleared: a real guest -> streak starts today. */
    static void markLinked() {
        try {
            if (!Nv137Guest.chosen()) return;          // never was a guest on this install -> untouched
            if (prefs().contains(K_FROM)) return;
            prefs().edit().putLong(K_FROM, today()).apply();
            Log.i(TAG, "streak starts at day " + today());
        } catch (Throwable t) { Log.w(TAG, "markLinked", t); }
    }

    /** Smali hook, start of ListeningStreakManager$start$1$2$2.invokeSuspend: listening days (epoch days). */
    public static List days(List l) {
        try {
            if (l == null) return l;
            if (!streakAllowed()) return new ArrayList();
            long from = startDay();
            if (from <= 0) return l;
            ArrayList out = new ArrayList(l.size());
            for (Object o : l) if (o instanceof Number && ((Number) o).longValue() >= from) out.add(o);
            return out;
        } catch (Throwable t) { Log.w(TAG, "days", t); return l; }
    }

    /** Smali hook, right after StreakRecoveries.parse in the same method: recovered days. */
    public static ArrayList rec(ArrayList l) {
        try {
            if (l == null) return l;
            if (!streakAllowed()) return new ArrayList();
            long from = startDay();
            if (from <= 0) return l;
            ArrayList out = new ArrayList(l.size());
            for (Object o : l) if (o instanceof StreakRecoveries.Entry && ((StreakRecoveries.Entry) o).missedDay >= from) out.add(o);
            return out;
        } catch (Throwable t) { Log.w(TAG, "rec", t); return l; }
    }
}
