package com.novarion.app.nv;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 303 (Nova 2026-12-17): "Siap TikTok (OBX)" — patch container MP4 hasil ekspor
 * Buat Proyek Video, TANPA re-encode video (sample video tidak disentuh).
 *
 * Metode OBX terinspirasi proyek open-source tiktok-lossless-upload oleh
 * buwryme (lisensi MIT, kredit di Lisensi & kredit / Nv144Lc):
 * https://github.com/buwryme/tiktok-lossless-upload
 * Implementasi ulang sendiri di Java (tidak ada kode Python mereka disalin):
 * MP4 non-fragmented + track AAC; 4 sample audio terakhir ditulis ulang
 * dengan frame ekor metode (PCE + 2 CPE) bila cukup besar, kalau tidak
 * ditambah mdat baru berisi 4 sample ekor + tabel audio diperbarui;
 * moov lama menjadi free, moov baru ditambah di akhir + komentar ©cmt.
 * Media asli tetap di tempat, jadi chunk offset lama tetap valid.
 *
 * Jujur: ini tidak menjamin TikTok tidak mengompres ulang unggahan.
 * Gagal di titik mana pun -> file ekspor asli utuh (kerja di file temp,
 * diganti hanya setelah hasil lengkap tertulis), pemanggil menampilkan toast.
 */
public final class Nv303Obx {
    private Nv303Obx() {}

    static final String WATERMARK = "Patched by https://git.buwryy.net/buwryy/tiktok-lossless-upload";
    static final long MAX_MOOV = 64L * 1024 * 1024;   // moov ekspor kita jauh di bawah ini; lebih besar = tolak jujur
    static final int MAX_SAMPLES = 5000000;

