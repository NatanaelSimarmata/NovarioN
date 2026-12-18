package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;


public final class Nv255DetailPure {
    private Nv255DetailPure() {}


    public static final class Stats {
        public String subs;
        public String likes;
        public String views;
        public String date;
        public String comments;
        public boolean loaded;
        public boolean ytId;
    }


    public static boolean isYtId(String id) {
        if (id == null || id.length() != 11) return false;
        for (int i = 0; i < 11; i++) {
            char c = id.charAt(i);
            boolean ok = (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-' || c == '_';
            if (!ok) return false;
        }
        return true;
    }


    public static boolean isChannelId(String id) {
        if (id == null || id.length() != 24 || !id.startsWith("UC")) return false;
        for (int i = 2; i < 24; i++) {
            char c = id.charAt(i);
            boolean ok = (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-' || c == '_';
            if (!ok) return false;
        }
        return true;
    }

    public static String clean(String s) {
        if (s == null) return null;
        s = s.trim();
        return s.length() == 0 ? null : s;
    }


    public static List<String[]> rows(Stats s) {
        List<String[]> out = new ArrayList<String[]>();
        if (s == null) s = new Stats();
        String na = !s.ytId ? "dt255_na_local" : (!s.loaded ? "dt255_na_fail" : "dt255_na");
        out.add(row("dt255_subs", s.subs, na));
        out.add(row("dt255_like", s.likes, na));
        out.add(new String[]{"dt255_dislike", null, "dt255_dislike_na"});
        out.add(new String[]{"dt255_share", null, "dt255_share_na"});
        if (clean(s.views) != null) out.add(row("dt255_views", s.views, na));
        if (clean(s.date) != null) out.add(row("dt255_date", s.date, na));
        if (clean(s.comments) != null) out.add(row("dt255_comments", s.comments, na));
        return out;
    }

    private static String[] row(String labelKey, String value, String naKey) {
        String v = clean(value);
        return v != null ? new String[]{labelKey, v, null} : new String[]{labelKey, null, naKey};
    }
}
