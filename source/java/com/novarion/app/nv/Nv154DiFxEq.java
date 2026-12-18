package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;
import java.util.Locale;

/**
 * NovarioN 1.23 r3 item 7 (worker dif) — the FULL NovarioN equalizer page (the one "Buka equalizer" opens in the app,
 * NvSound.show: "← NovarioN Sound" header, tabs Equalizer | Volume suara) rebuilt view-for-view INSIDE the Dynamic
 * Island panel, because NvSound.show/eqPage/volPage need an Activity + Dialog (app window).
 *
 * Same views (NvSound$Band / $Knob / $Led / $Slider), same sizes / colours / texts and the SAME callbacks and state as
 * NvSound's own page (smali eqPage + lambda$eqPage$10..17, volPage + lambda$volPage$6..9): no own storage, changes are
 * applied with NvSound.saveCustom / saveEq / pushEq / setFx / set exactly like the app, so they are audible live and the
 * app page shows the same values. Two overlay-only differences (the island window has no Activity, so no AlertDialog):
 *  - the preset picker opens as an inline list under the preset button instead of a dialog;
 *  - the first "Max" tap shows the warning as an inline card (same texts set152_warn_*) instead of a dialog.
 * The Volume tab's "Kualitas audio" section (Nv147Aq.vol, app-only dialogs) is not part of the overlay page.
 */
final class Nv154DiFxEq {
    private Nv154DiFxEq() {}
    static final String TAG = "Nv154DiFxEq";

    // NvSound palette (smali constants)
    static final int BG = 0xFF0A1F4D, TXT = 0xFFEAF6FF, ICE = 0xFF7FE3FF, MUTED = 0xFF9DC2E8, DARK = 0xFF06224D,
            LINE = 0xFF3D7FD0, GLOW = 0x995FD4FF, GLOW2 = 0x885FD4FF;
    static final int[][] VOL_PRESETS = {{0, 0}, {30, 0}, {60, 0}, {100, 0}, {100, 25}, {100, 50}, {100, 75}, {100, 100}};
    static final String[] F5_LABELS = {"60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz"};

    static int dp(Context c, float v) { return (int) NvSound.dp(c, v); }

