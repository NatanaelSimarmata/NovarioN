package com.novarion.app.nv;

import android.net.Uri;
import android.util.Log;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DataSpec;
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * NovarioN 1.12 vc49 (worker lm) — player DataSource for Musik lokal ids ("nvl:…").
 * Hooked at the top of Metrolist's DeviceAwareDataSource.open (outermost layer of MusicService's factory, before the
 * cache + YouTube resolver): forSpec() returns this source for nvl uris, so they never reach YouTube; every other uri
 * gets null and keeps its normal path. Same R8 shape as Nv140PlHttp (no checked exceptions → sneaky throw).
 * FFmpeg formats (worker ff): DSD/DST/APE/WV/ALAC… are served as a virtual WAV (Content-Type audio/wav).
 * Opened sources are kept in a tiny LRU (2) so ExoPlayer's re-opens (sniff, seek) don't reconnect / re-probe.
 */
public final class Nv149LmDs implements DataSource {
    static final String TAG = "Nv149Lm";

    /** Called from the patched DeviceAwareDataSource.open(DataSpec): non-null only for nvl uris. Never throws. */
    public static DataSource forSpec(DataSpec spec) {
        try {
            Uri u = spec == null ? null : spec.uri;
            if (u == null) return null;
            String sc = u.getScheme();
            if ("nvl".equals(sc)) return new Nv149LmDs();
            if ("content".equals(sc) || "file".equals(sc)) clearFf();   // plain local song: no FFmpeg label
        } catch (Throwable t) { Log.w(TAG, "forSpec", t); }
        return null;
    }

    static void clearFf() { try { Nv149Ff.clearLabel(); } catch (Throwable ignored) {} }

    // =================================================================== open-source cache
    static final class Open { Nv149Ra ra; boolean wav; int users; }
    static final LinkedHashMap<String, Open> CACHE = new LinkedHashMap<String, Open>(4, 0.75f, true);

    static Open acquire(String id) throws IOException {
        synchronized (CACHE) {
            Open o = CACHE.get(id);
            if (o != null) { o.users++; return o; }
        }
        Nv149Ra ra = Nv149LmSrc.open(id);
        boolean wav = false;
        try {
            Nv149Ra dsd = null;
            try { dsd = Nv172DsdDecoder.wav(ra); } catch (Throwable ignored) {}   // 1.23 r20 libnvdsd first (DST/multichannel -> null)
            Nv149Ra dst = null;
            if (dsd == null) { try { dst = NovarioNDstDecoder.wav(ra); } catch (Throwable ignored) {} }   // 243 DST module (libnvdst)
            if (dsd != null) { ra = dsd; wav = true; }
            else if (dst != null) { ra = dst; wav = true; }
            else if (Nv149Ff.handles(ra)) {
                Nv149Ra w = Nv149Ff.wav(ra);
                if (w != null) { ra = w; wav = true; }
            } else clearFf();
        } catch (Throwable t) { Log.w(TAG, "ff", t); }
        Open o = new Open();
        o.ra = ra; o.wav = wav; o.users = 1;
        List<Nv149Ra> evict = new ArrayList<Nv149Ra>();
        synchronized (CACHE) {
            Open old = CACHE.get(id);
            if (old != null) { old.users++; evict.add(ra); o = old; }
            else {
                CACHE.put(id, o);
                java.util.Iterator<Map.Entry<String, Open>> it = CACHE.entrySet().iterator();
                while (CACHE.size() > 2 && it.hasNext()) {
                    Map.Entry<String, Open> e = it.next();
                    if (e.getValue().users > 0 || e.getValue() == o) continue;
                    evict.add(e.getValue().ra);
                    it.remove();
                }
            }
        }
        for (Nv149Ra r : evict) try { r.close(); } catch (Throwable ignored) {}
        return o;
    }

    static void release(String id, Open o, boolean broken) {
        Nv149Ra close = null;
        synchronized (CACHE) {
            o.users--;
            if (broken && CACHE.get(id) == o) { CACHE.remove(id); if (o.users <= 0) close = o.ra; }
        }
        if (close != null) try { close.close(); } catch (Throwable ignored) {}
    }

    /** Drop every cached source (server edited/removed, Pindai ulang). */
    static void flush() {
        List<Nv149Ra> l = new ArrayList<Nv149Ra>();
        synchronized (CACHE) {
            java.util.Iterator<Map.Entry<String, Open>> it = CACHE.entrySet().iterator();
            while (it.hasNext()) { Open o = it.next().getValue(); if (o.users <= 0) { l.add(o.ra); it.remove(); } }
        }
        for (Nv149Ra r : l) try { r.close(); } catch (Throwable ignored) {}
    }

    // =================================================================== DataSource
    Uri uri; String id; Open src; long pos, end; boolean broken;
    final ArrayList<DefaultBandwidthMeter> listeners = new ArrayList<DefaultBandwidthMeter>();

    @SuppressWarnings("unchecked")
    static <T extends Throwable> RuntimeException sneaky(Throwable t) throws T { throw (T) t; }

    @Override public void addTransferListener(DefaultBandwidthMeter l) { }

    @Override public Uri getUri() { return uri; }

    @Override public Map getResponseHeaders() {
        if (src != null && src.wav) {
            Map<String, List<String>> m = new HashMap<String, List<String>>();
            m.put("Content-Type", Collections.singletonList("audio/wav"));
            return m;
        }
        return Collections.emptyMap();
    }

    @Override public long open(DataSpec spec) {
        try {
            uri = spec.uri;
            id = uri.toString();
            src = acquire(id);
            broken = false;
            pos = spec.position;
            long total = src.ra.length();
            if (total >= 0 && pos > total) throw new IOException("position beyond end");
            if (spec.length >= 0) end = pos + spec.length;
            else end = total;   // -1 = unknown
            return end >= 0 ? end - pos : -1;
        } catch (Throwable t) { throw Nv149LmDs.<RuntimeException>sneaky(t); }
    }

    @Override public int read(byte[] buf, int off, int len) {
        try {
            if (len == 0) return 0;
            if (end >= 0 && pos >= end) return -1;
            int want = end >= 0 ? (int) Math.min(len, end - pos) : len;
            int n = src.ra.read(pos, buf, off, want);
            if (n < 0) return -1;
            pos += n;
            return n;
        } catch (Throwable t) { broken = true; throw Nv149LmDs.<RuntimeException>sneaky(t); }
    }

    @Override public void close() {
        Open o = src;
        src = null;
        if (o != null) release(id, o, broken);
    }
}
