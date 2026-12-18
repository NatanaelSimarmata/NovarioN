package com.novarion.app.nv;

/**
 * NovarioN 1.23 r12 worker B (BitChord search shell): pure decisions, no Android
 * classes, so qa163/searchui can test them on a desktop JVM.
 *
 * Surfaces: Jelajahi tab (route search_input, explore mode, no search entry) vs
 * the separate Search menu (same route pushed as its own entry, or the same entry
 * forced by QS/recognition; black). Result route search/{query} is always the
 * Search menu. Sources: YouTube / Perpustakaan (library) / Spotify(Deezer data),
 * mapped onto the existing SearchSource switch (0=ONLINE, 1=LOCAL) + library mode.
 */
public final class Nv163SearchPure {
    private Nv163SearchPure() {}

    public static final int SRC_YOUTUBE = 0;
    public static final int SRC_LIBRARY = 1;
    public static final int SRC_SPOTIFY = 2;

    /** Existing switch index: 0 = ONLINE (YouTube), 1 = LOCAL (Spotify tab, or
     *  real local search while library mode is bound to the entry). */
    public static int sourceFromSwitch(int idx, boolean libraryMode) {
        if (idx == 0) return SRC_YOUTUBE;
        return libraryMode ? SRC_LIBRARY : SRC_SPOTIFY;
    }

    public static int switchIndexFor(int source) {
        return source == SRC_YOUTUBE ? 0 : 1;
    }

    /** Content branch in the search screen: 1 = OnlineSearchScreen (YouTube),
     *  0 = Spotify/local content. Explore always shows discovery (online, empty). */
    public static int contentMode(boolean searchMode, int existingMode) {
        if (!searchMode) return 1;
        return existingMode;
    }

    public static String placeholderKey(int source) {
        if (source == SRC_LIBRARY) return "s163_hint_lib";
        if (source == SRC_SPOTIFY) return "s163_hint_sp";
        return "s163_hint";
    }

    // ------------------------------------------------------------------ mode binding
    public static final int MODE_EXPLORE = 0;
    public static final int MODE_SEARCH = 1;
    public static final int MODE_BIND_SEARCH = 2;

    /**
     * Decide for one search_input entry (identified by its ViewModelStoreOwner).
     * pendingFresh = an arm() (FAB / library / QS / quick tile) is waiting to bind
     * to the next pushed entry; forced = arm may bind even to the Jelajahi entry
     * itself (QS nothing-found / recognition search page while already there).
     * A stale pending arm must never turn the Jelajahi tab entry into search.
     */
    public static int modeDecision(boolean ownerIsBound, boolean ownerIsExplore,
                                   boolean pendingFresh, boolean forced) {
        if (ownerIsBound) return MODE_SEARCH;
        if (pendingFresh && (forced || !ownerIsExplore)) return MODE_BIND_SEARCH;
        return MODE_EXPLORE;
    }

    public static boolean pendingFresh(long armedAt, long now) {
        return armedAt > 0 && now - armedAt >= 0 && now - armedAt < 8000L;
    }

    /** r17: a stale (unbound former-Search) entry must not capture a
     *  non-forced arm while it is exiting/duplicated below the real
     *  Jelajahi entry; a forced QS/recognition arm may reuse it in place. */
    public static int modeDecision(boolean ownerIsBound, boolean ownerIsExplore,
                                   boolean ownerIsStale,
                                   boolean pendingFresh, boolean forced) {
        if (ownerIsBound) return MODE_SEARCH;
        if (pendingFresh && (forced || (!ownerIsExplore && !ownerIsStale))) {
            return MODE_BIND_SEARCH;
        }
        return MODE_EXPLORE;
    }

    // ------------------------------------------------------------------ floating button
    /**
     * Floating search button surfaces: the five main tabs only. Album/artist/
     * playlist screens keep their own shuffle FAB (no overlap, no duplicate),
     * player/editor/YouTube layer/settings subpages/recognition/result get none.
     * searchBoundCurrent = the visible search_input entry is the Search menu.
     */
    public static boolean fabVisible(String route, boolean searchBoundCurrent, boolean sheetOpen) {
        return fabVisible(route, searchBoundCurrent, sheetOpen, false);
    }

