package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.InputFilter;
import android.text.InputType;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.Locale;
import org.json.JSONObject;

/**
 * NovarioN 1.22 vc30 task 8+9 (Nova 2026-12-08 21:30–21:55): name + NovarioN ID.
 *  - No name step after login and no username: new accounts start without a name and show "Pengguna <ID>".
 *  - The name is typed once by tapping the account circle on Beranda (warning + confirm) and is then locked forever
 *    (existing names are locked too). Only THE CREATORS can reset it (Studio "Reset username" -> admin/{u}.renameAt).
 *  - Free text 1..30 characters (spaces, symbols, duplicates OK) but never containing one of the 31 blocked names.
 *  - Every account gets a random 9-digit ID (ids/{id} -> {uid}, create-only, retried on collision); Nova's account = "∞".
 *  Friends/follow/chat keep using the Firebase user ids, the ID is only for finding someone.
 *  Old rules (1.16 / 1.17) still live: the ID stays local (unclaimed) and the profile is written without nid/nl/nla.
 */
final class Nv122Id {
    static final String TAG = "Nv122Id";
    static final String ADMIN = "OlnqaVrya8VnVI8Wy57bp5Ip5Y42";
    static final String INF = "\u221E";
    static final String K_ID = "nv122_nid", K_OK = "nv122_nid_ok", K_NLA = "nv122_nla", K_FIRST = "nv122_first";

