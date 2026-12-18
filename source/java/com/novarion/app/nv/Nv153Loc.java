package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * NovarioN 1.23 r2 (worker loc) — task 10 + 10b:
 *  - Buat Proyek › Pilih lagu gets the chip "Perangkat" (files on the phone) with a Lagu | Video split. Lagu = the Musik lokal
 *    library (Nv149LmLib, same scan — no second scanner); Video = the phone's videos (MediaStore). Picking a song uses it as the
 *    project song; picking a video converts its sound to MP3 (Music/NovarioN) with a progress dialog + Batal, then uses that MP3.
 *  - Perpustakaan › Musik lokal gets a "Video" tab (videos only there, never in Lagu); row tap / ⋮ = Konversi ke MP3 (same converter,
 *    the MP3 then appears in Lagu) or open the video with another app.
 * Converter: Nv153LocConv (MediaCodec decode → LAME, FFmpeg fallback). Videos need READ_MEDIA_VIDEO on Android 13+
 * (patch153_loc.py); "Pilih file video…" (system file picker) works without any permission.
 */
public final class Nv153Loc {
    static final String TAG = "Nv153Loc";
    private Nv153Loc() {}

    static void P(String k, String en, String id, String fr, String hu, String ja, String zh) { Nv105T.p(k, en, id, fr, hu, ja, zh); }

    static {
        P("loc153_device", "Device", "Perangkat", "Appareil", "Eszköz", "端末", "裝置");
        P("loc153_sub_songs", "Songs", "Lagu", "Titres", "Dalok", "曲", "歌曲");
        P("loc153_videos", "Videos", "Video", "Vidéos", "Videók", "動画", "影片");
        P("loc153_vperm_d", "Allow access to videos to list the videos on this phone. Nothing is uploaded.",
                "Izinkan akses video untuk menampilkan video di HP ini. Tidak ada yang diunggah.",
                "Autorisez l'accès aux vidéos pour afficher les vidéos de ce téléphone. Rien n'est envoyé.",
                "Engedélyezd a videók elérését, hogy megjelenjenek a telefon videói. Semmi nem töltődik fel.",
                "この端末の動画を表示するには動画へのアクセスを許可してください。アップロードはされません。",
                "允許存取影片即可顯示這支手機上的影片，不會上傳任何內容。");
        P("loc153_pick_file", "Choose a video file…", "Pilih file video…", "Choisir un fichier vidéo…", "Videófájl kiválasztása…", "動画ファイルを選択…", "選擇影片檔案…");
        P("loc153_no_videos", "No videos on this phone", "Tidak ada video di HP ini", "Aucune vidéo sur ce téléphone", "Nincs videó a telefonon",
                "この端末に動画はありません", "這支手機上沒有影片");
        P("loc153_convert", "Convert to MP3", "Konversi ke MP3", "Convertir en MP3", "Konvertálás MP3-ba", "MP3 に変換", "轉換為 MP3");
        P("loc153_convert_d", "The sound is saved in Music/NovarioN and appears under Songs", "Suaranya disimpan di Music/NovarioN dan muncul di Lagu",
                "Le son est enregistré dans Music/NovarioN et apparaît dans Titres", "A hang a Music/NovarioN mappába kerül, és megjelenik a Dalok között",
                "音声は Music/NovarioN に保存され「曲」に表示されます", "聲音會儲存到 Music/NovarioN，並顯示在「歌曲」中");
        P("loc153_converting", "Converting to MP3…", "Mengonversi ke MP3…", "Conversion en MP3…", "Konvertálás MP3-ba…", "MP3 に変換中…", "正在轉換為 MP3…");
        P("loc153_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        P("loc153_saved", "Saved: Music/NovarioN/%s", "Tersimpan: Music/NovarioN/%s", "Enregistré : Music/NovarioN/%s", "Mentve: Music/NovarioN/%s",
                "保存しました: Music/NovarioN/%s", "已儲存：Music/NovarioN/%s");
        P("loc153_existed", "Already in Music/NovarioN — using %s", "Sudah ada di Music/NovarioN — memakai %s", "Déjà dans Music/NovarioN — %s est utilisé",
                "Már megvan a Music/NovarioN mappában — ezt használjuk: %s", "Music/NovarioN にすでにあります — %s を使用します", "Music/NovarioN 中已有 — 使用 %s");
        P("loc153_noaudio", "This video has no sound", "Video ini tidak punya suara", "Cette vidéo n'a pas de son", "Ennek a videónak nincs hangja",
                "この動画には音声がありません", "這部影片沒有聲音");
        P("loc153_fail", "Couldn't convert this video (%s)", "Gagal mengonversi video ini (%s)", "Impossible de convertir cette vidéo (%s)",
                "Nem sikerült konvertálni a videót (%s)", "この動画を変換できませんでした（%s）", "無法轉換這部影片（%s）");
        P("loc153_busy", "Another conversion is running", "Konversi lain sedang berjalan", "Une autre conversion est en cours", "Már fut egy konvertálás",
                "別の変換を実行中です", "另一項轉換正在進行");
        P("loc153_canceled", "Conversion cancelled", "Konversi dibatalkan", "Conversion annulée", "Konvertálás megszakítva", "変換をキャンセルしました", "已取消轉換");
        P("loc153_open", "Open with another app", "Buka dengan aplikasi lain", "Ouvrir avec une autre appli", "Megnyitás másik alkalmazással", "他のアプリで開く", "用其他應用程式開啟");
        P("loc153_no_lib", "The MP3 converter is not available on this phone", "Konverter MP3 tidak tersedia di HP ini",
                "Le convertisseur MP3 n'est pas disponible sur ce téléphone", "Az MP3-konverter nem érhető el ezen a telefonon",
                "この端末では MP3 変換を使用できません", "這支手機無法使用 MP3 轉換器");
        P("loc153_preparing", "Preparing…", "Menyiapkan…", "Préparation…", "Előkészítés…", "準備中…", "準備中…");
        // patch325: export format choice (MP3 CBR/VBR, WAV 16/24-bit container)
        P("loc325_convert", "Convert audio", "Konversi audio", "Convertir l'audio", "Hang konvertálása", "音声に変換", "轉換音訊");
        P("loc325_converting", "Converting audio…", "Mengonversi audio…", "Conversion de l'audio…", "Hang konvertálása…", "音声を変換中…", "正在轉換音訊…");
        P("loc325_pick_format", "Choose a format", "Pilih format", "Choisir un format", "Válassz formátumot", "フォーマットを選択", "選擇格式");
        P("loc325_vbr_note", "Variable bitrate, high quality", "Bitrate variabel, kualitas tinggi", "Débit variable, haute qualité",
                "Változó bitráta, jó minőség", "可変ビットレート、高音質", "可變位元率，高品質");
        P("loc325_wav16_note", "Uncompressed, large file", "Tanpa kompresi, file besar", "Non compressé, gros fichier",
                "Tömörítetlen, nagy fájl", "非圧縮、ファイルが大きい", "未壓縮，檔案較大");
        P("loc325_wav24_note", "24-bit container from 16-bit decoded audio — not true hi-res",
                "Wadah 24-bit dari audio decode 16-bit — bukan hi-res asli",
                "Conteneur 24 bits issu d'un décodage 16 bits — pas de la vraie haute résolution",
                "24 bites tároló 16 bites dekódolt hangból — nem valódi hi-res",
                "16ビットでデコードした音声の24ビット容器 — 本物のハイレゾではありません",
                "由 16 位元解碼音訊裝入 24 位元容器 — 不是真正的 Hi-Res");
    }

