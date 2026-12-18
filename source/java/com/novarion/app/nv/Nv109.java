package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.Modifier;
import androidx.compose.ui.graphics.painter.Painter;
import androidx.compose.ui.semantics.Role;
import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayerImpl;
import com.metrolist.music.MainActivity;
import com.metrolist.music.playback.MusicService;
import com.metrolist.music.playback.PlayerConnection;
import com.metrolist.music.playback.queues.ListQueue;
import com.metrolist.music.ui.component.Material3SettingsGroupKt;
import com.metrolist.music.ui.component.Material3SettingsItem;
import com.metrolist.music.ui.screens.settings.SettingsSearchEntry;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;


public final class Nv109 {
    private Nv109() {}

    static final String TAG = "NovarioN";
    static final int SHUFFLE_ICON = 0x7f070239;


    static {
        Nv105T.p("n109_order_title", "Play order", "Urutan putar", "Ordre de lecture", "Lejátszási sorrend", "再生順", "播放次序");
        Nv105T.p("n109_shuffle", "⤨ Shuffle", "⤨ Acak", "⤨ Aléatoire", "⤨ Keverés", "⤨ シャッフル", "⤨ 隨機播放");
        Nv105T.p("n109_down", "↓↓ Top to bottom", "↓↓ Urutan menurun", "↓↓ Du haut vers le bas", "↓↓ Fentről lefelé", "↓↓ 上から順に", "↓↓ 由上至下");
        Nv105T.p("n109_up", "↑↑ Bottom to top", "↑↑ Urutan naik", "↑↑ Du bas vers le haut", "↑↑ Lentről felfelé", "↑↑ 下から順に", "↑↑ 由下至上");
        Nv105T.p("n109_lyrics", "Lyrics & translation", "Lirik dan terjemahan", "Paroles et traduction", "Dalszöveg és fordítás", "歌詞と翻訳", "歌詞及翻譯");
        Nv105T.p("n109_providers", "Romanization", "Romanisasi", "Romanisation", "Átírás", "ローマ字化", "羅馬拼音");
        Nv105T.p("n109_providers_d", "Lyrics romanization", "Romanisasi lirik", "Romanisation des paroles", "Dalszöveg átírása", "歌詞のローマ字化", "歌詞羅馬拼音");
        Nv105T.p("n109_mini", "Lyrics in the player", "Lirik di pemutar", "Paroles dans le lecteur", "Dalszöveg a lejátszóban", "プレーヤーの歌詞", "播放器內的歌詞");
        Nv105T.p("n109_mini_d", "Small lyric line in the player", "Baris lirik kecil di pemutar", "Petite ligne de paroles dans le lecteur", "Kis dalszövegsor a lejátszóban", "プレーヤーの小さな歌詞行", "播放器內的小型歌詞行");
        Nv105T.p("n109_ai", "AI lyrics translation", "Terjemahan lirik AI", "Traduction des paroles par IA", "MI-dalszövegfordítás", "AI 歌詞翻訳", "AI 歌詞翻譯");
        Nv105T.p("n109_ai_d", "Translate lyrics, target language", "Terjemahkan lirik, bahasa tujuan", "Traduire les paroles, langue cible", "Dalszöveg fordítása, célnyelv", "歌詞の翻訳、翻訳先の言語", "翻譯歌詞、目標語言");
    }

    static String t(String k) { return Nv105T.t(k); }

    static Function2 label(final String key) {
        return new Function2() {
            public Object invoke(Object c, Object i) {
                com.novarion.app.nvc.NvC.text(t(key), (Composer) c);
                return Unit.INSTANCE;
            }
        };
    }


    static final int ORDER_NONE = 0, ORDER_DOWN = 1, ORDER_UP = 2;
    static volatile int order = ORDER_NONE;
    private static volatile int lastIcon;


    public static void icon(int icon) { lastIcon = icon; }

    private static Method clickM, comboM;

    private static Method clickM() throws Exception {
        if (clickM == null) {
            Class<?> c = Class.forName("androidx.compose.foundation.ImageKt");
            clickM = c.getMethod("clickable-oSLSa3U$default", Modifier.class, boolean.class, String.class, Role.class, Function0.class, int.class);
        }
        return clickM;
    }

    private static Method comboM() throws Exception {
        if (comboM == null) {
            Class<?> c = Class.forName("androidx.compose.foundation.ImageKt");
            comboM = c.getMethod("combinedClickable-hoGz1lA$default", Modifier.class, boolean.class, String.class, Role.class, Function0.class, Function0.class, int.class);
        }
        return comboM;
    }


