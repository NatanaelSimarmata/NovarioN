package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;

/**
 * 255: baris statistik "Lihat detail lagu" (permintaan Nova 2026-12-16 15:08).
 * Murni (tanpa Android) supaya bisa dites di host. Nilai = teks asli dari
 * respons InnerTube /next (Nv140YtApi.details) apa adanya; yang memang tidak
 * dipublikasikan YouTube (jumlah dislike publik disembunyikan sejak 2021,
 * jumlah share tidak pernah publik) ditandai tidak tersedia — tidak dikarang.
 */
public final class Nv255DetailPure {
    private Nv255DetailPure() {}

    /** Statistik asli satu video; semua teks verbatim dari YouTube (hl=id). */
    public static final class Stats {
        public String subs;      // channel.subscriberCountText, mis. "1,23 jt subscriber"
        public String likes;     // likeCountEntity, mis. "1,2 jt"
        public String views;     // viewCount penuh, mis. "123.456 x ditonton"
        public String date;      // dateText, mis. "12 Jan 2024"
        public String comments;  // contextualInfo panel komentar
        public boolean loaded;   // /next berhasil dibaca
        public boolean ytId;     // id memang ID video YouTube (bukan file lokal)
    }

    /** ID video YouTube = 11 char [A-Za-z0-9_-]. ID lokal/Spotify dll bukan. */
    public static boolean isYtId(String id) {
        if (id == null || id.length() != 11) return false;
        for (int i = 0; i < 11; i++) {
            char c = id.charAt(i);
            boolean ok = (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-' || c == '_';
            if (!ok) return false;
        }
        return true;
    }

    /** ID channel YouTube = "UC" + 22 char. */
    public static boolean isChannelId(String id) {
        if (id == null || id.length() != 24 || !id.startsWith("UC")) return false;
        for (int i = 2; i < 24; i++) {
            char c = id.charAt(i);
            boolean ok = (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-' || c == '_';
            if (!ok) return false;
        }
        return true;
    }

    public static String clean(String s) {
        if (s == null) return null;
        s = s.trim();
        return s.length() == 0 ? null : s;
    }

    /**
     * Baris siap tampil: {labelKey, nilai, nilaiKey}. Tepat satu dari
     * nilai/nilaiKey terisi; nilaiKey = kunci Nv105T untuk teks "tidak
     * tersedia..." yang jujur. Urutan: subscriber, like, dislike, share,
     * lalu yang tersedia asli dari respons yang sama (views/tanggal/komentar).
     */
    public static List<String[]> rows(Stats s) {
        List<String[]> out = new ArrayList<String[]>();
        if (s == null) s = new Stats();
        String na = !s.ytId ? "dt255_na_local" : (!s.loaded ? "dt255_na_fail" : "dt255_na");
        out.add(row("dt255_subs", s.subs, na));
        out.add(row("dt255_like", s.likes, na));
        out.add(new String[]{"dt255_dislike", null, "dt255_dislike_na"});
        out.add(new String[]{"dt255_share", null, "dt255_share_na"});
        if (clean(s.views) != null) out.add(row("dt255_views", s.views, na));
        if (clean(s.date) != null) out.add(row("dt255_date", s.date, na));
        if (clean(s.comments) != null) out.add(row("dt255_comments", s.comments, na));
        return out;
    }

    private static String[] row(String labelKey, String value, String naKey) {
        String v = clean(value);
        return v != null ? new String[]{labelKey, v, null} : new String[]{labelKey, null, naKey};
    }
}
