package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.lang.ref.WeakReference;
import java.net.URLEncoder;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.23 r6 (am) — app side of Studio 1.12 (rules 1.27, WORKERS-157b.md):
 *  1) Admin pop-up: notices/{id}/items (unread) + broadcast/* (not seen) shown as a themed card over the current screen
 *     (never in Obrolan). OK -> notices: readAt = now ms; broadcast: broadcast/{b}/seen/{authUid} {at} + remembered locally.
 *     Read from Nv115.readConfig (NvFb tick thread, already runs on start / login / back to front / every 60 s in front),
 *     throttled by Nv157AmPure.shouldCheck (10 min; 2 min after coming back to the front; at once after login / account change).
 *  2) Mute: admin/{id}.mute + muteUntil (0 = until unmuted). Cached from the admin/{id} read Nv115 already does; refreshed when
 *     a chat screen opens. While active: Chat Global + private chat input replaced by a notice, sends refused locally.
 *  Rules 1.27 not published yet -> reads/writes fail (403) -> silently nothing; never crashes.
 */
public final class Nv157Am {
    private Nv157Am() {}

    static final String TAG = "NovarioN";
    static final String K_MUTE = "am157_mute", K_UNTIL = "am157_until", K_LAST = "am157_last", K_LASTID = "am157_lastid",
            K_NREAD = "am157_nread", K_BSEEN = "am157_bseen";

    static {
        try {
            Nv105T.p("am157_head", "Message from NovarioN", "Pesan dari NovarioN", "Message de NovarioN", "Üzenet a NovarioN-tól",
                    "NovarioN からのメッセージ", "來自 NovarioN 的訊息");
            Nv105T.p("am157_ok", "OK", "OK", "OK", "OK", "OK", "確定");
            Nv105T.p("am157_muted_until", "You're muted by NovarioN until %s.", "Kamu dibisukan oleh NovarioN sampai %s.",
                    "Tu as été mis en sourdine par NovarioN jusqu'au %s.", "A NovarioN elnémított eddig: %s.",
                    "NovarioN により %s までミュートされています。", "你已被 NovarioN 禁言,直到 %s。");
            Nv105T.p("am157_muted_open", "You're muted by NovarioN until it's lifted.", "Kamu dibisukan oleh NovarioN sampai dibuka.",
                    "Tu as été mis en sourdine par NovarioN jusqu'à nouvel ordre.", "A NovarioN elnémított, amíg fel nem oldja.",
                    "NovarioN によりミュートされています(解除されるまで)。", "你已被 NovarioN 禁言,直到解除為止。");
            Nv105T.p("am157_muted_sub", "You can't send messages, but the rest of the app still works.",
                    "Kamu tidak bisa mengirim pesan, fitur lain tetap bisa dipakai.",
                    "Tu ne peux pas envoyer de messages, mais le reste de l'application fonctionne.",
                    "Üzenetet nem küldhetsz, de az alkalmazás többi része működik.",
                    "メッセージは送信できませんが、他の機能は使えます。", "你無法傳送訊息,但其他功能仍可使用。");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }
    static SharedPreferences p() { return NvCtx.prefs(); }

    // ================================================================== mute
    /** Nv115.readConfig hook: the admin/{id} response it already fetched (null = network error -> keep last state). */
    static void admin(JSONObject a) {
        try {
            if (a == null) return;
            int code = a.optInt("_code", 200);
            if (code == 404) { store(false, 0); return; }
            if (code >= 300) return;
            JSONObject f = a.optJSONObject("fields");
            store(Nv115.fb(f, "mute", false), Nv115.flong(f, "muteUntil"));
        } catch (Throwable t) { Log.w(TAG, "157am admin " + t); }
    }

    /** Fields of admin/{id} read elsewhere (Nv152Gc.adminWhy). Returns the mute text if muted now, else null. */
    static String why(JSONObject fields) {
        try {
            if (fields == null) { store(false, 0); return null; }
            store(Nv115.fb(fields, "mute", false), Nv115.flong(fields, "muteUntil"));
        } catch (Throwable ignored) {}
        return muteText();
    }

    static void store(boolean mute, long until) {
        try { p().edit().putBoolean(K_MUTE, mute).putLong(K_UNTIL, until).apply(); } catch (Throwable ignored) {}
    }

    static boolean muted() {
        try { return Nv157AmPure.muteActive(p().getBoolean(K_MUTE, false), p().getLong(K_UNTIL, 0), System.currentTimeMillis()); }
        catch (Throwable t) { return false; }
    }

    /** "Kamu dibisukan oleh NovarioN sampai …" or null when not muted. */
    static String muteText() {
        if (!muted()) return null;
        long u = p().getLong(K_UNTIL, 0);
        if (u <= 0) return t("am157_muted_open");
        String w;
        try { w = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(u)); } catch (Throwable e) { w = String.valueOf(new Date(u)); }
        return Nv105T.f("am157_muted_until", w);
    }

