package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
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
 * NovarioN 1.23 r6 #4 (worker set): Pengaturan › Tampilan rows "Ukuran tampilan" + "Mode" (end of the Tampilan theme group,
 * the group that holds "Ikon aplikasi"). One row each, never twice.
 *  - Ukuran tampilan 85/100/125/150 %: r13 recalibration — 100 % = the old 125 % look (density 1.0625, also the
 *    fresh-install default and the Efisien lock), 85 % = old 100 % (0.85), 125 % = old 150 %, 150 % = new larger
 *    step. Saved pre-r13 choices migrate one step down (migrate164) so the look does not jump. MainActivity's own
 *    rememberPreference(DensityScaleKey) re-provides LocalDensity live.
 *  - Mode: Nv157Mode (central API). Glass/blur and iOS motion prefs follow it through Nv107Lock.
 */
public final class Nv157Set {
    private Nv157Set() {}

    static final String TAG = "NvSet157";
    static final String K_SIZE = "nv157_size";
    // r13 recalibration (NOTES-164): one-time migration flag + legacy flag for migrated old-85 users.
    static final String K_MIG164 = "nv164_size_mig";
    static final String K_LEGACY85 = "nv164_size_legacy85";
    static final String AS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$AppearanceSettingsKt";

    static {
        Nv105T.p("set157_size", "Display size", "Ukuran tampilan", "Taille d'affichage", "Megjelenítési méret", "表示サイズ", "顯示大小");
        Nv105T.p("set157_size_d", "Size of text and controls in the app", "Ukuran teks dan tombol di aplikasi", "Taille du texte et des commandes dans l'app", "A szöveg és a vezérlők mérete az alkalmazásban", "アプリ内の文字とボタンの大きさ", "應用程式內文字與按鈕的大小");
        Nv105T.p("set157_size_now", "Current look", "Tampilan saat ini", "Aspect actuel", "Jelenlegi megjelenés", "現在の見た目", "目前外觀");
        Nv105T.p("set157_size_small", "Smaller", "Lebih kecil", "Plus petit", "Kisebb", "小さめ", "較小");
        Nv105T.p("set157_size_big", "Larger", "Lebih besar", "Plus grand", "Nagyobb", "大きめ", "較大");
        Nv105T.p("set157_size_huge", "Largest", "Paling besar", "Le plus grand", "Legnagyobb", "最大", "最大");
        Nv105T.p("set157_mode", "Mode", "Mode", "Mode", "Mód", "モード", "模式");
        Nv105T.p("set157_eff", "Efficient", "Efisien", "Économe", "Takarékos", "省電力", "省電");
        Nv105T.p("set157_eff_d", "60 Hz, fewer animations, no blur, lighter images, no early loading of the next song. Display size locked at 100%, Waves and Dynamic Island off, your last theme stays (video/live themes become Blue Frost), Clasic view only (all restored in Neutral).",
                "60 Hz, animasi lebih sedikit, tanpa blur, gambar lebih ringan, lagu berikutnya tidak dimuat lebih awal. Ukuran tampilan terkunci 100%, Waves dan Dynamic Island mati, tema terakhirmu tetap dipakai (tema video/live menjadi Blue Frost), tampilan Clasic saja (semua kembali seperti semula di Netral).",
                "60 Hz, moins d'animations, sans flou, images plus légères, pas de préchargement du titre suivant. Taille verrouillée à 100 %, Waves et Dynamic Island désactivés, ton dernier thème reste (les thèmes vidéo/live deviennent Blue Frost), vue Vinyle uniquement (tout est restauré en Neutre).",
                "60 Hz, kevesebb animáció, elmosás nélkül, könnyebb képek, a következő dal nem töltődik előre. Megjelenítési méret 100%-on zárolva, Waves és Dynamic Island kikapcsolva, az utolsó témád marad (a videós/élő témák Blue Frost lesznek), csak Bakelit nézet (Semlegesben minden visszaáll).",
                "60 Hz、アニメーション控えめ、ぼかしなし、軽い画像、次の曲を先読みしない。表示サイズは100%でロック、WavesとDynamic Islandはオフ、最後のテーマのまま(動画/ライブテーマはBlue Frost)、レコード表示のみ（標準で全て復元）。",
                "60 Hz、較少動畫、無模糊、較輕量的圖片、不預先載入下一首。顯示大小鎖定100%，Waves與Dynamic Island關閉、保留上次主題(影片/動態主題變Blue Frost)、僅唱片檢視（標準模式會全部還原）。");
        Nv105T.p("set157_neu", "Neutral", "Netral", "Neutre", "Semleges", "標準", "標準");
        Nv105T.p("set157_neu_d", "Balanced, as before: the phone decides the refresh rate",
                "Seimbang, seperti biasa: refresh rate diatur ponsel",
                "Équilibré, comme avant : le téléphone choisit la fréquence",
                "Kiegyensúlyozott, mint eddig: a frissítést a telefon dönti el",
                "バランス型（従来どおり）：リフレッシュレートは端末が決定",
                "平衡（與以往相同）：更新率由手機決定");
        Nv105T.p("set157_tur", "Turbo", "Turbo", "Turbo", "Turbó", "ターボ", "極速");
        Nv105T.p("set157_tur_d", "Highest refresh rate, next songs prepared earlier, sharper images, full animations (uses more battery)",
                "Refresh rate tertinggi, lagu berikutnya disiapkan lebih awal, gambar lebih tajam, animasi penuh (lebih boros baterai)",
                "Fréquence maximale, titres suivants préparés plus tôt, images plus nettes, animations complètes (plus de batterie)",
                "Legmagasabb frissítés, a következő dalok korábban készülnek elő, élesebb képek, teljes animációk (több akkumulátor)",
                "最高リフレッシュレート、次の曲を早めに準備、より鮮明な画像、フルアニメーション（電池消費増）",
                "最高更新率、提早準備下一首、更清晰的圖片、完整動畫（較耗電）");
    }

