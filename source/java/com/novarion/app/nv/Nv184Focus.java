package com.novarion.app.nv;

import android.content.Context;
import android.media.AudioManager;
import android.util.Log;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.ParcelableSnapshotMutableFloatState;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.graphics.painter.Painter;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.util.ArrayList;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function2;

/**
 * NovarioN 1.23 r28 task 6: "Fokus Musik" toggle in Pengaturan > Ubah > Suara.
 * ON: music never pauses/ducks for other apps (watching video, games, …) — audio
 * focus loss/transient/duck from other apps is ignored at the coordinator entry
 * (patch184 hooks AudioFocusCoordinator's listener). Phone/VoIP calls still pause:
 * detected via AudioManager.getMode() (IN_CALL / IN_COMMUNICATION), which needs no
 * permission. Default OFF; off = the exact previous focus behaviour. No new
 * permissions. The older "keep playing on focus loss" row (Perangkat) is untouched;
 * Fokus Musik is stronger (it also covers transient loss + ducking).
 */
public final class Nv184Focus {
    private Nv184Focus() {}

    static final String TAG = "Nv184Focus";
    static final String K_ON = "nv184_fokus_musik";

    static {
        Nv105T.p("fokus184_title", "Music Focus", "Fokus Musik", "Focus musique", "Zene fókusz", "音楽フォーカス", "音樂焦點");
        Nv105T.p("fokus184_desc", "Music never pauses or gets quieter for other apps (video, games). Phone calls still pause it.",
                "Musik tidak pernah jeda atau mengecil suaranya karena aplikasi lain (video, game). Panggilan telepon tetap menjedanya.",
                "La musique ne se met jamais en pause pour d'autres applications. Les appels la mettent toujours en pause.",
                "A zene sosem áll le más alkalmazások miatt. A telefonhívások továbbra is leállítják.",
                "他のアプリ（動画・ゲーム）で音楽が止まったり小さくなったりしません。電話では止まります。",
                "音樂不會因其他應用程式（影片、遊戲）而暫停或變小聲。來電仍會暫停。");
        Nv105T.p("fokus184_on", "On", "Aktif", "Activé", "Be", "オン", "開啟");
        Nv105T.p("fokus184_off", "Off", "Nonaktif", "Désactivé", "Ki", "オフ", "關閉");
    }
    static String t(String k) { return Nv105T.t(k); }

    public static boolean enabled() {
        try { return NvCtx.prefs().getBoolean(K_ON, false); } catch (Throwable ignored) { return false; }
    }

    /**
     * Called from the patched audio-focus listener (other package: public).
     * True = swallow this focus change entirely (keep playing at full volume).
     */
    public static boolean ignore(int change) {
        try {
            if (!enabled() || change >= 0) return false;
            int mode = AudioManager.MODE_NORMAL;
            try {
                Context c = NvCtx.ctx();
                if (c != null) {
                    AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
                    if (am != null) mode = am.getMode();
                }
            } catch (Throwable ignored) {}
            return Nv184Pure.focusIgnore(true, change, mode);
        } catch (Throwable t) {
            Log.w(TAG, "ignore", t);
            return false;   // never break normal focus handling
        }
    }

    // ============================================================ settings row (Suara)
    static final ParcelableSnapshotMutableFloatState VER = new ParcelableSnapshotMutableFloatState(0f);
    private static List<Object> rows;

    /** Appends the Fokus Musik row once to the Suara group (never doubled). */
    public static List addRow(List out) {
        if (out == null || out.isEmpty()) return out;
        try {
            Painter icon = null;
            for (Object o : out) {
                if (rows != null && rows.contains(o)) return out;
                if (icon == null && o instanceof Material3SettingsItem) icon = ((Material3SettingsItem) o).icon;
            }
            if (rows == null) {
                rows = new ArrayList<Object>();
                rows.add(new Material3SettingsItem(icon,
                        new Function2() { public Object invoke(Object c, Object i) {
                            com.novarion.app.nvc.NvC.text(t("fokus184_title"), (Composer) c);
                            return Unit.INSTANCE;
                        } },
                        new Function2() { public Object invoke(Object c, Object i) {
                            try { VER.getFloatValue(); } catch (Throwable ignored) {}
                            com.novarion.app.nvc.NvC.text((enabled() ? t("fokus184_on") : t("fokus184_off"))
                                    + " · " + t("fokus184_desc"), (Composer) c);
                            return Unit.INSTANCE;
                        } },
                        (ComposableLambdaImpl) null, false, false, true,
                        new Function0() { public Object invoke() {
                            try {
                                NvCtx.prefs().edit().putBoolean(K_ON, !enabled()).apply();
                                VER.setFloatValue(VER.getFloatValue() + 1f);
                            } catch (Throwable t) { Log.w(TAG, "toggle", t); }
                            return Unit.INSTANCE;
                        } }, 0));
            }
            ArrayList<Object> r = new ArrayList<Object>(out.size() + 1);
            r.addAll(out);
            r.addAll(rows);
            return r;
        } catch (Throwable t) { Log.w(TAG, "row", t); return out; }
    }
}
