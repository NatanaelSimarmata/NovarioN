package com.novarion.app.nv;

/**
 * NovarioN 1.07 vc44 (worker "ai") — pure flow of the daily AI counter (VM-tested, qa144/ai).
 * vc43 reserved 1 count BEFORE the AI call, so a failed request (network, every model busy/out of quota, error)
 * still used one of the 8. Now (Nova brief vc44): CHECK before (read aiuse/{u}; 8/8 -> limit message, no AI call)
 * and COMMIT after success (write n+1 only once the AI returned a usable answer / function call).
 *
 * Unchanged: Firestore doc aiuse/{u} {d, n, at}, rules 1.24 (n == old n + 1 or 1 on a new day, n <= 8), local cache
 * cap (phone never above 8/day), fail-open when the counter can't be read/written (AI still works, local count only),
 * creator/∞ unlimited (never reads/writes). Race: if the post-success write loses (another device reached 8 first)
 * the answer is still shown (it was produced) and the local cache becomes 8/8.
 */
final class Nv144AiCount {
    private Nv144AiCount() {}

    static final int LIMIT = Nv143AiPure.LIMIT;

    /** Server document as read (ok=false: unreadable -> fail-open). */
    static final class Doc {
        boolean ok, exists; String d; int n; String upd;
        static Doc missing() { Doc x = new Doc(); x.ok = true; return x; }
        static Doc unreadable() { return new Doc(); }
    }

    interface Server {
        Doc read() throws Exception;
        /** HTTP code of the guarded :commit (precondition = base.upd or exists:false). 0 = network. */
        int write(String d, int n, Doc base) throws Exception;
    }

    interface Local {
        String d(); int n();
        /** Saves the cached counter (implementations keep the higher n on the same day, capped at LIMIT). */
        void save(String d, int n);
    }

    static final class Ticket {
        boolean allow, limit, creator, failOpen;
        String today; Nv143AiPure.Plan plan; Doc base;
    }

    // commit() results
    static final int NONE = 0, COUNTED = 1, FAIL_OPEN = 2, LIMIT_RACE = 3;

    /** Before the AI call. allow=false + limit=true -> show the limit message, NO AI call. */
    static Ticket check(boolean creator, String today, Server s, Local l) {
        Ticket t = new Ticket(); t.today = today;
        if (creator) { t.allow = true; t.creator = true; return t; }
        if (Nv143AiPure.remaining(today, l.d(), l.n()) <= 0) { t.limit = true; return t; }   // local cap, no network
        Doc g = null;
        if (s != null) { try { g = s.read(); } catch (Throwable e) { g = null; } }
        if (g == null || !g.ok) { t.allow = true; t.failOpen = true; return t; }
        Nv143AiPure.Plan p = Nv143AiPure.plan(false, today, g.exists ? g.d : null, g.exists ? g.n : 0, l.d(), l.n());
        if (p.limit) { l.save(p.d, p.shown); t.limit = true; return t; }
        t.allow = true; t.plan = p; t.base = g;
        return t;
    }

    /** After the AI returned a usable answer / function call. Never call it for a failed request. */
    static int commit(Ticket t, Server s, Local l) {
        if (t == null || !t.allow || t.creator) return NONE;
        if (t.failOpen || s == null || t.plan == null) { localPlus(t.today, l); return FAIL_OPEN; }
        Nv143AiPure.Plan p = t.plan; Doc base = t.base;
        for (int attempt = 0; attempt < 2; attempt++) {
            int wc;
            try { wc = s.write(p.d, p.n, base); } catch (Throwable e) { wc = 0; }
            if (wc >= 200 && wc < 300) { l.save(p.d, p.shown); return COUNTED; }
            if (wc != 409 && wc != 400) { l.save(p.d, p.shown); return FAIL_OPEN; }   // denied (rules) / network: local only
            // precondition failed: another device counted in between -> re-read and re-plan once
            Doc g = null;
            try { g = s.read(); } catch (Throwable e) { g = null; }
            if (g == null || !g.ok) { l.save(p.d, p.shown); return FAIL_OPEN; }
            Nv143AiPure.Plan q = Nv143AiPure.plan(false, t.today, g.exists ? g.d : null, g.exists ? g.n : 0, l.d(), l.n());
            if (q.limit) { l.save(q.d, LIMIT); return LIMIT_RACE; }   // server already at 8: answer stays, cache 8/8
            p = q; base = g;
        }
        l.save(p.d, p.shown);
        return FAIL_OPEN;
    }

    /** Fail-open counting: phone-local only, capped at LIMIT. */
    static void localPlus(String today, Local l) {
        String od = l.d(); int on = l.n();
        int n = od != null && od.equals(today) ? on + 1 : 1;
        l.save(today, Math.min(LIMIT, n));
    }
}
