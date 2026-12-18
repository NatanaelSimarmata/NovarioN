package com.novarion.app.nv;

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
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.TextView;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/** 1.03 vc40 worker "player": small UI kit for the watch page / Shorts (own copy: no dependency on other workers' files). */
final class Nv140PlKit {
    private Nv140PlKit() {}
    static final String TAG = "Nv140Pl";

    static {
        try {
            Nv105T.p("pl140_like", "Like", "Suka", "J'aime", "Tetszik", "高評価", "讚好");
            Nv105T.p("pl140_dislike", "Dislike", "Tidak suka", "Je n'aime pas", "Nem tetszik", "低評価", "不喜歡");
            Nv105T.p("pl140_share", "Share", "Bagikan", "Partager", "Megosztás", "共有", "分享");
            Nv105T.p("pl140_dl", "Download", "Download", "Télécharger", "Letöltés", "オフライン", "下載");
            Nv105T.p("pl140_save", "Save", "Simpan", "Enregistrer", "Mentés", "保存", "儲存");
            Nv105T.p("pl140_sub", "SUBSCRIBE", "SUBSCRIBE", "S'ABONNER", "FELIRATKOZÁS", "チャンネル登録", "訂閱");
            Nv105T.p("pl140_subbed", "SUBSCRIBED", "SUBSCRIBED", "ABONNÉ", "FELIRATKOZVA", "登録済み", "已訂閱");
            Nv105T.p("pl140_comments", "Comments", "Komentar", "Commentaires", "Hozzászólások", "コメント", "留言");
            Nv105T.p("pl140_add_comment", "Add a public comment...", "Tambahkan komentar publik...", "Ajouter un commentaire public...", "Nyilvános hozzászólás...", "公開コメントを入力...", "新增公開留言...");
            Nv105T.p("pl140_reply", "Reply", "Balas", "Répondre", "Válasz", "返信", "回覆");
            Nv105T.p("pl140_replies", "%d replies", "%d balasan", "%d réponses", "%d válasz", "%d 件の返信", "%d 個回覆");
            Nv105T.p("pl140_send", "Send", "Kirim", "Envoyer", "Küldés", "送信", "傳送");
            Nv105T.p("pl140_more", "Show more", "Tampilkan lainnya", "Plus", "Továbbiak", "もっと見る", "顯示更多");
            Nv105T.p("pl140_less", "Show less", "Tampilkan lebih sedikit", "Moins", "Kevesebb", "一部を表示", "顯示較少");
            Nv105T.p("pl140_quality", "Quality", "Kualitas", "Qualité", "Minőség", "画質", "畫質");
            Nv105T.p("pl140_auto", "Auto", "Otomatis", "Auto", "Automatikus", "自動", "自動");
            Nv105T.p("pl140_wl", "Watch later", "Tonton nanti", "À regarder plus tard", "Megnézendő", "後で見る", "稍後觀看");
            Nv105T.p("pl140_save_to", "Save video to...", "Simpan video ke...", "Enregistrer dans...", "Videó mentése ide...", "動画の保存先...", "將影片儲存至...");
            Nv105T.p("pl140_new_pl", "Create new playlist", "Buat playlist baru", "Nouvelle playlist", "Új lejátszási lista", "新しいプレイリストを作成", "建立新播放清單");
            Nv105T.p("pl140_pl_name", "Playlist name", "Nama playlist", "Nom de la playlist", "Lista neve", "プレイリスト名", "播放清單名稱");
            Nv105T.p("pl140_create", "Create", "Buat", "Créer", "Létrehozás", "作成", "建立");
            Nv105T.p("pl140_done", "Done", "Selesai", "OK", "Kész", "完了", "完成");
            Nv105T.p("pl140_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
            Nv105T.p("pl140_live", "LIVE", "LIVE", "EN DIRECT", "ÉLŐ", "ライブ", "直播");
            Nv105T.p("pl140_chat", "Live chat", "Live chat", "Chat en direct", "Élő chat", "ライブチャット", "即時通訊");
            Nv105T.p("pl140_chat_hint", "Say something...", "Ucapkan sesuatu...", "Dites quelque chose...", "Írj valamit...", "メッセージを入力...", "講啲嘢...");
            Nv105T.p("pl140_chat_off", "Chat can't be sent", "Chat tidak bisa dikirim", "Impossible d'envoyer", "Nem küldhető", "チャットを送信できません", "無法傳送");
            Nv105T.p("pl140_up_next", "Up next", "Berikutnya", "À suivre", "Következő", "次の動画", "下一部");
            Nv105T.p("pl140_err", "Couldn't load", "Gagal memuat", "Échec du chargement", "Nem sikerült betölteni", "読み込めませんでした", "載入失敗");
            Nv105T.p("pl140_retry", "Try again", "Coba lagi", "Réessayer", "Újra", "再試行", "再試一次");
            Nv105T.p("pl140_notyet", "Not available yet", "Belum tersedia", "Pas encore disponible", "Még nem érhető el", "まだ利用できません", "暫未提供");
            Nv105T.p("pl140_no_comments", "Comments are turned off", "Komentar dinonaktifkan", "Commentaires désactivés", "A hozzászólások ki vannak kapcsolva", "コメントはオフです", "留言已關閉");
            Nv105T.p("pl140_copied", "Link copied", "Link disalin", "Lien copié", "Link másolva", "リンクをコピーしました", "已複製連結");
            Nv105T.p("pl140_saved", "Saved to %s", "Disimpan ke %s", "Enregistré dans %s", "Mentve ide: %s", "%s に保存しました", "已儲存至 %s");
            Nv105T.p("pl140_removed", "Removed from %s", "Dihapus dari %s", "Retiré de %s", "Eltávolítva innen: %s", "%s から削除しました", "已從 %s 移除");
            Nv105T.p("pl140_offline", "Offline video", "Video offline", "Vidéo hors ligne", "Offline videó", "オフライン動画", "離線影片");
            // ---- vc41 worker "watch"
            Nv105T.p("wt141_more", "More", "Selengkapnya", "Plus", "Továbbiak", "もっと見る", "更多");
            Nv105T.p("wt141_desc", "Description", "Deskripsi", "Description", "Leírás", "概要", "說明");
            Nv105T.p("wt141_views", "Views", "Penayangan", "Vues", "Megtekintés", "回視聴", "觀看次數");
            Nv105T.p("wt141_likes", "Likes", "Suka", "J'aime", "Tetszik", "高評価", "讚好");
            Nv105T.p("wt141_no_meta", "Description not saved yet. Open this video once while online.", "Deskripsi belum tersimpan. Buka video ini sekali saat online.", "Description pas encore enregistrée. Ouvrez cette vidéo une fois en ligne.", "A leírás még nincs mentve. Nyisd meg egyszer online.", "概要はまだ保存されていません。オンライン時に一度開いてください。", "說明尚未儲存。請在連線時開啟一次。");
            Nv105T.p("wt141_sub", "Subscribe", "Subscribe", "S'abonner", "Feliratkozás", "登録", "訂閱");
            Nv105T.p("wt141_join", "Join", "Gabung", "Rejoindre", "Csatlakozás", "メンバーになる", "加入");
            Nv105T.p("wt141_comment_hint", "Comment...", "Komentar...", "Commenter...", "Hozzászólás...", "コメント...", "留言...");
            Nv105T.p("wt141_cc", "Subtitles", "Subtitel", "Sous-titres", "Feliratok", "字幕", "字幕");
            Nv105T.p("wt141_cc_off", "Off", "Nonaktif", "Désactivés", "Ki", "オフ", "關閉");
            Nv105T.p("wt141_cc_err", "Subtitles couldn't be loaded", "Subtitel gagal dimuat", "Échec des sous-titres", "A felirat nem tölthető be", "字幕を読み込めません", "字幕載入失敗");
            Nv105T.p("wt141_watching", "watching", "sedang menonton", "spectateurs", "néző", "人が視聴中", "人正在觀看");
            Nv105T.p("wt141_likes_n", "likes", "suka", "j'aime", "tetszik", "高評価", "讚好");
            Nv105T.p("wt141_offline_ch", "Saved channel info", "Info channel tersimpan", "Chaîne", "Csatorna", "チャンネル", "頻道");
            Nv105T.p("pl140_shorts_empty", "No Shorts right now", "Belum ada Shorts", "Aucun Short", "Nincs Shorts", "ショートはありません", "暫時冇 Shorts");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }

    static final int RED = 0xFFFF0000, RED_BTN = 0xFFCC0000;

    static final class Pal {
        boolean dark; int bg, text, text2, line, chip, press, sheet, greyBtn, greyBtnText, ph;
        static Pal of(Context c) {
            // r9-set: same effective NovarioN theme as Music (not system night mode)
            Pal p = new Pal();
            boolean sys = false;
            try { sys = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES; } catch (Throwable ignored) {}
            int[] y = Nv160Set.ytPalette(sys);
            p.dark = y[Nv160SetPure.Y_DARK] != 0;
            p.bg = y[Nv160SetPure.Y_BG]; p.text = y[Nv160SetPure.Y_TEXT]; p.text2 = y[Nv160SetPure.Y_TEXT2];
            p.line = y[Nv160SetPure.Y_LINE]; p.chip = y[Nv160SetPure.Y_CHIP]; p.press = y[Nv160SetPure.Y_PRESS];
            p.sheet = y[Nv160SetPure.Y_SHEET]; p.greyBtn = y[Nv160SetPure.Y_GREY];
            p.greyBtnText = y[Nv160SetPure.Y_GREY_TEXT]; p.ph = y[Nv160SetPure.Y_PH];
            return p;
        }
    }

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static TextView tv(Context c, String s, float sp, int col, boolean bold) {
        TextView v = new TextView(c);
        v.setText(s == null ? "" : s);
        v.setTextSize(sp); v.setTextColor(col); v.setIncludeFontPadding(false);
        if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return v;
    }
    static TextView lines(TextView v, int n) { v.setMaxLines(n); v.setEllipsize(TextUtils.TruncateAt.END); return v; }

    static void press(View v, int pressCol, int solid, float r) {
        GradientDrawable content = null;
        if (solid != 0) { content = new Nv225Gd(); content.setColor(solid); content.setCornerRadius(r); }
        GradientDrawable mask = new Nv225Gd(); mask.setColor(0xFFFFFFFF); mask.setCornerRadius(Math.max(1, r));
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(pressCol), content, mask));
        v.setClickable(true);
    }
    static GradientDrawable round(int col, float r) { GradientDrawable g = new Nv225Gd(); g.setColor(col); g.setCornerRadius(r); return g; }