    static {
        try {
            Nv105T.p("id122_user", "User %1$s", "Pengguna %1$s", "Utilisateur %1$s", "Felhasználó %1$s", "ユーザー %1$s", "用戶 %1$s");
            Nv105T.p("id122_id", "ID: %1$s", "ID: %1$s", "ID : %1$s", "ID: %1$s", "ID：%1$s", "ID：%1$s");
            Nv105T.p("id122_copied", "ID copied", "ID disalin", "ID copié", "ID másolva", "ID をコピーしました", "已複製 ID");
            Nv105T.p("id122_title", "Type your name", "Ketik namamu", "Saisissez votre nom", "Írd be a neved", "名前を入力", "輸入你的名字");
            Nv105T.p("id122_warn", "Your name can't be changed again.", "Nama tidak bisa diubah lagi.", "Votre nom ne pourra plus être modifié.",
                    "A nevet később nem lehet megváltoztatni.", "名前は後から変更できません。", "名字之後無法再更改。");
            Nv105T.p("id122_save", "Save", "Simpan", "Enregistrer", "Mentés", "保存", "儲存");
            Nv105T.p("id122_later", "Later", "Nanti", "Plus tard", "Később", "あとで", "稍後");
            Nv105T.p("id122_empty", "Name can't be empty", "Nama tidak boleh kosong", "Le nom ne peut pas être vide", "A név nem lehet üres", "名前を入力してください", "名字不能空白");
            Nv105T.p("id122_long", "Max. 30 characters", "Maks. 30 karakter", "30 caractères max.", "Legfeljebb 30 karakter", "30 文字まで", "最多 30 個字元");
            Nv105T.p("id122_blocked", "This name can't be used", "Nama ini tidak bisa dipakai", "Ce nom ne peut pas être utilisé", "Ez a név nem használható", "この名前は使えません", "此名字無法使用");
            Nv105T.p("id122_confirm_t", "Save this name?", "Simpan nama ini?", "Enregistrer ce nom ?", "Mented ezt a nevet?", "この名前を保存しますか？", "儲存這個名字？");
            Nv105T.p("id122_confirm", "\u201C%1$s\u201D\n\nYour name can't be changed again.", "\u201C%1$s\u201D\n\nNama tidak bisa diubah lagi.",
                    "\u00AB %1$s \u00BB\n\nVotre nom ne pourra plus être modifié.", "\u201E%1$s\u201D\n\nA nevet később nem lehet megváltoztatni.",
                    "\u300C%1$s\u300D\n\n名前は後から変更できません。", "\u300C%1$s\u300D\n\n名字之後無法再更改。");
            Nv105T.p("id122_yes", "Yes, save", "Ya, simpan", "Oui, enregistrer", "Igen, mentés", "保存する", "是，儲存");
            Nv105T.p("id122_back", "Back", "Kembali", "Retour", "Vissza", "戻る", "返回");
            Nv105T.p("id122_saved", "Name saved", "Nama disimpan", "Nom enregistré", "Név mentve", "名前を保存しました", "已儲存名字");
            Nv105T.p("id122_hint", "NovarioN ID", "ID NovarioN", "ID NovarioN", "NovarioN ID", "NovarioN ID", "NovarioN ID");
            Nv105T.p("id122_reset", "Your name was reset by the NovarioN developer. Tap the account circle on Home to type a new one.",
                    "Namamu direset oleh pengembang NovarioN. Ketuk lingkaran akun di Beranda untuk mengetik nama baru.",
                    "Votre nom a été réinitialisé par le développeur de NovarioN. Touchez le cercle du compte sur l'accueil pour en saisir un nouveau.",
                    "A neved a NovarioN fejlesztője visszaállította. Koppints a fiók körére a Kezdőlapon az új név megadásához.",
                    "名前は NovarioN の開発者によってリセットされました。ホームのアカウントの丸をタップして新しい名前を入力してください。",
                    "你的名字已被 NovarioN 開發者重設，請點首頁的帳戶圓圈輸入新名字。");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }
    static SharedPreferences p() { return NvCtx.prefs(); }

    // ================================================================== name
    /** The name the user typed (null = none yet). */
    static String realName() {
        try { String n = p().getString("user_name", null); n = n == null ? null : n.trim(); return n == null || n.isEmpty() ? null : n; }
        catch (Throwable t) { return null; }
    }
    static boolean hasName() { return realName() != null; }

    /** NvName.get() (smali hook, patch122d): typed name or "Pengguna <ID>" -> every old caller keeps getting a name. */
    public static String shown() {
        String n = realName();
        if (n != null) return n;
        return placeholder();
    }
    static String placeholder() { return Nv105T.f("id122_user", localId()); }

    /** True for "Pengguna 123456789" / "User ∞" in any app language (no typed name). */
    static boolean isPlaceholder(String n) {
        if (n == null) return true;
        String s = n.trim();
        if (s.isEmpty()) return true;
        String[] pre = {"Pengguna ", "User ", "Utilisateur ", "Felhasználó ", "ユーザー ", "用戶 "};
        for (String x : pre) if (s.startsWith(x)) {
            String r = s.substring(x.length());
            if (r.equals(INF) || r.matches("[0-9]{9}")) return true;
        }
        return false;
    }

    // ================================================================== blocked names (task 9; vc41: Omega Nexus Prime list)
    /** 1.04 vc41 — Nova 2026-12-10: "Omega Nexus Prime (Karakter 1-31)" (#9 = kosong -> empty names) + NovarioN.
     *  Rules: (1) old rule kept: whole listed name contained anywhere (normalised); (2) any username word equal to any word of a
     *  listed name/alias ("The" counts; I / AM / That not counted); (3) a username word of >=4 letters that is the start of a
     *  listed word (Natan -> Natanael, Beyond -> Beyonder); (4) "SCP" anywhere in any form; (5) "novarion" anywhere. Nova exempt. */
    static final String[] BLOCKED = {"Rizwan", "Johan Liebert", "Gipsy Danger", "Muichiro Tokito", "Gyomei Himejima", "Akaza",
            "Yoriichi Tsugikuni", "Tanjiro Kamado", "Cid Kagenou", "Adrien \u00C9mile Gabriel Donatien Athanase Agreste", "Adrien Agreste",
            "Harith", "Optimus Prime", "Orion Pax", "Kyoya Tachibana", "Yuu Otosaka", "Saitama", "Wally West", "Ren Amamiya",
            "Amura Veewither", "Murphy Lawden", "SCP-3143", "Omega Alpha", "Hajun", "Cosmic Armor Superman", "Nova Laos",
            "Novarion Cosmos", "The Beyonder", "Wang Ling", "Yogiri Takatou", "I AM THAT I AM", "\u2206\u03A9", "Nanami Kento",
            "Natanael Simarmata", "Natanael", "NovarioN"};
    /** Words of the list that do not count on their own (Nova 10:12: "The" counts; I / AM / That not). */
    static final java.util.Set<String> SKIP = new java.util.HashSet<String>(java.util.Arrays.asList("i", "am", "that"));
    static volatile java.util.Set<String> WORDS;
    /** Separators between words (letters, digits and leetspeak symbols stay inside a word). */
    static final String SEP = "[\\s\\u00A0/\\\\\\-_.,:;\\u00B7\\u2022~*#&()\\[\\]{}<>\"'`^=?%\u2013\u2014]+";

    static java.util.Set<String> words() {
        java.util.Set<String> w = WORDS;
        if (w != null) return w;
        w = new java.util.HashSet<String>();
        for (String x : BLOCKED) for (String part : x.split(SEP)) {
            if (part.isEmpty()) continue;
            String k = norm(part, false);
            if (k.isEmpty() || SKIP.contains(k)) continue;
            w.add(k); w.add(norm(part, true));
        }
        WORDS = w;
        return w;
    }

    /** True if nothing visible is left: blanks, zero-width/format chars, Hangul fillers, braille blank, combining marks only. */
    static boolean blank(String n) {
        if (n == null) return true;
        for (int i = 0; i < n.length(); ) {
            int c = n.codePointAt(i); i += Character.charCount(c);
            if (Character.isWhitespace(c) || Character.isSpaceChar(c)) continue;
            int t = Character.getType(c);
            if (t == Character.FORMAT || t == Character.CONTROL || t == Character.NON_SPACING_MARK || t == Character.ENCLOSING_MARK
                    || t == Character.UNASSIGNED || t == Character.PRIVATE_USE || t == Character.SURROGATE) continue;
            if (c == 0x3164 || c == 0x115F || c == 0x1160 || c == 0xFFA0 || c == 0x2800 || c == 0x00AD || c == 0x034F
                    || c == 0x180E || c == 0x17B4 || c == 0x17B5 || c == 0x1D159 || (c >= 0x1D173 && c <= 0x1D17A)
                    || (c >= 0xFE00 && c <= 0xFE0F) || (c >= 0xE0100 && c <= 0xE01EF) || c == 0x2063 || c == 0x3000 || c == 0x2028 || c == 0x2029) continue;
            return false;
        }
        return true;
    }

    /** Lowercase letters only: diacritics stripped, basic leetspeak (0 o, 1 i, 3 e, 4 a, 5 s, 7 t, @ a, $ s), the rest ignored. */
    static String norm(String s, boolean oneAsL) {
        String d = Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < d.length(); i++) {
            char c = d.charAt(i);
            switch (c) {
                case '0': c = 'o'; break;
                case '1': case '!': case '|': c = oneAsL ? 'l' : 'i'; break;
                case '3': c = 'e'; break;
                case '4': case '@': c = 'a'; break;
                case '5': case '$': c = 's'; break;
                case '7': case '+': c = 't'; break;
                case '\u0131': c = 'i'; break;
                default: break;
            }
            if (c >= 'a' && c <= 'z') b.append(c);
            else if (Character.isLetter(c) && Character.getType(c) != Character.NON_SPACING_MARK) b.append(c);   // other scripts kept as-is
        }
        return b.toString();
    }

