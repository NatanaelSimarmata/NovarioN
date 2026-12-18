package com.novarion.app.nv;


public final class Nv153GatePure {
    private Nv153GatePure() {}

    public static final class R {
        public boolean off;
        public String msg = "";
        public boolean exact;
        public String exactMsg = "";
    }


    public static boolean app3Active(boolean a3, boolean en3, long allowVc) { return a3 && en3 && allowVc > 0; }

    public static R decide(boolean ban, String bmsg, String defBan,
                           boolean a3, boolean en3, long allowVc, String msg3, boolean off3, String offMsg3,
                           boolean en2, String msg2, long minVc, String defOld, int vc) {
        R r = new R();
        bmsg = t(bmsg); msg3 = t(msg3); offMsg3 = t(offMsg3); msg2 = t(msg2);
        if (ban) { r.off = true; r.msg = bmsg.length() > 0 ? bmsg : defBan; return r; }
        if (app3Active(a3, en3, allowVc)) {
            if (vc != allowVc) { r.off = true; r.exact = true; r.exactMsg = msg3; r.msg = msg3; return r; }

            if (minVc > vc) { r.off = true; r.msg = defOld; return r; }
            r.off = off3; r.msg = off3 ? offMsg3 : "";
            return r;
        }

        if (minVc > vc) { r.off = true; r.msg = msg2.length() > 0 ? msg2 : defOld; return r; }
        r.off = !en2; r.msg = msg2;
        return r;
    }

    static String t(String s) { return s == null ? "" : s.trim(); }
}
