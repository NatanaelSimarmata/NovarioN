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


public final class Nv110 {
    private Nv110() {}

    static final String TAG = "NovarioN";


    static final Set<String> HIDDEN110 = new HashSet<String>(Arrays.asList(

            "enable_dynamic_icon", "enable_dynamic_icon_desc", "novarion_app_icon",

            "new_mini_player_design", "player_background_style",

            "ai_provider", "ai_api_key", "ai_base_url", "ai_model", "ai_system_prompt", "ai_setup_guide",
            "ai_deepl_formality", "ai_translation_mode",

            "history", "you_stats_recap"));


    static final Set<String> TO_PROVIDERS = new HashSet<String>(Arrays.asList(
            "enable_simpmusic", "enable_lrc_red", "enable_unison", "enable_bini_lyrics"));

    public static boolean hidden(String n) { return n != null && HIDDEN110.contains(n); }

    static Object relocate(SettingsSearchEntry e, String n) {
        if (n == null || e.route == null || !TO_PROVIDERS.contains(n)) return null;
        return new SettingsSearchEntry(e.title, e.description, e.section, e.category, "nv:lyrics_provider");
    }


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
