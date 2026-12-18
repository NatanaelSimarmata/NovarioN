package com.novarion.app.nv;

import android.content.Context;
import android.content.Intent;
import android.media.AudioFormat;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.Build;
import android.os.Process;
import android.util.Log;

import com.metrolist.music.models.MediaMetadata;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * NovarioN 260: BTC chord model pack — download / status / analysis client.
 * Mirrors the Smart AutoMix pack (Nv259Beat): the model downloads separately
 * (APK size unchanged), SHA-256 pinned in Nv260BtcPure and verified on every
 * download, the ONNX Runtime + engine jar are shared with the AI pack, and
 * inference runs in the ":nvai" process (Nv131AiSvc mode "btc").
 *
 * Audio access: the song file comes from Nv121Audio.fetch — the downloaded
 * copy when present, otherwise a temporary download through the app's own
 * downloader that is removed afterwards (the lyric-video path). It is
 * decoded by the 295 fast path (native FFmpeg when the container allows,
 * else batched MediaCodec), mixed to mono and resampled to 22050 Hz
 * streaming, chunk by chunk. That means analysing a song that is not downloaded uses
 * roughly one song download of data; the chord panel says so before it
 * starts. No audio leaves the phone.
 *
 * 280: the chord-btc-1 release was never published (404), so the download
 * no longer depends on it. The official upstream checkpoint (MIT, pinned
 * commit + SHA-256) is downloaded and its tensor bytes are spliced on the
 * phone into the weightless ONNX skeleton asset; the result must hash to
 * the proven export's MODEL_SHA or it is discarded (Nv260BtcPure.splice).
 * The release URL remains only as a fallback. Licence text: upstream raw.
 */
public final class Nv260Btc {
    private Nv260Btc() {}

    static final String TAG = "Nv260Btc";
    static final int MAX_SEC = 12 * 60;   // analysis cap; longer songs fall back to AI