    /** Patch file MP4 di tempat. true = berhasil; false = file asli tidak berubah sama sekali. */
    public static boolean patch(File in) {
        if (in == null || !in.isFile() || in.length() < 64) return false;
        File tmp = new File(in.getParentFile(), in.getName() + ".obx303.tmp");
        try {
            byte[] tail;            // frame ekor 15 byte
            List<long[]> edits = new ArrayList<long[]>();        // {offset, len} + bytes di editBytes
            List<byte[]> editBytes = new ArrayList<byte[]>();
            byte[] extraMdat = null;
            byte[] newMoov;
            long fileLen;
            RandomAccessFile raf = new RandomAccessFile(in, "r");
            try {
                fileLen = raf.length();
                // ---- box tingkat atas (header saja, file bisa besar)
                List<Top> tops = new ArrayList<Top>();
                long pos = 0;
                byte[] hdr = new byte[16];
                while (pos < fileLen) {
                    if (fileLen - pos < 8 || tops.size() >= 10000) return false;
                    raf.seek(pos);
                    raf.readFully(hdr, 0, 8);
                    long size32 = u32(hdr, 0);
                    String type = type(hdr, 4);
                    int header = 8;
                    long size;
                    boolean zero = false;
                    if (size32 == 1) {
                        raf.readFully(hdr, 8, 8);
                        size = u64(hdr, 8);
                        header = 16;
                    } else if (size32 == 0) { size = fileLen - pos; zero = true; }
                    else size = size32;
                    if (size < header || pos + size > fileLen) return false;
                    if (type.equals("moof") || type.equals("mfra") || type.equals("sidx") || type.equals("ssix"))
                        return false;   // fragmented / bukan MP4 biasa
                    Top t = new Top();
                    t.type = type; t.at = pos; t.size = size; t.header = header; t.zero = zero;
                    tops.add(t);
                    pos += size;
                }
                Top moov = null;
                List<Top> mdats = new ArrayList<Top>();
                for (Top t : tops) {
                    if (t.type.equals("moov")) { if (moov != null) return false; moov = t; }
                    if (t.type.equals("mdat")) mdats.add(t);
                }
                if (moov == null || mdats.isEmpty() || moov.size > MAX_MOOV) return false;

                // ---- pohon moov di memori
                byte[] moovBytes = new byte[(int) moov.size];
                raf.seek(moov.at);
                raf.readFully(moovBytes);
                Box root = parse(moovBytes, 0, moovBytes.length, 0);
                if (root == null || !root.type.equals("moov")) return false;
                if (hasForbidden(root)) return false;

                List<Box> tracks = children(root, "trak");
                Box audio = null;
                boolean hasVideo = false;
                Set<Long> ids = new HashSet<Long>();
                for (Box tr : tracks) {
                    String h = handler(tr);
                    if (h == null) return false;
                    if (h.equals("vide")) hasVideo = true;
                    if (h.equals("soun") && audio == null) audio = tr;
                    Box tkhd = child(tr, "tkhd");
                    if (tkhd == null || tkhd.data.length < 24 || (tkhd.data[0] != 0 && tkhd.data[0] != 1)) return false;
                    long id = u32(tkhd.data, tkhd.data[0] == 1 ? 20 : 12);
                    if (id == 0 || !ids.add(id)) return false;
                }
                if (!hasVideo || audio == null) return false;

                Box stbl = stbl(audio);
                if (stbl == null) return false;
                if (!selfContained(audio)) return false;
                int rateIndex = aacRateIndex(stbl);
                if (rateIndex < 0) return false;
                tail = tailFrame(rateIndex);

                Sizes sizes = sampleSizes(stbl);
                if (sizes == null || sizes.values.length <= 4) return false;
                Chunks chunks = chunkTable(stbl, sizes.values, mdats);
                if (chunks == null) return false;

                int n = sizes.values.length;
                int last = n - 4;
                long[] off4 = new long[4];
                int[] len4 = new int[4];
                int found = 0;
                for (Chunk c : chunks.list) {
                    long off = c.offset;
                    for (int i = c.first; i < c.first + c.count; i++) {
                        if (i >= last) { off4[found] = off; len4[found] = sizes.values[i]; found++; }
                        off += sizes.values[i];
                    }
                }
                if (found != 4) return false;

                boolean inPlace = true;
                for (int i = 0; i < 4; i++) if (len4[i] < tail.length) inPlace = false;
                if (inPlace) {
                    // jangan timpa sample track lain yang tumpang tindih
                    for (Box tr : tracks) {
                        if (tr == audio) continue;
                        try {
                            Box os = stbl(tr);
                            Sizes ov = os == null ? null : sampleSizes(os);
                            Chunks oc = ov == null ? null : chunkTable(os, ov.values, mdats);
                            if (oc == null) { inPlace = false; break; }
                            for (Chunk c : oc.list)
                                for (int i = 0; i < 4; i++)
                                    if (off4[i] < c.offset + c.length && c.offset < off4[i] + len4[i]) inPlace = false;
                        } catch (Throwable e) { inPlace = false; }
                        if (!inPlace) break;
                    }
                }

                if (inPlace) {
                    for (int i = 0; i < 4; i++) {
                        byte[] rep = new byte[len4[i]];   // ekor + padding nol, ukuran sample tetap
                        System.arraycopy(tail, 0, rep, 0, tail.length);
                        edits.add(new long[]{off4[i], len4[i]});
                        editBytes.add(rep);
                    }
                } else {
                    // potong 4 sample terakhir dari tabel, tambah chunk baru di mdat tambahan
                    List<long[]> kept = new ArrayList<long[]>();   // {offset, count}
                    for (Chunk c : chunks.list) {
                        int count = Math.min(c.count, Math.max(0, last - c.first));
                        if (count > 0) kept.add(new long[]{c.offset, count});
                    }
                    kept.add(new long[]{fileLen + 8, 4});
                    boolean wide = chunks.wide;
                    for (long[] k : kept) if (k[0] > 0xFFFFFFFFL) wide = true;
                    ByteArrayOutputStream co = new ByteArrayOutputStream();
                    put32(co, 0); put32(co, kept.size());
                    for (long[] k : kept) { if (wide) put64(co, k[0]); else put32(co, k[0]); }
                    chunks.offsets.type = wide ? "co64" : "stco";
                    chunks.offsets.setData(co.toByteArray());
                    ByteArrayOutputStream sc = new ByteArrayOutputStream();
                    List<long[]> groups = new ArrayList<long[]>();
                    for (int i = 0; i < kept.size(); i++) {
                        if (groups.isEmpty() || groups.get(groups.size() - 1)[1] != kept.get(i)[1])
                            groups.add(new long[]{i + 1, kept.get(i)[1], 1});
                    }
                    put32(sc, 0); put32(sc, groups.size());
                    for (long[] g : groups) { put32(sc, g[0]); put32(sc, g[1]); put32(sc, g[2]); }
                    chunks.sc.setData(sc.toByteArray());
                    ByteArrayOutputStream sz = new ByteArrayOutputStream();
                    put32(sz, 0); put32(sz, 0); put32(sz, n);
                    for (int i = 0; i < n; i++) put32(sz, i < last ? sizes.values[i] : tail.length);
                    sizes.box.type = "stsz";
                    sizes.box.setData(sz.toByteArray());
                    extraMdat = box("mdat", concat(tail, tail, tail, tail));
                }

                // ---- komentar ©cmt di udta/meta/ilst (watermark metode)
                Box udta = child(root, "udta");
                if (udta == null) {
                    udta = new Box();
                    udta.type = "udta";
                    udta.data = new byte[0];
                    root.kids.add(udta);
                }
                byte[] hdlr = box("hdlr", concat(p32s(0, 0), ascii("mdir"), new byte[12], new byte[1]));
                byte[] cmt = box("\u00A9cmt", box("data", concat(p32s(1, 0), WATERMARK.getBytes("UTF-8"))));
                byte[] meta = box("meta", concat(p32s(0), hdlr, box("ilst", cmt)));
                udta.setData(concat(udta.data, meta));

                newMoov = serialize(root);

                // moov lama jadi free; box ukuran-0 ditulis ukuran aslinya
                edits.add(new long[]{moov.at + 4, 4});
                editBytes.add(ascii("free"));
                for (Top t : tops) if (t.zero) {
                    if (t.size > 0xFFFFFFFFL) return false;
                    edits.add(new long[]{t.at, 4});
                    editBytes.add(p32s(t.size));
                }
            } finally {
                try { raf.close(); } catch (Throwable ignored) {}
            }

            // ---- tulis hasil ke temp: salin asli + edits, lalu mdat tambahan + moov baru
            sortEdits(edits, editBytes);
            OutputStream out = new BufferedOutputStream(new FileOutputStream(tmp), 65536);
            try {
                RandomAccessFile src = new RandomAccessFile(in, "r");
                try {
                    byte[] buf = new byte[65536];
                    long cursor = 0;
                    for (int i = 0; i < edits.size(); i++) {
                        long start = edits.get(i)[0], len = edits.get(i)[1];
                        if (start < cursor) return false;
                        copyRange(src, out, cursor, start, buf);
                        out.write(editBytes.get(i));
                        cursor = start + len;
                    }
                    copyRange(src, out, cursor, fileLen, buf);
                } finally {
                    try { src.close(); } catch (Throwable ignored) {}
                }
                if (extraMdat != null) out.write(extraMdat);
                out.write(newMoov);
            } finally {
                out.close();
            }
            long expect = fileLen + (extraMdat == null ? 0 : extraMdat.length) + newMoov.length;
            if (tmp.length() != expect) return false;

            // ---- ganti asli hanya setelah hasil lengkap (cadangan sampai rename berhasil)
            File bak = new File(in.getParentFile(), in.getName() + ".obx303.bak");
            try { bak.delete(); } catch (Throwable ignored) {}
            if (!in.renameTo(bak)) return false;
            if (!tmp.renameTo(in)) {
                bak.renameTo(in);   // pulihkan asli
                return false;
            }
            try { bak.delete(); } catch (Throwable ignored) {}
            return true;
        } catch (Throwable e) {
            return false;
        } finally {
            try { if (tmp.exists()) tmp.delete(); } catch (Throwable ignored) {}
        }
    }

