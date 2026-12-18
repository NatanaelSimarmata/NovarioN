package com.novarion.app.nv;

import android.util.Log;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.GapComposer;
import com.metrolist.music.ui.component.Material3SettingsGroupKt;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * 1.22 vc35 task 3: Pengaturan › Tampilan + Pemutar dan audio, visibly regrouped, CRASH-SAFE.
 *
 * vc33 deferred groups (crash), vc34 matched groups by comparing the header text with
 * Context.getString (app-locale vs system-locale mismatch -> never matched, nothing changed).
 * Now: each original Material3SettingsGroup call is recognised by its ROWS (title lambda identity),
 * and is drawn IN PLACE as one or more sub-sections with clear headers. Every call always opens
 * and closes the same replace groups (fixed keys) whether a sub-section is empty or not.
 * Rows never move to another original call (that was the unsafe part); nothing is lost (unplanned
 * rows go to the call's fallback section), nothing is drawn twice.
 */
public final class Nv135Set {
    static final String TAG = "Nv135Set";
    static final String AS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$AppearanceSettingsKt";
    static final String PS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$PlayerSettingsKt";

    static {
        Nv105T.p("s135_theme", "Theme & colours", "Tema & warna", "Thème et couleurs", "Téma és színek", "テーマと色", "主題與顏色");
        Nv105T.p("s135_nav", "Navigation & layout", "Navigasi & tata letak", "Navigation et mise en page", "Navigáció és elrendezés", "ナビゲーションとレイアウト", "導覽與版面");
        Nv105T.p("s135_plook", "Player style", "Gaya pemutar", "Style du lecteur", "Lejátszó stílusa", "プレーヤーのスタイル", "播放器風格");
        Nv105T.p("s135_cover", "Cover & gestures", "Sampul & gestur", "Pochette et gestes", "Borító és gesztusok", "カバーとジェスチャー", "封面與手勢");
        Nv105T.p("s135_screen", "Screen & display", "Layar & tampilan", "Écran et affichage", "Képernyő és megjelenítés", "画面と表示", "螢幕與顯示");
        Nv105T.p("s135_play", "Playback & sound", "Pemutaran & suara", "Lecture et son", "Lejátszás és hang", "再生とサウンド", "播放與聲音");
        Nv105T.p("s135_cross", "Crossfade & transitions", "Crossfade & transisi", "Fondu et transitions", "Áttűnés és átmenetek", "クロスフェードと切替", "交叉淡化與轉場");
        Nv105T.p("s135_queue", "Queue & autoplay", "Antrean & putar otomatis", "File d’attente et lecture auto", "Várólista és automatikus lejátszás", "キューと自動再生", "佇列與自動播放");
        Nv105T.p("s135_shuffle", "Shuffle & repeat", "Acak & ulang", "Aléatoire et répétition", "Keverés és ismétlés", "シャッフルとリピート", "隨機與重複");
        Nv105T.p("s135_look", "Player look", "Tampilan pemutar", "Aspect du lecteur", "Lejátszó megjelenése", "プレーヤーの見た目", "播放器外觀");
        Nv105T.p("s135_ctrl", "Controls & devices", "Kontrol & perangkat", "Commandes et appareils", "Vezérlés és eszközök", "操作とデバイス", "控制與裝置");
        Nv105T.p("s135_sleep", "Sleep timer", "Timer tidur", "Minuterie de sommeil", "Elalvási időzítő", "スリープタイマー", "睡眠定時器");
    }

    /** One original group call: sections (header key + planned rows), fallback section for unplanned rows. */
    static final class Plan {
        final String cls; final String[] detect; final String[] keys; final String[][] rows; final int fallback; final int id;
        Plan(int id, String cls, String[] detect, String[] keys, String[][] rows, int fallback) {
            this.id = id; this.cls = cls; this.detect = detect; this.keys = keys; this.rows = rows; this.fallback = fallback;
        }
    }

    // ---- Tampilan (AppearanceSettings) -------------------------------------------------------------
    static final Plan AS_THEME = new Plan(1, AS,
            new String[]{"lambda$-988644228", "lambda$-1518450829", "lambda$2099986583", "lambda$-69325105", "lambda$-421132940", "lambda$-1166642994"},
            new String[]{"s135_theme", "s135_nav"},
            new String[][]{
                    {"lambda$-988644228", "lambda$-1166642994", "lambda$-421132940", "lambda$2099986583", "lambda$-326828680", "lambda$1867807098", "lambda$-1329842309", "lambda$-42258397", "lambda$-366266780"},
                    {"lambda$-1518450829", "lambda$-69325105", "lambda$-1424146569", "lambda$676184949", "lambda$1773502838"}},
            0);
    static final Plan AS_PLAYER = new Plan(2, AS,
            new String[]{"lambda$-1916479928", "lambda$-1431843097", "lambda$1893850537", "lambda$22067396", "lambda$1409213706", "lambda$-947206266", "lambda$-462569435"},
            new String[]{"s135_plook", "s135_cover"},
            new String[][]{
                    {"lambda$-1268330971", "lambda$924576875", "lambda$1409213706", "lambda$-947206266", "lambda$-462569435"},
                    {"lambda$-1916479928", "lambda$-1431843097", "lambda$1893850537", "lambda$22067396"}},
            0);
    static final Plan AS_MISC = new Plan(3, AS,
            new String[]{"lambda$-1965926824", "lambda$1867940315", "lambda$268630690", "lambda$2038296660", "lambda$1037240789"},
            new String[]{"s135_screen"},
            new String[][]{{"lambda$-1965926824", "lambda$2038296660", "lambda$1037240789", "lambda$1867940315", "lambda$268630690"}},
            0);

    // ---- Pemutar dan audio (PlayerSettings) ---------------------------------------------------------
    static final Plan PS_PLAYER = new Plan(4, PS,
            new String[]{"lambda$525426267", "lambda$732003455", "lambda$583408540", "lambda$1125882508", "lambda$699373086", "lambda$815337632"},
            new String[]{"s135_play", "s135_cross"},
            new String[][]{
                    {"lambda$525426267", "lambda$-1628091228", "lambda$1726567610", "lambda$583408540", "lambda$1125882508", "lambda$1958496702", "lambda$699373086", "lambda$641390813", "lambda$989284451"},
                    {"lambda$732003455", "lambda$815337632", "lambda$891666615", "lambda$873319905", "lambda$2132443521"}},
            0);
    static final Plan PS_SLEEP = new Plan(5, PS,
            new String[]{"lambda$1769201549", "lambda$1125277572", "lambda$1011667077", "lambda$898056582"},
            new String[]{"s135_sleep"},
            new String[][]{{"lambda$1769201549", "lambda$1125277572", "lambda$1011667077", "lambda$898056582"}},
            0);
    static final Plan PS_QUEUE = new Plan(6, PS,
            new String[]{"lambda$1767270206", "lambda$-1309417473", "lambda$-91137856", "lambda$1127141761", "lambda$-731266301"},
            new String[]{"s135_queue", "s135_shuffle"},
            new String[][]{
                    {"lambda$1767270206", "lambda$-91137856", "lambda$-1309417473", "lambda$-1371394746", "lambda$-1202143161", "lambda$-153115129", "lambda$-225399634", "lambda$41048144"},
                    {"lambda$1127141761", "lambda$-731266301", "lambda$1705292933", "lambda$-1177231473"}},
            0);
    static final Plan PS_MISC = new Plan(7, PS,
            new String[]{"lambda$-1477827875", "lambda$-259548258", "lambda$958731359", "lambda$-899676703", "lambda$1536882531", "lambda$318602914"},
            new String[]{"s135_look", "s135_ctrl"},
            new String[][]{
                    {"lambda$1536882531", "lambda$-1539805148", "lambda$206874825", "lambda$-2117956320", "lambda$318602914"},
                    {"lambda$958731359", "lambda$-259548258", "lambda$-899676703", "lambda$-1477827875"}},
            1);

    static final Plan[] PLANS = {AS_THEME, AS_PLAYER, AS_MISC, PS_PLAYER, PS_SLEEP, PS_QUEUE, PS_MISC};

    static Object f(String cls, String n) { return Nv134.field(cls, n); }

    static int hits(List l, String cls, String[] names) {
        if (l == null) return 0;
        Set<Object> s = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        for (String n : names) { Object v = f(cls, n); if (v != null) s.add(v); }
        int k = 0;
        for (Object o : l) if (o instanceof Material3SettingsItem && s.contains(((Material3SettingsItem) o).title)) k++;
        return k;
    }

    static Plan match(List out) {
        Plan best = null; int bh = 0;
        for (Plan p : PLANS) { int h = hits(out, p.cls, p.detect); if (h > bh) { bh = h; best = p; } }
        return best;
    }

    /** Sections for this call (lists built BEFORE any Compose group is opened). */
    @SuppressWarnings("unchecked")
    static ArrayList<Object>[] split(Plan p, List out) {
        ArrayList<Object>[] sec = new ArrayList[p.keys.length];
        for (int i = 0; i < sec.length; i++) sec[i] = new ArrayList<Object>();
        Set<Object> used = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        for (int s = 0; s < p.rows.length; s++) for (String n : p.rows[s]) {
            Object v = f(p.cls, n);
            if (v == null) continue;
            for (Object o : out) if (!used.contains(o) && o instanceof Material3SettingsItem && ((Material3SettingsItem) o).title == v) { sec[s].add(o); used.add(o); }
        }
        // unplanned rows: keep their relative order, in the fallback section (nothing lost)
        for (Object o : out) if (!used.contains(o)) { sec[p.fallback].add(o); used.add(o); }
        return sec;
    }

    /** Plain, non-clickable sub-section label row (no icon, no action) drawn inside the same group card. */
    static Object labelRow(final String text) {
        kotlin.jvm.functions.Function2 ti = new kotlin.jvm.functions.Function2() {
            public Object invoke(Object c, Object i) {
                com.novarion.app.nvc.NvC.text(text, (Composer) c);
                return kotlin.Unit.INSTANCE;
            }
        };
        return new Material3SettingsItem(null, ti, null, (androidx.compose.runtime.internal.ComposableLambdaImpl) null, false, false, true, null, 0);
    }

    static final java.util.Map<String, Object> LABELS = new java.util.HashMap<String, Object>();
    static Object label(String text) {
        synchronized (LABELS) {
            Object o = LABELS.get(text);
            if (o == null) { o = labelRow("\u25B8 " + text.toUpperCase(java.util.Locale.ROOT)); LABELS.put(text, o); }
            return o;
        }
    }

    /**
     * From Nv134.group (normal mode). true = drawn here.
     * vc36: EXACTLY ONE Material3SettingsGroup call with the caller's (m, c, a, b) - the composable shape is identical to
     * the original path (no extra replace groups, no spacers, no reflection composables). Organisation = renamed header
     * (first section) + reordered rows + plain label rows for the following sections, all inside the same card.
     * (vc35 drew nested groups + several cards + spacers per call -> "Cannot end node insertion" crash.)
     */
    public static boolean group(String title, List out, androidx.compose.ui.Modifier m, Composer c, int a, int b) {
        if (out == null || out.isEmpty()) return false;
        String head; ArrayList<Object> rows;
        try {
            Plan p = match(out);
            if (p == null) return false;
            ArrayList<Object>[] sec = split(p, out);
            rows = new ArrayList<Object>(out.size() + sec.length);
            head = null;
            for (int i = 0; i < sec.length; i++) {
                if (sec[i].isEmpty()) continue;
                String h = Nv105T.t(p.keys[i]);
                if (h == null || h.equals(p.keys[i])) h = title;
                if (head == null) head = h; else rows.add(label(h));
                rows.addAll(sec[i]);
            }
            if (head == null) return false;
            int real = 0; for (Object o : rows) if (!LABELS.containsValue(o)) real++;
            if (real != out.size()) { Log.w(TAG, "row count mismatch " + real + "/" + out.size()); return false; }   // never lose/duplicate
        } catch (Throwable t) { Log.w(TAG, "plan", t); return false; }
        Material3SettingsGroupKt.Material3SettingsGroup(head, rows, m, c, a, b);
        return true;
    }
}