    // ------------------------------------------------------------------ background
    static final ExecutorService EX = Executors.newFixedThreadPool(3, new ThreadFactory() {
        int n;
        public synchronized Thread newThread(Runnable r) { Thread t = new Thread(r, "nv140pl-" + (++n)); t.setDaemon(true); return t; }
    });
    interface Job<T> { T run(); }
    interface Done<T> { void on(T v); }
    static <T> void bg(final Job<T> job, final Done<T> done) {
        try {
            EX.execute(new Runnable() { public void run() {
                T v = null;
                try { v = job.run(); } catch (Throwable t) { Log.w(TAG, "bg", t); }
                final T r = v;
                NvUtil.MAIN.post(new Runnable() { public void run() { try { if (done != null) done.on(r); } catch (Throwable t) { Log.w(TAG, "done", t); } } });
            }});
        } catch (Throwable t) { Log.w(TAG, "bg submit", t); }
    }
    static void toast(String s) { try { NvUtil.toast(s); } catch (Throwable ignored) {} }
    static String errText(Nv140Yt.Res<?> r) {
        if (r == null) return t("pl140_err");
        if ("todo".equals(r.code)) return t("pl140_notyet");
        return r.err != null && r.err.length() > 0 ? r.err : t("pl140_err");
    }

    // ------------------------------------------------------------------ images
    static void img(ImageView iv, String url, int px) {
        try {
            if (url == null || url.length() == 0) { iv.setImageDrawable(null); return; }
            if (url.startsWith("//")) url = "https:" + url;
            NvUtil.image(iv, url, px);
        } catch (Throwable t) { Log.w(TAG, "img", t); }
    }
    static final ViewOutlineProvider OVAL = new ViewOutlineProvider() {
        @Override public void getOutline(View v, Outline o) { o.setOval(0, 0, v.getWidth(), v.getHeight()); }
    };
    static ImageView circle(Context c, int ph) {
        ImageView iv = new ImageView(c);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setOutlineProvider(OVAL); iv.setClipToOutline(true);
        iv.setBackground(round(ph, 999));
        return iv;
    }
    static String thumb(String id) { return id == null ? null : "https://i.ytimg.com/vi/" + id + "/hqdefault.jpg"; }