    /** The page; back = ← tap. Values are re-read by the returned page's sync runnables (added to sync). */
    static View page(final Context c, final Runnable back, final List<Runnable> sync) {
        try { NvSound.load(); } catch (Throwable ignored) {}
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new Nv225Gd();
        bg.setColor(BG);
        bg.setCornerRadius(dp(c, 28));
        bg.setStroke(Math.max(1, dp(c, 1)), 0x4080B8FF);
        root.setBackground(bg);
        root.setClipToOutline(true);
        root.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 8));

        LinearLayout head = new LinearLayout(c);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView arrow = NvSound.text(c, "\u2190", 24f, TXT, true);
        arrow.setPadding(0, 0, dp(c, 14), 0);
        arrow.setContentDescription(NvText.t("snd_title"));
        arrow.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (back != null) back.run(); } });
        head.addView(arrow);
        head.addView(NvSound.text(c, NvText.t("snd_title"), 20f, TXT, true));
        root.addView(head);

        LinearLayout tabs = new LinearLayout(c);
        tabs.setPadding(0, dp(c, 10), 0, dp(c, 8));
        final TextView tEq = NvSound.tab(c, NvText.t("snd_tab_eq")), tVol = NvSound.tab(c, NvText.t("snd_tab_vol"));
        tabs.addView(tEq, new LinearLayout.LayoutParams(0, dp(c, 44), 1f));
        tabs.addView(tVol, new LinearLayout.LayoutParams(0, dp(c, 44), 1f));
        root.addView(tabs);
        FrameLayout content = new FrameLayout(c);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1f));
        final View eq = eqPage(c, sync), vol = volPage(c, sync);
        content.addView(eq);
        content.addView(vol);
        final Runnable[] sel = new Runnable[2];
        sel[0] = new Runnable() { public void run() { NvSound.select(tEq, true); NvSound.select(tVol, false); eq.setVisibility(View.VISIBLE); vol.setVisibility(View.GONE); } };
        sel[1] = new Runnable() { public void run() { NvSound.select(tEq, false); NvSound.select(tVol, true); eq.setVisibility(View.GONE); vol.setVisibility(View.VISIBLE); } };
        tEq.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { sel[0].run(); } });
        tVol.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { sel[1].run(); } });
        sel[0].run();   // NvSound.show starts on the Equalizer tab
        return root;
    }

    static TextView glowLabel(Context c, float sp) {
        TextView t = NvSound.text(c, "", sp, ICE, true);
        t.setGravity(Gravity.CENTER);
        t.setLetterSpacing(0.1f);
        t.setShadowLayer(dp(c, 6), 0, 0, GLOW);
        return t;
    }

    // ================================================================== Equalizer tab (= NvSound.eqPage)
    static View eqPage(final Context c, List<Runnable> sync) {
        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        sv.addView(col);

        // row 1: EQ on/off pill + preset button
        LinearLayout r1 = new LinearLayout(c);
        r1.setGravity(Gravity.CENTER_VERTICAL);
        final TextView onb = NvSound.text(c, "EQ", 14f, DARK, true);
        onb.setGravity(Gravity.CENTER);
        onb.setPadding(dp(c, 18), 0, dp(c, 18), 0);
        r1.addView(onb, new LinearLayout.LayoutParams(-2, dp(c, 36)));
        final TextView pre = NvSound.text(c, "", 14f, TXT, true);
        pre.setGravity(Gravity.CENTER_VERTICAL);
        pre.setPadding(dp(c, 16), 0, dp(c, 14), 0);
        GradientDrawable pg = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF16336A, 0xFF0C2250});
        pg.setCornerRadius(dp(c, 18));
        pg.setStroke(Math.max(1, dp(c, 1)), LINE);
        pre.setBackground(pg);
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(0, dp(c, 36), 1f);
        pl.leftMargin = dp(c, 12);
        r1.addView(pre, pl);
        col.addView(r1, NvSound.lp(c, 8));

        // inline preset list (the app's single-choice dialog; no dialog in the overlay window)
        final LinearLayout list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable lg = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF16336A, 0xFF0C2250});
        lg.setCornerRadius(dp(c, 16));
        lg.setStroke(Math.max(1, dp(c, 1)), LINE);
        list.setBackground(lg);
        list.setPadding(dp(c, 6), dp(c, 6), dp(c, 6), dp(c, 6));
        list.setVisibility(View.GONE);
        col.addView(list, NvSound.lp(c, 8));
        final TextView[] items = new TextView[NvSound.PRESET_KEYS.length];

        // row 2: LED | 5 bands | LED
        LinearLayout r2 = new LinearLayout(c);
        r2.setGravity(Gravity.CENTER);
        NvSound.Led l1 = new NvSound.Led(c, true), l2 = new NvSound.Led(c, true);
        int h = dp(c, 190);
        r2.addView(l1, new LinearLayout.LayoutParams(dp(c, 22), h));
        LinearLayout bandRow = new LinearLayout(c);
        final NvSound.Band[] bands = new NvSound.Band[5];
        for (int i = 0; i < 5; i++) {
            LinearLayout bc = new LinearLayout(c);
            bc.setOrientation(LinearLayout.VERTICAL);
            bc.setGravity(Gravity.CENTER_HORIZONTAL);
            bands[i] = new NvSound.Band(c);
            bc.addView(bands[i], new LinearLayout.LayoutParams(-1, h - dp(c, 22)));
            TextView f = NvSound.text(c, F5_LABELS[i], 11f, MUTED, false);
            f.setGravity(Gravity.CENTER);
            bc.addView(f, new LinearLayout.LayoutParams(-1, dp(c, 22)));
            bandRow.addView(bc, new LinearLayout.LayoutParams(0, h, 1f));
        }
        r2.addView(bandRow, new LinearLayout.LayoutParams(0, h, 1f));
        r2.addView(l2, new LinearLayout.LayoutParams(dp(c, 22), h));
        col.addView(r2, NvSound.lp(c, 16));

        // row 3: Bass Boost + Virtualizer knobs
        LinearLayout r3 = new LinearLayout(c);
        r3.setGravity(Gravity.CENTER);
        final NvSound.Knob kb = new NvSound.Knob(c, 210f, 300f, true), kv = new NvSound.Knob(c, 210f, 300f, true);
        final TextView lb = glowLabel(c, 12f), lv = glowLabel(c, 12f);
        for (int i = 0; i < 2; i++) {
            LinearLayout kc = new LinearLayout(c);
            kc.setOrientation(LinearLayout.VERTICAL);
            kc.setGravity(Gravity.CENTER_HORIZONTAL);
            kc.addView(i == 0 ? kb : kv, new LinearLayout.LayoutParams(dp(c, 120), dp(c, 120)));
            kc.addView(i == 0 ? lb : lv);
            r3.addView(kc, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        col.addView(r3, NvSound.lp(c, 18));

        final TextView status = NvSound.text(c, "", 12f, MUTED, false);
        status.setGravity(Gravity.CENTER);
        col.addView(status, NvSound.lp(c, 12));
        TextView note = NvSound.text(c, NvText.t("eq_note"), 12f, MUTED, false);
        note.setPadding(dp(c, 4), dp(c, 10), dp(c, 4), dp(c, 20));
        col.addView(note);

        // = lambda$eqPage$10 (refresh)
        final Runnable refresh = new Runnable() { public void run() {
            boolean on = NvSound.eqOn;
            GradientDrawable g = new Nv225Gd(GradientDrawable.Orientation.LEFT_RIGHT, on ? new int[]{0xFF3FA9FF, 0xFF7FE0FF} : new int[]{0xFF1A3566, 0xFF1A3566});
            g.setCornerRadius(dp(c, 18));
            g.setStroke(Math.max(1, dp(c, 1)), on ? 0xFFBFEFFF : LINE);
            onb.setBackground(g);
            onb.setTextColor(on ? DARK : 0xFF8FB2D6);
            onb.setText("EQ  " + NvText.t(on ? "eq_on" : "eq_off"));
            pre.setText(NvText.t("eq_p_" + NvSound.preset) + "  \u25be");
            pre.setAlpha(on ? 1f : 0.55f);
            for (int i = 0; i < 5; i++) { bands[i].db = NvSound.bands[i]; bands[i].on = on; bands[i].invalidate(); }
            kb.value = NvSound.bass / 100f; kv.value = NvSound.virt / 100f;
            kb.invalidate(); kv.invalidate();
            lb.setText("BASS BOOST  " + NvSound.bass + "%");
            lv.setText("VIRTUALIZER  " + NvSound.virt + "%");
            for (int i = 0; i < items.length; i++) if (items[i] != null) mark(c, items[i], NvSound.PRESET_KEYS[i].equals(NvSound.preset));
        }};
        // = lambda$eqPage$11 (apply)
        final Runnable apply = new Runnable() { public void run() {
            try { NvSound.saveEq(); status.setText(NvSound.pushEq() ? "" : NvText.t("eq_wait")); } catch (Throwable t) { Log.w(TAG, "apply", t); }
        }};
        onb.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { NvSound.eqOn = !NvSound.eqOn; refresh.run(); apply.run(); } });
        pre.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { list.setVisibility(list.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE); } });
        for (int i = 0; i < items.length; i++) {
            final String key = NvSound.PRESET_KEYS[i];
            TextView it = NvSound.text(c, NvText.t("eq_p_" + key), 14f, TXT, false);
            it.setGravity(Gravity.CENTER_VERTICAL);
            it.setPadding(dp(c, 12), 0, dp(c, 12), 0);
            items[i] = it;
            list.addView(it, new LinearLayout.LayoutParams(-1, dp(c, 40)));
            // = lambda$eqPage$13
            it.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                try { NvSound.applyPreset(key); } catch (Throwable t) { Log.w(TAG, "preset", t); }
                NvSound.eqOn = true;
                refresh.run(); apply.run();
                list.setVisibility(View.GONE);
            }});
        }
        for (int i = 0; i < 5; i++) {
            final int k = i;
            // = lambda$eqPage$15 + onRelease = apply
            bands[i].onChange = new Runnable() { public void run() {
                NvSound.bands[k] = bands[k].db;
                if (!"custom".equals(NvSound.preset)) NvSound.preset = "custom";
                NvSound.eqOn = true;
                try { NvSound.saveCustom(); } catch (Throwable ignored) {}
                refresh.run();
            }};
            bands[i].onRelease = apply;
        }
        kb.onChange = new Runnable() { public void run() { try { NvSound.setFx(Math.round(kb.value * 100f), NvSound.virt); } catch (Throwable ignored) {} refresh.run(); } };
        kv.onChange = new Runnable() { public void run() { try { NvSound.setFx(NvSound.bass, Math.round(kv.value * 100f)); } catch (Throwable ignored) {} refresh.run(); } };
        refresh.run();
        try { NvSound.animateMeters(sv, l1, l2); } catch (Throwable t) { Log.w(TAG, "meters", t); }
        // two-way sync with the app page / player sheet (same refresh the app runs after every change)
        final View svF = sv;
        sync.add(new Runnable() { public void run() { if (svF.isShown()) refresh.run(); } });
        return sv;
    }

    static void mark(Context c, TextView t, boolean sel) {
        t.setTextColor(sel ? DARK : TXT);
        if (sel) {
            GradientDrawable g = new Nv225Gd(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFF3FA9FF, 0xFF7FE0FF});
            g.setCornerRadius(dp(c, 12));
            t.setBackground(g);
        } else t.setBackground(null);
    }

    // ================================================================== Volume tab (= NvSound.volPage + Nv152Set.addMax)
    static View volPage(final Context c, List<Runnable> sync) {
        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        sv.addView(col);

        final NvSound.Knob knob = new NvSound.Knob(c, 220f, 280f, false);
        NvSound.Led l1 = new NvSound.Led(c, false), l2 = new NvSound.Led(c, false);
        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER);
        top.addView(l1, new LinearLayout.LayoutParams(dp(c, 46), dp(c, 200)));
        top.addView(knob, new LinearLayout.LayoutParams(0, dp(c, 200), 1f));
        top.addView(l2, new LinearLayout.LayoutParams(dp(c, 46), dp(c, 200)));
        col.addView(top, NvSound.lp(c, 6));
        TextView boostL = NvSound.text(c, NvText.t("snd_boost").toUpperCase(Locale.getDefault()), 13f, ICE, true);
        boostL.setLetterSpacing(0.12f);
        boostL.setGravity(Gravity.CENTER);
        boostL.setShadowLayer(dp(c, 6), 0, 0, GLOW);
        col.addView(boostL, NvSound.lp(c, 6));
        final TextView big = NvSound.text(c, "", 32f, TXT, true);
        big.setGravity(Gravity.CENTER);
        big.setShadowLayer(dp(c, 10), 0, 0, GLOW2);
        col.addView(big, NvSound.lp(c, 2));
        col.addView(NvSound.text(c, NvText.t("snd_volume"), 14f, MUTED, false), NvSound.lp(c, 14));
        final NvSound.Slider slider = new NvSound.Slider(c);
        col.addView(slider, new LinearLayout.LayoutParams(-1, dp(c, 44)));

        LinearLayout grid = new LinearLayout(c);
        grid.setOrientation(LinearLayout.VERTICAL);
        final TextView[] chips = new TextView[8];
        final Runnable[] refresh = new Runnable[1];
        for (int r = 0; r < 2; r++) {
            LinearLayout row = new LinearLayout(c);
            for (int k = 0; k < 4; k++) {
                final int i = r * 4 + k;
                String label = i == 0 ? NvText.t("snd_mute") : i == 7 ? Nv152Set.label200()
                        : (VOL_PRESETS[i][0] * (VOL_PRESETS[i][1] + 100) / 100) + "%";
                TextView ch = NvSound.tab(c, label);
                ch.setTextSize(13f);
                chips[i] = ch;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(c, 40), 1f);
                int m = dp(c, 4);
                lp.setMargins(m, m, m, m);
                row.addView(ch, lp);
                // = lambda$volPage$9
                ch.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { NvSound.set(VOL_PRESETS[i][0], VOL_PRESETS[i][1]); refresh[0].run(); } });
            }
            grid.addView(row);
        }
        // Max (Nv152Set.addMax look), warning inline instead of a dialog
        LinearLayout mrow = new LinearLayout(c);
        mrow.setGravity(Gravity.CENTER_HORIZONTAL);
        mrow.setWeightSum(4f);
        final TextView maxB = NvSound.tab(c, Nv152Set.t("set152_max"));
        maxB.setTextSize(13f);
        maxB.setSingleLine(true);
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(0, dp(c, 40), 1.6f);
        int m4 = dp(c, 4);
        ml.setMargins(m4, m4, m4, m4);
        mrow.addView(maxB, ml);
        grid.addView(mrow);
        final LinearLayout warn = warnCard(c);
        warn.setVisibility(View.GONE);
        grid.addView(warn, NvSound.lp(c, 8));
        col.addView(grid, NvSound.lp(c, 14));
        TextView note = NvSound.text(c, NvText.t("snd_note"), 12f, MUTED, false);
        note.setPadding(dp(c, 4), dp(c, 10), dp(c, 4), dp(c, 20));
        col.addView(note);

        // = lambda$volPage$6 (+ Nv152Set.knob / chips)
        refresh[0] = new Runnable() { public void run() {
            knob.value = NvSound.boost / 100f; knob.invalidate();
            slider.value = NvSound.vol / 100f; slider.invalidate();
            big.setText(NvSound.vol == 0 ? NvText.t("snd_mute") : NvSound.percent() + "%");
            try { Nv152Set.knob(big); } catch (Throwable ignored) {}
            boolean mx = false;
            try { Nv152Set.loadMax(); mx = Nv152Set.max; } catch (Throwable ignored) {}
            for (int i = 0; i < 8; i++) NvSound.chip(chips[i], !mx && VOL_PRESETS[i][0] == NvSound.vol && VOL_PRESETS[i][1] == NvSound.boost);
            NvSound.chip(maxB, mx);
        }};
        knob.onChange = new Runnable() { public void run() { NvSound.set(NvSound.vol, Math.round(knob.value * 100f)); refresh[0].run(); } };      // lambda$volPage$7
        slider.onChange = new Runnable() { public void run() { NvSound.set(Math.round(slider.value * 100f), NvSound.boost); refresh[0].run(); } };  // lambda$volPage$8
        maxB.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            SharedPreferences p = Nv152Set.sp();
            if (p != null && p.getBoolean(Nv152Set.K_WARNED, false)) { Nv152Set.setMax(); refresh[0].run(); }
            else warn.setVisibility(View.VISIBLE);
        }});
        warn.findViewWithTag("ok").setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try { SharedPreferences q = Nv152Set.sp(); if (q != null) q.edit().putBoolean(Nv152Set.K_WARNED, true).apply(); } catch (Throwable ignored) {}
            warn.setVisibility(View.GONE);
            Nv152Set.setMax();
            refresh[0].run();
        }});
        warn.findViewWithTag("no").setOnClickListener(new View.OnClickListener() { public void onClick(View v) { warn.setVisibility(View.GONE); } });
        refresh[0].run();
        try { NvSound.animateMeters(sv, l1, l2); } catch (Throwable t) { Log.w(TAG, "meters", t); }
        final View svF = sv;
        sync.add(new Runnable() { public void run() { if (svF.isShown()) refresh[0].run(); } });
        return sv;
    }

    static LinearLayout warnCard(Context c) {
        LinearLayout w = new LinearLayout(c);
        w.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF16336A, 0xFF0C2250});
        g.setCornerRadius(dp(c, 16));
        g.setStroke(Math.max(1, dp(c, 1)), 0xFFFFB86B);
        w.setBackground(g);
        w.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        w.addView(NvSound.text(c, Nv152Set.t("set152_warn_t"), 15f, TXT, true));
        TextView msg = NvSound.text(c, Nv152Set.t("set152_warn_m"), 13f, MUTED, false);
        msg.setPadding(0, dp(c, 6), 0, dp(c, 10));
        w.addView(msg);
        LinearLayout bt = new LinearLayout(c);
        bt.setGravity(Gravity.END);
        TextView no = NvSound.tab(c, Nv152Set.t("set152_cancel"));
        no.setTextSize(14f); no.setTag("no");
        no.setPadding(dp(c, 14), 0, dp(c, 14), 0);
        TextView ok = NvSound.tab(c, Nv152Set.t("set152_warn_ok"));
        ok.setTextSize(14f); ok.setTag("ok");
        ok.setPadding(dp(c, 14), 0, dp(c, 14), 0);
        NvSound.chip(ok, true);
        bt.addView(no, new LinearLayout.LayoutParams(-2, dp(c, 40)));
        LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(-2, dp(c, 40));
        ol.leftMargin = dp(c, 8);
        bt.addView(ok, ol);
        w.addView(bt);
        return w;
    }
}
