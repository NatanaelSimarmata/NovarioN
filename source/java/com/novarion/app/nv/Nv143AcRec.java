package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.widget.Toast;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;


final class Nv143AcRec {
    private Nv143AcRec() {}

    static final String TAG = "Nv143AcRec";
    static final String K_DONE = "nv143_rec_done";
    static volatile boolean running;

    static boolean done() { try { return NvCtx.prefs().getBoolean(K_DONE, false); } catch (Throwable t) { return true; } }


    static void kick() {
        if (Nv143AcPure.RECOVERY_OFF) return;
        if (done()) return;
        if (!Nv143AcPure.REC_UID.equals(Nv143Ac.curUid())) return;
        try {
            Nv139Sync.EX.schedule(new Runnable() { public void run() { run(); } }, 6, java.util.concurrent.TimeUnit.SECONDS);
        } catch (Throwable t) { Log.w(TAG, "kick", t); }
    }

    static void toast(final String k) {
        NvUtil.MAIN.post(new Runnable() { public void run() {
            try {
                Context c = NvCtx.activity(); if (c == null) c = NvCtx.ctx();
                if (c != null) Toast.makeText(c, Nv143Ac.t(k), Toast.LENGTH_LONG).show();
            } catch (Throwable ignored) {}
        }});
    }

    static int code(JSONObject r) { return r == null ? -1 : r.optInt("_code", 200); }

    static void run() {
        if (Nv143AcPure.RECOVERY_OFF) return;
        if (running) return;
        running = true;
        try {
            String tok;
            try { tok = Nv112Friends.token(); } catch (Throwable t) { return; }
            String uid = Nv143Ac.curUid();
            String userId = null; try { userId = NvFb.p().getString("user_id", null); } catch (Throwable ignored) {}
            if (!Nv143AcPure.recoveryDue(done(), uid, userId, Nv143Ac.claims(tok))) {
                if (Nv143AcPure.REC_OLD.equals(userId)) NvCtx.prefs().edit().putBoolean(K_DONE, true).apply();
                return;
            }
            final String O = Nv143AcPure.REC_OLD, N = uid;
            long now = System.currentTimeMillis();

            JSONObject op = NvFb.http("GET", NvFb.FS + "/profiles/" + O, null, null, tok);
            if (code(op) >= 300 || op == null || !op.has("fields")) { Log.w(TAG, "old profile not readable " + code(op)); toast("ac143_rec_wait"); return; }

            JSONObject f1 = new JSONObject().put("via", Nv112Friends.sv("creator")).put("at", Nv112Friends.tv(now));
            JSONObject r1 = NvFb.http("PATCH", NvFb.FS + "/users/" + O + "/members/" + N, new JSONObject().put("fields", f1).toString(), "application/json", tok);
            if (code(r1) >= 300) { Log.w(TAG, "W1 " + code(r1)); toast("ac143_rec_wait"); return; }

            JSONObject f2 = new JSONObject().put("userId", Nv112Friends.sv(O)).put("at", Nv112Friends.tv(now));
            JSONObject r2 = NvFb.http("PATCH", NvFb.FS + "/glinks/" + N, new JSONObject().put("fields", f2).toString(), "application/json", tok);
            if (code(r2) >= 300) { Log.w(TAG, "W2 " + code(r2)); toast("ac143_rec_wait"); return; }

            JSONObject f3 = new JSONObject().put("uid", Nv112Friends.sv(O));
            JSONObject r3 = NvFb.http("PATCH", NvFb.FS + "/ids/" + java.net.URLEncoder.encode(Nv122Id.INF, "UTF-8"),
                    new JSONObject().put("fields", f3).toString(), "application/json", tok);
            if (code(r3) >= 300) { Log.w(TAG, "W3 " + code(r3)); toast("ac143_rec_wait"); return; }

            JSONObject f4 = new JSONObject().put("joined", Nv112Friends.iv(Nv143AcPure.REC_JOINED)).put("jl", new JSONObject().put("booleanValue", true));
            JSONObject r4 = NvFb.http("PATCH", NvFb.FS + "/profiles/" + O + "?updateMask.fieldPaths=joined&updateMask.fieldPaths=jl",
                    new JSONObject().put("fields", f4).toString(), "application/json", tok);
            if (code(r4) >= 300) { Log.w(TAG, "W4 " + code(r4)); toast("ac143_rec_wait"); return; }

            JSONObject sl = NvFb.http("GET", NvFb.FS + "/users/" + O + "/sync?pageSize=30", null, null, tok);
            if (code(sl) >= 300 && code(sl) != 404) { Log.w(TAG, "sync list " + code(sl)); toast("ac143_rec_wait"); return; }
            Map<String, JSONObject> parts = new HashMap<String, JSONObject>();
            long snap = 0;
            JSONArray a = sl == null ? null : sl.optJSONArray("documents");
            if (a != null) for (int i = 0; i < a.length(); i++) {
                JSONObject d = a.optJSONObject(i);
                String id = Nv112Friends.lastSeg(d.optString("name"));
                String s = Nv112Friends.fs(d, "d");
                long at = 0;
                try { at = Nv116.iso(d.getJSONObject("fields").getJSONObject("at").optString("timestampValue", null)); } catch (Throwable ignored) {}
                if (at <= 0) at = Nv116.iso(d.optString("updateTime", null));
                if (at > snap) snap = at;
                if (id != null && s != null && s.startsWith("{")) try { parts.put(id, new JSONObject(s)); } catch (Throwable ignored) {}
            }

            synchronized (Nv139Sync.LOCK) {
                Nv143Ac.forgetSync(O);
                NvFb.p().edit().putString("user_id", O).putBoolean("created_" + O, true)
                        .putBoolean("restore_done", true).putBoolean("restore_pending", false).remove("reg_user").apply();
                NvCtx.prefs().edit().remove("nv112_name_key").remove("user_name").remove("nv116_joined")
                        .putString(Nv143Ac.K_GUID, N).apply();
                Nv122Id.forgetAccount();
                Nv116.restoreFromServer(NvCtx.ctx(), O);
                if (snap > 0) Nv143Ac.resetLocal(Nv143Ac.localMs(snap));
                try { Nv139Sync.sp().edit().remove("days").commit(); Nv139Sync.EXTRA = null; } catch (Throwable ignored) {}
                try {
                    JSONObject st = parts.get("streak");
                    if (st != null) NvDs.put(NvCtx.ctx(), "streakRecoveries", st.optString("rec", ""));
                } catch (Throwable t) { Log.w(TAG, "rec", t); }
                if (!parts.isEmpty()) Nv139Sync.apply(parts);
                Nv139Sync.sp().edit().putBoolean("m_" + O, true).putLong("last", 0).commit();
                NvCtx.prefs().edit().putBoolean(K_DONE, true).apply();
            }
            try { Nv113.lastGraph = 0; NvName.dirty = true; NvFb.kick(); } catch (Throwable ignored) {}
            try { Nv114.SOC.execute(new Runnable() { public void run() { try { Nv112Friends.publish(NvCtx.ctx()); } catch (Throwable ignored) {} } }); } catch (Throwable ignored) {}
            NvUtil.MAIN.post(new Runnable() { public void run() { try { Nv112.avatarChanged(); } catch (Throwable ignored) {} } });
            Log.i(TAG, "old account restored, parts=" + parts.size());
            toast("ac143_rec_ok");
        } catch (Throwable t) { Log.w(TAG, "run", t); }
        finally { running = false; }
    }
}
