package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

/**
 * NovarioN 1.23 vc23 C12 "Perbarui data" — pure logic (no android.*), unit-tested in qa152/sync/.
 *  - fmt(): "Terakhir diperbarui" date/time in the 6 app languages (own month names, no Locale dependency)
 *  - parseIso(): Firestore timestampValue (RFC 3339) -> epoch ms
 *  - remind()/toastDue(): 7-day reminder rule
 *  - plan(): which sync docs to write / delete, comparing local hashes with the hashes stored ON THE SERVER
 *    (so another phone's upload or an upload interrupted by process death is never mistaken for "unchanged")
 */
public final class Nv152SyncPure {
    private Nv152SyncPure() {}

    public static final long DAY = 86400000L;
    public static final long REMIND_MS = 7L * DAY;
    public static final int MAX_D = 900000;                 // rules 1.23/1.24: d.size() <= 900000 (characters)

    // ------------------------------------------------------------------ part names (rules: streak|hist|top|art|alb|liked[0-3]|pl[0-3])
    public static boolean validPart(String p) {
        if (p == null) return false;
        if (p.equals("streak") || p.equals("hist") || p.equals("top") || p.equals("art") || p.equals("alb")) return true;
        if (p.length() == 6 && p.startsWith("liked")) { char c = p.charAt(5); return c >= '0' && c <= '3'; }
        if (p.length() == 3 && p.startsWith("pl")) { char c = p.charAt(2); return c >= '0' && c <= '3'; }
        return false;
    }

    public static boolean isChunk(String p) { return validPart(p) && (p.startsWith("liked") || p.startsWith("pl")); }

    // ------------------------------------------------------------------ plan
    public static final class Plan {
        public final List<String> write = new ArrayList<String>();     // in docs order
        public final List<String> delete = new ArrayList<String>();    // sorted
        public final List<String> tooBig = new ArrayList<String>();    // would be refused by the rules -> not sent
    }

    /**
     * @param docs     part -> d (local, freshly built), iteration order kept
     * @param hashes   part -> sha1(d) (same keys as docs)
     * @param server   part -> h stored on the server (null = server state unknown -> everything is written)
     * @param always   a part that is always written (manual press: "streak", so the server 'at' = time of the press)
     */
    public static Plan plan(Map<String, String> docs, Map<String, String> hashes, Map<String, String> server, String always) {
        Plan p = new Plan();
        for (Map.Entry<String, String> e : docs.entrySet()) {
            String k = e.getKey();
            if (!validPart(k)) continue;
            String d = e.getValue();
            if (d == null || d.length() > MAX_D) { p.tooBig.add(k); continue; }
            String h = hashes.get(k);
            boolean same = server != null && h != null && h.equals(server.get(k));
            if (!same || k.equals(always)) p.write.add(k);
        }
        if (server != null) {
            for (String k : server.keySet()) if (isChunk(k) && !docs.containsKey(k)) p.delete.add(k);
            Collections.sort(p.delete);
        }
        return p;
    }

    // ------------------------------------------------------------------ reminder
    /** true = show the "not updated for 7+ days" line. last <= 0 (never) -> true. Clock moved back (last in the future) -> false. */
    public static boolean remind(long last, long now) {
        if (last <= 0) return true;
        return now - last >= REMIND_MS;
    }

    /** Whole days since last (>= 0), -1 when never. */
    public static int daysSince(long last, long now) {
        if (last <= 0) return -1;
        if (now <= last) return 0;
        return (int) Math.min(9999, (now - last) / DAY);
    }

    /** Once-a-week toast on opening the account page: only when the reminder is due and the last toast is >= 7 days old. */
    public static boolean toastDue(long last, long lastToast, long now) {
        if (!remind(last, now)) return false;
        if (lastToast <= 0 || lastToast > now) return true;
        return now - lastToast >= REMIND_MS;
    }

    // ------------------------------------------------------------------ 309 automatic schedule (opt-in, default off)
    public static final int AUTO_DAILY = 1, AUTO_WEEKLY = 2, AUTO_MONTHLY = 3;
    /** Minimum gap between automatic attempts that reached the network and failed (offline never marks an attempt). */
    public static final long AUTO_RETRY_MS = 30L * 60L * 1000L;

    /** Stored period -> valid period; anything unknown falls back to daily. */
    public static int autoPeriod(int stored) {
        return stored == AUTO_WEEKLY || stored == AUTO_MONTHLY ? stored : AUTO_DAILY;
    }

    /**
     * Next automatic update time after the last successful update {@code last} (the same "Terakhir diperbarui"
     * stamp the manual button writes): +1 day / +7 days / +1 calendar month at the same local wall-clock time
     * (Calendar, so month-end clamps: 31 Jan -> 28 Feb, and DST keeps the wall time). 0 when never updated.
     */
    public static long autoNextDue(long last, int period, TimeZone tz) {
        if (last <= 0) return 0;
        Calendar c = Calendar.getInstance(tz == null ? TimeZone.getDefault() : tz);
        c.setTimeInMillis(last);
        switch (autoPeriod(period)) {
            case AUTO_WEEKLY: c.add(Calendar.DAY_OF_YEAR, 7); break;
            case AUTO_MONTHLY: c.add(Calendar.MONTH, 1); break;
            default: c.add(Calendar.DAY_OF_YEAR, 1); break;
        }
        return c.getTimeInMillis();
    }

