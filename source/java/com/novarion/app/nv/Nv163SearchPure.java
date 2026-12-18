package com.novarion.app.nv;


public final class Nv163SearchPure {
    private Nv163SearchPure() {}

    public static final int SRC_YOUTUBE = 0;
    public static final int SRC_LIBRARY = 1;
    public static final int SRC_SPOTIFY = 2;


    public static int sourceFromSwitch(int idx, boolean libraryMode) {
        if (idx == 0) return SRC_YOUTUBE;
        return libraryMode ? SRC_LIBRARY : SRC_SPOTIFY;
    }

    public static int switchIndexFor(int source) {
        return source == SRC_YOUTUBE ? 0 : 1;
    }


    public static int contentMode(boolean searchMode, int existingMode) {
        if (!searchMode) return 1;
        return existingMode;
    }

    public static String placeholderKey(int source) {
        if (source == SRC_LIBRARY) return "s163_hint_lib";
        if (source == SRC_SPOTIFY) return "s163_hint_sp";
        return "s163_hint";
    }


    public static final int MODE_EXPLORE = 0;
    public static final int MODE_SEARCH = 1;
    public static final int MODE_BIND_SEARCH = 2;


    public static int modeDecision(boolean ownerIsBound, boolean ownerIsExplore,
                                   boolean pendingFresh, boolean forced) {
        if (ownerIsBound) return MODE_SEARCH;
        if (pendingFresh && (forced || !ownerIsExplore)) return MODE_BIND_SEARCH;
        return MODE_EXPLORE;
    }

    public static boolean pendingFresh(long armedAt, long now) {
        return armedAt > 0 && now - armedAt >= 0 && now - armedAt < 8000L;
    }


    public static int modeDecision(boolean ownerIsBound, boolean ownerIsExplore,
                                   boolean ownerIsStale,
                                   boolean pendingFresh, boolean forced) {
        if (ownerIsBound) return MODE_SEARCH;
        if (pendingFresh && (forced || (!ownerIsExplore && !ownerIsStale))) {
            return MODE_BIND_SEARCH;
        }
        return MODE_EXPLORE;
    }


    public static boolean fabVisible(String route, boolean searchBoundCurrent, boolean sheetOpen) {
        return fabVisible(route, searchBoundCurrent, sheetOpen, false);
    }


    public static boolean fabVisible(String route, boolean searchBoundCurrent,
                                     boolean sheetOpen, boolean authBlocked) {
        if (route == null || sheetOpen || authBlocked) return false;
        if ("search_input".equals(route)) return !searchBoundCurrent;
        return "home".equals(route) || "listen_together".equals(route)
                || "library".equals(route) || "you".equals(route);
    }


    public static boolean fabAuthBlocked(boolean welcomeAttached, boolean loginGateShowing,
                                         boolean nameEntryShowing, boolean onboardingDone,
                                         boolean accountChosen, boolean maintenanceShowing) {
        return welcomeAttached || loginGateShowing || nameEntryShowing
                || !onboardingDone || !accountChosen || maintenanceShowing;
    }


    public static java.util.List searchOnlyList(java.util.List in, boolean searchMode) {
        if (searchMode) return in;
        return java.util.Collections.emptyList();
    }

    public static boolean searchOnlyFlag(boolean value, boolean searchMode) {
        return value && searchMode;
    }


    public static boolean isMainTabRoute(String route) {
        return "home".equals(route) || "search_input".equals(route)
                || "listen_together".equals(route) || "library".equals(route)
                || "you".equals(route);
    }


    public static boolean clearBindingOnRoute(String route, boolean currentIsBound,
                                              boolean boundExists) {
        return boundExists && !currentIsBound && isMainTabRoute(route);
    }

    public static final int TAB_NONE = 0;
    public static final int TAB_EXPLORE_IN_PLACE = 1;
    public static final int TAB_CLEAR_AND_CHECK = 2;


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


    public static boolean clearBumpNeeded(boolean capturedIsCurrent) {
        return capturedIsCurrent;
    }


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


    public static int openSearchAction(String route, boolean curIsBound,
                                       boolean curIsStale) {
        if ("search_input".equals(route) && curIsBound) return OPEN_FOCUS;
        if ("search_input".equals(route) && curIsStale) return OPEN_REBIND_STALE;
        return OPEN_PUSH;
    }


    public static boolean pollPopDuplicate(String route, boolean currentIsBound,
                                           boolean currentIsStale,
                                           boolean currentIsExplore,
                                           String belowRoute, long settledMs) {
        if (settledMs < 700L || currentIsBound || currentIsExplore) return false;
        if (!"search_input".equals(route) || belowRoute == null) return false;
        if ("search_input".equals(belowRoute)) return true;
        return currentIsStale;
    }


