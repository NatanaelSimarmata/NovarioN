package com.novarion.app.nv;

import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.os.Build;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 250 — gabung video-only + audio-only DASH tanpa re-encode.
 *
 * MP4 (H.264+AAC): remux sendiri fMP4/MP4 -> MP4 biasa (moov di depan). Jalur lama
 * MediaExtractor->MediaMuxer TIDAK bisa membawa DTS: BufferInfo hanya punya PTS,
 * padahal sampel avc1 YouTube datang urutan decode dengan PTS tidak monoton
 * (B-frame: 0,40,160,80,120,... ms). MPEG4Writer menolak frame out-of-order
 * ("do not support out of order frames") -> writeSampleData/stop gagal ->
 * tx152_yt_muxfail di HP nyata. Di sini DTS+CTO dibaca persis dari tfdt/trun
 * (atau stts/ctts MP4 biasa) dan ditulis ulang sebagai stts/ctts/stss/stsz/
 * stsc/stco, jadi urutan tampil dan sinkron A/V persis sumbernya.
 *
 * WebM (VP9+Opus, 2K): tetap MediaMuxer (API 29+), timestamp dinormalkan
 * (shift bersama, monoton per trek) — clamp Math.max(0,pts) lama membuat PTS
 * duplikat yang juga ditolak muxer.
 *
 * Bila struktur MP4 tidak dikenali remuxer, jatuh ke MediaMuxer ternormalkan;
 * pemanggil (Nv140YtStream) masih mencoba format progressive sebelum gagal.
 */
final class Nv140DlMux {
    private Nv140DlMux() {}

    interface Prog { void on(long doneUs, long totalUs); }

    static void mux(File video, File audio, File out, boolean webm, AtomicBoolean cancel, Prog p) throws Nv140DlNet.DlEx {
        if (!webm) {
            try {
                remuxMp4(video, audio, out, cancel, p);
                return;
            } catch (Nv140DlNet.DlEx e) {
                if ("cancel".equals(e.code)) { deleteQuiet(out); throw e; }
                android.util.Log.w("NovarioN", "250 remux mp4 gagal, coba MediaMuxer: " + e.getMessage());
                deleteQuiet(out);
            } catch (Throwable t) {
                android.util.Log.w("NovarioN", "250 remux mp4", t);
                deleteQuiet(out);
            }
        }
        muxViaMediaMuxer(video, audio, out, webm, cancel, p);
    }

    static void deleteQuiet(File f) { try { if (f != null) f.delete(); } catch (Throwable ignored) {} }

    // ================================================================ remux MP4
    static final class Sample {
        long offset; int size; long dts; long cto; int dur; boolean sync = true;
    }

    static final class Track {
        File file; RandomAccessFile raf;
        int id; boolean video; int timescale;
        byte[] stsd, hdlr, mediaHeader, dinf; // box mentah dari sumber
        int widthFp, heightFp;                // tkhd 16.16
        final List<Sample> samples = new ArrayList<Sample>();
        long durationTicks;                   // jumlah durasi sampel
        long editOffset;                      // media_time elst hasil hitung (tick trek)
        java.util.HashSet<Integer> syncSet;   // stss MP4 biasa
    }

    static final class Box {
        String type; long start; long size; int header;
        long body() { return start + header; }
        long end() { return start + size; }
    }

    static Box readBox(RandomAccessFile raf, long pos, long limit) throws Exception {
        if (pos + 8 > limit) return null;
        raf.seek(pos);
        long size = raf.readInt() & 0xffffffffL;
        byte[] t = new byte[4]; raf.readFully(t);
        Box b = new Box();
        b.type = new String(t, "ISO-8859-1"); b.start = pos; b.header = 8;
        if (size == 1) { size = raf.readLong(); b.header = 16; }
        else if (size == 0) size = limit - pos;
        if (size < b.header || pos + size > limit + 8) throw new Nv140DlNet.DlEx("mux", "box rusak");
        b.size = Math.min(size, limit - pos);
        return b;
    }

    static byte[] readRaw(RandomAccessFile raf, Box b) throws Exception {
        if (b.size > (4 << 20)) throw new Nv140DlNet.DlEx("mux", "box terlalu besar");
        byte[] d = new byte[(int) b.size];
        raf.seek(b.start); raf.readFully(d);
        return d;
    }

    static int u32(byte[] d, int o) {
        return ((d[o] & 0xff) << 24) | ((d[o + 1] & 0xff) << 16) | ((d[o + 2] & 0xff) << 8) | (d[o + 3] & 0xff);
    }
    static long u64(byte[] d, int o) { return ((long) u32(d, o) << 32) | (u32(d, o + 4) & 0xffffffffL); }

