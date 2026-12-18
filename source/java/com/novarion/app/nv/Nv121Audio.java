package com.novarion.app.nv;

import android.content.Context;
import android.media.AudioFormat;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.util.Log;
import androidx.media3.exoplayer.offline.Download;
import com.metrolist.music.playback.DownloadUtil;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/** NovarioN 1.21: song audio for the lyric video — downloaded file, or a temporary app download that is removed afterwards. */
public final class Nv121Audio {
    static final String TAG = "Nv121Audio";
    private Nv121Audio() {}

    /** Song ids downloaded only for a lyric video (skipped by the Music/NovarioN export, removed when done). */
    static final Set<String> TEMP = Collections.synchronizedSet(new HashSet<String>());

    interface Prog { void on(int pct); }

    static File dir(Context c) { File d = new File(c.getCacheDir(), "nv121"); d.mkdirs(); return d; }

    static void clear(Context c) {
        try { File[] l = dir(c).listFiles(); if (l != null) for (File f : l) f.delete(); } catch (Throwable ignored) {}
    }

    static File copySpans(Context c, DownloadUtil u, Download d, String id) throws Exception {
        List<File> files = Nv118.spans(u.downloadCache, id);
        if (files == null && d.request.customCacheKey != null) files = Nv118.spans(u.downloadCache, d.request.customCacheKey);
        if (files == null) throw new Exception("NOT_CACHED");
        String kind = Nv118.sniff(files.get(0));
        File out = new File(dir(c), "src-" + Nv105Dl.clean(id) + "." + kind);
        OutputStream o = new FileOutputStream(out);
        try { Nv105Dl.copy(files, o); } finally { o.close(); }
        return out;
    }

    /** Worker thread. Returns the audio file or throws. */
    static File fetch(final Context c, final String id, Prog prog, AtomicBoolean cancel) throws Exception { return fetch(c, id, null, prog, cancel); }

    /** 1.22c: extra = metadata to use when the song is not in the database yet (instrumental found on YouTube Music). */
    static File fetch(final Context c, final String id, final com.metrolist.music.models.MediaMetadata extra, Prog prog, AtomicBoolean cancel) throws Exception {
        File[] have = dir(c).listFiles();
        if (have != null) for (File f : have) if (f.getName().startsWith("src-" + Nv105Dl.clean(id) + ".") && f.length() > 0) return f;
        final DownloadUtil u = Nv105Dl.util();
        if (u == null || u.downloadManager == null) throw new Exception("NO_UTIL");
        Download d = Nv119.get(u, id);
        if (d != null && d.state == 3) return copySpans(c, u, d, id);
        // temporary download through the app's own downloader (same stream logic as normal downloads)
        boolean mine = d == null;
        if (mine) {
            com.metrolist.music.models.MediaMetadata m0 = Nv120.md(id);
            if (m0 == null) m0 = extra;
            final com.metrolist.music.models.MediaMetadata md = m0;
            if (md == null) throw new Exception("NO_META");
            TEMP.add(id);
            final AtomicBoolean started = new AtomicBoolean();
            NvUtil.MAIN.post(new Runnable() { public void run() {
                try { u.download(md); } catch (Throwable t) { Log.w(TAG, "download", t); }
                started.set(true);
            }});
        }
        long t0 = System.currentTimeMillis();
        try {
            while (true) {
                if (cancel.get()) throw new InterruptedException("cancel");
                Thread.sleep(500);
                d = Nv119.get(u, id);
                if (d != null) {
                    if (d.state == 3) return copySpans(c, u, d, id);
                    if (d.state == 4) throw new Exception("FAILED");
                    try { if (prog != null && d.progress != null) prog.on(Math.max(0, Math.round(d.progress.percentDownloaded))); } catch (Throwable ignored) {}
                }
                if (System.currentTimeMillis() - t0 > 240000) throw new Exception("TIMEOUT");
            }
        } finally {
            if (mine) {
                try { Nv119.dropAppCopy(c, id); } catch (Throwable ignored) {}
                final String fid = id;
                NvUtil.MAIN.postDelayed(new Runnable() { public void run() { TEMP.remove(fid); } }, 60000);
            }
        }
    }