    public static Modifier heroClick(Modifier m, boolean enabled, String desc, Role role, Function0 onClick, int mask) {
        int ic = lastIcon;
        lastIcon = 0;
        try {
            if (ic == SHUFFLE_ICON && onClick != null) {
                return (Modifier) comboM().invoke(null, m, Boolean.FALSE, desc, role, longPress(onClick), onClick, Integer.valueOf(233));
            }
        } catch (Throwable t) {
            Log.w(TAG, "109 heroClick", t);
        }
        try {
            return (Modifier) clickM().invoke(null, m, Boolean.valueOf(enabled), desc, role, onClick, Integer.valueOf(mask));
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }


    private static volatile Function0 fabClick;
    private static volatile int fabIcon;


    public static void fab(Function0 onClick, int icon) { fabClick = onClick; fabIcon = icon; }


    public static ComposableLambdaImpl fabContent(ComposableLambdaImpl orig, Composer composer) {
        Function0 f = fabClick; int ic = fabIcon;
        fabClick = null; fabIcon = 0;
        return fabContent(orig, ic, f, composer);
    }

    static ComposableLambdaImpl fabContent(final ComposableLambdaImpl orig, final int icon, final Function0 onClick, Composer composer) {
        if (orig == null || icon != SHUFFLE_ICON || onClick == null) return orig;
        try {
            final Function0 lp = longPress(onClick);
            Function2 f = new Function2() {
                public Object invoke(Object c, Object flags) {
                    Composer cc = (Composer) c;
                    ((Function2) (Object) orig).invoke(cc, flags);
                    try {
                        Modifier base = androidx.compose.foundation.layout.SizeKt.fillMaxSize(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1f);
                        Modifier mm = (Modifier) comboM().invoke(null, base, Boolean.FALSE, null, (Role) null, lp, onClick, Integer.valueOf(233));
                        androidx.compose.foundation.layout.OffsetKt.Spacer(cc, mm);
                    } catch (Throwable t) {
                        Log.w(TAG, "109 fab layer", t);
                    }
                    return Unit.INSTANCE;
                }
            };
            return new ComposableLambdaImpl(true, 0x6e109001, f);
        } catch (Throwable t) {
            Log.w(TAG, "109 fabContent", t);
            return orig;
        }
    }

    private static final Map<Function0, Function0> LP = Collections.synchronizedMap(new java.util.WeakHashMap<Function0, Function0>());

    static Function0 longPress(final Function0 shuffle) {
        Function0 f = LP.get(shuffle);
        if (f != null) return f;
        f = new Function0() {
            public Object invoke() {
                showMenu(shuffle);
                return Unit.INSTANCE;
            }
        };
        LP.put(shuffle, f);
        return f;
    }

    static void showMenu(final Function0 shuffle) {
        try {
            Activity a = NvCtx.activity();
            if (a == null) { shuffle.invoke(); return; }
            String[] items = {t("n109_shuffle"), t("n109_down"), t("n109_up")};
            new AlertDialog.Builder(a)
                    .setTitle(t("n109_order_title"))
                    .setItems(items, new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int which) {
                            try {
                                d.dismiss();
                                if (which == 0) {
                                    order = ORDER_NONE;
                                    shuffle.invoke();
                                } else {
                                    order = which == 1 ? ORDER_DOWN : ORDER_UP;
                                    Nv108.wrap(shuffle).invoke();
                                }
                            } catch (Throwable t) {
                                order = ORDER_NONE;
                                Log.w(TAG, "109 menu", t);
                            }
                        }
                    })
                    .show();
        } catch (Throwable t) {
            Log.w(TAG, "109 showMenu", t);
            try { shuffle.invoke(); } catch (Throwable ignored) {}
        }
    }


    private static volatile ListQueue pending;
    private static volatile List<MediaItem> pendingRest;
    private static volatile long pendingAt;


    static ListQueue orderedQueue(String title, List items) {
        int mode = order;
        order = ORDER_NONE;
        ArrayList<MediaItem> list = new ArrayList<MediaItem>();
        for (Object o : items) if (o instanceof MediaItem) list.add((MediaItem) o);
        if (list.isEmpty()) return new ListQueue(title, items, 0, 0L, Boolean.FALSE);
        if (mode == ORDER_UP) Collections.reverse(list);
        String cur = null;
        long pos = 0L;
        try {
            ExoPlayerImpl p = player();
            if (p != null) {
                MediaItem mi = p.getCurrentMediaItem();
                if (mi != null) cur = mi.mediaId;
                pos = p.getCurrentPosition();
            }
        } catch (Throwable t) { Log.w(TAG, "109 cur", t); }
        int k = -1;
        if (cur != null) {
            for (int i = 0; i < list.size(); i++) if (cur.equals(list.get(i).mediaId)) { k = i; break; }
        }
        if (k < 0) return new ListQueue(title, list, 0, 0L, Boolean.FALSE);
        ListQueue q = new ListQueue(title, list, k, pos, Boolean.FALSE);
        pending = q;
        pendingRest = new ArrayList<MediaItem>(list.subList(k + 1, list.size()));
        pendingAt = SystemClock.uptimeMillis();
        return q;
    }

    static ExoPlayerImpl player() {
        try {
            Object a = NvCtx.activity();
            PlayerConnection pc = a instanceof MainActivity ? ((MainActivity) a).playerConnection : null;
            if (pc == null) return null;
            return pc.service.player;
        } catch (Throwable t) {
            return null;
        }
    }


    public static boolean intercept(Object service, Object queue) {
        ListQueue q = pending;
        if (q == null || queue != q) return false;
        pending = null;
        List<MediaItem> rest = pendingRest;
        pendingRest = null;
        try {
            if (SystemClock.uptimeMillis() - pendingAt > 15000L) return false;
            if (Looper.myLooper() != Looper.getMainLooper()) return false;
            ExoPlayerImpl p = ((MusicService) service).player;
            if (p == null || rest == null) return false;
            MediaItem cur = p.getCurrentMediaItem();
            List items = q.getItems();
            int k = q.getStartIndex();
            if (cur == null || items == null || k < 0 || k >= items.size()) return false;
            if (!cur.mediaId.equals(((MediaItem) items.get(k)).mediaId)) return false;
            p.setShuffleModeEnabled(false);
            int ci = p.getCurrentMediaItemIndex();
            int n = p.getMediaItemCount();
            if (ci + 1 < n) p.removeMediaItems(ci + 1, n);
            if (ci > 0) p.removeMediaItems(0, ci);
            if (!rest.isEmpty()) p.addMediaItems(rest);
            try {
                Field f = MusicService.class.getField("queueTitle");
                Object st = f.get(service);
                if (st != null) { for (Method mm : st.getClass().getMethods()) { if (mm.getName().equals("setValue") && mm.getParameterTypes().length == 1) { mm.invoke(st, q.getTitle()); break; } } }
            } catch (Throwable ignored) {}
            Log.i(TAG, "109 queue rebuilt in place, rest=" + rest.size());
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "109 intercept", t);
            return false;
        }
    }


    static final String PS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$PlayerSettingsKt";
    static final String AS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$AppearanceSettingsKt";
    static final String CS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$ContentSettingsKt";
    static final String SS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$StorageSettingsKt";

    static final String[][] BANNED109 = {
            {PS, "lambda$-1309417473"},
            {PS, "lambda$-91137856"},
            {PS, "lambda$1127141761"},
            {PS, "lambda$1705292933"},
            {PS, "lambda$-1371394746"},
            {PS, "lambda$-153115129"},
            {AS, "lambda$924576875"},
            {AS, "lambda$-947206266"},
            {AS, "lambda$-462569435"},
            {AS, "lambda$-938859368"},
            {AS, "lambda$2038296660"},
            {AS, "lambda$1037240789"},
            {AS, "lambda$-1965926824"},
            {AS, "lambda$-202989642"},
            {CS, "lambda$-1009891614"},
            {CS, "lambda$-369763169"},
            {SS, "lambda$-764514047"},
            {SS, "lambda$1771093378"},
            {SS, "lambda$11733507"},
            {SS, "lambda$-1157512992"},
            {SS, "lambda$1378094433"},

            {PS, "lambda$641390813"},
            {PS, "lambda$699373086"},
            {PS, "lambda$757355359"},
            {PS, "lambda$815337632"},
            {PS, "lambda$891666615"},
            {PS, "lambda$873319905"},
    };


    public static void moreBanned(Set set) {
        if (set == null) return;
        for (String[] b : BANNED109) {
            Object v = field(b[0], b[1]);
            if (v != null) set.add(v);
        }
        try { Nv134.moreBanned(set); } catch (Throwable t) { Log.w(TAG, "134 banned", t); }
    }

    static Object field(String cls, String name) {
        try {
            return Class.forName(cls).getField(name).get(null);
        } catch (Throwable t) {
            Log.w(TAG, "109 field " + name, t);
            return null;
        }
    }


    static final int MODE_NORMAL = 0, MODE_LYRICS = 1;

    static final int MODE_SUARA = 2, MODE_ANTREAN = 3, MODE_TIMER = 4, MODE_PERANGKAT = 5, MODE_SAMPUL = 6, MODE_TAMPILAN = 7, MODE_BAHASA = 8;
    static boolean playerMode(int m) { return m >= MODE_SUARA && m <= MODE_SAMPUL; }
    static volatile int mode = MODE_NORMAL;


    static final String[][] LYRICS_ROWS = {
            {AS, "lambda$-874016202"},
            {AS, "lambda$1478842039"}, {AS, "lambda$-2082570982"}, {AS, "lambda$997309365"}, {AS, "lambda$172932827"},
            {AS, "lambda$-1866530660"}, {AS, "lambda$388973149"}, {AS, "lambda$-1650490338"},
            {CS, "lambda$-1089637887"}, {CS, "lambda$1445969538"}, {CS, "lambda$-313390333"},
            {PS, "lambda$-2117956320"},
    };

    private static Set<Object> lyr, screens;
    private static Object lyrMarker;

    static synchronized void initSets() {
        if (lyr != null) return;
        Set<Object> l = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        for (String[] r : LYRICS_ROWS) { Object v = field(r[0], r[1]); if (v != null) l.add(v); }
        lyrMarker = field(AS, "lambda$-874016202");
        Set<Object> s = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        for (String c : new String[]{AS, CS, PS}) {
            try {
                for (Field f : Class.forName(c).getFields()) {
                    if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                        Object v = f.get(null);
                        if (v != null) s.add(v);
                    }
                }
            } catch (Throwable t) { Log.w(TAG, "109 screens " + c, t); }
        }
        screens = s;
        lyr = l;
    }


    public static void group(String title, List list, Modifier m, Composer c, int a, int b) {
        List out = list;
        try { out = filter(list); } catch (Throwable t) { Log.w(TAG, "109 filter", t); }
        try { title = Nv137Hub.header(title, out); } catch (Throwable t) { Log.w(TAG, "137 header", t); }
        try { if (Nv134.group(title, out, m, c, a, b)) return; } catch (Throwable t) { Log.w(TAG, "134 group", t); }
        if (out == null || out.isEmpty()) return;
        Material3SettingsGroupKt.Material3SettingsGroup(title, out, m, c, a, b);
    }

    static List filter(List list) {
        if (list == null || list.isEmpty()) return list;
        initSets();
        boolean lyricsGroup = false, ofScreen = false;
        for (Object o : list) {
            if (!(o instanceof Material3SettingsItem)) continue;
            Object ti = ((Material3SettingsItem) o).title;
            if (ti == lyrMarker) lyricsGroup = true;
            if (screens.contains(ti)) ofScreen = true;
        }
        ArrayList<Object> out = new ArrayList<Object>(list.size() + 3);
        int md = mode;
        if (playerMode(md)) {
            List r = Nv137Hub.filterPlayer(list, md, lyr);
            if (r != null) return r;
        }
        if (mode == MODE_LYRICS) {
            if (!ofScreen) return list;
            if (lyricsGroup) {
                out.addAll(list);
                addLinks(out);
                try { Nv165Lock.addRows(out); } catch (Throwable t) { Log.w(TAG, "165 lock rows", t); }
                return out;
            }
            for (Object o : list) if (o instanceof Material3SettingsItem && lyr.contains(((Material3SettingsItem) o).title)) out.add(o);
            return out;
        }
        if (lyricsGroup) return out;
        boolean changed = false;
        for (Object o : list) {
            if (o instanceof Material3SettingsItem && lyr.contains(((Material3SettingsItem) o).title)) { changed = true; continue; }
            out.add(o);
        }
        int before = out.size();
        try { Nv109W.addPicker(out); } catch (Throwable t) { Log.w(TAG, "109 waves picker", t); }
        try { Nv137Hub.addTampilan(out); } catch (Throwable t) { Log.w(TAG, "137 tampilan rows", t); }
        try { Nv157Set.add(out); } catch (Throwable t) { Log.w(TAG, "157 set rows", t); }
        try { Nv174Ui.add(out); } catch (Throwable t) { Log.w(TAG, "174 ui row", t); }
        try { if (Nv158Set.lockRows(out)) changed = true; } catch (Throwable t) { Log.w(TAG, "158 lock rows", t); }
        try { Nv132Set.addStorage(out); } catch (Throwable t) { Log.w(TAG, "132 ai pack row", t); }
        try { Nv149Lm.addStorage(out); } catch (Throwable t) { Log.w(TAG, "149 lm row", t); }
        try { Nv189Set.addStorage(out); } catch (Throwable t) { Log.w(TAG, "189 cache rows", t); }
        if (out.size() != before) changed = true;
        return changed ? out : list;
    }

    private static List<Object> links;

    static void addLinks(List<Object> out) {
        if (links == null) {
            Painter icon = null;
            try {
                for (Object o : out) if (o instanceof Material3SettingsItem && ((Material3SettingsItem) o).icon != null) { icon = ((Material3SettingsItem) o).icon; break; }
            } catch (Throwable ignored) {}
            List<Object> l = new ArrayList<Object>();
            l.add(new Material3SettingsItem(icon, label("n109_providers"), label("n109_providers_d"), (ComposableLambdaImpl) null, false, false, true, go("nv:lyrics_provider"), 0));
            l.add(new Material3SettingsItem(icon, label("n109_mini"), label("n109_mini_d"), (ComposableLambdaImpl) null, false, false, true, go("nv:player_lyric"), 0));
            l.add(new Material3SettingsItem(icon, label("n109_ai"), label("n109_ai_d"), (ComposableLambdaImpl) null, false, false, true, go("nv:ai"), 0));
            links = l;
        }
        out.addAll(links);
    }

    static Function0 go(final String route) {
        return new Function0() {
            public Object invoke() {
                try {
                    Function1 n = origNav;
                    String r = real(route);
                    if (n != null) n.invoke(r);
                } catch (Throwable t) { Log.w(TAG, "109 go " + route, t); }
                return Unit.INSTANCE;
            }
        };
    }

    static String real(String route) {
        if ("nv:lyrics_provider".equals(route)) { mode = MODE_LYRICS; return "settings/content"; }
        if ("nv:player_lyric".equals(route)) { mode = MODE_LYRICS; return "settings/player"; }
        if ("nv:ai".equals(route)) return "settings/ai";
        if ("settings/ai".equals(route)) { mode = MODE_LYRICS; return "settings/appearance"; }

        if ("nv:suara".equals(route)) { mode = MODE_SUARA; return "settings/player"; }
        if ("nv:antrean".equals(route)) { mode = MODE_ANTREAN; return "settings/player"; }
        if ("nv:timer".equals(route)) { mode = MODE_TIMER; return "settings/player"; }
        if ("nv:perangkat".equals(route)) { mode = MODE_PERANGKAT; return "settings/player"; }
        if ("nv:sampul".equals(route)) { mode = MODE_SAMPUL; return "settings/player"; }
        if ("nv:di".equals(route)) { try { Nv137Di.openFromSettings(null, 450); } catch (Throwable ignored) {} mode = MODE_TAMPILAN; return "settings/appearance"; }
        if ("nv:tampilan".equals(route) || "settings/appearance".equals(route)) { mode = MODE_TAMPILAN; return "settings/appearance"; }
        if ("nv:bahasa".equals(route) || "settings/content".equals(route)) { mode = MODE_BAHASA; return "settings/content"; }
        mode = MODE_NORMAL;
        return route;
    }

    private static Function1 origNav, wrappedNav;


    public static Function1 nav(final Function1 f) {
        if (f == null) return null;
        if (f == wrappedNav) return f;
        if (f == origNav && wrappedNav != null) return wrappedNav;
        Function1 w = new Function1() {
            public Object invoke(Object r) {


                if ("settings/android_auto".equals(r) || "nv:car".equals(r)) {
                    try { Nv248Car.open(NvCtx.activity()); } catch (Throwable t) { Log.w(TAG, "249 car", t); }
                    return Unit.INSTANCE;
                }
                String route = r instanceof String ? (String) r : null;
                return f.invoke(route == null ? r : real(route));
            }
        };
        origNav = f;
        wrappedNav = w;
        return w;
    }


    public static Object titleA(Object orig) { return mode == MODE_LYRICS ? label("n109_lyrics") : Nv137Hub.title(mode, orig); }
    public static Object titleC(Object orig) { return mode == MODE_LYRICS ? label("n109_providers") : Nv137Hub.title(mode, orig); }
    public static Object titleP(Object orig) { return mode == MODE_LYRICS ? label("n109_mini") : Nv137Hub.title(mode, orig); }


    static final Set<String> HIDDEN109 = new HashSet<String>(Arrays.asList(
            "auto_load_more", "auto_load_more_desc", "auto_radio_queue", "auto_radio_queue_desc", "autoplay", "autoplay_desc",
            "enable_similar_content", "enable_similar_content_desc", "persistent_shuffle_title", "persistent_shuffle_desc",
            "remember_shuffle_and_repeat", "remember_shuffle_and_repeat_desc", "enable_dynamic_theme", "new_player_design",
            "player_buttons_style", "player_slider_style", "swipe_sensitivity", "default_open_tab", "default_lib_chips",
            "force_bottom_navbar", "show_cached_playlist", "hide_youtube_shorts", "hide_youtube_shorts_desc",
            "hide_video_songs",
            "enable_song_cache", "enable_song_cache_desc", "max_song_cache_size", "clear_song_cache",
            "max_image_cache_size", "clear_image_cache", "image_cache", "song_cache"));


    static Object searchEntry(Context c, SettingsSearchEntry e, String n) {
        if (n == null || e.route == null) return null;
        String r = e.route;
        String nr = null;
        boolean ly = n.contains("lyric") || n.contains("romaniz") || n.equals("hide_status_bar_fullscreen") || n.startsWith("respect_agent");
        if (r.contains("settings/ai")) nr = "nv:ai";
        else if (ly && r.contains("settings/appearance")) nr = "settings/ai";
        else if (ly && r.contains("settings/content")) nr = "nv:lyrics_provider";
        else if (ly && r.contains("settings/player")) nr = "nv:player_lyric";
        if (nr == null) return null;
        return new SettingsSearchEntry(e.title, e.description, e.section, e.category, nr);
    }


    static final String FLAG = "t109_lock_once";

    static void lock(Context ctx, Map<String, Object> m) {


        on(ctx, m, "autoLoadMore");
        on(ctx, m, "similarContent");
        on(ctx, m, "autoRadioQueue");

        off(ctx, m, "persistentShuffleAcrossQueues");
        off(ctx, m, "rememberShuffleAndRepeat");

        on(ctx, m, "useNewPlayerDesign");

        str(ctx, m, "sliderStyle", "DEFAULT");
        str(ctx, m, "player_buttons_style", "DEFAULT");
        str(ctx, m, "defaultOpenTab", "HOME");
        str(ctx, m, "chipSortType", "LIBRARY");

        off(ctx, m, "forceBottomNavBar");

        off(ctx, m, "show_cached_playlist");

        on(ctx, m, "enableSongCache");
        integer(ctx, m, "maxSongCacheSize", Nv189Set.songMb());
        integer(ctx, m, "maxImageCacheSize", Nv189Set.imgMb());

        on(ctx, m, "hideYoutubeShorts");

        try {
            android.content.SharedPreferences p = NvCtx.prefs();
            if (!p.getBoolean(FLAG, false)) {
                m.put("swipeSensitivity", Float.valueOf(0.7f));
                p.edit().putBoolean(FLAG, true).commit();
            }
        } catch (Throwable t) { Log.w(TAG, "109 swipe", t); }
    }

    private static void str(Context ctx, Map<String, Object> m, String key, String val) {
        String cur = null;
        try { cur = NvPrefs.string(ctx, key); } catch (Throwable ignored) {}
        if (!val.equals(cur)) m.put(key, val);
    }

    private static void off(Context ctx, Map<String, Object> m, String key) {
        Boolean cur = null;
        try { cur = NvPrefs.bool(ctx, key); } catch (Throwable ignored) {}
        if (cur == null || cur.booleanValue()) m.put(key, Boolean.FALSE);
    }

    private static void on(Context ctx, Map<String, Object> m, String key) {
        Boolean cur = null;
        try { cur = NvPrefs.bool(ctx, key); } catch (Throwable ignored) {}
        if (cur == null || !cur.booleanValue()) m.put(key, Boolean.TRUE);
    }

    private static void integer(Context ctx, Map<String, Object> m, String key, int val) {
        Integer cur = null;
        try { cur = NvPrefs.integer(ctx, key); } catch (Throwable ignored) {}
        if (cur == null || cur.intValue() != val) m.put(key, Integer.valueOf(val));
    }
}
