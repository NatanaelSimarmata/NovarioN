package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;


public final class Nv157AmPure {
    private Nv157AmPure() {}

    public static final long CHECK_MS = 10L * 60 * 1000;
    public static final long FRONT_MS = 2L * 60 * 1000;
    public static final int MAX_SHOW = 5;


    public static final class Item {
        public char kind; public String id; public String title; public String text; public long at, until, readAt;
        public Item() {}
        public Item(char kind, String id, String title, String text, long at, long until, long readAt) {
            this.kind = kind; this.id = id; this.title = title; this.text = text; this.at = at; this.until = until; this.readAt = readAt;
        }
        public String key() { return kind + ":" + id; }
    }


    public static boolean muteActive(boolean mute, long until, long now) {
        if (!mute) return false;
        return until <= 0 || now < until;
    }


    public static long recheckIn(boolean mute, long until, long now) {
        if (!muteActive(mute, until, now) || until <= 0) return -1;
        long d = until - now + 1000;
        return Math.max(1000, Math.min(d, 24L * 3600 * 1000));
    }


    public static boolean shouldCheck(long last, long now, boolean idChanged, boolean cameFront) {
        if (idChanged || last <= 0) return true;
        if (now < last) return true;
        long d = now - last;
        if (cameFront && d >= FRONT_MS) return true;
        return d >= CHECK_MS;
    }


    public static List<Item> pickNotices(List<Item> all, Set<String> localRead, Set<String> queued, int max) {
        List<Item> out = new ArrayList<Item>();
        if (all == null) return out;
        for (Item it : all) {
            if (it == null || it.id == null || it.id.length() == 0) continue;
            if (it.readAt > 0) continue;
            if (localRead != null && localRead.contains(it.id)) continue;
            if (queued != null && queued.contains(it.key())) continue;
            if (empty(it.title) && empty(it.text)) continue;
            out.add(it);
        }
        sortOld(out);
        while (out.size() > max) out.remove(out.size() - 1);
        return out;
    }


    public static List<Item> retryRead(List<Item> all, Set<String> localRead) {
        List<Item> out = new ArrayList<Item>();
        if (all == null || localRead == null) return out;
        for (Item it : all) if (it != null && it.id != null && it.readAt <= 0 && localRead.contains(it.id)) out.add(it);
        return out;
    }


    public static boolean broadcastShow(Item b, long now, Set<String> seenLocal, Set<String> queued) {
        if (b == null || b.id == null || b.id.length() == 0) return false;
        if (b.until > 0 && now >= b.until) return false;
        if (seenLocal != null && seenLocal.contains(b.id)) return false;
        if (queued != null && queued.contains(b.key())) return false;
        return !(empty(b.title) && empty(b.text));
    }

    public static List<Item> pickBroadcasts(List<Item> all, long now, Set<String> seenLocal, Set<String> queued, int max) {
        List<Item> out = new ArrayList<Item>();
        if (all == null) return out;
        for (Item b : all) if (broadcastShow(b, now, seenLocal, queued)) out.add(b);
        sortOld(out);
        while (out.size() > max) out.remove(out.size() - 1);
        return out;
    }


    public static List<String> capIds(List<String> ids, int max) {
        List<String> out = new ArrayList<String>(ids == null ? new ArrayList<String>() : ids);
        while (out.size() > max) out.remove(0);
        return out;
    }


    public static String seg(String name) { return name == null ? "" : name.substring(name.lastIndexOf('/') + 1); }


    public static String clip(String s, int max) {
        if (s == null) return "";
        s = s.trim();
        return s.length() > max ? s.substring(0, max) : s;
    }

    static boolean empty(String s) { return s == null || s.trim().length() == 0; }

    static void sortOld(List<Item> l) {
        Collections.sort(l, new Comparator<Item>() { public int compare(Item a, Item b) {
            if (a.at != b.at) return a.at < b.at ? -1 : 1;
            return a.id.compareTo(b.id);
        }});
    }
}
