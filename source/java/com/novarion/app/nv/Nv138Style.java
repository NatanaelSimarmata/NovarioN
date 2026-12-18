package com.novarion.app.nv;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * NovarioN vc38 sin: self-contained UI builders for the CapCut-style editor toolbar sections (placed by the editor worker).
 * See build-1.01a/API-138-sin.md. Each builder returns its own vertical LinearLayout which rebuilds itself on changes;
 * onChange runs after the state was changed (redraw / undo snapshot).
 */
final class Nv138Style {
    private Nv138Style() {}

    /** Template section: "Template" — Standar / Gaya Spotify (+ its two parts). */
    static View buildTemplateSection(final Nv122Ui ui, final Nv122LvR.St st, final Runnable onChange) {
        LinearLayout col = new LinearLayout(ui.a);
        col.setOrientation(LinearLayout.VERTICAL);
        fill(ui, col, st.sin, st.fx, onChange);
        return col;
    }

    static void fill(final Nv122Ui ui, final LinearLayout col, final Nv132Sin s, final Nv122Fx fx, final Runnable changed) {
        col.removeAllViews();
        col.addView(ui.head(Nv105T.t("sn132_style")));
        LinearLayout r = ui.row(col);
        final boolean sp = s.any();
        ui.chip(r, Nv105T.t("sn132_std"), !sp, new View.OnClickListener() { public void onClick(View v) {
            if (!s.any()) return;
            s.preset(false); fill(ui, col, s, fx, changed); run(changed); } });
        ui.chip(r, Nv105T.t("sn132_sin"), sp, new View.OnClickListener() { public void onClick(View v) {
            if (s.any()) return;
            s.preset(true);
            if (fx != null) { fx.on[Nv122Fx.WATER] = true; fx.refreshRows(); }   // Gaya Spotify switches on our own Pantulan air (since vc33)
            fill(ui, col, s, fx, changed); run(changed); } });
        if (!sp) return;
        fillSub(ui, col, s, fx, changed, false);
    }

    /**
     * 1.23 vt: the Gaya Spotify sub-settings alone (note + Bingkai bioskop / Lirik di baris berikutnya). The 1.23 template
     * chooser (Nv152VtUi) replaced the Standar / Gaya Spotify chips with cards, so it shows only this part.
     */
    static void fillSub(final Nv122Ui ui, final LinearLayout col, final Nv132Sin s, final Nv122Fx fx, final Runnable changed) { fillSub(ui, col, s, fx, changed, true); }

    static void fillSub(final Nv122Ui ui, final LinearLayout col, final Nv132Sin s, final Nv122Fx fx, final Runnable changed, final boolean alone) {
        if (alone) col.removeAllViews();
        if (alone && !s.any()) return;
        final Runnable again = alone ? new Runnable() { public void run() { fillSub(ui, col, s, fx, changed, true); } }
                : new Runnable() { public void run() { fill(ui, col, s, fx, changed); } };
        col.addView(ui.note(Nv105T.t("sn132_sub")));
        toggle(ui, col, "sn132_band", "sn132_band_s", s.band, new Runnable() { public void run() { s.band = !s.band; again.run(); Nv138Style.run(changed); } });
        toggle(ui, col, "sn132_lyric", "sn132_lyric_s", s.lyric, new Runnable() { public void run() { s.lyric = !s.lyric; again.run(); Nv138Style.run(changed); } });
    }

    /** Efek: "Gulir Spotify" on/off card (default Mati). */
    static View buildGulirControl(final Nv122Ui ui, final Nv122LvR.St st, final Runnable onChange) {
        final LinearLayout col = new LinearLayout(ui.a);
        col.setOrientation(LinearLayout.VERTICAL);
        final Runnable[] draw = new Runnable[1];
        draw[0] = new Runnable() { public void run() {
            col.removeAllViews();
            toggle(ui, col, "gl138_t", "gl138_s", st.gul.on, new Runnable() { public void run() { st.gul.on = !st.gul.on; draw[0].run(); Nv138Style.run(onChange); } });
        }};
        draw[0].run();
        return col;
    }

    /** Audio: "Crossfade" on/off card + duration slider 0.5–3.0 s (step 0.1 s), slider only when on. */
    static View buildCrossfadeControl(final Nv122Ui ui, final Nv122LvR.St st, final Runnable onChange) {
        final LinearLayout col = new LinearLayout(ui.a);
        col.setOrientation(LinearLayout.VERTICAL);
        final Runnable[] draw = new Runnable[1];
        draw[0] = new Runnable() { public void run() {
            col.removeAllViews();
            LinearLayout box = toggle(ui, col, "xf138_t", "xf138_s", st.xf.on, new Runnable() { public void run() {
                st.xf.on = !st.xf.on;
                if (st.xf.on && (st.xf.ms < Nv138Xfade.MIN || st.xf.ms > Nv138Xfade.MAX)) st.xf.ms = Nv138Xfade.DEF;
                draw[0].run(); Nv138Style.run(onChange); } });
            if (!st.xf.on) return;
            final TextView lab = Nv120.tv(ui.a, label(st.xf.ms()), 12, Nv120.on2(ui.th.card), false);
            lab.setPadding(0, ui.dp(6), 0, 0);
            box.addView(lab);
            SeekBar sb = ui.seek(0, new Nv120List.Cb<Integer>() { public void on(Integer v) {
                int ms = Nv138Xfade.MIN + Math.round(v) * 100;
                if (ms == st.xf.ms) return;
                st.xf.ms = ms; lab.setText(label(ms)); Nv138Style.run(onChange); } });
            sb.setMax((Nv138Xfade.MAX - Nv138Xfade.MIN) / 100);
            sb.setProgress((st.xf.ms() - Nv138Xfade.MIN) / 100);
            box.addView(sb, new LinearLayout.LayoutParams(-1, ui.dp(36)));
        }};
        draw[0].run();
        return col;
    }

    static String label(int ms) {
        return Nv105T.f("xf138_len", (ms / 1000) + Nv105T.t("xf138_dec") + ((ms % 1000) / 100));
    }

    /** One on/off card like the Efek rows (title + Nyala/Mati pill + subtitle). Returns the card. */
    static LinearLayout toggle(final Nv122Ui ui, LinearLayout col, String title, String sub, boolean on, final Runnable flip) {
        LinearLayout box = new LinearLayout(ui.a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(ui.dp(14), ui.dp(8), ui.dp(10), ui.dp(8));
        box.setBackground(Nv120.box(ui.th.card, ui.dp(14), ui.th.line, 1));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = ui.dp(8);
        col.addView(box, bl);
        LinearLayout row = new LinearLayout(ui.a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        box.addView(row);
        row.addView(Nv120.one(ui.a, Nv105T.t(title), 15, Nv120.on(ui.th.card), false), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView p = ui.pill(Nv105T.t(on ? "fx122_on" : "fx122_off"), on);
        p.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { flip.run(); } });
        row.addView(p);
        box.addView(Nv120.tv(ui.a, Nv105T.t(sub), 12, Nv120.on2(ui.th.card), false));
        return box;
    }

    static void run(Runnable r) { if (r != null) try { r.run(); } catch (Throwable ignored) {} }
}
