package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.drawable.ColorDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.novarion.app.nv.Nv140Yt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 1.03 vc40 worker "player": Shorts — vertical full-screen swipe pager (own implementation: the app has no
 * ViewPager2/RecyclerView pager — androidx.viewpager2 is absent from the APK). Three recycled cards (prev/current/next)
 * move with the finger; one shared player (Nv140PlView, minimal controls: tap = pause/play) sits in the current card
 * and LOOPS the current short only. Right side: Suka / Tidak suka / Komentar / Bagikan / Simpan / Download; bottom:
 * channel + SUBSCRIBE and title. Feed = Nv140YtApi.shorts(seed, cont) with continuation (prefetch near the end).
 * Used as the mode's Shorts tab (shortsTab) and as a full-screen Dialog (openShorts).
 * Detached from window (tab left / mode closed) -> player released (position kept); attached again -> resumes.
 */
final class Nv140PlShorts extends FrameLayout {
    static final String TAG = "Nv140Pl";

    static void openDialog(Activity a, Video start) {
        final Dialog d = new Dialog(a, android.R.style.Theme_Material_NoActionBar);
        final Nv140PlShorts s = new Nv140PlShorts(a, start, d);
        d.setContentView(s);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0xFF000000));
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
            try { w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS); w.setStatusBarColor(0xFF000000); w.setNavigationBarColor(0xFF000000); } catch (Throwable ignored) {}
            w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        d.setOnKeyListener(new DialogInterface.OnKeyListener() { public boolean onKey(DialogInterface x, int k, KeyEvent e) {
            if (k != KeyEvent.KEYCODE_BACK) return false;
            if (e.getAction() == KeyEvent.ACTION_UP && !e.isCanceled()) d.dismiss();
            return true;
        }});
        d.setOnDismissListener(new DialogInterface.OnDismissListener() { public void onDismiss(DialogInterface x) { s.destroy(); } });
        d.show();
    }

    final Activity a;
    final Dialog host;
    final Nv140PlKit.Pal p;
    final List<Video> items = new ArrayList<Video>();
    final List<Details> dets = new ArrayList<Details>();
    String cont; boolean loading, ended, destroyed;
    int index;
    final Card[] cards = new Card[3];           // [0]=prev, [1]=current, [2]=next
    Nv140PlView player;
    long resumeMs;
    final ProgressBar spin; final TextView empty;
    final int slop;
    float downY, lastY; boolean dragging; VelocityTracker vt; boolean animating;
    int gen;

    Nv140PlShorts(Activity act, Video start, Dialog host) {
        super(act);
        a = act; this.host = host;
        p = Nv140PlKit.Pal.of(act);
        setBackgroundColor(0xFF000000);
        slop = ViewConfiguration.get(act).getScaledTouchSlop();
        for (int i = 0; i < 3; i++) { cards[i] = new Card(); addView(cards[i].root, new LayoutParams(-1, -1)); }
        spin = new ProgressBar(act);
        addView(spin, new LayoutParams(Nv140PlKit.dp(act, 44), Nv140PlKit.dp(act, 44), Gravity.CENTER));
        empty = Nv140PlKit.tv(act, "", 15, 0xFFFFFFFF, false);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(Nv140PlKit.dp(act, 24), 0, Nv140PlKit.dp(act, 24), 0);
        empty.setVisibility(GONE);
        empty.setOnClickListener(new OnClickListener() { public void onClick(View v) { empty.setVisibility(GONE); loadMore(); } });
        addView(empty, new LayoutParams(-1, -2, Gravity.CENTER));
        if (host != null) {
            Nv140PlKit.Ic back = Nv140PlKit.icon(act, "back", 0xFFFFFFFF);
            back.setPadding(8, 8, 8, 8);
            back.setOnClickListener(new OnClickListener() { public void onClick(View v) { try { Nv140PlShorts.this.host.dismiss(); } catch (Throwable ignored) {} } });
            LayoutParams lp = new LayoutParams(Nv140PlKit.dp(act, 44), Nv140PlKit.dp(act, 44), Gravity.TOP | Gravity.START);
            lp.setMargins(Nv140PlKit.dp(act, 6), Nv140PlKit.dp(act, 6), 0, 0);
            addView(back, lp);
        }
        if (start != null && start.id != null) { start.shorts = true; items.add(start); dets.add(null); }
        if (items.isEmpty()) spin.setVisibility(VISIBLE); else spin.setVisibility(GONE);
        loadMore();
        post(new Runnable() { public void run() { layoutCards(0); bindAll(); settle(); } });
    }

    // ------------------------------------------------------------------ card
    final class Card {
        final FrameLayout root; final ImageView thumb; final FrameLayout playerSlot;
        final Nv140PlKit.Ic likeIc, disIc; final TextView likeTv, commentTv, chName, title, sub;
        int bound = -1;
        Card() {
            root = new FrameLayout(a);
            root.setBackgroundColor(0xFF000000);
            thumb = new ImageView(a);
            thumb.setScaleType(ImageView.ScaleType.FIT_CENTER);
            root.addView(thumb, new LayoutParams(-1, -1));
            playerSlot = new FrameLayout(a);
            root.addView(playerSlot, new LayoutParams(-1, -1));
            // bottom gradient for legibility
            View grad = new View(a);
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.BOTTOM_TOP, new int[]{0x99000000, 0x00000000});
            grad.setBackground(g);
            root.addView(grad, new LayoutParams(-1, Nv140PlKit.dp(a, 220), Gravity.BOTTOM));

            LinearLayout side = new LinearLayout(a);
            side.setOrientation(LinearLayout.VERTICAL);
            side.setGravity(Gravity.CENTER_HORIZONTAL);
            Object[] l = sideBtn(side, "like", Nv140PlKit.t("pl140_like"));
            likeIc = (Nv140PlKit.Ic) l[0]; likeTv = (TextView) l[1];
            Object[] d = sideBtn(side, "dislike", Nv140PlKit.t("pl140_dislike"));
            disIc = (Nv140PlKit.Ic) d[0];
            Object[] c = sideBtn(side, "comment", Nv140PlKit.t("pl140_comments"));
            commentTv = (TextView) c[1];
            Object[] s = sideBtn(side, "share", Nv140PlKit.t("pl140_share"));
            Object[] sv = sideBtn(side, "save", Nv140PlKit.t("pl140_save"));
            Object[] dl = sideBtn(side, "download", Nv140PlKit.t("pl140_dl"));
            LayoutParams slp = new LayoutParams(Nv140PlKit.dp(a, 72), -2, Gravity.BOTTOM | Gravity.END);
            slp.setMargins(0, 0, Nv140PlKit.dp(a, 2), Nv140PlKit.dp(a, 96));
            root.addView(side, slp);

            LinearLayout bottom = new LinearLayout(a);
            bottom.setOrientation(LinearLayout.VERTICAL);
            int pad = Nv140PlKit.dp(a, 12);
            bottom.setPadding(pad, 0, Nv140PlKit.dp(a, 80), pad * 2);
            LinearLayout chRow = new LinearLayout(a);
            chRow.setGravity(Gravity.CENTER_VERTICAL);
            chName = shadow(Nv140PlKit.lines(Nv140PlKit.tv(a, "", 15, 0xFFFFFFFF, true), 1));
            chRow.addView(chName, new LinearLayout.LayoutParams(-2, -2, 0));
            sub = Nv140PlKit.tv(a, "", 13, 0xFFFFFFFF, true);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-2, -2);
            sl.leftMargin = pad;
            chRow.addView(sub, sl);
            bottom.addView(chRow);
            title = shadow(Nv140PlKit.lines(Nv140PlKit.tv(a, "", 14, 0xFFFFFFFF, false), 2));
            title.setPadding(0, pad * 2 / 3, 0, 0);
            bottom.addView(title);
            root.addView(bottom, new LayoutParams(-1, -2, Gravity.BOTTOM));

            ((View) l[2]).setOnClickListener(new OnClickListener() { public void onClick(View v) { rate(Card.this, 1); } });
            ((View) d[2]).setOnClickListener(new OnClickListener() { public void onClick(View v) { rate(Card.this, -1); } });
            ((View) c[2]).setOnClickListener(new OnClickListener() { public void onClick(View v) { comments(Card.this); } });
            ((View) s[2]).setOnClickListener(new OnClickListener() { public void onClick(View v) { Video x = vid(bound); if (x != null) Nv140YtWatch.share(a, x.id, x.title, true); } });
            ((View) sv[2]).setOnClickListener(new OnClickListener() { public void onClick(View v) { Video x = vid(bound); if (x != null) Nv140PlSave.show(a, x.id, false); } });
            ((View) dl[2]).setOnClickListener(new OnClickListener() { public void onClick(View v) {
                Video x = vid(bound); if (x == null) return;
                try { if (x.thumb == null) x.thumb = Nv140PlKit.thumb(x.id); Nv140YtUi.download(a, x); } catch (Throwable t) { Nv140PlKit.toast(Nv140PlKit.t("pl140_notyet")); }
            }});
            sub.setOnClickListener(new OnClickListener() { public void onClick(View v) { subscribe(Card.this); } });
            OnClickListener openCh = new OnClickListener() { public void onClick(View v) {
                Video x = vid(bound); Details dt = det(bound);
                String id = dt != null && dt.channel != null && dt.channel.id != null ? dt.channel.id : x != null ? x.channelId : null;
                if (id == null) return;
                if (player != null) player.eng.pause();
                try { Nv140YtUi.openChannel(a, id); } catch (Throwable t) { Nv140PlKit.toast(Nv140PlKit.t("pl140_notyet")); }
            }};
            chName.setOnClickListener(openCh);
        }
    }

    TextView shadow(TextView t) { t.setShadowLayer(4f, 0f, 1f, 0xAA000000); return t; }

    Object[] sideBtn(LinearLayout side, String icon, String label) {
        LinearLayout b = new LinearLayout(a);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setGravity(Gravity.CENTER_HORIZONTAL);
        b.setPadding(0, Nv140PlKit.dp(a, 8), 0, Nv140PlKit.dp(a, 8));
        Nv140PlKit.Ic ic = Nv140PlKit.icon(a, icon, 0xFFFFFFFF);
        b.addView(ic, new LinearLayout.LayoutParams(Nv140PlKit.dp(a, 30), Nv140PlKit.dp(a, 30)));
        TextView t = shadow(Nv140PlKit.lines(Nv140PlKit.tv(a, label, 12, 0xFFFFFFFF, true), 1));
        t.setPadding(0, Nv140PlKit.dp(a, 4), 0, 0);
        t.setGravity(Gravity.CENTER);
        b.addView(t);
        Nv140PlKit.press(b, 0x33FFFFFF, 0, Nv140PlKit.dp(a, 30));
        side.addView(b, new LinearLayout.LayoutParams(-1, -2));
        return new Object[]{ic, t, b};
    }

    Video vid(int i) { return i >= 0 && i < items.size() ? items.get(i) : null; }
    Details det(int i) { return i >= 0 && i < dets.size() ? dets.get(i) : null; }

    void bind(Card c, int i) {
        c.bound = i;
        Video v = vid(i);
        c.root.setVisibility(v == null ? INVISIBLE : VISIBLE);
        if (v == null) return;
        Nv140PlKit.img(c.thumb, v.thumb != null ? v.thumb : Nv140PlKit.thumb(v.id), Math.max(480, getWidth()));
        Details d = det(i);
        c.title.setText(v.title == null ? (d != null && d.video != null ? d.video.title : "") : v.title);
        String ch = v.channel != null ? v.channel : d != null && d.channel != null ? d.channel.name : null;
        c.chName.setText(ch == null ? "" : "@" + ch.replaceFirst("^@", ""));
        int ls = d == null ? 0 : d.likeStatus;
        c.likeIc.set(ls == 1 ? "liked" : "like", 0xFFFFFFFF);
        c.disIc.set(ls == -1 ? "disliked" : "dislike", 0xFFFFFFFF);
        c.likeTv.setText(d != null && d.likes != null && d.likes.length() > 0 ? d.likes : Nv140PlKit.t("pl140_like"));
        c.commentTv.setText(d != null && d.commentsCount != null ? d.commentsCount : Nv140PlKit.t("pl140_comments"));
        boolean subd = d != null && d.channel != null && d.channel.subscribed;
        Nv140YtWatch.paintSub(a, p, c.sub, subd);
        c.sub.setVisibility(d != null && d.channel != null && d.channel.id != null ? VISIBLE : GONE);
    }

    void bindAll() { bind(cards[0], index - 1); bind(cards[1], index); bind(cards[2], index + 1); }

    void layoutCards(float dy) {
        int h = getHeight() > 0 ? getHeight() : a.getResources().getDisplayMetrics().heightPixels;
        cards[0].root.setTranslationY(-h + dy);
        cards[1].root.setTranslationY(dy);
        cards[2].root.setTranslationY(h + dy);
    }

    // ------------------------------------------------------------------ playback of the current card
    void settle() {
        if (destroyed || !isAttachedToWindow()) return;
        final Video v = vid(index);
        if (v == null) return;
        final int g = ++gen;
        if (player == null) {
            player = new Nv140PlView(a, true);
            player.eng.setLoop(true);
            player.setBackgroundColor(0x00000000);
        }
        ViewGroup par = (ViewGroup) player.getParent();
        if (par != cards[1].playerSlot) { if (par != null) par.removeView(player); cards[1].playerSlot.addView(player, new LayoutParams(-1, -1)); }
        player.setVisibility(INVISIBLE);
        player.eng.pause();
        player.loading();
        final long start = resumeMs; resumeMs = 0;
        Nv140PlKit.bg(new Nv140PlKit.Job<Nv140PlRes.Streams>() { public Nv140PlRes.Streams run() { return Nv140PlRes.resolve(a, v.id, false); } },
            new Nv140PlKit.Done<Nv140PlRes.Streams>() { public void on(Nv140PlRes.Streams s) {
                if (g != gen || destroyed || player == null) return;
                player.setVisibility(VISIBLE);
                if (s == null || !s.ok()) { player.onError(s != null && s.err != null ? s.err : Nv140PlKit.t("pl140_err")); return; }
                player.eng.retries = 0;
                player.eng.auto = true;
                Nv140YtWatch.pauseMini();   // vc41 watch: a Short starts -> the floating mini player pauses
                player.eng.playStreams(s, start);
                prefetch(index + 1);
            }});
        if (det(index) == null) loadDetails(index);
        if (index >= items.size() - 3) loadMore();
    }

    void prefetch(final int i) {
        final Video v = vid(i);
        if (v == null) return;
        try { Nv140PlKit.EX.execute(new Runnable() { public void run() { Nv140PlRes.resolve(a, v.id, false); } }); } catch (Throwable ignored) {}
        if (det(i) == null) loadDetails(i);
    }

    void loadDetails(final int i) {
        final Video v = vid(i);
        if (v == null) return;
        Nv140PlKit.bg(new Nv140PlKit.Job<Res<Details>>() { public Res<Details> run() { return Nv140YtApi.details(a, v.id); } },
            new Nv140PlKit.Done<Res<Details>>() { public void on(Res<Details> r) {
                if (destroyed || r == null || !r.ok || r.v == null) return;
                if (i < dets.size() && items.get(i) == v) {
                    dets.set(i, r.v);
                    for (Card c : cards) if (c.bound == i) bind(c, i);
                }
            }});
    }

    void loadMore() {
        if (loading || ended || destroyed) return;
        loading = true;
        final String seed = items.isEmpty() ? null : items.get(0).id;
        final String ct = cont;
        Nv140PlKit.bg(new Nv140PlKit.Job<Res<Nv140YtWatch.VPage>>() { public Res<Nv140YtWatch.VPage> run() { return Nv140YtWatch.wrap(Nv140YtApi.shorts(a, seed, ct)); } },
            new Nv140PlKit.Done<Res<Nv140YtWatch.VPage>>() { public void on(Res<Nv140YtWatch.VPage> r) {
                loading = false;
                if (destroyed) return;
                spin.setVisibility(GONE);
                if (r == null || !r.ok || r.v == null) {
                    if (items.isEmpty()) { empty.setText(Nv140PlKit.errText(r) + "\n\n" + Nv140PlKit.t("pl140_retry")); empty.setVisibility(VISIBLE); }
                    return;
                }
                boolean wasEmpty = items.isEmpty();
                for (Video v : r.v.page.items) {
                    if (v == null || v.id == null) continue;
                    boolean dup = false;
                    for (Video o : items) if (v.id.equals(o.id)) { dup = true; break; }
                    if (dup) continue;
                    v.shorts = true;
                    items.add(v); dets.add(null);
                }
                cont = r.v.page.cont;
                if (cont == null) ended = true;
                if (items.isEmpty()) { empty.setText(Nv140PlKit.t("pl140_shorts_empty")); empty.setVisibility(VISIBLE); return; }
                bindAll();
                if (wasEmpty) settle();
            }});
    }

    // ------------------------------------------------------------------ actions
    void rate(final Card c, int which) {
        final int i = c.bound;
        final Video v = vid(i); final Details d = det(i);
        if (v == null) return;
        if (d == null) { Nv140PlKit.toast(Nv140PlKit.t("pl140_notyet")); loadDetails(i); return; }
        final int old = d.likeStatus;
        final int st = d.likeStatus == which ? 0 : which;
        d.likeStatus = st; bind(c, i);
        Nv140PlKit.bg(new Nv140PlKit.Job<Res<Boolean>>() { public Res<Boolean> run() { return Nv140YtApi.rate(a, v.id, st); } },
            new Nv140PlKit.Done<Res<Boolean>>() { public void on(Res<Boolean> r) {
                if (r != null && r.ok) return;
                d.likeStatus = old;
                for (Card x : cards) if (x.bound == i) bind(x, i);
                Nv140PlKit.toast(Nv140PlKit.errText(r));
            }});
    }

    void comments(Card c) {
        Video v = vid(c.bound); Details d = det(c.bound);
        if (v == null) return;
        if (d == null) { Nv140PlKit.toast(Nv140PlKit.t("pl140_notyet")); loadDetails(c.bound); return; }
        if (d.commentsCont == null) { Nv140PlKit.toast(Nv140PlKit.t("pl140_no_comments")); return; }
        Nv140PlComments.show(a, v.id, d.commentsCont, d.commentsCount);
    }

    void subscribe(Card c) {
        Details d = det(c.bound);
        if (d == null || d.channel == null) return;
        Nv140YtWatch.subscribeClick(a, p, d.channel, c.sub);
    }

    // ------------------------------------------------------------------ paging gestures
    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        if (animating) return true;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: downY = lastY = e.getY(); dragging = false; return false;
            case MotionEvent.ACTION_MOVE:
                if (Math.abs(e.getY() - downY) > slop * 1.5f) { dragging = true; lastY = e.getY(); startVt(e); return true; }
                return false;
            default: return false;
        }
    }

    void startVt(MotionEvent e) { if (vt != null) vt.recycle(); vt = VelocityTracker.obtain(); vt.addMovement(e); }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (animating) return true;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: downY = lastY = e.getY(); startVt(e); return true;
            case MotionEvent.ACTION_MOVE: {
                if (vt != null) vt.addMovement(e);
                float dy = e.getY() - downY;
                if (vid(index - 1) == null && dy > 0) dy *= 0.3f;
                if (vid(index + 1) == null && dy < 0) dy *= 0.3f;
                layoutCards(dy);
                return true;
            }
            case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL: {
                float dy = e.getY() - downY, vy = 0;
                if (vt != null) { vt.addMovement(e); vt.computeCurrentVelocity(1000); vy = vt.getYVelocity(); vt.recycle(); vt = null; }
                int h = getHeight();
                int dir = 0;
                if ((dy < -h / 4f || vy < -1500) && vid(index + 1) != null) dir = 1;
                else if ((dy > h / 4f || vy > 1500) && vid(index - 1) != null) dir = -1;
                animateTo(dir, dy);
                return true;
            }
        }
        return true;
    }

    void animateTo(final int dir, float fromDy) {
        final int h = getHeight();
        final float target = dir == 1 ? -h : dir == -1 ? h : 0;
        animating = true;
        android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(fromDy, target);
        va.setDuration(220);
        va.setInterpolator(new android.view.animation.DecelerateInterpolator());
        va.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() { public void onAnimationUpdate(android.animation.ValueAnimator x) { layoutCards((Float) x.getAnimatedValue()); } });
        va.addListener(new android.animation.AnimatorListenerAdapter() { @Override public void onAnimationEnd(android.animation.Animator x) {
            animating = false;
            if (dir != 0) {
                // rotate cards so [1] is the new current one
                if (dir == 1) { Card t = cards[0]; cards[0] = cards[1]; cards[1] = cards[2]; cards[2] = t; index++; bind(cards[2], index + 1); }
                else { Card t = cards[2]; cards[2] = cards[1]; cards[1] = cards[0]; cards[0] = t; index--; bind(cards[0], index - 1); }
                layoutCards(0);
                settle();
            } else layoutCards(0);
        }});
        va.start();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); layoutCards(0); }

    // ------------------------------------------------------------------ lifecycle (coordinator: pause/release on detach, resume on attach)
    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (destroyed) return;
        if (player == null && !items.isEmpty()) post(new Runnable() { public void run() { layoutCards(0); bindAll(); settle(); } });
    }

    @Override protected void onDetachedFromWindow() {
        releasePlayer();
        super.onDetachedFromWindow();
    }

    void releasePlayer() {
        gen++;
        if (player != null) {
            try { resumeMs = player.eng.position(); } catch (Throwable ignored) {}
            try { ViewGroup par = (ViewGroup) player.getParent(); if (par != null) par.removeView(player); } catch (Throwable ignored) {}
            try { player.release(); } catch (Throwable t) { Log.w(TAG, "shorts release", t); }
            player = null;
        }
    }

    void destroy() { destroyed = true; releasePlayer(); }
}
