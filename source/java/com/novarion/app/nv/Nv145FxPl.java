package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.metrolist.music.models.MediaMetadata;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * NovarioN 1.08 vc45 worker "fx", task 2: "Pilih playlist" = put imported songs into one of the user's EXISTING local
 * playlists (Nova 2026-12-10 19:34: "gk ada pilihan pilih playlist"). Same NovarioN bottom-sheet look as Nv144FxDlg / the
 * 1.20 picker (Nv120Pl.sheet/cover/pill, colours Nv120.th). Songs already in the chosen playlist are skipped (no duplicates).
 * Playlists = Nv120.playlists(true): the user's editable playlists, without the automatic Terpopuler ones (LP_…), newest first.
 */
public final class Nv145FxPl {
    private Nv145FxPl() {}

    static final String TAG = "Nv145FxPl";

    static {
        Nv105T.p("fx145_pick", "Choose playlist", "Pilih playlist", "Choisir une playlist", "Lejátszási lista kiválasztása", "プレイリストを選択", "揀播放清單");
        Nv105T.p("fx145_pick_sub", "Add to one of your playlists", "Tambahkan ke playlist yang sudah ada", "Ajouter à une de vos playlists",
                "Hozzáadás egy meglévő listához", "既存のプレイリストに追加", "加入現有播放清單");
        Nv105T.p("fx145_pick_n", "%d songs will be added · songs already in it are skipped", "%d lagu akan ditambahkan · lagu yang sudah ada dilewati",
                "%d titres seront ajoutés · ceux déjà présents sont ignorés", "%d dal kerül hozzáadásra · a meglévők kimaradnak",
                "%d 曲を追加 · 既にある曲はスキップ", "會加入 %d 首歌 · 已有嘅歌會略過");
        Nv105T.p("fx145_search", "Search playlists", "Cari playlist", "Rechercher une playlist", "Lista keresése", "プレイリストを検索", "搜尋播放清單");
        Nv105T.p("fx145_none", "No playlists yet — use \"Save as playlist\" to make one.", "Belum ada playlist — pakai \"Simpan sebagai playlist\" untuk membuat.",
                "Aucune playlist — utilisez « Enregistrer en playlist ».", "Még nincs lista — használd a „Mentés lejátszási listaként” gombot.",
                "プレイリストがありません —「プレイリストとして保存」で作成できます。", "未有播放清單 — 用「儲存為播放清單」建立。");
        Nv105T.p("fx145_nomatch", "No playlist with that name", "Tidak ada playlist dengan nama itu", "Aucune playlist de ce nom", "Nincs ilyen nevű lista",
                "その名前のプレイリストはありません", "冇呢個名嘅播放清單");
        Nv105T.p("fx145_added", "%1$d songs added to %2$s", "%1$d lagu ditambahkan ke %2$s", "%1$d titres ajoutés à %2$s", "%1$d dal hozzáadva: %2$s",
                "%1$d 曲を %2$s に追加しました", "已加入 %1$d 首歌到 %2$s");
        Nv105T.p("fx145_added_skip", "%1$d songs added to %2$s · %3$d already there", "%1$d lagu ditambahkan ke %2$s · %3$d sudah ada",
                "%1$d titres ajoutés à %2$s · %3$d déjà présents", "%1$d dal hozzáadva: %2$s · %3$d már benne volt",
                "%1$d 曲を %2$s に追加 · %3$d 曲は追加済み", "已加入 %1$d 首歌到 %2$s · %3$d 首已經有");
        Nv105T.p("fx145_all_there", "All songs are already in %2$s", "Semua lagu sudah ada di %2$s", "Tous les titres sont déjà dans %2$s",
                "Minden dal már benne van: %2$s", "すべての曲が既に %2$s にあります", "全部歌已經喺 %2$s");
        Nv105T.p("fx145_fail", "Couldn't add the songs", "Gagal menambahkan lagu", "Impossible d’ajouter les titres", "Nem sikerült hozzáadni",
                "曲を追加できませんでした", "加唔到首歌");
    }

    /** Calling it loads the fx145_* strings (class init). */
    static void strings() {}

