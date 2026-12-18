package com.novarion.app.nv;

/**
 * NovarioN 1.23 r3 worker "acct" (item 6, Nova 2026-12-12 16:08/16:11): pure decision logic, no Android classes
 * (unit-tested in qa154/acct).
 *
 * Root cause of the r2 'Masuk untuk melanjutkan' gate on the Samsung A12: base NvFb.auth() treated EVERY failed
 * refresh-token call (timeout / no network / 5xx / 429 / 403) as "no session" and immediately called
 * accounts:signUp -> a brand-new anonymous Firebase uid + refresh token overwrote the Google session (uid/rt) in
 * novarion_fb. Next gate tick Nv143Ac.audit() saw nv143_guid != uid (S_STALE) -> onAccountSwitch() removed
 * nv113_gmail -> gate. These rules make sure a Google session is never replaced and only an explicit account
 * switch / guest choice clears the Google identity.
 */
final class Nv154AcctPure {
    private Nv154AcctPure() {}

    static boolean has(String s) { return s != null && s.length() > 0; }
    static boolean eq(String a, String b) { return has(a) && has(b) && a.equals(b); }

    // ------------------------------------------------------------------ refresh-token result
    static final int R_OK = 0;          // new ID token received
    static final int R_TRANSIENT = 1;   // network / timeout / server / quota / key problem: session is NOT lost
    static final int R_DEAD = 2;        // the server says this refresh token can never work again

    /** Firebase securetoken error messages that mean the refresh token itself is dead (documented REST errors). */
    static final String[] DEAD = {"TOKEN_EXPIRED", "USER_DISABLED", "USER_NOT_FOUND", "INVALID_REFRESH_TOKEN", "MISSING_REFRESH_TOKEN"};

    /**
     * @param code   HTTP status, or -1 when there was no response (timeout, DNS, no network, TLS)
     * @param hasTok the 2xx body carried an id_token
     * @param msg    error.message of the body ("" if none)
     */
    static int classify(int code, boolean hasTok, String msg) {
        if (code >= 200 && code < 300) return hasTok ? R_OK : R_TRANSIENT;
        if (code == 400 && msg != null) {
            String m = msg.trim().toUpperCase(java.util.Locale.ROOT);
            for (String d : DEAD) if (m.startsWith(d)) return R_DEAD;
        }
        return R_TRANSIENT;   // -1, 401/403 (key/App Check), 408, 429, 5xx, unknown 400 (e.g. API key) -> try later
    }

    // ------------------------------------------------------------------ what auth() does after a failed refresh
    static final int A_NULL = 0;     // return null, keep uid/rt untouched, try again later (backoff)
    static final int A_SIGNUP = 1;   // anonymous account (guest / fresh install): create a new anonymous uid (old behaviour)
    static final int A_LOST = 2;     // Google session really dead: keep uid + identity, mark "sign in again", NO new uid

    static int afterFail(boolean hasUid, boolean hasRt, boolean google, int cls) {
        if (cls == R_OK) return A_NULL;   // not a failure (caller never asks)
        if (!hasUid || !hasRt) return google ? A_LOST : A_SIGNUP;
        if (cls == R_DEAD) return google ? A_LOST : A_SIGNUP;
        return A_NULL;
    }

    /** Is the session on this phone a Google one? Any of: nv113_gmail set, uid saved when Google was linked
     *  (nv143_guid) == uid, backed-up Google session uid == uid, cached token of this uid has a Google identity. */
    static boolean googleSession(String gmail, String guid, String backupUid, String curUid, boolean tokenGoogle) {
        if (has(gmail)) return true;
        if (eq(guid, curUid) || eq(backupUid, curUid)) return true;
        return tokenGoogle;
    }

    /** Wait before the next refresh attempt after n consecutive transient failures (3 s, 6 s, 12 s ... max 60 s). */
    static long backoffMs(int n) {
        if (n <= 0) return 0;
        long b = 3000L << Math.min(n - 1, 5);
        return Math.min(b, 60000L);
    }

    // ------------------------------------------------------------------ Nv143Ac.audit() S_STALE
    static final int ST_RESTORE = 0;   // put the backed-up Google session back (uid + refresh token), stay signed in
    static final int ST_KEEP = 1;      // keep nv113_gmail (no gate), mark "sign in again" (r3: never cleared here)

    static int staleAction(String guid, String curUid, String backupUid, boolean backupRt) {
        if (eq(backupUid, guid) && backupRt && !eq(backupUid, curUid)) return ST_RESTORE;
        if (!has(guid) && has(backupUid) && backupRt && !eq(backupUid, curUid)) return ST_RESTORE;  // pre-vc43 pref missing
        return ST_KEEP;
    }

    // ------------------------------------------------------------------ Google login (Nv113Glink)
    /**
     * The Google account being signed in restores the SAME NovarioN account this phone already holds
     * (local user_id, or the Firebase uid whose session was lost) -> just take its session back:
     * no "Dua akun" dialog, no local reset, nothing deleted.
     * @param otherId NovarioN id the Google account restores (Nv113Glink.pickOther)
     * @param me      this phone's NovarioN id (NvDev.userId(uid) = novarion_fb user_id, else uid)
     * @param g       Firebase uid owning the Google identity
     * @param lostUid Firebase uid of the lost Google session on this phone (null if none)
     */
    static boolean sameAccount(String otherId, String me, String g, String lostUid) {
        if (!has(otherId)) return false;
        if (eq(otherId, me)) return true;
        return eq(g, lostUid);
    }

    // ------------------------------------------------------------------ diagnostic line
    static final String W_SWITCH = "switch", W_ADOPT = "adopt", W_GUEST = "guest", W_LOST = "lost", W_STALE = "stale",
            W_RESTORED = "restored", W_SIGNOUT = "signout";

    static boolean knownReason(String r) {
        return W_SWITCH.equals(r) || W_ADOPT.equals(r) || W_GUEST.equals(r) || W_LOST.equals(r) || W_STALE.equals(r)
                || W_RESTORED.equals(r) || W_SIGNOUT.equals(r);
    }

    /** Record a sign-out event? Account switches only when a Google identity was really there before;
     *  session events (lost / stale / restored) always. */
    static boolean record(String reason, String gmailBefore) {
        if (!knownReason(reason)) return false;
        if (W_LOST.equals(reason) || W_STALE.equals(reason) || W_RESTORED.equals(reason)) return true;
        return has(gmailBefore);
    }

    /** Show the line only when an event was recorded (reason known and time set). */
    static boolean showLine(String reason, long at) { return knownReason(reason) && at > 0; }

    /** Short error code for the line: letters/digits/_ only, max 32 chars ("" if none). */
    static String code(String msg) {
        if (msg == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < msg.length() && b.length() < 32; i++) {
            char c = msg.charAt(i);
            if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_') b.append(c);
            else if (b.length() > 0) break;
        }
        return b.toString();
    }
}
