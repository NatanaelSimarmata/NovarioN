package com.novarion.app.nv;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.foundation.lazy.LazyListIntervalContent;
import androidx.compose.material3.ColorScheme;
import androidx.compose.material3.ContentColorKt;
import androidx.compose.material3.MaterialThemeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.GapComposer;
import androidx.compose.runtime.MutableState;
import androidx.compose.runtime.ProvidedValue;
import androidx.compose.runtime.Stack;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.Modifier;
import androidx.compose.ui.graphics.Color;
import androidx.compose.ui.text.AnnotatedString;
import androidx.compose.ui.text.input.TextFieldValue;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavHostController;

import com.metrolist.innertube.models.Artist;
import com.metrolist.innertube.models.SongItem;
import com.metrolist.innertube.pages.SearchSummary;
import com.metrolist.innertube.pages.SearchSummaryPage;
import com.metrolist.music.MainActivity;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.models.MediaMetadataKt;
import com.metrolist.music.ui.component.BottomSheetState;
import com.metrolist.music.ui.screens.search.OnlineSearchResultKt;
import com.metrolist.music.ui.screens.search.SearchScreenKt;
import com.metrolist.music.ui.theme.CoverShadeKt;
import com.metrolist.music.viewmodels.OnlineSearchViewModel;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;
import kotlin.jvm.functions.Function3;


public final class Nv163Search {
    private Nv163Search() {}

    static final String TAG = "NovarioN";
    static final Handler MAIN = new Handler(Looper.getMainLooper());