    /**
     * true = an automatic update is due now. Never updated (last <= 0) is due (enabling Otomatis finally saves
     * the data at the next app-open/background check). A last stamp in the future (clock moved back) is not due
     * until its period has really passed.
     */
    public static boolean autoDue(long last, int period, long now, TimeZone tz) {
        if (last <= 0) return true;
        return now >= autoNextDue(last, period, tz);
    }

    /** true = a failed automatic attempt may be retried (no attempt yet, clock moved back, or retry gap passed). */
    public static boolean autoRetryOk(long lastTry, long now) {
        if (lastTry <= 0 || lastTry > now) return true;
        return now - lastTry >= AUTO_RETRY_MS;
    }

    // ------------------------------------------------------------------ time formatting
    static final String[][] MON = {
        {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"},
        {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"},
        {"janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août", "sept.", "oct.", "nov.", "déc."},
        {"jan.", "febr.", "márc.", "ápr.", "máj.", "jún.", "júl.", "aug.", "szept.", "okt.", "nov.", "dec."},
    };

    static String two(int v) { return v < 10 ? "0" + v : String.valueOf(v); }

    /**
     * Local date + time of epoch ms in the given zone, language column col (0 en, 1 id, 2 fr, 3 hu, 4 ja, 5 zh).
     *  en "12 Dec 2026, 00:45" | id "12 Des 2026, 00.45" | fr "12 déc. 2026, 00:45" | hu "2026. dec. 12. 00:45"
     *  ja/zh "2026年12月12日 00:45"
     */
    public static String fmt(long ms, TimeZone tz, int col) {
        Calendar c = Calendar.getInstance(tz == null ? TimeZone.getDefault() : tz);
        c.setTimeInMillis(ms);
        int y = c.get(Calendar.YEAR), mo = c.get(Calendar.MONTH), d = c.get(Calendar.DAY_OF_MONTH);
        String hh = two(c.get(Calendar.HOUR_OF_DAY)), mm = two(c.get(Calendar.MINUTE));
        switch (col) {
            case 1: return d + " " + MON[1][mo] + " " + y + ", " + hh + "." + mm;
            case 2: return d + " " + MON[2][mo] + " " + y + ", " + hh + ":" + mm;
            case 3: return y + ". " + MON[3][mo] + " " + d + ". " + hh + ":" + mm;
            case 4: case 5: return y + "年" + (mo + 1) + "月" + d + "日 " + hh + ":" + mm;
            default: return d + " " + MON[0][mo] + " " + y + ", " + hh + ":" + mm;
        }
    }

    // ------------------------------------------------------------------ Firestore timestamp
    /** "2026-12-11T17:45:07.123456Z" / "...+07:00" -> epoch ms; 0 on anything unparsable. */
    public static long parseIso(String s) {
        try {
            if (s == null || s.length() < 19 || s.charAt(4) != '-' || s.charAt(10) != 'T') return 0;
            int y = Integer.parseInt(s.substring(0, 4)), mo = Integer.parseInt(s.substring(5, 7)), d = Integer.parseInt(s.substring(8, 10));
            int h = Integer.parseInt(s.substring(11, 13)), mi = Integer.parseInt(s.substring(14, 16)), se = Integer.parseInt(s.substring(17, 19));
            if (mo < 1 || mo > 12 || d < 1 || d > 31 || h > 23 || mi > 59 || se > 60) return 0;
            int i = 19; long frac = 0;
            if (i < s.length() && s.charAt(i) == '.') {
                i++; int n = 0; long f = 0;
                while (i < s.length() && Character.isDigit(s.charAt(i))) { if (n < 3) { f = f * 10 + (s.charAt(i) - '0'); n++; } i++; }
                while (n < 3) { f *= 10; n++; }
                frac = f;
            }
            long off = 0;
            if (i >= s.length()) return 0;
            char z = s.charAt(i);
            if (z == 'Z' || z == 'z') { if (i + 1 != s.length()) return 0; }
            else if (z == '+' || z == '-') {
                if (s.length() != i + 6 || s.charAt(i + 3) != ':') return 0;
                off = (Integer.parseInt(s.substring(i + 1, i + 3)) * 60L + Integer.parseInt(s.substring(i + 4, i + 6))) * 60000L;
                if (z == '+') off = -off; else off = +off;
            } else return 0;
            Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            c.clear();
            c.set(y, mo - 1, d, h, mi, se);
            return c.getTimeInMillis() + frac + off;
        } catch (Throwable t) { return 0; }
    }

    // ------------------------------------------------------------------ result -> message key
    public static final int OK = 0, OFFLINE = 1, NET = 2, RULES = 3, BUSY = 4, GUEST = 5, ERR = 6, MERGE = 7, KILL = 8;
    public static final int GUARD = 9;   // r16: some parts refused by the upload guard (local empty, server copy kept)

    /** Maps an HTTP-ish code (-1 = no response) + online flag to a result. */
    public static int classify(int code, boolean online) {
        if (code == -1) return online ? NET : OFFLINE;
        if (code == 0) return KILL;
        if (code == 401 || code == 403) return RULES;
        if (code == 429 || code >= 500) return BUSY;
        if (code >= 300) return ERR;
        return OK;
    }

    public static String msgKey(int r) {
        switch (r) {
            case OK: return "sync152_ok";
            case OFFLINE: return "sync152_offline";
            case NET: return "sync152_net";
            case RULES: return "sync152_rules";
            case BUSY: case KILL: return "sync152_busy";
            case GUEST: return "sync152_guest";
            case MERGE: return "sync152_merge";
            case GUARD: return "sync152_guard";
            default: return "sync152_err";
        }
    }
}
