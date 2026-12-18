package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayerImpl;
import com.metrolist.music.MainActivity;
import com.metrolist.music.db.entities.LyricsEntity;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.playback.MusicService;
import java.util.List;

/**
 * NovarioN 1.12 vc49 task 14 (worker mix): A-B Loop.
 * Entry: player ⋯ sheet row "A-B Loop" (Nv119Menu.details, one coordinator line) and long-press on the player progress bar
 * (Nv145PlView arc / landscape bar, pfx lines: armLong / cancelLong / consumeLong). The loop region is drawn on that bar
 * (drawArcRegion / drawBarRegion). No settings row.
 * Sheet: Tandai A / Tandai B (now, or the long-pressed position), loop on/off, save the section with a name (per song, max 30,
 * prefs "ab149_" + mediaId), saved list (tap = load + play from A, ✕ = delete), loop by synced lyric line(s), Hapus loop.
 * Engine: main-thread check timed to B (≤15 ms near B) -> seekTo(A). Song change -> loop stops (saved sections stay).
 * While a loop is active the Crossfade / Smart AutoMix transition of that song is not scheduled (Nv149Mix.pos).
 */
public final class Nv149Ab {
    private Nv149Ab() {}

    static final String TAG = "Nv149Ab";

    static {
        Nv105T.p("ab149_t", "A-B Loop", "A-B Loop", "Boucle A-B", "A-B ismétlés", "A-B ループ", "A-B 循環");
        Nv105T.p("ab149_hint", "Repeat a part of the song", "Ulangi bagian lagu", "Répéter un passage", "A dal egy részének ismétlése", "曲の一部を繰り返す", "重複播放歌曲片段");
        Nv105T.p("ab149_a", "Set A", "Tandai A", "Marquer A", "A jelölése", "A を設定", "設定 A");
        Nv105T.p("ab149_b", "Set B", "Tandai B", "Marquer B", "B jelölése", "B を設定", "設定 B");
        Nv105T.p("ab149_loop", "Loop this part", "Ulangi bagian ini", "Répéter ce passage", "Rész ismétlése", "この部分をループ", "循環此片段");
        Nv105T.p("ab149_save", "Save section", "Simpan bagian", "Enregistrer le passage", "Rész mentése", "区間を保存", "儲存片段");
        Nv105T.p("ab149_clear", "Clear loop", "Hapus loop", "Effacer la boucle", "Ismétlés törlése", "ループを解除", "清除循環");
        Nv105T.p("ab149_saved", "Saved sections", "Bagian tersimpan", "Passages enregistrés", "Mentett részek", "保存した区間", "已儲存的片段");
        Nv105T.p("ab149_none", "No saved sections yet", "Belum ada bagian tersimpan", "Aucun passage enregistré", "Még nincs mentett rész", "保存した区間はまだありません", "尚無已儲存的片段");
        Nv105T.p("ab149_lyr", "Loop by lyric line", "Loop dari baris lirik", "Boucle par ligne de paroles", "Ismétlés dalszövegsor szerint", "歌詞の行でループ", "依歌詞行循環");
        Nv105T.p("ab149_lyr_h", "Tap a line (tap a second line for a range)", "Ketuk satu baris (ketuk baris kedua untuk rentang)",
                "Touchez une ligne (une 2e pour une plage)", "Koppints egy sorra (egy másodikra a tartományhoz)", "行をタップ（2 行目で範囲）", "輕觸一行（再點第二行選取範圍）");
        Nv105T.p("ab149_nolyr", "No synced lyrics for this song", "Lagu ini tidak punya lirik tersinkron", "Pas de paroles synchronisées",
                "Nincs szinkronizált dalszöveg", "同期歌詞がありません", "此歌曲沒有同步歌詞");
        Nv105T.p("ab149_name", "Section name", "Nama bagian", "Nom du passage", "Rész neve", "区間の名前", "片段名稱");
        Nv105T.p("ab149_part", "Part %d", "Bagian %d", "Passage %d", "%d. rész", "区間 %d", "片段 %d");
        Nv105T.p("ab149_ok", "Save", "Simpan", "Enregistrer", "Mentés", "保存", "儲存");
        Nv105T.p("ab149_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("ab149_need", "Set A and B first (B after A)", "Tandai A dan B dulu (B setelah A)", "Marquez d'abord A et B (B après A)",
                "Előbb jelöld A-t és B-t (B A után)", "先に A と B を設定（B は A の後）", "請先設定 A 與 B（B 在 A 之後）");
        Nv105T.p("ab149_on", "Looping %1$s – %2$s", "Mengulang %1$s – %2$s", "Boucle %1$s – %2$s", "Ismétlés: %1$s – %2$s", "ループ中 %1$s – %2$s", "循環中 %1$s – %2$s");
        Nv105T.p("ab149_set", "%1$s set at %2$s", "%1$s ditandai di %2$s", "%1$s marqué à %2$s", "%1$s jelölve: %2$s", "%1$s を %2$s に設定", "%1$s 設在 %2$s");
    }

    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    // =================================================================== engine
    static volatile String id;           // song of the A/B marks
    static volatile long a = -1, b = -1;
    static volatile boolean looping;

