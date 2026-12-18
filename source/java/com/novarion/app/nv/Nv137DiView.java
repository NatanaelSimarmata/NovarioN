package com.novarion.app.nv;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.os.Build;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.TouchDelegate;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * NovarioN Dynamic Island views. 1.00 vc37 original (pill + expanded card, pure Views); 1.08 vc45 redesign (worker di):
 * every surface is drawn by Nv145DiArt in the chosen preset (Runtutan T3..T8 / Yin-Yang / Ombak / Dinamis / Neon),
 * animated (~30 fps cap, paused while hidden / not shown), corner radius from "Kelengkungan sudut".
 * Collapsed pill: emblem orb (Dinamis: cover) | title | camera gap | remaining time | waveform | thin progress.
 * Expanded card: cover with themed ring + emblem badge | title / artist / 2 synced lyric lines | waveform;
 * time | progress with themed thumb | -remaining; ✦ AI | prev | play-pause | next | lyrics (opens NovarioN).
 * Gestures (1.09 vc46): pill single tap = expand the card IMMEDIATELY (no double-tap wait, guests too); a double tap still
 * ends on the controls card (2nd tap inside the guard window is ignored); ✦ on the card = AI panel (Nv146Di);
 * long-press / fling up = hide; card tap = collapse.
 * 1.23 vc23 (worker di): C20b pill metrics proportional to "Tinggi pulau" (Nv152DiPure: orb 0.80 h concentric, title /
 * time / waveform / glow scale with it, default 225 x 45 dp); C19 "Menempel di samping": a compact side card docked to the
 * left / right screen edge (flat on the edge side, rounded inside) with cover, battery %, title + artist, waveform, progress
 * and prev / play-pause / next. Side card: tap = full controls card, double tap = same as the pill, hold = hide,
 * drag = move along the edge / to the other side (Nv137Di snaps + remembers). Used by Nv137Di (overlay window) and by the settings page previews (preview = true, no gestures).
 */
final class Nv137DiView extends FrameLayout {

    interface Act { void tap(); void hide(); void prev(); void pp(); void next(); void open(); void touched(); void ai(); void lyrics(); void seek(long ms); void openPlayer();
        /** 1.23 C19: side card dragged; phase 0 start / 1 move / 2 release; dx, dy = finger offset from the start (px). */
        void sideDrag(int phase, float dx, float dy);
        /** 1.23 r2 task 5: floating pill dragged anywhere; phase 0 start / 1 move / 2 release (snap + remembered). */
        void floatDrag(int phase, float dx, float dy); }   // openPlayer: 1.11 vc48   // seek: 1.10 vc47

    final Context c;
    final boolean preview;
    Act act;
    boolean expanded;
    float expScale = 1f;   // r27: landscape shrink scale the expand animation must END at (was animating to 1 -> clipped)
    boolean voiceTap;   // 1.05 vc42 (unused since 1.09 vc46: single tap expands, AI only via ✦ on the card)
    long expandedAt;
    int pillW;            // 1.11 vc48: fixed pill width px (0 = natural width)
    // 1.23 C19: "Menempel di samping" (replaces 1.11 "Menempel di bawah" / fromBottom)
    boolean sideMode, sideRight = true;
    int sideW, sideH;
    float sideU;          // side card art unit (dp x sideK)
    float pillU;          // pill art unit (dp x Nv152DiPure.k)
    Runnable onShape;     // collapsed <-> expanded: the overlay window re-places itself (side card -> centred card)
    int batPct = -1, batState;
    int acc = 0xFF8A5CFF;   // kept for API compatibility (1.00); the art uses the preset palette
    int pillH, gap, cardW, cardTop;
    int theme = Nv145DiPure.TH_YINYANG, radPct = 100;
    boolean animOn = true;
    float energy = 1f;
    final long t0 = SystemClock.uptimeMillis() - 3300;

    // collapsed
    final Body pill;
    final ImageView cover;
    final Orb orb;
    final TextView title;
    final Wave bars;
    final TextView remain;
    final Prog pillLine;
    // expanded
    final Body card;
    final ImageView bigCover;
    final Orb bigOrb;
    final TextView bTitle, bArtist, lyr2, tPos, tDur;
    final Nv149DiLy lyr1;   // 1.12 vc49: animated 2-line lyric line (was a marquee TextView)
    final Wave cardWave;
    final Prog line;
    final Icon bAi, bPrev, bPp, bNext, bLyr;
    // 1.23 C19 side card (collapsed view in "Menempel di samping")
    final Body side;
    final ImageView sCover;
    final Orb sOrb;
    final Bat sBat;
    final TextView sPct, sTitle, sArtist;
    final Wave sWave;
    final Prog sLine;
    final Icon sPrev, sPp, sNext;
    final LinearLayout sCol, sTop, sCtl;
    final FrameLayout sCv;
    boolean sDragging;
    // 1.23 r2 task 5: "Mengambang" pill drag
    boolean floatDrag, fDragging;
    // 1.23 r2 task 6: "Menempel di atas" top panel (panel hanging from the top edge; the card body is laid inside it)
    boolean topMode;
    Nv153DiPure.Top topC, topE;
    int topW, topH, topSb, topCx, topCy;
    int topWdp, topHdp;   // 1.23 r4 (di155): stored "Lebar" / "Tinggi pulau" (dp, <= 0 = default 225 x 45) applied to the top panel
    final TopBg topBg;
    final ImageView tCover, tPillCover;
    final FrameLayout tPill;
    final Wave tWave;
    final Squig tSq;
    // r22 task 2: "Menyatu di tepi" merged pill (collapsed view in POS_MERGED)
    boolean mergedMode;
    final Nv175DiView merged;
    // r25 task 1: portrait-lock (Ikuti lanskap OFF in landscape). The window is the swapped
    // rect ph x pw; children keep portrait coordinates (lockPw x lockPh) and dispatchDraw
    // rotates the canvas inside the window. Rotating the root view itself (r24) was clipped
    // by the window surface to a tiny strip.
    boolean lockMode;
    int lockPw, lockPh, lockDeg;
    void setLock(int pw, int ph, int deg) {
        if (lockMode && lockPw == pw && lockPh == ph && lockDeg == deg) return;
        lockMode = true; lockPw = pw; lockPh = ph; lockDeg = deg;
        setRotation(0f);
        requestLayout(); invalidate();
    }
    void clearLock() {
        if (!lockMode) return;
        lockMode = false; lockPw = lockPh = lockDeg = 0;
        setRotation(0f);
        requestLayout(); invalidate();
    }
    @Override public boolean onInterceptTouchEvent(android.view.MotionEvent e) {
        // canvas rotation does not transform touch: while locked the root tap/hold handler owns touches
        return lockMode && !expanded ? true : super.onInterceptTouchEvent(e);
    }
    @Override protected void dispatchDraw(android.graphics.Canvas cv) {
        if (!lockMode) { super.dispatchDraw(cv); return; }
        int sc = cv.save();
        cv.translate(getWidth() / 2f, getHeight() / 2f);
        cv.rotate(lockDeg);
        cv.translate(-lockPw / 2f, -lockPh / 2f);
        super.dispatchDraw(cv);
        cv.restoreToCount(sc);
    }

    String lastId;
    boolean playing, hasCover;
    float frac;
    // 1.10 vc47: draggable card progress (thumb follows the finger, seek on release)
    boolean dragging;
    float dragFrac;
    long lastPos, lastDur;
    LinearLayout prow;

    Nv137DiView(Context ctx, boolean preview) {
        super(ctx);
        c = ctx;
        this.preview = preview;
        setClipChildren(false);
        // ---------------- collapsed pill
        pill = new Body(ctx, false);
        pill.setClipChildren(false);
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout ob = new FrameLayout(ctx);
        cover = new ImageView(ctx);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        round(cover, -1);
        cover.setBackgroundColor(0xFF1C1630);
        orb = new Orb(ctx, false);
        ob.addView(cover, new FrameLayout.LayoutParams(-1, -1));
        ob.addView(orb, new FrameLayout.LayoutParams(-1, -1));
        ob.setTag("orb");
        title = new TextView(ctx);
        title.setTextColor(0xFFF8F6FF); title.setTextSize(11.5f);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        title.setSingleLine(true); title.setEllipsize(TextUtils.TruncateAt.MARQUEE); title.setMarqueeRepeatLimit(-1);
        title.setHorizontallyScrolling(true); title.setSelected(true);
        title.setShadowLayer(4f, 0f, 1f, 0x99000000);
        remain = new TextView(ctx);
        remain.setTextColor(0xDDF2EEFF); remain.setTextSize(10.5f); remain.setSingleLine(true);
        remain.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        remain.setShadowLayer(4f, 0f, 1f, 0x99000000);
        bars = new Wave(ctx);
        row.addView(ob);
        row.addView(title);
        View gapV = new View(ctx); gapV.setTag("gap");
        row.addView(gapV);
        row.addView(remain);
        row.addView(bars);
        pill.addView(row, new FrameLayout.LayoutParams(-2, -1));
        pillLine = new Prog(ctx, true);
        pill.addView(pillLine, new FrameLayout.LayoutParams(-1, dp(2), Gravity.BOTTOM));
        addView(pill, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_HORIZONTAL | Gravity.TOP));

