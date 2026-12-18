package com.novarion.app.nv;

import android.graphics.Bitmap;

/**
 * NovarioN 1.12 item 12: tiny QR encoder (byte mode, ECC level M, versions 1-10) for the "Tambah Teman" QR.
 * The bundled zxing was shrunk by R8 (no encoder left), so this is a small port of the standard algorithm.
 */
final class Nv112Qr {
    private Nv112Qr() {}

    static final int[] ECC_PER_BLOCK = {0, 10, 16, 26, 18, 24, 16, 18, 22, 22, 26};
    static final int[] NUM_BLOCKS = {0, 1, 1, 1, 2, 2, 4, 4, 4, 5, 5};

    static int rawModules(int ver) {
        int r = (16 * ver + 128) * ver + 64;
        if (ver >= 2) {
            int na = ver / 7 + 2;
            r -= (25 * na - 10) * na - 55;
            if (ver >= 7) r -= 36;
        }
        return r;
    }

    static int dataCodewords(int ver) { return rawModules(ver) / 8 - ECC_PER_BLOCK[ver] * NUM_BLOCKS[ver]; }

    /** Returns modules [y][x] (true = dark) or null when the text is too long. */
    static boolean[][] encode(String text) {
        byte[] data;
        try { data = text.getBytes("UTF-8"); } catch (Throwable t) { return null; }
        int ver = 0;
        for (int v = 1; v <= 10; v++) {
            int ccBits = v <= 9 ? 8 : 16;
            if (4 + ccBits + data.length * 8 <= dataCodewords(v) * 8) { ver = v; break; }
        }
        if (ver == 0) return null;
        int cap = dataCodewords(ver) * 8;
        BitBuf bb = new BitBuf();
        bb.add(4, 4);
        bb.add(data.length, ver <= 9 ? 8 : 16);
        for (byte b : data) bb.add(b & 0xFF, 8);
        bb.add(0, Math.min(4, cap - bb.len));
        bb.add(0, (8 - bb.len % 8) % 8);
        for (int pad = 0xEC; bb.len < cap; pad ^= 0xEC ^ 0x11) bb.add(pad, 8);
        byte[] dc = new byte[bb.len / 8];
        for (int i = 0; i < bb.len; i++) if (bb.get(i)) dc[i >>> 3] |= 1 << (7 - (i & 7));
        byte[] all = addEcc(dc, ver);
        int size = ver * 4 + 17;
        boolean[][] m = new boolean[size][size];
        boolean[][] fn = new boolean[size][size];
        functionPatterns(m, fn, ver, size);
        drawCodewords(m, fn, all, size);
        int mask = 0;
        applyMask(m, fn, mask, size);
        drawFormat(m, fn, mask, size);
        return m;
    }

    static final class BitBuf {
        boolean[] b = new boolean[64]; int len;
        void add(int val, int n) {
            for (int i = n - 1; i >= 0; i--) {
                if (len == b.length) { boolean[] nb = new boolean[len * 2]; System.arraycopy(b, 0, nb, 0, len); b = nb; }
                b[len++] = ((val >>> i) & 1) != 0;
            }
        }
        boolean get(int i) { return b[i]; }
    }

    // ------------------------------------------------------------------ Reed-Solomon
    static int mul(int x, int y) {
        int z = 0;
        for (int i = 7; i >= 0; i--) {
            z = (z << 1) ^ ((z >>> 7) * 0x11D);
            z ^= ((y >>> i) & 1) * x;
        }
        return z & 0xFF;
    }

    static byte[] divisor(int deg) {
        byte[] r = new byte[deg];
        r[deg - 1] = 1;
        int root = 1;
        for (int i = 0; i < deg; i++) {
            for (int j = 0; j < r.length; j++) {
                r[j] = (byte) mul(r[j] & 0xFF, root);
                if (j + 1 < r.length) r[j] ^= r[j + 1];
            }
            root = mul(root, 0x02);
        }
        return r;
    }

    static byte[] remainder(byte[] data, int off, int len, byte[] div) {
        byte[] r = new byte[div.length];
        for (int k = 0; k < len; k++) {
            int f = (data[off + k] ^ r[0]) & 0xFF;
            System.arraycopy(r, 1, r, 0, r.length - 1);
            r[r.length - 1] = 0;
            for (int i = 0; i < r.length; i++) r[i] ^= mul(div[i] & 0xFF, f);
        }
        return r;
    }