    /** Baca satu file DASH (fMP4 atau MP4 biasa) jadi Track+sampel. */
    static Track parseTrack(File f, boolean wantVideo) throws Exception {
        Track tr = new Track();
        tr.file = f; tr.video = wantVideo;
        tr.raf = new RandomAccessFile(f, "r");
        long len = tr.raf.length();
        // data untuk MP4 biasa (stbl) bila tidak ada moof
        int[] sttsDur = null; long[] ctts = null; boolean[] sync = null;
        int[] sizes = null; long[] chunkOff = null; int[][] stsc = null;
        long pos = 0;
        while (pos + 8 <= len) {
            Box b = readBox(tr.raf, pos, len);
            if (b == null) break;
            if ("moov".equals(b.type)) {
                long p = b.body();
                while (p + 8 <= b.end()) {
                    Box c = readBox(tr.raf, p, b.end()); if (c == null) break;
                    if ("trak".equals(c.type)) {
                        long q = c.body();
                        while (q + 8 <= c.end()) {
                            Box d = readBox(tr.raf, q, c.end()); if (d == null) break;
                            if ("tkhd".equals(d.type)) {
                                byte[] raw = readRaw(tr.raf, d);
                                int ver = raw[8] & 0xff;
                                tr.id = u32(raw, ver == 1 ? 28 : 20);
                                tr.widthFp = u32(raw, raw.length - 8);
                                tr.heightFp = u32(raw, raw.length - 4);
                            } else if ("mdia".equals(d.type)) {
                                long r = d.body();
                                while (r + 8 <= d.end()) {
                                    Box e = readBox(tr.raf, r, d.end()); if (e == null) break;
                                    if ("mdhd".equals(e.type)) {
                                        byte[] raw = readRaw(tr.raf, e);
                                        int ver = raw[8] & 0xff;
                                        tr.timescale = u32(raw, ver == 1 ? 28 : 20);
                                    } else if ("hdlr".equals(e.type)) {
                                        tr.hdlr = readRaw(tr.raf, e);
                                    } else if ("minf".equals(e.type)) {
                                        long s = e.body();
                                        while (s + 8 <= e.end()) {
                                            Box g = readBox(tr.raf, s, e.end()); if (g == null) break;
                                            if ("vmhd".equals(g.type) || "smhd".equals(g.type)) tr.mediaHeader = readRaw(tr.raf, g);
                                            else if ("dinf".equals(g.type)) tr.dinf = readRaw(tr.raf, g);
                                            else if ("stbl".equals(g.type)) {
                                                long u = g.body();
                                                while (u + 8 <= g.end()) {
                                                    Box h = readBox(tr.raf, u, g.end()); if (h == null) break;
                                                    if ("stsd".equals(h.type)) tr.stsd = readRaw(tr.raf, h);
                                                    else if ("stts".equals(h.type)) sttsDur = expandRuns(readRaw(tr.raf, h), false);
                                                    else if ("ctts".equals(h.type)) ctts = expandRunsL(readRaw(tr.raf, h));
                                                    else if ("stss".equals(h.type)) {
                                                        byte[] raw = readRaw(tr.raf, h);
                                                        int n = u32(raw, 12); sync = new boolean[0];
                                                        java.util.HashSet<Integer> set = new java.util.HashSet<Integer>();
                                                        for (int i = 0; i < n; i++) set.add(u32(raw, 16 + i * 4));
                                                        tr.syncSet = set;
                                                    } else if ("stsz".equals(h.type)) {
                                                        byte[] raw = readRaw(tr.raf, h);
                                                        int fixed = u32(raw, 12), n = u32(raw, 16);
                                                        sizes = new int[n];
                                                        for (int i = 0; i < n; i++) sizes[i] = fixed != 0 ? fixed : u32(raw, 20 + i * 4);
                                                    } else if ("stco".equals(h.type) || "co64".equals(h.type)) {
                                                        byte[] raw = readRaw(tr.raf, h);
                                                        int n = u32(raw, 12); chunkOff = new long[n];
                                                        for (int i = 0; i < n; i++)
                                                            chunkOff[i] = "co64".equals(h.type) ? u64(raw, 16 + i * 8) : (u32(raw, 16 + i * 4) & 0xffffffffL);
                                                    } else if ("stsc".equals(h.type)) {
                                                        byte[] raw = readRaw(tr.raf, h);
                                                        int n = u32(raw, 12); stsc = new int[n][2];
                                                        for (int i = 0; i < n; i++) { stsc[i][0] = u32(raw, 16 + i * 12); stsc[i][1] = u32(raw, 20 + i * 12); }
                                                    }
                                                    u = h.end();
                                                }
                                            }
                                            s = g.end();
                                        }
                                    }
                                    r = e.end();
                                }
                            }
                            q = d.end();
                        }
                    }
                    p = c.end();
                }
            } else if ("moof".equals(b.type)) {
                parseMoof(tr, b);
            }
            pos = b.end();
        }
        if (tr.samples.isEmpty() && sizes != null && chunkOff != null && stsc != null && sttsDur != null) {
            // MP4 biasa: bangun sampel dari stbl
            int idx = 0; long dts = 0;
            for (int ch = 0; ch < chunkOff.length && idx < sizes.length; ch++) {
                int per = 1;
                for (int[] e : stsc) if (e[0] <= ch + 1) per = e[1];
                long off = chunkOff[ch];
                for (int k = 0; k < per && idx < sizes.length; k++, idx++) {
                    Sample sm = new Sample();
                    sm.offset = off; sm.size = sizes[idx]; sm.dts = dts;
                    sm.dur = idx < sttsDur.length ? sttsDur[idx] : 0;
                    sm.cto = ctts != null && idx < ctts.length ? ctts[idx] : 0;
                    sm.sync = tr.syncSet == null || tr.syncSet.contains(idx + 1);
                    dts += sm.dur;
                    off += sm.size;
                    tr.samples.add(sm);
                }
            }
        }
        if (tr.stsd == null || tr.timescale <= 0 || tr.samples.isEmpty())
            throw new Nv140DlNet.DlEx("mux", "trek tidak dikenali");
        // durasi sampel terakhir / yang 0: pakai durasi sebelumnya
        int lastDur = 0;
        for (Sample sm : tr.samples) {
            if (sm.dur <= 0) sm.dur = lastDur;
            if (sm.dur > 0) lastDur = sm.dur;
            if (sm.size <= 0 || sm.offset < 0 || sm.offset + sm.size > len)
                throw new Nv140DlNet.DlEx("mux", "sampel di luar file");
            tr.durationTicks += sm.dur;
        }
        if (tr.durationTicks <= 0) throw new Nv140DlNet.DlEx("mux", "durasi kosong");
        return tr;
    }