    static {
        Nv105T.p("btc260_dl", "Download BTC chord model (%1$s)", "Unduh model chord BTC (%1$s)",
                "Télécharger le modèle d'accords BTC (%1$s)", "BTC akkordmodell letöltése (%1$s)",
                "BTC コードモデルをダウンロード (%1$s)", "下载 BTC 和弦模型 (%1$s)");
        Nv105T.p("btc260_have", "BTC chord model downloaded ✓ · delete",
                "Model chord BTC terunduh ✓ · hapus", "Modèle BTC téléchargé ✓ · supprimer",
                "BTC modell letöltve ✓ · törlés", "BTC モデル済み ✓ · 削除", "BTC 模型已下载 ✓ · 删除");
        Nv105T.p("btc260_prog", "Downloading BTC model… %1$d%% · cancel",
                "Mengunduh model BTC… %1$d%% · batal", "Téléchargement BTC… %1$d %% · annuler",
                "BTC letöltése… %1$d%% · mégse", "BTC ダウンロード中… %1$d%% · キャンセル",
                "下载 BTC 中… %1$d%% · 取消");
        Nv105T.p("btc260_na", "BTC chord model is not available yet",
                "Model chord BTC belum tersedia", "Modèle BTC pas encore disponible",
                "A BTC modell még nem érhető el", "BTC モデルはまだ利用できません", "BTC 模型尚不可用");
        Nv105T.p("btc260_label", "Chords from the audio itself (BTC model) · may still be inaccurate",
                "Chord dari audio lagunya (model BTC) · bisa tetap tidak akurat",
                "Accords depuis l'audio (modèle BTC) · peuvent rester inexacts",
                "Akkordok a hangból (BTC modell) · pontatlan lehet",
                "音声からのコード (BTC) · 不正確な場合があります",
                "和弦来自音频本身 (BTC 模型) · 仍可能不准确");
        Nv105T.p("btc260_working", "Listening to the song for chords (BTC)…",
                "Mendengarkan lagu untuk chord (BTC)…",
                "Écoute du morceau pour les accords (BTC)…",
                "Dal elemzése akkordokhoz (BTC)…", "コード解析中 (BTC)…", "正在分析歌曲和弦 (BTC)…");
        Nv105T.p("btc260_make", "Make chords from audio (BTC, no AI quota)",
                "Buat chord dari audio (BTC, tanpa jatah AI)",
                "Accords depuis l'audio (BTC, sans quota IA)",
                "Akkordok hangból (BTC, AI-keret nélkül)",
                "音声からコード作成 (BTC、AI枠不要)", "从音频生成和弦 (BTC，不用 AI 额度)");
        Nv105T.p("btc260_remake", "Remake from audio (BTC)", "Buat ulang dari audio (BTC)",
                "Refaire depuis l'audio (BTC)", "Újra hangból (BTC)",
                "音声から作り直す (BTC)", "从音频重新生成 (BTC)");
        Nv105T.p("btc260_nosync", "BTC needs synced lyrics to place chords on lines",
                "BTC butuh lirik tersinkron untuk menempel chord ke baris",
                "BTC exige des paroles synchronisées", "A BTC-hez szinkronizált dalszöveg kell",
                "BTC には同期歌詞が必要です", "BTC 需要同步歌词");
        Nv105T.p("btc280_err404", "BTC model is not on the server yet (404) — try again later",
                "Model BTC belum ada di server (404) — coba lagi nanti",
                "Modèle BTC absent du serveur (404) — réessayez plus tard",
                "A BTC modell még nincs a szerveren (404) — próbáld később",
                "BTC モデルがサーバーにありません (404) — 後で再試行",
                "BTC 模型尚未在服务器上 (404) — 请稍后再试");
        Nv105T.p("btc280_errhash", "BTC download did not match its checksum — file discarded, try again",
                "Unduhan BTC tidak cocok checksum-nya — berkas dibuang, coba lagi",
                "Téléchargement BTC: somme de contrôle incorrecte — fichier rejeté",
                "A BTC letöltés ellenőrző összege nem egyezik — fájl eldobva",
                "BTC のチェックサム不一致 — ファイルを破棄しました",
                "BTC 下载校验和不匹配 — 文件已丢弃，请重试");
        Nv105T.p("btc260_fail", "BTC could not analyse this song — the AI path is still available",
                "BTC gagal menganalisis lagu ini — jalur AI tetap bisa dipakai",
                "BTC n'a pas pu analyser — la voie IA reste disponible",
                "A BTC nem tudta elemezni — az AI út elérhető",
                "BTC 解析失敗 — AI 方式は利用できます", "BTC 分析失败 — 仍可用 AI 方式");
        // 290: honest stage progress + specific failure reasons (Nova: panel
        // sat on one static "listening" line until the song changed, then
        // only a generic failure). % is appended by the panel only when the
        // stage really reports one.
        Nv105T.p("btc290_fetch", "Downloading the song audio for BTC…",
                "Mengunduh audio lagu untuk BTC…", "Téléchargement de l'audio pour BTC…",
                "Dal hangjának letöltése BTC-hez…", "BTC 用に曲の音声をダウンロード中…",
                "正在为 BTC 下载歌曲音频…");
        Nv105T.p("btc290_decode", "Reading the song audio (BTC)…",
                "Membaca audio lagu (BTC)…", "Lecture de l'audio (BTC)…",
                "Dal hangjának olvasása (BTC)…", "曲の音声を読み込み中 (BTC)…",
                "正在读取歌曲音频 (BTC)…");
        Nv105T.p("btc290_model", "Analysing chords from the audio (BTC)…",
                "Menganalisis chord dari audio (BTC)…", "Analyse des accords depuis l'audio (BTC)…",
                "Akkordok elemzése a hangból (BTC)…", "音声からコードを解析中 (BTC)…",
                "正在从音频分析 (BTC)…");
        Nv105T.p("btc290_fallback", "Continuing automatically with AI/web chords…",
                "Melanjutkan otomatis ke chord AI/web…",
                "Poursuite automatique avec les accords IA/web…",
                "Automatikus folytatás AI/web akkordokkal…",
                "自動で AI/web コードに切り替え中…", "自动改用 AI/网络和弦…");
        Nv105T.p("btc290_err_notready", "The BTC model is not fully installed",
                "Model BTC belum terpasang lengkap", "Le modèle BTC n'est pas entièrement installé",
                "A BTC modell nincs teljesen telepítve", "BTC モデルが完全に入っていません",
                "BTC 模型未完整安装");
        Nv105T.p("btc290_err_busy", "BTC is still analysing another song",
                "BTC masih menganalisis lagu lain", "BTC analyse encore un autre morceau",
                "A BTC még egy másik dalt elemez", "BTC は別の曲を解析中です",
                "BTC 仍在分析另一首歌");
        Nv105T.p("btc290_err_toolong", "This song is too long for BTC (max 12 minutes)",
                "Lagu ini terlalu panjang untuk BTC (maks 12 menit)",
                "Morceau trop long pour BTC (max 12 minutes)",
                "Ez a dal túl hosszú a BTC-hez (max 12 perc)",
                "この曲は BTC には長すぎます (最大12分)", "这首歌对 BTC 太长了 (最多12分钟)");
        Nv105T.p("btc290_err_fetch", "The song audio could not be downloaded for BTC",
                "Audio lagu gagal diunduh untuk BTC",
                "L'audio n'a pas pu être téléchargé pour BTC",
                "A dal hangja nem tölthető le a BTC-hez", "BTC 用の音声をダウンロードできませんでした",
                "无法为 BTC 下载歌曲音频");
        Nv105T.p("btc290_err_fetchtimeout", "Downloading the song audio took too long for BTC",
                "Unduhan audio lagu terlalu lama untuk BTC",
                "Le téléchargement de l'audio a pris trop longtemps pour BTC",
                "A dal hangjának letöltése túl sokáig tartott a BTC-hez",
                "BTC 用の音声ダウンロードに時間がかかりすぎました",
                "为 BTC 下载歌曲音频耗时太长");
        Nv105T.p("btc290_err_decode", "The song audio could not be read for BTC",
                "Audio lagu gagal dibaca untuk BTC", "L'audio n'a pas pu être lu pour BTC",
                "A dal hangja nem olvasható a BTC-hez", "BTC 用の音声を読み取れませんでした",
                "无法为 BTC 读取歌曲音频");
        Nv105T.p("btc290_err_decodetimeout", "Reading the song audio took too long for BTC",
                "Membaca audio lagu terlalu lama untuk BTC",
                "La lecture de l'audio a pris trop longtemps pour BTC",
                "A dal hangjának olvasása túl sokáig tartott a BTC-hez",
                "BTC 用の音声読み取りに時間がかかりすぎました",
                "为 BTC 读取歌曲音频耗时太长");
        Nv105T.p("btc290_err_short", "Only a short piece of the song audio could be read for BTC",
                "Audio lagu yang terbaca terlalu pendek untuk BTC",
                "Seul un court extrait de l'audio a pu être lu pour BTC",
                "A dal hangjából csak egy rövid rész olvasható a BTC-hez",
                "BTC 用に読めた音声が短すぎます", "为 BTC 读到的歌曲音频太短");
        Nv105T.p("btc290_err_model", "The BTC model failed on this audio",
                "Model BTC gagal menganalisis audio ini", "Le modèle BTC a échoué sur cet audio",
                "A BTC modell hibázott ezen a hangon", "BTC モデルがこの音声で失敗しました",
                "BTC 模型分析这段音频失败");
        Nv105T.p("btc290_err_modeltimeout", "BTC analysis took too long and was stopped",
                "Analisis BTC terlalu lama dan dihentikan",
                "L'analyse BTC a pris trop longtemps et a été arrêtée",
                "A BTC elemzés túl sokáig tartott, leállítva",
                "BTC 解析に時間がかかりすぎたため停止しました", "BTC 分析耗时太长，已停止");
        Nv105T.p("btc290_err_stall", "The BTC model stopped responding and was stopped",
                "Model BTC berhenti merespons dan dihentikan",
                "Le modèle BTC ne répondait plus et a été arrêté",
                "A BTC modell nem válaszolt, leállítva",
                "BTC モデルが応答しなくなったため停止しました", "BTC 模型无响应，已停止");
        Nv105T.p("btc290_err_sheet", "BTC did not find enough chords in this song",
                "BTC tidak menemukan chord yang cukup di lagu ini",
                "BTC n'a pas trouvé assez d'accords dans ce morceau",
                "A BTC nem talált elég akkordot ebben a dalban",
                "BTC はこの曲で十分なコードを見つけられませんでした",
                "BTC 在这首歌里没有找到足够的和弦");
    }

    static String t(String k) { return Nv105T.t(k); }

    static File dir(Context c) { File d = new File(c.getFilesDir(), "nv260btc"); d.mkdirs(); return d; }
    static File modelFile(Context c) { return new File(dir(c), Nv260BtcPure.MODEL_FILE); }

    /** Installed + sha-verified model file, or null (also null while unpinned). */
    static File locateModel(Context c) {
        if (c == null || !Nv260BtcPure.MODEL_PINNED) return null;
        File x = modelFile(c);
        if (!x.exists() || x.length() != Nv260BtcPure.MODEL_SIZE) return null;
        return Nv138Ai.verified(c, x, Nv260BtcPure.MODEL_SHA) ? x : null;
    }

    public static boolean ready(Context c) {
        return Nv260BtcPure.MODEL_PINNED && Nv132Pack.supported()
                && locateModel(c) != null && Nv259Beat.runtime(c) != null;
    }

    /** 262: model file on disk at the exact pinned size (even if the shared engine is missing). */
    static boolean modelFilePresent(Context c) {
        if (c == null || !Nv260BtcPure.MODEL_PINNED) return false;
        File x = modelFile(c);
        return x.exists() && x.length() == Nv260BtcPure.MODEL_SIZE;
    }

