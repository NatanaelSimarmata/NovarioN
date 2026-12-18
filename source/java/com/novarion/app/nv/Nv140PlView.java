package com.novarion.app.nv;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.List;

/**
 * 1.03 vc40 worker "player": the video surface + own controls (no media3-ui in the app).
 * Tap = show/hide controls; double-tap left/right half = -10 s / +10 s; centre play/pause; seek bar + time;
 * gear = quality sheet (Otomatis + available qualities); fullscreen toggle (owner switches layout/orientation).
 */
final class Nv140PlView extends FrameLayout implements Nv140PlEngine.Cb {
    interface Owner { void onFullscreen(boolean on); void onEnded(); void onRetry(); }
    /** vc41 watch: optional extra callbacks of the watch page (˅ minimize + swipe-down drag). */
    interface Ext { void onMinimize(); void onDrag(float dy); void onDragEnd(float dy, float vy); void onPrev(); void onNext(); }

    final Activity a;
    final Nv140PlEngine eng;
    final TextureView tex;
    final FrameLayout fit;
    final LinearLayout controls; final FrameLayout scrim;
    final Nv140PlKit.Ic bigBtn; final View bigWrap;
    final ProgressBar spin;
    final TextView timeTv, liveBadge, errTv, seekHint, qualityTv;
    final SeekBar seek;
    final LinearLayout errBox;
    final Nv140PlKit.Ic fsBtn, gearBtn;
    final Nv140PlKit.Ic downBtn, ccBtn;          // vc41 watch
    final TextView ccTv;                          // vc41 watch: caption text (own renderer)
    final TextView backLive;                      // 1.23 vc23 (yt) C4/C5: "Kembali ke LIVE" while behind the live edge
    boolean liveBehind, dvrShown;
    boolean noDvrHinted;                          // 1.23 r2: "this live can't be rewound" shown once per live video
    List<Nv140WtCc.Track> ccTracks; Nv140WtCc.Track ccSel; List<Nv140WtCc.Cue> cues; int ccGen;
    String qLabel = "";
    boolean mini;                                 // vc41 watch: shown inside the floating mini player
    float dragY0, dragX0; boolean dragOn; android.view.VelocityTracker vt;
    Nv156YtHold hold;                             // r5-yt item 4: press-and-hold = 2× (watch page only)
    Owner owner;
    int vw = 16, vh = 9; float par = 1f;
    boolean fullscreen, dragging, shown = true, ended, minimal;
    int state;
    final Runnable hider = new Runnable() { public void run() { if (eng.wantsPlay() && !dragging) showControls(false); } };
    final Runnable ticker = new Runnable() { public void run() { tick(); postDelayed(this, 500); } };

