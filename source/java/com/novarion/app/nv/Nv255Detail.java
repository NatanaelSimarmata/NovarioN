package com.novarion.app.nv;

import android.content.Context;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.metrolist.music.models.MediaMetadata;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 255: statistik asli di "Lihat detail lagu" (Nova 2026-12-16 15:08) —
 * subscriber artis/channel, like, dislike, share (+ views/tanggal/komentar
 * bila ada di respons yang sama). Sumber: jalur InnerTube existing
 * Nv140YtApi.details (youtubei/v1/next, WEB, cookie pengguna bila ada);
 * subscriber cadangan dari Nv140YtApi.channel (browse) bila /next tidak
 * membawanya (mis. channel "- Topic"). Jumlah dislike publik disembunyikan
 * YouTube dan jumlah share tidak dipublikasikan: keduanya tampil jujur
 * "tidak tersedia", tidak pernah dikarang. Dipakai 3 permukaan detail:
 * menu lagu (Nv120Song), sheet player (Nv119Menu), panel DI (Nv154DiFx).
 */
public final class Nv255Detail {
    private Nv255Detail() {}

    static final String TAG = "Nv255Detail";
    static final Map<String, Nv255DetailPure.Stats> CACHE = new ConcurrentHashMap<String, Nv255DetailPure.Stats>();

    static {
        Nv105T.p("dt255_subs", "Artist/channel subscribers", "Subscriber artis/channel", "Abonnés de l'artiste/chaîne", "Előadó/csatorna feliratkozói", "アーティスト/チャンネル登録者数", "藝人/頻道訂閱者");
        Nv105T.p("dt255_like", "Likes", "Like", "Mentions J'aime", "Kedvelések", "高評価数", "喜歡數");
        Nv105T.p("dt255_dislike", "Dislikes", "Dislike", "Mentions Je n'aime pas", "Nem kedvelések", "低評価数", "不喜歡數");
        Nv105T.p("dt255_share", "Shares", "Share", "Partages", "Megosztások", "共有数", "分享數");
        Nv105T.p("dt255_views", "Views", "Ditonton", "Vues", "Megtekintések", "再生回数", "觀看次數");
        Nv105T.p("dt255_date", "Release date", "Tanggal rilis", "Date de sortie", "Megjelenés dátuma", "公開日", "發布日期");
        Nv105T.p("dt255_comments", "Comments", "Komentar", "Commentaires", "Hozzászólások", "コメント数", "留言數");
        Nv105T.p("dt255_loading", "Loading YouTube stats…", "Memuat statistik YouTube…", "Chargement des stats YouTube…", "YouTube-statisztikák betöltése…", "YouTube 統計を読み込み中…", "正在載入 YouTube 統計…");
        Nv105T.p("dt255_na", "Not available", "Tidak tersedia", "Non disponible", "Nem elérhető", "利用できません", "無法取得");
        Nv105T.p("dt255_na_fail", "Not available (couldn't load — check your connection)", "Tidak tersedia (gagal memuat — cek koneksi)", "Non disponible (échec du chargement — vérifiez la connexion)", "Nem elérhető (betöltés sikertelen — ellenőrizd a kapcsolatot)", "利用できません（読み込み失敗 — 接続を確認）", "無法取得（載入失敗 — 請檢查連線）");
        Nv105T.p("dt255_na_local", "Not available (not a YouTube song)", "Tidak tersedia (bukan lagu YouTube)", "Non disponible (pas un titre YouTube)", "Nem elérhető (nem YouTube-dal)", "利用できません（YouTube の曲ではありません）", "無法取得（不是 YouTube 歌曲）");
        Nv105T.p("dt255_dislike_na", "Not available — YouTube hides public dislike counts", "Tidak tersedia — YouTube menyembunyikan jumlah dislike publik", "Non disponible — YouTube masque les Je n'aime pas publics", "Nem elérhető — a YouTube elrejti a nyilvános nem kedveléseket", "利用できません — YouTube は低評価数を非公開にしています", "無法取得 — YouTube 隱藏公開的不喜歡數");
        Nv105T.p("dt255_share_na", "Not available — YouTube doesn't publish share counts", "Tidak tersedia — YouTube tidak mempublikasikan jumlah share", "Non disponible — YouTube ne publie pas les partages", "Nem elérhető — a YouTube nem teszi közzé a megosztások számát", "利用できません — YouTube は共有数を公開していません", "無法取得 — YouTube 不公開分享數");
    }

    static String t(String k) { return Nv105T.t(k); }

