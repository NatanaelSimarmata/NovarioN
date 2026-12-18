package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 248 (1.31, Nova 11:52): Mode mobil (Android Auto) dirombak total.
 * Halaman lama: teks judul/petunjuk tertutup foto latar, kartu bertumpuk tidak rapi.
 * Sekarang dialog layar penuh opak sesuai tema NovarioN (Nv120.Th), kartu per bagian,
 * teks selalu terbaca. Fungsi sama, pref DataStore yang sama:
 *  androidAutoSectionsOrder "liked:1,songs:1,artists:1,albums:1,playlists:1" (toggle + urut ulang ↑↓)
 *  androidAutoYouTubePlaylists (bool), androidAutoSearchLocalLimit (int),
 *  androidAutoTargetPlaylist (249/1.32: dipilih lewat picker di halaman ini sendiri;
 *  halaman asli settings/android_auto tidak dibuka lagi dari jalur mana pun).
 */
public final class Nv248Car {
    private Nv248Car() {}

    static final String[] IDS = {"liked", "songs", "artists", "albums", "playlists"};
    static final String[] ICONS = {"\u2665", "\u266A", "\uD83C\uDFA4", "\u25CE", "\u2630"};
    static final int[] LIMITS = {50, 100, 200, 500, 1000};

    static {
        Nv105T.p("car248_t", "Car mode (Android Auto)", "Mode mobil (Android Auto)", "Mode voiture (Android Auto)", "Autós mód (Android Auto)", "車モード（Android Auto）", "車載模式（Android Auto）");
        Nv105T.p("car248_sec", "Visible sections", "Bagian yang terlihat", "Sections visibles", "Látható részek", "表示するセクション", "顯示的部分");
        Nv105T.p("car248_hint", "Tap a section to show or hide it. Use ↑ ↓ to reorder — the first section opens by default.",
                "Ketuk bagian untuk menampilkan atau menyembunyikannya. Pakai ↑ ↓ untuk mengurutkan — bagian pertama tampil secara default.",
                "Touchez une section pour l'afficher ou la masquer. ↑ ↓ pour réordonner.",
                "Koppints a részre a megjelenítéshez. ↑ ↓ a sorrendhez.",
                "タップで表示/非表示。↑ ↓ で並べ替え。",
                "點按顯示或隱藏，↑ ↓ 調整次序。");
        Nv105T.p("car248_liked", "Liked songs", "Lagu yang disukai", "Titres aimés", "Kedvelt dalok", "高く評価した曲", "喜歡的歌曲");
        Nv105T.p("car248_songs", "Songs", "Lagu", "Titres", "Dalok", "曲", "歌曲");
        Nv105T.p("car248_artists", "Artists", "Artis", "Artistes", "Előadók", "アーティスト", "藝人");
        Nv105T.p("car248_albums", "Albums", "Album", "Albums", "Albumok", "アルバム", "專輯");
        Nv105T.p("car248_playlists", "Playlists", "Playlist", "Playlists", "Lejátszási listák", "プレイリスト", "播放清單");
        Nv105T.p("car248_target", "Quick-add target", "Tujuan tambah cepat", "Cible d'ajout rapide", "Gyors hozzáadás célja", "クイック追加先", "快速加入目標");
        Nv105T.p("car248_target_s", "Playlist used by the quick-add button in the car", "Playlist untuk tombol tambah cepat di mobil", "Playlist du bouton d'ajout rapide", "A gyors hozzáadás lejátszási listája", "車でのクイック追加用プレイリスト", "車載快速加入用的播放清單");
        Nv105T.p("car248_unset", "Not set — tap to choose", "Belum diatur — ketuk untuk memilih", "Non défini — toucher pour choisir", "Nincs beállítva", "未設定 — タップで選択", "未設定 — 點按選擇");
        Nv105T.p("car248_yt", "Show YouTube suggested playlists", "Tampilkan playlist yang disarankan YouTube", "Afficher les playlists suggérées par YouTube", "YouTube által ajánlott lejátszási listák", "YouTube のおすすめプレイリストを表示", "顯示 YouTube 建議播放清單");
        Nv105T.p("car248_mix", "Mix", "Mix", "Mix", "Mix", "ミックス", "Mix");
        Nv105T.p("car248_search", "Search options", "Opsi pencarian", "Options de recherche", "Keresési beállítások", "検索オプション", "搜尋選項");
        Nv105T.p("car248_limit", "Music search limit", "Batas pencarian musik", "Limite de recherche musicale", "Zenekeresési korlát", "音楽検索の上限", "音樂搜尋上限");
        Nv105T.p("car248_limit_s", "Local songs shown in search results. Unlimited can crash the app from low memory.",
                "Lagu lokal yang ditampilkan di hasil pencarian. Tanpa batas bisa membuat aplikasi crash karena kehabisan memori.",
                "Titres locaux dans les résultats. Sans limite, risque de plantage.",
                "Helyi dalok a találatokban. Korlát nélkül összeomolhat.",
                "検索結果のローカル曲。無制限はメモリ不足で落ちることがあります。",
                "搜尋結果中的本地歌曲。無上限可能因記憶體不足當機。");
        Nv105T.p("car248_songs_n", "%s songs", "%s lagu", "%s titres", "%s dal", "%s 曲", "%s 首歌");
        Nv105T.p("car248_pick", "Choose target playlist", "Pilih playlist tujuan", "Choisir la playlist cible", "Cél lejátszási lista", "追加先プレイリストを選択", "選擇目標播放清單");
        Nv105T.p("car248_none", "Not set", "Belum diatur", "Non défini", "Nincs beállítva", "未設定", "未設定");
        Nv105T.p("car248_none_s", "Quick-add asks every time", "Tambah cepat bertanya setiap kali", "L'ajout rapide demande à chaque fois", "A gyors hozzáadás mindig kérdez", "クイック追加のたびに確認", "快速加入時每次詢問");
        Nv105T.p("car248_nopl", "No playlists yet — create one in Library first", "Belum ada playlist — buat dulu di Perpustakaan", "Aucune playlist — créez-en une dans la Bibliothèque", "Még nincs lejátszási lista", "プレイリストがありません", "尚無播放清單");
    }

    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static final class Sec { String id; boolean on = true; Sec(String id) { this.id = id; } }

