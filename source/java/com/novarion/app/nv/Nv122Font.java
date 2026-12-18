package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Typeface;
import android.util.Log;

/**
 * NovarioN 1.22b task 5: 7 distinct lyric fonts (SIL Open Font License, bundled in assets/nv122, licence text in
 * assets/nv122/OFL-fonts.txt) + "Tanpa lirik" (no lyrics drawn). Index 7 = none.
 */
final class Nv122Font {
    private Nv122Font() {}

    static final int N = 7, NONE = 7;
    static final String[] NAMES = {"Bodoni Moda", "Cinzel", "Bungee", "UnifrakturCook", "Monoton", "Pacifico", "Orbitron"};
    static final String[] FILES = {"nv122_BodoniModa", "nv122_Cinzel", "nv122_Bungee", "nv122_UnifrakturCook", "nv122_Monoton", "nv122_Pacifico", "nv122_Orbitron"};
    static final String[] KEYS = {"fn122_bodoni", "fn122_cinzel", "fn122_bungee", "fn122_unifraktur", "fn122_monoton", "fn122_pacifico", "fn122_orbitron"};
    static final Typeface[] TF = new Typeface[N];

    static {
        Nv105T.p("fn122_bodoni", "Extreme thick-thin contrast, elegant and luxurious", "Kontras tebal-tipis ekstrem, elegan dan mewah",
                "Contraste plein-délié extrême, élégant et luxueux", "Szélsőséges vastag-vékony kontraszt, elegáns és fényűző", "極端な太細のコントラスト、エレガントで豪華", "極致粗細對比，優雅奢華");
        Nv105T.p("fn122_cinzel", "Royal feel, classic, grand and epic", "Kesan kerajaan, klasik, megah dan epik", "Allure royale, classique, grandiose et épique",
                "Királyi hatás, klasszikus, fenséges és epikus", "王室の風格、クラシックで壮大", "皇家氣息，古典、宏偉而史詩");
        Nv105T.p("fn122_bungee", "Geometric, bold, urban and eye-catching", "Geometris, tebal, urban dan mencolok", "Géométrique, épais, urbain et voyant",
                "Geometrikus, vastag, városi és feltűnő", "幾何学的で太く、アーバンで目立つ", "幾何、粗體、都會且搶眼");
        Nv105T.p("fn122_unifraktur", "Gothic, medieval, dark and mysterious", "Gotik, medieval, gelap dan misterius", "Gothique, médiéval, sombre et mystérieux",
                "Gótikus, középkori, sötét és titokzatos", "ゴシック、中世風、ダークで神秘的", "哥德、中世紀、黑暗而神秘");
        Nv105T.p("fn122_monoton", "Neon lines, retro and futuristic", "Garis-garis neon, retro dan futuristik", "Lignes néon, rétro et futuriste",
                "Neoncsíkok, retró és futurisztikus", "ネオンのライン、レトロでフューチャリスティック", "霓虹線條，復古又未來");
        Nv105T.p("fn122_pacifico", "Handwriting, flowing, relaxed and expressive", "Handwriting, mengalir, santai dan ekspresif", "Manuscrite, fluide, détendue et expressive",
                "Kézírásos, lendületes, laza és kifejező", "手書き風、流れるようにリラックスして表情豊か", "手寫、流暢、輕鬆而富表現力");
        Nv105T.p("fn122_orbitron", "Futuristic, digital, sci-fi and sharp", "Futuristik, digital, sci-fi dan tajam", "Futuriste, numérique, sci-fi et tranchant",
                "Futurisztikus, digitális, sci-fi és éles", "未来的、デジタル、SF でシャープ", "未來、數位、科幻且銳利");
        Nv105T.p("fn122_none", "No lyrics", "Tanpa lirik", "Sans paroles", "Dalszöveg nélkül", "歌詞なし", "無歌詞");
        Nv105T.p("fn122_none_s", "Song only — no lyric text", "Lagu saja — teks lirik tidak ditampilkan", "Musique seule — pas de paroles",
                "Csak zene — nincs dalszöveg", "曲のみ — 歌詞を表示しない", "只有歌曲 — 不顯示歌詞");
    }

    static boolean none(int i) { return i == NONE; }

    /** Typeface of font i (falls back to bold sans-serif). Safe on any thread. */
    static synchronized Typeface get(int i) {
        if (i < 0 || i >= N) return Typeface.create("sans-serif", Typeface.BOLD);
        if (TF[i] != null) return TF[i];
        Typeface t = null;
        try {
            Context c = Nv120.ctx();
            if (c != null) t = Typeface.createFromAsset(c.getAssets(), "nv122/" + FILES[i] + ".ttf");
        } catch (Throwable e) { Log.w("Nv122Font", "font " + i, e); }
        if (t == null) t = Typeface.create("sans-serif", Typeface.BOLD);
        TF[i] = t;
        return t;
    }

    /** Font for list titles etc. ("Tanpa lirik" -> bold sans-serif). */
    static Typeface ui(int i) { return none(i) ? Typeface.create("sans-serif", Typeface.BOLD) : get(i); }
}
