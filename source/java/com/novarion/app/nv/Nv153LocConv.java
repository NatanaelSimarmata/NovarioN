package com.novarion.app.nv;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * NovarioN 1.23 r2 (worker loc, task 10/10b): the ONE MP4→MP3 converter (Buat Proyek › Pilih lagu › Perangkat › Video and
 * Perpustakaan › Musik lokal › Video › ⋮ Konversi ke MP3), plus the project-song file of a device song.
 *  - Decode: Android MediaExtractor + MediaCodec (Nv121Audio.decodeUri, the same decoder the video editor uses); if the phone
 *    cannot decode it, FFmpeg (Nv149Ff: mov/mp4 demuxer + aac/mp3/opus/vorbis decoders) as fallback.
 *  - Downmix >2 ch to stereo (Nv153LocPure), LAME resamples to 44.1/48 kHz. patch325: MP3 CBR 128/192/256/320 or VBR
 *    (Nv153LocMp3), or WAV 16/24-bit written streaming from the decoded 16-bit PCM (24-bit = PCM16 &lt;&lt; 8 container,
 *    NOT true hi-res — the UI says so).
 *  - Output: Music/NovarioN via MediaStore (Android 10+, no permission), public folder + media scan on Android 8–9.
 * Everything here runs on a worker thread; cancel is checked between blocks.
 */
final class Nv153LocConv {
    static final String TAG = "Nv153Loc";
    static final String DIR = "Music/NovarioN";
    private Nv153LocConv() {}

    interface Prog { void on(int pct); }   // -1 = unknown

    static final class NoAudio extends IOException { NoAudio() { super("NO_AUDIO"); } }

    static File tmpDir(Context c) { File d = new File(c.getCacheDir(), "nv153_conv"); d.mkdirs(); return d; }

    static void clearTmp(Context c) {
        try { File[] l = tmpDir(c).listFiles(); if (l != null) for (File f : l) f.delete(); } catch (Throwable ignored) {}
    }

    // =================================================================== encode
    /** patch325: one output sink (MP3 encoder or WAV writer) so both decode paths share the write logic. */
    interface Out {
        void write(short[] s, int frames) throws IOException;
        long frames();
        void finish() throws IOException;
        void close();
        int rate();
        int ch();
    }

    static Out openOut(File out, int rate, int ch, String title, String artist, int format, int kbps, int vbrQ) throws IOException {
        final int oc = Nv153LocPure.outChannels(ch);
        if (format == Nv325Pure.FORMAT_WAV16 || format == Nv325Pure.FORMAT_WAV24)
            return new WavOut(out, rate, oc, format == Nv325Pure.FORMAT_WAV24 ? 24 : 16);
        final Nv153LocMp3 enc = new Nv153LocMp3(out, rate, oc, title, artist, kbps, vbrQ);
        return new Out() {
            public void write(short[] s, int fr) throws IOException { enc.write(s, fr); }
            public long frames() { return enc.frames(); }
            public void finish() throws IOException { enc.finish(); }
            public void close() { enc.close(); }
            public int rate() { return enc.inRate; }
            public int ch() { return enc.ch; }
        };
    }

    /** WAV written streaming: placeholder header first, sizes patched at the end (RandomAccessFile seek 0).
     *  Source PCM is 16-bit; 24-bit samples are PCM16 << 8 (container only, no added resolution). */
    static final class WavOut implements Out {
        final RandomAccessFile f;
        final int rate, ch, bits;
        long data, frames;
        final byte[] buf = new byte[65536];
        int bn;

        WavOut(File out, int rate, int ch, int bits) throws IOException {
            this.rate = rate; this.ch = ch; this.bits = bits;
            byte[] head = Nv325Pure.wavHeader(rate, ch, bits, 0);
            if (head == null) throw new IOException("WAV: unsupported format " + rate + " Hz / " + ch + " ch / " + bits + "-bit");
            f = new RandomAccessFile(out, "rw");
            try {
                f.setLength(0);
                f.write(head);   // placeholder, patched in finish()
            } catch (IOException e) { try { f.close(); } catch (Throwable ignored) {} throw e; }
        }