    // ------------------------------------------------------------------ vector icons (24x24 grid, drawn; no emoji)
    static final class Ic extends View {
        String name; int color; boolean filled; final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Ic(Context c, String name, int color) { super(c); this.name = name; this.color = color; }
        void set(String n, int col) { name = n; color = col; invalidate(); }
        @Override protected void onDraw(Canvas cv) {
            float s = Math.min(getWidth(), getHeight()) / 24f;
            cv.save();
            cv.translate((getWidth() - 24 * s) / 2f, (getHeight() - 24 * s) / 2f);
            cv.scale(s, s);
            p.setColor(color); p.setStrokeWidth(2f); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
            Nv140PlKit.draw(cv, name, p);
            cv.restore();
        }
    }
    static Ic icon(Context c, String n, int col) { return new Ic(c, n, col); }

    static void draw(Canvas c, String n, Paint p) {
        Path h = new Path();
        p.setStyle(Paint.Style.STROKE);
        if ("play".equals(n)) { p.setStyle(Paint.Style.FILL); h.moveTo(8, 5); h.lineTo(19, 12); h.lineTo(8, 19); h.close(); c.drawPath(h, p); }
        else if ("pause".equals(n)) { p.setStyle(Paint.Style.FILL); c.drawRect(6, 5, 10, 19, p); c.drawRect(14, 5, 18, 19, p); }
        else if ("replay".equals(n)) { c.drawArc(new RectF(4, 4, 20, 20), -60, 300, false, p); h.moveTo(17, 2.5f); h.lineTo(18.2f, 6.2f); h.lineTo(14.5f, 7); c.drawPath(h, p); }
        else if ("like".equals(n) || "liked".equals(n)) {
            if ("liked".equals(n)) p.setStyle(Paint.Style.FILL);
            h.moveTo(3, 10); h.lineTo(7, 10); h.lineTo(7, 21); h.lineTo(3, 21); h.close();
            h.moveTo(7, 10); h.lineTo(11, 3); h.quadTo(14, 3, 13.5f, 6.5f); h.lineTo(13, 9); h.lineTo(19.5f, 9); h.quadTo(21.5f, 9.5f, 21, 12); h.lineTo(19, 19.5f); h.quadTo(18.5f, 21, 17, 21); h.lineTo(7, 21);
            c.drawPath(h, p);
        }
        else if ("dislike".equals(n) || "disliked".equals(n)) {
            c.save(); c.rotate(180, 12, 12);
            draw(c, "disliked".equals(n) ? "liked" : "like", p);
            c.restore();
        }
        else if ("share".equals(n)) { h.moveTo(14, 5); h.lineTo(21, 11); h.lineTo(14, 17); h.moveTo(21, 11); h.lineTo(11, 11); h.quadTo(4, 11, 3, 19); c.drawPath(h, p); }
        else if ("download".equals(n)) { h.moveTo(12, 3); h.lineTo(12, 15); h.moveTo(7, 10); h.lineTo(12, 15); h.lineTo(17, 10); h.moveTo(5, 20); h.lineTo(19, 20); c.drawPath(h, p); }
        else if ("save".equals(n)) { h.moveTo(3, 6); h.lineTo(15, 6); h.moveTo(3, 11); h.lineTo(15, 11); h.moveTo(3, 16); h.lineTo(10, 16); h.moveTo(18, 13); h.lineTo(18, 21); h.moveTo(14, 17); h.lineTo(22, 17); c.drawPath(h, p); }
        else if ("comment".equals(n)) { h.moveTo(4, 4); h.lineTo(20, 4); h.lineTo(20, 16); h.lineTo(9, 16); h.lineTo(4, 20); h.close(); c.drawPath(h, p); }
        else if ("back".equals(n)) { h.moveTo(20, 12); h.lineTo(4, 12); h.moveTo(10, 6); h.lineTo(4, 12); h.lineTo(10, 18); c.drawPath(h, p); }
        else if ("close".equals(n)) { h.moveTo(5, 5); h.lineTo(19, 19); h.moveTo(19, 5); h.lineTo(5, 19); c.drawPath(h, p); }
        else if ("fullscreen".equals(n)) { h.moveTo(4, 9); h.lineTo(4, 4); h.lineTo(9, 4); h.moveTo(15, 4); h.lineTo(20, 4); h.lineTo(20, 9); h.moveTo(20, 15); h.lineTo(20, 20); h.lineTo(15, 20); h.moveTo(9, 20); h.lineTo(4, 20); h.lineTo(4, 15); c.drawPath(h, p); }
        else if ("fullscreen_exit".equals(n)) { h.moveTo(9, 4); h.lineTo(9, 9); h.lineTo(4, 9); h.moveTo(15, 4); h.lineTo(15, 9); h.lineTo(20, 9); h.moveTo(20, 15); h.lineTo(15, 15); h.lineTo(15, 20); h.moveTo(4, 15); h.lineTo(9, 15); h.lineTo(9, 20); c.drawPath(h, p); }
        else if ("gear".equals(n)) { c.drawCircle(12, 12, 3.2f, p); for (int i = 0; i < 8; i++) { double a = Math.PI * i / 4; c.drawLine(12 + (float) (Math.cos(a) * 6), 12 + (float) (Math.sin(a) * 6), 12 + (float) (Math.cos(a) * 9), 12 + (float) (Math.sin(a) * 9), p); } c.drawCircle(12, 12, 6.5f, p); }
        else if ("check".equals(n)) { h.moveTo(5, 12.5f); h.lineTo(10, 17.5f); h.lineTo(19, 7); c.drawPath(h, p); }
        else if ("box".equals(n)) { c.drawRoundRect(new RectF(4, 4, 20, 20), 2, 2, p); }
        else if ("boxon".equals(n)) { p.setStyle(Paint.Style.FILL); c.drawRoundRect(new RectF(4, 4, 20, 20), 2, 2, p); p.setStyle(Paint.Style.STROKE); p.setColor(0xFFFFFFFF); h.moveTo(7.5f, 12.5f); h.lineTo(10.5f, 15.5f); h.lineTo(16.5f, 9); c.drawPath(h, p); }
        else if ("plus".equals(n)) { h.moveTo(12, 5); h.lineTo(12, 19); h.moveTo(5, 12); h.lineTo(19, 12); c.drawPath(h, p); }
        else if ("down".equals(n)) { h.moveTo(6, 9); h.lineTo(12, 15); h.lineTo(18, 9); c.drawPath(h, p); }
        else if ("send".equals(n)) { p.setStyle(Paint.Style.FILL); h.moveTo(3, 20); h.lineTo(21, 12); h.lineTo(3, 4); h.lineTo(3, 10); h.lineTo(15, 12); h.lineTo(3, 14); h.close(); c.drawPath(h, p); }
        else if ("cc".equals(n) || "cc_on".equals(n)) {
            if ("cc_on".equals(n)) { p.setStyle(Paint.Style.FILL); c.drawRoundRect(new RectF(3, 5, 21, 19), 2.5f, 2.5f, p); p.setStyle(Paint.Style.STROKE); p.setColor(0xFF000000); }
            else c.drawRoundRect(new RectF(3, 5, 21, 19), 2.5f, 2.5f, p);
            c.drawArc(new RectF(6, 9.5f, 11, 14.5f), 45, 270, false, p); c.drawArc(new RectF(13, 9.5f, 18, 14.5f), 45, 270, false, p);
        }
        else if ("bell".equals(n)) { h.moveTo(6, 17); h.lineTo(6, 11); h.quadTo(6, 5, 12, 5); h.quadTo(18, 5, 18, 11); h.lineTo(18, 17); h.close(); h.moveTo(4, 17); h.lineTo(20, 17); c.drawPath(h, p); c.drawLine(10, 20, 14, 20, p); }
        else if ("shorts_logo".equals(n)) {
            p.setStyle(Paint.Style.FILL);
            c.save(); c.rotate(-30, 12, 12); c.drawRoundRect(new RectF(6.5f, 2, 17.5f, 22), 5.5f, 5.5f, p); c.restore();
            p.setColor(0xFFFFFFFF); h.moveTo(10, 8.8f); h.lineTo(15.2f, 12); h.lineTo(10, 15.2f); h.close(); c.drawPath(h, p);
        }
        else if ("lock".equals(n)) { c.drawRoundRect(new RectF(5, 11, 19, 20), 2, 2, p); h.moveTo(8, 11); h.lineTo(8, 8); h.quadTo(8, 4, 12, 4); h.quadTo(16, 4, 16, 8); h.lineTo(16, 11); c.drawPath(h, p); }
    }

    static String time(long ms) {
        if (ms < 0) ms = 0;
        long s = ms / 1000, h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        return h > 0 ? String.format(java.util.Locale.US, "%d:%02d:%02d", h, m, sec) : String.format(java.util.Locale.US, "%d:%02d", m, sec);
    }
}