    /**
     * r15: authBlocked = a login surface owns the screen even though the nav
     * route underneath is a main tab (welcome/onboarding composes instead of
     * the NavHost, so the route is null; the Google-login gate and the
     * name-entry dialog are Dialogs over MainActivity, so the route still
     * reads "home"). The decor FAB must never show or take taps there.
     */
    public static boolean fabVisible(String route, boolean searchBoundCurrent,
                                     boolean sheetOpen, boolean authBlocked) {
        if (route == null || sheetOpen || authBlocked) return false;
        if ("search_input".equals(route)) return !searchBoundCurrent;
        return "home".equals(route) || "listen_together".equals(route)
                || "library".equals(route) || "you".equals(route);
    }

    /** Any login/name/maintenance surface up, or no account choice made yet
     *  (neither Google-linked nor guest), blocks the FAB. */
    public static boolean fabAuthBlocked(boolean welcomeAttached, boolean loginGateShowing,
                                         boolean nameEntryShowing, boolean onboardingDone,
                                         boolean accountChosen, boolean maintenanceShowing) {
        return welcomeAttached || loginGateShowing || nameEntryShowing
                || !onboardingDone || !accountChosen || maintenanceShowing;
    }

    // ------------------------------------------------------------------ explore content
    /**
     * r15 sticky-search fix: OnlineSearchScreen's LazyColumn registers the
     * history items unconditionally and the discovery item when the query is
     * blank, so Jelajahi (explore mode, query cleared) rendered the recent
     * searches above/over the discovery content after every Search visit.
     * Search-only sections (history, suggestions, song items, parsed-URL)
     * must be empty/false in explore mode; discovery stays.
     */
    public static java.util.List searchOnlyList(java.util.List in, boolean searchMode) {
        if (searchMode) return in;
        return java.util.Collections.emptyList();
    }

    public static boolean searchOnlyFlag(boolean value, boolean searchMode) {
        return value && searchMode;
    }

    // ------------------------------------------------------------------ stale binding (r16)
    /**
     * r16 sticky-search-on-Beranda fix. The bound Search-menu entry was never
     * unbound: tab navigation (navigateToTab: popUpTo(start){saveState} +
     * launchSingleTop + restoreState) SAVES the bound search_input entry into
     * a tab's back stack instead of destroying it, and boundOwner kept
     * pointing at it. Returning to that tab restored the saved stack with the
     * bound entry on top, so the black Search menu (field, source tabs,
     * "Pencarian terbaru", history/suggestions -- searchList passes because
     * current == bound) stuck over Beranda after using Search, while tabs
     * whose saved stacks never contained it (Pengaturan/Obrolan/Perpustakaan)
     * stayed clean. Jelajahi was only clean when the entry had been popped
     * by Back first (r15 filter); a saveState/restoreState round-trip brought
     * the Search menu back there too.
     *
     * Fix: the binding lives only while the Search menu (or a result/detail
     * above it) is the current stack. Tapping any main tab, or settling on a
     * main tab with the bound entry no longer current, unbinds it (remembered
     * as stale). A stale entry restored later renders as Jelajahi (explore:
     * title + discovery, history filtered by searchOnlyList) and, when the
     * tapped tab was not Jelajahi, is popped so the tapped tab (Beranda)
     * renders clean. The forced QS/recognition binding of the Jelajahi entry
     * itself (stale == explore owner) is never popped.
     */
    public static boolean isMainTabRoute(String route) {
        return "home".equals(route) || "search_input".equals(route)
                || "listen_together".equals(route) || "library".equals(route)
                || "you".equals(route);
    }

    /** Poll decision: settled on a main tab while the bound Search entry is
     *  not current (Back to Beranda, tabbed away, explore restored) means
     *  the binding is stale. Result/detail routes above the bound entry
     *  (search/{query}, album/...) are not main tabs, so Back from them
     *  still returns to the intact Search menu with its history. */
    public static boolean clearBindingOnRoute(String route, boolean currentIsBound,
                                              boolean boundExists) {
        return boundExists && !currentIsBound && isMainTabRoute(route);
    }

    public static final int TAB_NONE = 0;
    public static final int TAB_EXPLORE_IN_PLACE = 1;
    public static final int TAB_CLEAR_AND_CHECK = 2;

