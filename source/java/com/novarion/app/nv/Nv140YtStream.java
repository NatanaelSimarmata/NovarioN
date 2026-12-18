package com.novarion.app.nv;

import android.content.Context;
import android.os.Build;
import com.novarion.app.nv.Nv140Yt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** 1.03 vc40 — stream resolution for DOWNLOAD (owner: worker "dl"). Player worker does its own playback resolution (share findings in NOTES-140-*.md).
 *  Resolution = Nv140DlNet (VISIONOS direct URLs, no ads, no poToken), merge = Nv140DlMux. See NOTES-140-dl.md. */
public final class Nv140YtStream {
    private Nv140YtStream() {}

    static boolean webmOk() { return Build.VERSION.SDK_INT >= 29; }

    static void locale() {
        try { String h = NvCtx.hl(); if (h != null && h.length() > 0) Nv140DlNet.hl = h; } catch (Throwable ignored) {}
        try { String g = Nv157Yt.gl(); if (g != null && g.length() > 0) Nv140DlNet.gl = g; } catch (Throwable ignored) {}   // r6-yt Negara konten
    }

    static <T> Res<T> err(Throwable t) {
        if (t instanceof Nv140DlNet.DlEx) return Res.err(((Nv140DlNet.DlEx) t).code, t.getMessage());
        if (t instanceof java.net.UnknownHostException) return Res.err("net", Nv105T.t("tx152_yt_nonet"));
        if (t instanceof java.io.IOException) return Res.err("net", Nv105T.t("tx152_yt_connbad"));
        android.util.Log.w("NovarioN", "140 stream", t);
        return Res.err("parse", Nv105T.t("tx152_yt_qload"));
    }

    /** Available qualities for download, up to 1440p, best first. */
    public static Res<List<StreamOpt>> downloadOptions(Context c, String videoId) {
        try {
            if (videoId == null || videoId.length() == 0) return Res.err("parse", Nv105T.t("tx152_yt_invalid"));
            locale();
            Nv140DlNet.Info in = Nv140DlNet.resolve(videoId, false);
            List<StreamOpt> out = new ArrayList<StreamOpt>();
            for (Nv140DlNet.Pick p : Nv140DlNet.picks(in, webmOk())) {
                StreamOpt o = new StreamOpt();
                o.height = p.height; o.label = p.label; o.needsMerge = true; o.approxBytes = p.bytes; o.handle = p;
                out.add(o);
            }
            if (out.isEmpty()) return Res.err("parse", Nv105T.t("tx152_yt_qnone"));
            return Res.ok(out);
        } catch (Throwable t) { return err(t); }
    }

    /** Extension the chosen option will be saved with ("mp4" / "webm"). */
    public static String ext(StreamOpt opt) { // added by dl
        try { return ((Nv140DlNet.Pick) opt.handle).ext(); } catch (Throwable t) { return "mp4"; }
    }

    public static String mime(StreamOpt opt) { // added by dl
        return "webm".equals(ext(opt)) ? "video/webm" : "video/mp4";
    }

    static File withExt(File f, String ext) {
        String n = f.getName(); int d = n.lastIndexOf('.');
        String base = d > 0 ? n.substring(0, d) : n;
        return new File(f.getParentFile(), base + "." + ext);
    }

