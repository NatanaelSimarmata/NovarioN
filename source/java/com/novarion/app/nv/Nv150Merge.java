package com.novarion.app.nv;

import android.content.SharedPreferences;
import android.util.Log;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.13 vc50 — ONE-TIME merge of Nova's old account library into his current ∞ account
 * (Nova 2026-12-11 16:35 "Boleh").
 * Old NovarioN user = k7q07pI09oRtBASJck5usIyWaeA2 (profile + users/{old} doc gone, users/{old}/sync still there).
 * Rules 1.24 (already published): THE CREATORS account may create users/{old}/members/{myUid} {via:'creator', at},
 * after which isMember(old) lets it READ users/{old}/sync. Nothing else is written to the old user; nothing is deleted.
 * Merge = UNION through the existing Nv139Sync.apply (liked union, playlists same id -> missing songs appended after the
 * current order / new id -> added, artists/albums bookmark union, history events not yet present, Teratas missing play
 * time), with two guards so the CURRENT Runtutan is kept exactly:
 *  - the old "streak" part is not applied (no old listening days / recoveries);
 *  - old history/Teratas events are only inserted on days that already are listening days on this phone.
 * Flag merged_k7q (own nv139sync prefs, not in Cadangkan) is set only after success; failures retry next start.
 * Then the normal sync uploads the merged library (caps: history 137, Teratas 70).
 */
public final class Nv150Merge {
    private Nv150Merge() {}

    static final String TAG = "Nv150Merge";
    static final String OLD = "k7q07pI09oRtBASJck5usIyWaeA2";
    static final String K = "merged_k7q";

    static int code(JSONObject r) { return r == null ? -1 : r.optInt("_code", 200); }

    /** From Nv139Sync.mergeIfNeeded (EX thread, inside Nv139Sync.LOCK) once this install merged its own account. */
    static void run(String me) {
        try {
            SharedPreferences p = Nv139Sync.sp();
            if (p.getBoolean(K, false)) return;
            if (me == null || OLD.equals(me)) return;
            if (Nv137Guest.isGuest() || !Nv122Id.isAdmin()) return;      // only the ∞ / creator account
            String tok;
            try { tok = Nv112Friends.token(); } catch (Throwable t) { return; }
            String uid = Nv143Ac.curUid();
            if (uid == null) return;
            long now = System.currentTimeMillis();
            // 1) become member of the old user (rules 1.24 creator path: only via + at)
            JSONObject f1 = new JSONObject().put("via", Nv112Friends.sv("creator")).put("at", Nv112Friends.tv(now));
            JSONObject r1 = NvFb.http("PATCH", NvFb.FS + "/users/" + OLD + "/members/" + uid, new JSONObject().put("fields", f1).toString(), "application/json", tok);
            if (code(r1) >= 300) { Log.w(TAG, "member " + code(r1)); return; }
            // 2) read the old sync parts
            JSONObject sl = NvFb.http("GET", NvFb.FS + "/users/" + OLD + "/sync?pageSize=30", null, null, tok);
            int c = code(sl);
            if (c >= 300 && c != 404) { Log.w(TAG, "sync list " + c); return; }
            Map<String, JSONObject> parts = new HashMap<String, JSONObject>();
            JSONArray a = sl == null ? null : sl.optJSONArray("documents");
            if (a != null) for (int i = 0; i < a.length(); i++) {
                JSONObject d = a.optJSONObject(i);
                String id = Nv112Friends.lastSeg(d.optString("name"));
                String s = Nv112Friends.fs(d, "d");
                if (id != null && s != null && s.startsWith("{")) try { parts.put(id, new JSONObject(s)); } catch (Throwable ignored) {}
            }
            // 3) keep the current Runtutan: no old streak part, no events on days that aren't listening days yet
            parts.remove("streak");
            Set<Long> days = new HashSet<Long>();
            for (String[] r : Nv120.q("SELECT DISTINCT timestamp / 86400000 FROM event")) days.add(Nv139Sync.l(r[0]));
            JSONObject hp = parts.get("hist");
            if (hp != null && hp.optJSONArray("hist") != null) {
                JSONArray in = hp.optJSONArray("hist"), out = new JSONArray();
                for (int i = 0; i < in.length(); i++) {
                    JSONArray x = in.optJSONArray(i);
                    if (x != null && days.contains(Math.floorDiv(x.optLong(1, 0), 86400000L))) out.put(x);
                }
                hp.put("hist", out);
            }
            JSONObject tp = parts.get("top");
            if (tp != null && tp.optJSONArray("top") != null) {
                JSONArray in = tp.optJSONArray("top"), out = new JSONArray();
                for (int i = 0; i < in.length(); i++) {
                    JSONArray x = in.optJSONArray(i);
                    if (x != null && days.contains(Math.floorDiv(x.optLong(3, 0), 86400000L))) out.put(x);
                }
                tp.put("top", out);
            }
            if (!parts.isEmpty()) Nv139Sync.apply(parts);
            p.edit().putBoolean(K, true).putLong("last", 0).commit();
            Nv139Sync.later(15000);   // upload the merged library soon
            Log.i(TAG, "old account merged, parts=" + parts.keySet());
        } catch (Throwable t) { Log.w(TAG, "run", t); }
    }
}
