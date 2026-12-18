package com.novarion.app.nv;

import java.util.List;
import java.util.Locale;


final class Nv159AiPure {
    private Nv159AiPure() {}


    static final int T_NONE = 0, T_MUSIC = 1, T_YT = 2, T_MIX = 3;

    static final int YK_NONE = 0, YK_LIKED = 1, YK_WL = 2, YK_HIST = 3, YK_SUBS = 4;

    static final class Dec {
        final int target;
        final int kind;
        final boolean shuffle;
        final String mixName;
        Dec(int target, int kind, boolean shuffle, String mixName) {
            this.target = target; this.kind = kind; this.shuffle = shuffle; this.mixName = mixName;
        }
        public String toString() {
            return "Dec(t=" + target + ",k=" + kind + (shuffle ? ",shuffle" : "")
                    + (mixName != null ? "," + mixName : "") + ")";
        }
    }


    static final String[] YT_LIKED = {"video disukai", "video yang disukai", "liked videos", "liked video",
            "video favorit", "favorit youtube", "youtube favorites", "youtube favourites", "youtube liked",
            "video kesukaan"};
    static final String[] YT_WL = {"tonton nanti", "watch later", "nanti ditonton", "simpan untuk nanti"};
    static final String[] YT_HIST = {"riwayat tontonan", "riwayat youtube", "watch history", "youtube history",
            "histori tontonan", "video terakhir ditonton", "terakhir ditonton"};
    static final String[] YT_SUBS = {"langganan", "subscriptions", "subscription", "channel langganan",
            "saluran langganan", "video langganan", "subs"};


    static final String[][] MIX_ALIAS = {
            {"my mix", null}, {"mix saya", null}, {"mix", null}, {"my mixes", null},
            {"supermix", "supermix"}, {"my supermix", "supermix"}, {"super mix", "supermix"},
            {"discover mix", "discover"}, {"new release mix", "new release"},
            {"rilis baru mix", "new release"},
    };

    static boolean in(String[] a, String s) { for (String x : a) if (x.equals(s)) return true; return false; }


    static String[] strip(String raw, boolean needVerb) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        if (trimmed.endsWith("?") || trimmed.length() > 120) return null;
        String s = Nv158AiPure.norm(Nv143AiCmd.norm(raw));
        if (s.length() == 0) return null;
        if (s.matches("^(apa|apakah|kenapa|mengapa|siapa|bagaimana|gimana|berapa|kapan|dimana|di mana|what|who|why|how|when|where|which|can you|bisakah)\\b.*"))
            return null;
        boolean verb = false;
        for (String v : Nv158AiPure.VERBS) {
            if (s.equals(v)) return null;
            if (s.startsWith(v + " ")) { s = s.substring(v.length()).trim(); verb = true; break; }
        }
        if (needVerb && !verb) {


            boolean shufLead = false;
            for (String w : new String[]{"acak", "shuffle", "random"})
                if (s.startsWith(w + " ")) shufLead = true;
            if (!shufLead) return null;
        }
        boolean shuffle = false;
        for (String w : new String[]{"acak", "shuffle", "shuffled", "random", "secara acak"}) {
            if (s.equals(w)) return null;
            if (s.startsWith(w + " ")) { shuffle = true; s = s.substring(w.length()).trim(); }
            if (s.endsWith(" " + w)) { shuffle = true; s = s.substring(0, s.length() - w.length()).trim(); }
        }