    /** "∆Ω" (and Δ/Ω/Ω variants, any spacing) - normalising would remove it. */
    static boolean deltaOmega(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\u2206' || c == '\u0394' || c == '\u03B4') b.append('D');        // ∆ Δ δ
            else if (c == '\u03A9' || c == '\u2126' || c == '\u03C9') b.append('O');   // Ω Ω ω
            else if (Character.isLetterOrDigit(c)) b.append('x');
        }
        return b.indexOf("DO") >= 0;
    }

    static boolean blocked(String name) {
        if (name == null) return false;
        if (deltaOmega(name)) return true;
        String a = norm(name, false), b = norm(name, true);
        if (a.contains("scp") || b.contains("scp") || a.contains("novarion") || b.contains("novarion")) return true;
        for (String x : BLOCKED) {                       // old rule: a whole listed name anywhere
            String k = norm(x, false);
            if (k.isEmpty()) continue;
            if (a.contains(k) || b.contains(k)) return true;
        }
        java.util.Set<String> ws = words();
        for (String part : name.split(SEP)) {
            if (part.isEmpty()) continue;
            String[] forms = {norm(part, false), norm(part, true)};
            for (String u : forms) {
                if (u.isEmpty()) continue;
                if (ws.contains(u)) return true;          // whole word
                if (u.codePointCount(0, u.length()) >= 4)  // start of a listed word (>= 4 letters)
                    for (String w : ws) if (w.length() > u.length() && w.startsWith(u)) return true;
            }
        }
        return false;
    }

    /** null = OK, else the text key of the problem. */
    static String check(String n) {
        if (n == null || n.trim().isEmpty() || blank(n)) return "id122_empty";
        {   // 1.23 r2 acct (task 15): 2..28 visible characters (emoji = 1), Unicode trim
            int st = Nv153AcctPure.name(n);
            if (st == Nv153AcctPure.EMPTY) return "id122_empty";
            if (st == Nv153AcctPure.SHORT) return "acct153_name_short";
            if (st == Nv153AcctPure.LONG) return "acct153_name_long";
        }
        if (Nv155Name.bad(n)) return "nm155_bad";   // 1.23 r4 item 4: strict profanity filter for names (everyone, Nova too)
        if (!isAdmin() && blocked(n)) return "id122_blocked";
        if (isPlaceholder(n) && !isAdmin()) return "id122_blocked";
        return null;
    }

    // ================================================================== admin
    /** 1.22 vc31 (Nova 23:09): "∞" belongs to the account whose VERIFIED Google email is Nova's (the Google-linked account has
     *  another Firebase uid than the old admin uid), plus the old admin uid. Checked from the Firebase ID token claims
     *  (email + email_verified), else from the Google email saved by the link flow. Rules 1.20 check the same on the server. */
    static final String CREATOR_MAIL = "creator@example.invalid" /* REDACTED for source publication: creator e-mail removed */;
    static volatile String prevNid;   // 1.06 vc43: cleared by Nv143Ac.onAccountSwitch   // the random 9-digit ID already on the server profile (fallback while rules 1.19 live)

    /** 1.06 vc43 (∞ leak): verified creator e-mail in the CURRENT uid's ID token only (no nv113_gmail fallback any more). */
    static boolean creatorMail() { return Nv143Ac.isCreatorToken(); }

    /** 1.06 vc43: decided ONLY from the current uid's token claims (creator e-mail + email_verified, token.sub == uid) or
     *  the admin uid (Firebase uid / current NovarioN id). Never from a cached pref. Also used for the name-block exemption. */
    static boolean isAdmin() { return Nv143Ac.isAdmin(); }

    // ================================================================== NovarioN ID
    static final SecureRandom RND = new SecureRandom();
    static String newId() { return String.valueOf(100000000 + RND.nextInt(900000000)); }

    /** Local ID (made on first use, claimed on the server by ensure()). */
    static synchronized String localId() {
        try {
            if (isAdmin()) return INF;
            String id = p().getString(K_ID, null);
            if (id == null || !id.matches("[0-9]{9}")) {
                id = newId();
                p().edit().putString(K_ID, id).putBoolean(K_OK, false).apply();
            }
            if (p().getLong(K_FIRST, 0) == 0) p().edit().putLong(K_FIRST, System.currentTimeMillis()).apply();
            return id;
        } catch (Throwable t) { return "\u2026"; }
    }

    /** Shown on the profile page; null while unknown. */
    static String id() { String s = localId(); return "\u2026".equals(s) ? null : s; }

    static long firstSeen() { try { return p().getLong(K_FIRST, 0); } catch (Throwable t) { return 0; } }

    /** Forget the ID of the previous account (account switch / Google restore). */
    static void forgetAccount() {
        try { p().edit().remove(K_ID).remove(K_OK).remove(K_NLA).apply(); } catch (Throwable ignored) {}
    }

    static volatile long lastTry;

    /** Background: adopt the ID already on the profile (new phone), or claim ids/{id}. Never throws. */
    static void ensure(String me) {
        try {
            if (me == null) return;
            if (p().getBoolean(K_OK, false) && !isAdmin()) return;
            long now = System.currentTimeMillis();
            if (now - lastTry < 60000L) return;
            lastTry = now;
            // profile written by this account on another phone already has an ID -> keep that one
            JSONObject pr = null;
            try { pr = Nv112Friends.call("GET", Nv112Friends.FS() + "/profiles/" + me, null); } catch (Nv112Friends.NotReady e) { if (e.code != 403) return; }
            String have = pr != null && Nv112Friends.code(pr) < 300 ? Nv112Friends.fs(pr, "nid") : null;
            if (have != null && have.matches("[0-9]{9}")) prevNid = have;
            if (isAdmin()) {
                claim(INF, me);
                p().edit().putBoolean(K_OK, true).apply();
                return;
            }
            if (have != null && have.matches("[0-9]{9}")) {
                p().edit().putString(K_ID, have).putBoolean(K_OK, true).apply();
                claim(have, me);   // make sure the mapping exists
                return;
            }
            String id = localId();
            for (int i = 0; i < 8; i++) {
                int r = claim(id, me);
                if (r == 0) { p().edit().putString(K_ID, id).putBoolean(K_OK, true).apply(); return; }
                if (r < 0) return;   // rules 1.19 not published yet: keep it local, try again later
                id = newId();        // taken -> another random one
                p().edit().putString(K_ID, id).putBoolean(K_OK, false).apply();
            }
        } catch (Throwable t) { Log.w(TAG, "ensure", t); }
    }

    /** 0 = ids/{id} is ours, 1 = someone else's, -1 = not possible now (old rules / offline). */
    static int claim(String id, String me) {
        try {
            String url = Nv112Friends.FS() + "/ids/" + java.net.URLEncoder.encode(id, "UTF-8");
            JSONObject g = null;
            try { g = Nv112Friends.call("GET", url, null); } catch (Nv112Friends.NotReady e) { if (e.code == 403) return -1; throw e; }
            int c = Nv112Friends.code(g);
            if (c < 300) {
                String o = Nv112Friends.fs(g, "uid");
                if (me.equals(o)) return 0;
                if (INF.equals(id) && isAdmin()) {
                    // 1.12 vc49 (task 8): never move ∞ away from a profile that still exists (only a deleted target, 404)
                    int pc;
                    try {
                        JSONObject op = Nv112Friends.call("GET", Nv112Friends.FS() + "/profiles/" + o, null);
                        pc = Nv112Friends.code(op);
                        if (pc < 300 && !op.has("fields")) pc = 404;
                    } catch (Nv112Friends.NotReady e) { pc = e.code == 0 ? -1 : e.code; }
                    if (!Nv149AcctPure.mayMoveInf(o, me, pc)) {
                        Log.w(TAG, "149 ids/\u221E points to an existing profile -> not moved (" + pc + ")");
                        return -1;
                    }
                    // 1.22 vc31: "∞" still points to Nova's old account -> move it to this one (rules 1.20: creator only)
                    JSONObject body = new JSONObject().put("fields", new JSONObject().put("uid", Nv112Friends.sv(me)));
                    try {
                        JSONObject u = Nv112Friends.call("PATCH", url, body);
                        if (Nv112Friends.code(u) < 300) return 0;
                    } catch (Nv112Friends.NotReady e) { return -1; }
                    return -1;
                }
                return 1;
            }
            if (c != 404) return -1;
            JSONObject body = new JSONObject().put("fields", new JSONObject().put("uid", Nv112Friends.sv(me)));
            JSONObject cr;
            try { cr = Nv112Friends.call("POST", Nv112Friends.FS() + "/ids?documentId=" + java.net.URLEncoder.encode(id, "UTF-8"), body); }
            catch (Nv112Friends.NotReady e) { return -1; }
            int cc = Nv112Friends.code(cr);
            if (cc < 300) return 0;
            if (cc == 409) {
                JSONObject a = Nv112Friends.call("GET", url, null);
                String o = Nv112Friends.fs(a, "uid");
                return me.equals(o) ? 0 : 1;
            }
            return -1;
        } catch (Throwable t) { return -1; }
    }

    /** Extra profile fields for rules 1.19 (removed again if the live rules don't know them). */
    static void profileFields(JSONObject f) throws Exception {
        String id = p().getBoolean(K_OK, false) || isAdmin() ? id() : null;
        if (id != null) f.put("nid", Nv112Friends.sv(id));
        if (hasName()) {
            long nla = p().getLong(K_NLA, 0);
            if (nla <= 0) { nla = System.currentTimeMillis(); p().edit().putLong(K_NLA, nla).apply(); }
            f.put("nl", new JSONObject().put("booleanValue", true));
            f.put("nla", Nv112Friends.iv(nla));
        }
    }
    static final String[] NEW_FIELDS = {"nid", "nl", "nla"};

    /** Search text -> Firebase user id: exact ID ("∞" / "inf" = Nova), old QR text, else null. */
    static String find(String q) throws Exception {
        if (q == null) return null;
        String s = q.trim();
        String fromQr = Nv112Friends.fromQr(s);
        if (fromQr != null) return fromQr;
        s = s.replace(" ", "").replace("-", "").replace(".", "");
        if (s.toLowerCase(Locale.ROOT).startsWith("id:")) s = s.substring(3);
        String id;
        if (s.equals(INF) || s.equalsIgnoreCase("inf") || s.equalsIgnoreCase("infinity")) id = INF;
        else if (s.matches("[0-9]{9}")) id = s;
        else return null;
        JSONObject r;
        try { r = Nv112Friends.call("GET", Nv112Friends.FS() + "/ids/" + java.net.URLEncoder.encode(id, "UTF-8"), null); }
        catch (Nv112Friends.NotReady e) { if (e.code == 403) return null; throw e; }
        if (Nv112Friends.code(r) >= 300) return null;
        return Nv112Friends.fs(r, "uid");
    }

    // ================================================================== Studio reset (admin/{u}.renameAt)
    /** Replaces the old "choose a new username" dialog: the name is cleared, the user may type one once more. */
    static void resetByStudio() {
        try {
            p().edit().remove("user_name").remove(K_NLA).remove("nv112_name_key").apply();
            try { NvName.dirty = true; NvFb.kick(); } catch (Throwable ignored) {}
            try { Nv102.syncListenName(NvCtx.ctx()); } catch (Throwable ignored) {}
            Activity a = NvCtx.activity();
            if (a != null) Toast.makeText(a, t("id122_reset"), Toast.LENGTH_LONG).show();
        } catch (Throwable t) { Log.w(TAG, "reset", t); }
    }

    // ================================================================== "Ketik namamu" (Beranda account circle)
    static volatile boolean asking;

    /** Tap on the Beranda account circle: no name yet -> name dialog ("Nanti" opens the account page), else the page. */
    static void tapAvatar(final Context c, final Runnable openPage) {
        if (hasName()) { openPage.run(); return; }
        Activity a = c instanceof Activity ? (Activity) c : NvCtx.activity();
        if (a == null || a.isFinishing()) { openPage.run(); return; }
        ask(a, openPage);
    }

    static void ask(final Activity a, final Runnable later) {
        if (asking) return;
        asking = true;
        try {
            float dn = a.getResources().getDisplayMetrics().density;
            LinearLayout l = new LinearLayout(a);
            l.setOrientation(LinearLayout.VERTICAL);
            int pd = Math.round(20 * dn);
            l.setPadding(pd, Math.round(8 * dn), pd, 0);
            final EditText e = new EditText(a);
            e.setSingleLine(true);
            e.setHint(t("id122_title"));
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(30)});
            l.addView(e);
            final Nv153Acct.NameWatch nw = Nv153Acct.nameWatch(a, e, l);   // 1.23 r2 acct: live x/28 counter
            TextView w = new TextView(a);
            w.setText(t("id122_warn"));
            w.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            w.setPadding(0, Math.round(6 * dn), 0, 0);
            l.addView(w);
            final AlertDialog d = new AlertDialog.Builder(a).setTitle(t("id122_title")).setView(l)
                    .setNegativeButton(t("id122_later"), null)
                    .setPositiveButton(t("id122_save"), null).create();
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { public void onDismiss(android.content.DialogInterface di) { asking = false; } });
            d.setOnShowListener(new android.content.DialogInterface.OnShowListener() { public void onShow(android.content.DialogInterface di) {
                Button ok = d.getButton(AlertDialog.BUTTON_POSITIVE), no = d.getButton(AlertDialog.BUTTON_NEGATIVE);
                nw.bind(ok);   // 1.23 r2 acct: confirm disabled while invalid
                no.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); if (later != null) later.run(); } });
                ok.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    final String n = Nv153AcctPure.trim(e.getText().toString());   // 1.23 r2 acct: Unicode trim
                    String bad = check(n);
                    if (bad != null) { e.setError(t(bad)); e.requestFocus(); return; }
                    new AlertDialog.Builder(a).setTitle(t("id122_confirm_t")).setMessage(Nv105T.f("id122_confirm", n))
                            .setNegativeButton(t("id122_back"), null)
                            .setPositiveButton(t("id122_yes"), new android.content.DialogInterface.OnClickListener() {
                                public void onClick(android.content.DialogInterface di, int which) {
                                    if (hasName()) { d.dismiss(); return; }   // locked
                                    p().edit().putLong(K_NLA, System.currentTimeMillis()).apply();
                                    NvName.set(n);
                                    d.dismiss();
                                    try { Toast.makeText(a, t("id122_saved"), Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {}
                                    try { Nv112.avatarChanged(); } catch (Throwable ignored) {}
                                    Nv114.SOC.execute(new Runnable() { public void run() { try { Nv112Friends.publish(NvCtx.ctx()); } catch (Throwable ignored) {} } });
                                }
                            }).show();
                }});
            }});
            d.show();
        } catch (Throwable t) { asking = false; Log.w(TAG, "ask", t); if (later != null) later.run(); }
    }

    // ================================================================== profile page: "ID: 482915370 ⧉" under the name
    static View idRow(final Context c, int color) {
        float dn = c.getResources().getDisplayMetrics().density;
        final TextView v = new TextView(c);
        final String id = id();
        v.setText(Nv105T.f("id122_id", id == null ? "\u2026" : id) + "  \u29C9");
        v.setTextColor(color);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        v.setPadding(Math.round(20 * dn), Math.round(2 * dn), Math.round(20 * dn), 0);
        v.setContentDescription(Nv105T.f("id122_id", id == null ? "" : id));
        v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
            try {
                String s = id();
                if (s == null) return;
                ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("NovarioN ID", s));
                Toast.makeText(c, t("id122_copied"), Toast.LENGTH_SHORT).show();
            } catch (Throwable ignored) {}
        }});
        return v;
    }
}