    static String t(String k) { return Nv105T.t(k); }

    // ------------------------------------------------------------------ Ukuran tampilan
    static SharedPreferences sp() { return NvCtx.prefs(); }

    static volatile int sizeCache = -1; static volatile long sizeCacheAt; static volatile boolean legacyCache;
    public static int sizePct() {
        long now = System.currentTimeMillis();   // r23 task 4: TTL cache, no prefs+migration check per frame
        if (sizeCache > 0 && now - sizeCacheAt < 2000) return sizeCache;
        migrate164();
        int v = Nv157SetPure.SIZE_DEFAULT;
        try { SharedPreferences p = sp(); if (p != null) { v = Nv157SetPure.sizeOrDefault(p.getInt(K_SIZE, Nv157SetPure.SIZE_DEFAULT)); legacyCache = p.getBoolean(K_LEGACY85, false); } } catch (Throwable ignored) {}
        sizeCache = v; sizeCacheAt = now; return v;
    }

    /** Migrated old-85 user: label reads 85 % but the exact pre-r13 85 % density is kept until they pick a step. */
    static boolean legacy85() { sizePct(); return legacyCache; }   // r23: shares the TTL cache

    /**
     * r13 one-time migration (idempotent, K_MIG164). Existing install: saved choice (and the Efisien
     * snapshot size, if any) move one step down so the look is unchanged; no saved choice means the
     * user was on the old 100 % default, so 85 % is written. Fresh install / fresh login (no pre-r13
     * marker): default = new 100 % (old 125 % look), written explicitly.
     * "Existing" markers are all written before r13 and none is written before this runs on a fresh
     * r13 install: Nv158Set.init calls this from Nv105.init BEFORE the t8_def_v110 default-theme block
     * and before Nv107Lock.apply, so a fresh install has none of them yet.
     */
    public static void migrate164() {
        try {
            SharedPreferences p = sp();
            if (p == null || p.getBoolean(K_MIG164, false)) return;
            boolean existing = p.getBoolean("t8_def_v110", false) || p.getBoolean("t107_lyrics_def", false)
                    || p.contains(K_SIZE) || p.contains("nv158_pre_size") || p.contains("nv157_mode");
            SharedPreferences.Editor e = p.edit();
            if (existing) {
                int old = p.contains(K_SIZE) ? p.getInt(K_SIZE, 100) : 100;   // absent = old 100 % default look
                e.putInt(K_SIZE, Nv157SetPure.migrateOldSize(old));
                e.putBoolean(K_LEGACY85, Nv157SetPure.migrateOldLegacy(old));
                if (p.contains("nv158_pre_size")) {
                    int pre = p.getInt("nv158_pre_size", 100);
                    e.putInt("nv158_pre_size", Nv157SetPure.migrateOldSize(pre));
                    e.putBoolean("nv158_pre_legacy85", Nv157SetPure.migrateOldLegacy(pre));
                }
                Log.i(TAG, "r13 size migration: existing, old=" + old + " -> " + Nv157SetPure.migrateOldSize(old)
                        + (Nv157SetPure.migrateOldLegacy(old) ? " (legacy 85 density kept)" : ""));
            } else {
                e.putInt(K_SIZE, Nv157SetPure.SIZE_DEFAULT);   // fresh: new 100 % (old 125 % look)
                e.putBoolean(K_LEGACY85, false);
                Log.i(TAG, "r13 size migration: fresh install, default new 100%");
            }
            e.putBoolean(K_MIG164, true);
            e.commit();
        } catch (Throwable t) { Log.w(TAG, "migrate164", t); }
    }

