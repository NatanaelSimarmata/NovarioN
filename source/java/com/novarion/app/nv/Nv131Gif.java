package com.novarion.app.nv;

import android.graphics.Bitmap;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * NovarioN 1.22 vc31 task 9: tiny looping GIF89a writer (our own code, no library).
 * Fixed 6x7x6 colour cube (252 colours) + 4x4 ordered dither, LZW per frame, NETSCAPE loop forever.
 */
final class Nv131Gif {
    static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};
    final OutputStream o; final int w, h, delayCs;
    final int[] px; final byte[] idx;

    Nv131Gif(File f, int w, int h, int fps) throws IOException {
        this.w = w; this.h = h; this.delayCs = Math.max(2, Math.round(100f / fps));
        px = new int[w * h]; idx = new byte[w * h];
        o = new BufferedOutputStream(new FileOutputStream(f), 1 << 16);
        o.write(new byte[]{'G', 'I', 'F', '8', '9', 'a'});
        short16(w); short16(h);
        o.write(0xF7);   // global colour table, 8 bits, 256 entries
        o.write(0); o.write(0);
        for (int i = 0; i < 256; i++) {
            if (i < 252) { int r = i / 42, g = (i / 6) % 7, b = i % 6; o.write(r * 255 / 5); o.write(g * 255 / 6); o.write(b * 255 / 5); }
            else { o.write(0); o.write(0); o.write(0); }
        }
        // NETSCAPE2.0 loop forever
        o.write(new byte[]{0x21, (byte) 0xFF, 0x0B, 'N', 'E', 'T', 'S', 'C', 'A', 'P', 'E', '2', '.', '0', 0x03, 0x01, 0x00, 0x00, 0x00});
    }

    void short16(int v) throws IOException { o.write(v & 255); o.write((v >> 8) & 255); }

    void frame(Bitmap b) throws IOException {
        b.getPixels(px, 0, w, 0, 0, w, h);
        frame(px);
    }

    void frame(int[] px) throws IOException {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = px[y * w + x];
                float d = (BAYER[(y & 3) * 4 + (x & 3)] + 0.5f) / 16f - 0.5f;
                int r = q((c >> 16) & 255, 5, d), g = q((c >> 8) & 255, 6, d), bl = q(c & 255, 5, d);
                idx[y * w + x] = (byte) (r * 42 + g * 6 + bl);
            }
        }
        // graphic control (delay), image descriptor, data
        o.write(new byte[]{0x21, (byte) 0xF9, 0x04, 0x00});
        short16(delayCs);
        o.write(0); o.write(0);
        o.write(0x2C); short16(0); short16(0); short16(w); short16(h); o.write(0);
        lzw(idx);
    }

    static int q(int v, int levels, float d) {
        float f = v / 255f * levels + d;
        int k = Math.round(f);
        return k < 0 ? 0 : k > levels ? levels : k;
    }

    // ---- LZW (8-bit codes), variable code size up to 12 bits
    int acc, nbits; final byte[] blk = new byte[255]; int blen;

    void lzw(byte[] data) throws IOException {
        final int minSize = 8, clear = 256, eoi = 257;
        o.write(minSize);
        acc = 0; nbits = 0; blen = 0;
        int[] tabKey = new int[5003]; int[] tabVal = new int[5003];
        java.util.Arrays.fill(tabKey, -1);
        int size = 9, next = 258;
        put(clear, size);
        int prefix = data[0] & 255;
        for (int i = 1; i < data.length; i++) {
            int c = data[i] & 255;
            int key = (prefix << 8) | c;
            int hsh = ((c << 4) ^ prefix) % 5003; if (hsh < 0) hsh += 5003;
            int step = hsh == 0 ? 1 : 5003 - hsh;
            int found = -1;
            while (tabKey[hsh] != -1) {
                if (tabKey[hsh] == key) { found = tabVal[hsh]; break; }
                hsh -= step; if (hsh < 0) hsh += 5003;
            }
            if (found >= 0) { prefix = found; continue; }
            put(prefix, size);
            if (next < 4096) {
                tabKey[hsh] = key; tabVal[hsh] = next++;
                if (next > (1 << size) && size < 12) size++;
            } else {
                put(clear, size);
                java.util.Arrays.fill(tabKey, -1);
                size = 9; next = 258;
            }
            prefix = c;
        }
        put(prefix, size);
        if (next >= (1 << size) && size < 12) size++;   // same rule the decoder follows for the last entry
        put(eoi, size);
        if (nbits > 0) byteOut(acc & 255);
        if (blen > 0) { o.write(blen); o.write(blk, 0, blen); blen = 0; }
        o.write(0);   // block terminator
    }

    void put(int code, int size) throws IOException {
        acc |= code << nbits; nbits += size;
        while (nbits >= 8) { byteOut(acc & 255); acc >>>= 8; nbits -= 8; }
    }

    void byteOut(int b) throws IOException {
        blk[blen++] = (byte) b;
        if (blen == 255) { o.write(255); o.write(blk, 0, 255); blen = 0; }
    }

    void close() throws IOException { o.write(0x3B); o.close(); }
}
