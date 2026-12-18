package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.compose.runtime.Composer;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import com.metrolist.music.db.entities.LyricsEntity;
import com.metrolist.music.models.MediaMetadata;
import java.util.ArrayList;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import org.json.JSONObject;

/**
 * NovarioN 1.23 r9 (worker chord, item 12, Nova 13:49 + 13:52 + 13:53) — real Chord 🎹/🎸.
 *
 * Entry: logo button beside the song title in the player/lyrics screen (patch160_chord.py
 * inserts button(Composer) in the execute branch of PlayerKt.PlayerMoreMenuButton (right
 * before the ⋮ IconButton; never before its skip decision — r11, NOTES-162-chord.md), which both title rows
 * use). Default logo 🎹 (Nova; the reference photo's 🎸 default is NOT ours). Normal tap opens
 * the Chord view with the current instrument; LONG-PRESS held ≥2 s opens the 🎹/🎸 choice
 * (remembered in prefs chord160_inst). Tap is not delayed: it fires on finger-up, the 2 s
 * timer only pre-empts it if still held.
 *
 * Chord view: pill on top ("Chord asli · Kunci dasar: D" — original chords only, r14),
 * chords drawn above the lyric words, synced to playback (auto-scroll + highlight +
 * pill marker on the sounding chord), intro row. Bottom sheet "Chord": original key,
 * "Kunci yang dipakai" with diagrams for the chosen instrument (guitar fingerings /
 * piano keyboard + note names).
 *
 * Data (honest): no chord provider exists in the app (lyrics providers return lyrics only),
 * so chords for ANY song are generated on demand by the existing AI infra (same 8/day quota
 * check/commit as AI chat, ∞ unlimited), cached per song id in prefs, and always labelled
 * "Chord dibuat AI, bisa tidak akurat". No cache + no AI (quota/off/failure/no lyrics) shows
 * an honest empty state — chords are never silently faked. The 🎹 "Chord Piano & Guitar"
 * playlist logo (r7/r8) is untouched.
 *
 * r14 (Nova 17:39 + 17:40): the chord sounding now carries a pill/badge marker that
 * follows playback (word timing when available, else interpolated across the line;
 * Nv163ChordPure.activePlace), and the view is simplified to ORIGINAL chords only —
 * Mudah/Kunci C tabs and the Transpos/Capo/Sederhanakan controls are removed (Nova's
 * explicit removal, not a feature reduction); diagrams, 🎹/🎸 choice and the AI label
 * stay. The transform math in Nv160ChordPure is untouched (qa160), just no longer
 * exposed: state is forced original, so a stale chord160_mode pref cannot resurrect
 * an easy version.
 *
 * r15 (Nova r14: could not switch 🎹 -> 🎸): a clear switch button
 * ("🎸  Gitar" in piano, "🎹  Piano" in guitar) in the Chord view and in the
 * diagram sheet. One tap flips + remembers chord160_inst; logo/pill/marker redraw and the
 * sheet diagrams rebuild in place immediately. The hold-≥2 s logo choice stays as the
 * other route; chords stay original-only (r14), only the instrument/diagrams change.
 *
 * r12 (Nv163ChordPure): the rendered lines are the song's existing synced lyrics (same
 * currentLyrics source/timing as the lyrics screen; plain lines when unsynced) — the AI
 * returns chord placements by line index only, never lyric text. Every eligible line gets
 * a chord (AI-placed, or paler filled carry/repeat/progression-cycle), sparse/failed first
 * answers retry once with a simpler prompt under the same quota ticket, and cache v2
 * (lyric fingerprint) makes intro-only v1 caches regenerate.
 */
public final class Nv160Chord {
    private Nv160Chord() {}
    static final String TAG = "Nv160Chord";
    static final int MINT = 0xFF3DF5C4, BLUE = 0xFF7FB2E5, BG = 0xFF101218, CARD = 0xFF1B1E28;
    static final int TX = 0xFFF2F4F8, DIM = 0xFF9AA3B2;
    static final Handler MAIN = new Handler(Looper.getMainLooper());
    static final long LONG_PRESS_MS = 2000L;             // Nova 13:53: held ≥2 seconds

    static {
        p("ch160_title", "Chord", "Chord", "Accords", "Akkord", "コード", "和弦");
        p("ch160_ai_label", "Chords made by AI, may be inaccurate", "Chord dibuat AI, bisa tidak akurat",
                "Accords générés par IA, peuvent être inexacts", "AI készítette, pontatlan lehet",
                "AI が作成したコードです。不正確な場合があります", "和弦由 AI 生成，可能不准确");
        p("ch160_none", "No chords for this song yet.", "Belum ada chord untuk lagu ini.",
                "Pas encore d'accords pour cette chanson.", "Ehhez a dalhoz még nincs akkord.",
                "この曲のコードはまだありません。", "这首歌还没有和弦。");
        p("ch160_make", "Make chords with AI (uses 1 AI allowance)", "Buat chord dengan AI (pakai 1 jatah AI)",
                "Créer avec l'IA (1 quota IA)", "Készítés AI-val (1 AI-keret)",
                "AI で作成（AI 利用 1 回）", "用 AI 生成（消耗 1 次 AI 额度）");
        p("ch160_remake", "Remake with AI (uses 1 AI allowance)", "Buat ulang dengan AI (pakai 1 jatah AI)",
                "Recréer avec l'IA (1 quota IA)", "Újrakészítés AI-val (1 AI-keret)",
                "AI で作り直す（AI 利用 1 回）", "用 AI 重新生成（消耗 1 次 AI 额度）");
        p("ch160_making", "Making chords…", "Membuat chord…", "Création des accords…",
                "Akkordok készítése…", "コードを作成中…", "正在生成和弦…");
        p("ch160_fail", "AI could not make chords for this song. Try again later.",
                "AI belum bisa membuat chord lagu ini. Coba lagi nanti.",
                "L'IA n'a pas pu créer les accords. Réessayez plus tard.",
                "Az AI nem tudott akkordot készíteni. Próbáld később.",
                "AI はこの曲のコードを作成できませんでした。後でもう一度お試しください。",
                "AI 无法为这首歌生成和弦，请稍后再试。");
        p("ch160_nolyrics", "No lyrics for this song yet, so chords cannot be placed on lyric lines.",
                "Lirik lagu ini belum ada, jadi chord belum bisa ditempel ke baris lirik.",
                "Pas encore de paroles, les accords ne peuvent pas être placés.",
                "Még nincs dalszöveg, az akkordok nem helyezhetők el.",
                "歌詞がまだないため、コードを配置できません。",
                "这首歌还没有歌词，无法把和弦放到歌词行上。");
        p("ch160_nosong", "No song is playing.", "Tidak ada lagu yang diputar.",
                "Aucune chanson en lecture.", "Nem szól dal.", "再生中の曲がありません。", "没有正在播放的歌曲。");
        p("ch165_origpill", "Original chords · Base key: %1$s", "Chord asli · Kunci dasar: %1$s",
                "Accords originaux · Tonalité : %1$s", "Eredeti akkordok · Alaphangnem: %1$s",
                "原曲コード · 基本キー: %1$s", "原版和弦 · 基本调: %1$s");
        p("ch160_basekey", "Base key: %1$s", "Kunci dasar: %1$s", "Tonalité : %1$s",
                "Alaphangnem: %1$s", "基本キー: %1$s", "基本调: %1$s");
        p("ch160_used", "Chords used", "Kunci yang dipakai", "Accords utilisés",
                "Használt akkordok", "使用コード", "用到的和弦");
        p("ch160_pick", "Choose instrument", "Pilih instrumen", "Choisir l'instrument",
                "Hangszer választása", "楽器を選択", "选择乐器");
        p("ch160_piano", "Piano", "Piano", "Piano", "Zongora", "ピアノ", "钢琴");
        p("ch160_guitar", "Guitar", "Gitar", "Guitare", "Gitár", "ギター", "吉他");
        p("ch160_hint", "Hold the logo 2 seconds to change instrument",
                "Tahan logo 2 detik untuk ganti instrumen",
                "Maintenez le logo 2 secondes pour changer d'instrument",
                "Tartsd nyomva a logót 2 másodpercig a hangszer váltásához",
                "ロゴを2秒長押しで楽器を変更", "长按标志 2 秒切换乐器");
        p("ch160_intro", "Intro", "Intro", "Intro", "Intro", "イントロ", "前奏");
        p("ch163_filled", "paler chords = pattern carried over", "chord pudar = pola diteruskan",
                "accords pâles = motif prolongé", "halvány akkord = továbbvitt minta",
                "薄いコード = パターンの継続", "浅色和弦 = 延续的进行");
        // 259: web-reference provenance (Nova: cari dulu di web resmi)
        p("ch259_searching", "Looking up the original key on the web\u2026",
                "Mencari kunci asli di web\u2026",
                "Recherche de la tonalité originale sur le web\u2026",
                "Eredeti hangnem keresése a weben\u2026",
                "原曲キーをウェブで検索中\u2026", "正在网上查找原调\u2026");
        p("ch259_key_wiki", "key from Wikipedia (CC BY-SA)", "kunci dari Wikipedia (CC BY-SA)",
                "tonalité : Wikipédia (CC BY-SA)", "hangnem: Wikipédia (CC BY-SA)",
                "キー出典: Wikipedia (CC BY-SA)", "调性来源：Wikipedia (CC BY-SA)");
        p("ch259_key_ab", "key estimate: AcousticBrainz (CC0)",
                "perkiraan kunci: AcousticBrainz (CC0)",
                "tonalité estimée : AcousticBrainz (CC0)",
                "becsült hangnem: AcousticBrainz (CC0)",
                "キー推定: AcousticBrainz (CC0)", "调性估计：AcousticBrainz (CC0)");
        p("ch259_key_none", "no web reference \u2014 key is an AI estimate",
                "tanpa referensi web \u2014 kunci perkiraan AI",
                "sans référence web \u2014 tonalité estimée par IA",
                "webes referencia nélkül \u2014 AI-becsült hangnem",
                "ウェブ参照なし \u2014 キーはAI推定", "无网络参考 \u2014 调性为AI估计");
        // 290: per-song job state (BTC/AI keep running for their own song
        // when the playing song changes; the panel no longer freezes).
        p("ch290_aibusy", "AI is still making chords for another song",
                "AI masih membuat chord lagu lain",
                "L'IA crée encore les accords d'un autre morceau",
                "Az AI még egy másik dal akkordjait készíti",
                "AI は別の曲のコードを作成中です", "AI 仍在为另一首歌生成和弦");
        p("ch290_lyricchanged", "Chords were saved for the previous lyrics — lyrics changed, make them again",
                "Chord tersimpan untuk lirik sebelumnya — lirik berubah, buat ulang",
                "Accords enregistrés pour les anciennes paroles — paroles changées, refaites-les",
                "Az akkordok a korábbi szöveghez mentve — a szöveg változott, készítsd újra",
                "前の歌詞用に保存済み — 歌詞が変わったので作り直してください",
                "已按旧歌词保存 — 歌词已变，请重新生成");
    }