    /** Value Nv134.lock keeps in DataStore density_scale_factor (new 100 % = 1.0625 = old 125 % look).
     *  r7-set #8 + r13: Efisien forces new 100 % (same look as the old 125 % lock; saved choice kept,
     *  restored when leaving Efisien). Legacy old-85 density applies only outside Efisien. */
    public static float density() {
        int eff = Nv158SetPure.effectiveSize(Nv157Mode.mode(), sizePct());
        float base = (eff == 85 && legacy85()) ? Nv157SetPure.LEGACY_85_DENSITY : Nv157SetPure.density(eff);
        // r21: Kepadatan tampilan (Rapat/Nyaman/Lega) multiplies Ukuran tampilan; default Nyaman = x1.0 (unchanged)
        try { return base * Nv174UiPure.densityFactor(Nv174Ui.densityMode()); } catch (Throwable ignored) { return base; }
    }

    public static int effectiveSizePct() { return Nv158SetPure.effectiveSize(Nv157Mode.mode(), sizePct()); }

    static String sizeLabel(int pct) {
        String w = pct == 85 ? t("set157_size_small") : pct == 125 ? t("set157_size_big") : pct == 150 ? t("set157_size_huge") : t("set157_size_now");
        return pct + "% · " + w;
    }

    static String modeName(int m) { return m == Nv157SetPure.EFISIEN ? t("set157_eff") : m == Nv157SetPure.TURBO ? t("set157_tur") : t("set157_neu"); }
    static String modeDesc(int m) { return m == Nv157SetPure.EFISIEN ? t("set157_eff_d") : m == Nv157SetPure.TURBO ? t("set157_tur_d") : t("set157_neu_d"); }

    // ------------------------------------------------------------------ apply
    /** Re-run the start-up lock (writes density_scale_factor / glassBlur / glassLens / iosMotion only where they differ). */
    static void relock() {
        final Context c = NvCtx.ctx();
        if (c == null) return;
        try { NvUtil.NET.execute(new Runnable() { public void run() { Nv107Lock.lockNow(c); } }); } catch (Throwable t) { Log.w(TAG, "relock", t); }
    }

    static final ParcelableSnapshotMutableFloatState VER = new ParcelableSnapshotMutableFloatState(0f);
    static void changed() { try { VER.setFloatValue(VER.getFloatValue() + 1f); } catch (Throwable ignored) {} }

