package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.util.Log;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


public final class Nv165Artist {
    private Nv165Artist() {}
    static final String TAG = "NovarioN";

    static final ExecutorService IO = Executors.newSingleThreadExecutor();

    static final class St {
        String id; String entryId; long at; boolean done; boolean dialog; AlertDialog dlg;
    }
    static final Map<Object, St> PENDING = Collections.synchronizedMap(new WeakHashMap<Object, St>());
    static volatile WeakReference<Object> lastBad = new WeakReference<Object>(null);


    public static void started(final Object vm) {
        try {
            String id = artistId(vm);
            if (!Nv165ArtistPure.shouldResolve(id)) { NvArtistFix.started(vm); return; }
            St st;
            synchronized (PENDING) {
                st = PENDING.get(vm);
                if (st != null && id.equals(st.id) && (!st.done || st.dialog)) return;
                st = new St(); st.id = id; st.at = System.currentTimeMillis();
                st.entryId = topEntryId();
                PENDING.put(vm, st);
            }
            lastBad = new WeakReference<Object>(vm);
            Log.i(TAG, "165 artist resolve start " + id);
            resolveAsync(vm, st);
        } catch (Throwable t) {
            Log.w(TAG, "165 artist started", t);
            try { NvArtistFix.started(vm); } catch (Throwable ignored) {}
        }
    }


    public static void failed(Object err) {
        try {
            Object vm = lastBad.get();
            St st = vm == null ? null : PENDING.get(vm);
            boolean topBad = st != null && (stillOnPage(st) || topEntryId() == null);
            if (st != null && Nv165ArtistPure.swallowFailed(true,
                    System.currentTimeMillis() - st.at, topBad)) {
                Log.i(TAG, "165 artist fetch failure owned by resolve " + st.id);
                return;
            }
        } catch (Throwable t) { Log.w(TAG, "165 artist failed", t); }
        NvArtistFix.failed(err);
    }

    static void resolveAsync(final Object vm, final St st) {


        NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
            if (!st.done) finish(vm, st, null);
        }}, 25000L);
        try {
            IO.execute(new Runnable() { public void run() {
                String uc = null;
                try { uc = resolve(st.id); } catch (Throwable t) { Log.w(TAG, "165 artist resolve " + st.id, t); }
                final String fuc = uc;
                NvUtil.MAIN.post(new Runnable() { public void run() { finish(vm, st, fuc); } });
            }});
        } catch (Throwable t) {
            Log.w(TAG, "165 artist exec", t);
            NvUtil.MAIN.post(new Runnable() { public void run() { finish(vm, st, null); } });
        }
    }


    static String resolve(String badId) throws Exception {
        List<String[]> rows = Nv120.q("SELECT name, isLocal, isPodcastChannel FROM artist WHERE id = ?", badId);
        String name = rows.isEmpty() ? null : rows.get(0)[0];
        boolean isLocal = !rows.isEmpty() && "1".equals(rows.get(0)[1]);
        boolean podcast = !rows.isEmpty() && "1".equals(rows.get(0)[2]);
        if (name == null || name.trim().length() == 0 || podcast) return null;
        if (Nv144Of.isOffline()) return null;
        List<NvYtm.Item> res = Nv113.searchArtists(name);
        List<String> ids = new ArrayList<String>(), titles = new ArrayList<String>();
        for (NvYtm.Item it : res) { ids.add(it.id); titles.add(it.title); }
        int k = Nv153FixArtPure.pick(name, ids, titles);
        if (k < 0) {
            Log.i(TAG, "165 artist no exact match for " + name + " (" + res.size() + " candidates)");
            return null;
        }
        NvYtm.Item hit = res.get(k);

        if (!isLocal) Nv153FixArt.remap(badId, hit.id, Nv153FixArtPure.bigThumb(hit.thumb));
        Log.i(TAG, "165 artist resolved " + badId + " -> " + hit.id + " (" + name + ")");
        return hit.id;
    }


    static void finish(final Object vm, final St st, String uc) {
        try {
            if (!stillOnPage(st)) { st.done = true; return; }
            if (uc != null) {
                st.done = true;
                if (st.dlg != null) { try { st.dlg.dismiss(); } catch (Throwable ignored) {} st.dlg = null; st.dialog = false; }

                try { if (st.entryId != null) Nv120Pg.popIfTop(st.entryId); } catch (Throwable ignored) {}
                Nv110Lib.go("artist/" + uc);
                return;
            }
            st.done = true;
            if (st.dialog) return;
            st.dialog = true;
            Activity a = NvCtx.activity();
            if (a == null || a.isFinishing()) return;
            st.dlg = new AlertDialog.Builder(a)
                    .setTitle(NvText.t("artist_fail_t"))
                    .setMessage(NvText.t("artist_fail_m"))
                    .setPositiveButton(NvText.t("retry"), new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) {
                            st.dialog = false; st.done = false; st.at = System.currentTimeMillis();
                            resolveAsync(vm, st);
                        }
                    })
                    .setNegativeButton(NvText.t("back"), new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) {
                            try { Activity x = NvCtx.activity(); if (x != null) x.onBackPressed(); }
                            catch (Throwable ignored) {}
                        }
                    })
                    .show();
            st.dlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
                public void onDismiss(DialogInterface d) { if (st.dlg == d) st.dlg = null; }
            });
        } catch (Throwable t) { Log.w(TAG, "165 artist finish", t); }
    }

    static String artistId(Object vm) {
        try {
            if (vm == null) return null;
            Field f = vm.getClass().getDeclaredField("artistId");
            f.setAccessible(true);
            Object v = f.get(vm);
            return v instanceof String ? (String) v : null;
        } catch (Throwable t) { return null; }
    }

    static String topEntryId() {
        try {
            androidx.navigation.NavBackStackEntry e = Nv120Pg.top();
            return e == null ? null : e.id;
        } catch (Throwable t) { return null; }
    }

    static String topArtistId() {
        try {
            androidx.navigation.NavBackStackEntry e = Nv120Pg.top();
            if (e == null) return null;
            Method m = e.getClass().getMethod("getArguments");
            Object b = m.invoke(e);
            return b instanceof Bundle ? ((Bundle) b).getString("artistId") : null;
        } catch (Throwable t) { return null; }
    }

    static boolean stillOnPage(St st) {
        return Nv165ArtistPure.stillOnPage(st.entryId, topEntryId(), st.id, topArtistId());
    }
}