    /**
     * Bottom-nav / rail tab tap while a Search entry is bound. Tapping
     * Jelajahi from the Search menu itself (route search_input, Jelajahi
     * selected) unbinds in place so the entry recomposes as Jelajahi.
     * Every other tab tap unbinds after the tab transition and then checks
     * whether restoreState put the stale entry back on top.
     */
    public static int tabTapAction(String tappedRoute, boolean boundExists,
                                   boolean currentIsBound) {
        if (!boundExists || !isMainTabRoute(tappedRoute)) return TAB_NONE;
        if ("search_input".equals(tappedRoute) && currentIsBound) {
            return TAB_EXPLORE_IN_PLACE;
        }
        return TAB_CLEAR_AND_CHECK;
    }

    public static final int POP_NONE = 0;
    public static final int POP_STALE = 1;
    public static final int POP_RESULT_AND_STALE = 2;

    /**
     * After unbinding + tab navigation: does restoreState leave the stale
     * Search entry (or a result above it) on top of the tapped tab?
     *  - Tapped Jelajahi: a stale entry rendering as explore IS Jelajahi
     *    (keep, unless the real explore entry sits below it -- then pop the
     *    duplicate); a restored result above it is popped with it.
     *  - Tapped any other tab (Beranda/Perpustakaan/Obrolan/Pengaturan): stale
     *    entry or its result on top is the sticky remnant -- pop it so the
     *    tapped tab renders clean.
     *  - stale == explore owner (forced QS binding of the Jelajahi entry):
     *    never pop; it renders as Jelajahi once unbound.
     */
    public static int popStaleDecision(String tappedRoute, String currentRoute,
                                       boolean currentIsStale, boolean staleInQueue,
                                       boolean staleIsExplore, boolean belowStaleIsExplore) {
        if (!staleInQueue || staleIsExplore) return POP_NONE;
        boolean resultOnTop = currentRoute != null
                && currentRoute.startsWith("search/");
        if ("search_input".equals(tappedRoute)) {
            if (resultOnTop) return POP_RESULT_AND_STALE;
            if (currentIsStale && belowStaleIsExplore) return POP_STALE;
            return POP_NONE;
        }
        if (resultOnTop) return POP_RESULT_AND_STALE;
        if (currentIsStale) return POP_STALE;
        return POP_NONE;
    }

    // ------------------------------------------------------------------ teardown (r17)
    /**
     * r17 ghost-search fix (NOTES-168-searchui.md). Proven from smali:
     * restoreState creates a NEW NavBackStackEntry object (same id), so the
     * r16 identity checks (cur == bound/stale) can never fire for a restored
     * entry, and the delayed (+300 ms tab / +700 ms poll) clear+bump morphed
     * the exiting Search layer during/after the tab fade — the faint ghost
     * over Beranda/Jelajahi in tasks/r16test.mp4. Teardown is therefore
     * synchronous in the tab click, before navigateToTab can saveState the
     * Search entry: pop through it (revealing the retained tab/Jelajahi
     * entry), except the forced QS binding of the Jelajahi entry itself or
     * a stack-bottom entry, which unbind in place. A target no longer in
     * the queue (Back-popped/destroyed) is only unbound, with a same-loop
     * post check for a legacy restored duplicate.
     */
    public static final int TEARDOWN_NONE = 0;
    public static final int TEARDOWN_POP_THROUGH = 1;
    public static final int TEARDOWN_UNBIND_IN_PLACE = 2;
    public static final int TEARDOWN_CLEAR_ONLY = 3;

    public static int teardownAction(String tappedRoute, boolean hasTarget,
                                     boolean targetInQueue, boolean targetIsExplore,
                                     boolean targetHasBelow) {
        if (!hasTarget || !isMainTabRoute(tappedRoute)) return TEARDOWN_NONE;
        if (!targetInQueue) return TEARDOWN_CLEAR_ONLY;
        if (targetIsExplore || !targetHasBelow) return TEARDOWN_UNBIND_IN_PLACE;
        return TEARDOWN_POP_THROUGH;
    }

