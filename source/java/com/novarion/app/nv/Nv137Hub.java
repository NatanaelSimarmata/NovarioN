package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.graphics.painter.Painter;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import com.metrolist.music.ui.component.Material3SettingsItem;
import com.metrolist.music.ui.screens.settings.SettingsSearchEntry;
import com.metrolist.music.ui.screens.settings.SettingsTile;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;

/**
 * NovarioN 1.00 vc37 task 1 — Pengaturan "Opsi C" (Nova 2026-12-09 20:35 WIB).
 *
 * CRASH-SAFE choice (documented in NOTES-1.00a.md):
 *  - The hub shelf (SettingsShelf, 3 Material3SettingsGroups) is replaced by ONE AndroidView call with a static
 *    factory: a 2-column grid of 8 own-code tiles + the remaining original tiles (Cadangan, Mode mobil, Tautan,
 *    Tentang) as cards. Same composable structure on every composition.
 *  - Each tile opens the ORIGINAL settings route with a filter mode (Nv109.mode, the 1.09 lyrics-mode pattern):
 *    rows are kept/removed by title-lambda identity inside the list handed to the original
 *    Material3SettingsGroup call; empty groups are skipped exactly like since 1.09. No extra groups, no spacers,
 *    no deferred rendering, no moved calls. Values/keys untouched.
 *  - Every row of Pemutar dan audio belongs to exactly one of Suara / Antrean / Timer & Alarm / Perangkat /
 *    Sampul & video (unknown rows follow the first known row of their group, else Suara) -> nothing lost or doubled.
 */
public final class Nv137Hub {
    private Nv137Hub() {}

    static final String TAG = "Nv137Hub";
    static final String PS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$PlayerSettingsKt";
    static final String AS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$AppearanceSettingsKt";

    static {
        Nv105T.p("s137_suara", "Sound", "Suara", "Son", "Hang", "サウンド", "聲音");
        Nv105T.p("s137_suara_d", "Data saver, crossfade, hardware audio", "Hemat data, crossfade, audio perangkat keras", "Économie de données, fondu, audio matériel", "Adattakarékos, áttűnés, hardveres hang", "データ節約、クロスフェード、ハードウェア音声", "節省數據、交叉淡化、硬體音訊");
        Nv105T.p("s137_antrean", "Queue", "Antrean", "File d’attente", "Várólista", "キュー", "佇列");
        Nv105T.p("s137_antrean_d", "Autoplay, shuffle, duplicates", "Putar otomatis, acak, duplikat", "Lecture auto, aléatoire, doublons", "Automatikus lejátszás, keverés, ismétlődések", "自動再生、シャッフル、重複", "自動播放、隨機、重複");
        Nv105T.p("s137_timer", "Timer & Alarm", "Timer & Alarm", "Minuterie et alarme", "Időzítő és ébresztő", "タイマーとアラーム", "定時器與鬧鐘");
        Nv105T.p("s137_timer_d", "Sleep timer, morning alarm", "Timer tidur, alarm pagi", "Minuterie de sommeil, réveil", "Elalvási időzítő, ébresztő", "スリープタイマー、目覚まし", "睡眠定時器、晨間鬧鐘");
        Nv105T.p("s137_tampilan", "Appearance", "Tampilan", "Apparence", "Megjelenés", "外観", "外觀");
        Nv105T.p("s137_tampilan_d", "Theme, interface, player, Dynamic Island", "Tema, antarmuka, pemutar, Dynamic Island", "Thème, interface, lecteur, Dynamic Island", "Téma, felület, lejátszó, Dynamic Island", "テーマ、インターフェース、プレーヤー、Dynamic Island", "主題、介面、播放器、Dynamic Island");
        Nv105T.p("s137_lirik", "Lyrics", "Lirik", "Paroles", "Dalszöveg", "歌詞", "歌詞");
        Nv105T.p("s137_lirik_d", "Lyric style, sources, AI translation", "Gaya lirik, sumber, terjemahan AI", "Style, sources, traduction IA", "Stílus, források, MI-fordítás", "歌詞のスタイル、ソース、AI翻訳", "歌詞風格、來源、AI 翻譯");
        Nv105T.p("s137_bahasa", "Language & Content", "Bahasa & Konten", "Langue et contenu", "Nyelv és tartalom", "言語とコンテンツ", "語言與內容");
        Nv105T.p("s137_bahasa_d", "Language, country, content filters", "Bahasa, negara, filter konten", "Langue, pays, filtres", "Nyelv, ország, szűrők", "言語、国、フィルター", "語言、國家、內容篩選");
        Nv105T.p("s137_simpan", "Storage", "Penyimpanan", "Stockage", "Tárhely", "ストレージ", "儲存空間");
        Nv105T.p("s137_simpan_d", "Downloads, projects, AI tools", "Unduhan, proyek, Alat AI", "Téléchargements, projets, outils IA", "Letöltések, projektek, MI-eszközök", "ダウンロード、プロジェクト、AIツール", "下載、專案、AI 工具");
        Nv105T.p("s137_perangkat", "Devices", "Perangkat", "Appareils", "Eszközök", "デバイス", "裝置");
        Nv105T.p("s137_perangkat_d", "Bluetooth, screen", "Bluetooth, layar", "Bluetooth, écran", "Bluetooth, képernyő", "Bluetooth、画面", "藍牙、螢幕"); // 323: baris game sudah dihapus
        Nv105T.p("s137_sampul", "Cover & record", "Sampul & piringan", "Pochette et vinyle", "Borító és lemez", "カバーとレコード", "封面與黑膠");   // 196
        // 1.23 vc23 (set, C21): the rows named here before were deleted -> describe what is left
        Nv105T.p("s137_sampul_d", "Record centre, Kartu cover, landscape player", "Tengah piringan, sampul Kartu, pemutar mendatar", "Centre du disque, pochette Kartu, lecteur paysage", "Lemez közepe, Kartu borító, fekvő lejátszó", "レコードの中心、Kartuカバー、横向きプレーヤー", "唱片中心、Kartu封面、橫向播放器"); // 323
        Nv105T.p("s137_di_d", "Floating pill above other apps", "Kapsul melayang di atas aplikasi lain", "Pilule flottante au-dessus des apps", "Lebegő kapszula más appok felett", "他のアプリの上に浮かぶピル", "懸浮於其他應用程式上方");
        // r22 task 11: settings card-group headers (Auvalys-like grouping, NovarioN identity)
        Nv105T.p("s177_g_audio", "Sound & queue", "Suara & antrean", "Son et file", "Hang és várólista", "サウンドとキュー", "聲音與佇列");
        Nv105T.p("s177_g_time", "Time & appearance", "Waktu & tampilan", "Temps et apparence", "Idő és megjelenés", "時間と外観", "時間與外觀");
        Nv105T.p("s177_g_lang", "Lyrics & language", "Lirik & bahasa", "Paroles et langue", "Dalszöveg és nyelv", "歌詞と言語", "歌詞與語言");
        Nv105T.p("s177_g_store", "Storage & devices", "Penyimpanan & perangkat", "Stockage et appareils", "Tárhely és eszközök", "ストレージとデバイス", "儲存空間與裝置");
        Nv105T.p("s177_g_data", "Privacy & data", "Privasi & data", "Confidentialité et données", "Adatvédelem és adatok", "プライバシーとデータ", "私隱與數據");
        Nv105T.p("s177_g_more", "More & integrations", "Lainnya & integrasi", "Plus et intégrations", "Továbbiak és integrációk", "その他と連携", "更多與整合");
        Nv105T.p("s179_hero", "NovarioN Settings", "Pengaturan NovarioN", "Réglages NovarioN", "NovarioN beállítások", "NovarioN 設定", "NovarioN 設定");
        Nv105T.p("s179_hero_d", "Sound, appearance, lyrics and more — all in one place", "Suara, tampilan, lirik dan lainnya — semua di satu tempat", "Son, apparence, paroles et plus — tout au même endroit", "Hang, megjelenés, dalszöveg és más — egy helyen", "サウンド、外観、歌詞などをまとめて", "聲音、外觀、歌詞等，一應俱全");
    }

