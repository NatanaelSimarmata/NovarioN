package com.novarion.app.nv;

import android.net.Uri;
import android.util.Log;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DataSpec;
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collections;
import java.util.Map;

/**
 * 1.03 vc40 worker "player": own media3 DataSource for direct googlevideo URLs (and local files for openFile).
 * googlevideo is read in BOUNDED Range chunks (default 4 MB): the app clients' URLs are meant to be fetched in
 * ranges, and a bounded request also never stalls on an open-ended range. A 403/410 (expired/rejected URL) ends
 * with Nv140PlHttp.Expired so the engine re-resolves and resumes at the same position.
 * Implemented against the R8-shaped interface in the app (addTransferListener(DefaultBandwidthMeter) — merged
 * TransferListener; no checked exceptions in the dex signatures, so IOExceptions are thrown "sneakily"; media3's
 * Loader catches IOException as usual).
 */
final class Nv140PlHttp implements DataSource {
    static final String TAG = "Nv140Pl";
    static final long CHUNK = 4L * 1024 * 1024;

    static final class Expired extends IOException { final int code; Expired(int c) { super("HTTP " + c); code = c; } }

    static final class Factory implements androidx.media3.datasource.DataSource$Factory {
        final String ua;
        Factory(String ua) { this.ua = ua; }
        @Override public DataSource createDataSource() { return new Nv140PlHttp(ua); }
    }

    final String ua;
    Uri uri;
    // http state
    long pos, end = -1, total = -1, chunkEnd = -1;
    HttpURLConnection conn; InputStream in;
    // file state
    RandomAccessFile raf; long fileLeft;

    Nv140PlHttp(String ua) { this.ua = ua; }

    @SuppressWarnings("unchecked")
    static <T extends Throwable> RuntimeException sneaky(Throwable t) throws T { throw (T) t; }

    @Override public void addTransferListener(DefaultBandwidthMeter l) { }

    @Override public Uri getUri() { return uri; }

    @Override public Map getResponseHeaders() { return Collections.emptyMap(); }

    @Override public long open(DataSpec spec) {
        try {
            uri = spec.uri;
            pos = spec.position;
            long len = spec.length;   // -1 = unset
            String sc = uri.getScheme();
            if ("file".equals(sc) || sc == null) {
                File f = new File(uri.getPath());
                raf = new RandomAccessFile(f, "r");
                long fl = raf.length();
                if (pos > fl) throw new IOException("position beyond end");
                raf.seek(pos);
                fileLeft = len >= 0 ? Math.min(len, fl - pos) : fl - pos;
                return fileLeft;
            }
            end = len >= 0 ? pos + len : -1;
            openChunk();
            if (end >= 0) return end - pos;
            if (total >= 0) { end = total; return total - pos; }
            return -1;
        } catch (Throwable t) { throw Nv140PlHttp.<RuntimeException>sneaky(t); }
    }

    void openChunk() throws IOException {
        closeConn();
        long want = pos + CHUNK - 1;
        if (end >= 0) want = Math.min(want, end - 1);
        if (total >= 0) want = Math.min(want, total - 1);
        HttpURLConnection c = (HttpURLConnection) new URL(uri.toString()).openConnection();
        c.setConnectTimeout(15000); c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", ua);
        c.setRequestProperty("Accept", "*/*");
        c.setRequestProperty("Accept-Encoding", "identity");
        c.setRequestProperty("Range", "bytes=" + pos + "-" + want);
        int code = c.getResponseCode();
        if (code == 403 || code == 410 || code == 401) { c.disconnect(); throw new Expired(code); }
        if (code == 416) { c.disconnect(); chunkEnd = pos - 1; in = null; conn = null; total = pos; return; }
        if (code / 100 != 2) { c.disconnect(); throw new IOException("HTTP " + code); }
        String cr = c.getHeaderField("Content-Range");   // bytes a-b/total
        if (cr != null) {
            int sl = cr.lastIndexOf('/');
            if (sl > 0) try { String t = cr.substring(sl + 1).trim(); if (!"*".equals(t)) total = Long.parseLong(t); } catch (Throwable ignored) {}
            try {
                int dash = cr.indexOf('-'); int sp = cr.indexOf(' ');
                chunkEnd = Long.parseLong(cr.substring(dash + 1, sl > 0 ? sl : cr.length()).trim());
                long start = Long.parseLong(cr.substring(sp + 1, dash).trim());
                if (start != pos) Log.w(TAG, "range start mismatch " + start + " != " + pos);
            } catch (Throwable t) { chunkEnd = want; }
        } else if (code == 200) {
            // server ignored Range: whole body from 0
            long cl = c.getContentLengthLong();
            if (cl >= 0) total = cl;
            InputStream s = c.getInputStream();
            long skip = pos;
            while (skip > 0) { long k = s.skip(skip); if (k <= 0) break; skip -= k; }
            chunkEnd = total >= 0 ? total - 1 : Long.MAX_VALUE;
            conn = c; in = s; return;
        } else chunkEnd = want;
        conn = c; in = c.getInputStream();
    }

    @Override public int read(byte[] buf, int off, int len) {
        try {
            if (len == 0) return 0;
            if (raf != null) {
                if (fileLeft <= 0) return -1;
                int n = raf.read(buf, off, (int) Math.min(len, fileLeft));
                if (n < 0) return -1;
                fileLeft -= n; return n;
            }
            while (true) {
                if (end >= 0 && pos >= end) return -1;
                if (total >= 0 && pos >= total) return -1;
                if (in == null || pos > chunkEnd) {
                    if (in == null && conn == null && total >= 0 && pos >= total) return -1;
                    openChunk();
                    if (in == null) return -1;
                }
                int want = len;
                if (chunkEnd != Long.MAX_VALUE) want = (int) Math.min(want, chunkEnd - pos + 1);
                if (end >= 0) want = (int) Math.min(want, end - pos);
                if (want <= 0) { closeConn(); continue; }
                int n = in.read(buf, off, want);
                if (n < 0) {
                    if (pos <= chunkEnd && chunkEnd != Long.MAX_VALUE) throw new IOException("connection closed early");
                    closeConn(); if (chunkEnd == Long.MAX_VALUE) return -1; continue;
                }
                pos += n;
                return n;
            }
        } catch (Throwable t) { throw Nv140PlHttp.<RuntimeException>sneaky(t); }
    }

    void closeConn() {
        if (in != null) try { in.close(); } catch (Throwable ignored) {}
        if (conn != null) try { conn.disconnect(); } catch (Throwable ignored) {}
        in = null; conn = null;
    }

    @Override public void close() {
        closeConn();
        if (raf != null) try { raf.close(); } catch (Throwable ignored) {}
        raf = null;
    }
}
