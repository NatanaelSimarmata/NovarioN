package com.novarion.app.nv;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * NovarioN 259: Smart AutoMix model packs — download / status / analysis client.
 *
 * Tinggi (level 1) = Beat This! small0 ONNX (10,555,642 B) + DSP key.
 * Ultra  (level 2) = Beat This! final0 ONNX (83,162,700 B) + DSP key + the
 * existing Ultra DSP structure/phrase refinement. Stem (SCNet-large) and
 * structure (All-In-One) AI are NOT wired into AutoMix yet — the UI says so
 * instead of claiming them (NOTES-259). S-KEY / SongFormer / Demucs are not
 * used at all (non-commercial weights, NOTES-250). No Rubber Band: no native
 * time-stretch is shipped, phase alignment stays the existing seek-based one.
 *
 * Models download separately (APK size unchanged) from Hugging Face with the
 * SHA-256 pinned in Nv259BeatPure; a file that does not match is deleted, never
 * installed. The ONNX Runtime + engine jar are the AI pack's (nvai-pack-2
 * manifest via Nv138Ai): shared when already downloaded, otherwise fetched as
 * part of this download and counted in the size the UI shows. Inference runs
 * in the ":nvai" process (Nv131AiSvc beat mode -> Nv259BeatEng).
 */
public final class Nv259Beat {
    private Nv259Beat() {}

    static final String TAG = "Nv259Beat";
    static final int ST_BUILTIN = 0, ST_MISSING = 1, ST_DOWNLOADING = 2, ST_READY = 3, ST_UNSUPPORTED = 4;

    static {
        Nv105T.p("bt259_dl", "Download %1$s", "Unduh %1$s", "Télécharger %1$s", "%1$s letöltése", "%1$s をダウンロード", "下載 %1$s");
        Nv105T.p("bt259_have", "%1$s downloaded ✓ · delete", "%1$s terunduh ✓ · hapus", "%1$s téléchargé ✓ · supprimer", "%1$s letöltve ✓ · törlés", "%1$s ダウンロード済み ✓ · 削除", "%1$s 已下載 ✓ · 刪除");
        Nv105T.p("bt259_prog", "Downloading %1$s… %2$d%% · cancel", "Mengunduh %1$s… %2$d%% · batal", "Téléchargement %1$s… %2$d %% · annuler", "%1$s letöltése… %2$d%% · mégse", "%1$s ダウンロード中… %2$d%% · キャンセル", "下載 %1$s 中… %2$d%% · 取消");
        Nv105T.p("bt259_ok", "%1$s ready", "%1$s siap", "%1$s prêt", "%1$s kész", "%1$s の準備完了", "%1$s 已就緒");
        Nv105T.p("bt259_fail", "Download failed — check the connection and try again", "Unduh gagal — cek koneksi lalu coba lagi",
                "Échec du téléchargement — réessayez", "A letöltés sikertelen — próbáld újra", "ダウンロードに失敗しました — 再試行してください", "下載失敗 — 請重試");
        Nv105T.p("bt259_del", "%1$s deleted", "%1$s dihapus", "%1$s supprimé", "%1$s törölve", "%1$s を削除しました", "已刪除 %1$s");
        Nv105T.p("bt259_na", "Model packs need a 64-bit (arm64) phone", "Paket model butuh HP 64-bit (arm64)",
                "Les packs de modèles exigent un téléphone 64 bits (arm64)", "A modellcsomagokhoz 64 bites (arm64) telefon kell",
                "モデルパックには 64 ビット (arm64) の端末が必要です", "模型包需要 64 位元 (arm64) 手機");
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }

    static File dir(Context c) { File d = new File(c.getFilesDir(), "nv259automix"); d.mkdirs(); return d; }
    static File modelFile(Context c, int level) { return new File(dir(c), Nv259BeatPure.MODEL_FILE[level]); }

    /** Installed + sha-verified model file, or null. Verification is cached by Nv138Ai.verified. */
    static File locateModel(Context c, int level) {
        if (c == null || level < 1 || level > 2) return null;
        File x = modelFile(c, level);
        if (!x.exists() || x.length() != Nv259BeatPure.MODEL_SIZE[level]) return null;
        return Nv138Ai.verified(c, x, Nv259BeatPure.MODEL_SHA[level]) ? x : null;
    }

