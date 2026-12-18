package com.novarion.app.nv;

/**
 * NovarioN 1.23 r2 (task 11): Cloudflare workers.dev subdomain resolver, pure logic (no android.*; also copied into Studio 1.10).
 *
 * Nova will rename his account subdomain natanaelsimarmata77.workers.dev -> novarion.workers.dev. Every worker URL is
 * https://<worker>.<sub>.workers.dev, so one account-wide "sub" decides all three workers (glink, supporters, spotify).
 *
 * Rules (task 11):
 *  - the CURRENT (old) subdomain is always tried first; until Nova claims "novarion" that name could belong to someone else.
 *  - fallback to the new subdomain only when the old one is DEAD = DNS / connection failure, or the Cloudflare platform
 *    answer "error code: 1xxx" (no Worker behind that hostname, e.g. HTTP 404 "error code: 1042", 530 "1016"). A normal worker
 *    HTTP 4xx/5xx is NOT a reason to switch.
 *  - the new subdomain is only accepted when its /health answers JSON with OUR service name (VERIFIED).
 *  - the last working subdomain is remembered; while on the new one the old one is re-probed at most every 12 h
 *    (old-first again if it ever comes back), a working choice is re-checked at most every 10 min.
 */
public final class Nv153HostPure {
    private Nv153HostPure() {}

    public static final String OLD = "natanaelsimarmata77";
    public static final String NEW = "novarion";
    public static final String GLINK = "novarion-glink", SUPP = "novarion-supporters", SPOT = "plain-novarion-spotify";

    public static final int DEAD = 0, ALIVE = 1, VERIFIED = 2;
    public static final long FRESH_MS = 10L * 60L * 1000L;          // a checked choice is trusted this long (per process)
    public static final long FAIL_MS = 60L * 1000L;                // both unusable: wait this long before probing again
    public static final long OLD_RETRY_MS = 12L * 3600L * 1000L;    // while on NEW: probe OLD again after this

    public static String base(String svc, String sub) {
        return "https://" + svc + "." + (NEW.equals(sub) ? NEW : OLD) + ".workers.dev";
    }

    /** /health service name each worker reports (glink v2/v3, supporter v5, spotify proxy). */
    public static String serviceOf(String svc) {
        if (GLINK.equals(svc)) return "novarion-glink";
        if (SUPP.equals(svc)) return "novarion-supporter";
        if (SPOT.equals(svc)) return "novarion-spotify";
        return "";
    }

    /** Classifies one probe of https://<svc>.<sub>.workers.dev/health. code < 0 = no HTTP answer (DNS/connect/TLS/timeout). */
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

    /** Cloudflare's own answer when no Worker serves the hostname ("error code: 1042", HTTP 530/1016 page ...). */
    public static boolean platformError(int code, String b) {
        if (code == 530) return true;
        if (code < 400) return false;
        String s = b == null ? "" : b.trim().toLowerCase(java.util.Locale.ROOT);
        if (s.matches("error code: ?1\\d{3}")) return true;
        return s.length() < 4000 && (s.contains("error 1042") || s.contains("error code 1042") || s.contains("error 1016")
                || s.contains("error code: 1042") || s.contains("error code: 1016"));
    }

    /** Tiny JSON string lookup for {"service":"x"} (no org.json so it runs on the VM; values have no escapes). */
    static String jsonString(String json, String key) {
        String k = "\"" + key + "\"";
        int i = json.indexOf(k);
        if (i < 0) return "";
        i = json.indexOf(':', i + k.length());
        if (i < 0) return "";
        int q = json.indexOf('"', i + 1);
        if (q < 0) return "";
        // only whitespace between ':' and '"'
        for (int j = i + 1; j < q; j++) if (!Character.isWhitespace(json.charAt(j))) return "";
        int e = json.indexOf('"', q + 1);
        return e < 0 ? "" : json.substring(q + 1, e);
    }

    public interface Prober { int probe(String svc, String sub); }

    /** Persistent state (prefs on Android, fields in tests). */
    public static final class State {
        public String sub = OLD;      // last working subdomain
        public long checkedAt;        // when sub was last confirmed (per process; not persisted)
        public long oldProbeAt;       // last time OLD was probed while sub == NEW (persisted)
        public long failAt;           // both hosts unusable at this time (per process): no new probes for FAIL_MS
    }

    /** Ensures a working subdomain for svc; returns the subdomain to use (unchanged when nothing answers). */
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
            return st.sub;   // nothing usable: keep the remembered one, retry after FAIL_MS
        }
        int n = p.probe(svc, NEW);
        if (n != DEAD) { st.checkedAt = now; return NEW; }   // was verified before; a worker 4xx/5xx is not a reason to switch
        int o = p.probe(svc, OLD);
        st.oldProbeAt = now;
        if (o != DEAD) { st.sub = OLD; st.checkedAt = now; return OLD; }
        st.failAt = now;
        return st.sub;
    }
}