        public void write(short[] s, int fr) throws IOException {
            int n = fr * ch;
            for (int i = 0; i < n; i++) {
                int v = s[i];
                if (bits == 24) { put(0); put(v); put(v >> 8); }   // (v << 8) little-endian
                else { put(v); put(v >> 8); }
            }
            frames += fr;
        }

        void put(int b) throws IOException {
            buf[bn++] = (byte) b;
            data++;
            if (bn == buf.length) { f.write(buf, 0, bn); bn = 0; }
        }

        public long frames() { return frames; }

        public void finish() throws IOException {
            if (bn > 0) { f.write(buf, 0, bn); bn = 0; }
            f.seek(0);
            byte[] head = Nv325Pure.wavHeader(rate, ch, bits, data);   // real RIFF/data sizes
            if (head != null) f.write(head);
            f.seek(f.length());
        }

        public void close() { try { f.close(); } catch (Throwable ignored) {} }
        public int rate() { return rate; }
        public int ch() { return ch; }
    }

    static int normFormat(int format) {
        return format == Nv325Pure.FORMAT_WAV16 || format == Nv325Pure.FORMAT_WAV24 ? format : Nv325Pure.FORMAT_MP3;
    }

    /** Any media Uri the phone can read (video or audio) -> MP3 CBR 192 file. durMs only drives the progress. */
    static void encodeUri(final Context c, Uri u, String name, final long durMs, final File out, final String title, final String artist,
                          final Prog p, final AtomicBoolean cancel) throws Exception {
        encodeUriOpts(c, u, name, durMs, out, title, artist, Nv325Pure.FORMAT_MP3, Nv153LocPure.KBPS, -1, p, cancel);
    }

    /** patch325: like encodeUri, to the chosen format (Nv325Pure.FORMAT_*; kbps/vbrQ only for MP3). */
    static void encodeUriOpts(final Context c, Uri u, String name, final long durMs, final File out, final String title, final String artist,
                              final int format0, final int kbps, final int vbrQ, final Prog p, final AtomicBoolean cancel) throws Exception {
        final int format = normFormat(format0);
        final Out[] enc = new Out[1];
        final AtomicLong frames = new AtomicLong();
        final int[] last = {-2};
        Exception first = null;
        try {
            final short[][] mix = {new short[0]};
            Nv121Audio.decodeUri(c, u, 0, 0, cancel, new Nv121Audio.Sink() { public void pcm(short[] s, int n, int rate, int ch, long pts) {
                try {
                    if (enc[0] == null) enc[0] = openOut(out, rate, ch, title, artist, format, kbps, vbrQ);
                    int oc = Nv153LocPure.outChannels(ch);
                    if (enc[0].rate() != rate || enc[0].ch() != oc) return;   // mid-stream format change (very rare): skip the odd block
                    short[] src = s; int fr;
                    if (ch > 2) {
                        if (mix[0].length < (n / ch) * 2) mix[0] = new short[(n / ch) * 2];
                        fr = Nv153LocPure.downmix(s, n, ch, mix[0]); src = mix[0];
                    } else fr = n / ch;
                    enc[0].write(src, fr);
                    frames.addAndGet(fr);
                    int pc = Nv153LocPure.pct(pts / 1000, durMs);
                    if (p != null && pc != last[0]) { last[0] = pc; p.on(pc); }
                } catch (IOException e) { throw new RuntimeException(e); }
            }});
            if (enc[0] == null || frames.get() == 0) throw new NoAudio();
            enc[0].finish();
            return;
        } catch (RuntimeException e) {
            first = e.getCause() instanceof Exception ? (Exception) e.getCause() : e;
        } catch (Exception e) {
            first = e;
        } finally {
            if (enc[0] != null) enc[0].close();
        }
        if (cancel.get()) throw new InterruptedException("cancel");
        boolean noAudio = first instanceof NoAudio || "NO_AUDIO".equals(first.getMessage());
        if (frames.get() > 0 && !noAudio) throw first;   // failed half way: a real error, not a format problem
        // FFmpeg fallback (formats / codecs the phone's MediaCodec does not have), to the same chosen format
        Log.i(TAG, "153 MediaCodec failed (" + first.getClass().getSimpleName() + "), trying FFmpeg");
        out.delete();
        Nv149Ra w = null;
        try {
            if (Nv149Ff.available()) {
                Nv149Ra ra = Nv149LmSrc.fd(c, u, name == null ? "video.mp4" : name);
                w = Nv149Ff.wav(ra);
                if (w == null) ra.close();
            }
        } catch (Throwable t) { Log.w(TAG, "153 ffmpeg open: " + t.getClass().getSimpleName()); }
        if (w == null) throw noAudio ? new NoAudio() : first;
        try { encodeWavOpts(w, out, title, artist, format, kbps, vbrQ, p, cancel); } finally { w.close(); }
    }

