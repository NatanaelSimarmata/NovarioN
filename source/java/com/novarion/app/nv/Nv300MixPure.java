package com.novarion.app.nv;

/**
 * 300 (Nova 2026-12-17): crash Buat Proyek Video sesudah batas 297
 * (proyek 10 menit / per lagu 5 menit). Akar paling mungkin dari
 * telusur kode: mix lama menumpuk beberapa salinan PCM penuh sekaligus
 * (akumulator float 10 menit ~212 MB + hasil short ~106 MB + per lagu
 * 5 menit: blok decode + salinan src + salinan out masing-masing
 * ~53 MB + float L/R process ~106 MB), jauh di atas heap HP kentang,
 * sehingga OutOfMemoryError bisa muncul di thread mana pun dan jadi
 * dialog sistem "aplikasi mogok".
 *
 * Berkas ini murni (tanpa Android), public (aturan akses lintas
 * paket): matematika hemat memori yang dipakai jalur mix baru —
 * akumulator short saturasi langsung di hasil akhir (tanpa float
 * penuh), decode+resample streaming ke satu buffer, jepit frame
 * aman dari negatif/overflow, dan batas chunk untuk pass akhir.
 * Batas Nova 10/5 menit TIDAK diubah di sini.
 */
public final class Nv300MixPure {
    private Nv300MixPure() {}

    /** Frame untuk durasi ms pada rate tertentu; negatif/nol -> 0, tidak overflow int. */
    public static int framesForMs(long ms, int rate) {
        if (ms <= 0 || rate <= 0) return 0;
        long f = ms * (long) rate / 1000L;
        return clampFrames(f);
    }

    /** Jumlah frame aman untuk array stereo short (2 sampel per frame). */
    public static int clampFrames(long frames) {
        if (frames <= 0) return 0;
        long max = (Integer.MAX_VALUE - 8L) / 2L;
        return frames > max ? (int) max : (int) frames;
    }

    /** Akhir chunk [start, end) berikutnya; selalu maju, tidak lewat total. */
    public static int chunkEnd(int start, int total, int chunk) {
        if (total <= 0) return 0;
        if (start < 0) start = 0;
        if (start >= total) return total;
        int c = chunk > 0 ? chunk : total;
        long end = (long) start + c;
        return end > total ? total : (int) end;
    }

    /**
     * Tambah satu sampel bergain ke akumulator short dengan saturasi.
     * Menggantikan akumulator float penuh: hasil akhir short yang sama
     * dipakai sebagai akumulator, jadi tidak ada salinan float 10 menit.
     * Beda jujur dari cara lama: pembulatan per kontribusi (<= 0,5 LSB
     * per sumber) dan jepit di tengah bila jumlah sesaat lewat skala
     * penuh — cara lama menjepit/soft-clip sekali di akhir. Di daerah
     * normal hasilnya sama persis sampai +-1 LSB.
     */
    public static void addSat(short[] acc, int idx, short sample, float gain) {
        if (acc == null || idx < 0 || idx >= acc.length || gain == 0f) return;
        float v = acc[idx] + sample * gain;
        if (v > 32767f) v = 32767f;
        else if (v < -32768f) v = -32768f;
        acc[idx] = (short) Math.round(v);
    }

    /**
     * Decode streaming -> PCM stereo short pada dstRate, satu buffer.
     * Menggantikan pola lama "kumpulkan semua blok + salinan src +
     * salinan out" (3 salinan penuh per lagu). Resample linear sama
     * seperti cara lama: out[i] menginterpolasi src[i*step] dan
     * src[i*step+1]; keluaran yang butuh frame sumber berikutnya
     * ditahan sampai frame itu tiba, ekor yang tidak lengkap tetap 0.
     *
     * padFrames: hening di depan (bed instrumental yang mulai sebelum
     * 0). capFrames: maks frame tertulis (di luar pad). fixed=true
     * mengalokasikan tepat pad+cap di depan (panjang diketahui);
     * fixed=false tumbuh bertahap (panjang sumber belum tahu, mis.
     * suara video) sampai cap, tidak pernah mengalokasikan cap penuh
     * untuk sumber pendek.
     */
    public static final class StreamPcm {
        private final int dstRate;
        private final int pad;
        private final int cap;
        private final boolean fixed;
        private short[] buf;
        private int written;          // frame tertulis, di luar pad
        private int srcRate = -1;
        private double step = 1.0;
        private long srcIdx = -1;     // indeks frame sumber terakhir yang diterima
        private short prevL, prevR;   // frame sumber srcIdx-1 (pasangan interpolasi)
        private boolean havePrev;