    /** Write the chosen option to dst (mp4; merge video+audio when needed, MediaMuxer). progress(0..1000) callback may be null. Blocking. cancel flag checked.
     *  Returns the real file: the extension of dst is corrected to .webm for 2K (VP9+Opus). */
    public static Res<File> download(Context c, final String videoId, StreamOpt opt, File dst, final Progress p, final AtomicBoolean cancel) {
        File vPart = null, aPart = null, out = null;
        try {
            if (!(opt != null && opt.handle instanceof Nv140DlNet.Pick)) return Res.err("parse", Nv105T.t("tx152_yt_qinvalid"));
            locale();
            Nv140DlNet.Pick pk = (Nv140DlNet.Pick) opt.handle;
            Nv140DlNet.Info in = Nv140DlNet.resolve(videoId, false);
            Nv140DlNet.Fmt fv = Nv140DlNet.find(in, pk.v.itag), fa = Nv140DlNet.find(in, pk.a.itag);
            if (fv == null || fa == null) { in = Nv140DlNet.resolve(videoId, true); fv = Nv140DlNet.find(in, pk.v.itag); fa = Nv140DlNet.find(in, pk.a.itag); }
            if (fv == null || fa == null) return Res.err("parse", Nv105T.t("tx152_yt_qgone"));
            out = withExt(dst, pk.ext());
            File dir = out.getParentFile();
            if (dir != null) dir.mkdirs();
            vPart = new File(dir, "." + out.getName() + ".v.part");
            aPart = new File(dir, "." + out.getName() + ".a.part");
            final long vb = Math.max(1, fv.len), ab = Math.max(1, fa.len);
            final int vShare = (int) (950L * vb / (vb + ab));
            final String ua = in.client.ua;
            final String sv = Nv140YtDl.S("dl140_st_v"), sa = Nv140YtDl.S("dl140_st_a"), sm = Nv140YtDl.S("dl140_st_m");
            if (p != null) p.on(0, sv);
            Nv140DlNet.fetch(videoId, fv, ua, in.client.key(), vPart, cancel, new Nv140DlNet.Prog() {
                long last;
                public void on(long done, long total) {
                    long now = System.currentTimeMillis(); if (p == null || now - last < 300) return; last = now;
                    p.on((int) (vShare * Math.min(1.0, done / (double) Math.max(1, total))), sv);
                }
            });
            if (p != null) p.on(vShare, sa);
            Nv140DlNet.fetch(videoId, fa, ua, in.client.key(), aPart, cancel, new Nv140DlNet.Prog() {
                long last;
                public void on(long done, long total) {
                    long now = System.currentTimeMillis(); if (p == null || now - last < 300) return; last = now;
                    p.on(vShare + (int) ((950 - vShare) * Math.min(1.0, done / (double) Math.max(1, total))), sa);
                }
            });
            if (p != null) p.on(950, sm);
            try {
            Nv140DlMux.mux(vPart, aPart, out, pk.webm, cancel, new Nv140DlMux.Prog() {
                long last;
                public void on(long doneUs, long totalUs) {
                    long now = System.currentTimeMillis(); if (p == null || now - last < 300) return; last = now;
                    p.on(950 + (int) (49 * Math.min(1.0, doneUs / (double) Math.max(1, totalUs))), sm);
                }
            });
            if (!hasAudio248(out)) throw new Nv140DlNet.DlEx("mux", Nv105T.t("tx152_yt_muxfail")); // 248
            } catch (Nv140DlNet.DlEx muxErr) {
                // 248/250: mux gagal / tanpa suara -> format progressive (video+audio
                // menyatu) WAJIB dicoba dulu sebelum menampilkan gagal, termasuk dari
                // client lain: Info yang sama bisa tidak punya progressive sama sekali
                // (VISIONOS formats=[]) padahal ANDROID_VR/ANDROID punya itag 18.
                if ("cancel".equals(muxErr.code)) throw muxErr;
                File fb = progressiveFallback(videoId, in, pk.height, dst, cancel, p, sm);
                if (fb == null) {
                    if (cancel != null && cancel.get()) throw new Nv140DlNet.DlEx("cancel", Nv105T.t("tx152_yt_cancel"));
                    throw muxErr;
                }
                out = fb;
                // 250: kualitas tercatat = kualitas file sebenarnya (mis. 360p),
                // bukan label pilihan awal yang gagal di-mux.
                if (fbHeight > 0 && fbHeight != opt.height) { opt.height = fbHeight; opt.label = fbHeight + "p"; }
            }
            if (p != null) p.on(1000, Nv140YtDl.S("dl140_st_done"));
            return Res.ok(out);
        } catch (Throwable t) {
            if (out != null) try { out.delete(); } catch (Throwable ignored) {}
            return err(t);
        } finally {
            if (vPart != null) try { vPart.delete(); } catch (Throwable ignored) {}
            if (aPart != null) try { aPart.delete(); } catch (Throwable ignored) {}
        }
    }


