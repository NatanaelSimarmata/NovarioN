package com.novarion.app.nv;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.util.Locale;

/**
 * NovarioN 1.12 vc49 (worker lm) — Musik lokal byte sources (shared contract Nv149Ra, used by the player DataSource
 * Nv149LmDs, worker ff (FFmpeg) and worker cast).
 * Ids (see Nv149LmPure): "nvl:m:<mediaStoreId>" device file the FFmpeg path must decode (DSD/APE/ALAC…),
 * "nvl:d:<enc document uri>" file in a folder picked with the system picker (SAF), "nvl:s:<serverId>:<enc path>" WebDAV/SMB.
 * Normal device songs keep Metrolist's own "LOCAL_<id>" ids (content:// path, already offline-safe).
 */
public final class Nv149LmSrc {
    private Nv149LmSrc() {}

    /** True for every Musik lokal id we define ("nvl:…"). Called from the patched LocalMusic.isLocalSongId. */
    public static boolean isLocal(String mediaId) { return Nv149LmPure.isLocal(mediaId); }

    /** Uri form of an nvl id (MediaItem uri = Uri.parse(mediaId) → scheme "nvl"). Called from the patched extractor factory. */
    public static boolean isLocalUri(Uri u) {
        try { return u != null && "nvl".equals(u.getScheme()); } catch (Throwable t) { return false; }
    }

    static Context ctx() { return Nv120.ctx(); }

    /** Opens a Musik lokal song. Never on the main thread (network / disk). */
    public static Nv149Ra open(String uri) throws IOException {
        String[] p = Nv149LmPure.parse(uri);
        if (p == null) throw new IOException("not a local id");
        Context c = ctx();
        if (c == null) throw new IOException("no context");
        if ("m".equals(p[0])) {
            Uri u = android.content.ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, Long.parseLong(p[1]));
            return fd(c, u, msName(c, u));
        }
        if ("d".equals(p[0])) {
            Uri u = Uri.parse(p[1]);
            return fd(c, u, Nv149LmPure.fileName(Uri.decode(u.getLastPathSegment() == null ? "" : u.getLastPathSegment())));
        }
        Nv149LmNet.Server s = Nv149LmStore.server(c, p[1]);
        if (s == null) throw new IOException("server removed");
        return Nv149LmNet.client(s).open(p[2]);
    }

    static String msName(Context c, Uri u) {
        Cursor cu = null;
        try {
            cu = c.getContentResolver().query(u, new String[]{MediaStore.MediaColumns.DISPLAY_NAME}, null, null, null);
            if (cu != null && cu.moveToFirst() && cu.getString(0) != null) return cu.getString(0);
        } catch (Throwable ignored) {
        } finally { if (cu != null) cu.close(); }
        return "audio";
    }

    static Nv149Ra fd(Context c, Uri u, String name) throws IOException {
        ParcelFileDescriptor pfd;
        try { pfd = c.getContentResolver().openFileDescriptor(u, "r"); }
        catch (SecurityException e) { throw new IOException("no permission", e); }
        if (pfd == null) throw new IOException("cannot open");
        return new FdRa(pfd, name);
    }

    /** Positional reads on a file descriptor (thread-safe, no shared file pointer). */
    static final class FdRa implements Nv149Ra {
        final ParcelFileDescriptor pfd; final FileInputStream in; final FileChannel ch; final String nm;
        FdRa(ParcelFileDescriptor pfd, String name) {
            this.pfd = pfd; in = new FileInputStream(pfd.getFileDescriptor()); ch = in.getChannel();
            nm = (name == null ? "audio" : name).toLowerCase(Locale.ROOT);
        }
        public long length() { try { return ch.size(); } catch (IOException e) { long s = pfd.getStatSize(); return s >= 0 ? s : -1; } }
        public int read(long pos, byte[] b, int off, int len) throws IOException {
            if (len == 0) return 0;
            // 257: isi penuh sebisa mungkin — baca pendek berulang lewat FUSE
            // MediaStore membuat extractor/decoder bolak-balik (macet-macetan).
            int got = 0;
            while (got < len) {
                int n = ch.read(ByteBuffer.wrap(b, off + got, len - got), pos + got);
                if (n <= 0) break;
                got += n;
            }
            return got == 0 ? -1 : got;
        }
        public String name() { return nm; }
        public void close() { try { in.close(); } catch (Throwable ignored) {} try { pfd.close(); } catch (Throwable ignored) {} }
    }
}
