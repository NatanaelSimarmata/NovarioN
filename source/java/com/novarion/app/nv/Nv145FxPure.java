package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * NovarioN 1.08 vc45 worker "fx": pure logic (no android.*), VM-tested in qa145/fx.
 *  (1) offline card position while the keyboard is open (search typing)
 *  (2) "Pilih playlist": which imported songs go into an existing playlist (no duplicates) + the result toast key
 *  (5) White Holes greeting card: split of the verbatim card text into its visual parts + share gating
 */
public final class Nv145FxPure {
    private Nv145FxPure() {}

    // ============================================================ (1) offline card
    /** Bottom margin of the decor card: above the keyboard when it is open, else the normal spot above nav + mini player. */
    public static int cardBottom(int imePx, int basePx, int gapPx) {
        if (imePx <= 0) return basePx;
        return Math.max(basePx, imePx + gapPx);
    }

    // ============================================================ (2) playlist target
    /** Ids to append (in order) to a playlist that already holds {@code have}: skips songs already there and repeats in the import. */
    public static List<String> toAdd(Set<String> have, List<String> incoming) {
        Set<String> seen = new HashSet<String>();
        if (have != null) seen.addAll(have);
        List<String> out = new ArrayList<String>();
        if (incoming == null) return out;
        for (String id : incoming) if (id != null && id.length() > 0 && seen.add(id)) out.add(id);
        return out;
    }

    /** Toast for the result: added == -1 failure; all already there; some added (+ some skipped); all added. */
    public static String resultKey(int added, int total) {
        if (added < 0) return "fx145_fail";
        if (added == 0) return total > 0 ? "fx145_all_there" : "fx145_fail";
        if (added < total) return "fx145_added_skip";
        return "fx145_added";
    }

    /** Filter of the playlist list by the search box (case-insensitive, contains). Empty query = all. */
    public static boolean matches(String name, String query) {
        if (query == null) return true;
        String q = query.trim().toLowerCase(java.util.Locale.ROOT);
        if (q.length() == 0) return true;
        return name != null && name.toLowerCase(java.util.Locale.ROOT).contains(q);
    }

    // ============================================================ (5) White Holes card
    /** Visual parts of the card. Every character of the source text is kept (concat(parts) == text minus blank-line breaks). */
    public static final class Card {
        public String subtitle;          // "🪐 Deklarasi Kedaulatan Eksistensi " (as written)
        public String[] warning;         // the two warning lines (⚠️ TERDETEKSI… / STATUS…)
        public String quote;             // "Kau tidak lagi …"
        public String body;              // Dari residu asap …
        public String closing;           // Kau bukan lagi entitas …
    }

    /** Split nv134/wh_card.txt: line 1 subtitle, block 2 warning, block 3 = quote line, body lines, last line = closing. null if the shape differs. */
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

    /** Rebuilds the source text from the parts (used by the verbatim test: must equal the file exactly). */
    public static String join(Card c) {
        return c.subtitle + "\n\n" + c.warning[0] + "\n" + c.warning[1] + "\n\n" + c.quote + "\n" + c.body + "\n" + c.closing + "\n";
    }

    /** Words shown as the card title (the award name, never translated). */
    public static final String TITLE = "White Holes Special";

    /** Bagikan only for the owner of White Holes with a Google account (guests never own it) and a known ID. */
    public static boolean canShare(boolean owned, boolean guest, String id) {
        return owned && !guest && id != null && id.trim().length() > 0 && !"\u2026".equals(id.trim());
    }

    /** Footer line of the shared image: name · ID (∞ stays ∞). */
    public static String ownerLine(String name, String id) {
        String n = name == null || name.trim().length() == 0 ? "NovarioN" : name.trim();
        return n + "  \u00B7  ID: " + (id == null ? "" : id.trim());
    }
}