    static void chooseSize(final Activity a) {
        if (a == null) return;
        if (Nv158Set.locked()) { Nv158Set.toastLocked(); return; }   // r7-set #8
        final int[] s = Nv157SetPure.SIZES;
        String[] items = new String[s.length];
        for (int i = 0; i < s.length; i++) items[i] = sizeLabel(s[i]);
        // r7-set #10: themed sheet (was plain-white AlertDialog)
        Nv158Set.choice(a, t("set157_size"), items, null, Nv157SetPure.sizeIndex(sizePct()), new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w < 0 || w >= s.length) return;
                if (s[w] == sizePct() && !legacy85()) return;   // legacy old-85: tapping 85% applies the real new 85% step
                try { sp().edit().putInt(K_SIZE, s[w]).putBoolean(K_LEGACY85, false).apply(); } catch (Throwable t) { Log.w(TAG, "size", t); }
                changed();
                relock();
            }
        });
    }

    static CharSequence twoLine(String title, String sub) {
        SpannableStringBuilder b = new SpannableStringBuilder();
        b.append(title);
        b.setSpan(new StyleSpan(Typeface.BOLD), 0, title.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        b.append("\n");
        int st = b.length();
        b.append(sub);
        b.setSpan(new RelativeSizeSpan(0.82f), st, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return b;
    }

    static void chooseMode(final Activity a) {
        if (a == null) return;
        final int[] order = {Nv157SetPure.EFISIEN, Nv157SetPure.NETRAL, Nv157SetPure.TURBO};
        String[] items = new String[order.length];
        String[] subs = new String[order.length];
        int sel = 1;
        int cur = Nv157Mode.mode();
        for (int i = 0; i < order.length; i++) { items[i] = modeName(order[i]); subs[i] = modeDesc(order[i]); if (order[i] == cur) sel = i; }
        // r7-set #10 themed sheet; #8 transition (snapshot/force/restore) in Nv158Set.setMode
        Nv158Set.choice(a, t("set157_mode"), items, subs, sel, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w < 0 || w >= order.length || order[w] == Nv157Mode.mode()) return;
                Nv158Set.setMode(a, order[w]);
            }
        });
    }

    static Activity act() {
        Activity a = null;
        try { a = Nv137Di.top(); } catch (Throwable ignored) {}
        if (a == null) try { a = NvCtx.activity(); } catch (Throwable ignored) {}
        return a;
    }

    // ------------------------------------------------------------------ rows
    private static List<Object> rows;
    private static int builtMode = -1;   // r7-set #8
    private static String lastLog;

    interface Desc { String get(); }

    static Function2 text(final String key) {
        return new Function2() { public Object invoke(Object c, Object i) { com.novarion.app.nvc.NvC.text(t(key), (Composer) c); return Unit.INSTANCE; } };
    }

    static Function2 live(final Desc d) {
        return new Function2() {
            public Object invoke(Object c, Object i) {
                try { VER.getFloatValue(); } catch (Throwable ignored) {}
                String s;
                try { s = d.get(); } catch (Throwable t) { s = ""; }
                com.novarion.app.nvc.NvC.text(s, (Composer) c);
                return Unit.INSTANCE;
            }
        };
    }

    static Function0 click(final Runnable r) {
        return new Function0() { public Object invoke() { try { r.run(); } catch (Throwable t) { Log.w(TAG, "row click", t); } return Unit.INSTANCE; } };
    }

    /** true = this group is the Tampilan theme group (holds "Ikon aplikasi", the theme row or the waves picker). */
    static boolean isThemeGroup(List out) {
        Object themeMark = Nv109.field(AS, "lambda$-1329842309");   // Nv147Ic.THEME_MARKS
        for (Object o : out) {
            if (!(o instanceof Material3SettingsItem)) continue;
            Material3SettingsItem it = (Material3SettingsItem) o;
            if (themeMark != null && it.title == themeMark) return true;
            try { if (Nv109W.isWavesTitle(it.title)) return true; } catch (Throwable ignored) {}
            if (it.onClick != null && it.onClick.getClass().getName().startsWith("com.novarion.app.nv.Nv147Ic")) return true;
            if (it.title != null && it.title.getClass().getName().startsWith("com.novarion.app.nv.Nv147Ic")) return true;
        }
        return false;
    }

    /** Hook in Nv109 (after Nv137Hub.addTampilan): our two rows at the end of the Tampilan theme group, never twice. */
    public static void add(List<Object> out) {
        if (out == null || out.isEmpty()) return;
        try {
            if (Nv109.mode != Nv109.MODE_NORMAL && Nv109.mode != Nv109.MODE_TAMPILAN) return;
            Painter icon = null;
            for (Object o : out) {
                if (rows != null && rows.contains(o)) return;   // already here
                if (icon == null && o instanceof Material3SettingsItem && ((Material3SettingsItem) o).icon != null) icon = ((Material3SettingsItem) o).icon;
            }
            if (!isThemeGroup(out)) return;
            if (rows != null && builtMode != Nv157Mode.mode()) rows = null;   // r7-set #8: locked state follows Mode
            if (rows == null) { rows = build(icon); builtMode = Nv157Mode.mode(); }
            out.addAll(rows);
            String msg = "set157 rows @" + (out.size() - rows.size()) + "/" + out.size();
            if (!msg.equals(lastLog)) { lastLog = msg; Log.i(TAG, msg); }
        } catch (Throwable t) { Log.w(TAG, "add", t); }
    }

    static List<Object> build(Painter icon) {
        List<Object> l = new ArrayList<Object>();
        // r7-set #8: dimmed + locked note in Efisien (click still explains via chooseSize guard if enabled rendering allows)
        l.add(new Material3SettingsItem(icon, text("set157_size"), live(new Desc() { public String get() {
            if (Nv158Set.locked()) return sizeLabel(effectiveSizePct()) + " · " + Nv158Set.lockedNote();
            return sizeLabel(sizePct()) + " · " + t("set157_size_d");
        } }), (ComposableLambdaImpl) null, false, false, !Nv158Set.locked(), click(new Runnable() { public void run() { chooseSize(act()); } }), 0));
        l.add(new Material3SettingsItem(icon, text("set157_mode"), live(new Desc() { public String get() {
            int m = Nv157Mode.mode();
            return modeName(m) + " · " + modeDesc(m);
        } }), (ComposableLambdaImpl) null, false, false, true, click(new Runnable() { public void run() { chooseMode(act()); } }), 0));
        return l;
    }
}
