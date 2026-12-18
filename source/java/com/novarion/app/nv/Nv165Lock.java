package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.ParcelableSnapshotMutableFloatState;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.graphics.painter.Painter;
import androidx.media3.exoplayer.ExoPlayerImpl;
import com.metrolist.music.db.entities.LyricsEntity;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.util.ArrayList;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function2;

/**
 * NovarioN 1.23 r14 (worker J, Nova 18:06): lock-screen lyrics translation + animation.
 * Surface found: LockScreenLyricsActivity is our OWN Activity shown over the lock screen
 * (setShowWhenLocked, Compose lyrics + player card), NOT a notification/MediaSession surface.
 * So a real interactive translate button CAN live on it: attach() (hooked at the end of its
 * onCreate by patch165_locklyr.py) adds a small overlay — a 🌐 toggle button (top-end) and a
 * translated-current-line pill (bottom centre). The Compose lyrics themselves are untouched.
 * Translation reuses the existing pipeline: Nv151LyFx.poll (stored translation matching the
 * chosen translateLanguage/translateMode, else LyricsTranslationHelper.translateLyrics with
 * the app's provider/key/model prefs). Turning the toggle ON also sets the Nv159Pl latch, the
 * same state as tapping translate in the lyrics sheet; OFF only hides our pill (the player's
 * own translation state is preserved). Defaults preserve current behaviour: translation OFF,
 * animation Pudar (only affects the new pill). No new permissions.
 * Animation options apply to the translated line's entrance (labelled honestly in settings):
 * Tanpa animasi / Pudar / Geser naik / Pop / Karaoke kata (word-by-word highlight).
 * Settings rows live in Pengaturan › Lirik dan terjemahan (Nv109 MODE_LYRICS group).
 */
public final class Nv165Lock {
    private Nv165Lock() {}

    static final String TAG = "Nv165Lock";
    static final String K_ON = "nv165_lock_tr";
    static final String K_ANIM = "nv165_lock_anim";
    static final String[] ANIM_KEYS = {"lk165_a_none", "lk165_a_fade", "lk165_a_slide", "lk165_a_pop", "lk165_a_kara"};

    static {
        Nv105T.p("lk165_tr", "Lock-screen translation", "Terjemahan layar kunci", "Traduction écran verrouillé", "Fordítás zárolt képernyőn", "ロック画面の翻訳", "鎖定畫面翻譯");
        Nv105T.p("lk165_tr_d", "Translated line on the lock-screen lyrics (🌐 button there too)", "Baris terjemahan di lirik layar kunci (ada tombol 🌐 juga di sana)", "Ligne traduite sur les paroles verrouillées (bouton 🌐 aussi)", "Fordított sor a zárolt dalszövegen (🌐 gomb is ott)", "ロック画面歌詞に翻訳行（🌐ボタンも）", "鎖定畫面歌詞顯示翻譯行（也有 🌐 按鈕）");
        Nv105T.p("lk165_anim", "Lock-screen lyric animation", "Animasi lirik layar kunci", "Animation paroles verrouillées", "Zárolt dalszöveg animáció", "ロック画面歌詞アニメーション", "鎖定畫面歌詞動畫");
        Nv105T.p("lk165_anim_d", "Entrance of the translated line", "Munculnya baris terjemahan", "Entrée de la ligne traduite", "A fordított sor megjelenése", "翻訳行の表示", "翻譯行的出現方式");
        Nv105T.p("lk165_on", "On", "Aktif", "Activé", "Be", "オン", "開啟");
        Nv105T.p("lk165_off", "Off", "Mati", "Désactivé", "Ki", "オフ", "關閉");
        Nv105T.p("lk165_a_none", "No animation", "Tanpa animasi", "Sans animation", "Animáció nélkül", "アニメーションなし", "無動畫");
        Nv105T.p("lk165_a_fade", "Fade", "Pudar", "Fondu", "Elhalványulás", "フェード", "淡入");
        Nv105T.p("lk165_a_slide", "Slide up", "Geser naik", "Glisser vers le haut", "Felcsúszás", "スライドアップ", "上滑");
        Nv105T.p("lk165_a_pop", "Pop", "Pop", "Pop", "Pop", "ポップ", "彈出");
        Nv105T.p("lk165_a_kara", "Word karaoke", "Karaoke kata", "Karaoké mot à mot", "Szavankénti karaoke", "単語カラオケ", "逐字卡拉OK");
        Nv105T.p("lk165_btn", "Translate lock-screen lyrics", "Terjemahkan lirik layar kunci", "Traduire les paroles verrouillées", "Zárolt dalszöveg fordítása", "ロック画面歌詞を翻訳", "翻譯鎖定畫面歌詞");
    }

