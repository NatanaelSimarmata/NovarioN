package com.novarion.app.nv;

import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.06 vc43 — per-user daily AI limit (Nova 2026-12-10 15:02: 8 real AI requests per day; the ∞ account
 * = unlimited; local simple commands are free). Server counter Firestore aiuse/{u} {d, n, at} (contract in
 * WORKERS-143.md, rules 1.24 by the coordinator). d = today in the timezone locked at first login (Nv134.lockedTz,
 * same as White Holes / Runtutan). 1.07 vc44: check before the AI call, count (commit) only after a usable answer
 * (Nv144AiCount) - a failed request no longer uses one of the 8.
 *
 * Fail-open: if the counter cannot be read/written for other reasons (rules 1.24 not published yet = 403 on read,
 * network) the AI still works; the local counter (prefs ai143_d / ai143_n) still caps the phone at 8/day.
 */
final class Nv143AiUse {
    private Nv143AiUse() {}

    static final String TAG = "Nv143AiUse";
    static final String K_D = "ai143_d", K_N = "ai143_n";

    static {
        try {
            Nv105T.p("ai143_limit", "Today's AI allowance is used up (8/8). Try again tomorrow.",
                    "Jatah AI hari ini habis (8/8). Coba lagi besok.",
                    "Le quota IA du jour est épuisé (8/8). Réessayez demain.",
                    "A mai AI-keret elfogyott (8/8). Próbáld újra holnap.",
                    "本日の AI 利用回数を使い切りました (8/8)。明日またお試しください。",
                    "今天的 AI 次數已用完 (8/8),請明天再試。");
            Nv105T.p("ai143_left", "%1$s/8 left today", "Sisa %1$s/8 hari ini", "Reste %1$s/8 aujourd'hui", "Ma még %1$s/8", "本日残り %1$s/8", "今天剩餘 %1$s/8");
            Nv105T.p("ai143_inf", "∞ unlimited", "∞ tanpa batas", "∞ illimité", "∞ korlátlan", "∞ 無制限", "∞ 無限制");
        } catch (Throwable ignored) {}
    }

    static SharedPreferences sp() { return NvCtx.prefs(); }

    static boolean creator() { try { return Nv122Id.isAdmin(); } catch (Throwable t) { return false; } }

    static String today() {
        String tz = null;
        try { tz = Nv134.lockedTz(); } catch (Throwable ignored) {}
        return Nv143AiPure.day(System.currentTimeMillis(), tz);
    }

    /** Header text: "Sisa 5/8 hari ini" or "∞ tanpa batas". Main thread safe (prefs only). */
    static String label() {
        if (creator()) return Nv105T.t("ai143_inf");
        int left = Nv143AiPure.remaining(today(), sp().getString(K_D, null), sp().getInt(K_N, 0));
        return Nv105T.f("ai143_left", String.valueOf(left));
    }

    static boolean usedUpLocal() {
        if (creator()) return false;
        return Nv143AiPure.remaining(today(), sp().getString(K_D, null), sp().getInt(K_N, 0)) <= 0;
    }

    static void saveLocal(String d, int n) {
        try {
            String od = sp().getString(K_D, null); int on = sp().getInt(K_N, 0);
            if (od != null && od.equals(d) && on > n) n = on;
            sp().edit().putString(K_D, d).putInt(K_N, Math.min(Nv143AiPure.LIMIT, n)).apply();
        } catch (Throwable ignored) {}
    }

    /**
     * 1.07 vc44: CHECK before the AI call (blocking, background thread). ticket.allow=false + limit -> show ai143_limit,
     * no AI call. Nothing is counted here; call commit(ticket) ONLY after the AI returned a usable answer/function call.
     * Creator: always allowed, never reads/writes. Fail-open (no id/token, read denied/network): allowed, local only.
     */
    static Nv144AiCount.Ticket check() {
        boolean cr = creator();
        String today = today();
        Nv144AiCount.Server srv = cr ? null : server();
        Nv144AiCount.Ticket t = Nv144AiCount.check(cr, today, srv, LOCAL);
        if (t.failOpen) Log.w(TAG, "fail-open: check");
        return t;
    }

