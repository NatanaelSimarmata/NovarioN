package com.novarion.app.nv;

import android.content.Context;
import android.util.Log;
import androidx.compose.runtime.Composer;
import androidx.compose.ui.Modifier;
import androidx.navigation.NavHostController;
import com.metrolist.music.ui.screens.settings.ContentSettingsKt;
import com.metrolist.music.ui.screens.settings.SettingsSearchEntry;
import com.metrolist.music.ui.screens.settings.SettingsTile;
import com.metrolist.music.ui.utils.ScrollUnderBarsKt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import kotlin.jvm.functions.Function1;

/**
 * NovarioN 1.22 vc32 tasks 10 + 11 (Pengaturan › Konten).
 *
 *  (10) Konten rows removed + values locked:
 *       Posisi penambahan di playlist = Awal (BEGINNING) · Halaman artis: deskripsi / pelanggan / pendengar bulanan = ON ·
 *       Proksi = OFF · Statistik "playlist Terpopuler Mingguan dan Bulanan" = ON · Acak urutan beranda = OFF ·
 *       Panjang daftar Teratas Saya = 70 (1.06) · Atur pilihan cepat: row gone, stored value untouched.
 *  (11) The Konten › Umum group (Bahasa aplikasi, Negara konten, Sembunyikan eksplisit / video musik / video di pencarian,
 *       Utamakan versi audio) is drawn inside Pengaturan › Ubah tampilan: the original ContentSettings composable is
 *       called there in "embedded" mode (no scroll, no top bar, no bar spacers, only the Umum group), so the rows, their
 *       dialogs and their prefs are the original ones. The Konten hub tile is gone; settings/content (normal mode)
 *       redirects to settings/appearance; the Penyedia lirik screen (Nv109 lyrics mode on settings/content) is unchanged.
 */
public final class Nv133 {
    private Nv133() {}

    static final String TAG = "NovarioN";

    // ------------------------------------------------------------------ getter locks (dummy keys, never written)
    /** Artist page + home order: readers use a key nobody writes, so their built-in default (= locked value) always wins. */
    public static final androidx.datastore.preferences.core.Preferences$Key K_ARTIST_DESC = coil3.util.LifecyclesKt.booleanKey("nv133_fixed_artist_desc");   // default TRUE
    public static final androidx.datastore.preferences.core.Preferences$Key K_ARTIST_SUBS = coil3.util.LifecyclesKt.booleanKey("nv133_fixed_artist_subs");   // default TRUE
    public static final androidx.datastore.preferences.core.Preferences$Key K_ARTIST_MONTH = coil3.util.LifecyclesKt.booleanKey("nv133_fixed_artist_month"); // default TRUE
    public static final androidx.datastore.preferences.core.Preferences$Key K_HOME_RANDOM = coil3.util.LifecyclesKt.booleanKey("nv133_fixed_home_random");   // default FALSE

    // ------------------------------------------------------------------ (11) embedded ContentSettings
    private static NavHostController EMBED;
    private static volatile boolean emb;

    /** ContentSettings entry (every (re)composition): embedded when called with our private controller. */
    public static void begin(Object nav) { emb = nav != null && nav == EMBED; }

    public static boolean emb() { return emb; }

    /** Column modifier of ContentSettings: plain Modifier when embedded (the Appearance column scrolls and pads). */
    public static Modifier col(Modifier m) { return emb ? androidx.compose.ui.Modifier$Companion.$$INSTANCE : m; }

    /** 1.23 vc23 (set, C2): own screen (Bahasa & Konten, Penyedia lirik) = one spacing window (Nv152Set); embedded in
     *  Tampilan the Appearance window covers it. */
    public static void topSpacer(int a, Composer c) { if (!emb) { Nv152Set.begin(); ScrollUnderBarsKt.BarsTopSpacer(a, c); } }

    public static void bottomSpacer(int a, Composer c) { if (!emb) { Nv152Set.end(); ScrollUnderBarsKt.BarsBottomSpacer(a, c); } }

    /** First group of ContentSettings ("Umum"). */
    public static void cgGeneral(String title, List list, Modifier m, Composer c, int a, int b) {
        if (emb) {
            if (Nv109.mode == Nv109.MODE_NORMAL) Nv102.group(title, list, m, c, a, b);
            return;
        }
        // own screen: lyrics mode filters to lyric rows (none here); normal mode is redirected to Tampilan, but if it is
        // ever reached the Umum rows are the only thing left on it (fallback instead of an empty screen)
        Nv102.group(title, list, m, c, a, b);
    }

    /** All other ContentSettings groups: only the Penyedia lirik screen (lyrics mode) still uses them. */
    public static void cgOther(String title, List list, Modifier m, Composer c, int a, int b) {
        if (emb || Nv109.mode != Nv109.MODE_LYRICS) return;
        Nv102.group(title, list, m, c, a, b);
    }

