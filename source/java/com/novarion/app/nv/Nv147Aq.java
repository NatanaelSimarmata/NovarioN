package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.10 vc47 task 5 (worker aq): "Kualitas audio" section in the "Volume Suara & Equalizer" screen (NvSound, tab Volume).
 *
 * vc46 put the rows into Pengaturan › Suara by replacing Metrolist's "Kualitas audio" row — but that row is removed earlier by the
 * original NovarioN Nv102.BANNED filter (and Nv103.forceHigh locks audioQuality=HIGH), so the replacement never found its anchor
 * and nothing appeared anywhere. Now the section is built with plain Views inside NvSound's own Volume tab:
 *
 *   Kualitas audio
 *   [wifi]   Saat Wi-Fi          [DIPAKAI] High ›    -> vc46 3-tier page (Nv146Aq.open)
 *   [signal] Saat data seluler   [DIPAKAI] Medium ›  -> vc46 3-tier page
 *   [waves]  Suara Spasial       (switch, default off)
 *
 * Hook (patch147_aq.py, NvSound.show): View vol = Nv147Aq.vol(activity, NvSound.volPage(activity)).
 * Placement: after the Volume note (anchor); anchor missing -> top of the tab; unexpected page shape -> page wrapped, section on top.
 * Values / prefs / format hook / spatial DSP = Nv146Aq unchanged. Colours = NvSound's palette (navy, ice, cyan).
 */
public final class Nv147Aq {
    private Nv147Aq() {}

    static final String TAG = "Nv147Aq";

    // NvSound palette (compile-time copies of NvSound.TXT / MUTED / ICE / CYAN)
    static final int TXT = 0xFFEAF6FF, MUTED = 0xFF9DC2E8, ICE = 0xFF7FE3FF, CYAN = 0xFF5FD4FF, NAVY = 0xFF0A1F4D;

    static { Nv105T.p("aq149_fmt", "Local format: ", "Format lokal: ", "Format local : ", "Helyi formátum : ", "ローカル形式：", "本機格式："); }   // 1.12 vc49
    static String t(String k) { return Nv146Aq.t(k); }   // aq146_* keys (Nv146Aq is in Nv105T.TEXT_CLASSES)