    static int[] expandRuns(byte[] raw, boolean signed) {
        int n = u32(raw, 12); long total = 0;
        for (int i = 0; i < n; i++) total += u32(raw, 16 + i * 8) & 0xffffffffL;
        if (total > 4_000_000L) return new int[0];
        int[] out = new int[(int) total]; int idx = 0;
        for (int i = 0; i < n; i++) {
            int cnt = u32(raw, 16 + i * 8), val = u32(raw, 20 + i * 8);
            for (int k = 0; k < cnt && idx < out.length; k++) out[idx++] = val;
        }
        return out;
    }

    static long[] expandRunsL(byte[] raw) {
        int ver = raw[8] & 0xff;
        int n = u32(raw, 12); long total = 0;
        for (int i = 0; i < n; i++) total += u32(raw, 16 + i * 8) & 0xffffffffL;
        if (total > 4_000_000L) return new long[0];
        long[] out = new long[(int) total]; int idx = 0;
        for (int i = 0; i < n; i++) {
            int cnt = u32(raw, 16 + i * 8), val = u32(raw, 20 + i * 8);
            long v = ver == 1 ? val : (val & 0xffffffffL);
            for (int k = 0; k < cnt && idx < out.length; k++) out[idx++] = v;
        }
        return out;
    }

    static void parseMoof(Track tr, Box moof) throws Exception {
        long p = moof.body();
        while (p + 8 <= moof.end()) {
            Box traf = readBox(tr.raf, p, moof.end()); if (traf == null) break;
            if ("traf".equals(traf.type)) {
                long baseDataOffset = -1; boolean defaultBaseMoof = false;
                int defDur = 0, defSize = 0, defFlags = 0; boolean hasDefFlags = false;
                long decodeTime = -1;
                // kumpulkan trun dulu (tfhd/tfdt bisa sesudah? urutan baku tfhd,tfdt,trun; tetap dua lintasan)
                List<Box> truns = new ArrayList<Box>();
                long q = traf.body();
                while (q + 8 <= traf.end()) {
                    Box c = readBox(tr.raf, q, traf.end()); if (c == null) break;
                    if ("tfhd".equals(c.type)) {
                        byte[] raw = readRaw(tr.raf, c);
                        int flags = u32(raw, 8) & 0xffffff;
                        defaultBaseMoof = (flags & 0x020000) != 0;
                        int o = 16; // sesudah size+type+ver/flags+trackID
                        if ((flags & 0x000001) != 0) { baseDataOffset = u64(raw, o); o += 8; }
                        if ((flags & 0x000002) != 0) o += 4;
                        if ((flags & 0x000008) != 0) { defDur = u32(raw, o); o += 4; }
                        if ((flags & 0x000010) != 0) { defSize = u32(raw, o); o += 4; }
                        if ((flags & 0x000020) != 0) { defFlags = u32(raw, o); hasDefFlags = true; }
                    } else if ("tfdt".equals(c.type)) {
                        byte[] raw = readRaw(tr.raf, c);
                        int ver = raw[8] & 0xff;
                        decodeTime = ver == 1 ? u64(raw, 12) : (u32(raw, 12) & 0xffffffffL);
                    } else if ("trun".equals(c.type)) {
                        truns.add(c);
                    }
                    q = c.end();
                }
                long dts = decodeTime >= 0 ? decodeTime
                        : (tr.samples.isEmpty() ? 0 : tr.samples.get(tr.samples.size() - 1).dts + tr.samples.get(tr.samples.size() - 1).dur);
                long nextOffset = -1;
                for (Box tb : truns) {
                    byte[] raw = readRaw(tr.raf, tb);
                    int ver = raw[8] & 0xff;
                    int flags = u32(raw, 8) & 0xffffff;
                    int count = u32(raw, 12);
                    int o = 16;
                    long dataOffset = -1; int firstFlags = 0; boolean hasFirstFlags = false;
                    if ((flags & 0x000001) != 0) { dataOffset = u32(raw, o); o += 4; }
                    if ((flags & 0x000004) != 0) { firstFlags = u32(raw, o); hasFirstFlags = true; o += 4; }
                    long sampleOff;
                    if (dataOffset >= 0)
                        sampleOff = (baseDataOffset >= 0 ? baseDataOffset : moof.start) + dataOffset;
                    else if (nextOffset >= 0) sampleOff = nextOffset;
                    else if (baseDataOffset >= 0) sampleOff = baseDataOffset;
                    else sampleOff = moof.end() + 8; // mdat sesudah moof (kasus langka)
                    for (int i = 0; i < count; i++) {
                        Sample sm = new Sample();
                        sm.dur = defDur; sm.size = defSize; sm.cto = 0;
                        int sflags = hasDefFlags ? defFlags : 0;
                        if (i == 0 && hasFirstFlags) sflags = firstFlags;
                        if ((flags & 0x000100) != 0) { sm.dur = u32(raw, o); o += 4; }
                        if ((flags & 0x000200) != 0) { sm.size = u32(raw, o); o += 4; }
                        if ((flags & 0x000400) != 0) { sflags = u32(raw, o); o += 4; }
                        if ((flags & 0x000800) != 0) { int v = u32(raw, o); o += 4; sm.cto = ver == 1 ? v : (v & 0xffffffffL); }
                        sm.offset = sampleOff; sm.dts = dts;
                        sm.sync = (sflags & 0x00010000) == 0; // sample_is_non_sync_sample
                        sampleOff += sm.size;
                        dts += sm.dur;
                        tr.samples.add(sm);
                    }
                    nextOffset = sampleOff;
                }
            }
            p = traf.end();
        }
    }

