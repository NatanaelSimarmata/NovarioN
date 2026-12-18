package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONObject;

/** NovarioN 1.22 vc32 task 7: the Dengar Bersama room chat screen (full-screen dialog; no new Activity → no manifest change). */
final class Nv132ChatUi {
    static String t(String k) { return Nv105T.t(k); }

    static volatile Nv132ChatUi OPEN;

    static void open(Context c0) {
        Activity a = Nv112.act(c0);
        if (a == null) a = NvCtx.activity();
        if (a == null) return;
        if (Nv137Guest.block(a, Nv137Guest.lt())) return;   // 1.00 vc37 guest
        String room = Nv132Chat.roomLoose();
        if (room == null) { Toast.makeText(a, t("lt113_noroom"), Toast.LENGTH_SHORT).show(); return; }
        if (OPEN != null) return;
        try { new Nv132ChatUi(a, room).show(); } catch (Throwable t) { Log.w(NvCtx.TAG, "132 ui", t); }
    }

    static final String[] EMO = {"\uD83D\uDE00", "\uD83D\uDE02", "\uD83D\uDE0D", "\uD83E\uDD70", "\uD83D\uDE2D", "\uD83D\uDE0E", "\uD83D\uDD25", "\u2764\uFE0F",
            "\uD83D\uDC4D", "\uD83D\uDE4F", "\uD83C\uDFB5", "\uD83C\uDFB6", "\uD83C\uDFA7", "\uD83D\uDC4F", "\uD83E\uDD18", "\uD83D\uDE34", "\uD83E\uDD7A", "\uD83C\uDF89"};

    final Activity a;
    final String room;
    final Dialog d;
    LinearLayout list, emoRow;
    HorizontalScrollView emoBar;
    ScrollView sv;
    TextView status;
    EditText input;
    final int page, card, fg, fg2, acc;
    final List<Nv132Chat.Msg> msgs = new ArrayList<Nv132Chat.Msg>();
    final Set<String> ids = new HashSet<String>();
    String since;          // last server timestamp seen
    boolean joined, busy, closed;
    long lastNew = System.currentTimeMillis(), lastPrune;
    String err;            // text key shown in the status line

    static final int FACE_W = 52, FACE_H = 40;   // 1.02 vc39 social: photo slot (room for the gold frame)

    int dp(float v) { return Math.round(v * a.getResources().getDisplayMetrics().density); }

