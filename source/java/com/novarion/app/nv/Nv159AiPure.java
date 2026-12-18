package com.novarion.app.nv;

import java.util.List;
import java.util.Locale;

/**
 * NovarioN 1.23 r8 worker "ai" (#3 keyboard, #10 YouTube-layer AI, #11 voice language, #12 quick chips)
 * — pure logic, no android.* (VM-tested qa159/ai). Builds on Nv158AiPure (r7 collections).
 *
 * #10: the same words resolve per LAYER. Ambiguous collections (Favorit/liked, Riwayat/history) mean the
 * music collection in the music layer and the YouTube collection (liked videos / watch history) in the
 * YouTube layer. Explicitly-YouTube names (video yang disukai, tonton nanti/watch later, langganan/
 * subscriptions) are YouTube in either layer; explicitly-music names (Teratas 70, Mingguan, My Mix, own
 * playlist, …) stay music in either layer. A matched-but-empty collection is an honest "empty" answer,
 * never a title-search fallback (enforced by the caller, Nv159Ai).
 */
final class Nv159AiPure {
    private Nv159AiPure() {}

    // ================================================================== #10/#12 intent + layer
    static final int T_NONE = 0, T_MUSIC = 1, T_YT = 2, T_MIX = 3;
    // YouTube collection kinds
    static final int YK_NONE = 0, YK_LIKED = 1, YK_WL = 2, YK_HIST = 3, YK_SUBS = 4;

    static final class Dec {
        final int target;      // T_*
        final int kind;        // Nv158AiPure.K_* for T_MUSIC, YK_* for T_YT, 0 for T_MIX
        final boolean shuffle;
        final String mixName;  // T_MIX: preferred mix title fragment ("supermix", "discover", …) or null = My Mix/first
        Dec(int target, int kind, boolean shuffle, String mixName) {
            this.target = target; this.kind = kind; this.shuffle = shuffle; this.mixName = mixName;
        }
        public String toString() {
            return "Dec(t=" + target + ",k=" + kind + (shuffle ? ",shuffle" : "")
                    + (mixName != null ? "," + mixName : "") + ")";
        }
    }

    // exact aliases (normalised like Nv158AiPure.norm) that are unambiguously YouTube collections
    static final String[] YT_LIKED = {"video disukai", "video yang disukai", "liked videos", "liked video",
            "video favorit", "favorit youtube", "youtube favorites", "youtube favourites", "youtube liked",
            "video kesukaan"};
    static final String[] YT_WL = {"tonton nanti", "watch later", "nanti ditonton", "simpan untuk nanti"};
    static final String[] YT_HIST = {"riwayat tontonan", "riwayat youtube", "watch history", "youtube history",
            "histori tontonan", "video terakhir ditonton", "terakhir ditonton"};
    static final String[] YT_SUBS = {"langganan", "subscriptions", "subscription", "channel langganan",
            "saluran langganan", "video langganan", "subs"};

    // My Mix aliases -> preferred title fragment (null = any My Mix, else first mix)
    static final String[][] MIX_ALIAS = {
            {"my mix", null}, {"mix saya", null}, {"mix", null}, {"my mixes", null},
            {"supermix", "supermix"}, {"my supermix", "supermix"}, {"super mix", "supermix"},
            {"discover mix", "discover"}, {"new release mix", "new release"},
            {"rilis baru mix", "new release"},
    };

    static boolean in(String[] a, String s) { for (String x : a) if (x.equals(s)) return true; return false; }