    /** Background thread: read admin/{id} now (chat screen opened / before a send while the cache says muted). */
    static void refreshMute() {
        try {
            String me = Nv115.myId();
            if (me == null) return;
            Nv132Chat.Res r = Nv132Chat.req("GET", Nv132Chat.FS() + "/admin/" + me, null);
            if (r.code == 404) { store(false, 0); return; }
            if (r.code >= 300) return;
            JSONObject f = r.obj().optJSONObject("fields");
            store(Nv115.fb(f, "mute", false), Nv115.flong(f, "muteUntil"));
        } catch (Throwable t) { Log.w(TAG, "157am mute " + t); }
    }

    /** Nv113Chat.send hook (background thread): mute text (shown as-is by t()) or null = go on. */
    static String block() {
        try {
            if (!muted()) return null;
            refreshMute();                // the cache said muted: confirm with the server once
            return muteText();
        } catch (Throwable t) { return null; }
    }

    /** Nv113Chat.send 403 hook: the server refused -> maybe a new mute; else the old key. */
    static String denied(String key) {
        try { refreshMute(); String m = muteText(); return m != null ? m : key; } catch (Throwable t) { return key; }
    }

    // ------------------------------------------------------------------ chat input guard
    static final List<WeakReference<Guard>> GUARDS = new ArrayList<WeakReference<Guard>>();

    static final class Guard implements Runnable {
        final WeakReference<View> input; final TextView note;
        Guard(View in, TextView n) { input = new WeakReference<View>(in); note = n; }
        public void run() { apply(this); }
    }

