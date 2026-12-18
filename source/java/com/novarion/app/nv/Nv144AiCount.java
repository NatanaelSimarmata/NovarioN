package com.novarion.app.nv;


final class Nv144AiCount {
    private Nv144AiCount() {}

    static final int LIMIT = Nv143AiPure.LIMIT;


    static final class Doc {
        boolean ok, exists; String d; int n; String upd;
        static Doc missing() { Doc x = new Doc(); x.ok = true; return x; }
        static Doc unreadable() { return new Doc(); }
    }

    interface Server {
        Doc read() throws Exception;

        int write(String d, int n, Doc base) throws Exception;
    }

    interface Local {
        String d(); int n();

        void save(String d, int n);
    }

    static final class Ticket {
        boolean allow, limit, creator, failOpen;
        String today; Nv143AiPure.Plan plan; Doc base;
    }


    static final int NONE = 0, COUNTED = 1, FAIL_OPEN = 2, LIMIT_RACE = 3;


    static Ticket check(boolean creator, String today, Server s, Local l) {
        Ticket t = new Ticket(); t.today = today;
        if (creator) { t.allow = true; t.creator = true; return t; }
        if (Nv143AiPure.remaining(today, l.d(), l.n()) <= 0) { t.limit = true; return t; }
        Doc g = null;
        if (s != null) { try { g = s.read(); } catch (Throwable e) { g = null; } }
        if (g == null || !g.ok) { t.allow = true; t.failOpen = true; return t; }
        Nv143AiPure.Plan p = Nv143AiPure.plan(false, today, g.exists ? g.d : null, g.exists ? g.n : 0, l.d(), l.n());
        if (p.limit) { l.save(p.d, p.shown); t.limit = true; return t; }
        t.allow = true; t.plan = p; t.base = g;
        return t;
    }


    static int commit(Ticket t, Server s, Local l) {
        if (t == null || !t.allow || t.creator) return NONE;
        if (t.failOpen || s == null || t.plan == null) { localPlus(t.today, l); return FAIL_OPEN; }
        Nv143AiPure.Plan p = t.plan; Doc base = t.base;
        for (int attempt = 0; attempt < 2; attempt++) {
            int wc;
            try { wc = s.write(p.d, p.n, base); } catch (Throwable e) { wc = 0; }
            if (wc >= 200 && wc < 300) { l.save(p.d, p.shown); return COUNTED; }
            if (wc != 409 && wc != 400) { l.save(p.d, p.shown); return FAIL_OPEN; }

            Doc g = null;
            try { g = s.read(); } catch (Throwable e) { g = null; }
            if (g == null || !g.ok) { l.save(p.d, p.shown); return FAIL_OPEN; }
            Nv143AiPure.Plan q = Nv143AiPure.plan(false, t.today, g.exists ? g.d : null, g.exists ? g.n : 0, l.d(), l.n());
            if (q.limit) { l.save(q.d, LIMIT); return LIMIT_RACE; }
            p = q; base = g;
        }
        l.save(p.d, p.shown);
        return FAIL_OPEN;
    }


    static void localPlus(String today, Local l) {
        String od = l.d(); int on = l.n();
        int n = od != null && od.equals(today) ? on + 1 : 1;
        l.save(today, Math.min(LIMIT, n));
    }
}