    static int fbHeight; // 250: tinggi format progressive yang berhasil (0 = tidak ada)

    /**
     * Coba unduh format progressive: pertama dari Info yang sama, lalu client
     * lain satu per satu (resolveProgressive). Setiap kandidat diunduh dan
     * diverifikasi punya trek video+audio; gagal satu kandidat lanjut berikutnya.
     * Return file hasil, atau null bila semua kandidat gagal (pemanggil lalu
     * menampilkan error mux asli, jujur).
     */
    static File progressiveFallback(String videoId, Nv140DlNet.Info in, int maxH, File dst,
                                    AtomicBoolean cancel, Progress p, String stage) {
        fbHeight = 0;
        java.util.Set<String> triedClients = new java.util.HashSet<String>();
        Nv140DlNet.Info cur = in;
        for (int attempt = 0; attempt < 5 && cur != null; attempt++) {
            triedClients.add(cur.client.key());
            Nv140DlNet.Fmt prog = Nv140DlNet.bestProgressive(cur, maxH);
            if (prog != null) {
                File pOut = withExt(dst, prog.container());
                try {
                    android.util.Log.w("NovarioN", "250 mux fallback progressive itag=" + prog.itag
                            + " client=" + cur.client.key() + " h=" + prog.height);
                    if (p != null) p.on(950, stage);
                    Nv140DlNet.fetch(videoId, prog, cur.client.ua, cur.client.key(), pOut, cancel, null);
                    if (hasAudio248(pOut)) { fbHeight = prog.height; return pOut; }
                    android.util.Log.w("NovarioN", "250 progressive tanpa trek lengkap, lanjut kandidat lain");
                } catch (Nv140DlNet.DlEx e) {
                    if ("cancel".equals(e.code)) { deleteQuiet250(pOut); return null; }
                    android.util.Log.w("NovarioN", "250 progressive gagal: " + e.getMessage());
                } catch (Throwable t) {
                    android.util.Log.w("NovarioN", "250 progressive", t);
                }
                deleteQuiet250(pOut);
                if (cancel != null && cancel.get()) return null;
            }
            cur = Nv140DlNet.resolveProgressive(videoId, maxH, triedClients);
        }
        return null;
    }

    static void deleteQuiet250(File f) { try { if (f != null) f.delete(); } catch (Throwable ignored) {} }