    Nv140PlView(Activity act, boolean minimal) {
        super(act);
        this.a = act; this.minimal = minimal;
        setBackgroundColor(Color.BLACK);
        fit = new FrameLayout(act) {
            @Override protected void onMeasure(int ws, int hs) {
                int W = MeasureSpec.getSize(ws), H = MeasureSpec.getSize(hs);
                float ar = vh > 0 ? vw * par / vh : 16f / 9f;
                int w = W, h = Math.round(W / ar);
                if (h > H && H > 0) { h = H; w = Math.round(H * ar); }
                super.onMeasure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY));
            }
        };
        tex = new TextureView(act);
        fit.addView(tex, new LayoutParams(-1, -1));
        addView(fit, new LayoutParams(-2, -2, Gravity.CENTER));
        eng = new Nv140PlEngine(act, tex, this);
        eng.useSession = !minimal;                // 1.23 vc23: watch page keeps the session speed (Shorts do not)

        int dp8 = Nv140PlKit.dp(act, 8);
        // vc41 watch: captions (below the controls scrim, so they stay visible when the controls hide)
        ccTv = Nv140PlKit.tv(act, "", 15, 0xFFFFFFFF, false);
        ccTv.setGravity(Gravity.CENTER);
        ccTv.setBackground(Nv140PlKit.round(0xB0000000, Nv140PlKit.dp(act, 3)));
        ccTv.setPadding(dp8, dp8 / 4, dp8, dp8 / 4);
        ccTv.setVisibility(GONE);
        LayoutParams cclp = new LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        cclp.setMargins(dp8 * 2, 0, dp8 * 2, Nv140PlKit.dp(act, 34));
        addView(ccTv, cclp);
        scrim = new FrameLayout(act);
        scrim.setBackgroundColor(0x66000000);
        addView(scrim, new LayoutParams(-1, -1));

        spin = new ProgressBar(act);
        try { spin.setIndeterminateTintList(ColorStateList.valueOf(Nv140PlKit.RED)); } catch (Throwable ignored) {}
        addView(spin, new LayoutParams(Nv140PlKit.dp(act, 44), Nv140PlKit.dp(act, 44), Gravity.CENTER));

        bigBtn = Nv140PlKit.icon(act, "pause", 0xFFFFFFFF);
        FrameLayout bw = new FrameLayout(act);
        bw.setBackground(Nv140PlKit.round(0x55000000, 999));
        bw.addView(bigBtn, new LayoutParams(Nv140PlKit.dp(act, 34), Nv140PlKit.dp(act, 34), Gravity.CENTER));
        bigWrap = bw;
        // 247 Nova: tombol < > di samping pause tengah
        LinearLayout centerRow = new LinearLayout(act);
        centerRow.setGravity(Gravity.CENTER);
        TextView prevB = navBtn(act, "\u003C");
        prevB.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (owner instanceof Ext) ((Ext) owner).onPrev(); kick(); } });
        TextView nextB = navBtn(act, "\u003E");
        nextB.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (owner instanceof Ext) ((Ext) owner).onNext(); kick(); } });
        LinearLayout.LayoutParams nb = new LinearLayout.LayoutParams(Nv140PlKit.dp(act, 52), Nv140PlKit.dp(act, 52));
        nb.rightMargin = Nv140PlKit.dp(act, 28);
        centerRow.addView(prevB, nb);
        centerRow.addView(bw, new LinearLayout.LayoutParams(Nv140PlKit.dp(act, 60), Nv140PlKit.dp(act, 60)));
        LinearLayout.LayoutParams nb2 = new LinearLayout.LayoutParams(Nv140PlKit.dp(act, 52), Nv140PlKit.dp(act, 52));
        nb2.leftMargin = Nv140PlKit.dp(act, 28);
        centerRow.addView(nextB, nb2);
        scrim.addView(centerRow, new LayoutParams(-2, -2, Gravity.CENTER));
        bw.setOnClickListener(new OnClickListener() { public void onClick(View v) {
            if (ended) { ended = false; eng.seekTo(0); eng.play(); } else eng.toggle();
            refreshBig(); kick();
        }});

        // top bar (vc41): ˅ minimize + LIVE badge (left), CC + gear (right). No ⋮, no Cast (Nova). Quality label moved into the sheet title.
        LinearLayout top = new LinearLayout(act);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp8 / 2, dp8 / 2, dp8 / 2, 0);
        downBtn = Nv140PlKit.icon(act, "down", 0xFFFFFFFF);
        top.addView(downBtn, new LinearLayout.LayoutParams(Nv140PlKit.dp(act, 40), Nv140PlKit.dp(act, 40)));
        downBtn.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (owner instanceof Ext) ((Ext) owner).onMinimize(); } });
        downBtn.setVisibility(GONE);
        liveBadge = Nv140PlKit.tv(act, Nv140PlKit.t("pl140_live"), 11, 0xFFFFFFFF, true);
        liveBadge.setBackground(Nv140PlKit.round(Nv140PlKit.RED_BTN, Nv140PlKit.dp(act, 2)));
        liveBadge.setPadding(dp8 / 2 + 2, 2, dp8 / 2 + 2, 2);
        liveBadge.setVisibility(GONE);
        liveBadge.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (liveBehind) { eng.goLive(); loading(); kick(); } } });
        top.addView(liveBadge);
        View sp = new View(act); top.addView(sp, new LinearLayout.LayoutParams(0, 1, 1));
        qualityTv = Nv140PlKit.tv(act, "", 12, 0xFFFFFFFF, false);   // kept (not attached) for the label text
        ccBtn = Nv140PlKit.icon(act, "cc", 0xFFFFFFFF);
        top.addView(ccBtn, new LinearLayout.LayoutParams(Nv140PlKit.dp(act, 40), Nv140PlKit.dp(act, 40)));
        ccBtn.setOnClickListener(new OnClickListener() { public void onClick(View v) { Nv152YtSheet.captions(Nv140PlView.this); kick(); } });
        ccBtn.setVisibility(GONE);
        gearBtn = Nv140PlKit.icon(act, "gear", 0xFFFFFFFF);
        top.addView(gearBtn, new LinearLayout.LayoutParams(Nv140PlKit.dp(act, 40), Nv140PlKit.dp(act, 40)));
        gearBtn.setOnClickListener(new OnClickListener() { public void onClick(View v) { Nv152YtSheet.gear(Nv140PlView.this); kick(); } });   // 1.23 vc23 C4
        scrim.addView(top, new LayoutParams(-1, -2, Gravity.TOP));

        // bottom bar: time, seek, fullscreen
        controls = new LinearLayout(act);
        controls.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = new LinearLayout(act);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp8 + 4, 0, dp8 / 2, 0);
        timeTv = Nv140PlKit.tv(act, "0:00 / 0:00", 12, 0xFFFFFFFF, false);
        row.addView(timeTv);
        backLive = Nv140PlKit.tv(act, "\u25CF  " + Nv105T.t("yt152_back_live"), 12, 0xFFFFFFFF, true);
        backLive.setPadding(dp8, dp8 / 2, dp8, dp8 / 2);
        backLive.setBackground(Nv140PlKit.round(0x66000000, Nv140PlKit.dp(act, 14)));
        backLive.setVisibility(GONE);
        backLive.setOnClickListener(new OnClickListener() { public void onClick(View v) { eng.goLive(); loading(); kick(); } });
        LinearLayout.LayoutParams bll = new LinearLayout.LayoutParams(-2, -2); bll.leftMargin = dp8;
        row.addView(backLive, bll);
        View sp2 = new View(act); row.addView(sp2, new LinearLayout.LayoutParams(0, 1, 1));
        fsBtn = Nv140PlKit.icon(act, "fullscreen", 0xFFFFFFFF);
        row.addView(fsBtn, new LinearLayout.LayoutParams(Nv140PlKit.dp(act, 40), Nv140PlKit.dp(act, 40)));
        fsBtn.setOnClickListener(new OnClickListener() { public void onClick(View v) { setFullscreen(!fullscreen); if (owner != null) owner.onFullscreen(fullscreen); kick(); } });
        controls.addView(row);
        seek = new SeekBar(act);
        seek.setMax(1000);
        seek.setPadding(dp8 + 4, 0, dp8 + 4, dp8 / 2);
        try {
            seek.setProgressTintList(ColorStateList.valueOf(Nv140PlKit.RED));
            seek.setThumbTintList(ColorStateList.valueOf(Nv140PlKit.RED));
            seek.setSecondaryProgressTintList(ColorStateList.valueOf(0x99FFFFFF));
            seek.setProgressBackgroundTintList(ColorStateList.valueOf(0x55FFFFFF));
        } catch (Throwable ignored) {}
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean user) {
                if (!user) return;
                if (eng.live) {   // 1.23 vc23 C5: DVR bar shows how far behind live the drop point is
                    if (eng.dvrReady()) { long head = eng.dvr.headMs(); long pos = Nv152YtPure.posOfBar(p, eng.dvr.oldestMs(), head); timeTv.setText(p >= 995 ? Nv140PlKit.t("pl140_live") : Nv152YtPure.behindText(head - pos)); }
                    return;
                }
                long d = eng.duration(); timeTv.setText(Nv140PlKit.time(d * p / 1000) + " / " + Nv140PlKit.time(d));
            }
            public void onStartTrackingTouch(SeekBar s) { dragging = true; removeCallbacks(hider); }
            public void onStopTrackingTouch(SeekBar s) {
                dragging = false;
                if (eng.live) {
                    if (eng.dvrReady()) { eng.dvrSeek(Nv152YtPure.posOfBar(s.getProgress(), eng.dvr.oldestMs(), eng.dvr.headMs())); loading(); }
                    kick(); return;
                }
                long d = eng.duration(); if (d > 0) { ended = false; eng.seekTo(d * s.getProgress() / 1000); } kick();
            }
        });
        controls.addView(seek, new LinearLayout.LayoutParams(-1, -2));
        scrim.addView(controls, new LayoutParams(-1, -2, Gravity.BOTTOM));

        seekHint = Nv140PlKit.tv(act, "", 14, 0xFFFFFFFF, true);
        seekHint.setBackground(Nv140PlKit.round(0x88000000, Nv140PlKit.dp(act, 20)));
        seekHint.setPadding(dp8 * 2, dp8, dp8 * 2, dp8);
        seekHint.setVisibility(GONE);
        addView(seekHint, new LayoutParams(-2, -2, Gravity.CENTER));

        errBox = new LinearLayout(act);
        errBox.setOrientation(LinearLayout.VERTICAL);
        errBox.setGravity(Gravity.CENTER);
        errBox.setBackgroundColor(0xEE000000);
        errTv = Nv140PlKit.tv(act, "", 14, 0xFFFFFFFF, false);
        errTv.setGravity(Gravity.CENTER);
        errTv.setPadding(dp8 * 3, 0, dp8 * 3, dp8);
        errBox.addView(errTv);
        TextView retry = Nv140PlKit.tv(act, Nv140PlKit.t("pl140_retry"), 14, 0xFFFFFFFF, true);
        retry.setPadding(dp8 * 2, dp8, dp8 * 2, dp8);
        Nv140PlKit.press(retry, 0x33FFFFFF, 0xFF303030, dp8);
        retry.setOnClickListener(new OnClickListener() { public void onClick(View v) { errBox.setVisibility(GONE); spin.setVisibility(VISIBLE); if (owner != null) owner.onRetry(); } });
        errBox.addView(retry);
        errBox.setVisibility(GONE);
        addView(errBox, new LayoutParams(-1, -1));

        if (minimal) { scrim.setVisibility(GONE); gearBtn.setVisibility(GONE); }
        if (!minimal) hold = new Nv156YtHold(this);   // r5-yt item 4

        final GestureDetector gd = new GestureDetector(act, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return true; }
            @Override public boolean onSingleTapConfirmed(MotionEvent e) {
                if (Nv140PlView.this.minimal) { eng.toggle(); return true; }
                showControls(!shown); return true;
            }
            @Override public void onLongPress(MotionEvent e) { if (hold != null) hold.longPress(e); }   // r5-yt item 4
            @Override public boolean onDoubleTapEvent(MotionEvent e) { if (hold != null) hold.doubleTapEvent(e); return false; }   // r5-yt
            @Override public boolean onDoubleTap(MotionEvent e) {
                if (Nv140PlView.this.minimal) return false;
                boolean fwd = e.getX() > getWidth() / 2f;
                if (eng.live) {   // 1.23 vc23 C5: ±10 s inside the DVR window (forward only while behind)
                    if (!eng.dvrReady()) {   // 1.23 r2: clear message instead of nothing when the live has no DVR
                        if (!fwd && eng.dvrState == 2) { hintLong(Nv153Yt.t("yt153_dvr_none"), 2200); return true; }
                        return false;
                    }
                    if (fwd && !liveBehind) return false;
                    eng.dvrSeek(eng.livePosMs() + (fwd ? 10000 : -10000));
                    loading();
                    hint(Nv105T.t(fwd ? "yt152_fwd10" : "yt152_back10"));
                    return true;
                }
                long p = eng.position() + (fwd ? 10000 : -10000);
                ended = false;
                eng.seekTo(Math.max(0, p));
                hint(Nv105T.t(fwd ? "yt152_fwd10" : "yt152_back10"));
                return true;
            }
        });
        final int slop = android.view.ViewConfiguration.get(act).getScaledTouchSlop() * 2;
        setOnTouchListener(new OnTouchListener() { public boolean onTouch(View v, MotionEvent e) {
            if (hold != null && hold.touch(e)) { gd.onTouchEvent(e); return true; }   // r5-yt item 4: held = 2×, no drag/tap
            // vc41 watch: vertical swipe down on the player (not fullscreen) -> drag the page towards the mini player
            boolean can = !Nv140PlView.this.minimal && !mini && !fullscreen && owner instanceof Ext;
            if (can) {
                int ac = e.getActionMasked();
                if (ac == MotionEvent.ACTION_DOWN) {
                    dragY0 = e.getRawY(); dragX0 = e.getRawX(); dragOn = false;
                    if (vt != null) vt.recycle(); vt = android.view.VelocityTracker.obtain();
                }
                if (vt != null) { MotionEvent c = MotionEvent.obtain(e); c.setLocation(e.getRawX(), e.getRawY()); vt.addMovement(c); c.recycle(); }
                float dy = e.getRawY() - dragY0, dx = e.getRawX() - dragX0;
                if (ac == MotionEvent.ACTION_MOVE && !dragOn && dy > slop && dy > Math.abs(dx) * 1.5f) {
                    dragOn = true;
                    MotionEvent c = MotionEvent.obtain(e); c.setAction(MotionEvent.ACTION_CANCEL); gd.onTouchEvent(c); c.recycle();
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (dragOn) {
                    if (ac == MotionEvent.ACTION_MOVE) ((Ext) owner).onDrag(Math.max(0, dy));
                    else if (ac == MotionEvent.ACTION_UP || ac == MotionEvent.ACTION_CANCEL) {
                        float vy = 0;
                        if (vt != null) { vt.computeCurrentVelocity(1000); vy = vt.getYVelocity(); }
                        dragOn = false;
                        ((Ext) owner).onDragEnd(Math.max(0, dy), ac == MotionEvent.ACTION_CANCEL ? 0 : vy);
                    }
                    return true;
                }
            }
            return gd.onTouchEvent(e);
        } });
        setClickable(true);
        gearBtn.setClickable(true);
    }

    static TextView navBtn(Activity act, String glyph) {
        TextView t = new TextView(act);
        t.setText(glyph); t.setTextSize(30f); t.setTextColor(0xFFFFFFFF);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Nv140PlKit.round(0x55000000, 999));
        t.setClickable(true);
        return t;
    }

    // 247 root cause gear mati: tap di area gear bisa tertelan lapisan scrim/gesture
    // sebelum sampai ke tombol. Tangkap tap-up di rect gear di dispatch, buka sheet langsung.
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        try {
            if (!minimal && !mini && shown && scrim.getVisibility() == VISIBLE
                    && e.getActionMasked() == MotionEvent.ACTION_UP && gearBtn.getVisibility() == VISIBLE) {
                int[] loc = new int[2]; gearBtn.getLocationOnScreen(loc);
                int[] mine = new int[2]; getLocationOnScreen(mine);
                float x = e.getX() + mine[0], y = e.getY() + mine[1];
                int pad = Nv140PlKit.dp(a, 8);
                if (x >= loc[0] - pad && x <= loc[0] + gearBtn.getWidth() + pad
                        && y >= loc[1] - pad && y <= loc[1] + gearBtn.getHeight() + pad) {
                    Nv152YtSheet.gear(this); kick(); return true;
                }
            }
        } catch (Throwable ignored) {}
        return super.dispatchTouchEvent(e);
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); removeCallbacks(ticker); post(ticker); if (cues != null) { removeCallbacks(ccTicker); post(ccTicker); } }
    @Override protected void onDetachedFromWindow() { if (hold != null) hold.end(); /* r5-yt */ removeCallbacks(ticker); removeCallbacks(hider); removeCallbacks(ccTicker); super.onDetachedFromWindow(); }

    void hint(String s) {
        seekHint.setText(s); seekHint.setVisibility(VISIBLE); seekHint.setAlpha(1f);
        seekHint.animate().cancel();
        seekHint.animate().alpha(0f).setStartDelay(600).setDuration(300).withEndAction(new Runnable() { public void run() { seekHint.setVisibility(GONE); } }).start();
    }

    /** 1.23 r2: a hint that stays readable (messages, not just "+10 s"). */
    void hintLong(String s, long ms) {
        seekHint.setText(s); seekHint.setVisibility(VISIBLE); seekHint.setAlpha(1f);
        seekHint.animate().cancel();
        seekHint.animate().alpha(0f).setStartDelay(ms).setDuration(300).withEndAction(new Runnable() { public void run() { seekHint.setVisibility(GONE); } }).start();
    }

    void showControls(boolean on) {
        if (minimal || mini) return;
        shown = on;
        scrim.animate().cancel();
        if (on) { scrim.setVisibility(VISIBLE); scrim.setAlpha(1f); kick(); }
        else scrim.animate().alpha(0f).setDuration(200).withEndAction(new Runnable() { public void run() { if (!shown) scrim.setVisibility(GONE); } }).start();
    }
    void kick() { removeCallbacks(hider); postDelayed(hider, 3200); }

    void setFullscreen(boolean on) {
        fullscreen = on;
        fsBtn.set(on ? "fullscreen_exit" : "fullscreen", 0xFFFFFFFF);
        if (!mini) ccTv.setTextSize(on ? 20 : 15);   // 1.23 vc23: YouTube-sized captions in fullscreen
        if (owner instanceof Ext) downBtn.setVisibility(on ? GONE : VISIBLE);
    }

    /** vc41 watch: shown as the floating mini player (no controls, smaller captions) or back on the page. */
    void setMini(boolean on) {
        mini = on;
        removeCallbacks(hider);
        if (on) { scrim.animate().cancel(); scrim.setVisibility(GONE); shown = false; ccTv.setTextSize(10); }
        else { ccTv.setTextSize(fullscreen ? 20 : 15); showControls(true); }
        LayoutParams lp = (LayoutParams) ccTv.getLayoutParams();
        lp.bottomMargin = Nv140PlKit.dp(a, on ? 6 : 34);
        ccTv.setLayoutParams(lp);
    }

    /** Watch page owner present -> show ˅ (Shorts/minimal players never get it). */
    void enableExt() { if (owner instanceof Ext && !minimal) downBtn.setVisibility(fullscreen ? GONE : VISIBLE); }

    // ------------------------------------------------------------------ vc41 captions
    /** New stream resolved: offer its caption tracks (CC hidden when the stream has none) and re-apply the session language. */
    void setCaptions(List<Nv140WtCc.Track> ts) {
        ccGen++; cues = null; ccSel = null; ccTv.setVisibility(GONE);
        ccTracks = ts;
        boolean has = ts != null && !ts.isEmpty() && !minimal;
        ccBtn.setVisibility(has ? VISIBLE : GONE);
        ccBtn.set("cc", 0xFFFFFFFF);
        if (has) {   // 1.23 vc23 C4: the remembered choice (persisted, incl. auto-translate)
            Nv140WtCc.Track t = null;
            try { t = Nv152YtSheet.remembered(ts); } catch (Throwable ignored) {}
            if (t != null) selectCc(t, false);
        }
    }

    /** 1.23 vc23: captions off (sheet "Nonaktif"). */
    void ccOff() { ccGen++; ccSel = null; cues = null; ccTv.setVisibility(GONE); ccBtn.set("cc", 0xFFFFFFFF); Nv140WtCc.sessionLang = null; }

    /** 1.23 vc23: speed picked in the ⚙ sheet. */
    void speedChanged() { hint(Nv152YtSheet.speedLabel(eng.speed)); }

    void ccSheet() {   // vc41 picker, kept for reference; the CC button and ⚙ › Teks use Nv152YtSheet.captions now
        if (ccTracks == null || ccTracks.isEmpty()) return;
        final List<String> labels = new java.util.ArrayList<String>();
        labels.add(Nv140PlKit.t("wt141_cc_off"));
        for (Nv140WtCc.Track t : ccTracks) labels.add(t.name);
        String sel = ccSel == null ? labels.get(0) : ccSel.name;
        Nv140PlSheet.choice(a, Nv140PlKit.t("wt141_cc"), labels, sel, new Nv140PlSheet.Pick() { public void on(String s) {
            int i = labels.indexOf(s);
            if (i <= 0) { ccGen++; ccSel = null; cues = null; ccTv.setVisibility(GONE); ccBtn.set("cc", 0xFFFFFFFF); Nv140WtCc.sessionLang = null; return; }
            selectCc(ccTracks.get(i - 1), true);
        }});
    }

    void selectCc(final Nv140WtCc.Track t, final boolean remember) {
        final int g = ++ccGen;
        ccSel = t; cues = null;
        ccBtn.set("cc_on", 0xFFFFFFFF);
        if (remember) { Nv140WtCc.sessionLang = t.lang; Nv140WtCc.sessionAsr = t.asr; Nv152YtSheet.save(t); }
        final String ua = eng.st != null ? eng.st.ua : null;
        Nv140PlKit.bg(new Nv140PlKit.Job<List<Nv140WtCc.Cue>>() { public List<Nv140WtCc.Cue> run() { return Nv140WtCc.load(t, ua); } },
            new Nv140PlKit.Done<List<Nv140WtCc.Cue>>() { public void on(List<Nv140WtCc.Cue> c) {
                if (g != ccGen) return;
                if (c == null || c.isEmpty()) { ccSel = null; ccBtn.set("cc", 0xFFFFFFFF); if (remember) Nv140PlKit.toast(Nv140PlKit.t("wt141_cc_err")); return; }
                cues = c;
                removeCallbacks(ccTicker); post(ccTicker);
            }});
    }

    final Runnable ccTicker = new Runnable() { public void run() {
        if (cues == null) { ccTv.setVisibility(GONE); return; }
        String s = Nv140WtCc.at(cues, eng.position());
        if (s.length() == 0) ccTv.setVisibility(GONE);
        else { if (!s.contentEquals(ccTv.getText())) ccTv.setText(s); ccTv.setVisibility(VISIBLE); }
        postDelayed(this, 200);
    }};

    void setLive(boolean live) {
        liveBadge.setVisibility(live ? VISIBLE : GONE);
        seek.setVisibility(live ? INVISIBLE : VISIBLE);   // live: shown by tick() once the DVR window is known (C5)
        liveBehind = false; dvrShown = false; noDvrHinted = false;
        backLive.setVisibility(GONE);
        liveBadge.setBackground(Nv140PlKit.round(Nv140PlKit.RED_BTN, Nv140PlKit.dp(a, 2)));
    }

    void loading() { errBox.setVisibility(GONE); spin.setVisibility(VISIBLE); }

    void tick() {
        try {
            if (hold != null) hold.tick();   // r5-yt item 4
            long d = eng.duration(), p = eng.position();
            if (eng.live) { tickLive(); return; }
            else if (!dragging) {
                // r19-perf: setText (layout+invalidate) only when the shown
                // second actually changes; progress only on change.
                String tt = Nv140PlKit.time(p) + " / " + Nv140PlKit.time(d);
                if (!tt.contentEquals(timeTv.getText())) timeTv.setText(tt);
                if (d > 0) {
                    int pr = (int) (p * 1000 / d), sec = (int) (eng.buffered() * 1000 / d);
                    if (pr != seek.getProgress()) seek.setProgress(pr);
                    if (sec != seek.getSecondaryProgress()) seek.setSecondaryProgress(sec);
                }
            }
        } catch (Throwable ignored) {}
    }

    /** 1.23 vc23 C5: red DVR bar + "-m:ss" + "Kembali ke LIVE" / red LIVE at the edge. */
    void tickLive() {
        if (eng.tickLive() == 1) Nv140PlKit.toast(Nv105T.t("yt152_speed_back1"));
        boolean dvr = eng.dvrReady() && !minimal && !mini;
        if (dvr != dvrShown) { dvrShown = dvr; seek.setVisibility(dvr ? VISIBLE : INVISIBLE); }
        if (!dvr && eng.dvrState == 2 && shown && !noDvrHinted && !minimal && !mini) {   // 1.23 r2: no DVR -> say so once, no bar
            noDvrHinted = true;
            hintLong(Nv153Yt.t("yt153_dvr_none"), 2200);
        }
        long behind = eng.behindMs();
        boolean b = dvr && eng.dvrMode && !Nv152YtPure.atEdge(behind, eng.dvr.segMs);
        if (b != liveBehind) {
            liveBehind = b;
            backLive.setVisibility(b ? VISIBLE : GONE);
            liveBadge.setBackground(Nv140PlKit.round(b ? 0xFF606060 : Nv140PlKit.RED_BTN, Nv140PlKit.dp(a, 2)));
        }
        if (dragging) return;
        timeTv.setText(b ? Nv152YtPure.behindText(behind) : "\u25CF " + Nv140PlKit.t("pl140_live"));
        if (dvr) {
            long head = eng.dvr.headMs();
            int pr = b ? Nv152YtPure.barOf(eng.livePosMs(), eng.dvr.oldestMs(), head) : 1000;
            seek.setProgress(pr);
            seek.setSecondaryProgress(1000);
        }
    }

    void refreshBig() {
        bigBtn.set(ended ? "replay" : eng.wantsPlay() ? "pause" : "play", 0xFFFFFFFF);
    }

    void qualitySheet() {
        List<String> ls = eng.qualityLabels();
        if (ls.size() <= 1) { Nv140PlKit.toast(Nv140PlKit.t("pl140_quality") + ": " + Nv152YtSheet.qDisplay(eng.currentLabel())); return; }
        String cl = eng.currentLabel();
        // 1.23 vc23: labels shown in the app language ("Otomatis" is the engine's internal key)
        final List<String> raw = ls; final List<String> shown = new java.util.ArrayList<String>();
        for (String x : raw) shown.add(Nv152YtSheet.qDisplay(x));
        String sel = Nv152YtSheet.qDisplay(eng.hlsMode ? eng.liveLabel : eng.auto || eng.cur == null ? "Otomatis" : eng.cur.label);
        Nv140PlSheet.choice(a, Nv140PlKit.t("pl140_quality") + (cl != null && cl.length() > 0 ? " · " + Nv152YtSheet.qDisplay(cl) : ""), shown, sel,
            new Nv140PlSheet.Pick() { public void on(String s) { int i = shown.indexOf(s); if (i < 0) return; eng.chooseQuality(raw.get(i)); loading(); } });
    }

    // ------------------------------------------------------------------ engine callbacks
    @Override public void onState(int s, boolean playing) {
        state = s;
        spin.setVisibility(s == 1 ? VISIBLE : GONE);
        if (s == 3) { ended = true; showControls(true); removeCallbacks(hider); if (owner != null) owner.onEnded(); }
        else if (s == 2) { errBox.setVisibility(GONE); if (ended && playing) ended = false; }
        refreshBig();
    }
    @Override public void onError(String msg) {
        spin.setVisibility(GONE);
        errTv.setText(msg == null ? Nv140PlKit.t("pl140_err") : msg);
        errBox.setVisibility(VISIBLE);
    }
    @Override public void onSize(int w, int h, float p) { vw = w; vh = h; par = p > 0 ? p : 1f; fit.requestLayout(); }
    @Override public void onQuality(String label) { qLabel = label == null ? "" : label; qualityTv.setText(qLabel); }

    void release() { removeCallbacks(ticker); removeCallbacks(hider); removeCallbacks(ccTicker); ccGen++; cues = null; if (vt != null) { vt.recycle(); vt = null; } eng.release(); }

    static ViewGroup.LayoutParams lp(int w, int h) { return new ViewGroup.LayoutParams(w, h); }
    static GradientDrawable unused() { return null; }
}
