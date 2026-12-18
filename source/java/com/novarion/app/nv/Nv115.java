package com.novarion.app.nv;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;
import android.widget.Toast;
import org.json.JSONObject;

/**
 * NovarioN 1.15 (vc18):
 *  - new gate config/app2 {enabled, message, minVc}. Old versions (1.01-1.14) keep reading config/app,
 *    so Studio can block them all with one switch without touching 1.15+.
 *  - per-user admin flag admin/{userId} {disabled, message, renameAt} (written only by Studio).
 *  - private/{userId}: device + Google email (if linked) for Studio statistics (owner + admin only).
 * NvFb.readConfig() is replaced by a call to readConfig() here (patch115.py).
 */
final class Nv115 {
    private Nv115() {}

    /** 1.09 vc46: installed versionCode (was hardcoded 30). */
    static int VC() { return Nv135Ver.code(); }
    static String VER() { return Nv135Ver.name(); } // 1.02 vc39: real versionName (was hardcoded "1.00")
    static final String TAG = "NovarioN";
    // Indonesian defaults; NvGate translates custom messages to the app language (YtL) like 1.01.
    static final String DEF_OLD = "Versi ini sudah tidak didukung. Silakan perbarui NovarioN ke versi terbaru.";
    static final String DEF_BAN = "Akunmu dinonaktifkan oleh pengembang NovarioN.";

    static {
        try {
            Nv105T.p("nv115_ren", "Your username was reset by the NovarioN developer. Please choose a new one.",
                    "Username-mu direset oleh pengembang NovarioN. Silakan pilih username baru.",
                    "Votre nom d'utilisateur a été réinitialisé par le développeur de NovarioN. Choisissez-en un nouveau.",
                    "A felhasználóneved a NovarioN fejlesztője visszaállította. Válassz újat.",
                    "ユーザー名は NovarioN の開発者によってリセットされました。新しいユーザー名を選んでください。",
                    "你的用戶名已被 NovarioN 開發者重設,請選擇新的用戶名。");
        } catch (Throwable ignored) {}
    }

    static SharedPreferences p() { return NvFb.p(); }

    static boolean renamePending() {
        try { return p().getLong("nv115_ren_pending", 0) > 0; } catch (Throwable t) { return false; }
    }

    static String myId() {
        try {
            String uid = p().getString("uid", null);
            if (uid == null) return null;
            String id = null;
            try { id = NvDev.userId(uid); } catch (Throwable ignored) {}
            return id == null || id.length() == 0 ? uid : id;
        } catch (Throwable t) { return null; }
    }

    static JSONObject fields(JSONObject r) { return r == null ? null : r.optJSONObject("fields"); }
    static boolean fb(JSONObject f, String k, boolean d) { JSONObject v = f == null ? null : f.optJSONObject(k); return v == null ? d : v.optBoolean("booleanValue", d); }
    static String fstr(JSONObject f, String k) { JSONObject v = f == null ? null : f.optJSONObject(k); return v == null ? "" : v.optString("stringValue", ""); }
    static long flong(JSONObject f, String k) {
        JSONObject v = f == null ? null : f.optJSONObject(k);
        if (v == null) return 0;
        if (v.has("integerValue")) { try { return Long.parseLong(v.optString("integerValue")); } catch (Throwable t) { return 0; } }
        if (v.has("doubleValue")) return (long) v.optDouble("doubleValue");
        if (v.has("timestampValue")) return Nv113Social.parseIso(v.optString("timestampValue"));
        return 0;
    }

    /** Replaces NvFb.readConfig(). Same prefs as 1.01-1.14 (ks_disabled / ks_msg / ks_at) so NvGate works unchanged. */
    static void readConfig() {
        try {
            String tok = NvFb.token();
            // 1.23 r2 (task 13): config/app3 {enabled, allowVc, msg, off, offMsg} = exact-version gate (absent -> legacy app2)
            JSONObject r3 = NvFb.http("GET", NvFb.FS + "/config/app3", null, null, tok);
            if (r3 == null) return;   // network: keep the last state (like app2)
            int c3 = r3.optInt("_code", 200);
            boolean a3 = false, en3 = false, off3 = false; long allowVc = 0; String msg3 = "", offMsg3 = "";
            if (c3 < 300 && r3.has("fields")) {
                JSONObject f = fields(r3);
                a3 = true; en3 = fb(f, "enabled", false); allowVc = flong(f, "allowVc");
                msg3 = fstr(f, "msg"); off3 = fb(f, "off", false); offMsg3 = fstr(f, "offMsg");
            } else if (c3 >= 500 || c3 == 429) return;   // server trouble: keep the last state; 404/403 = no app3
            JSONObject r = NvFb.http("GET", NvFb.FS + "/config/app2", null, null, tok);
            if (r == null) return;
            int code = r.optInt("_code", 200);
            boolean en = true; String msg = ""; long minVc = 0;
            if (code < 300 && r.has("fields")) {
                JSONObject f = fields(r);
                en = fb(f, "enabled", true); msg = fstr(f, "message").trim(); minVc = flong(f, "minVc");
            } else if (code != 404) return;

            boolean ban = false; String bmsg = ""; long renameAt = 0;
            String me = myId();
            if (me != null) {
                JSONObject a = NvFb.http("GET", NvFb.FS + "/admin/" + me, null, null, tok);
                Nv157Am.admin(a);   // r6-am: mute state for chat screens
                if (a != null && a.optInt("_code", 200) < 300 && a.has("fields")) {
                    JSONObject f = fields(a);
                    ban = fb(f, "disabled", false); bmsg = fstr(f, "message").trim(); renameAt = flong(f, "renameAt");
                }
            }
            Nv153GatePure.R g = Nv153GatePure.decide(ban, bmsg, DEF_BAN, a3, en3, allowVc, msg3, off3, offMsg3, en, msg, minVc, DEF_OLD, VC());
            boolean off = g.off; String m = g.msg;
            SharedPreferences.Editor e = p().edit()
                    .putBoolean("ks_disabled", off).putString("ks_msg", m)
                    .putBoolean(Nv153Gate.P_EXACT, g.exact).putString(Nv153Gate.P_MSG, g.exactMsg)
                    .putLong("ks_at", System.currentTimeMillis()).putBoolean("nv115_banned", ban);
            if (renameAt > 0 && renameAt > p().getLong("nv115_ren_done", 0)) e.putLong("nv115_ren_pending", renameAt);
            e.apply();
            NvUtil.MAIN.post(new Runnable() { public void run() {
                try { NvGate.tick(); } catch (Throwable ignored) {}
                askRename();
            }});
            if (!off && me != null) privDoc(tok, me);
            if (!off) Nv157Am.tick(me);   // r6-am: Studio pop-ups (notices / broadcast), throttled
        } catch (Throwable t) { Log.w(TAG, "115 config " + t); }
    }