    /** 262: storage actually used by this model + its licence (exact bytes). */
    static long installedBytes(Context c) {
        long s = 0;
        File x = modelFile(c);
        if (x.exists()) s += x.length();
        File lic = new File(dir(c), Nv260BtcPure.LICENSE_FILE);
        if (lic.exists() && modelFilePresent(c)) s += lic.length();
        return s;
    }

    /** Exact bytes still to download (280: upstream checkpoint wire size +
     *  licence + shared runtime when missing; the installed ONNX is larger
     *  than the checkpoint because the skeleton graph comes from the APK). */
    static long needBytes(Context c) {
        long s = 0;
        if (locateModel(c) == null) s += Nv260BtcPure.CKPT_SIZE;
        File lic = new File(dir(c), Nv260BtcPure.LICENSE_FILE);
        if (!lic.exists() || lic.length() != Nv260BtcPure.LICENSE_SIZE) s += Nv260BtcPure.LICENSE_SIZE;
        try {
            Nv138Ai.Man m = Nv138Ai.man(c);
            for (Nv138Ai.FileE fe : m.rt) if (Nv138Ai.locate(c, fe) == null) s += fe.size;
            Nv138Ai.FileE eng = m.engines.get("v2");
            if (eng != null && Nv138Ai.locate(c, eng) == null) s += eng.size;
        } catch (Throwable ignored) {}
        return s;
    }

    // ------------------------------------------------------------------ download / delete
    static volatile Nv259Beat.Job job;
    public interface Cb { void done(boolean ok); }

    public static boolean downloading() { return job != null; }
    public static int downloadPct() { Nv259Beat.Job j = job; return j == null ? 0 : j.pct; }
    public static void cancelDownload() { Nv259Beat.Job j = job; if (j != null) j.cancel.set(true); }