    /** Forces the static block (strings) to run before Nv149Lm / Nv122 show a loc153_* label. */
    static void init() {}

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }
    static int dp(Context c, float v) { return Nv120.dp(c, v); }

    // =================================================================== videos on the phone (MediaStore)
    static final class Vid {
        long id = -1, durMs, size, modified; String name, folder; Uri uri; String thumb;
        String title() { return Nv153LocPure.baseName(name); }
    }

    static volatile List<Vid> VIDEOS = new ArrayList<Vid>();
    static volatile boolean vLoaded, vDirty = true, vLoading;
    static final List<Runnable> V_LISTENERS = new ArrayList<Runnable>();

    static String vperm() { return Build.VERSION.SDK_INT >= 33 ? "android.permission.READ_MEDIA_VIDEO" : "android.permission.READ_EXTERNAL_STORAGE"; }

    static boolean hasVPerm(Context c) {
        try {
            if (c.checkSelfPermission(vperm()) == android.content.pm.PackageManager.PERMISSION_GRANTED) return true;
            // Android 14+: "Select photos and videos" (partial access) — the picked videos are readable
            return Build.VERSION.SDK_INT >= 34 && c.checkSelfPermission("android.permission.READ_MEDIA_VISUAL_USER_SELECTED") == android.content.pm.PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) { return false; }
    }

    static void vListen(Runnable r, boolean on) {
        synchronized (V_LISTENERS) { V_LISTENERS.remove(r); if (on) V_LISTENERS.add(r); }
    }

    static void vFire() {
        NvUtil.MAIN.post(new Runnable() { public void run() {
            List<Runnable> l;
            synchronized (V_LISTENERS) { l = new ArrayList<Runnable>(V_LISTENERS); }
            for (Runnable r : l) try { r.run(); } catch (Throwable t) { Log.w(TAG, "listener", t); }
        }});
    }

    /** Reload the video list on Nv149LmLib.IO (the Musik lokal thread); listeners run on the main thread afterwards. */
    static void vReload(Context c0) {
        if (c0 == null || vLoading) return;
        final Context c = c0.getApplicationContext();
        vLoading = true;
        Nv149LmLib.IO.execute(new Runnable() { public void run() {
            try { VIDEOS = scanVideos(c); vDirty = false; }
            catch (Throwable t) { Log.w(TAG, "videos", t); }
            vLoaded = true; vLoading = false;
            vFire();
            vObserve(c);
        }});
    }

    static List<Vid> scanVideos(Context c) {
        List<Vid> out = new ArrayList<Vid>();
        if (!hasVPerm(c)) return out;
        boolean q = Build.VERSION.SDK_INT >= 29;
        Cursor cu = null;
        try {
            cu = c.getContentResolver().query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    new String[]{"_id", "_display_name", "duration", "_size", q ? "relative_path" : "_data", "date_modified"},
                    null, null, "date_modified DESC");
            while (cu != null && cu.moveToNext()) {
                Vid v = new Vid();
                v.id = cu.getLong(0);
                v.name = cu.getString(1);
                if (v.name == null) v.name = "video";
                v.durMs = cu.getLong(2); v.size = cu.getLong(3); v.modified = cu.getLong(5);
                if (q) v.folder = Nv149LmPure.folderOf(cu.getString(4));
                else { String d = cu.getString(4); v.folder = d == null ? "/" : Nv149LmPure.folderOf(Nv149LmPure.parentPath(d.replaceFirst("^/storage/emulated/0/", ""))); }
                v.uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v.id);
                out.add(v);
            }
        } catch (Throwable t) { Log.w(TAG, "video query", t); }
        finally { if (cu != null) cu.close(); }
        return out;
    }

    static ContentObserver OBS;
    static final Runnable DEBOUNCED = new Runnable() { public void run() { vDirty = true; Context c = Nv120.ctx(); if (c != null) vReload(c); } };

    static synchronized void vObserve(final Context c) {
        if (OBS != null || !hasVPerm(c)) return;
        try {
            OBS = new ContentObserver(NvUtil.MAIN) {
                @Override public void onChange(boolean self) { NvUtil.MAIN.removeCallbacks(DEBOUNCED); NvUtil.MAIN.postDelayed(DEBOUNCED, 3000); }
            };
            c.getContentResolver().registerContentObserver(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, OBS);
        } catch (Throwable t) { Log.w(TAG, "observe", t); OBS = null; }
    }

    static File thumbDir(Context c) { File d = new File(c.getCacheDir(), "nv153_vthumb"); d.mkdirs(); return d; }

    /** Cached thumbnail of a phone video (file://… or null). Off the main thread. */
    static String thumb(Context c, Vid v) {
        if (v.thumb != null) return v.thumb.length() == 0 ? null : v.thumb;
        if (v.id < 0 || v.uri == null) { v.thumb = ""; return null; }
        File f = new File(thumbDir(c), v.id + "_" + v.modified + ".jpg"), none = new File(f.getPath() + ".none");
        if (f.exists()) return v.thumb = "file://" + f.getAbsolutePath();
        if (none.exists()) { v.thumb = ""; return null; }
        try {
            Bitmap bm = null;
            if (Build.VERSION.SDK_INT >= 29) {
                try { bm = c.getContentResolver().loadThumbnail(v.uri, new android.util.Size(320, 320), null); } catch (Throwable ignored) {}
            } else {
                try { bm = MediaStore.Video.Thumbnails.getThumbnail(c.getContentResolver(), v.id, MediaStore.Video.Thumbnails.MINI_KIND, null); } catch (Throwable ignored) {}
            }
            if (bm != null) {
                FileOutputStream o = new FileOutputStream(f);
                try { bm.compress(Bitmap.CompressFormat.JPEG, 85, o); } finally { o.close(); }
                return v.thumb = "file://" + f.getAbsolutePath();
            }
            none.createNewFile();
        } catch (Throwable t) { Log.w(TAG, "thumb " + v.id + ": " + t.getClass().getSimpleName()); }
        v.thumb = "";
        return null;
    }

    /** A video picked with the system file picker (no permission needed). */
    static Vid fromDoc(Context c, Uri u) {
        Vid v = new Vid();
        v.uri = u; v.name = "video.mp4"; v.thumb = "";
        Cursor cu = null;
        try {
            cu = c.getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}, null, null, null);
            if (cu != null && cu.moveToFirst()) { if (cu.getString(0) != null) v.name = cu.getString(0); v.size = cu.getLong(1); }
        } catch (Throwable ignored) {
        } finally { if (cu != null) cu.close(); }
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(c, u);
            String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (d != null) v.durMs = Long.parseLong(d.trim());
        } catch (Throwable ignored) {
        } finally { try { r.release(); } catch (Throwable ignored) {} }
        return v;
    }

    // =================================================================== conversion (progress dialog + Batal)
    static final AtomicBoolean BUSY = new AtomicBoolean();

    interface Done { void on(Nv153LocConv.Saved saved, Nv122.Song song); }

    /**
     * Converts the video's sound to MP3 in Music/NovarioN. forProject: the MP3 also becomes the project song file
     * (Nv121Audio cache) and done gets a Song ("LOCAL_<mediaStoreId>"). Main thread.
     */
    // patch325: {format, kbps, vbrQ} choices shown before converting; the last choice is remembered.
    static final int[][] EXP_OPTS = {
            {Nv325Pure.FORMAT_MP3, 128, -1}, {Nv325Pure.FORMAT_MP3, 192, -1},
            {Nv325Pure.FORMAT_MP3, 256, -1}, {Nv325Pure.FORMAT_MP3, 320, -1},
            {Nv325Pure.FORMAT_MP3, 192, 2},
            {Nv325Pure.FORMAT_WAV16, 0, -1}, {Nv325Pure.FORMAT_WAV24, 0, -1}};

    static String fmtLabel(int format, int kbps, int vbrQ) {
        if (format == Nv325Pure.FORMAT_WAV16) return "WAV 16-bit";
        if (format == Nv325Pure.FORMAT_WAV24) return "WAV 24-bit";
        return vbrQ >= 0 ? "MP3 VBR q" + vbrQ : "MP3 " + kbps + " kbps";
    }

    /** Rough output size from the duration (44.1 kHz stereo assumed for WAV, ~190 kbps for VBR q2); 0 = unknown. */
    static long estBytes(int format, int kbps, int vbrQ, long durMs) {
        if (durMs <= 0) return 0;
        long b = Nv325Pure.estimateBytes(format, vbrQ >= 0 ? 190 : kbps, durMs, 44100, 2);
        return b < 0 ? 0 : b;
    }

    static String estText(int format, int kbps, int vbrQ, long durMs) {
        long b = estBytes(format, kbps, vbrQ, durMs);
        String est = b <= 0 ? "" : "\u2248 " + (b >= 1048576 ? String.format(java.util.Locale.ROOT, "%.1f MB", b / 1048576.0)
                : Math.max(1, Math.round(b / 1024.0)) + " KB");
        String note = format == Nv325Pure.FORMAT_WAV24 ? t("loc325_wav24_note")
                : format == Nv325Pure.FORMAT_WAV16 ? t("loc325_wav16_note")
                : vbrQ >= 0 ? t("loc325_vbr_note") : "";
        return est.length() == 0 ? (note.length() == 0 ? null : note)
                : note.length() == 0 ? est : est + " \u00B7 " + note;
    }

    static int[] expPref() {
        int[] r = {Nv325Pure.FORMAT_MP3, 192, -1};
        try {
            android.content.SharedPreferences p = NvCtx.prefs();
            if (p != null) {
                r[0] = p.getInt("nv325_exp_format", r[0]);
                r[1] = p.getInt("nv325_exp_kbps", r[1]);
                r[2] = p.getInt("nv325_exp_vbr", r[2]);
            }
        } catch (Throwable ignored) {}
        return r;
    }

    static void expPrefSave(int format, int kbps, int vbrQ) {
        try {
            android.content.SharedPreferences p = NvCtx.prefs();
            if (p != null) p.edit().putInt("nv325_exp_format", format).putInt("nv325_exp_kbps", kbps)
                    .putInt("nv325_exp_vbr", vbrQ).apply();
        } catch (Throwable ignored) {}
    }

    /** patch325: format choice first (with size estimate), then the conversion itself. Main thread. */
    static void convert(final Activity a, final Vid v, final boolean forProject, final Done done) {
        if (a == null || v == null || v.uri == null) return;
        if (BUSY.get()) { NvUtil.toast(t("loc153_busy")); return; }
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(0, dp(a, 16), 0, dp(a, 14));
        TextView h = Nv120.one(a, t("loc325_convert"), 19f, th.fg, true);
        h.setPadding(dp(a, 20), 0, dp(a, 20), dp(a, 2));
        c.addView(h);
        TextView sub = Nv120.one(a, v.name, 13f, th.fg2, false);
        sub.setPadding(dp(a, 20), 0, dp(a, 20), dp(a, 2));
        c.addView(sub);
        TextView pick = Nv120.tv(a, t("loc325_pick_format"), 13f, th.fg2, false);
        pick.setPadding(dp(a, 20), 0, dp(a, 20), dp(a, 6));
        c.addView(pick);
        final Dialog[] d = new Dialog[1];
        int[] cur = expPref();
        for (final int[] o : EXP_OPTS) {
            boolean sel = o[0] == cur[0] && o[1] == cur[1] && o[2] == cur[2];
            c.addView(Nv120Pl.row(a, th, "note", (sel ? "\u2713 " : "") + fmtLabel(o[0], o[1], o[2]),
                    estText(o[0], o[1], o[2], v.durMs), new View.OnClickListener() { public void onClick(View x) {
                        Nv120Pl.dismiss(d[0]);
                        expPrefSave(o[0], o[1], o[2]);
                        startConvert(a, v, forProject, done, o[0], o[1], o[2]);
                    }}, true));
        }
        d[0] = Nv120Pl.sheet(a, th, c);
        d[0].show();
    }

    static void startConvert(final Activity a, final Vid v, final boolean forProject, final Done done,
                             final int format, final int kbps, final int vbrQ) {
        if (format == Nv325Pure.FORMAT_MP3 && !Nv153LocMp3.available()) { NvUtil.toast(t("loc153_no_lib")); return; }
        if (!BUSY.compareAndSet(false, true)) { NvUtil.toast(t("loc153_busy")); return; }
        final Nv120.Th th = Nv120.th(a);
        final AtomicBoolean cancel = new AtomicBoolean();
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(dp(a, 22), dp(a, 20), dp(a, 22), dp(a, 16));
        c.addView(Nv120.tv(a, t("loc325_converting") + " (" + fmtLabel(format, kbps, vbrQ) + ")", 19f, th.fg, true));
        TextView nm = Nv120.one(a, v.name, 14f, th.fg2, false);
        nm.setPadding(0, dp(a, 4), 0, dp(a, 10));
        c.addView(nm);
        final ProgressBar bar = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100); bar.setIndeterminate(true);
        try { bar.setProgressTintList(android.content.res.ColorStateList.valueOf(th.acc)); bar.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(th.acc)); } catch (Throwable ignored) {}
        c.addView(bar, new LinearLayout.LayoutParams(-1, dp(a, 8)));
        final TextView pc = Nv120.tv(a, t("loc153_preparing"), 13f, th.fg2, false);
        pc.setPadding(0, dp(a, 8), 0, 0);
        c.addView(pc);
        LinearLayout b = new LinearLayout(a);
        b.setGravity(Gravity.END);
        TextView cn = Nv120Pl.pill(a, th, t("loc153_cancel"), false);
        b.addView(cn);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = dp(a, 14);
        c.addView(b, bl);
        final Dialog d = Nv120Pl.sheet(a, th, c);
        d.setCanceledOnTouchOutside(false);
        d.setOnCancelListener(new android.content.DialogInterface.OnCancelListener() { public void onCancel(android.content.DialogInterface x) { cancel.set(true); } });
        cn.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { cancel.set(true); Nv120Pl.dismiss(d); } });
        if (d.getWindow() != null) d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        d.show();
        final Context ac = a.getApplicationContext();
        new Thread(new Runnable() { public void run() {
            String ext = Nv325Pure.extFor(format);
            if (ext == null) ext = "";
            ext = ext.replace(".", "").trim().toLowerCase(java.util.Locale.ROOT);
            if (ext.length() == 0) ext = format == Nv325Pure.FORMAT_MP3 ? "mp3" : "wav";
            String stem = Nv153LocPure.mp3Name(v.name);
            stem = stem.substring(0, stem.length() - 4);   // drop ".mp3", keep the sanitised stem
            final String name = stem + "." + ext, title = v.title();
            File tmp = new File(Nv153LocConv.tmpDir(ac), System.currentTimeMillis() + "." + ext);
            Nv153LocConv.Saved saved = null; Nv122.Song song = null; String err = null; boolean noAudio = false;
            try {
                Nv153LocConv.encodeUriOpts(ac, v.uri, v.name, v.durMs, tmp, title, null, format, kbps, vbrQ, new Nv153LocConv.Prog() { public void on(final int p) {
                    NvUtil.MAIN.post(new Runnable() { public void run() {
                        if (p < 0) return;
                        bar.setIndeterminate(false); bar.setProgress(p); pc.setText(p + "%");
                    }});
                }}, cancel);
                if (cancel.get()) throw new InterruptedException("cancel");
                long dur = v.durMs;
                saved = Nv153LocConv.toMusic(ac, tmp, name, title, dur, Nv325Pure.mimeFor(format));
                if (forProject) {
                    if (saved.msId < 0) throw new java.io.IOException("not indexed");
                    String id = "LOCAL_" + saved.msId;
                    if (saved.existed || format != Nv325Pure.FORMAT_MP3) tmp.delete(); else Nv153LocConv.adopt(ac, tmp, id);   // WAV: projectFile copies it as .wav later
                    String cover = null;
                    try { cover = thumb(ac, v); } catch (Throwable ignored) {}
                    song = new Nv122.Song(id, title, "", cover, (int) Math.max(0, Math.round(dur / 1000.0)));
                }
            } catch (InterruptedException e) {
                err = "";
            } catch (Nv153LocConv.NoAudio e) {
                noAudio = true;
            } catch (Throwable e) {
                Log.w(TAG, "153 convert", e);
                err = e.getMessage() == null ? e.getClass().getSimpleName() : Nv149LmLib.ellip(e.getMessage(), 60);
            } finally {
                tmp.delete();
                BUSY.set(false);
            }
            Nv149LmLib.dirty = true;
            try { Nv149LmLib.reload(ac); } catch (Throwable ignored) {}   // the new MP3 shows up in Musik lokal › Lagu
            final Nv153LocConv.Saved fs = saved; final Nv122.Song fsong = song; final String fe = err; final boolean fna = noAudio;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                Nv120Pl.dismiss(d);
                if (cancel.get() || "".equals(fe)) { NvUtil.toast(t("loc153_canceled")); return; }
                if (fna) { NvUtil.toast(t("loc153_noaudio")); return; }
                if (fe != null || fs == null) { NvUtil.toast(f("loc153_fail", fe == null ? "?" : fe)); return; }
                NvUtil.toast(fs.existed ? f("loc153_existed", fs.name) : f("loc153_saved", fs.name));
                if (done != null) try { done.on(fs, fsong); } catch (Throwable t) { Log.w(TAG, "done", t); }
            }});
        }}, "nv153-conv").start();
    }

    // =================================================================== project song file (called from Nv122.load)
    static boolean isDevice(String id) { return Nv153LocPure.isDeviceId(id); }

    static File projectFile(Context c, String id, Nv121Audio.Prog prog, AtomicBoolean cancel) throws Exception {
        return Nv153LocConv.projectFile(c, id, prog, cancel);
    }

    // =================================================================== Buat Proyek › Pilih lagu › Perangkat
    static int pickSub;   // 0 Lagu, 1 Video (remembered while the app runs)

    /** Fills the picker list for the Perangkat chip (Lagu | Video split + rows). gen = the picker's generation counter. */
    static void pickerFill(final Activity a, final Nv120.Th th, final Nv122Ui ui, final LinearLayout list, final String query,
                           final Nv120List.Cb<Nv122.Song> pick, final Dialog d, final Runnable reload, final int[] gen) {
        final int my = ++gen[0];
        list.removeAllViews();
        // Lagu | Video segmented switch (glyph-marked so it never reads as a second "Lagu" chip)
        LinearLayout seg = new LinearLayout(a);
        seg.setPadding(ui.dp(16), ui.dp(4), ui.dp(16), ui.dp(8));
        String[] lab = {"\u266A  " + t("loc153_sub_songs"), "\u25B6  " + t("loc153_videos")};
        for (int i = 0; i < 2; i++) {
            final int k = i;
            TextView s = ui.pill(lab[i], pickSub == i);
            s.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (pickSub != k) { pickSub = k; reload.run(); } } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ui.dp(38), 1f);
            if (i == 0) lp.rightMargin = ui.dp(6); else lp.leftMargin = ui.dp(6);
            seg.addView(s, lp);
        }
        list.addView(seg);
        final TextView msg = Nv120.tv(a, t("pj122_loading"), 14, th.fg2, false);
        msg.setPadding(ui.dp(20), ui.dp(12), ui.dp(20), ui.dp(12));
        list.addView(msg);
        if (pickSub == 0) pickerSongs(a, th, ui, list, msg, query, pick, d, gen, my);
        else pickerVideos(a, th, ui, list, msg, query, pick, d, gen, my);
    }

    static LinearLayout actionRow(Activity a, Nv122Ui ui, LinearLayout list) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(ui.dp(16), 0, ui.dp(16), ui.dp(8));
        list.addView(r);
        return r;
    }

    static void pickerSongs(final Activity a, final Nv120.Th th, final Nv122Ui ui, final LinearLayout list, final TextView msg, final String query,
                            final Nv120List.Cb<Nv122.Song> pick, final Dialog d, final int[] gen, final int my) {
        if (!Nv149LmLib.hasPerm(a)) {
            msg.setText(t("lm149_perm_d"));
            LinearLayout r = actionRow(a, ui, list);
            ui.chip(r, t("lm149_perm_b"), true, new View.OnClickListener() { public void onClick(View v) { Nv149Lm.Perm.ask(a); } });
            return;
        }
        if (!Nv149LmLib.loaded || Nv149LmLib.dirty) { Nv149LmLib.reload(a); if (!Nv149LmLib.loaded) return; }   // listener refreshes
        final List<Nv149LmLib.Song> all = Nv149LmLib.SONGS;
        new Thread(new Runnable() { public void run() {
            final List<Nv149LmLib.Song> l = new ArrayList<Nv149LmLib.Song>();
            for (Nv149LmLib.Song s : all) {
                if (s.srv != null) continue;   // device + picked folders only, never network servers
                if (query.length() == 0 || Nv149LmPure.match(query, s.title, s.artist, s.album, s.name)) l.add(s);
                if (l.size() >= 500) break;
            }
            for (int i = 0; i < l.size() && i < 40; i++) try { Nv149LmLib.cover(a, l.get(i)); } catch (Throwable ignored) {}
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (my != gen[0] || !d.isShowing()) return;
                if (l.isEmpty()) { msg.setText(t(all.isEmpty() ? "lm149_empty" : "pj122_empty")); return; }
                list.removeView(msg);
                for (final Nv149LmLib.Song s : l) {
                    String sub = s.artistLabel() + (s.durMs > 0 ? " • " + Nv120.dur(s.durMs / 1000) : "");
                    String cov = s.cover != null && s.cover.length() > 0 ? s.cover : null;
                    list.addView(Nv120Pl.libRow(a, th, cov, s.title == null ? s.name : s.title, sub, false, new View.OnClickListener() { public void onClick(View v) {
                        Nv149LmLib.IO.execute(new Runnable() { public void run() {
                            String c = null;
                            try { c = Nv149LmLib.cover(a, s); } catch (Throwable ignored) {}
                            String ar = s.artist == null || "<unknown>".equals(s.artist) ? "" : s.artist;
                            final Nv122.Song song = new Nv122.Song(s.id, s.title == null ? Nv149LmPure.titleFromFile(s.name) : s.title, ar, c,
                                    (int) Math.max(0, Math.round(s.durMs / 1000.0)));
                            NvUtil.MAIN.post(new Runnable() { public void run() { if (d.isShowing()) pick.on(song); } });
                        }});
                    }}));
                }
            }});
        }}, "nv153-pick").start();
    }

    static void pickerVideos(final Activity a, final Nv120.Th th, final Nv122Ui ui, final LinearLayout list, final TextView msg, final String query,
                             final Nv120List.Cb<Nv122.Song> pick, final Dialog d, final int[] gen, final int my) {
        final Done done = new Done() { public void on(Nv153LocConv.Saved s, Nv122.Song song) { if (song != null && d.isShowing()) pick.on(song); } };
        LinearLayout r = actionRow(a, ui, list);
        if (!hasVPerm(a)) {
            msg.setText(t("loc153_vperm_d"));
            ui.chip(r, t("lm149_perm_b"), true, new View.OnClickListener() { public void onClick(View v) { Perm.ask(a, vperm()); } });
        }
        ui.chip(r, t("loc153_pick_file"), false, new View.OnClickListener() { public void onClick(View v) { Pick.ask(a, true, done); } });
        if (!hasVPerm(a)) return;
        new Thread(new Runnable() { public void run() {
            final List<Vid> all = scanVideos(a.getApplicationContext());
            VIDEOS = all; vLoaded = true; vDirty = false;
            final List<Vid> l = new ArrayList<Vid>();
            for (Vid v : all) {
                if (query.length() == 0 || Nv149LmPure.match(query, v.name, v.folder)) l.add(v);
                if (l.size() >= 500) break;
            }
            for (int i = 0; i < l.size() && i < 40; i++) try { thumb(a, l.get(i)); } catch (Throwable ignored) {}
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (my != gen[0] || !d.isShowing()) return;
                if (l.isEmpty()) { msg.setText(t(all.isEmpty() ? "loc153_no_videos" : "pj122_empty")); return; }
                msg.setText(t("loc153_convert_d"));
                msg.setTextSize(12);
                for (final Vid v : l) {
                    String th0 = v.thumb != null && v.thumb.length() > 0 ? v.thumb : null;
                    list.addView(Nv120Pl.libRow(a, th, th0, v.title(), Nv153LocPure.videoSub(v.durMs, v.size, v.folder), false, new View.OnClickListener() { public void onClick(View x) {
                        convert(a, v, true, done);
                    }}));
                }
            }});
        }}, "nv153-pickv").start();
    }

    // =================================================================== Perpustakaan › Musik lokal › Video tab (called from Nv149Lm.Screen)
    static void lmRefresh(final Nv149Lm.Screen s, List<Nv149Lm.Item> items, String q) {
        final Activity a = s.a;
        s.head.setText(t("lm149_title"));
        if (!hasVPerm(a)) {
            s.message(t("loc153_vperm_d"));
            s.action(t("lm149_perm_b"), true, new View.OnClickListener() { public void onClick(View v) { Perm.ask(a, vperm()); } });
            s.action(t("lm149_perm_set"), false, new View.OnClickListener() { public void onClick(View v) {
                try { a.startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName()))); } catch (Throwable ignored) {}
            }});
            s.action(t("loc153_pick_file"), false, new View.OnClickListener() { public void onClick(View v) { Pick.ask(a, false, null); } });
            return;
        }
        if (!vLoaded || vDirty) vReload(a);
        if (!vLoaded) { s.message(t("lm149_loading")); return; }
        s.action(t("loc153_pick_file"), false, new View.OnClickListener() { public void onClick(View v) { Pick.ask(a, false, null); } });
        for (Vid v : VIDEOS) {
            if (q.length() > 0 && !Nv149LmPure.match(q, v.name, v.folder)) continue;
            Nv149Lm.Item it = new Nv149Lm.Item();
            it.kind = Nv149Lm.K_VIDEO; it.vid = v; it.title = v.title();
            it.sub = Nv153LocPure.videoSub(v.durMs, v.size, v.folder);
            items.add(it);
        }
        if (items.isEmpty()) s.message(t(VIDEOS.isEmpty() ? "loc153_no_videos" : "lm149_empty_dir"));
    }

    /** Row tap / ⋮ on a video: Konversi ke MP3 · Buka dengan aplikasi lain. */
    static void lmMore(final Activity a, final Vid v) {
        final Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(0, dp(a, 14), 0, dp(a, 14));
        TextView h = Nv120.one(a, v.title(), 17f, th.fg, true);
        h.setPadding(dp(a, 20), 0, dp(a, 20), dp(a, 8));
        c.addView(h);
        final Dialog[] d = new Dialog[1];
        c.addView(Nv120Pl.row(a, th, "note", t("loc325_convert"), t("loc153_convert_d"), new View.OnClickListener() { public void onClick(View x) {
            Nv120Pl.dismiss(d[0]); convert(a, v, false, null);
        }}, true));
        c.addView(Nv120Pl.row(a, th, "play", t("loc153_open"), null, new View.OnClickListener() { public void onClick(View x) {
            Nv120Pl.dismiss(d[0]);
            try {
                Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(v.uri, "video/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                a.startActivity(Intent.createChooser(i, t("loc153_open")));
            } catch (Throwable t2) { Log.w(TAG, "open", t2); }
        }}));
        d[0] = Nv120Pl.sheet(a, th, c);
        d[0].show();
    }

    // =================================================================== headless fragments
    /** Runtime permission (video). */
    public static final class Perm extends android.app.Fragment {
        static final int RQ = 0x4E97;
        public Perm() {}
        static void ask(Activity a, String perm) {
            if (a == null) return;
            try {
                Perm p = new Perm();
                android.os.Bundle b = new android.os.Bundle(); b.putString("p", perm); p.setArguments(b);
                a.getFragmentManager().beginTransaction().add(p, "nv153perm").commitAllowingStateLoss();
            } catch (Throwable t) { Log.w(TAG, "perm", t); }
        }
        String perm() { android.os.Bundle b = getArguments(); return b == null ? vperm() : b.getString("p", vperm()); }
        @Override public void onCreate(android.os.Bundle b) {
            super.onCreate(b);
            if (b != null) return;
            try { requestPermissions(new String[]{perm()}, RQ); } catch (Throwable t) { Log.w(TAG, "perm req", t); done(); }
        }
        @Override public void onRequestPermissionsResult(int rq, String[] p, int[] r) {
            Activity a = getActivity();
            if (a != null) {
                if (hasVPerm(a)) { vDirty = true; vReload(a); }
                else if (!shouldShowRequestPermissionRationale(perm())) {
                    try { a.startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName()))); } catch (Throwable ignored) {}
                }
            }
            done();
        }
        void done() { try { getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss(); } catch (Throwable ignored) {} }
    }

    /** System file picker for one video (no permission), then the same converter. */
    public static final class Pick extends android.app.Fragment {
        static final int RQ = 0x4E98;
        static boolean project; static Done cb;   // a single picker at a time
        public Pick() {}
        static void ask(Activity a, boolean forProject, Done done) {
            if (a == null) return;
            project = forProject; cb = done;
            try { a.getFragmentManager().beginTransaction().add(new Pick(), "nv153pick").commitAllowingStateLoss(); } catch (Throwable t) { Log.w(TAG, "pick", t); }
        }
        @Override public void onCreate(android.os.Bundle b) {
            super.onCreate(b);
            if (b != null) return;
            try {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("video/*");
                startActivityForResult(i, RQ);
            } catch (Throwable t) { Log.w(TAG, "pick open", t); done(); }
        }
        @Override public void onActivityResult(int rq, int res, Intent data) {
            super.onActivityResult(rq, res, data);
            final Uri u = data == null ? null : data.getData();
            final Activity a = getActivity();
            final boolean pj = project; final Done d = cb;
            cb = null;
            done();
            if (rq != RQ || res != Activity.RESULT_OK || u == null || a == null) return;
            Nv149LmLib.IO.execute(new Runnable() { public void run() {
                final Vid v = fromDoc(a.getApplicationContext(), u);
                NvUtil.MAIN.post(new Runnable() { public void run() { convert(a, v, pj, d); } });
            }});
        }
        void done() { try { getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss(); } catch (Throwable ignored) {} }
    }
}
