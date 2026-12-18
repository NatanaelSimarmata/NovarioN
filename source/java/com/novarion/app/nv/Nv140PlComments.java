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

/**
 * 1.03 vc40 worker "player": comments sheet (85% height). Pages via continuation (auto when scrolled near the end),
 * replies expand inline (their own continuation), write box at the bottom: new comment or reply ("Membalas @x").
 */
final class Nv140PlComments {
    private Nv140PlComments() {}

    static final class CPage { Nv140Yt.Page<Comment> page; }
    static Res<CPage> wrap(Res<Nv140Yt.Page<Comment>> r) {
        if (r == null) return Res.err("net", Nv140PlKit.t("pl140_err"));
        if (!r.ok || r.v == null) return Res.err(r.code, r.err);
        CPage c = new CPage(); c.page = r.v; return Res.ok(c);
    }

    static void show(Activity a, String videoId, String cont, String count) {
        new Sheet(a, videoId, cont, count);
    }

    static final class Sheet {
        final Activity a; final Nv140PlKit.Pal p; final String videoId;
        final LinearLayout list; final ScrollView sv; final EditText input; final TextView replyTag;
        final ProgressBar more;
        String cont; boolean busy; Comment replyTo; LinearLayout replyBox;
        Dialog d;

        Sheet(final Activity act, String vid, String firstCont, String count) {
            a = act; videoId = vid; cont = firstCont;
            p = Nv140PlKit.Pal.of(act);
            LinearLayout col = new LinearLayout(act);
            col.setOrientation(LinearLayout.VERTICAL);
            int pad = Nv140PlKit.dp(act, 16);
            LinearLayout head = new LinearLayout(act);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.setPadding(pad, pad / 2, pad / 2, pad / 2);
            head.addView(Nv140PlKit.tv(act, Nv140PlKit.t("pl140_comments"), 16, p.text, true));
            if (count != null) head.addView(Nv140PlKit.tv(act, "  " + count, 14, p.text2, false));
            View sp = new View(act); head.addView(sp, new LinearLayout.LayoutParams(0, 1, 1));
            Nv140PlKit.Ic x = Nv140PlKit.icon(act, "close", p.text);
            head.addView(x, new LinearLayout.LayoutParams(Nv140PlKit.dp(act, 40), Nv140PlKit.dp(act, 40)));
            col.addView(head);
            View div = new View(act); div.setBackgroundColor(p.line);
            col.addView(div, new LinearLayout.LayoutParams(-1, Math.max(1, Nv140PlKit.dp(act, 0.7f))));

            list = new LinearLayout(act);
            list.setOrientation(LinearLayout.VERTICAL);
            sv = new ScrollView(act);
            sv.addView(list);
            col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
            more = new ProgressBar(act);

            // write box
            replyTag = Nv140PlKit.tv(act, "", 12, p.text2, false);
            replyTag.setPadding(pad, pad / 3, pad, 0);
            replyTag.setVisibility(View.GONE);
            replyTag.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { setReply(null); } });
            col.addView(replyTag);
            LinearLayout wr = new LinearLayout(act);
            wr.setGravity(Gravity.CENTER_VERTICAL);
            wr.setPadding(pad, pad / 3, pad / 3, pad / 3);
            input = new EditText(act);
            input.setHint(Nv140PlKit.t("pl140_add_comment"));
            input.setTextColor(p.text); input.setHintTextColor(p.text2);
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            input.setMaxLines(4);
            wr.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
            final Nv140PlKit.Ic send = Nv140PlKit.icon(act, "send", Nv140PlKit.RED_BTN);
            send.setPadding(8, 8, 8, 8);
            wr.addView(send, new LinearLayout.LayoutParams(Nv140PlKit.dp(act, 44), Nv140PlKit.dp(act, 44)));
            col.addView(wr);