    /** 1.07 vc44: COMMIT after success: +1 on the server (rules 1.24 shape) + local cache. Never throws. */
    static void commit(Nv144AiCount.Ticket t) {
        try {
            if (t == null || t.creator || !t.allow) return;
            int r = Nv144AiCount.commit(t, t.failOpen ? null : server(), LOCAL);
            if (r == Nv144AiCount.FAIL_OPEN) Log.w(TAG, "fail-open: commit (local count only)");
            else if (r == Nv144AiCount.LIMIT_RACE) Log.i(TAG, "commit: server already at limit (answer shown, cache 8/8)");
        } catch (Throwable e) { Log.w(TAG, "commit", e); }
    }

    static final Nv144AiCount.Local LOCAL = new Nv144AiCount.Local() {
        public String d() { try { return sp().getString(K_D, null); } catch (Throwable t) { return null; } }
        public int n() { try { return sp().getInt(K_N, 0); } catch (Throwable t) { return 0; } }
        public void save(String d, int n) { saveLocal(d, n); }
    };

    /** Firestore aiuse/{u} via REST (null when no id/token -> fail-open). */
    static Nv144AiCount.Server server() {
        final String me, tok;
        try { me = Nv112Friends.me(); tok = NvFb.token(); }
        catch (Throwable t) { Log.w(TAG, "fail-open: no id/token"); return null; }
        if (me == null || me.length() == 0 || tok == null) return null;
        final String path = "/aiuse/" + me;
        return new Nv144AiCount.Server() {
            public Nv144AiCount.Doc read() {
                JSONObject g = null;
                try { g = NvFb.http("GET", NvFb.FS + path, null, null, tok); } catch (Throwable ignored) {}
                int gc = g == null ? 0 : g.optInt("_code", 200);
                if (g == null || (gc >= 300 && gc != 404)) { Log.w(TAG, "read " + gc); return Nv144AiCount.Doc.unreadable(); }
                Nv144AiCount.Doc d = Nv144AiCount.Doc.missing();
                if (gc < 300 && g.has("fields")) {
                    d.exists = true;
                    d.upd = g.optString("updateTime", null);
                    JSONObject f = g.optJSONObject("fields");
                    d.d = Nv142AiCore.str(f, "d");
                    JSONObject nv = f == null ? null : f.optJSONObject("n");
                    if (nv != null) { try { d.n = Integer.parseInt(nv.optString("integerValue", "0")); } catch (Throwable ignored) {} }
                }
                return d;
            }
            public int write(String d, int n, Nv144AiCount.Doc base) throws Exception {
                return Nv143AiUse.write(path, d, n, base != null && base.exists, base == null ? null : base.upd, tok);
            }
        };
    }

    /** One :commit: aiuse/{u} = {d, n} + at = REQUEST_TIME, guarded by the read doc's updateTime (or exists=false). */
    static int write(String path, String d, int n, boolean exists, String upd, String tok) throws Exception {
        JSONObject fields = new JSONObject()
                .put("d", new JSONObject().put("stringValue", d))
                .put("n", new JSONObject().put("integerValue", String.valueOf(n)));
        JSONObject w = new JSONObject().put("update", new JSONObject().put("name", Nv112Friends.root() + path).put("fields", fields));
        if (exists && upd != null && upd.length() > 0) w.put("currentDocument", new JSONObject().put("updateTime", upd));
        else w.put("currentDocument", new JSONObject().put("exists", false));
        w.put("updateTransforms", new JSONArray().put(new JSONObject().put("fieldPath", "at").put("setToServerValue", "REQUEST_TIME")));
        JSONObject r = NvFb.http("POST", NvFb.FS + ":commit", new JSONObject().put("writes", new JSONArray().put(w)).toString(), "application/json", tok);
        return r == null ? 0 : r.optInt("_code", 200);
    }
}
