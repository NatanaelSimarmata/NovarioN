package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import androidx.compose.runtime.MutableState;
import androidx.navigation.NavHostController;
import java.lang.ref.WeakReference;

/**
 * NovarioN 1.07 vc44 worker "fix".
 *  1. Recap: Perpustakaan › Statistik shows exactly ONE Recap tile. While the Recap Tahunan entry is visible (season 1 Nov – 31 Dec,
 *     or Nova's preview) the old period "recap_entry" item is skipped (patch144_fix.py) and the Recap Tahunan card carries a
 *     "Recap per periode" row that opens the old Recap screen (route "recap"). Outside the season the old tile shows as before.
 *     Guests: the old period Recap is locked like Recap Tahunan (same "Perlu akun Google" card).
 *  2. Dynamic Island: Compose snapshot counter read by Nv137Di.summary() -> the Tampilan row "· Aktif/Nonaktif/Perlu izin"
 *     recomposes when it is bumped (every activity resume, switch change, permission result).
 */
public final class Nv144Fx {
    private Nv144Fx() {}

    static final String TAG = "Nv144Fx";

    static {
        Nv105T.p("fx144_period", "Period Recap", "Recap per periode", "Récap par période", "Időszakos összegzés", "期間別 Recap", "按期間回顧");
        Nv105T.p("fx144_period_d", "30 days, a year or all time — pick a period", "30 hari, satu tahun, atau sepanjang masa — pilih periodenya",
                "30 jours, une année ou depuis toujours — choisissez", "30 nap, egy év vagy mindenkori — válassz", "30日・年・全期間から選択", "30 日、一年或全部時間 — 揀選期間");
        Nv105T.p("fx144_recap_old", "Recap", "Recap", "Recap", "Recap", "Recap", "Recap");
        Nv105T.p("fx144_already", "Already in \"%1$s\"", "Sudah ada di \"%1$s\"", "Déjà dans « %1$s »", "Már benne van: „%1$s”", "「%1$s」に追加済みです", "已喺「%1$s」入面");
    }

    /** Forces the static string block (callers that use fx144_* keys before any other Nv144Fx call). */
    public static void strings() {}

    // ============================================================== 1. Recap
    static volatile WeakReference<NavHostController> STATS_NAV = new WeakReference<NavHostController>(null);

    /**
     * Patched before the "recap_entry" item of StatsScreen (LazyList builder, data only). Remembers the NavHostController for the
     * "Recap per periode" row. true = skip the old tile (the Recap Tahunan card is shown and contains the period link).
     */
    public static boolean statsOldRecap(NavHostController nav) {
        try {
            if (nav != null) STATS_NAV = new WeakReference<NavHostController>(nav);
            return !Nv144FxPure.statsRecap(Nv137Recap.mode()).oldTile;
        } catch (Throwable t) { Log.w(TAG, "stats recap", t); return false; }   // on any doubt: old behaviour
    }

    /** Patched into the old Recap card onClick (YouScreenKt lambda, route "recap"). true = guest, message shown, stop. */
    public static boolean blockOldRecap() {
        try {
            if (!Nv137Guest.isGuest()) return false;
            Activity a = Nv137Di.top();
            if (a == null) a = NvCtx.activity();
            return Nv137Guest.block(a, Nv105T.t("fx144_recap_old"));
        } catch (Throwable t) { Log.w(TAG, "block recap", t); return false; }
    }

    /** "Recap per periode" row of the merged Statistik card. */
    public static void openOldRecap(Context c) {
        try {
            if (blockOldRecap()) return;
            NavHostController n = STATS_NAV.get();
            if (n == null) n = Nv120Pg.navc();
            if (n == null) return;
            NavHostController.navigate$default(n, "recap", null, 6);
        } catch (Throwable t) { Log.w(TAG, "open recap", t); }
    }

    // ============================================================== 2. Dynamic Island row refresh
    static MutableState DI_TICK;

    static MutableState diState() {
        if (DI_TICK == null) DI_TICK = androidx.compose.runtime.Stack.mutableStateOf$default(Integer.valueOf(0));
        return DI_TICK;
    }

    /** Called from Nv137Di.summary() (inside the row's composable) -> registers a snapshot read. */
    public static void diRead() {
        try { diState().getValue(); } catch (Throwable ignored) {}
    }

    /** Main thread: invalidates every composable that read diRead(). Cheap: only the DI row reads it. */
    public static void diBump() {
        try {
            final Runnable r = new Runnable() { public void run() {
                try { MutableState s = diState(); Object v = s.getValue(); s.setValue(Integer.valueOf((v instanceof Integer ? (Integer) v : 0) + 1)); }
                catch (Throwable ignored) {}
            }};
            if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) r.run(); else NvUtil.MAIN.post(r);
        } catch (Throwable ignored) {}
    }
}