    static final class Chunk {
        Track track; int from, count; long startUs; long offset; // offset di file hasil
    }

    static void remuxMp4(File video, File audio, File out, AtomicBoolean cancel, Prog p) throws Exception {
        Track v = null, a = null;
        FileOutputStream fos = null;
        try {
            v = parseTrack(video, true);
            a = parseTrack(audio, false);
            // Normalisasi titik nol bersama: geser DTS kedua trek sama besar (dalam
            // detik) supaya trek yang mulai paling awal di 0, sinkron tetap.
            long firstUs = Math.min(v.samples.get(0).dts * 1000000L / v.timescale,
                                    a.samples.get(0).dts * 1000000L / a.timescale);
            if (firstUs != 0) {
                shiftDts(v, Math.round(firstUs * (double) v.timescale / 1000000.0));
                shiftDts(a, Math.round(firstUs * (double) a.timescale / 1000000.0));
            }
            // Offset presentasi (B-frame reorder / priming): elst media_time =
            // min(CTS) relatif trek paling awal, hanya bila selisihnya <=1 dtk
            // (selisih besar = trek memang mulai terlambat, jangan ditarik).
            long minCtsV = minCts(v), minCtsA = minCts(a);
            long minCtsUs = Math.min(minCtsV * 1000000L / v.timescale, minCtsA * 1000000L / a.timescale);
            v.editOffset = editFor(v, minCtsV, minCtsUs);
            a.editOffset = editFor(a, minCtsA, minCtsUs);

            List<Chunk> chunks = new ArrayList<Chunk>();
            addChunks(chunks, v); addChunks(chunks, a);
            java.util.Collections.sort(chunks, new java.util.Comparator<Chunk>() {
                public int compare(Chunk x, Chunk y) { return x.startUs < y.startUs ? -1 : (x.startUs > y.startUs ? 1 : 0); }
            });
            long totalBytes = 0;
            for (Chunk c : chunks) for (int i = 0; i < c.count; i++) totalBytes += c.track.samples.get(c.from + i).size;
            long totalUs = Math.max(v.durationTicks * 1000000L / v.timescale, a.durationTicks * 1000000L / a.timescale);

            byte[] ftyp = ftyp();
            // moov dibangun dua kali: ukuran tetap untuk pilihan stco/co64 yang sama,
            // jadi offset chunk bisa dihitung sebelum menulis mdat (faststart).
            boolean use64 = false;
            byte[] moov;
            while (true) {
                long mdatHeader = totalBytes + 8 > 0xfffffff0L ? 16 : 8;
                long mdatData = (long) ftyp.length + moovLen(v, a, chunks, use64) + mdatHeader;
                long off = mdatData;
                for (Chunk c : chunks) {
                    c.offset = off;
                    for (int i = 0; i < c.count; i++) off += c.track.samples.get(c.from + i).size;
                }
                if (!use64 && off > 0xfffffff0L) { use64 = true; continue; }
                moov = buildMoov(v, a, chunks, use64);
                break;
            }
            fos = new FileOutputStream(out, false);
            fos.write(ftyp);
            fos.write(moov);
            // header mdat (64-bit size bila perlu)
            if (totalBytes + 8 > 0xfffffff0L) {
                writeInt(fos, 1); fos.write(new byte[]{'m', 'd', 'a', 't'}); writeLong(fos, totalBytes + 16);
            } else {
                writeInt(fos, (int) (totalBytes + 8)); fos.write(new byte[]{'m', 'd', 'a', 't'});
            }
            byte[] buf = new byte[256 << 10];
            long doneBytes = 0; long lastProg = 0;
            for (Chunk c : chunks) {
                for (int i = 0; i < c.count; i++) {
                    if (cancel != null && cancel.get())
                        throw new Nv140DlNet.DlEx("cancel", Nv105T.t("tx152_yt_cancel"));
                    Sample sm = c.track.samples.get(c.from + i);
                    c.track.raf.seek(sm.offset);
                    int left = sm.size;
                    while (left > 0) {
                        int n = c.track.raf.read(buf, 0, Math.min(buf.length, left));
                        if (n <= 0) throw new Nv140DlNet.DlEx("mux", "baca sampel gagal");
                        fos.write(buf, 0, n); left -= n; doneBytes += n;
                    }
                    if (p != null && doneBytes - lastProg > (1 << 20)) {
                        lastProg = doneBytes;
                        p.on(totalUs * doneBytes / Math.max(1, totalBytes), totalUs);
                    }
                }
            }
            fos.flush(); fos.close(); fos = null;
            if (p != null) p.on(totalUs, totalUs);
        } finally {
            if (fos != null) try { fos.close(); } catch (Throwable ignored) {}
            if (v != null && v.raf != null) try { v.raf.close(); } catch (Throwable ignored) {}
            if (a != null && a.raf != null) try { a.raf.close(); } catch (Throwable ignored) {}
        }
    }

