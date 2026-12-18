package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import androidx.compose.runtime.MutableState;
import androidx.navigation.NavHostController;
import java.lang.ref.WeakReference;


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


    public static void strings() {}


    static volatile WeakReference<NavHostController> STATS_NAV = new WeakReference<NavHostController>(null);


    public static boolean statsOldRecap(NavHostController nav) {
        try {
            if (nav != null) STATS_NAV = new WeakReference<NavHostController>(nav);
            return !Nv144FxPure.statsRecap(Nv137Recap.mode()).oldTile;
        } catch (Throwable t) { Log.w(TAG, "stats recap", t); return false; }
    }


    public static boolean blockOldRecap() {
        try {
            if (!Nv137Guest.isGuest()) return false;
            Activity a = Nv137Di.top();
            if (a == null) a = NvCtx.activity();
            return Nv137Guest.block(a, Nv105T.t("fx144_recap_old"));
        } catch (Throwable t) { Log.w(TAG, "block recap", t); return false; }
    }


    public static void openOldRecap(Context c) {
        try {
            if (blockOldRecap()) return;
            NavHostController n = STATS_NAV.get();
            if (n == null) n = Nv120Pg.navc();
            if (n == null) return;
            NavHostController.navigate$default(n, "recap", null, 6);
        } catch (Throwable t) { Log.w(TAG, "open recap", t); }
    }


    static MutableState DI_TICK;

    static MutableState diState() {
        if (DI_TICK == null) DI_TICK = androidx.compose.runtime.Stack.mutableStateOf$default(Integer.valueOf(0));
        return DI_TICK;
    }


    public static void diRead() {
        try { diState().getValue(); } catch (Throwable ignored) {}
    }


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
