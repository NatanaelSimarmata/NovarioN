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


    public static boolean blockProject(Context c) { return Nv137Guest.block(c, t("gs139_proj")); }
    public static boolean blockSave(Context c) { return Nv137Guest.block(c, t("gs139_save")); }
    public static boolean blockInternal(Context c) { return Nv137Guest.block(c, t("gs139_int")); }
    public static boolean blockRecap(Context c) { return Nv137Guest.block(c, t("gs139_recap")); }

    public static boolean blockRuntutan(Context c) { return Nv137Guest.block(c, t("gs139_streak")); }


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


    public static boolean streakAllowed() {
        try { return !Nv137Guest.isGuest(); } catch (Throwable t) { return true; }
    }


    static long today() {
        long now = System.currentTimeMillis();
        return Math.floorDiv(now + TimeZone.getDefault().getOffset(now), 86400000L);
    }


    public static long startDay() {
        try { return prefs().getLong(K_FROM, 0L); } catch (Throwable t) { return 0L; }
    }


    public static void clearStart() {
        try { prefs().edit().remove(K_FROM).apply(); } catch (Throwable ignored) {}
    }


    static void markLinked() {
        try {
            if (!Nv137Guest.chosen()) return;
            if (prefs().contains(K_FROM)) return;
            prefs().edit().putLong(K_FROM, today()).apply();
            Log.i(TAG, "streak starts at day " + today());
        } catch (Throwable t) { Log.w(TAG, "markLinked", t); }
    }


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
