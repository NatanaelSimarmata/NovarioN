package com.novarion.app.nv;

/**
 * NovarioN 1.23 r9 (worker pl) — pure logic for the quality+network badge identity/icon fix
 * (r8 item 5 Nt: network icon gone; songs played from search results showed no badge at all).
 * No android.* — tested in qa160/pl.
 *
 * Root cause (r7/r8): the badge read its song identity from Nv152Aq.curId / badgeKind(), which are
 * only maintained by Nv152Aq's player listener. That listener is registered lazily from the resolver
 * hooks, and only on some paths: Nv152Aq.http() returns before ensureListener() on the Medium tier,
 * downloaded songs never reach http() (decided FromDownload before :cond_c), outer() returns before
 * ensureListener() below Ultra, and ensureListener() never re-registered when the player instance
 * changed. So on e.g. mobile data (Medium) or after a downloaded first song, curId stayed null/stale,
 * badgeKind() returned B_NONE and Nv158PlPure.quality() hid the badge for every streamed song —
 * search-result playback included (a fresh queue, no decision entry, nothing to mask it). Downloaded
 * songs still showed a badge (the download branch of quality() precedes the B_NONE check) but, being
 * downloads, without a network icon — exactly the two r8 observations.
 *
 * Fix: identity comes from the player's actual current MediaItem (every queue/source, search too),
 * kind is derived from that id + its decision entry, and a playing item is never B_NONE. The network
 * icon additionally falls back to the metered/unmetered classification (same rule as
 * Nv146AqPure.cellular) when the active network hides its transport (VPN / unknown), instead of
 * vanishing while streaming. Downloads / local / own file still get no icon.
 */
public final class Nv160PlPure {
    private Nv160PlPure() {}

    // mirrors of Nv152Aq.B_* (kept numeric so this class stays pure/testable)
    public static final int B_NONE = -1, B_YT = 0, B_JS = 1, B_LOSSLESS = 2, B_LOCALFILE = 3;
    // mirrors of Nv152AqPure.SRC_*
    public static final int DEC_YT = 0, DEC_JS = 1, DEC_IA = 2, DEC_LOCAL = 3, DEC_GD = 4;   // 1.23 r33+ GD FLAC (Nv152AqPure.SRC_GD)

    /** Song identity for the badge: the player's current item wins; the listener-maintained id is
     *  only a fallback for the brief moment the player has no item. Empty string = no id. */
    public static String pickId(String playerId, String curId) {
        if (playerId != null && playerId.length() > 0) return playerId;
        return curId != null && curId.length() > 0 ? curId : null;
    }

    public static boolean isLocalId(String id) {
        return id != null && (id.startsWith("LOCAL_") || id.startsWith("nvl:"));
    }

    /**
     * Badge kind for the song that is actually playing, from its id and decision entry
     * (hasDec/decSrc/decFailed from Nv152Aq.DEC). A playing item always has a source, so this never
     * returns B_NONE for a real id: no decision yet (search-result first play, Medium tier, resolver
     * not reached yet) is a YouTube stream, which is what the resolver will play. A failed alt-source
     * decision also falls back to YouTube, matching Nv152Aq.badgeKind().
     */
    public static int kindFor(String id, boolean hasDec, int decSrc, boolean decFailed) {
        if (id == null || id.length() == 0) return B_NONE;
        if (isLocalId(id)) return B_LOCALFILE;
        if (hasDec && !decFailed) {
            if (decSrc == DEC_IA || decSrc == DEC_LOCAL || decSrc == DEC_GD) return B_LOSSLESS;
            if (decSrc == DEC_JS) return B_JS;
        }
        return B_YT;
    }

    /**
     * Network icon (Nv158PlPure.NET_*): only while streaming. Wi-Fi/ethernet wins over cellular.
     * When the active network reports no wifi/ethernet/cellular transport (VPN, unknown transport —
     * the r7 honest gap), fall back to the same metered classification the quality tiers use
     * (Nv146AqPure.cellular: metered = cellular side, unmetered = Wi-Fi side) as long as a network
     * is actually present; truly offline (no active network / no capabilities) still shows no icon.
     * src is Nv158PlPure.SRC_*; downloads/local/own-file never get an icon.
     */
    public static int netIcon(int src, boolean wifi, boolean ethernet, boolean cellular,
                              boolean hasNetwork, boolean metered) {
        if (src != Nv158PlPure.SRC_STREAM) return Nv158PlPure.NET_NONE;
        if (wifi || ethernet) return Nv158PlPure.NET_WIFI;
        if (cellular) return Nv158PlPure.NET_CELL;
        if (!hasNetwork) return Nv158PlPure.NET_NONE;
        return metered ? Nv158PlPure.NET_CELL : Nv158PlPure.NET_WIFI;
    }
}