    /** WAV stream (Nv149Ff output: 16/24-bit PCM) -> MP3 CBR 192 file. */
    static void encodeWav(Nv149Ra w, File out, String title, String artist, Prog p, AtomicBoolean cancel) throws Exception {
        encodeWavOpts(w, out, title, artist, Nv325Pure.FORMAT_MP3, Nv153LocPure.KBPS, -1, p, cancel);
    }

    /** patch325: WAV stream -> the chosen format. Source is reduced to PCM16 first (Nv153LocPure.toS16). */
    static void encodeWavOpts(Nv149Ra w, File out, String title, String artist, int format0, int kbps, int vbrQ,
                              Prog p, AtomicBoolean cancel) throws Exception {
        int format = normFormat(format0);
        byte[] h = new byte[4096];
        int hn = 0;
        while (hn < h.length) { int r = w.read(hn, h, hn, h.length - hn); if (r <= 0) break; hn += r; }
        long[] fm = Nv153LocPure.wav(h, hn);
        if (fm == null) throw new IOException("not a PCM WAV");
        int rate = (int) fm[0], ch = (int) fm[1], bits = (int) fm[2];
        long pos = fm[3], len = fm[4] < 0 ? Long.MAX_VALUE : fm[4];
        int bps = bits / 8, frameB = bps * ch;
        int blkFrames = 8192;
        byte[] b = new byte[blkFrames * frameB];
        short[] s = new short[blkFrames * ch], m = new short[blkFrames * 2];
        Out enc = openOut(out, rate, ch, title, artist, format, kbps, vbrQ);
        try {
            long done = 0; int last = -2;
            while (done < len) {
                if (cancel.get()) throw new InterruptedException("cancel");
                int want = (int) Math.min(b.length, len - done);
                int got = 0;
                while (got < want) { int r = w.read(pos + done + got, b, got, want - got); if (r <= 0) break; got += r; }
                int whole = got / frameB * frameB;
                if (whole <= 0) break;
                int n = Nv153LocPure.toS16(b, 0, whole, bits, s);
                if (ch > 2) { int fr = Nv153LocPure.downmix(s, n, ch, m); enc.write(m, fr); }
                else enc.write(s, n / ch);
                done += whole;
                int pc = Nv153LocPure.pct(done, fm[4]);
                if (p != null && pc != last) { last = pc; p.on(pc); }
                if (got < want) break;
            }
            if (enc.frames() == 0) throw new NoAudio();
            enc.finish();
        } finally { enc.close(); }
    }

    // =================================================================== Music/NovarioN
    static final class Saved { long msId = -1; String name; boolean existed; }

    /** Copies the MP3 into Music/NovarioN. An MP3 with the same name and length there is reused (no "(2)" duplicates). */
    static Saved toMusic(Context c, File mp3, String name, String title, long durMs) throws Exception {
        return toMusic(c, mp3, name, title, durMs, "audio/mpeg");
    }

