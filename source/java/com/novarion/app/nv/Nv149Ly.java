package com.novarion.app.nv;

import android.content.Context;
import android.util.Log;
import com.metrolist.music.lyrics.LyricsProvider;
import com.metrolist.music.lyrics.LyricsProviderRegistry;
import com.metrolist.music.ui.screens.settings.SettingsSearchEntry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * NovarioN 1.12 vc49 (worker ly, task 7) — lyrics providers in ONE fixed best-first order everywhere,
 * provider priority / on-off menu deleted. 251 (1.33): 20 providers + NovarioN AI last = 21 (NOTES-251-lirik20.md).
 *
 * Smali hooks (patch149_ly.py):
 *  - LyricsProviderRegistry.<clinit>: providerMap = Nv149Ly.registry(map)  -> 12 original + 9 ours (Nv149LyGlue), in ORDER.
 *  - LyricsProviderRegistry.getDefaultProviderOrder() -> Nv149Ly.order().
 *  - LyricsHelper.resolveLyricsProviders(prefs) -> Nv149Ly.providers()  (DataStore order key ignored).
 *  - 257: LyricsSourceViewModel.open + LyricsHelper.fetchSource -> Nv149Ly.sheetProviders() (21, AI last row +
 *    manual pick; race/probe stay on providers() = 20 so AI is never called unasked).
 *  - every original provider's isEnabled(Context) -> true (per-provider switches gone).
 *  - ContentSettings "Lirik" group: provider switches + priority rows removed (only Romanisasi stays).
 *  - settings search (after Nv105.search): Nv149Ly.search(list) drops the deleted rows' entries.
 */
public final class Nv149Ly {
    private Nv149Ly() {}

    static final String TAG = "Nv149Ly";
    static final String GLUE = "com.novarion.app.nv.Nv149LyGlue";

    /** Called once from LyricsProviderRegistry.<clinit>. Never throws; on any problem the original map is returned. */
    public static Map registry(Map orig) {
        if (orig == null) return null;
        try {
            Map<Object, Object> all = new LinkedHashMap<Object, Object>();
            for (Object e : orig.entrySet()) { Map.Entry me = (Map.Entry) e; all.put(me.getKey(), me.getValue()); }
            try {
                java.lang.reflect.Method mk = Class.forName(GLUE).getMethod("make", int.class);
                for (int k = 0; k < Nv149LyPure.K_COUNT; k++) {
                    String key = Nv149LyPure.NEW_KEYS[k];
                    if (all.containsKey(key)) continue;
                    Object p = mk.invoke(null, k);
                    if (p instanceof LyricsProvider) all.put(key, p);
                }
            } catch (Throwable t) { Log.w(TAG, "glue", t); }
            List<String> keys = new ArrayList<String>();
            for (Object k : all.keySet()) keys.add(String.valueOf(k));
            Map<Object, Object> out = new LinkedHashMap<Object, Object>();
            for (String k : Nv149LyPure.ordered(keys)) out.put(k, all.get(k));
            Log.i(TAG, "lyrics providers " + out.size());
            return Collections.unmodifiableMap(out);
        } catch (Throwable t) {
            Log.w(TAG, "registry", t);
            return orig;
        }
    }

    /** Replaces getDefaultProviderOrder(): fixed order of the keys that really exist in providerMap. */
    public static List order() {
        List<String> o = new ArrayList<String>();
        try {
            Map m = LyricsProviderRegistry.providerMap;
            List<String> keys = new ArrayList<String>();
            if (m != null) for (Object k : m.keySet()) keys.add(String.valueOf(k));
            o.addAll(Nv149LyPure.ordered(keys));
        } catch (Throwable t) { Log.w(TAG, "order", t); }
        if (o.isEmpty()) for (String k : Nv147LyPure.PROVIDERS) o.add(k);
        return o;
    }

    /**
     * Replaces LyricsHelper.resolveLyricsProviders(MutablePreferences): the 20 non-AI providers, fixed order.
     * 251: NovarioN AI is deliberately NOT in this list — the player engine asks these providers in PARALLEL
     * (race), so including AI would call it (and burn the user's daily AI quota) on every song even when a
     * real provider succeeds. AI runs only as the last step of the sequential walk() below (panel/DI
     * "Otomatis", after all 20 failed) or when the user picks it manually in the panel source list.
     */
    public static ArrayList providers() { return providers(false); }

    /**
     * 257: the "Sumber lirik" sheet list + manual pick (LyricsSourceViewModel.open / LyricsHelper.fetchSource,
     * hooked in patch149_ly.py): all 21, NovarioN AI LAST. Before this both went through orderedProviders() ->
     * providers() (20, AI excluded for the race), so the AI row never appeared in the sheet at all (Nova 1.33
     * photo: list ended at JioSaavn) and a manual AI pick could not resolve either. The sheet-open probe
     * (fetchAllSources) still walks providers() (20), so opening the sheet never calls AI / burns quota; AI is
     * only asked when the user taps its row (fetchSource by name) or as the gated last step of walk().
     */
    public static ArrayList sheetProviders() { return providers(true); }