    static {
        Nv105T.p("s163_hint", "Artists, Songs, Lyrics, and More", "Artis, Lagu, Lirik, dan Lainnya",
                "Artistes, titres, paroles et plus", "Előadók, dalok, dalszövegek és más",
                "アーティスト、曲、歌詞など", "藝人、歌曲、歌詞等");
        Nv105T.p("s163_hint_lib", "Search your library", "Cari di perpustakaanmu",
                "Rechercher dans votre bibliothèque", "Keresés a könyvtáradban",
                "ライブラリを検索", "搜尋你的音樂庫");
        Nv105T.p("s163_hint_sp", "Search Spotify", "Cari di Spotify",
                "Rechercher sur Spotify", "Keresés a Spotifyon", "Spotifyで検索", "搜尋 Spotify");
        Nv105T.p("s163_library", "Library", "Perpustakaan", "Bibliothèque", "Könyvtár",
                "ライブラリ", "音樂庫");
        Nv105T.p("s163_recent", "Recent searches", "Pencarian terbaru", "Recherches récentes",
                "Legutóbbi keresések", "最近の検索", "最近搜尋");
        Nv105T.p("s163_clear", "Clear", "Hapus", "Effacer", "Törlés", "消去", "清除");
        Nv105T.p("s163_top", "Top result", "Hasil teratas", "Meilleur résultat",
                "Legjobb találat", "トップの結果", "最佳結果");
        Nv105T.p("s163_play", "Play", "Putar", "Lire", "Lejátszás", "再生", "播放");
        Nv105T.p("s163_search", "Search", "Cari", "Rechercher", "Keresés", "検索", "搜尋");
        Nv105T.p("s163_explore", "Explore", "Jelajahi", "Explorer", "Felfedezés", "探索", "探索");
        Nv105T.p("s298_mic", "Identify a song", "Kenali lagu", "Identifier un titre",
                "Dal felismerése", "曲を認識", "辨識歌曲");
    }

    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return NvUtil.dp(c, v); }


    private static MutableState VER;
    static MutableState ver() {
        if (VER == null) VER = Stack.mutableStateOf$default(Integer.valueOf(0));
        return VER;
    }
    static void bump() {
        try {
            Object v = ver().getValue();
            ver().setValue(Integer.valueOf((v instanceof Integer ? ((Integer) v).intValue() : 0) + 1));
        } catch (Throwable ignored) {}
    }
    static void readVer() { try { ver().getValue(); } catch (Throwable ignored) {} }

    static volatile long armedAt;
    static volatile boolean armedForced;
    static volatile int desiredSource = -1;
    static volatile int currentSource = Nv163SearchPure.SRC_YOUTUBE;
    static volatile WeakReference<Object> boundOwner = new WeakReference<Object>(null);
    static volatile WeakReference<Object> exploreOwner = new WeakReference<Object>(null);


    static volatile WeakReference<Object> staleOwner = new WeakReference<Object>(null);


    static volatile WeakReference<Object> closingOwner = new WeakReference<Object>(null);
    static volatile String queryText = "";
    static volatile Function1 onQueryChange;


    static volatile boolean syntheticFocus;

    static volatile int openGen;
    static volatile long lastPushAt;
    static volatile long closingCurrentSince;


    public static void focusSearchGuarded() {
        syntheticFocus = true;
        try { Nv147Rc.focusSearch(); }
        catch (Throwable ignored) {}
        finally { syntheticFocus = false; }
    }


    public static void arm(int source, boolean forced) {
        desiredSource = source;
        armedForced = forced;
        armedAt = System.currentTimeMillis();
        bump();
    }


    public static boolean isSearchMode() { return boundOwner.get() != null; }

    static Object owner(Composer c) {
        try { return LocalViewModelStoreOwner.getCurrent(c); } catch (Throwable t) { return null; }
    }

    static volatile boolean lastSearchDecision;


    public static boolean isSearch(Composer c) {
        readVer();
        Object o = owner(c);
        if (o == null) return false;
        boolean fresh = Nv163SearchPure.pendingFresh(armedAt, System.currentTimeMillis());


        Object cur = currentEntry();
        boolean currentOrUnknown = cur == null || cur == o;
        int d = Nv163SearchPure.modeDecision(o == boundOwner.get(), o == exploreOwner.get(),
                o == staleOwner.get(), currentOrUnknown, fresh, armedForced);
        if (d == Nv163SearchPure.MODE_BIND_SEARCH) {
            boundOwner = new WeakReference<Object>(o);
            if (o == staleOwner.get()) staleOwner = new WeakReference<Object>(null);
            if (o == closingOwner.get()) closingOwner = new WeakReference<Object>(null);
            armedAt = 0;
            lastSearchDecision = true;
            return true;
        }
        if (d == Nv163SearchPure.MODE_SEARCH) { lastSearchDecision = true; return true; }


        if (Nv163SearchPure.exploreOwnerUpdate(o == staleOwner.get(), currentOrUnknown)) {
            exploreOwner = new WeakReference<Object>(o);
        }
        lastSearchDecision = false;
        return false;
    }


    static boolean currentEntryIsSearch() {
        try {
            NavHostController n = Nv146Rc.nav();
            if (n != null) {
                Object cur = n.impl.getCurrentBackStackEntry$navigation_runtime_release();
                if (cur != null) return cur == boundOwner.get();
            }
        } catch (Throwable ignored) {}
        return lastSearchDecision;
    }

    public static java.util.List searchList(java.util.List in) {
        return Nv163SearchPure.searchOnlyList(in, currentEntryIsSearch());
    }

    public static boolean searchFlag(boolean value) {
        return Nv163SearchPure.searchOnlyFlag(value, currentEntryIsSearch());
    }


    static void clearBinding(Object captured) {
        if (captured == null || boundOwner.get() != captured) return;
        staleOwner = boundOwner;
        boundOwner = new WeakReference<Object>(null);
        lastSearchDecision = false;
        if (Nv163SearchPure.clearBumpNeeded(currentEntry() == captured)) bump();
    }

    static Object currentEntry() {
        try {
            NavHostController n = Nv146Rc.nav();
            if (n != null) return n.impl.getCurrentBackStackEntry$navigation_runtime_release();
        } catch (Throwable ignored) {}
        return null;
    }

    static String entryRoute(Object e) {
        try {
            if (e instanceof NavBackStackEntry) {
                return Nv144OfPure.routeOf(
                        String.valueOf(((NavBackStackEntry) e).destination));
            }
        } catch (Throwable ignored) {}
        return null;
    }


    static boolean isClosing(Composer c) {
        readVer();
        Object closing = closingOwner.get();
        return closing != null && Nv163SearchPure.closingBlank(owner(c) == closing);
    }


    public static void tabTap(final String tappedRoute, boolean selected) {
        try {


            if (Nv163SearchPure.tabTapGuarded(syntheticFocus, tappedRoute, selected)) return;
            if (!Nv163SearchPure.isMainTabRoute(tappedRoute)) return;
            openGen++;
            NavHostController n = Nv146Rc.nav();
            Object bound = boundOwner.get();
            Object target = bound != null ? bound : staleOwner.get();
            if (target == null || n == null) return;
            Object below = null;
            boolean inQueue = false;
            Object prev = null;
            for (Object o : n.impl.backQueue) {
                if (o == target) { inQueue = true; below = prev; }
                prev = o;
            }
            int action = Nv163SearchPure.teardownAction(tappedRoute, true, inQueue,
                    target == exploreOwner.get(), below != null);
            if (action == Nv163SearchPure.TEARDOWN_POP_THROUGH) {
                Object top = currentEntry();
                if (top != null) closingOwner = new WeakReference<Object>(top);
                if (bound != null) clearBinding(bound);


                for (int guard = 0; guard < 16; guard++) {
                    boolean present = false;
                    for (Object o : n.impl.backQueue) if (o == target) present = true;
                    if (!present) break;
                    if (!n.popBackStack()) break;
                }
                if (staleOwner.get() == target) {
                    staleOwner = new WeakReference<Object>(null);
                }
                bump();
            } else if (action == Nv163SearchPure.TEARDOWN_UNBIND_IN_PLACE) {
                if (bound != null) clearBinding(bound);
                else staleOwner = new WeakReference<Object>(null);
            } else if (action == Nv163SearchPure.TEARDOWN_CLEAR_ONLY) {
                if (bound != null) clearBinding(bound);


                MAIN.post(new Runnable() { public void run() {
                    popStaleIfRestored(tappedRoute);
                } });
            }
        } catch (Throwable t) { Log.w(TAG, "163 tabTap", t); }
    }


    static void popStaleIfRestored(String tappedRoute) {
        try {
            Object stale = staleOwner.get();
            NavHostController n = Nv146Rc.nav();
            if (stale == null || n == null) return;
            Object below = null;
            boolean inQueue = false;
            Object prev = null;
            for (Object o : n.impl.backQueue) {
                if (o == stale) { inQueue = true; below = prev; }
                prev = o;
            }
            Object cur = currentEntry();
            int decision = Nv163SearchPure.popStaleDecision(tappedRoute,
                    Nv146Rc.curRoute(n), cur == stale, inQueue,
                    stale == exploreOwner.get(), below != null && below == exploreOwner.get());
            if (decision != Nv163SearchPure.POP_NONE && cur != null) {

                closingOwner = new WeakReference<Object>(cur);
                bump();
            }
            if (decision == Nv163SearchPure.POP_RESULT_AND_STALE) {

                if (cur != stale && inQueue) n.popBackStack();
                cur = currentEntry();
            }
            if (decision != Nv163SearchPure.POP_NONE && cur == stale) {
                n.popBackStack();
                staleOwner = new WeakReference<Object>(null);
            }
        } catch (Throwable t) { Log.w(TAG, "163 popStale", t); }
    }


    static Object stableEntry;
    static long stableSince;

    static void maybeClearStaleBinding(String route, Object cur) {
        try {
            Object bound = boundOwner.get();


            Object closing = closingOwner.get();
            if (closing != null && Nv163SearchPure.closingSelfHeal(
                    cur == closing, bound != null && bound == closing)) {
                closingOwner = new WeakReference<Object>(null);
                closingCurrentSince = 0;
                bump();
            } else if (closing != null) {
                boolean inQueue = false;
                NavHostController cn = Nv146Rc.nav();
                if (cn != null) {
                    for (Object o : cn.impl.backQueue) if (o == closing) inQueue = true;
                } else {
                    inQueue = true;
                }
                long nowMs = System.currentTimeMillis();
                if (cur == closing) {
                    if (closingCurrentSince == 0) closingCurrentSince = nowMs;
                } else {
                    closingCurrentSince = 0;
                }
                boolean settled = closingCurrentSince > 0
                        && nowMs - closingCurrentSince >= 700L;
                int clearAction = Nv163SearchPure.closingClearAction(
                        cur == closing, inQueue,
                        Nv163SearchPure.isMainTabRoute(route), settled);
                if (clearAction == Nv163SearchPure.CLOSING_CLEAR_BUMP) {
                    closingOwner = new WeakReference<Object>(null);
                    closingCurrentSince = 0;
                    bump();
                } else if (clearAction == Nv163SearchPure.CLOSING_CLEAR_SILENT) {
                    closingOwner = new WeakReference<Object>(null);
                    closingCurrentSince = 0;
                }
            }


            boolean clearWanted = bound != null
                    && Nv163SearchPure.clearBindingOnRoute(route,
                            cur != null && cur == bound, true);
            boolean dupWanted = "search_input".equals(route) && cur != null
                    && cur != bound && cur != exploreOwner.get();
            if (!clearWanted && !dupWanted) { stableEntry = null; return; }
            long now = System.currentTimeMillis();
            if (stableEntry != cur) {
                stableEntry = cur;
                stableSince = now;
                return;
            }
            if (now - stableSince < 700) return;
            stableEntry = null;
            if (clearWanted) {
                clearBinding(bound);
                return;
            }


            NavHostController n = Nv146Rc.nav();
            if (n == null) return;
            Object below = null;
            Object prev = null;
            for (Object o : n.impl.backQueue) {
                if (o == cur) below = prev;
                prev = o;
            }
            if (Nv163SearchPure.pollPopDuplicate(route, false,
                    cur == staleOwner.get(), cur == exploreOwner.get(),
                    entryRoute(below), 700L)) {
                closingOwner = new WeakReference<Object>(cur);
                bump();
                if (n.popBackStack() && staleOwner.get() == cur) {
                    staleOwner = new WeakReference<Object>(null);
                }
            }
        } catch (Throwable ignored) {}
    }


    static final int BG = 0xFF000000, ON = 0xFFFFFFFF, ON2 = 0xFFB3B3B3;

    interface Block { void run(Composer c); }

    static void darkWrap(Composer c, final Block block) {
        ProvidedValue[] pv = null;
        try {
            Object v = ((GapComposer) c).consume(MaterialThemeKt._localMaterialTheme);
            pv = new ProvidedValue[]{
                    ContentColorKt.LocalContentColor.defaultProvidedValue$runtime(color(ON)),
                    MaterialThemeKt._localMaterialTheme.defaultProvidedValue$runtime(values(v))
            };
        } catch (Throwable t) { Log.w(TAG, "163 dark values", t); }


        if (pv == null) {
            groupWrap(c, 0x4e631610, block);
            return;
        }
        final ProvidedValue[] fpv = pv;
        groupWrap(c, 0x4e631611, new Block() { public void run(Composer cc) {
            Stack.CompositionLocalProvider(fpv, new Function2() {
                public Object invoke(Object ccc, Object i) {
                    block.run((Composer) ccc);
                    return Unit.INSTANCE;
                }
            }, cc, 0);
        } });
    }


    static void groupWrap(Composer c, int key, Block block) {
        GapComposer g = (GapComposer) c;
        g.startReplaceGroup(key);
        try { block.run(c); } finally { g.end(false); }
    }

    private static Object srcV, outV;
    private static ColorScheme srcS, outS;
    private static java.lang.reflect.Constructor<?> vCtor, cCtor;
    private static java.lang.reflect.Field fCs, fTy, fSh, fMo;
    private static Object onColor;

    static Object color(int argb) throws Exception {
        if (onColor != null) return onColor;
        if (cCtor == null) { cCtor = Color.class.getDeclaredConstructor(long.class); cCtor.setAccessible(true); }
        onColor = cCtor.newInstance(NvTheme.c(argb));
        return onColor;
    }

    static Object values(Object v) throws Exception {
        if (v == null) throw new IllegalStateException("no MaterialTheme");
        if (v == srcV && outV != null) return outV;
        if (vCtor == null) {
            Class<?> k = v.getClass();
            fCs = k.getDeclaredField("colorScheme"); fTy = k.getDeclaredField("typography");
            fSh = k.getDeclaredField("shapes"); fMo = k.getDeclaredField("motionScheme");
            fCs.setAccessible(true); fTy.setAccessible(true); fSh.setAccessible(true); fMo.setAccessible(true);
            vCtor = k.getDeclaredConstructor(fCs.getType(), fTy.getType(), fSh.getType(), fMo.getType());
            vCtor.setAccessible(true);
        }
        Object o = vCtor.newInstance(scheme((ColorScheme) fCs.get(v)), fTy.get(v), fSh.get(v), fMo.get(v));
        srcV = v; outV = o;
        return o;
    }

    static int a(long c) { return NvTheme.argb(c); }
    static long L(int argb) { return NvTheme.c(argb | 0xFF000000); }
    static double lum(int c) { return Nv119Ui.rl(c | 0xFF000000); }
    static double contrast(int x, int y) {
        double l1 = lum(x), l2 = lum(y);
        return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
    }
    static int accent(int c, double min) {
        c |= 0xFF000000;
        for (int i = 0; i < 12 && contrast(c, BG) < min; i++) c = NvBg.mix(c, 0xFFFFFFFF, 0.18f) | 0xFF000000;
        return c;
    }
    static int onOf(int c) { return contrast(0xFF000000, c) >= contrast(0xFFFFFFFF, c) ? 0xFF000000 : 0xFFFFFFFF; }

    static ColorScheme scheme(ColorScheme s) {
        if (s == null) return null;
        if (s == srcS && outS != null) return outS;
        int pr = accent(a(s.primary), 3.0), se = accent(a(s.secondary), 3.0),
            te = accent(a(s.tertiary), 3.0), er = accent(a(s.error), 3.0);
        ColorScheme o = new ColorScheme(
                L(pr), L(onOf(pr)), L(0xFF1C1C1E), L(ON), L(a(s.primary)),
                L(se), L(onOf(se)), L(0xFF1C1C1E), L(ON),
                L(te), L(onOf(te)), L(0xFF1C1C1E), L(ON),
                L(BG), L(ON),
                L(BG), L(ON), L(0xFF1C1C1E), L(ON2),
                L(pr), L(ON), L(BG),
                L(er), L(onOf(er)), L(0xFF2C1A1A), L(ON),
                L(0xFF8E8E93), L(0xFF2C2C2E), s.scrim,
                L(0xFF2C2C2E), L(0xFF000000),
                L(0xFF1C1C1E), L(0xFF2C2C2E), L(0xFF3A3A3C), L(0xFF121212), L(0xFF000000),
                s.primaryFixed, s.primaryFixedDim, s.onPrimaryFixed, s.onPrimaryFixedVariant,
                s.secondaryFixed, s.secondaryFixedDim, s.onSecondaryFixed, s.onSecondaryFixedVariant,
                s.tertiaryFixed, s.tertiaryFixedDim, s.onTertiaryFixed, s.onTertiaryFixedVariant);
        srcS = s; outS = o;
        return o;
    }


    public static void screen(final boolean z, final SavedStateHandle h, Composer c, final int flags) {
        if (isClosing(c)) {

            groupWrap(c, 0x4e631612, new Block() { public void run(Composer cc) {} });
            return;
        }
        if (!isSearch(c)) {
            groupWrap(c, 0x4e631601, new Block() { public void run(Composer cc) { SearchScreenKt.SearchScreen(z, h, cc, flags); } });
            return;
        }
        groupWrap(c, 0x4e631602, new Block() { public void run(Composer cc) {
            darkWrap(cc, new Block() { public void run(Composer ccc) { SearchScreenKt.SearchScreen(z, h, ccc, flags); } });
        } });
    }


    public static void result(final OnlineSearchViewModel vm, final SavedStateHandle h, Composer c, final int flags) {
        if (isClosing(c)) {


            groupWrap(c, 0x4e631613, new Block() { public void run(Composer cc) {} });
            return;
        }
        groupWrap(c, 0x4e631609, new Block() { public void run(Composer cc) {
            darkWrap(cc, new Block() { public void run(Composer ccc) { OnlineSearchResultKt.OnlineSearchResult(vm, h, ccc, flags); } });
        } });
    }


    public static long bg(long orig, Composer c) {
        return isSearch(c) ? NvTheme.c(BG) : orig;
    }


    public static Modifier resultBg(Modifier mod, boolean z, Composer c) {

        return CoverShadeKt.occludingPageBackground(mod, true, c);
    }


    static final Function1 TITLE_FACTORY = new Function1() { public Object invoke(Object o) { return titleView((Context) o); } };
    static final Function1 TITLE_UPDATE = new Function1() { public Object invoke(Object o) { return Unit.INSTANCE; } };

    static View titleView(Context c) {
        try { NvCtx.init(c); } catch (Throwable ignored) {}
        boolean dark = true;
        try { dark = Nv160Set.effDark(NvUtil.dark(c)); } catch (Throwable ignored) {}
        TextView tv = new TextView(c);
        tv.setText(t("s163_explore"));
        tv.setTextSize(24);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(dark ? 0xFFFFFFFF : 0xFF14181F);
        tv.setGravity(Gravity.CENTER_VERTICAL);
        tv.setPadding(dp(c, 4), dp(c, 8), dp(c, 4), dp(c, 8));
        tv.setMinHeight(dp(c, 56));
        return tv;
    }


    public static void field(TextFieldValue value, Function1 onChange, String placeholder,
                             Function0 onSearch, Modifier mod, Function0 f0, Function0 f1,
                             Function0 f2, Composer c, int flags) {
        onQueryChange = onChange;
        queryText = value == null || value.annotatedString == null ? "" : value.annotatedString.text;
        if (!isSearch(c)) {
            if (queryText.trim().length() > 0 && onChange != null) {
                final Function1 oc = onChange;
                MAIN.post(new Runnable() { public void run() {
                    try { oc.invoke(new TextFieldValue(new AnnotatedString("", java.util.Collections.emptyList()), 0L, null)); } catch (Throwable ignored) {}
                } });
            }
            groupWrap(c, 0x4e631603, new Block() { public void run(Composer cc) {
                AndroidView_androidKt.AndroidView(TITLE_FACTORY,
                        SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), TITLE_UPDATE, cc, 0, 0);
            } });
            return;
        }
        final String hint = t(Nv163SearchPure.placeholderKey(currentSource));
        final TextFieldValue fv = value; final Function1 foc = onChange;
        final Function0 fos = onSearch, ff0 = f0, ff1 = f1, ff2 = f2;
        final Modifier fm = mod; final int ffl = flags;
        groupWrap(c, 0x4e631604, new Block() { public void run(Composer cc) {
            SearchScreenKt.SearchField(fv, foc, hint, fos, fm, ff0, ff1, ff2, cc, ffl);
        } });
    }


    static final class TabsState {
        int idx; Function1 onSel; Object owner;
    }
    static final TabsState TABS = new TabsState();

    static final Function1 TABS_FACTORY = new Function1() { public Object invoke(Object o) { return tabsView((Context) o); } };


    static volatile WeakReference<View> liveTabs = new WeakReference<View>(null);
    static ValueAnimator pillAnim;
    static float pillAnimTarget = -1f;

    static void bindLiveTabs() {
        View v = liveTabs.get();
        if (v != null) bindTabs(v);
    }


    public static void sourceSwitch(List list, int idx, Function1 onSel, Modifier mod, Composer c, int flags) {
        if (!isSearch(c)) {
            groupWrap(c, 0x4e631605, new Block() { public void run(Composer cc) {} });
            return;
        }
        TABS.idx = idx; TABS.onSel = onSel; TABS.owner = owner(c);
        int prev = currentSource;
        int cur = Nv163SearchPure.sourceFromSwitch(idx, Nv106Sp.isLib(c));
        currentSource = cur;
        if (desiredSource >= 0 && desiredSource != cur) {
            final int want = desiredSource;
            desiredSource = -1;
            MAIN.post(new Runnable() { public void run() { selectSource(want); } });
        } else if (desiredSource == cur) {
            desiredSource = -1;
        } else if (Nv163SearchPure.sourceRefreshNeeded(prev, cur)) {


            MAIN.post(new Runnable() { public void run() { bindLiveTabs(); bump(); } });
        }
        groupWrap(c, 0x4e631606, new Block() { public void run(Composer cc) {


            AndroidView_androidKt.AndroidView(TABS_FACTORY,
                    SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f),
                    new Function1() { public Object invoke(Object o) { bindTabs((View) o); return Unit.INSTANCE; } },
                    cc, 0, 0);
        } });
    }


    public static int mode(Enum e, Composer c) {
        if (!isSearch(c)) return Nv163SearchPure.contentMode(false, 0);
        return Nv106Sp.mode(e, c);
    }


    public static void content(final String q, final Function0 back, final boolean z,
                               final Object vm, Composer c, final int flags) {
        final boolean lib = Nv106Sp.isLib(c);
        groupWrap(c, lib ? 0x4e631607 : 0x4e631608, new Block() { public void run(Composer cc) {
            Nv106Sp.content(q, back, z, vm, cc, flags);
        } });
    }

    static void selectSource(int source) {
        currentSource = Nv163SearchPure.clampSource(source);
        source = currentSource;


        bindLiveTabs();
        try {
            if (source == Nv163SearchPure.SRC_LIBRARY) {
                Nv106Sp.libPendingAt = 0;
                Nv106Sp.libOwner = new WeakReference<Object>(TABS.owner);
            } else {
                Nv106Sp.libPendingAt = 0;
                Nv106Sp.libOwner = new WeakReference<Object>(null);
            }
            if (TABS.onSel != null) {
                TABS.onSel.invoke(Integer.valueOf(Nv163SearchPure.switchIndexFor(source)));
            }
        } catch (Throwable t) { Log.w(TAG, "163 selectSource", t); }
        bump();
    }

    static GradientDrawable pill(Context c, int color, float r) {
        GradientDrawable g = new Nv225Gd();
        g.setCornerRadius(dp(c, r));
        g.setColor(color);
        return g;
    }

    static View tabsView(Context c) {
        try { NvCtx.init(c); } catch (Throwable ignored) {}
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setTag("nv163tabs");


        final FrameLayout seg = new FrameLayout(c);
        seg.setBackground(pill(c, 0xFF1C1C1E, 22));
        seg.setPadding(dp(c, 4), dp(c, 4), dp(c, 4), dp(c, 4));
        View glass = new View(c);
        GradientDrawable gd = pill(c, 0xFF3A3A3C, 18);
        gd.setStroke(Math.max(1, dp(c, 1)), 0x2EFFFFFF);
        glass.setBackground(gd);
        glass.setTag(Integer.valueOf(-1));
        seg.addView(glass, new FrameLayout.LayoutParams(0, -1));
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String[] labels = {"YouTube", t("s163_library"), "Spotify"};
        for (int i = 0; i < 3; i++) {
            final int src = i;
            TextView tv = new TextView(c);
            tv.setText(labels[i]);
            tv.setTextSize(14);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(dp(c, 6), dp(c, 9), dp(c, 6), dp(c, 9));
            tv.setTag(Integer.valueOf(src));
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { selectSource(src); }
            });
            row.addView(tv, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        seg.addView(row, new FrameLayout.LayoutParams(-1, -2));
        seg.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int b,
                                       int ol, int ot, int orr, int ob) {


                if (r - l != orr - ol) placePill(seg, false);
            }
        });
        root.addView(seg, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(c, 4), dp(c, 18), dp(c, 4), dp(c, 2));
        head.setTag("nv163recent");
        TextView rt = new TextView(c);
        rt.setText(t("s163_recent"));
        rt.setTextColor(ON);
        rt.setTextSize(19);
        rt.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(rt, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView clear = new TextView(c);
        clear.setText(t("s163_clear"));
        clear.setTextColor(ON2);
        clear.setTextSize(14);
        clear.setPadding(dp(c, 10), dp(c, 6), dp(c, 2), dp(c, 6));
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { clearHistory(); }
        });
        head.addView(clear, new LinearLayout.LayoutParams(-2, -2));
        root.addView(head, new LinearLayout.LayoutParams(-1, -2));
        liveTabs = new WeakReference<View>(root);
        bindTabs(root);
        return root;
    }

    static void bindTabs(View root) {
        try {
            if (!(root instanceof LinearLayout)) return;
            LinearLayout r = (LinearLayout) root;
            if (r.getChildCount() < 2) return;
            liveTabs = new WeakReference<View>(root);
            FrameLayout seg = (FrameLayout) r.getChildAt(0);
            LinearLayout row = (LinearLayout) seg.getChildAt(1);
            int cur = Nv163SearchPure.clampSource(currentSource);
            for (int i = 0; i < row.getChildCount(); i++) {
                TextView tv = (TextView) row.getChildAt(i);
                boolean sel = i == cur;
                tv.setTextColor(sel ? ON : ON2);
                tv.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            }
            placePill(seg, true);
            boolean recent = Nv163SearchPure.recentHeaderVisible(true, cur, queryText)
                    && hasHistory(root);
            r.getChildAt(1).setVisibility(recent ? View.VISIBLE : View.GONE);
        } catch (Throwable ignored) {}
    }


    static void placePill(final FrameLayout seg, boolean animate) {
        try {
            if (seg.getChildCount() < 2) return;
            final View glass = seg.getChildAt(0);
            View row = seg.getChildAt(1);
            int inner = seg.getWidth() - seg.getPaddingLeft() - seg.getPaddingRight();
            if (inner <= 0) {
                seg.post(new Runnable() { public void run() { placePill(seg, false); } });
                return;
            }
            int cur = Nv163SearchPure.clampSource(currentSource);
            int placed = glass.getTag() instanceof Integer
                    ? ((Integer) glass.getTag()).intValue() : -1;
            ViewGroup.LayoutParams lp = glass.getLayoutParams();
            int w = cur == Nv163SearchPure.SRC_SPOTIFY
                    ? inner - Nv163SearchPure.pillXPx(cur, inner)
                    : Nv163SearchPure.pillWidthPx(inner);
            int h = row.getHeight() > 0 ? row.getHeight() : -1;
            if (lp.width != w || lp.height != h) {
                lp.width = w; lp.height = h;
                glass.setLayoutParams(lp);
            }
            float target = Nv163SearchPure.pillXPx(cur, inner);
            glass.setTag(Integer.valueOf(cur));
            boolean sliding = pillAnim != null && pillAnim.isRunning()
                    && pillAnimTarget == target;
            if (animate && Nv163SearchPure.pillShouldAnimate(placed, cur, inner)) {
                if (pillAnim != null) pillAnim.cancel();
                pillAnimTarget = target;
                pillAnim = ValueAnimator.ofFloat(glass.getTranslationX(), target);
                pillAnim.setDuration(240);
                pillAnim.setInterpolator(new DecelerateInterpolator());
                pillAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                    public void onAnimationUpdate(ValueAnimator a) {
                        glass.setTranslationX(((Float) a.getAnimatedValue()).floatValue());
                    }
                });
                pillAnim.start();
            } else if (!sliding && glass.getTranslationX() != target) {


                if (pillAnim != null) pillAnim.cancel();
                glass.setTranslationX(target);
            }
        } catch (Throwable ignored) {}
    }

    static volatile Boolean histCache;
    static boolean hasHistory(final View root) {
        Boolean h = histCache;
        if (h != null) return h.booleanValue();
        histCache = Boolean.FALSE;
        NvUtil.NET.execute(new Runnable() { public void run() {
            boolean any = false;
            try {
                java.util.List<String[]> rows = Nv120.q("SELECT COUNT(*) FROM search_history");
                any = !rows.isEmpty() && rows.get(0).length > 0 && !"0".equals(rows.get(0)[0]);
            } catch (Throwable ignored) {}
            histCache = Boolean.valueOf(any);
            if (any) MAIN.post(new Runnable() { public void run() { bindTabs(root); } });
        } });
        return false;
    }

    static void clearHistory() {
        histCache = Boolean.FALSE;
        NvUtil.NET.execute(new Runnable() { public void run() {
            try {
                Activity a = NvCtx.activity();
                if (a instanceof MainActivity) ((MainActivity) a).database.clearSearchHistory();
            } catch (Throwable t) { Log.w(TAG, "163 clearHistory", t); }
            MAIN.post(new Runnable() { public void run() { bump(); } });
        } });
    }


    static volatile SongItem topSong;

    static final Function1 TOP_FACTORY = new Function1() { public Object invoke(Object o) { return topView((Context) o); } };


    public static final ComposableLambdaImpl TOP = new ComposableLambdaImpl(true, 0x4e631630, new Function3() {
        public Object invoke(Object scope, Object composer, Object flags) {
            AndroidView_androidKt.AndroidView(TOP_FACTORY,
                    SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f),
                    new Function1() { public Object invoke(Object o) { bindTop((View) o); return Unit.INSTANCE; } },
                    (Composer) composer, 0, 0);
            return Unit.INSTANCE;
        }
    });


    public static SearchSummaryPage topPage(SearchSummaryPage page, LazyListIntervalContent scope) {
        try {
            if (page == null || page.summaries == null || scope == null) return page;
            for (Object o : page.summaries) {
                if (!(o instanceof SearchSummary)) continue;
                SearchSummary s = (SearchSummary) o;
                if (!s.isTopResult || s.items == null || s.items.isEmpty()) continue;
                Object first = s.items.get(0);
                if (!Nv163SearchPure.topCard(true, first instanceof SongItem)) return page;
                topSong = (SongItem) first;
                scope.item(Nv163SearchPure.topItemKey(topSong.id, topSong.title),
                        "nv163_top", TOP);
                List<SearchSummary> out = new ArrayList<SearchSummary>();
                for (Object o2 : page.summaries) {
                    SearchSummary s2 = (SearchSummary) o2;
                    if (s2 == s) {
                        List rest = new ArrayList(s2.items);
                        rest.remove(0);
                        if (!rest.isEmpty()) out.add(SearchSummary.copy$default(s2, rest));
                    } else {
                        out.add(s2);
                    }
                }
                return new SearchSummaryPage(out);
            }
        } catch (Throwable t) { Log.w(TAG, "163 topPage", t); }
        return page;
    }

    static String artistsOf(SongItem s) {
        StringBuilder b = new StringBuilder();
        if (s.artists != null) {
            for (Object o : s.artists) {
                if (o instanceof Artist) {
                    if (b.length() > 0) b.append(", ");
                    b.append(((Artist) o).name);
                }
            }
        }
        return b.toString();
    }

    static View topView(Context c) {
        try { NvCtx.init(c); } catch (Throwable ignored) {}
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(c, 20), dp(c, 14), dp(c, 20), dp(c, 6));
        root.setTag("nv163top");
        TextView lab = new TextView(c);
        lab.setText(t("s163_top"));
        lab.setTextColor(ON2);
        lab.setTextSize(13);
        root.addView(lab);
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(c, 8), 0, 0);
        ImageView cover = new ImageView(c);
        cover.setTag("cover");
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        row.addView(cover, new LinearLayout.LayoutParams(dp(c, 76), dp(c, 76)));
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(c);
        title.setTag("title");
        title.setTextColor(ON);
        title.setTextSize(21);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        TextView artist = new TextView(c);
        artist.setTag("artist");
        artist.setTextColor(ON2);
        artist.setTextSize(15);
        artist.setSingleLine(true);
        artist.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(title);
        col.addView(artist);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1f);
        cl.leftMargin = dp(c, 16);
        row.addView(col, cl);
        TextView menu = new TextView(c);
        menu.setText("\u22ee");
        menu.setTextColor(ON);
        menu.setTextSize(22);
        menu.setGravity(Gravity.CENTER);
        menu.setPadding(dp(c, 10), dp(c, 10), dp(c, 2), dp(c, 10));
        menu.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                SongItem s = topSong;
                if (s != null) Nv120Song.openYt(s, null);
            }
        });
        row.addView(menu, new LinearLayout.LayoutParams(-2, -2));
        root.addView(row);
        LinearLayout btns = new LinearLayout(c);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setPadding(0, dp(c, 14), 0, dp(c, 8));
        TextView play = new TextView(c);
        play.setText("\u25b6  " + t("s163_play"));
        play.setTextColor(0xFF000000);
        play.setTextSize(15);
        play.setTypeface(Typeface.DEFAULT_BOLD);
        play.setGravity(Gravity.CENTER);
        play.setBackground(pill(c, ON, 22));
        play.setPadding(dp(c, 22), dp(c, 11), dp(c, 22), dp(c, 11));
        play.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { playTop(); }
        });
        btns.addView(play, new LinearLayout.LayoutParams(-2, -2));
        TextView pl = new TextView(c);
        pl.setText("\u2630  Playlist");
        pl.setTextColor(ON);
        pl.setTextSize(15);
        pl.setGravity(Gravity.CENTER);
        pl.setBackground(pill(c, 0xFF1C1C1E, 22));
        pl.setPadding(dp(c, 22), dp(c, 11), dp(c, 22), dp(c, 11));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2);
        plp.leftMargin = dp(c, 10);
        pl.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { playlistTop(); }
        });
        btns.addView(pl, plp);
        root.addView(btns);
        root.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { playTop(); }
        });
        bindTop(root);
        return root;
    }

    static void bindTop(View root) {
        try {
            SongItem s = topSong;
            if (s == null || !(root instanceof LinearLayout)) return;
            LinearLayout r = (LinearLayout) root;
            LinearLayout row = (LinearLayout) r.getChildAt(1);
            ImageView cover = (ImageView) row.getChildAt(0);
            LinearLayout col = (LinearLayout) row.getChildAt(1);
            ((TextView) col.getChildAt(0)).setText(s.title);
            ((TextView) col.getChildAt(1)).setText(artistsOf(s));
            if (s.thumbnail != null) NvUtil.image(cover, s.thumbnail, dp(root.getContext(), 76));
        } catch (Throwable ignored) {}
    }

    static MediaMetadata topMd() {
        SongItem s = topSong;
        return s == null ? null : MediaMetadataKt.toMediaMetadata(s);
    }

    static void playTop() {
        try {
            MediaMetadata md = topMd();
            if (md == null) return;
            ArrayList<MediaMetadata> l = new ArrayList<MediaMetadata>();
            l.add(md);
            Nv120.playAll(md.title, l, 0, false);
        } catch (Throwable t) { Log.w(TAG, "163 playTop", t); }
    }

    static void playlistTop() {
        try {
            MediaMetadata md = topMd();
            Activity a = NvCtx.activity();
            if (md != null && a != null) Nv119Menu.addToPlaylist(a, md);
        } catch (Throwable t) { Log.w(TAG, "163 playlistTop", t); }
    }


    static volatile WeakReference<Activity> fabAct = new WeakReference<Activity>(null);
    static volatile View fabView;
    static volatile View micView;
    static volatile boolean polling;


    static volatile boolean fabResumed;
    static volatile boolean lifecycleRegistered;


    public static void install(final Activity a) {
        if (a == null) return;
        fabAct = new WeakReference<Activity>(a);
        registerLifecycle(a);
        MAIN.postDelayed(new Runnable() { public void run() { attachFab(a); } }, 600);
        if (!polling) {
            polling = true;
            MAIN.postDelayed(POLL, 900);
        }
    }

    static void registerLifecycle(Activity a) {
        if (lifecycleRegistered) return;
        try {
            android.app.Application app = a.getApplication();
            if (app == null) return;
            lifecycleRegistered = true;
            app.registerActivityLifecycleCallbacks(
                    new android.app.Application.ActivityLifecycleCallbacks() {
                public void onActivityCreated(Activity act, android.os.Bundle b) {}
                public void onActivityStarted(Activity act) {}
                public void onActivityResumed(Activity act) {
                    if (act == fabAct.get()) {
                        fabResumed = true;
                        insetCacheValid = false;


                        MAIN.removeCallbacks(POLL);
                        MAIN.post(POLL);
                    }
                }
                public void onActivityPaused(Activity act) {
                    if (act == fabAct.get()) fabResumed = false;
                }
                public void onActivityStopped(Activity act) {
                    if (act == fabAct.get()) fabResumed = false;
                }
                public void onActivitySaveInstanceState(Activity act, android.os.Bundle b) {}
                public void onActivityDestroyed(Activity act) {
                    if (act == fabAct.get()) fabResumed = false;
                }
            });
        } catch (Throwable ignored) { lifecycleRegistered = false; }
    }

    static boolean fabWindowFocused() {
        try {
            Activity a = fabAct.get();
            return a != null && !a.isFinishing() && a.getWindow() != null
                    && a.getWindow().getDecorView().hasWindowFocus();
        } catch (Throwable ignored) { return false; }
    }

    static final Runnable POLL = new Runnable() {
        public void run() {
            boolean resumed = fabResumed;


            boolean focused = !resumed && fabWindowFocused();
            if (Nv163SearchPure.fabPollActive(resumed, focused)) {
                try { updateFab(); } catch (Throwable ignored) {}
            }
            MAIN.postDelayed(POLL, Nv163SearchPure.fabPollDelayMs(resumed, focused));
        }
    };

    static void attachFab(Activity a) {
        try {
            if (a.isFinishing() || a.getWindow() == null) return;
            ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
            if (fabView != null && fabView.getParent() == decor) { attachMic(a, decor); return; }
            if (fabView != null && fabView.getParent() instanceof ViewGroup) {


                ((ViewGroup) fabView.getParent()).removeView(fabView);
                fabView = null;
            }
            if (micView != null && micView.getParent() instanceof ViewGroup
                    && micView.getParent() != decor) {
                ((ViewGroup) micView.getParent()).removeView(micView);
                micView = null;
            }
            FabView fab = new FabView(a);


            fab.setVisibility(View.GONE);
            fab.setClickable(false);
            fab.setContentDescription(t("s163_search"));
            fab.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {


                    if (!Nv274.quick(a)) openSearch();
                }
            });
            int sz = dp(a, Nv163SearchPure.FAB_SIZE_DP);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(sz, sz,
                    Gravity.BOTTOM | Gravity.END);
            lp.rightMargin = dp(a, 16);


            lp.bottomMargin = Nv163SearchPure.fabBottomPx(
                    dp(a, Nv163SearchPure.FAB_BOTTOM_DP), bottomInsetPx(a));
            decor.addView(fab, lp);
            fabView = fab;
            attachMic(a, decor);
            updateFab();
        } catch (Throwable t) { Log.w(TAG, "163 attachFab", t); }
    }


    static void attachMic(final Activity a, ViewGroup decor) {
        try {
            if (micView != null && micView.getParent() == decor) return;
            if (micView != null && micView.getParent() instanceof ViewGroup) {
                ((ViewGroup) micView.getParent()).removeView(micView);
                micView = null;
            }
            FabView mic = new FabView(a, true);
            mic.setVisibility(View.GONE);
            mic.setClickable(false);
            mic.setContentDescription(t("s298_mic"));
            mic.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { openRecognition(); }
            });
            int sz = dp(a, 48);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(sz, sz,
                    Gravity.BOTTOM | Gravity.END);
            lp.rightMargin = dp(a, 20);
            lp.bottomMargin = micBottomPx(a);
            decor.addView(mic, lp);
            micView = mic;
        } catch (Throwable t) { Log.w(TAG, "298 attachMic", t); }
    }

    static int micBottomPx(Activity a) {
        return Nv163SearchPure.fabBottomPx(dp(a, Nv163SearchPure.FAB_BOTTOM_DP), bottomInsetPx(a))
                + dp(a, Nv163SearchPure.FAB_SIZE_DP + 12);
    }


    public static void openRecognition() {
        try {
            Activity a = fabAct.get();
            if (a == null) return;
            NavHostController n = Nv146Rc.nav();
            String route = n == null ? null : Nv146Rc.curRoute(n);

            if (Nv163SearchPure.openGate(route, false, fabSheetBlocks(), fabAuthBlocked(a))
                    == Nv163SearchPure.OPEN_GATE_BLOCKED) return;
            if (n != null) NavHostController.navigate$default(n, "recognition?autoStart=true", null, 6);
            else Nv110Lib.go("recognition?autoStart=true");
        } catch (Throwable t) { Log.w(TAG, "298 openRecognition", t); }
    }


    static volatile boolean insetCacheValid;
    static WeakReference<View> insetDecor = new WeakReference<View>(null);
    static int insetCachePx, insetCacheW = -1, insetCacheH = -1;

    static int bottomInsetPx(Activity a) {
        View decor = null;
        try { decor = a.getWindow() == null ? null : a.getWindow().getDecorView(); }
        catch (Throwable ignored) {}
        if (insetCacheValid && decor != null && decor == insetDecor.get()
                && decor.getWidth() == insetCacheW && decor.getHeight() == insetCacheH
                && insetCacheW > 0) {
            return insetCachePx;
        }
        int px = computeBottomInsetPx(a, decor);


        if (decor != null && decor.getWidth() > 0 && decor.getRootWindowInsets() != null) {
            insetDecor = new WeakReference<View>(decor);
            insetCacheW = decor.getWidth();
            insetCacheH = decor.getHeight();
            insetCachePx = px;
            insetCacheValid = true;
        }
        return px;
    }

    static int computeBottomInsetPx(Activity a, View decor) {
        try {
            android.view.WindowInsets wi = decor == null ? null : decor.getRootWindowInsets();
            if (wi != null) {
                if (android.os.Build.VERSION.SDK_INT >= 30) {
                    return wi.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom;
                }
                return wi.getSystemWindowInsetBottom();
            }
        } catch (Throwable ignored) {}
        try {
            int id = a.getResources().getIdentifier("navigation_bar_height", "dimen", "android");
            if (id > 0) return a.getResources().getDimensionPixelSize(id);
        } catch (Throwable ignored) {}
        return 0;
    }


    static float[] sheetPr = new float[8];
    static boolean[] sheetAlive = new boolean[8], sheetNested = new boolean[8];


    public static boolean fabSheetBlocks() {
        try {
            int n = 0;
            for (WeakReference<Object> w : Nv112.SHEETS) {
                Object o = w.get();
                if (!(o instanceof BottomSheetState)) continue;
                if (n == sheetPr.length) {
                    int cap = n * 2;
                    sheetPr = java.util.Arrays.copyOf(sheetPr, cap);
                    sheetAlive = java.util.Arrays.copyOf(sheetAlive, cap);
                    sheetNested = java.util.Arrays.copyOf(sheetNested, cap);
                }
                BottomSheetState b = (BottomSheetState) o;
                sheetAlive[n] = Nv143LbSheets.alive(b.coroutineScope);
                sheetPr[n] = sheetAlive[n] ? b.getProgress() : 0f;
                sheetNested[n] = Nv112.NESTED.containsKey(b);
                n++;
            }
            return Nv163SearchPure.fabSheetBlocks(sheetPr, sheetAlive, sheetNested, n);
        } catch (Throwable ignored) {}
        return false;
    }


    static boolean fabAuthBlocked(Activity a) {
        boolean welcome = false, gate = false, name = false, maint = false;
        boolean onboardingDone = true, accountChosen = true;
        try {
            Nv105Welcome.Root w = Nv116.WEL.get();
            welcome = w != null && w.isAttachedToWindow();
        } catch (Throwable ignored) {}
        try { gate = Nv116.gateDlg != null && Nv116.gateDlg.isShowing(); }
        catch (Throwable ignored) {}
        try { name = NvName.isShowing(); } catch (Throwable ignored) {}
        try { onboardingDone = Boolean.TRUE.equals(NvPrefs.bool(a, "onboarding_done")); }
        catch (Throwable ignored) {}
        try { accountChosen = Nv116.loggedIn() || Nv137Guest.chosen(); }
        catch (Throwable ignored) {}
        try {


            java.lang.reflect.Field f = gateMaintField;
            if (f == null) {
                f = Class.forName("com.novarion.app.nv.NvGate").getDeclaredField("maint");
                f.setAccessible(true);
                gateMaintField = f;
            }
            Object d = f.get(null);
            maint = d instanceof android.app.Dialog && ((android.app.Dialog) d).isShowing();
        } catch (Throwable ignored) {}
        return Nv163SearchPure.fabAuthBlocked(welcome, gate, name,
                onboardingDone, accountChosen, maint);
    }

    static volatile java.lang.reflect.Field gateMaintField;
    static WeakReference<Object> routeEntry = new WeakReference<Object>(null);
    static volatile String routeCache;
    static WeakReference<View> contentChild = new WeakReference<View>(null);

    static void updateFab() {
        Activity a = fabAct.get();
        View fab = fabView;
        if (a == null) return;
        if (fab == null || fab.getParent() == null
                || (a.getWindow() != null && fab.getParent() != a.getWindow().getDecorView())) {
            attachFab(a);
            fab = fabView;
            if (fab == null) return;
        }
        String route = null;
        boolean boundCurrent = false;
        Object curEntry = null;
        try {
            NavHostController n = Nv146Rc.nav();
            if (n != null) {
                Object cur = n.impl.getCurrentBackStackEntry$navigation_runtime_release();
                curEntry = cur;
                boundCurrent = cur != null && cur == boundOwner.get();


                if (cur != null && cur == routeEntry.get()
                        && Nv163SearchPure.routeCacheUsable(routeCache)) {
                    route = routeCache;
                } else {
                    route = Nv146Rc.curRoute(n);


                    if (Nv163SearchPure.routeCacheUsable(route)) {
                        routeEntry = new WeakReference<Object>(cur);
                        routeCache = route;
                    }
                }
            }
        } catch (Throwable ignored) {}


        maybeClearStaleBinding(route, curEntry);


        boolean vis = !a.isFinishing()
                && Nv163SearchPure.fabVisible(route, boundCurrent,
                        fabSheetBlocks(), fabAuthBlocked(a));

        try {
            View mic = micView;
            if (mic != null && mic.getParent() == fab.getParent()) {
                int wantVis = vis ? View.VISIBLE : View.GONE;
                if (mic.getVisibility() != wantVis) mic.setVisibility(wantVis);
                mic.setClickable(vis);
                ViewGroup.LayoutParams mlp = mic.getLayoutParams();
                if (vis && mlp instanceof FrameLayout.LayoutParams) {
                    int wantB = micBottomPx(a);
                    if (((FrameLayout.LayoutParams) mlp).bottomMargin != wantB) {
                        ((FrameLayout.LayoutParams) mlp).bottomMargin = wantB;
                        mic.setLayoutParams(mlp);
                    }
                    mic.bringToFront();
                }
            }
        } catch (Throwable ignored) {}
        if (vis && fab.getVisibility() != View.VISIBLE) {
            fab.setAlpha(1f);
            fab.setVisibility(View.VISIBLE);
            fab.invalidate();
        } else if (!vis && fab.getVisibility() != View.GONE) {
            fab.setVisibility(View.GONE);
        }
        fab.setClickable(vis);
        if (!vis) return;
        {


            try {
                ViewGroup parent = (ViewGroup) fab.getParent();
                if (parent != null) {
                    int fabIdx = parent.indexOfChild(fab);
                    int contentIdx = -1;


                    View cached = contentChild.get();
                    if (cached != null && cached.getParent() == parent) {
                        contentIdx = parent.indexOfChild(cached);
                    } else {
                        View content = a.findViewById(android.R.id.content);
                        for (View v = content; v != null && v.getParent() instanceof ViewGroup;
                             v = (View) v.getParent()) {
                            if (v.getParent() == parent) {
                                contentIdx = parent.indexOfChild(v);
                                contentChild = new WeakReference<View>(v);
                                break;
                            }
                        }
                    }
                    if (fabIdx >= 0 && (contentIdx < 0
                            ? fabIdx != parent.getChildCount() - 1
                            : fabIdx <= contentIdx)) {
                        fab.bringToFront();
                    }
                }
                ViewGroup.LayoutParams lp = fab.getLayoutParams();
                if (lp instanceof FrameLayout.LayoutParams) {
                    int want = Nv163SearchPure.fabBottomPx(
                            dp(a, Nv163SearchPure.FAB_BOTTOM_DP), bottomInsetPx(a));
                    if (((FrameLayout.LayoutParams) lp).bottomMargin != want) {
                        ((FrameLayout.LayoutParams) lp).bottomMargin = want;
                        fab.setLayoutParams(lp);
                    }
                }
            } catch (Throwable ignored) {}
        }
    }


    public static void openSearch() {
        try {
            NavHostController n = Nv146Rc.nav();
            String route = n == null ? null : Nv146Rc.curRoute(n);
            Object cur = n == null ? null
                    : n.impl.getCurrentBackStackEntry$navigation_runtime_release();


            Activity a = fabAct.get();
            if (a == null) return;
            int gate = Nv163SearchPure.openGate(route,
                    cur != null && cur == boundOwner.get(),
                    fabSheetBlocks(), fabAuthBlocked(a));
            if (gate == Nv163SearchPure.OPEN_GATE_BLOCKED) return;
            if (gate == Nv163SearchPure.OPEN_GATE_FOCUS) {
                focusSearchGuarded();
                return;
            }


            closingOwner = new WeakReference<Object>(null);
            closingCurrentSince = 0;
            final int gen = ++openGen;
            final long openedAt = System.currentTimeMillis();
            int openAction = Nv163SearchPure.openSearchAction(route,
                    cur != null && cur == boundOwner.get(),
                    cur != null && cur == staleOwner.get());
            if (openAction == Nv163SearchPure.OPEN_REBIND_STALE) {


                boundOwner = new WeakReference<Object>(cur);
                staleOwner = new WeakReference<Object>(null);
                desiredSource = Nv163SearchPure.SRC_YOUTUBE;
                lastSearchDecision = true;
                bump();
                scheduleVerifyAndFocus(gen, openedAt);
                return;
            }
            if (Nv163SearchPure.doubleTapNoPush(openedAt - lastPushAt, route)) {


                scheduleVerifyAndFocus(gen, openedAt);
                return;
            }
            arm(Nv163SearchPure.SRC_YOUTUBE, false);
            if (n != null) NavHostController.navigate$default(n, "search_input", null, 6);
            else Nv110Lib.go("search_input");
            lastPushAt = openedAt;
            scheduleVerifyAndFocus(gen, openedAt);
        } catch (Throwable t) { Log.w(TAG, "163 openSearch", t); }
    }


    static void scheduleVerifyAndFocus(final int gen, final long openedAt) {
        MAIN.postDelayed(new Runnable() { public void run() {
            try {
                NavHostController n = Nv146Rc.nav();
                if (n == null) return;
                String route = Nv146Rc.curRoute(n);
                Object cur = n.impl.getCurrentBackStackEntry$navigation_runtime_release();
                if (cur == null) return;
                if (Nv163SearchPure.verifyRebind(route,
                        cur == boundOwner.get(), cur == exploreOwner.get(),
                        gen == openGen,
                        System.currentTimeMillis() - openedAt)) {
                    boundOwner = new WeakReference<Object>(cur);
                    if (cur == staleOwner.get()) {
                        staleOwner = new WeakReference<Object>(null);
                    }
                    closingOwner = new WeakReference<Object>(null);
                    closingCurrentSince = 0;
                    desiredSource = Nv163SearchPure.SRC_YOUTUBE;
                    lastSearchDecision = true;
                    bump();
                }
            } catch (Throwable ignored) {}
        } }, 350);
        MAIN.postDelayed(new Runnable() { public void run() {
            if (gen == openGen) focusSearchGuarded();
        } }, 500);
    }

    static final class FabView extends View {
        final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint fg = new Paint(Paint.ANTI_ALIAS_FLAG);
        final boolean mic;
        FabView(Context c) { this(c, false); }
        FabView(Context c, boolean mic) {
            super(c);
            this.mic = mic;
            setElevation(dp(c, 6));
            boolean dark = true;
            try { dark = Nv160Set.effDark(NvUtil.dark(c)); } catch (Throwable ignored) {}
            bg.setColor(dark ? 0xFFFFFFFF : 0xFF000000);
            fg.setColor(dark ? 0xFF000000 : 0xFFFFFFFF);
            fg.setStyle(Paint.Style.STROKE);
            fg.setStrokeCap(Paint.Cap.ROUND);
        }
        protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f;

            boolean bubble = false;
            try { bubble = Nv174Ui.glassAmtMode() != 2; } catch (Throwable ignored) {}
            if (bubble) {
                Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
                bp.setShader(new android.graphics.RadialGradient(w * 0.35f, h * 0.28f, r * 1.25f,
                        new int[]{0xE6FFFFFF, 0x59FFFFFF, 0x1A9FD8FF, 0x339FD8FF},
                        new float[]{0f, 0.45f, 0.8f, 1f}, android.graphics.Shader.TileMode.CLAMP));
                cv.drawCircle(w / 2f, h / 2f, r - 2f, bp);
                bp.setShader(null); bp.setStyle(Paint.Style.STROKE); bp.setStrokeWidth(Math.max(3f, r * 0.07f));
                bp.setColor(0xD9FFFFFF);
                cv.drawCircle(w / 2f, h / 2f, r - bp.getStrokeWidth() / 2f, bp);
                bp.setStyle(Paint.Style.FILL); bp.setColor(0x99FFFFFF);
                cv.drawOval(new android.graphics.RectF(w * 0.22f, h * 0.10f, w * 0.62f, h * 0.34f), bp);
                fg.setColor(0xFFFFFFFF);
                fg.setShadowLayer(r * 0.08f, 0, r * 0.03f, 0x99000000);
            } else {
                fg.clearShadowLayer();
                cv.drawCircle(w / 2f, h / 2f, r, bg);
            }
            if (mic) {
                float cx = w / 2f, cy = h / 2f;
                fg.setStrokeWidth(r * 0.11f);
                fg.setStyle(Paint.Style.FILL);
                cv.drawRoundRect(new android.graphics.RectF(cx - r * 0.17f, cy - r * 0.52f,
                        cx + r * 0.17f, cy + r * 0.10f), r * 0.17f, r * 0.17f, fg);
                fg.setStyle(Paint.Style.STROKE);
                cv.drawArc(new android.graphics.RectF(cx - r * 0.36f, cy - r * 0.34f,
                        cx + r * 0.36f, cy + r * 0.34f), 0f, 180f, false, fg);
                cv.drawLine(cx, cy + r * 0.34f, cx, cy + r * 0.54f, fg);
                cv.drawLine(cx - r * 0.24f, cy + r * 0.54f, cx + r * 0.24f, cy + r * 0.54f, fg);
                return;
            }
            float cx = w * 0.44f, cy = h * 0.44f, mr = r * 0.34f;
            fg.setStrokeWidth(r * 0.11f);
            cv.drawCircle(cx, cy, mr, fg);
            cv.drawLine(cx + mr * 0.72f, cy + mr * 0.72f, w * 0.68f, h * 0.68f, fg);
        }
    }
}