    /** Runtime libs + engine jar from the AI-pack manifest, when all present: {jarPath, libsPath} or null. */
    static String[] runtime(Context c) {
        try {
            Nv138Ai.Man m = Nv138Ai.man(c);
            String libs = "";
            for (Nv138Ai.FileE fe : m.rt) {
                if (!Nv152FixPure.rtRequired(fe.local)) continue;
                File x = Nv138Ai.locate(c, fe);
                if (x == null) return null;
                String p = x.getParentFile().getPath();
                if (!libs.contains(p)) libs += (libs.length() > 0 ? File.pathSeparator : "") + p;
            }
            Nv138Ai.FileE eng = m.engines.get("v2");
            File jar = eng == null ? null : Nv138Ai.locate(c, eng);
            if (jar == null || libs.length() == 0) return null;
            return new String[]{jar.getPath(), libs};
        } catch (Throwable t) { return null; }
    }

    static boolean ready(Context c, int level) {
        return level >= 1 && level <= 2 && Nv132Pack.supported()
                && locateModel(c, level) != null && runtime(c) != null;
    }

    /** 262: model file on disk at the exact pinned size (even if the shared engine is missing). */
    static boolean modelFilePresent(Context c, int level) {
        if (c == null || level < 1 || level > 2) return false;
        File x = modelFile(c, level);
        return x.exists() && x.length() == Nv259BeatPure.MODEL_SIZE[level];
    }

    /** 262: storage actually used by this model + its licence (exact bytes). */
    static long installedBytes(Context c, int level) {
        long s = 0;
        File x = modelFile(c, level);
        if (x.exists()) s += x.length();
        File lic = new File(dir(c), Nv259BeatPure.LICENSE_FILE);
        if (lic.exists() && (modelFilePresent(c, 1) || modelFilePresent(c, 2))) {
            // licence shared by both levels: count it once, on the first present level
            int first = modelFilePresent(c, 1) ? 1 : 2;
            if (level == first) s += lic.length();
        }
        return s;
    }

    static volatile boolean capCache;
    static volatile long capCacheAt;

    /** True when the selected level's model can really run right now (capture gate for the tap, 2 s cache). */
    static boolean captureWanted() {
        long now = System.currentTimeMillis();
        if (now - capCacheAt < 2000) return capCache;
        capCacheAt = now;
        try {
            if (!Nv149Mix.on()) return capCache = false;
            int lvl = Nv242Audio.mixLevel();
            if (lvl < 1) return capCache = false;
            Context c = NvCtx.ctx();
            return capCache = c != null && ready(c, lvl);
        } catch (Throwable t) { return capCache = false; }
    }

    static int status(Context c, int level) {
        if (level <= 0) return ST_BUILTIN;
        if (!Nv132Pack.supported()) return ST_UNSUPPORTED;
        Job j = job;
        if (j != null && j.level == level) return ST_DOWNLOADING;
        return ready(c, level) ? ST_READY : ST_MISSING;
    }

    /** Exact bytes still to download for this level (model + shared runtime/engine when missing). */
    static long needBytes(Context c, int level) {
        long s = 0;
        if (locateModel(c, level) == null) s += Nv259BeatPure.MODEL_SIZE[level];
        File lic = new File(dir(c), Nv259BeatPure.LICENSE_FILE);
        if (!lic.exists() || lic.length() != Nv259BeatPure.LICENSE_SIZE) s += Nv259BeatPure.LICENSE_SIZE;
        try {
            Nv138Ai.Man m = Nv138Ai.man(c);
            for (Nv138Ai.FileE fe : m.rt) if (Nv138Ai.locate(c, fe) == null) s += fe.size;
            Nv138Ai.FileE eng = m.engines.get("v2");
            if (eng != null && Nv138Ai.locate(c, eng) == null) s += eng.size;
        } catch (Throwable ignored) {}
        return s;
    }

    static String mb(long bytes) {
        return String.format(java.util.Locale.ROOT, "%.1f MB", bytes / 1048576.0);
    }

    // ------------------------------------------------------------------ download / delete
    static final class Job { final int level; volatile int pct; final AtomicBoolean cancel = new AtomicBoolean(); Job(int l) { level = l; } }
    static volatile Job job;
    public interface Cb { void done(boolean ok); }

