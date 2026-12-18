package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.13 items 7, 9, 10: Instagram-style follow, privacy, block, Listen Together invites and the chat mailbox
 * (Firestore REST on novarion31, Spark plan: no Functions / TTL / Storage). Layout:
 *   profiles/{u}                       + private, frame, playing, seen, invitePolicy, msgPolicy
 *   profiles/{t}/followers/{u}         {name, at}   u follows t (no approval unless t is private)
 *   profiles/{u}/following/{t}         {name, at}   mirror edge, so "Mengikuti" can be counted
 *   profiles/{t}/requests/{u}          {name, at}   follow request while t is private
 *   profiles/{u}/blocked/{x}           {name, at}
 *   profiles/{to}/invites/{from}       {name, room, at}             Dengar Bersama invite (mutuals only)
 *   profiles/{to}/mail/{id}            {from, name, text, song, ref, type, at}   mailbox: the recipient downloads + deletes
 * Mutual follow = teman. Blocking breaks both edges. All calls block -> background thread only.
 */
final class Nv113Social {
    private Nv113Social() {}

    static final String TAG = NvCtx.TAG;

    static SharedPreferences p() { return NvCtx.prefs(); }
    static String FS() { return NvFb.FS; }
    static String root() { return Nv112Friends.root(); }

    static JSONObject call(String m, String url, JSONObject body) throws Nv112Friends.NotReady { return Nv112Friends.call(m, url, body); }
    static int code(JSONObject r) { return Nv112Friends.code(r); }
    static JSONObject sv(String s) throws Exception { return Nv112Friends.sv(s); }
    static JSONObject iv(long v) throws Exception { return Nv112Friends.iv(v); }
    static JSONObject tv(long v) throws Exception { return Nv112Friends.tv(v); }
    static JSONObject bv(boolean b) throws Exception { return new JSONObject().put("booleanValue", b); }
    static String fs(JSONObject d, String k) { return Nv112Friends.fs(d, k); }
    static boolean fb(JSONObject d, String k) {
        JSONObject f = d == null ? null : d.optJSONObject("fields");
        JSONObject v = f == null ? null : f.optJSONObject(k);
        return v != null && v.optBoolean("booleanValue", false);
    }
    static long ft(JSONObject d, String k) {
        JSONObject f = d == null ? null : d.optJSONObject("fields");
        JSONObject v = f == null ? null : f.optJSONObject(k);
        if (v == null) return 0;
        if (v.has("integerValue")) { try { return Long.parseLong(v.optString("integerValue")); } catch (Throwable t) { return 0; } }
        if (v.has("timestampValue")) return parseIso(v.optString("timestampValue"));
        return 0;
    }
    static long parseIso(String s) {
        try {
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US);
            f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            return f.parse(s.substring(0, 19)).getTime();
        } catch (Throwable t) { return 0; }
    }

    // ================================================================== local settings (published in the profile)
    static boolean priv() { return p().getBoolean("nv113_private", false); }
    static boolean showStatus() { return p().getBoolean("nv113_status", true); }
    static String invitePolicy() { return p().getString("nv113_invite", "mutual"); }
    static String msgPolicy() { return p().getString("nv113_msg", "mutual"); }

    /** Extra profile fields (called by Nv112Friends.publish; PATCH without mask replaces the whole doc). */
    static void extraFields(JSONObject f) throws Exception {
        boolean pv = priv(), st = showStatus() && !pv;
        f.put("private", bv(pv));
        f.put("frame", sv(Nv113.frameOn() ? "gold" : ""));
        f.put("invitePolicy", sv(invitePolicy()));
        f.put("msgPolicy", sv(msgPolicy()));
        f.put("seen", iv(st ? System.currentTimeMillis() : 0));
        f.put("playing", sv(st ? playingNow() : ""));
        f.put("vc", iv(Nv115.VC())); // 1.15: rules only accept profiles from vc >= 18
        if (pv) { f.put("streak", iv(0)); }
        try { Nv153Acct.bioField(f); } catch (Throwable t) { Log.w(TAG, "153 bio field " + t); }   // 1.23 r2 acct: bio (rules 1.26)
    }

    static String playingNow() {
        try {
            String[] s = NvFb.currentSong();
            if (s == null || s[1] == null) return "";
            String r = s[1] + (s[2] != null && s[2].length() > 0 ? " — " + s[2] : "");
            return r.length() > 120 ? r.substring(0, 120) : r;
        } catch (Throwable t) { return ""; }
    }

    static long lastBeat; static String lastPlaying = "";

    /** Status aktivitas: seen + playing, patched with an update mask (small write, throttled). */
    static void heartbeat(boolean force) {
        try { Nv153Acct.tick(force); } catch (Throwable t) { Log.w(TAG, "153 tick " + t); }   // 1.23 r2 acct: public followed artists + bio
        try {
            long now = System.currentTimeMillis();
            boolean st = showStatus() && !priv();
            String pl = st ? playingNow() : "";
            boolean changed = !pl.equals(lastPlaying);
            if (!force && now - lastBeat < (changed ? 60000L : 150000L)) return;
            lastBeat = now; lastPlaying = pl;
            String me = Nv112Friends.me();
            JSONObject f = new JSONObject();
            f.put("seen", iv(st ? now : 0));
            f.put("playing", sv(pl));
            JSONObject r = call("PATCH", FS() + "/profiles/" + me + "?updateMask.fieldPaths=seen&updateMask.fieldPaths=playing&currentDocument.exists=true",
                    new JSONObject().put("fields", f));
            if (code(r) == 404 || code(r) == 400 || code(r) == 403) { try { Nv112Friends.publish(NvCtx.ctx()); } catch (Throwable ignored) {} }
        } catch (Nv112Friends.NotReady nr) {
            // 1.15: a profile written before 1.15 has no vc -> rules refuse the small patch -> write the full profile
            if (nr.code == 403) { try { Nv112Friends.publish(NvCtx.ctx()); } catch (Throwable ignored) {} }
        } catch (Throwable t) { Log.w(TAG, "113 beat", t); }
    }

    // ================================================================== people
    static final class Prof {
        String id, name, avatar, frame, playing; long joined, seen; int streak; boolean priv; String invitePolicy, msgPolicy;
        String nid, bio, award;   // 1.23 r2 acct: NovarioN ID (null = guest), bio, award wh/l
        boolean online() { return seen > 0 && System.currentTimeMillis() - seen < 6 * 60000L; }
        android.graphics.Bitmap bmp() {
            try {
                if (avatar == null || avatar.length() == 0) return null;
                byte[] b = android.util.Base64.decode(avatar, android.util.Base64.DEFAULT);
                return android.graphics.BitmapFactory.decodeByteArray(b, 0, b.length);
            } catch (Throwable t) { return null; }
        }
    }

    static final Map<String, Prof> CACHE = new HashMap<String, Prof>();

    static Prof prof(String id) throws Exception {
        JSONObject r = call("GET", FS() + "/profiles/" + id, null);
        if (code(r) >= 300) return null;
        Prof p = new Prof();
        p.id = id; p.name = fs(r, "name"); p.avatar = fs(r, "avatar"); p.frame = fs(r, "frame"); p.playing = fs(r, "playing");
        p.joined = ft(r, "joined"); p.seen = ft(r, "seen"); p.streak = (int) ft(r, "streak"); p.priv = fb(r, "private");
        p.invitePolicy = fs(r, "invitePolicy"); p.msgPolicy = fs(r, "msgPolicy");
        p.nid = fs(r, "nid"); p.bio = fs(r, "bio"); p.award = fs(r, "award");   // 1.23 r2 acct
        synchronized (CACHE) { CACHE.put(id, p); }
        return p;
    }

    static Prof cached(String id) { synchronized (CACHE) { return CACHE.get(id); } }

    /** 1.22 vc30: by NovarioN ID ("∞" / "inf" = Nova), no usernames any more. */
    static String findId(String q) throws Exception { return Nv122Id.find(q); }

    static final class Edge { String id, name; long at; }

    static List<Edge> list(String owner, String sub) throws Exception {
        List<Edge> out = new ArrayList<Edge>();
        String page = null;
        for (int n = 0; n < 5; n++) {
            JSONObject r = call("GET", FS() + "/profiles/" + owner + "/" + sub + "?pageSize=300" + (page != null ? "&pageToken=" + URLEncoder.encode(page, "UTF-8") : ""), null);
            if (code(r) >= 300) break;
            JSONArray a = r.optJSONArray("documents");
            if (a != null) for (int i = 0; i < a.length(); i++) {
                JSONObject d = a.optJSONObject(i);
                if (d == null) continue;
                Edge e = new Edge();
                e.id = Nv112Friends.lastSeg(d.optString("name"));
                e.name = fs(d, "name");
                e.at = ft(d, "at");
                out.add(e);
            }
            page = r.optString("nextPageToken", null);
            if (page == null || page.length() == 0) break;
        }
        return out;
    }

    static boolean exists(String path) throws Exception {
        JSONObject r = call("GET", FS() + "/" + path, null);
        return code(r) < 300;
    }

    static JSONObject edgeDoc(String path, String name, long now) throws Exception {
        return new JSONObject().put("name", root() + "/" + path)
                .put("fields", new JSONObject().put("name", sv(name == null ? "" : name)).put("at", tv(now)));
    }

    static boolean commit(JSONArray w) throws Exception {
        JSONObject r = call("POST", FS() + ":commit", new JSONObject().put("writes", w));
        return code(r) < 300;
    }

    /** 0 following, 1 requested (private), 2 yourself, 3 blocked, -1 failed. */
    static int follow(String to) throws Exception {
        try { return follow0(to); }
        catch (Nv112Friends.NotReady n) { if (n.code == 403) return 3; throw n; }
    }

    static int follow0(String to) throws Exception {
        String me = Nv112Friends.me();
        if (to.equals(me)) return 2;
        Prof t = prof(to);
        if (t == null) return -1;
        if (exists("profiles/" + me + "/blocked/" + to)) return 3;
        long now = System.currentTimeMillis();
        String nm = Nv112.name();
        if (t.priv) {
            JSONObject f = new JSONObject().put("name", sv(nm)).put("at", tv(now));
            JSONObject r = call("PATCH", FS() + "/profiles/" + to + "/requests/" + me, new JSONObject().put("fields", f));
            int c = code(r);
            return c < 300 ? 1 : (c == 403 ? 3 : -1);
        }
        JSONArray w = new JSONArray();
        w.put(new JSONObject().put("update", edgeDoc("profiles/" + to + "/followers/" + me, nm, now)));
        w.put(new JSONObject().put("update", edgeDoc("profiles/" + me + "/following/" + to, t.name, now)));
        if (commit(w)) return 0;
        // already following (create-only rules) counts as success
        return exists("profiles/" + to + "/followers/" + me) ? 0 : -1;
    }

    static boolean unfollow(String to) throws Exception {
        String me = Nv112Friends.me();
        JSONArray w = new JSONArray();
        w.put(new JSONObject().put("delete", root() + "/profiles/" + to + "/followers/" + me));
        w.put(new JSONObject().put("delete", root() + "/profiles/" + me + "/following/" + to));
        w.put(new JSONObject().put("delete", root() + "/profiles/" + to + "/requests/" + me));
        return commit(w);
    }

    /** Remove a follower of mine. */
    static boolean removeFollower(String who) throws Exception {
        String me = Nv112Friends.me();
        JSONArray w = new JSONArray();
        w.put(new JSONObject().put("delete", root() + "/profiles/" + me + "/followers/" + who));
        w.put(new JSONObject().put("delete", root() + "/profiles/" + who + "/following/" + me));
        return commit(w);
    }

    /** Approve a follow request (Mode Privat). Tolerates a second tap. */
    static boolean approve(Edge req) throws Exception {
        String me = Nv112Friends.me();
        long now = System.currentTimeMillis();
        JSONArray w = new JSONArray();
        w.put(new JSONObject().put("update", edgeDoc("profiles/" + me + "/followers/" + req.id, req.name, now)));
        w.put(new JSONObject().put("update", edgeDoc("profiles/" + req.id + "/following/" + me, Nv112.name(), now)));
        w.put(new JSONObject().put("delete", root() + "/profiles/" + me + "/requests/" + req.id));
        if (commit(w)) return true;
        return exists("profiles/" + me + "/followers/" + req.id);
    }

    static boolean declineReq(Edge req) throws Exception {
        JSONObject r = call("DELETE", FS() + "/profiles/" + Nv112Friends.me() + "/requests/" + req.id, null);
        return code(r) < 300 || code(r) == 404;
    }

    static boolean block(String x, String name) throws Exception {
        String me = Nv112Friends.me();
        long now = System.currentTimeMillis();
        JSONArray w = new JSONArray();
        w.put(new JSONObject().put("update", edgeDoc("profiles/" + me + "/blocked/" + x, name, now)));
        w.put(new JSONObject().put("delete", root() + "/profiles/" + me + "/followers/" + x));
        w.put(new JSONObject().put("delete", root() + "/profiles/" + me + "/following/" + x));
        w.put(new JSONObject().put("delete", root() + "/profiles/" + x + "/followers/" + me));
        w.put(new JSONObject().put("delete", root() + "/profiles/" + x + "/following/" + me));
        w.put(new JSONObject().put("delete", root() + "/profiles/" + me + "/requests/" + x));
        w.put(new JSONObject().put("delete", root() + "/profiles/" + me + "/invites/" + x));
        boolean ok = commit(w);
        if (ok) Nv113Chat.dropPeer(x);
        return ok;
    }

    static boolean unblock(String x) throws Exception {
        JSONObject r = call("DELETE", FS() + "/profiles/" + Nv112Friends.me() + "/blocked/" + x, null);
        return code(r) < 300 || code(r) == 404;
    }

    // ================================================================== snapshot of my graph
    static final class Graph {
        List<Edge> followers = new ArrayList<Edge>(), following = new ArrayList<Edge>(), requests = new ArrayList<Edge>(), blocked = new ArrayList<Edge>();
        Set<String> fo = new HashSet<String>(), fi = new HashSet<String>(), bl = new HashSet<String>();
        List<Edge> mutual() {
            List<Edge> m = new ArrayList<Edge>();
            for (Edge e : following) if (fo.contains(e.id) && !bl.contains(e.id)) m.add(e);
            return m;
        }
        boolean isMutual(String id) { return fo.contains(id) && fi.contains(id) && !bl.contains(id); }
    }

    static volatile Graph LAST;

    static Graph graph() throws Exception {
        String me = Nv112Friends.me();
        migrate(me);
        Graph g = new Graph();
        g.followers = list(me, "followers");
        g.following = list(me, "following");
        g.requests = list(me, "requests");
        g.blocked = list(me, "blocked");
        for (Edge e : g.followers) g.fo.add(e.id);
        for (Edge e : g.following) g.fi.add(e.id);
        for (Edge e : g.blocked) g.bl.add(e.id);
        LAST = g;
        return g;
    }

    /** 1.12 friendships -> mutual follow (my side; the friend's app does the other side). Once per user id. */
    static void migrate(String me) {
        String k = "nv113_migrated_" + me;
        if (p().getBoolean(k, false)) return;
        try {
            List<Edge> fr = list(me, "friends");
            long now = System.currentTimeMillis();
            boolean all = true;
            for (Edge f : fr) {
                JSONArray w = new JSONArray();
                w.put(new JSONObject().put("update", edgeDoc("profiles/" + f.id + "/followers/" + me, Nv112.name(), now)));
                w.put(new JSONObject().put("update", edgeDoc("profiles/" + me + "/following/" + f.id, f.name, now)));
                if (!commit(w) && !exists("profiles/" + me + "/following/" + f.id)) all = false;
            }
            if (all) p().edit().putBoolean(k, true).apply();
            Log.i(TAG, "113 migrate " + fr.size() + " friends -> follows, ok=" + all);
        } catch (Throwable t) { Log.w(TAG, "113 migrate", t); }
    }

    // ================================================================== Listen Together invites
    static final class Invite { String from, name, room; long at; }

    static boolean invite(String to, String room) throws Exception {
        String me = Nv112Friends.me();
        JSONObject f = new JSONObject().put("name", sv(Nv112.name())).put("room", sv(room)).put("at", tv(System.currentTimeMillis()));
        JSONObject r = call("PATCH", FS() + "/profiles/" + to + "/invites/" + me, new JSONObject().put("fields", f));
        return code(r) < 300;
    }

    static List<Invite> invites() throws Exception {
        String me = Nv112Friends.me();
        List<Invite> out = new ArrayList<Invite>();
        JSONObject r = call("GET", FS() + "/profiles/" + me + "/invites?pageSize=50", null);
        JSONArray a = r.optJSONArray("documents");
        if (a == null) return out;
        long now = System.currentTimeMillis();
        for (int i = 0; i < a.length(); i++) {
            JSONObject d = a.optJSONObject(i);
            if (d == null) continue;
            Invite v = new Invite();
            v.from = Nv112Friends.lastSeg(d.optString("name"));
            v.name = fs(d, "name"); v.room = fs(d, "room"); v.at = ft(d, "at");
            if (now - v.at > 3 * 3600000L) { dropInvite(v.from); continue; }   // stale (> 3 h)
            out.add(v);
        }
        return out;
    }

    static void dropInvite(String from) {
        try { call("DELETE", FS() + "/profiles/" + Nv112Friends.me() + "/invites/" + from, null); } catch (Throwable ignored) {}
    }

    // ================================================================== chat mailbox
    /** type: "msg" (text and/or song JSON) or "del" (ref = id of a delivered message to remove). Returns the doc id or null. */
    static String send(String to, String text, String song, String type, String ref) throws Exception {
        String me = Nv112Friends.me();
        long now = System.currentTimeMillis();
        String id = Long.toString(now, 36) + Long.toHexString(Double.doubleToLongBits(Math.random())).substring(0, 6);
        JSONObject f = new JSONObject();
        f.put("from", sv(me)); f.put("name", sv(Nv112.name()));
        f.put("text", sv(text == null ? "" : text)); f.put("song", sv(song == null ? "" : song));
        f.put("type", sv(type)); f.put("ref", sv(ref == null ? "" : ref)); f.put("at", tv(now));
        JSONObject r = call("POST", FS() + "/profiles/" + to + "/mail?documentId=" + id, new JSONObject().put("fields", f));
        return code(r) < 300 ? id : null;
    }

    static final class Mail { String id, from, name, text, song, type, ref; long at; }

    static List<Mail> inbox() throws Exception {
        String me = Nv112Friends.me();
        List<Mail> out = new ArrayList<Mail>();
        JSONObject r = call("GET", FS() + "/profiles/" + me + "/mail?pageSize=100", null);
        JSONArray a = r.optJSONArray("documents");
        if (a == null) return out;
        for (int i = 0; i < a.length(); i++) {
            JSONObject d = a.optJSONObject(i);
            if (d == null) continue;
            Mail m = new Mail();
            m.id = Nv112Friends.lastSeg(d.optString("name"));
            m.from = fs(d, "from"); m.name = fs(d, "name"); m.text = fs(d, "text"); m.song = fs(d, "song");
            m.type = fs(d, "type"); m.ref = fs(d, "ref"); m.at = ft(d, "at");
            out.add(m);
        }
        return out;
    }

    static boolean deleteMail(String owner, String id) {
        try {
            JSONObject r = call("DELETE", FS() + "/profiles/" + owner + "/mail/" + id, null);
            return code(r) < 300 || code(r) == 404;
        } catch (Throwable t) { return false; }
    }
}