    /** clearBinding bump: only an unbind-in-place morph (entry still
     *  current) needs VER invalidation. Bumping for a non-current entry
     *  recomposes the exiting layer — the r16 ghost mechanism. */
    public static boolean clearBumpNeeded(boolean capturedIsCurrent) {
        return capturedIsCurrent;
    }

    /** Closing blank: the top entry being torn down renders empty, so the
     *  AnimatedContent exiting layer is invisible from its first frame
     *  even if the fade stalls. Self-heal if it stays current+bound
     *  (pop failed / re-opened): never leave the live Search menu blank. */
    public static boolean closingBlank(boolean entryIsClosing) {
        return entryIsClosing;
    }

    public static boolean closingSelfHeal(boolean closingIsCurrent,
                                          boolean closingIsBound) {
        return closingIsCurrent && closingIsBound;
    }

    public static final int OPEN_PUSH = 0;
    public static final int OPEN_REBIND_STALE = 1;
    public static final int OPEN_FOCUS = 2;

    /** FAB open on a search_input entry: bound menu -> focus; stale
     *  duplicate -> rebind in place (no stack growth); real Jelajahi (or
     *  any other route) -> push the Search menu entry as before. */
    public static int openSearchAction(String route, boolean curIsBound,
                                       boolean curIsStale) {
        if ("search_input".equals(route) && curIsBound) return OPEN_FOCUS;
        if ("search_input".equals(route) && curIsStale) return OPEN_REBIND_STALE;
        return OPEN_PUSH;
    }

    /**
     * Poll backstop for legacy duplicates (saved state from before r17, or
     * any missed path): settled on an unbound search_input entry that sits
     * above another search_input entry (duplicate Jelajahi) or a stale
     * entry above a non-search entry -> pop it, revealing the retained
     * entry. The bound Search menu, the single Jelajahi entry and the
     * forced-explore entry are never popped.
     */
    public static boolean pollPopDuplicate(String route, boolean currentIsBound,
                                           boolean currentIsStale,
                                           boolean currentIsExplore,
                                           String belowRoute, long settledMs) {
        if (settledMs < 700L || currentIsBound || currentIsExplore) return false;
        if (!"search_input".equals(route) || belowRoute == null) return false;
        if ("search_input".equals(belowRoute)) return true;
        return currentIsStale;
    }

    // ------------------------------------------------------------------ recent header
    /** "Pencarian terbaru + Hapus" header above the existing history rows:
     *  only in the Search menu, YouTube source, before typing. */
    public static boolean recentHeaderVisible(boolean searchMode, int source, String query) {
        return searchMode && source == SRC_YOUTUBE && (query == null || query.trim().length() == 0);
    }

    // ------------------------------------------------------------------ top result card
    /** Big Hasil teratas card (Putar + Playlist) only when the top-result
     *  section's first item is a song; artist/album top results keep their
     *  existing row (no dead Putar/Playlist buttons). */
    public static boolean topCard(boolean isTopResultSection, boolean firstItemIsSong) {
        return isTopResultSection && firstItemIsSong;
    }

    /** FAB bottom offset (dp) above the app content's bottom edge: above the
     *  bottom-nav pill and the miniplayer, clear of the miniplayer controls. */
    public static final int FAB_BOTTOM_DP = 156;
    public static final int FAB_SIZE_DP = 56;

    /**
     * Decor bottom margin (px) for the FAB. r13 fix (r12 photo: button missing
     * while a song played): the decor is edge-to-edge, so its bottom edge sits
     * BELOW the app content by the navigation-bar/gesture inset. A flat 156dp
     * decor margin therefore landed the button on top of the miniplayer/nav
     * pill area, where the Compose content covered it. The inset must be added
     * (same pattern as the Nv144Of offline card: navBar + 152dp) so the button
     * really sits FAB_BOTTOM_DP above the content bottom, i.e. above the
     * miniplayer. Negative/unknown insets count as 0.
     */
    public static int fabBottomPx(int basePx, int bottomInsetPx) {
        return basePx + Math.max(0, bottomInsetPx);
    }

