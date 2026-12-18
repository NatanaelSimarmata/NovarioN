package com.novarion.app.nv;

/**
 * 1.23 r3 (vc23, fix build 3) worker "yt", item 3: pure decisions for the YouTube-lobby ⚙ -> MAIN Pengaturan tab hub.
 * (no android.*; tested in qa154/yt)
 *
 * The hub Nova wants is the bottom-nav Pengaturan TAB root = Compose route "you" (Screens$You, YouScreen: Dengar bersama,
 * Volume Suara & Equalizer, account cards, Ubah, Tentang). r2 navigated to route "settings" = the 'Ubah' 8-tile page.
 */
public final class Nv154YtPure {
    private Nv154YtPure() {}

    /** Route of the Pengaturan tab root (Screens$You.route; nav_settings / drawable settings). */
    public static final String HUB = "you";
    /** Route of the 'Ubah' 8-tile page (what r2 opened) — still reachable from the hub's 'Ubah' card. */
    public static final String UBAH = "settings";

    public static final int WAIT = 0, FOUND = 1, POP_TO_HUB = 2, GIVE_UP = 3;

    /**
     * After the tab switch to the hub: what does the top of the NavHost say?
     * @param topRoute   route of the current top entry
     * @param hubInQueue a "you" entry exists in the back stack (e.g. the tab restored its saved stack [you, settings])
     * @param popTried   POP_TO_HUB was already returned once
     */
    public static int detect(String topRoute, boolean hubInQueue, boolean popTried, long elapsedMs, long limitMs) {
        if (HUB.equals(topRoute)) return FOUND;
        if (elapsedMs > limitMs) return GIVE_UP;
        if (hubInQueue && !popTried) return POP_TO_HUB;
        return WAIT;
    }

    public static final int KEEP = 0, RESUME = 1, END = 2;

    /**
     * While the mode is hidden behind the hub.
     * @param hubInQueue our hub entry (setId) is still in the back stack (hub or a page opened from it, e.g. Ubah/Tentang)
     * @param topId      current top entry id
     * @param belowId    entry that was on top when ⚙ was tapped (push fallback: Back lands here)
     * @param rootId     tab-root entry under the hub after the tab switch (tab path: Back lands here)
     */
    public static int afterHidden(boolean hubInQueue, String topId, String belowId, String rootId) {
        if (hubInQueue) return KEEP;
        if (topId == null) return KEEP;                       // NavHost momentarily empty/unknown: never decide on a guess
        if (topId.equals(belowId) || topId.equals(rootId)) return RESUME;
        return END;                                           // another music tab / its restored page was chosen
    }

    /** The tab root must not be the hub itself (then Back would leave the app instead of returning to YouTube). */
    public static String rootFor(String firstEntryId, String hubId) {
        if (firstEntryId == null || firstEntryId.equals(hubId)) return null;
        return firstEntryId;
    }
}
