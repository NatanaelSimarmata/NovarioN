package com.novarion.app.nv;

/**
 * NovarioN 1.07 vc44 worker "fix": pure decision logic (no android.*), unit-tested on the VM (qa144/fix).
 */
public final class Nv144FxPure {
    private Nv144FxPure() {}

    /** Recap entries of ONE screen (Perpustakaan › Statistik). Rule "Jangan ada yang double": exactly one Recap tile. */
    public static final class RecapPlan {
        public boolean oldTile;      // Metrolist/NovarioN period Recap card ("recap_entry")
        public boolean annualTile;   // Recap Tahunan card (Nv137Recap.statsItem)
        public boolean periodLink;   // "Recap per periode" row INSIDE the annual card (old Recap stays reachable)
        public int tiles() { return (oldTile ? 1 : 0) + (annualTile ? 1 : 0); }
    }

    /**
     * annualMode = Nv137Recap.mode(): null (no annual entry: outside season and not owner), "season" or "preview".
     * Annual entry visible  -> one merged card (annual + period link); old tile hidden.
     * Annual entry hidden   -> the old period tile as before.
     */
    public static RecapPlan statsRecap(String annualMode) {
        RecapPlan p = new RecapPlan();
        boolean annual = "season".equals(annualMode) || "preview".equals(annualMode);
        p.annualTile = annual;
        p.periodLink = false;   // 208: Recap per periode removed (Nova)
        p.oldTile = false;      // 208: old period tile never shows
        return p;
    }

    /** Season rule of Nv137Recap.inSeason (0-based Calendar month): 1 Nov – 31 Dec. */
    public static boolean inSeason(int month0) { return month0 == 10 || month0 == 11; }

    /** Same as Nv137Recap.mode(), pure. */
    public static String annualMode(int month0, boolean owner) {
        if (inSeason(month0)) return "season";
        if (owner) return "preview";
        return null;
    }

    /** Dynamic Island row summary key (mirrors Nv137Di.summary). */
    public static String diSummaryKey(boolean on, boolean canDraw) {
        if (!on) return "di137_off";
        return canDraw ? "di137_on" : "di137_need";
    }

    /** Import dialog preview text: up to 12 numbered lines, "…" when more. */
    public static String previewList(String[] titles, String[] artists, int max) {
        StringBuilder sb = new StringBuilder();
        int n = titles == null ? 0 : titles.length;
        for (int i = 0; i < n && i < max; i++) {
            sb.append(i + 1).append(". ").append(titles[i] == null ? "" : titles[i]);
            String ar = artists != null && i < artists.length ? artists[i] : null;
            if (ar != null && ar.length() > 0) sb.append(" \u2014 ").append(ar);
            sb.append('\n');
        }
        if (n > max) sb.append("\u2026\n");
        return sb.toString().trim();
    }

    /** Add-to-playlist toast choice: n songs actually added (duplicates skipped). */
    public static String addedKey(int n) { return n < 0 ? "imp_fail" : n == 0 ? "fx144_already" : "pm119_added"; }
}
