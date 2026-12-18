package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * r23 task 12: chat "+" = multi-song picker. Search "Cari lagu...", tabs YouTube / Spotify
 * (Deezer data, labelled) / Favorit / Lagu / Unduhan / Riwayat / Playlist / Musik lokal.
 * Multi-select, send selected as song cards. Reuses existing sources: Nv106.searchSongs,
 * Nv106Sp Deezer search, song.db via Nv120 rows/queries.
 */
public final class Nv179Pick {
    private Nv179Pick() {}

    public interface Sender { void send(List<String> songJsons); }
    public interface Attach { void attach(int which); }   // 0 photo 1 video 2 location 3 sticker

    static final class Song { String id, title, artist, thumb; }

    static {
        Nv105T.p("pk179_search", "Search songs...", "Cari lagu...", "Rechercher des chansons...", "Dal keresése...", "曲を検索...", "搜尋歌曲...");
        Nv105T.p("pk179_send", "Send %d songs", "Kirim %d lagu", "Envoyer %d chansons", "%d dal küldése", "%d曲を送信", "傳送 %d 首歌");
        Nv105T.p("pk179_empty", "No songs here yet", "Belum ada lagu di sini", "Aucune chanson ici", "Még nincs itt dal", "ここにはまだ曲がありません", "這裡還沒有歌曲");
        Nv105T.p("pk179_fav", "Favourites", "Favorit", "Favoris", "Kedvencek", "お気に入り", "最愛");
        Nv105T.p("pk179_songs", "Songs", "Lagu", "Chansons", "Dalok", "曲", "歌曲");
        Nv105T.p("pk179_dl", "Downloads", "Unduhan", "Téléchargements", "Letöltések", "ダウンロード", "下載");
        Nv105T.p("pk179_hist", "History", "Riwayat", "Historique", "Előzmények", "履歴", "記錄");
        Nv105T.p("pk179_pl", "Playlist", "Playlist", "Playlist", "Lejátszási lista", "プレイリスト", "播放清單");
        Nv105T.p("pk179_local", "Local music", "Musik lokal", "Musique locale", "Helyi zene", "ローカル音楽", "本機音樂");
        Nv105T.p("pk179_back_pl", "‹ Playlists", "‹ Playlist", "‹ Playlists", "‹ Lejátszási listák", "‹ プレイリスト", "‹ 播放清單");
    }

