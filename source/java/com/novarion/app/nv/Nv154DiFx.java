package com.novarion.app.nv;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import androidx.media3.exoplayer.ExoPlayerImpl;
import androidx.media3.exoplayer.offline.Download;
import androidx.media3.exoplayer.offline.DownloadService;
import com.metrolist.music.MainActivity;
import com.metrolist.music.db.MusicDatabase;
import com.metrolist.music.db.entities.LyricsEntity;
import com.metrolist.music.db.entities.PlaylistEntity;
import com.metrolist.music.db.entities.PlaylistSongMap;
import com.metrolist.music.db.entities.Song;
import com.metrolist.music.db.entities.SongEntity;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.playback.DownloadUtil;
import com.metrolist.music.playback.MusicService;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.23 r3 items 4 + 7 (worker dif) — content of the Dynamic Island panel (Nv153DiFx) tabs Detail and Equalizer.
 *
 * Item 4 (r2 bug: giant empty cards, only icons). ROOT CAUSE: r2 built its rows with Nv119Menu.rowV(..., trailing = new
 * View(c), ...). rowV adds a non-Ico trailing view with r.addView(trailing) = default LinearLayout params WRAP_CONTENT;
 * a plain android.view.View measures WRAP_CONTENT (AT_MOST) as the WHOLE available size (View.getDefaultSize), so in
 * the horizontal row it is measured before the weight-1 text column and eats all remaining width; the title/value
 * TextViews get 0 px width, wrap one character per line (very tall row) and draw nothing. (Same latent bug in the
 * app's own sheet: its Volume row passes new View(a) and shows no "Volume" label — see notes.) Here every row is built
 * by row(), which gives trailing views explicit sizes, so labels and values always get their width.
 *
 * Detail = the player sheet's Detail tab (Nv119Menu.details), same rows, same order: Lihat detail lagu · Dengar Bersama ·
 * Mode ambient · A-B Loop | Volume | Tambahkan ke playlist · Salin tautan · (Lihat album) · perpustakaan · Unduh. Rows that
 * open an app screen in the sheet open a SUB-PANEL inside the overlay (song details, A-B loop, playlist picker); the
 * three that are full app screens (Dengar Bersama, Mode ambient, Lihat album) are shown disabled with "Hanya di
 * aplikasi". Never opens the app.
 *
 * Equalizer = the sheet's Equalizer tab (Nv119Menu.eq): "NovarioN Sound" card, purple bars (move gently while music
 * plays), subtitle, "Buka equalizer" → the full NovarioN equalizer page (Nv154DiFxEq) inside the panel.
 */
public final class Nv154DiFx {
    private Nv154DiFx() {}
    static final String TAG = "Nv154DiFx";

    static {
        Nv105T.p("dif154_app_only", "Only in the app", "Hanya di aplikasi", "Uniquement dans l'appli", "Csak az alkalmazásban", "アプリ内のみ", "僅限應用程式內");
        Nv105T.p("dif154_back", "Back", "Kembali", "Retour", "Vissza", "戻る", "返回");
        Nv105T.p("dif154_title", "Title", "Judul", "Titre", "Cím", "タイトル", "標題");
        Nv105T.p("dif154_artist", "Artist", "Artis", "Artiste", "Előadó", "アーティスト", "藝人");
        Nv105T.p("dif154_id", "Media ID", "ID media", "ID du média", "Média azonosító", "メディア ID", "媒體 ID");
        Nv105T.p("dif154_itag", "itag", "itag", "itag", "itag", "itag", "itag");
        Nv105T.p("dif154_mime", "MIME type", "Tipe MIME", "Type MIME", "MIME-típus", "MIME タイプ", "MIME 類型");
        Nv105T.p("dif154_codec", "Codecs", "Codec", "Codecs", "Kodekek", "コーデック", "編解碼器");
        Nv105T.p("dif154_bitrate", "Bitrate", "Bitrate", "Débit", "Bitráta", "ビットレート", "位元率");
        Nv105T.p("dif154_rate", "Sample rate", "Laju sampel", "Fréquence d'échantillonnage", "Mintavételi frekvencia", "サンプルレート", "取樣率");
        Nv105T.p("dif154_loud", "Loudness", "Kenyaringan", "Intensité sonore", "Hangosság", "ラウドネス", "響度");
        Nv105T.p("dif154_size", "File size", "Ukuran file", "Taille du fichier", "Fájlméret", "ファイルサイズ", "檔案大小");
        Nv105T.p("dif154_nofmt", "Stream details appear once the song has started playing", "Detail stream muncul setelah lagu mulai diputar",
                "Les détails du flux apparaissent une fois la lecture lancée", "A stream adatai a lejátszás elindulása után jelennek meg",
                "ストリームの詳細は再生が始まると表示されます", "歌曲開始播放後才會顯示串流詳細資料");
        Nv105T.p("dif154_loading", "Loading…", "Memuat…", "Chargement…", "Betöltés…", "読み込み中…", "載入中…");
        Nv105T.p("dif154_new_hint", "Named after the song, you can rename it in the app", "Diberi nama judul lagu, bisa diganti di aplikasi",
                "Porte le nom du titre, renommable dans l'appli", "A dal címét kapja, az alkalmazásban átnevezhető",
                "曲名で作成され、アプリで名前を変更できます", "以歌曲名稱命名，可在應用程式內重新命名");
        Nv105T.p("dif154_nopl", "No playlists yet", "Belum ada playlist", "Aucune playlist pour l'instant", "Még nincs lejátszási lista", "プレイリストはまだありません", "尚無播放清單");
        Nv105T.p("dif154_saved_as", "Saved as \"%1$s\"", "Disimpan sebagai \"%1$s\"", "Enregistré sous « %1$s »", "Mentve: „%1$s”", "「%1$s」として保存しました", "已儲存為「%1$s」");
    }

    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static final int CARD = Nv119Menu.CARD, LINE = Nv119Menu.CARD_LINE, TXT = Nv119Menu.TXT, SUB = Nv119Menu.SUB,
            ACC = Nv119Menu.ACC, ACC_HI = Nv119Menu.ACC_HI, PILL = Nv119Menu.PILL;

