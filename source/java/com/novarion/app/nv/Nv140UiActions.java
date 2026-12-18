package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import com.novarion.app.nv.Nv140Yt.*;
import java.util.List;

/**
 * 1.03 vc40 worker "ui": actions on a video (⋮ bottom sheet like the old YouTube app), Simpan ke playlist sheet,
 * share, "+" upload hand-off to the official YouTube app (never in-app upload), open video / shorts / channel.
 */
final class Nv140UiActions {
    private Nv140UiActions() {}

    static String t(String k) { return Nv140UiKit.t(k); }

    static void openVideo(Activity a, Video v) {
        try {
            if (v == null || v.id == null) return;
            if (v.shorts) Nv140YtUi.openShorts(a, v);
            else Nv140YtUi.openVideo(a, v.id, v);
        } catch (Throwable t) { Log.w(Nv140UiKit.TAG, "openVideo", t); Nv140UiKit.toast(t("yt140_notyet")); }
    }

    static void openShorts(Activity a, Video v) {
        try { Nv140YtUi.openShorts(a, v); } catch (Throwable t) { Log.w(Nv140UiKit.TAG, "openShorts", t); Nv140UiKit.toast(t("yt140_notyet")); }
    }

    static void share(Activity a, Video v) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            if (v.title != null) i.putExtra(Intent.EXTRA_SUBJECT, v.title);
            i.putExtra(Intent.EXTRA_TEXT, "https://youtu.be/" + v.id);
            a.startActivity(Intent.createChooser(i, t("yt140_m_share")));
        } catch (Throwable t) { Log.w(Nv140UiKit.TAG, "share", t); }
    }

    /** "+" tab: official YouTube app, then YouTube Studio, then the upload page in the browser. */
    static void upload(Activity a) {
        String[] pk = {"com.google.android.youtube", "com.google.android.apps.youtube.creator"};
        for (String p : pk) {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/upload"));
                i.setPackage(p);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                return;
            } catch (ActivityNotFoundException e) { /* next */ } catch (Throwable t) { Log.w(Nv140UiKit.TAG, "upload " + p, t); }
        }
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/upload"));
            i.addCategory(Intent.CATEGORY_BROWSABLE);
            a.startActivity(i);
        } catch (Throwable t) { Nv140UiKit.toast(t("yt140_upload_none")); }
    }

    // ================================================================== bottom sheet
    static Dialog sheet(Activity a, Nv140UiKit.Pal p, View content) {
        Dialog d = new Dialog(a);
        try { d.requestWindowFeature(Window.FEATURE_NO_TITLE); } catch (Throwable ignored) {}
        ScrollView sv = new ScrollView(a);
        sv.addView(content);
        FrameLayout fr = new FrameLayout(a);
        fr.setBackground(Nv140UiKit.round(p.sheet, 0));
        fr.addView(sv);
        d.setContentView(fr);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(p.sheet));
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
            try { w.setWindowAnimations(android.R.style.Animation_InputMethod); } catch (Throwable ignored) {}
        }
        return d;
    }

    static View sheetRow(Activity a, Nv140UiKit.Pal p, String icon, String label, View.OnClickListener l) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Nv140UiKit.dp(a, 16), 0, Nv140UiKit.dp(a, 16), 0);
        Nv140UiKit.press(r, p, 0, 0);
        if (icon != null) {
            Nv140UiKit.Ic ic = Nv140UiKit.icon(a, icon, p.text);
            r.addView(ic, new LinearLayout.LayoutParams(Nv140UiKit.dp(a, 24), Nv140UiKit.dp(a, 24)));
        }
        TextView tv = Nv140UiKit.tv(a, label, 15f, p.text, false);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = Nv140UiKit.dp(a, icon != null ? 28 : 0);
        r.addView(tv, tl);
        r.setOnClickListener(l);
        r.setLayoutParams(new LinearLayout.LayoutParams(-1, Nv140UiKit.dp(a, 48)));
        return r;
    }

    /** ⋮ menu of a video card. owner may be null; owner.remover adds the remove row (WL / Liked lists). */
    static void menu(final Activity a, final Nv140UiKit.Pal p, final Video v, final Nv140UiList owner) {
        menu(a, p, v, owner == null ? null : owner.remover, owner == null ? null : new Runnable() { public void run() { owner.removeRow(v); } });
    }

    /** 1.23 vc23 (yt): same ⋮ menu for views that are not an Nv140UiList (Account "Histori" shelf): rm adds the remove row,
     *  onRemoved runs after a successful remove. */
    static void menu(final Activity a, final Nv140UiKit.Pal p, final Video v, final Nv140UiList.Remover rm0, final Runnable onRemoved) {
        try {
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(0, Nv140UiKit.dp(a, 8), 0, Nv140UiKit.dp(a, 8));
            final Dialog[] d = new Dialog[1];
            col.addView(sheetRow(a, p, "wl", t("yt140_m_wl"), new View.OnClickListener() { public void onClick(View x) {
                d[0].dismiss(); saveWL(a, v, true, null);
            }}));
            col.addView(sheetRow(a, p, "pl_add", t("yt140_m_pl"), new View.OnClickListener() { public void onClick(View x) {
                d[0].dismiss(); playlists(a, p, v);
            }}));
            if (!v.live && !v.upcoming) col.addView(sheetRow(a, p, "download", t("yt140_m_dl"), new View.OnClickListener() { public void onClick(View x) {
                d[0].dismiss();
                try { Nv140YtUi.download(a, v); } catch (Throwable t) { Log.w(Nv140UiKit.TAG, "dl", t); Nv140UiKit.toast(t("yt140_notyet")); }
            }}));
            col.addView(sheetRow(a, p, "share", t("yt140_m_share"), new View.OnClickListener() { public void onClick(View x) {
                d[0].dismiss(); share(a, v);
            }}));
            if (v.channelId != null) col.addView(sheetRow(a, p, "channel", t("yt140_m_channel"), new View.OnClickListener() { public void onClick(View x) {
                d[0].dismiss(); Nv140YtUi.openChannel(a, v.channelId);
            }}));
            if (rm0 != null && rm0.label() != null) {
                col.addView(sheetRow(a, p, "close", rm0.label(), new View.OnClickListener() { public void onClick(View x) {
                    d[0].dismiss();
                    final Nv140UiList.Remover rm = rm0;
                    Nv140UiKit.bg(new Nv140UiKit.Job<Res<Boolean>>() { public Res<Boolean> run() { return rm.remove(v); } },
                            new Nv140UiKit.Done<Res<Boolean>>() { public void on(Res<Boolean> r) {
                                if (r != null && r.ok) { if (onRemoved != null) onRemoved.run(); Nv140UiKit.toast(t("yt140_removed")); }
                                else Nv140UiKit.toast(Nv140UiKit.f("yt140_failed", Nv140UiKit.errText(r)));
                            }});
                }}));
            }
            d[0] = sheet(a, p, col);
            d[0].show();
        } catch (Throwable t) { Log.w(Nv140UiKit.TAG, "menu", t); }
    }

    static void saveWL(final Activity a, final Video v, final boolean add, final Runnable ok) {
        final Context c = a.getApplicationContext();
        Nv140UiKit.bg(new Nv140UiKit.Job<Res<Boolean>>() { public Res<Boolean> run() { return Nv140YtApi.saveTo(c, "WL", v.id, add); } },
                new Nv140UiKit.Done<Res<Boolean>>() { public void on(Res<Boolean> r) {
                    if (r != null && r.ok) { Nv140UiKit.toast(t(add ? "yt140_saved_wl" : "yt140_removed")); if (ok != null) ok.run(); }
                    else Nv140UiKit.toast(Nv140UiKit.f("yt140_failed", Nv140UiKit.errText(r)));
                }});
    }

    // ================================================================== Simpan ke playlist
    static void playlists(final Activity a, final Nv140UiKit.Pal p, final Video v) {
        final Context c = a.getApplicationContext();
        final LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, Nv140UiKit.dp(a, 12), 0, Nv140UiKit.dp(a, 8));
        TextView hd = Nv140UiKit.tv(a, t("yt140_save_to"), 16f, p.text, true);
        hd.setPadding(Nv140UiKit.dp(a, 16), Nv140UiKit.dp(a, 4), Nv140UiKit.dp(a, 16), Nv140UiKit.dp(a, 12));
        col.addView(hd);
        final LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        ProgressBar pb = new ProgressBar(a);
        try { pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Nv140UiKit.RED)); } catch (Throwable ignored) {}
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(Nv140UiKit.dp(a, 32), Nv140UiKit.dp(a, 32)); pl.gravity = Gravity.CENTER_HORIZONTAL;
        pl.topMargin = Nv140UiKit.dp(a, 12); pl.bottomMargin = Nv140UiKit.dp(a, 12);
        list.addView(pb, pl);
        col.addView(list);
        View line = new View(a); line.setBackgroundColor(p.line);
        col.addView(line, new LinearLayout.LayoutParams(-1, 1));
        final Dialog[] d = new Dialog[1];
        col.addView(sheetRow(a, p, "plus", t("yt140_new_pl"), new View.OnClickListener() { public void onClick(View x) {
            d[0].dismiss(); createPlaylist(a, v);
        }}));
        d[0] = sheet(a, p, col);
        d[0].show();
        Nv140UiKit.bg(new Nv140UiKit.Job<Res<List<Playlist>>>() { public Res<List<Playlist>> run() { return Nv140YtApi.playlistsFor(c, v.id); } },
                new Nv140UiKit.Done<Res<List<Playlist>>>() { public void on(Res<List<Playlist>> r) {
                    list.removeAllViews();
                    if (r == null || !r.ok || r.v == null) {
                        TextView e = Nv140UiKit.tv(a, Nv140UiKit.errText(r), 14f, p.text2, false);
                        e.setPadding(Nv140UiKit.dp(a, 16), Nv140UiKit.dp(a, 8), Nv140UiKit.dp(a, 16), Nv140UiKit.dp(a, 12));
                        list.addView(e);
                        return;
                    }
                    for (final Playlist pl : r.v) list.addView(plRow(a, p, v, pl));
                }});
    }

    static View plRow(final Activity a, final Nv140UiKit.Pal p, final Video v, final Playlist pl) {
        final Context c = a.getApplicationContext();
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Nv140UiKit.dp(a, 16), 0, Nv140UiKit.dp(a, 16), 0);
        Nv140UiKit.press(r, p, 0, 0);
        final Nv140UiKit.Ic box = Nv140UiKit.icon(a, pl.containsVideo ? "check_on" : "check_off", pl.containsVideo ? (p.dark ? 0xFF3EA6FF : 0xFF065FD4) : p.text2);
        r.addView(box, new LinearLayout.LayoutParams(Nv140UiKit.dp(a, 24), Nv140UiKit.dp(a, 24)));
        String name = pl.isWL ? t("yt140_wl") : pl.title;
        TextView tv = Nv140UiKit.lines(Nv140UiKit.tv(a, name, 15f, p.text, false), 1);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = Nv140UiKit.dp(a, 28);
        r.addView(tv, tl);
        final String nm = name;
        final boolean[] busy = {false};
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
            if (busy[0]) return;
            busy[0] = true;
            final boolean add = !pl.containsVideo;
            Nv140UiKit.bg(new Nv140UiKit.Job<Res<Boolean>>() { public Res<Boolean> run() { return Nv140YtApi.saveTo(c, pl.isWL ? "WL" : pl.id, v.id, add); } },
                    new Nv140UiKit.Done<Res<Boolean>>() { public void on(Res<Boolean> res) {
                        busy[0] = false;
                        if (res != null && res.ok) {
                            pl.containsVideo = add;
                            box.set(add ? "check_on" : "check_off", add ? (p.dark ? 0xFF3EA6FF : 0xFF065FD4) : p.text2);
                            Nv140UiKit.toast(Nv140UiKit.f(add ? "yt140_saved_to" : "yt140_removed_from", nm));
                        } else Nv140UiKit.toast(Nv140UiKit.f("yt140_failed", Nv140UiKit.errText(res)));
                    }});
        }});
        r.setLayoutParams(new LinearLayout.LayoutParams(-1, Nv140UiKit.dp(a, 48)));
        return r;
    }

    static void createPlaylist(final Activity a, final Video v) {
        try {
            final Context c = a.getApplicationContext();
            final EditText et = new EditText(a);
            et.setHint(t("yt140_pl_name"));
            et.setSingleLine(true);
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            FrameLayout fr = new FrameLayout(a);
            int s = Nv140UiKit.dp(a, 20);
            fr.setPadding(s, Nv140UiKit.dp(a, 8), s, 0);
            fr.addView(et);
            new AlertDialog.Builder(a).setTitle(t("yt140_new_pl")).setView(fr)
                    .setNegativeButton(t("yt140_cancel"), null)
                    .setPositiveButton(t("yt140_create"), new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface d, int w) {
                            final String name = et.getText().toString().trim();
                            if (name.length() == 0) return;
                            Nv140UiKit.bg(new Nv140UiKit.Job<Res<Playlist>>() { public Res<Playlist> run() { return Nv140YtApi.createPlaylist(c, name, v.id); } },
                                    new Nv140UiKit.Done<Res<Playlist>>() { public void on(Res<Playlist> r) {
                                        if (r != null && r.ok) Nv140UiKit.toast(Nv140UiKit.f("yt140_saved_to", name));
                                        else Nv140UiKit.toast(Nv140UiKit.f("yt140_failed", Nv140UiKit.errText(r)));
                                    }});
                        }
                    }).show();
        } catch (Throwable t) { Log.w(Nv140UiKit.TAG, "createPl", t); }
    }
}
