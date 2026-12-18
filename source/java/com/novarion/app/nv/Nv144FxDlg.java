package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.metrolist.music.models.MediaMetadata;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * NovarioN 1.07 vc44 worker "fix", item 4: NovarioN-themed replacements (same bottom-sheet look as the 1.20 playlist picker /
 * Nv120Pl.ask, colours from Nv120.th = the active NovarioN theme) for two old system-themed AlertDialogs:
 *  - Impor result dialog (Nv116.importResult): list preview, playlist name, Simpan sebagai playlist / Simpan ke Favorit / Putar / Batal.
 *  - old add-to-playlist list (Nv119Menu.addToPlaylist): "Buat playlist baru" + user playlists with cover and count.
 * Same actions as before. Each returns false on any failure -> the caller shows its old dialog (no feature lost).
 */
public final class Nv144FxDlg {
    private Nv144FxDlg() {}

    static final String TAG = "Nv144FxDlg";

    static int dp(android.content.Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    static String t(String k) { return Nv105T.t(k); }

    // ============================================================== Impor result
    /** Main thread. true = themed sheet shown. */
    public static boolean importResult(final Activity a, final List<NvYtm.Item> items) {
        if (a == null || items == null || items.isEmpty() || a.isFinishing()) return false;
        try {
            Nv145FxPl.strings();   // 1.08 vc45: fx145_* strings
            final Nv120.Th th = Nv120.th(a);
            LinearLayout c = Nv120Pl.col(a);
            c.setPadding(dp(a, 22), dp(a, 18), dp(a, 22), dp(a, 16));
            TextView h = Nv120.tv(a, Nv105T.f("imp116_found", items.size()), 19f, th.fg, true);
            c.addView(h);

            String[] ti = new String[items.size()], ar = new String[items.size()];
            for (int i = 0; i < items.size(); i++) { ti[i] = items.get(i).title; ar[i] = items.get(i).artistName; }
            TextView list = Nv120.tv(a, Nv144FxPure.previewList(ti, ar, 12), 14f, th.fg2, false);
            list.setLineSpacing(0, 1.12f);
            list.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
            list.setBackground(Nv120.box(th.card2, dp(a, 16), th.line, dp(a, 1)));
            LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, -2); ll.topMargin = dp(a, 12);
            c.addView(list, ll);

            final EditText name = new EditText(a);
            name.setSingleLine(true);
            name.setHint(t("imp116_name"));
            name.setText(items.size() == 1 ? items.get(0).title : Nv105T.t("tx152_imp") + " " + new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date()));
            name.setTextColor(th.fg); name.setHintTextColor(th.fg2);
            name.setBackground(Nv120.box(th.card2, dp(a, 14), th.line, dp(a, 1)));
            name.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
            LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(-1, -2); el.topMargin = dp(a, 12);
            c.addView(name, el);

            final Dialog[] d = new Dialog[1];
            final boolean[] once = {false};
            TextView save = big(a, th, t("imp116_save"), true);
            save.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (once[0]) return; once[0] = true;
                Nv120Pl.dismiss(d[0]);
                List<MediaMetadata> mds = new ArrayList<MediaMetadata>();
                for (NvYtm.Item it : items) mds.add(Nv120.md(it));
                String nm = name.getText().toString().trim();
                // 1.08 vc45 fx: = NEW playlist with the typed name (existing playlists moved to "Pilih playlist" below, no double list)
                final String fn = nm.length() == 0 ? Nv105T.t("tx152_imp") : nm;
                Nv120.IO.execute(new Runnable() { public void run() {
                    String id = Nv120.create(fn);
                    int n = id == null ? -1 : Nv120.addAll(id, mds);
                    NvUtil.toast(n < 0 ? NvText.t("imp_fail") : Nv105T.f("imp116_saved", fn, n));
                }});
            }});
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2); sl.topMargin = dp(a, 16);
            c.addView(save, sl);
            // 1.08 vc45 fx (task 2): existing playlist as target, duplicates skipped
            TextView pick = big(a, th, Nv105T.t("fx145_pick"), false);
            pick.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (once[0]) return; once[0] = true;
                Nv120Pl.dismiss(d[0]);
                List<MediaMetadata> mds = new ArrayList<MediaMetadata>();
                for (NvYtm.Item it : items) mds.add(Nv120.md(it));
                Nv145FxPl.pick(a, mds, null);
            }});
            LinearLayout.LayoutParams kl = new LinearLayout.LayoutParams(-1, -2); kl.topMargin = dp(a, 10);
            c.addView(pick, kl);
            TextView fav = big(a, th, t("imp119_fav"), false);
            fav.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (once[0]) return; once[0] = true;
                Nv120Pl.dismiss(d[0]);
                Nv119.likeAll(a, items);
            }});
            LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(-1, -2); fl.topMargin = dp(a, 10);
            c.addView(fav, fl);

            LinearLayout btns = new LinearLayout(a);
            btns.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            TextView cancel = Nv120Pl.pill(a, th, t("gl116_cancel"), false);
            TextView play = Nv120Pl.pill(a, th, t("imp116_play"), false);
            btns.addView(cancel);
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-2, -2); pl.leftMargin = dp(a, 10);
            btns.addView(play, pl);
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(a, 12);
            c.addView(btns, bl);
            cancel.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); } });
            play.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (once[0]) return; once[0] = true;
                Nv120Pl.dismiss(d[0]);
                NvUtil.play(items, 0, name.getText().toString());
            }});

            d[0] = Nv120Pl.sheet(a, th, c);
            d[0].show();
            return true;
        } catch (Throwable e) { Log.w(TAG, "import", e); return false; }
    }

    /** Full-width rounded button: filled = accent (primary action), else card2 with outline. */
    static TextView big(Activity a, Nv120.Th th, String s, boolean filled) {
        TextView b = new TextView(a);
        b.setText(s);
        b.setTextSize(15.5f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setSingleLine(true); b.setEllipsize(TextUtils.TruncateAt.END);
        b.setPadding(dp(a, 18), dp(a, 13), dp(a, 18), dp(a, 13));
        b.setTextColor(filled ? th.onAcc : th.fg);
        b.setBackground(filled ? Nv120.box(th.acc, dp(a, 26), 0, 0) : Nv120.box(th.card2, dp(a, 26), th.line, dp(a, 1)));
        return b;
    }

    // ============================================================== add to playlist (one song)
    /** Main thread. true = themed sheet will be shown (playlists are read off the main thread first). */
    public static boolean addToPlaylist(final Activity a, final MediaMetadata md) {
        if (a == null || md == null || a.isFinishing()) return false;
        try {
            Nv120.IO.execute(new Runnable() { public void run() {
                List<Nv120.Pl> pls;
                try { pls = Nv120.playlists(true); } catch (Throwable e) { pls = new ArrayList<Nv120.Pl>(); }
                final List<Nv120.Pl> fp = pls;
                Nv120Pl.ui(new Runnable() { public void run() {
                    try { if (!a.isFinishing()) showAdd(a, md, fp); }
                    catch (Throwable e) { Log.w(TAG, "add sheet", e); fallbackAdd(a, md); }
                }});
            }});
            return true;
        } catch (Throwable e) { Log.w(TAG, "add", e); return false; }
    }

    static void fallbackAdd(Activity a, MediaMetadata md) {
        // old system dialog as last resort (Nv144FxDlg.addToPlaylist returns false only synchronously; this covers a late failure)
        try { Nv119Menu.addToPlaylistOld(a, md); } catch (Throwable ignored) {}
    }

    static void showAdd(final Activity a, final MediaMetadata md, List<Nv120.Pl> pls) {
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(0, dp(a, 12), 0, dp(a, 14));
        TextView h = Nv120.one(a, t("pm119_addpl"), 19f, th.fg, true);
        h.setPadding(dp(a, 20), dp(a, 4), dp(a, 20), dp(a, 2));
        c.addView(h);
        if (md.title != null) {
            TextView s = Nv120.one(a, md.title, 13.5f, th.fg2, false);
            s.setPadding(dp(a, 20), 0, dp(a, 20), dp(a, 8));
            c.addView(s);
        }
        final Dialog[] d = new Dialog[1];
        final List<MediaMetadata> one = new ArrayList<MediaMetadata>(); one.add(md);
        c.addView(Nv120Pl.row(a, th, "plus", t("pl120_new"), null, new View.OnClickListener() { public void onClick(View v) {
            Nv120Pl.dismiss(d[0]);
            Nv120Pl.ask(a, t("pl120_new"), t("pm119_newpl"), md.title, t("pm119_create"), new Nv120List.Cb<String>() { public void on(final String name) {
                Nv120.IO.execute(new Runnable() { public void run() {
                    String id = Nv120.create(name);
                    int n = id == null ? -1 : Nv120.addAll(id, one);
                    toastAdded(n, name);
                }});
            }});
        }}));
        if (!pls.isEmpty()) {
            TextView s = Nv120.one(a, t("pl120_exist"), 13.5f, th.fg2, true);
            s.setPadding(dp(a, 20), dp(a, 10), dp(a, 20), dp(a, 4));
            c.addView(s);
        }
        for (final Nv120.Pl p : pls) {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(dp(a, 20), dp(a, 8), dp(a, 20), dp(a, 8));
            r.addView(Nv120Pl.cover(a, th, p.thumb, false, dp(a, 44), 8), new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
            LinearLayout tx = Nv120Pl.col(a);
            tx.addView(Nv120.one(a, p.name, 15.5f, th.fg, false));
            tx.addView(Nv120.one(a, Nv105T.f("pl120_n", p.count), 12.5f, th.fg2, false));
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(a, 14);
            r.addView(tx, tl);
            r.setBackground(Nv120Pl.ripple(a));
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                Nv120Pl.dismiss(d[0]);
                Nv120.IO.execute(new Runnable() { public void run() { toastAdded(Nv120.addAll(p.id, one), p.name); } });
            }});
            c.addView(r);
        }
        TextView cancel = Nv120Pl.pill(a, th, t("pm119_cancel"), false);
        LinearLayout bw = new LinearLayout(a);
        bw.setGravity(Gravity.END);
        bw.setPadding(dp(a, 20), dp(a, 8), dp(a, 20), 0);
        bw.addView(cancel);
        c.addView(bw, new LinearLayout.LayoutParams(-1, -2));
        cancel.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); } });
        d[0] = Nv120Pl.sheet(a, th, c);
        d[0].show();
    }

    static void toastAdded(int n, String plName) {
        Nv144Fx.strings();
        String k = Nv144FxPure.addedKey(n);
        if ("imp_fail".equals(k)) NvUtil.toast(NvText.t("imp_fail"));
        else NvUtil.toast(Nv105T.f(k, plName));
    }
}