    static void p(String k, String en, String id, String fr, String hu, String ja, String zh) { Nv105T.p(k, en, id, fr, hu, ja, zh); }
    static String t(String k) { return Nv105T.t(k); }

    // ================================================================== remembered choice
    static SharedPreferences sp() { return NvCtx.prefs(); }

    public static int instrument() {
        try { return Nv160ChordPure.normalizeInstrument(
                sp().getInt("chord160_inst", Nv160ChordPure.INST_PIANO)); }
        catch (Throwable e) { return Nv160ChordPure.INST_PIANO; }
    }

    static void saveInstrument(int inst) {
        try { sp().edit().putInt("chord160_inst",
                Nv160ChordPure.normalizeInstrument(inst)).apply(); } catch (Throwable ignored) {}
    }

    /** r15 switch button: flip piano<->guitar, remember it, refresh the open view now. */
    static int toggleInstrument() {
        int next = Nv160ChordPure.otherInstrument(instrument());
        saveInstrument(next);
        if (openView != null) openView.onInstrumentChanged();
        return next;
    }

    /** Label names the instrument you switch TO: "🎸  Gitar" / "🎹  Piano". */
    static void refreshSwitchLabel(TextView btn) {
        if (btn == null) return;
        int other = Nv160ChordPure.otherInstrument(instrument());
        String text = logo(other) + "  "
                + t(other == Nv160ChordPure.INST_PIANO ? "ch160_piano" : "ch160_guitar");
        btn.setText(text);
        btn.setContentDescription(text);
    }

    /** The one switch-button look, used once in the Chord view and once in its sheet. */
    static TextView makeSwitchButton(Context c, View.OnClickListener onClick) {
        TextView btn = label(c, "", 15, MINT, true);
        btn.setGravity(Gravity.CENTER);
        GradientDrawable g = new Nv225Gd();
        g.setCornerRadius(dp(c, 20));
        g.setColor(CARD);
        g.setStroke(Math.max(1, Math.round(dp(c, 1))), 0x803DF5C4);
        btn.setBackground(g);
        btn.setPadding(Math.round(dp(c, 18)), Math.round(dp(c, 10)),
                Math.round(dp(c, 18)), Math.round(dp(c, 10)));
        btn.setOnClickListener(onClick);
        refreshSwitchLabel(btn);
        return btn;
    }

    static String logo(int inst) { return inst == Nv160ChordPure.INST_GUITAR ? "\uD83C\uDFB8" : "\uD83C\uDFB9"; }

    // ================================================================== title-row button (Compose)
    static final Function1 FACTORY = new Function1() {
        public Object invoke(Object o) { return new LogoView((Context) o, true); }
    };
    static final Function1 UPDATE = new Function1() {
        public Object invoke(Object o) { return Unit.INSTANCE; }
    };

    /**
     * Called from patched smali (PlayerKt.PlayerMoreMenuButton). Public: cross-package.
     * r10 fix (item 12 F, logo never appeared in Audio/Vinyl): r9 sized the AndroidView
     * with SizeKt.size_3ABfNKs — that name only exists in the cp.jar compile stub. The
     * real Kotlin method is name-mangled "size-3ABfNKs" (Dp value class), so every
     * composition threw NoSuchMethodError, swallowed by the catch below, and no node was
     * ever emitted. Use the plain Modifier (proven pattern, cf. Nv146Aq); LogoView's
     * onMeasure already fixes the logo at 40dp. Never call a *_<hash> mangled name from
     * Java — qa161/chord/refcheck.py guards this.
     *
     * r11 fix (r10 crash on open, NOTES-162-chord.md): the smali hook must call this
     * ONLY inside PlayerMoreMenuButton's execute branch (after its shouldExecute skip
     * decision, right before the ⋮ IconButton — patch160/161/162_chord.py). Emitting
     * this node before the skip decision makes groupNodeCount != 0 on the skip path,
     * and GapComposer.skipToGroupEnd() throws ComposeRuntimeError "No nodes can be
     * emitted before calling skipAndEndGroup". No catch here either: swallowing a
     * failure mid-emission would leave the composer group un-ended / node count
     * mismatched and crash later anyway; emission must be unconditional and complete
     * on every execute (same pattern as Nv146Aq's trailing AndroidView).
     */
    public static void button(Composer composer) {
        AndroidView_androidKt.AndroidView(FACTORY,
                androidx.compose.ui.Modifier$Companion.$$INSTANCE,
                UPDATE, composer, 0, 0);
    }

    /** Current logo glyph for canvas surfaces (Vinyl/landscape, Nv145PlView). */
    public static String logoText() { return logo(instrument()); }

    /** 🎹/🎸 choice from a canvas surface (Vinyl hold ≥2 s). Public for clarity. */
    public static void pickFromCanvas(Context c, Runnable after) { pickInstrument(c, after); }

    /**
     * Logo button: tap = open Chord (current instrument, no delay); hold ≥2 s = instrument
     * choice popup (tap is then consumed). Movement off the button cancels both.
     */
    static final class LogoView extends TextView {
        final boolean inPlayer;
        Runnable longPress;
        boolean longFired;
        float downX, downY;

        LogoView(Context c, boolean inPlayer) {
            super(c);
            this.inPlayer = inPlayer;
            setText(logo(instrument()));
            setTextSize(19f);
            setGravity(Gravity.CENTER);
            GradientDrawable bg = new Nv225Gd();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(0x2E3DF5C4);
            bg.setStroke(Math.max(1, Math.round(dp(c, 1))), 0x553DF5C4);
            setBackground(bg);
            setContentDescription(t("ch160_title"));
        }

        @Override protected void onMeasure(int w, int h) {
            int s = Math.round(dp(getContext(), 40));
            setMeasuredDimension(s, s);
        }

        void refresh() { setText(logo(instrument())); }

