package com.novarion.app.nv;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * NovarioN 1.23 r16 DATA SAFETY (worker A) — pure logic (no android.*), unit-tested in qa167/data/.
 * Guards against the Nova data-loss path: local library wiped by an account switch, then an empty
 * local copy overwriting the intact server copy (users/{uid}/sync) on "Perbarui data".
 *  - refusedParts(): upload guard — a part/group that is EMPTY locally but non-empty on the server
 *    (or server state unknown) is refused: never written, its server chunks are never deleted.
 *  - setMerged(): merge() must not mark m_{me} when the server returned nothing after a reset /
 *    while the local library is still empty for an account known to have uploaded before.
 *  - forceMerge()/forceDue(): Google-linked + no likes + no playlists -> re-merge from the server
 *    regardless of m_ (recovery path), throttled so an empty account does not hammer the network.
 *  - mayReset(): the guest library may only be reset after the Google account's server data was
 *    fetched and verified (200 = parts read, 404 = verified empty); anything else aborts the switch.
 *  - copySnapshot()/pruneNames(): timestamped song.db snapshots, keep the newest few.
 */
public final class Nv167DataPure {
    private Nv167DataPure() {}

    public static final long RETRY_MS = 2L * 60L * 1000L;        // merge retry: 2 min (was 30 min)
    public static final long FORCE_GAP_MS = 10L * 60L * 1000L;   // force-merge throttle, normal empty library
    public static final long FORCE_PEND_MS = 60L * 1000L;        // force-merge throttle after a reset (pending restore)
    public static final int SNAP_KEEP = 3;

    static final String[] SINGLES = {"streak", "hist", "top", "art", "alb"};
    static final String[] GROUPS = {"liked", "pl"};

    /** liked0..3 -> "liked", pl0..3 -> "pl", singles -> themselves, anything else -> null. */
    public static String groupOf(String part) {
        if (part == null) return null;
        if (part.startsWith("liked")) return "liked";
        if (part.startsWith("pl")) return "pl";
        for (String s : SINGLES) if (s.equals(part)) return s;
        return null;
    }

    static int total(Map<String, Integer> counts, String group) {
        if (counts == null) return 0;
        int t = 0;
        for (Map.Entry<String, Integer> e : counts.entrySet())
            if (group.equals(groupOf(e.getKey())) && e.getValue() != null) t += Math.max(0, e.getValue().intValue());
        return t;
    }

    /**
     * Upload guard. local/server: part -> item count n (server null = state unknown, e.g. the
     * field-mask read was refused). Returns the sorted list of refused groups/parts: every group
     * or single part that is empty locally while the server copy is non-empty (or unknown).
     * A refused part must not be written and its server chunks must not be deleted.
     */
    public static List<String> refusedParts(Map<String, Integer> local, Map<String, Integer> server) {
        List<String> out = new ArrayList<String>();
        List<String> all = new ArrayList<String>();
        all.addAll(Arrays.asList(GROUPS));
        all.addAll(Arrays.asList(SINGLES));
        for (String g : all) {
            if (total(local, g) > 0) continue;
            if (server == null || total(server, g) > 0) out.add(g);
        }
        Collections.sort(out);
        return out;
    }

    /** May this server chunk be deleted by an upload plan? Never when its group was refused. */
    public static boolean deleteAllowed(String chunkPart, List<String> refused) {
        String g = groupOf(chunkPart);
        return g == null || refused == null || !refused.contains(g);
    }

    /** Items that count as "the library" in a part-count map (streak excluded: legacy n=1). */
    public static int libraryItems(Map<String, Integer> counts) {
        int t = 0;
        for (String g : new String[]{"liked", "pl", "art", "alb", "hist", "top"}) t += total(counts, g);
        return t;
    }