    // 248/249: file hasil benar punya trek video DAN audio, masing-masing ada sampel?
    // (tanpa suara atau tanpa gambar = bukan sukses; pemanggil fallback progressive / gagal jujur)
    static boolean hasAudio248(File f) {
        android.media.MediaExtractor ex = null;
        try {
            if (f == null || !f.exists() || f.length() == 0) return false;
            ex = new android.media.MediaExtractor(); ex.setDataSource(f.getPath());
            boolean v = false, a = false;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                String m = ex.getTrackFormat(i).getString(android.media.MediaFormat.KEY_MIME);
                if (m == null) continue;
                if (m.startsWith("video/") || m.startsWith("audio/")) {
                    ex.selectTrack(i);
                    if (ex.getSampleTime() >= 0) { if (m.startsWith("video/")) v = true; else a = true; }
                    ex.unselectTrack(i);
                }
            }
            return v && a;
        } catch (Throwable t) { return false; }
        finally { if (ex != null) try { ex.release(); } catch (Throwable ignored) {} }
    }

    public interface Progress { void on(int permille, String stage); }

    // ------------------------------------------------------------------ 249 putar
    /**
     * Resolve stream PUTAR yang URL-nya terbukti bisa diambil. Jalur lama (Nv140PlRes) selalu
     * mengembalikan client pertama yang memberi format (ANDROID_VR 1.61.48) tanpa membuktikan
     * URL-nya tidak ditolak googlevideo (403/PO token); retry pun mengulang client yang sama,
     * jadi putar gagal "Coba lagi" terus walau client lain bisa. Di sini: probe URL video+audio
     * pilihan teratas di offset >1MB; bila ditolak (atau resolve lama gagal), bangun Streams dari
     * client unduhan (Nv140DlNet, sudah probe + rotasi, termasuk client ANDROID) melewati client
     * yang ditolak. Live/HLS tidak di-probe. Gagal semua = kembalikan hasil lama (error jujur).
     * Blocking, panggil di background. Metode PUBLIC (dipanggil lintas kelas).
     */
    public static Nv140PlRes.Streams resolvePlayable(Context c, String videoId, boolean fresh) {
        Nv140PlRes.Streams s = Nv140PlRes.resolve(c, videoId, fresh);
        try {
            if (s != null && s.ok() && (s.live || s.qualities.isEmpty())) return s; // HLS/live: jangan ganggu
            boolean rejected = false;
            if (s != null && s.ok() && !s.qualities.isEmpty()) {
                Nv140PlRes.Quality q = s.qualities.get(0);
                int pv = Nv140DlNet.probeUrl(q.video.url, s.ua, q.video.len);
                int pa = q.audio == null ? 1 : Nv140DlNet.probeUrl(q.audio.url, s.ua, q.audio.len);
                if (pv >= 0 && pa >= 0) return s; // terbukti bisa / tidak tahu (jaringan) -> jalur lama
                rejected = true;
                android.util.Log.w("NovarioN", "249 putar client " + s.client + " URL ditolak, ganti client");
            }
            locale();
            java.util.Set<String> skip = new java.util.HashSet<String>();
            if (rejected && s.client != null) skip.add(s.client);
            Nv140DlNet.Info in = Nv140DlNet.resolve(videoId, true, skip);
            Nv140PlRes.Streams r = toStreams(videoId, in);
            if (r == null || !r.ok()) return s;
            if (s != null && s.captions != null && !s.captions.isEmpty()) r.captions = s.captions;
            Nv140PlRes.CACHE.put(videoId, r); // buka lagi tanpa fresh tidak kembali ke client ditolak
            return r;
        } catch (Throwable t) {
            android.util.Log.w("NovarioN", "249 resolvePlayable", t);
            return s;
        }
    }

    static Nv140PlRes.Fmt toFmt(Nv140DlNet.Fmt f, boolean audio) {
        Nv140PlRes.Fmt o = new Nv140PlRes.Fmt();
        o.itag = f.itag; o.url = f.url; o.mime = f.mime; o.codecs = f.codecs;
        o.height = f.height; o.width = 0; o.fps = f.fps; o.bitrate = f.bitrate;
        o.len = f.len > 0 ? f.len : -1; o.audio = audio; o.progressive = f.prog; o.qualityLabel = f.ql;
        return o;
    }

    static Nv140PlRes.Streams toStreams(String videoId, Nv140DlNet.Info in) {
        Nv140PlRes.Streams r = new Nv140PlRes.Streams();
        r.videoId = videoId; r.client = in.client.name; r.ua = in.client.ua;
        r.title = in.title; r.durationMs = in.durMs; r.live = false;
        for (Nv140DlNet.Pick p : Nv140DlNet.picks(in, webmOk())) {
            Nv140PlRes.Quality q = new Nv140PlRes.Quality();
            q.p = p.height; q.fps = p.fps; q.label = Nv140PlRes.label(p.height, p.fps);
            q.video = toFmt(p.v, false); q.audio = toFmt(p.a, true);
            r.qualities.add(q);
            if (r.bestAudio == null) r.bestAudio = q.audio;
        }
        if (r.qualities.isEmpty()) { // fallback progressive (video+audio menyatu)
            Nv140DlNet.Fmt prog = Nv140DlNet.bestProgressive(in, 1080);
            if (prog != null && Nv140DlNet.probeUrl(prog.url, in.client.ua, prog.len) >= 0) {
                Nv140PlRes.Quality q = new Nv140PlRes.Quality();
                q.p = prog.height; q.fps = prog.fps; q.label = Nv140PlRes.label(prog.height, prog.fps);
                q.video = toFmt(prog, false); q.audio = null;
                r.qualities.add(q);
            }
        }
        return r;
    }
}