        @Override public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getX(); downY = e.getY(); longFired = false;
                    final LogoView self = this;
                    longPress = new Runnable() {
                        public void run() {
                            longFired = true;
                            pickInstrument(getContext(), new Runnable() { public void run() { self.refresh(); } });
                        }
                    };
                    MAIN.postDelayed(longPress, LONG_PRESS_MS);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (Math.abs(e.getX() - downX) > dp(getContext(), 24)
                            || Math.abs(e.getY() - downY) > dp(getContext(), 24)) cancelTimer();
                    return true;
                case MotionEvent.ACTION_UP:
                    cancelTimer();
                    if (!longFired) open(getContext());       // normal tap: immediate, no delay
                    return true;
                default:
                    cancelTimer();
                    return true;
            }
        }

        void cancelTimer() {
            if (longPress != null) { MAIN.removeCallbacks(longPress); longPress = null; }
        }

        @Override protected void onDetachedFromWindow() { cancelTimer(); super.onDetachedFromWindow(); }
    }

    /** 🎹 / 🎸 choice (long-press). Remembered; open chord view follows immediately. */
    static void pickInstrument(final Context c, final Runnable after) {
        try {
            final Dialog d = sheetDialog(c);
            LinearLayout root = col(c, 20);
            root.addView(label(c, t("ch160_pick"), 18, TX, true));
            for (final int inst : new int[]{Nv160ChordPure.INST_PIANO, Nv160ChordPure.INST_GUITAR}) {
                TextView row = label(c, logo(inst) + "  " + t(inst == Nv160ChordPure.INST_PIANO ? "ch160_piano" : "ch160_guitar")
                        + (instrument() == inst ? "   ✓" : ""), 17, TX, false);
                row.setPadding(0, Math.round(dp(c, 14)), 0, Math.round(dp(c, 14)));
                row.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        saveInstrument(inst);
                        d.dismiss();
                        if (after != null) after.run();
                        if (openView != null) openView.onInstrumentChanged();
                    }
                });
                root.addView(row);
            }
            d.setContentView(root);
            d.show();
        } catch (Throwable e) { Log.w(TAG, "pick", e); }
    }

    // ================================================================== chord view
    static ChordView openView;

    public static void open(Context c) {
        try {
            if (openView != null && openView.dialog.isShowing()) return;
            ChordView v = new ChordView(c);
            openView = v;
            v.show();
        } catch (Throwable e) {
            Log.w(TAG, "open", e);
            try { Toast.makeText(c, t("ch160_nosong"), Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {}
        }
    }

    static final class ChordView {
        final Context c;
        final Dialog dialog;
        final Nv160ChordPure.State st = new Nv160ChordPure.State();
        MediaMetadata meta;
        Nv121Lrc.Lyrics lyrics;
        List<String> lyricTexts = new ArrayList<String>();
        Nv160ChordPure.Sheet sheet;
        // 290: jobs belong to a song id, not to whatever is playing now.
        // Before this one shared `loading` flag froze the panel on the next
        // song too (buttons hidden, status stuck) until the old song's job
        // ended, and its result/failure was dropped on the floor if the
        // song had changed. Now BTC/AI keep running for their own song,
        // the sheet is cached per song either way, a failure is remembered
        // per song and shown when Nova comes back to it, and the panel
        // stays usable for the song actually playing.
        // static: closing/reopening the panel must not orphan or duplicate a job
        static String aiJobId;    // song id the AI/web job is making chords for, or null
        static String btcJobId;   // song id the BTC job is analysing, or null
        static String btcStatus;  // latest honest BTC stage text for btcJobId
        static String failId;     // song id whose last job failed (final, after fallback)
        static String failMsg;    // its specific message, shown again on return
        String statusMsg;
        String statusId;          // song id statusMsg belongs to (null = any)
        int lastCacheHash;        // tick: pick up a sheet cached by a finished job
        String lastTickSig;
        int lastRawHash;   // r12: detect lyrics arriving/changing while the view is open

        TextView pill, titleTv, subTv, statusTv, makeBtn, switchBtn, btcBtn;
        LogoView logoView;
        LinesView lines;
        ScrollView scroll;
        int curLine = -1;
        int curPlace = -1;   // r14: index into the current line's places carrying the pill marker
        long lastManualScroll;
        boolean alive = true;

        ChordView(Context c) {
            this.c = c;
            st.instrument = instrument();
            forceOriginal();
            dialog = new Dialog(c);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            dialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                public void onDismiss(android.content.DialogInterface d) {
                    alive = false;
                    if (openView == ChordView.this) openView = null;
                }
            });
            build();
        }

        void build() {
            LinearLayout root = col(c, 16);
            root.setBackgroundColor(BG);

            LinearLayout head = row(c);
            logoView = new LogoView(c, false);
            head.addView(logoView, new LinearLayout.LayoutParams(
                    Math.round(dp(c, 40)), Math.round(dp(c, 40))));
            LinearLayout titles = col(c, 0);
            titles.setPadding(Math.round(dp(c, 10)), 0, 0, 0);
            titleTv = label(c, t("ch160_title"), 17, TX, true);
            subTv = label(c, "", 13, DIM, false);
            titles.addView(titleTv);
            titles.addView(subTv);
            head.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView close = label(c, "✕", 18, DIM, false);
            close.setPadding(Math.round(dp(c, 10)), Math.round(dp(c, 6)), Math.round(dp(c, 4)), Math.round(dp(c, 6)));
            close.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { dialog.dismiss(); } });
            head.addView(close);
            root.addView(head);

            pill = label(c, "", 13, MINT, true);
            pill.setGravity(Gravity.CENTER);
            GradientDrawable pg = new Nv225Gd();
            pg.setCornerRadius(dp(c, 16));
            pg.setColor(0x1F3DF5C4);
            pg.setStroke(Math.max(1, Math.round(dp(c, 1))), 0x553DF5C4);
            pill.setBackground(pg);
            pill.setPadding(Math.round(dp(c, 12)), Math.round(dp(c, 6)), Math.round(dp(c, 12)), Math.round(dp(c, 6)));
            LinearLayout pillRow = row(c);
            pillRow.setGravity(Gravity.CENTER);
            pillRow.setPadding(0, Math.round(dp(c, 10)), 0, Math.round(dp(c, 2)));
            pillRow.addView(pill);
            root.addView(pillRow);

            // r15: visible switch (Nova could not find piano -> guitar); the
            // hold-logo choice stays, this is the obvious one-tap route.
            switchBtn = makeSwitchButton(c, new View.OnClickListener() {
                public void onClick(View v) { toggleInstrument(); }
            });
            LinearLayout switchRow = row(c);
            switchRow.setGravity(Gravity.CENTER);
            switchRow.setPadding(0, Math.round(dp(c, 8)), 0, 0);
            switchRow.addView(switchBtn);
            root.addView(switchRow);

            statusTv = label(c, "", 13, DIM, false);
            statusTv.setGravity(Gravity.CENTER);
            statusTv.setPadding(0, Math.round(dp(c, 6)), 0, Math.round(dp(c, 6)));
            root.addView(statusTv);

            makeBtn = label(c, t("ch160_make"), 15, 0xFF06231B, true);
            makeBtn.setGravity(Gravity.CENTER);
            GradientDrawable mg = new Nv225Gd();
            mg.setCornerRadius(dp(c, 20));
            mg.setColor(MINT);
            makeBtn.setBackground(mg);
            makeBtn.setPadding(Math.round(dp(c, 16)), Math.round(dp(c, 12)), Math.round(dp(c, 16)), Math.round(dp(c, 12)));
            makeBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { makeWithAi(); } });
            LinearLayout makeRow = row(c);
            makeRow.setGravity(Gravity.CENTER);
            makeRow.addView(makeBtn);
            root.addView(makeRow);

            // 260: BTC chord model row (download / make-from-audio). Shown in
            // the empty state; hidden once a sheet exists (remake lives in
            // the Chord sheet, next to the AI remake).
            btcBtn = label(c, "", 14, BLUE, true);
            btcBtn.setGravity(Gravity.CENTER);
            GradientDrawable bg260 = new Nv225Gd();
            bg260.setCornerRadius(dp(c, 20));
            bg260.setColor(CARD);
            bg260.setStroke(Math.max(1, Math.round(dp(c, 1))), 0x807FB2E5);
            btcBtn.setBackground(bg260);
            btcBtn.setPadding(Math.round(dp(c, 16)), Math.round(dp(c, 11)),
                    Math.round(dp(c, 16)), Math.round(dp(c, 11)));
            btcBtn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { onBtcTap(); }
            });
            LinearLayout btcRow = row(c);
            btcRow.setGravity(Gravity.CENTER);
            btcRow.setPadding(0, Math.round(dp(c, 8)), 0, 0);
            btcRow.addView(btcBtn);
            root.addView(btcRow);

            lines = new LinesView(c, this);
            scroll = new ScrollView(c);
            scroll.addView(lines);
            scroll.setOnTouchListener(new View.OnTouchListener() {
                public boolean onTouch(View v, MotionEvent e) {
                    lastManualScroll = System.currentTimeMillis();
                    return false;
                }
            });
            root.addView(scroll, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            TextView sheetBtn = label(c, "🎹🎸  " + t("ch160_title"), 15, TX, true);
            sheetBtn.setGravity(Gravity.CENTER);
            GradientDrawable sg = new Nv225Gd();
            sg.setCornerRadius(dp(c, 20));
            sg.setColor(CARD);
            sheetBtn.setBackground(sg);
            sheetBtn.setPadding(0, Math.round(dp(c, 13)), 0, Math.round(dp(c, 13)));
            sheetBtn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { showSheet(); }
            });
            root.addView(sheetBtn);

            dialog.setContentView(root);
            Window w = dialog.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(BG));
                w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            }
        }

        void show() {
            dialog.show();
            loadSong();
            tick();
        }

        // -------------------------------------------------------------- data
        void loadSong() {
            meta = null; lyrics = null; lyricTexts = new ArrayList<String>(); sheet = null; curLine = -1; curPlace = -1;
            lastCacheHash = 0; lastTickSig = null;
            try { meta = Nv119Ambient.now(); } catch (Throwable ignored) {}
            if (meta == null || meta.id == null) { statusMsg = t("ch160_nosong"); statusId = null; render(); return; }
            titleTv.setText(meta.title == null ? t("ch160_title") : meta.title);
            String ar = "";
            try { ar = Nv119Menu.artists(meta); } catch (Throwable ignored) {}
            subTv.setText(ar == null ? "" : ar);
            // r12 (Nova: "Kenapa chord terpisah dengan lirik?"): the lines rendered here
            // are the song's EXISTING lyrics from the same currentLyrics source the
            // lyrics screen uses — synced lines with their timing when available,
            // otherwise the plain unsynced lines (r9 parsed plain lyrics to zero
            // lines, so those songs could never get chords). The AI only supplies
            // chord placements keyed to these line indices (Nv163ChordPure).
            String raw = null;
            try {
                Object e = Nv151Ly.lyricsEntity();
                // 232: hanya lirik lagu ini; penanda tidak-ada bukan lirik
                if (e instanceof LyricsEntity && meta.id.equals(((LyricsEntity) e).id)
                        && !Nv121Lrc.notFound(((LyricsEntity) e).lyrics))
                    raw = ((LyricsEntity) e).lyrics;
            } catch (Throwable ignored) {}
            lastRawHash = raw == null ? 0 : raw.hashCode();
            if (raw != null && raw.trim().length() > 0) {
                try { lyrics = Nv121Lrc.parse(raw, meta.duration > 0 ? meta.duration * 1000L : 0); }
                catch (Throwable e) { Log.w(TAG, "lrc", e); }
            }
            if (lyrics != null && lyrics.synced && !lyrics.lines.isEmpty()) {
                for (Nv121Lrc.Line l : lyrics.lines) lyricTexts.add(l.text == null ? "" : l.text);
            } else {
                lyrics = null;   // unsynced: same lines, no highlight/auto-scroll timing
                lyricTexts = Nv163ChordPure.plainLines(raw);
            }
            // per-song cache v3 (any song, remembered across sessions). Older caches —
            // including intro-only sheets with bare lyric lines — and caches made
            // against different lyric lines are ignored and regenerate on tap.
            try {
                String cached = sp().getString("chord232_" + meta.id, null);
                lastCacheHash = cached == null ? 0 : cached.hashCode();
                if (cached != null) sheet = Nv163ChordPure.deserialize(cached, lyricTexts);
            } catch (Throwable ignored) {}
            if (sheet != null) forceOriginal();
            // 290: a job for THIS song keeps its status (render derives it
            // from aiJobId/btcJobId/failId); only stale text is cleared.
            if (!meta.id.equals(aiJobId) && !meta.id.equals(btcJobId)) {
                statusMsg = null; statusId = null;
            }
            render();
            // 232 sumber bug Nova 19:34: pemutar menampilkan lirik dari
            // fallback tersimpan/LRCLIB (Nv121Lrc.load) saat currentLyrics
            // kosong, panel Chord hanya membaca currentLyrics -> mengaku
            // lirik belum ada. Pakai fallback yang sama persis.
            if (lyricTexts.isEmpty()) {
                final String fid = meta.id, ftitle = meta.title;
                String fart = "";
                try { fart = Nv119Menu.artists(meta); } catch (Throwable ignored) {}
                final String fartist = fart;
                final int fdur = meta.duration;
                new Thread(new Runnable() { public void run() {
                    Nv121Lrc.Lyrics L = null;
                    try { L = Nv121Lrc.load(fid, ftitle, fartist, fdur); }
                    catch (Throwable ignored) {}
                    final Nv121Lrc.Lyrics fl = L;
                    MAIN.post(new Runnable() { public void run() {
                        if (!alive || meta == null || !fid.equals(meta.id)
                                || fl == null || fl.empty() || !lyricTexts.isEmpty()) return;
                        lyrics = fl.synced ? fl : null;
                        for (Nv121Lrc.Line l : fl.lines)
                            lyricTexts.add(l.text == null ? "" : l.text);
                        try {
                            String cached = sp().getString("chord232_" + meta.id, null);
                            lastCacheHash = cached == null ? 0 : cached.hashCode();
                            if (cached != null) sheet = Nv163ChordPure.deserialize(cached, lyricTexts);
                        } catch (Throwable ignored) {}
                        if (sheet != null) forceOriginal();
                        if (!meta.id.equals(aiJobId) && !meta.id.equals(btcJobId)) {
                            statusMsg = null; statusId = null;
                        }
                        render();
                    } });
                } }, "nv232chordlyr").start();
            }
        }

        /** r14 (Nova 17:40): original chords only — no versions, no transforms. */
        void forceOriginal() {
            st.mode = Nv160ChordPure.MODE_ASLI;
            st.transpos = 0; st.capo = 0; st.simplify = false;
        }

        void onInstrumentChanged() {
            st.instrument = instrument();
            if (logoView != null) logoView.refresh();
            render();
        }

        /** 290: final failure of a song's job, shown again when Nova returns to it. */
        void rememberFail(String id, String msg) { failId = id; failMsg = msg; }

        void render() {
            if (!alive) return;
            logoView.refresh();
            refreshSwitchLabel(switchBtn);
            if (sheet != null) {
                pill.setText(logo(st.instrument) + "  " + Nv105T.f("ch165_origpill", sheet.key));
                pill.setVisibility(View.VISIBLE);
                // 260: honest source label — BTC sheets are not AI sheets.
                boolean btc = "btc".equals(sheet.refNote);
                statusTv.setText(t(btc ? "btc260_label" : "ch160_ai_label")
                        + (Nv163ChordPure.anyFilled(sheet) ? " · " + t("ch163_filled") : "")
                        + (btc ? "" : refNoteText(sheet)));
                makeBtn.setVisibility(View.GONE);
                btcBtn.setVisibility(View.GONE);
            } else {
                pill.setVisibility(View.GONE);
                // 290: status follows the job of the song on screen. A job
                // for another song never freezes this one; coming back to
                // the job's song shows its live stage or its remembered
                // specific failure.
                String curId = meta == null ? null : meta.id;
                if (curId != null && curId.equals(btcJobId)) {
                    statusTv.setText(btcStatus != null ? btcStatus : t("btc260_working"));
                    makeBtn.setVisibility(View.GONE);
                } else if (curId != null && curId.equals(aiJobId)) {
                    statusTv.setText(statusMsg != null && curId.equals(statusId)
                            ? statusMsg : t("ch160_making"));
                    makeBtn.setVisibility(View.GONE);
                } else if (statusMsg != null && (statusId == null || statusId.equals(curId))) {
                    statusTv.setText(statusMsg);
                    makeBtn.setVisibility(meta != null && !lyricTexts.isEmpty() ? View.VISIBLE : View.GONE);
                } else if (curId != null && curId.equals(failId) && failMsg != null) {
                    statusTv.setText(failMsg);
                    makeBtn.setVisibility(!lyricTexts.isEmpty() ? View.VISIBLE : View.GONE);
                } else if (lyricTexts.isEmpty()) {
                    statusTv.setText(t("ch160_nolyrics"));
                    makeBtn.setVisibility(View.GONE);
                } else {
                    statusTv.setText(t("ch160_none"));
                    makeBtn.setVisibility(View.VISIBLE);
                }
                refreshBtcBtn();
            }
            lines.requestLayout();
            lines.invalidate();
        }

        /** 259: " · kunci dari Wikipedia (CC BY-SA)" etc from sheet.refNote code. */
        String refNoteText(Nv160ChordPure.Sheet sh) {
            if (sh == null || sh.refNote == null) return "";
            if (sh.refNote.startsWith("wiki:")) return " · " + t("ch259_key_wiki");
            if (sh.refNote.startsWith("ab:")) return " · " + t("ch259_key_ab");
            if (sh.refNote.equals("none")) return " · " + t("ch259_key_none");
            return "";
        }

        // -------------------------------------------------------------- AI generation (quota rules apply)
        JSONObject askAi(String prompt) throws Exception {
            List<JSONObject> contents = new ArrayList<JSONObject>();
            contents.add(Nv142AiCore.userText(prompt));
            JSONObject body = Nv142AiCore.body(
                    "You answer only in the exact chord-sheet format requested. Never return lyric text.",
                    contents, null);
            return Nv142Ai.generate(c, body);
        }

        void makeWithAi() {
            if (meta == null || lyricTexts.isEmpty()) return;
            if (aiJobId != null) {
                if (!meta.id.equals(aiJobId))
                    Toast.makeText(c, t("ch290_aibusy"), Toast.LENGTH_SHORT).show();
                return;
            }
            if (meta.id.equals(btcJobId)) return;
            String ar = "";
            try { ar = Nv119Menu.artists(meta); } catch (Throwable ignored) {}
            makeWithAiFor(meta.id, meta.title, ar,
                    new ArrayList<String>(lyricTexts), meta.duration, null);
        }

        /**
         * 290: AI/web chord job for one specific song (the playing one, or
         * the BTC job's song after an automatic fallback — prefix is the
         * specific BTC failure reason, kept in the status and in the final
         * message). The sheet is cached per song in the worker thread
         * whether or not that song is still playing / the panel still open;
         * quota rules are exactly the manual path's (one ticket, committed
         * only on a usable sheet).
         */
        void makeWithAiFor(final String id, final String title, final String artist,
                           final List<String> texts, final int durSec, final String prefix) {
            if (id == null || texts == null || texts.isEmpty()) return;
            if (aiJobId != null) {
                if (prefix != null) rememberFail(id, prefix + " · " + t("ch290_aibusy"));
                render();
                return;
            }
            aiJobId = id;
            if (id.equals(failId)) { failId = null; failMsg = null; }
            statusMsg = prefix == null ? null : prefix + " · " + t("btc290_fallback");
            statusId = id;
            render();
            final String fp = Nv163ChordPure.fingerprint(texts);
            new Thread(new Runnable() {
                public void run() {
                    String err = null;
                    Nv160ChordPure.Sheet made = null;
                    try {
                        Nv144AiCount.Ticket ticket = Nv143AiUse.check();   // 8/day, ∞ unlimited
                        if (!ticket.allow) {
                            err = ticket.limit ? Nv105T.t("ai143_limit") : t("ch160_fail");
                        } else {
                            // 259 (Nova Treat You Better: app said Am capo key, recording
                            // is Bbm): look the original key/progression up on the
                            // official web FIRST (Wikipedia CC BY-SA, else MusicBrainz
                            // + AcousticBrainz CC0 estimate), ground the AI prompt in
                            // it, then validate the answer's key against it. Slower
                            // is fine, accuracy is the point. No reference found =
                            // anti-capo self-check only, labelled an AI estimate.
                            MAIN.post(new Runnable() { public void run() {
                                if (id.equals(aiJobId)) {
                                    statusMsg = (prefix == null ? "" : prefix + " · ")
                                            + t("ch259_searching");
                                    statusId = id; render();
                                }
                            } });
                            Nv259ChordRefPure.Ref ref = Nv259ChordRef.lookup(title, artist, durSec);
                            final String grounding = Nv259ChordRefPure.grounding(ref);
                            final String refKey = ref != null && ref.hasKey() ? ref.key : null;
                            final boolean refTrusted = ref != null && ref.trusted;
                            MAIN.post(new Runnable() { public void run() {
                                if (id.equals(aiJobId)) {
                                    statusMsg = prefix == null ? null
                                            : prefix + " · " + t("btc290_fallback");
                                    statusId = id; render();
                                }
                            } });
                            // r12 coverage: attempt 1 asks for a chord on EVERY existing
                            // lyric line; if it fails or leaves most lines bare (the
                            // intro-only Blinding Lights photo), attempt 2 retries with a
                            // simpler one-chord-per-line prompt and the two answers are
                            // merged. One ticket either way: the retry is our reliability
                            // fix, not a second user allowance. Commit only on a usable
                            // merged sheet; fill() then guarantees no bare lyric line.
                            JSONObject resp = askAi(Nv163ChordPure.aiPrompt(title, artist, texts, grounding));
                            made = Nv163ChordPure.parse(Nv142AiCore.text(resp), texts.size());
                            Nv163ChordPure.sanitize(made, texts);
                            if (Nv163ChordPure.needsRetryRef(made, texts, refKey)) {
                                // 258: a uniform stamp / key-inconsistent sheet (Nova's
                                // Teardrop photo) retries with the corrective prompt,
                                // a merely sparse one with the simpler format; either
                                // way chooseBetter keeps a stamped sheet from winning
                                // on coverage alone. Still one ticket.
                                boolean stamped = Nv163ChordPure.suspicious(made, texts)
                                        || Nv163ChordPure.keyMismatch(made, refKey);
                                JSONObject resp2 = askAi(stamped
                                        ? Nv163ChordPure.aiPromptCorrective(title, artist, texts, grounding)
                                        : Nv163ChordPure.aiPromptSimple(title, artist, texts, grounding));
                                Nv160ChordPure.Sheet second =
                                        Nv163ChordPure.parse(Nv142AiCore.text(resp2), texts.size());
                                Nv163ChordPure.sanitize(second, texts);
                                made = Nv163ChordPure.chooseBetterRef(made, second, texts, refKey);
                                if (made == null) resp = resp2;
                            }
                            if (made != null) {
                                // 259: enforce the sourced key (relabel relative,
                                // transpose a capo-version sheet back to original)
                                Nv163ChordPure.applyReference(made, refKey, refTrusted);
                                made.refNote = Nv259ChordRefPure.noteCode(ref);
                                Nv163ChordPure.fill(made, texts);
                                Nv143AiUse.commit(ticket);                  // count only on usable answer
                                try { sp().edit().putString("chord232_" + id,
                                        Nv163ChordPure.serialize(made, texts)).apply(); }
                                catch (Throwable ignored) {}
                            } else {
                                Nv142Ai.Reply f = Nv142Ai.fail(resp);
                                err = (f != null && f.err != null) ? f.err : t("ch160_fail");
                            }
                        }
                    } catch (Throwable e) {
                        Log.w(TAG, "ai", e);
                        err = t("ch160_fail");
                    }
                    final Nv160ChordPure.Sheet fMade = made;
                    final String fErr = err;
                    MAIN.post(new Runnable() {
                        public void run() {
                            if (id.equals(aiJobId)) aiJobId = null;
                            boolean cur = meta != null && id.equals(meta.id);
                            if (fMade != null) {
                                if (id.equals(failId)) { failId = null; failMsg = null; }
                                // lyrics changed mid-generation (e.g. synced replaced
                                // plain): placements key to the old lines, so do not
                                // show them misaligned (the cache holds them for the
                                // old lines and simply will not load for the new ones)
                                if (cur && !fp.equals(Nv163ChordPure.fingerprint(lyricTexts))) {
                                    statusMsg = t("ch290_lyricchanged"); statusId = id;
                                } else if (cur) {
                                    sheet = fMade; statusMsg = null; statusId = null;
                                    forceOriginal();
                                }
                                // not current: already cached per song above; it
                                // appears when Nova returns to that song.
                            } else {
                                String msg = (prefix == null ? "" : prefix + " · ")
                                        + (fErr == null ? t("ch160_fail") : fErr);
                                rememberFail(id, msg);
                                if (cur) {
                                    statusMsg = msg; statusId = id;
                                    // remake that failed: bring the previous
                                    // cached sheet back instead of a blank panel
                                    if (sheet == null) {
                                        try {
                                            String cached = sp().getString("chord232_" + id, null);
                                            if (cached != null)
                                                sheet = Nv163ChordPure.deserialize(cached, lyricTexts);
                                        } catch (Throwable ignored) {}
                                        if (sheet != null && alive)
                                            Toast.makeText(c, msg, Toast.LENGTH_LONG).show();
                                    }
                                }
                            }
                            render();
                        }
                    });
                }
            }, "nv160chord").start();
        }

        // -------------------------------------------------------------- 260 BTC from audio
        void refreshBtcBtn() {
            if (btcBtn == null) return;
            // 290: hidden only while a job runs for the song on screen; a
            // BTC job for another song shows as busy instead of freezing us.
            String curId = meta == null ? null : meta.id;
            boolean show = meta != null && !lyricTexts.isEmpty()
                    && !meta.id.equals(btcJobId) && !meta.id.equals(aiJobId);
            btcBtn.setVisibility(show ? View.VISIBLE : View.GONE);
            if (!show) return;
            if (btcJobId != null) btcBtn.setText(t("btc290_err_busy"));
            else if (!Nv260BtcPure.MODEL_PINNED) btcBtn.setText(t("btc260_na"));
            else if (Nv260Btc.downloading())
                btcBtn.setText(Nv105T.f("ai262_status_dl",
                        Nv260BtcPure.MODEL_NAME, Nv260Btc.downloadPct()));
            else if (Nv260Btc.ready(c)) btcBtn.setText(t("btc260_make"));
            // 262: status + direction only; downloading lives in Penyimpanan > Alat AI
            else btcBtn.setText(Nv105T.f("ai262_status_missing", Nv260BtcPure.MODEL_NAME,
                    Nv262AiToolsPure.shortSize(Nv260Btc.needBytes(c)))
                    + "\n" + Nv105T.t("ai262_open"));
        }

        void onBtcTap() {
            if (meta == null) return;
            if (btcJobId != null) {
                Toast.makeText(c, t("btc290_err_busy"), Toast.LENGTH_SHORT).show();
                return;
            }
            if (meta.id.equals(aiJobId)) return;
            if (!Nv260BtcPure.MODEL_PINNED) {
                Toast.makeText(c, t("btc260_na"), Toast.LENGTH_SHORT).show();
                return;
            }
            if (!Nv260Btc.ready(c)) {
                // 262: manage (download/cancel/delete) only in Penyimpanan > Alat AI
                Nv262AiTools.openFrom(c, new Runnable() {
                    public void run() { if (alive) render(); }
                });
                return;
            }
            makeWithBtc();
        }

        /**
         * 260+290: chords from the song's own audio (BTC), as a job owned by
         * that song: honest stage progress (fetch/decode/model, % only when
         * real), bounded time inside Nv260Btc.analyse, the sheet cached per
         * song even if the playing song changes or the panel closes, and on
         * any failure — including no synced lyrics to place chords on — an
         * automatic AI/web fallback for that same song with the specific
         * BTC reason kept in the status. Nothing is faked; the fallback
         * spends AI quota under exactly the manual path's rules.
         */
        void makeWithBtc() {
            if (meta == null || lyricTexts.isEmpty()) return;
            if (btcJobId != null) {
                Toast.makeText(c, t("btc290_err_busy"), Toast.LENGTH_SHORT).show();
                return;
            }
            if (meta.id.equals(aiJobId)) return;
            final MediaMetadata fmeta = meta;
            final String id = meta.id, title = meta.title;
            String ar = "";
            try { ar = Nv119Menu.artists(meta); } catch (Throwable ignored) {}
            final String artist = ar;
            final List<String> texts = new ArrayList<String>(lyricTexts);
            final int durSec = meta.duration;
            if (lyrics == null || !lyrics.synced || lyrics.lines.size() != lyricTexts.size()) {
                makeWithAiFor(id, title, artist, texts, durSec, t("btc260_nosync"));
                return;
            }
            final String fp = Nv163ChordPure.fingerprint(texts);
            final int n = lyrics.lines.size();
            final long[] ls = new long[n], le = new long[n];
            final int[] wc = new int[n];
            for (int i = 0; i < n; i++) {
                Nv121Lrc.Line ln = lyrics.lines.get(i);
                ls[i] = ln.t;
                le[i] = ln.end > ln.t ? ln.end
                        : (i + 1 < n ? lyrics.lines.get(i + 1).t : ln.t + 4000);
                String txt = texts.get(i);
                wc[i] = txt == null || txt.trim().isEmpty() ? 1 : txt.trim().split("\\s+").length;
            }
            btcJobId = id;
            btcStatus = t("btc260_working");
            if (id.equals(failId)) { failId = null; failMsg = null; }
            statusMsg = null; statusId = null;
            render();
            final java.util.concurrent.atomic.AtomicBoolean cancel =
                    new java.util.concurrent.atomic.AtomicBoolean();
            new Thread(new Runnable() {
                public void run() {
                    Nv160ChordPure.Sheet made = null;
                    int err = Nv260Btc.ERR_UNKNOWN;
                    try {
                        List<Nv260BtcPure.Seg> segs = Nv260Btc.analyse(c, fmeta, cancel,
                                new Nv260Btc.Prog() {
                                    public void at(String stage, int pct) {
                                        String key = "fetch".equals(stage) ? "btc290_fetch"
                                                : "decode".equals(stage) ? "btc290_decode"
                                                : "btc290_model";
                                        final String text = t(key)
                                                + (pct >= 0 ? " " + pct + "%" : "");
                                        MAIN.post(new Runnable() { public void run() {
                                            if (!id.equals(btcJobId)) return;
                                            if (text.equals(btcStatus)) return;
                                            btcStatus = text;
                                            if (meta != null && id.equals(meta.id)) render();
                                        } });
                                    }
                                });
                        err = segs == null ? Nv260Btc.lastError() : Nv260Btc.ERR_NONE;
                        if (segs != null) made = Nv260BtcPure.sheet(segs, ls, le, wc);
                        if (segs != null && made == null) err = Nv260Btc.ERR_SHEET;
                        if (made != null) {
                            Nv163ChordPure.fill(made, texts);
                            // per-song cache first, UI second: the result
                            // survives the song changing and the panel closing
                            try { sp().edit().putString("chord232_" + id,
                                    Nv163ChordPure.serialize(made, texts)).apply(); }
                            catch (Throwable ignored) {}
                        }
                    } catch (Throwable e) {
                        Log.w(TAG, "btc", e);
                    }
                    final Nv160ChordPure.Sheet fMade = made;
                    final int fErr = err;
                    MAIN.post(new Runnable() {
                        public void run() {
                            if (id.equals(btcJobId)) { btcJobId = null; btcStatus = null; }
                            boolean cur = meta != null && id.equals(meta.id);
                            if (fMade != null) {
                                if (id.equals(failId)) { failId = null; failMsg = null; }
                                if (cur && fp.equals(Nv163ChordPure.fingerprint(lyricTexts))) {
                                    sheet = fMade;
                                    statusMsg = null; statusId = null;
                                    forceOriginal();
                                } else if (cur) {
                                    statusMsg = t("ch290_lyricchanged"); statusId = id;
                                }
                                render();
                                return;
                            }
                            // specific reason, then automatic AI/web fallback
                            // for this song (busy/cancelled are not failures
                            // of this song, so they do not burn AI quota)
                            String reason = t(Nv260Btc.errKey(fErr));
                            Log.w(TAG, "btc failed err=" + fErr + " id=" + id);
                            if (fErr == Nv260Btc.ERR_BUSY || fErr == Nv260Btc.ERR_CANCELLED) {
                                rememberFail(id, reason);
                                if (cur) { statusMsg = reason; statusId = id; }
                                render();
                                return;
                            }
                            makeWithAiFor(id, title, artist, texts, durSec, reason);
                        }
                    });
                }
            }, "nv260btc").start();
        }

        // -------------------------------------------------------------- sync tick
        void tick() {
            if (!alive) return;
            try {
                MediaMetadata now = null;
                try { now = Nv119Ambient.now(); } catch (Throwable ignored) {}
                if (now != null && now.id != null && (meta == null || !now.id.equals(meta.id))) loadSong();
                // r12: lyrics often arrive (or upgrade plain -> synced) after the view
                // opens; reload the existing lines then instead of staying empty/stale.
                // Not while a job runs for THIS song: that result is
                // fingerprint-checked on arrival. A job for another song
                // (290) does not block this song's lyrics.
                if (meta != null && !meta.id.equals(aiJobId) && !meta.id.equals(btcJobId)) {
                    String raw = null;
                    try {
                        Object e = Nv151Ly.lyricsEntity();
                        if (e instanceof LyricsEntity) raw = ((LyricsEntity) e).lyrics;
                    } catch (Throwable ignored) {}
                    int h = raw == null ? 0 : raw.hashCode();
                    if (h != lastRawHash) loadSong();
                }
                if (lyrics != null && lyrics.synced && sheet != null) {
                    long pos = 0;
                    try { pos = Nv119Menu.player().getCurrentPosition(); } catch (Throwable ignored) {}
                    try { pos += Nv151Ly.offsetMs(); } catch (Throwable ignored) {}
                    int idx = lyrics.at(pos);
                    // r14 marker: which chord of the current line is sounding now
                    int place = -1;
                    if (idx >= 0 && idx < lyrics.lines.size() && idx < sheet.lines.size()) {
                        Nv121Lrc.Line ln = lyrics.lines.get(idx);
                        long end = ln.end > ln.t ? ln.end
                                : (idx + 1 < lyrics.lines.size() ? lyrics.lines.get(idx + 1).t : ln.t + 4000);
                        String txt = idx < lyricTexts.size() ? lyricTexts.get(idx) : "";
                        int words = txt.isEmpty() ? 0 : txt.split(" ", -1).length;
                        place = Nv163ChordPure.activePlace(sheet.lines.get(idx), pos, ln.t, end, ln.wt, words);
                    }
                    if (idx != curLine || place != curPlace) {
                        boolean lineChanged = idx != curLine;
                        curLine = idx;
                        curPlace = place;
                        lines.invalidate();
                        if (lineChanged && idx >= 0
                                && System.currentTimeMillis() - lastManualScroll > 5000) {
                            int y = lines.lineY(idx) - scroll.getHeight() / 3;
                            scroll.smoothScrollTo(0, Math.max(0, y));
                        }
                    }
                }
                if (sheet == null && Nv260Btc.downloading()) refreshBtcBtn();
                // 290: pick up a sheet cached by a job that finished for
                // this song (e.g. panel reopened, or it completed while
                // another song played and Nova came back), and re-render
                // when job/failure state for this song changes.
                if (meta != null && sheet == null && !lyricTexts.isEmpty()) {
                    try {
                        String cached = sp().getString("chord232_" + meta.id, null);
                        int ch = cached == null ? 0 : cached.hashCode();
                        if (cached != null && ch != lastCacheHash) {
                            lastCacheHash = ch;
                            Nv160ChordPure.Sheet got =
                                    Nv163ChordPure.deserialize(cached, lyricTexts);
                            if (got != null) { sheet = got; forceOriginal(); render(); }
                        }
                    } catch (Throwable ignored) {}
                }
                String sig = btcJobId + "|" + aiJobId + "|" + failId + "|" + btcStatus
                        + "|" + (sheet != null);
                if (!sig.equals(lastTickSig)) { lastTickSig = sig; render(); }
            } catch (Throwable e) { Log.w(TAG, "tick", e); }
            MAIN.postDelayed(new Runnable() { public void run() { tick(); } }, 250);
        }

        // -------------------------------------------------------------- bottom sheet "Chord"
        void showSheet() {
            if (sheet == null) {
                Toast.makeText(c, lyricTexts.isEmpty() ? t("ch160_nolyrics") : t("ch160_none"),
                        Toast.LENGTH_SHORT).show();
                return;
            }
            final Dialog d = sheetDialog(c);
            d.setContentView(sheetContent(d));
            d.show();
        }

        /** Sheet body; rebuilt in place on switch so diagrams flip without closing. */
        LinearLayout sheetContent(final Dialog d) {
            final LinearLayout root = col(c, 20);
            LinearLayout head = row(c);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.addView(label(c, t("ch160_title"), 20, TX, true),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            head.addView(makeSwitchButton(c, new View.OnClickListener() {
                public void onClick(View v) {
                    toggleInstrument();                 // remembers + refreshes view/marker
                    d.setContentView(sheetContent(d));  // diagrams + label flip immediately
                }
            }));
            root.addView(head);

            root.addView(label(c, Nv105T.f("ch165_origpill", sheet.key), 16, TX, true));
            TextView used = label(c, t("ch160_used"), 13, DIM, false);
            used.setPadding(0, Math.round(dp(c, 10)), 0, Math.round(dp(c, 6)));
            root.addView(used);

            HorizontalScrollView hs = new HorizontalScrollView(c);
            hs.setHorizontalScrollBarEnabled(false);
            LinearLayout cards = row(c);
            for (String orig : sheet.usedChords()) {
                String disp = Nv160ChordPure.display(orig, st);
                View card = st.instrument == Nv160ChordPure.INST_GUITAR
                        ? new GuitarCard(c, disp) : new PianoCard(c, disp);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        Math.round(dp(c, st.instrument == Nv160ChordPure.INST_GUITAR ? 86 : 118)),
                        Math.round(dp(c, 132)));
                lp.rightMargin = Math.round(dp(c, 10));
                cards.addView(card, lp);
            }
            hs.addView(cards);
            root.addView(hs);


            TextView hint = label(c, logo(st.instrument) + "  " + t("ch160_hint"), 12, DIM, false);
            hint.setPadding(0, Math.round(dp(c, 10)), 0, 0);
            root.addView(hint);
            TextView remake = label(c, t("ch160_remake"), 13, BLUE, false);
            remake.setPadding(0, Math.round(dp(c, 12)), 0, Math.round(dp(c, 4)));
            remake.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    // 290: never blank the sheet for a job that cannot start
                    if (aiJobId != null) {
                        Toast.makeText(c, t("ch290_aibusy"), Toast.LENGTH_SHORT).show();
                        return;
                    }
                    d.dismiss(); sheet = null; curPlace = -1; render(); makeWithAi();
                }
            });
            root.addView(remake);
            // 260: BTC remake beside the AI remake (only when the model is ready)
            if (Nv260Btc.ready(c)) {
                TextView btcRemake = label(c, t("btc260_remake"), 13, BLUE, false);
                btcRemake.setPadding(0, Math.round(dp(c, 8)), 0, Math.round(dp(c, 4)));
                btcRemake.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        if (btcJobId != null) {
                            Toast.makeText(c, t("btc290_err_busy"), Toast.LENGTH_SHORT).show();
                            return;
                        }
                        d.dismiss(); sheet = null; curPlace = -1; render(); makeWithBtc();
                    }
                });
                root.addView(btcRemake);
            }
            TextView aiNote = label(c,
                    t("btc".equals(sheet.refNote) ? "btc260_label" : "ch160_ai_label"), 12, DIM, false);
            root.addView(aiNote);
            return root;
        }

    }

    // ================================================================== synced chord-lyrics canvas
    static final class LinesView extends View {
        final ChordView owner;
        final Paint chordP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint lyricP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint dimP = new Paint(Paint.ANTI_ALIAS_FLAG);

        LinesView(Context c, ChordView owner) { super(c); this.owner = owner; }

        float lineH() { return dp(getContext(), 62); }
        float introH() { return owner.sheet != null && !owner.sheet.intro.isEmpty() ? dp(getContext(), 54) : 0; }
        int lineY(int idx) { return Math.round(introH() + idx * lineH()); }

        @Override protected void onMeasure(int w, int h) {
            int width = MeasureSpec.getSize(w);
            int height = Math.round(introH() + Math.max(1, owner.lyricTexts.size()) * lineH() + dp(getContext(), 40));
            setMeasuredDimension(width, height);
        }

        @Override protected void onDraw(Canvas cv) {
            float d = getResources().getDisplayMetrics().density;
            float pad = 6 * d, width = getWidth() - pad * 2;
            chordP.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            chordP.setTextSize(15 * d);
            chordP.setColor(BLUE);
            lyricP.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            lyricP.setTextSize(21 * d);
            dimP.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            dimP.setTextSize(13 * d);
            dimP.setColor(DIM);

            float y = 0;
            if (owner.sheet != null && !owner.sheet.intro.isEmpty()) {
                cv.drawText(t("ch160_intro"), pad, y + 16 * d, dimP);
                float x = pad;
                for (String orig : owner.sheet.intro) {
                    String disp = Nv160ChordPure.display(orig, owner.st);
                    float wch = chordP.measureText(disp) + 22 * d;
                    RectF r = new RectF(x, y + 22 * d, x + wch, y + 48 * d);
                    Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
                    bg.setColor(CARD);
                    cv.drawRoundRect(r, 13 * d, 13 * d, bg);
                    cv.drawText(disp, x + 11 * d, y + 40 * d, chordP);
                    x += wch + 8 * d;
                    if (x > width) break;
                }
                y += introH();
            }
            for (int i = 0; i < owner.lyricTexts.size(); i++) {
                String text = owner.lyricTexts.get(i);
                boolean cur = i == owner.curLine;
                float ly = y + 48 * d;                       // lyric baseline
                // shrink long lines to fit instead of clipping
                float size = 21 * d;
                lyricP.setTextSize(size);
                while (size > 13 * d && lyricP.measureText(text) > width) {
                    size -= 1 * d;
                    lyricP.setTextSize(size);
                }
                lyricP.setColor(cur ? TX : 0xFF8B93A5);
                cv.drawText(text, pad, ly, lyricP);
                if (owner.sheet != null) {
                    List<Nv160ChordPure.Place> places = owner.sheet.lines.get(i);
                    if (places != null) {
                        String[] words = text.split(" ", -1);
                        float[] wordX = new float[words.length];
                        float x = pad;
                        for (int wi = 0; wi < words.length; wi++) {
                            wordX[wi] = x;
                            x += lyricP.measureText(words[wi] + " ");
                        }
                        chordP.setColor(cur ? MINT : BLUE);
                        float prevEnd232 = -1f;
                        for (int j = 0; j < places.size(); j++) {
                            Nv160ChordPure.Place pl = places.get(j);
                            int wi = Math.max(0, Math.min(pl.word, wordX.length - 1));
                            // 232 Nova 19:36: chord tepat di atas kata tempat
                            // chord berubah (lebar kata diukur), bukan kiri
                            float cx = wordX.length > 0 ? wordX[wi] : pad;
                            String dispW = Nv160ChordPure.display(pl.chord, owner.st);
                            cx = Math.min(cx, pad + width - chordP.measureText(dispW));
                            if (cx < prevEnd232 + 6 * d) cx = prevEnd232 + 6 * d;
                            prevEnd232 = cx + chordP.measureText(dispW);
                            String disp = Nv160ChordPure.display(pl.chord, owner.st);
                            if (cur && j == owner.curPlace) {
                                // r14 marker (ref r14-chord-sync-marker.mp4): pill/badge
                                // behind the chord sounding now; full strength even for
                                // a paler filled chord, dark text on mint like the
                                // make-chords button, so it reads at a glance.
                                float tw = chordP.measureText(disp);
                                Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
                                bg.setColor(MINT);
                                cv.drawRoundRect(new RectF(cx - 7 * d, y + 1 * d,
                                        cx + tw + 7 * d, y + 25 * d), 12 * d, 12 * d, bg);
                                chordP.setColor(0xFF06231B);
                                chordP.setAlpha(255);
                                cv.drawText(disp, cx, y + 20 * d, chordP);
                                chordP.setColor(MINT);
                            } else {
                                // r12: filled (carried/repeated) chords paler than AI-placed
                                chordP.setAlpha(pl.filled ? 165 : 255);
                                cv.drawText(disp, cx, y + 20 * d, chordP);
                            }
                        }
                        chordP.setAlpha(255);
                    }
                }
                y += lineH();
            }
        }
    }

    // ================================================================== diagram cards
    static abstract class Card extends View {
        final String chord;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Card(Context c, String chord) { super(c); this.chord = chord; }
        void bg(Canvas cv, float d) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(CARD);
            cv.drawRoundRect(new RectF(0, 0, getWidth(), getHeight()), 14 * d, 14 * d, p);
            p.setColor(BLUE);
            p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            p.setTextSize(16 * d);
            p.setTextAlign(Paint.Align.CENTER);
            cv.drawText(chord, getWidth() / 2f, 24 * d, p);
            p.setTextAlign(Paint.Align.LEFT);
        }
    }

    /** Guitar fingering diagram drawn in code (standard shapes from Nv160ChordPure). */
    static final class GuitarCard extends Card {
        GuitarCard(Context c, String chord) { super(c, chord); }
        @Override protected void onDraw(Canvas cv) {
            float d = getResources().getDisplayMetrics().density;
            bg(cv, d);
            Nv160ChordPure.Diagram dg = Nv160ChordPure.guitarDiagram(chord);
            if (dg == null) return;
            float left = 16 * d, top = 44 * d;
            float sw = (getWidth() - left * 2) / 5f;         // string spacing
            float fh = (getHeight() - top - 12 * d) / 4f;    // fret spacing (4 frets)
            p.setColor(DIM);
            p.setTextSize(11 * d);
            p.setTextAlign(Paint.Align.CENTER);
            for (int s = 0; s < 6; s++) {
                int f = dg.frets[s];
                String mark = f < 0 ? "×" : f == 0 ? "○" : "";
                if (mark.length() > 0) cv.drawText(mark, left + s * sw, top - 5 * d, p);
            }
            p.setTextAlign(Paint.Align.LEFT);
            // frets + strings
            p.setStyle(Paint.Style.STROKE);
            for (int f = 0; f <= 4; f++) {
                p.setColor(f == 0 && dg.baseFret == 1 ? TX : 0xFF4A5064);
                p.setStrokeWidth(f == 0 && dg.baseFret == 1 ? 3.5f * d : 1.2f * d);
                cv.drawLine(left, top + f * fh, left + 5 * sw, top + f * fh, p);
            }
            p.setColor(0xFF4A5064);
            p.setStrokeWidth(1.2f * d);
            for (int s = 0; s < 6; s++)
                cv.drawLine(left + s * sw, top, left + s * sw, top + 4 * fh, p);
            if (dg.baseFret > 1) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(DIM);
                p.setTextSize(10 * d);
                cv.drawText(dg.baseFret + "fr", 2 * d, top + fh * 0.7f, p);
            }
            // finger dots (barre row drawn as one bar when 3+ strings share the base fret)
            p.setStyle(Paint.Style.FILL);
            p.setColor(BLUE);
            int barreCount = 0;
            for (int f : dg.frets) if (f == 1) barreCount++;
            if (dg.baseFret > 1 && barreCount >= 3) {
                int first = -1, last = -1;
                for (int s = 0; s < 6; s++) if (dg.frets[s] == 1) { if (first < 0) first = s; last = s; }
                cv.drawRoundRect(new RectF(left + first * sw - 5 * d, top + fh * 0.5f - 5 * d,
                        left + last * sw + 5 * d, top + fh * 0.5f + 5 * d), 5 * d, 5 * d, p);
            }
            for (int s = 0; s < 6; s++) {
                int f = dg.frets[s];
                if (f <= 0) continue;
                int rel = dg.baseFret == 1 ? f : f;          // frets are relative to baseFret already
                if (rel > 4) rel = 4;
                cv.drawCircle(left + s * sw, top + (rel - 0.5f) * fh, 5.5f * d, p);
            }
        }
    }

    /** Piano keyboard diagram: two octaves, chord tones highlighted (root = mint). */
    static final class PianoCard extends Card {
        PianoCard(Context c, String chord) { super(c, chord); }
        @Override protected void onDraw(Canvas cv) {
            float d = getResources().getDisplayMetrics().density;
            bg(cv, d);
            int[] pcs = Nv160ChordPure.pianoPcs(chord);
            int rootPc = pcs.length > 0 ? pcs[0] : -1;
            // note names caption
            p.setStyle(Paint.Style.FILL);
            p.setColor(DIM);
            p.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            p.setTextSize(12 * d);
            p.setTextAlign(Paint.Align.CENTER);
            cv.drawText(Nv160ChordPure.pianoNotes(chord), getWidth() / 2f, 42 * d, p);
            p.setTextAlign(Paint.Align.LEFT);
            // keyboard: start at C, 14 white keys (2 octaves)
            float left = 8 * d, top = 52 * d;
            float kw = (getWidth() - left * 2) / 14f;
            float kh = getHeight() - top - 12 * d;
            int[] whitePc = {0, 2, 4, 5, 7, 9, 11};
            for (int i = 0; i < 14; i++) {
                int pc = whitePc[i % 7];
                boolean hit = contains(pcs, pc);
                p.setColor(hit ? (pc == rootPc ? MINT : BLUE) : 0xFFE8EAF0);
                RectF r = new RectF(left + i * kw + 0.5f * d, top, left + (i + 1) * kw - 0.5f * d, top + kh);
                cv.drawRoundRect(r, 2.5f * d, 2.5f * d, p);
            }
            int[] blackAfter = {0, 1, 3, 4, 5};             // white index (in octave) with a black key after it
            int[] blackPc = {1, 3, 6, 8, 10};
            for (int oct = 0; oct < 2; oct++) {
                for (int j = 0; j < blackAfter.length; j++) {
                    int wi = oct * 7 + blackAfter[j];
                    if (wi >= 13) continue;
                    int pc = blackPc[j];
                    boolean hit = contains(pcs, pc);
                    p.setColor(hit ? (pc == rootPc ? MINT : BLUE) : 0xFF15171F);
                    float cx = left + (wi + 1) * kw;
                    RectF r = new RectF(cx - kw * 0.32f, top, cx + kw * 0.32f, top + kh * 0.62f);
                    cv.drawRoundRect(r, 2 * d, 2 * d, p);
                }
            }
        }
        static boolean contains(int[] a, int v) { for (int x : a) if (x == v) return true; return false; }
    }

    // ================================================================== small view helpers
    static float dp(Context c, float v) { return v * c.getResources().getDisplayMetrics().density; }

    static LinearLayout col(Context c, int padDp) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = Math.round(dp(c, padDp));
        l.setPadding(p, p, p, p);
        return l;
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        return l;
    }

    static TextView label(Context c, String s, float sp, int color, boolean bold) {
        TextView tv = new TextView(c);
        tv.setText(s);
        tv.setTextSize(sp);
        tv.setTextColor(color);
        tv.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return tv;
    }

    /** Bottom sheet style dialog (rounded top, dim behind). */
    static Dialog sheetDialog(Context c) {
        Dialog d = new Dialog(c);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window w = d.getWindow();
        if (w != null) {
            GradientDrawable g = new Nv225Gd();
            g.setColor(BG);
            g.setCornerRadii(new float[]{dp(c, 22), dp(c, 22), dp(c, 22), dp(c, 22), 0, 0, 0, 0});
            w.setBackgroundDrawable(g);
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            w.setAttributes(lp);
        }
        return d;
    }
}