    public static void show(final Activity a, final Sender sender, final Attach attach) {
        final Nv120.Th th = Nv120.th(a);
        final int dp1 = Math.round(a.getResources().getDisplayMetrics().density);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(th.bg);
        root.setPadding(dp1 * 14, dp1 * 12, dp1 * 14, dp1 * 10);
        final EditText search = new EditText(a);
        search.setHint(Nv105T.t("pk179_search"));
        search.setTextColor(th.fg); search.setHintTextColor(th.fg2); search.setTextSize(15f);
        search.setSingleLine(true);
        search.setBackground(Nv120.box(th.card, dp1 * 14, 0, 0));
        search.setPadding(dp1 * 14, dp1 * 10, dp1 * 14, dp1 * 10);
        root.addView(search);
        // attach chips (photo/video/location/sticker stay reachable; + itself is the picker)
        if (attach != null) {
            LinearLayout chips = new LinearLayout(a);
            chips.setPadding(0, dp1 * 8, 0, 0);
            String[] labels = {"🖼 " + Nv105T.t("ch178_photo"), "🎬 " + Nv105T.t("ch178_video"),
                    "📍 " + Nv105T.t("ch178_loc"), "☺ " + Nv105T.t("ch178_sticker")};
            for (int i = 0; i < labels.length; i++) {
                final int w = i;
                TextView chip = Nv120.tv(a, labels[i], 12.5f, th.fg, false);
                chip.setBackground(Nv120.box(th.card, dp1 * 16, 0, 0));
                chip.setPadding(dp1 * 12, dp1 * 7, dp1 * 12, dp1 * 7);
                chip.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { attach.attach(w); } });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
                if (i > 0) lp.leftMargin = dp1 * 8;
                chips.addView(chip, lp);
            }
            HorizontalScrollView hs = new HorizontalScrollView(a);
            hs.setHorizontalScrollBarEnabled(false);
            hs.addView(chips);
            root.addView(hs);
        }
        final LinearLayout tabs = new LinearLayout(a);
        tabs.setPadding(0, dp1 * 10, 0, dp1 * 6);
        HorizontalScrollView ths = new HorizontalScrollView(a);
        ths.setHorizontalScrollBarEnabled(false);
        ths.addView(tabs);
        root.addView(ths);
        final ScrollView sv = new ScrollView(a);
        final LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        final TextView sendBtn = Nv120.tv(a, "", 15f, Nv120.on(th.acc), true);
        sendBtn.setGravity(Gravity.CENTER);
        sendBtn.setBackground(Nv120.box(th.acc, dp1 * 16, 0, 0));
        sendBtn.setPadding(dp1 * 16, dp1 * 13, dp1 * 16, dp1 * 13);
        LinearLayout.LayoutParams sb = new LinearLayout.LayoutParams(-1, -2);
        sb.topMargin = dp1 * 10;
        root.addView(sendBtn, sb);

        final AlertDialog dlg = new AlertDialog.Builder(a).setView(root).create();
        final Map<String, Song> selected = new LinkedHashMap<String, Song>();
        final String[] tab = {"youtube"};
        final String[] playlistId = {null};
        final List<Song> current = new ArrayList<Song>();
        final Runnable[] render = {null};
        final Runnable updateSend = new Runnable() { public void run() {
            sendBtn.setText(Nv105T.f("pk179_send", selected.size()));
            sendBtn.setAlpha(selected.isEmpty() ? 0.45f : 1f);
        }};
        render[0] = new Runnable() { public void run() {
            list.removeAllViews();
            String q = search.getText().toString();
            if ("playlist".equals(tab[0]) && playlistId[0] == null) {
                // playlist chooser
                Nv114.SOC.execute(new Runnable() { public void run() {
                    final List<Nv120.Pl> pls = Nv120.playlists(false);
                    a.runOnUiThread(new Runnable() { public void run() {
                        list.removeAllViews();
                        if (pls.isEmpty()) empty(list, a, th);
                        for (final Nv120.Pl p : pls) {
                            if (!Nv179Pure.songMatches(p.name, "", q)) continue;
                            TextView row = Nv120.tv(a, "♪  " + p.name + "  ·  " + p.count, 15f, th.fg, false);
                            row.setPadding(dp1 * 10, dp1 * 13, dp1 * 10, dp1 * 13);
                            row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                                playlistId[0] = p.id; render[0].run();
                            }});
                            list.addView(row);
                        }
                    }});
                }});
                return;
            }
            TextView loading = Nv120.tv(a, "…", 15f, th.fg2, false);
            loading.setGravity(Gravity.CENTER); loading.setPadding(0, dp1 * 18, 0, dp1 * 18);
            list.addView(loading);
            final String t0 = tab[0], q0 = q, pl0 = playlistId[0];
            Nv114.SOC.execute(new Runnable() { public void run() {
                final List<Song> songs = load(t0, q0, pl0);
                a.runOnUiThread(new Runnable() { public void run() {
                    if (!t0.equals(tab[0])) return;
                    current.clear(); current.addAll(songs);
                    list.removeAllViews();
                    if (pl0 != null) {
                        TextView back = Nv120.tv(a, Nv105T.t("pk179_back_pl"), 14f, th.accFg, true);
                        back.setPadding(dp1 * 10, dp1 * 10, dp1 * 10, dp1 * 6);
                        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                            playlistId[0] = null; render[0].run();
                        }});
                        list.addView(back);
                    }
                    if (songs.isEmpty()) empty(list, a, th);
                    for (final Song s : songs) {
                        LinearLayout row = new LinearLayout(a);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setPadding(dp1 * 6, dp1 * 7, dp1 * 6, dp1 * 7);
                        ImageView iv = new ImageView(a);
                        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                        GradientDrawable ig = new Nv225Gd(); ig.setCornerRadius(dp1 * 8); ig.setColor(th.card);
                        iv.setBackground(ig); iv.setClipToOutline(true);
                        if (s.thumb != null && s.thumb.length() > 0) try { NvUtil.image(iv, s.thumb, dp1 * 56); } catch (Throwable ignored) {}
                        row.addView(iv, new LinearLayout.LayoutParams(dp1 * 48, dp1 * 48));
                        LinearLayout tx = new LinearLayout(a); tx.setOrientation(LinearLayout.VERTICAL);
                        TextView ti = Nv120.one(a, s.title, 14.5f, th.fg, true);
                        TextView ar = Nv120.one(a, s.artist == null ? "" : s.artist, 12.5f, th.fg2, false);
                        tx.addView(ti); tx.addView(ar);
                        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
                        tl.leftMargin = dp1 * 10;
                        row.addView(tx, tl);
                        final CheckBox cb = new CheckBox(a);
                        cb.setChecked(selected.containsKey(s.id));
                        row.addView(cb);
                        View.OnClickListener toggle = new View.OnClickListener() { public void onClick(View v) {
                            if (selected.containsKey(s.id)) selected.remove(s.id); else selected.put(s.id, s);
                            cb.setChecked(selected.containsKey(s.id));
                            updateSend.run();
                        }};
                        row.setOnClickListener(toggle);
                        cb.setOnClickListener(toggle);
                        list.addView(row);
                    }
                    if ("spotify".equals(t0)) {
                        TextView at = Nv120.tv(a, Nv105T.t("sp_attr"), 11f, th.fg2, false);
                        at.setGravity(Gravity.CENTER); at.setPadding(0, dp1 * 10, 0, dp1 * 6);
                        list.addView(at);
                    }
                }});
            }});
        }};
        String[] tabKeys = Nv179Pure.PICK_TABS;
        String[] tabLabels = {"YouTube", "Spotify", Nv105T.t("pk179_fav"), Nv105T.t("pk179_songs"),
                Nv105T.t("pk179_dl"), Nv105T.t("pk179_hist"), Nv105T.t("pk179_pl"), Nv105T.t("pk179_local")};
        final List<TextView> tabViews = new ArrayList<TextView>();
        for (int i = 0; i < tabKeys.length; i++) {
            final String k = tabKeys[i];
            final TextView tv = Nv120.tv(a, tabLabels[i], 13.5f, th.fg, true);
            tv.setPadding(dp1 * 14, dp1 * 8, dp1 * 14, dp1 * 8);
            tv.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                tab[0] = k; playlistId[0] = null;
                for (int j = 0; j < tabViews.size(); j++) {
                    boolean on = tabKeys[j].equals(k);
                    tabViews.get(j).setBackground(Nv120.box(on ? th.acc : th.card, dp1 * 16, 0, 0));
                    tabViews.get(j).setTextColor(on ? Nv120.on(th.acc) : th.fg);
                }
                render[0].run();
            }});
            tv.setBackground(Nv120.box(i == 0 ? th.acc : th.card, dp1 * 16, 0, 0));
            if (i == 0) tv.setTextColor(Nv120.on(th.acc));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            if (i > 0) lp.leftMargin = dp1 * 8;
            tabs.addView(tv, lp);
            tabViews.add(tv);
        }
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) {}
            public void onTextChanged(CharSequence s, int x, int y, int z) {}
            public void afterTextChanged(Editable s) {
                search.removeCallbacks(render[0]);
                search.postDelayed(render[0], 600);   // debounce online search
            }
        });
        sendBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            if (selected.isEmpty()) return;
            List<String> jsons = new ArrayList<String>();
            for (Song s : selected.values())
                jsons.add(Nv113Chat.songJson(s.id, s.title, s.artist,
                        s.thumb != null && s.thumb.length() > 0 ? s.thumb : "https://i.ytimg.com/vi/" + s.id + "/hqdefault.jpg"));
            dlg.dismiss();
            sender.send(jsons);
        }});
        updateSend.run();
        dlg.show();
        if (dlg.getWindow() != null) dlg.getWindow().setLayout(-1, Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.86f));
        render[0].run();
    }

    static void empty(LinearLayout list, Activity a, Nv120.Th th) {
        TextView tv = Nv120.tv(a, Nv105T.t("pk179_empty"), 14f, th.fg2, false);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, 40, 0, 40);
        list.addView(tv);
    }

    static Song of(Nv120.Row r) {
        Song s = new Song(); s.id = r.id; s.title = r.title; s.artist = r.artist; s.thumb = r.thumb; return s;
    }
    static List<Song> rows(List<Nv120.Row> rs, String q) {
        List<Song> out = new ArrayList<Song>();
        if (rs != null) for (Nv120.Row r : rs) {
            if (r == null || r.id == null || Nv179Pure.isLocalId(r.id)) continue;
            if (!Nv179Pure.songMatches(r.title, r.artist, q)) continue;
            out.add(of(r));
            if (out.size() >= 100) break;
        }
        return out;
    }

    /** Background thread. */
    static List<Song> load(String tab, String q, String playlistId) {
        List<Song> out = new ArrayList<Song>();
        try {
            if ("youtube".equals(tab)) {
                if (q == null || q.trim().length() == 0) return rows(Nv120.likedRows(), q);
                List items = Nv106.searchSongs(q.trim());
                if (items != null) for (Object o : items) {
                    if (!(o instanceof NvYtm.Item)) continue;
                    NvYtm.Item it = (NvYtm.Item) o;
                    if (it.id == null) continue;
                    Song s = new Song(); s.id = it.id; s.title = it.title; s.artist = it.artistName; s.thumb = it.thumb;
                    out.add(s);
                }
            } else if ("spotify".equals(tab)) {
                if (q == null || q.trim().length() == 0) return out;
                Nv106Sp.Res r = Nv106Sp.search(q.trim());
                if (r != null && r.tracks != null) for (Nv106Sp.It it : r.tracks) {
                    // Deezer track -> resolve to a YouTube song card when matched; else keep
                    // title/artist with a search id placeholder is dishonest, so match first.
                    Song s = match(it);
                    if (s != null) out.add(s);
                }
            } else if ("favorit".equals(tab)) {
                return rows(Nv120.likedRows(), q);
            } else if ("lagu".equals(tab)) {
                List<Nv120.Row> rs = new ArrayList<Nv120.Row>();
                for (String[] r : Nv120.q("SELECT " + Nv120.ROW_COLS + " FROM song s WHERE s.inLibrary IS NOT NULL ORDER BY s.title LIMIT 200"))
                    rs.add(Nv120.row(r, 0));
                return rows(rs, q);
            } else if ("unduhan".equals(tab)) {
                return rows(Nv120.downloadedRows(), q);
            } else if ("riwayat".equals(tab)) {
                List<Nv120.Row> rs = new ArrayList<Nv120.Row>();
                for (String[] r : Nv120.q("SELECT " + Nv120.ROW_COLS + " FROM song s JOIN (SELECT songId, MAX(timestamp) ts FROM event GROUP BY songId) e ON e.songId = s.id ORDER BY e.ts DESC LIMIT 100"))
                    rs.add(Nv120.row(r, 0));
                return rows(rs, q);
            } else if ("playlist".equals(tab)) {
                if (playlistId != null) return rows(Nv120.playlistRows(playlistId), q);
            } else if ("lokal".equals(tab)) {
                List<Nv120.Row> rs = new ArrayList<Nv120.Row>();
                for (String[] r : Nv120.q("SELECT " + Nv120.ROW_COLS + " FROM song s WHERE s.id LIKE 'nvl:%' OR s.id LIKE 'LOCAL\\_%' ESCAPE '\\' ORDER BY s.title LIMIT 200"))
                    rs.add(Nv120.row(r, 0));
                for (Nv120.Row r : rs) if (Nv179Pure.songMatches(r.title, r.artist, q)) out.add(of(r));
            }
        } catch (Throwable t) { android.util.Log.w(NvCtx.TAG, "179 pick " + tab, t); }
        return out;
    }

    static Song match(Nv106Sp.It it) {
        try {
            String q = (it.name == null ? "" : it.name) + " " + (it.sub == null ? "" : it.sub);
            List items = Nv106.searchSongs(q.trim());
            if (items != null && !items.isEmpty() && items.get(0) instanceof NvYtm.Item) {
                NvYtm.Item y = (NvYtm.Item) items.get(0);
                Song s = new Song(); s.id = y.id; s.title = it.name; s.artist = it.sub;
                s.thumb = it.img != null ? it.img : y.thumb;
                return s.id == null ? null : s;
            }
        } catch (Throwable ignored) {}
        return null;
    }
}