    private static ArrayList providers(boolean includeAi) {
        ArrayList<Object> o = new ArrayList<Object>();
        Object ai = null, batak = null;
        try {
            Map m = LyricsProviderRegistry.providerMap;
            for (Object k : order()) {
                Object p = m == null ? null : m.get(k);
                if (!(p instanceof LyricsProvider) || o.contains(p)) continue;
                if (Nv149LyPure.AI_KEY.equals(k)) { ai = p; continue; }   // held back: AI before Batak on sheet, after Batak in function
                if (Nv149LyPure.BATAK_KEY.equals(k)) { batak = p; continue; }   // 320 held back for tail order below
                o.add(p);
            }
        } catch (Throwable t) { Log.w(TAG, "providers", t); }
        // 320: sheet (includeAi) = ...NovarioN AI, Batak Simalungun (paling bawah, perintah Nova).
        // Race player (tanpa AI) = Batak ikut plain non-AI di ekor, jadi lagu Simalungun dapat
        // lirik asli sebelum AI pernah ditanya.
        if (includeAi && ai != null) o.add(ai);
        if (batak != null) o.add(batak);
        return o;
    }

    /**
     * 258: how long LyricsHelper.fetchSource may wait for ONE manually tapped source
     * (patch149_ly.py (J) replaces its hard-coded withTimeoutOrNull(9000) in
     * LyricsHelper$fetchSource$2). 9 s is right for an HTTP lookup provider (own budget
     * 6.5 s) but impossible for NovarioN AI generation (own budget 70 s) — a manual AI
     * tap therefore ALWAYS timed out into Answer.Failed ("Tidak ditemukan / tidak ada
     * internet") even with perfect internet (Nova 1.34). AI gets AI_STEP_MS (75 s,
     * above its 70 s budget so the provider's own honest timeout message wins);
     * every other provider keeps exactly the old 9 s. Called from smali: public.
     */
    public static long fetchTimeoutMs(String providerName) {
        if ("NovarioN AI".equals(providerName)) return Nv149LyPure.AI_STEP_MS;
        // 321: "Velora Lyrics" (Batak) budget sendiri 14 dtk, tap manual jangan dipotong 9 dtk.
        if ("Velora Lyrics".equals(providerName)) return 16000L;
        return 9000L;
    }

    /**
     * 258: LyricsHelper.isOnline() replacement (patch149_ly.py (K)). The original reads
     * only the ACTIVE network (NetworkConnectivityObserver.isCurrentlyConnected), which
     * is transiently null during a network switch / VPN rebind and then reports
     * "offline" while the internet works — fetchSource then returns Answer.Failed
     * without asking the provider at all. Nv144AiNet.online scans all networks and
     * only reports offline when no internet-capable network exists. Called from
     * smali: public.
     */
    public static boolean onlineNow() {
        try { return Nv144AiNet.online(NvCtx.ctx()); } catch (Throwable t) { return true; }
    }

    /** Settings search filter (chained after Nv105.search): entries of the deleted provider menu are dropped. */
    public static List search(List list) {
        if (list == null) return null;
        try {
            Context c = NvCtx.ctx();
            ArrayList<Object> out = new ArrayList<Object>(list.size());
            boolean changed = false;
            for (Object o : list) {
                if (o instanceof SettingsSearchEntry) {
                    String n = Nv105.name(c, ((SettingsSearchEntry) o).title);
                    if (Nv149LyPure.hideSearch(n)) { changed = true; continue; }
                }
                out.add(o);
            }
            return changed ? Collections.unmodifiableList(out) : list;
        } catch (Throwable t) {
            return list;
        }
    }

