package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** NovarioN 1.23 r23 pure logic (qa179): share sheet, sleep timer, mood 12, chat media, picker. */
public final class Nv179Pure {
    private Nv179Pure() {}

    // share sheet bottom row (IG layout, no "Tambahkan ke cerita")
    public static final String[] SHARE_ACTIONS = {"copy", "ai", "whatsapp", "wa_status"};
    public static boolean shareHasStory() { return false; }
    public static int shareCols() { return 3; }
    public static boolean nameMatches(String name, String q) {
        if (q == null || q.trim().length() == 0) return true;
        return name != null && name.toLowerCase(Locale.ROOT).contains(q.trim().toLowerCase(Locale.ROOT));
    }

    // sleep timer minutes options; 0 = off
    public static final int[] SLEEP_MIN = {0, 5, 10, 15, 30, 45, 60, 90};
    public static long sleepEnd(long now, int min) { return min <= 0 ? 0 : now + min * 60000L; }
    public static int sleepLeftMin(long now, long end) {
        if (end <= now) return 0;
        return (int) Math.ceil((end - now) / 60000.0);
    }

    // mood grid: exactly 12 (add synthetic when YT gives 11, trim extras beyond 12)
    public static int moodCount(int fromYt) { return fromYt <= 0 ? 0 : 12; }
    public static boolean moodSynthetic(int fromYt) { return fromYt > 0 && fromYt < 12; }

    // photo bubble: fit inside maxW x maxH preserving aspect, never squashed
    public static int[] photoSize(int w, int h, int maxW, int maxH) {
        if (w <= 0 || h <= 0) return new int[]{maxW, Math.round(maxW * 0.75f)};
        float s = Math.min((float) maxW / w, (float) maxH / h);
        if (s > 1f && w < maxW) s = Math.min(s, (float) maxW / w);
        return new int[]{Math.max(1, Math.round(w * s)), Math.max(1, Math.round(h * s))};
    }
    // own video: preview note only for receiver / when no local original
    public static boolean vidPreviewNote(boolean mine, boolean hasLocalOriginal) {
        return !(mine && hasLocalOriginal);
    }

    // picker tabs
    public static final String[] PICK_TABS = {"youtube", "spotify", "favorit", "lagu", "unduhan", "riwayat", "playlist", "lokal"};
    public static boolean pickTabOk(String t) {
        for (String x : PICK_TABS) if (x.equals(t)) return true;
        return false;
    }
    public static boolean songMatches(String title, String artist, String q) {
        if (q == null || q.trim().length() == 0) return true;
        String s = ((title == null ? "" : title) + " " + (artist == null ? "" : artist)).toLowerCase(Locale.ROOT);
        return s.contains(q.trim().toLowerCase(Locale.ROOT));
    }
    /** Local-music song ids in the song table. */
    public static boolean isLocalId(String id) {
        return id != null && (id.startsWith("nvl:") || id.startsWith("LOCAL_"));
    }
    public static List<String> dedupe(List<String> ids) {
        List<String> out = new ArrayList<String>();
        if (ids != null) for (String id : ids) if (id != null && id.length() > 0 && !out.contains(id)) out.add(id);
        return out;
    }
    // live theme motion phase 0..1 (12 s loop), static in Efisien/reduced
    public static float livePhase(long nowMs, boolean animate) {
        if (!animate) return 0f;
        return (nowMs % 12000L) / 12000f;
    }
    public static float liveZoom(float phase) {
        return 1.08f + 0.07f * (float) Math.sin(phase * 2 * Math.PI);
    }
}
