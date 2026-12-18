package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.drawable.ColorDrawable;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import com.metrolist.music.MainActivity;
import com.metrolist.music.models.MediaMetadata;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONObject;

/**
 * 256 (Nova 2026-12-16 15:13): Share TikTok / Instagram / YouTube -> NovarioN.
 * Alur nyata, semua jalur existing:
 *   1. Teks/link share masuk (Nv113Share eksternal, atau entri "NovarioN" di
 *      MainActivity lewat Nv147Rc.share) -> dialog progres + Batal.
 *   2. Audio diunduh Pengunduh Video existing (Nv181Dl.resolve; format audio
 *      langsung bila ada, selain itu video <=480p; 257: hasil apa pun
 *      dinormalisasi Nv181Dl.extractAudio jadi .m4a bersih PTS rapi).
 *      Platform menolak (403/login/privat) -> alasan
 *      jujur ditampilkan, tidak ada file palsu.
 *   3. File disimpan PERSISTEN dua tempat: internal app
 *      (filesDir/nv256/, tidak bergantung video asal — asal dihapus pun tetap)
 *      dan Music/NovarioN via MediaStore (masuk Perpustakaan > Musik lokal,
 *      id LOCAL_ jalur content:// normal, 257 bukan lagi nvl:m: FFmpeg).
 *   4. Langsung diputar lewat antrean player existing (Nv120.playAll ->
 *      MusicService: background + lockscreen existing) lalu sheet A-B Loop
 *      existing (Nv149Ab.show) dibuka di atasnya: tandai A/B, loop potongan.
 * Share link yang sama lagi memakai salinan tersimpan (dedupe prefs), tanpa
 * unduh ulang. Back/Chord/Api Petir tidak disentuh.
 */
public final class Nv256Share {
    private Nv256Share() {}
    static final String TAG = "Nv256Share";
    public static final String EXTRA_INTERNAL = "nv256_internal";   // Bagi ke teman (Nv176Player)

