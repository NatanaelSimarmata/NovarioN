package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.GapComposer;
import androidx.compose.ui.Modifier;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * NovarioN 1.23 vc23 — worker "set".
 *
 * (C2)  Settings sub-pages start at the same height as Sound and have one uniform gap between section cards.
 *       Root cause: the original Compose screens (PlayerSettingsKt, AppearanceSettingsKt, ContentSettingsKt, AiSettingsKt)
 *       draw a fixed Spacer between groups. Since 1.00 (Opsi C) each sub-page only draws its own groups (Nv109/Nv137Hub
 *       filters, empty groups skipped) but every Spacer stayed -> stacked empty space above the first card (Antrean ≈70 dp,
 *       Tampilan ≈216 dp from the 8 spacers of the embedded, now empty, ContentSettings) and double gaps between cards.
 *       Fix (patch152_set.py): inter-group spacers draw nothing (gap / sm), the screen's top/bottom spacers open/close a
 *       window, and Nv134.group gives every drawn group except the first one a top padding of GAP dp.
 * (C16) Volume: preset "Maksimum" -> "200%", new "∆! Max (Beta)" (500 %) in a 3rd row, knob shows "[¿]" while Max is on.
 * (267) Volume mapping: labels unchanged, real gain higher (30->40, 60->70, 100->111, 125->130.5 %);
 *       applied only in applyGain() below, curve in Nv152SetPure.realPercent().
 * (287) Mapping raised (Nova 2026-12-17): 100->125, 125->150, 150->175, 180->200, 200->223 %; Max stays 500 %.
 * (C17) "Use hardware audio processing" OFF once for everyone (toggle stays).
 * (C18) Antrean: 6 toggles ON once for everyone (toggles stay).
 * (C21) Sampul & video: rows Sampul animasi / Sampul animasi dari Spotify (locked OFF) and Mode video / Putar video otomatis
 *       dari hasil Video (locked ON) deleted.
 */
public final class Nv152Set {
    private Nv152Set() {}

    static final String TAG = "Nv152Set";