    static void shiftDts(Track t, long ticks) { for (Sample s : t.samples) s.dts -= ticks; }

    static long minCts(Track t) {
        long m = Long.MAX_VALUE;
        for (Sample s : t.samples) m = Math.min(m, s.dts + s.cto);
        return m;
    }

    static long editFor(Track t, long minCts, long globalMinCtsUs) {
        long diffUs = minCts * 1000000L / t.timescale - globalMinCtsUs;
        if (diffUs <= 0 || diffUs > 1000000L) return 0;
        return Math.max(0, minCts - Math.round(globalMinCtsUs * (double) t.timescale / 1000000.0));
    }

    static void addChunks(List<Chunk> out, Track t) {
        int i = 0;
        while (i < t.samples.size()) {
            Chunk c = new Chunk();
            c.track = t; c.from = i;
            long startDts = t.samples.get(i).dts;
            c.startUs = startDts * 1000000L / t.timescale;
            long limit = startDts + t.timescale; // ~1 detik per chunk
            int n = 0;
            while (i + n < t.samples.size() && (n == 0 || t.samples.get(i + n).dts < limit)) n++;
            c.count = n; i += n;
            out.add(c);
        }
    }

    // ---- penulisan box ----
    static void writeInt(FileOutputStream fos, int v) throws Exception {
        fos.write(new byte[]{(byte) (v >>> 24), (byte) (v >>> 16), (byte) (v >>> 8), (byte) v});
    }
    static void writeLong(FileOutputStream fos, long v) throws Exception {
        writeInt(fos, (int) (v >>> 32)); writeInt(fos, (int) v);
    }

