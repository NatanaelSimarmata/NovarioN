package com.novarion.app.nv;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** NovarioN 1.23 C10: the Chat Global screen (full-screen dialog like the Dengar Bersama chat — no new Activity, no manifest change). */
final class Nv152GcUi {
    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }

    static volatile Nv152GcUi OPEN;

    static void open(Context c0) {
        Activity a = Nv112.act(c0);
        if (a == null) a = NvCtx.activity();
        if (a == null) return;
        if (Nv137Guest.block(a, Nv137Guest.chat())) return;   // guests: Obrolan is locked anyway
        if (OPEN != null) return;
        if (Nv152Gc.EX == null) return;   // makes sure the gc152_* strings are registered first
        try { new Nv152GcUi(a).show(); } catch (Throwable t) { OPEN = null; Log.w(NvCtx.TAG, "152 gc ui", t); }
    }

    static final int FACE_W = 52, FACE_H = 40;

    final Activity a;
    final Dialog d;
    final int page, card, fg, fg2, acc;
    LinearLayout list;
    ScrollView sv;
    TextView status, counter, newPill, pinBanner;
    final java.util.Map<String,View> rowViews=new java.util.HashMap<String,View>();
    EditText input;
    final List<Nv152Gc.Msg> msgs = new ArrayList<Nv152Gc.Msg>();
    final Set<String> ids = new HashSet<String>();
    long maxMs;                  // newest server time seen
    boolean loaded, busy, closed, paused, sending;
    String err;                  // status text key while failing
    long lastNew = System.currentTimeMillis(), lastType;
    // incremental rendering state
    String prevFrom; long prevDay = -1, lastRenderedMs; int rendered;
    Application.ActivityLifecycleCallbacks life;

    int dp(float v) { return Math.round(v * a.getResources().getDisplayMetrics().density); }

    Nv152GcUi(Activity a) {
        this.a = a;
        page = Nv110Lib.pageC(a); card = Nv110Lib.cardC(a); fg = Nv111.on(page); fg2 = Nv111.onV(page); acc = Nv110Lib.acc() | 0xFF000000;
        d = new Dialog(a, android.R.style.Theme_Material_NoActionBar);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setContentView(build());
        try {
            Window w = d.getWindow();
            w.setLayout(-1, -1);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            w.setStatusBarColor(page); w.setNavigationBarColor(page);
            if (Nv111.lum(page) > 0.5f) w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        } catch (Throwable ignored) {}
        d.setOnDismissListener(new DialogInterface.OnDismissListener() { public void onDismiss(DialogInterface x) {
            closed = true; OPEN = null; NvUtil.MAIN.removeCallbacks(poll);
            try { if (life != null) Nv152GcUi.this.a.getApplication().unregisterActivityLifecycleCallbacks(life); } catch (Throwable ignored) {}
        }});
    }

    void show() {
        OPEN = this;
        d.show();
        renderAll();
        // stop polling while the app is in the background, poll right away when it comes back
        life = new Application.ActivityLifecycleCallbacks() {
            public void onActivityPaused(Activity x) { if (x == a) { paused = true; NvUtil.MAIN.removeCallbacks(poll); } }
            public void onActivityResumed(Activity x) { if (x == a && paused) { paused = false; lastNew = System.currentTimeMillis(); NvUtil.MAIN.removeCallbacks(poll); NvUtil.MAIN.post(poll); } }
            public void onActivityCreated(Activity x, Bundle b) {}
            public void onActivityStarted(Activity x) {}
            public void onActivityStopped(Activity x) {}
            public void onActivitySaveInstanceState(Activity x, Bundle b) {}
            public void onActivityDestroyed(Activity x) { if (x == a) { try { d.dismiss(); } catch (Throwable ignored) {} } }
        };
        try { a.getApplication().registerActivityLifecycleCallbacks(life); } catch (Throwable ignored) {}
        NvUtil.MAIN.post(poll);
        try {
            if (!NvCtx.prefs().getBoolean("nv152_gc_seen_rules", false)) {
                NvCtx.prefs().edit().putBoolean("nv152_gc_seen_rules", true).apply();
                rules();
            }
        } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------------ layout
    View build() {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(page);
        root.setFitsSystemWindows(true);

        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(6), dp(8), dp(6), dp(8));
        TextView back = new TextView(a); back.setText("\u2039"); back.setTextSize(32f); back.setTextColor(fg); back.setPadding(dp(10), 0, dp(10), dp(4));
        back.setContentDescription(t("gc152_cancel"));
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        bar.addView(back);
        Nv152Gc.Globe g = new Nv152Gc.Globe(a, acc);
        bar.addView(g, new LinearLayout.LayoutParams(dp(36), dp(36)));
        LinearLayout tx = new LinearLayout(a); tx.setOrientation(LinearLayout.VERTICAL); tx.setPadding(dp(10), 0, 0, 0);
        TextView n = new TextView(a); n.setText(t("gc152_title")); n.setTextSize(17f); n.setTypeface(Typeface.DEFAULT_BOLD); n.setTextColor(fg); n.setSingleLine(true);
        tx.addView(n);
        status = new TextView(a); status.setTextSize(12.5f); status.setTextColor(fg2); status.setMaxLines(2);
        tx.addView(status);
        bar.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView more = new TextView(a); more.setText("\u22EE"); more.setTextSize(24f); more.setTextColor(fg); more.setGravity(Gravity.CENTER);
        more.setPadding(dp(14), dp(2), dp(14), dp(2));
        more.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { headerMenu(); } });
        bar.addView(more);
        root.addView(bar);
        pinBanner=new TextView(a);pinBanner.setTextSize(13f);pinBanner.setTextColor(fg);pinBanner.setPadding(dp(16),dp(8),dp(16),dp(8));
        pinBanner.setBackgroundColor(card);pinBanner.setSingleLine(true);pinBanner.setEllipsize(android.text.TextUtils.TruncateAt.END);pinBanner.setVisibility(View.GONE);
        pinBanner.setOnClickListener(new View.OnClickListener(){public void onClick(View v){scrollToPin();}});
        root.addView(pinBanner);

        FrameLayout mid = new FrameLayout(a);
        sv = new ScrollView(a);
        sv.setVerticalScrollBarEnabled(false);
        list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(12), dp(8), dp(12), dp(8));
        sv.addView(list);
        mid.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        newPill = new TextView(a); newPill.setText(t("gc152_new")); newPill.setTextSize(13f); newPill.setTypeface(Typeface.DEFAULT_BOLD);
        newPill.setTextColor(Nv111.on(acc)); newPill.setPadding(dp(14), dp(7), dp(14), dp(7));
        GradientDrawable pg = new Nv225Gd(); pg.setColor(acc); pg.setCornerRadius(dp(18)); newPill.setBackground(pg);
        newPill.setVisibility(View.GONE);
        newPill.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { toBottom(true); } });
        FrameLayout.LayoutParams npl = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL); npl.bottomMargin = dp(10);
        mid.addView(newPill, npl);
        sv.getViewTreeObserver().addOnScrollChangedListener(new android.view.ViewTreeObserver.OnScrollChangedListener() {
            public void onScrollChanged() { if (atBottom()) newPill.setVisibility(View.GONE); }
        });
        root.addView(mid, new LinearLayout.LayoutParams(-1, 0, 1f));

        counter = new TextView(a); counter.setTextSize(11.5f); counter.setTextColor(fg2); counter.setGravity(Gravity.END);
        counter.setPadding(dp(16), 0, dp(70), 0); counter.setVisibility(View.GONE);
        root.addView(counter);

        LinearLayout in = new LinearLayout(a);
        in.setGravity(Gravity.CENTER_VERTICAL);
        in.setPadding(dp(10), dp(6), dp(10), dp(10));
        input = new EditText(a);
        input.setHint(t("gc152_type")); input.setTextColor(Nv111.on(card)); input.setHintTextColor(Nv111.onV(card));
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setMaxLines(5);
        // a bit more than 300 can be typed/pasted so the user sees the reason instead of a silent cut
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(1000)});
        input.setBackground(Nv110Lib.box(a, card, 22, Nv110Lib.lineC(a)));
        input.setPadding(dp(16), dp(10), dp(16), dp(10));
        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int af) {}
            public void onTextChanged(CharSequence s, int st, int b, int c) {}
            public void afterTextChanged(Editable e) {
                lastType = System.currentTimeMillis();
                int len = e.length();
                if (len >= 250) {
                    counter.setVisibility(View.VISIBLE);
                    counter.setText(len + "/" + Nv152GcPure.MAX);
                    counter.setTextColor(len > Nv152GcPure.MAX ? 0xFFE53935 : fg2);
                } else counter.setVisibility(View.GONE);
            }
        });
        TextView att=new TextView(a);att.setText("+");att.setTextSize(24f);att.setTextColor(fg);att.setGravity(Gravity.CENTER);att.setPadding(dp(8),0,dp(8),dp(2));
        att.setContentDescription(t("gc246_attach"));att.setOnClickListener(new View.OnClickListener(){public void onClick(View v){attachMenu();}});
        in.addView(att);
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(0, -2, 1f); il.rightMargin = dp(8);
        in.addView(input, il);
        TextView send = new TextView(a); send.setText("\u27A4"); send.setTextSize(18f); send.setTextColor(Nv111.on(acc)); send.setGravity(Gravity.CENTER);
        GradientDrawable sg = new Nv225Gd(); sg.setShape(GradientDrawable.OVAL); sg.setColor(acc); send.setBackground(sg);
        send.setContentDescription(t("gc152_type"));
        send.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { sendText(); } });
        in.addView(send, new LinearLayout.LayoutParams(dp(46), dp(46)));
        root.addView(in);
        Nv157Am.guard(a, root, in);   // r6-am: muted -> notice instead of the input
        return root;
    }

    // ------------------------------------------------------------------ polling (4 s active, 8 s quiet, 15 s idle; stops when hidden)
    long delay() {
        if (err != null) return "gc152_off".equals(err) ? 15000 : 10000;
        long now = System.currentTimeMillis(), quiet = now - Math.max(lastNew, lastType);
        if (quiet < 120000L) return 4000;
        if (quiet < 600000L) return 8000;
        return 15000;
    }

    final Runnable poll = new Runnable() { public void run() {
        NvUtil.MAIN.removeCallbacks(this);
        if (closed || paused) return;
        NvUtil.MAIN.postDelayed(this, delay());
        if (busy) return;
        busy = true;
        final boolean first = !loaded;
        final long since = loaded ? Math.max(1, maxMs - 3000) : 0;   // 3 s overlap: commits can become visible slightly out of order
        Nv152Gc.EX.execute(new Runnable() { public void run() {
            String e = null; List<Nv152Gc.Msg> got = null;
            try {
                if (NvFb.disabled()) throw new Nv152Gc.Err(0);
                got = Nv152Gc.fetch(since); Nv152Gc.fetchExtras();
            } catch (Nv152Gc.Err x) { e = x.code == 403 || x.code == 401 || x.code == 0 ? "gc152_off" : "gc152_net";
            } catch (Throwable x) { e = "gc152_net"; }
            if (first && got != null) { Nv152Gc.profile(false); Nv152Gc.cleanup(); }   // own name/ID (∞ = delete any) + 7-day cleanup
            final String fe = e; final List<Nv152Gc.Msg> fg0 = got;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                busy = false;
                if (closed) return;
                boolean errChanged = (fe == null) != (err == null) || (fe != null && !fe.equals(err));
                err = fe;
                if (fg0 != null) { loaded = true; add(fg0, first); }
                if (errChanged) renderStatus(); updatePin(); if(fg0!=null) renderAll();
                if (fg0 != null && fg0.size() >= 100) { NvUtil.MAIN.removeCallbacks(poll); NvUtil.MAIN.postDelayed(poll, 500); }   // more waiting
            }});
        }});
    }};

    void add(List<Nv152Gc.Msg> got, boolean first) {
        Set<String> mute = Nv152Gc.muted();
        boolean any = false, order = true;
        List<Nv152Gc.Msg> fresh = new ArrayList<Nv152Gc.Msg>();
        for (Nv152Gc.Msg m : got) {
            if (m.ms > maxMs) maxMs = m.ms;
            if (ids.add(m.id)) {
                msgs.add(m); any = true; fresh.add(m);
                if (m.ms < lastRenderedMs) order = false;
            } else {
                for (Nv152Gc.Msg o : msgs) if (o.id.equals(m.id) && o.local) { o.local = false; o.ms = m.ms; }   // my own message, now confirmed
            }
        }
        if (!any) { if (first) renderAll(); return; }
        lastNew = System.currentTimeMillis();
        Nv152Gc.Msg newest = msgs.get(msgs.size() - 1);
        Nv152Gc.saveLast(newest);
        boolean trimmed = false;
        if (!order) sortMsgs();
        while (msgs.size() > Nv152Gc.KEEP) { ids.remove(msgs.remove(0).id); trimmed = true; }
        boolean wasBottom = first || atBottom();
        if (first || trimmed || !order) renderAll();
        else for (Nv152Gc.Msg m : fresh) if (!mute.contains(m.from)) addRow(m);
        renderStatus();
        boolean othersNew = false;
        for (Nv152Gc.Msg m : fresh) if (!m.mine && !mute.contains(m.from)) othersNew = true;
        if (wasBottom) toBottom(!first);
        else if (othersNew) newPill.setVisibility(View.VISIBLE);
    }

    void sortMsgs() {
        java.util.Collections.sort(msgs, new java.util.Comparator<Nv152Gc.Msg>() {
            public int compare(Nv152Gc.Msg x, Nv152Gc.Msg y) { return x.ms < y.ms ? -1 : (x.ms > y.ms ? 1 : x.id.compareTo(y.id)); }
        });
    }

    boolean atBottom() {
        try {
            View ch = sv.getChildAt(0);
            return ch == null || sv.getScrollY() + sv.getHeight() >= ch.getHeight() - dp(90);
        } catch (Throwable t) { return true; }
    }

    void toBottom(final boolean smooth) {
        newPill.setVisibility(View.GONE);
        sv.post(new Runnable() { public void run() {
            View ch = sv.getChildAt(0);
            if (ch == null) return;
            int y = Math.max(0, ch.getHeight() - sv.getHeight());
            if (smooth) sv.smoothScrollTo(0, y); else sv.scrollTo(0, y);
        }});
    }

    // ------------------------------------------------------------------ rendering
    void renderStatus() {
        if (status == null) return;
        if (err != null) status.setText(t(err));
        else if (!loaded) status.setText(t("gc152_load"));
        else status.setText(f("gc152_live", visibleCount()));
    }

    int visibleCount() {
        Set<String> mute = Nv152Gc.muted();
        int n = 0;
        for (Nv152Gc.Msg m : msgs) if (!mute.contains(m.from)) n++;
        return n;
    }

    void renderAll() {
        if (list == null) return;
        renderStatus();
        list.removeAllViews();
        prevFrom = null; prevDay = -1; lastRenderedMs = 0; rendered = 0;
        Set<String> mute = Nv152Gc.muted();
        for (Nv152Gc.Msg m : msgs) if (!mute.contains(m.from)) addRow(m);
        if (rendered == 0) {
            TextView e = new TextView(a); e.setText(t(loaded ? "gc152_empty" : "gc152_load")); e.setTextSize(14f); e.setTextColor(fg2); e.setGravity(Gravity.CENTER);
            e.setPadding(dp(20), dp(40), dp(20), dp(20)); e.setTag("empty");
            list.addView(e, new LinearLayout.LayoutParams(-1, -2));
        }
    }

    static long dayKey(long ms) {
        Calendar c = Calendar.getInstance(); c.setTimeInMillis(ms);
        return c.get(Calendar.YEAR) * 1000L + c.get(Calendar.DAY_OF_YEAR);
    }

    void addRow(final Nv152Gc.Msg m) {
        if (rendered == 0 && list.getChildCount() > 0 && "empty".equals(list.getChildAt(0).getTag())) list.removeAllViews();
        long day = dayKey(m.ms);
        if (day != prevDay) {
            prevDay = day; prevFrom = null;
            TextView dv = new TextView(a);
            dv.setText(DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(m.ms)));
            dv.setTextSize(11.5f); dv.setTextColor(Nv111.onV(card)); dv.setPadding(dp(10), dp(3), dp(10), dp(4));
            GradientDrawable dg = new Nv225Gd(); dg.setColor(card); dg.setCornerRadius(dp(10)); dv.setBackground(dg);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-2, -2); dl.gravity = Gravity.CENTER_HORIZONTAL; dl.topMargin = dp(10); dl.bottomMargin = dp(6);
            list.addView(dv, dl);
        }
        boolean first = !m.mine && (prevFrom == null || !prevFrom.equals(m.from));
        prevFrom = m.mine ? null : m.from;
        View b = bubble(m);
        rowViews.put(m.id,b);
        if (m.mine) {
            LinearLayout row2=new LinearLayout(a);row2.setOrientation(LinearLayout.HORIZONTAL);row2.setGravity(Gravity.END);
            LinearLayout col2=new LinearLayout(a);col2.setOrientation(LinearLayout.VERTICAL);
            col2.addView(nameRow(m));col2.addView(b,new LinearLayout.LayoutParams(-2,-2));
            col2.setGravity(Gravity.END);
            row2.addView(col2,new LinearLayout.LayoutParams(-2,-2));
            View mf=Nv139Peer.chatFace(a,m.from,m.name);
            LinearLayout.LayoutParams mfl=new LinearLayout.LayoutParams(dp(FACE_W),dp(FACE_H));mfl.leftMargin=dp(4);
            row2.addView(mf,mfl);
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); // 248: row selebar list, tidak keluar kiri
            bl.topMargin = dp(3); bl.bottomMargin = dp(3); bl.leftMargin = dp(48);
            list.addView(row2, bl);
        } else {
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            View face;
            if (true) {
                face = Nv139Peer.chatFace(a, m.from, m.name);   // photo / White Holes animation / letter + Ultimate Supporter frame
                final String pid153 = m.from, pn153 = m.name;   // 1.23 r2 acct: tap face -> profile
                face.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv153AcctProf.open(v.getContext(), pid153, pn153); } });
                face.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            } else face = new View(a);
            LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(dp(FACE_W), dp(FACE_H));
            fl.gravity = Gravity.TOP;
            row.addView(face, fl);
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            if (first) col.addView(nameRow(m));
            col.addView(b, new LinearLayout.LayoutParams(-2, -2));
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
            cl.leftMargin = dp(4);
            row.addView(col, cl);
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); // 248
            rl.gravity = Gravity.START;
            rl.topMargin = dp(first ? 8 : 2); rl.bottomMargin = dp(2); rl.rightMargin = dp(40);
            list.addView(row, rl);
        }
        b.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) { menu(m); return true; } });
        lastRenderedMs = Math.max(lastRenderedMs, m.ms);
        rendered++;
    }

    View nameRow(Nv152Gc.Msg m) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(6), 0, 0, dp(2));
        TextView nm = new TextView(a); nm.setText(m.name); nm.setTextSize(12.5f); nm.setTypeface(Typeface.DEFAULT_BOLD); nm.setTextColor(acc);
        nm.setSingleLine(true); nm.setEllipsize(android.text.TextUtils.TruncateAt.END); nm.setMaxWidth(dp(260));
        r.addView(nm);
        return r;
    }

    View bubble(final Nv152Gc.Msg m) {
        int bg = m.mine ? acc : card, col = Nv111.on(bg), col2 = Nv111.onV(bg);
        LinearLayout b = new LinearLayout(a);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setPadding(dp(12), dp(8), dp(12), dp(6));
        // 248: bubble harus muat bersama avatar+margin+padding list (247 hanya hitung 74% layar,
        // total row > layar -> gravity END mendorong bubble keluar kiri, nama+awal baris kepotong)
        int sw = a.getResources().getDisplayMetrics().widthPixels;
        int maxBubble = Math.max(dp(140), Math.min((int) (sw * 0.74f), sw - dp(24 + 48 + FACE_W + 4 + 24 + 8)) - dp(24));
        GradientDrawable g = new Nv225Gd(); g.setColor(bg); g.setCornerRadius(dp(18));
        b.setBackground(g);
        if(m.id!=null&&m.id.equals(Nv152Gc.pinId)){TextView pv=new TextView(a);pv.setText("\uD83D\uDCCC "+t("gc246_pinned"));pv.setTextSize(11f);pv.setTextColor(col2);b.addView(pv);}
        if("img".equals(m.kind)&&m.media!=null&&m.media.length()>0){
            try{byte[] raw=android.util.Base64.decode(m.media,android.util.Base64.DEFAULT);android.graphics.Bitmap bmp=android.graphics.BitmapFactory.decodeByteArray(raw,0,raw.length);
            if(bmp!=null){android.widget.ImageView iv=new android.widget.ImageView(a);iv.setImageBitmap(bmp);iv.setAdjustViewBounds(true);iv.setMaxWidth(dp(240));iv.setMaxHeight(dp(300));b.addView(iv,new LinearLayout.LayoutParams(dp(240),-2));}}catch(Throwable ignored){}
        }
        if("vid".equals(m.kind)){
            TextView vv=new TextView(a);vv.setText("\u25B6 Video");vv.setTextSize(16f);vv.setTypeface(Typeface.DEFAULT_BOLD);vv.setTextColor(col);vv.setPadding(dp(10),dp(14),dp(10),dp(14));
            vv.setOnClickListener(new View.OnClickListener(){public void onClick(View v){playVideo(m);}});b.addView(vv);
        }
        if("song".equals(m.kind)){
            TextView sv=new TextView(a);sv.setText("\uD83C\uDFB5 "+m.text);sv.setTextSize(15f); sv.setMaxWidth(maxBubble);sv.setTypeface(Typeface.DEFAULT_BOLD);sv.setTextColor(col);
            sv.setOnClickListener(new View.OnClickListener(){public void onClick(View v){try{Nv113Chat.play(m.extra);}catch(Throwable ignored){}}});b.addView(sv);
        } else if(!"poll".equals(m.kind)) {
            TextView tx = new TextView(a); tx.setText(m.text); tx.setTextSize(15.5f); tx.setTextColor(col); tx.setMaxWidth(maxBubble); tx.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
            if(m.text!=null&&m.text.length()>0)b.addView(tx);
        }
        if("poll".equals(m.kind)){
            TextView q=new TextView(a);q.setText("\uD83D\uDDF3 "+m.text);q.setTextSize(15.5f); q.setMaxWidth(maxBubble);q.setTypeface(Typeface.DEFAULT_BOLD);q.setTextColor(col);b.addView(q);
            try{org.json.JSONArray opts=new org.json.JSONArray(m.extra==null?"[]":m.extra);
            int[] counts=Nv152Gc.VOTES.get(m.id);int total=0;if(counts!=null)for(int c:counts)total+=c;
            Integer mine=Nv152Gc.MYVOTE.get(m.id);
            for(int i=0;i<opts.length()&&i<5;i++){final int ch=i;int c=counts!=null?counts[i]:0;int pct=total>0?Math.round(c*100f/total):0;
                TextView ov=new TextView(a);ov.setText((mine!=null&&mine==i?"\uD83D\uDD10 ":"")+opts.optString(i)+(mine!=null?"  "+c+" ("+pct+"%)":""));
                ov.setTextSize(14.5f);ov.setTextColor(col);ov.setPadding(dp(12),dp(9),dp(12),dp(9));
                GradientDrawable og=new Nv225Gd();og.setColor(mine!=null&&mine==i?acc:card);og.setCornerRadius(dp(12));ov.setBackground(og);
                if(mine==null)ov.setOnClickListener(new View.OnClickListener(){public void onClick(View v){doVote(m,ch);}});
                LinearLayout.LayoutParams ol=new LinearLayout.LayoutParams(dp(230),-2);ol.topMargin=dp(6);b.addView(ov,ol);}
            }catch(Throwable ignored){}
        }
        java.util.Map<String,Integer> rc=Nv152Gc.REACTS.get(m.id);
        if(rc!=null&&!rc.isEmpty()){StringBuilder sb=new StringBuilder();for(java.util.Map.Entry<String,Integer> e:rc.entrySet()){if(sb.length()>0)sb.append("  ");sb.append(e.getKey()).append(" ").append(e.getValue());}
            TextView rv=new TextView(a);rv.setText(sb.toString());rv.setTextSize(13f);rv.setTextColor(col);rv.setPadding(dp(6),dp(4),dp(6),dp(2));b.addView(rv);}
        TextView tm = new TextView(a);
        tm.setText(DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(m.ms)));
        tm.setTextSize(10.5f); tm.setTextColor(col2); tm.setGravity(Gravity.END);
        b.addView(tm, new LinearLayout.LayoutParams(-1, -2));
        return b;
    }

    // ------------------------------------------------------------------ themed sheet + confirm (no plain white AlertDialog)
    interface Pick { void pick(int which); }

    Dialog sheet(String title, String[] items, final int[] colors, final Pick p) {
        final Dialog s = new Dialog(a);
        s.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(8), dp(14), dp(8), dp(14));
        box.setBackground(Nv110Lib.box(a, card, 24, Nv110Lib.lineC(a)));
        int cfg = Nv111.on(card), cfg2 = Nv111.onV(card);
        if (title != null) {
            TextView h = new TextView(a); h.setText(title); h.setTextSize(13.5f); h.setTextColor(cfg2); h.setPadding(dp(16), 0, dp(16), dp(8));
            h.setMaxLines(4);
            box.addView(h);
        }
        for (int i = 0; i < items.length; i++) {
            final int k = i;
            TextView it = new TextView(a); it.setText(items[i]); it.setTextSize(16f); it.setTextColor(colors != null && colors[i] != 0 ? colors[i] : cfg);
            it.setPadding(dp(16), dp(13), dp(16), dp(13));
            it.setBackground(rip());
            it.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { try { s.dismiss(); } catch (Throwable ignored) {} p.pick(k); } });
            box.addView(it, new LinearLayout.LayoutParams(-1, -2));
        }
        s.setContentView(box);
        try {
            Window w = s.getWindow();
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            w.setLayout(Math.min(a.getResources().getDisplayMetrics().widthPixels - dp(32), dp(420)), ViewGroup.LayoutParams.WRAP_CONTENT);
        } catch (Throwable ignored) {}
        s.show();
        return s;
    }

    android.graphics.drawable.Drawable rip() {
        try {
            android.util.TypedValue tv = new android.util.TypedValue();
            a.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
            return a.getResources().getDrawable(tv.resourceId, a.getTheme());
        } catch (Throwable t) { return null; }
    }

    void confirm(String msg, String yes, final Runnable r) {
        sheet(msg, new String[]{yes, t("gc152_cancel")}, new int[]{0xFFE53935, 0}, new Pick() { public void pick(int w) { if (w == 0) r.run(); } });
    }

    void toast(String s) { if (s != null && s.length() > 0) try { Toast.makeText(a, s, Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {} }

    // ------------------------------------------------------------------ menus
    void headerMenu() {
        int n = Nv152Gc.muted().size();
        sheet(null, Nv152Gc.admin()?new String[]{t("gc152_rules_t"), f("gc152_mutes", n), t("gc246_poll")}:new String[]{t("gc152_rules_t"), f("gc152_mutes", n)}, null, new Pick() { public void pick(int w) {
            if (w == 0) rules(); else if(w==1) mutes(); else pollDialog();
        }});
    }

    void rules() {
        sheet(t("gc152_rules_t") + "\n\n" + t("gc152_rules"), new String[]{t("gc152_ok")}, new int[]{acc}, new Pick() { public void pick(int w) {} });
    }

    void mutes() {
        final List<String[]> l = Nv152Gc.mutedList();
        if (l.isEmpty()) { toast(t("gc152_nomutes")); return; }
        String[] it = new String[l.size()];
        for (int i = 0; i < l.size(); i++) it[i] = l.get(i)[1] + "  \u2022  " + t("gc152_unmute");
        sheet(f("gc152_mutes", l.size()), it, null, new Pick() { public void pick(int w) {
            Nv152Gc.setMuted(l.get(w)[0], null, false);
            renderAll(); toBottom(false);
        }});
    }

    void menu(final Nv152Gc.Msg m) {
        final boolean admin = Nv152Gc.admin();
        final List<String> it = new ArrayList<String>();
        final List<Integer> act = new ArrayList<Integer>();
        List<Integer> col = new ArrayList<Integer>();
        it.add(t("gc152_copy")); act.add(0); col.add(0);
        it.add(t("gc246_react")); act.add(4); col.add(0);
        if(admin){boolean pinned=m.id!=null&&m.id.equals(Nv152Gc.pinId);it.add(t(pinned?"gc246_unpin":"gc246_pin"));act.add(5);col.add(0);}
        if (!m.mine) {
            it.add(t("gc152_report")); act.add(1); col.add(0);
            it.add(f("gc152_mute", m.name == null ? "?" : m.name)); act.add(2); col.add(0);
        }
        if (m.mine || admin) { it.add(t("gc152_del")); act.add(3); col.add(0xFFE53935); }   // own message; THE CREATORS (∞): any
        int[] cols = new int[col.size()]; for (int i = 0; i < cols.length; i++) cols[i] = col.get(i);
        String head = (m.name == null ? "" : m.name) + ": " + (m.text.length() > 80 ? m.text.substring(0, 80) + "\u2026" : m.text);
        sheet(head, it.toArray(new String[0]), cols, new Pick() { public void pick(int w) {
            switch (act.get(w)) {
                case 0: copy(m); break;
                case 1: askReport(m); break;
                case 2: Nv152Gc.setMuted(m.from, m.name, true); toast(f("gc152_muted_ok", m.name)); renderAll(); break;
                case 4: reactMenu(m); break;
                case 5: doPin(m); break;
                case 3: confirm(t("gc152_del_q"), t("gc152_del"), new Runnable() { public void run() { doDelete(m); } }); break;
                default: break;
            }
        }});
    }

    void copy(Nv152Gc.Msg m) {
        try {
            ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("NovarioN", m.text));
            toast(t("gc152_copied"));
        } catch (Throwable ignored) {}
    }

    void askReport(final Nv152Gc.Msg m) {
        if (Nv152Gc.reported().contains(m.id)) { toast(t("gc152_rep_dup")); return; }
        final String[] why = {"bad", "spam", "link", "other"};
        sheet(t("gc152_why_t"), new String[]{t("gc152_why_bad"), t("gc152_why_spam"), t("gc152_why_link"), t("gc152_why_other")}, null, new Pick() {
            public void pick(final int w) {
                Nv152Gc.EX.execute(new Runnable() { public void run() {
                    final int r = Nv152Gc.report(m, why[w]);
                    NvUtil.MAIN.post(new Runnable() { public void run() {
                        toast(r == 0 ? t("gc152_rep_ok") : (r == 1 ? t("gc152_rep_dup") : t("gc152_fail")));
                    }});
                }});
            }
        });
    }

    void doDelete(final Nv152Gc.Msg m) {
        Nv152Gc.EX.execute(new Runnable() { public void run() {
            final boolean ok = Nv152Gc.delete(m);
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (closed) return;
                if (ok) { msgs.remove(m); ids.add(m.id); renderAll(); }   // id stays known: a late poll never brings it back
                else toast(t("gc152_fail"));
            }});
        }});
    }


    void updatePin(){if(pinBanner==null)return;if(Nv152Gc.pinId!=null&&Nv152Gc.pinId.length()>0){pinBanner.setText("\uD83D\uDCCC "+t("gc246_pinned")+": "+Nv152Gc.pinText);pinBanner.setVisibility(View.VISIBLE);}else pinBanner.setVisibility(View.GONE);}
    void scrollToPin(){View v=rowViews.get(Nv152Gc.pinId);if(v==null){toast(t("gc246_pinned"));return;}
        final int y=v.getTop();sv.post(new Runnable(){public void run(){sv.smoothScrollTo(0,Math.max(0,y-dp(60)));}});}
    void doPin(final Nv152Gc.Msg m){final boolean on=!(m.id!=null&&m.id.equals(Nv152Gc.pinId));
        Nv152Gc.EX.execute(new Runnable(){public void run(){final boolean ok=Nv152Gc.pin(m,on);NvUtil.MAIN.post(new Runnable(){public void run(){if(!ok)toast(t("gc152_fail"));updatePin();renderAll();}});}});}
    void reactMenu(final Nv152Gc.Msg m){final String[] em={"\u2764\uFE0F","\uD83D\uDE02","\uD83D\uDE2E","\uD83D\uDE22","\uD83D\uDC4D","\uD83D\uDD25"};
        sheet(t("gc246_react"),em,null,new Pick(){public void pick(final int w){Nv152Gc.EX.execute(new Runnable(){public void run(){Nv152Gc.react(m,em[w]);Nv152Gc.fetchExtras();NvUtil.MAIN.post(new Runnable(){public void run(){renderAll();}});}});}});}
    void doVote(final Nv152Gc.Msg m,final int ch){Nv152Gc.EX.execute(new Runnable(){public void run(){final boolean ok=Nv152Gc.vote(m,ch);Nv152Gc.fetchExtras();NvUtil.MAIN.post(new Runnable(){public void run(){if(!ok)toast(t("gc152_fail"));renderAll();}});}});}
    void attachMenu(){sheet(t("gc246_attach"),new String[]{t("gc246_photo"),t("gc246_video"),t("gc246_song")},null,new Pick(){public void pick(int w){
        if(w==0)Nv246GcPick.pick(a,"image/*",new Nv246GcPick.Cb(){public void on(final android.net.Uri u,String mime){sendPicked(u,false);}});
        else if(w==1)Nv246GcPick.pick(a,"video/*",new Nv246GcPick.Cb(){public void on(final android.net.Uri u,String mime){sendPicked(u,true);}});
        else sendSong();
    }});}
    void sendPicked(final android.net.Uri uri,final boolean video){
        final String cap=input.getText().toString().trim();
        if(cap.length()>0&&Nv152Gc.precheck(cap)!=null){toast(Nv152Gc.precheck(cap));return;}
        input.setText("");toast(t("gc152_load"));
        Nv152Gc.EX.execute(new Runnable(){public void run(){
            String err=null;Nv152Gc.Sent r=null;
            try{
                if(video){String mime=a.getContentResolver().getType(uri);if(mime==null)mime="video/mp4";
                    java.io.InputStream in=a.getContentResolver().openInputStream(uri);byte[] data=in==null?null:Nv178Chat.readAll(in,600000);if(in!=null)in.close();
                    if(data==null||data.length==0)err=t("gc246_big");
                    else r=Nv152Gc.sendKind("vid",cap.length()>0?cap:"Video","",android.util.Base64.encodeToString(data,android.util.Base64.NO_WRAP),mime);
                }else{int[] wh=new int[2];byte[] jpg=Nv178Chat.compressPhoto(a,uri,wh);
                    if(jpg==null)err=t("gc152_fail");
                    else r=Nv152Gc.sendKind("img",cap,"",android.util.Base64.encodeToString(jpg,android.util.Base64.NO_WRAP),"image/jpeg");
                }
            }catch(Throwable t){err=t("gc152_fail");}
            final String fe=err;final Nv152Gc.Sent fr=r;
            NvUtil.MAIN.post(new Runnable(){public void run(){if(fe!=null)toast(fe);else if(fr!=null&&fr.err!=null)toast(fr.err);else{NvUtil.MAIN.removeCallbacks(poll);NvUtil.MAIN.postDelayed(poll,600);}}});
        }});
    }
    void sendSong(){
        String[] cur=null;try{cur=NvFb.currentSong();}catch(Throwable ignored){}
        if(cur==null||cur[0]==null){toast(t("gc246_nosong"));return;}
        final String json=Nv113Chat.songJson(cur[0],cur[1],cur[2],null);
        final String label=(cur[1]==null?"":cur[1])+(cur[2]==null||cur[2].length()==0?"":" - "+cur[2]);
        Nv152Gc.EX.execute(new Runnable(){public void run(){final Nv152Gc.Sent r=Nv152Gc.sendKind("song",label.length()>300?label.substring(0,300):label,json,"","");
            NvUtil.MAIN.post(new Runnable(){public void run(){if(r.err!=null)toast(r.err);else{NvUtil.MAIN.removeCallbacks(poll);NvUtil.MAIN.postDelayed(poll,600);}}});}});
    }
    void playVideo(Nv152Gc.Msg m){
        try{byte[] raw=android.util.Base64.decode(m.media,android.util.Base64.DEFAULT);
        java.io.File f=new java.io.File(a.getCacheDir(),"gc246_"+m.id+".mp4");java.io.FileOutputStream o=new java.io.FileOutputStream(f);o.write(raw);o.close();
        Dialog vd=new Dialog(a,android.R.style.Theme_Material_NoActionBar);android.widget.VideoView vv=new android.widget.VideoView(a);
        vv.setVideoPath(f.getAbsolutePath());vv.setMediaController(new android.widget.MediaController(a));vd.setContentView(vv);vd.show();vv.start();
        }catch(Throwable t){toast(t("gc152_fail"));}
    }
    void pollDialog(){
        if(!Nv152Gc.admin())return;
        LinearLayout col=new LinearLayout(a);col.setOrientation(LinearLayout.VERTICAL);col.setPadding(dp(16),dp(10),dp(16),dp(10));
        final EditText q=new EditText(a);q.setHint("Pertanyaan voting");col.addView(q);
        final EditText[] ops=new EditText[5];
        for(int i=0;i<5;i++){ops[i]=new EditText(a);ops[i].setHint("Pilihan "+(i+1)+(i<2?"":" (opsional)"));col.addView(ops[i]);}
        TextView go=new TextView(a);go.setText(t("gc246_poll"));go.setTextSize(16f);go.setTypeface(Typeface.DEFAULT_BOLD);go.setTextColor(acc);go.setGravity(Gravity.CENTER);go.setPadding(dp(10),dp(14),dp(10),dp(10));col.addView(go);
        final Dialog pd=new Dialog(a);pd.requestWindowFeature(Window.FEATURE_NO_TITLE);col.setBackground(Nv110Lib.box(a,card,24,Nv110Lib.lineC(a)));pd.setContentView(col);
        try{pd.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));pd.getWindow().setLayout(Math.min(a.getResources().getDisplayMetrics().widthPixels-dp(32),dp(440)),ViewGroup.LayoutParams.WRAP_CONTENT);}catch(Throwable ignored){}
        go.setOnClickListener(new View.OnClickListener(){public void onClick(View v){
            final String question=q.getText().toString().trim();org.json.JSONArray arr=new org.json.JSONArray();
            for(EditText e:ops){String s=e.getText().toString().trim();if(s.length()>0)arr.put(s.length()>80?s.substring(0,80):s);}
            if(question.length()==0||arr.length()<2){toast("Isi pertanyaan + minimal 2 pilihan");return;}
            String why=Nv152Gc.precheck(question);if(why!=null){toast(why);return;}
            pd.dismiss();final String extra=arr.toString();
            Nv152Gc.EX.execute(new Runnable(){public void run(){final Nv152Gc.Sent r=Nv152Gc.sendKind("poll",question,extra,"","");
                NvUtil.MAIN.post(new Runnable(){public void run(){if(r.err!=null)toast(r.err);else{NvUtil.MAIN.removeCallbacks(poll);NvUtil.MAIN.postDelayed(poll,600);}}});}});
        }});
        pd.show();
    }
    // ------------------------------------------------------------------ send
    void sendText() {
        if (sending) return;
        final String s = input.getText().toString().trim();
        String why = Nv152Gc.precheck(s);
        if (why != null) { toast(why); return; }
        sending = true;
        input.setText("");
        Nv152Gc.EX.execute(new Runnable() { public void run() {
            final Nv152Gc.Sent r = Nv152Gc.send(s);
            NvUtil.MAIN.post(new Runnable() { public void run() {
                sending = false;
                if (closed) return;
                if (r.err != null) {
                    toast(r.err);
                    if (input.getText().length() == 0) { input.setText(s); input.setSelection(s.length()); }
                    return;
                }
                if (r.msg != null && ids.add(r.msg.id)) {
                    msgs.add(r.msg);
                    Nv152Gc.saveLast(r.msg);
                    if (r.msg.ms < lastRenderedMs) { sortMsgs(); renderAll(); } else addRow(r.msg);
                    renderStatus();
                    toBottom(true);
                }
                lastNew = System.currentTimeMillis();
                NvUtil.MAIN.removeCallbacks(poll); NvUtil.MAIN.postDelayed(poll, 600);
            }});
        }});
    }
}
