package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import com.novarion.app.nv.Nv140Yt.*;
import java.util.ArrayList;
import java.util.List;

/** 1.03 vc40 worker "player": "Simpan" sheet — Tonton nanti + the user's playlists (checkbox add/remove) + create playlist. */
final class Nv140PlSave {
    private Nv140PlSave() {}

    static final class PlList { List<Playlist> v; }

    static void show(final Activity a, final String videoId, final boolean wlKnown) {
        if (videoId == null) return;
        final Nv140PlKit.Pal p = Nv140PlKit.Pal.of(a);
        final LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Nv140PlSheet.title(a, Nv140PlKit.t("pl140_save_to")));
        final LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new Nv140PlSheet.MaxScroll(a, Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.5f));
        sv.addView(list);
        col.addView(sv, new LinearLayout.LayoutParams(-1, -2));
        final ProgressBar pb = new ProgressBar(a);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Nv140PlKit.dp(a, 32), Nv140PlKit.dp(a, 32));
        plp.gravity = Gravity.CENTER_HORIZONTAL; plp.topMargin = plp.bottomMargin = Nv140PlKit.dp(a, 12);
        list.addView(pb, plp);

        final View div = new View(a); div.setBackgroundColor(p.line);
        col.addView(div, new LinearLayout.LayoutParams(-1, Math.max(1, Nv140PlKit.dp(a, 0.7f))));
        // create playlist (inline)
        final LinearLayout create = new LinearLayout(a);
        create.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout newRow = row(a, p, "plus", Nv140PlKit.t("pl140_new_pl"), p.text);
        create.addView(newRow);
        final LinearLayout form = new LinearLayout(a);
        form.setGravity(Gravity.CENTER_VERTICAL);
        int pad = Nv140PlKit.dp(a, 16);
        form.setPadding(pad, 0, pad / 2, pad / 2);
        final EditText name = new EditText(a);
        name.setHint(Nv140PlKit.t("pl140_pl_name"));
        name.setSingleLine(true);
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        name.setTextColor(p.text); name.setHintTextColor(p.text2);
        form.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        final TextView mk = Nv140PlKit.tv(a, Nv140PlKit.t("pl140_create"), 14, Nv140PlKit.RED_BTN, true);
        mk.setPadding(pad, pad / 2, pad / 2, pad / 2);
        form.addView(mk);
        form.setVisibility(View.GONE);
        create.addView(form);
        col.addView(create);
        final Dialog d = Nv140PlSheet.sheet(a, col, 0);
        newRow.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { form.setVisibility(View.VISIBLE); name.requestFocus(); } });
        mk.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            final String t = name.getText().toString().trim();
            if (t.length() == 0) return;
            mk.setEnabled(false);
            Nv140PlKit.bg(new Nv140PlKit.Job<Res<Playlist>>() { public Res<Playlist> run() { return Nv140YtApi.createPlaylist(a, t, videoId); } },
                new Nv140PlKit.Done<Res<Playlist>>() { public void on(Res<Playlist> r) {
                    mk.setEnabled(true);
                    if (r == null || !r.ok) { Nv140PlKit.toast(Nv140PlKit.errText(r)); return; }
                    Nv140PlKit.toast(Nv140PlKit.f("pl140_saved", t));
                    try { d.dismiss(); } catch (Throwable ignored) {}
                }});
        }});

        Nv140PlKit.bg(new Nv140PlKit.Job<Res<PlList>>() { public Res<PlList> run() {
                Res<List<Playlist>> r = Nv140YtApi.playlistsFor(a, videoId);
                if (r == null) return Res.err("net", Nv140PlKit.t("pl140_err"));
                if (!r.ok) return Res.err(r.code, r.err);
                PlList l = new PlList(); l.v = r.v; return Res.ok(l);
            } },
            new Nv140PlKit.Done<Res<PlList>>() { public void on(Res<PlList> r) {
                list.removeAllViews();
                List<Playlist> pls = new ArrayList<Playlist>();
                if (r != null && r.ok && r.v != null && r.v.v != null) pls.addAll(r.v.v);
                boolean hasWl = false;
                for (Playlist x : pls) if (x.isWL || "WL".equals(x.id)) { hasWl = true; x.isWL = true; x.id = "WL"; if (x.title == null) x.title = Nv140PlKit.t("pl140_wl"); }
                if (!hasWl) { Playlist wl = new Playlist(); wl.id = "WL"; wl.isWL = true; wl.title = Nv140PlKit.t("pl140_wl"); wl.containsVideo = wlKnown; pls.add(0, wl); }
                for (final Playlist x : pls) {
                    if (x.id == null) continue;
                    final LinearLayout rw = row(a, p, x.containsVideo ? "boxon" : "box", x.title, p.text);
                    final Nv140PlKit.Ic ic = (Nv140PlKit.Ic) rw.getChildAt(0);
                    rw.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                        final boolean add = !x.containsVideo;
                        x.containsVideo = add; ic.set(add ? "boxon" : "box", add ? Nv140PlKit.RED_BTN : p.text);
                        Nv140PlKit.bg(new Nv140PlKit.Job<Res<Boolean>>() { public Res<Boolean> run() { return Nv140YtApi.saveTo(a, x.id, videoId, add); } },
                            new Nv140PlKit.Done<Res<Boolean>>() { public void on(Res<Boolean> rr) {
                                if (rr != null && rr.ok) { Nv140PlKit.toast(Nv140PlKit.f(add ? "pl140_saved" : "pl140_removed", x.title)); return; }
                                x.containsVideo = !add; ic.set(!add ? "boxon" : "box", !add ? Nv140PlKit.RED_BTN : p.text);
                                Nv140PlKit.toast(Nv140PlKit.errText(rr));
                            }});
                    }});
                    if (x.containsVideo) ic.set("boxon", Nv140PlKit.RED_BTN);
                    list.addView(rw);
                }
                if (r == null || !r.ok) {
                    TextView e = Nv140PlKit.tv(a, Nv140PlKit.errText(r), 13, p.text2, false);
                    e.setPadding(Nv140PlKit.dp(a, 16), Nv140PlKit.dp(a, 4), Nv140PlKit.dp(a, 16), Nv140PlKit.dp(a, 8));
                    list.addView(e);
                }
            }});
    }

    static LinearLayout row(Activity a, Nv140PlKit.Pal p, String icon, String text, int col) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        int pad = Nv140PlKit.dp(a, 16);
        r.setPadding(pad, Nv140PlKit.dp(a, 12), pad, Nv140PlKit.dp(a, 12));
        Nv140PlKit.Ic ic = Nv140PlKit.icon(a, icon, col);
        r.addView(ic, new LinearLayout.LayoutParams(Nv140PlKit.dp(a, 24), Nv140PlKit.dp(a, 24)));
        TextView t = Nv140PlKit.lines(Nv140PlKit.tv(a, text, 15, p.text, false), 1);
        t.setPadding(pad, 0, 0, 0);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        Nv140PlKit.press(r, p.press, 0, 0);
        return r;
    }

    static ImageView unused() { return null; }
}