    static String t(String k) { return Nv105T.t(k); }

    // ================================================================== hub grid (replaces SettingsShelf)
    static final String[][] GRID = {
            {"nv:suara", "s137_suara", "graphic_eq"},
            {"nv:antrean", "s137_antrean", "queue_music"},
            {"nv:timer", "s137_timer", "timer"},
            {"nv:tampilan", "s137_tampilan", "palette"},
            {"settings/ai", "s137_lirik", "lyrics", "cx_lyrics", "translate"},
            {"nv:bahasa", "s137_bahasa", "language"},
            {"settings/storage", "s137_simpan", "storage"},
            {"nv:perangkat", "s137_perangkat", "bluetooth"},
    };
    /** Original tiles that are now inside the grid (not shown again as cards). */
    static final String[] IN_GRID = {"settings/player", "settings/appearance", "settings/content", "settings/ai", "settings/storage"};

    static volatile Function1 nav;
    static volatile List tiles;
    static long lastClick;

    static final Function1 FACTORY = new Function1() { public Object invoke(Object o) { return build((Context) o); } };
    static float builtVer = -1f;
    static final Function1 UPDATE = new Function1() {
        public Object invoke(Object o) {
            // r21: rebuild hub tiles live when Tampilan & antarmuka settings change (density/radius/contrast)
            try {
                float v = Nv174Ui.ver();
                if (o instanceof LinearLayout && v != builtVer) {
                    LinearLayout root = (LinearLayout) o;
                    View fresh = build(root.getContext());
                    root.removeAllViews();
                    if (fresh instanceof LinearLayout) {
                        LinearLayout fl = (LinearLayout) fresh;
                        while (fl.getChildCount() > 0) {
                            View ch = fl.getChildAt(0);
                            fl.removeViewAt(0);
                            root.addView(ch);
                        }
                    }
                }
            } catch (Throwable t) { Log.w(TAG, "hub update", t); }
            return Unit.INSTANCE;
        }
    };