            d = Nv140PlSheet.sheet(act, col, 0.85f);
            x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignored) {} } });
            send.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { send(); } });
            sv.setOnScrollChangeListener(new View.OnScrollChangeListener() { public void onScrollChange(View v, int sx, int sy, int ox, int oy) {
                View c = sv.getChildAt(0);
                if (c != null && sy + sv.getHeight() > c.getHeight() - Nv140PlKit.dp(a, 400)) loadMore();
            }});
            loadMore();
        }

        void loadMore() {
            if (busy || cont == null) return;
            busy = true;
            final String ct = cont;
            if (more.getParent() == null) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Nv140PlKit.dp(a, 32), Nv140PlKit.dp(a, 32));
                lp.gravity = Gravity.CENTER_HORIZONTAL; lp.topMargin = lp.bottomMargin = Nv140PlKit.dp(a, 12);
                list.addView(more, lp);
            }
            Nv140PlKit.bg(new Nv140PlKit.Job<Res<CPage>>() { public Res<CPage> run() { return wrap(Nv140YtApi.comments(a, ct)); } },
                new Nv140PlKit.Done<Res<CPage>>() { public void on(Res<CPage> r) {
                    busy = false;
                    list.removeView(more);
                    if (r == null || !r.ok || r.v == null) {
                        cont = null;
                        final TextView e = Nv140PlKit.tv(a, Nv140PlKit.errText(r) + " · " + Nv140PlKit.t("pl140_retry"), 13, p.text2, false);
                        int pad = Nv140PlKit.dp(a, 16);
                        e.setPadding(pad, pad, pad, pad);
                        e.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { list.removeView(e); cont = ct; loadMore(); } });
                        list.addView(e);
                        return;
                    }
                    cont = r.v.page.cont;
                    for (Comment c : r.v.page.items) if (c != null) list.addView(item(c, false));
                    if (list.getChildCount() == 0) {
                        TextView e = Nv140PlKit.tv(a, Nv140PlKit.t("pl140_no_comments"), 13, p.text2, false);
                        e.setPadding(Nv140PlKit.dp(a, 16), Nv140PlKit.dp(a, 16), 0, 0);
                        list.addView(e);
                    }
                }});
        }

        View item(final Comment c, boolean reply) {
            int pad = Nv140PlKit.dp(a, 16);
            LinearLayout outer = new LinearLayout(a);
            outer.setOrientation(LinearLayout.VERTICAL);
            LinearLayout row = new LinearLayout(a);
            row.setPadding(reply ? pad * 3 : pad, pad / 2 + 2, pad, pad / 2);
            ImageView av = Nv140PlKit.circle(a, p.ph);
            int s = Nv140PlKit.dp(a, reply ? 26 : 36);
            row.addView(av, new LinearLayout.LayoutParams(s, s));
            Nv140PlKit.img(av, c.authorThumb, s);
            LinearLayout tx = new LinearLayout(a);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.setPadding(pad * 3 / 4, 0, 0, 0);
            String head = (c.author == null ? "" : c.author) + (c.published != null ? "  ·  " + c.published : "");
            TextView h = Nv140PlKit.lines(Nv140PlKit.tv(a, head, 12, p.text2, false), 1);
            if (c.byOwner) h.setTextColor(p.text);
            tx.addView(h);
            TextView body = Nv140PlKit.tv(a, c.text, 14, p.text, false);
            body.setPadding(0, Nv140PlKit.dp(a, 4), 0, 0);
            body.setLineSpacing(0, 1.12f);
            body.setTextIsSelectable(true);
            tx.addView(body);
            LinearLayout act = new LinearLayout(a);
            act.setGravity(Gravity.CENTER_VERTICAL);
            act.setPadding(0, Nv140PlKit.dp(a, 6), 0, 0);
            act.addView(Nv140PlKit.icon(a, c.liked ? "liked" : "like", p.text2), new LinearLayout.LayoutParams(Nv140PlKit.dp(a, 16), Nv140PlKit.dp(a, 16)));
            if (c.likes != null && c.likes.length() > 0) { TextView l = Nv140PlKit.tv(a, " " + c.likes, 12, p.text2, false); act.addView(l); }
            if (!reply || c.repliesCont == null) {
                TextView rp = Nv140PlKit.tv(a, Nv140PlKit.t("pl140_reply"), 12, p.text2, true);
                rp.setPadding(pad, Nv140PlKit.dp(a, 4), pad, Nv140PlKit.dp(a, 4));
                rp.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { setReply(c); } });
                act.addView(rp);
            }
            tx.addView(act);
            row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));
            outer.addView(row);
            if (!reply && c.id != null) outer.setContentDescription(c.id);
            if (!reply && c.replyCount > 0 && c.repliesCont != null) {
                final LinearLayout box = new LinearLayout(a);
                box.setOrientation(LinearLayout.VERTICAL);
                final TextView open = Nv140PlKit.tv(a, Nv140PlKit.f("pl140_replies", c.replyCount), 13, 0xFF3EA6FF, true);
                open.setPadding(pad * 3 + Nv140PlKit.dp(a, 4), Nv140PlKit.dp(a, 2), pad, Nv140PlKit.dp(a, 8));
                final String[] rc = {c.repliesCont};
                open.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    if (rc[0] == null) return;
                    final String ct = rc[0];
                    open.setEnabled(false);
                    Nv140PlKit.bg(new Nv140PlKit.Job<Res<CPage>>() { public Res<CPage> run() { return wrap(Nv140YtApi.comments(a, ct)); } },
                        new Nv140PlKit.Done<Res<CPage>>() { public void on(Res<CPage> r) {
                            open.setEnabled(true);
                            if (r == null || !r.ok || r.v == null) { Nv140PlKit.toast(Nv140PlKit.errText(r)); return; }
                            for (Comment x : r.v.page.items) if (x != null) box.addView(item(x, true));
                            rc[0] = r.v.page.cont;
                            if (rc[0] == null) open.setVisibility(View.GONE); else open.setText(Nv140PlKit.t("pl140_more"));
                        }});
                }});
                outer.addView(box);
                outer.addView(open);
                outer.setTag(box);
            }
            return outer;
        }

        void setReply(Comment c) {
            replyTo = c;
            if (c == null) { replyTag.setVisibility(View.GONE); input.setHint(Nv140PlKit.t("pl140_add_comment")); return; }
            replyTag.setText(Nv140PlKit.t("pl140_reply") + " " + (c.author == null ? "" : c.author) + "   ✕");
            replyTag.setVisibility(View.VISIBLE);
            input.setHint(Nv140PlKit.t("pl140_reply") + "...");
            input.requestFocus();
            try { ((android.view.inputmethod.InputMethodManager) a.getSystemService(android.content.Context.INPUT_METHOD_SERVICE)).showSoftInput(input, 0); } catch (Throwable ignored) {}
        }

        void send() {
            final String t = input.getText().toString().trim();
            if (t.length() == 0) return;
            final Comment parent = replyTo;
            input.setEnabled(false);
            Nv140PlKit.bg(new Nv140PlKit.Job<Res<Comment>>() { public Res<Comment> run() {
                    return parent == null ? Nv140YtApi.addComment(a, videoId, t) : Nv140YtApi.reply(a, parent, t);
                } },
                new Nv140PlKit.Done<Res<Comment>>() { public void on(Res<Comment> r) {
                    input.setEnabled(true);
                    if (r == null || !r.ok) { Nv140PlKit.toast(Nv140PlKit.errText(r)); return; }
                    input.setText("");
                    Comment c = r.v;
                    if (c == null) { c = new Comment(); c.text = t; c.author = "Kamu"; c.published = Nv105T.t("tx152_yt_justnow"); }
                    if (parent == null) { list.addView(item(c, false), 0); sv.smoothScrollTo(0, 0); }
                    else {
                        // into the parent's replies box when it has one, else right after the parent
                        int i = indexOf(parent);
                        View pv = i >= 0 ? list.getChildAt(i) : null;
                        if (pv != null && pv.getTag() instanceof LinearLayout) ((LinearLayout) pv.getTag()).addView(item(c, true), 0);
                        else list.addView(item(c, true), i >= 0 ? i + 1 : 0);
                    }
                    setReply(null);
                }});
        }

        int indexOf(Comment parent) {
            for (int i = 0; i < list.getChildCount(); i++) {
                View v = list.getChildAt(i);
                if (v.getContentDescription() != null && parent.id != null && parent.id.contentEquals(v.getContentDescription())) return i;
            }
            return -1;
        }
    }
}