    /** Ambil statistik (blocking; panggil dari thread latar). Tidak pernah throw. */
    static Nv255DetailPure.Stats fetch(Context c, MediaMetadata md) {
        Nv255DetailPure.Stats s = new Nv255DetailPure.Stats();
        try {
            String id = md == null ? null : md.id;
            s.ytId = Nv255DetailPure.isYtId(id);
            String artistId = null;
            try {
                if (md != null) for (Object o : md.artists) {
                    MediaMetadata.Artist ar = (MediaMetadata.Artist) o;
                    if (Nv255DetailPure.isChannelId(ar.id)) { artistId = ar.id; break; }
                }
            } catch (Throwable ignored) {}
            if (!s.ytId && artistId == null) return s;
            Nv255DetailPure.Stats hit = s.ytId ? CACHE.get(id) : null;
            if (hit != null) return hit;
            String channelId = artistId;
            if (s.ytId) {
                try {
                    Nv140Yt.Res<Nv140Yt.Details> r = Nv140YtApi.details(c, id);
                    if (r != null && r.ok && r.v != null) {
                        s.loaded = true;
                        s.likes = Nv255DetailPure.clean(r.v.likes);
                        s.views = Nv255DetailPure.clean(r.v.viewsFull);
                        s.date = Nv255DetailPure.clean(r.v.dateText);
                        s.comments = Nv255DetailPure.clean(r.v.commentsCount);
                        if (r.v.channel != null) {
                            s.subs = Nv255DetailPure.clean(r.v.channel.subs);
                            if (Nv255DetailPure.isChannelId(r.v.channel.id)) channelId = r.v.channel.id;
                        }
                    }
                } catch (Throwable e) { Log.w(TAG, "details", e); }
            }
            // subscriber cadangan: browse channel artis (juga satu-satunya jalur bila id bukan video YT)
            if (s.subs == null && channelId != null) {
                try {
                    Nv140Yt.Res<Nv140Yt.Channel> r = Nv140YtApi.channel(c, channelId);
                    if (r != null && r.ok && r.v != null) s.subs = Nv255DetailPure.clean(r.v.subs);
                } catch (Throwable e) { Log.w(TAG, "channel", e); }
            }
            if (s.loaded && s.ytId) CACHE.put(id, s);
        } catch (Throwable e) { Log.w(TAG, "fetch", e); }
        return s;
    }

    /**
     * Tempel baris statistik ke box vertikal milik pemanggil, gaya label-di-atas
     * nilai sama seperti baris detail lain di permukaan itu. style: 0 = teks
     * Nv120 (menu lagu), 1 = teks Nv119Menu ber-outline (player/DI).
     * dividerCol 0 = tanpa garis pemisah.
     */
    static void attach(final Context c, final LinearLayout box, final MediaMetadata md,
                       final int style, final int labelCol, final int valueCol,
                       final float labelSp, final float valueSp, final boolean valueBold,
                       final int hPadDp, final int topPadDp, final int dividerCol) {
        try {
            TextView wait = tv(c, style, t("dt255_loading"), labelSp, labelCol, false);
            wait.setPadding(dp(c, style, hPadDp), dp(c, style, topPadDp), dp(c, style, hPadDp), dp(c, style, topPadDp));
            box.addView(wait);
            Nv114.SOC.execute(new Runnable() { public void run() {
                final Nv255DetailPure.Stats s = fetch(c, md);
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    try {
                        box.removeAllViews();
                        List<String[]> rows = Nv255DetailPure.rows(s);
                        for (int i = 0; i < rows.size(); i++) {
                            String[] r = rows.get(i);
                            if (dividerCol != 0 && i > 0) {
                                View d = new View(c);
                                d.setBackgroundColor(dividerCol);
                                LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, style, 1)));
                                ll.leftMargin = dp(c, style, hPadDp);
                                box.addView(d, ll);
                            }
                            LinearLayout col = new LinearLayout(c);
                            col.setOrientation(LinearLayout.VERTICAL);
                            col.setPadding(dp(c, style, hPadDp), dp(c, style, topPadDp), dp(c, style, hPadDp), dividerCol != 0 ? dp(c, style, topPadDp) : 0);
                            col.addView(tv(c, style, t(r[0]), labelSp, labelCol, false));
                            TextView v = tv(c, style, r[1] != null ? r[1] : t(r[2]), valueSp, valueCol, valueBold);
                            v.setTextIsSelectable(true);
                            col.addView(v);
                            box.addView(col);
                        }
                    } catch (Throwable e) { Log.w(TAG, "render", e); }
                }});
            }});
        } catch (Throwable e) { Log.w(TAG, "attach", e); }
    }

    private static TextView tv(Context c, int style, String s, float sp, int col, boolean bold) {
        return style == 1 ? Nv119Menu.tv(c, s, sp, col, bold) : Nv120.tv(c, s, sp, col, bold);
    }

    private static int dp(Context c, int style, float v) {
        return style == 1 ? Nv119Menu.dp(c, v) : Nv120.dp(c, v);
    }
}