    /** Strips play verb + shuffle words the same way Nv158AiPure does; returns {remainder, shuffle?1:0} or null. */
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
            // bare "favorit" typed in chat is not a command here (r7 behaviour for music too, except
            // shuffle-led "acak favorit"); shuffle stripping below may still make it one.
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
        // "my mix 1" / "my mix 2" … (numbered account mixes) -> fragment "my mix 1"
        return new String[]{s, shuffle ? "1" : "0"};
    }

    /** Explicit-YouTube / My Mix match on an already-stripped remainder; null = neither. */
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

    /**
     * Full command decision for a user utterance in a layer. playlistNames may be null (named-playlist
     * matching then happens in the r7 delegate). Returns null = not a collection command at all
     * (song search / AI decides, exactly as before).
     */
    static Dec decide(String raw, boolean ytLayer, List<String> playlistNames) {
        // exact bare phrases count too, like r7's bare collection aliases ("favorit", "tonton nanti")
        String[] st = strip(raw, false);
        if (st != null) {
            Dec d = matchSpecial(st[0], "1".equals(st[1]));
            if (d != null) return d;
        }
        Nv158AiPure.Hit h = Nv158AiPure.parseCommand(raw, playlistNames);
        if (h == null) return null;
        return fromHit(h, ytLayer);
    }

    /** Same for an AI playSong query / playCollection name (no verb expected). */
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

    /** Ambiguous kinds follow the layer; music-specific kinds stay music even in the YouTube layer. */
    static Dec fromHit(Nv158AiPure.Hit h, boolean ytLayer) {
        if (ytLayer && h.kind == Nv158AiPure.K_FAV) return new Dec(T_YT, YK_LIKED, h.shuffle, null);
        if (ytLayer && h.kind == Nv158AiPure.K_HIST) return new Dec(T_YT, YK_HIST, h.shuffle, null);
        return new Dec(T_MUSIC, h.kind, h.shuffle, h.plName);
    }

    /** playCollection function-call kind string -> decision (null = unknown kind). */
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

    /** Music playCollection kind string -> Nv158AiPure.K_* (mirrors Nv158Ai.kindOf, kept pure for tests). */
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

    /**
     * Which remembered mix to play: exact fragment match first ("my mix 1", "supermix", "discover"),
     * then a "My Mix…" title, then the first mix. -1 = no mixes remembered.
     */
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

    // ================================================================== #12 quick chips
    static final int CHIP_MIX = 0, CHIP_FAV = 1, CHIP_TOP = 2, CHIP_STYLE = 3;
    static final int[] CHIPS = {CHIP_MIX, CHIP_FAV, CHIP_TOP, CHIP_STYLE};

    /** Chip -> collection decision (CHIP_STYLE is not a collection: null, handled as style+ambient). */
    static Dec chipDec(int chip, boolean ytLayer) {
        switch (chip) {
            case CHIP_MIX: return new Dec(T_MIX, 0, false, null);
            case CHIP_FAV: return ytLayer ? new Dec(T_YT, YK_LIKED, false, null)
                                          : new Dec(T_MUSIC, Nv158AiPure.K_FAV, false, null);
            case CHIP_TOP: return new Dec(T_MUSIC, Nv158AiPure.K_TOP, false, null);
            default: return null;
        }
    }

    /**
     * Random sound style, never the current one (so a tap always changes something).
     * count = number of styles (Nv142AiCore.STYLES.length), rand01 in [0,1).
     */
    static int pickStyle(int current, int count, double rand01) {
        if (count <= 1) return 0;
        int cur = current < 0 || current >= count ? -1 : current;
        int span = cur < 0 ? count : count - 1;
        int k = (int) (Math.max(0.0, Math.min(0.999999, rand01)) * span);
        if (cur >= 0 && k >= cur) k++;
        return k;
    }

    // ================================================================== #11 voice language
    /**
     * Speech-recogniser BCP-47 tag following the APP language (NvCtx.lang(): id/en/fr/hu/ja/zh).
     * Unknown/unset -> id-ID (NovarioN's home language; same default as Nv146RcPure.speechTag).
     * The recogniser is then pinned to this ONE language (no detection/switch — see Nv142AiVoice).
     */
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

    // ================================================================== #3 keyboard maths
    /**
     * Bottom padding for the AI sheet. r7 used max(ime, nav) only; on Nova's phone the IME inset
     * under-reports the visible keyboard by the Gboard translate toolbar (~55dp: r7test-7 frames show
     * the chips exactly at the keyboard's top edge and the whole input row behind it), so the input
     * stayed hidden. r8 also takes the obscured height from the visible display frame and a measured
     * shortfall (how far the input row still sits below the visible frame after layout) — whichever
     * is largest wins, so the input ends fully above whatever the keyboard actually covers.
     */
    static int kbPad(int imeBottom, int navBottom, int obscuredBottom, int shortfall) {
        int p = Math.max(0, imeBottom);
        p = Math.max(p, Math.max(0, navBottom));
        p = Math.max(p, Math.max(0, obscuredBottom));
        p = Math.max(p, Math.max(0, shortfall));
        return p;
    }

    /** How much more padding is needed for the input row to sit inside the visible frame (0 = visible). */
    static int kbShortfall(int inputBottomOnScreen, int visibleBottom, int currentPad) {
        if (visibleBottom <= 0 || inputBottomOnScreen <= visibleBottom) return 0;
        return currentPad + (inputBottomOnScreen - visibleBottom);
    }

    /** Sheet height while typing: grow by the keyboard cover so results stay visible, capped below the status bar. */
    static int kbHeight(int baseH, int pad, int navBottom, int screenH, int topInset) {
        return Nv158AiPure.kbHeight(baseH, pad, navBottom, screenH, topInset);
    }
}
