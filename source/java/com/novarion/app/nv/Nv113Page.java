package com.novarion.app.nv;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.navigation.NavHostController;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function4;

/** NovarioN 1.13 items 10 + 11: NavHost content of the "obrolan" route (conversation list, animated empty state). */
public final class Nv113Page implements Function4 {
    final NavHostController nav;
    public Nv113Page(NavHostController nav) { this.nav = nav; }

    public Object invoke(Object scope, Object entry, Object composer, Object changed) {
        Nv113.obrolan(nav, (androidx.compose.runtime.Composer) composer);
        return Unit.INSTANCE;
    }

    static String t(String k) { return Nv105T.t(k); }

    static final class PageView extends FrameLayout {
        final LinearLayout col;
        final Runnable listener = new Runnable() { public void run() { reload(); } };
        long lastLoad;

        PageView(Context c) {
            super(c);
            ScrollView sv = new ScrollView(c);
            sv.setVerticalScrollBarEnabled(false);
            sv.setClipToPadding(false);
            col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
            addView(sv, new FrameLayout.LayoutParams(-1, -1));
            Nv113.start(c);
            build();
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            Nv113Chat.LISTENERS.add(listener);
            Nv113.kick();
            refreshMutuals();
        }

        @Override protected void onDetachedFromWindow() { Nv113Chat.LISTENERS.remove(listener); super.onDetachedFromWindow(); }

        void reload() {
            long now = System.currentTimeMillis();
            if (now - lastLoad < 300) return;
            lastLoad = now;
            build();
        }

        int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

        void refreshMutuals() {
            Nv114.SOC.execute(new Runnable() { public void run() {
                try { Nv113Social.graph(); } catch (Throwable ignored) {}
                NvUtil.MAIN.post(new Runnable() { public void run() { build(); } });
            }});
        }

