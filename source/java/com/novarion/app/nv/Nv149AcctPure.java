package com.novarion.app.nv;

/**
 * NovarioN 1.12 vc49 worker "acct": pure logic (no Android) — unit-tested in qa149/acct.
 *  - errKey/errCode: Firebase Auth error text -> message key + short code (task 4, never a raw code alone).
 *  - pickOther: which NovarioN id a Google login restores (task 8: never guess on a read error; the creator's
 *    Google account without glinks goes to the profile ids/∞ points to).
 *  - protectedId / mayMoveInf / infJoined: the ∞ account is never deleted or moved, join date always REC_JOINED.
 */
final class Nv149AcctPure {
    private Nv149AcctPure() {}

    static final String INF = "\u221E";

    // ================================================================== task 4: login errors
    static final String E_NET = "net", E_EMAIL = "email", E_FED = "fed", E_IDP = "idp", E_DISABLED = "disabled",
            E_MANY = "many", E_SESSION = "session", E_SETUP = "setup", E_OTHER = "other";

    /** Firebase error text ("EMAIL_EXISTS", "INVALID_IDP_RESPONSE : ...", "net", "" ...) -> message key suffix. */
    static String errKey(String err) {
        if (err == null) return E_NET;
        String e = err.trim().toUpperCase(java.util.Locale.ROOT);
        if (e.length() == 0 || e.equals("NET") || e.contains("NETWORK") || e.contains("TIMEOUT") || e.contains("UNAVAILABLE")) return E_NET;
        if (e.contains("EMAIL_EXISTS") || e.contains("NEED_CONFIRMATION") || e.contains("ACCOUNT_EXISTS")) return E_EMAIL;
        if (e.contains("FEDERATED_USER_ID_ALREADY_LINKED") || e.contains("CREDENTIAL_ALREADY_IN_USE")) return E_FED;
        if (e.contains("INVALID_IDP_RESPONSE") || e.contains("MISSING_OR_INVALID_NONCE") || e.contains("INVALID_CREDENTIAL")
                || e.contains("INVALID_ID_TOKEN") || e.contains("MISSING_ID_TOKEN")) return E_IDP;
        if (e.contains("USER_DISABLED")) return E_DISABLED;
        if (e.contains("TOO_MANY_ATTEMPTS") || e.contains("QUOTA_EXCEEDED") || e.contains("RESOURCE_EXHAUSTED")) return E_MANY;
        if (e.contains("CREDENTIAL_TOO_OLD") || e.contains("TOKEN_EXPIRED") || e.contains("INVALID_REFRESH_TOKEN")
                || e.contains("USER_NOT_FOUND")) return E_SESSION;
        if (e.contains("OPERATION_NOT_ALLOWED") || e.contains("CONFIGURATION_NOT_FOUND") || e.contains("API KEY")
                || e.contains("API_KEY") || e.contains("PERMISSION_DENIED") || e.equals("KEY") || e.contains("ADMIN_ONLY")) return E_SETUP;
        return E_OTHER;
    }

    /** Short technical code shown in brackets AFTER the explanation ("INVALID_IDP_RESPONSE : x" -> "INVALID_IDP_RESPONSE");
     *  null for network errors / nothing usable. Only [A-Z0-9_], max 40 chars. */
    static String errCode(String err) {
        if (err == null) return null;
        String e = err.trim();
        int i = e.indexOf(" : "); if (i > 0) e = e.substring(0, i);
        i = e.indexOf(':'); if (i > 0) e = e.substring(0, i);
        e = e.trim().toUpperCase(java.util.Locale.ROOT).replace(' ', '_');
        StringBuilder b = new StringBuilder();
        for (int k = 0; k < e.length() && b.length() < 40; k++) {
            char c = e.charAt(k);
            if ((c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_') b.append(c);
        }
        String s = b.toString();
        if (s.length() == 0 || s.equals("NET")) return null;
        return s;
    }

    // ================================================================== task 8: which account a Google login restores
    /**
     * @param glCode   result of GET glinks/{g}: 200 found, 404 none, anything else = error (-1 network)
     * @param glUser   glinks/{g}.userId (null/empty if none)
     * @param g        Firebase uid that owns the Google identity
     * @param creator  the Google token is Nova's verified creator e-mail
     * @param infCode  GET ids/∞ result (only used for the creator without glinks)
     * @param infUid   ids/∞.uid
     * @param infProf  GET profiles/{infUid} result
     * @return NovarioN id to restore, or null = "server busy, change nothing"
     */
    static String pickOther(int glCode, String glUser, String g, boolean creator, int infCode, String infUid, int infProf) {
        if (g == null || g.length() == 0) return null;
        if (glCode == 200 && glUser != null && glUser.length() > 0) return glUser;
        if (glCode != 200 && glCode != 404) return null;              // vc43 silently fell back to g here (task 8 root cause part)
        if (!creator) return g;
        if (infCode != 200 && infCode != 404) return null;
        if (infCode == 404 || infUid == null || infUid.length() == 0) return g;
        if (infProf == 200) return infUid;                             // the ∞ profile survives -> Nova goes there
        if (infProf == 404) return g;
        return null;
    }

    /** Never delete these accounts' data (∞ profile, Nova's current/old ids, Studio admin). */
    static boolean protectedId(String id, String nid) {
        if (INF.equals(nid == null ? null : nid.trim())) return true;
        return id != null && (id.equals(Nv143AcPure.REC_UID) || id.equals(Nv143AcPure.REC_OLD) || id.equals(Nv143AcPure.ADMIN));
    }

    /** ids/∞ may be moved to the current account only when the profile it points to no longer exists (404). */
    static boolean mayMoveInf(String target, String me, int targetProfCode) {
        if (target == null || target.length() == 0) return true;
        if (target.equals(me)) return true;
        return targetProfCode == 404;
    }

    /** Join date of the ∞ (creator) account: always 08 Nov 2008 00:00 WIB. */
    static long infJoined(boolean creator, long v) { return creator ? Nv143AcPure.REC_JOINED : v; }

    /** Profile needs the creator join-date fix PATCH (rules 1.24: creator + member, only joined/jl). */
    static boolean needJoinFix(boolean creator, int profCode, long joined, boolean jl) {
        return creator && profCode == 200 && (joined != Nv143AcPure.REC_JOINED || !jl);
    }

    /** One-time migration of the content country (task 6). */
    static boolean needUsMigration(boolean done) { return !done; }
}