    static String t(String k) { return Nv105T.t(k); }
    static SharedPreferences sp() { return NvCtx.prefs(); }

    public static boolean on() {
        try { SharedPreferences p = sp(); return p != null && p.getBoolean(K_ON, false); } catch (Throwable e) { return false; }
    }

    public static int anim() {
        try { SharedPreferences p = sp(); return Nv165LockPure.anim(p == null ? -1 : p.getInt(K_ANIM, Nv165LockPure.ANIM_DEFAULT)); }
        catch (Throwable e) { return Nv165LockPure.ANIM_DEFAULT; }
    }

    static void setOn(boolean v) {
        try { sp().edit().putBoolean(K_ON, v).apply(); } catch (Throwable e) { Log.w(TAG, "setOn", e); }
        if (v) latchCurrent();
        changed();
    }

    /** Same state as tapping translate in the lyrics sheet, so Nv151LyFx wants translation. */
    static void latchCurrent() {
        try {
            String id = songId();
            if (id != null) { Nv159Pl.latchId = id; Nv159Pl.clearedId = null; }
        } catch (Throwable e) { Log.w(TAG, "latch", e); }
    }

    static String songId() {
        try {
            ExoPlayerImpl p = Nv119Menu.player();
            if (p != null && p.getCurrentMediaItem() != null) return p.getCurrentMediaItem().mediaId;
        } catch (Throwable ignored) {}
        return null;
    }

    // ------------------------------------------------------------------ settings rows
    static final ParcelableSnapshotMutableFloatState VER = new ParcelableSnapshotMutableFloatState(0f);
    static void changed() { try { VER.setFloatValue(VER.getFloatValue() + 1f); } catch (Throwable ignored) {} }

    interface Desc { String get(); }

    static Function2 text(final String key) {
        return new Function2() { public Object invoke(Object c, Object i) { com.novarion.app.nvc.NvC.text(t(key), (Composer) c); return Unit.INSTANCE; } };
    }

    static Function2 live(final Desc d) {
        return new Function2() {
            public Object invoke(Object c, Object i) {
                try { VER.getFloatValue(); } catch (Throwable ignored) {}
                String s;
                try { s = d.get(); } catch (Throwable e) { s = ""; }
                com.novarion.app.nvc.NvC.text(s, (Composer) c);
                return Unit.INSTANCE;
            }
        };
    }

    static Function0 click(final Runnable r) {
        return new Function0() { public Object invoke() { try { r.run(); } catch (Throwable e) { Log.w(TAG, "row click", e); } return Unit.INSTANCE; } };
    }

    private static List<Object> rows;

    /** Hook in Nv109.filter (MODE_LYRICS, lyrics group, after addLinks): our two rows, never twice. */
    public static void addRows(List<Object> out) {
        if (out == null || out.isEmpty()) return;
        try {
            Painter icon = null;
            for (Object o : out) {
                if (rows != null && rows.contains(o)) return;
                if (icon == null && o instanceof Material3SettingsItem && ((Material3SettingsItem) o).icon != null)
                    icon = ((Material3SettingsItem) o).icon;
            }
            if (rows == null) rows = build(icon);
            out.addAll(rows);
        } catch (Throwable e) { Log.w(TAG, "addRows", e); }
    }

    static List<Object> build(Painter icon) {
        List<Object> l = new ArrayList<Object>();
        l.add(new Material3SettingsItem(icon, text("lk165_tr"), live(new Desc() { public String get() {
            return t(on() ? "lk165_on" : "lk165_off") + " · " + t("lk165_tr_d");
        } }), (ComposableLambdaImpl) null, false, false, true, click(new Runnable() { public void run() { setOn(!on()); } }), 0));
        l.add(new Material3SettingsItem(icon, text("lk165_anim"), live(new Desc() { public String get() {
            return t(ANIM_KEYS[anim()]) + " · " + t("lk165_anim_d");
        } }), (ComposableLambdaImpl) null, false, false, true, click(new Runnable() { public void run() { chooseAnim(); } }), 0));
        return l;
    }

