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


public final class Nv167DataPure {
    private Nv167DataPure() {}

    public static final long RETRY_MS = 2L * 60L * 1000L;
    public static final long FORCE_GAP_MS = 10L * 60L * 1000L;
    public static final long FORCE_PEND_MS = 60L * 1000L;
    public static final int SNAP_KEEP = 3;

    static final String[] SINGLES = {"streak", "hist", "top", "art", "alb"};
    static final String[] GROUPS = {"liked", "pl"};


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


    public static boolean deleteAllowed(String chunkPart, List<String> refused) {
        String g = groupOf(chunkPart);
        return g == null || refused == null || !refused.contains(g);
    }


    public static int libraryItems(Map<String, Integer> counts) {
        int t = 0;
        for (String g : new String[]{"liked", "pl", "art", "alb", "hist", "top"}) t += total(counts, g);
        return t;
    }


    public static boolean setMerged(boolean fetchOk, int serverLibraryItems, boolean pendingReset,
                                    boolean localEmpty, boolean knownUpload) {
        if (!fetchOk) return false;
        if (serverLibraryItems > 0) return true;
        if (localEmpty && (pendingReset || knownUpload)) return false;
        return true;
    }


    public static boolean forceMerge(boolean googleLinked, int likes, int playlists) {
        return googleLinked && likes <= 0 && playlists <= 0;
    }


    public static boolean forceDue(long now, long lastAttempt, boolean pendingReset) {
        if (lastAttempt <= 0 || lastAttempt > now) return true;
        return now - lastAttempt >= (pendingReset ? FORCE_PEND_MS : FORCE_GAP_MS);
    }


    public static boolean mayReset(int fetchCode) {
        return fetchCode == 200 || fetchCode == 404;
    }


    static String clean(String s) {
        if (s == null) return "x";
        String r = s.replaceAll("[^A-Za-z0-9-]", "-");
        return r.length() == 0 ? "x" : r;
    }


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
        List<String> bases = new ArrayList<String>(groups.keySet());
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