    /** Pengaturan › Ubah tampilan, right below the top spacer: the Umum block. */
    public static void umum(Composer c) {
        try {
            if (EMBED == null) {
                Context x = NvCtx.ctx();
                if (x == null) return;
                EMBED = new NavHostController(x);
            }
            ContentSettingsKt.ContentSettings(EMBED, c, 0);
        } catch (Throwable t) { Log.w(TAG, "133 umum", t); }
    }

    // ------------------------------------------------------------------ hub tile + navigation
    private static List lastIn, lastOut;

    public static List hubTiles(List tiles) {
        if (tiles == null) return null;
        try {
            if (tiles == lastIn && lastOut != null) return lastOut;
            ArrayList<Object> out = new ArrayList<Object>(tiles.size());
            boolean changed = false;
            for (Object o : tiles) {
                if (o instanceof SettingsTile && "settings/content".equals(((SettingsTile) o).route)) { changed = true; continue; }
                out.add(o);
            }
            List res = changed ? Collections.unmodifiableList(out) : tiles;
            lastIn = tiles;
            lastOut = res;
            return res;
        } catch (Throwable t) { return tiles; }
    }

    private static Function1 navIn, navOut;

    /** Outside Nv109.nav: a plain "settings/content" (old links / search) opens Tampilan. "nv:lyrics_provider" passes. */
    public static Function1 nav(final Function1 f) {
        if (f == null) return null;
        if (f == navOut) return f;
        if (f == navIn && navOut != null) return navOut;
        Function1 w = new Function1() {
            public Object invoke(Object r) {
                if ("settings/content".equals(r)) r = "settings/appearance";
                return f.invoke(r);
            }
        };
        navIn = f;
        navOut = w;
        return w;
    }

    // ------------------------------------------------------------------ settings search
    /** Umum entries: now in Tampilan. */
    static final Set<String> UMUM = new HashSet<String>(Arrays.asList(
            "app_language", "content_country", "hide_explicit", "search_music_only", "prefer_audio_version")); // 323: hide_video_songs dihapus

    /** After Nv105.search: Konten entries left on settings/content are either moved (Umum) or dropped (removed rows). */
    public static List search(List list) {
        if (list == null) return null;
        try {
            Context c = NvCtx.ctx();
            Integer cat = null;
            for (Object o : list) {
                if (o instanceof SettingsSearchEntry && "settings/appearance".equals(((SettingsSearchEntry) o).route)) {
                    cat = Integer.valueOf(((SettingsSearchEntry) o).category);
                    break;
                }
            }
            ArrayList<Object> out = new ArrayList<Object>(list.size());
            for (Object o : list) {
                if (o instanceof SettingsSearchEntry) {
                    SettingsSearchEntry e = (SettingsSearchEntry) o;
                    if ("settings/content".equals(e.route)) {
                        String n = Nv105.name(c, e.title);
                        if (n == null || !UMUM.contains(n)) continue; // task 10 rows (and anything else left on Konten)
                        out.add(new SettingsSearchEntry(e.title, e.description, e.section, cat != null ? cat.intValue() : e.category,
                                "settings/appearance"));
                        continue;
                    }
                }
                out.add(o);
            }
            return Nv137Hub.search(c, Nv134.search(Collections.unmodifiableList(out)));   // 1.00 vc37: rows open their Opsi C screen   // 1.22 vc33 task 8: removed rows
        } catch (Throwable t) {
            Log.w(TAG, "133 search", t);
            return list;
        }
    }

    // ------------------------------------------------------------------ (10) stored values (from Nv107Lock.lockNow, every start)
    static void lock(Context ctx, Map<String, Object> m) {
        str(ctx, m, "addToPlaylistPosition", "BEGINNING");
        on(ctx, m, "showArtistDescription");
        on(ctx, m, "showArtistSubscriberCount");
        on(ctx, m, "showMonthlyListeners");
        off(ctx, m, "proxyEnabled");
        on(ctx, m, "show_most_stats_playlists");
        off(ctx, m, "randomizeHomeOrder");
        str(ctx, m, "topSize", "70");
        // "discover" (Atur pilihan cepat): not touched, the current/default value stays
    }

    private static void str(Context ctx, Map<String, Object> m, String key, String val) {
        String cur = null;
        try { cur = NvPrefs.string(ctx, key); } catch (Throwable ignored) {}
        if (!val.equals(cur)) m.put(key, val);
    }

    private static void off(Context ctx, Map<String, Object> m, String key) {
        Boolean cur = null;
        try { cur = NvPrefs.bool(ctx, key); } catch (Throwable ignored) {}
        if (cur == null || cur.booleanValue()) m.put(key, Boolean.FALSE);
    }

    private static void on(Context ctx, Map<String, Object> m, String key) {
        Boolean cur = null;
        try { cur = NvPrefs.bool(ctx, key); } catch (Throwable ignored) {}
        if (cur == null || !cur.booleanValue()) m.put(key, Boolean.TRUE);
    }
}
