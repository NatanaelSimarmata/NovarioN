package com.novarion.app.nv;

import java.io.IOException;

/**
 * 1.12 vc49 (coordinator-owned, shared contract): random-access byte source for a local / SMB / WebDAV song.
 * "lm" implements it (file, SMB, WebDAV) and exposes Nv149LmSrc.open(String nvlUri) -> Nv149Ra.
 * "ff" (FFmpeg DSD/DST/ALAC) reads through it; "cast" serves it over the phone's tiny HTTP server.
 * Implementations must be thread-safe for one reader at a time and never block the main thread.
 */
public interface Nv149Ra {
    /** Total length in bytes, or -1 if unknown. */
    long length() throws IOException;

    /** Read up to len bytes at absolute position pos into b[off..]. Returns bytes read, or -1 at end of data. */
    int read(long pos, byte[] b, int off, int len) throws IOException;

    /** Lower-case file name with extension (e.g. "song.dsf"), used to pick the decoder / mime. */
    String name();

    void close();
}