    // ------------------------------------------------------------------ frame ekor AAC
    /**
     * Frame ekor metode OBX (15 byte): raw_data_block berisi PCE (program
     * config element, sampling index sesuai track) + dua CPE + END.
     * Urutan field mengikuti metode aslinya; penulis bit ini sendiri.
     */
    static byte[] tailFrame(int rateIndex) {
        Bits b = new Bits();
        // PCE
        b.put(5, 3);            // id PCE
        b.put(0, 4);            // element_instance_tag
        b.put(1, 2);            // profile
        b.put(rateIndex, 4);    // sampling_frequency_index
        b.put(0, 4);            // num_front_channel_elements
        b.put(0, 4);            // num_side_channel_elements
        b.put(0, 4);            // num_back_channel_elements
        b.put(2, 2);            // num_lfe_channel_elements
        b.put(0, 3);            // num_assoc_data_elements
        b.put(0, 4);            // num_valid_cc_elements
        b.put(0, 1);            // mono_mixdown_present
        b.put(0, 1);            // stereo_mixdown_present
        b.put(0, 1);            // matrix_mixdown_idx_present
        b.put(2, 4);            // lfe element tag
        b.put(5, 4);            // lfe element tag
        b.align();
        b.put(0, 8);            // comment_field_bytes
        // dua CPE diam (tag 2 dan 5)
        for (int tag : new int[]{2, 5}) {
            b.put(3, 3);        // id CPE
            b.put(tag, 4);
            b.put(0, 8);
            b.put(0, 11);
            b.put(0, 3);
        }
        b.put(7, 3);            // id END
        b.align();
        return b.bytes();
    }

