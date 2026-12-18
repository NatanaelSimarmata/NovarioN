package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.12 item 12: friends on Firebase project novarion31 (Firestore REST, same anonymous auth as NvFb).
 * Data (minimal, no YouTube data):
 *   names/{key}                 {uid}                          unique username -> user id
 *   profiles/{u}                {name, avatar, joined, streak, updatedAt}   public profile (avatar = small JPEG base64)
 *   profiles/{u}/inbox/{f}      {name, at}                     friend request from f to u
 *   profiles/{u}/friends/{f}    {name, at}                     friendship (both sides written in one commit on accept)
 * Rules: firebase/firestore.rules in the build folder (Nova publishes them in the console).
 * Every call is blocking -> background thread only. NotReady = rules not published yet / no network.
 */
final class Nv112Friends {
    private Nv112Friends() {}

    static final String TAG = NvCtx.TAG;

    static final class NotReady extends Exception { final int code; NotReady(int c) { super("fb " + c); code = c; } }

    static final class Person {
        String id, name, avatar; long joined; int streak;
        Bitmap bmp() {
            try {
                if (avatar == null || avatar.length() == 0) return null;
                byte[] b = Base64.decode(avatar, Base64.DEFAULT);
                return BitmapFactory.decodeByteArray(b, 0, b.length);
            } catch (Throwable t) { return null; }
        }
    }

    static String FS() { return NvFb.FS; }
    static String root() { String f = NvFb.FS; return f.substring(f.indexOf("projects/")); }

    static SharedPreferences p() { return NvCtx.prefs(); }

    /** 1.13 (4): NvFb.auth() returns the uid; the Firestore bearer is NvFb.token() (1.12 sent the uid -> every call 401). */
    static String token() throws NotReady {
        if (NvFb.disabled()) { Nv114.why("ks"); throw new NotReady(0); }
        String uid = null;
        try { uid = NvFb.auth(); } catch (Throwable e) { Nv114.why("-1 auth " + Nv114.exName(e)); }
        if (uid == null) { Nv114.why("-1 auth"); throw new NotReady(-1); }
        String t = null;
        try { t = NvFb.token(); } catch (Throwable ignored) {}
        if (t == null || t.length() == 0) { Nv114.why("idt"); throw new NotReady(-1); }
        return t;
    }

    /** The NovarioN user id (merged users/{id}); falls back to the anonymous uid. 1.13: read fresh every time (no cache). */
    static String me() throws NotReady {
        token();
        String uid = null;
        try { uid = NvFb.p().getString("uid", null); } catch (Throwable ignored) {}
        if (uid == null) throw new NotReady(-1);
        String id = null;
        try { id = NvDev.userId(uid); } catch (Throwable ignored) {}
        if (id == null || id.length() == 0) id = uid;
        return id;
    }

    static volatile int lastCode;

    static JSONObject call(String method, String url, JSONObject body) throws NotReady {
        String t = token();
        JSONObject r = NvFb.http(method, url, body == null ? null : body.toString(), "application/json", t);
        if (r == null) { Nv114.why("net " + method + " " + Nv114.seg(url)); throw new NotReady(-1); }
        int code = r.optInt("_code", 200);
        lastCode = code;
        if (code == 403 || code == 401 || code == 0 || code >= 500) { Nv114.why(code + " " + method + " " + Nv114.seg(url)); throw new NotReady(code); }
        return r;
    }

    static int code(JSONObject r) { return r == null ? -1 : r.optInt("_code", 200); }

