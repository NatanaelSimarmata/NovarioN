package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.TextView;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/**
 * 1.03 vc40 worker "ui": shared look of the YouTube mode (old YouTube app, circa 2020-2021).
 * Colours follow the NovarioN theme (r9-set: same effective theme as the Music layer via Nv160Set,
 * not system night mode), red accents, vector icons drawn from a tiny path DSL (no emoji),
 * background executor for the blocking Nv140YtApi calls, image loading through NvUtil.image (disk + memory cache).
 */
final class Nv140UiKit {
    private Nv140UiKit() {}

    static final String TAG = "Nv140Ui";

    // ------------------------------------------------------------------ texts (Indonesian primary)
    static {
        try {
            Nv105T.p("yt140_home", "Home", "Beranda", "Accueil", "Kezdőlap", "ホーム", "主頁");
            Nv105T.p("yt140_shorts", "Shorts", "Shorts", "Shorts", "Shorts", "ショート", "Shorts");
            Nv105T.p("yt140_subs", "Subscriber", "Subscriber", "Abonnements", "Feliratkozások", "登録チャンネル", "訂閱內容");
            Nv105T.p("yt140_account", "Account", "Account", "Compte", "Fiók", "アカウント", "帳戶");
            Nv105T.p("yt140_all", "All", "Semua", "Tout", "Összes", "すべて", "全部");
            Nv105T.p("yt140_search_hint", "Search YouTube", "Telusuri YouTube", "Rechercher sur YouTube", "Keresés a YouTube-on", "YouTube を検索", "搜尋 YouTube");
            Nv105T.p("yt140_history", "History", "Histori", "Historique", "Előzmények", "履歴", "觀看記錄");
            Nv105T.p("yt140_wl", "Watch later", "Tonton nanti", "À regarder plus tard", "Megnézendő", "後で見る", "稍後觀看");
            Nv105T.p("yt140_liked", "Liked videos", "Video yang disukai", "Vidéos J'aime", "Kedvelt videók", "高く評価した動画", "喜歡的影片");
            Nv105T.p("yt140_dl", "Downloads", "Download", "Téléchargements", "Letöltések", "オフライン", "下載內容");
            Nv105T.p("yt140_signout", "Sign out of YouTube", "Keluar dari YouTube", "Se déconnecter de YouTube", "Kijelentkezés a YouTube-ból", "YouTube からログアウト", "登出 YouTube");
            Nv105T.p("yt140_signout_q", "Sign out of YouTube in NovarioN? Your NovarioN account stays linked.", "Keluar dari YouTube di NovarioN? Akun NovarioN kamu tetap tertaut.", "Se déconnecter de YouTube dans NovarioN ? Votre compte NovarioN reste lié.", "Kijelentkezel a YouTube-ból a NovarioN-ban? A NovarioN-fiókod összekapcsolva marad.", "NovarioN で YouTube からログアウトしますか?NovarioN アカウントの連携は残ります。", "要喺 NovarioN 登出 YouTube 嗎?你嘅 NovarioN 帳戶仍然保持連結。");
            Nv105T.p("yt140_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
            Nv105T.p("yt140_ok", "OK", "OK", "OK", "OK", "OK", "確定");
            Nv105T.p("yt140_retry", "Try again", "Coba lagi", "Réessayer", "Újra", "再試行", "再試一次");
            Nv105T.p("yt140_err", "Couldn't load", "Gagal memuat", "Échec du chargement", "Nem sikerült betölteni", "読み込めませんでした", "載入失敗");
            Nv105T.p("yt140_empty", "Nothing here yet", "Belum ada apa-apa di sini", "Rien pour l'instant", "Még nincs itt semmi", "まだ何もありません", "暫時未有內容");
            Nv105T.p("yt140_signin_t", "Sign in to YouTube", "Masuk ke YouTube", "Se connecter à YouTube", "Bejelentkezés a YouTube-ba", "YouTube にログイン", "登入 YouTube");
            Nv105T.p("yt140_signin_d", "Use the Google account linked to NovarioN, so your history, subscriptions, liked videos and Watch later appear here. No ads.",
                    "Pakai akun Google yang tertaut di NovarioN, supaya histori, subscription, video yang disukai, dan Tonton nanti kamu muncul di sini. Tanpa iklan.",
                    "Utilisez le compte Google lié à NovarioN pour retrouver historique, abonnements, vidéos J'aime et À regarder plus tard. Sans pub.",
                    "Használd a NovarioN-hoz kapcsolt Google-fiókot, hogy megjelenjenek az előzmények, feliratkozások, kedvelt és megnézendő videók. Hirdetések nélkül.",
                    "NovarioN に連携した Google アカウントを使うと、履歴・登録チャンネル・高評価・後で見るが表示されます。広告なし。",
                    "用連結咗 NovarioN 嘅 Google 帳戶,你嘅觀看記錄、訂閱、喜歡嘅影片同稍後觀看就會喺度出現。冇廣告。");
            Nv105T.p("yt140_signin_b", "Sign in", "Masuk", "Se connecter", "Bejelentkezés", "ログイン", "登入");
            Nv105T.p("yt140_upload_none", "Install the YouTube app to upload videos", "Pasang aplikasi YouTube untuk upload video", "Installez l'appli YouTube pour mettre en ligne", "Telepítsd a YouTube-alkalmazást a feltöltéshez", "動画をアップロードするには YouTube アプリをインストールしてください", "請安裝 YouTube App 上載影片");
            Nv105T.p("yt140_m_wl", "Save to Watch later", "Simpan ke Tonton nanti", "Enregistrer dans À regarder plus tard", "Mentés a Megnézendők közé", "[後で見る] に保存", "儲存至「稍後觀看」");
            Nv105T.p("yt140_m_pl", "Save to playlist", "Simpan ke playlist", "Enregistrer dans une playlist", "Mentés lejátszási listába", "再生リストに保存", "儲存至播放清單");
            Nv105T.p("yt140_m_dl", "Download", "Download", "Télécharger", "Letöltés", "オフラインに保存", "下載");
            Nv105T.p("yt140_m_share", "Share", "Bagikan", "Partager", "Megosztás", "共有", "分享");
            Nv105T.p("yt140_m_rm_wl", "Remove from Watch later", "Hapus dari Tonton nanti", "Retirer de À regarder plus tard", "Eltávolítás a Megnézendők közül", "[後で見る] から削除", "從「稍後觀看」移除");
            Nv105T.p("yt140_m_rm_hist", "Remove from watch history", "Hapus dari histori tontonan", "Retirer de l'historique", "Eltávolítás az előzményekből", "再生履歴から削除", "从观看记录中移除");   // coordinator vc40
            Nv105T.p("yt140_m_rm_like", "Remove from Liked videos", "Hapus dari Video yang disukai", "Retirer des vidéos J'aime", "Eltávolítás a kedveltek közül", "高く評価した動画から削除", "從喜歡的影片移除");
            Nv105T.p("yt140_m_channel", "Go to channel", "Buka channel", "Accéder à la chaîne", "Ugrás a csatornára", "チャンネルに移動", "前往頻道");
            Nv105T.p("yt140_saved_wl", "Saved to Watch later", "Disimpan ke Tonton nanti", "Enregistrée dans À regarder plus tard", "Mentve a Megnézendők közé", "[後で見る] に保存しました", "已儲存至「稍後觀看」");
            Nv105T.p("yt140_removed", "Removed", "Dihapus", "Retirée", "Eltávolítva", "削除しました", "已移除");
            Nv105T.p("yt140_saved_to", "Saved to %s", "Disimpan ke %s", "Enregistrée dans %s", "Mentve ide: %s", "%s に保存しました", "已儲存至 %s");
            Nv105T.p("yt140_removed_from", "Removed from %s", "Dihapus dari %s", "Retirée de %s", "Eltávolítva innen: %s", "%s から削除しました", "已從 %s 移除");
            Nv105T.p("yt140_failed", "Failed: %s", "Gagal: %s", "Échec : %s", "Sikertelen: %s", "失敗: %s", "失敗:%s");
            Nv105T.p("yt140_save_to", "Save video to…", "Simpan video ke…", "Enregistrer la vidéo dans…", "Videó mentése ide…", "動画の保存先…", "將影片儲存至…");
            Nv105T.p("yt140_new_pl", "Create new playlist", "Buat playlist baru", "Nouvelle playlist", "Új lejátszási lista", "新しい再生リストを作成", "建立新播放清單");
            Nv105T.p("yt140_pl_name", "Name", "Nama", "Nom", "Név", "名前", "名稱");
            Nv105T.p("yt140_create", "Create", "Buat", "Créer", "Létrehozás", "作成", "建立");
            Nv105T.p("yt140_done", "Done", "Selesai", "OK", "Kész", "完了", "完成");
            Nv105T.p("yt140_subscribe", "SUBSCRIBE", "SUBSCRIBE", "S'ABONNER", "FELIRATKOZÁS", "チャンネル登録", "訂閱");
            Nv105T.p("yt140_subscribed", "SUBSCRIBED", "DISUBSCRIBE", "ABONNÉ", "FELIRATKOZVA", "登録済み", "已訂閱");
            Nv105T.p("yt140_unsub_q", "Unsubscribe from %s?", "Berhenti subscribe dari %s?", "Se désabonner de %s ?", "Leiratkozol erről: %s?", "%s のチャンネル登録を解除しますか?", "要取消訂閱 %s 嗎?");
            Nv105T.p("yt140_unsub", "UNSUBSCRIBE", "BERHENTI SUBSCRIBE", "SE DÉSABONNER", "LEIRATKOZÁS", "登録解除", "取消訂閱");
            Nv105T.p("yt140_videos", "VIDEOS", "VIDEO", "VIDÉOS", "VIDEÓK", "動画", "影片");
            Nv105T.p("yt140_live", "LIVE", "LIVE", "EN DIRECT", "ÉLŐ", "ライブ", "直播");
            Nv105T.p("yt140_upcoming", "UPCOMING", "AKAN DATANG", "À VENIR", "HAMAROSAN", "近日公開", "即將推出");
            Nv105T.p("yt140_back_nv", "Back to NovarioN", "Kembali ke NovarioN", "Retour à NovarioN", "Vissza a NovarioN-hoz", "NovarioN に戻る", "返回 NovarioN");
            Nv105T.p("yt140_open_yt", "YouTube (no ads)", "YouTube (tanpa iklan)", "YouTube (sans pub)", "YouTube (hirdetések nélkül)", "YouTube(広告なし)", "YouTube(冇廣告)");
            Nv105T.p("yt140_upload", "Upload", "Upload", "Mettre en ligne", "Feltöltés", "アップロード", "上載");
            Nv105T.p("yt140_search", "Search", "Telusuri", "Rechercher", "Keresés", "検索", "搜尋");
            Nv105T.p("yt140_clear", "Clear", "Hapus", "Effacer", "Törlés", "クリア", "清除");
            Nv105T.p("yt140_more", "More", "Lainnya", "Plus", "Továbbiak", "その他", "更多");
            Nv105T.p("yt140_back", "Back", "Kembali", "Retour", "Vissza", "戻る", "返回");
            Nv105T.p("yt140_notyet", "Not available yet", "Belum tersedia", "Pas encore disponible", "Még nem elérhető", "まだ利用できません", "暫時未提供");
            Nv105T.p("yt140_subs_none", "Your subscriptions will appear here", "Channel yang kamu subscribe akan muncul di sini", "Vos abonnements apparaîtront ici", "Itt jelennek meg a feliratkozásaid", "登録したチャンネルがここに表示されます", "你訂閱嘅頻道會喺度出現");
            Nv105T.p("yt140_subs_n", "%s subscribers", "%s subscriber", "%s abonnés", "%s feliratkozó", "チャンネル登録者数 %s", "%s 位訂閱者");
            Nv105T.p("yt140_mode_err", "YouTube mode couldn't open", "Mode YouTube gagal dibuka", "Impossible d'ouvrir le mode YouTube", "A YouTube mód nem nyílt meg", "YouTube モードを開けませんでした", "開唔到 YouTube 模式");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }

    // ------------------------------------------------------------------ colours (old YouTube app)
    static final int RED = 0xFFFF0000, RED_BTN = 0xFFCC0000;
    static boolean dark(Context c) {
        try { return (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES; }
        catch (Throwable t) { return false; }
    }
    /** Palette resolved once per mode open (theme changes need a reopen).
     *  r9-set: derived from the SAME effective NovarioN theme as Music (Nv160Set.ytPalette);
     *  system night is only the unconfigured fallback inside that palette. */
    static final class Pal {
        boolean dark; int bg, bar, text, text2, line, chip, chipOn, chipOnText, ph, badge, press, sheet, greyBtn, greyBtnText;
        static Pal of(Context c) {
            Pal p = new Pal();
            int[] y = Nv160Set.ytPalette(dark(c));
            p.dark = y[Nv160SetPure.Y_DARK] != 0;
            p.bg = y[Nv160SetPure.Y_BG]; p.bar = y[Nv160SetPure.Y_BAR]; p.text = y[Nv160SetPure.Y_TEXT];
            p.text2 = y[Nv160SetPure.Y_TEXT2]; p.line = y[Nv160SetPure.Y_LINE]; p.chip = y[Nv160SetPure.Y_CHIP];
            p.chipOn = y[Nv160SetPure.Y_CHIP_ON]; p.chipOnText = y[Nv160SetPure.Y_CHIP_ON_TEXT];
            p.ph = y[Nv160SetPure.Y_PH]; p.press = y[Nv160SetPure.Y_PRESS]; p.sheet = y[Nv160SetPure.Y_SHEET];
            p.greyBtn = y[Nv160SetPure.Y_GREY]; p.greyBtnText = y[Nv160SetPure.Y_GREY_TEXT];
            p.badge = 0xCC000000;
            return p;
        }
    }

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static TextView tv(Context c, String s, float sp, int col, boolean bold) {
        TextView v = new TextView(c);
        v.setText(s == null ? "" : s);
        v.setTextSize(sp);
        v.setTextColor(col);
        v.setIncludeFontPadding(false);
        if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return v;
    }

    static TextView lines(TextView v, int n) { v.setMaxLines(n); v.setEllipsize(TextUtils.TruncateAt.END); return v; }

    /** Pressed-state feedback (ripple) over an optional solid background. */
    static void press(View v, Pal p, int solid, float radiusPx) {
        GradientDrawable content = null;
        if (solid != 0) { content = new Nv225Gd(); content.setColor(solid); content.setCornerRadius(radiusPx); }
        GradientDrawable mask = new Nv225Gd(); mask.setColor(0xFFFFFFFF); mask.setCornerRadius(radiusPx);
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(p.press), content, mask));
        v.setClickable(true);
    }

    static GradientDrawable round(int col, float r) { GradientDrawable g = new Nv225Gd(); g.setColor(col); g.setCornerRadius(r); return g; }

    // ------------------------------------------------------------------ background work
    static final ExecutorService EX = Executors.newFixedThreadPool(3, new ThreadFactory() {
        int n;
        public synchronized Thread newThread(Runnable r) { Thread t = new Thread(r, "nv140ui-" + (++n)); t.setDaemon(true); return t; }
    });

    interface Job<T> { T run(); }
    interface Done<T> { void on(T v); }

    /** Runs job off the main thread, then done on the main thread (both guarded: never crash). */
    static <T> void bg(final Job<T> job, final Done<T> done) {
        try {
            EX.execute(new Runnable() { public void run() {
                T v = null;
                try { v = job.run(); } catch (Throwable t) { Log.w(TAG, "bg", t); }
                final T r = v;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    try { if (done != null) done.on(r); } catch (Throwable t) { Log.w(TAG, "done", t); }
                }});
            }});
        } catch (Throwable t) { Log.w(TAG, "bg submit", t); }
    }

    static void toast(String s) { try { NvUtil.toast(s); } catch (Throwable ignored) {} }

    /** Indonesian error text for a failed Res (null-safe). */
    static String errText(Nv140Yt.Res<?> r) {
        if (r == null) return t("yt140_err");
        if ("todo".equals(r.code)) return t("yt140_notyet");
        return r.err != null && r.err.length() > 0 ? r.err : t("yt140_err");
    }

    // ------------------------------------------------------------------ images
    static String fixUrl(String u) {
        if (u == null || u.length() == 0) return null;
        if (u.startsWith("//")) return "https:" + u;
        return u;
    }

    static void img(ImageView iv, String url, int sizePx) {
        try {
            String u = fixUrl(url);
            if (u == null) { iv.setTag(null); iv.setImageDrawable(null); return; }
            if (u.equals(iv.getTag()) && iv.getDrawable() != null) return;
            NvUtil.image(iv, u, sizePx);
        } catch (Throwable t) { Log.w(TAG, "img", t); }
    }

    static final ViewOutlineProvider OVAL = new ViewOutlineProvider() {
        @Override public void getOutline(View v, Outline o) { o.setOval(0, 0, v.getWidth(), v.getHeight()); }
    };

    /** Circular image (channel avatars). */
    static ImageView circle(Context c, int placeholder) {
        ImageView iv = new ImageView(c);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setOutlineProvider(OVAL);
        iv.setClipToOutline(true);
        GradientDrawable g = new Nv225Gd(); g.setShape(GradientDrawable.OVAL); g.setColor(placeholder);
        iv.setBackground(g);
        return iv;
    }

    // ------------------------------------------------------------------ vector icons (path DSL, 24x24 viewport)
    /**
     * Parts separated by '|'. Part prefix: F = fill (even-odd), S = stroke, C = clear (punch through earlier parts).
     * Commands (absolute): M x y, L x y, H x, V y, C x1 y1 x2 y2 x y, Z, O cx cy r (circle), R l t r b rad (round rect),
     * G deg cx cy (rotate the following shapes of this part). Same DSL is rendered by qa140/ui/icons.py for previews.
     */
    static final Map<String, String> ICONS = new HashMap<String, String>();
    static {
        ICONS.put("home_o", "S M3.5 10 L12 3 L20.5 10 V20.5 H14.5 V14 H9.5 V20.5 H3.5 Z");
        ICONS.put("home_f", "F M3 10 L12 2.5 L21 10 V21 H14.5 V14.5 H9.5 V21 H3 Z");
        ICONS.put("shorts_o", "S G-28 12 12 R7.5 2.5 16.5 21.5 4.5 | F M10 8.8 L15 12 L10 15.2 Z");
        ICONS.put("shorts_f", "F G-28 12 12 R7 2 17 22 5 | C M10 8.8 L15 12 L10 15.2 Z");
        ICONS.put("plus", "S O12 12 9.5 | S M12 7.5 V16.5 M7.5 12 H16.5");
        ICONS.put("subs_o", "S M6 3.5 H18 | S M4.5 6.5 H19.5 | S R3 9.5 21 21 1.5 | F M10 12.5 L15 15.25 L10 18 Z");
        ICONS.put("subs_f", "F M6 2.75 H18 V4.25 H6 Z M4.5 5.75 H19.5 V7.25 H4.5 Z | F R2.5 9 21.5 21.5 2 | C M10 12.5 L15 15.25 L10 18 Z");
        ICONS.put("acct_o", "S O12 12 9.5 | S O12 9.5 3.2 | S M6.2 18.6 C7.6 16.2 9.6 15 12 15 C14.4 15 16.4 16.2 17.8 18.6");
        ICONS.put("acct_f", "F O12 12 10 | C O12 9.3 3.4 | C M5.8 18.3 C7.3 15.7 9.5 14.6 12 14.6 C14.5 14.6 16.7 15.7 18.2 18.3 C16.6 20 14.4 21 12 21 C9.6 21 7.4 20 5.8 18.3 Z");
        ICONS.put("search", "S O10.5 10.5 6.5 | S M15.3 15.3 L20.5 20.5");
        ICONS.put("back", "S M20 12 H4.5 M11 5.5 L4.5 12 L11 18.5");
        ICONS.put("more", "F O12 5.5 1.7 | F O12 12 1.7 | F O12 18.5 1.7");
        ICONS.put("history", "S M4.5 12 C4.5 7.9 7.9 4.5 12 4.5 C16.1 4.5 19.5 7.9 19.5 12 C19.5 16.1 16.1 19.5 12 19.5 C9.6 19.5 7.5 18.4 6.1 16.6 | F M1.8 10.8 L4.5 14.2 L7.2 10.8 Z | S M12 8 V12 L15 14");
        ICONS.put("wl", "S O12 12 8.5 | S M12 7.5 V12 L15.2 15.2");
        ICONS.put("like", "S M7 10.5 V20 H3.5 V10.5 Z | S M7 10.5 L11 3.5 C12.4 3.5 13.3 4.6 13 6 L12.3 9.5 H18.5 C19.6 9.5 20.4 10.5 20.1 11.6 L18.4 18.6 C18.2 19.4 17.5 20 16.7 20 H7");
        ICONS.put("download", "S M12 4 V15 M7.5 10.5 L12 15 L16.5 10.5 | S M5 19.5 H19");
        ICONS.put("logout", "S M9 4.5 H4.5 V19.5 H9 | S M15 8 L19 12 L15 16 M19 12 H9");
        ICONS.put("share", "S M14 5 L21 12 L14 19 V15 C9 15 5.5 16.5 3 20 C4 15 7 10.5 14 9.5 Z");
        ICONS.put("pl_add", "S M4 6 H15 M4 11 H15 M4 16 H11 M18 13 V21 M14 17 H22");
        ICONS.put("close", "S M6 6 L18 18 M18 6 L6 18");
        ICONS.put("channel", "S R3.5 5.5 20.5 18.5 2 | F M10 9 L15 12 L10 15 Z");
        ICONS.put("check_on", "F R3 3 21 21 2.5 | C M6.5 12.5 L10 16 L17.5 8.5 L16.4 7.4 L10 13.8 L7.6 11.4 Z");
        ICONS.put("check_off", "S R4 4 20 20 2");
        ICONS.put("arrow_ul", "S M7 17 L17 7 M9 7 H17 V15");
    }

    static final Map<String, Object[]> PARSED = new HashMap<String, Object[]>();

    /** Parsed parts: {char type, Path} pairs. */
    static synchronized Object[] parts(String name) {
        Object[] r = PARSED.get(name);
        if (r != null) return r;
        String d = ICONS.get(name);
        if (d == null) return new Object[0];
        String[] ps = d.split("\\|");
        r = new Object[ps.length * 2];
        for (int i = 0; i < ps.length; i++) {
            String s = ps[i].trim();
            r[i * 2] = Character.valueOf(s.charAt(0));
            r[i * 2 + 1] = parse(s.substring(1));
        }
        PARSED.put(name, r);
        return r;
    }

    static Path parse(String d) {
        Path p = new Path();
        p.setFillType(Path.FillType.EVEN_ODD);
        String[] tk = d.replaceAll("([A-Za-z])", " $1 ").trim().split("[\\s,]+");   // "M3.5" -> "M", "3.5"
        int i = 0;
        float x = 0, y = 0, rot = 0, rcx = 0, rcy = 0;
        android.graphics.Matrix m = null;
        Path cur = new Path();
        while (i < tk.length) {
            String c = tk[i++];
            if (c.length() == 0) continue;
            char k = c.charAt(0);
            try {
                switch (k) {
                    case 'M': x = fl(tk[i++]); y = fl(tk[i++]); cur.moveTo(x, y); break;
                    case 'L': x = fl(tk[i++]); y = fl(tk[i++]); cur.lineTo(x, y); break;
                    case 'H': x = fl(tk[i++]); cur.lineTo(x, y); break;
                    case 'V': y = fl(tk[i++]); cur.lineTo(x, y); break;
                    case 'C': { float a = fl(tk[i++]), b = fl(tk[i++]), cc = fl(tk[i++]), dd = fl(tk[i++]); x = fl(tk[i++]); y = fl(tk[i++]); cur.cubicTo(a, b, cc, dd, x, y); break; }
                    case 'Z': cur.close(); break;
                    case 'O': { float cx = fl(tk[i++]), cy = fl(tk[i++]), rr = fl(tk[i++]); cur.addCircle(cx, cy, rr, Path.Direction.CW); break; }
                    case 'R': { float l = fl(tk[i++]), tt = fl(tk[i++]), rr = fl(tk[i++]), bb = fl(tk[i++]), rad = fl(tk[i++]); cur.addRoundRect(new RectF(l, tt, rr, bb), rad, rad, Path.Direction.CW); break; }
                    case 'G': {
                        // flush shapes so far untransformed, then rotate the rest
                        if (m != null) cur.transform(m);
                        p.addPath(cur); cur = new Path();
                        rot = fl(tk[i++]); rcx = fl(tk[i++]); rcy = fl(tk[i++]);
                        m = new android.graphics.Matrix(); m.setRotate(rot, rcx, rcy);
                        break;
                    }
                    default: break;
                }
            } catch (Throwable t) { break; }
        }
        if (m != null) cur.transform(m);
        p.addPath(cur);
        return p;
    }

    static float fl(String s) { return Float.parseFloat(s); }

    /** Icon view drawing a DSL icon in a colour. */
    static final class Ic extends View {
        String name; int color;
        final Paint pf = new Paint(Paint.ANTI_ALIAS_FLAG), ps = new Paint(Paint.ANTI_ALIAS_FLAG), pc = new Paint(Paint.ANTI_ALIAS_FLAG);
        float pad = 0f;   // fraction of the size
        Ic(Context c, String name, int color) {
            super(c);
            this.name = name; this.color = color;
            pf.setStyle(Paint.Style.FILL);
            ps.setStyle(Paint.Style.STROKE); ps.setStrokeWidth(1.7f); ps.setStrokeCap(Paint.Cap.ROUND); ps.setStrokeJoin(Paint.Join.ROUND);
            pc.setStyle(Paint.Style.FILL); pc.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR));
            layer();
        }
        /** Offscreen layer only for icons that punch holes (C parts), so list rows stay cheap. */
        void layer() {
            boolean clear = false;
            Object[] pr = parts(name);
            for (int i = 0; i < pr.length; i += 2) if (((Character) pr[i]) == 'C') clear = true;
            int want = clear ? View.LAYER_TYPE_HARDWARE : View.LAYER_TYPE_NONE;
            if (getLayerType() != want) setLayerType(want, null);
        }
        void set(String n, int col) { name = n; color = col; layer(); invalidate(); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            float s = Math.min(w, h) * (1f - 2 * pad);
            if (s <= 0) return;
            Object[] pr = parts(name);
            int sv = cv.save();
            cv.translate((w - s) / 2f, (h - s) / 2f);
            cv.scale(s / 24f, s / 24f);
            pf.setColor(color); ps.setColor(color);
            for (int i = 0; i + 1 < pr.length; i += 2) {
                char k = (Character) pr[i];
                Path pa = (Path) pr[i + 1];
                if (k == 'F') cv.drawPath(pa, pf);
                else if (k == 'S') cv.drawPath(pa, ps);
                else if (k == 'C') cv.drawPath(pa, pc);
            }
            cv.restoreToCount(sv);
        }
    }

    static Ic icon(Context c, String name, int color) { return new Ic(c, name, color); }

    /** Old YouTube wordmark: red rounded "play" box + "YouTube" in bold. */
    static final class Logo extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path tri = new Path(); final RectF r = new RectF();
        int textCol;
        Logo(Context c, int textCol) {
            super(c);
            this.textCol = textCol;
            tp.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            tp.setLetterSpacing(-0.04f);
        }
        @Override protected void onDraw(Canvas cv) {
            float h = getHeight();
            float bh = h * 0.62f, bw = bh * 1.42f, top = (h - bh) / 2f;
            r.set(0, top, bw, top + bh);
            p.setColor(RED);
            cv.drawRoundRect(r, bh * 0.24f, bh * 0.24f, p);
            tri.reset();
            float cx = bw / 2f, cy = h / 2f, ts = bh * 0.36f;
            tri.moveTo(cx - ts * 0.42f, cy - ts * 0.5f); tri.lineTo(cx + ts * 0.58f, cy); tri.lineTo(cx - ts * 0.42f, cy + ts * 0.5f); tri.close();
            p.setColor(0xFFFFFFFF);
            cv.drawPath(tri, p);
            tp.setColor(textCol);
            tp.setTextSize(bh * 1.02f);
            Paint.FontMetrics fm = tp.getFontMetrics();
            cv.drawText("YouTube", bw + bh * 0.12f, cy - (fm.ascent + fm.descent) / 2f, tp);
        }
        @Override protected void onMeasure(int ws, int hs) {
            int h = MeasureSpec.getSize(hs);
            float bh = h * 0.62f;
            tp.setTextSize(bh * 1.02f);
            int w = (int) (bh * 1.42f + bh * 0.12f + tp.measureText("YouTube") + 2);
            setMeasuredDimension(w, h);
        }
    }

    /** Duration / LIVE badge text for a thumbnail. */
    static TextView badge(Context c) {
        TextView b = tv(c, "", 12f, 0xFFFFFFFF, true);
        b.setPadding(dp(c, 4), dp(c, 2), dp(c, 4), dp(c, 2));
        b.setGravity(Gravity.CENTER);
        return b;
    }

    static void setBadge(TextView b, Nv140Yt.Video v) {
        Context c = b.getContext();
        if (v.live) { b.setText(t("yt140_live")); b.setBackground(round(RED_BTN, dp(c, 2))); b.setVisibility(View.VISIBLE); }
        else if (v.upcoming) { b.setText(t("yt140_upcoming")); b.setBackground(round(0xCC000000, dp(c, 2))); b.setVisibility(View.VISIBLE); }
        else if (v.duration != null && v.duration.length() > 0) { b.setText(v.duration); b.setBackground(round(0xCC000000, dp(c, 2))); b.setVisibility(View.VISIBLE); }
        else b.setVisibility(View.GONE);
    }

    /** "channel · views · published" */
    static String meta(Nv140Yt.Video v, boolean withChannel) {
        StringBuilder sb = new StringBuilder();
        if (withChannel && v.channel != null && v.channel.length() > 0) sb.append(v.channel);
        if (v.views != null && v.views.length() > 0) { if (sb.length() > 0) sb.append(" \u00B7 "); sb.append(v.views); }
        if (v.published != null && v.published.length() > 0) { if (sb.length() > 0) sb.append(" \u00B7 "); sb.append(v.published); }
        return sb.toString();
    }

    static Activity act(Context c) { try { return Nv112.act(c); } catch (Throwable t) { return null; } }
}