    static List<Sec> loadSecs(Context c) {
        Map<String, Sec> m = new LinkedHashMap<String, Sec>();
        for (String id : IDS) m.put(id, new Sec(id));
        List<Sec> out = new ArrayList<Sec>();
        try {
            NvPrefs.invalidate();
            String s = NvPrefs.string(c, "androidAutoSectionsOrder");
            if (s != null) for (String part : s.split(",")) {
                String[] kv = part.trim().split(":");
                Sec sec = m.remove(kv[0].trim());
                if (sec != null) { sec.on = kv.length < 2 || !"0".equals(kv[1].trim()); out.add(sec); }
            }
        } catch (Throwable ignored) {}
        out.addAll(m.values());
        return out;
    }

    static void saveSecs(Context c, List<Sec> secs) {
        StringBuilder b = new StringBuilder();
        for (Sec s : secs) { if (b.length() > 0) b.append(','); b.append(s.id).append(':').append(s.on ? '1' : '0'); }
        put(c, "androidAutoSectionsOrder", b.toString());
    }

    static void put(Context c, String k, Object v) {
        try {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put(k, v);
            NvDs.put(c, m);
            NvPrefs.invalidate();
        } catch (Throwable ignored) {}
    }

    /** 249 (1.32): satu-satunya halaman Mode mobil. Dipanggil smali/hub/search — harus PUBLIC. */
    public static void open(final Activity a) {
        if (a == null || a.isFinishing()) return;
        try { new Ui(a).show(); } catch (Throwable e) { try { NvUtil.toast(String.valueOf(e)); } catch (Throwable ignored) {} }
    }

    static final class Ui {
        final Activity a; final Nv120.Th th; final Dialog d;
        final List<Sec> secs; LinearLayout secBox, limitVal; TextView ytSw, targetSub;
        boolean yt; int limit = 100;

        Ui(Activity a) {
            this.a = a; this.th = Nv120.th(a);
            secs = loadSecs(a);
            try { Boolean b = NvPrefs.bool(a, "androidAutoYouTubePlaylists"); yt = b != null && b.booleanValue(); } catch (Throwable ignored) {}
            try { Integer li = NvPrefs.integer(a, "androidAutoSearchLocalLimit"); if (li != null) limit = li.intValue(); } catch (Throwable ignored) {}
            d = new Dialog(a, android.R.style.Theme_Material_NoActionBar);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            d.setContentView(build());
            try {
                Window w = d.getWindow();
                w.setLayout(-1, -1);
                w.setStatusBarColor(th.bg | 0xFF000000); w.setNavigationBarColor(th.bg | 0xFF000000);
            } catch (Throwable ignored) {}
        }