    /** Same signature as SettingsHubKt.SettingsShelf(List, Function1, Modifier, Composer, I). One AndroidView, always. */
    public static void shelf(List list, Function1 f, androidx.compose.ui.Modifier m, Composer c, int changed) {
        nav = f;
        tiles = list;
        try { Nv174Ui.ver(); } catch (Throwable ignored) {}   // r21: snapshot read -> recompose on UI settings change
        AndroidView_androidKt.AndroidView(FACTORY, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), UPDATE, c, 0, 0);
    }

    static void go(String route) {
        // 249 (1.32): pertahanan terakhir — route Mode mobil lama tidak pernah dinavigasikan
        if ("settings/android_auto".equals(route) || "nv:car".equals(route)) {
            try { Nv248Car.open(NvCtx.activity()); } catch (Throwable t) { Log.w(TAG, "249 car go", t); }
            return;
        }
        long now = SystemClock.uptimeMillis();
        if (now - lastClick < 600) return;   // no double navigation
        lastClick = now;
        try {
            Function1 n = nav;
            if (n != null) n.invoke(route);
        } catch (Throwable t) { Log.w(TAG, "go " + route, t); }
    }

    static int icon(Context c, String... names) {
        for (String n : names) {
            try { int id = c.getResources().getIdentifier(n, "drawable", c.getPackageName()); if (id != 0) return id; } catch (Throwable ignored) {}
        }
        return 0;
    }

    static Drawable ripple(Drawable content, int col, float r) {
        try {
            return new RippleDrawable(ColorStateList.valueOf((col & 0x00FFFFFF) | 0x33000000), content, Nv120.box(0xFF000000, r, 0, 0));
        } catch (Throwable t) { return content; }
    }

    static View build(Context c) {
        try { builtVer = Nv174Ui.ver(); } catch (Throwable ignored) {}
        Nv120.Th th = Nv120.th(c);
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int gap = Nv120.dp(c, 10);   // r22 task 11: card groups, calmer spacing (r21 density via Nv120.dp)
        float r = Nv120.dp(c, 24);
        root.addView(hero(c, th, r));   // r23 task 9: hub/outside gets the inside polish (hero identity card)
        // r22 task 11: the 8 tiles in 4 labelled card groups (same tiles, same order, none doubled);
        // each tile is a soft accent-tinted sub-card with a coloured badge (mint/cyan/gold, no purple).
        for (int gi = 0; gi < Nv177ThemePure.HUB_GROUPS.length; gi++) {
            LinearLayout group = groupCard(c, th, r);
            group.addView(groupHeader(c, th, t(Nv177ThemePure.HUB_GROUP_KEYS[gi]), Nv177ThemePure.badge(gi * 2)));
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            int[] idxs = Nv177ThemePure.HUB_GROUPS[gi];
            for (int k = 0; k < idxs.length; k++) {
                final String[] g = GRID[idxs[k]];
                String[] ic = new String[g.length - 2];
                System.arraycopy(g, 2, ic, 0, ic.length);
                View tile = tile(c, th, Nv120.dp(c, 18), icon(c, ic), t(g[1]), t(g[1] + "_d"), Nv177ThemePure.badge(idxs[k]));
                tile.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv174Ui.haptic(v); go(g[0]); } });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                if (k > 0) lp.leftMargin = gap;
                row.addView(tile, lp);
            }
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rp.topMargin = Nv120.dp(c, 10);
            group.addView(row, rp);
            LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (gi > 0) gp.topMargin = Nv120.dp(c, 14);
            root.addView(group, gp);
        }
        // remaining original tiles (Cadangan / Mode mobil / Tautan / Tentang), original order, never twice
        List l = tiles;
        ArrayList<SettingsTile> a = new ArrayList<SettingsTile>(), b = new ArrayList<SettingsTile>();
        if (l != null) for (Object o : l) {
            if (!(o instanceof SettingsTile)) continue;
            SettingsTile st = (SettingsTile) o;
            boolean skip = false;
            for (String s : IN_GRID) if (s.equals(st.route)) skip = true;
            if (skip) continue;
            if ("settings/privacy".equals(st.route) || "settings/backup_restore".equals(st.route)) a.add(st); else b.add(st);
        }
        for (ArrayList<SettingsTile> grp : new ArrayList[]{a, b}) {
            if (grp.isEmpty()) continue;
            LinearLayout card = groupCard(c, th, r);   // r22 task 11
            card.addView(groupHeader(c, th, t(grp == a ? "s177_g_data" : "s177_g_more"),
                    Nv177ThemePure.badge(grp == a ? 5 : 1)));
            for (int k = 0; k < grp.size(); k++) {
                final SettingsTile st = grp.get(k);
                String title = "", cap = "";
                try { title = Nv152Tx.str(st.title); if (title == null) title = c.getString(st.title); } catch (Throwable ignored) {}
                try { cap = Nv152Tx.str(st.caption); if (cap == null) cap = c.getString(st.caption); } catch (Throwable ignored) {}
                View rv = listRow(c, th, st.icon, title, cap, Nv177ThemePure.badge(k + (grp == a ? 4 : 0)));   // r22 task 11
                rv.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv174Ui.haptic(v);
                    // 249 (1.32): Mode mobil selalu halaman baru Nv248Car (termasuk pilih playlist tujuan di dalamnya);
                    // halaman asli settings/android_auto tidak dibuka lagi dari sini. Kenali dari route (pasti),
                    // nama judul hanya cadangan.
                    String nm248 = null;
                    try { nm248 = Nv105.name(v.getContext(), st.title); } catch (Throwable ignored) {}
                    if ("settings/android_auto".equals(st.route) || "android_auto".equals(nm248) || "hub_cat_auto".equals(nm248)) {
                        android.app.Activity act248 = v.getContext() instanceof android.app.Activity
                                ? (android.app.Activity) v.getContext() : NvCtx.activity();
                        Nv248Car.open(act248);
                    } else go(st.route);
                } });
                if (k > 0) {
                    View line = new View(c);
                    line.setBackgroundColor(th.line);
                    LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Nv120.dp(c, 0.7f)));
                    ll.leftMargin = Nv120.dp(c, 66);
                    card.addView(line, ll);
                }
                card.addView(rv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            if (grp == b) {   // 1.11 vc48 task 8: ListenBrainz (own row, once, in the integrations card)
                try {
                    View lb = listRow(c, th, android.R.drawable.ic_menu_upload, Nv148Lb.t("lb148_title"), Nv148Lb.summary(), Nv177ThemePure.badge(3));   // r22 task 11
                    lb.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                        android.app.Activity act = v.getContext() instanceof android.app.Activity ? (android.app.Activity) v.getContext() : NvCtx.activity();
                        Nv148Lb.open(act);
                    } });
                    View line = new View(c);
                    line.setBackgroundColor(th.line);
                    LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Nv120.dp(c, 0.7f)));
                    ll.leftMargin = Nv120.dp(c, 66);
                    card.addView(line, ll);
                    card.addView(lb, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                } catch (Throwable t148) { Log.w(TAG, "148 lb row", t148); }
            }
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cp.topMargin = Nv120.dp(c, 14);   // r22 task 11 group spacing
            root.addView(card, cp);
        }
        return root;
    }

    // ------------------------------------------------------------------ r22 task 11 card-group look
    /** Soft vertical gradient card (theme card colour warmed by an accent), r21 radius setting honoured. */
    static GradientDrawable grad(Nv120.Th th, int accent, float rPx) {
        float rr = rPx;
        try { rr = Nv174UiPure.scaledRadius(rPx, Nv174Ui.radiusMode()); } catch (Throwable ignored) {}
        int top = Nv120.mix(th.card, accent, th.dark ? 0.16f : 0.10f);
        GradientDrawable g = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, th.card});
        g.setCornerRadius(rr);
        g.setStroke(Math.max(1, 1), th.line);
        return g;
    }

    /** r23 task 9: NovarioN identity hero at the top of the settings hub (mint/cyan, no purple). */
    static View hero(Context c, Nv120.Th th, float r) {
        LinearLayout h = new LinearLayout(c);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        int p = Nv120.dp(c, 18);
        h.setPadding(p, p, p, p);
        GradientDrawable g = new Nv225Gd(GradientDrawable.Orientation.TL_BR,
                new int[]{Nv120.mix(th.card, 0xFF12B5A5, th.dark ? 0.34f : 0.20f),
                          Nv120.mix(th.card, 0xFF2FA6FF, th.dark ? 0.26f : 0.14f), th.card});
        float rr = r;
        try { rr = Nv174UiPure.scaledRadius(r, Nv174Ui.radiusMode()); } catch (Throwable ignored) {}
        g.setCornerRadius(rr); g.setStroke(Math.max(1, 1), th.line);
        h.setBackground(g); h.setClipToOutline(true); h.setElevation(Nv120.dp(c, 3));
        TextView logo = new TextView(c);
        logo.setText("♪"); logo.setTextSize(26f); logo.setGravity(Gravity.CENTER);
        logo.setTextColor(Nv120.on(0xFF12B5A5));
        GradientDrawable lg = new Nv225Gd(GradientDrawable.Orientation.TL_BR, new int[]{0xFF3DF5C4, 0xFF12B5A5});
        lg.setCornerRadius(Nv120.dp(c, 18));
        logo.setBackground(lg);
        h.addView(logo, new LinearLayout.LayoutParams(Nv120.dp(c, 54), Nv120.dp(c, 54)));
        LinearLayout tx = new LinearLayout(c); tx.setOrientation(LinearLayout.VERTICAL);
        TextView tt = Nv120.tv(c, t("s179_hero"), 19f, th.fg, true);
        TextView dd = Nv120.tv(c, t("s179_hero_d"), 13f, th.fg2, false);
        dd.setPadding(0, Nv120.dp(c, 3), 0, 0);
        tx.addView(tt); tx.addView(dd);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
        tl.leftMargin = Nv120.dp(c, 14);
        h.addView(tx, tl);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(-1, -2);
        hl.bottomMargin = Nv120.dp(c, 14);
        h.setLayoutParams(hl);
        return h;
    }

    static LinearLayout groupCard(Context c, Nv120.Th th, float r) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = Nv120.dp(c, 12);
        card.setPadding(p, Nv120.dp(c, 12), p, p);
        card.setBackground(grad(th, th.acc, r));
        card.setClipToOutline(true);
        card.setElevation(Nv120.dp(c, 2));
        return card;
    }

    /** Small group label with a mint/accent bar; a header only, never a tappable duplicate entry. */
    static View groupHeader(Context c, Nv120.Th th, String label, int accent) {
        LinearLayout h = new LinearLayout(c);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        View bar = new View(c);
        bar.setBackground(Nv120.box(accent, Nv120.dp(c, 2), 0, 0));
        h.addView(bar, new LinearLayout.LayoutParams(Nv120.dp(c, 4), Nv120.dp(c, 16)));
        TextView tt = Nv120.one(c, label, 13.5f, th.fg, true);
        try { tt.setLetterSpacing(0.04f); } catch (Throwable ignored) {}
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.leftMargin = Nv120.dp(c, 8);
        h.addView(tt, tp);
        return h;
    }

    static ImageView badge(Context c, Nv120.Th th, int iconId, int sizeDp, int accent) {
        ImageView iv = new ImageView(c);
        int pad = Nv120.dp(c, sizeDp * 0.24f);
        iv.setPadding(pad, pad, pad, pad);
        // filled accent badge (gradient), icon in whichever of black/white contrasts on it
        int hi = Nv120.mix(accent, 0xFFFFFFFF, 0.22f);
        GradientDrawable g = new Nv225Gd(GradientDrawable.Orientation.TL_BR, new int[]{hi, accent});
        float rr = Nv120.dp(c, sizeDp * 0.34f);
        try { rr = Nv174UiPure.scaledRadius(rr, Nv174Ui.radiusMode()); } catch (Throwable ignored) {}
        g.setCornerRadius(rr);
        iv.setBackground(g);
        try {
            if (iconId != 0) {
                Drawable d = c.getDrawable(iconId);
                if (d != null) { d = d.mutate(); d.setTint(Nv120.on(accent)); iv.setImageDrawable(d); }
            }
        } catch (Throwable ignored) {}
        return iv;
    }

    static View tile(Context c, Nv120.Th th, float r, int iconId, String title, String cap, int accent) {
        LinearLayout v = new LinearLayout(c);
        v.setOrientation(LinearLayout.VERTICAL);
        int p = Nv120.dp(c, 14);
        v.setPadding(p, p, p, p);
        v.setBackground(ripple(grad(th, accent, r), th.fg, r));
        v.setClickable(true);
        v.setContentDescription(title);
        LinearLayout top = new LinearLayout(c);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(badge(c, th, iconId, 42, accent), new LinearLayout.LayoutParams(Nv120.dp(c, 42), Nv120.dp(c, 42)));
        top.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1f));
        top.addView(Nv120.tv(c, "›", 20f, th.fg2, false));
        v.addView(top, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView tt = Nv120.one(c, title, 16f, th.fg, true);   // r21
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.topMargin = Nv120.dp(c, 12);
        v.addView(tt, tp);
        TextView cv = Nv120.tv(c, cap, 13f, th.fg2, false);   // r21: more readable caption
        cv.setLineSpacing(0, 1.2f);
        cv.setMaxLines(2);
        cv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams cpp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cpp.topMargin = Nv120.dp(c, 3);
        v.addView(cv, cpp);
        return v;
    }

    static View listRow(Context c, Nv120.Th th, int iconId, String title, String cap, int accent) {
        LinearLayout v = new LinearLayout(c);
        v.setOrientation(LinearLayout.HORIZONTAL);
        v.setGravity(Gravity.CENTER_VERTICAL);
        int p = Nv120.dp(c, 4);
        v.setPadding(p, Nv120.dp(c, 10), p, Nv120.dp(c, 10));
        v.setMinimumHeight(Nv120.dp(c, Nv174Ui.minRowDp()));   // r21: >=56dp touch target, 64dp if user chose big
        v.setContentDescription(title);
        v.setBackground(ripple(new android.graphics.drawable.ColorDrawable(0), th.fg, Nv120.dp(c, 14)));
        v.setClickable(true);
        v.addView(badge(c, th, iconId, 38, accent), new LinearLayout.LayoutParams(Nv120.dp(c, 38), Nv120.dp(c, 38)));
        LinearLayout tx = new LinearLayout(c);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Nv120.one(c, title, 16f, th.fg, true));   // r21
        if (cap != null && cap.length() > 0) tx.addView(Nv120.one(c, cap, 13f, th.fg2, false));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tl.leftMargin = Nv120.dp(c, 14);
        v.addView(tx, tl);
        TextView chev = Nv120.tv(c, "›", 22f, th.fg2, false);
        v.addView(chev);
        return v;
    }

    // ================================================================== Pemutar dan audio split (Nv109.filter)
    static final String[] SUARA = {"lambda$-1628091228", "lambda$525426267", "lambda$1726567610", "lambda$732003455", "lambda$-1270307874",
            "lambda$583408540", "lambda$833684342", "lambda$992295597", "lambda$1125882508", "lambda$641390813", "lambda$699373086",
            "lambda$757355359", "lambda$1958496702", "lambda$815337632", "lambda$891666615", "lambda$873319905", "lambda$931302178",
            "lambda$2132443521", "lambda$989284451", "lambda$-2104541502", "lambda$478659339", "lambda$-940664692"};
    static final String[] TIMER = {"lambda$1769201549", "lambda$1125277572", "lambda$1011667077", "lambda$898056582"};
    static final String[] ANTREAN = {"lambda$1767270206", "lambda$-1309417473", "lambda$-91137856", "lambda$78113729", "lambda$1127141761",
            "lambda$-1949545918", "lambda$-731266301", "lambda$487013316", "lambda$1705292933", "lambda$-1371394746", "lambda$-1202143161",
            "lambda$-153115129", "lambda$-1177231473", "lambda$-225399634", "lambda$41048144", "lambda$992879983", "lambda$1259327761"};
    static final String[] PERANGKAT = {"lambda$-1477827875", "lambda$-259548258", "lambda$958731359", "lambda$-899676703", "lambda$318602914"};
    // r33-D 11b/11d: rows deleted for good (behaviour disabled in patch189_d too):
    // lambda$-259548258 = 'Jeda musik saat media dibisukan', lambda$-899676703 = 'Tetap putar saat bermain game'
    // (Mode Fokus in Suara covers the latter). They stay in PERANGKAT so the group is still recognised.
    static final String[] PERANGKAT_DROP = {"lambda$-259548258", "lambda$-899676703"};
    private static java.util.Set<Object> drop189;

    static synchronized java.util.Set<Object> drop189() {
        if (drop189 == null) {
            drop189 = java.util.Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
            for (String n : PERANGKAT_DROP) { Object v = Nv109.field(PS, n); if (v != null) drop189.add(v); }
        }
        return drop189;
    }
    static final String[] SAMPUL = {"lambda$1536882531", "lambda$206874825", "lambda$-1539805148", "lambda$-321525531", "lambda$896754086"};

    private static Map<Object, Integer> modeOf;

    static synchronized Map<Object, Integer> modeOf() {
        if (modeOf != null) return modeOf;
        Map<Object, Integer> m = new IdentityHashMap<Object, Integer>();
        put(m, SUARA, Nv109.MODE_SUARA);
        put(m, TIMER, Nv109.MODE_TIMER);
        put(m, ANTREAN, Nv109.MODE_ANTREAN);
        put(m, PERANGKAT, Nv109.MODE_PERANGKAT);
        put(m, SAMPUL, Nv109.MODE_SAMPUL);
        modeOf = m;
        return m;
    }

    static void put(Map<Object, Integer> m, String[] names, int mode) {
        for (String n : names) { Object v = Nv109.field(PS, n); if (v != null) m.put(v, Integer.valueOf(mode)); }
    }

    /** Player-screen group in a player mode: only this mode's rows. null = not a Pemutar dan audio group (unchanged path). */
    static List filterPlayer(List list, int mode, Set<Object> lyr) {
        Map<Object, Integer> m = modeOf();
        Integer gm = null;
        for (Object o : list) {
            if (!(o instanceof Material3SettingsItem)) continue;
            Integer k = m.get(((Material3SettingsItem) o).title);
            if (k != null) { gm = k; break; }
        }
        if (gm == null) return null;   // not a Pemutar dan audio group
        ArrayList<Object> out = new ArrayList<Object>(list.size());
        for (Object o : list) {
            Object ti = o instanceof Material3SettingsItem ? ((Material3SettingsItem) o).title : null;
            if (ti != null && lyr != null && lyr.contains(ti)) continue;   // Lirik kecil di pemutar -> Lirik
            if (ti != null && drop189().contains(ti)) continue;   // r33-D 11b/11d: deleted Perangkat rows, every mode
            Integer k = ti != null ? m.get(ti) : null;
            int rm = k != null ? k.intValue() : gm.intValue();   // unknown rows follow their group
            if (rm == mode) out.add(o);
        }
        try { Nv149Mix.addRows(out); } catch (Throwable t) { Log.w(TAG, "149 mix rows", t); } // 1.12 vc49 mix
        if (mode == Nv109.MODE_SAMPUL) { try { return Nv158Pip.addRow(Nv145Pl.addSampul(out)); } catch (Throwable t) { Log.w(TAG, "145 pl rows", t); } } // 1.08 vc45 pl; r7-pip: + PiP toggle row
        if (mode == Nv109.MODE_SUARA) { try { return Nv325Ultra.addRow(Nv184Focus.addRow(Nv146Aq.replaceRow(out))); } catch (Throwable t) { Log.w(TAG, "146 aq rows", t); } } // 1.09 vc46 aq; 1.20 task 242 Audio Unggul row last; 325 Fondasi Ultra row (pekerja D)
        if (mode == Nv109.MODE_PERANGKAT) { try { return Nv248Src.addRow(Nv158Qs.addRow(out)); } catch (Throwable t) { Log.w(TAG, "158 qs rows", t); } } // r7-qs: Quick Settings tile row
        return out;
    }

    /** Group header inside a filtered screen (plain String parameter, no structure change). */
    static String header(String title, List out) {
        int md = Nv109.mode;
        if (out == null || out.isEmpty()) return title;
        switch (md) {
            case Nv109.MODE_SUARA: return t("s137_suara");
            case Nv109.MODE_ANTREAN: return t("s137_antrean");
            case Nv109.MODE_PERANGKAT: return t("s137_perangkat");
            case Nv109.MODE_SAMPUL: return t("s137_sampul");
            default: return title;
        }
    }

    /** TopAppBar title of the filtered screens. */
    static Object title(int md, Object orig) {
        switch (md) {
            case Nv109.MODE_SUARA: return Nv109.label("s137_suara");
            case Nv109.MODE_ANTREAN: return Nv109.label("s137_antrean");
            case Nv109.MODE_TIMER: return Nv109.label("s137_timer");
            case Nv109.MODE_PERANGKAT: return Nv109.label("s137_perangkat");
            case Nv109.MODE_SAMPUL: return Nv109.label("s137_sampul");
            case Nv109.MODE_TAMPILAN: return Nv109.label("s137_tampilan");
            case Nv109.MODE_BAHASA: return Nv109.label("s137_bahasa");
            default: return orig;
        }
    }

    // ================================================================== Tampilan › Pemutar: Dynamic Island + Sampul & video
    private static List<Object> extra;
    // the 4 rows of the visible Tampilan › Pemutar group (Nv135Set.AS_PLAYER "cover" section: sembunyikan thumbnail, sampul layar penuh,
    // pangkas sampul, geser ganti lagu). Only this group -> the two rows can never appear twice.
    static final String[] PLAYER_MARKS = {"lambda$-1916479928", "lambda$-1431843097", "lambda$1893850537", "lambda$22067396"};
    private static volatile java.lang.ref.WeakReference<Context> diCtx; // 1.01 vc38

    static void addTampilan(List<Object> out) {
        try { Nv147Ic.add(out); } catch (Throwable t) { Log.w(TAG, "147 ic row", t); } // 1.10 vc47 (worker ic): Tampilan › Ikon aplikasi
        // 1.02 vc39: was only player_background_style (lambda$1409213706), which is no longer in the Pemutar group on the phone
        // (Nova 2026-12-09 23:38 screenshot: Sembunyikan thumbnail / Sampul layar penuh / Pangkas sampul / Geser) -> rows never added.
        // Now: any row of the original Tampilan player group (Nv135Set.AS_PLAYER detect + rows) marks the group.
        java.util.Set<Object> marks = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Object, Boolean>());
        for (String n : PLAYER_MARKS) { Object v = Nv109.field(AS, n); if (v != null) marks.add(v); }
        if (marks.isEmpty()) return;
        boolean has = false;
        Painter icon = null;
        for (Object o : out) if (o instanceof Material3SettingsItem) {
            Material3SettingsItem it = (Material3SettingsItem) o;
            if (marks.contains(it.title)) has = true;
            if (extra != null && extra.contains(o)) return;   // already added (never twice)
            if (icon == null && it.icon != null) icon = it.icon;
        }
        if (!has) return;
        if (extra == null) {
            List<Object> l = new ArrayList<Object>();
            l.add(new Material3SettingsItem(icon, Nv109.label("s137_sampul"), Nv109.label("s137_sampul_d"), (ComposableLambdaImpl) null, false, false, true, Nv109.go("nv:sampul"), 0));
            Function2 diTitle = new Function2() {
                public Object invoke(Object c, Object i) { com.novarion.app.nvc.NvC.text("Dynamic Island", (Composer) c); return Unit.INSTANCE; }
            };
            Function2 diDesc = new Function2() {
                public Object invoke(Object c, Object i) {
                    // 1.01 vc38: remember the Compose LocalContext (plain consume, no group) as the Activity hint for diClick
                    try {
                        Object lc = ((androidx.compose.runtime.GapComposer) c).consume(androidx.compose.ui.platform.AndroidCompositionLocals_androidKt.LocalContext);
                        if (lc instanceof Context) diCtx = new java.lang.ref.WeakReference<Context>((Context) lc);
                    } catch (Throwable ignored) {}
                    String s = t("s137_di_d");
                    try { s = s + " · " + (Nv158Set.locked() ? Nv158Set.lockedNote() : Nv137Di.summary()); } catch (Throwable ignored) {}   // r7-set #8
                    try { String pl = Nv145Di.rowLabel(); if (pl != null && pl.length() > 0) s = s + " · " + pl; } catch (Throwable ignored) {}   // 1.08 vc45: active preset
                    com.novarion.app.nvc.NvC.text(s, (Composer) c);
                    return Unit.INSTANCE;
                }
            };
            Function0 diClick = new Function0() {
                public Object invoke() {
                    // 1.01 vc38: was NvCtx.activity() (stale/null after Akun/Obrolan/login screens) => silent no-op
                    try {
                        java.lang.ref.WeakReference<Context> w = diCtx;
                        Nv137Di.openFromSettings(w == null ? null : w.get(), 0);
                    } catch (Throwable t) { Log.w(TAG, "di", t); try { NvUtil.toast(String.valueOf(t)); } catch (Throwable ignored) {} }
                    return Unit.INSTANCE;
                }
            };
            l.add(new Material3SettingsItem(icon, diTitle, diDesc, (ComposableLambdaImpl) null, false, false, true, diClick, 0));
            extra = l;
        }
        out.addAll(extra);
    }

    // ================================================================== settings search -> Opsi C screens
    static final String[] S_ANTREAN = {"persistent_queue", "auto_load_more", "auto_radio_queue", "autoplay", "novarion_autoplay_no_repeat",
            "disable_load_more_when_repeat_all", "auto_download_on_like", "enable_similar_content", "persistent_shuffle", "remember_shuffle",
            "shuffle_playlist_first", "prevent_duplicate", "auto_skip_next_on_error", "queue"};
    static final String[] S_PERANGKAT = {"stop_music_on_task_clear", "pause_music_when_media_is_muted", "resume_on_bluetooth_connect",
            "keep_playing_on_focus_loss", "keep_screen_on_when_player_is_expanded"};
    static final String[] S_SAMPUL = {"animated_artwork", "spotify_canvas", "video3"};

    static boolean starts(String n, String[] p) { for (String s : p) if (n.startsWith(s)) return true; return false; }

    static String playerRoute(String n) {
        if (n == null) return "nv:suara";
        if (n.contains("sleep") || n.contains("alarm")) return "nv:timer";
        if (starts(n, S_ANTREAN)) return "nv:antrean";
        if (starts(n, S_PERANGKAT)) return "nv:perangkat";
        if (starts(n, S_SAMPUL)) return "nv:sampul";
        return "nv:suara";
    }

    /** After Nv133/Nv134.search: rows of Pemutar dan audio / Tampilan / Umum open their new screen. */
    public static List search(Context c, List list) {
        if (list == null) return null;
        try {
            ArrayList<Object> out = new ArrayList<Object>(list.size() + 1);
            SettingsSearchEntry appear = null;
            for (Object o : list) {
                if (!(o instanceof SettingsSearchEntry)) { out.add(o); continue; }
                SettingsSearchEntry e = (SettingsSearchEntry) o;
                // r33-D 11b/11d: deleted rows are not findable in settings search either
                String nm189 = Nv105.name(c, e.title);
                if ("pause_music_when_media_is_muted".equals(nm189) || "keep_playing_on_focus_loss".equals(nm189)) continue;
                String r = e.route, nr = null;
                // 249 (1.32): hasil pencarian Mode mobil (tujuan tambah cepat / playlist YouTube / batas pencarian)
                // membuka halaman baru, bukan halaman asli. Route nv:car dicegat Nv109.nav -> Nv248Car.
                if ("settings/android_auto".equals(r)) nr = "nv:car";
                if ("settings/player".equals(r) || (r != null && r.startsWith("settings/alarm"))) nr = playerRoute(Nv105.name(c, e.title));
                else if ("settings/appearance".equals(r)) {
                    if (appear == null) appear = e;
                    String n = Nv105.name(c, e.title);
                    nr = n != null && Nv133.UMUM.contains(n) ? "nv:bahasa" : "nv:tampilan";
                }
                out.add(nr == null ? e : new SettingsSearchEntry(e.title, e.description, e.section, e.category, nr));
            }
            // the new Dynamic Island row (Tampilan › Pemutar) is findable too
            if (appear != null && c != null) {
                int ti = c.getResources().getIdentifier("dynamic_island", "string", c.getPackageName());
                int de = c.getResources().getIdentifier("dynamic_island_desc", "string", c.getPackageName());
                // 1.01 vc38: "nv:di" = Tampilan + the Dynamic Island sheet on top (Nv109.real)
                if (ti != 0) out.add(new SettingsSearchEntry(ti, de != 0 ? Integer.valueOf(de) : null, appear.section, appear.category, "nv:di"));
            }
            return Collections.unmodifiableList(out);
        } catch (Throwable t) {
            Log.w(TAG, "search", t);
            return list;
        }
    }
}