        void build() {
            Context c = getContext();
            col.removeAllViews();
            int top = 0;
            try { top = getRootWindowInsets() != null ? getRootWindowInsets().getSystemWindowInsetTop() : dp(24); } catch (Throwable t) { top = dp(24); }
            col.setPadding(dp(18), top + dp(64), dp(18), dp(220));
            if (Nv137Guest.isGuest()) { Nv120.Th gt = Nv120.th(c); col.addView(Nv137Guest.lockedView(c, Nv137Guest.chat(), gt.fg, gt.fg2, gt.acc, gt.onAcc)); return; }   // 1.00 vc37 guest
            int page = Nv110Lib.pageC(c), fg = Nv111.on(page), fg2 = Nv111.onV(page), card = Nv110Lib.cardC(c), cfg = Nv111.on(card), cfg2 = Nv111.onV(card);
            int acc = Nv110Lib.acc() | 0xFF000000;

            LinearLayout hd = new LinearLayout(c);
            hd.setGravity(Gravity.CENTER_VERTICAL);
            TextView ti = new TextView(c); ti.setText(t("ch113_title")); ti.setTextSize(28f); ti.setTypeface(Typeface.DEFAULT_BOLD); ti.setTextColor(fg);
            hd.addView(ti, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView fb = pill(c, "+  " + t("ch113_find"), acc, Nv111.on(acc));
            fb.setOnClickListener(new OnClickListener() { public void onClick(android.view.View v) { openFind(v.getContext()); } });
            hd.addView(fb);
            col.addView(hd);
            try { col.addView(Nv152Gc.entry(c)); } catch (Throwable ignored) {}   // 1.23 C10: Chat Global (pinned)

            // mutual avatars row
            Nv113Social.Graph g = Nv113Social.LAST;
            List<Nv113Social.Edge> mu = g == null ? null : g.mutual();
            if (mu != null && !mu.isEmpty()) {
                TextView mt = new TextView(c); mt.setText(t("ch113_mutual")); mt.setTextColor(fg2); mt.setTextSize(13.5f);
                mt.setPadding(0, dp(18), 0, dp(8));
                col.addView(mt);
                HorizontalScrollView hs = new HorizontalScrollView(c);
                hs.setHorizontalScrollBarEnabled(false);
                LinearLayout row = new LinearLayout(c);
                for (final Nv113Social.Edge e : mu) {
                    LinearLayout it = new LinearLayout(c);
                    it.setOrientation(LinearLayout.VERTICAL);
                    it.setGravity(Gravity.CENTER_HORIZONTAL);
                    final Nv112.Round r = new Nv112.Round(c, false);
                    r.forName = e.name == null ? "?" : e.name;
                    face(r, e.id);
                    it.addView(r, new LinearLayout.LayoutParams(dp(56), dp(56)));
                    TextView n = new TextView(c); n.setText(r.forName); n.setTextSize(12f); n.setTextColor(fg); n.setSingleLine(true);
                    n.setMaxWidth(dp(70)); n.setEllipsize(android.text.TextUtils.TruncateAt.END); n.setPadding(0, dp(4), 0, 0);
                    it.addView(n);
                    it.setOnClickListener(new OnClickListener() { public void onClick(android.view.View v) { Nv113ChatAct.open(v.getContext(), e.id, e.name); } });
                    it.setOnLongClickListener(new android.view.View.OnLongClickListener() { public boolean onLongClick(android.view.View v) { Nv153AcctProf.open(v.getContext(), e.id, e.name); return true; } });   // 1.23 r2 acct: profile
                    LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(dp(72), -2);
                    row.addView(it, il);
                }
                hs.addView(row);
                col.addView(hs);
            }

            List<Nv113Chat.Peer> ps;
            try { ps = Nv113Chat.peers(); } catch (Throwable t) { ps = java.util.Collections.emptyList(); }
            Nv113.unread = Nv113.safeUnread() > 0;
            if (ps.isEmpty()) { empty(c, fg, fg2, acc, mu == null || mu.isEmpty()); return; }
            android.view.View sp = new android.view.View(c);
            col.addView(sp, new LinearLayout.LayoutParams(1, dp(14)));
            for (final Nv113Chat.Peer p : ps) {
                LinearLayout r = new LinearLayout(c);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(dp(12), dp(10), dp(12), dp(10));
                r.setBackground(Nv110Lib.box(c, card, 18, Nv110Lib.lineC(c)));
                Nv112.Round av = new Nv112.Round(c, false);
                av.forName = p.name == null ? "?" : p.name;
                face(av, p.id);
                av.setOnClickListener(new OnClickListener() { public void onClick(android.view.View v) { Nv153AcctProf.open(v.getContext(), p.id, p.name); } });   // 1.23 r2 acct: photo = profile, row = chat
                r.addView(av, new LinearLayout.LayoutParams(dp(48), dp(48)));
                LinearLayout tx = new LinearLayout(c);
                tx.setOrientation(LinearLayout.VERTICAL);
                LinearLayout top1 = new LinearLayout(c);
                TextView n = new TextView(c); n.setText(av.forName); n.setTextSize(16f); n.setTypeface(Typeface.DEFAULT_BOLD); n.setTextColor(cfg); n.setSingleLine(true);
                top1.addView(n, new LinearLayout.LayoutParams(0, -2, 1f));
                if (p.pinned) {   // r22 task 13: flag = pinned chat (pinned chats sort first)
                    TextView fl = new TextView(c); fl.setText("\u2691"); fl.setTextSize(14f); fl.setTextColor(acc);
                    fl.setContentDescription(t("ch178_pinned")); fl.setPadding(0, 0, dp(6), 0);
                    top1.addView(fl);
                }
                TextView tm = new TextView(c); tm.setText(when(p.last)); tm.setTextSize(12f); tm.setTextColor(p.unread > 0 ? acc : cfg2);
                top1.addView(tm);
                tx.addView(top1);
                LinearLayout bot = new LinearLayout(c);
                bot.setGravity(Gravity.CENTER_VERTICAL);
                TextView lt = new TextView(c); lt.setText(p.lastText); lt.setTextSize(13.5f); lt.setTextColor(cfg2); lt.setSingleLine(true); lt.setEllipsize(android.text.TextUtils.TruncateAt.END);
                bot.addView(lt, new LinearLayout.LayoutParams(0, -2, 1f));
                if (p.unread > 0) {
                    TextView b = new TextView(c); b.setText(p.unread > 99 ? "99+" : String.valueOf(p.unread)); b.setTextSize(11f); b.setTypeface(Typeface.DEFAULT_BOLD);
                    b.setTextColor(0xFFFFFFFF); b.setGravity(Gravity.CENTER); b.setPadding(dp(7), dp(1), dp(7), dp(2));
                    GradientDrawable bg = new Nv225Gd(); bg.setColor(0xFFE53935); bg.setCornerRadius(dp(10)); b.setBackground(bg);
                    bot.addView(b);
                }
                tx.addView(bot);
                LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = dp(12);
                r.addView(tx, tl);
                r.setOnClickListener(new OnClickListener() { public void onClick(android.view.View v) { Nv113ChatAct.open(v.getContext(), p.id, p.name); } });
                r.setOnLongClickListener(new android.view.View.OnLongClickListener() { public boolean onLongClick(android.view.View v) {
                    try { boolean now = Nv113Chat.togglePin(p.id);
                        android.widget.Toast.makeText(v.getContext(), t(now ? "ch178_pinned" : "ch178_unpin"), android.widget.Toast.LENGTH_SHORT).show();
                    } catch (Throwable ignored) {}
                    build();
                    return true;
                }});   // r22 task 13: long-press a chat to pin/unpin
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.bottomMargin = dp(8);
                col.addView(r, rl);
            }
        }

        void empty(Context c, int fg, int fg2, int acc, boolean noFriends) {
            Anim a = new Anim(c, acc);
            LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, dp(200)); al.topMargin = dp(28);
            col.addView(a, al);
            TextView h = new TextView(c); h.setText(t("ch113_empty")); h.setTextSize(21f); h.setTypeface(Typeface.DEFAULT_BOLD); h.setTextColor(fg); h.setGravity(Gravity.CENTER);
            h.setPadding(0, dp(12), 0, 0);
            col.addView(h);
            TextView d = new TextView(c); d.setText(t("ch113_empty_d")); d.setTextSize(14.5f); d.setTextColor(fg2); d.setGravity(Gravity.CENTER);
            d.setPadding(dp(16), dp(8), dp(16), 0);
            col.addView(d);
            if (noFriends) {
                TextView b = pill(c, t("ch113_find"), acc, Nv111.on(acc));
                b.setPadding(dp(28), dp(13), dp(28), dp(13));
                b.setOnClickListener(new OnClickListener() { public void onClick(android.view.View v) { openFind(v.getContext()); } });
                LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2); bl.gravity = Gravity.CENTER_HORIZONTAL; bl.topMargin = dp(20);
                col.addView(b, bl);
            }
        }