    public static void download(final Context c, final Cb cb) {
        if (!Nv260BtcPure.MODEL_PINNED || job != null) return;
        // 262: one AI download at a time — all of them write the same shared runtime files
        if (Nv138Ai.job != null || Nv259Beat.job != null || Nv264Amura.downloading()) { NvUtil.toast(Nv105T.t("ai262_wait")); return; }
        if (!Nv132Pack.supported()) { NvUtil.toast(Nv259Beat.t("bt259_na")); return; }
        final Nv259Beat.Job j = new Nv259Beat.Job(1);
        job = j;
        dlErr = 0;
        final Context ac = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        new Thread(new Runnable() { public void run() {
            boolean ok = false;
            try {
                Nv138Ai.Man m = Nv138Ai.man(ac);
                List<Nv138Ai.FileE> todo = new ArrayList<Nv138Ai.FileE>();
                for (Nv138Ai.FileE fe : m.rt) if (Nv138Ai.locate(ac, fe) == null) todo.add(fe);
                Nv138Ai.FileE eng = m.engines.get("v2");
                if (eng != null && Nv138Ai.locate(ac, eng) == null) todo.add(eng);
                long total = needBytes(ac), done = 0;
                File packDir = Nv138Ai.dir2(ac);
                for (Nv138Ai.FileE fe : todo) {
                    Nv259Beat.fetchVerified(ac, fe, packDir, j, done, total);
                    done += fe.size;
                }
                if (locateModel(ac) == null) {
                    // 280 primary: official upstream checkpoint -> splice
                    // into the skeleton asset -> byte-exact proven ONNX.
                    File ckPart = new File(dir(ac), Nv260BtcPure.CKPT_FILE + ".part");
                    int r = fetchClassified(Nv260BtcPure.CKPT_URL, ckPart,
                            Nv260BtcPure.CKPT_SIZE, Nv260BtcPure.CKPT_SHA, j, done, total, 3);
                    boolean installed = r == 0 && installFromCheckpoint(ac, ckPart);
                    if (installed) {
                        done += Nv260BtcPure.CKPT_SIZE;
                    } else {
                        // Fallback: Nova's release asset, if it ever exists.
                        Log.w(TAG, "upstream BTC path failed r=" + r + ", trying release");
                        File mPart = new File(dir(ac), Nv260BtcPure.MODEL_FILE + ".part");
                        int r2 = fetchClassified(Nv260BtcPure.MODEL_URL, mPart,
                                Nv260BtcPure.MODEL_SIZE, Nv260BtcPure.MODEL_SHA, j, done, total, 2);
                        if (r2 != 0 || !installPart(ac, mPart, modelFile(ac), Nv260BtcPure.MODEL_SHA)) {
                            dlErr = (r == 3 || r2 == 3) ? 3
                                    : (r == 1 && r2 == 1) ? 1 : 2;
                            throw new Exception("btc model download r=" + r + " r2=" + r2);
                        }
                        done += Nv260BtcPure.CKPT_SIZE;   // progress denominator is the primary wire size
                    }
                }
                File lic = new File(dir(ac), Nv260BtcPure.LICENSE_FILE);
                if (!lic.exists() || lic.length() != Nv260BtcPure.LICENSE_SIZE) {
                    File licPart = new File(dir(ac), Nv260BtcPure.LICENSE_FILE + ".part");
                    int r = fetchClassified(Nv260BtcPure.LICENSE_URL, licPart,
                            Nv260BtcPure.LICENSE_SIZE, Nv260BtcPure.LICENSE_SHA, j, done, total, 2);
                    if (r != 0) r = fetchClassified(Nv260BtcPure.LICENSE_URL_FALLBACK, licPart,
                            Nv260BtcPure.LICENSE_SIZE, Nv260BtcPure.LICENSE_SHA, j, done, total, 1);
                    if (r != 0 || !installPart(ac, licPart, lic, Nv260BtcPure.LICENSE_SHA))
                        throw new Exception("btc licence download r=" + r);
                }
                ok = ready(ac);
            } catch (InterruptedException ie) {
                Log.i(TAG, "download cancelled");
            } catch (Throwable ex) {
                Log.w(TAG, "download", ex);
            }
            final boolean fok = ok, cancelled = j.cancel.get();
            job = null;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (!cancelled) NvUtil.toast(fok
                        ? Nv105T.f("bt259_ok", Nv260BtcPure.MODEL_NAME)
                        : t(dlErr == 1 ? "btc280_err404"
                                : dlErr == 3 ? "btc280_errhash" : "bt259_fail"));
                if (cb != null) try { cb.done(fok); } catch (Throwable ignored) {}
            }});
        }}, "nv260-dl").start();
    }


    // ------------------------------------------------------------------ 280 download helpers
    /** Last download error class: 0 none, 1 http 4xx (not published), 2 network/other, 3 hash. */
    static volatile int dlErr;

    /**
     * One hash-pinned file with resume, classified failure (Amura-270 style,
     * no blind 5x retry on 404): returns 0 ok (part verified), 1 http 4xx,
     * 2 transient/network after attempts, 3 size/hash mismatch (part deleted).
     */
    static int fetchClassified(String url, File part, long size, String sha,
                               Nv259Beat.Job j, long done0, long total, int attempts) throws Exception {
        int last = 2;
        for (int attempt = 0; attempt < attempts; attempt++) {
            if (j.cancel.get()) throw new InterruptedException("cancel");
            if (attempt > 0) Thread.sleep(1500L * attempt);
            Nv138Ai.Job prog = new Nv138Ai.Job("nv280");
            try {
                Nv138Ai.fetch(url, part, size, new long[]{done0, Math.max(1, total)}, prog, false);
            } catch (InterruptedException ie) { throw ie; }
            catch (Throwable ex) {
                String m = String.valueOf(ex.getMessage());
                Log.w(TAG, "fetch " + url + " #" + attempt + ": " + m);
                if (m.startsWith("http 4")) return 1;   // not published: no retry, caller falls back
                last = 2;
                continue;
            } finally { j.pct = prog.pct; }
            if (part.length() != size || !sha.equals(Nv132Pack.sha(part))) {
                Log.w(TAG, "sha mismatch " + part.getName());
                part.delete();
                return 3;
            }
            return 0;
        }
        return last;
    }

    /** Rename a verified .part into place and cache its verification. */
    static boolean installPart(Context ac, File part, File fin, String sha) {
        try {
            fin.setWritable(true); fin.delete();
            if (!part.renameTo(fin)) return false;
            Nv138Ai.verified(ac, fin, sha);
            return true;
        } catch (Throwable t) { Log.w(TAG, "installPart", t); return false; }
    }

    static byte[] readAll(InputStream is, long max) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] b = new byte[1 << 16];
        int n;
        while ((n = is.read(b)) > 0) {
            bos.write(b, 0, n);
            if (bos.size() > max) throw new Exception("too big");
        }
        return bos.toByteArray();
    }

    /**
     * 280: verified checkpoint + skeleton asset -> byte-exact ONNX install.
     * Every stage is hash-pinned (checkpoint, skeleton gz, skeleton raw via
     * splice(), finished model); any mismatch discards and returns false so
     * the caller can try the release fallback. Checkpoint .part is removed
     * on success (it is not kept: 12 MB of dead weight).
     */
    static boolean installFromCheckpoint(Context ac, File ckPart) {
        try {
            byte[] ckpt;
            InputStream cis = new FileInputStream(ckPart);
            try { ckpt = readAll(cis, Nv260BtcPure.CKPT_SIZE); } finally { cis.close(); }
            byte[] gz;
            InputStream ais = ac.getAssets().open(Nv260BtcPure.SKELETON_ASSET);
            try { gz = readAll(ais, Nv260BtcPure.SKELETON_GZ_SIZE); } finally { ais.close(); }
            if (gz.length != Nv260BtcPure.SKELETON_GZ_SIZE
                    || !Nv260BtcPure.SKELETON_GZ_SHA.equals(Nv260BtcPure.sha256(gz))) {
                Log.w(TAG, "skeleton asset hash mismatch");
                return false;
            }
            byte[] skeleton;
            InputStream gis = new java.util.zip.GZIPInputStream(
                    new java.io.ByteArrayInputStream(gz));
            try { skeleton = readAll(gis, Nv260BtcPure.MODEL_SIZE); } finally { gis.close(); }
            byte[] model = Nv260BtcPure.splice(skeleton, ckpt);
            ckpt = null; skeleton = null; gz = null;   // free ~25 MB before writing
            if (model == null) { Log.w(TAG, "splice failed"); return false; }
            File tmp = new File(dir(ac), Nv260BtcPure.MODEL_FILE + ".tmp");
            FileOutputStream os = new FileOutputStream(tmp);
            try { os.write(model); } finally { os.close(); }
            if (tmp.length() != Nv260BtcPure.MODEL_SIZE
                    || !Nv260BtcPure.MODEL_SHA.equals(Nv132Pack.sha(tmp))) {
                tmp.delete();
                return false;
            }
            if (!installPart(ac, tmp, modelFile(ac), Nv260BtcPure.MODEL_SHA)) return false;
            ckPart.delete();
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "installFromCheckpoint", t);
            return false;
        }
    }

    public static void delete(Context c) {
        File x = modelFile(c);
        if (x.exists()) { x.setWritable(true); x.delete(); }
        new File(dir(c), Nv260BtcPure.MODEL_FILE + ".part").delete();
        new File(dir(c), Nv260BtcPure.CKPT_FILE + ".part").delete();
        new File(dir(c), Nv260BtcPure.MODEL_FILE + ".tmp").delete();
        NvUtil.toast(Nv105T.f("bt259_del", Nv260BtcPure.MODEL_NAME));
    }

    // ------------------------------------------------------------------ analysis
    static final AtomicBoolean ANALYSING = new AtomicBoolean();

    // 290: bounded stages with honest progress and specific errors.
    // 295: the 290 fixed caps were themselves the bug on Nova's phone --
    // Teardrop (329 s) decoded at ~3.5x realtime through the shared
    // one-buffer-in/one-buffer-out MediaCodec loop, hit the fixed 30 s
    // decode cap at 32%, and fell back to AI even though BTC was visibly
    // progressing and Nova had chosen it explicitly. Worse, behind decode
    // sat a whole-song double-precision sinc resample (71.7 s for 329 s
    // at 48 kHz on the host bench, qa295) with no progress at all.
    // Now: budgets scale with song length and split into a generous
    // absolute cap + a no-progress stall limit per stage
    // (Nv260BtcPure.budgetsMs), decode is a BTC-local fast path (native
    // FFmpeg when the container allows it, otherwise a batched
    // non-realtime MediaCodec loop preferring a software decoder), and
    // mono mix + resample to 22050 Hz stream during decode through the
    // polyphase table resampler. A progressing stage is never cut;
    // fallback to AI/web happens only on genuine failure (stall, cap,
    // unreadable audio), with the specific reason kept (290 behaviour).
    public static final int ERR_NONE = 0, ERR_NOT_READY = 1, ERR_BUSY = 2,
            ERR_TOO_LONG = 3, ERR_FETCH = 4, ERR_FETCH_TIMEOUT = 5,
            ERR_DECODE = 6, ERR_SHORT = 7, ERR_MODEL = 8,
            ERR_MODEL_TIMEOUT = 9, ERR_STALL = 10, ERR_SHEET = 11,
            ERR_CANCELLED = 12, ERR_UNKNOWN = 13, ERR_DECODE_TIMEOUT = 14;
    static volatile int lastError = ERR_NONE;

    /** Reason of the last analyse() that returned null (ERR_*), for the panel. */
    public static int lastError() { return lastError; }

    /** i18n key of the specific message for an ERR_* code. */
    public static String errKey(int err) {
        switch (err) {
            case ERR_NOT_READY: return "btc290_err_notready";
            case ERR_BUSY: return "btc290_err_busy";
            case ERR_TOO_LONG: return "btc290_err_toolong";
            case ERR_FETCH: return "btc290_err_fetch";
            case ERR_FETCH_TIMEOUT: return "btc290_err_fetchtimeout";
            case ERR_DECODE: return "btc290_err_decode";
            case ERR_SHORT: return "btc290_err_short";
            case ERR_MODEL: return "btc290_err_model";
            case ERR_MODEL_TIMEOUT: return "btc290_err_modeltimeout";
            case ERR_STALL: return "btc290_err_stall";
            case ERR_SHEET: return "btc290_err_sheet";
            case ERR_DECODE_TIMEOUT: return "btc290_err_decodetimeout";
            default: return "btc260_fail";
        }
    }

    public interface Prog { void at(String stage, int pct); }

    /**
     * Analyse one song's audio with BTC. Blocks — call off the main thread.
     * Returns chord segments, or null on any failure with lastError() set to
     * the specific reason (caller falls back to the web/AI path and says so).
     * One analysis at a time. prog stages: "fetch"/"decode"/"model", pct
     * 0..100 when the stage really knows it, -1 when it does not (never a
     * made-up percentage). Bounded by Nv260BtcPure.budgetsMs end to end.
     */
    public static List<Nv260BtcPure.Seg> analyse(Context c, MediaMetadata meta,
                                                 final AtomicBoolean cancel, final Prog prog) {
        lastError = ERR_NONE;
        if (c == null || meta == null || meta.id == null || !ready(c)) {
            lastError = ERR_NOT_READY; return null;
        }
        if (meta.duration > MAX_SEC) { lastError = ERR_TOO_LONG; return null; }
        if (!ANALYSING.compareAndSet(false, true)) { lastError = ERR_BUSY; return null; }
        // Nova explicitly asked for this analysis: run at normal priority,
        // not background (the :nvai engine thread does the same, 295).
        try { Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT); }
        catch (Throwable ignored) {}
        final long[] budget = Nv260BtcPure.budgetsMs(meta.duration);
        final long t0 = System.currentTimeMillis();
        final long totalDeadline = t0 + budget[0];
        // Merged cancel: the caller's flag OR the current stage's absolute
        // cap OR its no-progress stall limit. fetch/decode only understand
        // an AtomicBoolean, so a watcher folds the stage limits into one;
        // analyse() re-arms it per stage and stage code beats on real
        // progress (download % moved, audio frames decoded).
        final AtomicBoolean merged = new AtomicBoolean();
        final AtomicBoolean finished = new AtomicBoolean();
        final long[] stageAbs = { totalDeadline };
        final long[] stageStall = { budget[5] };
        final long[] lastBeat = { t0 };
        final int[] stageGen = { 0 };
        final int[] timeoutKind = { 0 };   // 1 = absolute cap, 2 = stall
        Thread watcher = new Thread(new Runnable() { public void run() {
            while (!finished.get()) {
                int gen = stageGen[0];
                long now = System.currentTimeMillis();
                int kind = 0;
                if (now > stageAbs[0]) kind = 1;
                else if (now - lastBeat[0] > stageStall[0]) kind = 2;
                if ((cancel != null && cancel.get()) || kind != 0) {
                    if (gen == stageGen[0]) {
                        if (kind != 0) timeoutKind[0] = kind;
                        merged.set(true);
                    }
                }
                try { Thread.sleep(200); } catch (InterruptedException ie) { return; }
            }
        } }, "nv295btc-watch");
        watcher.setDaemon(true);
        watcher.start();
        try {
            // One retry: a stale/truncated cached src- copy (Nv121Audio
            // returns any non-empty src-<id> file forever, and copySpans
            // writes it non-atomically) must not poison every later attempt
            // — delete it and fetch fresh once, inside the same budget.
            for (int attempt = 0; attempt < 2; attempt++) {
                if (cancel != null && cancel.get()) { lastError = ERR_CANCELLED; return null; }
                File src;
                long fetchT0 = System.currentTimeMillis();
                try {
                    if (prog != null) prog.at("fetch", -1);
                    armStage(stageGen, stageAbs, stageStall, lastBeat, timeoutKind,
                            merged, Math.min(totalDeadline, fetchT0 + budget[1]), budget[2]);
                    final int[] lastFetchPct = { -2 };
                    src = Nv121Audio.fetch(c, meta.id, meta, new Nv121Audio.Prog() {
                        public void on(int pct) {
                            if (pct != lastFetchPct[0]) {
                                lastFetchPct[0] = pct;
                                lastBeat[0] = System.currentTimeMillis();
                            }
                            if (prog != null) prog.at("fetch", pct);
                        }
                    }, merged);
                } catch (InterruptedException ie) {
                    lastError = (cancel != null && cancel.get()) ? ERR_CANCELLED : ERR_FETCH_TIMEOUT;
                    Log.w(TAG, "analyse fetch stopped err=" + lastError
                            + " kind=" + timeoutKind[0]
                            + " after " + (System.currentTimeMillis() - t0) + "ms id=" + meta.id);
                    return null;
                } catch (Throwable e) {
                    String m = String.valueOf(e.getMessage());
                    lastError = "TIMEOUT".equals(m) ? ERR_FETCH_TIMEOUT : ERR_FETCH;
                    Log.w(TAG, "analyse fetch " + m + " id=" + meta.id, e);
                    return null;
                }
                if (cancel != null && cancel.get()) { lastError = ERR_CANCELLED; return null; }
                long decodeT0 = System.currentTimeMillis();
                if (prog != null) prog.at("decode", -1);
                armStage(stageGen, stageAbs, stageStall, lastBeat, timeoutKind,
                        merged, Math.min(totalDeadline, decodeT0 + budget[3]), budget[4]);
                Decoded dec = null;
                Throwable decodeErr = null;
                try {
                    dec = decodeFast(src, meta.duration, merged, prog, lastBeat);
                } catch (Throwable e) { decodeErr = e; }
                long decodedSec = dec != null && dec.rate > 0 ? dec.frames / dec.rate : 0;
                int expectSec = meta.duration;
                // Too little audio read: either the file is truncated/stale
                // or the decode died. Retry once with a fresh fetch when
                // budget remains; otherwise fail specifically, never hang.
                boolean tooShort = dec == null || dec.rate <= 0
                        || dec.frames < dec.rate * 10L
                        || (expectSec > 30 && decodedSec < expectSec * 3L / 5L);
                if (decodeErr != null || tooShort) {
                    boolean timedOut = decodeErr instanceof InterruptedException
                            && !(cancel != null && cancel.get());
                    Log.w(TAG, "analyse decode attempt=" + attempt + " err=" + decodeErr
                            + " kind=" + timeoutKind[0]
                            + " decodedSec=" + decodedSec + " expectSec=" + expectSec
                            + " in " + (System.currentTimeMillis() - decodeT0)
                            + "ms id=" + meta.id);
                    if (cancel != null && cancel.get()) { lastError = ERR_CANCELLED; return null; }
                    if (attempt == 0 && !timedOut
                            && System.currentTimeMillis() + 60000 < totalDeadline) {
                        try { if (src != null) src.delete(); } catch (Throwable ignored) {}
                        continue;
                    }
                    lastError = timedOut ? ERR_DECODE_TIMEOUT
                            : (tooShort && decodeErr == null) ? ERR_SHORT : ERR_DECODE;
                    return null;
                }
                Log.i(TAG, "analyse decode ok path=" + dec.path + " rate=" + dec.rate
                        + " frames=" + dec.frames + " pcm22=" + dec.pcm.length
                        + " fetchMs=" + (decodeT0 - fetchT0)
                        + " decodeMs=" + (System.currentTimeMillis() - decodeT0)
                        + " id=" + meta.id);
                if (prog != null) prog.at("model", -1);
                armStage(stageGen, stageAbs, stageStall, lastBeat, timeoutKind,
                        merged, totalDeadline, budget[5]);
                long modelT0 = System.currentTimeMillis();
                List<Nv260BtcPure.Seg> segs = runModel(c, dec.pcm, cancel, prog,
                        totalDeadline, budget[5]);
                Log.i(TAG, "analyse done err=" + lastError + " segs="
                        + (segs == null ? 0 : segs.size())
                        + " modelMs=" + (System.currentTimeMillis() - modelT0)
                        + " totalMs=" + (System.currentTimeMillis() - t0)
                        + " id=" + meta.id);
                return segs;
            }
            lastError = ERR_UNKNOWN;
            return null;
        } catch (Throwable e) {
            Log.w(TAG, "analyse", e);
            if (lastError == ERR_NONE) lastError = ERR_UNKNOWN;
            return null;
        } finally {
            finished.set(true);
            ANALYSING.set(false);
        }
    }

    private static void armStage(int[] gen, long[] abs, long[] stall, long[] beat,
                                 int[] kind, AtomicBoolean merged,
                                 long absDeadline, long stallMs) {
        gen[0]++;
        abs[0] = absDeadline;
        stall[0] = stallMs;
        beat[0] = System.currentTimeMillis();
        kind[0] = 0;
        merged.set(false);
    }

    // ------------------------------------------------------------ 295 fast decode
    static final class Decoded {
        short[] pcm;      // mono 22050 Hz s16, ready for the engine
        long frames;      // input frames actually decoded
        int rate;         // input sample rate
        String path;      // "ffmpeg" / "mediacodec" (+codec name), for the log
    }

    /**
     * Decode the whole song to mono 22050 Hz, streaming. Native FFmpeg
     * (libnvff, already in the APK for DSD/ALAC) first when its demuxers
     * cover the container -- it decodes AAC/Opus-in-ogg/MP3/FLAC at many
     * times realtime with no vendor-codec pacing; its demuxer set has no
     * matroska, so webm/opus (and any FFmpeg failure) falls through to a
     * batched MediaCodec loop. Either way mono mix + resample happen per
     * chunk (Nv260BtcPure.Resampler), progress % is frames/duration, and
     * lastBeat moves on every decoded chunk for the stall watcher.
     */
    static Decoded decodeFast(File src, int expectSec, AtomicBoolean cancel,
                              Prog prog, long[] lastBeat) throws Exception {
        String name = src.getName().toLowerCase(java.util.Locale.ROOT);
        boolean ffContainer = name.endsWith(".m4a") || name.endsWith(".mp4")
                || name.endsWith(".aac") || name.endsWith(".mp3")
                || name.endsWith(".ogg") || name.endsWith(".opus")
                || name.endsWith(".flac") || name.endsWith(".wav")
                || name.endsWith(".caf") || name.endsWith(".wma");
        if (ffContainer) {
            try {
                Decoded d = decodeFfmpeg(src, expectSec, cancel, prog, lastBeat);
                if (d != null && d.rate > 0 && d.frames >= d.rate * 10L
                        && (expectSec <= 30 || d.frames / d.rate >= expectSec * 3L / 5L))
                    return d;
                Log.w(TAG, "ffmpeg decode short frames=" + (d == null ? -1 : d.frames)
                        + " rate=" + (d == null ? 0 : d.rate) + ", trying MediaCodec");
            } catch (InterruptedException ie) {
                throw ie;   // cancel / stall / cap: genuine stop, no second path
            } catch (Throwable e) {
                Log.w(TAG, "ffmpeg decode failed, trying MediaCodec", e);
            }
            if (cancel != null && cancel.get()) throw new InterruptedException("cancel");
        }
        return decodeMediaCodec(src, expectSec, cancel, prog, lastBeat);
    }

    /** Random-access file source for Nv149Ff (public interface, public methods). */
    static final class FileRa implements Nv149Ra {
        private final File f;
        private RandomAccessFile raf;
        FileRa(File f) { this.f = f; }
        public synchronized long length() throws java.io.IOException {
            if (raf == null) raf = new RandomAccessFile(f, "r");
            return raf.length();
        }
        public synchronized int read(long pos, byte[] b, int off, int len)
                throws java.io.IOException {
            if (raf == null) raf = new RandomAccessFile(f, "r");
            raf.seek(pos);
            return raf.read(b, off, len);
        }
        public String name() { return f.getName(); }
        public synchronized void close() {
            try { if (raf != null) raf.close(); } catch (Throwable ignored) {}
            raf = null;
        }
    }

    static Decoded decodeFfmpeg(File src, int expectSec, AtomicBoolean cancel,
                                Prog prog, long[] lastBeat) throws Exception {
        if (!Nv149Ff.available()) return null;
        // wav() publishes a Kualitas-audio label for the player; BTC must
        // not relabel the playing song, so save and restore it.
        String prevLabel = Nv149Ff.lastLabel();
        String ourLabel = null;
        Nv149Ra w = null;
        try {
            w = Nv149Ff.wav(new FileRa(src));
            ourLabel = Nv149Ff.lastLabel();
            if (w == null) return null;
            byte[] head = new byte[4096];
            int hn = 0;
            while (hn < head.length) {
                int r = w.read(hn, head, hn, head.length - hn);
                if (r <= 0) break;
                hn += r;
            }
            long[] fm = Nv153LocPure.wav(head, hn);
            if (fm == null) return null;
            int rate = (int) fm[0], ch = (int) fm[1], bits = (int) fm[2];
            long pos = fm[3], len = fm[4] < 0 ? Long.MAX_VALUE : fm[4];
            if (rate <= 0 || ch <= 0 || (bits != 16 && bits != 24 && bits != 32))
                return null;
            int bps = bits / 8, frameB = bps * ch;
            Nv260BtcPure.Resampler rs = new Nv260BtcPure.Resampler(rate);
            byte[] buf = new byte[256 * 1024];
            short[] chunk = new short[buf.length / Math.max(1, bps)];
            long frames = 0, done = 0;
            int lastPct = -1;
            long maxFrames = (long) MAX_SEC * rate;
            while (done < len && frames < maxFrames) {
                if (cancel != null && cancel.get())
                    throw new InterruptedException("cancel");
                int want = (int) Math.min(buf.length, len - done);
                int got = 0;
                while (got < want) {
                    int r = w.read(pos + done + got, buf, got, want - got);
                    if (r <= 0) break;
                    got += r;
                }
                int whole = got / frameB * frameB;
                if (whole <= 0) break;
                int samples = whole / bps;
                if (bits == 16) {
                    for (int i = 0; i < samples; i++)
                        chunk[i] = (short) ((buf[2 * i] & 255) | (buf[2 * i + 1] << 8));
                } else if (bits == 24) {
                    for (int i = 0; i < samples; i++)
                        chunk[i] = (short) (((buf[3 * i + 1] & 255)
                                | (buf[3 * i + 2] << 8)));
                } else {
                    for (int i = 0; i < samples; i++)
                        chunk[i] = (short) ((buf[4 * i + 2] & 255)
                                | (buf[4 * i + 3] << 8));
                }
                rs.pushShorts(chunk, samples, ch);
                frames += samples / ch;
                done += whole;
                lastBeat[0] = System.currentTimeMillis();
                if (prog != null && expectSec > 0) {
                    int pct = (int) Math.min(100, frames * 100 / ((long) expectSec * rate));
                    if (pct != lastPct) { lastPct = pct; prog.at("decode", pct); }
                }
                if (got < want) break;
            }
            Decoded d = new Decoded();
            d.pcm = rs.finish();
            d.frames = frames;
            d.rate = rate;
            d.path = "ffmpeg";
            return d;
        } finally {
            if (w != null) try { w.close(); } catch (Throwable ignored) {}
            // restore only if the label slot still holds ours (playback
            // may have published a newer label meanwhile)
            String cur = Nv149Ff.lastLabel();
            if (cur == null ? ourLabel == null : cur.equals(ourLabel)) {
                if (prevLabel != null) Nv149Ff.setLabel(prevLabel);
                else Nv149Ff.clearLabel();
            }
        }
    }

    /**
     * Batched synchronous MediaCodec decode. The shared Nv121Audio loop
     * feeds one input buffer then waits for one output buffer (10 ms
     * timeouts both ways), so the codec pipeline sits empty and every
     * ~20 ms audio frame costs a codec wakeup round-trip -- ~6 ms/frame
     * on Nova's phone, 3.5x realtime. Here all free input buffers are
     * filled first and all ready outputs drained, waiting only when
     * neither side can move; the format asks for non-realtime priority
     * (offline decode, as-fast-as-possible) and a software decoder is
     * preferred when the phone has one (vendor HW AAC decoders can pace
     * themselves; software AAC/Opus decode is still far faster than
     * realtime and its CPU cost is small next to playback).
     */
    static Decoded decodeMediaCodec(File src, int expectSec, AtomicBoolean cancel,
                                    Prog prog, long[] lastBeat) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        MediaCodec dec = null;
        String codecName = "?";
        try {
            ex.setDataSource(src.getPath());
            int tr = Nv121Audio.audioTrack(ex);
            if (tr < 0) throw new Exception("NO_AUDIO");
            ex.selectTrack(tr);
            MediaFormat fmt = ex.getTrackFormat(tr);
            String mime = fmt.getString(MediaFormat.KEY_MIME);
            int rate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE);
            int ch = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
            // offline decode: non-realtime priority, max operating rate
            try {
                fmt.setInteger(MediaFormat.KEY_PRIORITY, 1);
                fmt.setInteger(MediaFormat.KEY_OPERATING_RATE, 32767);
            } catch (Throwable ignored) {}
            dec = createDecoder(mime);
            codecName = dec.getName();
            try {
                dec.configure(fmt, null, null, 0);
            } catch (Throwable cfg) {
                // a vendor codec rejecting the offline keys: retry plain
                try { dec.release(); } catch (Throwable ignored) {}
                MediaFormat plain = ex.getTrackFormat(tr);
                dec = createDecoder(mime);
                codecName = dec.getName();
                dec.configure(plain, null, null, 0);
            }
            dec.start();
            MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
            boolean inEos = false, outEos = false;
            int enc = AudioFormat.ENCODING_PCM_16BIT;
            Nv260BtcPure.Resampler rs = null;
            float[] mono = new float[8192];
            long frames = 0;
            int lastPct = -1;
            long maxFrames = (long) MAX_SEC * Math.max(1, rate);
            while (!outEos) {
                if (cancel != null && cancel.get())
                    throw new InterruptedException("cancel");
                boolean moved = false;
                // fill every free input buffer
                while (!inEos) {
                    int ii = dec.dequeueInputBuffer(0);
                    if (ii < 0) break;
                    ByteBuffer b = dec.getInputBuffer(ii);
                    int n = ex.readSampleData(b, 0);
                    long pts = ex.getSampleTime();
                    if (n < 0) {
                        dec.queueInputBuffer(ii, 0, 0, 0,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                        inEos = true;
                    } else {
                        dec.queueInputBuffer(ii, 0, n, pts, 0);
                        ex.advance();
                    }
                    moved = true;
                }
                // drain every ready output buffer; when neither side moved
                // this pass, wait once (10 ms) for output instead of
                // spinning -- the stall watcher bounds a hung codec
                boolean waited = false;
                while (true) {
                    boolean useWait = !moved && !waited;
                    int oi = dec.dequeueOutputBuffer(bi, useWait ? 10000 : 0);
                    if (useWait) waited = true;   // one wait per pass, then re-check cancel
                    if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        MediaFormat of = dec.getOutputFormat();
                        rate = of.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                        ch = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                        if (of.containsKey("pcm-encoding"))
                            enc = of.getInteger("pcm-encoding");
                        moved = true;
                        continue;
                    }
                    if (oi < 0) break;
                    moved = true;
                    if (bi.size > 0 && frames < maxFrames) {
                        if (rs == null) rs = new Nv260BtcPure.Resampler(rate);
                        ByteBuffer ob = dec.getOutputBuffer(oi);
                        ob.position(bi.offset);
                        ob.limit(bi.offset + bi.size);
                        int fr;
                        if (enc == AudioFormat.ENCODING_PCM_FLOAT) {
                            java.nio.FloatBuffer fb =
                                    ob.order(ByteOrder.nativeOrder()).asFloatBuffer();
                            fr = fb.remaining() / Math.max(1, ch);
                            if (mono.length < fr) mono = new float[fr];
                            for (int i = 0; i < fr; i++) {
                                float acc = 0;
                                for (int k = 0; k < ch; k++) acc += fb.get(i * ch + k);
                                mono[i] = acc / Math.max(1, ch);
                            }
                        } else {
                            java.nio.ShortBuffer sb =
                                    ob.order(ByteOrder.nativeOrder()).asShortBuffer();
                            fr = sb.remaining() / Math.max(1, ch);
                            if (mono.length < fr) mono = new float[fr];
                            for (int i = 0; i < fr; i++) {
                                int acc = 0;
                                for (int k = 0; k < ch; k++) acc += sb.get(i * ch + k);
                                mono[i] = acc / (32768f * Math.max(1, ch));
                            }
                        }
                        rs.push(mono, fr);
                        frames += fr;
                        lastBeat[0] = System.currentTimeMillis();
                        if (prog != null && expectSec > 0 && rate > 0) {
                            int pct = (int) Math.min(100,
                                    frames * 100 / ((long) expectSec * rate));
                            if (pct != lastPct) { lastPct = pct; prog.at("decode", pct); }
                        }
                    }
                    dec.releaseOutputBuffer(oi, false);
                    if ((bi.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outEos = true;
                        break;
                    }
                }
            }
            Decoded d = new Decoded();
            d.pcm = rs == null ? new short[0] : rs.finish();
            d.frames = frames;
            d.rate = rate;
            d.path = "mediacodec:" + codecName;
            return d;
        } finally {
            try { if (dec != null) { dec.stop(); dec.release(); } }
            catch (Throwable ignored) {}
            ex.release();
        }
    }

    /** Software decoder for mime when one exists, else the platform default. */
    static MediaCodec createDecoder(String mime) throws Exception {
        if (Build.VERSION.SDK_INT >= 29 && mime != null) {
            try {
                MediaCodecList list = new MediaCodecList(MediaCodecList.REGULAR_CODECS);
                for (MediaCodecInfo info : list.getCodecInfos()) {
                    if (info.isEncoder() || !info.isSoftwareOnly()) continue;
                    for (String t : info.getSupportedTypes()) {
                        if (t.equalsIgnoreCase(mime)) {
                            try { return MediaCodec.createByCodecName(info.getName()); }
                            catch (Throwable ignored) {}
                        }
                    }
                }
            } catch (Throwable ignored) {}
        }
        return MediaCodec.createDecoderByType(mime);
    }

    static List<Nv260BtcPure.Seg> runModel(Context c, short[] pcm,
                                           AtomicBoolean cancel, final Prog prog,
                                           long deadlineMs, long stallMs) {
        File model = locateModel(c);
        String[] rt = Nv259Beat.runtime(c);
        if (model == null || rt == null) { lastError = ERR_NOT_READY; return null; }
        File d = Nv131Ai.dir(c);
        String key = "btc_" + System.nanoTime();
        File in = new File(d, key + ".nvraw"), out = new File(d, key + ".out");
        File x = new File(out + ".x"), err = new File(out + ".err");
        File progF = new File(out + ".p");
        try {
            Nv131Ai.writeAll(in, pcm);
            org.json.JSONObject po = new org.json.JSONObject();
            po.put("jar", rt[0]).put("libs", rt[1]).put("model", model.getPath());
            Nv131Ai.writeText(new File(in + ".plan"), po.toString());
            Intent it = new Intent(c, Nv131AiSvc.class)
                    .putExtra("mode", "btc").putExtra("in", in.getPath())
                    .putExtra("out", out.getPath()).putExtra("plan", in.getPath() + ".plan");
            c.startService(it);
            // 290: actually read the engine's progress file (out.p "d/t",
            // written by Nv131AiSvc/Nv260BtcEng all along) and forward it;
            // no progress at all for stallMs means the :nvai process died
            // (native crash/OOM writes neither out nor err) — fail then,
            // not after a silent 10-minute wait.
            long lastProgAt = System.currentTimeMillis();
            String lastProgText = null;
            int lastPct = -1;
            while (System.currentTimeMillis() < deadlineMs) {
                if (cancel != null && cancel.get()) {
                    Nv131Ai.writeText(x, "1"); lastError = ERR_CANCELLED; return null;
                }
                if (out.exists()) {
                    List<Nv260BtcPure.Seg> segs = parseSegs(Nv131Ai.readFull(out));
                    if (segs == null) lastError = ERR_SHEET;
                    return segs;
                }
                if (err.exists()) {
                    String e = Nv131Ai.readText(err);
                    Log.w(TAG, "btc failed: " + e);
                    lastError = e != null && e.contains("too short") ? ERR_SHORT : ERR_MODEL;
                    return null;
                }
                String pt = null;
                try { if (progF.exists()) pt = Nv131Ai.readText(progF); }
                catch (Throwable ignored) {}
                if (pt != null && !pt.equals(lastProgText)) {
                    lastProgText = pt;
                    lastProgAt = System.currentTimeMillis();
                    int pct = progPct(pt);
                    if (prog != null && pct >= 0 && pct != lastPct) {
                        lastPct = pct; prog.at("model", pct);
                    }
                } else if (System.currentTimeMillis() - lastProgAt > stallMs) {
                    Nv131Ai.writeText(x, "1");
                    Log.w(TAG, "btc stalled, last progress=" + lastProgText);
                    lastError = ERR_STALL;
                    return null;
                }
                Thread.sleep(300);
            }
            Nv131Ai.writeText(x, "1");
            Log.w(TAG, "btc model timeout");
            lastError = ERR_MODEL_TIMEOUT;
            return null;
        } catch (Throwable e) {
            Log.w(TAG, "runModel", e);
            if (lastError == ERR_NONE) lastError = ERR_MODEL;
            return null;
        } finally {
            in.delete(); new File(in + ".plan").delete();
            out.delete(); x.delete(); err.delete(); new File(out + ".tmp").delete();
            progF.delete();
        }
    }

    /** "d/t" progress file -> 0..100, or -1 when unreadable. */
    static int progPct(String pt) {
        if (pt == null) return -1;
        int slash = pt.indexOf('/');
        if (slash <= 0) return -1;
        try {
            long done = Long.parseLong(pt.substring(0, slash).trim());
            long total = Long.parseLong(pt.substring(slash + 1).trim());
            if (total <= 0) return -1;
            return (int) Math.max(0, Math.min(100, done * 100 / total));
        } catch (NumberFormatException nfe) { return -1; }
    }

    static List<Nv260BtcPure.Seg> parseSegs(String text) {
        if (text == null) return null;
        List<Nv260BtcPure.Seg> out = new ArrayList<Nv260BtcPure.Seg>();
        for (String line : text.split("\n")) {
            String[] p = line.trim().split(" ");
            if (p.length != 4) continue;
            try {
                Nv260BtcPure.Seg s = new Nv260BtcPure.Seg();
                s.startMs = Long.parseLong(p[0]);
                s.endMs = Long.parseLong(p[1]);
                s.idx = Integer.parseInt(p[2]);
                s.conf = Float.parseFloat(p[3]);
                if (s.endMs > s.startMs && s.idx >= 0 && s.idx < 170) out.add(s);
            } catch (NumberFormatException ignored) {}
        }
        return out.isEmpty() ? null : out;
    }
}