    static void chooseAnim() {
        Activity a = null;
        try { a = Nv137Di.top(); } catch (Throwable ignored) {}
        if (a == null) try { a = NvCtx.activity(); } catch (Throwable ignored) {}
        if (a == null) return;
        String[] items = new String[ANIM_KEYS.length];
        for (int i = 0; i < items.length; i++) items[i] = t(ANIM_KEYS[i]);
        Nv158Set.choice(a, t("lk165_anim"), items, null, anim(), new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) {
                if (w < 0 || w >= ANIM_KEYS.length) return;
                try { sp().edit().putInt(K_ANIM, w).apply(); } catch (Throwable e) { Log.w(TAG, "anim", e); }
                changed();
            }
        });
    }

    // ------------------------------------------------------------------ lock-screen overlay
    /** PUBLIC cross-package entry: end of LockScreenLyricsActivity.onCreate (patch165_locklyr.py). */
    public static void attach(final Activity a) {
        try {
            if (a == null || a.isFinishing()) return;
            final ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
            if (decor.findViewWithTag("nv165lock") != null) return;
            final Overlay ov = new Overlay(a);
            ov.root.setTag("nv165lock");
            decor.addView(ov.root, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            ov.start();
            Log.i(TAG, "attach on=" + on() + " anim=" + anim());
        } catch (Throwable e) { Log.w(TAG, "attach", e); }
    }

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static GradientDrawable pillBg(boolean active) {
        GradientDrawable g = new Nv225Gd();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(999f);
        g.setColor(active ? 0xCC0E3A3A : 0x66000000);
        g.setStroke(2, active ? 0xFF2EE6C8 : 0x55FFFFFF);
        return g;
    }

    static final class Overlay {
        final Activity a;
        final FrameLayout root;
        final TextView btn, pill;
        final Handler h = new Handler(Looper.getMainLooper());
        final Nv151LyFx fx = new Nv151LyFx();
        String entId, entKey, shownKey, shownText;
        LyricsEntity ent;
        boolean entAsked, running;
        long entTryAt;
        long shownStart, shownEnd;

        Overlay(Activity act) {
            a = act;
            root = new FrameLayout(a);
            root.setClickable(false);
            btn = new TextView(a);
            btn.setText("\uD83C\uDF10");
            btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            btn.setGravity(Gravity.CENTER);
            btn.setContentDescription(t("lk165_btn"));
            btn.setClickable(true);
            btn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { setOn(!on()); refreshBtn(); shownKey = null; }
            });
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(dp(a, 48), dp(a, 48));
            bp.gravity = Gravity.TOP | Gravity.END;
            bp.topMargin = dp(a, 44);
            bp.rightMargin = dp(a, 16);
            root.addView(btn, bp);
            pill = new TextView(a);
            pill.setTextColor(Color.WHITE);
            pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
            pill.setTypeface(Typeface.DEFAULT_BOLD);
            pill.setGravity(Gravity.CENTER);
            pill.setMaxLines(2);
            pill.setPadding(dp(a, 18), dp(a, 10), dp(a, 18), dp(a, 10));
            pill.setBackground(pillBg(true));
            pill.setVisibility(View.GONE);
            FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            pp.bottomMargin = dp(a, 72);
            pp.leftMargin = dp(a, 24);
            pp.rightMargin = dp(a, 24);
            root.addView(pill, pp);
            refreshBtn();
        }

        Boolean btnState;   // r15-perf: pillBg() allocates a GradientDrawable; only rebuild on change

        void refreshBtn() {
            boolean v = on();
            if (btnState != null && btnState == v) return;
            btnState = v;
            btn.setBackground(pillBg(v));
            btn.setAlpha(v ? 1f : 0.55f);
        }

        void start() {
            if (running) return;
            running = true;
            if (on()) latchCurrent();
            h.post(tick);
        }

        final Runnable tick = new Runnable() {
            public void run() {
                // r15-perf: screen off -> heartbeat only (pill invisible; no alloc/poll work).
                // Screen on resumes the normal 300 ms tick within one 700 ms heartbeat.
                boolean screenOn = Nv166Perf.screenOn(a);
                try {
                    if (a.isFinishing() || a.isDestroyed() || root.getParent() == null) { running = false; return; }
                    if (screenOn) step();
                } catch (Throwable e) { Log.w(TAG, "tick", e); }
                if (running) h.postDelayed(tick, Nv166PerfPure.lockTickMs(screenOn));
            }
        };

        void step() {
            refreshBtn();
            if (!on()) { if (pill.getVisibility() != View.GONE) pill.setVisibility(View.GONE); shownKey = null; return; }
            String id = songId();
            if (id == null) return;
            if (!id.equals(entId)) { entId = id; ent = null; entKey = null; entAsked = false; fx.clear(); shownKey = null; latchCurrent(); }
            if (ent == null && !entAsked && android.os.SystemClock.uptimeMillis() - entTryAt > 3000) {
                entAsked = true; entTryAt = android.os.SystemClock.uptimeMillis(); loadEntity(id);
            }
            if (ent == null) return;
            fx.poll(a, entKey, ent.lyrics, ent, ent.id);   // 207
            List<Nv151LyFx.Row> rows = fx.rows;
            if (rows == null || rows.isEmpty()) return;
            long pos = 0;
            try { ExoPlayerImpl p = Nv119Menu.player(); if (p != null) pos = Math.max(0, p.getCurrentPosition()); } catch (Throwable ignored) {}
            pos += Nv151Ly.offsetMs();
            long[] starts = new long[rows.size()];
            for (int i = 0; i < rows.size(); i++) starts[i] = rows.get(i).t;
            int idx = Nv165LockPure.currentIndex(starts, pos);
            String tr = idx < 0 ? null : rows.get(idx).tr;
            if (!Nv165LockPure.showPill(true, tr)) {
                if (pill.getVisibility() != View.GONE) pill.setVisibility(View.GONE);
                shownKey = null;
                return;
            }
            String key = entId + "|" + idx + "|" + tr.hashCode();
            shownStart = rows.get(idx).t;
            shownEnd = idx + 1 < rows.size() ? rows.get(idx + 1).t : shownStart + 4000;
            if (Nv165LockPure.lineChanged(shownKey, key)) {
                shownKey = key;
                shownText = tr.trim();
                pill.setVisibility(View.VISIBLE);
                applyText(pos);
                animateIn();
            } else if (anim() == Nv165LockPure.ANIM_KARAOKE) {
                applyText(pos);
            }
        }

        void applyText(long pos) {
            String s = shownText == null ? "" : shownText;
            if (anim() != Nv165LockPure.ANIM_KARAOKE) { pill.setText(s); return; }
            String[] words = s.split("\\s+");
            int lit = Nv165LockPure.karaokeWords(words.length, shownStart, shownEnd, pos);
            SpannableString sp = new SpannableString(s);
            int at = 0;
            for (int i = 0; i < words.length; i++) {
                int st = s.indexOf(words[i], at);
                if (st < 0) break;
                int en = st + words[i].length();
                sp.setSpan(new ForegroundColorSpan(i < lit ? 0xFF2EE6C8 : 0x99FFFFFF),
                        st, en, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                at = en;
            }
            pill.setText(sp);
        }

        void animateIn() {
            pill.animate().cancel();
            pill.setAlpha(1f); pill.setTranslationY(0f); pill.setScaleX(1f); pill.setScaleY(1f);
            switch (anim()) {
                case Nv165LockPure.ANIM_FADE:
                    pill.setAlpha(0f);
                    pill.animate().alpha(1f).setDuration(350).start();
                    break;
                case Nv165LockPure.ANIM_SLIDE:
                    pill.setAlpha(0f); pill.setTranslationY(dp(a, 28));
                    pill.animate().alpha(1f).translationY(0f).setDuration(350).start();
                    break;
                case Nv165LockPure.ANIM_POP:
                    pill.setAlpha(0f); pill.setScaleX(0.8f); pill.setScaleY(0.8f);
                    pill.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(300).start();
                    break;
                default: break; // NONE / KARAOKE: no entrance motion
            }
        }

        /** Stored lyrics entity from DB (the lock-screen controller reads the same table, so it exists
         *  whenever lock lyrics show); retried throttled while absent. */
        void loadEntity(final String id) {
            NvUtil.NET.execute(new Runnable() { public void run() {
                LyricsEntity e = null;
                try {
                    List<String[]> r = Nv120.q(
                            "SELECT lyrics, provider, translatedLyrics, translationLanguage, translationMode FROM lyrics WHERE id = ?", id);
                    if (!r.isEmpty() && r.get(0)[0] != null && !Nv121Lrc.notFound(r.get(0)[0])) {
                        String[] x = r.get(0);
                        e = new LyricsEntity(id, x[0], x[1] == null ? "" : x[1],
                                x[2] == null ? "" : x[2], x[3] == null ? "" : x[3], x[4] == null ? "" : x[4]);
                    }
                } catch (Throwable ex) { Log.w(TAG, "db lyrics", ex); }
                final LyricsEntity fe = e;
                h.post(new Runnable() { public void run() {
                    if (!id.equals(entId)) return;
                    if (fe != null) { ent = fe; entKey = Nv151LyPure.key(id, fe.lyrics, fe.provider); fx.clear(); }
                    else entAsked = false; // retry on a later tick (lyrics may be stored meanwhile)
                } });
            } });
        }
    }
}
