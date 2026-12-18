package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 325 pure logic (no platform deps): AutoEq parametric EQ profiles + RBJ biquad
 * engine, output-device matching, and transcode planning (MP3/WAV).
 * Java 8. All entry points public static; nested types public.
 */
public final class Nv325Pure {
    private Nv325Pure() {}

    // ---- filter types ----
    public static final int PK = 0;
    public static final int LS = 1;
    public static final int HS = 2;

    public static final int MAX_FILTERS = 10;

    public static class Filter {
        public int type;
        public double fc;
        public double gain;
        public double q;

        public Filter() {}

        public Filter(int type, double fc, double gain, double q) {
            this.type = type;
            this.fc = fc;
            this.gain = gain;
            this.q = q;
        }
    }

    public static class Profile {
        public String name;
        public String device;
        public double preamp;
        public Filter[] filters;

        public Profile() {
            this.name = "";
            this.device = "";
            this.filters = new Filter[0];
        }

        public Profile(String name, String device, double preamp, Filter[] filters) {
            this.name = name == null ? "" : name;
            this.device = device == null ? "" : device;
            this.preamp = preamp;
            this.filters = filters == null ? new Filter[0] : filters;
        }
    }

    private static boolean finite(double v) {
        return !Double.isNaN(v) && !Double.isInfinite(v);
    }

    private static double clamp(double v, double lo, double hi) {
        if (v < lo) return lo;
        if (v > hi) return hi;
        return v;
    }

    /** Valid filter ranges: fc 10..24000 Hz, gain -24..24 dB, Q 0.1..20. */
    public static boolean validFilter(Filter f) {
        return f != null
                && (f.type == PK || f.type == LS || f.type == HS)
                && finite(f.fc) && f.fc >= 10.0 && f.fc <= 24000.0
                && finite(f.gain) && f.gain >= -24.0 && f.gain <= 24.0
                && finite(f.q) && f.q >= 0.1 && f.q <= 20.0;
    }

    private static int typeOf(String s) {
        if ("PK".equals(s)) return PK;
        if ("LS".equals(s)) return LS;
        if ("HS".equals(s)) return HS;
        return -1;
    }

    private static Double numAfter(String[] tok, int i) {
        if (i < 0 || i >= tok.length) return null;
        try {
            double v = Double.parseDouble(tok[i]);
            return finite(v) ? Double.valueOf(v) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Parse an AutoEq ParametricEQ.txt body, e.g.
     *   Preamp: -6.4 dB
     *   Filter 1: ON PK Fc 105 Hz Gain -3.2 dB Q 0.70
     * OFF filters and unrelated lines are ignored. Also accepts the compact
     * per-line form "PK 105 -3.2 0.7" (LS/HS likewise). At most 10 filters;
     * filters outside the valid ranges are rejected. Returns null when no
     * valid filter is present.
     */
    public static Profile parseAutoEq(String name, String device, String text) {
        if (text == null) return null;
        double preamp = 0.0;
        List<Filter> out = new ArrayList<Filter>();
        String[] lines = text.split("\n");
        for (int li = 0; li < lines.length; li++) {
            String line = lines[li].trim();
            if (line.length() == 0) continue;
            String[] tok = line.split("\\s+");
            if (tok.length >= 2 && "Preamp:".equalsIgnoreCase(tok[0])) {
                Double v = numAfter(tok, 1);
                if (v != null) preamp = clamp(v.doubleValue(), -24.0, 24.0);
                continue;
            }
            if (out.size() >= MAX_FILTERS) continue;
            Filter f = null;
            if (tok.length >= 4 && typeOf(tok[0].toUpperCase(Locale.ROOT)) >= 0) {
                // compact: PK <fc> <gain> <q>
                Double fc = numAfter(tok, 1);
                Double g = numAfter(tok, 2);
                Double q = numAfter(tok, 3);
                if (fc != null && g != null && q != null) {
                    f = new Filter(typeOf(tok[0].toUpperCase(Locale.ROOT)),
                            fc.doubleValue(), g.doubleValue(), q.doubleValue());
                }
            } else if (tok.length >= 3 && "Filter".equalsIgnoreCase(tok[0])) {
                // Filter <n>: ON|OFF <type> Fc <fc> Hz Gain <g> dB Q <q>
                boolean on = false;
                int type = -1;
                Double fc = null, g = null, q = null;
                for (int i = 1; i < tok.length; i++) {
                    String t = tok[i];
                    if ("ON".equalsIgnoreCase(t)) on = true;
                    else if ("OFF".equalsIgnoreCase(t)) on = false;
                    else if (typeOf(t.toUpperCase(Locale.ROOT)) >= 0) {
                        type = typeOf(t.toUpperCase(Locale.ROOT));
                    } else if ("Fc".equalsIgnoreCase(t)) fc = numAfter(tok, i + 1);
                    else if ("Gain".equalsIgnoreCase(t)) g = numAfter(tok, i + 1);
                    else if ("Q".equalsIgnoreCase(t)) q = numAfter(tok, i + 1);
                }
                if (on && type >= 0 && fc != null && g != null && q != null) {
                    f = new Filter(type, fc.doubleValue(), g.doubleValue(), q.doubleValue());
                }
            }
            if (f != null && validFilter(f)) out.add(f);
        }
        if (out.isEmpty()) return null;
        return new Profile(name, device, preamp,
                out.toArray(new Filter[out.size()]));
    }

    // ---- one-line pref serialization (exact roundtrip) ----

    private static String esc(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length() + 4);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\') b.append("\\\\");
            else if (c == '|') b.append("\\|");
            else if (c == '\n') b.append("\\n");
            else if (c == '\r') b.append("\\r");
            else b.append(c);
        }
        return b.toString();
    }