        return new String[]{s, shuffle ? "1" : "0"};
    }


    static Dec matchSpecial(String s, boolean shuffle) {
        String t = Nv158AiPure.stripPossessive(s);
        for (String cand : new String[]{s, t}) {
            if (in(YT_LIKED, cand)) return new Dec(T_YT, YK_LIKED, shuffle, null);
            if (in(YT_WL, cand)) return new Dec(T_YT, YK_WL, shuffle, null);
            if (in(YT_HIST, cand)) return new Dec(T_YT, YK_HIST, shuffle, null);
            if (in(YT_SUBS, cand)) return new Dec(T_YT, YK_SUBS, shuffle, null);
            for (String[] m : MIX_ALIAS) if (m[0].equals(cand)) return new Dec(T_MIX, 0, shuffle, m[1]);
            if (cand.matches("my mix [0-9]+")) return new Dec(T_MIX, 0, shuffle, cand);
        }
        return null;
    }


    static Dec decide(String raw, boolean ytLayer, List<String> playlistNames) {

        String[] st = strip(raw, false);
        if (st != null) {
            Dec d = matchSpecial(st[0], "1".equals(st[1]));
            if (d != null) return d;
        }
        Nv158AiPure.Hit h = Nv158AiPure.parseCommand(raw, playlistNames);
        if (h == null) return null;
        return fromHit(h, ytLayer);
    }


    static Dec decideQuery(String query, boolean ytLayer, List<String> playlistNames) {
        if (query == null) return null;
        String[] st = strip(query, false);
        if (st != null) {
            Dec d = matchSpecial(st[0], "1".equals(st[1]));
            if (d != null) return d;
        }
        Nv158AiPure.Hit h = Nv158AiPure.matchQuery(query, playlistNames);
        if (h == null) return null;
        return fromHit(h, ytLayer);
    }


    static Dec fromHit(Nv158AiPure.Hit h, boolean ytLayer) {
        if (ytLayer && h.kind == Nv158AiPure.K_FAV) return new Dec(T_YT, YK_LIKED, h.shuffle, null);
        if (ytLayer && h.kind == Nv158AiPure.K_HIST) return new Dec(T_YT, YK_HIST, h.shuffle, null);
        return new Dec(T_MUSIC, h.kind, h.shuffle, h.plName);
    }


    static Dec decideKind(String kind, boolean shuffle, boolean ytLayer) {
        if (kind == null) return null;
        String k = kind.trim().toLowerCase(Locale.ROOT);
        if (k.equals("watchlater") || k.equals("watch_later") || k.equals("watch later"))
            return new Dec(T_YT, YK_WL, shuffle, null);
        if (k.equals("subscriptions") || k.equals("subs")) return new Dec(T_YT, YK_SUBS, shuffle, null);
        if (k.equals("youtube_liked") || k.equals("liked_videos")) return new Dec(T_YT, YK_LIKED, shuffle, null);
        if (k.equals("youtube_history") || k.equals("watch_history")) return new Dec(T_YT, YK_HIST, shuffle, null);
        if (k.equals("mymix") || k.equals("my_mix") || k.equals("mix") || k.equals("supermix"))
            return new Dec(T_MIX, 0, shuffle, k.equals("supermix") ? "supermix" : null);
        int mk = musicKindOf(k);
        if (mk == Nv158AiPure.K_NONE) return null;
        return fromHit(new Nv158AiPure.Hit(mk, shuffle, null), ytLayer);
    }


    static int musicKindOf(String k) {
        if (k.equals("favorites") || k.equals("favourites") || k.equals("liked")) return Nv158AiPure.K_FAV;
        if (k.equals("weekly")) return Nv158AiPure.K_WEEK;
        if (k.equals("monthly")) return Nv158AiPure.K_MONTH;
        if (k.equals("top70") || k.equals("top")) return Nv158AiPure.K_TOP;
        if (k.equals("downloads")) return Nv158AiPure.K_DL;
        if (k.equals("local")) return Nv158AiPure.K_LOCAL;
        if (k.equals("history")) return Nv158AiPure.K_HIST;
        if (k.equals("uploaded")) return Nv158AiPure.K_UP;
        if (k.equals("library")) return Nv158AiPure.K_LIB;
        if (k.equals("playlist")) return Nv158AiPure.K_PL_GENERIC;
        return Nv158AiPure.K_NONE;
    }


    static int pickMix(List<String> titles, String fragment) {
        if (titles == null || titles.isEmpty()) return -1;
        if (fragment != null) {
            String f = Nv158AiPure.norm(fragment);
            for (int i = 0; i < titles.size(); i++)
                if (titles.get(i) != null && Nv158AiPure.norm(titles.get(i)).contains(f)) return i;
        }
        for (int i = 0; i < titles.size(); i++) {
            String n = titles.get(i) == null ? "" : Nv158AiPure.norm(titles.get(i));
            if (n.startsWith("my mix")) return i;
        }
        return 0;
    }


    static final int CHIP_MIX = 0, CHIP_FAV = 1, CHIP_TOP = 2, CHIP_STYLE = 3;
    static final int[] CHIPS = {CHIP_MIX, CHIP_FAV, CHIP_TOP, CHIP_STYLE};


    static Dec chipDec(int chip, boolean ytLayer) {
        switch (chip) {
            case CHIP_MIX: return new Dec(T_MIX, 0, false, null);
            case CHIP_FAV: return ytLayer ? new Dec(T_YT, YK_LIKED, false, null)
                                          : new Dec(T_MUSIC, Nv158AiPure.K_FAV, false, null);
            case CHIP_TOP: return new Dec(T_MUSIC, Nv158AiPure.K_TOP, false, null);
            default: return null;
        }
    }


    static int pickStyle(int current, int count, double rand01) {
        if (count <= 1) return 0;
        int cur = current < 0 || current >= count ? -1 : current;
        int span = cur < 0 ? count : count - 1;
        int k = (int) (Math.max(0.0, Math.min(0.999999, rand01)) * span);
        if (cur >= 0 && k >= cur) k++;
        return k;
    }


    static String speechTag(String appLang) {
        if (appLang == null || appLang.trim().length() == 0) return "id-ID";
        String l = appLang.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        if (l.startsWith("id") || l.startsWith("in")) return "id-ID";
        if (l.startsWith("en")) return "en-US";
        if (l.startsWith("fr")) return "fr-FR";
        if (l.startsWith("hu")) return "hu-HU";
        if (l.startsWith("ja")) return "ja-JP";
        if (l.startsWith("zh")) return "zh-TW";
        return "id-ID";
    }


    static int kbPad(int imeBottom, int navBottom, int obscuredBottom, int shortfall) {
        int p = Math.max(0, imeBottom);
        p = Math.max(p, Math.max(0, navBottom));
        p = Math.max(p, Math.max(0, obscuredBottom));
        p = Math.max(p, Math.max(0, shortfall));
        return p;
    }


    static int kbShortfall(int inputBottomOnScreen, int visibleBottom, int currentPad) {
        if (visibleBottom <= 0 || inputBottomOnScreen <= visibleBottom) return 0;
        return currentPad + (inputBottomOnScreen - visibleBottom);
    }


    static int kbHeight(int baseH, int pad, int navBottom, int screenH, int topInset) {
        return Nv158AiPure.kbHeight(baseH, pad, navBottom, screenH, topInset);
    }
}
