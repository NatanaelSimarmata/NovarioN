package com.novarion.app.nv;

import android.widget.LinearLayout;

/**
 * NovarioN Template style state (vc32 "Sinematik" -> vc38 "Gaya Spotify", Nova 2026-12-09).
 * vc38 sin task 4+5: section "Template" with Standar / Gaya Spotify. Gaya Spotify keeps only two switchable parts:
 * Bingkai bioskop (band) and Lirik di baris berikutnya (lyric). The other vc32 parts (glowing lines, camera punch,
 * high-contrast water, top bar X + pill, playlist icons, song pill) are deleted.
 * Gaya Spotify with both parts off = Spotify list layout (ref2 row pitch, content column, faster song scroll, lyric in its
 * own gap under the playing row, no glowing lines) + Pantulan air switched on when chosen.
 * JSON (Nv132Json reflection): {"spot":bool,"band":bool,"lyric":bool}. Old vc32-vc37 {"on":[7 bools]} is migrated.
 */
final class Nv132Sin {
    static final int BAND = 0, LYRIC = 1;
    /** vc38 sin: compile shim only (the cinematic water was deleted); is(WATER) is always false. Remove once Nv122Pv drops it. */
    @Deprecated static final int WATER = -1;

    static {
        Nv105T.p("sn132_style", "Template", "Template", "Template", "Sablon", "テンプレート", "範本");
        Nv105T.p("sn132_std", "Standard", "Standar", "Standard", "Normál", "スタンダード", "標準");
        Nv105T.p("sn132_sin", "Spotify style", "Gaya Spotify", "Style Spotify", "Spotify-stílus", "Spotify スタイル", "Spotify 風格");
        Nv105T.p("sn132_sub", "Each part of the Spotify style can be switched on or off",
                "Setiap bagian Gaya Spotify bisa dinyalakan atau dimatikan sendiri",
                "Chaque élément du style Spotify peut être activé ou désactivé", "A Spotify-stílus minden része külön kapcsolható",
                "Spotify スタイルの各要素は個別にオン/オフできます", "Spotify 風格的每個部分都可單獨開關");
        Nv105T.p("sn132_band", "Cinema bars", "Bingkai bioskop", "Bandes cinéma", "Mozis sávok", "シネマバー", "電影黑邊");
        Nv105T.p("sn132_band_s", "Picture in a middle strip, black above and below", "Gambar di pita tengah, hitam di atas dan bawah",
                "Image dans une bande centrale, noir dessus et dessous", "Kép középső sávban, fent és lent fekete", "中央の帯に表示、上下は黒", "畫面在中間帶，上下為黑色");
        Nv105T.p("sn132_lyric", "Lyric in the next row", "Lirik di baris berikutnya", "Paroles dans la ligne suivante", "Szöveg a következő sorban", "次の行に歌詞", "歌詞顯示在下一行");
        Nv105T.p("sn132_lyric_s", "White lyric with soft glow over the blurred next song, max 2 lines",
                "Lirik putih bercahaya lembut di atas lagu berikutnya yang buram, maks. 2 baris",
                "Paroles blanches lumineuses sur le titre suivant flou, 2 lignes max", "Fehér, lágyan izzó szöveg a homályos következő dalon, max. 2 sor",
                "ぼかした次の曲の上に白く光る歌詞、最大2行", "在模糊的下一首上顯示柔光白色歌詞，最多2行");
    }

    /** Gaya Spotify chosen (false = Standar, the old look drawn by the old code path). */
    boolean spot;
    /** The two parts of Gaya Spotify (default on when the style is picked). */
    boolean band = true, lyric = true;
    /** r5-ed item 5: Standar content. std 0 = saved before r5 (list + lyric as before), 1 = starts empty, only the parts the
     *  user switched on (sRows = song list rows + glowing lines, sLyr = synced lyric). Missing in old JSON -> 0. */
    int std; boolean sRows, sLyr;   // r5-ed
    /** Legacy vc32-vc37 JSON only ({band, lines, punch, water, lyric, top, icons}); migrated + cleared by norm(). */
    boolean[] on;

    void norm() {
        boolean[] o = on;
        if (o == null) return;
        on = null;
        boolean any = false;
        for (int i = 0; i < o.length; i++) if (o[i] && i != 3) any = true;   // index 3 = old water (never counted)
        spot = any;
        band = o.length > 0 && o[0];
        lyric = o.length > 4 && o[4];
    }

    boolean any() { norm(); return spot; }
    boolean is(int k) {
        norm();
        if (!spot) return false;
        return k == BAND ? band : k == LYRIC && lyric;
    }
    void preset(boolean s) { norm(); spot = s; if (s) { band = true; lyric = true; } }
    Nv132Sin copy() { norm(); Nv132Sin c = new Nv132Sin(); c.spot = spot; c.band = band; c.lyric = lyric; c.std = std; c.sRows = sRows; c.sLyr = sLyr; /* r5-ed */ return c; }
    String key() { norm(); return spot + "," + band + "," + lyric + "," + std + sRows + sLyr; /* r5-ed */ }

    /** Old entry point (vc33 editor) — kept so the old caller still compiles; builds the vc38 Template section. */
    static void section(final Nv122Ui ui, final LinearLayout col, final Nv132Sin s, final Nv122Fx fx, final Runnable changed) {
        col.removeAllViews();
        Nv138Style.fill(ui, col, s, fx, changed);
    }
    static void section(final Nv122Ui ui, final LinearLayout col, final Nv132Sin s, final Runnable changed) { section(ui, col, s, null, changed); }
}