    static ExoPlayerImpl player() { try { return Nv119Menu.player(); } catch (Throwable t) { return null; } }
    static String curId(ExoPlayerImpl p) { try { MediaItem m = p == null ? null : p.getCurrentMediaItem(); return m == null ? null : m.mediaId; } catch (Throwable t) { return null; } }

    static final Runnable CHECK = new Runnable() { public void run() { check(); } };

    static void check() {
        NvUtil.MAIN.removeCallbacks(CHECK);
        if (!looping) return;
        ExoPlayerImpl p = player();
        String cid = curId(p);
        if (p == null || cid == null || !cid.equals(id)) { stop(); return; }   // song changed -> loop off (marks reset)
        long pos = p.getCurrentPosition();
        if (pos > b + Nv149AbPure.PAST_B) { stop(); return; }                  // user seeked past B -> leaves the loop
        if (Nv149AbPure.shouldJump(pos, a, b)) { p.seekTo(a); pos = a; }
        float sp = 1f;
        try { sp = p.getPlaybackParameters().speed; } catch (Throwable ignored) {}
        long d = p.isPlaying() ? Nv149AbPure.nextCheck(pos, a, b, sp) : 250;
        NvUtil.MAIN.postDelayed(CHECK, d);
    }

    static void start() {
        if (!Nv149AbPure.valid(a, b) || id == null) return;
        looping = true;
        cancelTransition();
        check();
        changed();
    }

    static void stop() {
        boolean was = looping;
        looping = false;
        NvUtil.MAIN.removeCallbacks(CHECK);
        if (was) restoreTransition();
        changed();
    }

    static void clear() { stop(); a = -1; b = -1; changed(); }

    /** Nv149Mix.pos: true = do not schedule the Crossfade / AutoMix transition for the current song. */
    static boolean holdsCrossfade(MusicService s) {
        if (!looping || s == null) return false;
        String cid = curId(s.player);
        return cid != null && cid.equals(id);
    }

    static void cancelTransition() { restoreTransition(); }
    static void restoreTransition() {
        try { final MusicService s = Nv119Menu.service(); if (s != null) NvUtil.MAIN.post(new Runnable() { public void run() { try { s.scheduleCrossfade(); } catch (Throwable ignored) {} } }); } catch (Throwable ignored) {}
    }

    // live refresh of the open sheet
    static volatile Runnable onChange;
    static void changed() { Runnable r = onChange; if (r != null) NvUtil.MAIN.post(r); }

    // =================================================================== saved sections
    static SharedPreferences sp() { return NvCtx.prefs(); }
    static String key(String sid) { return "ab149_" + sid; }
    static List<Nv149AbPure.Loop> saved(String sid) { try { return Nv149AbPure.parse(sp().getString(key(sid), "")); } catch (Throwable t) { return new java.util.ArrayList<Nv149AbPure.Loop>(); } }

    // =================================================================== player ⋯ sheet row (coordinator: one line in Nv119Menu.details)
    static void menuRow(final Activity act, final Dialog d, LinearLayout g, final MediaMetadata md) {
        String sub = looping && md != null && md.id != null && md.id.equals(id)
                ? String.format(t("ab149_on"), Nv149AbPure.time(a), Nv149AbPure.time(b)) : t("ab149_hint");
        Nv119Menu.rowV(act, g, "repeat", t("ab149_t"), sub, null, new View.OnClickListener() { public void onClick(View v) {
            d.dismiss();
            show(act, -1);
        }});
    }

    // =================================================================== long-press on the progress bar (pfx: Nv145PlView)
    static Runnable longR;
    static boolean longFired;