    // ------------------------------------------------------------------ Otomatis walk for own code (Nv121Lrc, Nv147LySrc)
    /**
     * Walks ALL providers in the fixed order (STEP_MS each, WALK_CAP_MS for the 20 non-AI steps). First timed
     * result wins; plain text only when no provider had timed lyrics. Blocking, background thread.
     * {raw, providerName} or null. timedOnly: plain results are not returned (Nv121Lrc upgrade only wants timing).
     * 251: NovarioN AI is the last step and is asked ONLY when every non-AI provider was really tried and
     * none gave timed or plain lyrics (and not timedOnly — AI plain text cannot upgrade timing, and asking
     * it for timestamps would be fabricated timing). If the walk cap stops the walk early, AI is not called:
     * "all 20 failed" would not be true yet.
     * 254 (podcast/long-form, Nv149LyPure.longForm): YouTube Subtitle — the only provider that can give a
     * timed caption transcript of the exact episode — is asked FIRST with 30 s (big payload), the 19 song
     * providers follow at 4 s each under a 120 s cap. Before, subtitle sat at #14 behind 13 song providers
     * that all miss on a podcast title, so the 75 s cap could expire before it was ever tried (and then the
     * AI gate above also stayed shut) — the player just showed "Lirik tidak tersedia". Song order unchanged.
     * The AI last step for long-form returns the honest no-caption notice (Nv149LyNet.ai), never an
     * invented transcript.
     */
    static String[] walk(Context app, Nv147LySrc.Req r, boolean timedOnly) {
        if (app == null || r == null) return null;
        String plain = null, plainFrom = null;
        boolean lng = Nv149LyPure.longForm(r.dur, r.title, r.artist);
        long until = System.currentTimeMillis() + (lng ? Nv149LyPure.LONG_WALK_CAP_MS : Nv149LyPure.WALK_CAP_MS);
        java.util.List<Nv147LySrc.Src> all = new ArrayList<Nv147LySrc.Src>(Nv147LySrc.list());
        if (lng) {
            for (int i = 0; i < all.size(); i++) {
                if (Nv149LyPure.SUBTITLE_KEY.equals(all.get(i).key)) { all.add(0, all.remove(i)); break; }
            }
        }
        // 320: Batak Simalungun ada di ekor list() sesudah AI; loop di bawah melewati AI dan tetap
        // mencoba Batak (plain asli) sebelum gerbang AI, walau tampilannya paling bawah di sheet.
        int nonAi = 0, tried = 0;
        for (Nv147LySrc.Src s : all) if (!Nv149LyPure.AI_KEY.equals(s.key)) nonAi++;
        // 321: Batak ("Velora Lyrics", tampil paling bawah) dijalankan PARALEL sejak awal walk.
        // Dulu ia langkah terakhir berurutan 7 dtk/penyedia di bawah cap 75 dtk, jadi sering
        // kehabisan waktu sebelum sempat dicoba (Nova: lirik tidak muncul). Hasilnya digabung
        // sebelum plain lain/AI diputuskan; timed dari penyedia lain tetap menang seketika.
        final Nv147LySrc.Src batakSrc = Nv147LySrc.find(Nv149LyPure.BATAK_KEY);
        java.util.concurrent.Future<String> batakFut = null;
        if (batakSrc != null && !lng) {
            final Context appF = app; final Nv147LySrc.Req rF = r;
            batakFut = Nv149LyNet.POOL.submit(new java.util.concurrent.Callable<String>() {
                public String call() { return Nv147LySrc.ask(appF, batakSrc, rF, Nv149LyNet.BUDGET_BATAK_MS + 2000L); }
            });
            tried++;   // Batak benar-benar dicoba (paralel), gerbang AI tetap jujur
        }
        for (Nv147LySrc.Src s : all) {
            if (Nv149LyPure.AI_KEY.equals(s.key)) continue;   // AI handled after the loop, gated below
            if (Nv149LyPure.BATAK_KEY.equals(s.key) && batakFut != null) continue;   // 321: sudah paralel di atas
            long left = until - System.currentTimeMillis();
            if (left <= 500) break;
            tried++;
            long step = lng ? (Nv149LyPure.SUBTITLE_KEY.equals(s.key) ? Nv149LyPure.SUB_STEP_MS : Nv149LyPure.LONG_STEP_MS)
                    : Nv149LyPure.STEP_MS;
            String x = Nv147LySrc.ask(app, s, r, Math.min(step, left));
            int g = Nv149LyPure.grade(x);
            if (g == 2) return new String[]{x, s.name};
            if (g == 1 && plain == null) { plain = x; plainFrom = s.name; }
        }
        if (batakFut != null) {
            String bx = null;
            try { bx = batakFut.get(16000L, java.util.concurrent.TimeUnit.MILLISECONDS); }
            catch (Throwable e) { batakFut.cancel(true); }
            int bg = Nv149LyPure.grade(bx);
            if (bg == 2 || (bg == 1 && !timedOnly)) return new String[]{bx, batakSrc.name};
        }
        if (plain == null && !timedOnly && tried >= nonAi && nonAi > 0) {
            Nv147LySrc.Src ai = Nv147LySrc.find(Nv149LyPure.AI_KEY);
            if (ai != null) {
                String x = Nv147LySrc.ask(app, ai, r, Nv149LyPure.AI_STEP_MS);
                if (Nv149LyPure.grade(x) == 1) return new String[]{x, ai.name};
            }
        }
        if (timedOnly || plain == null) return null;
        return new String[]{plain, plainFrom};
    }
}