    /**
     * Chat screens (Nv113ChatAct.build, Nv152GcUi.build): adds the mute notice under the input row in root and swaps
     * input <-> notice by the mute state (cached at once, then refreshed from the server).
     */
    static void guard(Activity a, LinearLayout root, View inRow) {
        try {
            if (a == null || root == null || inRow == null) return;
            int card = Nv110Lib.cardC(a);
            TextView n = new TextView(a);
            n.setTextSize(13.5f); n.setTextColor(Nv111.on(card)); n.setGravity(Gravity.CENTER);
            int d = Math.round(a.getResources().getDisplayMetrics().density);
            n.setPadding(16 * d, 12 * d, 16 * d, 12 * d);
            n.setBackground(Nv110Lib.box(a, card, 18, Nv110Lib.lineC(a)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.leftMargin = lp.rightMargin = 10 * d; lp.bottomMargin = 10 * d; lp.topMargin = 6 * d;
            n.setVisibility(View.GONE);
            int idx = root.indexOfChild(inRow);
            root.addView(n, idx < 0 ? root.getChildCount() : idx + 1, lp);
            Guard g = new Guard(inRow, n);
            synchronized (GUARDS) { GUARDS.add(new WeakReference<Guard>(g)); }
            apply(g);
            refreshAsync();
        } catch (Throwable t) { Log.w(TAG, "157am guard " + t); }
    }

    /** Chat screen resumed: read admin/{id} again, then update every visible guard. */
    static void refreshAsync() {
        try {
            Nv114.SOC.execute(new Runnable() { public void run() {
                refreshMute();
                NvUtil.MAIN.post(new Runnable() { public void run() { applyAll(); } });
            }});
        } catch (Throwable ignored) {}
    }

    static void applyAll() {
        List<Guard> l = new ArrayList<Guard>();
        synchronized (GUARDS) {
            for (int i = GUARDS.size() - 1; i >= 0; i--) {
                Guard g = GUARDS.get(i).get();
                if (g == null || g.input.get() == null) GUARDS.remove(i); else l.add(g);
            }
        }
        for (Guard g : l) apply(g);
    }

    static void apply(Guard g) {
        try {
            View in = g.input.get();
            if (in == null) return;
            String m = muteText();
            NvUtil.MAIN.removeCallbacks(g);
            if (m == null) { g.note.setVisibility(View.GONE); in.setVisibility(View.VISIBLE); return; }
            g.note.setText(m + "\n" + t("am157_muted_sub"));
            g.note.setVisibility(View.VISIBLE);
            in.setVisibility(View.GONE);
            long w = Nv157AmPure.recheckIn(p().getBoolean(K_MUTE, false), p().getLong(K_UNTIL, 0), System.currentTimeMillis());
            if (w > 0) NvUtil.MAIN.postDelayed(g, w);   // a timed mute ends while the chat is open -> input comes back
        } catch (Throwable t) { Log.w(TAG, "157am apply " + t); }
    }

    // ================================================================== pop-ups
    static final Object LOCK = new Object();
    static final List<Nv157AmPure.Item> QUEUE = new ArrayList<Nv157AmPure.Item>();
    static final Set<String> QUEUED = new HashSet<String>();
    static volatile boolean showing, wasFront = true;
    static volatile WeakReference<Dialog> CUR;

    /** Nv115.readConfig hook (background thread, after the gate). me = NovarioN user id (null = not signed in). */
    static void tick(String me) {
        try {
            boolean front = false;
            try { front = NvGate.inFront(); } catch (Throwable ignored) {}
            boolean came = front && !wasFront;
            wasFront = front;
            if (me == null || p().getBoolean("ks_disabled", false)) return;
            String last = p().getString(K_LASTID, "");
            boolean changed = !me.equals(last);
            long now = System.currentTimeMillis();
            if (Nv157AmPure.shouldCheck(changed ? 0 : p().getLong(K_LAST, 0), now, changed, came)) {
                p().edit().putLong(K_LAST, now).putString(K_LASTID, me).apply();
                if (changed) synchronized (LOCK) { QUEUE.clear(); QUEUED.clear(); }   // other account: drop the old queue
                fetch(me, now);
            }
            if (front) NvUtil.MAIN.post(new Runnable() { public void run() { showNext(); } });
        } catch (Throwable t) { Log.w(TAG, "157am tick " + t); }
    }

    static Set<String> set(String k) {
        try { return new LinkedHashSet<String>(p().getStringSet(k, new HashSet<String>())); } catch (Throwable t) { return new LinkedHashSet<String>(); }
    }

    static void addId(String k, String id) {
        try {
            Set<String> s = set(k); s.add(id);
            List<String> l = Nv157AmPure.capIds(new ArrayList<String>(s), 300);
            p().edit().putStringSet(k, new HashSet<String>(l)).apply();
        } catch (Throwable ignored) {}
    }

    static String enc(String s) { try { return URLEncoder.encode(s, "UTF-8"); } catch (Throwable t) { return s; } }

    /** GET a collection, newest first; falls back to plain order if orderBy is refused (400). null on error. */
    static JSONArray list(String coll, int n) {
        try {
            Nv132Chat.Res r = Nv132Chat.req("GET", Nv132Chat.FS() + coll + "?pageSize=" + n + "&orderBy=" + enc("at desc"), null);
            if (r.code == 400) r = Nv132Chat.req("GET", Nv132Chat.FS() + coll + "?pageSize=" + n, null);
            if (r.code >= 300) return null;
            JSONArray d = r.obj().optJSONArray("documents");
            return d == null ? new JSONArray() : d;
        } catch (Throwable t) { return null; }
    }

    static Nv157AmPure.Item item(char kind, JSONObject doc) {
        JSONObject f = doc.optJSONObject("fields");
        Nv157AmPure.Item it = new Nv157AmPure.Item();
        it.kind = kind; it.id = Nv157AmPure.seg(doc.optString("name"));
        it.title = Nv157AmPure.clip(Nv115.fstr(f, "title"), 80); it.text = Nv157AmPure.clip(Nv115.fstr(f, "text"), 2000);
        it.at = Nv115.flong(f, "at"); it.until = Nv115.flong(f, "until"); it.readAt = Nv115.flong(f, "readAt");
        return it;
    }

    static void fetch(String me, long now) {
        List<Nv157AmPure.Item> add = new ArrayList<Nv157AmPure.Item>();
        Set<String> queued; synchronized (LOCK) { queued = new HashSet<String>(QUEUED); }
        // 1) private notices
        JSONArray nd = list("/notices/" + me + "/items", 30);
        if (nd != null) {
            List<Nv157AmPure.Item> all = new ArrayList<Nv157AmPure.Item>();
            for (int i = 0; i < nd.length(); i++) { JSONObject o = nd.optJSONObject(i); if (o != null) all.add(item('n', o)); }
            Set<String> lr = set(K_NREAD);
            for (Nv157AmPure.Item r : Nv157AmPure.retryRead(all, lr)) markRead(me, r.id);   // OK tapped earlier but the write failed
            add.addAll(Nv157AmPure.pickNotices(all, lr, queued, Nv157AmPure.MAX_SHOW));
        }
        // 2) broadcast (every signed-in user)
        String au = Nv152Gc.uid();
        JSONArray bd = au == null ? null : list("/broadcast", 20);
        if (bd != null) {
            List<Nv157AmPure.Item> all = new ArrayList<Nv157AmPure.Item>();
            for (int i = 0; i < bd.length(); i++) { JSONObject o = bd.optJSONObject(i); if (o != null) all.add(item('b', o)); }
            for (Nv157AmPure.Item b : Nv157AmPure.pickBroadcasts(all, now, set(K_BSEEN), queued, Nv157AmPure.MAX_SHOW)) {
                // reinstall / other phone: my seen doc already exists -> remember, don't show again
                try {
                    Nv132Chat.Res s = Nv132Chat.req("GET", Nv132Chat.FS() + "/broadcast/" + b.id + "/seen/" + au, null);
                    if (s.code < 300) { addId(K_BSEEN, b.id); continue; }
                } catch (Throwable ignored) {}
                add.add(b);
            }
        }
        if (add.isEmpty()) return;
        synchronized (LOCK) { for (Nv157AmPure.Item it : add) if (QUEUED.add(it.key())) QUEUE.add(it); }
    }

    /** Main thread: show the first queued item over the current screen (one at a time). */
    static void showNext() {
        try {
            if (showing) {
                Dialog c = CUR == null ? null : CUR.get();
                if (c != null && c.isShowing()) return;
                showing = false;   // its screen was destroyed without a dismiss callback -> show again
            }
            final Nv157AmPure.Item it;
            synchronized (LOCK) { if (QUEUE.isEmpty()) return; it = QUEUE.get(0); }
            Activity a = NvCtx.activity();
            if (a == null || a.isFinishing()) return;
            if (android.os.Build.VERSION.SDK_INT >= 17 && a.isDestroyed()) return;
            showing = true;
            if (!card(a, it)) showing = false;
        } catch (Throwable t) { showing = false; Log.w(TAG, "157am show " + t); }
    }

    static boolean card(final Activity a, final Nv157AmPure.Item it) {
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setCancelable(false); d.setCanceledOnTouchOutside(false);
        float den = a.getResources().getDisplayMetrics().density;
        int p16 = Math.round(16 * den), p8 = Math.round(8 * den);
        int card = Nv110Lib.cardC(a), fg = Nv111.on(card), fg2 = Nv111.onV(card), acc = Nv110Lib.acc() | 0xFF000000;
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Math.round(20 * den), Math.round(18 * den), Math.round(20 * den), Math.round(10 * den));
        box.setBackground(Nv110Lib.box(a, card, 24, Nv110Lib.lineC(a)));
        TextView h = new TextView(a); h.setText(t("am157_head")); h.setTextSize(12.5f); h.setTextColor(acc); h.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(h);
        if (it.title != null && it.title.length() > 0) {
            TextView ti = new TextView(a); ti.setText(it.title); ti.setTextSize(18f); ti.setTextColor(fg); ti.setTypeface(Typeface.DEFAULT_BOLD);
            ti.setPadding(0, p8, 0, 0);
            box.addView(ti);
        }
        ScrollView sv = new ScrollView(a);
        TextView tx = new TextView(a); tx.setText(it.text == null ? "" : it.text); tx.setTextSize(15f); tx.setTextColor(fg);
        tx.setLineSpacing(0, 1.12f); tx.setTextIsSelectable(true);
        sv.addView(tx);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2); sl.topMargin = p8;
        box.addView(sv, sl);
        if (it.at > 0) {
            TextView tm = new TextView(a); tm.setTextSize(11.5f); tm.setTextColor(fg2);
            try { tm.setText(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(it.at))); } catch (Throwable ignored) {}
            tm.setPadding(0, p8, 0, 0);
            box.addView(tm);
        }
        TextView ok = new TextView(a); ok.setText(t("am157_ok")); ok.setTextSize(16f); ok.setTextColor(acc); ok.setTypeface(Typeface.DEFAULT_BOLD);
        ok.setGravity(Gravity.CENTER); ok.setPadding(p16, Math.round(12 * den), p16, Math.round(12 * den));
        LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(-2, -2); ol.gravity = Gravity.END; ol.topMargin = p8;
        box.addView(ok, ol);
        final boolean[] done = {false};
        ok.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            done[0] = true;
            try { d.dismiss(); } catch (Throwable ignored) {}
        }});
        d.setOnDismissListener(new DialogInterface.OnDismissListener() { public void onDismiss(DialogInterface x) {
            showing = false;
            if (done[0]) {
                synchronized (LOCK) { QUEUE.remove(it); }
                acknowledge(it);
                NvUtil.MAIN.postDelayed(new Runnable() { public void run() { showNext(); } }, 350);
            }
            // closed without OK (screen destroyed): stays queued, shown again on the next tick
        }});
        d.setContentView(box);
        try {
            Window w = d.getWindow();
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            int sw = a.getResources().getDisplayMetrics().widthPixels, sh = a.getResources().getDisplayMetrics().heightPixels;
            w.setLayout(Math.min(sw - Math.round(32 * den), Math.round(440 * den)), ViewGroup.LayoutParams.WRAP_CONTENT);
            final int maxH = Math.round(sh * 0.55f);
            final ScrollView fsv = sv; final TextView ftx = tx;
            sv.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
                boolean fixed;
                public void onGlobalLayout() {
                    if (fixed || ftx.getHeight() <= maxH) return;
                    fixed = true;   // long text: scroll inside the card, OK stays visible
                    ViewGroup.LayoutParams l = fsv.getLayoutParams(); l.height = maxH; fsv.setLayoutParams(l);
                }
            });
        } catch (Throwable ignored) {}
        try { d.show(); CUR = new WeakReference<Dialog>(d); return true; } catch (Throwable t) { Log.w(TAG, "157am card " + t); return false; }
    }

    /** OK tapped: remember locally at once, then write readAt / seen doc in the background (failure -> retried on next check). */
    static void acknowledge(final Nv157AmPure.Item it) {
        if (it.kind == 'n') addId(K_NREAD, it.id); else addId(K_BSEEN, it.id);
        try {
            Nv114.SOC.execute(new Runnable() { public void run() {
                try {
                    if (it.kind == 'n') { String me = Nv115.myId(); if (me != null) markRead(me, it.id); }
                    else markSeen(it.id);
                } catch (Throwable t) { Log.w(TAG, "157am ack " + t); }
            }});
        } catch (Throwable ignored) {}
    }

    static JSONObject iv(long v) throws Exception { return new JSONObject().put("integerValue", String.valueOf(v)); }

    /** notices/{me}/items/{id}: update ONLY readAt (rules 1.27: affectedKeys hasOnly readAt, int). */
    static boolean markRead(String me, String id) {
        try {
            JSONObject body = new JSONObject().put("fields", new JSONObject().put("readAt", iv(System.currentTimeMillis())));
            Nv132Chat.Res r = Nv132Chat.req("PATCH", Nv132Chat.FS() + "/notices/" + me + "/items/" + id
                    + "?updateMask.fieldPaths=readAt&currentDocument.exists=true", body.toString());
            if (r.code == 404) return true;   // deleted by Studio meanwhile
            return r.code < 300;
        } catch (Throwable t) { return false; }
    }

    /** broadcast/{id}/seen/{authUid} {at:int} (create only; already there = fine). */
    static boolean markSeen(String id) {
        try {
            String au = Nv152Gc.uid();
            if (au == null) return false;
            JSONArray w = new JSONArray().put(Nv132Chat.upd("/broadcast/" + id + "/seen/" + au,
                    new JSONObject().put("at", iv(System.currentTimeMillis())), Boolean.FALSE, false));
            Nv132Chat.Res r = Nv132Chat.commit(w);
            return r.code < 300 || r.code == 409 || (r.code == 400 && r.body.contains("ALREADY_EXISTS"));
        } catch (Throwable t) { return false; }
    }
}
