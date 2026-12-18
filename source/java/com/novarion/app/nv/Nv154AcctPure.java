package com.novarion.app.nv;


final class Nv154AcctPure {
    private Nv154AcctPure() {}

    static boolean has(String s) { return s != null && s.length() > 0; }
    static boolean eq(String a, String b) { return has(a) && has(b) && a.equals(b); }


    static final int R_OK = 0;
    static final int R_TRANSIENT = 1;
    static final int R_DEAD = 2;


    static final String[] DEAD = {"TOKEN_EXPIRED", "USER_DISABLED", "USER_NOT_FOUND", "INVALID_REFRESH_TOKEN", "MISSING_REFRESH_TOKEN"};


    static int classify(int code, boolean hasTok, String msg) {
        if (code >= 200 && code < 300) return hasTok ? R_OK : R_TRANSIENT;
        if (code == 400 && msg != null) {
            String m = msg.trim().toUpperCase(java.util.Locale.ROOT);
            for (String d : DEAD) if (m.startsWith(d)) return R_DEAD;
        }
        return R_TRANSIENT;
    }


    static final int A_NULL = 0;
    static final int A_SIGNUP = 1;
    static final int A_LOST = 2;

    static int afterFail(boolean hasUid, boolean hasRt, boolean google, int cls) {
        if (cls == R_OK) return A_NULL;
        if (!hasUid || !hasRt) return google ? A_LOST : A_SIGNUP;
        if (cls == R_DEAD) return google ? A_LOST : A_SIGNUP;
        return A_NULL;
    }


    static boolean googleSession(String gmail, String guid, String backupUid, String curUid, boolean tokenGoogle) {
        if (has(gmail)) return true;
        if (eq(guid, curUid) || eq(backupUid, curUid)) return true;
        return tokenGoogle;
    }


    static long backoffMs(int n) {
        if (n <= 0) return 0;
        long b = 3000L << Math.min(n - 1, 5);
        return Math.min(b, 60000L);
    }


    static final int ST_RESTORE = 0;
    static final int ST_KEEP = 1;

    static int staleAction(String guid, String curUid, String backupUid, boolean backupRt) {
        if (eq(backupUid, guid) && backupRt && !eq(backupUid, curUid)) return ST_RESTORE;
        if (!has(guid) && has(backupUid) && backupRt && !eq(backupUid, curUid)) return ST_RESTORE;
        return ST_KEEP;
    }


    static boolean sameAccount(String otherId, String me, String g, String lostUid) {
        if (!has(otherId)) return false;
        if (eq(otherId, me)) return true;
        return eq(g, lostUid);
    }


    static final String W_SWITCH = "switch", W_ADOPT = "adopt", W_GUEST = "guest", W_LOST = "lost", W_STALE = "stale",
            W_RESTORED = "restored", W_SIGNOUT = "signout";

    static boolean knownReason(String r) {
        return W_SWITCH.equals(r) || W_ADOPT.equals(r) || W_GUEST.equals(r) || W_LOST.equals(r) || W_STALE.equals(r)
                || W_RESTORED.equals(r) || W_SIGNOUT.equals(r);
    }


    static boolean record(String reason, String gmailBefore) {
        if (!knownReason(reason)) return false;
        if (W_LOST.equals(reason) || W_STALE.equals(reason) || W_RESTORED.equals(reason)) return true;
        return has(gmailBefore);
    }


    static boolean showLine(String reason, long at) { return knownReason(reason) && at > 0; }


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
