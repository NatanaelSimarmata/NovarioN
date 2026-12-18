package com.novarion.app.nv;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * 1.22 vc22 (worker yt) — YouTube fallback paths, pure logic (no Android / Metrolist types, unit-tested in qa151/yt).
 * Session memory (in RAM only, reset when the app process dies):
 *  - lastId / lastClient: the InnerTube client profile that last produced a playable audio stream -> tried FIRST next time.
 *  - fails: stream-level rejections (HTTP 401/403/410 on the googlevideo URL, reported by Metrolist's own
 *    markStreamClientFailed). A client rejected for >= DEMOTE_DISTINCT different songs within DEMOTE_MS is "demoted":
 *    still tried, but after every other candidate. A later success clears it.
 * Nothing is ever removed from a candidate list: we only change the ORDER (and add extra rescue profiles).
 */
public final class Nv151YtPure {
    public interface Clock { long now(); }

    public static final long DEMOTE_MS = 10L * 60_000L;
    public static final int DEMOTE_DISTINCT = 2;
    /** Extra (NovarioN-added) rescue profiles are only started within this time after the rescue began. */
    public static final long RESCUE_EXTRA_BUDGET_MS = 15_000L;

    private String lastId, lastClient;
    private final HashMap<String, LinkedHashMap<String, Long>> fails = new HashMap<>();

    /** "WEB_REMIX__nopo" -> "WEB_REMIX"; legacy ids (no "__") -> null (cannot be matched to a manifest id). */
    public static String idOf(String profileId) {
        if (profileId == null) return null;
        int i = profileId.indexOf("__");
        if (i <= 0) return null;
        return profileId.substring(0, i);
    }

    public synchronized void ok(String profileId, String client) {
        String id = idOf(profileId);
        if (id != null) lastId = id;
        if (client != null && client.length() > 0) { lastClient = client; fails.remove(client); }
        else if (id != null) lastClient = null;
    }

    public synchronized void fail(String videoId, String client, long now) {
        if (client == null || client.length() == 0) return;
        LinkedHashMap<String, Long> m = fails.get(client);
        if (m == null) { m = new LinkedHashMap<>(); fails.put(client, m); }
        m.put(videoId == null ? "" : videoId, now);
        prune(m, now);
        while (m.size() > 16) { Iterator<String> it = m.keySet().iterator(); it.next(); it.remove(); }
        if (client.equals(lastClient)) { lastClient = null; lastId = null; }
    }

    private static void prune(LinkedHashMap<String, Long> m, long now) {
        Iterator<Long> it = m.values().iterator();
        while (it.hasNext()) { long t = it.next(); if (now - t > DEMOTE_MS) it.remove(); }
    }

    public synchronized boolean demoted(String client, long now) {
        if (client == null) return false;
        LinkedHashMap<String, Long> m = fails.get(client);
        if (m == null) return false;
        prune(m, now);
        if (m.isEmpty()) { fails.remove(client); return false; }
        return m.size() >= DEMOTE_DISTINCT;
    }

    public synchronized String lastId() { return lastId; }
    public synchronized String lastClient() { return lastClient; }

    /** Permutation of 0..n-1: [remembered (if present and not demoted)] + healthy in original order + demoted in original order. */
    public synchronized int[] order(String[] ids, String[] clients, long now) {
        int n = ids.length;
        int[] out = new int[n];
        boolean[] used = new boolean[n];
        boolean[] dem = new boolean[n];
        for (int i = 0; i < n; i++) dem[i] = demoted(clients[i], now);
        int k = 0;
        if (lastId != null) {
            for (int i = 0; i < n; i++) if (!dem[i] && lastId.equals(ids[i])) { out[k++] = i; used[i] = true; break; }
        }
        for (int i = 0; i < n; i++) if (!used[i] && !dem[i]) { out[k++] = i; used[i] = true; }
        for (int i = 0; i < n; i++) if (!used[i]) { out[k++] = i; used[i] = true; }
        return out;
    }

    public static boolean identity(int[] p) {
        for (int i = 0; i < p.length; i++) if (p[i] != i) return false;
        return true;
    }

    /**
     * Rescue profile list: Metrolist's originals (always all tried, as before) + extras (de-duplicated), ordered by
     * {@link #order}. Extras are skipped once RESCUE_EXTRA_BUDGET_MS has passed since this call, so the resolver's
     * 45 s wait is not eaten by long-shot clients (the album/alternative-song fallback still gets its turn).
     */
    public synchronized List<String> rescue(List<String> orig, String[] extras, java.util.Map<String, String> clientOf, Clock clock) {
        ArrayList<String> all = new ArrayList<>();
        ArrayList<Boolean> extra = new ArrayList<>();
        if (orig != null) for (String s : orig) if (s != null && !all.contains(s)) { all.add(s); extra.add(Boolean.FALSE); }
        if (extras != null) for (String s : extras) if (s != null && !all.contains(s)) { all.add(s); extra.add(Boolean.TRUE); }
        int n = all.size();
        String[] ids = all.toArray(new String[0]);
        String[] cl = new String[n];
        for (int i = 0; i < n; i++) cl[i] = clientOf == null ? null : clientOf.get(ids[i]);
        int[] p = order(ids, cl, clock.now());
        String[] items = new String[n];
        boolean[] ex = new boolean[n];
        for (int i = 0; i < n; i++) { items[i] = ids[p[i]]; ex[i] = extra.get(p[i]); }
        return new TimeBox(items, ex, clock.now() + RESCUE_EXTRA_BUDGET_MS, clock);
    }

    /** List whose iterator skips "extra" items after the deadline. size()/get() expose everything (only iterator() is used by the app). */
    public static final class TimeBox extends AbstractList<String> {
        final String[] items; final boolean[] extra; final long deadline; final Clock clock;
        TimeBox(String[] items, boolean[] extra, long deadline, Clock clock) {
            this.items = items; this.extra = extra; this.deadline = deadline; this.clock = clock;
        }
        @Override public String get(int i) { return items[i]; }
        @Override public int size() { return items.length; }
        @Override public Iterator<String> iterator() {
            return new Iterator<String>() {
                int i = 0;
                private void skip() {
                    while (i < items.length && extra[i] && clock.now() > deadline) i++;
                }
                @Override public boolean hasNext() { skip(); return i < items.length; }
                @Override public String next() { skip(); if (i >= items.length) throw new NoSuchElementException(); return items[i++]; }
                @Override public void remove() { throw new UnsupportedOperationException(); }
            };
        }
    }
}