    /** ACTION_DOWN on the progress bar (seek mode): arms a 500 ms long-press. */
    static void armLong(final View v, final float frac, final long durMs) {
        cancelLong();
        longFired = false;
        longR = new Runnable() { public void run() {
            longR = null;
            longFired = true;
            try { v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); } catch (Throwable ignored) {}
            Context c = v.getContext();
            if (c instanceof Activity) show((Activity) c, durMs > 0 ? (long) (frac * durMs) : -1);
        }};
        NvUtil.MAIN.postDelayed(longR, 500);
    }

    /** ACTION_MOVE beyond touch slop. */
    static void cancelLong() { Runnable r = longR; longR = null; if (r != null) NvUtil.MAIN.removeCallbacks(r); }

    /** ACTION_UP / CANCEL: true = the long-press fired (skip the seek). */
    static boolean consumeLong() {
        Runnable r = longR;
        longR = null;
        if (r != null) NvUtil.MAIN.removeCallbacks(r);
        boolean f = longFired;
        longFired = false;
        return f;
    }

    // =================================================================== loop region on the bar (pfx: Nv145PlView)
    static boolean regionFor(String sid) { return sid != null && sid.equals(id) && a >= 0; }

    static void drawArcRegion(Canvas c, RectF oval, float[] arc, String sid, long dur, Paint p, float density) {
        if (dur <= 0 || !regionFor(sid)) return;
        int save = c.save();
        try {
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            float fa = Math.max(0f, Math.min(1f, a / (float) dur));
            float aA = Nv145PlPure.angleOf(arc, fa);
            if (Nv149AbPure.valid(a, b)) {
                float fb = Math.max(0f, Math.min(1f, b / (float) dur));
                float aB = Nv145PlPure.angleOf(arc, fb);
                p.setStrokeWidth(7f * density);
                p.setColor(looping ? 0x9988D8FF : 0x5588D8FF);
                c.drawArc(oval, aA, aB - aA, false, p);
                mark(c, arc, fb, p, density);
            }
            mark(c, arc, fa, p, density);
        } finally { c.restoreToCount(save); }
    }

    static void mark(Canvas c, float[] arc, float f, Paint p, float density) {
        float[] pt = Nv145PlPure.pointOf(arc, f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF88D8FF);
        c.drawCircle(pt[0], pt[1], 4.5f * density, p);
        p.setStyle(Paint.Style.STROKE);
    }

    static void drawBarRegion(Canvas c, RectF bar, String sid, long dur, Paint p, float density) {
        if (dur <= 0 || !regionFor(sid)) return;
        Paint.Style st = p.getStyle();
        try {
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            float xa = bar.left + bar.width() * Math.max(0f, Math.min(1f, a / (float) dur));
            if (Nv149AbPure.valid(a, b)) {
                float xb = bar.left + bar.width() * Math.max(0f, Math.min(1f, b / (float) dur));
                p.setColor(looping ? 0x9988D8FF : 0x5588D8FF);
                c.drawRoundRect(new RectF(xa, bar.top - 2.5f * density, xb, bar.bottom + 2.5f * density), 3 * density, 3 * density, p);
                p.setColor(0xFF88D8FF);
                c.drawCircle(xb, bar.centerY(), 4f * density, p);
            }
            p.setColor(0xFF88D8FF);
            c.drawCircle(xa, bar.centerY(), 4f * density, p);
        } finally { p.setStyle(st); }
    }

    // =================================================================== sheet
    static volatile Dialog dlg;

    static void show(final Activity act, final long suggest) {
        try {
            try { if (dlg != null) dlg.dismiss(); } catch (Throwable ignored) {}
            final ExoPlayerImpl p = player();
            final String sid = curId(p);
            if (p == null || sid == null) return;
            if (!sid.equals(id)) { stop(); id = sid; a = -1; b = -1; }
            final long dur = Math.max(0, p.getDuration());
            if (suggest >= 0) {   // long-press: mark the pressed position (A first, then B)
                if (a < 0 || Nv149AbPure.valid(a, b)) { a = suggest; b = -1; stop(); toast(act, "A", suggest); }
                else if (suggest > a) { b = suggest; toast(act, "B", suggest); start(); }
                else { a = suggest; toast(act, "A", suggest); }
            }
            final Dialog d = new Dialog(act);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            dlg = d;
            final LinearLayout root = new LinearLayout(act);
            root.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable bg = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{Nv119Menu.BG_TOP, Nv119Menu.BG_BOT});
            float r28 = dp(act, 28);
            bg.setCornerRadii(new float[]{r28, r28, r28, r28, 0, 0, 0, 0});
            root.setBackground(bg);
            root.setPadding(dp(act, 16), dp(act, 10), dp(act, 16), dp(act, 14));
            View handle = new View(act);
            handle.setBackground(Nv119Menu.box(0x66FFFFFF, dp(act, 3), 0, act));
            LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(dp(act, 40), dp(act, 5));
            hl.gravity = Gravity.CENTER_HORIZONTAL; hl.bottomMargin = dp(act, 12);
            root.addView(handle, hl);
            TextView title = Nv119Menu.tv(act, t("ab149_t"), 19, Nv119Menu.TXT, true);
            root.addView(title);
            String songT = "";
            try { songT = String.valueOf(p.getCurrentMediaItem().mediaMetadata.title); } catch (Throwable ignored) {}
            TextView song = Nv119Menu.tv(act, songT, 13.5f, Nv119Menu.SUB, false);
            song.setSingleLine(true); song.setEllipsize(android.text.TextUtils.TruncateAt.END);
            root.addView(song);

            final ScrollView sc = new ScrollView(act);
            final LinearLayout body = new LinearLayout(act);
            body.setOrientation(LinearLayout.VERTICAL);
            body.setPadding(0, dp(act, 12), 0, 0);
            sc.addView(body, new ViewGroup.LayoutParams(-1, -2));
            root.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1f));

            final Runnable[] fill = new Runnable[1];
            fill[0] = new Runnable() { public void run() {
                if (!d.isShowing() && body.getChildCount() > 0) return;
                body.removeAllViews();
                build(act, d, body, sid, dur, fill[0]);
            }};
            onChange = fill[0];
            fill[0].run();
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { public void onDismiss(android.content.DialogInterface x) {
                if (onChange == fill[0]) onChange = null;
                if (dlg == d) dlg = null;
            }});
            d.setContentView(root);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(0));
                w.setGravity(Gravity.BOTTOM);
                w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, Math.round(act.getResources().getDisplayMetrics().heightPixels * 0.78f));
                w.setDimAmount(0.5f);
                try { w.setWindowAnimations(android.R.style.Animation_InputMethod); } catch (Throwable ignored) {}
            }
            d.show();
        } catch (Throwable t) { Log.w(TAG, "show", t); }
    }

    static void toast(Context c, String which, long ms) {
        try { Toast.makeText(c, String.format(t("ab149_set"), which, Nv149AbPure.time(ms)), Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {}
    }

    static TextView chip(Context c, String s, boolean on) {
        TextView v = Nv119Menu.tv(c, s, 14.5f, on ? 0xFF1B1238 : Nv119Menu.TXT, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10));
        v.setBackground(Nv119Menu.box(on ? 0xFFFFFFFF : Nv119Menu.PILL, dp(c, 22), Nv119Menu.CARD_LINE, c));
        return v;
    }

    static long now() { ExoPlayerImpl p = player(); return p == null ? -1 : p.getCurrentPosition(); }

    static void build(final Activity act, final Dialog d, LinearLayout body, final String sid, final long dur, final Runnable refill) {
        // A / B marks
        LinearLayout g = Nv119Menu.card(act, body);
        LinearLayout marks = new LinearLayout(act);
        marks.setPadding(dp(act, 12), dp(act, 10), dp(act, 12), dp(act, 10));
        TextView ta = chip(act, "A  " + Nv149AbPure.time(a), a >= 0), tb = chip(act, "B  " + Nv149AbPure.time(b), b >= 0);
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(0, -2, 1f);
        ml.rightMargin = dp(act, 6);
        marks.addView(ta, ml);
        LinearLayout.LayoutParams ml2 = new LinearLayout.LayoutParams(0, -2, 1f);
        ml2.leftMargin = dp(act, 6);
        marks.addView(tb, ml2);
        g.addView(marks);
        ta.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            long n = now(); if (n < 0) return;
            a = n; if (b >= 0 && !Nv149AbPure.valid(a, b)) { b = -1; stop(); }
            if (looping) start();
            refill.run();
        }});
        tb.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            long n = now(); if (n < 0) return;
            if (a < 0 || !Nv149AbPure.valid(a, n)) { Toast.makeText(act, t("ab149_need"), Toast.LENGTH_SHORT).show(); return; }
            b = n; start();
            refill.run();
        }});
        TextView hint = Nv119Menu.tv(act, t("ab149_a") + " / " + t("ab149_b") + " = " + "▶ " + Nv149AbPure.time(now()), 12, Nv119Menu.SUB, false);
        hint.setPadding(dp(act, 16), 0, dp(act, 16), dp(act, 8));
        g.addView(hint);

        // loop switch + save + clear
        final android.widget.Switch sw = new android.widget.Switch(act);
        sw.setChecked(looping);
        try {
            sw.setThumbTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{0xFFFFFFFF, 0xFFD8D2F0}));
            sw.setTrackTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{Nv119Menu.ACC, 0xFF5A5185}));
        } catch (Throwable ignored) {}
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() { public void onCheckedChanged(android.widget.CompoundButton x, boolean on) {
            if (on == looping) return;
            if (on) {
                if (!Nv149AbPure.valid(a, b)) { Toast.makeText(act, t("ab149_need"), Toast.LENGTH_SHORT).show(); x.setChecked(false); return; }
                ExoPlayerImpl p = player();
                if (p != null && (p.getCurrentPosition() < a || p.getCurrentPosition() > b)) p.seekTo(a);
                start();
            } else stop();
        }});
        LinearLayout g2 = Nv119Menu.card(act, body);
        Nv119Menu.rowV(act, g2, "repeat", t("ab149_loop"), Nv149AbPure.valid(a, b) ? Nv149AbPure.time(a) + " – " + Nv149AbPure.time(b) : null, sw,
                new View.OnClickListener() { public void onClick(View v) { sw.setChecked(!sw.isChecked()); } });
        Nv119Menu.rowV(act, g2, "plus", t("ab149_save"), null, null, new View.OnClickListener() { public void onClick(View v) {
            if (!Nv149AbPure.valid(a, b)) { Toast.makeText(act, t("ab149_need"), Toast.LENGTH_SHORT).show(); return; }
            askName(act, sid, refill);
        }});
        Nv119Menu.rowV(act, g2, "close", t("ab149_clear"), null, null, new View.OnClickListener() { public void onClick(View v) { clear(); refill.run(); } });

        // saved sections
        TextView hs = Nv119Menu.tv(act, t("ab149_saved"), 14, Nv119Menu.SUB, true);
        hs.setPadding(dp(act, 6), dp(act, 6), 0, dp(act, 6));
        body.addView(hs);
        LinearLayout g3 = Nv119Menu.card(act, body);
        final List<Nv149AbPure.Loop> list = saved(sid);
        if (list.isEmpty()) {
            TextView e = Nv119Menu.tv(act, t("ab149_none"), 13.5f, Nv119Menu.SUB, false);
            e.setPadding(dp(act, 16), dp(act, 12), dp(act, 16), dp(act, 12));
            g3.addView(e);
        }
        for (int i = list.size() - 1; i >= 0; i--) {
            final int idx = i;
            final Nv149AbPure.Loop l = list.get(i);
            TextView x = Nv119Menu.tv(act, "✕", 16, Nv119Menu.SUB, true);
            x.setPadding(dp(act, 12), dp(act, 6), dp(act, 4), dp(act, 6));
            x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                try { sp().edit().putString(key(sid), Nv149AbPure.remove(sp().getString(key(sid), ""), idx)).apply(); } catch (Throwable ignored) {}
                refill.run();
            }});
            Nv119Menu.rowV(act, g3, "music", l.name, Nv149AbPure.time(l.a) + " – " + Nv149AbPure.time(l.b), x, new View.OnClickListener() { public void onClick(View v) {
                load(l.a, l.b, sid);
                refill.run();
            }});
        }

        // loop by lyric line
        TextView hl = Nv119Menu.tv(act, t("ab149_lyr"), 14, Nv119Menu.SUB, true);
        hl.setPadding(dp(act, 6), dp(act, 12), 0, dp(act, 2));
        body.addView(hl);
        final LinearLayout g4 = Nv119Menu.card(act, body);
        lyrics(act, g4, sid, dur, refill);
    }

    static void load(long la, long lb, String sid) {
        id = sid; a = la; b = lb;
        ExoPlayerImpl p = player();
        if (p != null) { p.seekTo(la); if (!p.getPlayWhenReady()) p.play(); }
        start();
    }

    static void askName(final Activity act, final String sid, final Runnable refill) {
        final EditText et = new EditText(act);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        et.setSingleLine(true);
        et.setText(String.format(t("ab149_part"), saved(sid).size() + 1));
        et.selectAll();
        et.setTextColor(Nv119Menu.TXT);
        LinearLayout box = new LinearLayout(act);
        box.setPadding(dp(act, 20), dp(act, 8), dp(act, 20), 0);
        box.addView(et, new LinearLayout.LayoutParams(-1, -2));
        final long la = a, lb = b;
        android.app.AlertDialog ad = new android.app.AlertDialog.Builder(act, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(t("ab149_name")).setView(box)
                .setPositiveButton(t("ab149_ok"), new android.content.DialogInterface.OnClickListener() { public void onClick(android.content.DialogInterface di, int w) {
                    String n = Nv149AbPure.clean(et.getText().toString());
                    if (n.length() == 0) n = String.format(t("ab149_part"), saved(sid).size() + 1);
                    try { sp().edit().putString(key(sid), Nv149AbPure.add(sp().getString(key(sid), ""), n, la, lb)).apply(); } catch (Throwable ignored) {}
                    refill.run();
                }})
                .setNegativeButton(t("ab149_cancel"), null).create();
        ad.show();
    }

    /** Synced lines of the current song: the player's own lyrics (same source as the vinyl player), parsed by Nv121Lrc. */
    static void lyrics(final Activity act, final LinearLayout g, final String sid, final long dur, final Runnable refill) {
        String raw = null;
        try {
            if (act instanceof MainActivity && ((MainActivity) act).playerConnection != null) {
                Object le = ((MainActivity) act).playerConnection.currentLyrics.getValue();
                if (le instanceof LyricsEntity && sid.equals(((LyricsEntity) le).id)) raw = ((LyricsEntity) le).lyrics;
            }
        } catch (Throwable t) { Log.w(TAG, "lyrics", t); }
        Nv121Lrc.Lyrics L = null;
        try { if (!Nv121Lrc.notFound(raw)) L = Nv121Lrc.parse(raw, dur); } catch (Throwable t) { Log.w(TAG, "lrc", t); }
        if (L == null || !L.synced || L.lines.isEmpty()) {
            TextView e = Nv119Menu.tv(act, t("ab149_nolyr"), 13.5f, Nv119Menu.SUB, false);
            e.setPadding(dp(act, 16), dp(act, 12), dp(act, 16), dp(act, 12));
            g.addView(e);
            return;
        }
        TextView h = Nv119Menu.tv(act, t("ab149_lyr_h"), 12, Nv119Menu.SUB, false);
        h.setPadding(dp(act, 16), dp(act, 8), dp(act, 16), dp(act, 4));
        g.addView(h);
        final long[] starts = new long[L.lines.size()];
        for (int i = 0; i < starts.length; i++) starts[i] = L.lines.get(i).t;
        for (int i = 0; i < starts.length; i++) {
            final int k = i;
            String txt = L.lines.get(i).text;
            if (txt == null || txt.trim().length() == 0) continue;
            long[] rg = Nv149AbPure.lineRange(starts, i, i, dur);
            boolean in = Nv149AbPure.valid(a, b) && sid.equals(id) && rg[0] >= a - 30 && rg[1] <= b + 30;
            TextView v = Nv119Menu.tv(act, txt.trim(), 14.5f, in ? 0xFF1B1238 : Nv119Menu.TXT, in);
            v.setPadding(dp(act, 14), dp(act, 9), dp(act, 14), dp(act, 9));
            if (in) v.setBackground(Nv119Menu.box(0xFFC4A8FF, dp(act, 10), 0, act));
            v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                long[] r;
                if (lyrPick >= 0 && lyrPickId != null && lyrPickId.equals(sid) && lyrPick != k && SystemClock.uptimeMillis() - lyrPickAt < 20000) {
                    r = Nv149AbPure.lineRange(starts, lyrPick, k, dur);   // second tap: range
                    lyrPick = -1;
                } else {
                    r = Nv149AbPure.lineRange(starts, k, k, dur);
                    lyrPick = k; lyrPickId = sid; lyrPickAt = SystemClock.uptimeMillis();
                }
                if (r == null) return;
                load(r[0], r[1], sid);
                refill.run();
            }});
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.leftMargin = dp(act, 6); lp.rightMargin = dp(act, 6);
            g.addView(v, lp);
        }
    }

    static int lyrPick = -1;
    static String lyrPickId;
    static long lyrPickAt;
}
