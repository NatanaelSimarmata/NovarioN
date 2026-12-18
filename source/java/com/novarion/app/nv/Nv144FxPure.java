package com.novarion.app.nv;


public final class Nv144FxPure {
    private Nv144FxPure() {}


    public static final class RecapPlan {
        public boolean oldTile;
        public boolean annualTile;
        public boolean periodLink;
        public int tiles() { return (oldTile ? 1 : 0) + (annualTile ? 1 : 0); }
    }


    public static RecapPlan statsRecap(String annualMode) {
        RecapPlan p = new RecapPlan();
        boolean annual = "season".equals(annualMode) || "preview".equals(annualMode);
        p.annualTile = annual;
        p.periodLink = false;
        p.oldTile = false;
        return p;
    }


    public static boolean inSeason(int month0) { return month0 == 10 || month0 == 11; }


    public static String annualMode(int month0, boolean owner) {
        if (inSeason(month0)) return "season";
        if (owner) return "preview";
        return null;
    }


    public static String diSummaryKey(boolean on, boolean canDraw) {
        if (!on) return "di137_off";
        return canDraw ? "di137_on" : "di137_need";
    }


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


    public static String addedKey(int n) { return n < 0 ? "imp_fail" : n == 0 ? "fx144_already" : "pm119_added"; }
}