    /** Sync runnables of the open sub-panel (re-run every 500 ms by Nv153DiFx's tick; cleared on pop). */
    static final List<Runnable> SUBSYNC = new ArrayList<Runnable>();

    static GradientDrawable box(Context c, int col, float r, int stroke) {
        GradientDrawable g = new Nv225Gd();
        g.setColor(col); g.setCornerRadius(dp(c, r));
        if (stroke != 0) g.setStroke(Math.max(1, dp(c, 1)), stroke);
        return g;
    }

    // ================================================================== rows (fixed version of Nv119Menu.rowV)
    static final int TR_CHEV = 0, TR_NONE = 1;

    /**
     * Row: icon, title, optional subtitle, trailing (chevron / nothing / a given view such as a Switch or a value text).
     * Trailing views always get explicit LayoutParams; the text column (weight 1) is never starved.
     */
    static LinearLayout row(Context c, LinearLayout g, String icon, String title, String sub, View trailing, int tr, View.OnClickListener click) {
        if (g.getChildCount() > 0) {
            LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 1)));
            ll.leftMargin = dp(c, 60);
            View d = new View(c);
            d.setBackgroundColor(0x1FFFFFFF);
            g.addView(d, ll);
        }
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(c, 54));
        r.setPadding(dp(c, 14), dp(c, 7), dp(c, 12), dp(c, 7));
        Nv119Menu.Ico ic = new Nv119Menu.Ico(c, icon, TXT);
        ic.setBackground(box(c, 0x24FFFFFF, 12, 0));
        r.addView(ic, new LinearLayout.LayoutParams(dp(c, 36), dp(c, 36)));
        LinearLayout tx = new LinearLayout(c);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(dp(c, 14), 0, dp(c, 8), 0);
        TextView tt = Nv119Menu.tv(c, title, 15.5f, TXT, true);
        tt.setMaxLines(2);
        tt.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tx.addView(tt, new LinearLayout.LayoutParams(-1, -2));
        TextView st = null;
        if (sub != null) {
            st = Nv119Menu.tv(c, sub, 13, SUB, false);
            st.setMaxLines(2);
            st.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tx.addView(st, new LinearLayout.LayoutParams(-1, -2));
        }
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        if (trailing != null) r.addView(trailing, new LinearLayout.LayoutParams(-2, -2));
        else if (tr == TR_CHEV) r.addView(new Nv119Menu.Ico(c, "chev", SUB), new LinearLayout.LayoutParams(dp(c, 22), dp(c, 22)));
        if (click != null) {
            r.setOnClickListener(click);
            try { r.setForeground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, new ColorDrawable(0xFFFFFFFF))); } catch (Throwable ignored) {}
        }
        g.addView(r, new LinearLayout.LayoutParams(-1, -2));
        r.setTag(tt);
        if (st != null) tt.setTag(st);
        return r;
    }

    static void setTitle(LinearLayout r, String s) { try { ((TextView) r.getTag()).setText(s); } catch (Throwable ignored) {} }
    static void setSub(LinearLayout r, String s) { try { ((TextView) ((TextView) r.getTag()).getTag()).setText(s); } catch (Throwable ignored) {} }

    static void disable(LinearLayout r) {
        r.setEnabled(false);
        for (int i = 0; i < r.getChildCount(); i++) r.getChildAt(i).setAlpha(0.45f);
    }

    static LinearLayout card(Context c, LinearLayout body) { return Nv119Menu.card(c, body); }

    static void tint(SeekBar sb) {
        try {
            sb.setProgressTintList(ColorStateList.valueOf(ACC_HI));
            sb.setThumbTintList(ColorStateList.valueOf(0xFFFFFFFF));
            sb.setProgressBackgroundTintList(ColorStateList.valueOf(0xFF6A60A0));
        } catch (Throwable ignored) {}
    }

    static MusicDatabase db() {
        try { MusicService s = Nv119Menu.service(); return s == null ? null : s.database; } catch (Throwable t) { return null; }
    }

    // ================================================================== sub-panel frame
    /** A sub-panel page: "←  title" header + scrolling body. Returns {page, body}. */
    static View[] subPage(final Context c, String title) {
        LinearLayout page = new LinearLayout(c);
        page.setOrientation(LinearLayout.VERTICAL);
        LinearLayout head = new LinearLayout(c);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(0, dp(c, 2), 0, dp(c, 8));
        TextView back = Nv119Menu.tv(c, "\u2190", 22, TXT, true);
        back.setGravity(Gravity.CENTER);
        back.setBackground(box(c, 0x2EFFFFFF, 20, LINE));
        back.setContentDescription(t("dif154_back"));
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv153DiFx.pop(); } });
        head.addView(back, new LinearLayout.LayoutParams(dp(c, 40), dp(c, 40)));
        TextView tt = Nv119Menu.tv(c, title, 17, TXT, true);
        tt.setSingleLine(true);
        tt.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tt.setPadding(dp(c, 12), 0, 0, 0);
        head.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
        page.addView(head);
        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0, dp(c, 4), 0, dp(c, 6));
        sv.addView(body);
        page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        return new View[]{page, body};
    }

    // ================================================================== Detail tab
    public static void details(final Context c, LinearLayout body, final MediaMetadata md, final List<Runnable> sync) {
        if (md == null) { body.addView(Nv119Menu.tv(c, t("dic153_nosong"), 14, SUB, false)); return; }
        final boolean hasAlbum = md.album != null && md.album.id != null && md.album.id.length() > 0;
        for (String[] cardRows : Nv154DiFxPure.plan(hasAlbum)) {
            LinearLayout g = card(c, body);
            for (String key : cardRows) addRow(c, g, key, md, sync);
        }
    }

    static void addRow(final Context c, final LinearLayout g, String key, final MediaMetadata md, final List<Runnable> sync) {
        String off = t("dif154_app_only");
        if (Nv154DiFxPure.R_INFO.equals(key)) {
            row(c, g, "info", t("pm119_info"), null, null, TR_CHEV, new View.OnClickListener() { public void onClick(View v) { openInfo(c, md); } });
        } else if (Nv154DiFxPure.R_SHARE.equals(key)) {
            row(c, g, "share", Nv176Player.shareLabel(), null, null, TR_CHEV, new View.OnClickListener() { public void onClick(View v) { Nv176Player.shareToFriend(c, md); } });
        } else if (Nv154DiFxPure.R_LT.equals(key)) {
            disable(row(c, g, "people", t("pm119_lt"), off, null, TR_NONE, null));
        } else if (Nv154DiFxPure.R_AMB.equals(key)) {
            disable(row(c, g, "moon", t("pm119_amb"), off, null, TR_NONE, null));
        } else if (Nv154DiFxPure.R_AB.equals(key)) {
            String sub = abSub(md);
            final LinearLayout r = row(c, g, "repeat", t("ab149_t"), sub, null, TR_CHEV, new View.OnClickListener() { public void onClick(View v) { openAb(c); } });
            sync.add(new Runnable() { public void run() { setSub(r, abSub(md)); } });
        } else if (Nv154DiFxPure.R_VOL.equals(key)) {
            volRow(c, g, sync);
        } else if (Nv154DiFxPure.R_ADDPL.equals(key)) {
            row(c, g, "plus", t("pm119_addpl"), null, null, TR_CHEV, new View.OnClickListener() { public void onClick(View v) { openPlaylists(c, md); } });
        } else if (Nv154DiFxPure.R_COPY.equals(key)) {
            row(c, g, "link", t("pm119_copy"), null, null, TR_NONE, new View.OnClickListener() { public void onClick(View v) {
                try {
                    ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText(md.title, "https://music.youtube.com/watch?v=" + md.id));
                    NvUtil.toast(t("pm119_copied"));
                } catch (Throwable e) { Log.w(TAG, "copy", e); }
            }});
        } else if (Nv154DiFxPure.R_ALBUM.equals(key)) {
            String at = md.album != null && md.album.title != null ? md.album.title + " \u00b7 " + off : off;
            disable(row(c, g, "album", t("pm119_album"), at, null, TR_NONE, null));
        } else if (Nv154DiFxPure.R_LIB.equals(key)) {
            libRow(c, g, md);
        } else if (Nv154DiFxPure.R_DL.equals(key)) {
            dlRow(c, g, md);
        }
    }

    static String abSub(MediaMetadata md) {
        try {
            if (Nv149Ab.looping && md != null && md.id != null && md.id.equals(Nv149Ab.id))
                return String.format(t("ab149_on"), Nv149AbPure.time(Nv149Ab.a), Nv149AbPure.time(Nv149Ab.b));
        } catch (Throwable ignored) {}
        return t("ab149_hint");
    }

    static void volRow(final Context c, LinearLayout g, List<Runnable> sync) {
        final TextView pct = Nv119Menu.tv(c, "", 14, SUB, true);
        pct.setGravity(Gravity.END);
        pct.setMinWidth(dp(c, 48));
        LinearLayout vr = row(c, g, "volume", t("pm119_vol"), null, pct, TR_NONE, null);
        vr.setMinimumHeight(dp(c, 48));
        final SeekBar sb = new SeekBar(c);
        sb.setMax(100);
        tint(sb);
        final boolean[] drag = {false};
        final Runnable read = new Runnable() { public void run() {
            if (drag[0]) return;
            try {
                MusicService s = Nv119Menu.service();
                if (s != null) { float v = ((Float) s.playerVolume.getValue()).floatValue(); sb.setProgress(Math.round(v * 100)); pct.setText(Nv154DiFxPure.volPct(v)); }
            } catch (Throwable ignored) {}
        }};
        read.run();
        sync.add(read);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s0, int p, boolean u) {
                pct.setText(Nv154DiFxPure.volPct(p / 100f));
                if (!u) return;
                try { MusicService s = Nv119Menu.service(); if (s != null) s.playerVolume.setValue(Float.valueOf(p / 100f)); } catch (Throwable e) { Log.w(TAG, "vol", e); }
            }
            public void onStartTrackingTouch(SeekBar s) { drag[0] = true; }
            public void onStopTrackingTouch(SeekBar s) { drag[0] = false; }
        });
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, dp(c, 40));
        sl.leftMargin = dp(c, 8); sl.rightMargin = dp(c, 8); sl.bottomMargin = dp(c, 4);
        g.addView(sb, sl);
    }

    static void libRow(final Context c, LinearLayout g, final MediaMetadata md) {
        final LinearLayout lib = row(c, g, "library", t("pm119_lib_add"), null, null, TR_NONE, null);
        lib.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            final MusicDatabase db = db();
            if (db == null) return;
            Nv114.SOC.execute(new Runnable() { public void run() {
                try {
                    Song s = db.getSongByIdBlocking(md.id);
                    if (s == null) { db.insert(md, Nv119Menu.SAME); s = db.getSongByIdBlocking(md.id); }
                    if (s != null && s.song != null) {
                        final boolean now = s.song.inLibrary == null;
                        db.update(SongEntity.toggleLibrary$default(s.song));
                        NvUtil.MAIN.post(new Runnable() { public void run() { setTitle(lib, t(now ? "pm119_lib_rm" : "pm119_lib_add")); } });
                    }
                } catch (Throwable e) { Log.w(TAG, "lib", e); }
            }});
        }});
        try { lib.setForeground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, new ColorDrawable(0xFFFFFFFF))); } catch (Throwable ignored) {}
        Nv114.SOC.execute(new Runnable() { public void run() {
            boolean il = false;
            try { MusicDatabase db = db(); if (db != null) { Song s = db.getSongByIdBlocking(md.id); il = s != null && s.song != null && s.song.inLibrary != null; } } catch (Throwable ignored) {}
            final boolean fil = il;
            NvUtil.MAIN.post(new Runnable() { public void run() { setTitle(lib, t(fil ? "pm119_lib_rm" : "pm119_lib_add")); } });
        }});
    }

    static void dlRow(final Context c, LinearLayout g, final MediaMetadata md) {
        final LinearLayout dl = row(c, g, "download", t("pm119_dl"), null, null, TR_NONE, null);
        final int[] dstate = {-1};
        dl.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try {
                DownloadUtil u = Nv105Dl.util();
                if (u == null) return;
                if (Nv153DiFxPure.hasDownload(dstate[0])) {
                    DownloadService.sendRemoveDownload(c.getApplicationContext(), md.id);
                    dstate[0] = -1;
                    setTitle(dl, t("pm119_dl"));
                } else {
                    u.download(md);
                    dstate[0] = 0;
                    setTitle(dl, t("pm119_dl_rm"));
                    NvUtil.toast(t("pm119_dl_go"));
                }
            } catch (Throwable e) { Log.w(TAG, "dl", e); }
        }});
        try { dl.setForeground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, new ColorDrawable(0xFFFFFFFF))); } catch (Throwable ignored) {}
        Nv114.SOC.execute(new Runnable() { public void run() {
            int ds = -1;
            try { DownloadUtil u = Nv105Dl.util(); if (u != null) { Download x = Nv119.get(u, md.id); if (x != null) ds = x.state; } } catch (Throwable ignored) {}
            final int fds = ds;
            NvUtil.MAIN.post(new Runnable() { public void run() { dstate[0] = fds; setTitle(dl, t(Nv153DiFxPure.hasDownload(fds) ? "pm119_dl_rm" : "pm119_dl")); } });
        }});
    }

    // ================================================================== sub-panel: song details (Lihat detail lagu)
    static void openInfo(final Context c, final MediaMetadata md) {
        View[] p = subPage(c, t("pm119_info"));
        final LinearLayout body = (LinearLayout) p[1];
        final LinearLayout g = card(c, body);
        kv(c, g, t("dif154_title"), md.title);
        kv(c, g, t("dif154_artist"), Nv119Menu.artists(md));
        if (md.album != null) kv(c, g, t("dic153_album"), md.album.title);
        if (md.duration > 0) kv(c, g, t("dic153_dur"), Nv153DiFxPure.mmss(md.duration));
        kv(c, g, t("dif154_id"), md.id);
        // 255: statistik asli YouTube (subscriber/like/dislike/share/views/tanggal/komentar)
        final LinearLayout gStats = card(c, body);
        Nv255Detail.attach(c, gStats, md, 1, SUB, TXT, 12.5f, 15f, true, 16, 9, 0x1FFFFFFF);
        final LinearLayout g2 = card(c, body);
        final TextView wait = Nv119Menu.tv(c, t("dif154_loading"), 13.5f, SUB, false);
        wait.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
        g2.addView(wait);
        Nv153DiFx.push(p[0]);
        Nv114.SOC.execute(new Runnable() { public void run() {
            String[] f = null;
            try {
                List<String[]> r = Nv120.q("SELECT itag, mimeType, codecs, bitrate, sampleRate, contentLength, loudnessDb FROM format WHERE id = ?", md.id);
                if (!r.isEmpty()) f = r.get(0);
            } catch (Throwable e) { Log.w(TAG, "format", e); }
            final String[] ff = f;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                g2.removeAllViews();
                if (ff == null) { wait.setText(t("dif154_nofmt")); g2.addView(wait); return; }
                kv(c, g2, t("dif154_itag"), Nv154DiFxPure.clean(ff[0]));
                kv(c, g2, t("dif154_mime"), Nv154DiFxPure.mime(ff[1]));
                kv(c, g2, t("dif154_codec"), Nv154DiFxPure.clean(ff[2]));
                kv(c, g2, t("dif154_bitrate"), Nv154DiFxPure.kbps(Nv154DiFxPure.num(ff[3])));
                kv(c, g2, t("dif154_rate"), Nv154DiFxPure.khz(Nv154DiFxPure.num(ff[4])));
                kv(c, g2, t("dif154_size"), Nv154DiFxPure.size(Nv154DiFxPure.num(ff[5])));
                kv(c, g2, t("dif154_loud"), Nv154DiFxPure.loud(ff[6]));
                if (g2.getChildCount() == 0) { wait.setText(t("dif154_nofmt")); g2.addView(wait); }
            }});
        }});
    }

    /** Label above value (values like MIME types / IDs can be long); skipped when the value is empty. */
    static void kv(Context c, LinearLayout g, String label, String value) {
        value = Nv154DiFxPure.clean(value);
        if (value == null) return;
        if (g.getChildCount() > 0) {
            View d = new View(c);
            d.setBackgroundColor(0x1FFFFFFF);
            LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 1)));
            ll.leftMargin = dp(c, 16);
            g.addView(d, ll);
        }
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setPadding(dp(c, 16), dp(c, 9), dp(c, 16), dp(c, 9));
        r.addView(Nv119Menu.tv(c, label, 12.5f, SUB, false), new LinearLayout.LayoutParams(-1, -2));
        TextView v = Nv119Menu.tv(c, value, 15, TXT, true);
        v.setTextIsSelectable(false);
        r.addView(v, new LinearLayout.LayoutParams(-1, -2));
        g.addView(r, new LinearLayout.LayoutParams(-1, -2));
    }

    // ================================================================== sub-panel: A-B Loop (same engine/state as Nv149Ab)
    static Runnable abFill;

    static void openAb(final Context c) {
        final ExoPlayerImpl p = Nv149Ab.player();
        final String sid = Nv149Ab.curId(p);
        if (p == null || sid == null) return;
        if (!sid.equals(Nv149Ab.id)) { Nv149Ab.stop(); Nv149Ab.id = sid; Nv149Ab.a = -1; Nv149Ab.b = -1; }
        final long dur = Math.max(0, p.getDuration());
        View[] pg = subPage(c, t("ab149_t"));
        final LinearLayout body = (LinearLayout) pg[1];
        final Runnable[] fill = new Runnable[1];
        fill[0] = new Runnable() { public void run() {
            if (abFill != fill[0]) return;
            body.removeAllViews();
            try { abBuild(c, body, sid, dur, fill[0]); } catch (Throwable e) { Log.w(TAG, "ab", e); }
        }};
        abFill = fill[0];
        Nv149Ab.onChange = fill[0];
        Nv153DiFx.push(pg[0]);
        fill[0].run();
    }

    /** Pop of an A-B page: the engine keeps running, only the live refresh hook is released. */
    static void releaseAb() {
        Runnable f = abFill;
        abFill = null;
        try { if (f != null && Nv149Ab.onChange == f) Nv149Ab.onChange = null; } catch (Throwable ignored) {}
    }

    static TextView chip(Context c, String s, boolean on) { return Nv149Ab.chip(c, s, on); }

    static void abBuild(final Context c, LinearLayout body, final String sid, final long dur, final Runnable refill) {
        LinearLayout g = card(c, body);
        LinearLayout marks = new LinearLayout(c);
        marks.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10));
        TextView ta = chip(c, "A  " + Nv149AbPure.time(Nv149Ab.a), Nv149Ab.a >= 0), tb = chip(c, "B  " + Nv149AbPure.time(Nv149Ab.b), Nv149Ab.b >= 0);
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(0, -2, 1f);
        ml.rightMargin = dp(c, 6);
        marks.addView(ta, ml);
        LinearLayout.LayoutParams ml2 = new LinearLayout.LayoutParams(0, -2, 1f);
        ml2.leftMargin = dp(c, 6);
        marks.addView(tb, ml2);
        g.addView(marks);
        ta.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            long n = Nv149Ab.now(); if (n < 0) return;
            Nv149Ab.a = n;
            if (Nv149Ab.b >= 0 && !Nv149AbPure.valid(Nv149Ab.a, Nv149Ab.b)) { Nv149Ab.b = -1; Nv149Ab.stop(); }
            if (Nv149Ab.looping) Nv149Ab.start();
            refill.run();
        }});
        tb.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            long n = Nv149Ab.now(); if (n < 0) return;
            if (Nv149Ab.a < 0 || !Nv149AbPure.valid(Nv149Ab.a, n)) { NvUtil.toast(t("ab149_need")); return; }
            Nv149Ab.b = n; Nv149Ab.start();
            refill.run();
        }});
        TextView hint = Nv119Menu.tv(c, t("ab149_a") + " / " + t("ab149_b") + " = \u25b6 " + Nv149AbPure.time(Nv149Ab.now()), 12, SUB, false);
        hint.setPadding(dp(c, 16), 0, dp(c, 16), dp(c, 8));
        g.addView(hint);

        final Switch sw = new Switch(c);
        sw.setChecked(Nv149Ab.looping);
        try {
            sw.setThumbTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{0xFFFFFFFF, 0xFFD8D2F0}));
            sw.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{ACC, 0xFF5A5185}));
        } catch (Throwable ignored) {}
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() { public void onCheckedChanged(android.widget.CompoundButton x, boolean on) {
            if (on == Nv149Ab.looping) return;
            if (on) {
                if (!Nv149AbPure.valid(Nv149Ab.a, Nv149Ab.b)) { NvUtil.toast(t("ab149_need")); x.setChecked(false); return; }
                ExoPlayerImpl p = Nv149Ab.player();
                if (p != null && (p.getCurrentPosition() < Nv149Ab.a || p.getCurrentPosition() > Nv149Ab.b)) p.seekTo(Nv149Ab.a);
                Nv149Ab.start();
            } else Nv149Ab.stop();
        }});
        LinearLayout g2 = card(c, body);
        row(c, g2, "repeat", t("ab149_loop"), Nv149AbPure.valid(Nv149Ab.a, Nv149Ab.b) ? Nv149AbPure.time(Nv149Ab.a) + " \u2013 " + Nv149AbPure.time(Nv149Ab.b) : null, sw, TR_NONE,
                new View.OnClickListener() { public void onClick(View v) { sw.setChecked(!sw.isChecked()); } });
        // no keyboard in the island window: saved with the name the app's dialog pre-fills ("Bagian N")
        row(c, g2, "plus", t("ab149_save"), null, null, TR_NONE, new View.OnClickListener() { public void onClick(View v) {
            if (!Nv149AbPure.valid(Nv149Ab.a, Nv149Ab.b)) { NvUtil.toast(t("ab149_need")); return; }
            String n = String.format(t("ab149_part"), Nv154DiFxPure.nextPart(Nv149Ab.saved(sid).size()));
            try { Nv149Ab.sp().edit().putString(Nv149Ab.key(sid), Nv149AbPure.add(Nv149Ab.sp().getString(Nv149Ab.key(sid), ""), n, Nv149Ab.a, Nv149Ab.b)).apply(); } catch (Throwable ignored) {}
            NvUtil.toast(Nv105T.f("dif154_saved_as", n));
            refill.run();
        }});
        row(c, g2, "close", t("ab149_clear"), null, null, TR_NONE, new View.OnClickListener() { public void onClick(View v) { Nv149Ab.clear(); refill.run(); } });

        TextView hs = Nv119Menu.tv(c, t("ab149_saved"), 14, SUB, true);
        hs.setPadding(dp(c, 6), dp(c, 6), 0, dp(c, 6));
        body.addView(hs);
        LinearLayout g3 = card(c, body);
        final List<Nv149AbPure.Loop> list = Nv149Ab.saved(sid);
        if (list.isEmpty()) {
            TextView e = Nv119Menu.tv(c, t("ab149_none"), 13.5f, SUB, false);
            e.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
            g3.addView(e);
        }
        for (int i = list.size() - 1; i >= 0; i--) {
            final int idx = i;
            final Nv149AbPure.Loop l = list.get(i);
            TextView x = Nv119Menu.tv(c, "\u2715", 16, SUB, true);
            x.setPadding(dp(c, 12), dp(c, 6), dp(c, 4), dp(c, 6));
            x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                try { Nv149Ab.sp().edit().putString(Nv149Ab.key(sid), Nv149AbPure.remove(Nv149Ab.sp().getString(Nv149Ab.key(sid), ""), idx)).apply(); } catch (Throwable ignored) {}
                refill.run();
            }});
            row(c, g3, "music", l.name, Nv149AbPure.time(l.a) + " \u2013 " + Nv149AbPure.time(l.b), x, TR_NONE, new View.OnClickListener() { public void onClick(View v) {
                Nv149Ab.load(l.a, l.b, sid);
                refill.run();
            }});
        }

        TextView hl = Nv119Menu.tv(c, t("ab149_lyr"), 14, SUB, true);
        hl.setPadding(dp(c, 6), dp(c, 12), 0, dp(c, 2));
        body.addView(hl);
        LinearLayout g4 = card(c, body);
        abLyrics(c, g4, sid, dur, refill);
    }

    /** Synced lines: the island's own lyrics (Nv148DiLy, works without the app), else the player's lyrics if the app is open. */
    static void abLyrics(final Context c, LinearLayout g, final String sid, final long dur, final Runnable refill) {
        Nv121Lrc.Lyrics L = null;
        try { L = Nv148DiLy.lyrics(sid); } catch (Throwable ignored) {}
        if (L == null) {
            try {
                android.app.Activity act = NvCtx.activity();
                if (act instanceof MainActivity && ((MainActivity) act).playerConnection != null) {
                    Object le = ((MainActivity) act).playerConnection.currentLyrics.getValue();
                    if (le instanceof LyricsEntity && sid.equals(((LyricsEntity) le).id)) {
                        String raw = ((LyricsEntity) le).lyrics;
                        if (!Nv121Lrc.notFound(raw)) L = Nv121Lrc.parse(raw, dur);
                    }
                }
            } catch (Throwable e) { Log.w(TAG, "lyrics", e); }
        }
        if (L == null || !L.synced || L.lines.isEmpty()) {
            TextView e = Nv119Menu.tv(c, t("ab149_nolyr"), 13.5f, SUB, false);
            e.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
            g.addView(e);
            return;
        }
        TextView h = Nv119Menu.tv(c, t("ab149_lyr_h"), 12, SUB, false);
        h.setPadding(dp(c, 16), dp(c, 8), dp(c, 16), dp(c, 4));
        g.addView(h);
        final long[] starts = new long[L.lines.size()];
        for (int i = 0; i < starts.length; i++) starts[i] = L.lines.get(i).t;
        for (int i = 0; i < starts.length; i++) {
            final int k = i;
            String txt = L.lines.get(i).text;
            if (txt == null || txt.trim().length() == 0) continue;
            long[] rg = Nv149AbPure.lineRange(starts, i, i, dur);
            boolean in = rg != null && Nv149AbPure.valid(Nv149Ab.a, Nv149Ab.b) && sid.equals(Nv149Ab.id) && rg[0] >= Nv149Ab.a - 30 && rg[1] <= Nv149Ab.b + 30;
            TextView v = Nv119Menu.tv(c, txt.trim(), 14.5f, in ? 0xFF1B1238 : TXT, in);
            v.setPadding(dp(c, 14), dp(c, 9), dp(c, 14), dp(c, 9));
            if (in) v.setBackground(box(c, 0xFFC4A8FF, 10, 0));
            v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                long[] r;
                if (Nv149Ab.lyrPick >= 0 && sid.equals(Nv149Ab.lyrPickId) && Nv149Ab.lyrPick != k && SystemClock.uptimeMillis() - Nv149Ab.lyrPickAt < 20000) {
                    r = Nv149AbPure.lineRange(starts, Nv149Ab.lyrPick, k, dur);
                    Nv149Ab.lyrPick = -1;
                } else {
                    r = Nv149AbPure.lineRange(starts, k, k, dur);
                    Nv149Ab.lyrPick = k; Nv149Ab.lyrPickId = sid; Nv149Ab.lyrPickAt = SystemClock.uptimeMillis();
                }
                if (r == null) return;
                Nv149Ab.load(r[0], r[1], sid);
                refill.run();
            }});
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.leftMargin = dp(c, 6); lp.rightMargin = dp(c, 6);
            g.addView(v, lp);
        }
    }

    // ================================================================== sub-panel: Tambahkan ke playlist
    static void openPlaylists(final Context c, final MediaMetadata md) {
        View[] pg = subPage(c, t("pm119_addpl"));
        final LinearLayout body = (LinearLayout) pg[1];
        if (md.title != null) {
            TextView s = Nv119Menu.tv(c, md.title, 13.5f, SUB, false);
            s.setSingleLine(true);
            s.setEllipsize(android.text.TextUtils.TruncateAt.END);
            s.setPadding(dp(c, 6), 0, dp(c, 6), dp(c, 8));
            body.addView(s);
        }
        final TextView wait = Nv119Menu.tv(c, t("dif154_loading"), 13.5f, SUB, false);
        wait.setPadding(dp(c, 6), dp(c, 8), dp(c, 6), dp(c, 8));
        body.addView(wait);
        Nv153DiFx.push(pg[0]);
        Nv114.SOC.execute(new Runnable() { public void run() {
            List<Nv120.Pl> pls;
            try { pls = Nv120.playlists(true); } catch (Throwable e) { pls = new ArrayList<Nv120.Pl>(); }
            final List<Nv120.Pl> fp = pls;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                body.removeView(wait);
                LinearLayout g = card(c, body);
                row(c, g, "plus", t("pl120_new"), t("dif154_new_hint"), null, TR_NONE, new View.OnClickListener() { public void onClick(View v) {
                    final String name = Nv154DiFxPure.newName(md.title, t("pm119_newpl"));
                    Nv153DiFx.pop();
                    Nv114.SOC.execute(new Runnable() { public void run() {
                        String id = create(name);
                        int n = id == null ? -1 : add(id, md);
                        Nv144FxDlg.toastAdded(n, name);
                    }});
                }});
                if (fp.isEmpty()) {
                    TextView e = Nv119Menu.tv(c, t("dif154_nopl"), 13.5f, SUB, false);
                    e.setPadding(dp(c, 6), dp(c, 6), dp(c, 6), dp(c, 6));
                    body.addView(e);
                    return;
                }
                TextView h = Nv119Menu.tv(c, t("pl120_exist"), 14, SUB, true);
                h.setPadding(dp(c, 6), dp(c, 6), 0, dp(c, 6));
                body.addView(h);
                LinearLayout g2 = card(c, body);
                for (final Nv120.Pl p : fp) plRow(c, g2, p, md);
            }});
        }});
    }

    static void plRow(final Context c, LinearLayout g, final Nv120.Pl p, final MediaMetadata md) {
        if (g.getChildCount() > 0) {
            View d = new View(c);
            d.setBackgroundColor(0x1FFFFFFF);
            LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 1)));
            ll.leftMargin = dp(c, 70);
            g.addView(d, ll);
        }
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(c, 14), dp(c, 8), dp(c, 12), dp(c, 8));
        ImageView cov = new ImageView(c);
        cov.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cov.setBackground(box(c, 0x24FFFFFF, 8, 0));
        cov.setClipToOutline(true);
        r.addView(cov, new LinearLayout.LayoutParams(dp(c, 44), dp(c, 44)));
        try { if (p.thumb != null) NvUtil.image(cov, p.thumb, dp(c, 88)); } catch (Throwable ignored) {}
        LinearLayout tx = new LinearLayout(c);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(dp(c, 12), 0, dp(c, 8), 0);
        TextView n = Nv119Menu.tv(c, p.name, 15.5f, TXT, true);
        n.setSingleLine(true); n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tx.addView(n, new LinearLayout.LayoutParams(-1, -2));
        tx.addView(Nv119Menu.tv(c, Nv105T.f("pl120_n", p.count), 12.5f, SUB, false), new LinearLayout.LayoutParams(-1, -2));
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        try { r.setForeground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), null, new ColorDrawable(0xFFFFFFFF))); } catch (Throwable ignored) {}
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Nv153DiFx.pop();
            Nv114.SOC.execute(new Runnable() { public void run() { Nv144FxDlg.toastAdded(add(p.id, md), p.name); } });
        }});
        g.addView(r, new LinearLayout.LayoutParams(-1, -2));
    }

    /** = Nv120.create, but through MusicService.database (works while the app's Activity is gone). Off the main thread. */
    static String create(String name) {
        MusicDatabase db = db();
        if (db == null) return null;
        try {
            PlaylistEntity pl = new PlaylistEntity(null, name, null, null, null, false, null, null, null, null, null, null, 0xFFD);
            db.insert(pl);
            return pl.id;
        } catch (Throwable t) { Log.w(TAG, "create", t); return null; }
    }

    /** = Nv120.addAll for one song (skips it when already in the playlist). -1 = failed, 0 = already there, 1 = added. */
    static int add(String plId, MediaMetadata md) {
        MusicDatabase db = db();
        if (db == null || plId == null || md == null) return -1;
        int pos = 0;
        for (String[] r : Nv120.q("SELECT songId, position FROM playlist_song_map WHERE playlistId = ?", plId)) {
            if (md.id != null && md.id.equals(r[0])) return 0;
            try { pos = Math.max(pos, Integer.parseInt(r[1]) + 1); } catch (Throwable ignored) {}
        }
        try { if (db.getSongByIdBlocking(md.id) == null) db.insert(md, Nv119Menu.SAME); } catch (Throwable t) { Log.w(TAG, "song insert", t); }
        try { db.insert(new PlaylistSongMap(0, plId, md.id, pos, null)); }
        catch (Throwable t) { Log.w(TAG, "map insert", t); return -1; }
        try { Nv120.touch(plId); } catch (Throwable ignored) {}
        return 1;
    }

    // ================================================================== Equalizer tab (= Nv119Menu.eq)
    public static void eq(final Context c, LinearLayout body) {
        LinearLayout g = card(c, body);
        LinearLayout in = new LinearLayout(c);
        in.setOrientation(LinearLayout.VERTICAL);
        in.setPadding(dp(c, 18), dp(c, 16), dp(c, 18), dp(c, 18));
        in.addView(new Bars(c), new LinearLayout.LayoutParams(-1, dp(c, 96)));
        TextView h = Nv119Menu.tv(c, t("pm119_eq_t"), 18, TXT, true);
        h.setPadding(0, dp(c, 12), 0, dp(c, 2));
        in.addView(h);
        in.addView(Nv119Menu.tv(c, t("pm119_eq_s"), 13.5f, SUB, false));
        TextView b = Nv119Menu.tv(c, t("pm119_eq_open"), 15, Nv119Menu.ACC_ON, true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(box(c, ACC, 24, 0));
        b.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2);
        bl.topMargin = dp(c, 16);
        in.addView(b, bl);
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openEq(c); } });
        g.addView(in);
    }

    static void openEq(Context c) {
        try {
            View page = Nv154DiFxEq.page(c, new Runnable() { public void run() { Nv153DiFx.pop(); } }, SUBSYNC);
            Nv153DiFx.push(page);
        } catch (Throwable t) { Log.w(TAG, "eq page", t); }
    }

    /** Nv119Menu.Bars (same geometry / colours); the bars move gently while music plays, the app's still shape when paused. */
    static final class Bars extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        long lastCheck; boolean playing;
        Bars(Context c) { super(c); }
        @Override protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            if (now - lastCheck > 500) {
                lastCheck = now;
                try { ExoPlayerImpl pl = Nv119Menu.player(); playing = pl != null && pl.isPlaying(); } catch (Throwable t) { playing = false; }
            }
            int n = Nv154DiFxPure.BARS.length;
            float w = getWidth(), H = getHeight(), bw = w / (n * 1.6f);
            for (int i = 0; i < n; i++) {
                float x = i * bw * 1.6f + bw * 0.3f;
                p.setColor(i % 2 == 0 ? ACC_HI : ACC);
                r.set(x, H * (1 - Nv154DiFxPure.bar(i, now, playing)), x + bw, H);
                c.drawRoundRect(r, bw / 2, bw / 2, p);
            }
            if (isShown()) postInvalidateDelayed(playing ? Nv157Mode.frameDelay(33) : 500);   // r19-perf: Efisien half
        }
    }
}