    /** patch325: like toMusic, with the MIME type of the chosen format (name already carries its extension). */
    static Saved toMusic(Context c, File mp3, String name, String title, long durMs, String mime) throws Exception {
        if (mime == null || mime.length() == 0) mime = "audio/mpeg";
        Saved r = new Saved();
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = c.getContentResolver();
            List<String> taken = new ArrayList<String>();
            Cursor cu = null;
            try {
                cu = cr.query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, new String[]{"_id", "_display_name", "duration"},
                        "relative_path=?", new String[]{DIR + "/"}, null);
                while (cu != null && cu.moveToNext()) {
                    String dn = cu.getString(1);
                    if (dn == null) continue;
                    taken.add(dn);
                    if (dn.equalsIgnoreCase(name) && Nv153LocPure.sameLength(cu.getLong(2), durMs)) { r.msId = cu.getLong(0); r.name = dn; r.existed = true; }
                }
            } catch (Throwable t) { Log.w(TAG, "153 query music", t); }
            finally { if (cu != null) cu.close(); }
            if (r.existed) return r;
            r.name = uniqueName(name, taken);
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, r.name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, DIR);
            v.put(MediaStore.MediaColumns.TITLE, title);
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri uri = cr.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, v);
            if (uri == null) throw new IOException("insert failed");
            try {
                OutputStream o = cr.openOutputStream(uri);
                if (o == null) throw new IOException("cannot open the output file");
                try { copy(mp3, o); } finally { o.close(); }
                ContentValues v2 = new ContentValues();
                v2.put(MediaStore.MediaColumns.IS_PENDING, 0);
                cr.update(uri, v2, null, null);
            } catch (Exception e) {
                try { cr.delete(uri, null, null); } catch (Throwable ignored) {}
                throw e;
            }
            r.msId = ContentUris.parseId(uri);
            Log.i(TAG, "153 saved " + DIR + "/" + r.name);
            return r;
        }
        // Android 8–9: public folder (WRITE_EXTERNAL_STORAGE maxSdk 28 is already declared) + media scan for the id
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "NovarioN");
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("mkdirs");
        List<String> taken = new ArrayList<String>();
        String[] have = dir.list();
        if (have != null) for (String x : have) taken.add(x);
        r.name = uniqueName(name, taken);
        File f = new File(dir, r.name);
        FileOutputStream o = new FileOutputStream(f);
        try { copy(mp3, o); } catch (Exception e) { o.close(); f.delete(); throw e; } finally { try { o.close(); } catch (Throwable ignored) {} }
        final CountDownLatch l = new CountDownLatch(1);
        final Uri[] got = new Uri[1];
        MediaScannerConnection.scanFile(c, new String[]{f.getPath()}, new String[]{mime}, new MediaScannerConnection.OnScanCompletedListener() {
            public void onScanCompleted(String path, Uri uri) { got[0] = uri; l.countDown(); }
        });
        l.await(15, TimeUnit.SECONDS);
        if (got[0] != null) try { r.msId = ContentUris.parseId(got[0]); } catch (Throwable ignored) {}
        return r;
    }

    /** uniqueName for any extension ("x.wav" -> "x (2).wav"); Nv153LocPure.uniqueName only knows ".mp3". */
    static String uniqueName(String name, List<String> taken) {
        if (!Nv153LocPure.containsIgnoreCase(taken, name)) return name;
        int d = name.lastIndexOf('.');
        String b = d > 0 ? name.substring(0, d) : name, ext = d > 0 ? name.substring(d) : "";
        for (int i = 2; i < 10000; i++) {
            String n = b + " (" + i + ")" + ext;
            if (!Nv153LocPure.containsIgnoreCase(taken, n)) return n;
        }
        return b + " (" + System.currentTimeMillis() + ")" + ext;
    }

    static void copy(File f, OutputStream o) throws IOException {
        InputStream in = new FileInputStream(f);
        try { byte[] b = new byte[65536]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n); } finally { in.close(); }
    }

    // =================================================================== project song file of a device song
    /**
     * The audio file Buat Proyek decodes for a device song ("LOCAL_<id>", "nvl:m:", "nvl:d:"), in Nv121Audio's cache under the
     * name Nv121Audio.fetch looks for first — so every existing fetch() caller finds it too. Normal formats are copied as they
     * are; FFmpeg-only formats (DSD, APE, WavPack, ALAC…) are converted to MP3 once. Worker thread.
     */
    static File projectFile(Context c, String id, Nv121Audio.Prog prog, AtomicBoolean cancel) throws Exception {
        File dir = Nv121Audio.dir(c);
        String pre = Nv153LocPure.srcPrefix(Nv105Dl.clean(id));
        File[] have = dir.listFiles();
        if (have != null) for (File f : have) if (f.getName().startsWith(pre) && !f.getName().endsWith(".part") && f.length() > 0) return f;
        Nv149Ra ra;
        if (id.startsWith("LOCAL_")) {
            Uri u = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, Long.parseLong(id.substring(6)));
            ra = Nv149LmSrc.fd(c, u, Nv149LmSrc.msName(c, u));
        } else ra = Nv149LmSrc.open(id);
        boolean closeRa = true;
        try {
            if (Nv149Ff.available() && Nv149Ff.handles(ra)) {
                Nv149Ra w = Nv149Ff.wav(ra);
                if (w != null) {
                    closeRa = false;   // closing w closes ra
                    File part = new File(dir, pre + "mp3.part"), fin = new File(dir, pre + "mp3");
                    final Nv121Audio.Prog pp = prog;
                    try {
                        encodeWav(w, part, null, null, pp == null ? null : new Prog() { public void on(int pct) { if (pct >= 0) pp.on(pct); } }, cancel);
                    } catch (Exception e) { part.delete(); throw e; } finally { w.close(); }
                    if (!part.renameTo(fin)) { part.delete(); throw new IOException("rename"); }
                    return fin;
                }
            }
            File part = new File(dir, pre + Nv153LocPure.cacheExt(ra.name()) + ".part"), fin = new File(dir, pre + Nv153LocPure.cacheExt(ra.name()));
            long total = ra.length(), pos = 0; int last = -2;
            OutputStream o = new FileOutputStream(part);
            try {
                byte[] b = new byte[131072];
                while (true) {
                    if (cancel != null && cancel.get()) throw new InterruptedException("cancel");
                    int n = ra.read(pos, b, 0, b.length);
                    if (n <= 0) break;
                    o.write(b, 0, n); pos += n;
                    int pc = Nv153LocPure.pct(pos, total);
                    if (prog != null && pc >= 0 && pc != last) { last = pc; prog.on(pc); }
                }
            } catch (Exception e) { o.close(); part.delete(); throw e; }
            finally { try { o.close(); } catch (Throwable ignored) {} }
            if (pos == 0) { part.delete(); throw new IOException("empty file"); }
            if (!part.renameTo(fin)) { part.delete(); throw new IOException("rename"); }
            return fin;
        } finally { if (closeRa) ra.close(); }
    }

    /** Puts a converted MP3 where projectFile() / Nv121Audio.fetch find it for id (moves the temp file). */
    static void adopt(Context c, File mp3, String id) {
        try {
            File fin = new File(Nv121Audio.dir(c), Nv153LocPure.srcPrefix(Nv105Dl.clean(id)) + "mp3");
            if (fin.exists()) fin.delete();
            if (!mp3.renameTo(fin)) {
                OutputStream o = new FileOutputStream(fin);
                try { copy(mp3, o); } finally { o.close(); }
                mp3.delete();
            }
        } catch (Throwable t) { Log.w(TAG, "153 adopt", t); }
    }
}
