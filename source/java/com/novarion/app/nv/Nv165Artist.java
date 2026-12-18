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

/**
 * 1.23 r14 worker B: tapping a favourite artist showed "Artist page could not be loaded".
 *
 * Root cause (NOTES-165-artist.md): the Explore > Your favourite artists rows are still
 * Metrolist fake-id ("LA…") artist rows with no photo (grey circles in Nova's r13 video,
 * same Alan Walker / Axel Johansson / The Weeknd as the r2 report). YouTube cannot browse
 * an LA… id (live probe: HTTP 400; the UC… browseIds from artist search browse fine), so
 * ArtistViewModel.fetchArtistsFromYTM fails. The r2 background repair (Nv153FixArt) had
 * not fixed them by r13, and the old failure dialog's own resolve is dead: it searched
 * songs and read the artist browseId off the result runs, but song-search runs no longer
 * carry a navigationEndpoint/browseId (live probe 2026-12-13), so it never offered the
 * real page either (no neutral button in the video).
 *
 * Fix: intercept the two existing NvArtistFix hooks (patch165_artist.py reroutes them
 * here, same signatures). Every artist entry point funnels into
 * ArtistViewModel.fetchArtistsFromYTM — favourite artists, search artist row, song menu
 * "Buka artis", album artist, followed-artist rows — so this covers all of them:
 *  - UC… / LOCAL_ARTIST_… / empty id: delegate to NvArtistFix unchanged (genuine failure
 *    of a real page still gets the honest dialog + retry; local artists untouched).
 *  - LA… / other non-channel id: resolve on demand, right now — name from song.db ->
 *    Nv113.searchArtists (artist-filter search, still returns UC… browseIds + photo,
 *    probed live) -> exact normalized match only (Nv153FixArtPure.pick, no guessing) ->
 *    Nv153FixArt.remap moves song/album maps + bookmark to the UC… row and deletes the
 *    fake row (so the favourite tile gets its photo and future taps go straight there) ->
 *    pop the dead page and open artist/<UC…>. If the user already left the page, only
 *    the DB repair happens, no hijack navigation/dialog.
 *  - Resolve truly impossible (offline, no exact match, no stored name): the same honest
 *    dialog as before, but TRY AGAIN re-runs the resolve instead of re-fetching the
 *    impossible LA… page.
 * No Compose emission (plain invoke-static reroutes in ViewModel code; qa162 rule safe),
 * no new permissions. Public members: called from patched smali in another package.
 */
public final class Nv165Artist {
    private Nv165Artist() {}
    static final String TAG = "NovarioN";

    static final ExecutorService IO = Executors.newSingleThreadExecutor();

    static final class St {
        String id; String entryId; long at; boolean done; boolean dialog; AlertDialog dlg;
    }
    static final Map<Object, St> PENDING = Collections.synchronizedMap(new WeakHashMap<Object, St>());
    static volatile WeakReference<Object> lastBad = new WeakReference<Object>(null);

    /** ArtistViewModel.fetchArtistsFromYTM entry (was NvArtistFix.started). */
    public static void started(final Object vm) {
        try {
            String id = artistId(vm);
            if (!Nv165ArtistPure.shouldResolve(id)) { NvArtistFix.started(vm); return; }
            St st;
            synchronized (PENDING) {
                st = PENDING.get(vm);
                if (st != null && id.equals(st.id) && (!st.done || st.dialog)) return;   // already resolving / dialog up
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

    /** Fetch-coroutine failure (was NvArtistFix.failed). Swallowed only for a BAD page we own. */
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
        // Watchdog (same 25 s as the old NvArtistFix one): a hung search must still end in
        // the honest dialog; a late resolve then dismisses it and opens the real page.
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

    /** Off main. Returns the UC… browseId, or null when truly unresolvable right now. */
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
        // Device-artist row: open the real page but never move/delete the local row.
        if (!isLocal) Nv153FixArt.remap(badId, hit.id, Nv153FixArtPure.bigThumb(hit.thumb));
        Log.i(TAG, "165 artist resolved " + badId + " -> " + hit.id + " (" + name + ")");
        return hit.id;
    }

    /** Main thread. */
    static void finish(final Object vm, final St st, String uc) {
        try {
            if (!stillOnPage(st)) { st.done = true; return; }   // user left: DB repair only, no hijack
            if (uc != null) {
                st.done = true;
                if (st.dlg != null) { try { st.dlg.dismiss(); } catch (Throwable ignored) {} st.dlg = null; st.dialog = false; }
                // Replace the dead LA… page so Back returns to Explore, not to a blank page.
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