    static final class BW {
        final ByteArrayOutputStream o = new ByteArrayOutputStream();
        BW u8(int v) { o.write(v & 0xff); return this; }
        BW u16(int v) { o.write((v >>> 8) & 0xff); o.write(v & 0xff); return this; }
        BW u32(long v) { o.write((int) (v >>> 24) & 0xff); o.write((int) (v >>> 16) & 0xff); o.write((int) (v >>> 8) & 0xff); o.write((int) v & 0xff); return this; }
        BW u64(long v) { u32(v >>> 32); u32(v); return this; }
        BW raw(byte[] d) { o.write(d, 0, d.length); return this; }
        BW type(String t) { for (int i = 0; i < 4; i++) o.write(t.charAt(i)); return this; }
        byte[] box(String t) {
            byte[] body = o.toByteArray();
            ByteArrayOutputStream r = new ByteArrayOutputStream(body.length + 8);
            BW h = new BW(); h.u32(body.length + 8L); h.type(t);
            byte[] hb = h.o.toByteArray(); r.write(hb, 0, hb.length); r.write(body, 0, body.length);
            return r.toByteArray();
        }
    }

    static byte[] ftyp() {
        BW w = new BW();
        w.type("isom"); w.u32(512); w.type("isom"); w.type("iso2"); w.type("avc1"); w.type("mp41");
        return w.box("ftyp");
    }

    static int moovLen(Track v, Track a, List<Chunk> chunks, boolean use64) {
        return buildMoov(v, a, chunks, use64).length;
    }

    static byte[] buildMoov(Track v, Track a, List<Chunk> chunks, boolean use64) {
        long durMs = Math.max(v.durationTicks * 1000L / v.timescale, a.durationTicks * 1000L / a.timescale);
        BW mvhd = new BW();
        mvhd.u32(0); mvhd.u32(0); mvhd.u32(0); mvhd.u32(1000); mvhd.u32(durMs);
        mvhd.u32(0x00010000); mvhd.u16(0x0100); mvhd.u16(0); mvhd.u32(0); mvhd.u32(0);
        mvhd.u32(0x00010000); mvhd.u32(0); mvhd.u32(0); mvhd.u32(0); mvhd.u32(0x00010000);
        mvhd.u32(0); mvhd.u32(0); mvhd.u32(0); mvhd.u32(0x40000000);
        for (int i = 0; i < 6; i++) mvhd.u32(0);
        mvhd.u32(3); // next track id
        BW moov = new BW();
        moov.raw(mvhd.box("mvhd"));
        moov.raw(buildTrak(v, 1, chunks, use64));
        moov.raw(buildTrak(a, 2, chunks, use64));
        return moov.box("moov");
    }

