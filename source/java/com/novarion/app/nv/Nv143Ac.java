package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import android.util.Log;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.06 vc43 worker "acct" — account hygiene (Nova 2026-12-10 15:20–15:37).
 *  - onAccountSwitch(): forget every cached identity of the previous account (nv113_gmail, cached ID token, admin/ID flags)
 *    on account switch, guest login, stale-Google detection (Studio "hapus pengguna" / deleted Auth user) and sign-out.
 *  - claims(): Firebase ID token claims of the CURRENT session (Nv122Id.isAdmin decides only from these + admin uid).
 *  - audit(): from Nv116.gate (every second, throttled): nv113_gmail that no longer belongs to the current uid is cleared.
 *  - deleteAccount(): "hapus total" of the phone's anonymous account (never a Google-linked one).
 *  - resetLocal(): local library (sync scope) reset / rollback for "Hapus akun tamu" and the one-time recovery.
 */
public final class Nv143Ac {
    private Nv143Ac() {}

    static final String TAG = "Nv143Ac";
    static final String K_GUID = "nv143_guid";            // Firebase uid that owned Google when nv113_gmail was written
    static final String RTDB = "https://novarion31-default-rtdb.asia-southeast1.firebasedatabase.app";

    static {
        try {
            Nv105T.p("ac143_title", "Two accounts", "Dua akun", "Deux comptes", "Két fiók", "2 つのアカウント", "兩個帳戶");
            Nv105T.p("ac143_head", "This Google account already has a NovarioN account:", "Akun Google ini sudah punya akun NovarioN:",
                    "Ce compte Google a déjà un compte NovarioN :", "Ehhez a Google-fiókhoz már tartozik NovarioN-fiók:",
                    "この Google アカウントにはすでに NovarioN アカウントがあります：", "呢個 Google 帳戶已經有 NovarioN 帳戶：");
            Nv105T.p("ac143_warn",
                    "If you continue, this phone switches to the account above and the guest account / account on this phone and its data will be deleted. Back up first (Settings › Backup) if you want to keep it.",
                    "Kalau lanjut, HP ini pindah ke akun di atas dan akun tamu/akun di HP ini beserta datanya akan dihapus. Cadangkan dulu (Pengaturan › Cadangkan) kalau ingin menyimpannya.",
                    "Si vous continuez, ce téléphone passe au compte ci-dessus et le compte invité / le compte de ce téléphone et ses données seront supprimés. Sauvegardez d'abord (Paramètres › Sauvegarde) pour les garder.",
                    "Ha folytatod, a telefon átvált a fenti fiókra, a vendégfiók / a telefon fiókja pedig az adataival együtt törlődik. Előbb készíts mentést (Beállítások › Mentés), ha meg akarod tartani.",
                    "続けると、このスマホは上のアカウントに切り替わり、ゲストアカウント／このスマホのアカウントとそのデータは削除されます。残したい場合は先にバックアップ（設定 › バックアップ）してください。",
                    "繼續嘅話，手機會轉用上面嘅帳戶，訪客帳戶／呢部手機嘅帳戶同佢嘅資料會被刪除。想保留就先備份（設定 › 備份）。");
            Nv105T.p("ac143_warn_g",
                    "This phone switches to the account above. The account on this phone is linked to Google, so it is not deleted and stays on the server.",
                    "HP ini pindah ke akun di atas. Akun di HP ini tertaut Google, jadi tidak dihapus dan tetap tersimpan di server.",
                    "Ce téléphone passe au compte ci-dessus. Le compte de ce téléphone est associé à Google : il n'est pas supprimé et reste sur le serveur.",
                    "A telefon átvált a fenti fiókra. A telefon fiókja Google-hoz kapcsolt, ezért nem törlődik, a szerveren marad.",
                    "このスマホは上のアカウントに切り替わります。このスマホのアカウントは Google と連携しているため削除されず、サーバーに残ります。",
                    "手機會轉用上面嘅帳戶。呢部手機嘅帳戶已連結 Google，所以唔會刪除，會保留喺伺服器。");
            Nv105T.p("ac143_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
            Nv105T.p("ac143_del", "Delete guest account", "Hapus akun tamu", "Supprimer le compte invité", "Vendégfiók törlése", "ゲストアカウントを削除", "刪除訪客帳戶");
            Nv105T.p("ac143_id", "ID: %1$s", "ID: %1$s", "ID : %1$s", "ID: %1$s", "ID：%1$s", "ID：%1$s");
            Nv105T.p("ac143_joined", "Joined %1$s", "Bergabung %1$s", "Inscrit le %1$s", "Csatlakozott: %1$s", "%1$s に参加", "%1$s 加入");
            Nv105T.p("ac143_streak", "Streak %1$d days", "Runtutan %1$d hari", "Série de %1$d jours", "Sorozat: %1$d nap", "連続 %1$d 日", "連續 %1$d 日");
            Nv105T.p("ac143_done", "Guest account deleted, Google account restored", "Akun tamu dihapus, akun Google dipulihkan",
                    "Compte invité supprimé, compte Google restauré", "Vendégfiók törölve, Google-fiók visszaállítva",
                    "ゲストアカウントを削除し、Google アカウントを復元しました", "已刪除訪客帳戶，已還原 Google 帳戶");
            Nv105T.p("ac143_rec_wait", "Old account recovery is waiting for the server (tried again next time the app opens)",
                    "Pemulihan akun lama menunggu server (dicoba lagi saat aplikasi dibuka)",
                    "La récupération de l'ancien compte attend le serveur (nouvel essai à la prochaine ouverture)",
                    "A régi fiók visszaállítása a szerverre vár (az app következő megnyitásakor újra próbálja)",
                    "旧アカウントの復元はサーバー待ちです（次回アプリを開いたときに再試行）",
                    "舊帳戶還原等緊伺服器（下次開 App 會再試）");
            Nv105T.p("ac143_rec_ok", "Old account restored", "Akun lama dipulihkan", "Ancien compte restauré", "Régi fiók visszaállítva", "旧アカウントを復元しました", "已還原舊帳戶");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }

    // ================================================================== current token claims
    static Nv143AcPure.Claims claims(String idToken) {
        try {
            if (idToken == null) return null;
            String[] parts = idToken.split("\\.");
            if (parts.length < 2) return null;
            byte[] b = Base64.decode(parts[1], Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP);
            JSONObject c = new JSONObject(new String(b, "UTF-8"));
            Nv143AcPure.Claims r = new Nv143AcPure.Claims();
            r.sub = c.optString("user_id", c.optString("sub", null));
            r.email = c.optString("email", "");
            r.verified = c.optBoolean("email_verified", false);
            JSONObject fb = c.optJSONObject("firebase");
            JSONObject ids = fb == null ? null : fb.optJSONObject("identities");
            r.google = ids != null && ids.has("google.com");
            r.provider = fb == null ? null : fb.optString("sign_in_provider", null);
            return r;
        } catch (Throwable t) { return null; }
    }

    /** Claims of the token cached for the current session (novarion_fb "idt"). */
    static Nv143AcPure.Claims current() {
        try { return claims(NvFb.p().getString("idt", null)); } catch (Throwable t) { return null; }
    }

    static String curUid() { try { return NvFb.p().getString("uid", null); } catch (Throwable t) { return null; } }

    static String curUserId() {
        try { String u = curUid(); return u == null ? NvFb.p().getString("user_id", null) : NvDev.userId(u); } catch (Throwable t) { return null; }
    }

    /** Nv122Id.isAdmin(): current uid's token claims or the admin uid only. */
    static boolean isAdmin() {
        try { return Nv143AcPure.isAdmin(curUid(), curUserId(), current()); } catch (Throwable t) { return false; }
    }

    static boolean isCreatorToken() {
        try { return Nv143AcPure.creatorToken(curUid(), current()); } catch (Throwable t) { return false; }
    }

    // ================================================================== switch hygiene
    /** Forget every cached identity of the previous account. Safe to call any time, on any thread. The current Firebase
     *  session (uid + refresh token) stays; the cached ID token is dropped so NvFb.auth() fetches a fresh one for it. */
    public static void onAccountSwitch(Context c) { onAccountSwitch(c, Nv154AcctPure.W_SWITCH); }

    /** 1.23 r3 (item 6): the ONLY place nv113_gmail is removed. Callers: explicit account switch (Nv113Glink.switchTo),
     *  adopt, "Masuk sebagai tamu" (Nv137Guest.enter). The reason is kept for the Akun line 'Terakhir keluar akun'.
     *  Transient auth / network states never come here any more (audit() no longer calls it). */
    public static void onAccountSwitch(Context c, String reason) {
        try { Nv154Acct.onSwitch(reason, NvCtx.prefs().getString("nv113_gmail", null)); } catch (Throwable ignored) {}
        try { Nv154Acct.forgetBackup(); Nv154Acct.clearReauth(); } catch (Throwable ignored) {}
        try {
            NvCtx.prefs().edit().remove("nv113_gmail").remove(K_GUID).remove(Nv122Id.K_OK)
                    .remove("nv115_priv_sig").apply();
            NvFb.p().edit().remove("idt").putLong("exp", 0L).apply();
            Nv122Id.prevNid = null;
            Nv122Id.lastTry = 0;
            Nv113.lastGraph = 0;
            try { Nv112.avatarChanged(); } catch (Throwable ignored) {}
            Log.i(TAG, "account switch: cached identity cleared");
        } catch (Throwable t) { Log.w(TAG, "onAccountSwitch", t); }
    }

    /** Google is now the identity of Firebase uid gUid (link / switch done). */
    static void onGoogle(String gUid, String email) {
        try {
            NvCtx.prefs().edit().putString("nv113_gmail", email == null || email.length() == 0 ? "Google" : email)
                    .putString(K_GUID, gUid).apply();
            try { if (gUid != null && gUid.equals(curUid())) { Nv154Acct.backupCurrent(); Nv154Acct.clearReauth(); } } catch (Throwable ignored) {}   // 1.23 r3
        } catch (Throwable t) { Log.w(TAG, "onGoogle", t); }
    }

    static volatile long lastAudit;
    static volatile boolean recKicked;

    /** From Nv116.gate() (main thread, every second): cheap, throttled to 15 s. */
    static void audit() {
        long now = System.currentTimeMillis();
        if (now - lastAudit < 15000L) return;
        lastAudit = now;
        try {
            String g = NvCtx.prefs().getString("nv113_gmail", null);
            String guid = NvCtx.prefs().getString(K_GUID, null);
            String uid = curUid();
            int s = Nv143AcPure.stale(g, guid, uid, current());
            if (s == Nv143AcPure.S_ADOPT_GUID) NvCtx.prefs().edit().putString(K_GUID, uid).apply();
            else if (s == Nv143AcPure.S_STALE) {
                // 1.23 r3 (item 6): r2 cleared nv113_gmail here (onAccountSwitch) -> 'Masuk untuk melanjutkan' gate after
                // base NvFb.auth() had replaced the Google session by a new anonymous uid on a failed refresh. Now the Google
                // identity is NEVER cleared here: the backed-up Google session is put back, or "sign in again" is offered.
                int a = Nv154AcctPure.staleAction(guid, uid, Nv154Acct.backupUid(), NvFb.p().getString(Nv154Acct.K_GS_RT, null) != null);
                if (a == Nv154AcctPure.ST_RESTORE) Nv154Acct.restoreBackup();
                else if (!Nv154Acct.needReauth()) {
                    NvCtx.prefs().edit().putBoolean(Nv154Acct.K_REAUTH, true).apply();
                    Nv154Acct.record(Nv154AcctPure.W_STALE, "");
                    Log.w(TAG, "nv113_gmail does not match the current uid -> kept, sign in again offered");
                }
            }
        } catch (Throwable t) { Log.w(TAG, "audit", t); }
        // 1.12 vc49 (task 8): the one-time recovery 5naKu -> k7q is OFF for good. profiles/k7q no longer exists and Nova keeps
        // working on 5naKu (ids/∞ + glinks point there); Nv143AcRec must never switch him back.
        try { Nv149Acct.tick(); } catch (Throwable t) { Log.w(TAG, "149 tick", t); }   // US migration + ∞ join date
    }

    // ================================================================== reading the Google account (dialog)
    static final class Info {
        int code;            // 200 found, 404 none, else error (-1 network)
        String name, avatar, nid;
        long joined, streak;
        boolean has() { return code == 200 && name != null && name.trim().length() > 0; }
    }

    static String fs(JSONObject d, String k) { return Nv112Friends.fs(d, k); }

    static Info readProfile(String id, String tok) {
        Info i = new Info();
        try {
            JSONObject r = NvFb.http("GET", NvFb.FS + "/profiles/" + id, null, null, tok);
            int c = r == null ? -1 : r.optInt("_code", 200);
            if (c < 300 && r.has("fields")) {
                i.code = 200;
                i.name = fs(r, "name"); i.avatar = fs(r, "avatar"); i.nid = fs(r, "nid");
                i.joined = Nv112Friends.fl(r, "joined"); i.streak = Nv112Friends.fl(r, "streak");
            } else if (c == 404 || (c < 300 && !r.has("fields"))) i.code = 404;
            else { i.code = c; return i; }
            if (i.name == null || i.name.trim().length() == 0) {   // vc42 logic: users/{id}.name also counts
                JSONObject u = NvFb.http("GET", NvFb.FS + "/users/" + id, null, null, tok);
                int cu = u == null ? -1 : u.optInt("_code", 200);
                if (cu < 300 && u.has("fields")) {
                    String n = fs(u, "name");
                    if (n != null && n.trim().length() > 0) { i.name = n; i.code = 200; }
                } else if (cu != 404 && cu != 403 && i.code != 200) i.code = cu;   // users/ is member-only: 403 = no info
            }
        } catch (Throwable t) { i.code = -1; }
        return i;
    }

    // ================================================================== "hapus total" (anonymous account only)
    /** Firebase Auth accounts:lookup with the account's own token. [ok, hasGoogle] */
    static boolean[] lookup(String key, String tok) {
        try {
            JSONObject r = Nv113Glink.post("https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=" + key, new JSONObject().put("idToken", tok));
            if (r == null || r.optInt("_code", 0) >= 300) return new boolean[]{false, false};
            JSONArray us = r.optJSONArray("users");
            if (us == null || us.length() != 1) return new boolean[]{false, false};
            JSONObject u = us.getJSONObject(0);
            boolean g = false;
            JSONArray pi = u.optJSONArray("providerUserInfo");
            if (pi != null) for (int k = 0; k < pi.length(); k++) {
                JSONObject p = pi.optJSONObject(k);
                if (p != null && "google.com".equals(p.optString("providerId"))) g = true;
            }
            String em = u.optString("email", "");
            return new boolean[]{true, g || em.length() > 0};
        } catch (Throwable t) { return new boolean[]{false, false}; }
    }

    static void del(String path, String tok) {
        try { NvFb.http("DELETE", NvFb.FS + "/" + path, null, null, tok); } catch (Throwable ignored) {}
    }

    /** Deletes a sub-collection the account may delete (max 'max' docs, pages of 100). */
    static void delColl(String path, String tok, int max) {
        int n = 0;
        try {
            while (n < max) {
                JSONObject r = NvFb.http("GET", NvFb.FS + "/" + path + "?pageSize=100&mask.fieldPaths=__name__", null, null, tok);
                JSONArray a = r == null ? null : r.optJSONArray("documents");
                if (a == null || a.length() == 0) return;
                for (int i = 0; i < a.length() && n < max; i++, n++) {
                    String name = a.getJSONObject(i).optString("name");
                    String rel = name.substring(name.indexOf("/documents/") + 11);
                    del(rel, tok);
                }
            }
        } catch (Throwable t) { Log.w(TAG, "delColl " + path + " " + t); }
    }

    /**
     * "Hapus akun tamu": the phone's previous account (uid, NovarioN id me, its own ID token tok) is deleted totally —
     * only if it is an anonymous account (lookup confirms no Google / e-mail provider). A Google-linked account is never
     * deleted. Returns true if the Auth user was deleted.
     */
    static boolean deleteAccount(String key, String uid, String me, String tok, String gUid) {
        if (key == null || uid == null || tok == null) return false;
        try {
            boolean[] lk = lookup(key, tok);
            if (!Nv143AcPure.mayDelete(uid, gUid, claims(tok), lk[0], lk[1])) {
                Log.i(TAG, "delete skipped (Google-linked / unknown) for current account");
                return false;
            }
            // 1.12 vc49 (task 8): never delete a profile holding ID ∞ (or Nova's / the admin's ids); unknown -> nothing deleted
            String target = uid.equals(me) ? uid : me;
            if (target != null) {
                JSONObject pr = NvFb.http("GET", NvFb.FS + "/profiles/" + target, null, null, tok);
                int pc = pr == null ? -1 : pr.optInt("_code", 200);
                String nid = pc < 300 && pr != null ? fs(pr, "nid") : null;
                if ((pc >= 300 && pc != 404) || Nv149AcctPure.protectedId(target, nid) || Nv149AcctPure.protectedId(uid, null)) {
                    Log.w(TAG, "delete skipped: protected / unknown profile (" + pc + ")");
                    return false;
                }
            }
            if (uid.equals(me)) {
                for (String sub : new String[]{"sync", "plays"}) delColl("users/" + uid + "/" + sub, tok, 2000);
                for (String sub : new String[]{"inbox", "friends", "followers", "following", "requests", "blocked", "invites", "mail"})
                    delColl("profiles/" + uid + "/" + sub, tok, 500);
                for (String d : new String[]{"aiuse/" + uid, "private/" + uid, "profiles/" + uid, "users/" + uid}) del(d, tok);
            } else if (me != null) {
                del("users/" + me + "/members/" + uid, tok);   // only leave the other account, never delete its data
            }
            del("glinks/" + uid, tok);
            try { NvFb.http("DELETE", RTDB + "/presence/" + uid + ".json?auth=" + URLEncoder.encode(tok, "UTF-8"), null, null, null); } catch (Throwable ignored) {}
            JSONObject r = Nv113Glink.post("https://identitytoolkit.googleapis.com/v1/accounts:delete?key=" + key, new JSONObject().put("idToken", tok));
            boolean ok = r != null && r.optInt("_code", 0) < 300;
            Log.i(TAG, "anonymous account deleted: " + (r == null ? "net" : r.optInt("_code")));
            return ok;
        } catch (Throwable t) { Log.w(TAG, "deleteAccount", t); return false; }
    }

    // ================================================================== local library reset (sync scope)
    static long localMs(long utcMs) { return utcMs + TimeZone.getDefault().getOffset(utcMs); }

    /**
     * Resets the synced part of the local library to "nothing after cut" (local-time millis, as Room stores them):
     * plays (event) newer than cut removed (totalPlayTime lowered by the same amount), likes / own playlists / followed
     * artists / saved albums made after cut removed. cut = Long.MIN_VALUE -> everything of that scope (guest deleted).
     * Downloads, device songs, cache, online playlists and settings are not touched. Nv139Sync.LOCK must be held.
     */
    static boolean resetLocal(long cut) {
        // r16 data safety: snapshot song.db first (newest 3 kept) so a reset is never unrecoverable
        Nv167Data.snapshot(NvCtx.ctx(), cut == Long.MIN_VALUE ? "reset" : "rollback");
        // 253: sebelum bookmark di-nol-kan (ganti akun/hapus tamu), panen artis disukai
        // ke prefs anti-hilang supaya tidak hilang sesudah ganti akun; repair sesudah
        // switch memasangnya lagi + union artis server akun tujuan. Rollback (cut
        // terbatas) tidak dipanen: rollback memang membuang yang sesudah snapshot.
        if (cut == Long.MIN_VALUE) try { Nv114Artists.repair(); } catch (Throwable ignored) {}
        Long c = Long.valueOf(cut);
        List<String> s = new ArrayList<String>(); List<Object[]> a = new ArrayList<Object[]>();
        s.add("UPDATE song SET totalPlayTime = MAX(0, totalPlayTime - IFNULL((SELECT SUM(e.playTime) FROM event e WHERE e.songId = song.id AND e.timestamp > ?), 0)) "
                + "WHERE id IN (SELECT songId FROM event WHERE timestamp > ?)"); a.add(new Object[]{c, c});
        s.add("DELETE FROM event WHERE timestamp > ?"); a.add(new Object[]{c});
        s.add("UPDATE song SET liked = 0, likedDate = NULL WHERE liked = 1 AND (likedDate IS NULL AND ? < 0 OR likedDate > ?)"); a.add(new Object[]{Long.valueOf(cut == Long.MIN_VALUE ? -1 : 1), c});
        String pl = "SELECT id FROM playlist WHERE browseId IS NULL AND isEditable = 1 AND id NOT LIKE 'LP\\_%' ESCAPE '\\' AND (IFNULL(createdAt, 0) > ?)";
        s.add("DELETE FROM playlist_song_map WHERE playlistId IN (" + pl + ")"); a.add(new Object[]{c});
        s.add("DELETE FROM playlist WHERE id IN (" + pl + ")"); a.add(new Object[]{c});
        s.add("UPDATE artist SET bookmarkedAt = NULL WHERE bookmarkedAt > ?"); a.add(new Object[]{c});
        s.add("UPDATE album SET bookmarkedAt = NULL WHERE bookmarkedAt > ?"); a.add(new Object[]{c});
        boolean ok = Nv120.w(s.toArray(new String[0]), a.toArray(new Object[0][]));
        try {   // server-restored listening days / recoveries of the previous account
            if (cut == Long.MIN_VALUE) {
                Nv139Sync.sp().edit().remove("days").commit();
                Nv139Sync.EXTRA = null;
                NvDs.put(NvCtx.ctx(), "streakRecoveries", "");
            }
        } catch (Throwable t) { Log.w(TAG, "reset streak", t); }
        Log.i(TAG, "local reset cut=" + cut + " ok=" + ok);
        return ok;
    }

    /** Forget "already merged/uploaded" for a NovarioN id so the next merge restores it from the server first.
     *  r16: also marks pend_{id} (restore pending after a reset/switch) so an empty server answer can
     *  never mark the account merged, and clears the force-merge throttle for an immediate retry. */
    static void forgetSync(String id) {
        try {
            SharedPreferences sp = Nv139Sync.sp();
            SharedPreferences.Editor e = sp.edit();
            for (String k : sp.getAll().keySet()) if (k.equals("m_" + id) || k.startsWith("h_" + id + "_")) e.remove(k);
            e.putBoolean("pend_" + id, true).remove("force_" + id);
            e.commit();
            // r17-perf: restore pending -> library check fresh, merge retry prompt (no cache/backoff)
            Nv167Data.invalidateLibraryCache();
            Nv139Sync.resetRetry();
        } catch (Throwable t) { Log.w(TAG, "forgetSync", t); }
    }
}
