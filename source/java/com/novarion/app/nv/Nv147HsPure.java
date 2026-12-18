package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * NovarioN 1.10 vc47 task 11 ("Hapus semua"): pure rules, no Android. Tested by qa147/hs.
 *  - which ⋯ sheets get the row (own collections only, never online / albums / other people's lists)
 *  - no-duplicate rule (a row with the same meaning already in the sheet -> not added)
 *  - confirm-dialog texts (count + name) and the extra note per collection type
 *  - red text colour with >= 4.5:1 contrast on the group surface
 */
public final class Nv147HsPure {
    private Nv147HsPure() {}

    public static final String K_LIKED = "liked", K_DL = "downloaded", K_PL = "pl";

    /** Keys whose rows mean "empty this collection" — if one is already in the sheet, "Hapus semua" is not added. */
    public static final String[] SAME_MEANING = {"hs147_row", "pl120_clear", "lm120_clear", "dl_clear_all"};

    /** SQL (one row = playlist is the user's OWN local playlist: editable, not YouTube-account-linked, not auto LP_). */
    public static final String OWN_PL_SQL = "SELECT 1 FROM playlist WHERE id = ? AND isEditable = 1 AND browseId IS NULL AND id NOT LIKE 'LP\\_%' ESCAPE '\\'";

    /**
     * @param kind           Nv120List.L.kind: liked / downloaded / pl / album / online / auto / …
     * @param ownLocalPl     for kind "pl": result of OWN_PL_SQL (true only for a local, editable, non-YouTube playlist)
     * @param existingKeys   string keys of the rows already in this sheet (may be null)
     */
    public static boolean showRow(String kind, String id, boolean ownLocalPl, Collection<String> existingKeys) {
        if (kind == null) return false;
        if (existingKeys != null) for (String k : SAME_MEANING) if (existingKeys.contains(k)) return false;
        if (K_LIKED.equals(kind) || K_DL.equals(kind)) return true;
        if (K_PL.equals(kind)) return id != null && !id.startsWith("LP_") && ownLocalPl && looksOwnId(id);
        return false;   // album, online (YouTube / other people's), auto, shared rows, anything unknown
    }

    /** Local NovarioN/Metrolist playlist ids are "LP" + 8 letters; YouTube ids (PL…, VL…, OLAK…, RD…) are never ours. */
    public static boolean looksOwnId(String id) {
        if (id == null) return false;
        if (id.startsWith("PL") || id.startsWith("VL") || id.startsWith("OLAK") || id.startsWith("RD") || id.startsWith("MPRE")) return false;
        return true;
    }

    /** Display name for the dialog: trimmed, never empty, max 60 chars. */
    public static String name(String n, String fallback) {
        String s = n == null ? "" : n.trim();
        if (s.length() == 0) s = fallback == null ? "" : fallback;
        if (s.length() > 60) s = s.substring(0, 59).trim() + "…";
        return s;
    }

    /** "Semua %1$d lagu di %2$s akan dihapus." (fmtMany) / singular variant (fmtOne, may be null -> fmtMany). */
    public static String body(String fmtMany, String fmtOne, int n, String name) {
        String f = n == 1 && fmtOne != null ? fmtOne : fmtMany;
        return String.format(f, n, name);
    }

    /** Extra note line keys below the body, in order. */
    public static List<String> noteKeys(String kind, boolean ytLinked) {
        List<String> out = new ArrayList<String>();
        if (K_LIKED.equals(kind) && ytLinked) out.add("hs147_yt");
        if (K_DL.equals(kind)) out.add("hs147_dl_n");
        if (K_PL.equals(kind)) out.add("hs147_pl_n");
        return out;
    }

    /** Toast key for the result. */
    public static String doneKey(int n) { return n == 1 ? "hs147_done1" : "hs147_done"; }

    // ------------------------------------------------------------------ colour
    static double rl(int c) {
        double[] v = {((c >> 16) & 255) / 255.0, ((c >> 8) & 255) / 255.0, (c & 255) / 255.0};
        for (int i = 0; i < 3; i++) v[i] = v[i] <= 0.03928 ? v[i] / 12.92 : Math.pow((v[i] + 0.055) / 1.055, 2.4);
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }

    public static double contrast(int a, int b) {
        double x = rl(a), y = rl(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    static int mix(int a, int b, float f) {
        int r = Math.round(((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = Math.round(((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int bl = Math.round((a & 255) * (1 - f) + (b & 255) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    static final int[] RED_DAY = {0xFFD32F2F, 0xFFC62828, 0xFFB3261E, 0xFF9A1C17, 0xFF7F1410};
    static final int[] RED_NIGHT = {0xFFFF6B6B, 0xFFFF8A80, 0xFFFFA49C, 0xFFFFC2BC};

    /** A clearly red text colour readable (>= 4.5:1) on both bg1 and bg2 (lightest / darkest surface under the row). */
    public static int red(int bg1, int bg2) {
        boolean night = rl(bg1 | 0xFF000000) < 0.18;
        int[] c = night ? RED_NIGHT : RED_DAY;
        for (int x : c) if (contrast(x, bg1) >= 4.5 && contrast(x, bg2) >= 4.5) return x;
        // extreme surfaces: move the last red towards black / white until readable
        int base = c[c.length - 1], to = night ? 0xFFFFFFFF : 0xFF000000;
        for (float f = 0.1f; f <= 1.0f; f += 0.1f) { int x = mix(base, to, f); if (contrast(x, bg1) >= 4.5 && contrast(x, bg2) >= 4.5) return x; }
        return to;
    }
}