    Nv132ChatUi(Activity a, String room) {
        this.a = a; this.room = room;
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
        }});
    }

    void show() { OPEN = this; d.show(); render(); NvUtil.MAIN.post(poll); }

    View build() {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(page);
        root.setFitsSystemWindows(true);

        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(6), dp(8), dp(12), dp(8));
        TextView back = new TextView(a); back.setText("\u2039"); back.setTextSize(32f); back.setTextColor(fg); back.setPadding(dp(10), 0, dp(10), dp(4));
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        bar.addView(back);
        LinearLayout tx = new LinearLayout(a); tx.setOrientation(LinearLayout.VERTICAL);
        TextView n = new TextView(a); n.setText(t("lc132_title")); n.setTextSize(17f); n.setTypeface(Typeface.DEFAULT_BOLD); n.setTextColor(fg); n.setSingleLine(true);
        tx.addView(n);
        status = new TextView(a); status.setTextSize(12.5f); status.setTextColor(fg2); status.setMaxLines(2);
        tx.addView(status);
        bar.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(bar);

        sv = new ScrollView(a);
        sv.setVerticalScrollBarEnabled(false);
        list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(12), dp(8), dp(12), dp(8));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        emoBar = new HorizontalScrollView(a);
        emoBar.setHorizontalScrollBarEnabled(false);
        emoRow = new LinearLayout(a);
        emoRow.setPadding(dp(8), dp(4), dp(8), 0);
        for (final String e : EMO) {
            TextView b = new TextView(a); b.setText(e); b.setTextSize(24f); b.setPadding(dp(7), dp(4), dp(7), dp(4));
            b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                int s = Math.max(0, input.getSelectionStart());
                input.getText().insert(s, e);
            } });
            emoRow.addView(b);
        }
        emoBar.addView(emoRow);
        emoBar.setVisibility(View.GONE);
        root.addView(emoBar);

        LinearLayout in = new LinearLayout(a);
        in.setGravity(Gravity.CENTER_VERTICAL);
        in.setPadding(dp(10), dp(8), dp(10), dp(10));
        TextView song = round("\u266A", card, acc);
        song.setContentDescription(t("lc132_song"));
        song.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { songMenu(); } });
        in.addView(song, new LinearLayout.LayoutParams(dp(44), dp(44)));
        TextView emo = round("\u263A", card, acc);
        emo.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            emoBar.setVisibility(emoBar.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
        } });
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(dp(44), dp(44)); el.leftMargin = dp(6);
        in.addView(emo, el);
        input = new EditText(a);
        input.setHint(t("lc132_type")); input.setTextColor(Nv111.on(card)); input.setHintTextColor(Nv111.onV(card));
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setMaxLines(4);
        input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(Nv132Chat.MAX_TEXT)});
        input.setBackground(Nv110Lib.box(a, card, 22, Nv110Lib.lineC(a)));
        input.setPadding(dp(16), dp(10), dp(16), dp(10));
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(0, -2, 1f); il.leftMargin = dp(8); il.rightMargin = dp(8);
        in.addView(input, il);
        TextView send = round("\u27A4", acc, Nv111.on(acc));
        send.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { sendText(); } });
        in.addView(send, new LinearLayout.LayoutParams(dp(44), dp(44)));
        root.addView(in);
        Nv157Am.guard(a, root, in);   // r33-D 7: muted -> notice instead of the composer (room join unaffected)
        return root;
    }

    TextView round(String s, int bg, int col) {
        TextView b = new TextView(a); b.setText(s); b.setTextSize(18f); b.setTextColor(col); b.setGravity(Gravity.CENTER);
        GradientDrawable g = new Nv225Gd(); g.setShape(GradientDrawable.OVAL); g.setColor(bg); b.setBackground(g);
        return b;
    }

    // ------------------------------------------------------------------ polling (3 s, 6 s after 1 min quiet)
    final Runnable poll = new Runnable() { public void run() {
        NvUtil.MAIN.removeCallbacks(this);
        if (closed) return;
        String now = Nv132Chat.roomLoose();
        if (now == null || !now.equals(room)) { roomClosed(); return; }
        boolean quiet = System.currentTimeMillis() - lastNew > 60000L;
        NvUtil.MAIN.postDelayed(this, err != null ? 10000 : (quiet ? 6000 : 3000));
        if (busy) return;
        busy = true;
        Nv132Chat.EX.execute(new Runnable() { public void run() {
            String e = null; List<Nv132Chat.Msg> got = null;
            try {
                if (!joined) { Nv132Chat.join(room); joined = true; }
                got = Nv132Chat.fetch(Nv132Chat.key(room), since);
                long n = System.currentTimeMillis();
                if (Nv132Chat.isHost() && n - lastPrune > 30000L) { lastPrune = n; Nv132Chat.prune(room); }
            } catch (Nv132Chat.JoinErr je) {
                e = je.code == 403 || je.code == 401 || je.code == 0 ? "lc132_off" : "lc132_net";
                if (je.code == 403) joined = false;
            } catch (Throwable t) { e = "lc132_net"; }
            final String fe = e; final List<Nv132Chat.Msg> fg0 = got;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                busy = false;
                if (closed) return;
                err = fe;
                if (fg0 != null) add(fg0); else render();
            }});
        }});
    }};

    void roomClosed() {
        if (closed) return;
        try { Toast.makeText(a, t("lc132_closed"), Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {}
        try { d.dismiss(); } catch (Throwable ignored) {}
    }

    void add(List<Nv132Chat.Msg> got) {
        boolean any = false;
        for (Nv132Chat.Msg m : got) {   // oldest first: the last one is the newest server time
            if (m.at != null && m.at.length() > 0) since = m.at;
            if (ids.add(m.id)) { msgs.add(m); any = true; }
        }
        while (msgs.size() > Nv132Chat.KEEP) { ids.remove(msgs.remove(0).id); }
        if (any) lastNew = System.currentTimeMillis();
        if (any || err == null) render();
    }

    void render() {
        if (list == null) return;
        int ppl = Nv132Chat.people();
        String st = err != null ? t(err) : (!joined ? t("lc132_wait") : (ppl > 0 ? Nv105T.f("lc132_people", ppl) + "  \u2022  " : "") + t("lc132_vanish"));
        status.setText(st);
        list.removeAllViews();
        if (msgs.isEmpty()) {
            TextView e = new TextView(a); e.setText(t("lc132_empty")); e.setTextSize(14f); e.setTextColor(fg2); e.setGravity(Gravity.CENTER);
            e.setPadding(dp(20), dp(40), dp(20), dp(20));
            list.addView(e, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        String prev = null;
        for (final Nv132Chat.Msg m : msgs) {
            // 1.02 vc39 social: WhatsApp style - other senders get their round profile photo (left) + name above the
            // bubble, only on the first message of a run from the same sender; own messages stay right, no photo.
            boolean first = !m.mine && (prev == null || !prev.equals(m.from));
            prev = m.mine ? null : m.from;
            View b = bubble(m);
            if (m.mine) {
                LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2);
                bl.gravity = Gravity.END;
                bl.topMargin = dp(3); bl.bottomMargin = dp(3); bl.leftMargin = dp(48);
                list.addView(b, bl);
            } else {
                LinearLayout row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
                View face;
                if (first) {
                    face = Nv139Peer.chatFace(a, m.from, m.name);
                    final String pid153 = m.from, pn153 = m.name;   // 1.23 r2 acct: tap face -> profile
                    face.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv153AcctProf.open(v.getContext(), pid153, pn153); } });
                    face.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                } else face = new View(a);   // same indent, no photo
                LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(dp(FACE_W), dp(FACE_H));
                fl.gravity = Gravity.TOP;
                row.addView(face, fl);
                LinearLayout col = new LinearLayout(a);
                col.setOrientation(LinearLayout.VERTICAL);
                if (first) {
                    TextView nm = new TextView(a); nm.setText(m.name); nm.setTextSize(12f); nm.setTypeface(Typeface.DEFAULT_BOLD); nm.setTextColor(acc);
                    nm.setPadding(dp(6), 0, 0, dp(2)); nm.setSingleLine(true);
                    col.addView(nm);
                }
                col.addView(b, new LinearLayout.LayoutParams(-2, -2));
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
                cl.leftMargin = dp(4);
                row.addView(col, cl);
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-2, -2);
                rl.gravity = Gravity.START;
                rl.topMargin = dp(first ? 8 : 2); rl.bottomMargin = dp(2); rl.rightMargin = dp(48);
                list.addView(row, rl);
            }
            if (m.mine || Nv132Chat.isHost()) b.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) { askDelete(m); return true; } });
        }
        sv.post(new Runnable() { public void run() { sv.fullScroll(View.FOCUS_DOWN); } });
    }

    View bubble(final Nv132Chat.Msg m) {
        int bg = m.mine ? acc : card, col = Nv111.on(bg), col2 = Nv111.onV(bg);
        LinearLayout b = new LinearLayout(a);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setPadding(dp(12), dp(8), dp(12), dp(6));
        GradientDrawable g = new Nv225Gd(); g.setColor(bg); g.setCornerRadius(dp(18));
        b.setBackground(g);
        if (m.song != null && m.song.length() > 0) {
            try {
                final JSONObject s = new JSONObject(m.song);
                LinearLayout sc = new LinearLayout(a);
                sc.setGravity(Gravity.CENTER_VERTICAL);
                ImageView iv = new ImageView(a);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setClipToOutline(true);
                GradientDrawable ig = new Nv225Gd(); ig.setCornerRadius(dp(10)); ig.setColor(0x33000000); iv.setBackground(ig);
                String th = s.optString("th");
                NvUtil.image(iv, th.length() > 0 ? th : "https://i.ytimg.com/vi/" + s.optString("i") + "/hqdefault.jpg", dp(64));
                sc.addView(iv, new LinearLayout.LayoutParams(dp(56), dp(56)));
                LinearLayout st = new LinearLayout(a); st.setOrientation(LinearLayout.VERTICAL);
                TextView ti = new TextView(a); ti.setText(s.optString("t")); ti.setTextSize(15f); ti.setTypeface(Typeface.DEFAULT_BOLD); ti.setTextColor(col); ti.setMaxLines(2);
                st.addView(ti);
                TextView ar = new TextView(a); ar.setText(s.optString("a")); ar.setTextSize(12.5f); ar.setTextColor(col2); ar.setSingleLine(true);
                st.addView(ar);
                TextView pl = new TextView(a); pl.setText("\u25B6  " + t("lc132_play")); pl.setTextSize(12f); pl.setTextColor(col); pl.setPadding(0, dp(3), 0, 0);
                st.addView(pl);
                LinearLayout.LayoutParams stl = new LinearLayout.LayoutParams(dp(170), -2); stl.leftMargin = dp(10);
                sc.addView(st, stl);
                sc.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { songTap(m.song); } });
                b.addView(sc);
            } catch (Throwable ignored) {}
        }
        if (m.text != null && m.text.length() > 0) {
            TextView tx = new TextView(a); tx.setText(m.text); tx.setTextSize(15.5f); tx.setTextColor(col);
            b.addView(tx);
        }
        TextView tm = new TextView(a);
        tm.setText(DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(m.ms)));
        tm.setTextSize(10.5f); tm.setTextColor(col2); tm.setGravity(Gravity.END);
        b.addView(tm, new LinearLayout.LayoutParams(-1, -2));
        return b;
    }

    void songTap(final String song) {
        String[] it = {t("lc132_play"), t("lc132_next"), t("lc132_queue")};
        new AlertDialog.Builder(a).setItems(it, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface x, int w) { Nv132Chat.use(song, w); }
        }).show();
    }

    void askDelete(final Nv132Chat.Msg m) {
        new AlertDialog.Builder(a).setTitle(t("lc132_del"))
                .setNegativeButton(t("ak112_cancel"), null)
                .setPositiveButton(t("ak112_ok"), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface x, int w) {
                        Nv132Chat.EX.execute(new Runnable() { public void run() {
                            final boolean ok = Nv132Chat.delete(room, m);
                            NvUtil.MAIN.post(new Runnable() { public void run() {
                                if (ok) { msgs.remove(m); render(); }
                                else Toast.makeText(a, t("lc132_fail"), Toast.LENGTH_SHORT).show();
                            }});
                        }});
                    }
                }).show();
    }

    // ------------------------------------------------------------------ send
    void sendText() {
        final String s = input.getText().toString().trim();
        if (s.length() == 0) return;
        input.setText("");
        doSend(s, null);
    }

    void songMenu() {
        String[] it = {t("lc132_now"), t("lc132_find")};
        new AlertDialog.Builder(a).setTitle(t("lc132_song")).setItems(it, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface x, int w) {
                if (w == 0) {
                    String j = Nv132Chat.currentSong();
                    if (j == null) Toast.makeText(a, t("lc132_nosong"), Toast.LENGTH_SHORT).show(); else doSend(null, j);
                } else search();
            }
        }).show();
    }

    void search() {
        final EditText q = new EditText(a);
        q.setSingleLine(true); q.setHint(t("lc132_find"));
        LinearLayout box = new LinearLayout(a); box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(q, new LinearLayout.LayoutParams(-1, -2));
        new AlertDialog.Builder(a).setTitle(t("lc132_song")).setView(box)
                .setNegativeButton(t("ak112_cancel"), null)
                .setPositiveButton(t("ak112_ok"), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface x, int w) {
                        final String s = q.getText().toString().trim();
                        if (s.length() == 0) return;
                        NvUtil.NET.execute(new Runnable() { public void run() {
                            List<NvYtm.Item> r = null;
                            try { r = NvYtm.searchSongs(s); } catch (Throwable t) { Log.w(NvCtx.TAG, "132 search", t); }
                            final List<NvYtm.Item> fr = r;
                            NvUtil.MAIN.post(new Runnable() { public void run() { results(fr); } });
                        }});
                    }
                }).show();
    }

    void results(final List<NvYtm.Item> r0) {
        if (closed) return;
        if (r0 == null || r0.isEmpty()) { Toast.makeText(a, t("lc132_net"), Toast.LENGTH_SHORT).show(); return; }
        final List<NvYtm.Item> r = new ArrayList<NvYtm.Item>();
        for (NvYtm.Item i : r0) { if (i != null && i.id != null && r.size() < 10) r.add(i); }
        String[] names = new String[r.size()];
        for (int i = 0; i < r.size(); i++) {
            NvYtm.Item it = r.get(i);
            String ar = it.artistName != null ? it.artistName : (it.subtitle != null ? it.subtitle : "");
            names[i] = it.title + (ar.length() > 0 ? "  \u2022  " + ar : "");
        }
        new AlertDialog.Builder(a).setTitle(t("lc132_song")).setItems(names, new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface x, int w) {
                NvYtm.Item it = r.get(w);
                String j = Nv132Chat.songJson(it.id, it.title, it.artistName != null ? it.artistName : it.subtitle, it.thumb);
                if (j != null) doSend(null, j);
            }
        }).show();
    }

    void doSend(final String text, final String song) {
        Nv132Chat.EX.execute(new Runnable() { public void run() {
            final String e = Nv132Chat.send(room, text, song);
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (closed) return;
                if (e != null) {
                    Toast.makeText(a, t(e), Toast.LENGTH_SHORT).show();
                    if (text != null && input.getText().length() == 0) input.setText(text);
                } else { lastNew = System.currentTimeMillis(); NvUtil.MAIN.removeCallbacks(poll); NvUtil.MAIN.postDelayed(poll, 300); }
            }});
        }});
    }
}