    static byte[] buildTrak(Track t, int trackId, List<Chunk> chunks, boolean use64) {
        long durMs = t.durationTicks * 1000L / t.timescale;
        BW tkhd = new BW();
        tkhd.u32(7); // version 0, enabled|in_movie|in_preview
        tkhd.u32(0); tkhd.u32(0); tkhd.u32(trackId); tkhd.u32(0); tkhd.u32(durMs);
        tkhd.u32(0); tkhd.u32(0);
        tkhd.u16(0); tkhd.u16(0); tkhd.u16(t.video ? 0 : 0x0100); tkhd.u16(0);
        tkhd.u32(0x00010000); tkhd.u32(0); tkhd.u32(0); tkhd.u32(0); tkhd.u32(0x00010000);
        tkhd.u32(0); tkhd.u32(0); tkhd.u32(0); tkhd.u32(0x40000000);
        tkhd.u32(t.video ? t.widthFp : 0); tkhd.u32(t.video ? t.heightFp : 0);

        BW mdhd = new BW();
        mdhd.u32(0); mdhd.u32(0); mdhd.u32(0); mdhd.u32(t.timescale); mdhd.u32(t.durationTicks);
        mdhd.u16(0x55c4); mdhd.u16(0); // 'und'

        BW stbl = new BW();
        stbl.raw(t.stsd);
        // stts
        BW stts = new BW(); stts.u32(0);
        List<long[]> runs = new ArrayList<long[]>();
        for (Sample s : t.samples) {
            if (!runs.isEmpty() && runs.get(runs.size() - 1)[1] == s.dur) runs.get(runs.size() - 1)[0]++;
            else runs.add(new long[]{1, s.dur});
        }
        stts.u32(runs.size());
        for (long[] r : runs) { stts.u32(r[0]); stts.u32(r[1]); }
        stbl.raw(stts.box("stts"));
        // ctts bila ada offset presentasi
        boolean anyCto = false, negCto = false;
        for (Sample s : t.samples) { if (s.cto != 0) anyCto = true; if (s.cto < 0) negCto = true; }
        if (anyCto) {
            BW ctts = new BW(); ctts.u32(negCto ? 0x01000000L : 0);
            List<long[]> cr = new ArrayList<long[]>();
            for (Sample s : t.samples) {
                if (!cr.isEmpty() && cr.get(cr.size() - 1)[1] == s.cto) cr.get(cr.size() - 1)[0]++;
                else cr.add(new long[]{1, s.cto});
            }
            ctts.u32(cr.size());
            for (long[] r : cr) { ctts.u32(r[0]); ctts.u32(r[1]); }
            stbl.raw(ctts.box("ctts"));
        }
        // stss bila tidak semua sync
        int syncCount = 0;
        for (Sample s : t.samples) if (s.sync) syncCount++;
        if (syncCount > 0 && syncCount < t.samples.size()) {
            BW stss = new BW(); stss.u32(0); stss.u32(syncCount);
            for (int i = 0; i < t.samples.size(); i++) if (t.samples.get(i).sync) stss.u32(i + 1L);
            stbl.raw(stss.box("stss"));
        }
        // chunk trek ini urut waktu (= urut sampel)
        List<Chunk> mine = new ArrayList<Chunk>();
        for (Chunk c : chunks) if (c.track == t) mine.add(c);
        java.util.Collections.sort(mine, new java.util.Comparator<Chunk>() {
            public int compare(Chunk x, Chunk y) { return x.from - y.from; }
        });
        BW stsc = new BW(); stsc.u32(0);
        List<long[]> scr = new ArrayList<long[]>();
        for (int i = 0; i < mine.size(); i++) {
            if (scr.isEmpty() || scr.get(scr.size() - 1)[1] != mine.get(i).count)
                scr.add(new long[]{i + 1, mine.get(i).count});
        }
        stsc.u32(scr.size());
        for (long[] r : scr) { stsc.u32(r[0]); stsc.u32(r[1]); stsc.u32(1); }
        stbl.raw(stsc.box("stsc"));
        BW stsz = new BW(); stsz.u32(0); stsz.u32(0); stsz.u32(t.samples.size());
        for (Sample s : t.samples) stsz.u32(s.size);
        stbl.raw(stsz.box("stsz"));
        BW stco = new BW(); stco.u32(0); stco.u32(mine.size());
        for (Chunk c : mine) { if (use64) stco.u64(c.offset); else stco.u32(c.offset); }
        stbl.raw(stco.box(use64 ? "co64" : "stco"));

        BW minf = new BW();
        if (t.mediaHeader != null) minf.raw(t.mediaHeader);
        else if (t.video) { BW vm = new BW(); vm.u32(1); vm.u16(0); vm.u16(0); vm.u16(0); vm.u16(0); minf.raw(vm.box("vmhd")); }
        else { BW sm = new BW(); sm.u32(0); sm.u16(0); sm.u16(0); minf.raw(sm.box("smhd")); }
        if (t.dinf != null) minf.raw(t.dinf);
        else {
            BW url = new BW(); url.u32(1);
            BW dref = new BW(); dref.u32(0); dref.u32(1); dref.raw(url.box("url "));
            BW dinf = new BW(); dinf.raw(dref.box("dref"));
            minf.raw(dinf.box("dinf"));
        }
        minf.raw(stbl.box("stbl"));

        BW mdia = new BW();
        mdia.raw(mdhd.box("mdhd"));
        if (t.hdlr != null) mdia.raw(t.hdlr);
        else {
            BW h = new BW(); h.u32(0); h.u32(0); h.type(t.video ? "vide" : "soun");
            h.u32(0); h.u32(0); h.u32(0);
            String name = t.video ? "VideoHandler" : "SoundHandler";
            for (int i = 0; i < name.length(); i++) h.u8(name.charAt(i));
            h.u8(0);
            mdia.raw(h.box("hdlr"));
        }
        mdia.raw(minf.box("minf"));

        BW trak = new BW();
        trak.raw(tkhd.box("tkhd"));
        if (t.editOffset > 0) {
            BW elst = new BW();
            if (t.editOffset > 0x7fffffffL || durMs > 0x7fffffffL) {
                elst.u32(0x01000000L); elst.u32(1); elst.u64(durMs); elst.u64(t.editOffset);
            } else {
                elst.u32(0); elst.u32(1); elst.u32(durMs); elst.u32(t.editOffset);
            }
            elst.u16(1); elst.u16(0);
            BW edts = new BW(); edts.raw(elst.box("elst"));
            trak.raw(edts.box("edts"));
        }
        trak.raw(mdia.box("mdia"));
        return trak.box("trak");
    }

    // ================================================================ MediaMuxer (WebM / fallback)
    static int track(MediaExtractor ex, String prefix) {
        for (int i = 0; i < ex.getTrackCount(); i++) {
            String m = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
            if (m != null && m.startsWith(prefix)) return i;
        }
        return -1;
    }