    static final class Bits {
        final StringBuilder s = new StringBuilder();
        void put(int v, int w) {
            for (int i = w - 1; i >= 0; i--) s.append(((v >> i) & 1) != 0 ? '1' : '0');
        }
        void align() { while (s.length() % 8 != 0) s.append('0'); }
        byte[] bytes() {
            byte[] out = new byte[s.length() / 8];
            for (int i = 0; i < out.length; i++)
                out[i] = (byte) Integer.parseInt(s.substring(i * 8, i * 8 + 8), 2);
            return out;
        }
    }

    // ------------------------------------------------------------------ pohon box moov
    static final class Top { String type; long at, size; int header; boolean zero; }

    static final class Box {
        String type;
        byte[] data;            // payload daun (atau payload mentah udta dsb)
        byte[] raw;             // box utuh asli bila belum diubah (daun)
        List<Box> kids;         // != null untuk container
        void setData(byte[] d) { data = d; raw = null; kids = null; }
    }

    static boolean isContainer(String t) {
        return t.equals("moov") || t.equals("trak") || t.equals("mdia") || t.equals("minf")
                || t.equals("stbl") || t.equals("edts") || t.equals("dinf");
    }

    /** Parse satu box di b[off..off+len); null bila struktur tidak valid. */
    static Box parse(byte[] b, int off, int len, int depth) {
        if (depth > 16 || len < 8) return null;
        long size32 = u32(b, off);
        int header = 8;
        long size;
        if (size32 == 1) {
            if (len < 16) return null;
            size = u64(b, off + 8);
            header = 16;
        } else if (size32 == 0) size = len;
        else size = size32;
        if (size < header || size > len) return null;
        Box x = new Box();
        x.type = type(b, off + 4);
        x.data = new byte[(int) size - header];
        System.arraycopy(b, off + header, x.data, 0, x.data.length);
        x.raw = new byte[(int) size];
        System.arraycopy(b, off, x.raw, 0, (int) size);
        if (isContainer(x.type)) {
            x.kids = new ArrayList<Box>();
            int p = 0;
            while (p < x.data.length) {
                Box k = parse(x.data, p, x.data.length - p, depth + 1);
                if (k == null) return null;
                x.kids.add(k);
                p += k.raw.length;
            }
            if (p != x.data.length) return null;
        }
        return x;
    }