    static void download(final Context c, final int level, final Cb cb) {
        if (level < 1 || level > 2 || job != null) return;
        // 262: one AI download at a time — all of them write the same shared runtime files
        if (Nv138Ai.job != null || Nv260Btc.downloading() || Nv264Amura.downloading()) { NvUtil.toast(Nv105T.t("ai262_wait")); return; }
        if (!Nv132Pack.supported()) { NvUtil.toast(t("bt259_na")); return; }
        final Job j = new Job(level);
        job = j;
        final Context ac = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        new Thread(new Runnable() { public void run() {
            boolean ok = false;
            try {
                // 1) shared runtime + engine jar (AI-pack manifest files, into the pack-2 dir
                //    so the Instrumental AI picker sees them too — same files, same sha256)
                Nv138Ai.Man m = Nv138Ai.man(ac);
                List<Nv138Ai.FileE> todo = new ArrayList<Nv138Ai.FileE>();
                for (Nv138Ai.FileE fe : m.rt) if (Nv138Ai.locate(ac, fe) == null) todo.add(fe);
                Nv138Ai.FileE eng = m.engines.get("v2");
                if (eng != null && Nv138Ai.locate(ac, eng) == null) todo.add(eng);
                long total = needBytes(ac, level), done = 0;
                File packDir = Nv138Ai.dir2(ac);
                for (Nv138Ai.FileE fe : todo) {
                    fetchVerified(ac, fe, packDir, j, done, total);
                    done += fe.size;
                }
                // 2) the Beat This! model itself (hash-pinned, see Nv259BeatPure)
                if (locateModel(ac, level) == null) {
                    Nv138Ai.FileE mf = new Nv138Ai.FileE();
                    mf.name = mf.local = Nv259BeatPure.MODEL_FILE[level];
                    mf.size = Nv259BeatPure.MODEL_SIZE[level];
                    mf.sha = Nv259BeatPure.MODEL_SHA[level];
                    mf.urls = new String[]{Nv259BeatPure.modelUrl(level)};
                    fetchVerified(ac, mf, dir(ac), j, done, total);
                    done += mf.size;
                }
                // 3) MIT licence text (official repo, hash-pinned)
                File lic = new File(dir(ac), Nv259BeatPure.LICENSE_FILE);
                if (!lic.exists() || lic.length() != Nv259BeatPure.LICENSE_SIZE) {
                    Nv138Ai.FileE lf = new Nv138Ai.FileE();
                    lf.name = lf.local = Nv259BeatPure.LICENSE_FILE;
                    lf.size = Nv259BeatPure.LICENSE_SIZE;
                    lf.sha = Nv259BeatPure.LICENSE_SHA;
                    lf.urls = new String[]{Nv259BeatPure.LICENSE_URL};
                    fetchVerified(ac, lf, dir(ac), j, done, total);
                }
                ok = ready(ac, level);
            } catch (InterruptedException ie) {
                Log.i(TAG, "download cancelled lvl=" + level);
            } catch (Throwable ex) {
                Log.w(TAG, "download lvl=" + level, ex);
            }
            final boolean fok = ok, cancelled = j.cancel.get();
            job = null;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (!cancelled) NvUtil.toast(fok ? f("bt259_ok", Nv259BeatPure.MODEL_NAME[level]) : t("bt259_fail"));
                if (cb != null) try { cb.done(fok); } catch (Throwable ignored) {}
            }});
        }}, "nv259-dl").start();
    }

    /** One hash-pinned file with resume/retry, same contract as Nv138Ai.download. */
    static void fetchVerified(Context ac, Nv138Ai.FileE fe, File destDir, Job j, long done0, long total) throws Exception {
        File part = new File(destDir, fe.local + ".part"), fin = new File(destDir, fe.local);
        boolean got = false;
        for (int attempt = 0; attempt < 5 && !got; attempt++) {
            if (j.cancel.get()) throw new InterruptedException("cancel");
            if (attempt > 0) Thread.sleep(1500L * attempt);
            String url = fe.urls[attempt % fe.urls.length];
            Nv138Ai.Job prog = new Nv138Ai.Job("nv259");   // progress carrier for Nv138Ai.fetch
            try {
                Nv138Ai.fetch(url, part, fe.size, new long[]{done0, Math.max(1, total)}, prog, false);
            } catch (InterruptedException ie) { throw ie; }
            catch (Throwable ex) { Log.w(TAG, "fetch " + fe.name + " #" + attempt, ex); continue; }
            finally { j.pct = prog.pct; }
            if (part.length() != fe.size || !fe.sha.equals(Nv132Pack.sha(part))) {
                Log.w(TAG, "sha mismatch " + fe.name);
                part.delete();
                continue;
            }
            got = true;
        }
        if (!got) throw new Exception("download " + fe.name);
        fin.setWritable(true); fin.delete();
        if (fe.gz) {
            Nv132Pack.gunzip(part, fin); part.delete();
            new java.io.FileOutputStream(new File(destDir, fe.local + ".v-" + fe.sha.substring(0, 12))).close();
        } else {
            if (!part.renameTo(fin)) throw new Exception("rename " + fe.name);
            Nv138Ai.verified(ac, fin, fe.sha);
        }
        j.pct = (int) ((done0 + fe.size) * 100 / Math.max(1, total));
    }

    static void delete(Context c, int level) {
        if (level < 1 || level > 2) return;
        File x = modelFile(c, level);
        if (x.exists()) { x.setWritable(true); x.delete(); }
        new File(dir(c), Nv259BeatPure.MODEL_FILE[level] + ".part").delete();
        // runtime/engine stay: shared with the Instrumental AI pack
        NvUtil.toast(f("bt259_del", Nv259BeatPure.MODEL_NAME[level]));
    }

    // ------------------------------------------------------------------ analysis client (":nvai" process)
    static final AtomicBoolean ANALYSING = new AtomicBoolean();

    /**
     * Analyse captured mono 22050 Hz PCM in the :nvai process. Blocks — call off
     * the main thread. Returns the result text (see Nv259BeatEng) or null on any
     * failure/timeout/cancel; the caller then honestly keeps the DSP analysis.
     * One analysis at a time (memory), shared with nothing else.
     */
    static String analyse(Context c, int level, short[] mono, long startMs, AtomicBoolean cancel) {
        if (c == null || mono == null || mono.length < 22050 * 10) return null;
        File model = locateModel(c, level);
        String[] rt = runtime(c);
        if (model == null || rt == null) return null;
        if (!ANALYSING.compareAndSet(false, true)) return null;
        File d = Nv131Ai.dir(c);
        String key = "beat" + level + "_" + System.nanoTime();
        File in = new File(d, key + ".nvraw"), out = new File(d, key + ".out");
        File prog = new File(out + ".p"), x = new File(out + ".x"), err = new File(out + ".err");
        try {
            Nv131Ai.writeAll(in, mono);
            org.json.JSONObject po = new org.json.JSONObject();
            po.put("jar", rt[0]).put("libs", rt[1]).put("model", model.getPath()).put("startMs", startMs);
            Nv131Ai.writeText(new File(in + ".plan"), po.toString());
            Intent it = new Intent(c, Nv131AiSvc.class)
                    .putExtra("mode", "beat").putExtra("in", in.getPath())
                    .putExtra("out", out.getPath()).putExtra("plan", in.getPath() + ".plan");
            c.startService(it);
            long deadline = System.currentTimeMillis() + 180000;   // 3 min hard cap, then DSP stays
            while (System.currentTimeMillis() < deadline) {
                if (cancel != null && cancel.get()) { Nv131Ai.writeText(x, "1"); return null; }
                if (out.exists()) return Nv131Ai.readFull(out);
                if (err.exists()) { Log.w(TAG, "beat analysis failed: " + Nv131Ai.readText(err)); return null; }
                Thread.sleep(300);
            }
            Nv131Ai.writeText(x, "1");
            Log.w(TAG, "beat analysis timeout");
            return null;
        } catch (Throwable e) {
            Log.w(TAG, "analyse", e);
            return null;
        } finally {
            ANALYSING.set(false);
            in.delete(); new File(in + ".plan").delete();
            out.delete(); prog.delete(); x.delete(); err.delete(); new File(out + ".tmp").delete();
        }
    }
}