    static int dp(android.content.Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    static String t(String k) { return Nv105T.t(k); }

    /** Main thread. Reads the playlists off the main thread, then shows the picker. after = run after a successful add (may be null). */
    public static void pick(final Activity a, final List<MediaMetadata> mds, final Runnable after) {
        if (a == null || mds == null || mds.isEmpty()) return;
        Nv120.IO.execute(new Runnable() { public void run() {
            List<Nv120.Pl> pls;
            try { pls = Nv120.playlists(true); } catch (Throwable e) { pls = new ArrayList<Nv120.Pl>(); }
            final List<Nv120.Pl> fp = pls;
            Nv120Pl.ui(new Runnable() { public void run() {
                try { if (!a.isFinishing()) show(a, mds, fp, after); } catch (Throwable e) { Log.w(TAG, "show", e); NvUtil.toast(t("fx145_fail")); }
            }});
        }});
    }

    static void show(final Activity a, final List<MediaMetadata> mds, final List<Nv120.Pl> pls, final Runnable after) {
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(0, dp(a, 12), 0, dp(a, 14));
        TextView h = Nv120.one(a, t("fx145_pick"), 19f, th.fg, true);
        h.setPadding(dp(a, 20), dp(a, 4), dp(a, 20), dp(a, 2));
        c.addView(h);
        int uniq = new HashSet<String>(ids(mds)).size();
        TextView s = Nv120.tv(a, Nv105T.f("fx145_pick_n", uniq), 13f, th.fg2, false);
        s.setPadding(dp(a, 20), 0, dp(a, 20), dp(a, 8));
        c.addView(s);
        final Dialog[] d = new Dialog[1];
        final boolean[] once = {false};
        final LinearLayout list = Nv120Pl.col(a);
        if (pls.isEmpty()) {
            TextView e = Nv120.tv(a, t("fx145_none"), 14f, th.fg2, false);
            e.setPadding(dp(a, 20), dp(a, 14), dp(a, 20), dp(a, 14));
            c.addView(e);
        } else {
            if (pls.size() > 7) {
                final EditText q = new EditText(a);
                q.setSingleLine(true);
                q.setHint(t("fx145_search"));
                q.setTextColor(th.fg); q.setHintTextColor(th.fg2);
                q.setBackground(Nv120.box(th.card2, dp(a, 14), th.line, dp(a, 1)));
                q.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 10));
                LinearLayout.LayoutParams ql = new LinearLayout.LayoutParams(-1, -2);
                ql.leftMargin = dp(a, 20); ql.rightMargin = dp(a, 20); ql.bottomMargin = dp(a, 6);
                c.addView(q, ql);
                q.addTextChangedListener(new TextWatcher() {
                    public void beforeTextChanged(CharSequence x, int i, int j, int k) {}
                    public void onTextChanged(CharSequence x, int i, int j, int k) {}
                    public void afterTextChanged(Editable e) { fill(a, th, list, pls, mds, e.toString(), d, once, after); }
                });
            }
            c.addView(list, new LinearLayout.LayoutParams(-1, -2));
            fill(a, th, list, pls, mds, "", d, once, after);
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

    static void fill(final Activity a, final Nv120.Th th, LinearLayout list, List<Nv120.Pl> pls, final List<MediaMetadata> mds,
                     String query, final Dialog[] d, final boolean[] once, final Runnable after) {
        list.removeAllViews();
        int shown = 0;
        for (final Nv120.Pl p : pls) {
            if (!Nv145FxPure.matches(p.name, query)) continue;
            shown++;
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
                if (once[0]) return; once[0] = true;
                Nv120Pl.dismiss(d[0]);
                addTo(p.id, p.name, mds, after);
            }});
            list.addView(r);
        }
        if (shown == 0) {
            TextView e = Nv120.tv(a, t("fx145_nomatch"), 14f, th.fg2, false);
            e.setPadding(dp(a, 20), dp(a, 12), dp(a, 20), dp(a, 12));
            list.addView(e);
        }
    }

    /** Off the main thread: append (Nv120.addAll skips songs already in the playlist and repeats), then toast. */
    static void addTo(final String plId, final String plName, final List<MediaMetadata> mds, final Runnable after) {
        Nv120.IO.execute(new Runnable() { public void run() {
            int total = new HashSet<String>(ids(mds)).size();
            int n;
            try { n = Nv120.addAll(plId, mds); } catch (Throwable e) { Log.w(TAG, "add", e); n = -1; }
            String k = Nv145FxPure.resultKey(n, total);
            String msg;
            if ("fx145_fail".equals(k)) msg = t(k);
            else if ("fx145_all_there".equals(k)) msg = t(k).replace("%2$s", plName);
            else msg = Nv105T.f(k, n, plName, total - n);
            NvUtil.toast(msg);
            if (n > 0 && after != null) Nv120Pl.ui(after);
        }});
    }

    static List<String> ids(List<MediaMetadata> mds) {
        List<String> o = new ArrayList<String>();
        if (mds != null) for (MediaMetadata m : mds) if (m != null && m.id != null) o.add(m.id);
        return o;
    }
}