    static {
        Nv105T.p("sh256_t", "Save audio & A-B loop", "Simpan audio & A-B loop", "Audio + boucle A-B",
                "Hang mentése + A-B ismétlés", "音声保存 + A-B ループ", "儲存音訊 + A-B 循環");
        Nv105T.p("sh256_reading", "Reading the %s link…", "Membaca tautan %s…", "Lecture du lien %s…",
                "%s link olvasása…", "%s リンクを読み込み中…", "讀取 %s 連結中…");
        Nv105T.p("sh256_downloading", "Downloading audio… %d%%", "Mengunduh audio… %d%%",
                "Téléchargement audio… %d%%", "Hang letöltése… %d%%", "音声をダウンロード中… %d%%",
                "下載音訊中… %d%%");
        Nv105T.p("sh256_extracting", "Extracting the audio…", "Mengambil audionya…",
                "Extraction de l'audio…", "Hang kinyerése…", "音声を取り出し中…", "擷取音訊中…");
        Nv105T.p("sh256_saving", "Saving to this phone…", "Menyimpan ke HP ini…",
                "Enregistrement sur ce téléphone…", "Mentés a telefonra…", "この端末に保存中…",
                "儲存到這支手機中…");
        Nv105T.p("sh256_saved", "Saved on this phone (Music/NovarioN) — stays even if the original is deleted",
                "Tersimpan di HP ini (Music/NovarioN) — tetap ada walau video asal dihapus",
                "Enregistré sur ce téléphone — reste même si l'original est supprimé",
                "Mentve a telefonra — akkor is megmarad, ha az eredetit törlik",
                "この端末に保存しました — 元が削除されても残ります",
                "已儲存到這支手機 — 原影片刪除後仍保留");
        Nv105T.p("sh256_already", "Already saved on this phone — playing it",
                "Sudah tersimpan di HP ini — langsung diputar",
                "Déjà enregistré — lecture", "Már mentve van — lejátszás",
                "保存済み — 再生します", "已儲存 — 直接播放");
        Nv105T.p("sh256_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("sh256_cancelled", "Cancelled — nothing saved", "Dibatalkan — tidak ada yang disimpan",
                "Annulé — rien d'enregistré", "Megszakítva — semmi sem mentve",
                "キャンセル — 保存されていません", "已取消 — 未儲存");
        Nv105T.p("sh256_badlink", "That share has no TikTok / Instagram / YouTube link",
                "Share itu tidak berisi tautan TikTok / Instagram / YouTube",
                "Ce partage ne contient aucun lien TikTok / Instagram / YouTube",
                "Ebben a megosztásban nincs TikTok / Instagram / YouTube link",
                "この共有には TikTok / Instagram / YouTube リンクがありません",
                "此分享沒有 TikTok / Instagram / YouTube 連結");
        Nv105T.p("sh256_fail_403", "%s refused the download (403). The post may be restricted — try the app's own share/download, or another link.",
                "%s menolak unduhan (403). Postingannya mungkin dibatasi — coba share/unduh dari aplikasinya, atau tautan lain.",
                "%s a refusé le téléchargement (403).", "%s elutasította a letöltést (403).",
                "%s がダウンロードを拒否しました (403)。", "%s 拒絕下載 (403)。");
        Nv105T.p("sh256_fail_login", "%s asks for login for this post, so its audio can't be saved here.",
                "%s meminta login untuk postingan ini, jadi audionya tidak bisa disimpan di sini.",
                "%s demande une connexion pour ce contenu.", "%s bejelentkezést kér ehhez a poszthoz.",
                "%s はこの投稿にログインを求めています。", "%s 要求登入才能看此內容。");
        Nv105T.p("sh256_fail_private", "That %s post is private, so its audio can't be saved here.",
                "Postingan %s itu privat, jadi audionya tidak bisa disimpan di sini.",
                "Ce contenu %s est privé.", "Ez a %s poszt privát.",
                "その %s 投稿は非公開です。", "該 %s 內容為私人。");
        Nv105T.p("sh256_fail_gone", "That %s post is gone (deleted or moved), so there is nothing to save.",
                "Postingan %s itu sudah tidak ada (dihapus/dipindah), jadi tidak ada yang bisa disimpan.",
                "Ce contenu %s n'existe plus.", "Ez a %s poszt már nem létezik.",
                "その %s 投稿はもうありません。", "該 %s 內容已不存在。");
        Nv105T.p("sh256_fail_noaudio", "That %s video has no audio track to save.",
                "Video %s itu tidak punya trek audio untuk disimpan.",
                "Cette vidéo %s n'a pas de piste audio.", "Ennek a %s videónak nincs hangsávja.",
                "その %s 動画には音声トラックがありません。", "該 %s 影片沒有音訊軌。");
        Nv105T.p("sh256_fail_toobig", "That %s audio is too large to save here (over 300 MB).",
                "Audio %s itu terlalu besar untuk disimpan di sini (di atas 300 MB).",
                "Cet audio %s est trop volumineux.", "Ez a %s hang túl nagy.",
                "その %s 音声は大きすぎます。", "該 %s 音訊太大。");
        Nv105T.p("sh256_fail_network", "Network problem while saving from %s — check the connection and share it again.",
                "Masalah jaringan saat menyimpan dari %s — cek koneksi lalu share lagi.",
                "Problème réseau avec %s.", "Hálózati hiba (%s).",
                "%s からの保存中にネットワークエラー。", "從 %s 儲存時網路出問題。");
        Nv105T.p("sh256_fail_none", "No downloadable audio found on that %s link. It may be private, login-walled, or %s changed its page.",
                "Tidak ada audio yang bisa diunduh dari tautan %s itu. Mungkin privat, butuh login, atau %s mengubah halamannya.",
                "Aucun audio téléchargeable sur ce lien %s.", "Nincs letölthető hang ezen a %s linken.",
                "この %s リンクからダウンロードできる音声がありません。", "此 %s 連結找不到可下載的音訊。");
        Nv105T.p("sh256_playfail", "Saved in Music/NovarioN — open Musik lokal to play it",
                "Tersimpan di Music/NovarioN — buka Musik lokal untuk memutarnya",
                "Enregistré — ouvrez la musique locale", "Mentve — nyisd meg a Helyi zenét",
                "保存しました — ローカル音楽から再生", "已儲存 — 從本機音樂播放");
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }

    static final AtomicBoolean BUSY = new AtomicBoolean();

    /**
     * Titik masuk share eksternal. finishAfter: tutup activity pemanggil
     * (Nv113Share) sesudah selesai/batal; false untuk MainActivity.
     */
    public static void handle(final Activity a, String text, String subject, final boolean finishAfter) {
        final String url = Nv256SharePure.urlOf(text);
        final String site = Nv256SharePure.siteOf(url);
        if (a == null) return;
        if (site.length() == 0) {
            Toast.makeText(a, t("sh256_badlink"), Toast.LENGTH_LONG).show();
            if (finishAfter) a.finish();
            return;
        }
        if (!BUSY.compareAndSet(false, true)) {
            Toast.makeText(a, f("sh256_reading", Nv256SharePure.siteLabel(site)), Toast.LENGTH_SHORT).show();
            if (finishAfter) a.finish();
            return;
        }
        final Nv120.Th th = Nv120.th(a);
        final AtomicBoolean cancel = new AtomicBoolean();
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Nv120.dp(a, 22), Nv120.dp(a, 20), Nv120.dp(a, 22), Nv120.dp(a, 16));
        col.setBackground(Nv120.box(th.card, Nv120.dp(a, 24), th.line, 1));
        col.addView(Nv120.tv(a, t("sh256_t"), 18f, th.fg, true));
        final TextView status = Nv120.tv(a, f("sh256_reading", Nv256SharePure.siteLabel(site)), 14f, th.fg2, false);
        status.setPadding(0, Nv120.dp(a, 8), 0, Nv120.dp(a, 10));
        col.addView(status);
        final ProgressBar bar = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100); bar.setIndeterminate(true);
        try {
            bar.setProgressTintList(android.content.res.ColorStateList.valueOf(th.acc));
            bar.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(th.acc));
        } catch (Throwable ignored) {}
        col.addView(bar, new LinearLayout.LayoutParams(-1, Nv120.dp(a, 8)));
        TextView btn = Nv120.tv(a, t("sh256_cancel"), 15f, th.accFg, true);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(Nv120.dp(a, 18), Nv120.dp(a, 10), Nv120.dp(a, 18), Nv120.dp(a, 10));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2);
        bl.gravity = Gravity.END; bl.topMargin = Nv120.dp(a, 14);
        col.addView(btn, bl);
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setContentView(col);
        d.setCanceledOnTouchOutside(false);
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawable(new ColorDrawable(0));
            d.getWindow().setLayout(Math.round(a.getResources().getDisplayMetrics().widthPixels * 0.88f),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        final Runnable close = new Runnable() { public void run() {
            try { d.dismiss(); } catch (Throwable ignored) {}
            if (finishAfter && !a.isFinishing()) a.finish();
        }};
        btn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            cancel.set(true);
            status.setText(t("sh256_cancelled"));
        }});
        d.setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
            public void onCancel(android.content.DialogInterface x) { cancel.set(true); }
        });
        try { d.show(); } catch (Throwable e) { BUSY.set(false); if (finishAfter) a.finish(); return; }

        final Context app = a.getApplicationContext();
        final String subj = subject;
        new Thread(new Runnable() { public void run() {
            Saved saved = null;
            String fail = null;
            try {
                saved = cached(app, url);
                if (saved != null) {
                    post(status, t("sh256_already"));
                } else {
                    saved = download(app, url, site, subj, cancel, status, bar);
                }
            } catch (Throwable e) {
                Log.w(TAG, "256 share", e);
                fail = failText(site, e);
            } finally {
                BUSY.set(false);
            }
            final Saved fs = saved;
            final String ff = fail;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (cancel.get() && fs == null) {
                    Toast.makeText(app, t("sh256_cancelled"), Toast.LENGTH_SHORT).show();
                    close.run();
                    return;
                }
                if (fs == null) {
                    Toast.makeText(app, ff == null ? f("sh256_fail_none", Nv256SharePure.siteLabel(site),
                            Nv256SharePure.siteLabel(site)) : ff, Toast.LENGTH_LONG).show();
                    close.run();
                    return;
                }
                Toast.makeText(app, t("sh256_saved"), Toast.LENGTH_LONG).show();
                // 257: scan Musik lokal (MediaStore+SAF+tag) ditunda 4 dtk —
                // dulu jalan persis saat lagu mulai diputar, berebut I/O/CPU
                // dengan decoder di HP kentang = awal lagu macet-macetan.
                try {
                    Nv149LmLib.dirty = true;
                    NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                        try { Nv149LmLib.reload(app); } catch (Throwable ignored) {}
                    }}, 4000);
                } catch (Throwable ignored) {}
                // buka app utama (player + MusicService), tutup dialog/share,
                // lalu putar + buka A-B begitu player siap
                try {
                    Intent i = new Intent(app, MainActivity.class);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                            | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    app.startActivity(i);
                } catch (Throwable e) { Log.w(TAG, "256 main", e); }
                close.run();
                playThenAb(fs, 0);
            }});
        }}, "nv256-share").start();
    }

    static void post(final TextView status, final String s) {
        NvUtil.MAIN.post(new Runnable() { public void run() { try { status.setText(s); } catch (Throwable ignored) {} } });
    }

    static String failText(String site, Throwable e) {
        String msg = e == null ? "" : String.valueOf(e.getMessage());
        String kind = Nv256SharePure.failKind(0, msg + " " + (e == null ? "" : e.getClass().getSimpleName()));
        String label = Nv256SharePure.siteLabel(site);
        if ("cancelled".equals(kind)) return t("sh256_cancelled");
        if ("http403".equals(kind)) return f("sh256_fail_403", label);
        if ("login".equals(kind)) return f("sh256_fail_login", label);
        if ("private".equals(kind)) return f("sh256_fail_private", label);
        if ("gone".equals(kind)) return f("sh256_fail_gone", label);
        if ("noaudio".equals(kind)) return f("sh256_fail_noaudio", label);
        if ("toobig".equals(kind)) return f("sh256_fail_toobig", label);
        if ("network".equals(kind)) return f("sh256_fail_network", label);
        return f("sh256_fail_none", label, label);
    }

    static final class Saved {
        long msId; String title, artist, ext; long durMs;
    }

    /** Salinan tersimpan untuk link ini, bila file MediaStore-nya masih ada. */
    static Saved cached(Context c, String url) {
        try {
            String raw = NvCtx.prefs().getString(Nv256SharePure.keyOf(url), "");
            if (raw.length() == 0) return null;
            JSONObject o = new JSONObject(raw);
            // 257: salinan sebelum normalisasi bisa macet-macetan (fMP4/TS/PTS
            // lompat) — share ulang sekali mengunduh salinan bersih, sesudah
            // itu dedupe jalan lagi seperti biasa.
            if (o.optInt("v", 0) < 257) return null;
            long msId = o.optLong("ms", -1);
            if (msId < 0 || !msExists(c, msId)) return null;
            Saved s = new Saved();
            s.msId = msId;
            s.title = o.optString("t", "NovarioN");
            s.artist = o.optString("a", "");
            s.ext = o.optString("e", "m4a");
            s.durMs = o.optLong("d", 0);
            return s;
        } catch (Throwable t) { return null; }
    }

    static boolean msExists(Context c, long msId) {
        Cursor cu = null;
        try {
            cu = c.getContentResolver().query(
                    ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, msId),
                    new String[]{MediaStore.MediaColumns._ID}, null, null, null);
            return cu != null && cu.moveToFirst();
        } catch (Throwable t) { return false; }
        finally { if (cu != null) cu.close(); }
    }

    /** Blocking (thread sendiri): resolve -> unduh audio -> simpan persisten. */
    static Saved download(Context c, String url, String site, String subject,
                          final AtomicBoolean cancel, final TextView status, final ProgressBar bar) throws Exception {
        Nv181Dl.Result r = Nv181Dl.resolve(url);
        if (cancel.get()) throw new Exception("cancelled");
        if (r == null || r.formats.isEmpty()) {
            String note = r == null ? "" : r.note;
            throw new Exception(note.length() > 0 ? note : "none");
        }
        String title = Nv256SharePure.titleOf(r.title, subject, site);
        Nv181Pure.Fmt audio = Nv183Pure.pickAudio(r.formats);
        Nv181Pure.Fmt fmt = audio != null ? audio : Nv183Pure.pickForQuality(r.formats, 480);
        if (fmt == null) throw new Exception("none");
        Nv181Dl.Prog prog = new Nv181Dl.Prog() {
            public void on(final int pct, long done, long total) {
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    try {
                        if (pct >= 0) {
                            bar.setIndeterminate(false); bar.setProgress(pct);
                            status.setText(f("sh256_downloading", pct));
                        } else {
                            bar.setIndeterminate(true);
                            status.setText(f("sh256_downloading", 0).replace(" 0%", "…"));
                        }
                    } catch (Throwable ignored) {}
                }});
            }
            public boolean cancelled() { return cancel.get(); }
        };
        File got = Nv181Dl.downloadToFile(c, fmt, 300L * 1024 * 1024, prog);
        File audioFile = got;
        String ext = fmt.ext();
        String mime = fmt.mime == null ? "audio/mp4" : fmt.mime.split(";")[0].trim();
        try {
            // 257 fix macet-macetan: SELALU normalisasi jadi .m4a bersih
            // (remux PTS rapi / re-encode AAC), bukan hanya dari video. Dulu
            // format audio langsung disimpan mentah: fMP4/DASH YouTube, .ts
            // HLS berkedok .mp3/.m4a, edit-list TikTok — container/timestamp
            // itulah yang membuat decoder stall berulang. Gagal normalisasi
            // tapi file asal terbaca -> simpan asal (jujur, seperti dulu),
            // bukan gagal total.
            post(status, t("sh256_extracting"));
            try {
                File clean = Nv181Dl.extractAudio(c, got);
                long cleanDur = durationMs(clean);
                long srcDur = durationMs(got);
                if (cleanDur <= 0 || (srcDur > 4000 && cleanDur < srcDur / 2)) {
                    clean.delete();
                    throw new Exception("normalised too short");
                }
                audioFile = clean;
                ext = "m4a"; mime = "audio/mp4";
            } catch (Throwable normFail) {
                Log.w(TAG, "257 normalisasi gagal, simpan asal", normFail);
                if (durationMs(got) <= 0 && audio == null) throw new Exception("no audio track");
                audioFile = got;
            }
            if (cancel.get()) throw new Exception("cancelled");
            post(status, t("sh256_saving"));
            long durMs = durationMs(audioFile);
            if (durMs <= 0 && r.durMs > 0) durMs = r.durMs;
            String name = Nv256SharePure.fileName(title, site, ext);
            saveInternal(c, audioFile, Nv256SharePure.keyOf(url) + "." + ext);
            long msId = saveToMusic(c, audioFile, name, title, Nv256SharePure.siteLabel(site), mime, durMs);
            Saved s = new Saved();
            s.msId = msId; s.title = title; s.artist = Nv256SharePure.siteLabel(site);
            s.ext = ext; s.durMs = durMs;
            try {
                JSONObject o = new JSONObject().put("ms", msId).put("t", title)
                        .put("a", s.artist).put("e", ext).put("d", durMs).put("u", url).put("v", 257);
                NvCtx.prefs().edit().putString(Nv256SharePure.keyOf(url), o.toString()).apply();
            } catch (Throwable ignored) {}
            return s;
        } finally {
            try { got.delete(); } catch (Throwable ignored) {}
            if (audioFile != got) try { audioFile.delete(); } catch (Throwable ignored) {}
        }
    }

    static long durationMs(File f) {
        MediaMetadataRetriever m = new MediaMetadataRetriever();
        try {
            m.setDataSource(f.getAbsolutePath());
            String d = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            return d == null ? 0 : Long.parseLong(d);
        } catch (Throwable t) { return 0; }
        finally { try { m.release(); } catch (Throwable ignored) {} }
    }

    /** Salinan internal app (filesDir/nv256): persisten, tak bergantung sumber/MediaStore. */
    static File saveInternal(Context c, File src, String name) throws Exception {
        File dir = new File(c.getFilesDir(), "nv256");
        if (!dir.exists()) dir.mkdirs();
        File dst = new File(dir, name);
        copy(src, dst);
        return dst;
    }

    static void copy(File src, File dst) throws Exception {
        InputStream in = new FileInputStream(src);
        FileOutputStream out = new FileOutputStream(dst);
        try {
            byte[] b = new byte[65536]; int n;
            while ((n = in.read(b)) > 0) out.write(b, 0, n);
            out.flush();
            try { out.getFD().sync(); } catch (Throwable ignored) {}   // 257: benar-benar di disk sebelum diputar
        } finally { in.close(); out.close(); }
    }

    /** Music/NovarioN via MediaStore (tanpa izin baru); balikan mediaStoreId. */
    static long saveToMusic(Context c, File src, String name, String title,
                            String artist, String mime, long durMs) throws Exception {
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/NovarioN");
            v.put(MediaStore.MediaColumns.TITLE, title);
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            if (durMs > 0) v.put(MediaStore.MediaColumns.DURATION, durMs);
            try { v.put(MediaStore.Audio.Media.ARTIST, artist); } catch (Throwable ignored) {}
            Uri uri = c.getContentResolver().insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, v);
            if (uri == null) throw new Exception("MediaStore insert failed");
            try {
                OutputStream out = c.getContentResolver().openOutputStream(uri);
                if (out == null) throw new Exception("no stream");
                InputStream in = new FileInputStream(src);
                try {
                    byte[] b = new byte[65536]; int n;
                    while ((n = in.read(b)) > 0) out.write(b, 0, n);
                    out.flush();
                    if (out instanceof FileOutputStream)
                        try { ((FileOutputStream) out).getFD().sync(); } catch (Throwable ignored) {}
                } finally { in.close(); out.close(); }
                ContentValues v2 = new ContentValues();
                v2.put(MediaStore.MediaColumns.IS_PENDING, 0);
                c.getContentResolver().update(uri, v2, null, null);
                long id = ContentUris.parseId(uri);
                waitIndexed(c, id);   // 257: tunggu baris+ukuran terbaca sebelum diputar
                return id;
            } catch (Exception e) {
                try { c.getContentResolver().delete(uri, null, null); } catch (Throwable ignored) {}
                throw e;
            }
        }
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "NovarioN");
        if (!dir.exists()) dir.mkdirs();
        File dst = new File(dir, name);
        copy(src, dst);
        final long[] id = {-1};
        final Object lock = new Object();
        try {
            android.media.MediaScannerConnection.scanFile(c, new String[]{dst.getAbsolutePath()},
                    new String[]{mime}, new android.media.MediaScannerConnection.OnScanCompletedListener() {
                        public void onScanCompleted(String path, Uri uri) {
                            synchronized (lock) {
                                if (uri != null) try { id[0] = ContentUris.parseId(uri); } catch (Throwable ignored) {}
                                lock.notifyAll();
                            }
                        }
                    });
            synchronized (lock) { if (id[0] < 0) lock.wait(8000); }
        } catch (Throwable ignored) {}
        if (id[0] < 0) throw new Exception("not indexed");
        return id[0];
    }

    /** 257 (thread unduh): tunggu sebentar sampai baris MediaStore terbaca berukuran >0. */
    static void waitIndexed(Context c, long msId) {
        for (int i = 0; i < 10; i++) {
            Cursor cu = null;
            try {
                cu = c.getContentResolver().query(
                        ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, msId),
                        new String[]{MediaStore.MediaColumns.SIZE}, null, null, null);
                if (cu != null && cu.moveToFirst() && cu.getLong(0) > 0) return;
            } catch (Throwable ignored) {
            } finally { if (cu != null) cu.close(); }
            try { Thread.sleep(200); } catch (Throwable ignored) { return; }
        }
    }

    /**
     * Main thread, coba berkala s.d. ~20 dtk: player siap -> putar lagu lokal;
     * lagu itu jadi current -> buka sheet A-B Loop. Gagal: jujur, file tetap
     * tersimpan di Musik lokal.
     */
    static void playThenAb(final Saved s, final int attempt) {
        Activity act = Nv120.act();
        boolean mainReady = act instanceof MainActivity && Nv120.pc() != null;
        if (!mainReady) {
            if (attempt >= 40) { toastSaved(); return; }
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() { playThenAb(s, attempt + 1); } }, 500);
            return;
        }
        String id = Nv256SharePure.playId(s.msId, s.ext);
        String cur = null;
        try { cur = Nv149Ab.curId(Nv149Ab.player()); } catch (Throwable ignored) {}
        if (!id.equals(cur)) {
            if (id.equals(playedId) && System.currentTimeMillis() - playedAt < 15000) {
                if (attempt >= 60) { toastSaved(); return; }
                NvUtil.MAIN.postDelayed(new Runnable() { public void run() { playThenAb(s, attempt + 1); } }, 500);
                return;
            }
            playedId = id; playedAt = System.currentTimeMillis(); matchedAt = 0;
            List<MediaMetadata.Artist> ar = new ArrayList<MediaMetadata.Artist>();
            if (s.artist != null && s.artist.length() > 0)
                ar.add(new MediaMetadata.Artist(null, s.artist));
            MediaMetadata md = new MediaMetadata(id, s.title, ar,
                    s.durMs > 0 ? (int) (s.durMs / 1000) : -1, null, null,
                    (String) null, (String) null, false, (String) null, (String) null,
                    (String) null, false, (String) null);
            List<MediaMetadata> l = new ArrayList<MediaMetadata>();
            l.add(md);
            Nv120.playAll(s.title, l, 0, false);
            if (attempt >= 60) { toastSaved(); return; }
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() { playThenAb(s, attempt + 1); } }, 500);
            return;
        }
        // 257: sheet A-B dibuka sesudah lagu benar-benar bunyi, bukan saat
        // masih buffering — bangun sheet+lirik di main thread persis saat
        // decoder mulai = awal macet. Cadangan 4 dtk bila user pause duluan.
        if (matchedAt == 0) matchedAt = System.currentTimeMillis();
        boolean playing = false;
        try {
            androidx.media3.exoplayer.ExoPlayerImpl p = Nv149Ab.player();
            playing = p != null && (p.isPlaying() || p.getPlaybackState() == 3);
        } catch (Throwable ignored) {}
        if (!playing && System.currentTimeMillis() - matchedAt < 4000 && attempt < 60) {
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() { playThenAb(s, attempt + 1); } }, 500);
            return;
        }
        matchedAt = 0;
        // sudah diputar MusicService (background/lockscreen existing): buka A-B
        try { Nv149Ab.show(act, -1); } catch (Throwable e) { Log.w(TAG, "256 ab", e); }
    }

    static volatile String playedId;
    static volatile long playedAt;
    static volatile long matchedAt;   // 257: sejak lagu share jadi current

    static void toastSaved() {
        try {
            Context c = Nv120.ctx();
            if (c != null) Toast.makeText(c, t("sh256_playfail"), Toast.LENGTH_LONG).show();
        } catch (Throwable ignored) {}
    }
}
