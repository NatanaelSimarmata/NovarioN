package com.novarion.app.nv;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * NovarioN 1.06 vc43 — local simple-command parser for NovarioN AI (Nova 2026-12-10 14:55: simple commands without AI,
 * no quota). Pure Java (no Android), VM-tested by qa143/ai.
 *
 * parse(text) returns a Cmd that maps 1:1 to the existing function-call names used by Nv142Ai.exec
 * (playSong, setVolume, setEq, setTempo, setPitch, setStyle, playback), or null = not a simple command / ambiguous
 * -> the text goes to the AI as before.
 */
final class Nv143AiCmd {
    private Nv143AiCmd() {}

    static final class Cmd {
        final String fn;      // playSong / setVolume / setEq / setTempo / setPitch / setStyle / playback
        final String s;       // query / preset / style key / playback action
        final double v;       // volume %, tempo, semitones
        final int rel;        // setVolume only: 0 = absolute, +1 = louder, -1 = softer
        String artist;        // playSong only (1.07 vc44): artist part the user typed ("alan"), or null
        Cmd(String fn, String s, double v, int rel) { this.fn = fn; this.s = s; this.v = v; this.rel = rel; }
        public String toString() { return fn + "(" + (s != null ? s : "") + (fn.equals("setVolume") || fn.equals("setTempo") || fn.equals("setPitch") ? (rel != 0 ? (rel > 0 ? "+" : "-") : String.valueOf(v)) : "") + ")"; }
    }

    static final int VOL_STEP = 10;

    // ------------------------------------------------------------------ normalisation
    static final Pattern LEAD = Pattern.compile("^(?:(?:hai|hi|hey|halo|hallo|helo|hello|ok|oke|okay|yo)\\b[\\s,!.]*)?(?:(?:novarion(?:\\s+ai)?|ai)\\b[\\s,!.]*)?(?:(?:tolong|coba|please|pls|mohon)\\b\\s*)?");
    static final Pattern TRAIL = Pattern.compile("(?:[\\s,]+(?:dong|ya|yah|yuk|ok|oke|please|pls|sekarang|now|aja|saja))+$");

    static String norm(String in) {
        if (in == null) return "";
        String s = in.toLowerCase(Locale.ROOT).replace('\u2013', '-').replace('\u2014', '-').replace('\u00a0', ' ').trim();
        s = s.replaceAll("[.!]+$", "").trim();
        s = s.replaceAll("\\s+", " ");
        s = LEAD.matcher(s).replaceFirst("").trim();
        s = TRAIL.matcher(s).replaceFirst("").trim();
        s = s.replaceAll("^[,\\s]+|[,\\s]+$", "");
        return s;
    }

