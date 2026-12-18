package com.novarion.app.nv;

/**
 * NovarioN 1.06 vc43 worker "acct": pure decision logic (no Android classes) so it can be unit-tested on the VM
 * (qa143/acct). Used by Nv143Ac, Nv143AcDlg, Nv143AcRec, Nv113Glink, Nv122Id, Nv116.
 */
final class Nv143AcPure {
    private Nv143AcPure() {}

    static final String CREATOR_MAIL = "creator@example.invalid" /* REDACTED for source publication: creator e-mail removed */;
    static final String ADMIN = "OlnqaVrya8VnVI8Wy57bp5Ip5Y42";
    /** One-time recovery (Nova 2026-12-10 15:37 "akun lama aja"). */
    static final String REC_UID = "5naKu4hHvUMGsC20thbXx8ZDXhg2";     // Firebase uid now holding Nova's Google identity
    static final String REC_OLD = "k7q07pI09oRtBASJck5usIyWaeA2";     // old NovarioN account (data, photo)
    static final long REC_JOINED = 1226077200000L;
    static final boolean RECOVERY_OFF = true;                           // 1.12 vc49: one-time recovery disabled for good                      // 08 Nov 2008 00:00 WIB (= 07 Nov 2008 17:00 UTC)

    /** Claims of a Firebase ID token that matter here (parsed by Nv143Ac.claims). */
    static final class Claims {
        String sub;            // user_id / sub = Firebase uid the token belongs to
        String email;
        boolean verified;      // email_verified
        boolean google;        // firebase.identities has "google.com"
        String provider;       // firebase.sign_in_provider
        Claims() {}
        Claims(String sub, String email, boolean verified, boolean google, String provider) {
            this.sub = sub; this.email = email; this.verified = verified; this.google = google; this.provider = provider;
        }
    }

    static boolean eq(String a, String b) { return a != null && b != null && a.length() > 0 && a.equals(b); }

    /** The token is the CURRENT uid's and carries Nova's verified creator e-mail. */
    static boolean creatorToken(String curUid, Claims c) {
        if (c == null || !eq(curUid, c.sub)) return false;
        String m = c.email == null ? "" : c.email.trim();
        return c.verified && CREATOR_MAIL.equalsIgnoreCase(m);
    }

    /** ∞ / THE CREATORS: only the current uid's token claims, or the old admin uid (Firebase uid or current NovarioN id).
     *  Never a cached pref such as nv113_gmail. */
    static boolean isAdmin(String curUid, String curUserId, Claims c) {
        if (creatorToken(curUid, c)) return true;
        return eq(ADMIN, curUid) || eq(ADMIN, curUserId);
    }

    // ------------------------------------------------------------------ "Tautkan dengan Google" decision table
    static final int D_LINKED = 0;    // Google linked to this uid (new link, or it already was this uid)
    static final int D_SWITCH = 1;    // this phone's account has no data: switch to the Google account silently
    static final int D_ADOPT = 2;     // Google identity exists but has no NovarioN account: phone moves to it, local data kept
    static final int D_DIALOG = 3;    // both have data: themed dialog Batal / Hapus akun tamu
    static final int D_BUSY = 4;      // server/network problem: nothing changes

    /**
     * @param linkOk   signInWithIdp with the current token linked Google to the current uid
     * @param gUid     Firebase uid that owns the Google identity (null if unknown)
     * @param curUid   current Firebase uid
     * @param curHas   this phone's account has data (a name)
     * @param otherCode HTTP-ish result of reading the Google account's NovarioN profile: 200 found, 404 none, else error
     * @param otherHas the Google account's NovarioN profile has a name
     */
    static int decide(boolean linkOk, String gUid, String curUid, boolean curHas, int otherCode, boolean otherHas) {
        if (linkOk) return D_LINKED;
        if (gUid == null || gUid.length() == 0) return D_BUSY;
        if (gUid.equals(curUid)) return D_LINKED;
        if (otherCode != 200 && otherCode != 404) return D_BUSY;     // never guess "empty" on a read error
        boolean other = otherCode == 200 && otherHas;
        if (!curHas) return D_SWITCH;
        if (!other) return D_ADOPT;
        return D_DIALOG;
    }

    /** May the current phone account be deleted (Firestore + Firebase Auth user)? Never a Google-linked account,
     *  never the admin uid, never the Google account itself, and only when we are sure (lookup ok, anonymous). */
    static boolean mayDelete(String curUid, String gUid, Claims cur, boolean lookupOk, boolean lookupGoogle) {
        if (curUid == null || curUid.length() == 0) return false;
        if (curUid.equals(gUid) || ADMIN.equals(curUid) || REC_UID.equals(curUid)) return false;
        if (!lookupOk || lookupGoogle) return false;
        if (cur != null && eq(cur.sub, curUid) && (cur.google || (cur.email != null && cur.email.length() > 0))) return false;
        return true;
    }

    /** nv113_gmail says "Google linked" but the current Firebase uid is not the Google one any more (e.g. its Auth user
     *  was deleted -> NvFb.auth signed up a new anonymous uid). gUidPref = uid saved when Google was linked (vc43+). */
    static final int S_OK = 0, S_STALE = 1, S_ADOPT_GUID = 2, S_UNKNOWN = 3;
    static int stale(String gmail, String gUidPref, String curUid, Claims c) {
        if (gmail == null || gmail.length() == 0 || curUid == null || curUid.length() == 0) return S_OK;
        if (ADMIN.equals(curUid)) return S_OK;
        if (gUidPref != null && gUidPref.length() > 0) return gUidPref.equals(curUid) ? S_OK : S_STALE;
        // installs from vc42 and older: decide from the current token only when it is clearly this uid's
        if (c == null || !eq(c.sub, curUid)) return S_UNKNOWN;
        if (c.google) return S_ADOPT_GUID;
        boolean noMail = c.email == null || c.email.length() == 0;
        if (noMail && "anonymous".equals(c.provider)) return S_STALE;
        return S_UNKNOWN;
    }

    /** One-time creator recovery runs only on Nova's phone in exactly the broken state. */
    static boolean recoveryDue(boolean done, String curUid, String localUserId, Claims c) {
        if (RECOVERY_OFF) return false;   // 1.12 vc49 task 8: profiles/k7q is gone, Nova stays on 5naKu — never switch back
        if (done) return false;
        if (!REC_UID.equals(curUid)) return false;
        if (!creatorToken(curUid, c)) return false;
        return !REC_OLD.equals(localUserId);
    }

    /** Join date to publish. Never lock a newer date for the creator when a locked creator profile already exists
     *  elsewhere (ids/∞ owner, older). Otherwise unchanged (vc42 logic result 'computed'). */
    static long joinedFor(boolean creator, boolean lockedHere, long here, long computed, long otherCreatorLocked) {
        if (lockedHere && here > 0) return here;
        if (creator && otherCreatorLocked > 0 && (computed <= 0 || otherCreatorLocked < computed)) return otherCreatorLocked;
        return computed;
    }
}