    static String key(String name) {
        String n = name.trim().toLowerCase(Locale.ROOT);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n.length(); i++) {
            char ch = n.charAt(i);
            if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9') || ch == '_' || ch == '-') b.append(ch);
            else b.append('~').append(Integer.toHexString(ch));
        }
        return b.toString();
    }

    static JSONObject sv(String s) throws Exception { return new JSONObject().put("stringValue", s == null ? "" : s); }
    static JSONObject iv(long v) throws Exception { return new JSONObject().put("integerValue", String.valueOf(v)); }
    static JSONObject tv(long ms) throws Exception { return new JSONObject().put("timestampValue", NvFb.iso(ms)); }

    static String fs(JSONObject doc, String k) {
        JSONObject f = doc == null ? null : doc.optJSONObject("fields");
        JSONObject v = f == null ? null : f.optJSONObject(k);
        if (v == null) return null;
        if (v.has("stringValue")) return v.optString("stringValue");
        if (v.has("integerValue")) return v.optString("integerValue");
        return null;
    }

    static long fl(JSONObject doc, String k) { try { return Long.parseLong(fs(doc, k)); } catch (Throwable t) { return 0; } }

    static String lastSeg(String path) { return path == null ? null : path.substring(path.lastIndexOf('/') + 1); }

    // ------------------------------------------------------------------ profile
    static String thumb(Context c) {
        try {
            Bitmap b = Nv112.avatar(c);
            if (b == null) return "";
            Bitmap s = Bitmap.createScaledBitmap(b, 96, 96, true);
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            s.compress(Bitmap.CompressFormat.JPEG, 72, o);
            return Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP);
        } catch (Throwable t) { return ""; }
    }

    /** Claims the username and writes the public profile. Returns false if the name belongs to someone else. */
    static boolean publish(Context c) throws Exception {
        if (Nv115.renamePending()) return false; // 1.15: Studio reset the username -> wait for the new one
        String me = me();
        String name = Nv112.name();
        // 1.22 vc30: no usernames (names/{key}) any more - the NovarioN ID (ids/{id}) is claimed instead
        if (!Nv137Guest.isGuest()) Nv122Id.ensure(me);   // 1.00 vc37 guest: ID only after Google is linked
        // 1.16 (5): join date comes from the server and is locked (jl) - read it first, never overwrite it
        long joined = Nv116.serverJoined(me);
        JSONObject f = new JSONObject();
        f.put("name", sv(name));
        f.put("avatar", sv(thumb(c)));
        f.put("joined", iv(joined > 0 ? joined : Nv112.joined(c)));
        f.put("streak", iv(Nv112.streakDays()));
        f.put("updatedAt", tv(System.currentTimeMillis()));
        try { Nv113Social.extraFields(f); } catch (Throwable t) { log("extra", t); }
        f.put("jl", new JSONObject().put("booleanValue", true));
        try { Nv122Id.profileFields(f); } catch (Throwable t) { log("id", t); }
        try { Nv139Peer.awardField(f); } catch (Throwable t) { log("award", t); }   // 1.02 vc39 social: White Holes / letter for others
        try {
            JSONObject pr = call("PATCH", FS() + "/profiles/" + me, new JSONObject().put("fields", f));
            return code(pr) < 300;
        } catch (NotReady e0) {
            if (e0.code != 403) throw e0;
            // 1.02 vc39 social: rules 1.23 not published yet -> profile without award (rules 1.22 key list)
            if (f.has("award")) {
                f.remove("award");
                try {
                    JSONObject pr = call("PATCH", FS() + "/profiles/" + me, new JSONObject().put("fields", f));
                    if (code(pr) < 300) { Nv139Peer.awardDeniedAt = System.currentTimeMillis(); return true; }
                } catch (NotReady e) { if (e.code != 403) throw e; }
            }
            // 1.22 vc31: rules 1.20 not published yet -> Nova's profile keeps its old random ID (rules 1.19 never change nid)
            String pn = Nv122Id.prevNid;
            if (f.has("nid") && pn != null && Nv122Id.INF.equals(fs(new JSONObject().put("fields", f), "nid"))) {
                try {
                    f.put("nid", sv(pn));
                    JSONObject pr = call("PATCH", FS() + "/profiles/" + me, new JSONObject().put("fields", f));
                    if (code(pr) < 300) return true;
                } catch (NotReady e) { if (e.code != 403) throw e; }
            }
            // rules 1.19 not published yet: profile without nid / nl / nla (rules 1.17 key list)
            boolean had = false;
            for (String x : Nv122Id.NEW_FIELDS) if (f.has(x)) { f.remove(x); had = true; }
            if (had) {
                try {
                    JSONObject pr = call("PATCH", FS() + "/profiles/" + me, new JSONObject().put("fields", f));
                    return code(pr) < 300;
                } catch (NotReady e) { if (e.code != 403) throw e; }
            }
            // rules 1.17 not published yet: profile without the lock flag (rules 1.16 key list)
            f.remove("jl");
            JSONObject pr = call("PATCH", FS() + "/profiles/" + me, new JSONObject().put("fields", f));
            return code(pr) < 300;
        }
    }

    static Person profile(String id) throws Exception {
        JSONObject r = call("GET", FS() + "/profiles/" + id, null);
        if (code(r) >= 300) return null;
        Person p = new Person();
        p.id = id; p.name = fs(r, "name"); p.avatar = fs(r, "avatar");
        p.joined = fl(r, "joined"); p.streak = (int) fl(r, "streak");
        return p;
    }

    static Person findByName(String q) throws Exception {   // 1.22 vc30: by NovarioN ID
        String id = Nv122Id.find(q);
        return id == null ? null : profile(id);
    }

    // ------------------------------------------------------------------ requests / friends
    /** 0 = sent, 1 = already friends, 2 = yourself, -1 = failed. */
    static int request(String to) throws Exception {
        String me = me();
        if (to.equals(me)) return 2;
        JSONObject fr = call("GET", FS() + "/profiles/" + me + "/friends/" + to, null);
        if (code(fr) < 300) return 1;
        JSONObject f = new JSONObject().put("name", sv(Nv112.name())).put("at", tv(System.currentTimeMillis()));
        JSONObject r = call("POST", FS() + "/profiles/" + to + "/inbox?documentId=" + me, new JSONObject().put("fields", f));
        int c = code(r);
        return c < 300 || c == 409 ? 0 : -1;
    }

    static List<Person> list(String sub) throws Exception {
        String me = me();
        List<Person> out = new ArrayList<Person>();
        JSONObject r = call("GET", FS() + "/profiles/" + me + "/" + sub + "?pageSize=200", null);
        JSONArray a = r.optJSONArray("documents");
        if (a == null) return out;
        for (int i = 0; i < a.length(); i++) {
            JSONObject d = a.optJSONObject(i);
            if (d == null) continue;
            Person p = new Person();
            p.id = lastSeg(d.optString("name"));
            p.name = fs(d, "name");
            out.add(p);
        }
        return out;
    }

    static List<Person> inbox() throws Exception { return list("inbox"); }
    static List<Person> friends() throws Exception { return list("friends"); }

    static boolean accept(Person from) throws Exception {
        String me = me();
        long now = System.currentTimeMillis();
        String rt = root();
        JSONArray w = new JSONArray();
        JSONObject a = new JSONObject().put("name", rt + "/profiles/" + me + "/friends/" + from.id)
                .put("fields", new JSONObject().put("name", sv(from.name)).put("at", tv(now)));
        w.put(new JSONObject().put("update", a));
        JSONObject b = new JSONObject().put("name", rt + "/profiles/" + from.id + "/friends/" + me)
                .put("fields", new JSONObject().put("name", sv(Nv112.name())).put("at", tv(now)));
        w.put(new JSONObject().put("update", b));
        w.put(new JSONObject().put("delete", rt + "/profiles/" + me + "/inbox/" + from.id));
        JSONObject r = call("POST", FS() + ":commit", new JSONObject().put("writes", w));
        if (code(r) < 300) return true;
        // 1.13 (4): double accept (request already gone, friendship already there) counts as success
        JSONObject fr = call("GET", FS() + "/profiles/" + me + "/friends/" + from.id, null);
        return code(fr) < 300;
    }

    static boolean decline(Person from) throws Exception {
        JSONObject r = call("DELETE", FS() + "/profiles/" + me() + "/inbox/" + from.id, null);
        return code(r) < 300 || code(r) == 404;
    }

    static boolean unfriend(Person f) throws Exception {
        String me = me();
        String rt = root();
        JSONArray w = new JSONArray();
        w.put(new JSONObject().put("delete", rt + "/profiles/" + me + "/friends/" + f.id));
        w.put(new JSONObject().put("delete", rt + "/profiles/" + f.id + "/friends/" + me));
        JSONObject r = call("POST", FS() + ":commit", new JSONObject().put("writes", w));
        return code(r) < 300;
    }

    static String qrText(String me) { return "novarion://friend/" + me; }

    static String fromQr(String s) {
        if (s == null) return null;
        s = s.trim();
        String pre = "novarion://friend/";
        if (!s.startsWith(pre)) return null;
        String id = s.substring(pre.length());
        if (id.length() < 6 || id.length() > 128 || id.contains("/")) return null;
        return id;
    }

    static void log(String m, Throwable t) { Log.w(TAG, "112 friends " + m, t); }
}