    /**
     * r14: which bottom sheets hide the floating search button.
     *
     * Nv112.sheetOpen() (hotspot blocking) counts a sheet as open at
     * progress > 0.02 once it was seen closed. That is wrong for the FAB:
     * the player sheet's progress is
     *   1 - (upperBound - value) / (upperBound - collapsedBound)
     * (BottomSheetKt lambda3, classId 5), so the COLLAPSED miniplayer does
     * not sit at progress 0 in practice -- its value rests above
     * collapsedBound (miniplayer + nav area), giving progress well over
     * 0.02, and it was seen closed at startup (value 0 before layout).
     * sheetOpen() therefore reported "open" whenever the miniplayer was
     * showing, and the FAB stayed GONE on Beranda/Jelajahi/Perpustakaan while a
     * song was present; it only appeared when the miniplayer was dismissed
     * or scroll-hidden (r13 video: FAB appears at 00:31 exactly as the
     * miniplayer slides away, and Nova taps it there).
     *
     * The FAB must hide only for a genuinely expanded sheet (full player /
     * menu sheet), never for the collapsed miniplayer. Threshold 0.25 is
     * far above any collapsed-miniplayer progress and far below expanded
     * (~1). Nested sheets (queue inside the player) never block on their
     * own: they are only visible inside the expanded player, which blocks
     * by itself. Dead sheets (composition disposed) never block.
     */
    public static final float FAB_SHEET_THRESHOLD = 0.25f;

    public static boolean fabSheetBlocks(float[] progress, boolean[] alive, boolean[] nested) {
        return fabSheetBlocks(progress, alive, nested,
                progress == null ? 0 : progress.length);
    }

    /** Count-bounded variant so the poll can reuse scratch arrays without
     *  allocating per tick (perf worker K: 450 ms poll forever, incl.
     *  background, allocating ArrayList + 3 arrays + findViewById/insets
     *  ~2.2x/s while the app already feels heavy). */
    public static boolean fabSheetBlocks(float[] progress, boolean[] alive,
                                         boolean[] nested, int count) {
        if (progress == null) return false;
        int n = Math.min(count, progress.length);
        for (int i = 0; i < n; i++) {
            boolean a = alive == null || i >= alive.length || alive[i];
            boolean ne = nested != null && i < nested.length && nested[i];
            if (a && !ne && progress[i] > FAB_SHEET_THRESHOLD) return true;
        }
        return false;
    }

    /** FAB poll cadence: fast only while the FAB activity is resumed (or
     *  its window has focus, self-healing if a lifecycle callback was
     *  missed); slow heartbeat in background so a missed resume still
     *  recovers within seconds, with no nav/sheet/inset work per tick. */
    public static final long FAB_POLL_FAST_MS = 450L;
    public static final long FAB_POLL_SLOW_MS = 5000L;

    public static long fabPollDelayMs(boolean activityResumed, boolean windowFocused) {
        return (activityResumed || windowFocused) ? FAB_POLL_FAST_MS : FAB_POLL_SLOW_MS;
    }

    public static boolean fabPollActive(boolean activityResumed, boolean windowFocused) {
        return activityResumed || windowFocused;
    }

    // ------------------------------------------------------------------ self-pop fix (r18)
    /**
     * r18 FAB-tap-rejected fix (NOTES-169-searchui.md). Proven: openSearch
     * posts Nv147Rc.focusSearch() at +500 ms; focusSearch invokes the
     * captured bottom-nav click with (Screens.Search, selected=true) to
     * focus the field — the same Lambda50 invoke patch167/168 hooked with
     * tabTap. r17 tabTap ignored `selected`, so the synthetic focus tap
     * ran TEARDOWN_POP_THROUGH on the just-opened Search menu: Search
     * opened, then popped itself ~500 ms later (video detik 30/32),
     * reading as a rejected tap. Penelusuran Lagu/QS bind the Jelajahi
     * entry itself (forced), so they only unbound in place and survived.
     *
     * Fix: synthetic focus invocations are flagged synchronously
     * (focusSearchGuarded); tabTap skips teardown only for that exact
     * synthetic tap. A real Jelajahi tab tap from the menu is unguarded
     * and keeps the r17 synchronous teardown.
     */
    public static boolean tabTapGuarded(boolean syntheticFocus, String tappedRoute,
                                        boolean selected) {
        return syntheticFocus && selected && "search_input".equals(tappedRoute);
    }