        void show() { d.show(); }

        GradientDrawable cardBg() {
            GradientDrawable g = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{Nv120.mix(th.card, th.acc, th.dark ? 0.14f : 0.08f), th.card});
            g.setCornerRadius(dp(a, 20));
            g.setStroke(Math.max(1, dp(a, 0.7f)), th.line);
            return g;
        }

        TextView tv(String s, float sp, int col, boolean bold) {
            TextView v = new TextView(a); v.setText(s); v.setTextSize(sp); v.setTextColor(col);
            if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
            return v;
        }

        LinearLayout card() {
            LinearLayout c = new LinearLayout(a);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setBackground(cardBg());
            c.setPadding(dp(a, 6), dp(a, 6), dp(a, 6), dp(a, 6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.leftMargin = dp(a, 16); lp.rightMargin = dp(a, 16); lp.bottomMargin = dp(a, 14);
            c.setLayoutParams(lp);
            return c;
        }

        TextView header(String s) {
            TextView h = tv(s, 13f, th.acc, true);
            h.setPadding(dp(a, 20), dp(a, 6), dp(a, 20), dp(a, 8));
            return h;
        }

        View build() {
            LinearLayout root = new LinearLayout(a);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundColor(th.bg | 0xFF000000);   // opak: teks tidak tertutup latar foto
            root.setFitsSystemWindows(true);

            LinearLayout bar = new LinearLayout(a);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            bar.setPadding(dp(a, 8), dp(a, 14), dp(a, 16), dp(a, 6));
            TextView back = tv("\u2039", 34f, th.fg, false);
            back.setPadding(dp(a, 10), 0, dp(a, 12), dp(a, 4));
            back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
            bar.addView(back);
            LinearLayout tx = new LinearLayout(a); tx.setOrientation(LinearLayout.VERTICAL);
            tx.addView(tv("\uD83D\uDE97  " + t("car248_t"), 20f, th.fg, true));
            tx.addView(tv(t("car248_hint"), 12.5f, th.fg2, false));
            bar.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            root.addView(bar);

            ScrollView sv = new ScrollView(a);
            sv.setVerticalScrollBarEnabled(false);
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(0, dp(a, 10), 0, dp(a, 24));
            sv.addView(col);
            root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

            col.addView(header(t("car248_sec")));
            LinearLayout c1 = card();
            secBox = new LinearLayout(a); secBox.setOrientation(LinearLayout.VERTICAL);
            c1.addView(secBox);
            col.addView(c1);
            renderSecs();

            LinearLayout c2 = card();
            targetSub = tv("", 12.5f, th.fg2, false);
            targetSub.setPadding(0, dp(a, 2), 0, 0);
            c2.addView(rowSub("\u2795", t("car248_target"), targetSub, new View.OnClickListener() {
                public void onClick(View v) { pickTarget(); }
            }));
            col.addView(c2);
            renderTarget();

            col.addView(header(t("car248_mix")));
            LinearLayout c3 = card();
            ytSw = switchView(yt);
            c3.addView(row("\u2630", t("car248_yt"), null, ytSw, new View.OnClickListener() {
                public void onClick(View v) {
                    yt = !yt;
                    put(a, "androidAutoYouTubePlaylists", Boolean.valueOf(yt));
                    paintSwitch(ytSw, yt);
                }
            }));
            col.addView(c3);

            col.addView(header(t("car248_search")));
            LinearLayout c4 = card();
            limitVal = new LinearLayout(a);
            c4.addView(row("\uD83D\uDD0E", t("car248_limit"), t("car248_limit_s"), limitVal, new View.OnClickListener() {
                public void onClick(View v) {
                    int i = 0;
                    for (int k = 0; k < LIMITS.length; k++) if (LIMITS[k] == limit) i = k;
                    limit = LIMITS[(i + 1) % LIMITS.length];
                    put(a, "androidAutoSearchLocalLimit", Integer.valueOf(limit));
                    renderLimit();
                }
            }));
            col.addView(c4);
            renderLimit();
            return root;
        }

        String targetId() {
            try { String v = NvPrefs.string(a, "androidAutoTargetPlaylist"); return v == null ? "auto" : v; }
            catch (Throwable ignored) { return "auto"; }
        }

        void renderTarget() {
            String id = targetId();
            String label = t("car248_unset");
            if (!"auto".equals(id) && id.length() > 0) {
                label = t("car248_target_s");
                try {
                    for (Nv120.Pl p : Nv120.playlists(true)) if (id.equals(p.id)) { label = p.name; break; }
                } catch (Throwable ignored) {}
            }
            if (targetSub != null) targetSub.setText(label);
        }

        /** 249: picker playlist tujuan di halaman ini (pengganti halaman asli). "auto" = belum diatur. */
        void pickTarget() {
            final Dialog pd = new Dialog(a, android.R.style.Theme_Material_NoActionBar);
            pd.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout root = new LinearLayout(a);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundColor(th.bg | 0xFF000000);
            root.setFitsSystemWindows(true);
            LinearLayout bar = new LinearLayout(a);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            bar.setPadding(dp(a, 8), dp(a, 14), dp(a, 16), dp(a, 6));
            TextView back = tv("\u2039", 34f, th.fg, false);
            back.setPadding(dp(a, 10), 0, dp(a, 12), dp(a, 4));
            back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { pd.dismiss(); } });
            bar.addView(back);
            bar.addView(tv(t("car248_pick"), 20f, th.fg, true));
            root.addView(bar);
            ScrollView sv = new ScrollView(a);
            sv.setVerticalScrollBarEnabled(false);
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(0, dp(a, 10), 0, dp(a, 24));
            sv.addView(col);
            root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
            final String cur = targetId();
            LinearLayout card = card();
            card.addView(pickRow(t("car248_none"), t("car248_none_s"), "auto".equals(cur) || cur.length() == 0,
                    new View.OnClickListener() { public void onClick(View v) {
                        put(a, "androidAutoTargetPlaylist", "auto"); renderTarget(); pd.dismiss();
                    } }));
            List<Nv120.Pl> pls = null;
            try { pls = Nv120.playlists(true); } catch (Throwable ignored) {}
            if (pls == null || pls.isEmpty()) {
                TextView e = tv(t("car248_nopl"), 13f, th.fg2, false);
                e.setPadding(dp(a, 16), dp(a, 12), dp(a, 16), dp(a, 12));
                card.addView(e);
            } else {
                for (final Nv120.Pl p : pls) {
                    View line = new View(a);
                    line.setBackgroundColor(th.line);
                    LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 0.7f)));
                    ll.leftMargin = dp(a, 68); ll.rightMargin = dp(a, 12);
                    card.addView(line, ll);
                    card.addView(pickRow(p.name, Nv105T.f("car248_songs_n", String.valueOf(p.count)), p.id.equals(cur),
                            new View.OnClickListener() { public void onClick(View v) {
                                put(a, "androidAutoTargetPlaylist", p.id); renderTarget(); pd.dismiss();
                            } }));
                }
            }
            col.addView(card);
            pd.setContentView(root);
            try {
                Window w = pd.getWindow();
                w.setLayout(-1, -1);
                w.setStatusBarColor(th.bg | 0xFF000000); w.setNavigationBarColor(th.bg | 0xFF000000);
            } catch (Throwable ignored) {}
            pd.show();
        }

        View pickRow(String title, String sub, boolean sel, View.OnClickListener click) {
            TextView check = tv(sel ? "\u2713" : "", 18f, th.acc, true);
            check.setPadding(dp(a, 8), dp(a, 6), dp(a, 8), dp(a, 6));
            return row("\u2630", title, sub, check, click);
        }

        /** row() with a live subtitle view (target playlist name). */
        View rowSub(String icon, String title, TextView sub, View.OnClickListener click) {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(dp(a, 12), dp(a, 12), dp(a, 12), dp(a, 12));
            TextView ic = tv(icon, 18f, th.acc, false);
            ic.setGravity(Gravity.CENTER);
            GradientDrawable ib = new Nv225Gd(); ib.setShape(GradientDrawable.OVAL);
            ib.setColor(Nv120.mix(th.card, th.acc, th.dark ? 0.30f : 0.18f));
            ic.setBackground(ib);
            r.addView(ic, new LinearLayout.LayoutParams(dp(a, 42), dp(a, 42)));
            LinearLayout tx = new LinearLayout(a); tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(dp(a, 14), 0, dp(a, 8), 0);
            tx.addView(tv(title, 16f, th.fg, true));
            tx.addView(sub);
            r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            r.addView(tv("\u203A", 22f, th.fg2, false));
            if (click != null) r.setOnClickListener(click);
            return r;
        }

        void renderLimit() {
            limitVal.removeAllViews();
            TextView v = tv(Nv105T.f("car248_songs_n", String.valueOf(limit)), 15f, th.acc, true);
            v.setPadding(dp(a, 8), dp(a, 6), dp(a, 8), dp(a, 6));
            limitVal.addView(v);
        }

        View row(String icon, String title, String sub, View right, View.OnClickListener click) {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(dp(a, 12), dp(a, 12), dp(a, 12), dp(a, 12));
            TextView ic = tv(icon, 18f, th.acc, false);
            ic.setGravity(Gravity.CENTER);
            GradientDrawable ib = new Nv225Gd(); ib.setShape(GradientDrawable.OVAL);
            ib.setColor(Nv120.mix(th.card, th.acc, th.dark ? 0.30f : 0.18f));
            ic.setBackground(ib);
            r.addView(ic, new LinearLayout.LayoutParams(dp(a, 42), dp(a, 42)));
            LinearLayout tx = new LinearLayout(a); tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(dp(a, 14), 0, dp(a, 8), 0);
            tx.addView(tv(title, 16f, th.fg, true));
            if (sub != null) { TextView s = tv(sub, 12.5f, th.fg2, false); s.setPadding(0, dp(a, 2), 0, 0); tx.addView(s); }
            r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            if (right != null) r.addView(right);
            if (click != null) r.setOnClickListener(click);
            return r;
        }

        TextView switchView(boolean on) {
            TextView s = tv(on ? "\u25CF" : "\u25CB", 20f, on ? th.acc : th.fg2, false);
            s.setGravity(Gravity.CENTER);
            paintSwitch(s, on);
            return s;
        }

        void paintSwitch(TextView s, boolean on) {
            s.setText(on ? "\u25CF" : "\u25CB");
            s.setTextColor(on ? th.acc : th.fg2);
            GradientDrawable g = new Nv225Gd();
            g.setCornerRadius(dp(a, 16));
            g.setColor(on ? Nv120.mix(th.card, th.acc, 0.45f) : th.card2);
            g.setStroke(Math.max(1, dp(a, 0.7f)), th.line);
            s.setBackground(g);
            s.setPadding(dp(a, 14), dp(a, 4), dp(a, 14), dp(a, 4));
        }

        void renderSecs() {
            secBox.removeAllViews();
            for (int i = 0; i < secs.size(); i++) {
                final int idx = i;
                final Sec sec = secs.get(i);
                int iconIdx = 0;
                for (int k = 0; k < IDS.length; k++) if (IDS[k].equals(sec.id)) iconIdx = k;
                LinearLayout right = new LinearLayout(a);
                right.setGravity(Gravity.CENTER_VERTICAL);
                TextView up = tv("\u2191", 18f, idx == 0 ? th.fg2 : th.fg, true);
                up.setPadding(dp(a, 8), dp(a, 8), dp(a, 4), dp(a, 8));
                up.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    if (idx == 0) return;
                    secs.remove(idx); secs.add(idx - 1, sec); saveSecs(a, secs); renderSecs();
                } });
                TextView dn = tv("\u2193", 18f, idx == secs.size() - 1 ? th.fg2 : th.fg, true);
                dn.setPadding(dp(a, 4), dp(a, 8), dp(a, 8), dp(a, 8));
                dn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    if (idx >= secs.size() - 1) return;
                    secs.remove(idx); secs.add(idx + 1, sec); saveSecs(a, secs); renderSecs();
                } });
                final TextView sw = switchView(sec.on);
                right.addView(up); right.addView(dn); right.addView(sw);
                View r = row(ICONS[iconIdx], t("car248_" + sec.id), null, right, new View.OnClickListener() {
                    public void onClick(View v) {
                        sec.on = !sec.on; saveSecs(a, secs); paintSwitch(sw, sec.on);
                    }
                });
                r.setAlpha(sec.on ? 1f : 0.55f);
                secBox.addView(r);
                if (i < secs.size() - 1) {
                    View line = new View(a);
                    line.setBackgroundColor(th.line);
                    LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 0.7f)));
                    ll.leftMargin = dp(a, 68); ll.rightMargin = dp(a, 12);
                    secBox.addView(line, ll);
                }
            }
        }
    }
}