    // ------------------------------------------------------------------ patterns
    static final Pattern P_PAUSE = Pattern.compile("^(?:pause|jeda|jedakan|stop|berhenti|hentikan|stop dulu|jeda dulu|pause dulu)(?: (?:lagu|lagunya|musik|musiknya|music|the music|song))?$");
    static final Pattern P_RESUME = Pattern.compile("^(?:lanjut|lanjutkan|resume|play|putar|putarkan|mainkan|continue|unpause|putar lagi|mainkan lagi|lanjut putar)(?: (?:lagu|lagunya|musik|musiknya|music|the music|song|lagi))?$");
    static final Pattern P_NEXT = Pattern.compile("^(?:next|berikutnya|selanjutnya|skip|lewati|lewat|ganti lagu|next song|skip song|skip this|lagu (?:berikutnya|selanjutnya)|putar (?:lagu )?(?:berikutnya|selanjutnya))(?: (?:lagu|lagunya|song))?$");
    static final Pattern P_PREV = Pattern.compile("^(?:previous|prev|sebelumnya|lagu sebelumnya|previous song|last song|putar (?:lagu )?sebelumnya|kembali ke lagu sebelumnya)$");
    static final Pattern P_VOL = Pattern.compile("^(?:(?:set|atur|ubah|jadikan|bikin|buat)\\s+)?(?:volume|vol|volumenya|suara|volume suara)\\s*(?:ke|to|jadi|menjadi|=|:)?\\s*(\\d{1,3})\\s*(?:%|persen|percent)?$");
    static final Pattern P_VOL_UP = Pattern.compile("^(?:keraskan|kencangkan|besarkan|naikkan|naikin|gedein|kerasin|louder|turn (?:it )?up|volume up)(?: (?:suara|suaranya|volume|volumenya|lagu|lagunya|musik|musiknya|the volume|the music|sedikit|dikit))?$|^(?:volume|vol|suara) (?:naik|naikkan|up|tambah|lebih keras|besar)$");
    static final Pattern P_VOL_DN = Pattern.compile("^(?:pelankan|kecilkan|turunkan|turunin|kecilin|pelanin|softer|quieter|turn (?:it )?down|volume down)(?: (?:suara|suaranya|volume|volumenya|lagu|lagunya|musik|musiknya|the volume|the music|sedikit|dikit))?$|^(?:volume|vol|suara) (?:turun|turunkan|down|kurangi|lebih pelan|kecil)$");
    static final Pattern P_TEMPO = Pattern.compile("^(?:(?:set|atur|ubah)\\s+)?(?:tempo|speed|kecepatan|kecepatannya|tempo lagu)\\s*(?:ke|to|jadi|menjadi|=|:)?\\s*(\\d+(?:[.,]\\d+)?)\\s*x?$");
    static final Pattern P_TEMPO_N = Pattern.compile("^(?:tempo|speed|kecepatan) (?:normal|biasa|reset)$");
    static final Pattern P_PITCH = Pattern.compile("^(?:(?:set|atur|ubah)\\s+)?(?:pitch|nada|pitchnya)\\s*(?:ke|to|jadi|menjadi|=|:)?\\s*([+-]?)\\s*(\\d{1,2})(?:\\s*(?:semitone|semitones|st))?$");
    static final Pattern P_PITCH_N = Pattern.compile("^(?:pitch|nada) (?:normal|biasa|reset)$");
    static final Pattern P_EQ = Pattern.compile("^(?:(?:set|atur|ubah|pakai|pake|gunakan|use)\\s+)?(?:eq|equalizer|equaliser|ekualiser|ekualizer)\\s*(?:ke|to|jadi|=|:|preset)?\\s*([a-z]+)$");
    static final Pattern P_EQ_OFF = Pattern.compile("^(?:matikan|nonaktifkan|turn off|disable|off)\\s+(?:eq|equalizer|equaliser|ekualiser)$");
    static final Pattern P_STYLE_PFX = Pattern.compile("^(?:(?:set|atur|ubah|pakai|pake|gunakan|use|ganti)\\s+)?(?:gaya|style|mode|efek|effect|sound style|gaya suara|suara)\\s*(?:ke|to|jadi|=|:)?\\s*(.+)$");
    static final Pattern P_NORMAL = Pattern.compile("^(?:normal|normal lagi|kembali normal|balik normal|jadi normal|back to normal|reset gaya|gaya normal lagi|suara normal|normalkan)$");
    static final Pattern P_PLAY = Pattern.compile("^(?:putar(?:kan)?|play|open|buka|mainkan|setel|puterin|putarin|nyalakan)\\s+(?:(?:lagu|lagunya|song|the song|musik)\\s+)?(.+)$");

    static final String[][] EQ_ALIAS = {
            {"flat", "flat", "datar"}, {"rock", "rock"}, {"pop", "pop"}, {"bass", "bass"}, {"room", "room", "ruangan"},
            {"concert", "concert", "konser"}, {"jazz", "jazz"}, {"classic", "classic", "classical", "klasik"},
            {"dangdut", "dangdut"}, {"vocal", "vocal", "vokal", "voice"}, {"off", "off", "mati", "nonaktif", "none"}};

    /** style key (Nv142AiCore.STYLES) for a style name, or null. */
    static String style(String s) {
        if (s == null) return null;
        String k = s.trim().replaceAll("\\s+", " ");
        switch (k) {
            case "normal": case "biasa": case "standar": case "standard": return "normal";
            case "nightcore": case "night core": return "nightcore";
            case "daycore": case "day core": return "daycore";
            case "lofi": case "lo-fi": case "lo fi": case "low fi": case "lowfi": return "lofi";
            case "3d": case "3 d": case "8d": case "suara 3d": case "spatial": return "3d";
            case "concert": case "konser": return "concert";
            case "bass boosted": case "bass boost": case "bassboost": case "bassboosted": case "bass-boosted": return "bass_boosted";
            case "next room": case "nextroom": case "kamar sebelah": case "ruang sebelah": return "next_room";
            case "vinyl": case "piringan hitam": return "vinyl";
            case "vocal boost": case "vokal boost": case "vocal boosted": case "boost vocal": return "vocal_boost";
            default: return null;
        }
    }

    static String eq(String w) {
        for (String[] a : EQ_ALIAS) for (int i = 1; i < a.length; i++) if (a[i].equals(w)) return a[0];
        return null;
    }

    /** Things after "putar" that are not a concrete song -> AI decides. */
    static final Pattern VAGUE = Pattern.compile("(?:^|\\s)(?:yang|mirip|seperti|kayak|kaya|like|similar|random|acak|rekomendasi|recommend\\w*|sesuatu|something|apa saja|apa aja|anything|terserah|favorit\\w*|favorite|favourite|playlist|album|mix|radio|genre|sedih|galau|santai|semangat|happy|sad|chill|populer|popular|trending|terbaru|latest|top|lagi hits|hits)(?:\\s|$)");
    static final Pattern MULTI = Pattern.compile("(?:\\s(?:lalu|terus|kemudian|habis itu|then|setelah itu)\\s|,|;|\\s(?:dan|and)\\s+(?:volume|vol|tempo|pitch|eq|gaya|style|pause|jeda|next|skip)\\b)");