    // ------------------------------------------------------------------ decoding
    static final class Pcm {
        short[] data;     // interleaved
        int rate, ch;
    }

    static int audioTrack(MediaExtractor ex) {
        for (int i = 0; i < ex.getTrackCount(); i++) {
            String m = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
            if (m != null && m.startsWith("audio/")) return i;
        }
        return -1;
    }

    interface Sink { void pcm(short[] s, int n, int rate, int ch, long ptsUs); }

    /** Decode [fromUs, toUs) (toUs <= 0 = to the end) to 16-bit PCM blocks. */
    static void decode(File f, long fromUs, long toUs, AtomicBoolean cancel, Sink sink) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        try { ex.setDataSource(f.getPath()); } catch (Exception e) { ex.release(); throw e; }
        decode(ex, fromUs, toUs, cancel, sink);
    }

    /** 1.22c task 4: the sound of a picked video (content Uri). */
    static void decodeUri(Context c, android.net.Uri u, long fromUs, long toUs, AtomicBoolean cancel, Sink sink) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        try { ex.setDataSource(c, u, null); } catch (Exception e) { ex.release(); throw e; }
        decode(ex, fromUs, toUs, cancel, sink);
    }

    static void decode(MediaExtractor ex, long fromUs, long toUs, AtomicBoolean cancel, Sink sink) throws Exception {
        MediaCodec dec = null;
        try {
            int tr = audioTrack(ex);
            if (tr < 0) throw new Exception("NO_AUDIO");
            ex.selectTrack(tr);
            MediaFormat fmt = ex.getTrackFormat(tr);
            int rate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE), ch = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
            if (fromUs > 0) ex.seekTo(fromUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
            dec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));
            dec.configure(fmt, null, null, 0);
            dec.start();
            MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
            boolean inEos = false;
            short[] tmp = new short[0];
            int enc = AudioFormat.ENCODING_PCM_16BIT;
            while (true) {
                if (cancel != null && cancel.get()) throw new InterruptedException("cancel");
                if (!inEos) {
                    int ii = dec.dequeueInputBuffer(10000);
                    if (ii >= 0) {
                        ByteBuffer b = dec.getInputBuffer(ii);
                        int n = ex.readSampleData(b, 0);
                        long pts = ex.getSampleTime();
                        if (n < 0 || (toUs > 0 && pts > toUs + 200000)) { dec.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inEos = true; }
                        else { dec.queueInputBuffer(ii, 0, n, pts, 0); ex.advance(); }
                    }
                }
                int oi = dec.dequeueOutputBuffer(bi, 10000);
                if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    MediaFormat of = dec.getOutputFormat();
                    rate = of.getInteger(MediaFormat.KEY_SAMPLE_RATE); ch = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                    if (of.containsKey("pcm-encoding")) enc = of.getInteger("pcm-encoding");
                } else if (oi >= 0) {
                    if (bi.size > 0) {
                        ByteBuffer ob = dec.getOutputBuffer(oi);
                        ob.position(bi.offset); ob.limit(bi.offset + bi.size);
                        int n;
                        if (enc == AudioFormat.ENCODING_PCM_FLOAT) {
                            java.nio.FloatBuffer fb = ob.order(ByteOrder.nativeOrder()).asFloatBuffer();
                            n = fb.remaining();
                            if (tmp.length < n) tmp = new short[n];
                            for (int i = 0; i < n; i++) { float v = fb.get(i); tmp[i] = (short) Math.max(-32768, Math.min(32767, Math.round(v * 32767f))); }
                        } else {
                            java.nio.ShortBuffer sb = ob.order(ByteOrder.nativeOrder()).asShortBuffer();
                            n = sb.remaining();
                            if (tmp.length < n) tmp = new short[n];
                            sb.get(tmp, 0, n);
                        }
                        long pts = bi.presentationTimeUs;
                        if (pts + (long) (n / Math.max(1, ch)) * 1000000L / rate >= fromUs && (toUs <= 0 || pts < toUs)) {
                            // trim the head of the first block
                            int skip = 0;
                            if (pts < fromUs) { skip = (int) ((fromUs - pts) * rate / 1000000L) * ch; skip = Math.min(skip, n); pts = fromUs; }
                            int len = n - skip;
                            if (toUs > 0) { long maxFrames = (toUs - pts) * rate / 1000000L; len = (int) Math.min(len, Math.max(0, maxFrames * ch)); }
                            if (len > 0) {
                                short[] blk = new short[len];
                                System.arraycopy(tmp, skip, blk, 0, len);
                                sink.pcm(blk, len, rate, ch, pts);
                            }
                        }
                    }
                    dec.releaseOutputBuffer(oi, false);
                    if ((bi.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                    if (toUs > 0 && bi.presentationTimeUs > toUs + 100000) break;
                }
            }
        } finally {
            try { if (dec != null) { dec.stop(); dec.release(); } } catch (Throwable ignored) {}
            ex.release();
        }
    }

    /** Peak envelope of the whole song, one value (0..1) per 100 ms. */
    static float[] wave(File f, final int durSec, AtomicBoolean cancel) throws Exception {
        final int n = Math.max(10, (durSec > 0 ? durSec : 600) * 10);
        final float[] w = new float[n];
        decode(f, 0, 0, cancel, new Sink() { public void pcm(short[] s, int len, int rate, int ch, long pts) {
            int frames = len / Math.max(1, ch);
            for (int i = 0; i < frames; i += 8) {
                long t = pts + (long) i * 1000000L / rate;
                int k = (int) (t / 100000L);
                if (k < 0 || k >= n) continue;
                float v = Math.abs(s[i * ch]) / 32768f;
                if (v > w[k]) w[k] = v;
            }
        }});
        float mx = 0.01f;
        for (float v : w) mx = Math.max(mx, v);
        for (int i = 0; i < n; i++) w[i] = w[i] / mx;
        return w;
    }

    /** PCM of a segment (stereo or mono 16-bit), for the AAC encoder. */
    static Pcm segment(File f, long fromMs, long toMs, AtomicBoolean cancel) throws Exception {
        final ByteArrayOutputStream bo = new ByteArrayOutputStream();
        final int[] fm = {44100, 2};
        decode(f, fromMs * 1000L, toMs * 1000L, cancel, new Sink() { public void pcm(short[] s, int len, int rate, int ch, long pts) {
            fm[0] = rate; fm[1] = ch;
            byte[] b = new byte[len * 2];
            for (int i = 0; i < len; i++) { b[2 * i] = (byte) (s[i] & 255); b[2 * i + 1] = (byte) ((s[i] >> 8) & 255); }
            bo.write(b, 0, b.length);
        }});
        byte[] raw = bo.toByteArray();
        Pcm p = new Pcm();
        p.rate = fm[0]; p.ch = Math.min(2, Math.max(1, fm[1]));
        int srcCh = Math.max(1, fm[1]);
        int frames = raw.length / 2 / srcCh;
        p.data = new short[frames * p.ch];
        for (int i = 0; i < frames; i++) for (int c = 0; c < p.ch; c++) {
            int k = (i * srcCh + c) * 2;
            p.data[i * p.ch + c] = (short) ((raw[k] & 255) | (raw[k + 1] << 8));
        }
        // 0.3 s fade in / out
        int fade = Math.min(frames / 3, (int) (p.rate * 0.3));
        for (int i = 0; i < fade; i++) {
            float g = i / (float) fade;
            for (int c = 0; c < p.ch; c++) {
                p.data[i * p.ch + c] = (short) (p.data[i * p.ch + c] * g);
                int j = (frames - 1 - i) * p.ch + c;
                p.data[j] = (short) (p.data[j] * g);
            }
        }
        return p;
    }
}
