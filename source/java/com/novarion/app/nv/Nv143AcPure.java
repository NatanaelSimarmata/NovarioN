package com.novarion.app.nv;


final class Nv143AcPure {
    private Nv143AcPure() {}

    static final String CREATOR_MAIL = "creator@example.invalid" ;
    static final String ADMIN = "OlnqaVrya8VnVI8Wy57bp5Ip5Y42";

    static final String REC_UID = "5naKu4hHvUMGsC20thbXx8ZDXhg2";
    static final String REC_OLD = "k7q07pI09oRtBASJck5usIyWaeA2";
    static final long REC_JOINED = 1226077200000L;
    static final boolean RECOVERY_OFF = true;


    static final class Claims {
        String sub;
        String email;
        boolean verified;
        boolean google;
        String provider;
        Claims() {}
        Claims(String sub, String email, boolean verified, boolean google, String provider) {
            this.sub = sub; this.email = email; this.verified = verified; this.google = google; this.provider = provider;
        }
    }

    static boolean eq(String a, String b) { return a != null && b != null && a.length() > 0 && a.equals(b); }


    static boolean creatorToken(String curUid, Claims c) {
        if (c == null || !eq(curUid, c.sub)) return false;
        String m = c.email == null ? "" : c.email.trim();
        return c.verified && CREATOR_MAIL.equalsIgnoreCase(m);
    }


    static boolean isAdmin(String curUid, String curUserId, Claims c) {
        if (creatorToken(curUid, c)) return true;
        return eq(ADMIN, curUid) || eq(ADMIN, curUserId);
    }


    static final int D_LINKED = 0;
    static final int D_SWITCH = 1;
    static final int D_ADOPT = 2;
    static final int D_DIALOG = 3;
    static final int D_BUSY = 4;


    static int decide(boolean linkOk, String gUid, String curUid, boolean curHas, int otherCode, boolean otherHas) {
        if (linkOk) return D_LINKED;
        if (gUid == null || gUid.length() == 0) return D_BUSY;
        if (gUid.equals(curUid)) return D_LINKED;
        if (otherCode != 200 && otherCode != 404) return D_BUSY;
        boolean other = otherCode == 200 && otherHas;
        if (!curHas) return D_SWITCH;
        if (!other) return D_ADOPT;
        return D_DIALOG;
    }


    static boolean mayDelete(String curUid, String gUid, Claims cur, boolean lookupOk, boolean lookupGoogle) {
        if (curUid == null || curUid.length() == 0) return false;
        if (curUid.equals(gUid) || ADMIN.equals(curUid) || REC_UID.equals(curUid)) return false;
        if (!lookupOk || lookupGoogle) return false;
        if (cur != null && eq(cur.sub, curUid) && (cur.google || (cur.email != null && cur.email.length() > 0))) return false;
        return true;
    }


    static final int S_OK = 0, S_STALE = 1, S_ADOPT_GUID = 2, S_UNKNOWN = 3;
    static int stale(String gmail, String gUidPref, String curUid, Claims c) {
        if (gmail == null || gmail.length() == 0 || curUid == null || curUid.length() == 0) return S_OK;
        if (ADMIN.equals(curUid)) return S_OK;
        if (gUidPref != null && gUidPref.length() > 0) return gUidPref.equals(curUid) ? S_OK : S_STALE;

        if (c == null || !eq(c.sub, curUid)) return S_UNKNOWN;
        if (c.google) return S_ADOPT_GUID;
        boolean noMail = c.email == null || c.email.length() == 0;
        if (noMail && "anonymous".equals(c.provider)) return S_STALE;
        return S_UNKNOWN;
    }


    static boolean recoveryDue(boolean done, String curUid, String localUserId, Claims c) {
        if (RECOVERY_OFF) return false;
        if (done) return false;
        if (!REC_UID.equals(curUid)) return false;
        if (!creatorToken(curUid, c)) return false;
        return !REC_OLD.equals(localUserId);
    }


    static long joinedFor(boolean creator, boolean lockedHere, long here, long computed, long otherCreatorLocked) {
        if (lockedHere && here > 0) return here;
        if (creator && otherCreatorLocked > 0 && (computed <= 0 || otherCreatorLocked < computed)) return otherCreatorLocked;
        return computed;
    }
}