    /** Split on unescaped '|', unescaping each field. */
    private static List<String> splitEsc(String s) {
        List<String> out = new ArrayList<String>();
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                if (n == 'n') b.append('\n');
                else if (n == 'r') b.append('\r');
                else b.append(n); // \| and \\ and anything else literal
            } else if (c == '|') {
                out.add(b.toString());
                b.setLength(0);
            } else {
                b.append(c);
            }
        }
        out.add(b.toString());
        return out;
    }

    /**
     * NV325|1|name|device|preamp|count|type,fc,gain,q;type,fc,gain,q;...
     * name/device are escaped so the result is always a single line.
     * Returns "" for a null profile.
     */
    public static String serialize(Profile p) {
        if (p == null) return "";
        Filter[] fs = p.filters == null ? new Filter[0] : p.filters;
        StringBuilder b = new StringBuilder();
        b.append("NV325|1|").append(esc(p.name)).append('|').append(esc(p.device))
                .append('|').append(Double.toString(p.preamp))
                .append('|').append(fs.length).append('|');
        for (int i = 0; i < fs.length; i++) {
            Filter f = fs[i];
            if (i > 0) b.append(';');
            if (f == null) {
                b.append("0,1000.0,0.0,1.0");
            } else {
                b.append(f.type).append(',').append(Double.toString(f.fc))
                        .append(',').append(Double.toString(f.gain))
                        .append(',').append(Double.toString(f.q));
            }
        }
        return b.toString();
    }

    /** Inverse of serialize(); null on malformed input. */
    public static Profile parseProfile(String s) {
        if (s == null || s.length() == 0) return null;
        List<String> parts = splitEsc(s);
        if (parts.size() != 7 || !"NV325".equals(parts.get(0))
                || !"1".equals(parts.get(1))) {
            return null;
        }
        try {
            double preamp = Double.parseDouble(parts.get(4));
            int count = Integer.parseInt(parts.get(5));
            if (!finite(preamp) || count < 0 || count > MAX_FILTERS) return null;
            Filter[] fs = new Filter[count];
            if (count > 0) {
                String[] items = parts.get(6).split(";", -1);
                if (items.length != count) return null;
                for (int i = 0; i < count; i++) {
                    String[] v = items[i].split(",", -1);
                    if (v.length != 4) return null;
                    Filter f = new Filter(Integer.parseInt(v[0]),
                            Double.parseDouble(v[1]),
                            Double.parseDouble(v[2]),
                            Double.parseDouble(v[3]));
                    if (!validFilter(f)) return null;
                    fs[i] = f;
                }
            }
            return new Profile(parts.get(2), parts.get(3), preamp, fs);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ---- RBJ biquad ----

    /**
     * RBJ audio-EQ-cookbook coefficients {b0,b1,b2,a1,a2}, normalized a0=1.
     * Shelf alpha uses the Q form alpha = sin(w)/(2Q) (AutoEq/APO style).
     * Returns null for an invalid filter/rate or fc >= rate/2 (Nyquist).
     */
    public static double[] coeffs(Filter f, int rate) {
        if (!validFilter(f) || rate <= 0 || f.fc >= rate / 2.0) return null;
        double a = Math.pow(10.0, f.gain / 40.0);
        double w = 2.0 * Math.PI * f.fc / rate;
        double cos = Math.cos(w);
        double alpha = Math.sin(w) / (2.0 * f.q);
        double b0, b1, b2, a0, a1, a2;
        if (f.type == PK) {
            b0 = 1.0 + alpha * a;
            b1 = -2.0 * cos;
            b2 = 1.0 - alpha * a;
            a0 = 1.0 + alpha / a;
            a1 = -2.0 * cos;
            a2 = 1.0 - alpha / a;
        } else if (f.type == LS) {
            double t = 2.0 * Math.sqrt(a) * alpha;
            b0 = a * ((a + 1.0) - (a - 1.0) * cos + t);
            b1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cos);
            b2 = a * ((a + 1.0) - (a - 1.0) * cos - t);
            a0 = (a + 1.0) + (a - 1.0) * cos + t;
            a1 = -2.0 * ((a - 1.0) + (a + 1.0) * cos);
            a2 = (a + 1.0) + (a - 1.0) * cos - t;
        } else { // HS
            double t = 2.0 * Math.sqrt(a) * alpha;
            b0 = a * ((a + 1.0) + (a - 1.0) * cos + t);
            b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cos);
            b2 = a * ((a + 1.0) + (a - 1.0) * cos - t);
            a0 = (a + 1.0) - (a - 1.0) * cos + t;
            a1 = 2.0 * ((a - 1.0) - (a + 1.0) * cos);
            a2 = (a + 1.0) - (a - 1.0) * cos - t;
        }
        if (a0 == 0.0 || !finite(a0)) return null;
        return new double[]{b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0};
    }

    /** Magnitude response of one biquad at freq, in dB. */
    private static double biquadDb(double[] c, double freq, int rate) {
        double w = 2.0 * Math.PI * freq / rate;
        double cw = Math.cos(w), sw = Math.sin(w);
        double c2 = Math.cos(2.0 * w), s2 = Math.sin(2.0 * w);
        double nr = c[0] + c[1] * cw + c[2] * c2;
        double ni = -(c[1] * sw + c[2] * s2);
        double dr = 1.0 + c[3] * cw + c[4] * c2;
        double di = -(c[3] * sw + c[4] * s2);
        double num = nr * nr + ni * ni;
        double den = dr * dr + di * di;
        if (den <= 0.0 || num <= 0.0) return 0.0;
        return 10.0 * Math.log10(num / den);
    }

    /**
     * Total response in dB at freq, preamp included. Null profile -> 0.
     * freq is clamped into (0, rate/2); filters at/above Nyquist contribute 0.
     */
    public static double responseDb(Profile p, double freq, int rate) {
        if (p == null || rate <= 0 || !finite(freq)) return 0.0;
        double f = clamp(freq, 1.0, rate / 2.0 - 1.0);
        double total = finite(p.preamp) ? p.preamp : 0.0;
        if (p.filters != null) {
            for (int i = 0; i < p.filters.length; i++) {
                double[] c = coeffs(p.filters[i], rate);
                if (c != null) total += biquadDb(c, f, rate);
            }
        }
        return total;
    }

    /**
     * Preamp that keeps the summed filter response (without preamp) at or
     * below 0 dB: -(max over a log grid 20..16000 Hz plus each fc, floored
     * at 0), rounded down to 0.1 dB, clamped to -24..0. Evaluated at 48 kHz.
     */
    public static double autoPreamp(Filter[] filters) {
        if (filters == null || filters.length == 0) return 0.0;
        final int rate = 48000;
        Profile p = new Profile("", "", 0.0, filters);
        double max = 0.0;
        int steps = 480;
        double lo = Math.log(20.0), hi = Math.log(16000.0);
        for (int i = 0; i <= steps; i++) {
            double f = Math.exp(lo + (hi - lo) * i / steps);
            double r = responseDb(p, f, rate);
            if (r > max) max = r;
        }
        for (int i = 0; i < filters.length; i++) {
            if (filters[i] != null && filters[i].fc >= 20.0 && filters[i].fc <= 16000.0) {
                double r = responseDb(p, filters[i].fc, rate);
                if (r > max) max = r;
            }
        }
        if (max <= 0.0) return 0.0;
        double pre = Math.floor(-max * 10.0) / 10.0;
        return clamp(pre, -24.0, 0.0);
    }

    /**
     * Streaming stereo biquad cascade (direct form I, double state per
     * channel per filter). Bypass when profile is null or rate <= 0.
     * Non-finite input samples are sanitized to 0 so NaN never poisons state.
     */
    public static class EqEngine {
        private double[][] coef;   // [filter][b0,b1,b2,a1,a2]
        private double[][] state;  // [filter][lx1,lx2,ly1,ly2, rx1,rx2,ry1,ry2]
        private double preampGain = 1.0;
        private boolean active = false;

        public EqEngine() {}

        public void configure(Profile p, int rate) {
            coef = null;
            state = null;
            preampGain = 1.0;
            active = false;
            if (p == null || rate <= 0) return;
            List<double[]> cs = new ArrayList<double[]>();
            if (p.filters != null) {
                for (int i = 0; i < p.filters.length; i++) {
                    double[] c = coeffs(p.filters[i], rate);
                    if (c != null) cs.add(c);
                }
            }
            coef = cs.toArray(new double[cs.size()][]);
            state = new double[coef.length][8];
            preampGain = Math.pow(10.0,
                    (finite(p.preamp) ? clamp(p.preamp, -24.0, 24.0) : 0.0) / 20.0);
            active = true;
        }

        public boolean active() {
            return active;
        }

        public void reset() {
            if (state != null) {
                for (int i = 0; i < state.length; i++) {
                    for (int j = 0; j < state[i].length; j++) state[i][j] = 0.0;
                }
            }
        }

        private double run(double x, int ch) {
            double y = x * preampGain;
            for (int i = 0; i < coef.length; i++) {
                double[] c = coef[i];
                double[] s = state[i];
                int o = ch * 4;
                double out = c[0] * y + c[1] * s[o] + c[2] * s[o + 1]
                        - c[3] * s[o + 2] - c[4] * s[o + 3];
                if (!finite(out)) {
                    s[o] = s[o + 1] = s[o + 2] = s[o + 3] = 0.0;
                    out = 0.0;
                } else {
                    s[o + 1] = s[o];
                    s[o] = y;
                    s[o + 3] = s[o + 2];
                    s[o + 2] = out;
                }
                y = out;
            }
            return y;
        }

        /**
         * Process n frames in place. r may be null (mono, l only).
         * In bypass the samples pass through except non-finite -> 0.
         */
        public void process(float[] l, float[] r, int n) {
            if (l == null || n <= 0) return;
            int frames = Math.min(n, l.length);
            if (r != null) frames = Math.min(frames, r.length);
            for (int i = 0; i < frames; i++) {
                double xl = finite(l[i]) ? l[i] : 0.0;
                if (active) xl = run(xl, 0);
                l[i] = (float) xl;
                if (r != null) {
                    double xr = finite(r[i]) ? r[i] : 0.0;
                    if (active) xr = run(xr, 1);
                    r[i] = (float) xr;
                }
            }
        }
    }

    // ---- output-device matching ----

    /**
     * Normalize a device name for matching: lowercase, trim, collapse runs
     * of whitespace to one space, drop punctuation except ':' and '-'.
     * Null -> "".
     */
    public static String deviceKey(String raw) {
        if (raw == null) return "";
        String s = raw.toLowerCase(Locale.ROOT);
        StringBuilder b = new StringBuilder(s.length());
        boolean lastSpace = true; // also trims leading space
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c)) {
                if (!lastSpace) {
                    b.append(' ');
                    lastSpace = true;
                }
            } else if (Character.isLetterOrDigit(c) || c == ':' || c == '-') {
                b.append(c);
                lastSpace = false;
            }
            // other punctuation dropped
        }
        int len = b.length();
        while (len > 0 && b.charAt(len - 1) == ' ') len--;
        return b.substring(0, len);
    }

    /** 100 exact key match, 60 one key contains the other (min length 3), else 0. */
    public static int matchScore(String profileDevice, String currentDevice) {
        String a = deviceKey(profileDevice);
        String b = deviceKey(currentDevice);
        if (a.length() == 0 || b.length() == 0) return 0;
        if (a.equals(b)) return 100;
        if (a.length() >= 3 && b.contains(a)) return 60;
        if (b.length() >= 3 && a.contains(b)) return 60;
        return 0;
    }

    /** Index of the highest-scoring device (>0), first on ties; -1 if none. */
    public static int bestProfileIndex(String[] devices, String current) {
        if (devices == null) return -1;
        int best = -1, bestScore = 0;
        for (int i = 0; i < devices.length; i++) {
            int s = matchScore(devices[i], current);
            if (s > bestScore) {
                bestScore = s;
                best = i;
            }
        }
        return best;
    }

    // ---- transcode plan ----

    public static final int FORMAT_MP3 = 0;
    public static final int FORMAT_WAV16 = 1;
    public static final int FORMAT_WAV24 = 2;

    public static final int[] MP3_KBPS = {128, 192, 256, 320};

    public static boolean validKbps(int kbps) {
        for (int i = 0; i < MP3_KBPS.length; i++) {
            if (MP3_KBPS[i] == kbps) return true;
        }
        return false;
    }

    /** LAME VBR quality: -1 = CBR, else 0 (best) .. 9. */
    public static boolean validVbrQ(int q) {
        return q == -1 || (q >= 0 && q <= 9);
    }

    private static void putLe16(byte[] b, int off, int v) {
        b[off] = (byte) (v & 0xFF);
        b[off + 1] = (byte) ((v >> 8) & 0xFF);
    }

    private static void putLe32(byte[] b, int off, long v) {
        b[off] = (byte) (v & 0xFF);
        b[off + 1] = (byte) ((v >> 8) & 0xFF);
        b[off + 2] = (byte) ((v >> 16) & 0xFF);
        b[off + 3] = (byte) ((v >> 24) & 0xFF);
    }

    private static void putAscii(byte[] b, int off, String s) {
        for (int i = 0; i < s.length(); i++) b[off + i] = (byte) s.charAt(i);
    }

    /**
     * Canonical 44-byte PCM WAV header. Sizes are capped at 0xFFFFFFFF.
     * Returns null for invalid rate/channels/bits/dataBytes.
     */
    public static byte[] wavHeader(int rate, int ch, int bits, long dataBytes) {
        if (rate <= 0 || ch <= 0 || ch > 64 || dataBytes < 0
                || (bits != 8 && bits != 16 && bits != 24 && bits != 32)) {
            return null;
        }
        long data = Math.min(dataBytes, 0xFFFFFFFFL);
        int blockAlign = ch * bits / 8;
        long byteRate = (long) rate * blockAlign;
        byte[] b = new byte[44];
        putAscii(b, 0, "RIFF");
        putLe32(b, 4, Math.min(36L + data, 0xFFFFFFFFL));
        putAscii(b, 8, "WAVE");
        putAscii(b, 12, "fmt ");
        putLe32(b, 16, 16);
        putLe16(b, 20, 1); // PCM
        putLe16(b, 22, ch);
        putLe32(b, 24, rate);
        putLe32(b, 28, byteRate);
        putLe16(b, 32, blockAlign);
        putLe16(b, 34, bits);
        putAscii(b, 36, "data");
        putLe32(b, 40, data);
        return b;
    }

    /**
     * Estimated output size in bytes. MP3: kbps*125*durMs/1000.
     * WAV: rate*ch*bits/8*durMs/1000 + 44. -1 on invalid input.
     */
    public static long estimateBytes(int format, int kbps, long durMs,
                                     int rate, int ch) {
        if (durMs < 0) return -1;
        if (format == FORMAT_MP3) {
            if (kbps <= 0) return -1;
            return kbps * 125L * durMs / 1000L;
        }
        int bits;
        if (format == FORMAT_WAV16) bits = 16;
        else if (format == FORMAT_WAV24) bits = 24;
        else return -1;
        if (rate <= 0 || ch <= 0) return -1;
        return (long) rate * ch * (bits / 8) * durMs / 1000L + 44L;
    }

    public static String extFor(int format) {
        if (format == FORMAT_MP3) return "mp3";
        if (format == FORMAT_WAV16 || format == FORMAT_WAV24) return "wav";
        return "";
    }

    public static String mimeFor(int format) {
        if (format == FORMAT_MP3) return "audio/mpeg";
        if (format == FORMAT_WAV16 || format == FORMAT_WAV24) return "audio/wav";
        return "";
    }

    /**
     * Safe file base name: illegal/path/control characters become spaces,
     * whitespace collapsed, leading/trailing dots and spaces trimmed,
     * max 80 chars. Empty result (or null) -> "NovarioN".
     */
    public static String sanitizeName(String raw) {
        if (raw == null) return "NovarioN";
        StringBuilder b = new StringBuilder(raw.length());
        boolean lastSpace = true;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            boolean bad = c < 0x20 || c == 0x7F || "<>:\"/\\|?*".indexOf(c) >= 0;
            if (bad || Character.isWhitespace(c)) {
                if (!lastSpace) {
                    b.append(' ');
                    lastSpace = true;
                }
            } else {
                b.append(c);
                lastSpace = false;
            }
        }
        String s = b.toString();
        int start = 0, end = s.length();
        while (start < end && (s.charAt(start) == ' ' || s.charAt(start) == '.')) start++;
        while (end > start && (s.charAt(end - 1) == ' ' || s.charAt(end - 1) == '.')) end--;
        s = s.substring(start, end);
        if (s.length() > 80) {
            s = s.substring(0, 80);
            end = s.length();
            while (end > 0 && (s.charAt(end - 1) == ' ' || s.charAt(end - 1) == '.')) end--;
            s = s.substring(0, end);
        }
        return s.length() == 0 ? "NovarioN" : s;
    }
}