    /** Arm binding hygiene: a fresh arm may bind only to the entry that is
     *  current at compose time (or when nav state is unknown, preserving
     *  the old fallback). The exiting Jelajahi/duplicate entry composing
     *  during the push transition must never capture the arm — that left
     *  the pushed entry rendering Jelajahi until the poll popped it,
     *  also reading as a rejected tap. */
    public static int modeDecision(boolean ownerIsBound, boolean ownerIsExplore,
                                   boolean ownerIsStale, boolean ownerIsCurrentOrUnknown,
                                   boolean pendingFresh, boolean forced) {
        if (ownerIsBound) return MODE_SEARCH;
        if (pendingFresh && ownerIsCurrentOrUnknown
                && (forced || (!ownerIsExplore && !ownerIsStale))) {
            return MODE_BIND_SEARCH;
        }
        return MODE_EXPLORE;
    }

    /** exploreOwner is only overwritten by the current entry: an exiting
     *  duplicate composing during a transition must not corrupt the
     *  identity guards (arm guard, verify-after-open, pop decisions). */
    public static boolean exploreOwnerUpdate(boolean ownerIsStale,
                                             boolean ownerIsCurrentOrUnknown) {
        return !ownerIsStale && ownerIsCurrentOrUnknown;
    }

    public static final int OPEN_GATE_BLOCKED = 0;
    public static final int OPEN_GATE_OPEN = 1;
    public static final int OPEN_GATE_FOCUS = 2;

    /** FAB tap gate, self-healing: main tabs open; a tap that lands while
     *  the bound Search menu is already current focuses the field instead
     *  of silently returning (fabVisible is false there by design, since
     *  the poll hides the FAB inside the menu — a racing tap must still
     *  do the obvious thing). Login/Google/name/onboarding/maintenance
     *  (authBlocked) and a genuinely expanded sheet (full player) stay
     *  inert, as do non-main-tab and null routes. */
    public static int openGate(String route, boolean searchBoundCurrent,
                               boolean sheetOpen, boolean authBlocked) {
        if (route == null || sheetOpen || authBlocked) return OPEN_GATE_BLOCKED;
        if ("search_input".equals(route) && searchBoundCurrent) return OPEN_GATE_FOCUS;
        return fabVisible(route, searchBoundCurrent, sheetOpen, authBlocked)
                ? OPEN_GATE_OPEN : OPEN_GATE_BLOCKED;
    }

    /** Double-tap guard: a second FAB tap within 700 ms of a push that
     *  already landed on search_input focuses/verifies instead of pushing
     *  another duplicate entry. Taps on other routes are unaffected. */
    public static boolean doubleTapNoPush(long msSinceLastPush, String route) {
        return "search_input".equals(route)
                && msSinceLastPush >= 0 && msSinceLastPush < 700L;
    }

    /**
     * Verify-after-open: ~350 ms after an accepted FAB tap, if we are on
     * search_input but the current entry is not bound (arm captured by
     * another entry, binding lost), bind the current entry in place so a
     * landed tap always ends in the Search menu. Never rebinds the real
     * Jelajahi entry (Back/tab-away revealed it), never acts after a
     * real tab tap cancelled the generation, never acts off-route or
     * outside the verify window.
     */
    public static boolean verifyRebind(String route, boolean currentIsBound,
                                       boolean currentIsExplore,
                                       boolean generationCurrent,
                                       long msSinceOpen) {
        return generationCurrent && "search_input".equals(route)
                && !currentIsBound && !currentIsExplore
                && msSinceOpen >= 0 && msSinceOpen <= 1500L;
    }

    public static final int CLOSING_KEEP = 0;
    public static final int CLOSING_CLEAR_SILENT = 1;
    public static final int CLOSING_CLEAR_BUMP = 2;