    // ------------------------------------------------------------------ parse
    static Cmd parse(String raw) {
        String s = norm(raw);
        if (s.length() == 0 || s.length() > 120) return null;
        if (raw != null && raw.trim().endsWith("?")) return null;
        if (s.matches("^(?:apa|apakah|kenapa|mengapa|siapa|bagaimana|gimana|berapa|kapan|dimana|di mana|what|who|why|how|when|where|which|can you|bisakah|bisa kah)\\b.*")) return null;
        Matcher m;
        if (P_PAUSE.matcher(s).matches()) return new Cmd("playback", "pause", 0, 0);
        if (P_NEXT.matcher(s).matches()) return new Cmd("playback", "next", 0, 0);
        if (P_PREV.matcher(s).matches()) return new Cmd("playback", "previous", 0, 0);
        if (P_RESUME.matcher(s).matches()) return new Cmd("playback", "resume", 0, 0);
        if ((m = P_VOL.matcher(s)).matches()) {
            int v = Integer.parseInt(m.group(1));
            return v > 100 ? null : new Cmd("setVolume", null, v, 0);
        }
        if (P_VOL_UP.matcher(s).matches()) return new Cmd("setVolume", null, VOL_STEP, +1);
        if (P_VOL_DN.matcher(s).matches()) return new Cmd("setVolume", null, VOL_STEP, -1);
        if (P_TEMPO_N.matcher(s).matches()) return new Cmd("setTempo", null, 1.0, 0);
        if ((m = P_TEMPO.matcher(s)).matches()) {
            double v;
            try { v = Double.parseDouble(m.group(1).replace(',', '.')); } catch (Throwable t) { return null; }
            return v < 0.3 || v > 3.0 ? null : new Cmd("setTempo", null, Math.round(v * 10) / 10.0, 0);
        }
        if (P_PITCH_N.matcher(s).matches()) return new Cmd("setPitch", null, 0, 0);
        if ((m = P_PITCH.matcher(s)).matches()) {
            int v = Integer.parseInt(m.group(2));
            if ("-".equals(m.group(1))) v = -v;
            return v < -7 || v > 7 ? null : new Cmd("setPitch", null, v, 0);
        }
        if (P_EQ_OFF.matcher(s).matches()) return new Cmd("setEq", "off", 0, 0);
        if ((m = P_EQ.matcher(s)).matches()) {
            String k = eq(m.group(1));
            return k == null ? null : new Cmd("setEq", k, 0, 0);
        }
        if (P_NORMAL.matcher(s).matches()) return new Cmd("setStyle", "normal", 0, 0);
        String st = style(s);
        if (st != null) return new Cmd("setStyle", st, 0, 0);
        if ((m = P_STYLE_PFX.matcher(s)).matches()) {
            String g = m.group(1).replaceAll("\\s+lagi$", "").trim();
            st = style(g);
            return st == null ? null : new Cmd("setStyle", st, 0, 0);
        }
        if ((m = P_PLAY.matcher(s)).matches()) {
            String rest = m.group(1).trim();
            if (rest.length() == 0 || VAGUE.matcher(" " + rest + " ").find() || MULTI.matcher(rest).find()) return null;
            if (style(rest) != null || rest.matches("^(?:lagi|lagu|musik|music|song|something|sesuatu|aja|saja)$")) return null;
            String q = query(rest);
            if (q == null) return null;
            Cmd c = new Cmd("playSong", q, 0, 0);
            String[] tp = parts(rest);
            if (tp != null && tp[1].length() > 0) c.artist = tp[1];
            return c;
        }
        return null;
    }

    /** "faded by alan walker" / "faded oleh alan" / "faded - alan walker" -> "faded alan walker". */
    static String query(String rest) {
        String[] tp = parts(rest);
        if (tp == null) return null;
        return tp[1].length() > 0 ? tp[0] + " " + tp[1] : tp[0];
    }

    /** 1.07 vc44: {title, artist} ("" when no artist) or null when there is no title. */
    static String[] parts(String rest) {
        String[] sp = rest.split("\\s+(?:by|oleh|dari|from|punya|-)\\s+|\\s*[-]\\s+", 2);
        String title = sp[0].trim(), artist = sp.length > 1 ? sp[1].trim() : "";
        title = title.replaceAll("^[\"'“”]+|[\"'“”]+$", "").trim();
        artist = artist.replaceAll("^[\"'“”]+|[\"'“”]+$", "").trim();
        if (title.length() == 0) return null;
        return new String[]{title, artist};
    }
}
