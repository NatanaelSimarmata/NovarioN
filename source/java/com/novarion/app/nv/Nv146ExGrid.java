package com.novarion.app.nv;

import android.content.Context;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.09 vc46 worker "ex": grid of Nv146ExCard. r22 task 12: back to 3 columns (Nova spec, was 2). Covers are requested lazily: only for cards that are on
 * (or one card away from) the screen, checked on pre-draw (throttled) — works inside Compose AndroidView + LazyColumn
 * because scrolling there re-lays-out the host view, which triggers a window pre-draw.
 */
final class Nv146ExGrid extends LinearLayout {
    final List<Nv146ExCard> cards = new ArrayList<Nv146ExCard>();
    private long lastCheck;
    private boolean pending;
    private final int[] loc = new int[2];

    private final ViewTreeObserver.OnPreDrawListener pre = new ViewTreeObserver.OnPreDrawListener() {
        @Override public boolean onPreDraw() { scheduleCheck(); return true; }
    };
    private final Runnable checkNow = new Runnable() {
        @Override public void run() { pending = false; check(); }
    };

    Nv146ExGrid(Context c) {
        super(c);
        setOrientation(VERTICAL);
        int p = dp(12);
        setPadding(p, dp(2), p, dp(10));
    }

    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    void setSpecs(List<Nv146Ex.Spec> specs) {
        removeAllViews();
        cards.clear();
        LinearLayout row = null;
        int m = dp(4);
        for (int i = 0; i < specs.size(); i++) {
            if (Nv177ThemePure.rowStart(i)) {   // r22 task 12: 3 columns
                row = new LinearLayout(getContext());
                row.setOrientation(HORIZONTAL);
                addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            }
            final Nv146Ex.Spec s = specs.get(i);
            Nv146ExCard card = new Nv146ExCard(getContext(), s);
            card.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) { try { if (s.click != null) s.click.run(); } catch (Throwable t) { Nv146Ex.log("click", t); } }
            });
            LayoutParams lp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(m, m, m, m);
            row.addView(card, lp);
            cards.add(card);
            // memory-cached cover: show at once, no request needed
            android.graphics.Bitmap b = Nv146Ex.memCover(s.key);
            if (b != null) { card.setBitmap(b, false); card.requested = true; }
        }
        if (row != null) for (int f = 0; f < Nv177ThemePure.fillers(specs.size()); f++) {
            // keep last-row cards one column wide (3-column grid)
            View filler = new View(getContext());
            LayoutParams lp = new LayoutParams(0, 1, 1f);
            lp.setMargins(m, m, m, m);
            row.addView(filler, lp);
        }
        scheduleCheck();
    }

    void refreshNames() { for (Nv146ExCard c : cards) c.refreshName(); }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        try { getViewTreeObserver().addOnPreDrawListener(pre); } catch (Throwable ignored) {}
        scheduleCheck();
    }

    @Override protected void onDetachedFromWindow() {
        try { getViewTreeObserver().removeOnPreDrawListener(pre); } catch (Throwable ignored) {}
        removeCallbacks(checkNow);
        pending = false;
        super.onDetachedFromWindow();
    }

    void scheduleCheck() {
        if (pending) return;
        long now = System.currentTimeMillis();
        long wait = Math.max(0, 140 - (now - lastCheck));
        pending = true;
        postDelayed(checkNow, wait);
    }

    void check() {
        lastCheck = System.currentTimeMillis();
        if (!isShown()) return;
        int screenH = getResources().getDisplayMetrics().heightPixels;
        for (Nv146ExCard c : cards) {
            if (c.requested || lastCheck < c.retryAt) continue;
            int h = c.getHeight();
            if (h <= 0) continue;
            c.getLocationOnScreen(loc);
            if (Nv146ExPure.nearScreen(loc[1], h, screenH)) {
                c.requested = true;
                Nv146Ex.requestCover(c);
            }
        }
    }
}