    /**
     * Closing-blank self-heal, broadened (r17 only healed current+bound):
     *  - closing entry still current on a main tab after settling: the
     *    teardown pop failed and screen() would render it empty forever
     *    (blank Jelajahi, FAB visible) -> clear + bump so it renders.
     *  - closing entry no longer in the back queue on a main tab: stale
     *    flag -> clear silently. No bump: a still-fading exiting layer
     *    must never be un-blanked (that was the r16 ghost).
     *  - otherwise (mid-transition, closing still queued/exiting): keep.
     */
    public static int closingClearAction(boolean closingIsCurrent,
                                         boolean closingInQueue,
                                         boolean onMainTab, boolean settled) {
        if (!onMainTab) return CLOSING_KEEP;
        if (closingIsCurrent) return settled ? CLOSING_CLEAR_BUMP : CLOSING_KEEP;
        if (!closingInQueue) return CLOSING_CLEAR_SILENT;
        return CLOSING_KEEP;
    }

    /** Poll route cache: a transient null route (nav not ready / parse
     *  miss) must never be cached by entry identity — it would keep the
     *  FAB hidden on that main-tab entry until the entry changed. */
    public static boolean routeCacheUsable(String cachedRoute) {
        return cachedRoute != null;
    }

    // ------------------------------------------------------------------ glass pill (r19)
    /**
     * r19 glass-pill fix (NOTES-170-searchui.md). Proven from smali:
     * AndroidView(factory, modifier, update) is skippable — it
     * changedInstance()s factory and update and changed()s the modifier,
     * and skipToGroupEnd()s when all three are unchanged. The tabs
     * AndroidView passed a static TABS_UPDATE constant and an equal
     * fillMaxWidth modifier, so after first composition bindTabs() was
     * NEVER called again: tapping Spotify switched the content (the
     * content lambda reads the SearchSource state itself) but the pill,
     * label colours and "Recent searches" header stayed on YouTube
     * (tasks/r18test-search-tabs.jpg). Same defect class: Spotify
     * content bind(Q) (static SP_UPDATE — live typing never re-bound,
     * only submit did) and the top-result card (static TOP_UPDATE +
     * constant Lazy item key — a new top song could show the old card
     * while Play played the new song).
     *
     * Fix: a FRESH update lambda on every recomposition (changedInstance
     * true, so AndroidView executes and its updater invokes update),
     * plus a direct bindTabs() on the live tabs view from selectSource()
     * so the pill slides the moment the tab is tapped, before/without
     * recomposition. The pill is one sliding glass view under the labels.
     */
    public static int clampSource(int source) {
        if (source < SRC_YOUTUBE) return SRC_YOUTUBE;
        if (source > SRC_SPOTIFY) return SRC_SPOTIFY;
        return source;
    }

    /** Pill width / x-offset (px) inside the segmented control's inner
     *  width (segment width minus its horizontal padding). Three equal
     *  segments; the last segment absorbs the rounding remainder. */
    public static int pillWidthPx(int innerWidthPx) {
        return innerWidthPx <= 0 ? 0 : innerWidthPx / 3;
    }

    public static int pillXPx(int source, int innerWidthPx) {
        if (innerWidthPx <= 0) return 0;
        int s = clampSource(source);
        if (s == SRC_SPOTIFY) return innerWidthPx - pillWidthPx(innerWidthPx);
        return s * pillWidthPx(innerWidthPx);
    }

    /** Slide only when the pill was already placed at a different source
     *  and the segment has a real width; first placement, resize and
     *  re-binds of the same source (typing recompositions) snap/stay —
     *  a typing recomposition must never restart the slide. */
    public static boolean pillShouldAnimate(int placedSource, int targetSource,
                                            int innerWidthPx) {
        return placedSource >= 0 && innerWidthPx > 0
                && clampSource(placedSource) != clampSource(targetSource);
    }

    /** sourceSwitch() saw the source change underneath us (restored
     *  SearchSource state, QS-forced arm, Library<->Spotify where the
     *  switch index stays 1): post a direct pill bind + VER bump so the
     *  field placeholder and tabs refresh even if no other state
     *  invalidated their scopes. Stable source = no post, no loop. */
    public static boolean sourceRefreshNeeded(int prevSource, int curSource) {
        return clampSource(prevSource) != clampSource(curSource);
    }

    /** Top-result Lazy item key: per song, so a new top result is a new
     *  item (fresh AndroidView + bindTop) instead of a skipped update
     *  showing the previous song's card. */
    public static String topItemKey(String songId, String title) {
        if (songId != null && songId.length() > 0) return "nv163_top_" + songId;
        return "nv163_top_" + (title == null ? "" : title);
    }
}