        TextView pill(Context c, String s, int bg, int fgc) {
            TextView b = new TextView(c); b.setText(s); b.setTextSize(14f); b.setTypeface(Typeface.DEFAULT_BOLD); b.setTextColor(fgc); b.setGravity(Gravity.CENTER);
            b.setPadding(dp(16), dp(9), dp(16), dp(9));
            GradientDrawable g = new Nv225Gd(); g.setColor(bg); g.setCornerRadius(dp(22)); b.setBackground(g);
            return b;
        }

        static String when(long at) {
            if (at <= 0) return "";
            long d = System.currentTimeMillis() - at;
            Date dt = new Date(at);
            if (d < 20 * 3600000L) return DateFormat.getTimeInstance(DateFormat.SHORT).format(dt);
            return DateFormat.getDateInstance(DateFormat.SHORT).format(dt);
        }

        void face(final Nv112.Round r, final String id) {
            Nv113Social.Prof cp = Nv113Social.cached(id);
            if (cp != null) { r.bmp = cp.bmp(); r.gold = "gold".equals(cp.frame); r.online = cp.online(); return; }
            Nv114.SOC.execute(new Runnable() { public void run() {
                try {
                    final Nv113Social.Prof p = Nv113Social.prof(id);
                    if (p == null) return;
                    final android.graphics.Bitmap b = p.bmp();
                    NvUtil.MAIN.post(new Runnable() { public void run() { r.bmp = b; r.gold = "gold".equals(p.frame); r.online = p.online(); r.invalidate(); } });
                } catch (Throwable ignored) {}
            }});
        }
    }

    static void openFind(Context c) {
        if (Nv137Guest.block(c, Nv137Guest.friends())) return;   // 1.00 vc37 guest
        try {
            Intent i = new Intent(c, Nv112Akun.class);
            i.putExtra("find", true);
            if (!(c instanceof android.app.Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Throwable t) { Log.w(NvCtx.TAG, "113 find", t); }
    }

    /** Item 11: two chat bubbles + floating music notes in the theme accent. */
    static final class Anim extends android.view.View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final int acc;
        final long t0 = System.currentTimeMillis();
        Anim(Context c, int acc) { super(c); this.acc = acc; }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), s = Math.min(w, h) / 200f;
            float ph = ((System.currentTimeMillis() - t0) % 4000L) / 4000f;
            float cx = w / 2f, cy = h / 2f;
            double tw = Math.PI * 2;
            int a2 = Nv111.mix(acc, 0xFFFFFFFF, 0.45f);
            // glow
            p.setColor((acc & 0x00FFFFFF) | 0x22000000);
            c.drawCircle(cx, cy, 86 * s * (1f + 0.04f * (float) Math.sin(ph * tw)), p);
            // bubble 1 (left, accent)
            float b1 = (float) Math.sin(ph * tw) * 5 * s;
            bubble(c, cx - 58 * s, cy - 44 * s + b1, 82 * s, 54 * s, acc, false, s);
            // bubble 2 (right, light)
            float b2 = (float) Math.sin(ph * tw + 2.1) * 5 * s;
            bubble(c, cx - 14 * s, cy + 4 * s + b2, 78 * s, 50 * s, a2, true, s);
            // dots inside bubble 1 (typing)
            for (int i = 0; i < 3; i++) {
                float k = (float) Math.max(0, Math.sin(ph * tw * 2 - i * 0.9));
                p.setColor(Nv111.on(acc));
                c.drawCircle(cx - 38 * s + i * 20 * s, cy - 17 * s + b1 - k * 4 * s, 4.5f * s, p);
            }
            // note inside bubble 2
            note(c, cx + 24 * s, cy + 36 * s + b2, 1.0f * s, Nv111.on(a2), 255);
            // floating notes
            for (int i = 0; i < 4; i++) {
                float q = (ph + i * 0.25f) % 1f;
                float x = cx + (float) Math.sin(i * 1.7 + q * 3) * 80 * s + (i % 2 == 0 ? -10 : 30) * s;
                float y = cy + 70 * s - q * 150 * s;
                int alpha = (int) (255 * Math.sin(q * Math.PI));
                note(c, x, y, (0.7f + 0.15f * i) * s, i % 2 == 0 ? acc : a2, alpha);
            }
            postInvalidateOnAnimation();
        }
        void bubble(Canvas c, float x, float y, float bw, float bh, int col, boolean right, float s) {
            p.setColor(col);
            RectF r = new RectF(x, y, x + bw, y + bh);
            c.drawRoundRect(r, 18 * s, 18 * s, p);
            Path t = new Path();
            if (right) { t.moveTo(x + bw - 22 * s, y + bh - 2); t.lineTo(x + bw - 4 * s, y + bh + 14 * s); t.lineTo(x + bw - 8 * s, y + bh - 2); }
            else { t.moveTo(x + 14 * s, y + bh - 2); t.lineTo(x + 6 * s, y + bh + 14 * s); t.lineTo(x + 30 * s, y + bh - 2); }
            t.close();
            c.drawPath(t, p);
        }
        void note(Canvas c, float x, float y, float s, int col, int alpha) {
            p.setColor((col & 0x00FFFFFF) | (Math.max(0, Math.min(255, alpha)) << 24));
            c.drawOval(new RectF(x - 9 * s, y - 6 * s, x + 5 * s, y + 6 * s), p);
            c.drawRect(x + 2 * s, y - 26 * s, x + 5 * s, y, p);
            Path f = new Path();
            f.moveTo(x + 5 * s, y - 26 * s); f.quadTo(x + 16 * s, y - 20 * s, x + 14 * s, y - 10 * s); f.quadTo(x + 12 * s, y - 17 * s, x + 5 * s, y - 18 * s);
            f.close();
            c.drawPath(f, p);
        }
    }
}
