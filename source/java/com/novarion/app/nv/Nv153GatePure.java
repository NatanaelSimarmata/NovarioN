package com.novarion.app.nv;

/**
 * NovarioN 1.23 r2 (task 13): gate decision, pure logic (no android.*), unit-tested in qa153/gate.
 *
 * Firestore:
 *   config/app  {enabled, message}              read by 1.01–1.14 (Studio: same plain text)
 *   config/app2 {enabled, message, minVc}       read by 1.15 … first 1.23 vc23
 *   config/app3 {enabled, allowVc, msg, off, offMsg}  NEW, read by 1.23 r2+
 * Studio 1.10 "Blokir versi selain 1.23 (vc23)" writes app3 {enabled:true, allowVc:23, msg} AND app2 enabled=false
 * (every older build incl. the first 1.23 vc23, which has no app3 code). r2 therefore ignores app2.enabled while app3 allows it;
 * the 'NovarioN aktif' switch is then carried by app3.off / app3.offMsg (Studio 1.10 writes it there while the block is on).
 */
public final class Nv153GatePure {
    private Nv153GatePure() {}

    public static final class R {
        public boolean off;        // app blocked (ks_disabled)
        public String msg = "";    // message for the old maintenance screen (ks_msg)
        public boolean exact;      // show the NEW 'Pembaruan Aplikasi' screen (Nv153Gate) instead
        public String exactMsg = "";
    }

    /** app3 present + switched on + a sane allowVc. */
    public static boolean app3Active(boolean a3, boolean en3, long allowVc) { return a3 && en3 && allowVc > 0; }

    public static R decide(boolean ban, String bmsg, String defBan,
                           boolean a3, boolean en3, long allowVc, String msg3, boolean off3, String offMsg3,
                           boolean en2, String msg2, long minVc, String defOld, int vc) {
        R r = new R();
        bmsg = t(bmsg); msg3 = t(msg3); offMsg3 = t(offMsg3); msg2 = t(msg2);
        if (ban) { r.off = true; r.msg = bmsg.length() > 0 ? bmsg : defBan; return r; }
        if (app3Active(a3, en3, allowVc)) {
            if (vc != allowVc) { r.off = true; r.exact = true; r.exactMsg = msg3; r.msg = msg3; return r; }
            // this build is the allowed one: app2.enabled=false is meant for older builds -> ignored here
            if (minVc > vc) { r.off = true; r.msg = defOld; return r; }
            r.off = off3; r.msg = off3 ? offMsg3 : "";
            return r;
        }
        // legacy (app3 missing / switched off): unchanged 1.15+ behaviour
        if (minVc > vc) { r.off = true; r.msg = msg2.length() > 0 ? msg2 : defOld; return r; }
        r.off = !en2; r.msg = msg2;
        return r;
    }

    static String t(String s) { return s == null ? "" : s.trim(); }
}