    public static boolean recentHeaderVisible(boolean searchMode, int source, String query) {
        return searchMode && source == SRC_YOUTUBE && (query == null || query.trim().length() == 0);
    }


    public static boolean topCard(boolean isTopResultSection, boolean firstItemIsSong) {
        return isTopResultSection && firstItemIsSong;
    }


    public static final int FAB_BOTTOM_DP = 156;
    public static final int FAB_SIZE_DP = 56;


    public static int fabBottomPx(int basePx, int bottomInsetPx) {
        return basePx + Math.max(0, bottomInsetPx);
    }


    public static final float FAB_SHEET_THRESHOLD = 0.25f;

    public static boolean fabSheetBlocks(float[] progress, boolean[] alive, boolean[] nested) {
        return fabSheetBlocks(progress, alive, nested,
                progress == null ? 0 : progress.length);
    }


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


    public static final long FAB_POLL_FAST_MS = 450L;
    public static final long FAB_POLL_SLOW_MS = 5000L;

    public static long fabPollDelayMs(boolean activityResumed, boolean windowFocused) {
        return (activityResumed || windowFocused) ? FAB_POLL_FAST_MS : FAB_POLL_SLOW_MS;
    }

    public static boolean fabPollActive(boolean activityResumed, boolean windowFocused) {
        return activityResumed || windowFocused;
    }


    public static boolean tabTapGuarded(boolean syntheticFocus, String tappedRoute,
                                        boolean selected) {
        return syntheticFocus && selected && "search_input".equals(tappedRoute);
    }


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


    public static boolean exploreOwnerUpdate(boolean ownerIsStale,
                                             boolean ownerIsCurrentOrUnknown) {
        return !ownerIsStale && ownerIsCurrentOrUnknown;
    }

    public static final int OPEN_GATE_BLOCKED = 0;
    public static final int OPEN_GATE_OPEN = 1;
    public static final int OPEN_GATE_FOCUS = 2;


    public static int openGate(String route, boolean searchBoundCurrent,
                               boolean sheetOpen, boolean authBlocked) {
        if (route == null || sheetOpen || authBlocked) return OPEN_GATE_BLOCKED;
        if ("search_input".equals(route) && searchBoundCurrent) return OPEN_GATE_FOCUS;
        return fabVisible(route, searchBoundCurrent, sheetOpen, authBlocked)
                ? OPEN_GATE_OPEN : OPEN_GATE_BLOCKED;
    }


    public static boolean doubleTapNoPush(long msSinceLastPush, String route) {
        return "search_input".equals(route)
                && msSinceLastPush >= 0 && msSinceLastPush < 700L;
    }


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


    public static int closingClearAction(boolean closingIsCurrent,
                                         boolean closingInQueue,
                                         boolean onMainTab, boolean settled) {
        if (!onMainTab) return CLOSING_KEEP;
        if (closingIsCurrent) return settled ? CLOSING_CLEAR_BUMP : CLOSING_KEEP;
        if (!closingInQueue) return CLOSING_CLEAR_SILENT;
        return CLOSING_KEEP;
    }


    public static boolean routeCacheUsable(String cachedRoute) {
        return cachedRoute != null;
    }


    public static int clampSource(int source) {
        if (source < SRC_YOUTUBE) return SRC_YOUTUBE;
        if (source > SRC_SPOTIFY) return SRC_SPOTIFY;
        return source;
    }


    public static int pillWidthPx(int innerWidthPx) {
        return innerWidthPx <= 0 ? 0 : innerWidthPx / 3;
    }

    public static int pillXPx(int source, int innerWidthPx) {
        if (innerWidthPx <= 0) return 0;
        int s = clampSource(source);
        if (s == SRC_SPOTIFY) return innerWidthPx - pillWidthPx(innerWidthPx);
        return s * pillWidthPx(innerWidthPx);
    }


    public static boolean pillShouldAnimate(int placedSource, int targetSource,
                                            int innerWidthPx) {
        return placedSource >= 0 && innerWidthPx > 0
                && clampSource(placedSource) != clampSource(targetSource);
    }


    public static boolean sourceRefreshNeeded(int prevSource, int curSource) {
        return clampSource(prevSource) != clampSource(curSource);
    }


    public static String topItemKey(String songId, String title) {
        if (songId != null && songId.length() > 0) return "nv163_top_" + songId;
        return "nv163_top_" + (title == null ? "" : title);
    }
}
