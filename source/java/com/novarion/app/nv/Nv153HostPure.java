package com.novarion.app.nv;


public final class Nv153HostPure {
    private Nv153HostPure() {}

    public static final String OLD = "natanaelsimarmata77";
    public static final String NEW = "novarion";
    public static final String GLINK = "novarion-glink", SUPP = "novarion-supporters", SPOT = "plain-novarion-spotify";

    public static final int DEAD = 0, ALIVE = 1, VERIFIED = 2;
    public static final long FRESH_MS = 10L * 60L * 1000L;
    public static final long FAIL_MS = 60L * 1000L;
    public static final long OLD_RETRY_MS = 12L * 3600L * 1000L;

    public static String base(String svc, String sub) {
        return "https://" + svc + "." + (NEW.equals(sub) ? NEW : OLD) + ".workers.dev";
    }


    public static String serviceOf(String svc) {
        if (GLINK.equals(svc)) return "novarion-glink";
        if (SUPP.equals(svc)) return "novarion-supporter";
        if (SPOT.equals(svc)) return "novarion-spotify";
        return "";
    }


    public static int classify(String svc, int code, String body) {
        if (code <= 0) return DEAD;
        String b = body == null ? "" : body.trim();
        if (platformError(code, b)) return DEAD;
        String want = serviceOf(svc);
        if (code == 200 && want.length() > 0 && b.startsWith("{")) {
            String s = jsonString(b, "service");
            if (want.equals(s)) return VERIFIED;
        }
        return ALIVE;
    }


    public static boolean platformError(int code, String b) {
        if (code == 530) return true;
        if (code < 400) return false;
        String s = b == null ? "" : b.trim().toLowerCase(java.util.Locale.ROOT);
        if (s.matches("error code: ?1\\d{3}")) return true;
        return s.length() < 4000 && (s.contains("error 1042") || s.contains("error code 1042") || s.contains("error 1016")
                || s.contains("error code: 1042") || s.contains("error code: 1016"));
    }


    static String jsonString(String json, String key) {
        String k = "\"" + key + "\"";
        int i = json.indexOf(k);
        if (i < 0) return "";
        i = json.indexOf(':', i + k.length());
        if (i < 0) return "";
        int q = json.indexOf('"', i + 1);
        if (q < 0) return "";

        for (int j = i + 1; j < q; j++) if (!Character.isWhitespace(json.charAt(j))) return "";
        int e = json.indexOf('"', q + 1);
        return e < 0 ? "" : json.substring(q + 1, e);
    }

    public interface Prober { int probe(String svc, String sub); }


    public static final class State {
        public String sub = OLD;
        public long checkedAt;
        public long oldProbeAt;
        public long failAt;
    }


    public static String resolve(State st, String svc, Prober p, long now) {
        if (st.sub == null || !(NEW.equals(st.sub) || OLD.equals(st.sub))) st.sub = OLD;
        if (st.checkedAt > 0 && now - st.checkedAt < FRESH_MS && now >= st.checkedAt) return st.sub;
        if (st.failAt > 0 && now - st.failAt < FAIL_MS && now >= st.failAt) return st.sub;
        boolean oldFirst = OLD.equals(st.sub) || now - st.oldProbeAt >= OLD_RETRY_MS || now < st.oldProbeAt;
        if (oldFirst) {
            int o = p.probe(svc, OLD);
            if (NEW.equals(st.sub)) st.oldProbeAt = now;
            if (o != DEAD) { st.sub = OLD; st.checkedAt = now; return OLD; }
            int n = p.probe(svc, NEW);
            if (n == VERIFIED) { st.sub = NEW; st.checkedAt = now; st.oldProbeAt = now; return NEW; }
            st.failAt = now;
            return st.sub;
        }
        int n = p.probe(svc, NEW);
        if (n != DEAD) { st.checkedAt = now; return NEW; }
        int o = p.probe(svc, OLD);
        st.oldProbeAt = now;
        if (o != DEAD) { st.sub = OLD; st.checkedAt = now; return OLD; }
        st.failAt = now;
        return st.sub;
    }
}
