package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public final class Nv184Pure {
    private Nv184Pure() {}


    public static float zoomStep(float zoom, float scaleFactor) {
        if (scaleFactor <= 0f || Float.isNaN(scaleFactor)) return Nv181Pure.zoomClamp(zoom);
        return Nv181Pure.zoomClamp(zoom * (float) Math.pow(scaleFactor, 1.10));
    }

    public static int seekPosMs(int progress, int durationMs) {
        if (durationMs <= 0) return 0;
        int p = Math.max(0, Math.min(1000, progress));
        return (int) Math.min(durationMs, Math.round(durationMs * (p / 1000.0)));
    }
    public static int seekProgress(int posMs, int durationMs) {
        if (durationMs <= 0) return 0;
        return Math.max(0, Math.min(1000, Math.round(1000f * Math.max(0, posMs) / durationMs)));
    }
    public static String mmss(int ms) {
        if (ms < 0) ms = 0;
        int s = ms / 1000;
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }


    public static boolean focusIgnore(boolean fokusOn, int change, int audioMode) {
        if (!fokusOn) return false;
        if (change >= 0) return false;
        if (audioMode == 2 || audioMode == 3) return false;
        return true;
    }


    public static float diUserScale(int wDp, int hDp) {
        int w = wDp <= 0 ? 225 : Math.max(151, Math.min(300, wDp));
        int h = hDp <= 0 ? 45 : Math.max(40, Math.min(70, hDp));
        float s = 0.5f * (w / 225f + h / 45f);
        return Math.max(0.78f, Math.min(1.28f, s));
    }

    public static int[] expandedWindow(int cardW, int cardH, float scale, int screenW, int screenH) {
        float sc = Math.max(0.3f, Math.min(1.6f, scale));
        int w = Math.max(1, Math.round(cardW * sc));
        int h = Math.max(1, Math.round(cardH * sc));
        if (screenW > 0) w = Math.min(w, screenW);
        if (screenH > 0) h = Math.min(h, screenH);
        return new int[]{w, h};
    }

    public static float fitScale(float scale, int cardW, int screenW, int marginPx) {
        if (cardW <= 0 || screenW <= 0) return scale;
        float max = (screenW - Math.max(0, marginPx)) / (float) cardW;
        return Math.max(0.45f, Math.min(scale, max));
    }


    public static int diSymShift(int screenW, float density) {
        if (screenW <= 0) return 0;
        int byDp = Math.round(44f * Math.max(0.5f, density));
        int byFrac = Math.round(screenW * 0.055f);
        return Math.max(0, Math.min(byDp, byFrac));
    }

    public static int lockShiftX(int x, int winW, int screenW, int shift, boolean rightEdge) {
        int nx = rightEdge ? x - shift : x + shift;
        return Math.max(0, Math.min(Math.max(0, screenW - winW), nx));
    }

    public static int expandedShiftX(int shift, boolean rightEdge) {
        return rightEdge ? shift : -shift;
    }


    public static List<Long> detectCuts(float[] diffs, long stepMs, long durMs, long minSlotMs) {
        List<Long> out = new ArrayList<Long>();
        if (diffs == null || diffs.length == 0 || stepMs <= 0 || durMs <= 0) return out;
        float[] sorted = diffs.clone();
        java.util.Arrays.sort(sorted);
        float med = sorted[sorted.length / 2];
        float[] dev = new float[sorted.length];
        for (int i = 0; i < sorted.length; i++) dev[i] = Math.abs(sorted[i] - med);
        java.util.Arrays.sort(dev);
        float mad = dev[dev.length / 2];
        float thr = Math.max(0.16f, med + Math.max(0.10f, 6f * mad));

        List<Integer> cand = new ArrayList<Integer>();
        for (int i = 0; i < diffs.length; i++) {
            if (diffs[i] < thr) continue;
            float prev = i > 0 ? diffs[i - 1] : 0f;
            float next = i + 1 < diffs.length ? diffs[i + 1] : 0f;
            if (diffs[i] >= prev && diffs[i] >= next) cand.add(i);
        }
        Collections.sort(cand, new java.util.Comparator<Integer>() {
            public int compare(Integer a, Integer b) { return Float.compare(diffs[b], diffs[a]); }
        });
        List<Long> picked = new ArrayList<Long>();
        for (int i : cand) {
            long t = (i + 1) * stepMs;
            if (t < minSlotMs || t > durMs - minSlotMs) continue;
            boolean ok = true;
            for (long p : picked) if (Math.abs(p - t) < minSlotMs) { ok = false; break; }
            if (ok) picked.add(t);
        }
        Collections.sort(picked);
        return picked;
    }


    public static float frameDiff(int[] a, int[] b) {
        if (a == null || b == null || a.length == 0 || a.length != b.length) return 0f;
        long sum = 0;
        for (int i = 0; i < a.length; i++) sum += Math.abs(a[i] - b[i]);
        return sum / (255f * a.length);
    }


    public static final class Beats {
        public double bpm;
        public final List<Long> times = new ArrayList<Long>();
        public boolean ok() { return bpm > 0 && times.size() >= 2; }
    }


    public static Beats detectBeats(float[] env, long hopMs, long durMs) {
        Beats b = new Beats();
        if (env == null || env.length < 40 || hopMs <= 0) return b;
        int minLag = Math.max(2, (int) Math.round(60000.0 / 180 / hopMs));
        int maxLag = Math.min(env.length / 2, (int) Math.round(60000.0 / 60 / hopMs));
        if (maxLag <= minLag) return b;
        double best = -1; int bestLag = 0;
        for (int lag = minLag; lag <= maxLag; lag++) {
            double s = 0; int n = 0;
            for (int i = lag; i < env.length; i++) { s += env[i] * env[i - lag]; n++; }
            if (n > 0) s /= n;

            double bpm = 60000.0 / (lag * hopMs);
            double w = 1.0 - 0.18 * Math.abs(Math.log(bpm / 120.0) / Math.log(2.0));
            s *= Math.max(0.5, w);
            if (s > best) { best = s; bestLag = lag; }
        }
        if (bestLag == 0 || best <= 0) return b;

        int bestPhase = 0; double bestPhaseScore = -1;
        for (int ph = 0; ph < bestLag; ph++) {
            double s = 0;
            for (int i = ph; i < env.length; i += bestLag) s += env[i];
            if (s > bestPhaseScore) { bestPhaseScore = s; bestPhase = ph; }
        }
        long periodMs = bestLag * hopMs;
        b.bpm = 60000.0 / periodMs;
        for (long t = bestPhase * hopMs; t <= durMs; t += periodMs) b.times.add(t);
        if (b.times.size() < 2) { b.bpm = 0; b.times.clear(); }
        return b;
    }


    public static float[] onsetEnvelope(float[] rms) {
        if (rms == null) return new float[0];
        float[] out = new float[rms.length];
        for (int i = 1; i < rms.length; i++) out[i] = Math.max(0f, rms[i] - rms[i - 1]);
        return out;
    }


    public static List<Long> snapToBeats(List<Long> cuts, List<Long> beats, long tolMs, long durMs, long minSlotMs) {
        List<Long> out = new ArrayList<Long>();
        if (cuts == null) return out;
        for (long c : cuts) {
            long t = c;
            if (beats != null) {
                long bestD = tolMs + 1;
                for (long bt : beats) {
                    long d = Math.abs(bt - c);
                    if (d < bestD) { bestD = d; t = bt; }
                }
                if (bestD > tolMs) t = c;
            }
            if (t < minSlotMs || t > durMs - minSlotMs) t = c;
            if (!out.isEmpty() && t - out.get(out.size() - 1) < minSlotMs) t = c;
            if (!out.isEmpty() && t <= out.get(out.size() - 1)) continue;
            out.add(t);
        }
        return out;
    }


    public static List<Long> reconcile(List<Long> cuts, int clipCount, long durMs, List<Long> beats) {
        List<Long> out = new ArrayList<Long>();
        if (cuts != null) out.addAll(cuts);
        Collections.sort(out);
        if (clipCount <= 1 || durMs <= 0) return out;
        int want = clipCount - 1;
        while (out.size() > want) {

            int drop = 0; long best = Long.MAX_VALUE;
            for (int i = 0; i < out.size(); i++) {
                long prev = i == 0 ? 0 : out.get(i - 1);
                long next = i + 1 < out.size() ? out.get(i + 1) : durMs;
                long merged = next - prev;
                if (merged < best) { best = merged; drop = i; }
            }
            out.remove(drop);
        }
        while (out.size() < want) {

            long prev = 0; int at = -1; long longest = 0, splitAt = 0;
            for (int i = 0; i <= out.size(); i++) {
                long next = i < out.size() ? out.get(i) : durMs;
                if (next - prev > longest) { longest = next - prev; at = i; splitAt = prev + longest / 2; }
                prev = next;
            }
            if (at < 0 || longest < 400) break;
            if (beats != null) {
                long lo = (at == 0 ? 0 : out.get(at - 1)) + 200;
                long hi = (at < out.size() ? out.get(at) : durMs) - 200;
                long bestD = Long.MAX_VALUE;
                for (long bt : beats) {
                    if (bt < lo || bt > hi) continue;
                    long d = Math.abs(bt - splitAt);
                    if (d < bestD) { bestD = d; splitAt = bt; }
                }
            }
            out.add(at, splitAt);
        }
        return out;
    }


    public static List<Long> partsFromCuts(List<Long> cuts, long durMs) {
        List<Long> parts = new ArrayList<Long>();
        if (durMs <= 0) durMs = 15000;
        long prev = 0;
        if (cuts != null) {
            List<Long> cs = new ArrayList<Long>(cuts);
            Collections.sort(cs);
            for (long c : cs) {
                if (c - prev < 200 || durMs - c < 200) continue;
                parts.add(c - prev);
                prev = c;
                if (parts.size() >= 31) break;
            }
        }
        parts.add(Math.max(200L, durMs - prev));
        return parts;
    }


    public static final class CapMeta {
        public String title = "", ratio = "";
        public int clipCount;
        public long durMs;
        public boolean ok() { return clipCount > 0 || durMs > 0; }
    }


    public static CapMeta capcutMeta(String blob) {
        CapMeta m = new CapMeta();
        if (blob == null || blob.length() == 0) return m;
        m.title = Nv181Pure.pageTitle(blob);
        for (String k : new String[]{"clipCount", "clip_count", "clipsCount", "materialCount",
                "videoCount", "segmentCount", "slotCount"}) {
            long v = numKey(blob, k);
            if (v > 0 && v <= 200) { m.clipCount = (int) v; break; }
        }
        if (m.clipCount == 0) {

            Matcher mm = Pattern.compile("(?i)(\\d{1,3})\\s*(?:clips?|klip|videos?)\\b").matcher(blob);
            if (mm.find()) {
                int v = Integer.parseInt(mm.group(1));
                if (v > 0 && v <= 200) m.clipCount = v;
            }
        }
        for (String k : new String[]{"durationMs", "duration_ms", "videoDuration"}) {
            long v = numKey(blob, k);
            if (v >= 1000 && v <= 600000) { m.durMs = v; break; }
        }
        if (m.durMs == 0) {
            long v = numKey(blob, "duration");
            if (v > 0 && v < 10000) m.durMs = v * 1000L;
            else if (v >= 10000 && v <= 600000) m.durMs = v;
        }
        Matcher rm = Pattern.compile("\"(?:ratio|aspectRatio|aspect_ratio)\"\\s*:\\s*\"(\\d{1,2}:\\d{1,2})\"").matcher(blob);
        if (rm.find()) m.ratio = rm.group(1);
        else {
            Matcher rm2 = Pattern.compile("\\b(9:16|16:9|1:1|4:5|3:4)\\b").matcher(blob);
            if (rm2.find()) m.ratio = rm2.group(1);
        }
        return m;
    }
    static long numKey(String blob, String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(\\d+)").matcher(blob);
        if (!m.find()) return 0;
        try { return Long.parseLong(m.group(1)); } catch (Throwable e) { return 0; }
    }

    public static int ratioIndex(String ratio) {
        if (ratio == null) return -1;
        String r = ratio.trim().toLowerCase(Locale.ROOT);
        if (r.equals("16:9")) return 2;
        if (r.equals("1:1")) return 1;
        if (r.equals("9:16") || r.equals("4:5") || r.equals("3:4")) return 0;
        return -1;
    }


    public static boolean stickyTranslate(boolean sessionOn, String storedId, String currentId) {
        return sessionOn && storedId != null && storedId.length() > 0 && storedId.equals(currentId);
    }

    public static boolean stickyAfter(boolean manualTap) { return manualTap; }


    public static boolean stickyOff(String storedOffId, String currentId) {
        return storedOffId != null && storedOffId.length() > 0 && storedOffId.equals(currentId);
    }
}