        // ---------------- expanded card
        card = new Body(ctx, true);
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top = new LinearLayout(ctx);
        top.setGravity(Gravity.TOP);
        FrameLayout bc = new FrameLayout(ctx);
        bigCover = new ImageView(ctx);
        bigCover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        round(bigCover, -1);
        bigCover.setBackgroundColor(0xFF1C1630);
        bigOrb = new Orb(ctx, true);
        int bcs = dp(56);
        FrameLayout.LayoutParams bcl = new FrameLayout.LayoutParams(bcs - dp(6), bcs - dp(6), Gravity.CENTER);
        bc.addView(bigCover, bcl);
        bc.addView(bigOrb, new FrameLayout.LayoutParams(-1, -1));
        top.addView(bc, new LinearLayout.LayoutParams(bcs, bcs));
        LinearLayout tx = new LinearLayout(ctx);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(dp(12), 0, dp(8), 0);
        bTitle = new Nv149DiTitle(ctx);   // 1.12 vc49 (Nova 14:08): max 2 lines, font fits, no marquee
        bTitle.setTextColor(0xFFFFFFFF);
        bTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        bTitle.setShadowLayer(6f, 0f, 1f, 0x88000000);
        bArtist = new TextView(ctx);
        bArtist.setTextColor(0xFFC9C2E6); bArtist.setTextSize(13f);
        bArtist.setSingleLine(true); bArtist.setEllipsize(TextUtils.TruncateAt.END);
        lyr1 = new Nv149DiLy(ctx, preview);   // 1.12 vc49: wraps to 2 lines (never scrolls) + chosen "Animasi lirik"
        lyr2 = lyricTv(ctx, 0xB3FFFFFF);
        tx.addView(bTitle); tx.addView(bArtist);
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(-1, -2); l1.topMargin = dp(2);   // 1.12: slot has 3 dp own room
        tx.addView(lyr1, l1); tx.addView(lyr2);
        top.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        cardWave = new Wave(ctx);
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(dp(30), dp(20)); wl.topMargin = dp(3);
        top.addView(cardWave, wl);
        col.addView(top);
        prow = new LinearLayout(ctx);
        prow.setGravity(Gravity.CENTER_VERTICAL);
        prow.setPadding(0, dp(6), 0, dp(6));   // 1.10 vc47: taller touch strip for dragging; margins below compensate (same look)
        tPos = timeTv(ctx); tDur = timeTv(ctx); tDur.setGravity(Gravity.END);
        line = new Prog(ctx, false);
        prow.addView(tPos, new LinearLayout.LayoutParams(dp(36), -2));
        prow.addView(line, new LinearLayout.LayoutParams(0, dp(18), 1f));
        prow.addView(tDur, new LinearLayout.LayoutParams(dp(42), -2));
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-1, -2); pl.topMargin = dp(10 - 6);
        col.addView(prow, pl);
        LinearLayout ctl = new LinearLayout(ctx);
        ctl.setGravity(Gravity.CENTER_VERTICAL);
        bAi = new Icon(ctx, Nv145DiArt.IC_AI, 1);
        bPrev = new Icon(ctx, Nv145DiArt.IC_PREV, 0);
        bPp = new Icon(ctx, Nv145DiArt.IC_PLAY, 2);
        bNext = new Icon(ctx, Nv145DiArt.IC_NEXT, 0);
        bLyr = new Icon(ctx, Nv145DiArt.IC_LYR, 1);
        ctl.addView(bAi, new LinearLayout.LayoutParams(dp(40), dp(40)));
        ctl.addView(new View(ctx), new LinearLayout.LayoutParams(0, 1, 1f));
        ctl.addView(bPrev, new LinearLayout.LayoutParams(dp(46), dp(42)));
        LinearLayout.LayoutParams ppl = new LinearLayout.LayoutParams(dp(66), dp(42)); ppl.leftMargin = dp(14); ppl.rightMargin = dp(14);
        ctl.addView(bPp, ppl);
        ctl.addView(bNext, new LinearLayout.LayoutParams(dp(46), dp(42)));
        ctl.addView(new View(ctx), new LinearLayout.LayoutParams(0, 1, 1f));
        ctl.addView(bLyr, new LinearLayout.LayoutParams(dp(40), dp(40)));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2); cl.topMargin = dp(8 - 6);
        col.addView(ctl, cl);
        card.addView(col, new FrameLayout.LayoutParams(-1, -2));
        card.setVisibility(GONE);
        addView(card, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_HORIZONTAL | Gravity.TOP));
        lyr2.setVisibility(GONE);   // 1.12 vc49: lyr1 is a fixed 2-line slot, empty (drawn blank) until synced lyrics arrive

        // ---------------- 1.23 C19 side card (sizes set in setSide)
        side = new Body(ctx, true);
        side.flat = Nv152DiPure.SIDE_RIGHT;
        sCol = new LinearLayout(ctx); sCol.setOrientation(LinearLayout.VERTICAL);
        sTop = new LinearLayout(ctx); sTop.setGravity(Gravity.CENTER_VERTICAL);
        sCv = new FrameLayout(ctx);
        sCover = new ImageView(ctx);
        sCover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        round(sCover, -1);
        sCover.setBackgroundColor(0xFF1C1630);
        sOrb = new Orb(ctx, true);
        sCv.addView(sCover, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        sCv.addView(sOrb, new FrameLayout.LayoutParams(-1, -1));
        sTop.addView(sCv);
        LinearLayout stx = new LinearLayout(ctx); stx.setOrientation(LinearLayout.VERTICAL);
        LinearLayout sr1 = new LinearLayout(ctx); sr1.setGravity(Gravity.CENTER_VERTICAL);
        sBat = new Bat(ctx);
        sPct = new TextView(ctx);
        sPct.setTextColor(0xFFF2FBFF); sPct.setSingleLine(true); sPct.setIncludeFontPadding(false);
        sPct.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        sPct.setShadowLayer(4f, 0f, 1f, 0x99000000);
        sWave = new Wave(ctx);
        sr1.addView(sBat); sr1.addView(sPct);
        sr1.addView(new View(ctx), new LinearLayout.LayoutParams(0, 1, 1f));
        sr1.addView(sWave);
        sTitle = new TextView(ctx);
        sTitle.setTextColor(0xFFFFFFFF); sTitle.setSingleLine(true); sTitle.setEllipsize(TextUtils.TruncateAt.END);
        sTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD)); sTitle.setIncludeFontPadding(false);
        sTitle.setShadowLayer(5f, 0f, 1f, 0x99000000);
        sArtist = new TextView(ctx);
        sArtist.setTextColor(0xFFC9C2E6); sArtist.setSingleLine(true); sArtist.setEllipsize(TextUtils.TruncateAt.END);
        sArtist.setIncludeFontPadding(false);
        stx.addView(sr1, new LinearLayout.LayoutParams(-1, -2));
        stx.addView(sTitle, new LinearLayout.LayoutParams(-1, -2));
        stx.addView(sArtist, new LinearLayout.LayoutParams(-1, -2));
        sTop.addView(stx, new LinearLayout.LayoutParams(0, -2, 1f));
        sCol.addView(sTop, new LinearLayout.LayoutParams(-1, -2));
        sLine = new Prog(ctx, false);
        sCol.addView(sLine);
        sCtl = new LinearLayout(ctx); sCtl.setGravity(Gravity.CENTER);
        sPrev = new Icon(ctx, Nv145DiArt.IC_PREV, 0);
        sPp = new Icon(ctx, Nv145DiArt.IC_PLAY, 2);
        sNext = new Icon(ctx, Nv145DiArt.IC_NEXT, 0);
        sCtl.addView(sPrev); sCtl.addView(sPp); sCtl.addView(sNext);
        sCol.addView(sCtl, new LinearLayout.LayoutParams(-1, -2));
        side.addView(sCol, new FrameLayout.LayoutParams(-1, -1));
        side.setVisibility(GONE);
        addView(side, new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.RIGHT));

        // ---------------- 1.23 r2 task 6 top panel (sizes set in setTop / topLayout); topBg is the bottom-most child
        topBg = new TopBg(ctx);
        topBg.setVisibility(GONE);
        addView(topBg, 0, new FrameLayout.LayoutParams(-1, -1));
        tCover = new ImageView(ctx);
        tCover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        round(tCover, dp(7));
        tCover.setBackgroundColor(0xFF1C1630);
        tCover.setVisibility(GONE);
        addView(tCover, 1, new FrameLayout.LayoutParams(dp(26), dp(26), Gravity.TOP | Gravity.LEFT));
        tPill = new PillBg(ctx);
        tWave = new Wave(ctx);
        tPillCover = new ImageView(ctx);
        tPillCover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        round(tPillCover, -1);
        tPillCover.setBackgroundColor(0xFF1C1630);
        tPill.addView(tWave);
        tPill.addView(tPillCover);
        tPill.setVisibility(GONE);
        addView(tPill, 2, new FrameLayout.LayoutParams(dp(150), dp(35), Gravity.TOP | Gravity.LEFT));
        tSq = new Squig(ctx);
        tSq.setVisibility(GONE);
        addView(tSq, 3, new FrameLayout.LayoutParams(dp(22), dp(10), Gravity.TOP | Gravity.LEFT));
        merged = new Nv175DiView(ctx, preview);   // r22 task 2
        merged.setVisibility(GONE);
        addView(merged, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_HORIZONTAL | Gravity.TOP));
        Nv153DiHook.style(lyr1, preview);   // 1.23 r2: dic's lyric style (animation / colour) for the card line

        if (!preview) {
            bPrev.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (act != null) { act.touched(); act.prev(); } } });
            bNext.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (act != null) { act.touched(); act.next(); } } });
            bPp.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (act != null) { act.touched(); act.pp(); } } });
            bAi.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (act != null) { act.touched(); act.ai(); } } });
            bLyr.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (act != null) act.lyrics(); } });
            sPrev.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (act != null) { act.touched(); act.prev(); } } });   // 1.23 C19
            sNext.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (act != null) { act.touched(); act.next(); } } });
            sPp.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (act != null) { act.touched(); act.pp(); } } });
            final GestureDetector gd = new GestureDetector(ctx, new GestureDetector.SimpleOnGestureListener() {
                @Override public boolean onDown(MotionEvent e) { return true; }
                // 1.09 vc46: collapsed pill — 1 tap expands at once (on finger-up, no ~300 ms double-tap wait); expanded card —
                // tap collapses, except a tap within the guard window right after expanding (2nd tap of a double tap).
                // 1.11 vc48 (Nova 12:35): on the OPEN card a single tap collapses only after the double-tap window
                // (onSingleTapConfirmed), so a quick double tap can open NovarioN's now-playing screen instead.
                @Override public boolean onSingleTapUp(MotionEvent e) {
                    if (act != null && Nv148DiTap.onTapUp(expanded) == Nv148DiTap.EXPAND) act.tap();
                    return true;
                }
                @Override public boolean onSingleTapConfirmed(MotionEvent e) {
                    if (act != null && Nv148DiTap.onTapConfirmed(expanded, SystemClock.uptimeMillis() - expandedAt) == Nv148DiTap.COLLAPSE) act.tap();
                    return true;
                }
                // pill double tap = controls card (old behaviour: the 1st tap already expanded it, the 2nd does nothing);
                // double tap on an already-open card = open the now-playing screen + collapse (1.11)
                @Override public boolean onDoubleTap(MotionEvent e) {
                    if (act == null) return true;
                    int d = Nv148DiTap.onDoubleTap(expanded, SystemClock.uptimeMillis() - expandedAt);
                    if (d == Nv148DiTap.EXPAND) act.tap(); else if (d == Nv148DiTap.OPEN_PLAYER) act.openPlayer();
                    return true;
                }
                @Override public void onLongPress(MotionEvent e) { if (act != null) act.hide(); }
                @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                    if (vy < -dp(500) && Math.abs(vy) > Math.abs(vx) && act != null) { act.hide(); return true; }
                    return false;
                }
            });
            final OnTouchListener tl2 = new OnTouchListener() { public boolean onTouch(View v, MotionEvent e) { return gd.onTouchEvent(e); } };
            card.setOnTouchListener(tl2);
            topBg.setOnTouchListener(tl2);   // 1.23 r2 task 6: tap / double tap / hold / fling up on the top panel
            // 1.23 r2 task 5: floating pill — beyond the touch slop the finger moves the island anywhere (Act.floatDrag,
            // Nv137Di snaps + remembers); taps / double tap / hold stay with the gesture detector; a FAST flick up still hides.
            final float pslop = android.view.ViewConfiguration.get(ctx).getScaledTouchSlop() * 1.2f;
            pill.setOnTouchListener(new OnTouchListener() {
                float x0, y0;
                android.view.VelocityTracker vt;
                public boolean onTouch(View v, MotionEvent e) {
                    if (!floatDrag || expanded) return gd.onTouchEvent(e);
                    switch (e.getActionMasked()) {
                        case MotionEvent.ACTION_DOWN:
                            x0 = e.getRawX(); y0 = e.getRawY(); fDragging = false;
                            if (vt != null) vt.recycle();
                            vt = android.view.VelocityTracker.obtain(); vt.addMovement(e);
                            gd.onTouchEvent(e);
                            return true;
                        case MotionEvent.ACTION_MOVE: {
                            if (vt != null) vt.addMovement(e);
                            float dx = e.getRawX() - x0, dy = e.getRawY() - y0;
                            if (!fDragging && Nv152DiPure.dragStarts(dx, dy, pslop)) {
                                fDragging = true;
                                MotionEvent c2 = MotionEvent.obtain(e); c2.setAction(MotionEvent.ACTION_CANCEL); gd.onTouchEvent(c2); c2.recycle();
                                if (act != null) act.floatDrag(0, dx, dy);
                            }
                            if (fDragging) { if (act != null) act.floatDrag(1, dx, dy); return true; }
                            return gd.onTouchEvent(e);
                        }
                        case MotionEvent.ACTION_UP:
                        case MotionEvent.ACTION_CANCEL: {
                            float vx = 0, vy = 0;
                            if (vt != null) { vt.addMovement(e); vt.computeCurrentVelocity(1000); vx = vt.getXVelocity(); vy = vt.getYVelocity(); vt.recycle(); vt = null; }
                            if (fDragging) {
                                fDragging = false;
                                if (act == null) return true;
                                if (e.getActionMasked() == MotionEvent.ACTION_UP && vy < -dp(1400) && Math.abs(vy) > 2 * Math.abs(vx)) act.hide();   // flick up = hide (position not saved)
                                else act.floatDrag(2, e.getRawX() - x0, e.getRawY() - y0);
                                return true;
                            }
                            return gd.onTouchEvent(e);
                        }
                    }
                    return fDragging || gd.onTouchEvent(e);
                }
            });
            // r22 task 4: merged pill drag (portrait movable; Nv137Di snaps flush/centre + remembers);
            // taps / double tap / hold / fling-up hide stay with the gesture detector, like the pill.
            merged.setOnTouchListener(new OnTouchListener() {
                float x0, y0;
                public boolean onTouch(View v, MotionEvent e) {
                    if (!mergedMode || expanded) return gd.onTouchEvent(e);
                    switch (e.getActionMasked()) {
                        case MotionEvent.ACTION_DOWN:
                            x0 = e.getRawX(); y0 = e.getRawY(); fDragging = false;
                            gd.onTouchEvent(e);
                            return true;
                        case MotionEvent.ACTION_MOVE: {
                            float dx = e.getRawX() - x0, dy = e.getRawY() - y0;
                            if (!fDragging && Nv152DiPure.dragStarts(dx, dy, pslop)) {
                                fDragging = true;
                                MotionEvent c2 = MotionEvent.obtain(e); c2.setAction(MotionEvent.ACTION_CANCEL); gd.onTouchEvent(c2); c2.recycle();
                                if (act != null) act.floatDrag(0, dx, dy);
                            }
                            if (fDragging) { if (act != null) act.floatDrag(1, dx, dy); return true; }
                            return gd.onTouchEvent(e);
                        }
                        case MotionEvent.ACTION_UP:
                        case MotionEvent.ACTION_CANCEL:
                            if (fDragging) {
                                fDragging = false;
                                if (act != null) act.floatDrag(2, e.getRawX() - x0, e.getRawY() - y0);
                                return true;
                            }
                            return gd.onTouchEvent(e);
                    }
                    return fDragging || gd.onTouchEvent(e);
                }
            });
            // 1.23 r2: waveform on the card = dic's Detail / EQ / Gaya suara panel (only when dic registered a handler)
            if (Nv153DiHook.hasWave()) {
                cardWave.setClickable(true);
                cardWave.setOnClickListener(new OnClickListener() { public void onClick(View v) { if (act != null) act.touched(); Nv153DiHook.waveTap(v); } });
                // 257: the drawn waveform is only 30x20 dp — widen its touch area to
                // ~48x44 dp (delegate on the top row; layout/look unchanged, taps
                // elsewhere on the card still collapse / double-tap as before)
                cardWave.addOnLayoutChangeListener(new OnLayoutChangeListener() {
                    public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int orr, int ob) {
                        View p = (View) v.getParent();
                        if (p == null) return;
                        Rect rect = new Rect(l - dp(9), t - dp(12), r + dp(9), b + dp(12));
                        p.setTouchDelegate(new TouchDelegate(rect, v));
                    }
                });
            }
            // 1.23 C19: side card = same tap / double tap / hold as the pill (no fling-hide: a swipe there moves the card)
            // + drag beyond the touch slop moves it along the edge / to the other side (Act.sideDrag, Nv137Di snaps).
            final float slop = android.view.ViewConfiguration.get(ctx).getScaledTouchSlop() * 1.2f;
            side.setOnTouchListener(new OnTouchListener() {
                float x0, y0;
                public boolean onTouch(View v, MotionEvent e) {
                    switch (e.getActionMasked()) {
                        case MotionEvent.ACTION_DOWN:
                            x0 = e.getRawX(); y0 = e.getRawY(); sDragging = false;
                            gd.onTouchEvent(e);
                            return true;
                        case MotionEvent.ACTION_MOVE: {
                            float dx = e.getRawX() - x0, dy = e.getRawY() - y0;
                            if (!sDragging && Nv152DiPure.dragStarts(dx, dy, slop)) {
                                sDragging = true;
                                MotionEvent c2 = MotionEvent.obtain(e); c2.setAction(MotionEvent.ACTION_CANCEL); gd.onTouchEvent(c2); c2.recycle();   // no tap / long-press after a drag
                                if (act != null) act.sideDrag(0, dx, dy);
                            }
                            if (sDragging) { if (act != null) act.sideDrag(1, dx, dy); return true; }
                            return gd.onTouchEvent(e);
                        }
                        case MotionEvent.ACTION_UP:
                        case MotionEvent.ACTION_CANCEL:
                            if (sDragging) { sDragging = false; if (act != null) act.sideDrag(2, e.getRawX() - x0, e.getRawY() - y0); return true; }
                            return gd.onTouchEvent(e);
                    }
                    return sDragging || gd.onTouchEvent(e);
                }
            });
            sLine.setOnTouchListener(new OnTouchListener() { public boolean onTouch(View v, MotionEvent e) { return sideSeek(e); } });
            prow.setOnTouchListener(new OnTouchListener() { public boolean onTouch(View v, MotionEvent e) { return dragTouch(e); } });   // 1.10 vc47
        } else {
            for (View v : new View[]{bAi, bPrev, bPp, bNext, bLyr, sPrev, sPp, sNext}) { v.setClickable(false); v.setBackground(null); }
        }
    }

    TextView lyricTv(Context ctx, int col) {
        TextView t = new TextView(ctx);
        t.setTextColor(col); t.setTextSize(12.5f);
        t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END);
        t.setShadowLayer(5f, 0f, 1f, 0x99000000);
        return t;
    }

    TextView timeTv(Context ctx) {
        TextView t = new TextView(ctx);
        t.setTextColor(0xE6FFFFFF); t.setTextSize(11f); t.setSingleLine(true);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    int dp(float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    float dpf() { return c.getResources().getDisplayMetrics().density; }
    float now() { return (SystemClock.uptimeMillis() - t0) / 1000f; }

    static void round(ImageView v, final int r) {
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline o) {
                int rr = r < 0 ? Math.min(view.getWidth(), view.getHeight()) / 2 : r;
                o.setRoundRect(0, 0, view.getWidth(), view.getHeight(), rr);
            }
        });
        v.setClipToOutline(true);
    }

    /** Sizes from the camera cutout: pill height hugs the camera, the middle gap leaves the camera free. */
    void geometry(int pillH, int gap, int cardW, int accent) { geometry(pillH, gap, cardW, accent, Math.max(pillH, dp(30)) + dp(6)); }

    void geometry(int pillH, int gap, int cardW, int accent, int cardTopPad) {
        this.pillH = pillH; this.gap = gap; this.acc = accent | 0xFF000000; this.cardW = cardW; this.cardTop = cardTopPad;
        // 1.23 C20b: every part of the pill is proportional to its height (Nv152DiPure; 45 dp = the 1.23 default)
        float d = dpf(), hdp = pillH / d, tk = Nv152DiPure.textK(hdp);
        pillU = Nv152DiPure.artUnit(d, hdp);
        int cs = Nv152DiPure.orb(pillH), ins = Nv152DiPure.orbInset(pillH);
        LinearLayout row = (LinearLayout) pill.getChildAt(0);
        row.setPadding(ins, 0, Nv152DiPure.padR(pillH), 0);
        row.findViewWithTag("orb").setLayoutParams(new LinearLayout.LayoutParams(cs, cs));
        title.setTextSize(Nv152DiPure.titleSp(hdp));
        remain.setTextSize(Nv152DiPure.remainSp(hdp));
        LinearLayout.LayoutParams tl = pillW > 0 ? new LinearLayout.LayoutParams(0, -2, 1f) : new LinearLayout.LayoutParams(Math.round(dp(86) * tk), -2); tl.leftMargin = Math.round(dp(8) * tk);   // 1.11: fixed width -> title fills
        title.setLayoutParams(tl);
        View gv = row.findViewWithTag("gap");
        gv.setLayoutParams(new LinearLayout.LayoutParams(gap, 1));
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(Math.round(dp(40) * tk), -2); rl.leftMargin = Math.round(dp(4) * tk);
        remain.setLayoutParams(rl); remain.setGravity(Gravity.END);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(Nv152DiPure.waveW(pillH), Nv152DiPure.waveH(pillH)); bl.leftMargin = Math.round(dp(6) * tk);
        bars.setLayoutParams(bl);
        pill.unit = pillU; orb.unit = pillU; bars.unit = pillU; pillLine.unit = pillU;
        pillLine.setLayoutParams(new FrameLayout.LayoutParams(-1, Math.max(dp(2), Math.round(2f * pillU)), Gravity.BOTTOM));
        row.setLayoutParams(new FrameLayout.LayoutParams(pillW > 0 ? -1 : -2, -1));
        int pwEff = pillW > 0 ? Nv155DiPure.floatW(pillW, pillH, gap, d, 0) : -2;   // r32: no stale-metric cap; slider width is the size   // 1.23 r4: never clips the row, never wider than the screen
        pill.setLayoutParams(new FrameLayout.LayoutParams(pwEff, pillH, Gravity.CENTER_HORIZONTAL | Gravity.TOP));   // 1.11 "Lebar pulau"
        card.setPadding(dp(16), cardTopPad, dp(16), dp(12));
        card.setLayoutParams(new FrameLayout.LayoutParams(cardW, -2, Gravity.CENTER_HORIZONTAL | Gravity.TOP));
        applyRadius();
        requestLayout();
    }

    /**
     * 1.23 C19: side card on (collapsed view = side card instead of the pill) / off; right = docked to the right edge.
     * Wdp / Hdp = "Lebar pulau" / "Tinggi pulau" (stored values; the card is 70 % as wide, content scaled by the height).
     * Layout in dp x k (same numbers as qa152/di/Preview152.side): pad 11 inside / 7 edge side, top 9, cover 40,
     * text 8 after the cover, battery 8 high + "82%" 10 sp, waveform 24 x 12, title 12.5 sp, artist 11 sp, progress 14,
     * controls 34 / 52 / 34 x 32, bottom 8 -> height 111 dp at k = 1.
     */
    void setSide(boolean on, boolean right, int Wdp, int Hdp) {
        sideMode = on; sideRight = right;
        float k = Nv152DiPure.sideK(Hdp), d = dpf(), u = d * k;
        sideU = u;
        sideW = Nv155DiPure.sideWpx(Wdp, Hdp, d, 0);   // r32: no stale-metric cap   // 1.23 r4: never narrower than its controls (was dp(sideWdp))
        sideH = Math.round(Nv152DiPure.sideHdp(Hdp) * d);
        side.flat = right ? Nv152DiPure.SIDE_RIGHT : Nv152DiPure.SIDE_LEFT;
        int pin = Math.round(11 * u), pe = Math.round(7 * u);
        side.setPadding(right ? pin : pe, Math.round(9 * u), right ? pe : pin, Math.round(8 * u));
        int cv = Math.round(40 * u);
        sCv.setLayoutParams(new LinearLayout.LayoutParams(cv, cv));
        int ci = Math.round(3 * u);
        sCover.setLayoutParams(new FrameLayout.LayoutParams(cv - 2 * ci, cv - 2 * ci, Gravity.CENTER));
        View stx = sTop.getChildAt(1);
        stx.setPadding(Math.round(8 * u), 0, 0, 0);
        sBat.setLayoutParams(new LinearLayout.LayoutParams(Math.round(18 * u), Math.round(10 * u)));
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-2, -2); pl.leftMargin = Math.round(3 * u);
        sPct.setLayoutParams(pl); sPct.setTextSize(10f * k);
        sWave.setLayoutParams(new LinearLayout.LayoutParams(Math.round(24 * u), Math.round(12 * u)));
        sTitle.setTextSize(12.5f * k);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2); al.topMargin = Math.round(1 * u);
        sArtist.setLayoutParams(al); sArtist.setTextSize(11f * k);
        LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, Math.round(14 * u)); ll.topMargin = Math.round(8 * u);
        sLine.setLayoutParams(ll);
        sPrev.setLayoutParams(new LinearLayout.LayoutParams(Math.round(34 * u), Math.round(32 * u)));
        LinearLayout.LayoutParams ppl = new LinearLayout.LayoutParams(Math.round(52 * u), Math.round(32 * u)); ppl.leftMargin = Math.round(8 * u); ppl.rightMargin = Math.round(8 * u);
        sPp.setLayoutParams(ppl);
        sNext.setLayoutParams(new LinearLayout.LayoutParams(Math.round(34 * u), Math.round(32 * u)));
        side.unit = u; sOrb.unit = u; sWave.unit = u; sBat.unit = u; sLine.unit = u * 0.75f;
        sPrev.unit = u; sPp.unit = u; sNext.unit = u;
        side.setLayoutParams(new FrameLayout.LayoutParams(sideW, sideH, Gravity.TOP | (right ? Gravity.RIGHT : Gravity.LEFT)));
        if (!expanded && !mergedMode) {
            pill.setVisibility(on ? GONE : VISIBLE);
            side.setVisibility(on ? VISIBLE : GONE);
        }
        applyRadius();
        side.invalidateOutline();
        requestLayout();
        invalidateAll();
    }

    /** 1.23 r2: 0 floating pill, 1 side card, 2 top panel (Nv137Di.place g[7]); r22: 3 merged pill. */
    int mode() { return mergedMode ? 3 : topMode ? 2 : sideMode ? 1 : 0; }

    /** r22 task 2: "Menyatu di tepi" on/off (collapsed view = merged pill instead of the floating pill). */
    void setMerged(boolean on, int screenW) {
        mergedMode = on;
        merged.setScreenW(screenW);
        if (!expanded) {
            merged.setVisibility(on ? VISIBLE : GONE);
            if (on) { pill.setVisibility(GONE); side.setVisibility(GONE); }
            else { pill.setVisibility(sideMode ? GONE : VISIBLE); side.setVisibility(sideMode ? VISIBLE : GONE); }
        } else if (!on) merged.setVisibility(GONE);
        requestLayout();
        invalidateAll();
    }

    /**
     * 1.23 r2 task 6: "Menempel di atas" = a panel hanging from the top screen edge (Nv153DiPure.top geometry, art
     * Nv153DiTopArt): collapsed = cover left (under the clock row) | long black camera pill with waveform + round cover |
     * themed squiggle under the status icons; expanded = the same panel grows down and holds the card body (cover,
     * title / artist, lyric line, waveform, progress with -remaining, ✦ prev play/pause next lyrics) without its own
     * background. screenW / sb / camera centre in px (camera 0 = none).
     */
    void setTop(boolean on, int screenW, int sb, int camX, int camY) { setTop(on, screenW, 0, sb, camX, camY); }
    void setTop(boolean on, int screenW, int screenH, int sb, int camX, int camY) {
        topMode = on; topW = screenW; topH = screenH; topSb = sb; topCx = camX; topCy = camY;
        try { topWdp = Nv137Di.sp().getInt(Nv148DiGeo.K_W, 0); topHdp = Nv137Di.sp().getInt(Nv148DiGeo.K_H, 0); } catch (Throwable ignored) { topWdp = 0; topHdp = 0; }   // 1.23 r4 di155
        card.bare = on;
        card.setElevation(on ? 0f : 8 * dpf());
        card.setClipToOutline(!on);
        if (!on) {
            for (View v : new View[]{topBg, tCover, tPill, tSq}) v.setVisibility(GONE);
            setMinimumWidth(0); setMinimumHeight(0);
            if (!expanded && !mergedMode) { pill.setVisibility(sideMode ? GONE : VISIBLE); side.setVisibility(sideMode ? VISIBLE : GONE); }
            requestLayout();
            return;
        }
        topC = Nv155DiPure.top(screenW, screenH, dpf(), sb, camX, camY, false, radPct, topWdp, topHdp);   // 1.23 r4: size sliders apply here too
        topE = Nv155DiPure.top(screenW, screenH, dpf(), sb, camX, camY, true, radPct, topWdp, topHdp);
        pill.setVisibility(GONE); side.setVisibility(GONE); merged.setVisibility(GONE);
        topBg.setVisibility(VISIBLE); tPill.setVisibility(VISIBLE);
        topLayout(expanded);
        invalidateAll();
    }

    /** Lays the top panel out collapsed or expanded (window = WRAP_CONTENT, it follows the minimum size). */
    void topLayout(boolean e) {
        Nv153DiPure.Top T = e ? topE : topC;
        if (T == null) return;
        int pad = dp(6);
        setMinimumWidth(T.viewW);
        setMinimumHeight(T.h + pad);
        topBg.T = T;
        topBg.setPadding(0, 0, 0, pad);
        topBg.setLayoutParams(new FrameLayout.LayoutParams(T.viewW, -2, Gravity.TOP | Gravity.LEFT));   // 1.23 r3 item 2: WRAP (was MATCH_PARENT -> screen-tall window), height from onMeasure
        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(T.cov, T.cov, Gravity.TOP | Gravity.LEFT);
        cl.leftMargin = T.covL; cl.topMargin = T.covT;
        tCover.setLayoutParams(cl);
        tCover.setVisibility(e ? GONE : VISIBLE);
        FrameLayout.LayoutParams pl = new FrameLayout.LayoutParams(T.pillW, T.pillH, Gravity.TOP | Gravity.LEFT);
        pl.leftMargin = T.pillL; pl.topMargin = T.pillT;
        tPill.setLayoutParams(pl);
        int wh = Math.round(T.pillH * 0.42f), ww = Math.round(T.pillH * 0.95f), cr = Math.round(T.pillH * 0.80f);
        FrameLayout.LayoutParams wl = new FrameLayout.LayoutParams(ww, wh, Gravity.CENTER_VERTICAL | Gravity.LEFT);
        wl.leftMargin = Math.round(T.pillH * 0.45f);
        tWave.setLayoutParams(wl);
        FrameLayout.LayoutParams cvl = new FrameLayout.LayoutParams(cr, cr, Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        cvl.rightMargin = (T.pillH - cr) / 2;
        tPillCover.setLayoutParams(cvl);
        FrameLayout.LayoutParams sl = new FrameLayout.LayoutParams(T.sqW, T.sqH, Gravity.TOP | Gravity.LEFT);
        sl.leftMargin = T.sqL; sl.topMargin = T.sqT;
        tSq.setLayoutParams(sl);
        tSq.setVisibility(e ? GONE : VISIBLE);
        card.setPadding(dp(16), dp(6), dp(16), dp(10));
        FrameLayout.LayoutParams kl = new FrameLayout.LayoutParams(T.contentW, -2, Gravity.TOP | Gravity.LEFT);
        kl.leftMargin = T.contentL; kl.topMargin = T.contentT; kl.bottomMargin = pad + dp(6);
        card.setLayoutParams(kl);
        requestLayout();
    }

    /**
     * 1.23 r3 item 2: in "Menempel di atas" the panel wraps its content. The card body is measured first (content width,
     * unbounded height) and the background gets exactly contentT + card + 6 dp (expanded / animating) or the collapsed
     * height; the window (WRAP_CONTENT) then follows the tallest child (card, or dif's waveform panel under the card).
     */
    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        // r25 task 1: locked = lay children out in portrait space; dispatchDraw rotates them
        if (lockMode) super.onLayout(changed, 0, 0, lockPw, lockPh);
        else super.onLayout(changed, l, t, r, b);
    }

    @Override protected void onMeasure(int ws, int hs) {
        if (lockMode) {
            // measure children with portrait specs, report the swapped window size
            int pws = MeasureSpec.makeMeasureSpec(lockPw, MeasureSpec.EXACTLY);
            int phs = MeasureSpec.makeMeasureSpec(lockPh, MeasureSpec.EXACTLY);
            if (topMode && topC != null && topE != null && topBg != null && topBg.getVisibility() != GONE) {
                int cardH = 0;
                boolean shown = card.getVisibility() != GONE;
                if (shown) {
                    try {
                        LayoutParams kl = (LayoutParams) card.getLayoutParams();
                        int cw = kl != null && kl.width > 0 ? kl.width : topE.contentW;
                        card.measure(MeasureSpec.makeMeasureSpec(cw, MeasureSpec.EXACTLY),
                                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                        cardH = card.getMeasuredHeight();
                    } catch (Throwable ignored) {}
                }
                int bb = Nv154DiPure.bodyH(topC.h, topE.contentT, cardH, shown, dpf());
                if (bb != topBg.bodyH) { topBg.bodyH = bb; topBg.invalidate(); }
            }
            super.onMeasure(pws, phs);
            setMeasuredDimension(lockPh, lockPw);
            return;
        }
        if (topMode && topC != null && topE != null && topBg != null && topBg.getVisibility() != GONE) {
            int cardH = 0;
            boolean shown = card.getVisibility() != GONE;
            if (shown) {
                try {
                    LayoutParams kl = (LayoutParams) card.getLayoutParams();
                    int cw = kl != null && kl.width > 0 ? kl.width : topE.contentW;
                    int m = (kl != null ? kl.topMargin + kl.bottomMargin : 0) + getPaddingTop() + getPaddingBottom();
                    int hsC = MeasureSpec.getMode(hs) == MeasureSpec.UNSPECIFIED ? MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
                            : MeasureSpec.makeMeasureSpec(Math.max(0, MeasureSpec.getSize(hs) - m), MeasureSpec.AT_MOST);   // same spec as measureChildWithMargins
                    card.measure(MeasureSpec.makeMeasureSpec(cw, MeasureSpec.EXACTLY), hsC);
                    cardH = card.getMeasuredHeight();
                } catch (Throwable ignored) {}
            }
            int b = Nv154DiPure.bodyH(topC.h, topE.contentT, cardH, shown, dpf());
            if (b != topBg.bodyH) { topBg.bodyH = b; topBg.invalidate(); }
        }
        super.onMeasure(ws, hs);
    }

    /** 1.23 C19: battery shown on the side card (Nv137Di reads BatteryManager, no permission). */
    void setBattery(int pct, int state) {
        if (pct == batPct && state == batState) return;
        batPct = pct; batState = state;
        sPct.setText(pct >= 0 ? pct + "%" : "");
        sBat.invalidate();
    }

    /** 1.08 vc45: preset look + corner radius (0..100 %). */
    void setTheme(int th, int pct) {
        theme = th; radPct = Nv145DiPure.clampPct(pct);
        int t2 = Nv145DiArt.pal(th).txt2;
        bArtist.setTextColor(t2);
        sArtist.setTextColor(t2);   // 1.23 C19
        lyr1.setFace(Typeface.DEFAULT);   // 257: White Holes preset (th18 serif-italic lyrics) deleted
        lyr2.setTypeface(Typeface.DEFAULT);
        cover.setVisibility(th == Nv145DiPure.TH_DINAMIS ? VISIBLE : INVISIBLE);
        applyRadius();
        invalidateAll();
    }

    void applyRadius() {
        float d = dpf();
        pill.radius = Nv145DiPure.radius(radPct, 7 * d, pillH > 0 ? pillH / 2f : 16 * d);
        card.radius = Nv145DiPure.radius(radPct, 9 * d, 30 * d);
        side.radius = Nv152DiPure.sideRadius(radPct, d, sideU > 0 ? sideU / d : 1f);   // 1.23 C19: inner corners only
        pill.invalidateOutline(); card.invalidateOutline(); side.invalidateOutline();
        if (topMode && topC != null) {   // 1.23 r2: bottom corner radius of the top panel follows "Kelengkungan sudut"
            topC = Nv155DiPure.top(topW, topH, d, topSb, topCx, topCy, false, radPct, topWdp, topHdp);   // 1.23 r4 di155
            topE = Nv155DiPure.top(topW, topH, d, topSb, topCx, topCy, true, radPct, topWdp, topHdp);
            topLayout(expanded);
        }
    }

    /** Animation gate (r22: fullscreen/landscape no longer hide the island; gate kept for pause/screen-off). */
    void setAnimOn(boolean on) {
        if (animOn == on) return;
        animOn = on;
        try { lyr1.setOn(on); } catch (Throwable ignored) {}   // 1.12 vc49
        if (on) invalidateAll(); else stopFrameLoop();   // r18-perf: idle stop
    }

    View[] allViews;   // r14-perf: built once, was a new View[24] per call
    void invalidateAll() {
        if (allViews == null) allViews = new View[]{pill, card, orb, bigOrb, bars, cardWave, pillLine, line, bAi, bPrev, bPp, bNext, bLyr,
                side, sOrb, sWave, sLine, sBat, sPrev, sPp, sNext, topBg, tPill, tWave, tSq, merged};
        for (View v : allViews) if (v != null) v.invalidate();
        ensureFrameLoop();   // r18-perf
    }

    // r15-perf: screen off stops the ~30 fps invalidate loops (overlay isShown stays true with the
    // display off); Nv137Di tick heartbeat + invalidateAll on wake restarts them. Nothing visible changes.
    boolean anim(View v) { return animOn && v.isShown() && v.getWindowToken() != null && Nv166Perf.screenOn(getContext()); }

    // r18-perf (DI v+ frame pacing, NOTES-169): paused art breathes at 100 ms even expanded
    // (was 33 ms forever); playing unchanged 33 ms; Efisien still doubles (r6-set).
    long delay() { return Nv157Mode.frameDelay(Nv169PerfPure.framePeriodMs(playing, expanded)); }

    // r18-perf: ONE Choreographer frame callback replaces the up-to-6 staggered
    // self-scheduling invalidate loops of the sub-views (Body/Orb/Wave/Prog/TopBg/Squig):
    // invalidates coalesce into a single vsync-aligned traversal at the same nominal
    // rate, and the loop stops when hidden / screen-off / detached (idle stop).
    // Restarted (flag-guarded, cheap) from invalidateAll, setAnimOn(true), update(),
    // onAttachedToWindow and any sub-view draw.
    boolean framePending;
    long lastFrameAt;
    final android.view.Choreographer.FrameCallback frameCb = new android.view.Choreographer.FrameCallback() {
        @Override public void doFrame(long frameTimeNanos) {
            framePending = false;
            if (!anim(Nv137DiView.this)) return;   // idle stop; a restart trigger re-arms
            long now = SystemClock.uptimeMillis();
            energy = Nv169PerfPure.energyStep(energy, playing ? 1f : 0.35f, lastFrameAt == 0 ? delay() : now - lastFrameAt);
            lastFrameAt = now;
            boolean waveLive = playing || energy > 0.37f;
            // only the shown animated surfaces; wave/squig rest once energy settles,
            // the Dinamis pill orb is static art (ring orb keeps its sweep)
            if (pill.isShown()) pill.invalidate();
            if (card.isShown()) card.invalidate();
            if (side.isShown()) side.invalidate();
            if (topBg.isShown()) topBg.invalidate();
            if (merged.isShown()) merged.invalidate();   // r22: karaoke / equalizer / red dot
            if (orb.isShown() && theme != Nv145DiPure.TH_DINAMIS) orb.invalidate();
            if (bigOrb.isShown()) bigOrb.invalidate();
            if (sOrb.isShown()) sOrb.invalidate();
            if (waveLive) {
                if (bars.isShown()) bars.invalidate();
                if (cardWave.isShown()) cardWave.invalidate();
                if (sWave.isShown()) sWave.invalidate();
                if (tWave.isShown()) tWave.invalidate();
                if (tSq.isShown()) tSq.invalidate();
            }
            if (line.isShown()) line.invalidate();
            if (sLine.isShown()) sLine.invalidate();   // r18-perf: side progress shine
            ensureFrameLoop();
        }
    };

    void ensureFrameLoop() {
        if (framePending || !anim(this)) return;
        framePending = true;
        try { android.view.Choreographer.getInstance().postFrameCallbackDelayed(frameCb, delay()); }
        catch (Throwable t) { framePending = false; }
    }

    void stopFrameLoop() {
        framePending = false;
        lastFrameAt = 0;
        try { android.view.Choreographer.getInstance().removeFrameCallback(frameCb); } catch (Throwable ignored) {}
    }

    /** r28 task 4: full expanded content in every position — AI logo, controls and
     *  lyrics icon visible (same card as Mengambang), never hidden by side/merged. */
    void ensureCardControls() {
        for (View v : new View[]{bAi, bPrev, bPp, bNext, bLyr, cardWave, prow, line}) {
            if (v != null && v.getVisibility() != VISIBLE) v.setVisibility(VISIBLE);
        }
        if (card != null && expanded && card.getVisibility() != VISIBLE) card.setVisibility(VISIBLE);
    }

    void setExpanded(boolean e) {
        if (e == expanded) return;
        if (!e && dragging) return;   // 1.10 vc47: never collapse under a dragging finger
        expanded = e;
        if (e) expandedAt = SystemClock.uptimeMillis();   // 1.09 vc46
        if (topMode) { topExpand(e); return; }   // 1.23 r2 task 6
        View small = mergedMode ? merged : sideMode ? side : pill;   // 1.23 C19 side card; r22 merged pill
        View show = e ? card : small, hide = e ? small : card;
        hide.setVisibility(GONE);
        show.setVisibility(VISIBLE);
        if ((sideMode || mergedMode) && !e) pill.setVisibility(GONE);
        if (e) ensureCardControls();   // r28 task 4
        // r28 task 4: animation ends at expScale in every position/orientation
        // (Ukuran pulau user scale x landscape shrink), never back at 1.0.
        float tgt = e ? expScale : 1f;
        show.setAlpha(0f); show.setScaleX(e ? 0.6f * tgt : 0.85f); show.setScaleY(e ? 0.4f * tgt : 0.85f);
        if (sideMode) { show.setPivotX(e ? cardW / 2f : (sideRight ? sideW : 0f)); show.setPivotY(e ? 0f : sideH / 2f); }   // side card grows out of its edge
        else { show.setPivotX(show.getWidth() > 0 ? show.getWidth() / 2f : (e ? cardW / 2f : 0f)); show.setPivotY(0f); }
        if (onShape != null) try { onShape.run(); } catch (Throwable ignored) {}   // window re-placed (side -> centred card and back)
        // r27: shape() may have just set the landscape shrink; end the animation THERE,
        // not at 1.0 (full-size card in a shrunk window was the clipping root cause).
        tgt = e ? expScale : 1f;   // r28: shape() just set the final scale
        show.animate().alpha(1f).scaleX(tgt).scaleY(tgt).setDuration(e ? 300 : 220)
                .setInterpolator(Nv169Perf.SPRING).start();   // r18-perf: spring fluidity, same durations
        invalidateAll();
    }

    /** 1.23 r2 task 6: the panel grows down (drawn height / width animate), the card body fades in; collapse = reverse. */
    void topExpand(final boolean e) {
        if (e) {
            topLayout(true);
            card.setVisibility(VISIBLE);
            card.setAlpha(0f); card.setScaleX(1f); card.setScaleY(1f); card.setTranslationY(-dp(10));
            card.animate().alpha(1f).translationY(0f).setStartDelay(90).setDuration(240).setInterpolator(Nv169Perf.SPRING).start();   // r18-perf
            topBg.grow(0f, 1f, 300);
        } else {
            card.animate().cancel();
            card.animate().alpha(0f).setStartDelay(0).setDuration(140).start();
            topBg.grow(1f, 0f, 220);
            postDelayed(new Runnable() { public void run() {
                if (expanded || !topMode) return;
                card.setVisibility(GONE); card.setAlpha(1f);
                topLayout(false);
                topBg.growF = 0f; topBg.invalidate();
            } }, 230);
        }
        if (onShape != null) try { onShape.run(); } catch (Throwable ignored) {}
        invalidateAll();
    }

    static void setTextIf(TextView v, String s) { if (v != null && !s.contentEquals(v.getText())) v.setText(s); }

    static String mmss(long ms) {
        if (ms < 0) ms = 0;
        long s = ms / 1000;
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }

    void update(String id, String t, String artist, String thumb, boolean playing, long pos, long dur) {
        boolean was = this.playing;
        this.playing = playing;
        if (id != null && !id.equals(lastId)) {
            lastId = id;
            title.setText(t == null ? "" : t);
            bTitle.setText(t == null ? "" : t);
            bArtist.setText(artist == null ? "" : artist);
            sTitle.setText(t == null ? "" : t);              // 1.23 C19 side card
            sArtist.setText(artist == null ? "" : artist);
            hasCover = thumb != null;
            if (thumb != null) {
                try { NvUtil.image(cover, thumb, 160); } catch (Throwable ignored) {}
                try { NvUtil.image(bigCover, thumb, 240); } catch (Throwable ignored) {}
                try { NvUtil.image(sCover, thumb, 160); } catch (Throwable ignored) {}
                try { NvUtil.image(tCover, thumb, 160); NvUtil.image(tPillCover, thumb, 120); } catch (Throwable ignored) {}   // 1.23 r2 top panel
            }
            bigOrb.invalidate(); sOrb.invalidate();
        }
        lastPos = pos; lastDur = dur;
        if (mergedMode) merged.update(id, t, playing, pos, dur);   // r22
        float nf = dur > 0 ? Math.max(0f, Math.min(1f, pos / (float) dur)) : 0f;
        // r14-perf: update() runs every DI tick (250 ms expanded / 1000 ms collapsed); while paused
        // (or inside the same second) frac and the time texts are unchanged, so skip the invalidates
        // and setText calls (each forces a redraw/layout pass) instead of repeating them.
        boolean moved = Math.abs(nf - frac) > 0.0005f || was != playing;
        frac = nf;
        if (moved) { pillLine.frac = frac; pillLine.invalidate(); }
        setTextIf(remain, dur > 0 ? "-" + mmss(dur - pos) : "");
        if (!sDragSeek && moved) { sLine.frac = frac; sLine.invalidate(); }   // 1.23 C19
        if (!dragging) {   // 1.10 vc47: while the finger drags, the thumb and the times follow the finger, not the player
            if (moved) { line.frac = frac; line.invalidate(); }
            setTextIf(tPos, mmss(pos));
            setTextIf(tDur, dur > 0 ? "-" + mmss(dur - pos) : "--:--");
        }
        ensureFrameLoop();   // r18-perf: re-arm after idle stop (wake / play state)
        int k = playing ? Nv145DiArt.IC_PAUSE : Nv145DiArt.IC_PLAY;
        if (bPp.kind != k) { bPp.kind = k; bPp.invalidate(); }
        if (sPp.kind != k) { sPp.kind = k; sPp.invalidate(); }
        if (was != playing) invalidateAll();
    }

    /**
     * 1.10 vc47: drag on the card's progress row. DOWN on (or near) the track starts the drag (the card's tap / long-press
     * detector then gets nothing, so the card neither collapses nor hides); MOVE moves the thumb + times and keeps the card
     * open (7 s auto-collapse timer reset); UP seeks (ExoPlayerImpl.seekTo via Act.seek); CANCEL restores without seeking.
     */
    boolean dragTouch(MotionEvent e) {
        if (act == null || !expanded) return false;
        float lx = e.getX() - line.getLeft();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (!Nv147DiPure.dragStarts(e.getX(), line.getLeft(), line.getRight(), dp(10), lastDur)) return false;
                dragging = true;
                try { getParent().requestDisallowInterceptTouchEvent(true); } catch (Throwable ignored) {}
                tPos.setTextColor(0xFFFFFFFF);
                tPos.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
                dragTo(lx);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging) return false;
                dragTo(lx);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (!dragging) return false;
                boolean up = e.getActionMasked() == MotionEvent.ACTION_UP;
                if (up) dragTo(lx);
                dragging = false;
                tPos.setTextColor(0xE6FFFFFF);
                tPos.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                if (up && lastDur > 0) {
                    long ms = Nv147DiPure.seekMs(dragFrac, lastDur);
                    lastPos = ms;
                    frac = dragFrac;
                    try { act.touched(); act.seek(ms); } catch (Throwable ignored) {}
                } else {
                    line.frac = frac; line.invalidate();
                    tPos.setText(mmss(lastPos));
                    tDur.setText(lastDur > 0 ? "-" + mmss(lastDur - lastPos) : "--:--");
                }
                return true;
        }
        return dragging;
    }

    /** 1.23 C19: drag on the side card's progress bar (same rules as the card: thumb follows, seek on release). */
    boolean sDragSeek;
    boolean sideSeek(MotionEvent e) {
        if (act == null || expanded || lastDur <= 0) return false;
        float f = Nv147DiPure.fracAt(e.getX(), sLine.getWidth(), sLine.getHeight(), sideU * 0.75f);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                sDragSeek = true;
                try { getParent().requestDisallowInterceptTouchEvent(true); } catch (Throwable ignored) {}
                sLine.frac = f; sLine.invalidate(); act.touched();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!sDragSeek) return false;
                sLine.frac = f; sLine.invalidate(); act.touched();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (!sDragSeek) return false;
                sDragSeek = false;
                if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                    long ms = Nv147DiPure.seekMs(f, lastDur);
                    lastPos = ms; frac = f; sLine.frac = f;
                    try { act.touched(); act.seek(ms); } catch (Throwable ignored) {}
                } else sLine.frac = frac;
                sLine.invalidate();
                return true;
        }
        return sDragSeek;
    }

    void dragTo(float lx) {
        dragFrac = Nv147DiPure.fracAt(lx, line.getWidth(), line.getHeight(), dpf());
        line.frac = dragFrac; line.invalidate();
        long ms = Nv147DiPure.seekMs(dragFrac, lastDur);
        tPos.setText(mmss(ms));
        tDur.setText(lastDur > 0 ? "-" + mmss(lastDur - ms) : "--:--");
        try { act.touched(); } catch (Throwable ignored) {}
    }

    /** Untimed line (settings preview demo line): shown in the 2-line slot with the chosen animation as a looping demo;
     *  b is ignored (lyr2 stays hidden). Empty = blank slot (keeps its height, no jump). 1.12 vc49 (was a marquee in 1.11). */
    void setLyrics(String a, String b) {
        if (lyr2.getVisibility() != GONE) lyr2.setVisibility(GONE);
        lyr1.setStatic(a);
        if (mergedMode) { merged.title = a == null ? "" : a; merged.measureWant(); merged.invalidate(); }   // r22 preview line
    }

    /** 1.12 vc49: timed lyrics of the playing song (null = none yet / no synced lyrics) + player position, from the island
     *  tick; Nv149DiLy draws the line being sung (2 lines max, chosen Animasi lirik) on its own smooth clock. */
    void setLyricsTimed(String id, Nv121Lrc.Lyrics L, long pos, boolean playing, long dur) {
        if (lyr2.getVisibility() != GONE) lyr2.setVisibility(GONE);
        lyr1.setTimed(id, L, pos, playing, dur);
        if (mergedMode) merged.setTimed(id, L, pos, playing, dur);   // r22: collapsed merged pill sings too
    }

    static void set(TextView v, String s) {
        if (s == null || s.trim().length() == 0) { if (v.getVisibility() != GONE) v.setVisibility(GONE); return; }
        if (!s.contentEquals(v.getText())) v.setText(s);
        if (v.getVisibility() != VISIBLE) v.setVisibility(VISIBLE);
    }

    // r18-perf: energy smoothing moved to the central frame loop (time-based, once per
    // frame); it used to step inside Body/TopBg onDraw, so speed depended on draw count.

    // ================================================================ drawing views
    /** Island / card body: full themed art. */
    final class Body extends FrameLayout {
        final boolean isCard;
        final Nv145DiCanvas g = new Nv145DiCanvas();
        float radius = 40f;
        float unit;       // 1.23: art unit (0 = dp)
        int flat = -1;    // 1.23 C19: side card -> Nv152DiPure.SIDE_LEFT / SIDE_RIGHT edge is flat
        boolean bare;     // 1.23 r2: card body inside the top panel -> no own background (the panel draws it)
        Body(Context cx, boolean isCard) {
            super(cx);
            this.isCard = isCard;
            setWillNotDraw(false);
            if (Build.VERSION.SDK_INT >= 21) setElevation(8 * cx.getResources().getDisplayMetrics().density);
            setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View v, Outline o) {
                    if (flat < 0) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius); return; }
                    float[] ex = Nv152DiPure.flatExt(flat, radius);   // corners on the screen-edge side fall outside the view
                    o.setRoundRect(-Math.round(ex[0]), 0, v.getWidth() + Math.round(ex[1]), v.getHeight(), radius);
                }
            });
            setClipToOutline(true);
        }
        @Override protected void onDraw(Canvas cv) {
            if (bare) { ensureFrameLoop(); return; }   // r18-perf: panel body is bare, TopBg draws
            float u = unit > 0 ? unit : dpf();
            try {
                if (flat < 0) Nv145DiArt.body(g.on(cv), getWidth(), getHeight(), radius, theme, now(), isCard, energy, u);
                else {
                    float[] ex = Nv152DiPure.flatExt(flat, radius);
                    int sc = cv.save();
                    cv.translate(-ex[0], 0f);
                    Nv145DiArt.body(g.on(cv), getWidth() + ex[0] + ex[1], getHeight(), radius, theme, now(), isCard, energy, u);
                    cv.restoreToCount(sc);
                }
            } catch (Throwable ignored) {}
            ensureFrameLoop();   // r18-perf: central frame loop
        }
    }

    /** Emblem orb (pill) / cover ring + emblem badge (card). */
    final class Orb extends View {
        final boolean ring;
        final Nv145DiCanvas g = new Nv145DiCanvas();
        final int[] sweepCols = new int[4];   // r14-perf: was a new int[4] per draw
        float unit;   // 1.23 (0 = dp)
        Orb(Context cx, boolean ring) { super(cx); this.ring = ring; }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f, d = unit > 0 ? unit : dpf();
            try {
                Nv145DiCanvas gg = g.on(cv);
                if (!ring) Nv145DiArt.orb(gg, w / 2f, h / 2f, r, theme, now(), d);
                else {
                    Nv145DiArt.Pal p = Nv145DiArt.pal(theme);
                    if (!hasCover && theme != Nv145DiPure.TH_DINAMIS) Nv145DiArt.orb(gg, w / 2f, h / 2f, r - 2 * d, theme, now(), d);
                    sweepCols[0] = p.e0; sweepCols[1] = p.e1; sweepCols[2] = 0xFFFFFFFF; sweepCols[3] = p.e0;
                    gg.sweep(w / 2f, h / 2f, (now() * 40f) % 360f, sweepCols, null);
                    gg.stroke(2f * d); gg.circle(w / 2f, h / 2f, r - 1.5f * d);
                    if (hasCover && theme != Nv145DiPure.TH_DINAMIS) Nv145DiArt.orb(gg, w - r * 0.36f, h - r * 0.36f, r * 0.34f, theme, now(), d);
                }
            } catch (Throwable ignored) {}
            boolean moving = theme != Nv145DiPure.TH_DINAMIS || ring;
            if (moving) ensureFrameLoop();   // r18-perf: central frame loop
        }
    }

    /** Themed waveform. */
    final class Wave extends View {
        final Nv145DiCanvas g = new Nv145DiCanvas();
        float unit;   // 1.23 (0 = dp)
        Wave(Context cx) { super(cx); }
        void kick() { invalidate(); }
        @Override protected void onDraw(Canvas cv) {
            try { Nv145DiArt.wave(g.on(cv), getWidth(), getHeight(), theme, now(), energy, unit > 0 ? unit : dpf()); } catch (Throwable ignored) {}
            if (playing || energy > 0.37f) ensureFrameLoop();   // r18-perf: central frame loop
        }
    }

    /** Progress: thin line in the pill, track + gradient + themed thumb in the card. */
    final class Prog extends View {
        final boolean thin;
        final Nv145DiCanvas g = new Nv145DiCanvas();
        float frac;
        float unit;   // 1.23 (0 = dp)
        Prog(Context cx, boolean thin) { super(cx); this.thin = thin; }
        @Override protected void onDraw(Canvas cv) {
            try { Nv145DiArt.progress(g.on(cv), getWidth(), getHeight(), theme, frac, now(), thin, unit > 0 ? unit : dpf()); } catch (Throwable ignored) {}
            if (!thin) ensureFrameLoop();   // r18-perf: central frame loop
        }
    }

    /** Control icon (glass 0 none / 1 circle / 2 pill). */
    final class Icon extends View {
        int kind; final int glass;
        float unit;   // 1.23 (0 = dp)
        final Nv145DiCanvas g = new Nv145DiCanvas();
        Icon(Context cx, int k, int glass) {
            super(cx); kind = k; this.glass = glass; setClickable(true);
            try {
                android.util.TypedValue tv = new android.util.TypedValue();
                cx.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true);
                if (tv.resourceId != 0) setBackgroundResource(tv.resourceId);
            } catch (Throwable ignored) {}
        }
        @Override protected void onDraw(Canvas cv) {
            try { Nv145DiArt.icon(g.on(cv), getWidth(), getHeight(), kind, glass, theme, now(), unit > 0 ? unit : dpf()); } catch (Throwable ignored) {}
        }
    }

    /** 1.23 C19: battery glyph on the side card. */
    final class Bat extends View {
        final Nv145DiCanvas g = new Nv145DiCanvas();
        float unit;
        Bat(Context cx) { super(cx); }
        @Override protected void onDraw(Canvas cv) {
            float u = unit > 0 ? unit : dpf(), bh = 8 * u;
            try { Nv145DiArt.battery(g.on(cv), 0f, (getHeight() - bh) / 2f, bh, batPct, batState, theme, u); } catch (Throwable ignored) {}
        }
    }

    /** 1.23 r2 task 6: top panel background (Nv153DiTopArt.panel), drawn height animates between collapsed / expanded. */
    final class TopBg extends View {
        final Nv145DiCanvas g = new Nv145DiCanvas();
        final Nv153DiTopArt.Cache pc = new Nv153DiTopArt.Cache();
        Nv153DiPure.Top T;
        float growF;
        android.animation.ValueAnimator ga;
        TopBg(Context cx) { super(cx); }
        void grow(float from, float to, long ms) {
            if (ga != null) ga.cancel();
            growF = from;
            ga = android.animation.ValueAnimator.ofFloat(from, to);
            ga.setDuration(ms);
            ga.setInterpolator(Nv169Perf.SPRING);   // r18-perf: spring grow, same duration
            ga.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
                public void onAnimationUpdate(android.animation.ValueAnimator a) { growF = (Float) a.getAnimatedValue(); invalidate(); }
            });
            ga.start();
        }
        int bodyH;   // 1.23 r3 item 2: panel body height (no shadow pad) computed by Nv137DiView.onMeasure (wrap content)
        @Override protected void onMeasure(int ws, int hs) {   // 1.23 r3 item 2: exactly the panel, never the whole AT_MOST screen height
            if (!topMode || topC == null) { super.onMeasure(ws, hs); return; }
            int b = bodyH > 0 ? bodyH : topC.h;
            // r32: EXACT panel width. getDefaultSize(AT_MOST) returned the full screen
            // width -> collapsed Menempel-di-atas stretched almost full-width landscape.
            int wantW = expanded ? topE.viewW : topC.viewW;
            setMeasuredDimension(resolveSize(wantW, ws), resolveSize(b + getPaddingBottom(), hs));
        }
        @Override protected void onDraw(Canvas cv) {
            if (T == null || topC == null || topE == null) { ensureFrameLoop(); return; }   // r18-perf
            int hC = topC.h, hE = bodyH > 0 ? bodyH : hC;   // 1.23 r3 item 2: measured content height, not getHeight()
            float f = expanded || (ga != null && ga.isRunning()) ? growF : 0f;
            float h = Nv154DiPure.drawnH(hC, hE, f, expanded || f > 0f);
            float w = topC.viewW + (getWidth() - topC.viewW) * (getWidth() > topC.viewW ? f : 0f);
            if (!expanded && f <= 0f) w = getWidth();
            float x = (getWidth() - w) / 2f;
            try {
                int sc = cv.save();
                cv.translate(x, 0f);
                Nv153DiTopArt.panel(g.on(cv), pc, w, h, T.flare, T.rBottom, theme, now(), energy, dpf());
                cv.restoreToCount(sc);
            } catch (Throwable ignored) {}
            ensureFrameLoop();   // r18-perf: central frame loop
        }
    }

    /** 1.23 r2 task 6: the long black camera pill in the top panel (children: waveform + round cover). */
    final class PillBg extends FrameLayout {
        final Nv145DiCanvas g = new Nv145DiCanvas();
        PillBg(Context cx) { super(cx); setWillNotDraw(false); }
        @Override protected void onDraw(Canvas cv) {
            try { Nv153DiTopArt.pill(g.on(cv), getWidth(), getHeight(), theme, now(), dpf()); } catch (Throwable ignored) {}
        }
    }

    /** 1.23 r2 task 6: small themed squiggle at the right of the collapsed top panel. */
    final class Squig extends View {
        final Nv145DiCanvas g = new Nv145DiCanvas();
        Squig(Context cx) { super(cx); }
        @Override protected void onDraw(Canvas cv) {
            try { Nv153DiTopArt.squiggle(g.on(cv), getWidth(), getHeight(), theme, now(), energy, dpf()); } catch (Throwable ignored) {}
            if (playing || energy > 0.37f) ensureFrameLoop();   // r18-perf: central frame loop
        }
    }

    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); invalidateAll(); }   // r18-perf: invalidateAll re-arms the frame loop

    @Override protected void onDetachedFromWindow() { stopFrameLoop(); super.onDetachedFromWindow(); }   // r18-perf: idle stop

    @Override protected void onConfigurationChanged(Configuration cfg) {
        super.onConfigurationChanged(cfg);
        if (!preview) try { Nv137Di.onWinConfig(); } catch (Throwable ignored) {}
    }
}
