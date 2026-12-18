package com.novarion.app.nv;

import android.content.Context;
import android.util.Log;
import androidx.compose.runtime.Composer;
import androidx.compose.ui.Modifier;
import com.metrolist.music.ui.component.Material3SettingsGroupKt;
import com.metrolist.music.ui.screens.settings.SettingsSearchEntry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * NovarioN 1.10 (vc13) — shared bits:
 *  (2) settings search: ghosts of rows removed in 1.05-1.10 are dropped (HIDDEN110), lyric-provider toggles routed to
 *      Lirik & Terjemahan > Penyedia lirik (their row lives there since 1.09).
 *  (3) AI translation screen: only "Bahasa target" left; provider locked to Google Translate (no key), mode Literal.
 */
public final class Nv110 {
    private Nv110() {}

    static final String TAG = "NovarioN";

    /** Search entries (title resource names) whose rows no longer exist on any screen. */
    static final Set<String> HIDDEN110 = new HashSet<String>(Arrays.asList(
            // Tampilan > Tema: app icon rows (launcher icon fixed since 1.02/1.04)
            "enable_dynamic_icon", "enable_dynamic_icon_desc", "novarion_app_icon",
            // player design rows (new design forced since 1.04; Nova 21:58 "already gone")
            "new_mini_player_design", "player_background_style",
            // (3) AI translation screen: everything except Bahasa target
            "ai_provider", "ai_api_key", "ai_base_url", "ai_model", "ai_system_prompt", "ai_setup_guide",
            "ai_deepl_formality", "ai_translation_mode",
            // 1.12: Riwayat -> Perpustakaan clock, Statistik & Recap -> Perpustakaan > Koleksi lainnya
            "history", "you_stats_recap"));

    /** Lyric provider toggles: their rows are in the Penyedia lirik screen (1.09), not in Bahasa dan konten. */
    static final Set<String> TO_PROVIDERS = new HashSet<String>(Arrays.asList(
            "enable_simpmusic", "enable_lrc_red", "enable_unison", "enable_bini_lyrics"));

    public static boolean hidden(String n) { return n != null && HIDDEN110.contains(n); }

    static Object relocate(SettingsSearchEntry e, String n) {
        if (n == null || e.route == null || !TO_PROVIDERS.contains(n)) return null;
        return new SettingsSearchEntry(e.title, e.description, e.section, e.category, "nv:lyrics_provider");
    }

    // =================================================================== (3) AI screen
    /** Replaces the 3rd Material3SettingsGroup of AiSettings (mode / prompt / target language): only the target language row. */
    public static void aiGroup(String title, List list, Modifier m, Composer c, int a, int b) {
        List out = list;
        try {
            if (list != null && !list.isEmpty()) {
                out = new ArrayList<Object>(1);
                out.add(list.get(list.size() - 1));
            }
        } catch (Throwable t) { Log.w(TAG, "110 ai group", t); out = list; }
        if (out == null || out.isEmpty()) return;
        Material3SettingsGroupKt.Material3SettingsGroup(null, out, m, c, a, b);
    }

    // =================================================================== locks (from Nv107Lock.lockNow, every start)
    static void lock(Context ctx, Map<String, Object> m) {
        str(ctx, m, "aiProvider", "Google");
        str(ctx, m, "translateMode", "Literal");
    }

    private static void str(Context ctx, Map<String, Object> m, String key, String val) {
        String cur = null;
        try { cur = NvPrefs.string(ctx, key); } catch (Throwable ignored) {}
        if (!val.equals(cur)) m.put(key, val);
    }
}