    static int dp(Context c, float v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()); }

    /** last placement, for logs / QA */
    static volatile String lastPlacement = "";

    /** patch147_aq.py: called in NvSound.show with the Volume tab page. Never throws; returns the page (or a wrapper). */
    public static View vol(Activity a, View page) {
        if (a == null || page == null) return page;
        try {
            LinearLayout col = null;
            if (page instanceof ScrollView && ((ScrollView) page).getChildCount() > 0 && ((ScrollView) page).getChildAt(0) instanceof LinearLayout) {
                col = (LinearLayout) ((ScrollView) page).getChildAt(0);
                if (col.getOrientation() != LinearLayout.VERTICAL) col = null;
            }
            List<String> labels = new ArrayList<String>();
            if (col != null) for (int i = 0; i < col.getChildCount(); i++) {
                View v = col.getChildAt(i);
                if (Nv147AqPure.TAG_SECTION.equals(v.getTag())) labels.add(Nv147AqPure.TAG_SECTION);
                else if (v instanceof TextView) labels.add(String.valueOf(((TextView) v).getText()));
                else labels.add(v.getClass().getName());
            }
            String anchor = null;
            try { anchor = NvText.t("snd_note"); } catch (Throwable ignored) {}
            int at = Nv147AqPure.insertIndex(col != null, labels, anchor);
            lastPlacement = Nv147AqPure.describe(at, labels.size());
            Log.i(TAG, "Kualitas audio section: " + lastPlacement);
            if (at == Nv147AqPure.SKIP) return page;
            View sec = section(a);
            if (at == Nv147AqPure.WRAP) {
                ScrollView sv = new ScrollView(a);
                LinearLayout w = new LinearLayout(a);
                w.setOrientation(LinearLayout.VERTICAL);
                sv.addView(w);
                w.addView(sec, new LinearLayout.LayoutParams(-1, -2));
                ViewGroup.LayoutParams old = page.getLayoutParams();
                if (page.getParent() instanceof ViewGroup) ((ViewGroup) page.getParent()).removeView(page);
                w.addView(page, new LinearLayout.LayoutParams(-1, old != null && old.height > 0 ? old.height : dp(a, 520)));
                return sv;
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(a, at == 0 ? 8 : 6);
            lp.bottomMargin = dp(a, at == 0 ? 10 : 24);
            col.addView(sec, Math.min(at, col.getChildCount()), lp);
            return page;
        } catch (Throwable t) {
            Log.w(TAG, "vol", t);
            return page;
        }
    }

    // ================================================================== section
    static final int K_WIFI = Nv146Aq.K_WIFI_ROW, K_CELL = Nv146Aq.K_CELL_ROW, K_SP = Nv146Aq.K_SP_ROW;
    static final int K_BP = 48;   // 1.11 vc48 task 9: Bit-perfect USB DAC
    static final int K_ADV = 49;  // 1.22: Audio Lanjutan (moved here from Pengaturan Suara, Nova 08:48)

    /** Root of the section: refreshes on attach / when the tier page closes (focus back) / on network change. */
    static final class Sec extends LinearLayout {
        final List<Row> rows = new ArrayList<Row>();
        ConnectivityManager.NetworkCallback cb;
        Sec(Context c) { super(c); }
        void refresh() { for (Row r : rows) try { r.refresh(); } catch (Throwable ignored) {} }
        @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) refresh(); }
        final Runnable live = new Runnable() { public void run() { Sec.this.post(new Runnable() { public void run() { refresh(); } }); } };
        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            refresh();
            try { Nv152Aq.addListener(live); } catch (Throwable ignored) {}     // 1.23: source change -> refresh (Audio 3D bit-exact paused state)
            try { Nv152A3d.addListener(live); } catch (Throwable ignored) {}    // 1.23: Dol by Amura › Audio 3D state
            if (cb != null) return;
            try {
                ConnectivityManager cm = (ConnectivityManager) getContext().getSystemService(Context.CONNECTIVITY_SERVICE);
                cb = new ConnectivityManager.NetworkCallback() {
                    @Override public void onCapabilitiesChanged(Network n, NetworkCapabilities nc) { post(); }
                    @Override public void onLost(Network n) { post(); }
                    @Override public void onAvailable(Network n) { post(); }
                    void post() { Sec.this.post(new Runnable() { public void run() { refresh(); } }); }
                };
                cm.registerDefaultNetworkCallback(cb);
            } catch (Throwable t) { cb = null; }
        }
        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            try { Nv152Aq.removeListener(live); } catch (Throwable ignored) {}
            try { Nv152A3d.removeListener(live); } catch (Throwable ignored) {}
            if (cb != null) {
                try { ((ConnectivityManager) getContext().getSystemService(Context.CONNECTIVITY_SERVICE)).unregisterNetworkCallback(cb); } catch (Throwable ignored) {}
                cb = null;
            }
        }
    }

    static final class Row {
        int kind;
        TextView sub, badge, value, note, fmt;   // fmt: 1.12 vc49 last FFmpeg (local DSD/ALAC…) format
        View mode;   // 1.22 vc22: mode line Android 14 / Driver NovarioN (Nv151Usb.modeRow)
        Sw sw;
        void refresh() {
            Context c = sub.getContext();
            if (kind == K_SP) {   // 1.23 vc23 C15: Dol by Amura › Audio 3D (state from worker a3d; paused while Lossless bit-exact)
                String st;
                try { Nv152A3d.setBitExact(Nv152Aq.bitExactNow()); st = Nv152A3d.summary(); } catch (Throwable t) { st = ""; }
                sub.setText(st);
                boolean on = false;
                try { on = Nv152A3d.on(); } catch (Throwable ignored) {}
                if (value != null) value.setTextColor(on ? ICE : TXT);
                return;
            }
            if (kind == K_BP) {   // 1.11 vc48
                boolean on = Nv148Bp.on();
                sub.setText(Nv148Bp.state());
                if (sw != null) sw.set(on);
                View rowV = (View) sub.getParent().getParent();
                rowV.setAlpha(on || Nv148Bp.canEnable() ? 1f : 0.5f);   // 1.22: Driver NovarioN also works below Android 14
                if (note != null) note.setVisibility(on ? View.VISIBLE : View.GONE);
                if (mode != null) {
                    mode.setVisibility(on ? View.VISIBLE : View.GONE);
                    try { Object pr = mode.getTag(); if (pr instanceof Runnable) ((Runnable) pr).run(); } catch (Throwable ignored) {}
                }
                if (fmt != null) {   // 1.12 vc49 (ff): format of the last local file decoded by FFmpeg
                    String lb = null; try { lb = Nv149Ff.lastLabel(); } catch (Throwable ignored) {}
                    if (lb != null && lb.length() > 0) { fmt.setText(NvText.t("aq149_fmt") + lb); fmt.setVisibility(View.VISIBLE); }
                    else fmt.setVisibility(View.GONE);
                }
                return;
            }
            if (kind == K_ADV) {   // 1.22 Audio Lanjutan status line
                try { sub.setText(Nv242Audio.outputName(Nv242Audio.outputChoice()) + " · " + Nv242Audio.outputStatus()); }
                catch (Throwable t) { sub.setText(""); }
                return;
            }
            boolean cell = kind == K_CELL;
            int tier = Nv146Aq.tier(cell);
            sub.setText(Nv146Aq.shortDesc(tier));
            if (value != null) value.setText(Nv146Aq.name(tier));
            if (badge != null) badge.setVisibility(Nv146Aq.onCell(c) == cell ? View.VISIBLE : View.GONE);
        }
    }

    static TextView text(Context c, String s, float sp, int col, boolean bold) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(col);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    static View section(final Activity a) {
        final Sec sec = new Sec(a);
        sec.setTag(Nv147AqPure.TAG_SECTION);
        sec.setOrientation(LinearLayout.VERTICAL);

        // header "Kualitas audio" (aq146_sec: 6 languages, EN "Audio quality") — NvSound header look: ice, glow, letter spacing
        TextView h = text(a, t("aq146_sec"), 15f, ICE, true);
        h.setLetterSpacing(0.04f);
        h.setShadowLayer(dp(a, 6), 0, 0, 0x997FE3FF);
        h.setPadding(dp(a, 4), 0, dp(a, 4), dp(a, 8));
        sec.addView(h, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF15306A, 0xFF0F2556});
        bg.setCornerRadius(dp(a, 16));
        bg.setStroke(Math.max(1, dp(a, 1)), 0x4080B8FF);
        card.setBackground(bg);
        card.setClipToOutline(true);
        sec.addView(card, new LinearLayout.LayoutParams(-1, -2));

        try { Nv152Aq.badgeKind(); Nv152A3d.on(); } catch (Throwable ignored) {}   // loads aq152_* / a3d152_* strings first
        int[] kinds = {K_WIFI, K_CELL, K_SP, K_ADV};   // 1.23: Bit-perfect USB DAC section removed (Nova 10:11, double with Audio Lanjutan); Audio Lanjutan is the only bit-perfect place
        for (int i = 0; i < kinds.length; i++) {
            if (i > 0) {
                View div = new View(a);
                div.setBackgroundColor(0x3378AAE6);
                LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 0.7f)));
                dl.leftMargin = dp(a, 62);
                card.addView(div, dl);
            }
            Row r = new Row();
            r.kind = kinds[i];
            sec.rows.add(r);
            card.addView(row(a, r, sec), new LinearLayout.LayoutParams(-1, -2));
        }
        sec.refresh();
        return sec;
    }

    static View row(final Activity a, final Row r, final Sec sec) {
        LinearLayout v = new LinearLayout(a);
        v.setOrientation(LinearLayout.HORIZONTAL);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
        v.setMinimumHeight(dp(a, 64));
        try {
            v.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x335FD4FF), null, new ColorDrawable(0xFFFFFFFF)));
        } catch (Throwable ignored) {}
        v.setClickable(true);

        ImageView ic = new ImageView(a);
        try {
            Bitmap b = Nv146Aq.iconBitmap(r.kind == K_BP || r.kind == K_ADV ? K_SP : r.kind, 72);   // K_SP: 3D orbit
            ic.setImageBitmap(b);
            ic.setColorFilter(ICE);
        } catch (Throwable ignored) {}
        int p = dp(a, 7);
        ic.setPadding(p, p, p, p);
        GradientDrawable ib = new Nv225Gd();
        ib.setColor(0x2E5FD4FF);
        ib.setCornerRadius(dp(a, 12));
        ic.setBackground(ib);
        v.addView(ic, new LinearLayout.LayoutParams(dp(a, 36), dp(a, 36)));

        LinearLayout tx = new LinearLayout(a);
        tx.setOrientation(LinearLayout.VERTICAL);
        String title = r.kind == K_ADV ? Nv242Audio.t("au242_title") : r.kind == K_BP ? Nv148Bp.t("bp148_title") : r.kind == K_SP ? a3dName()
                : t(r.kind == K_WIFI ? "aq146_wifi" : "aq146_cell");
        TextView tt = text(a, title, 15.5f, TXT, true);
        tt.setSingleLine(true);
        tt.setEllipsize(TextUtils.TruncateAt.END);
        tx.addView(tt);
        r.sub = text(a, "", 12.5f, MUTED, false);
        r.sub.setMaxLines(2);
        r.sub.setEllipsize(TextUtils.TruncateAt.END);
        tx.addView(r.sub);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
        tl.leftMargin = dp(a, 12);
        tl.rightMargin = dp(a, 8);
        v.addView(tx, tl);

        if (r.kind == K_ADV) {   // 1.22: opens the Audio Lanjutan sheet
            Nv146Aq.Chev ch = new Nv146Aq.Chev(a, MUTED);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(dp(a, 18), dp(a, 18));
            cl.leftMargin = dp(a, 4);
            v.addView(ch, cl);
            v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                try { Nv242Audio.openSheet(a); } catch (Throwable t) { Log.w(TAG, "adv sheet", t); }
                sec.refresh();
            } });
            return v;
        } else if (r.kind == K_BP) {   // 1.11 vc48 task 9: switch; unavailable -> reason toast, stays off
            r.sw = new Sw(a);
            v.addView(r.sw, new LinearLayout.LayoutParams(dp(a, 46), dp(a, 28)));
            v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                try {
                    boolean on = Nv148Bp.on();
                    int why = Nv148Bp.reason();
                    boolean dac = !on && Nv151Usb.dacPresent();   // 1.22: Driver NovarioN needs only an attached USB DAC
                    if (!on && why != Nv148BpPure.OK && !dac) { android.widget.Toast.makeText(a, Nv148Bp.why(why), android.widget.Toast.LENGTH_SHORT).show(); return; }
                    if (!on && why != Nv148BpPure.OK && Nv151Usb.mode() != 1) Nv172BitPerfectPipeline.setMode(Nv172BitPerfectPure.MODE_AUTO);   // 1.23 r20: Android 14 path unavailable -> Auto (driver first)
                    Nv148Bp.set(!on);
                    if (!on && Nv151Usb.mode() == 1) Nv151Usb.onEnabled();   // USB permission dialog now
                } catch (Throwable t) { Log.w(TAG, "bp", t); }
                sec.refresh();
            } });
            LinearLayout wrap = new LinearLayout(a);
            wrap.setOrientation(LinearLayout.VERTICAL);
            wrap.addView(v, new LinearLayout.LayoutParams(-1, -2));
            r.note = text(a, Nv148Bp.t("bp148_note"), 11.5f, MUTED, false);
            r.note.setPadding(dp(a, 62), 0, dp(a, 14), dp(a, 12));
            wrap.addView(r.note, new LinearLayout.LayoutParams(-1, -2));
            try {   // 1.22 vc22: mode line (Android 14 / Driver NovarioN) inside the same row block — no second row
                r.mode = Nv151Usb.modeRow(a, new Runnable() { public void run() { sec.refresh(); } });
                wrap.addView(r.mode, new LinearLayout.LayoutParams(-1, -2));
            } catch (Throwable t) { Log.w(TAG, "usb151 mode", t); r.mode = null; }
            r.fmt = text(a, "", 11.5f, MUTED, false);   // 1.12 vc49
            r.fmt.setPadding(dp(a, 62), 0, dp(a, 14), dp(a, 12));
            r.fmt.setVisibility(View.GONE);
            wrap.addView(r.fmt, new LinearLayout.LayoutParams(-1, -2));
            return wrap;
        } else if (r.kind == K_SP) {
            // 1.23 vc23 C15: name "Dol by Amura" + ONE button "Audio 3D" (no switch here, no second menu) -> a3d's sheet
            // (on/off + engine Resonance / OpenAL Soft live in that sheet only).
            r.value = text(a, a3dTitle(), 13.5f, TXT, true);
            r.value.setPadding(dp(a, 12), dp(a, 6), dp(a, 10), dp(a, 6));
            GradientDrawable pb = new Nv225Gd();
            pb.setColor(0x2E5FD4FF);
            pb.setStroke(Math.max(1, dp(a, 1)), 0x667FE3FF);
            pb.setCornerRadius(dp(a, 14));
            r.value.setBackground(pb);
            v.addView(r.value, new LinearLayout.LayoutParams(-2, -2));
            Nv146Aq.Chev ch = new Nv146Aq.Chev(a, MUTED);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(dp(a, 18), dp(a, 18));
            cl.leftMargin = dp(a, 4);
            v.addView(ch, cl);
            View.OnClickListener open = new View.OnClickListener() { public void onClick(View x) {
                try { Nv152A3d.openSheet(a); } catch (Throwable t) { Log.w(TAG, "a3d sheet", t); }
                sec.refresh();
            } };
            v.setOnClickListener(open);
            r.value.setOnClickListener(open);
        } else {
            r.badge = text(a, t("aq146_inuse"), 10f, NAVY, true);
            r.badge.setLetterSpacing(0.06f);
            r.badge.setPadding(dp(a, 7), dp(a, 2), dp(a, 7), dp(a, 2));
            GradientDrawable bb = new Nv225Gd();
            bb.setColor(CYAN);
            bb.setCornerRadius(dp(a, 7));
            r.badge.setBackground(bb);
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2);
            bl.rightMargin = dp(a, 8);
            v.addView(r.badge, bl);
            r.value = text(a, "", 15f, TXT, false);
            v.addView(r.value);
            Nv146Aq.Chev ch = new Nv146Aq.Chev(a, MUTED);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(dp(a, 18), dp(a, 18));
            cl.leftMargin = dp(a, 4);
            v.addView(ch, cl);
            final boolean cell = r.kind == K_CELL;
            v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                try { Nv146Aq.open(a, cell); } catch (Throwable t) { Log.w(TAG, "open", t); }
            } });
        }
        return v;
    }

    /** a3d's strings (registered in Nv152A3d's static block; touching the class first loads them). Never translated name. */
    static String a3dName() {
        try { Nv152A3d.on(); String s = Nv105T.t("a3d152_name"); if (s != null && s.length() > 0 && !"a3d152_name".equals(s)) return s; } catch (Throwable ignored) {}
        return "Dol by Amura";   // product name, identical in every language
    }

    static String a3dTitle() {
        try { Nv152A3d.on(); String s = Nv105T.t("a3d152_title"); if (s != null && s.length() > 0 && !"a3d152_title".equals(s)) return s; } catch (Throwable ignored) {}
        return Nv105T.t("aq152_a3d");
    }

    static { Nv105T.p("aq152_a3d", "Audio 3D", "Audio 3D", "Audio 3D", "3D hang", "3Dオーディオ", "3D 音訊"); }

    /** Pill switch in NvSound colours (cyan when on). */
    static final class Sw extends View {
        boolean on;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rc = new RectF();
        Sw(Context c) { super(c); }
        void set(boolean v) { on = v; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), pad = h * 0.08f;
            rc.set(pad, pad, w - pad, h - pad);
            p.setStyle(Paint.Style.FILL);
            p.setColor(on ? CYAN : 0x5578AAE6);
            c.drawRoundRect(rc, rc.height() / 2, rc.height() / 2, p);
            float kr = rc.height() / 2 - h * 0.09f;
            float cx = on ? rc.right - rc.height() / 2 : rc.left + rc.height() / 2;
            p.setColor(on ? 0xFFFFFFFF : 0xFFCFE3F7);
            p.setShadowLayer(h * 0.06f, 0, h * 0.02f, 0x40000000);
            c.drawCircle(cx, h / 2, kr, p);
            p.clearShadowLayer();
        }
    }
}