    static {
        Nv105T.p("set152_200", "200%", "200%", "200 %", "200%", "200%", "200%");
        Nv105T.p("set152_max", "∆! Max (Beta)", "∆! Max (Beta)", "∆! Max (Bêta)", "∆! Max (Béta)", "∆! Max（ベータ）", "∆! Max（測試版）");
        Nv105T.p("set152_knob", "[¿]", "[¿]", "[¿]", "[¿]", "[¿]", "[¿]");
        Nv105T.p("set152_warn_t", "Max volume (Beta)", "Volume Max (Beta)", "Volume Max (bêta)", "Max hangerő (béta)", "最大音量（ベータ）", "最大音量（測試版）");
        Nv105T.p("set152_warn_m",
                "Max raises the volume very high. That can hurt your hearing and damage speakers or headphones, and loud songs will distort.\n\nTurn your phone volume down before you start. A limiter stays on so the sound never clips harshly.",
                "Max menaikkan suara sangat tinggi. Ini bisa merusak pendengaran serta speaker atau headphone, dan lagu yang keras akan terdengar pecah.\n\nKecilkan volume HP sebelum mulai. Limiter tetap aktif agar suara tidak pernah terpotong kasar.",
                "Max augmente le volume très fortement. Cela peut abîmer votre audition ainsi que les haut-parleurs ou le casque, et les morceaux forts seront saturés.\n\nBaissez le volume du téléphone avant de commencer. Un limiteur reste actif pour éviter un écrêtage brutal.",
                "A Max nagyon magasra emeli a hangerőt. Ez károsíthatja a hallást, a hangszórót vagy a fejhallgatót, a hangos dalok pedig torzulni fognak.\n\nKezdés előtt vedd lejjebb a telefon hangerejét. A limiter bekapcsolva marad, így a hang sosem torzul durván.",
                "Max は音量を非常に大きく上げます。聴力やスピーカー・ヘッドホンを傷める恐れがあり、音の大きい曲は歪みます。\n\n始める前にスマホの音量を下げてください。リミッターは常にオンなので、音が激しく割れることはありません。",
                "Max 會把音量提升到非常高。這可能損害聽力及喇叭或耳機，大聲的歌曲亦會失真。\n\n開始前請先調低手機音量。限幅器會一直開啟，聲音不會出現刺耳的爆音。");
        Nv105T.p("set152_warn_ok", "Turn on Max", "Aktifkan Max", "Activer Max", "Max bekapcsolása", "Max をオンにする", "開啟 Max");
        Nv105T.p("set152_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
    }

    static String t(String k) { return Nv105T.t(k); }

    // =================================================================== (C2) spacing
    static final Nv152SetPure.Window W = new Nv152SetPure.Window();

    /** PlayerSettings: its top Spacer (status bar + title) -> window opens, then the original Spacer. */
    public static void top(Composer c, Modifier m) {
        begin();
        androidx.compose.foundation.layout.OffsetKt.Spacer(c, m);
    }

    /** AppearanceSettings: BarsTopSpacer -> window opens, then the original. */
    public static void barsTop(int a, Composer c) {
        begin();
        com.metrolist.music.ui.utils.ScrollUnderBarsKt.BarsTopSpacer(a, c);
    }

    /** PlayerSettings / AppearanceSettings: BarsBottomSpacer -> window closes, then the original. */
    public static void bottom(int a, Composer c) {
        end();
        com.metrolist.music.ui.utils.ScrollUnderBarsKt.BarsBottomSpacer(a, c);
    }

    static void begin() { try { W.begin(); } catch (Throwable ignored) {} }
    static void end() { try { W.end(); } catch (Throwable ignored) {} }

    /** Inter-group Spacer(Composer, Modifier): draws nothing (spacing comes from the next drawn group). Always the same. */
    public static void gap(Composer c, Modifier m) {}

    /** Replaces Cookie$$ExternalSyntheticOutline0.m(F,I,GapComposer,GapComposer,Modifier$Companion)String at the listed
     *  inter-group call sites: the Spacer(height F) is dropped, the string resource (next group's title) stays. */
    public static String sm(float h, int res, GapComposer c1, GapComposer c2, androidx.compose.ui.Modifier$Companion mc) {
        return androidx.tracing.Trace.stringResource(res, c2);
    }

    /** Key of a group across passes: header text + identity of its first row's title lambda. */
    static String key(String title, List out) {
        Object first = null;
        if (out != null) for (Object o : out) if (o instanceof Material3SettingsItem) { first = ((Material3SettingsItem) o).title; break; }
        return String.valueOf(title) + "#" + (first == null ? 0 : System.identityHashCode(first));
    }

    /** From Nv134.group, right before a non-empty group is drawn: true = add GAP above it. */
    static boolean pad(String title, List out) {
        try { return W.group(key(title, out)); } catch (Throwable t) { return false; }
    }

    static Method PAD, HEIGHT;

    /** modifier.padding(top = GAP) (hyphenated Kotlin name -> reflection, cached). */
    static Modifier padTop(Modifier base) {
        try {
            if (PAD == null) {
                for (Method mm : androidx.compose.foundation.layout.OffsetKt.class.getMethods()) {
                    if ((mm.getName().equals("padding-qDBjuR0") || mm.getName().equals("padding_qDBjuR0")) && mm.getParameterTypes().length == 5) { PAD = mm; break; }
                }
            }
            if (PAD == null) return null;
            return (Modifier) PAD.invoke(null, base, 0f, Nv152SetPure.GAP, 0f, 0f);
        } catch (Throwable t) { Log.w(TAG, "padTop", t); return null; }
    }

    static Modifier height(float dp) {
        try {
            if (HEIGHT == null) {
                for (Method mm : androidx.compose.foundation.layout.SizeKt.class.getMethods()) {
                    if ((mm.getName().equals("height-3ABfNKs") || mm.getName().equals("height_3ABfNKs")) && mm.getParameterTypes().length == 2) { HEIGHT = mm; break; }
                }
            }
            return (Modifier) HEIGHT.invoke(null, androidx.compose.ui.Modifier$Companion.$$INSTANCE, dp);
        } catch (Throwable t) { Log.w(TAG, "height", t); return androidx.compose.ui.Modifier$Companion.$$INSTANCE; }
    }

    /** Before the Alarm section (drawn by AlarmSettingsSection itself, not via Nv109): Spacer with GAP when a card is above
     *  it, 0 dp otherwise. Always exactly one Spacer -> stable structure. */
    static void alarmGap(Composer c, boolean visible) {
        float h = 0f;
        try { h = W.section("alarm", visible); } catch (Throwable ignored) {}
        try { androidx.compose.foundation.layout.OffsetKt.Spacer(c, h > 0f ? height(h) : androidx.compose.ui.Modifier$Companion.$$INSTANCE); } catch (Throwable t) { Log.w(TAG, "alarm gap", t); }
    }

    // =================================================================== (C21) Sampul & video rows
    static final String PS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$PlayerSettingsKt";
    /** Title lambdas (string ids verified in ComposableSingletons$PlayerSettingsKt$$ExternalSyntheticLambda3):
     *  1536882531 animated_artwork, -1539805148 spotify_canvas_title, 206874825 spotify_canvas_connect_hint,
     *  -321525531 video3_mode, 896754086 video3_auto_from_search. */
    static final String[] DELETED = {"lambda$1536882531", "lambda$-1539805148", "lambda$206874825", "lambda$-321525531", "lambda$896754086"};
    private static Set<Object> deleted;

    static synchronized Set<Object> deleted() {
        if (deleted != null) return deleted;
        Set<Object> s = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        for (String n : DELETED) { Object v = Nv109.field(PS, n); if (v != null) s.add(v); }
        deleted = s;
        return s;
    }

    static boolean isDeleted(Object item) {
        if (!(item instanceof Material3SettingsItem)) return false;
        Material3SettingsItem it = (Material3SettingsItem) item;
        Set<Object> d = deleted();
        return d.contains(it.title) || (it.description != null && d.contains(it.description));
    }

    /** Group rows without the 4 deleted Sampul rows (same list object when nothing was removed). */
    public static List dropDeleted(List out) {
        if (out == null || out.isEmpty()) return out;
        try {
            boolean any = false;
            for (Object o : out) if (isDeleted(o)) { any = true; break; }
            if (!any) return out;
            ArrayList<Object> r = new ArrayList<Object>(out.size());
            for (Object o : out) if (!isDeleted(o)) r.add(o);
            return r;
        } catch (Throwable t) { Log.w(TAG, "drop", t); return out; }
    }

    // =================================================================== (C17/C18/C21) locks + one-time defaults
    /** From Nv134.lock (Nv107Lock.lockNow: every start, background thread). */
    static void lock(Context ctx, Map<String, Object> m) {
        for (String k : Nv152SetPure.LOCK_OFF) lockBool(ctx, m, k, false);
        for (String k : Nv152SetPure.LOCK_ON) lockBool(ctx, m, k, true);
        migrate(ctx);
    }

    static void lockBool(Context ctx, Map<String, Object> m, String key, boolean want) {
        Boolean cur = null;
        try { cur = NvPrefs.bool(ctx, key); } catch (Throwable ignored) {}
        Boolean v = Nv152SetPure.lockValue(cur, want);
        if (v != null) m.put(key, v);
    }

    /** C17 + C18, once per install (fresh install = new defaults, update = reset once); the flag is set only after the
     *  DataStore write succeeded, so a failed write is retried at the next start. */
    static void migrate(Context ctx) {
        try {
            SharedPreferences p = NvCtx.prefs();
            if (p == null || p.getBoolean(Nv152SetPure.MIG_FLAG, false)) return;
            boolean ok = NvDs.put(ctx, Nv152SetPure.migration());
            NvPrefs.invalidate();
            if (ok) p.edit().putBoolean(Nv152SetPure.MIG_FLAG, true).commit();
            Log.i(TAG, "152 defaults (hw audio OFF, 6 queue ON) ok=" + ok);
        } catch (Throwable t) { Log.w(TAG, "152 migrate", t); }
    }

    // =================================================================== (C16) Volume: 200% + ∆! Max (Beta)
    static final String K_MAX = "set152_max", K_WARNED = "set152_max_warned";
    static volatile boolean max;
    static volatile boolean maxLoaded;
    static WeakReference<TextView> MAXBTN = new WeakReference<TextView>(null);

    static SharedPreferences sp() { try { return NvSound.sp(); } catch (Throwable t) { return null; } }

    static void loadMax() {
        if (maxLoaded) return;
        try { SharedPreferences p = sp(); if (p != null) max = p.getBoolean(K_MAX, false); maxLoaded = true; } catch (Throwable ignored) {}
    }

    /** Label of the 8th preset (was NvText "snd_max" = Maksimum/Maximum). */
    public static String label200() { return t("set152_200"); }

    /** First line of NvSound.set(II) — every preset tap, knob, slider and the AI volume command: Max ends. */
    public static void onSet() {
        try {
            loadMax();
            if (!max) return;
            max = false;
            SharedPreferences p = sp();
            if (p != null) p.edit().putBoolean(K_MAX, false).apply();
        } catch (Throwable t) { Log.w(TAG, "vol set", t); }
    }

    /**
     * End of NvSound.load() and NvSound.set(II), after gain was computed — the single gain point for preset chips,
     * slider, knob and the AI volume command. (267) Recomputed from the displayed vol/boost (never from the previous
     * gain, so it cannot double-map): labels/percent() stay as displayed, the real gain is mapped by
     * Nv152SetPure.gainFor() (Max -> 5.0; 200 % -> 2.23, capped at Max). Limiter in NvSound$Proc stays; bit-perfect bypass
     * (patch148_bp) returns the buffer untouched before gain is read, so bit-perfect is unaffected.
     */
    public static void applyGain() {
        try {
            loadMax();
            NvSound.gain = Nv152SetPure.gainFor(NvSound.vol, NvSound.boost, max);
        } catch (Throwable t) { Log.w(TAG, "vol gain", t); }
    }

    static void setMax() {
        NvSound.set(100, 100);   // ends a previous Max, same base as the 200% preset
        max = true;
        maxLoaded = true;
        try { SharedPreferences p = sp(); if (p != null) p.edit().putBoolean(K_MAX, true).apply(); } catch (Throwable ignored) {}
        applyGain();
    }

    /** volPage, after the 2 preset rows were built: a 3rd row with the Max button alone in the centre. */
    public static void addMax(final Activity a, LinearLayout grid, final Runnable refresh) {
        try {
            loadMax();
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_HORIZONTAL);
            row.setWeightSum(4f);
            final TextView b = NvSound.tab(a, t("set152_max"));
            b.setTextSize(13f);
            b.setSingleLine(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, (int) NvSound.dp(a, 40f), 1.6f);
            int m = (int) NvSound.dp(a, 4f);
            lp.setMargins(m, m, m, m);
            row.addView(b, lp);
            MAXBTN = new WeakReference<TextView>(b);
            NvSound.chip(b, max);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { onMaxTap(a, refresh); }
            });
            grid.addView(row);
        } catch (Throwable t) { Log.w(TAG, "vol add max", t); }
    }

    static void onMaxTap(Activity a, final Runnable refresh) {
        try {
            SharedPreferences p = sp();
            if (p != null && p.getBoolean(K_WARNED, false)) { setMax(); run(refresh); return; }
            Nv158Set.showThemed(Nv158Set.builder(a)   // r7-set #10: app theme, not stock dialog
                    .setTitle(t("set152_warn_t"))
                    .setMessage(t("set152_warn_m"))
                    .setPositiveButton(t("set152_warn_ok"), new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int w) {
                            try { SharedPreferences q = sp(); if (q != null) q.edit().putBoolean(K_WARNED, true).apply(); } catch (Throwable ignored) {}
                            setMax();
                            run(refresh);
                        }
                    })
                    .setNegativeButton(t("set152_cancel"), null)
                    .create(), a);
        } catch (Throwable t) { Log.w(TAG, "vol max tap", t); }
    }

    static void run(Runnable r) { try { if (r != null) r.run(); } catch (Throwable t) { Log.w(TAG, "vol refresh", t); } }

    /** volPage refresh, right after the knob number was set: "[¿]" while Max is on. */
    public static void knob(TextView tv) {
        try {
            loadMax();
            if (tv != null && max) tv.setText(Nv152SetPure.label(String.valueOf(tv.getText()), true, t("set152_knob")));
        } catch (Throwable t) { Log.w(TAG, "vol knob", t); }
    }

    /** volPage refresh, after the 8 preset chips: while Max is on none of them is selected, the Max button is. */
    public static void chips(TextView[] chips) {
        try {
            loadMax();
            if (max && chips != null) for (TextView c : chips) if (c != null) NvSound.chip(c, false);
            TextView b = MAXBTN.get();
            if (b != null) NvSound.chip(b, max);
        } catch (Throwable t) { Log.w(TAG, "vol chips", t); }
    }
}
