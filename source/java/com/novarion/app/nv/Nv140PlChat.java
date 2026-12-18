package com.novarion.app.nv;

import android.app.Activity;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.novarion.app.nv.Nv140Yt.*;
import java.util.HashSet;
import java.util.Set;

/**
 * 1.03 vc40 worker "player": live chat panel under the player during a livestream.
 * Polls Nv140YtApi.liveChat(cont) every pollMs (clamped 1–10 s), dedupes by id, keeps the last 200 messages,
 * auto-scrolls only when the user is already at the bottom. Send box via sendChat(sendParams); when YouTube gives
 * no sendParams the box is disabled and sendBlockedReason (or a generic text) is shown.
 */
final class Nv140PlChat {
    static final int MAX = 200;
    final Activity a; final Nv140PlKit.Pal p;
    final LinearLayout view, list; final ScrollView sv;
    final EditText input; final Nv140PlKit.Ic send; final TextView status;
    String cont, sendParams;
    boolean stopped, busy;
    final Set<String> seen = new HashSet<String>();
    final Runnable poll = new Runnable() { public void run() { fetch(); } };

    Nv140PlChat(Activity act, Nv140PlKit.Pal pal, String firstCont) {
        a = act; p = pal; cont = firstCont;
        view = new LinearLayout(act);
        view.setOrientation(LinearLayout.VERTICAL);
        int pad = Nv140PlKit.dp(act, 12);
        LinearLayout head = new LinearLayout(act);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(pad, pad / 2, pad, pad / 2);
        head.addView(Nv140PlKit.tv(act, Nv140PlKit.t("pl140_chat"), 15, p.text, true));
        View sp = new View(act); head.addView(sp, new LinearLayout.LayoutParams(0, 1, 1));
        status = Nv140PlKit.tv(act, "", 12, p.text2, false);
        head.addView(status);
        view.addView(head);
        View div = new View(act); div.setBackgroundColor(p.line);
        view.addView(div, new LinearLayout.LayoutParams(-1, Math.max(1, Nv140PlKit.dp(act, 0.7f))));
        list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, pad / 2, 0, pad / 2);
        sv = new ScrollView(act);
        sv.addView(list);
        view.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout wr = new LinearLayout(act);
        wr.setGravity(Gravity.CENTER_VERTICAL);
        wr.setPadding(pad, 0, pad / 3, 0);
        wr.setBackgroundColor(p.sheet);
        input = new EditText(act);
        input.setHint(Nv140PlKit.t("pl140_chat_hint"));
        input.setTextColor(p.text); input.setHintTextColor(p.text2);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        wr.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
        send = Nv140PlKit.icon(act, "send", Nv140PlKit.RED_BTN);
        wr.addView(send, new LinearLayout.LayoutParams(Nv140PlKit.dp(act, 44), Nv140PlKit.dp(act, 44)));
        view.addView(wr);
        input.setEnabled(false); send.setEnabled(false); send.setAlpha(0.4f);
        send.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { doSend(); } });
        if (cont == null) status.setText(Nv140PlKit.t("pl140_err"));
    }

    void start() { if (cont != null) fetch(); }

    void stop() { stopped = true; view.removeCallbacks(poll); }

    boolean atBottom() {
        View c = sv.getChildAt(0);
        return c == null || sv.getScrollY() + sv.getHeight() >= c.getHeight() - Nv140PlKit.dp(a, 48);
    }

    void fetch() {
        if (stopped || busy || cont == null) return;
        busy = true;
        final String ct = cont;
        Nv140PlKit.bg(new Nv140PlKit.Job<Res<ChatPage>>() { public Res<ChatPage> run() { return Nv140YtApi.liveChat(a, ct); } },
            new Nv140PlKit.Done<Res<ChatPage>>() { public void on(Res<ChatPage> r) {
                busy = false;
                if (stopped) return;
                long next = 5000;
                if (r == null || !r.ok || r.v == null) {
                    status.setText(Nv140PlKit.errText(r));
                    if (r != null && "todo".equals(r.code)) return;   // API not available: stop polling
                    next = 8000;
                } else {
                    ChatPage cp = r.v;
                    status.setText("");
                    if (cp.cont != null) cont = cp.cont;
                    sendParams = cp.sendParams;
                    boolean canSend = sendParams != null;
                    input.setEnabled(canSend); send.setEnabled(canSend); send.setAlpha(canSend ? 1f : 0.4f);
                    if (!canSend) input.setHint(cp.sendBlockedReason != null && cp.sendBlockedReason.length() > 0 ? cp.sendBlockedReason : Nv140PlKit.t("pl140_chat_off"));
                    else input.setHint(Nv140PlKit.t("pl140_chat_hint"));
                    boolean stick = atBottom();
                    for (ChatMsg m : cp.items) {
                        if (m == null) continue;
                        if (m.id != null && !seen.add(m.id)) continue;
                        list.addView(row(m));
                    }
                    while (list.getChildCount() > MAX) list.removeViewAt(0);
                    if (seen.size() > 2000) seen.clear();
                    if (stick) sv.post(new Runnable() { public void run() { sv.fullScroll(View.FOCUS_DOWN); } });
                    next = Math.max(1000, Math.min(10000, cp.pollMs > 0 ? cp.pollMs : 3000));
                    if (cp.cont == null) { status.setText(Nv105T.t("tx152_yt_chatend")); return; }
                }
                view.postDelayed(poll, next);
            }});
    }

    View row(ChatMsg m) {
        int pad = Nv140PlKit.dp(a, 12);
        LinearLayout r = new LinearLayout(a);
        r.setPadding(pad, Nv140PlKit.dp(a, 4), pad, Nv140PlKit.dp(a, 4));
        if (m.superChat) r.setBackground(Nv140PlKit.round(0x33FFC107, Nv140PlKit.dp(a, 6)));
        ImageView av = Nv140PlKit.circle(a, p.ph);
        int s = Nv140PlKit.dp(a, 24);
        r.addView(av, new LinearLayout.LayoutParams(s, s));
        Nv140PlKit.img(av, m.authorThumb, s);
        SpannableStringBuilder b = new SpannableStringBuilder();
        String name = m.author == null ? "" : m.author;
        b.append(name);
        int col = m.owner ? 0xFFFFD600 : m.moderator ? 0xFF5E84F1 : m.member ? 0xFF2BA640 : p.text2;
        b.setSpan(new ForegroundColorSpan(col), 0, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        b.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 0, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (m.superChat && m.amount != null) b.append("  ").append(m.amount);
        b.append("  ").append(m.text == null ? "" : m.text);
        TextView t = Nv140PlKit.tv(a, "", 13, p.text, false);
        t.setText(b);
        t.setPadding(Nv140PlKit.dp(a, 8), Nv140PlKit.dp(a, 3), 0, 0);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        return r;
    }

    void doSend() {
        final String t = input.getText().toString().trim();
        final String sp = sendParams;
        if (t.length() == 0 || sp == null) return;
        input.setEnabled(false);
        Nv140PlKit.bg(new Nv140PlKit.Job<Res<Boolean>>() { public Res<Boolean> run() { return Nv140YtApi.sendChat(a, sp, t); } },
            new Nv140PlKit.Done<Res<Boolean>>() { public void on(Res<Boolean> r) {
                input.setEnabled(sendParams != null);
                if (r == null || !r.ok) { Nv140PlKit.toast(Nv140PlKit.errText(r)); return; }
                input.setText("");
                // the sent message comes back through the next poll; poll sooner
                view.removeCallbacks(poll);
                if (!busy) view.postDelayed(poll, 800);
            }});
    }
}
