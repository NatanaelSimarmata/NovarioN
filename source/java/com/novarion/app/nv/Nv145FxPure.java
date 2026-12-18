package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


public final class Nv145FxPure {
    private Nv145FxPure() {}


    public static int cardBottom(int imePx, int basePx, int gapPx) {
        if (imePx <= 0) return basePx;
        return Math.max(basePx, imePx + gapPx);
    }


    public static List<String> toAdd(Set<String> have, List<String> incoming) {
        Set<String> seen = new HashSet<String>();
        if (have != null) seen.addAll(have);
        List<String> out = new ArrayList<String>();
        if (incoming == null) return out;
        for (String id : incoming) if (id != null && id.length() > 0 && seen.add(id)) out.add(id);
        return out;
    }


    public static String resultKey(int added, int total) {
        if (added < 0) return "fx145_fail";
        if (added == 0) return total > 0 ? "fx145_all_there" : "fx145_fail";
        if (added < total) return "fx145_added_skip";
        return "fx145_added";
    }


    public static boolean matches(String name, String query) {
        if (query == null) return true;
        String q = query.trim().toLowerCase(java.util.Locale.ROOT);
        if (q.length() == 0) return true;
        return name != null && name.toLowerCase(java.util.Locale.ROOT).contains(q);
    }


    public static final class Card {
        public String subtitle;
        public String[] warning;
        public String quote;
        public String body;
        public String closing;
    }


    public static Card parse(String text) {
        if (text == null) return null;
        String t = text.replace("\r\n", "\n");
        while (t.endsWith("\n")) t = t.substring(0, t.length() - 1);
        String[] blocks = t.split("\n\n");
        if (blocks.length != 3) return null;
        String[] w = blocks[1].split("\n");
        String[] last = blocks[2].split("\n");
        if (blocks[0].indexOf('\n') >= 0 || w.length != 2 || last.length < 3) return null;
        Card c = new Card();
        c.subtitle = blocks[0];
        c.warning = w;
        c.quote = last[0];
        StringBuilder b = new StringBuilder();
        for (int i = 1; i < last.length - 1; i++) { if (b.length() > 0) b.append('\n'); b.append(last[i]); }
        c.body = b.toString();
        c.closing = last[last.length - 1];
        return c;
    }


    public static String join(Card c) {
        return c.subtitle + "\n\n" + c.warning[0] + "\n" + c.warning[1] + "\n\n" + c.quote + "\n" + c.body + "\n" + c.closing + "\n";
    }


    public static final String TITLE = "White Holes Special";


    public static boolean canShare(boolean owned, boolean guest, String id) {
        return owned && !guest && id != null && id.trim().length() > 0 && !"\u2026".equals(id.trim());
    }


    public static String ownerLine(String name, String id) {
        String n = name == null || name.trim().length() == 0 ? "NovarioN" : name.trim();
        return n + "  \u00B7  ID: " + (id == null ? "" : id.trim());
    }
}
