package com.novarion.app.nv;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;


final class Nv143AiPure {
    private Nv143AiPure() {}


    static final String[] DEF_MODELS = {"gemini-3.5-flash-lite", "gemini-3.1-flash-lite", "gemma-4-31b-it", "gemma-4-26b-a4b-it",
            "gemini-3.6-flash", "gemini-3.8-flash", "gemini-3.7-flash", "gemini-3.5-flash", "gemini-3-flash"};

    static final int LIMIT = 8;
    static final TimeZone PACIFIC = TimeZone.getTimeZone("America/Los_Angeles");

    static boolean isGemma(String model) { return model != null && model.toLowerCase(Locale.ROOT).startsWith("gemma"); }


    static long nextPacificMidnight(long now) {
        Calendar c = Calendar.getInstance(PACIFIC, Locale.US);
        c.setTimeInMillis(now);
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.DAY_OF_MONTH, 1);
        return c.getTimeInMillis();
    }


    static Map<String, Long> parseEx(String s, long now) {
        Map<String, Long> m = new LinkedHashMap<String, Long>();
        if (s == null || s.length() == 0) return m;
        for (String e : s.split(";")) {
            int i = e.lastIndexOf('=');
            if (i <= 0) continue;
            try { long u = Long.parseLong(e.substring(i + 1).trim()); if (u > now) m.put(e.substring(0, i).trim(), u); } catch (Throwable ignored) {}
        }
        return m;
    }

    static String fmtEx(Map<String, Long> m) {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, Long> e : m.entrySet()) { if (b.length() > 0) b.append(';'); b.append(e.getKey()).append('=').append(e.getValue()); }
        return b.toString();
    }

    static boolean exhausted(Map<String, Long> m, String model, long now) { Long u = m.get(model); return u != null && u > now; }


    static List<String> order(String okModel, String[] cfg, Map<String, Long> ex, long now) {
        List<String> all = new ArrayList<String>();
        if (cfg != null) for (String m : cfg) if (m != null && m.length() > 0 && !all.contains(m)) all.add(m);
        for (String m : DEF_MODELS) if (!all.contains(m)) all.add(m);
        List<String> out = new ArrayList<String>();
        if (okModel != null && all.contains(okModel) && !exhausted(ex, okModel, now)) out.add(okModel);
        for (String m : all) if (!out.contains(m) && !exhausted(ex, m, now)) out.add(m);
        return out;
    }


    interface Poster { JSONObject post(String model, boolean mergedSystem); }
    interface ExStore { void mark(String model, long until); }
    interface Clock { long now(); }


    static JSONObject fallback(List<String> order, boolean noGemma, Poster p, ExStore ex, Clock clk) {
        JSONObject last = null;
        boolean allQuota = true, tried = false;
        for (String m : order) {
            if (noGemma && isGemma(m)) continue;
            tried = true;
            JSONObject r = p.post(m, false);
            if (isGemma(m) && sysErr(r)) r = p.post(m, true);
            int e = Nv142AiCore.classify(r);
            if (e == Nv142AiCore.E_OK) { try { r.put("_model", m); } catch (Throwable ignored) {} return r; }
            last = r;
            if (e == Nv142AiCore.E_QUOTA) {
                long until = exhaustUntil(r, clk.now());
                if (until > 0 && ex != null) ex.mark(m, until);
                continue;
            }
            allQuota = false;
            if (e == Nv142AiCore.E_BUSY || e == Nv142AiCore.E_MODEL) continue;
            if (e == Nv142AiCore.E_BADREQ && isGemma(m)) continue;
            return r;
        }
        try {
            if (!tried || allQuota) return new JSONObject().put("_code", 429).put("_allQuota", true);
            if (last != null && Nv142AiCore.classify(last) == Nv142AiCore.E_QUOTA) return new JSONObject().put("_code", 503).put("_busy", true);
        } catch (Throwable ignored) {}
        return last;
    }


    static final int Q_NONE = 0, Q_OVERLOAD = 1, Q_MINUTE = 2, Q_DAY = 3;


    static int quotaKind(JSONObject r) {
        if (r == null) return Q_NONE;
        int code = r.optInt("_code", 0);
        String s = r.toString().toLowerCase(Locale.ROOT);
        boolean q = code == 429 || s.contains("resource_exhausted") || s.contains("quota");
        if (!q) return Q_NONE;
        if (s.contains("overloaded") || s.contains("_overloaded")) return Q_OVERLOAD;
        if (s.contains("perday") || s.contains("per_day") || s.contains("per day") || s.contains("requestsperday")) return Q_DAY;
        if (s.contains("perminute") || s.contains("per_minute") || s.contains("per minute") || s.contains("tokensperminute")) return Q_MINUTE;
        return Q_DAY;
    }


    static long retryDelayMs(JSONObject r, long def) {
        try {
            JSONObject e = r.optJSONObject("error");
            JSONArray d = e == null ? null : e.optJSONArray("details");
            if (d != null) for (int i = 0; i < d.length(); i++) {
                JSONObject o = d.optJSONObject(i);
                if (o != null && o.has("retryDelay")) { long v = ttlMs(o.optString("retryDelay")); if (v > 0) return v; }
            }
        } catch (Throwable ignored) {}
        return def;
    }


    static long exhaustUntil(JSONObject r, long now) {
        int k = quotaKind(r);
        if (k == Q_DAY) return nextPacificMidnight(now);
        if (k == Q_MINUTE) return now + Math.max(15000L, Math.min(120000L, retryDelayMs(r, 60000L)));
        return 0;
    }


    static String answer(JSONObject resp, boolean gemma) {
        JSONObject c = Nv142AiCore.content(resp);
        JSONArray ps = c == null ? null : c.optJSONArray("parts");
        if (ps == null) return null;
        List<String> texts = new ArrayList<String>();
        for (int i = 0; i < ps.length(); i++) {
            JSONObject p = ps.optJSONObject(i);
            if (p == null || p.optBoolean("thought", false)) continue;
            String s = p.optString("text", null);
            if (s != null && s.trim().length() > 0) texts.add(s);
        }
        if (texts.isEmpty()) return null;
        String s;
        if (gemma && texts.size() > 1) s = texts.get(texts.size() - 1);
        else { StringBuilder b = new StringBuilder(); for (String x : texts) b.append(x); s = b.toString(); }
        s = stripThink(s).trim();
        return s.length() == 0 ? null : s;
    }


    static String stripThink(String s) {
        if (s == null) return null;
        String x = s.replaceAll("(?s)<think>.*?</think>", "").replaceAll("(?s)<thought>.*?</thought>", "");
        x = x.replaceAll("(?s)<\\|channel\\|?>\\s*thought.*?<\\|?channel\\|>", "");
        x = x.replaceAll("(?s)^\\s*<\\|?(?:think|thought)\\|?>.*?<\\|?/?(?:think|thought)\\|?>", "");
        return x;
    }


    static boolean sysErr(JSONObject r) {
        if (r == null || r.optInt("_code", 0) != 400) return false;
        String s = r.toString().toLowerCase(Locale.ROOT);
        return s.contains("developer instruction") || s.contains("system instruction") || s.contains("systeminstruction");
    }


    static JSONObject mergeSystem(JSONObject body) throws Exception {
        JSONObject b = new JSONObject(body.toString());
        JSONObject si = (JSONObject) b.remove("systemInstruction");
        if (si == null) return b;
        StringBuilder t = new StringBuilder();
        JSONArray sp = si.optJSONArray("parts");
        if (sp != null) for (int i = 0; i < sp.length(); i++) { String x = sp.optJSONObject(i) == null ? null : sp.optJSONObject(i).optString("text", null); if (x != null) t.append(x); }
        JSONArray cs = b.optJSONArray("contents");
        if (cs == null || t.length() == 0) return b;
        for (int i = 0; i < cs.length(); i++) {
            JSONObject c = cs.optJSONObject(i);
            if (c == null || !"user".equals(c.optString("role", "user"))) continue;
            JSONArray ps = c.optJSONArray("parts");
            JSONArray np = new JSONArray().put(new JSONObject().put("text", "Instructions:\n" + t + "\n\n"));
            if (ps != null) for (int k = 0; k < ps.length(); k++) np.put(ps.get(k));
            c.put("parts", np);
            break;
        }
        return b;
    }


    static String day(long now, String tz) {
        TimeZone z = tz == null || tz.length() == 0 ? TimeZone.getDefault() : TimeZone.getTimeZone(tz);
        Calendar c = Calendar.getInstance(z, Locale.US);
        c.setTimeInMillis(now);
        return String.format(Locale.US, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }


    static final class Plan {
        boolean allow;
        boolean write;
        String d; int n;
        int shown;
        boolean limit;
    }


    static Plan plan(boolean creator, String today, String serverD, int serverN, String localD, int localN) {
        Plan p = new Plan();
        if (creator) { p.allow = true; p.write = false; p.d = today; p.n = 0; return p; }

        String d = today;
        if (serverD != null && serverD.compareTo(d) > 0) d = serverD;
        int used = 0;
        if (serverD != null && serverD.equals(d)) used = Math.max(used, serverN);
        if (localD != null && localD.equals(d)) used = Math.max(used, localN);
        if (used >= LIMIT) { p.limit = true; p.d = d; p.n = used; p.shown = used; return p; }
        p.allow = true; p.write = true; p.d = d;

        p.n = (serverD != null && serverD.equals(d)) ? serverN + 1 : 1;
        p.shown = Math.min(LIMIT, used + 1);
        return p;
    }


    static int remaining(String today, String localD, int localN) {
        if (localD == null || !localD.equals(today)) return LIMIT;
        return Math.max(0, LIMIT - localN);
    }


    static long ttlMs(String s) {
        if (s == null) return 0;
        String x = s.trim();
        if (x.endsWith("s")) x = x.substring(0, x.length() - 1);
        try { return Math.round(Double.parseDouble(x) * 1000.0); } catch (Throwable t) { return 0; }
    }


    static boolean tokenValid(String tok, long exp, long now) { return tok != null && tok.length() > 0 && exp - 5 * 60 * 1000L > now; }
}