    static byte[] serialize(Box x) throws Exception {
        if (x.kids != null) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            for (Box k : x.kids) o.write(serialize(k));
            return box(x.type, o.toByteArray());
        }
        if (x.raw != null) return x.raw;
        return box(x.type, x.data);
    }

    static boolean hasForbidden(Box x) {
        String t = x.type;
        if (t.equals("mvex") || t.equals("pssh") || t.equals("senc") || t.equals("saio") || t.equals("saiz")
                || t.equals("iloc") || t.equals("encv") || t.equals("enca") || t.equals("tenc") || t.equals("sinf"))
            return true;
        if (x.kids != null) for (Box k : x.kids) if (hasForbidden(k)) return true;
        return false;
    }

    static List<Box> children(Box x, String t) {
        List<Box> out = new ArrayList<Box>();
        if (x.kids != null) for (Box k : x.kids) if (k.type.equals(t)) out.add(k);
        return out;
    }

    static Box child(Box x, String t) {
        if (x == null || x.kids == null) return null;
        for (Box k : x.kids) if (k.type.equals(t)) return k;
        return null;
    }

    static String handler(Box trak) {
        Box mdia = child(trak, "mdia");
        Box hdlr = mdia == null ? null : child(mdia, "hdlr");
        if (hdlr == null || hdlr.data.length < 12) return null;
        return type(hdlr.data, 8);
    }

    static Box stbl(Box trak) {
        Box mdia = child(trak, "mdia");
        Box minf = mdia == null ? null : child(mdia, "minf");
        return minf == null ? null : child(minf, "stbl");
    }

    /** dref harus url self-contained (media di file ini). */
    static boolean selfContained(Box trak) {
        Box mdia = child(trak, "mdia");
        Box minf = mdia == null ? null : child(mdia, "minf");
        Box dinf = minf == null ? null : child(minf, "dinf");
        Box dref = dinf == null ? null : child(dinf, "dref");
        if (dref == null || dref.data.length < 8 || u32(dref.data, 0) != 0) return false;
        long count = u32(dref.data, 4);
        int p = 8;
        long seen = 0;
        while (p < dref.data.length) {
            Box r = parse(dref.data, p, dref.data.length - p, 0);
            if (r == null) return false;
            if (!r.type.equals("url ") || r.data.length < 4 || u32(r.data, 0) != 1) return false;
            p += r.raw.length;
            seen++;
        }
        return seen == count && seen > 0;
    }

    // ------------------------------------------------------------------ stsd AAC
    /** sampling_frequency_index dari AudioSpecificConfig di esds; -1 bila bukan AAC-LC yang dikenal. */
    static int aacRateIndex(Box stbl) {
        Box stsd = child(stbl, "stsd");
        if (stsd == null) return -1;
        byte[] e = stsd.data;
        if (e.length < 44 || u32(e, 0) != 0 || u32(e, 4) != 1) return -1;
        int entryLen = (int) u32(e, 8);
        if (entryLen != e.length - 8 || !type(e, 12).equals("mp4a")) return -1;
        if (e[24] != 0 || e[25] != 0) return -1;                    // version/revision
        int channels = (e[32] & 0xFF) << 8 | (e[33] & 0xFF);
        if (channels != 1 && channels != 2) return -1;
        // box anak mp4a mulai setelah 36 byte header sample entry (relatif payload stsd: 8 + 36)
        Box esds = null;
        int p = 44;
        while (p < e.length) {
            Box k = parse(e, p, e.length - p, 0);
            if (k == null) return -1;
            if (k.type.equals("wave") || k.type.equals("sinf")) return -1;
            if (k.type.equals("esds")) { if (esds != null) return -1; esds = k; }
            p += k.raw.length;
        }
        if (esds == null || esds.data.length < 4 || u32(esds.data, 0) != 0) return -1;
        byte[] o = esds.data;
        int[] c = descriptor(o, 4, o.length);
        if (c == null || c[0] != 3 || c[1] + 2 >= c[2] || o[c[1] + 2] != 0) return -1;
        byte[] asc = null;
        int pos = c[1] + 3;
        while (pos < c[2]) {
            int[] d = descriptor(o, pos, c[2]);
            if (d == null) return -1;
            if (d[0] == 4) {
                if (d[2] - d[1] < 13 || (o[d[1]] & 0xFF) != 64) return -1;   // MPEG-4 Audio
                int inner = d[1] + 13;
                while (inner < d[2]) {
                    int[] g = descriptor(o, inner, d[2]);
                    if (g == null) return -1;
                    if (g[0] == 5) {
                        if (asc != null) return -1;
                        asc = new byte[g[2] - g[1]];
                        System.arraycopy(o, g[1], asc, 0, asc.length);
                    }
                    inner = g[2];
                }
            }
            pos = d[2];
        }
        if (asc == null || asc.length < 2) return -1;
        if ((asc[0] >> 3) != 2) return -1;                          // AAC-LC
        int rateIndex = ((asc[0] & 7) << 1) | ((asc[1] & 0xFF) >> 7);
        if (rateIndex >= 13) return -1;
        int chCfg = (asc[1] >> 3) & 15;
        if (chCfg != 1 && chCfg != 2) return -1;
        if ((asc[1] & 7) != 0) return -1;
        // sisa bit (GASpecificConfig) harus nol, atau pola sinyal SBR/PS yang dikenal metode
        StringBuilder bits = new StringBuilder();
        for (int i = 2; i < asc.length; i++)
            for (int j = 7; j >= 0; j--) bits.append(((asc[i] >> j) & 1) != 0 ? '1' : '0');
        String rest = bits.toString();
        if (rest.indexOf('1') >= 0 && !rest.matches("01010110111001010*")) return -1;
        return rateIndex;
    }

    /** Descriptor MPEG-4: {tag, payloadStart, payloadEnd} atau null. */
    static int[] descriptor(byte[] o, int start, int limit) {
        if (start >= limit || start >= o.length) return null;
        int tag = o[start] & 0xFF;
        int pos = start + 1;
        int length = 0;
        for (int i = 0; i < 4; i++) {
            if (pos >= limit || pos >= o.length) return null;
            int v = o[pos++] & 0xFF;
            length = length * 128 + (v & 0x7F);
            if ((v & 0x80) == 0) {
                if (pos + length > limit || pos + length > o.length) return null;
                return new int[]{tag, pos, pos + length};
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ tabel sample/chunk
    static final class Sizes { Box box; int[] values; }
    static final class Chunk { long offset, length; int first, count; }
    static final class Chunks { Box offsets, sc; boolean wide; List<Chunk> list; }

    static Sizes sampleSizes(Box stbl) {
        Box stsz = child(stbl, "stsz");
        Box stz2 = child(stbl, "stz2");
        if ((stsz == null) == (stz2 == null)) return null;
        Box e = stsz != null ? stsz : stz2;
        byte[] n = e.data;
        if (n.length < 12 || n[0] != 0) return null;
        long countL = u32(n, 8);
        if (countL <= 4 || countL > MAX_SAMPLES) return null;
        int count = (int) countL;
        int[] values = new int[count];
        if (stsz != null) {
            long uniform = u32(n, 4);
            if (n.length != 12 + (uniform != 0 ? 0 : count * 4)) return null;
            for (int i = 0; i < count; i++) values[i] = (int) (uniform != 0 ? uniform : u32(n, 12 + 4 * i));
        } else {
            int width = n[7] & 0xFF;
            if (width != 4 && width != 8 && width != 16) return null;
            if (n.length != 12 + (count * width + 7) / 8) return null;
            for (int i = 0; i < count; i++) {
                if (width == 4) values[i] = (n[12 + (i >> 1)] >> ((i % 2) == 0 ? 4 : 0)) & 15;
                else if (width == 8) values[i] = n[12 + i] & 0xFF;
                else values[i] = (int) (u32(n, 12 + i * 2) & 0xFFFF);
            }
        }
        for (int v : values) if (v <= 0) return null;
        Sizes s = new Sizes();
        s.box = e;
        s.values = values;
        return s;
    }

    static Chunks chunkTable(Box stbl, int[] sizes, List<Top> mdats) {
        Box stco = child(stbl, "stco");
        Box co64 = child(stbl, "co64");
        if ((stco == null) == (co64 == null)) return null;
        Box offBox = stco != null ? stco : co64;
        int width = stco != null ? 4 : 8;
        int chunks = tableCount(offBox, width);
        Box sc = child(stbl, "stsc");
        if (chunks <= 0 || sc == null) return null;
        int runCount = tableCount(sc, 12);
        if (runCount <= 0) return null;
        long[][] runs = new long[runCount][3];
        for (int i = 0; i < runCount; i++) {
            runs[i][0] = u32(sc.data, 8 + 12 * i);
            runs[i][1] = u32(sc.data, 12 + 12 * i);
            runs[i][2] = u32(sc.data, 16 + 12 * i);
            if (runs[i][1] <= 0 || runs[i][2] != 1) return null;
            if (i == 0 && runs[i][0] != 1) return null;
            if (i > 0 && runs[i][0] <= runs[i - 1][0]) return null;
        }
        if (runs[runCount - 1][0] > chunks) return null;
        List<Chunk> list = new ArrayList<Chunk>();
        int run = 0;
        int sampled = 0;
        for (int i = 0; i < chunks; i++) {
            while (run + 1 < runCount && runs[run + 1][0] <= i + 1) run++;
            int per = (int) runs[run][1];
            long offset = width == 4 ? u32(offBox.data, 8 + i * 4) : u64(offBox.data, 8 + i * 8);
            if (sampled + per > sizes.length) return null;
            long length = 0;
            for (int j = sampled; j < sampled + per; j++) length += sizes[j];
            boolean inside = false;
            for (Top m : mdats)
                if (offset >= m.at + m.header && offset + length <= m.at + m.size) inside = true;
            if (!inside) return null;
            Chunk c = new Chunk();
            c.offset = offset; c.length = length; c.first = sampled; c.count = per;
            list.add(c);
            sampled += per;
        }
        if (sampled != sizes.length) return null;
        Chunks out = new Chunks();
        out.offsets = offBox;
        out.sc = sc;
        out.wide = co64 != null;
        out.list = list;
        return out;
    }

    static int tableCount(Box b, int entryWidth) {
        if (b.data.length < 8) return -1;
        long count = u32(b.data, 4);
        if (count > MAX_SAMPLES || b.data.length != 8 + count * entryWidth) return -1;
        return (int) count;
    }

    // ------------------------------------------------------------------ byte helpers
    static long u32(byte[] b, int off) {
        return ((b[off] & 0xFFL) << 24) | ((b[off + 1] & 0xFFL) << 16)
                | ((b[off + 2] & 0xFFL) << 8) | (b[off + 3] & 0xFFL);
    }

    static long u64(byte[] b, int off) {
        return (u32(b, off) << 32) | u32(b, off + 4);
    }

    static String type(byte[] b, int off) {
        StringBuilder s = new StringBuilder(4);
        for (int i = 0; i < 4; i++) s.append((char) (b[off + i] & 0xFF));
        return s.toString();
    }

    static byte[] ascii(String s) {
        byte[] out = new byte[s.length()];
        for (int i = 0; i < s.length(); i++) out[i] = (byte) s.charAt(i);
        return out;
    }

    static void put32(ByteArrayOutputStream o, long v) {
        o.write((int) (v >> 24) & 0xFF);
        o.write((int) (v >> 16) & 0xFF);
        o.write((int) (v >> 8) & 0xFF);
        o.write((int) v & 0xFF);
    }

    static void put64(ByteArrayOutputStream o, long v) {
        put32(o, v >> 32);
        put32(o, v);
    }

    static byte[] p32s(long... values) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (long v : values) put32(o, v);
        return o.toByteArray();
    }

    static byte[] box(String type, byte[] payload) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        put32(o, payload.length + 8L);
        byte[] t = new byte[4];
        for (int i = 0; i < 4; i++) t[i] = (byte) type.charAt(i);
        o.write(t, 0, 4);
        o.write(payload, 0, payload.length);
        return o.toByteArray();
    }

    static byte[] concat(byte[]... parts) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (byte[] p : parts) o.write(p, 0, p.length);
        return o.toByteArray();
    }

    static void sortEdits(List<long[]> edits, List<byte[]> bytes) {
        for (int i = 1; i < edits.size(); i++) {
            long[] e = edits.get(i);
            byte[] b = bytes.get(i);
            int j = i - 1;
            while (j >= 0 && edits.get(j)[0] > e[0]) {
                edits.set(j + 1, edits.get(j));
                bytes.set(j + 1, bytes.get(j));
                j--;
            }
            edits.set(j + 1, e);
            bytes.set(j + 1, b);
        }
    }

    static void copyRange(RandomAccessFile src, OutputStream out, long from, long to, byte[] buf) throws Exception {
        src.seek(from);
        long left = to - from;
        while (left > 0) {
            int n = src.read(buf, 0, (int) Math.min(buf.length, left));
            if (n <= 0) throw new java.io.EOFException("short file");
            out.write(buf, 0, n);
            left -= n;
        }
    }
}
