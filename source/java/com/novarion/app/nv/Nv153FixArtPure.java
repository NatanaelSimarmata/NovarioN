package com.novarion.app.nv;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;


public final class Nv153FixArtPure {
    private Nv153FixArtPure() {}


    public static boolean isChannel(String id) {
        return id != null && id.length() >= 20 && id.startsWith("UC");
    }


    public static boolean isDeviceArtist(String id, boolean isLocalFlag) {
        return isLocalFlag || (id != null && id.startsWith("LOCAL"));
    }


    public static boolean needsRepair(String id, String name, boolean isLocalFlag, boolean podcast) {
        if (id == null || podcast || isChannel(id) || isDeviceArtist(id, isLocalFlag)) return false;
        return norm(name).length() > 0;
    }


    public static String norm(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFKD).replaceAll("\\p{M}+", "");
        n = n.toLowerCase(Locale.ROOT).replace('\u2019', '\'').replace('&', ' ').replaceAll("[\\s\\u00A0]+", " ").trim();
        return n;
    }


    public static int pick(String name, List<String> ids, List<String> titles) {
        String k = norm(name);
        if (k.length() == 0 || ids == null || titles == null) return -1;
        for (int i = 0; i < Math.min(ids.size(), titles.size()); i++) {
            if (isChannel(ids.get(i)) && k.equals(norm(titles.get(i)))) return i;
        }
        return -1;
    }


    public static String bigThumb(String u) {
        if (u == null) return null;
        if (u.matches(".*=w\\d+-h\\d+.*")) return u.replaceFirst("=w\\d+-h\\d+", "=w544-h544");
        if (u.matches(".*=s\\d+.*") && u.contains("googleusercontent")) return u.replaceFirst("=s\\d+", "=s544");
        return u;
    }


    public static boolean negFresh(long savedAt, long now) {
        return savedAt > 0 && now >= savedAt && now - savedAt < 7L * 24 * 3600 * 1000;
    }


    public static boolean runDue(long lastRun, long now) {
        return lastRun <= 0 || now < lastRun || now - lastRun >= 6L * 3600 * 1000;
    }

    public static final int MAX_NET = 24;
}