    static int maxIn(MediaFormat f, int def) {
        try { if (f.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) return Math.max(def, f.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)); } catch (Throwable ignored) {}
        return def;
    }

    static long dur(MediaFormat f) {
        try { if (f.containsKey(MediaFormat.KEY_DURATION)) return f.getLong(MediaFormat.KEY_DURATION); } catch (Throwable ignored) {}
        return 0;
    }

    static void muxViaMediaMuxer(File video, File audio, File out, boolean webm, AtomicBoolean cancel, Prog p) throws Nv140DlNet.DlEx {
        MediaExtractor ev = null, ea = null; MediaMuxer m = null; boolean started = false, ok = false;
        try {
            ev = new MediaExtractor(); ev.setDataSource(video.getPath());
            ea = new MediaExtractor(); ea.setDataSource(audio.getPath());
            int vt = track(ev, "video/"), at = track(ea, "audio/");
            if (vt < 0 || at < 0) throw new Nv140DlNet.DlEx("parse", Nv105T.t("tx152_yt_corrupt"));
            ev.selectTrack(vt); ea.selectTrack(at);
            MediaFormat vf = ev.getTrackFormat(vt), af = ea.getTrackFormat(at);
            int fmt = webm ? MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM : MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4;
            m = new MediaMuxer(out.getPath(), fmt);
            int mv, ma;
            try { mv = m.addTrack(vf); ma = m.addTrack(af); }
            catch (Throwable t) { throw new Nv140DlNet.DlEx("mux", webm ? Nv105T.t("tx152_yt_mux2k") : Nv105T.t("tx152_yt_muxno")); }
            m.start(); started = true;
            long total = Math.max(dur(vf), dur(af));
            ByteBuffer buf = ByteBuffer.allocateDirect(Math.max(maxIn(vf, 4 << 20), maxIn(af, 256 << 10)));
            MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
            // 250: shift bersama agar PTS negatif (priming) tidak di-clamp jadi
            // duplikat 0; sesudah itu PTS dipaksa monoton naik per trek.
            long tv0 = ev.getSampleTime(), ta0 = ea.getSampleTime();
            long shift = -Math.min(0, Math.min(tv0 < 0 ? 0 : tv0, ta0 < 0 ? 0 : ta0));
            long lastV = -1, lastA = -1;
            boolean vDone = false, aDone = false; long lastUs = 0; int n = 0; long aSamples = 0, vSamples = 0;
            while (!vDone || !aDone) {
                if (cancel != null && cancel.get()) throw new Nv140DlNet.DlEx("cancel", Nv105T.t("tx152_yt_cancel"));
                long tv = vDone ? Long.MAX_VALUE : ev.getSampleTime();
                long ta = aDone ? Long.MAX_VALUE : ea.getSampleTime();
                if (!vDone && tv < 0) { vDone = true; continue; }
                if (!aDone && ta < 0) { aDone = true; continue; }
                boolean useV = tv <= ta;
                MediaExtractor ex = useV ? ev : ea;
                if (Build.VERSION.SDK_INT >= 28) {
                    long need = ex.getSampleSize();
                    if (need > buf.capacity()) buf = ByteBuffer.allocateDirect((int) need + (64 << 10));
                }
                buf.clear();
                int size;
                try { size = ex.readSampleData(buf, 0); }
                catch (IllegalArgumentException small) { buf = ByteBuffer.allocateDirect(buf.capacity() * 2); continue; }
                if (size < 0) { if (useV) vDone = true; else aDone = true; continue; }
                long pts = (useV ? tv : ta) + shift;
                if (useV) { if (pts <= lastV) pts = lastV + 1; lastV = pts; }
                else { if (pts <= lastA) pts = lastA + 1; lastA = pts; }
                bi.offset = 0; bi.size = size;
                bi.presentationTimeUs = Math.max(0, pts);
                bi.flags = (ex.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0 ? MediaCodec.BUFFER_FLAG_KEY_FRAME : 0;
                m.writeSampleData(useV ? mv : ma, buf, bi);
                if (useV) vSamples++; else aSamples++;
                ex.advance();
                if (bi.presentationTimeUs > lastUs) lastUs = bi.presentationTimeUs;
                if (p != null && (++n & 63) == 0) p.on(lastUs, total);
            }
            m.stop(); started = false;
            if (aSamples == 0 || vSamples == 0) throw new Nv140DlNet.DlEx("mux", Nv105T.t("tx152_yt_muxfail"));
            ok = true;
            if (p != null) p.on(total, total);
        } catch (Nv140DlNet.DlEx e) {
            throw e;
        } catch (Throwable t) {
            android.util.Log.w("NovarioN", "250 mux", t);
            throw new Nv140DlNet.DlEx("mux", Nv105T.t("tx152_yt_muxfail"));
        } finally {
            if (m != null) { try { if (started) m.stop(); } catch (Throwable ignored) {} try { m.release(); } catch (Throwable ignored) {} }
            if (ev != null) try { ev.release(); } catch (Throwable ignored) {}
            if (ea != null) try { ea.release(); } catch (Throwable ignored) {}
            if (!ok) deleteQuiet(out);
        }
    }
}