        public StreamPcm(int dstRate, int padFrames, int capFrames, boolean fixed) {
            this.dstRate = dstRate > 0 ? dstRate : 44100;
            this.pad = Math.max(0, padFrames);
            this.cap = Math.max(0, capFrames);
            this.fixed = fixed;
            int frames = fixed ? pad + cap : Math.min(pad + cap, pad + this.dstRate * 30);
            this.buf = new short[Math.max(0, frames) * 2];
        }

        public int written() { return written; }

        private void ensure(int frames) {
            int need = (pad + frames) * 2;
            if (need <= buf.length) return;
            int want = Math.max(need, buf.length * 2);
            int max = (pad + cap) * 2;
            if (want > max) want = max;
            short[] nb = new short[want];
            System.arraycopy(buf, 0, nb, 0, buf.length);
            buf = nb;
        }

        private void put(int frame, short l, short r) {
            if (frame < 0 || frame >= cap) return;
            ensure(frame + 1);
            buf[(pad + frame) * 2] = l;
            buf[(pad + frame) * 2 + 1] = r;
            if (frame + 1 > written) written = frame + 1;
        }

        /**
         * Umpan frame sumber interleaved. ch=1 mono diduplikasi, ch>2
         * diambil 2 kanal pertama (sama seperti cara lama). Rate dari
         * umpan pertama yang dipakai; perubahan rate di tengah aliran
         * diabaikan (cara lama memakai rate terakhir untuk semuanya —
         * aliran nyata satu rate).
         */
        public void feed(short[] s, int offSamples, int frames, int ch, int rate) {
            if (s == null || frames <= 0 || cap <= 0) return;
            if (ch < 1) ch = 1;
            if (srcRate < 0) {
                srcRate = rate > 0 ? rate : dstRate;
                step = srcRate / (double) dstRate;
            }
            for (int i = 0; i < frames; i++) {
                int p = offSamples + i * ch;
                if (p < 0 || p >= s.length) break;
                short l = s[p];
                short r = ch > 1 && p + 1 < s.length ? s[p + 1] : l;
                srcIdx++;
                if (srcRate == dstRate) {
                    if (srcIdx < cap) put((int) srcIdx, l, r);
                    continue;
                }
                if (havePrev) {
                    // keluaran i dengan floor(i*step) == srcIdx-1 butuh prev (srcIdx-1) + frame ini (srcIdx)
                    long base = srcIdx - 1;
                    int oi = (int) Math.ceil(base / step);
                    if (oi < 0) oi = 0;
                    // jaga-jaga galat float di batas: mundur/maju sampai floor tepat
                    while (oi > 0 && (long) Math.floor((oi - 1) * step) >= base) oi--;
                    while ((long) Math.floor(oi * step) < base) oi++;
                    while (oi < cap && (long) Math.floor(oi * step) == base) {
                        double x = oi * step;
                        float fr = (float) (x - base);
                        short ol = (short) (prevL * (1 - fr) + l * fr);
                        short or = (short) (prevR * (1 - fr) + r * fr);
                        put(oi, ol, or);
                        oi++;
                    }
                }
                prevL = l; prevR = r; havePrev = true;
            }
        }

        /** Hasil akhir tepat pad+written frame (fixed: tanpa salinan bila penuh). */
        public short[] finish() {
            int need = (pad + written) * 2;
            if (buf.length == need) return buf;
            short[] o = new short[need];
            System.arraycopy(buf, 0, o, 0, Math.min(need, buf.length));
            return o;
        }

        /** Hasil akhir selalu pad+cap frame (ekor 0), seperti seg lama. */
        public short[] finishPadded() {
            int need = (pad + cap) * 2;
            if (buf.length == need) return buf;
            short[] o = new short[need];
            System.arraycopy(buf, 0, o, 0, Math.min(need, buf.length));
            return o;
        }
    }
}