    /**
     * May merge() mark this install as merged (m_{me}=true)?
     * Fetch failure: never. Server returned library data: yes. Server returned nothing:
     * only when it is plausibly a genuinely empty account — not after a reset that is still
     * waiting for its restore (pendingReset), and not when this account is known to have
     * uploaded before (knownUpload) while the local library is still empty.
     */
    public static boolean setMerged(boolean fetchOk, int serverLibraryItems, boolean pendingReset,
                                    boolean localEmpty, boolean knownUpload) {
        if (!fetchOk) return false;
        if (serverLibraryItems > 0) return true;
        if (localEmpty && (pendingReset || knownUpload)) return false;
        return true;
    }

    /** Recovery path: Google-linked account with an empty local library always re-merges. */
    public static boolean forceMerge(boolean googleLinked, int likes, int playlists) {
        return googleLinked && likes <= 0 && playlists <= 0;
    }

    /** Throttle for force-merge attempts (per account). Pending restore retries sooner. */
    public static boolean forceDue(long now, long lastAttempt, boolean pendingReset) {
        if (lastAttempt <= 0 || lastAttempt > now) return true;
        return now - lastAttempt >= (pendingReset ? FORCE_PEND_MS : FORCE_GAP_MS);
    }

    /**
     * Guest->Google switch: the local library may be reset only after the target account's
     * server sync data was read successfully. 200 = parts read (possibly zero docs),
     * 404 = verified nothing there. Network error / 403 / 5xx = abort, keep local data.
     */
    public static boolean mayReset(int fetchCode) {
        return fetchCode == 200 || fetchCode == 404;
    }

    // ------------------------------------------------------------------ snapshots
    static String clean(String s) {
        if (s == null) return "x";
        String r = s.replaceAll("[^A-Za-z0-9-]", "-");
        return r.length() == 0 ? "x" : r;
    }

    /** Snapshot file names (song-<stamp>-<why>.db, sidecars .db-wal/.db-shm) to delete so the
     *  newest `keep` snapshot groups stay. Names sort chronologically (stamp first). */
    public static List<String> pruneNames(List<String> names, int keep) {
        Map<String, List<String>> groups = new TreeMap<String, List<String>>();
        for (String n : names) {
            if (n == null || !n.startsWith("song-")) continue;
            String base = n;
            if (base.endsWith("-wal") || base.endsWith("-shm")) base = base.substring(0, base.length() - 4);
            if (!base.endsWith(".db")) continue;
            List<String> g = groups.get(base);
            if (g == null) { g = new ArrayList<String>(); groups.put(base, g); }
            g.add(n);
        }
        List<String> bases = new ArrayList<String>(groups.keySet());   // ascending = oldest first
        List<String> out = new ArrayList<String>();
        for (int i = 0; i < bases.size() - Math.max(0, keep); i++) out.addAll(groups.get(bases.get(i)));
        Collections.sort(out);
        return out;
    }

    static void copy(File from, File to) throws IOException {
        InputStream in = new FileInputStream(from);
        try {
            OutputStream out = new FileOutputStream(to);
            try {
                byte[] b = new byte[65536];
                int n;
                while ((n = in.read(b)) > 0) out.write(b, 0, n);
                out.flush();
            } finally { out.close(); }
        } finally { in.close(); }
    }

    /**
     * Copies db (+ -wal/-shm sidecars when present) to dir/song-<stamp>-<why>.db, then prunes
     * older snapshot groups keeping the newest `keep`. Returns the snapshot file, or null when
     * there is no db to copy. Never deletes the source.
     */
    public static File copySnapshot(File db, File dir, String stamp, String why, int keep) throws IOException {
        if (db == null || !db.isFile()) return null;
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("snapshot dir");
        String base = "song-" + clean(stamp) + "-" + clean(why) + ".db";
        File main = new File(dir, base);
        copy(db, main);
        for (String suf : new String[]{"-wal", "-shm"}) {
            File side = new File(db.getPath() + suf);
            if (side.isFile()) copy(side, new File(dir, base + suf));
        }
        String[] names = dir.list();
        if (names != null) for (String n : pruneNames(Arrays.asList(names), keep)) {
            File f = new File(dir, n);
            if (!f.equals(main)) f.delete();
        }
        return main;
    }
}