    static byte[] addEcc(byte[] data, int ver) {
        int nb = NUM_BLOCKS[ver], ecc = ECC_PER_BLOCK[ver];
        int raw = rawModules(ver) / 8;
        int shortBlocks = nb - raw % nb;
        int shortLen = raw / nb;
        byte[] div = divisor(ecc);
        byte[][] blocks = new byte[nb][];
        for (int i = 0, k = 0; i < nb; i++) {
            int datLen = shortLen - ecc + (i < shortBlocks ? 0 : 1);
            byte[] e = remainder(data, k, datLen, div);
            byte[] blk = new byte[shortLen + 1];
            System.arraycopy(data, k, blk, 0, datLen);
            System.arraycopy(e, 0, blk, blk.length - ecc, ecc);
            blocks[i] = blk;
            k += datLen;
        }
        byte[] out = new byte[raw];
        int o = 0;
        for (int i = 0; i < blocks[0].length; i++) {
            for (int j = 0; j < nb; j++) {
                if (i != shortLen - ecc || j >= shortBlocks) out[o++] = blocks[j][i];
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ layout
    static void set(boolean[][] m, boolean[][] fn, int x, int y, boolean dark) { m[y][x] = dark; fn[y][x] = true; }

    static void finder(boolean[][] m, boolean[][] fn, int cx, int cy, int size) {
        for (int dy = -4; dy <= 4; dy++) for (int dx = -4; dx <= 4; dx++) {
            int d = Math.max(Math.abs(dx), Math.abs(dy)), x = cx + dx, y = cy + dy;
            if (x >= 0 && x < size && y >= 0 && y < size) set(m, fn, x, y, d != 2 && d != 4);
        }
    }

    static void functionPatterns(boolean[][] m, boolean[][] fn, int ver, int size) {
        for (int i = 0; i < size; i++) { set(m, fn, 6, i, i % 2 == 0); set(m, fn, i, 6, i % 2 == 0); }
        finder(m, fn, 3, 3, size); finder(m, fn, size - 4, 3, size); finder(m, fn, 3, size - 4, size);
        if (ver >= 2) {
            int na = ver / 7 + 2;
            int step = (ver * 4 + na * 2 + 1) / (na * 2 - 2) * 2;
            int[] pos = new int[na];
            pos[0] = 6;
            for (int i = na - 1, p = ver * 4 + 10; i >= 1; i--, p -= step) pos[i] = p;
            for (int i = 0; i < na; i++) for (int j = 0; j < na; j++) {
                if ((i == 0 && j == 0) || (i == 0 && j == na - 1) || (i == na - 1 && j == 0)) continue;
                for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++)
                    set(m, fn, pos[i] + dx, pos[j] + dy, Math.max(Math.abs(dx), Math.abs(dy)) != 1);
            }
        }
        // reserve format areas (real bits drawn later)
        drawFormat(m, fn, 0, size);
        if (ver >= 7) {
            int rem = ver;
            for (int i = 0; i < 12; i++) rem = (rem << 1) ^ ((rem >>> 11) * 0x1F25);
            int bits = ver << 12 | rem;
            for (int i = 0; i < 18; i++) {
                boolean b = ((bits >>> i) & 1) != 0;
                int a = size - 11 + i % 3, bb = i / 3;
                set(m, fn, a, bb, b); set(m, fn, bb, a, b);
            }
        }
    }

    static void drawFormat(boolean[][] m, boolean[][] fn, int mask, int size) {
        int data = (0 << 3) | mask; // ECC M = 0
        int rem = data;
        for (int i = 0; i < 10; i++) rem = (rem << 1) ^ ((rem >>> 9) * 0x537);
        int bits = (data << 10 | rem) ^ 0x5412;
        for (int i = 0; i <= 5; i++) set(m, fn, 8, i, bit(bits, i));
        set(m, fn, 8, 7, bit(bits, 6));
        set(m, fn, 8, 8, bit(bits, 7));
        set(m, fn, 7, 8, bit(bits, 8));
        for (int i = 9; i < 15; i++) set(m, fn, 14 - i, 8, bit(bits, i));
        for (int i = 0; i < 8; i++) set(m, fn, size - 1 - i, 8, bit(bits, i));
        for (int i = 8; i < 15; i++) set(m, fn, 8, size - 15 + i, bit(bits, i));
        set(m, fn, 8, size - 8, true);
    }

    static boolean bit(int x, int i) { return ((x >>> i) & 1) != 0; }

    static void drawCodewords(boolean[][] m, boolean[][] fn, byte[] data, int size) {
        int i = 0;
        for (int right = size - 1; right >= 1; right -= 2) {
            if (right == 6) right = 5;
            for (int vert = 0; vert < size; vert++) {
                for (int j = 0; j < 2; j++) {
                    int x = right - j;
                    boolean upward = ((right + 1) & 2) == 0;
                    int y = upward ? size - 1 - vert : vert;
                    if (!fn[y][x] && i < data.length * 8) {
                        m[y][x] = bit(data[i >>> 3], 7 - (i & 7));
                        i++;
                    }
                }
            }
        }
    }

    static void applyMask(boolean[][] m, boolean[][] fn, int mask, int size) {
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            if (fn[y][x]) continue;
            boolean inv;
            switch (mask) {
                case 0: inv = (x + y) % 2 == 0; break;
                case 1: inv = y % 2 == 0; break;
                default: inv = x % 3 == 0; break;
            }
            if (inv) m[y][x] = !m[y][x];
        }
    }

    /** QR as a bitmap with a 4-module quiet zone; dark/light colours given. */
    static Bitmap bitmap(String text, int px, int dark, int light) {
        boolean[][] q = encode(text);
        if (q == null) return null;
        int n = q.length, tot = n + 8;
        int scale = Math.max(1, px / tot);
        int sz = tot * scale;
        int[] pix = new int[sz * sz];
        for (int y = 0; y < sz; y++) {
            int my = y / scale - 4;
            for (int x = 0; x < sz; x++) {
                int mx = x / scale - 4;
                boolean d = my >= 0 && my < n && mx >= 0 && mx < n && q[my][mx];
                pix[y * sz + x] = d ? dark : light;
            }
        }
        return Bitmap.createBitmap(pix, sz, sz, Bitmap.Config.ARGB_8888);
    }
}
