package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.text.Layout;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.StaticLayout;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.ImageSpan;
import android.text.style.StyleSpan;
import android.text.util.Linkify;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.novarion.app.nv.Nv140CoreChan.*;
import com.novarion.app.nv.Nv140Yt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.04 vc41 worker "chan": channel page like the current YouTube app (Nova's reference image/27/27ccfd96…):
 * top bar ← + search-in-channel; header = banner, round photo LEFT + big bold name + verified badge,
 * "@handle · subs · videos", one-line description "...selengkapnya" and "Instagram dan N link lainnya" (both open the
 * Deskripsi channel sheet), Subscribe (red) / "Disubscribe ▼" grey pill (bell options + Berhenti subscribe), Gabung
 * only when the channel offers memberships (official join page). Scrollable full-label tabs Beranda · Video · Shorts ·
 * Live · Playlist · Postingan · Toko (only those the channel has), sort chips Terbaru / Populer / Terlama from
 * YouTube's own chips. One ListView: header + rows (video rows recycled, other rows built once, images loaded lazily).
 * No ads: data comes from Nv140CoreChan, which never reads ad / promo / merch-as-ad renderers.
 */
final class Nv140ChPage {
    private Nv140ChPage() {}

    static final String TAG = "NvCh141";

    static {
        try { Class.forName("com.novarion.app.nv.Nv140UiKit"); } catch (Throwable ignored) {}
        Nv105T.p("ch141_t_home", "Home", "Beranda", "Accueil", "Kezdőlap", "ホーム", "首頁");
        Nv105T.p("ch141_t_videos", "Videos", "Video", "Vidéos", "Videók", "動画", "影片");
        Nv105T.p("ch141_t_shorts", "Shorts", "Shorts", "Shorts", "Shorts", "ショート", "Shorts");
        Nv105T.p("ch141_t_live", "Live", "Live", "En direct", "Élő", "ライブ", "直播");
        Nv105T.p("ch141_t_playlists", "Playlists", "Playlist", "Playlists", "Lejátszási listák", "再生リスト", "播放清單");
        Nv105T.p("ch141_t_posts", "Posts", "Postingan", "Posts", "Bejegyzések", "投稿", "貼文");
        Nv105T.p("ch141_t_store", "Store", "Toko", "Boutique", "Bolt", "ストア", "商店");
        Nv105T.p("ch141_sub", "Subscribe", "Subscribe", "S'abonner", "Feliratkozás", "チャンネル登録", "訂閱");
        Nv105T.p("ch141_subbed", "Subscribed", "Disubscribe", "Abonné", "Feliratkozva", "登録済み", "已訂閱");
        Nv105T.p("ch141_join", "Join", "Gabung", "Rejoindre", "Csatlakozás", "メンバーになる", "加入");
        Nv105T.p("ch141_more", "...more", "...selengkapnya", "...plus", "...több", "...もっと見る", "...更多");
        Nv105T.p("ch141_about", "Channel description", "Deskripsi channel", "Description de la chaîne", "Csatorna leírása", "チャンネルの説明", "頻道說明");
        Nv105T.p("ch141_desc", "Description", "Deskripsi", "Description", "Leírás", "説明", "說明");
        Nv105T.p("ch141_links", "Links", "Link", "Liens", "Linkek", "リンク", "連結");
        Nv105T.p("ch141_info", "More info", "Info selengkapnya", "Plus d'infos", "További információ", "詳細情報", "更多資訊");
        Nv105T.p("ch141_search", "Search channel", "Telusuri channel", "Rechercher dans la chaîne", "Keresés a csatornán", "チャンネル内を検索", "搜尋頻道");
        Nv105T.p("ch141_empty", "Nothing here yet", "Belum ada konten di sini", "Rien pour l'instant", "Még nincs itt semmi", "まだ何もありません", "這裡還沒有內容");
        Nv105T.p("ch141_noresult", "No results", "Tidak ada hasil", "Aucun résultat", "Nincs találat", "結果がありません", "沒有結果");
        Nv105T.p("ch141_unsub", "Unsubscribe", "Berhenti subscribe", "Se désabonner", "Leiratkozás", "登録解除", "取消訂閱");
        Nv105T.p("ch141_notif_ok", "Notifications updated", "Notifikasi diperbarui", "Notifications mises à jour", "Értesítések frissítve", "通知を更新しました", "已更新通知");
        Nv105T.p("ch141_open_fail", "Can't open the link", "Tidak bisa membuka link", "Impossible d'ouvrir le lien", "A link nem nyitható meg", "リンクを開けません", "無法開啟連結");
        Nv105T.p("ch141_join_fail", "Can't open the join page", "Tidak bisa membuka halaman Gabung", "Impossible d'ouvrir la page d'adhésion", "A csatlakozási oldal nem nyitható meg", "メンバーシップページを開けません", "無法開啟加入頁面");
        Nv105T.p("ch141_votes", "%s votes", "%s suara", "%s votes", "%s szavazat", "%s 票", "%s 票");
        Nv105T.p("ch141_likes", "%s likes", "%s suka", "%s j'aime", "%s kedvelés", "高評価 %s", "%s 個喜歡");
        // icons (same 24x24 DSL as Nv140UiKit; registered here, rendered by Nv140UiKit.Ic)
        Map<String, String> I = Nv140UiKit.ICONS;
        String bell = "S M6 16.5 V11 C6 7.7 8.7 5 12 5 C15.3 5 18 7.7 18 11 V16.5 L19.5 18 H4.5 Z | S M10 20.5 H14 | S M12 3 V5";
        I.put("ch_bell", bell);
        I.put("ch_bell_all", bell + " | S M3.3 9.5 C3.6 7.1 4.7 5.1 6.4 3.7 | S M20.7 9.5 C20.4 7.1 19.3 5.1 17.6 3.7");
        I.put("ch_bell_off", bell + " | S M3.5 3.5 L20.5 20.5");
        I.put("ch_chev", "S M6.5 9.5 L12 15 L17.5 9.5");
        I.put("ch_link", "S M9.5 14.5 L14.5 9.5 | S M8.5 11.5 L6.6 13.4 C5.1 14.9 5.1 17.4 6.6 18.9 C8.1 20.4 10.6 20.4 12.1 18.9 L14 17 | S M15.5 12.5 L17.4 10.6 C18.9 9.1 18.9 6.6 17.4 5.1 C15.9 3.6 13.4 3.6 11.9 5.1 L10 7");
        I.put("ch_star", "S M12 3.5 L14.6 8.8 L20.4 9.6 L16.2 13.7 L17.2 19.5 L12 16.8 L6.8 19.5 L7.8 13.7 L3.6 9.6 L9.4 8.8 Z");
        I.put("ch_people", "S O9 8.5 3.2 | S M3 19.5 C3.5 15.9 6 14 9 14 C12 14 14.5 15.9 15 19.5 | S M15.5 5.6 C17.3 5.9 18.5 7.3 18.5 9 C18.5 10.7 17.3 12.1 15.5 12.4 | S M17 14.3 C19.3 14.9 20.7 16.8 21 19.5");
        I.put("ch_vbox", "S R3 5 21 19 2 | F M10 9 L15 12 L10 15 Z");
        I.put("ch_trend", "S M3 17 L9 11 L13 15 L21 7 | S M15.5 7 H21 V12.5");
        I.put("ch_info", "S O12 12 9 | S M12 11 V16.5 | F O12 7.8 1.1");
        I.put("ch_globe", "S O12 12 9 | S M3 12 H21 | S M12 3 C9.5 5.8 8.5 8.8 8.5 12 C8.5 15.2 9.5 18.2 12 21 C14.5 18.2 15.5 15.2 15.5 12 C15.5 8.8 14.5 5.8 12 3");
        I.put("ch_pin", "S M12 21 C12 21 5.5 14.8 5.5 10 C5.5 6.4 8.4 3.5 12 3.5 C15.6 3.5 18.5 6.4 18.5 10 C18.5 14.8 12 21 12 21 Z | S O12 10 2.5");
        I.put("ch_unsub", "S O10 8 3.5 | S M3.5 20 C4 16.3 6.6 14 10 14 C11.6 14 13 14.5 14.1 15.4 | S M16 18 H22");
        I.put("ch_ext", "S M14 4 H20 V10 | S M20 4 L11 13 | S M18 14 V19.5 H4.5 V6 H10");
        I.put("ch_check", "S M5 12.5 L10 17.5 L19 7.5");
    }

    static String t(String k) { return Nv140UiKit.t(k); }

    /** Full channel page incl. top bar (pushed by Nv140UiPages.channel). */
    static View build(Nv140UiPages.Host h, String channelId) { return new ChUi(h, channelId).root; }

    // ================================================================== tab state
    static final class St {
        final String key; String query;
        final List<Object> rows = new ArrayList<Object>();   // Video (recycled row) or VRow
        final List<Object> carry = new ArrayList<Object>();  // grid leftovers waiting for the next page
        String cont; boolean loading, started, end, failed; String err;
        List<Chip> chips; int chip = -1; int gen;
        St(String key) { this.key = key; }
    }

    /** A pre-built row; images are loaded the first time it is shown. */
    static final class VRow {
        final View v; Runnable load; boolean loaded;
        VRow(View v, Runnable load) { this.v = v; this.load = load; }
    }

    // ================================================================== page
    static final class ChUi {
        final Nv140UiPages.Host h; final Activity a; final Nv140UiKit.Pal p; final Context c; final String id;
        final LinearLayout root;
        final ListView lv; final Ad ad = new Ad();
        final LinearLayout head, tabRow, chipRow, btnRow;
        final HorizontalScrollView tabScroll, chipScroll;
        final ImageView banner, av; final View bannerBox;
        final TextView name, meta, desc, links, barTitle;
        final LinearLayout linksRow;
        final FrameLayout footer;
        final EditText et; final View searchBox; final Nv140UiKit.Ic searchIc;
        Info in; boolean infoLoading;
        final Map<String, St> states = new HashMap<String, St>();
        St cur, beforeSearch;
        View subPill; Nv140UiKit.Ic subBell, subChev; TextView subTx;

        int dp(float v) { return Nv140UiKit.dp(a, v); }

        ChUi(Nv140UiPages.Host host, String channelId) {
            h = host; a = host.act(); p = host.pal(); c = a.getApplicationContext(); id = channelId;
            root = new LinearLayout(a);
            root.setOrientation(LinearLayout.VERTICAL);
            Nv177YtTheme.apply(root, p.bg, p.dark);   // r22 task 10: full theme imagery
            root.setClickable(true);
            // 1.07 vc44 (ai): hardware/gesture Back closes the in-channel search first (like the top ←)
            Nv144AiBack.set(root, new Nv144AiBack.Fn() { public boolean onBack() {
                if (searchBox.getVisibility() == View.VISIBLE || (cur != null && "search".equals(cur.key))) { closeSearch(); return true; }
                return false;
            }});

            // ---- top bar: ← , (name when scrolled), 🔍 search in channel
            LinearLayout bar = new LinearLayout(a);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            bar.setBackgroundColor(0);   // r22 task 10: imagery shows through
            Nv140UiKit.Ic back = Nv140UiKit.icon(a, "back", p.text);
            back.pad = 0.25f;
            back.setContentDescription(t("yt140_back"));
            Nv140UiKit.press(back, p, 0, dp(24));
            back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (searchBox.getVisibility() == View.VISIBLE) closeSearch(); else h.pop(); } });
            bar.addView(back, new LinearLayout.LayoutParams(dp(56), dp(48)));
            barTitle = Nv140UiKit.lines(Nv140UiKit.tv(a, "", 18f, p.text, true), 1);
            barTitle.setVisibility(View.INVISIBLE);
            bar.addView(barTitle, new LinearLayout.LayoutParams(0, -2, 1f));
            LinearLayout sb = new LinearLayout(a);
            sb.setGravity(Gravity.CENTER_VERTICAL);
            sb.setBackground(Nv140UiKit.round(p.chip, dp(20)));
            sb.setPadding(dp(14), 0, dp(4), 0);
            et = new EditText(a);
            et.setHint(t("ch141_search"));
            et.setSingleLine(true);
            et.setTextSize(15f);
            et.setTextColor(p.text);
            et.setHintTextColor(p.text2);
            et.setBackground(null);
            et.setPadding(0, 0, 0, 0);
            et.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
            sb.addView(et, new LinearLayout.LayoutParams(0, dp(40), 1f));
            Nv140UiKit.Ic clr = Nv140UiKit.icon(a, "close", p.text);
            clr.pad = 0.28f;
            Nv140UiKit.press(clr, p, 0, dp(18));
            clr.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { closeSearch(); } });
            sb.addView(clr, new LinearLayout.LayoutParams(dp(36), dp(36)));
            searchBox = sb;
            sb.setVisibility(View.GONE);
            LinearLayout.LayoutParams sbl = new LinearLayout.LayoutParams(0, dp(40), 1f); sbl.rightMargin = dp(12);
            bar.addView(sb, sbl);
            searchIc = Nv140UiKit.icon(a, "search", p.text);
            searchIc.pad = 0.25f;
            searchIc.setContentDescription(t("ch141_search"));
            Nv140UiKit.press(searchIc, p, 0, dp(24));
            searchIc.setVisibility(View.GONE);   // shown once the channel says it has a search tab
            searchIc.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openSearch(); } });
            bar.addView(searchIc, new LinearLayout.LayoutParams(dp(48), dp(48)));
            et.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                public boolean onEditorAction(TextView v, int aid, KeyEvent e) {
                    if (aid == EditorInfo.IME_ACTION_SEARCH || (e != null && e.getKeyCode() == KeyEvent.KEYCODE_ENTER && e.getAction() == KeyEvent.ACTION_DOWN)) { submitSearch(); return true; }
                    return false;
                }
            });
            root.addView(bar, new LinearLayout.LayoutParams(-1, dp(52)));

            // ---- header
            head = new LinearLayout(a);
            head.setOrientation(LinearLayout.VERTICAL);
            head.setBackgroundColor(0);   // r22 task 10: imagery shows through
            FrameLayout bb = new Nv140UiList.Ratio(a, 1f / 6.2f);
            banner = new ImageView(a);
            banner.setScaleType(ImageView.ScaleType.CENTER_CROP);
            banner.setBackgroundColor(p.ph);
            bb.addView(banner, new FrameLayout.LayoutParams(-1, -1));
            roundClip(bb, dp(12));
            bannerBox = bb;
            bb.setVisibility(View.GONE);
            LinearLayout.LayoutParams bbl = new LinearLayout.LayoutParams(-1, -2); bbl.leftMargin = dp(16); bbl.rightMargin = dp(16); bbl.bottomMargin = dp(12);
            head.addView(bb, bbl);
            LinearLayout top = new LinearLayout(a);
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.setPadding(dp(16), 0, dp(16), 0);
            av = Nv140UiKit.circle(a, p.ph);
            top.addView(av, new LinearLayout.LayoutParams(dp(84), dp(84)));
            LinearLayout tc = new LinearLayout(a);
            tc.setOrientation(LinearLayout.VERTICAL);
            name = Nv140UiKit.lines(Nv140UiKit.tv(a, "", 26f, p.text, false), 2);
            name.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD));
            tc.addView(name);
            meta = Nv140UiKit.lines(Nv140UiKit.tv(a, "", 13.5f, p.text2, false), 2);
            meta.setLineSpacing(dp(2), 1f);
            LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-2, -2); ml.topMargin = dp(6);
            tc.addView(meta, ml);
            LinearLayout.LayoutParams tcl = new LinearLayout.LayoutParams(0, -2, 1f); tcl.leftMargin = dp(16);
            top.addView(tc, tcl);
            head.addView(top);
            desc = Nv140UiKit.tv(a, "", 14f, p.text2, false);
            desc.setMaxLines(2);
            desc.setLineSpacing(dp(2), 1f);
            desc.setPadding(dp(16), 0, dp(16), 0);
            desc.setVisibility(View.GONE);
            Nv140UiKit.press(desc, p, 0, 0);
            desc.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { aboutSheet(); } });
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, -2); dl.topMargin = dp(12);
            head.addView(desc, dl);
            linksRow = new LinearLayout(a);
            linksRow.setGravity(Gravity.CENTER_VERTICAL);
            linksRow.setPadding(dp(16), dp(6), dp(16), dp(6));
            Nv140UiKit.press(linksRow, p, 0, 0);
            linksRow.addView(Nv140UiKit.icon(a, "ch_link", p.text), new LinearLayout.LayoutParams(dp(16), dp(16)));
            links = Nv140UiKit.lines(Nv140UiKit.tv(a, "", 14f, p.text, false), 1);
            LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(0, -2, 1f); ll.leftMargin = dp(6);
            linksRow.addView(links, ll);
            linksRow.setVisibility(View.GONE);
            linksRow.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { aboutSheet(); } });
            LinearLayout.LayoutParams lrl = new LinearLayout.LayoutParams(-1, -2); lrl.topMargin = dp(4);
            head.addView(linksRow, lrl);
            btnRow = new LinearLayout(a);
            btnRow.setPadding(dp(16), 0, dp(16), 0);
            LinearLayout.LayoutParams brl = new LinearLayout.LayoutParams(-1, -2); brl.topMargin = dp(12);
            head.addView(btnRow, brl);
            tabRow = new LinearLayout(a);
            tabRow.setPadding(dp(4), 0, dp(4), 0);
            tabScroll = new HorizontalScrollView(a);
            tabScroll.setHorizontalScrollBarEnabled(false);
            tabScroll.setFillViewport(false);
            tabScroll.addView(tabRow);
            LinearLayout.LayoutParams tsl = new LinearLayout.LayoutParams(-1, -2); tsl.topMargin = dp(12);
            head.addView(tabScroll, tsl);
            View line = new View(a); line.setBackgroundColor(p.line);
            head.addView(line, new LinearLayout.LayoutParams(-1, Math.max(1, dp(0.7f))));
            chipRow = new LinearLayout(a);
            chipRow.setPadding(dp(12), dp(12), dp(12), dp(6));
            chipScroll = new HorizontalScrollView(a);
            chipScroll.setHorizontalScrollBarEnabled(false);
            chipScroll.addView(chipRow);
            chipScroll.setVisibility(View.GONE);
            head.addView(chipScroll, new LinearLayout.LayoutParams(-1, -2));
            head.setLayoutParams(new AbsListView.LayoutParams(-1, -2));

            // ---- list
            lv = new ListView(a);
            lv.setDivider(null);
            lv.setSelector(new android.graphics.drawable.ColorDrawable(0));
            lv.setCacheColorHint(0);
            lv.setVerticalScrollBarEnabled(false);
            lv.addHeaderView(head, null, false);
            footer = new FrameLayout(a);
            ProgressBar fp = new ProgressBar(a);
            try { fp.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Nv140UiKit.RED)); } catch (Throwable ignored) {}
            footer.addView(fp, new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
            footer.setLayoutParams(new AbsListView.LayoutParams(-1, dp(64)));
            footer.setVisibility(View.GONE);
            lv.addFooterView(footer, null, false);
            lv.setAdapter(ad);
            lv.setOnScrollListener(new AbsListView.OnScrollListener() {
                public void onScrollStateChanged(AbsListView v, int s) {}
                public void onScroll(AbsListView v, int first, int vis, int total) {
                    barTitle.setVisibility(first > 0 && searchBox.getVisibility() != View.VISIBLE ? View.VISIBLE : View.INVISIBLE);
                    St s = cur;
                    if (s != null && !s.loading && !s.end && !s.failed && s.cont != null && total > 0 && first + vis >= total - 4) load(s, s.cont);
                }
            });
            root.addView(lv, new LinearLayout.LayoutParams(-1, 0, 1f));
            loadInfo();
        }

        // ------------------------------------------------------------ channel info / header
        void loadInfo() {
            if (infoLoading) return;
            infoLoading = true;
            St tmp = new St("_info"); tmp.loading = true; cur = tmp; footer.setVisibility(View.VISIBLE); ad.notifyDataSetChanged();
            Nv140UiKit.bg(new Nv140UiKit.Job<Res<Info>>() { public Res<Info> run() { return Nv140ChApi.info(c, id); } },
                    new Nv140UiKit.Done<Res<Info>>() { public void on(Res<Info> r) {
                        infoLoading = false;
                        footer.setVisibility(View.GONE);
                        if (r == null || !r.ok || r.v == null) {
                            St e = new St("_info"); e.failed = true; e.err = Nv140UiKit.t("yt140_err") + "\n" + Nv140UiKit.errText(r); cur = e;
                            ad.notifyDataSetChanged();
                            return;
                        }
                        in = r.v;
                        bindHeader();
                        String first = in.firstKey != null && has(in.firstKey) ? in.firstKey : in.ch.tabs.isEmpty() ? "videos" : in.ch.tabs.get(0).key;
                        if (in.ch.tabs.isEmpty()) { Tab tb = new Tab(); tb.key = "videos"; tb.params = Nv140YtApi.VIDEOS_PARAMS; in.ch.tabs.add(tb); buildTabs(); }
                        select(first);
                    }});
        }

        boolean has(String key) { for (Tab t : in.ch.tabs) if (key.equals(t.key)) return true; return false; }

        void bindHeader() {
            final Channel ch = in.ch;
            int w = a.getResources().getDisplayMetrics().widthPixels;
            if (ch.banner != null) { bannerBox.setVisibility(View.VISIBLE); Nv140UiKit.img(banner, ch.banner, w); }
            Nv140UiKit.img(av, ch.thumb, dp(84));
            SpannableStringBuilder nb = new SpannableStringBuilder(ch.name == null ? "" : ch.name);
            if (ch.verified) {
                nb.append("  ");
                Verified vd = new Verified(p.text2, p.bg);
                int s = Math.round(name.getTextSize() * 0.62f);
                vd.setBounds(0, 0, s, s);
                nb.setSpan(new ImageSpan(vd, ImageSpan.ALIGN_BASELINE), nb.length() - 1, nb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            name.setText(nb);
            barTitle.setText(ch.name == null ? "" : ch.name);
            StringBuilder m = new StringBuilder();
            for (String s : new String[]{ch.handle, ch.subs, ch.videoCount}) if (s != null && s.length() > 0) { if (m.length() > 0) m.append(" \u00B7 "); m.append(s); }
            meta.setText(m.toString());
            if (ch.description != null && ch.description.trim().length() > 0) {
                desc.setVisibility(View.VISIBLE);
                fitMore(desc, oneLine(ch.description));
            } else if (in.aboutCont != null) {   // no preview text but an about sheet: still offer it
                desc.setVisibility(View.VISIBLE);
                fitMore(desc, "");
            }
            if (ch.linkSummary != null) { linksRow.setVisibility(View.VISIBLE); links.setText(ch.linkSummary); }
            searchIc.setVisibility(in.searchParams != null ? View.VISIBLE : View.GONE);
            buildButtons();
            buildTabs();
        }

        /** Description preview in max 2 lines ending with a bold "...selengkapnya" (tap = about sheet). */
        void fitMore(final TextView tv, final String text) {
            tv.post(new Runnable() { public void run() {
                int w = tv.getWidth() - tv.getPaddingLeft() - tv.getPaddingRight();
                if (w <= 0) { tv.postDelayed(this, 50); return; }
                String more = t("ch141_more");
                CharSequence full = withMore(text, more);
                if (lines(full, tv, w) <= 2) { tv.setText(full); return; }
                int lo = 0, hi = text.length();
                while (lo < hi) {
                    int mid = (lo + hi + 1) / 2;
                    if (lines(withMore(text.substring(0, mid).trim() + "\u2026", more), tv, w) <= 2) lo = mid; else hi = mid - 1;
                }
                tv.setText(withMore(text.substring(0, lo).trim() + "\u2026", more));
            }});
        }

        CharSequence withMore(String text, String more) {
            SpannableStringBuilder b = new SpannableStringBuilder(text);
            if (b.length() > 0) b.append(' ');
            int s = b.length();
            b.append(more);
            b.setSpan(new ForegroundColorSpan(p.text), s, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            b.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), s, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            return b;
        }

        @SuppressWarnings("deprecation")
        int lines(CharSequence s, TextView tv, int w) {
            try { return new StaticLayout(s, tv.getPaint(), w, Layout.Alignment.ALIGN_NORMAL, tv.getLineSpacingMultiplier(), tv.getLineSpacingExtra(), false).getLineCount(); }
            catch (Throwable e) { return 1; }
        }

        String oneLine(String s) { return s.replace('\n', ' ').replaceAll("\\s+", " ").trim(); }

        // ------------------------------------------------------------ Subscribe / Disubscribe ▼ / Gabung
        void buildButtons() {
            btnRow.removeAllViews();
            final Channel ch = in.ch;
            LinearLayout sp = new LinearLayout(a);
            sp.setGravity(Gravity.CENTER);
            sp.setPadding(dp(12), 0, dp(12), 0);
            subBell = Nv140UiKit.icon(a, "ch_bell", p.text);
            sp.addView(subBell, new LinearLayout.LayoutParams(dp(22), dp(22)));
            subTx = Nv140UiKit.lines(Nv140UiKit.tv(a, "", 15f, p.text, true), 1);
            LinearLayout.LayoutParams stl = new LinearLayout.LayoutParams(-2, -2); stl.leftMargin = dp(8); stl.rightMargin = dp(6);
            sp.addView(subTx, stl);
            subChev = Nv140UiKit.icon(a, "ch_chev", p.text);
            sp.addView(subChev, new LinearLayout.LayoutParams(dp(20), dp(20)));
            subPill = sp;
            sp.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (in == null) return;
                if (ch.subscribed) subMenu();
                else Nv140UiPages.toggleSub(a, ch, true, new Runnable() { public void run() { styleSub(); } });
            }});
            LinearLayout.LayoutParams spl = new LinearLayout.LayoutParams(0, dp(42), 1f);
            btnRow.addView(sp, spl);
            if (ch.hasMembership) {
                LinearLayout jp = new LinearLayout(a);
                jp.setGravity(Gravity.CENTER);
                jp.setPadding(dp(12), 0, dp(12), 0);
                Nv140UiKit.press(jp, p, p.greyBtn, dp(21));
                jp.addView(Nv140UiKit.icon(a, "ch_star", p.text), new LinearLayout.LayoutParams(dp(22), dp(22)));
                TextView jt = Nv140UiKit.lines(Nv140UiKit.tv(a, t("ch141_join"), 15f, p.text, true), 1);
                LinearLayout.LayoutParams jtl = new LinearLayout.LayoutParams(-2, -2); jtl.leftMargin = dp(8);
                jp.addView(jt, jtl);
                jp.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv140YtUi.openJoin(a, ch.id, ch.joinUrl); } });
                LinearLayout.LayoutParams jpl = new LinearLayout.LayoutParams(0, dp(42), 1f); jpl.leftMargin = dp(8);
                btnRow.addView(jp, jpl);
            }
            styleSub();
        }

        void styleSub() {
            if (in == null || subPill == null) return;
            Channel ch = in.ch;
            if (ch.subscribed) {
                Nv140UiKit.press(subPill, p, p.greyBtn, dp(21));
                subTx.setText(t("ch141_subbed")); subTx.setTextColor(p.text);
                subBell.set(bellIcon(in.notifIcon), p.text); subBell.setVisibility(View.VISIBLE);
                subChev.set("ch_chev", p.text); subChev.setVisibility(View.VISIBLE);
            } else {
                Nv140UiKit.press(subPill, p, Nv140UiKit.RED_BTN, dp(21));
                subTx.setText(t("ch141_sub")); subTx.setTextColor(0xFFFFFFFF);
                subBell.setVisibility(View.GONE); subChev.setVisibility(View.GONE);
            }
        }

        String bellIcon(String yt) {
            if (yt == null) return "ch_bell";
            if (yt.contains("OFF")) return "ch_bell_off";
            if (yt.contains("ACTIVE") || yt.contains("RING")) return "ch_bell_all";
            return "ch_bell";
        }

        /** ▼ of the subscribed pill: bell options (when YouTube sent them) + Berhenti subscribe (with confirm). */
        void subMenu() {
            try {
                final Channel ch = in.ch;
                LinearLayout col = new LinearLayout(a);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setPadding(0, dp(8), 0, dp(8));
                final Dialog[] d = new Dialog[1];
                for (final NotifOpt n : in.notif) {
                    View r = Nv140UiActions.sheetRow(a, p, bellIcon(n.icon), n.label, new View.OnClickListener() { public void onClick(View x) {
                        d[0].dismiss();
                        setNotif(n);
                    }});
                    if (n.icon != null && n.icon.equals(in.notifIcon) && r instanceof LinearLayout)
                        ((LinearLayout) r).addView(Nv140UiKit.icon(a, "ch_check", p.text), new LinearLayout.LayoutParams(dp(22), dp(22)));
                    col.addView(r);
                }
                col.addView(Nv140UiActions.sheetRow(a, p, "ch_unsub", t("ch141_unsub"), new View.OnClickListener() { public void onClick(View x) {
                    d[0].dismiss();
                    try {
                        new AlertDialog.Builder(a).setMessage(Nv140UiKit.f("yt140_unsub_q", ch.name == null ? "" : ch.name))
                                .setNegativeButton(t("yt140_cancel"), null)
                                .setPositiveButton(t("yt140_unsub"), new android.content.DialogInterface.OnClickListener() {
                                    public void onClick(android.content.DialogInterface dd, int w) { Nv140UiPages.toggleSub(a, ch, false, new Runnable() { public void run() { styleSub(); } }); }
                                }).show();
                    } catch (Throwable e) { Log.w(TAG, "unsub", e); }
                }}));
                d[0] = Nv140UiActions.sheet(a, p, col);
                d[0].show();
            } catch (Throwable e) { Log.w(TAG, "subMenu", e); }
        }

        void setNotif(final NotifOpt n) {
            final String old = in.notifIcon;
            in.notifIcon = n.icon;
            styleSub();
            Nv140UiKit.bg(new Nv140UiKit.Job<Res<Boolean>>() { public Res<Boolean> run() { return Nv140ChApi.notif(c, n.params); } },
                    new Nv140UiKit.Done<Res<Boolean>>() { public void on(Res<Boolean> r) {
                        if (r != null && r.ok) Nv140UiKit.toast(t("ch141_notif_ok"));
                        else { in.notifIcon = old; styleSub(); Nv140UiKit.toast(Nv140UiKit.f("yt140_failed", Nv140UiKit.errText(r))); }
                    }});
        }

        // ------------------------------------------------------------ tabs + chips
        final Map<String, View[]> tabViews = new HashMap<String, View[]>();

        void buildTabs() {
            tabRow.removeAllViews(); tabViews.clear();
            for (final Tab tb : in.ch.tabs) {
                LinearLayout cell = new LinearLayout(a);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                Nv140UiKit.press(cell, p, 0, 0);
                TextView tv = Nv140UiKit.tv(a, label(tb), 15.5f, p.text2, true);
                tv.setSingleLine(true);
                tv.setEllipsize(null);
                tv.setPadding(dp(14), dp(12), dp(14), dp(11));
                cell.addView(tv, new LinearLayout.LayoutParams(-2, -2));
                View ul = new View(a);
                ul.setBackgroundColor(p.text);
                ul.setVisibility(View.INVISIBLE);
                LinearLayout.LayoutParams ull = new LinearLayout.LayoutParams(-1, dp(2.5f)); ull.leftMargin = dp(8); ull.rightMargin = dp(8);
                cell.addView(ul, ull);
                cell.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    if (searchBox.getVisibility() == View.VISIBLE) closeSearchUi();
                    if (cur != null && tb.key.equals(cur.key)) return;
                    select(tb.key);
                }});
                tabRow.addView(cell, new LinearLayout.LayoutParams(-2, -2));
                tabViews.put(tb.key, new View[]{tv, ul, cell});
            }
        }

        String label(Tab tb) {
            String k = "ch141_t_" + tb.key;
            String s = t(k);
            return s == null || s.equals(k) ? (tb.title == null ? tb.key : tb.title) : s;
        }

        void markTab(String key) {
            for (Map.Entry<String, View[]> e : tabViews.entrySet()) {
                boolean on = e.getKey().equals(key);
                ((TextView) e.getValue()[0]).setTextColor(on ? p.text : p.text2);
                e.getValue()[1].setVisibility(on ? View.VISIBLE : View.INVISIBLE);
                if (on) { final View cell = e.getValue()[2]; tabScroll.post(new Runnable() { public void run() {
                    int l = cell.getLeft(), r = cell.getRight(), sx = tabScroll.getScrollX(), w = tabScroll.getWidth();
                    if (l < sx) tabScroll.smoothScrollTo(l, 0); else if (r > sx + w) tabScroll.smoothScrollTo(r - w, 0);
                }}); }
            }
        }

        void select(String key) {
            St s = states.get(key);
            if (s == null) { s = new St(key); states.put(key, s); }
            show(s);
            markTab(key);
        }

        void show(St s) {
            cur = s;
            renderChips();
            footer.setVisibility(s.loading ? View.VISIBLE : View.GONE);
            ad.notifyDataSetChanged();
            // keep the tab bar in view when switching from a scrolled list
            try {
                if (lv.getFirstVisiblePosition() > 0 || (head.getTop() < -tabScroll.getTop())) lv.setSelectionFromTop(0, -tabScroll.getTop());
            } catch (Throwable ignored) {}
            if (!s.started) start(s);
        }

        void start(St s) {
            s.started = true; s.gen++;
            s.rows.clear(); s.carry.clear(); s.cont = null; s.end = false; s.failed = false; s.loading = false;
            ad.notifyDataSetChanged();
            String first = null;
            if (s.chips != null && s.chip >= 0 && s.chip < s.chips.size()) first = s.chips.get(s.chip).cont;
            load(s, first);
        }

        void renderChips() {
            chipRow.removeAllViews();
            final St s = cur;
            if (s == null || s.chips == null || s.chips.isEmpty()) { chipScroll.setVisibility(View.GONE); return; }
            chipScroll.setVisibility(View.VISIBLE);
            int sel = s.chip;
            if (sel < 0) for (int i = 0; i < s.chips.size(); i++) if (s.chips.get(i).selected) sel = i;
            if (sel < 0) sel = 0;
            for (int i = 0; i < s.chips.size(); i++) {
                final int idx = i;
                boolean on = i == sel;
                TextView cv = Nv140UiKit.tv(a, s.chips.get(i).title, 14f, on ? p.chipOnText : p.text, true);
                cv.setPadding(dp(14), dp(8), dp(14), dp(8));
                Nv140UiKit.press(cv, p, on ? (p.dark ? 0xFFF1F1F1 : 0xFF0F0F0F) : p.chip, dp(8));
                cv.setTextColor(on ? (p.dark ? 0xFF0F0F0F : 0xFFFFFFFF) : p.text);
                final int curSel = sel;
                cv.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    if (idx == curSel || s.chips.get(idx).cont == null) return;
                    s.chip = idx;
                    renderChips();
                    start(s);
                }});
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.rightMargin = dp(8);
                chipRow.addView(cv, lp);
            }
        }

        // ------------------------------------------------------------ search in channel
        void openSearch() {
            if (in == null || in.searchParams == null) return;
            searchBox.setVisibility(View.VISIBLE);
            searchIc.setVisibility(View.GONE);
            barTitle.setVisibility(View.GONE);
            et.requestFocus();
            Nv140UiPages.showKb(et);
        }

        void submitSearch() {
            final String q = et.getText().toString().trim();
            if (q.length() == 0) return;
            Nv140UiPages.hideKb(et);
            et.clearFocus();
            if (cur != null && !"search".equals(cur.key)) beforeSearch = cur;
            St s = new St("search"); s.query = q;
            markTab("");
            show(s);
        }

        void closeSearchUi() {
            Nv140UiPages.hideKb(et);
            et.setText("");
            searchBox.setVisibility(View.GONE);
            searchIc.setVisibility(View.VISIBLE);
            barTitle.setVisibility(View.INVISIBLE);
        }

        void closeSearch() {
            closeSearchUi();
            if (cur != null && "search".equals(cur.key)) {
                St b = beforeSearch;
                if (b != null) { show(b); markTab(b.key); }
                else if (in != null && !in.ch.tabs.isEmpty()) select(in.ch.tabs.get(0).key);
            }
        }

        // ------------------------------------------------------------ paging
        void load(final St s, final String cont) {
            if (s.loading || in == null) return;
            s.loading = true;
            final int g = s.gen;
            if (s == cur) footer.setVisibility(View.VISIBLE);
            final Info info = in;
            Nv140UiKit.bg(new Nv140UiKit.Job<Res<ChPage>>() { public Res<ChPage> run() { return Nv140ChApi.tab(c, info, s.key, cont, s.query); } },
                    new Nv140UiKit.Done<Res<ChPage>>() { public void on(Res<ChPage> r) {
                        if (g != s.gen) return;
                        s.loading = false;
                        if (s == cur) footer.setVisibility(View.GONE);
                        if (r == null || !r.ok || r.v == null) {
                            if (s.rows.isEmpty()) { s.failed = true; s.err = Nv140UiKit.t("yt140_err") + "\n" + Nv140UiKit.errText(r); }
                            else { s.end = true; Nv140UiKit.toast(Nv140UiKit.errText(r)); }
                            if (s == cur) ad.notifyDataSetChanged();
                            return;
                        }
                        if (cont == null && s.chips == null && r.v.chips != null) { s.chips = r.v.chips; if (s == cur) renderChips(); }
                        s.cont = r.v.cont;
                        s.end = s.cont == null || (cont != null && r.v.items.isEmpty());
                        append(s, r.v.items);
                        if (s == cur) ad.notifyDataSetChanged();
                        if (!s.end && s.rows.size() < 6) load(s, s.cont);
                    }});
        }

        void append(St s, List<Object> items) {
            String k = s.key;
            if ("shorts".equals(k) || "store".equals(k)) {
                int cols = "shorts".equals(k) ? 3 : 2;
                List<Object> q = new ArrayList<Object>(s.carry);
                s.carry.clear();
                for (Object o : items) {
                    if (o instanceof Item && "collection".equals(((Item) o).kind)) { s.rows.add(collectionRow((Item) o)); continue; }
                    q.add(o);
                }
                int i = 0;
                for (; i + cols <= q.size(); i += cols) s.rows.add(gridRow(q.subList(i, i + cols), cols));
                if (i < q.size()) {
                    if (s.end) s.rows.add(gridRow(q.subList(i, q.size()), cols));
                    else s.carry.addAll(q.subList(i, q.size()));
                }
                return;
            }
            for (Object o : items) {
                try {
                    if (o instanceof Video) {
                        Video v = (Video) o;
                        fillChannel(v);
                        if ("home".equals(k)) s.rows.add(featured(v));
                        else if (v.shorts && !"search".equals(k)) s.rows.add(gridRow(java.util.Collections.<Object>singletonList(v), 3));
                        else s.rows.add(v);
                    } else if (o instanceof Shelf) s.rows.add(shelf((Shelf) o));
                    else if (o instanceof Item) {
                        Item it = (Item) o;
                        if ("playlist".equals(it.kind)) s.rows.add(playlistRow(it));
                        else if ("post".equals(it.kind)) s.rows.add(postRow(it));
                        else if ("channel".equals(it.kind)) s.rows.add(channelRow(it));
                        else if ("collection".equals(it.kind)) s.rows.add(collectionRow(it));
                    }
                } catch (Throwable t) { Log.w(TAG, "row", t); }
            }
        }

        void fillChannel(Video v) {
            if (in == null) return;
            if (v.channelId == null) v.channelId = in.ch.id;
            if (v.channel == null && in.ch.id != null && in.ch.id.equals(v.channelId)) { v.channel = in.ch.name; if (v.channelThumb == null) v.channelThumb = in.ch.thumb; }
        }

        // ================================================================== adapter
        final class Ad extends BaseAdapter {
            View status;
            public int getCount() { St s = cur; return s == null ? 0 : s.rows.size() + (statusText(s) != null ? 1 : 0); }
            public Object getItem(int i) { St s = cur; return s != null && i < s.rows.size() ? s.rows.get(i) : null; }
            public long getItemId(int i) { return i; }
            public int getViewTypeCount() { return 1; }
            public int getItemViewType(int i) {
                Object o = getItem(i);
                return o instanceof Video ? 0 : AdapterView.ITEM_VIEW_TYPE_IGNORE;
            }
            public boolean isEnabled(int i) { return false; }
            public View getView(int i, View cv, ViewGroup parent) {
                try {
                    St s = cur;
                    if (i >= s.rows.size()) return status(s);
                    Object o = s.rows.get(i);
                    if (o instanceof Video) {
                        VH vh = cv != null && cv.getTag() instanceof VH ? (VH) cv.getTag() : new VH();
                        vh.bind((Video) o);
                        return vh.root;
                    }
                    if (o instanceof VRow) {
                        VRow r = (VRow) o;
                        if (!r.loaded && r.load != null) { r.loaded = true; try { r.load.run(); } catch (Throwable ignored) {} }
                        detach(r.v, parent);
                        return r.v;
                    }
                } catch (Throwable t) { Log.w(TAG, "getView", t); }
                return new View(a);
            }
        }

        String statusText(St s) {
            if (s.failed) return s.err == null ? Nv140UiKit.t("yt140_err") : s.err;
            if (!s.loading && s.started && s.end && s.rows.isEmpty() && s.carry.isEmpty()) return "search".equals(s.key) ? t("ch141_noresult") : t("ch141_empty");
            return null;
        }

        View status(final St s) {
            TextView v = Nv140UiKit.tv(a, "", 14f, p.text2, false);
            v.setGravity(Gravity.CENTER);
            v.setPadding(dp(24), dp(40), dp(24), dp(40));
            String m = statusText(s);
            if (s.failed) {
                v.setText(m + "\n\n" + Nv140UiKit.t("yt140_retry").toUpperCase());
                v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                    if ("_info".equals(s.key)) loadInfo(); else start(s);
                }});
            } else v.setText(m);
            v.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
            return v;
        }

        void detach(View v, ViewGroup parent) { if (v.getParent() instanceof ViewGroup && v.getParent() != parent) ((ViewGroup) v.getParent()).removeView(v); }

        // ================================================================== rows
        /** Video / Live row like the reference: rounded 16:9 thumb + duration / LIVE badge, 3-line title, views · time, ⋯. */
        final class VH {
            final LinearLayout root; final ImageView th; final TextView badge, title, sub; Video v;
            VH() {
                root = new LinearLayout(a);
                root.setPadding(dp(16), dp(8), dp(4), dp(8));
                Nv140UiKit.press(root, p, 0, 0);   // r22 task 10
                FrameLayout tf = new FrameLayout(a);
                th = new ImageView(a);
                th.setScaleType(ImageView.ScaleType.CENTER_CROP);
                th.setBackgroundColor(p.ph);
                tf.addView(th, new FrameLayout.LayoutParams(-1, -1));
                badge = Nv140UiKit.badge(a);
                badge.setTextSize(11.5f);
                FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(-2, -2, Gravity.END | Gravity.BOTTOM); bl.rightMargin = dp(6); bl.bottomMargin = dp(6);
                tf.addView(badge, bl);
                roundClip(tf, dp(10));
                root.addView(tf, new LinearLayout.LayoutParams(dp(168), dp(94)));
                LinearLayout tx = new LinearLayout(a);
                tx.setOrientation(LinearLayout.VERTICAL);
                title = Nv140UiKit.lines(Nv140UiKit.tv(a, "", 14.5f, p.text, false), 3);
                title.setLineSpacing(dp(1.5f), 1f);
                tx.addView(title);
                sub = Nv140UiKit.lines(Nv140UiKit.tv(a, "", 12f, p.text2, false), 2);
                LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2); sl.topMargin = dp(4);
                tx.addView(sub, sl);
                LinearLayout.LayoutParams txl = new LinearLayout.LayoutParams(0, -2, 1f); txl.leftMargin = dp(12);
                root.addView(tx, txl);
                Nv140UiKit.Ic more = Nv140UiKit.icon(a, "more", p.text);
                more.pad = 0.3f;
                Nv140UiKit.press(more, p, 0, dp(18));
                root.addView(more, new LinearLayout.LayoutParams(dp(36), dp(36)));
                root.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
                root.setTag(this);
                root.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { if (v != null) Nv140UiActions.openVideo(a, v); } });
                View.OnLongClickListener lc = new View.OnLongClickListener() { public boolean onLongClick(View x) { if (v != null) Nv140UiActions.menu(a, p, v, null); return true; } };
                root.setOnLongClickListener(lc);
                more.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { if (v != null) Nv140UiActions.menu(a, p, v, null); } });
            }
            void bind(Video nv) {
                v = nv;
                title.setText(nv.title == null ? "" : nv.title);
                sub.setText(Nv140UiKit.meta(nv, "search".equals(cur == null ? null : cur.key) && nv.channelId != null && in != null && !nv.channelId.equals(in.ch.id)));
                Nv140UiKit.setBadge(badge, nv);
                Nv140UiKit.img(th, nv.thumb, dp(168));
            }
        }

        /** Beranda featured video: big card (same card as the YouTube-mode feeds). */
        VRow featured(final Video v) {
            final Nv140UiList.Holder hd = Nv140UiList.Holder.card(a, p, null);
            return new VRow(hd.root, new Runnable() { public void run() { hd.bind(v); } });
        }

        /** Beranda shelf: title + horizontal tiles (videos / Shorts / playlists / channels). */
        VRow shelf(final Shelf f) {
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(0, dp(14), 0, dp(14));
            if (f.title != null || f.shorts) {
                LinearLayout hd = new LinearLayout(a);
                hd.setGravity(Gravity.CENTER_VERTICAL);
                hd.setPadding(dp(16), 0, dp(16), dp(10));
                if (f.shorts) { hd.addView(Nv140UiKit.icon(a, "shorts_f", Nv140UiKit.RED), new LinearLayout.LayoutParams(dp(22), dp(22))); }
                TextView tt = Nv140UiKit.lines(Nv140UiKit.tv(a, f.title != null ? f.title : t("yt140_shorts"), 18f, p.text, true), 2);
                LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = f.shorts ? dp(8) : 0;
                hd.addView(tt, tl);
                col.addView(hd);
            }
            HorizontalScrollView hs = new HorizontalScrollView(a);
            hs.setHorizontalScrollBarEnabled(false);
            final LinearLayout row = new LinearLayout(a);
            row.setPadding(dp(12), 0, dp(12), 0);
            hs.addView(row);
            col.addView(hs);
            final List<Runnable> loads = new ArrayList<Runnable>();
            for (Object o : f.items) {
                try {
                    View tile = null;
                    if (o instanceof Video) { Video v = (Video) o; fillChannel(v); tile = v.shorts ? shortTile(v, dp(128), loads) : videoTile(v, loads); }
                    else if (o instanceof Item) {
                        Item it = (Item) o;
                        if ("playlist".equals(it.kind)) tile = playlistTile(it, loads);
                        else if ("channel".equals(it.kind)) tile = channelTile(it, loads);
                    }
                    if (tile == null) continue;
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.leftMargin = dp(4); lp.rightMargin = dp(4);
                    row.addView(tile, lp);
                } catch (Throwable t) { Log.w(TAG, "tile", t); }
            }
            col.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
            return new VRow(col, new Runnable() { public void run() { for (Runnable r : loads) r.run(); } });
        }

        View videoTile(final Video v, List<Runnable> loads) {
            int w = dp(232);
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            Nv140UiKit.press(col, p, 0, dp(10));
            FrameLayout tf = new FrameLayout(a);
            final ImageView th = new ImageView(a);
            th.setScaleType(ImageView.ScaleType.CENTER_CROP);
            th.setBackgroundColor(p.ph);
            tf.addView(th, new FrameLayout.LayoutParams(-1, -1));
            TextView b = Nv140UiKit.badge(a);
            b.setTextSize(11.5f);
            Nv140UiKit.setBadge(b, v);
            FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(-2, -2, Gravity.END | Gravity.BOTTOM); bl.rightMargin = dp(6); bl.bottomMargin = dp(6);
            tf.addView(b, bl);
            roundClip(tf, dp(10));
            col.addView(tf, new LinearLayout.LayoutParams(w, w * 9 / 16));
            TextView tt = Nv140UiKit.lines(Nv140UiKit.tv(a, v.title, 14f, p.text, false), 2);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(w, -2); tl.topMargin = dp(8);
            col.addView(tt, tl);
            TextView mt = Nv140UiKit.lines(Nv140UiKit.tv(a, Nv140UiKit.meta(v, false), 12f, p.text2, false), 2);
            LinearLayout.LayoutParams mtl = new LinearLayout.LayoutParams(w, -2); mtl.topMargin = dp(3);
            col.addView(mt, mtl);
            col.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { Nv140UiActions.openVideo(a, v); } });
            col.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View x) { Nv140UiActions.menu(a, p, v, null); return true; } });
            final int tw = w;
            loads.add(new Runnable() { public void run() { Nv140UiKit.img(th, v.thumb, tw); } });
            return col;
        }

        View shortTile(final Video v, int w, List<Runnable> loads) {
            FrameLayout tile = new FrameLayout(a);
            final ImageView th = new ImageView(a);
            th.setScaleType(ImageView.ScaleType.CENTER_CROP);
            th.setBackgroundColor(p.ph);
            tile.addView(th, new FrameLayout.LayoutParams(-1, -1));
            int h = w * 16 / 9;
            View shade = new View(a);
            shade.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x00000000, 0xB0000000}));
            tile.addView(shade, new FrameLayout.LayoutParams(-1, h / 2, Gravity.BOTTOM));
            LinearLayout tx = new LinearLayout(a);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(dp(6), 0, dp(6), dp(6));
            tx.addView(Nv140UiKit.lines(Nv140UiKit.tv(a, v.title, 12.5f, 0xFFFFFFFF, true), 2));
            if (v.views != null) {
                TextView vw = Nv140UiKit.lines(Nv140UiKit.tv(a, v.views, 11.5f, 0xFFE0E0E0, false), 1);
                LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(-2, -2); vl.topMargin = dp(3);
                tx.addView(vw, vl);
            }
            tile.addView(tx, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
            tile.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x33FFFFFF), null, new android.graphics.drawable.ColorDrawable(0xFFFFFFFF)));
            roundClip(tile, dp(8));
            tile.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { Nv140UiActions.openShorts(a, v); } });
            tile.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View x) { Nv140UiActions.menu(a, p, v, null); return true; } });
            tile.setLayoutParams(new LinearLayout.LayoutParams(w, h));
            final int tw = w;
            loads.add(new Runnable() { public void run() { Nv140UiKit.img(th, v.thumb, tw); } });
            return tile;
        }

        View playlistTile(final Item it, List<Runnable> loads) {
            int w = dp(232);
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            Nv140UiKit.press(col, p, 0, dp(10));
            FrameLayout tf = playlistThumb(it, w, loads);
            col.addView(tf, new LinearLayout.LayoutParams(w, w * 9 / 16));
            TextView tt = Nv140UiKit.lines(Nv140UiKit.tv(a, it.title, 14f, p.text, false), 2);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(w, -2); tl.topMargin = dp(8);
            col.addView(tt, tl);
            if (it.sub2 != null || it.sub != null) {
                TextView mt = Nv140UiKit.lines(Nv140UiKit.tv(a, it.sub2 != null ? it.sub2 : it.sub, 12f, p.text2, false), 1);
                LinearLayout.LayoutParams mtl = new LinearLayout.LayoutParams(w, -2); mtl.topMargin = dp(3);
                col.addView(mt, mtl);
            }
            col.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { openPlaylist(it); } });
            return col;
        }

        FrameLayout playlistThumb(final Item it, final int w, List<Runnable> loads) {
            FrameLayout tf = new FrameLayout(a);
            final ImageView th = new ImageView(a);
            th.setScaleType(ImageView.ScaleType.CENTER_CROP);
            th.setBackgroundColor(p.ph);
            tf.addView(th, new FrameLayout.LayoutParams(-1, -1));
            if (it.count != null) {
                TextView b = Nv140UiKit.badge(a);
                b.setTextSize(11.5f);
                b.setText(it.count);
                b.setBackground(Nv140UiKit.round(0xCC000000, dp(3)));
                FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(-2, -2, Gravity.END | Gravity.BOTTOM); bl.rightMargin = dp(6); bl.bottomMargin = dp(6);
                tf.addView(b, bl);
            }
            roundClip(tf, dp(10));
            loads.add(new Runnable() { public void run() { Nv140UiKit.img(th, it.thumb, w); } });
            return tf;
        }

        View channelTile(final Item it, List<Runnable> loads) {
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setPadding(dp(4), dp(4), dp(4), dp(4));
            Nv140UiKit.press(col, p, 0, dp(10));
            final ImageView iv = Nv140UiKit.circle(a, p.ph);
            col.addView(iv, new LinearLayout.LayoutParams(dp(80), dp(80)));
            TextView tt = Nv140UiKit.lines(Nv140UiKit.tv(a, it.title, 13f, p.text, true), 2);
            tt.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(dp(104), -2); tl.topMargin = dp(8);
            col.addView(tt, tl);
            if (it.sub != null) {
                TextView st = Nv140UiKit.lines(Nv140UiKit.tv(a, it.sub, 11.5f, p.text2, false), 2);
                st.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(dp(104), -2); sl.topMargin = dp(2);
                col.addView(st, sl);
            }
            col.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { Nv140YtUi.openChannel(a, it.id); } });
            loads.add(new Runnable() { public void run() { Nv140UiKit.img(iv, it.thumb, dp(80)); } });
            return col;
        }

        VRow channelRow(final Item it) {
            List<Runnable> loads = new ArrayList<Runnable>();
            View t = channelTile(it, loads);
            LinearLayout wrap = new LinearLayout(a);
            wrap.setPadding(dp(12), dp(4), dp(12), dp(4));
            wrap.addView(t);
            wrap.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
            final List<Runnable> l = loads;
            return new VRow(wrap, new Runnable() { public void run() { for (Runnable r : l) r.run(); } });
        }

        /** Shorts (3 columns, 9:16) or Toko products (2 columns). */
        VRow gridRow(List<Object> items, int cols) {
            LinearLayout row = new LinearLayout(a);
            int pad = dp(12), gap = dp(4);
            row.setPadding(pad - gap, gap, pad - gap, gap);
            int sw = a.getResources().getDisplayMetrics().widthPixels;
            int w = (sw - 2 * (pad - gap) - cols * 2 * gap) / cols;
            final List<Runnable> loads = new ArrayList<Runnable>();
            for (Object o : items) {
                View cell = null;
                if (o instanceof Video) cell = shortTile((Video) o, w, loads);
                else if (o instanceof Item && "product".equals(((Item) o).kind)) cell = productCell((Item) o, w, loads);
                if (cell == null) continue;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, -2); lp.leftMargin = gap; lp.rightMargin = gap;
                if (o instanceof Video) lp.height = w * 16 / 9;
                row.addView(cell, lp);
            }
            row.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
            return new VRow(row, new Runnable() { public void run() { for (Runnable r : loads) r.run(); } });
        }

        View productCell(final Item it, final int w, List<Runnable> loads) {
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(0, 0, 0, dp(10));
            Nv140UiKit.press(col, p, 0, dp(10));
            FrameLayout tf = new FrameLayout(a);
            final ImageView th = new ImageView(a);
            th.setScaleType(ImageView.ScaleType.CENTER_CROP);
            th.setBackgroundColor(0xFFFFFFFF);
            tf.addView(th, new FrameLayout.LayoutParams(-1, -1));
            roundClip(tf, dp(10));
            col.addView(tf, new LinearLayout.LayoutParams(w, w));
            TextView tt = Nv140UiKit.lines(Nv140UiKit.tv(a, it.title, 13.5f, p.text, false), 2);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, -2); tl.topMargin = dp(8);
            col.addView(tt, tl);
            if (it.sub != null) {
                TextView pr = Nv140UiKit.lines(Nv140UiKit.tv(a, it.sub, 14.5f, p.text, true), 1);
                LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-2, -2); pl.topMargin = dp(4);
                col.addView(pr, pl);
            }
            if (it.sub2 != null) {
                LinearLayout mr = new LinearLayout(a);
                mr.setGravity(Gravity.CENTER_VERTICAL);
                TextView m = Nv140UiKit.lines(Nv140UiKit.tv(a, it.sub2, 12f, p.text2, false), 1);
                mr.addView(m, new LinearLayout.LayoutParams(0, -2, 1f));
                mr.addView(Nv140UiKit.icon(a, "ch_ext", p.text2), new LinearLayout.LayoutParams(dp(14), dp(14)));
                LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-1, -2); ml.topMargin = dp(2);
                col.addView(mr, ml);
            }
            col.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { openUrl(it.url); } });
            loads.add(new Runnable() { public void run() { Nv140UiKit.img(th, it.thumb, w); } });
            return col;
        }

        VRow collectionRow(final Item it) {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(dp(16), dp(8), dp(16), dp(8));
            Nv140UiKit.press(r, p, 0, 0);   // r22 task 10: transparent over imagery
            FrameLayout tf = new FrameLayout(a);
            final ImageView th = new ImageView(a);
            th.setScaleType(ImageView.ScaleType.CENTER_CROP);
            th.setBackgroundColor(p.ph);
            tf.addView(th, new FrameLayout.LayoutParams(-1, -1));
            roundClip(tf, dp(10));
            r.addView(tf, new LinearLayout.LayoutParams(dp(96), dp(96)));
            LinearLayout tx = new LinearLayout(a);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.addView(Nv140UiKit.lines(Nv140UiKit.tv(a, it.title, 15f, p.text, true), 2));
            if (it.count != null) {
                TextView ct = Nv140UiKit.tv(a, it.count, 12.5f, p.text2, false);
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2); cl.topMargin = dp(4);
                tx.addView(ct, cl);
            }
            LinearLayout.LayoutParams txl = new LinearLayout.LayoutParams(0, -2, 1f); txl.leftMargin = dp(14);
            r.addView(tx, txl);
            r.addView(Nv140UiKit.icon(a, "ch_ext", p.text2), new LinearLayout.LayoutParams(dp(18), dp(18)));
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { openUrl(it.url); } });
            r.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
            return new VRow(r, new Runnable() { public void run() { Nv140UiKit.img(th, it.thumb, dp(96)); } });
        }

        VRow playlistRow(final Item it) {
            LinearLayout r = new LinearLayout(a);
            r.setPadding(dp(16), dp(8), dp(16), dp(8));
            Nv140UiKit.press(r, p, 0, 0);   // r22 task 10: transparent over imagery
            List<Runnable> loads = new ArrayList<Runnable>();
            FrameLayout tf = playlistThumb(it, dp(168), loads);
            r.addView(tf, new LinearLayout.LayoutParams(dp(168), dp(94)));
            LinearLayout tx = new LinearLayout(a);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.addView(Nv140UiKit.lines(Nv140UiKit.tv(a, it.title, 14.5f, p.text, false), 2));
            for (String s : new String[]{it.sub, it.sub2}) if (s != null) {
                TextView st = Nv140UiKit.lines(Nv140UiKit.tv(a, s, 12f, p.text2, false), 1);
                LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2); sl.topMargin = dp(4);
                tx.addView(st, sl);
            }
            LinearLayout.LayoutParams txl = new LinearLayout.LayoutParams(0, -2, 1f); txl.leftMargin = dp(12);
            r.addView(tx, txl);
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { openPlaylist(it); } });
            r.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
            final List<Runnable> l = loads;
            return new VRow(r, new Runnable() { public void run() { for (Runnable x : l) x.run(); } });
        }

        /** Postingan: read-only community post (author, time, text, images / video / poll, likes). */
        VRow postRow(final Item it) {
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(dp(16), dp(14), dp(16), dp(12));
            final List<Runnable> loads = new ArrayList<Runnable>();
            LinearLayout hd = new LinearLayout(a);
            hd.setGravity(Gravity.CENTER_VERTICAL);
            final ImageView ai = Nv140UiKit.circle(a, p.ph);
            hd.addView(ai, new LinearLayout.LayoutParams(dp(32), dp(32)));
            final String athumb = it.authorThumb != null ? it.authorThumb : in == null ? null : in.ch.thumb;
            loads.add(new Runnable() { public void run() { Nv140UiKit.img(ai, athumb, dp(32)); } });
            SpannableStringBuilder hb = new SpannableStringBuilder(it.author == null ? (in == null ? "" : in.ch.name) : it.author);
            hb.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 0, hb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if (it.published != null) { int s = hb.length(); hb.append("  ").append(it.published); hb.setSpan(new ForegroundColorSpan(p.text2), s, hb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); }
            TextView ht = Nv140UiKit.lines(Nv140UiKit.tv(a, "", 13f, p.text, false), 1);
            ht.setText(hb);
            LinearLayout.LayoutParams htl = new LinearLayout.LayoutParams(0, -2, 1f); htl.leftMargin = dp(10);
            hd.addView(ht, htl);
            col.addView(hd);
            if (it.title != null) {
                final TextView body = Nv140UiKit.tv(a, it.title, 14.5f, p.text, false);
                body.setLineSpacing(dp(2), 1f);
                body.setMaxLines(6);
                body.setEllipsize(TextUtils.TruncateAt.END);
                try { body.setAutoLinkMask(Linkify.WEB_URLS); body.setText(it.title); body.setLinkTextColor(p.dark ? 0xFF3EA6FF : 0xFF065FD4); } catch (Throwable ignored) {}
                body.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { body.setMaxLines(body.getMaxLines() == 6 ? 400 : 6); } });
                LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(10);
                col.addView(body, bl);
            }
            int sw = a.getResources().getDisplayMetrics().widthPixels - dp(32);
            if (it.images.size() == 1) {
                FrameLayout f = new Nv140UiList.Ratio(a, 1f);
                final ImageView iv = new ImageView(a);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setBackgroundColor(p.ph);
                f.addView(iv, new FrameLayout.LayoutParams(-1, -1));
                roundClip(f, dp(12));
                LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(-1, -2); fl.topMargin = dp(12);
                col.addView(f, fl);
                final String u = it.images.get(0); final int w = sw;
                loads.add(new Runnable() { public void run() { Nv140UiKit.img(iv, u, w); } });
            } else if (it.images.size() > 1) {
                HorizontalScrollView hs = new HorizontalScrollView(a);
                hs.setHorizontalScrollBarEnabled(false);
                LinearLayout row = new LinearLayout(a);
                final int w = Math.round(sw * 0.82f);
                for (final String u : it.images) {
                    FrameLayout f = new FrameLayout(a);
                    final ImageView iv = new ImageView(a);
                    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    iv.setBackgroundColor(p.ph);
                    f.addView(iv, new FrameLayout.LayoutParams(-1, -1));
                    roundClip(f, dp(12));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, w); lp.rightMargin = dp(8);
                    row.addView(f, lp);
                    loads.add(new Runnable() { public void run() { Nv140UiKit.img(iv, u, w); } });
                }
                hs.addView(row);
                LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(-1, -2); hl.topMargin = dp(12);
                col.addView(hs, hl);
            }
            if (it.video != null) {
                fillChannel(it.video);
                View vt = videoTile(it.video, loads);
                LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(-2, -2); vl.topMargin = dp(12);
                col.addView(vt, vl);
            }
            if (!it.poll.isEmpty()) {
                for (String o : it.poll) {
                    TextView ov = Nv140UiKit.lines(Nv140UiKit.tv(a, o, 14f, p.text, false), 2);
                    ov.setPadding(dp(12), dp(10), dp(12), dp(10));
                    ov.setBackground(Nv140UiKit.round(p.chip, dp(8)));
                    LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(-1, -2); ol.topMargin = dp(8);
                    col.addView(ov, ol);
                }
                if (it.sub != null) {
                    TextView vv = Nv140UiKit.tv(a, it.sub, 12f, p.text2, false);
                    LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(-2, -2); vl.topMargin = dp(6);
                    col.addView(vv, vl);
                }
            }
            LinearLayout ft = new LinearLayout(a);
            ft.setGravity(Gravity.CENTER_VERTICAL);
            ft.addView(Nv140UiKit.icon(a, "like", p.text2), new LinearLayout.LayoutParams(dp(18), dp(18)));
            TextView lk = Nv140UiKit.tv(a, it.likes == null ? "" : it.likes, 12.5f, p.text2, false);
            LinearLayout.LayoutParams lkl = new LinearLayout.LayoutParams(-2, -2); lkl.leftMargin = dp(6);
            ft.addView(lk, lkl);
            LinearLayout.LayoutParams ftl = new LinearLayout.LayoutParams(-2, -2); ftl.topMargin = dp(12);
            col.addView(ft, ftl);
            View ln = new View(a); ln.setBackgroundColor(p.line);
            LinearLayout.LayoutParams lnl = new LinearLayout.LayoutParams(-1, Math.max(1, dp(0.7f))); lnl.topMargin = dp(14);
            col.addView(ln, lnl);
            col.setLayoutParams(new AbsListView.LayoutParams(-1, -2));
            return new VRow(col, new Runnable() { public void run() { for (Runnable r : loads) r.run(); } });
        }

        // ================================================================== actions
        void openPlaylist(final Item it) {
            try {
                if (it.id == null) return;
                final String pid = it.id;
                Nv140UiList list = new Nv140UiList(a, p, true, new Nv140UiList.Loader() {
                    public Res<Page<Video>> load(String cont) { return Nv140ChApi.playlist(c, pid, cont); }
                });
                h.push(Nv140UiPages.page(h, it.title == null ? "" : it.title, list));
                list.start();
            } catch (Throwable t) { Log.w(TAG, "playlist", t); }
        }

        void openUrl(String u) {
            if (u == null) return;
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(u));
                i.addCategory(Intent.CATEGORY_BROWSABLE);
                a.startActivity(i);
            } catch (Throwable t) { Nv140UiKit.toast(t("ch141_open_fail")); }
        }

        // ================================================================== Deskripsi channel sheet
        void aboutSheet() {
            if (in == null) return;
            try {
                final LinearLayout col = new LinearLayout(a);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setPadding(dp(20), dp(12), dp(8), dp(24));
                final Dialog[] d = new Dialog[1];
                LinearLayout hd = new LinearLayout(a);
                hd.setGravity(Gravity.CENTER_VERTICAL);
                TextView tt = Nv140UiKit.lines(Nv140UiKit.tv(a, t("ch141_about"), 20f, p.text, true), 2);
                hd.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
                Nv140UiKit.Ic x = Nv140UiKit.icon(a, "close", p.text);
                x.pad = 0.25f;
                Nv140UiKit.press(x, p, 0, dp(22));
                x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d[0].dismiss(); } });
                hd.addView(x, new LinearLayout.LayoutParams(dp(44), dp(44)));
                col.addView(hd);
                final LinearLayout body = new LinearLayout(a);
                body.setOrientation(LinearLayout.VERTICAL);
                body.setPadding(0, 0, dp(12), 0);
                col.addView(body);
                if (!in.aboutLoaded && in.aboutCont != null) {
                    ProgressBar pb = new ProgressBar(a);
                    try { pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Nv140UiKit.RED)); } catch (Throwable ignored) {}
                    LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(dp(32), dp(32)); pl.gravity = Gravity.CENTER_HORIZONTAL; pl.topMargin = dp(24); pl.bottomMargin = dp(24);
                    body.addView(pb, pl);
                    final Info info = in;
                    Nv140UiKit.bg(new Nv140UiKit.Job<Res<Info>>() { public Res<Info> run() { return Nv140ChApi.about(c, info); } },
                            new Nv140UiKit.Done<Res<Info>>() { public void on(Res<Info> r) {
                                body.removeAllViews();
                                if (r == null || !r.ok) Nv140UiKit.toast(Nv140UiKit.errText(r));
                                fillAbout(body);
                            }});
                } else fillAbout(body);
                d[0] = Nv140UiActions.sheet(a, p, col);
                try {
                    android.view.Window w = d[0].getWindow();
                    int max = Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.85f);
                    if (w != null) col.setMinimumHeight(Math.min(max, dp(320)));
                } catch (Throwable ignored) {}
                d[0].show();
            } catch (Throwable t) { Log.w(TAG, "about", t); }
        }

        void fillAbout(LinearLayout body) {
            Channel ch = in.ch;
            if (ch.description != null && ch.description.trim().length() > 0) {
                body.addView(section(t("ch141_desc")));
                TextView dv = Nv140UiKit.tv(a, ch.description, 14.5f, p.text, false);
                dv.setLineSpacing(dp(3), 1f);
                try { dv.setAutoLinkMask(Linkify.WEB_URLS); dv.setText(ch.description); dv.setLinkTextColor(p.dark ? 0xFF3EA6FF : 0xFF065FD4); } catch (Throwable ignored) {}
                body.addView(dv);
            }
            if (!ch.links.isEmpty()) {
                body.addView(section(t("ch141_links")));
                for (final String[] l : ch.links) {
                    LinearLayout r = new LinearLayout(a);
                    r.setOrientation(LinearLayout.VERTICAL);
                    r.setPadding(0, dp(8), 0, dp(8));
                    Nv140UiKit.press(r, p, 0, dp(6));
                    r.addView(Nv140UiKit.lines(Nv140UiKit.tv(a, l[0], 14.5f, p.text, true), 2));
                    TextView u = Nv140UiKit.lines(Nv140UiKit.tv(a, l.length > 2 ? l[2] : l[1], 13.5f, p.dark ? 0xFF3EA6FF : 0xFF065FD4, false), 1);
                    LinearLayout.LayoutParams ul = new LinearLayout.LayoutParams(-2, -2); ul.topMargin = dp(3);
                    r.addView(u, ul);
                    r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openUrl(l[1]); } });
                    body.addView(r, new LinearLayout.LayoutParams(-1, -2));
                }
            } else if (in.linkUrl != null && ch.linkSummary != null) {
                body.addView(section(t("ch141_links")));
                body.addView(infoRow("ch_link", ch.linkSummary, in.linkUrl));
            }
            body.addView(section(t("ch141_info")));
            body.addView(infoRow("ch_globe", in.url == null ? null : in.url.replaceFirst("^https?://", ""), in.url));
            body.addView(infoRow("ch_people", ch.subs, null));
            body.addView(infoRow("ch_vbox", in.aboutVideos != null ? in.aboutVideos : ch.videoCount, null));
            body.addView(infoRow("ch_trend", ch.totalViews, null));
            body.addView(infoRow("ch_info", ch.joinDate, null));
            body.addView(infoRow("ch_pin", ch.country, null));
        }

        TextView section(String s) {
            TextView v = Nv140UiKit.tv(a, s, 17f, p.text, true);
            v.setPadding(0, dp(18), 0, dp(10));
            return v;
        }

        View infoRow(String icon, String text, final String url) {
            if (text == null || text.length() == 0) { View g = new View(a); g.setVisibility(View.GONE); return g; }
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(0, dp(9), 0, dp(9));
            r.addView(Nv140UiKit.icon(a, icon, p.text), new LinearLayout.LayoutParams(dp(22), dp(22)));
            TextView tv = Nv140UiKit.tv(a, text, 14.5f, url != null ? (p.dark ? 0xFF3EA6FF : 0xFF065FD4) : p.text, false);
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(18);
            r.addView(tv, tl);
            if (url != null) {
                Nv140UiKit.press(r, p, 0, dp(6));
                r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openUrl(url); } });
            }
            return r;
        }
    }

    // ================================================================== helpers
    static void roundClip(View v, final int r) {
        v.setClipToOutline(true);
        v.setOutlineProvider(new android.view.ViewOutlineProvider() {
            public void getOutline(View vv, android.graphics.Outline ol) { ol.setRoundRect(0, 0, vv.getWidth(), vv.getHeight(), r); }
        });
    }

    /** Verified badge: filled circle + check cut in the background colour (drawn, no emoji / no bitmap). */
    static final class Verified extends Drawable {
        final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), chk = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();
        Verified(int col, int bg) {
            fill.setColor(col);
            chk.setColor(bg); chk.setStyle(Paint.Style.STROKE); chk.setStrokeCap(Paint.Cap.ROUND); chk.setStrokeJoin(Paint.Join.ROUND);
        }
        @Override public void draw(Canvas cv) {
            android.graphics.Rect b = getBounds();
            float s = Math.min(b.width(), b.height()), cx = b.exactCenterX(), cy = b.exactCenterY();
            cv.drawCircle(cx, cy, s / 2f, fill);
            chk.setStrokeWidth(s * 0.12f);
            path.reset();
            path.moveTo(cx - s * 0.22f, cy + s * 0.01f);
            path.lineTo(cx - s * 0.06f, cy + s * 0.17f);
            path.lineTo(cx + s * 0.24f, cy - s * 0.15f);
            cv.drawPath(path, chk);
        }
        @Override public void setAlpha(int a) { fill.setAlpha(a); chk.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { fill.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
