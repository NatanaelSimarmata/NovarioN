package com.novarion.app.nv;


final class Nv149AcctPure {
    private Nv149AcctPure() {}

    static final String INF = "\u221E";


    static final String E_NET = "net", E_EMAIL = "email", E_FED = "fed", E_IDP = "idp", E_DISABLED = "disabled",
            E_MANY = "many", E_SESSION = "session", E_SETUP = "setup", E_OTHER = "other";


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


    static String pickOther(int glCode, String glUser, String g, boolean creator, int infCode, String infUid, int infProf) {
        if (g == null || g.length() == 0) return null;
        if (glCode == 200 && glUser != null && glUser.length() > 0) return glUser;
        if (glCode != 200 && glCode != 404) return null;
        if (!creator) return g;
        if (infCode != 200 && infCode != 404) return null;
        if (infCode == 404 || infUid == null || infUid.length() == 0) return g;
        if (infProf == 200) return infUid;
        if (infProf == 404) return g;
        return null;
    }


    static boolean protectedId(String id, String nid) {
        if (INF.equals(nid == null ? null : nid.trim())) return true;
        return id != null && (id.equals(Nv143AcPure.REC_UID) || id.equals(Nv143AcPure.REC_OLD) || id.equals(Nv143AcPure.ADMIN));
    }


    static boolean mayMoveInf(String target, String me, int targetProfCode) {
        if (target == null || target.length() == 0) return true;
        if (target.equals(me)) return true;
        return targetProfCode == 404;
    }


    static long infJoined(boolean creator, long v) { return creator ? Nv143AcPure.REC_JOINED : v; }


    static boolean needJoinFix(boolean creator, int profCode, long joined, boolean jl) {
        return creator && profCode == 200 && (joined != Nv143AcPure.REC_JOINED || !jl);
    }


    static boolean needUsMigration(boolean done) { return !done; }
}