    static String gmail() {
        try {
            String g = NvCtx.prefs().getString("nv113_gmail", "");
            return g != null && g.indexOf('@') > 0 ? g : "";
        } catch (Throwable t) { return ""; }
    }

    /** private/{userId}: name, device, Google email. Rewritten at most every 6 h or when something changes. */
    static void privDoc(String tok, String me) {
        try {
            String man = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER;
            String mod = Build.MODEL == null ? "" : Build.MODEL;
            String os = "Android " + Build.VERSION.RELEASE;
            String mail = gmail();
            String name = Nv112.name();
            String sig = me + "|" + man + "|" + mod + "|" + os + "|" + mail + "|" + name + "|" + VER() + "|" + Nv116.privSig();
            long now = System.currentTimeMillis();
            if (sig.equals(p().getString("nv115_priv_sig", "")) && now - p().getLong("nv115_priv_at", 0) < 6 * 3600000L) return;
            JSONObject f = new JSONObject();
            f.put("name", sv(cut(name, 30)));
            f.put("email", sv(cut(mail, 200)));
            f.put("manufacturer", sv(cut(man, 60)));
            f.put("model", sv(cut(mod, 60)));
            f.put("os", sv(cut(os, 40)));
            f.put("sdk", new JSONObject().put("integerValue", String.valueOf(Build.VERSION.SDK_INT)));
            f.put("app", sv(VER()));
            f.put("vc", new JSONObject().put("integerValue", String.valueOf(VC())));
            String lang = ""; try { lang = NvCtx.lang(); } catch (Throwable ignored) {}
            String gl = ""; try { gl = NvCtx.gl(); } catch (Throwable ignored) {}
            f.put("lang", sv(cut(lang, 10)));
            f.put("country", sv(cut(gl, 10)));
            f.put("at", new JSONObject().put("timestampValue", NvFb.iso(now)));
            boolean ext = Nv116.privExtra(f); // 1.16 (4): supporter code + account settings (restored on a new phone)
            JSONObject r = NvFb.http("PATCH", NvFb.FS + "/private/" + me, new JSONObject().put("fields", f).toString(), "application/json", tok);
            if (ext && r != null && r.optInt("_code", 200) == 403) { // rules 1.17 not published yet
                f.remove("sc"); f.remove("set");
                r = NvFb.http("PATCH", NvFb.FS + "/private/" + me, new JSONObject().put("fields", f).toString(), "application/json", tok);
            }
            if (r != null && r.optInt("_code", 200) < 300)
                p().edit().putString("nv115_priv_sig", sig).putLong("nv115_priv_at", now).apply();
            else Log.w(TAG, "115 private " + (r == null ? "net" : r.optInt("_code")));
        } catch (Throwable t) { Log.w(TAG, "115 private " + t); }
    }

    static JSONObject sv(String s) throws Exception { return new JSONObject().put("stringValue", s == null ? "" : s); }
    static String cut(String s, int n) { if (s == null) return ""; return s.length() > n ? s.substring(0, n) : s; }

    static volatile boolean asking;

    /** Studio "Reset username": ask for a new username (name dialog), then publish the profile again. */
    static void askRename() {
        try {
            final long pend = p().getLong("nv115_ren_pending", 0);
            if (pend <= 0 || asking || p().getBoolean("ks_disabled", false)) return;
            Activity a = NvCtx.activity();
            if (a == null || a.isFinishing()) return;
            if (NvName.isShowing()) return;
            asking = true;
            // 1.22 vc30: "Reset nama" - the name is cleared, the user may type one once more (Beranda account circle)
            Nv122Id.resetByStudio();
            p().edit().putLong("nv115_ren_done", pend).remove("nv115_ren_pending").remove("nv112_name_key").apply();
            asking = false;
            Nv114.SOC.execute(new Runnable() { public void run() {
                try { Nv112Friends.publish(NvCtx.ctx()); } catch (Throwable ignored) {}
                p().edit().remove("nv115_priv_sig").apply();
            }});
        } catch (Throwable t) { asking = false; Log.w(TAG, "115 rename " + t); }
    }
}
