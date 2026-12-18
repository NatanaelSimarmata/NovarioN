package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import java.lang.ref.WeakReference;
import java.util.List;

/**
 * NovarioN 1.08 vc45 (worker di, tasks 3 + 4): Dynamic Island presets.
 * - State: preset (5), Runtutan sub-theme (T3/T4/T5/T7; 257: T6 Kristal Es + T8 White Holes presets deleted, stored values migrate on read), corner radius %, highest flame EVER reached (never goes down,
 *   seeded from the current streak + the longest run of listening days, guests excluded).
 * - Synced lyrics for the expanded card (the song's stored LRC, read-only from the lyrics table via Nv121Lrc).
 * - Page "Dynamic Island" (full screen; 1.23 C22a: was "Dynamic Island dan widget"): on/off + permission, preset chips, Runtutan sub-chips with locks,
 *   Pratinjau, "Di layar" island preview (tap = opens the card), "Kartu diperluas", "Kelengkungan sudut", positions.
 * - 1.23 vc23 (worker di): preset Meleleh -> "Ombak" (C22b), size defaults 225 x 45 dp + reset button (C20), position
 *   "Menempel di samping" replaces "Menempel di bawah" (C19, side card preview docked to the stage edge).
 */
public final class Nv145Di {
    private Nv145Di() {}

    static final String TAG = "NovarioN";
    static final String K_PRESET = "di145_preset", K_SUB = "di145_sub", K_RAD = "di145_rad", K_HI = "di145_hi";

    static {
        p("di145_page", "Dynamic Island", "Dynamic Island", "Dynamic Island", "Dynamic Island", "Dynamic Island", "Dynamic Island");   // 1.23 C22a: the old "and widget" suffix removed
        p("di145_presetof", "Preset: %s", "Preset: %s", "Préréglage : %s", "Előbeállítás: %s", "プリセット：%s", "預設：%s");
        p("di145_preset", "Preset", "Preset", "Préréglage", "Előbeállítás", "プリセット", "預設");
        p("di145_apply", "Tap to apply", "Ketuk untuk menerapkan", "Touchez pour appliquer", "Koppints az alkalmazáshoz", "タップして適用", "輕觸即可套用");
        p("di145_prev", "Preview", "Pratinjau", "Aperçu", "Előnézet", "プレビュー", "預覽");
        p("di145_prev_d", "Tap the preview to open the card", "Ketuk pratinjau untuk membuka kartu", "Touchez l'aperçu pour ouvrir la carte", "Koppints az előnézetre a kártya megnyitásához", "プレビューをタップしてカードを開く", "輕觸預覽即可開啟卡片");
        p("di145_screen", "On screen", "Di layar", "À l'écran", "A képernyőn", "画面上", "螢幕上");
        p("di145_card", "Expanded card", "Kartu diperluas", "Carte agrandie", "Kibontott kártya", "展開カード", "展開卡片");
        p("di145_rad", "Corner roundness: %d%%", "Kelengkungan sudut: %d%%", "Arrondi des coins : %d %%", "Sarkok kerekítése: %d%%", "角の丸み：%d%%", "圓角程度：%d%%");
        p("di145_p_runtutan", "Streak", "Runtutan", "Série", "Sorozat", "連続記録", "連續紀錄");
        p("di145_p_yinyang", "Yin-Yang", "Yin-Yang", "Yin-Yang", "Jin-Jang", "陰陽", "陰陽");
        p("di145_p_ombak", "Wave", "Ombak", "Vague", "Hullám", "波", "海浪");   // 1.23 C22b: replaces Meleleh (old value migrates)
        p("di145_p_dinamis", "Dynamic", "Dinamis", "Dynamique", "Dinamikus", "ダイナミック", "動態");
        p("di145_p_neon", "Neon", "Neon", "Néon", "Neon", "ネオン", "霓虹");
        p("di145_lvl", "Level %d", "Tingkat %d", "Niveau %d", "%d. szint", "レベル %d", "第 %d 級");
        // 1.11 vc48 task 6
        p("di155_size_d", "Applies in every position (Floating, Stick to top, Stick to side, Merged with the edge) and also sizes the expanded card.",
                "Berlaku di semua posisi (Mengambang, Menempel di atas, Menempel di samping, Menyatu di tepi) dan juga mengatur ukuran kartu yang diperluas.",
                "S'applique à toutes les positions et dimensionne aussi la carte agrandie.",
                "Minden pozícióban érvényes, és a kibontott kártya méretét is szabályozza.",
                "すべての位置に適用され、展開カードの大きさも調整します。",
                "適用於所有位置，也會調整展開卡片的大小。");   // r28: expanded card sized too
        p("di148_size", "Island size", "Ukuran pulau", "Taille de l'île", "A sziget mérete", "アイランドのサイズ", "島的大小");
        p("di148_w", "Island width", "Lebar pulau", "Largeur de l'île", "A sziget szélessége", "アイランドの幅", "島的寬度");
        p("di148_h", "Island height", "Tinggi pulau", "Hauteur de l'île", "A sziget magassága", "アイランドの高さ", "島的高度");
        p("di148_auto", "Automatic", "Otomatis", "Automatique", "Automatikus", "自動", "自動");
        p("di148_pos", "Position", "Posisi", "Position", "Pozíció", "位置", "位置");
        p("di148_float", "Floating", "Mengambang", "Flottante", "Lebegő", "フローティング", "浮動");
        p("di148_top", "Stick to top", "Menempel di atas", "Collée en haut", "Fent rögzítve", "上に固定", "固定在上方");
        // 1.23 C19 / C20 (worker di): "Menempel di bawah" (di148_bottom) replaced by "Menempel di samping"
        p("di152_side", "Stick to side", "Menempel di samping", "Collée sur le côté", "Oldalt rögzítve", "横に固定", "固定在側邊");
        p("di152_pos_d", "Floating: move it with the sliders below. Stick to top: centred just under the status bar. Stick to side: a small card on the screen edge \u2014 drag it up or down, or across to the other side; it snaps to the nearest edge and stays there.",
                "Mengambang: atur dengan slider di bawah. Menempel di atas: di tengah, tepat di bawah bilah status. Menempel di samping: kartu kecil di tepi layar \u2014 seret ke atas/bawah, atau ke sisi lain; otomatis menempel ke tepi terdekat dan posisinya diingat.",
                "Flottante : réglez-la avec les curseurs ci-dessous. Collée en haut : centrée juste sous la barre d'état. Collée sur le côté : une petite carte au bord de l'écran \u2014 faites-la glisser vers le haut ou le bas, ou de l'autre côté ; elle se colle au bord le plus proche et y reste.",
                "Lebegő: az alábbi csúszkákkal mozgathatod. Fent rögzítve: középen, közvetlenül az állapotsor alatt. Oldalt rögzítve: kis kártya a képernyő szélén \u2014 húzd fel vagy le, vagy át a másik oldalra; a legközelebbi szélhez tapad, és ott marad.",
                "フローティング：下のスライダーで移動。上に固定：ステータスバーのすぐ下の中央。横に固定：画面の端の小さなカード \u2014 上下にドラッグ、または反対側へ移動でき、近い方の端に吸着して位置が保存されます。",
                "浮動：用下方滑桿移動。固定在上方：置中於狀態列正下方。固定在側邊：螢幕邊緣的小卡片 \u2014 可上下拖曳或拖到另一側，會自動貼齊最近的邊緣並記住位置。");
        p("di152_reset", "Reset to default (225 \u00D7 45 dp)", "Kembalikan ke bawaan (225 \u00D7 45 dp)", "Rétablir par défaut (225 \u00D7 45 dp)", "Alapértelmezés visszaállítása (225 \u00D7 45 dp)", "デフォルトに戻す（225 \u00D7 45 dp）", "恢復預設（225 \u00D7 45 dp）");
        p("di152_reset_ok", "Size reset to 225 \u00D7 45 dp", "Ukuran dikembalikan ke 225 \u00D7 45 dp", "Taille rétablie à 225 \u00D7 45 dp", "Méret visszaállítva: 225 \u00D7 45 dp", "サイズを 225 \u00D7 45 dp に戻しました", "大小已恢復為 225 \u00D7 45 dp");
        p("di148_pos_d", "When stuck, the island sits in the centre, clear of the status / navigation bar, and the position sliders are off.", "Saat menempel, pulau ada di tengah, tidak menutupi bilah status / navigasi, dan slider posisi tidak aktif.", "Collée, l'île est centrée, hors des barres d'état / de navigation, et les curseurs de position sont désactivés.", "Rögzítve a sziget középen van, nem takarja az állapot- / navigációs sávot, a pozíció-csúszkák ki vannak kapcsolva.", "固定中はアイランドが中央に置かれ、ステータス／ナビゲーションバーを避け、位置スライダーは無効になります。", "固定時島會置中、避開狀態列／導覽列，位置滑桿停用。");
        p("di148_col", "Collapse card", "Ciutkan kartu", "Réduire la carte", "Kártya összecsukása", "カードを閉じる", "收合卡片");
        p("di148_col5", "5 seconds", "5 detik", "5 secondes", "5 másodperc", "5 秒", "5 秒");
        p("di148_coltap", "Tap 1×", "Ketuk 1×", "Toucher 1×", "Koppintás 1×", "1回タップ", "輕觸 1 下");
        p("di148_col_d", "5 seconds: the card shrinks by itself 5 s after your last touch. Tap 1×: it stays open until you tap it. Double tap always opens NovarioN.", "5 detik: kartu mengecil sendiri 5 detik setelah sentuhan terakhir. Ketuk 1×: kartu tetap terbuka sampai kamu mengetuknya. Ketuk 2× selalu membuka NovarioN.", "5 secondes : la carte se réduit seule 5 s après votre dernier contact. Toucher 1× : elle reste ouverte jusqu'à ce que vous la touchiez. Un double toucher ouvre toujours NovarioN.", "5 másodperc: a kártya 5 mp-cel az utolsó érintés után magától összecsukódik. Koppintás 1×: nyitva marad, amíg rá nem koppintasz. Dupla koppintás mindig megnyitja a NovarioN-t.", "5 秒：最後の操作から 5 秒でカードが自動で閉じます。1回タップ：タップするまで開いたままです。ダブルタップで常に NovarioN を開きます。", "5 秒：最後一次觸碰 5 秒後卡片自動收合。輕觸 1 下：卡片保持開啟，直到你輕觸它。輕觸兩下一律開啟 NovarioN。");
        p("di145_lock_days", "Locked \u2014 reach %1$s (%2$d-day streak)", "Terkunci \u2014 capai %1$s (runtutan %2$d hari)", "Verrouillé \u2014 atteignez %1$s (série de %2$d jours)", "Zárolva \u2014 érd el: %1$s (%2$d napos sorozat)", "ロック中 \u2014 %1$s（%2$d 日連続）に到達", "已鎖定 \u2014 達到 %1$s（連續 %2$d 天）");
        p("di145_lock_guest", "Streak themes are for Google accounts. Link Google in Akun NovarioN.", "Tema Runtutan khusus akun Google. Tautkan dengan Google di Akun NovarioN.", "Les thèmes Série sont réservés aux comptes Google. Liez Google dans Akun NovarioN.", "A Sorozat témák Google-fiókhoz kötöttek. Kapcsold össze a Google-t az Akun NovarioN-ban.", "連続記録テーマは Google アカウント専用です。Akun NovarioN で Google を連携してください。", "連續紀錄主題僅限 Google 帳戶。請在 Akun NovarioN 連結 Google。");
        p("di145_none", "No Streak theme unlocked yet \u2014 the first one opens at %s (7 days).", "Belum ada tema Runtutan yang terbuka \u2014 yang pertama terbuka di %s (7 hari).", "Aucun thème Série débloqué \u2014 le premier s'ouvre à %s (7 jours).", "Még nincs feloldott Sorozat téma \u2014 az első itt nyílik: %s (7 nap).", "連続記録テーマはまだありません \u2014 最初は %s（7 日）で解放。", "尚未解鎖連續紀錄主題 \u2014 第一個在 %s（7 天）解鎖。");
        p("di145_stay", "Unlocked themes stay yours even if the streak breaks.", "Tema yang sudah terbuka tetap milikmu walau runtutan putus.", "Les thèmes débloqués restent à vous même si la série s'arrête.", "A feloldott témák megmaradnak akkor is, ha a sorozat megszakad.", "解放したテーマは連続記録が途切れても残ります。", "已解鎖的主題即使連續紀錄中斷也會保留。");
        p("di145_applied", "Applied: %s", "Diterapkan: %s", "Appliqué : %s", "Alkalmazva: %s", "適用しました：%s", "已套用：%s");
        p("di145_ai_g", "NovarioN AI is for Google accounts", "NovarioN AI khusus akun Google", "NovarioN AI est réservé aux comptes Google", "A NovarioN AI Google-fiókhoz kötött", "NovarioN AI は Google アカウント専用です", "NovarioN AI 僅限 Google 帳戶");
        p("di145_how", "Tap: open the controls card  \u2022  \u2726 on the card: NovarioN AI (voice), right over the app you are using  \u2022  Hold or swipe up: hide until the next song  \u2022  Stays visible in landscape and fullscreen apps.",
                "Ketuk: buka kartu kontrol  \u2022  \u2726 di kartu: NovarioN AI (suara), langsung di atas aplikasi yang sedang dibuka  \u2022  Tahan atau geser ke atas: sembunyikan sampai lagu berikutnya  \u2022  Tetap tampil saat lanskap dan di aplikasi layar penuh.",
                "Toucher : carte de commandes  \u2022  \u2726 sur la carte : NovarioN AI (voix), par-dessus l'app ouverte  \u2022  Maintenir ou glisser vers le haut : masquer jusqu'au titre suivant  \u2022  Visible aussi en paysage et en plein écran.",
                "Koppintás: vezérlőkártya  \u2022  \u2726 a kártyán: NovarioN AI (hang), a megnyitott alkalmazás fölött  \u2022  Nyomva tartás vagy felfelé húzás: elrejtés a következő dalig  \u2022  Fekvő módban és teljes képernyős alkalmazásokban is látszik.",
                "タップ：コントロールカード  \u2022  カードの \u2726：NovarioN AI（音声）を今のアプリの上に表示  \u2022  長押し・上スワイプ：次の曲まで非表示  \u2022  横向きや全画面アプリでも表示されます。",
                "輕觸：控制卡片  \u2022  卡片上的 \u2726：NovarioN AI（語音），直接顯示在目前的應用程式上  \u2022  長按或上滑：隱藏至下一首  \u2022  橫向與全螢幕應用程式中也會顯示。");
        p("di145_how_g", "Tap: music controls  \u2022  Hold or swipe up: hide until the next song  \u2022  Stays visible in landscape and fullscreen apps.",
                "Ketuk: kontrol musik  \u2022  Tahan atau geser ke atas: sembunyikan sampai lagu berikutnya  \u2022  Tetap tampil saat lanskap dan di aplikasi layar penuh.",
                "Toucher : commandes  \u2022  Maintenir ou glisser vers le haut : masquer jusqu'au titre suivant  \u2022  Visible aussi en paysage et en plein écran.",
                "Koppintás: zenevezérlők  \u2022  Nyomva tartás vagy felfelé húzás: elrejtés a következő dalig  \u2022  Fekvő módban és teljes képernyős alkalmazásokban is látszik.",
                "タップ：音楽操作  \u2022  長押し・上スワイプ：次の曲まで非表示  \u2022  横向きや全画面アプリでも表示されます。",
                "輕觸：音樂控制  \u2022  長按或上滑：隱藏至下一首  \u2022  橫向與全螢幕應用程式中也會顯示。");
        // flavour lines for the previews (2 "lyric" lines, mockup style)
        p("di145_d1", "Uniting or dividing existence\u2026\nI am the absolute balance.", "Menyatukan atau memisahkan eksistensi\u2026\nAku adalah keseimbangan mutlak.", "Unir ou séparer l'existence\u2026\nJe suis l'équilibre absolu.", "Egyesíteni vagy szétválasztani a létezést\u2026\nÉn vagyok az abszolút egyensúly.", "存在を一つにし、また分かつ\u2026\n我こそ絶対の均衡。", "合一或分離存在\u2026\n我即絕對的平衡。");
        p("di145_d2", "Wave after wave rolls in\u2026\nlet the rhythm carry you.", "Ombak datang silih berganti\u2026\nbiarkan irama membawamu.", "Vague après vague, la mer arrive\u2026\nlaisse le rythme te porter.", "Hullám hullám után érkezik\u2026\nhadd vigyen a ritmus.", "寄せては返す波\u2026\nリズムに身をまかせて。", "浪潮一波接一波\u2026\n讓節奏帶你前行。");   // 1.23 C22b Ombak line
        p("di145_d3", "Pure black, a ring of light\u2026\nonly the music moves.", "Hitam pekat, cincin cahaya\u2026\nhanya musik yang bergerak.", "Noir pur, un anneau de lumière\u2026\nseule la musique bouge.", "Tiszta fekete, fénygyűrű\u2026\ncsak a zene mozog.", "漆黒に光の輪\u2026\n動くのは音楽だけ。", "純黑之中一圈光\u2026\n唯有音樂在流動。");
        p("di145_d4", "City lights hum in the night\u2026\nturn it up, glow brighter.", "Lampu kota berdengung di malam hari\u2026\nkeraskan, menyala lebih terang.", "Les lumières de la ville vibrent la nuit\u2026\nmonte le son, brille plus fort.", "Városi fények zúgnak az éjben\u2026\nhangosabban, ragyogj jobban.", "夜の街の灯がうなる\u2026\n音を上げて、もっと輝け。", "城市燈火在夜裡低鳴\u2026\n調大聲，更耀眼。");
        p("di145_d13", "A gentle ember in the calm,\na lamp that never goes out\u2026", "Bara lembut dalam ketenangan,\npelita yang tak padam\u2026", "Une braise douce dans le calme,\nune lampe qui ne s'éteint jamais\u2026", "Szelíd parázs a csendben,\nmécses, mely sosem alszik ki\u2026", "静けさの中の優しい残り火、\n消えることのない灯\u2026", "寧靜中的溫柔餘燼，\n永不熄滅的燈火\u2026");
        p("di145_d14", "Magma ripples surging,\nburning every doubt away\u2026", "Riak magma bergolak,\nmembakar habis keraguan\u2026", "Des vagues de magma déferlent,\nbrûlant chaque doute\u2026", "Magmahullámok törnek fel,\nminden kétséget elégetve\u2026", "うねるマグマの波、\n迷いをすべて焼き尽くす\u2026", "岩漿波濤翻湧，\n燒盡一切疑慮\u2026");
        p("di145_d15", "Blazing lightning energy,\npiercing the edge of reality\u2026", "Energi petir yang membara,\nmenembus batas realitas\u2026", "Une énergie de foudre ardente,\nperçant les limites du réel\u2026", "Izzó villámenergia,\náttöri a valóság határát\u2026", "燃え盛る雷のエネルギー、\n現実の境界を貫く\u2026", "熾烈的雷霆能量，\n貫穿現實的邊界\u2026");
        p("di145_d17", "An eternal crown, the sign\nof absolute power forever\u2026", "Mahkota yang abadi, melambangkan\nkekuasaan mutlak selamanya\u2026", "Une couronne éternelle, signe\nd'un pouvoir absolu à jamais\u2026", "Örök korona, az abszolút\nhatalom jelképe mindörökké\u2026", "永遠の王冠、それは\n絶対なる力の証\u2026", "永恆的王冠，象徵\n永遠的絕對權力\u2026");
    }

    static void p(String k, String en, String id, String fr, String hu, String ja, String zh) { Nv105T.p(k, en, id, fr, hu, ja, zh); }
    static String t(String k) { return Nv105T.t(k); }
    static SharedPreferences sp() { return NvCtx.prefs(); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    // ================================================================== state
    static boolean guest() { try { return Nv137Guest.isGuest(); } catch (Throwable t) { return false; } }
    static boolean wh() { try { return Nv134.whOwned(); } catch (Throwable t) { return false; } }
    static String preset() { try { migrateRemoved(); return Nv145DiPure.normPreset(sp().getString(K_PRESET, null)); } catch (Throwable t) { return Nv145DiPure.DEFAULT_PRESET; } }
    static int sub() { try { migrateRemoved(); return sp().getInt(K_SUB, 0); } catch (Throwable t) { return 0; } }

    /** 257 (Nova 2026-12-16 16:39): DI presets Tingkat 6 Kristal Es / Tingkat 8 White Holes deleted.
     *  Migration on read (also covers restored backups): a stored sub 6/8 moves to the highest remaining
     *  unlocked Runtutan sub-theme (e.g. Kristal Es -> Api Petir, or Mahkota Emas if already reached;
     *  White Holes -> the user's highest remaining tier). If none is unlocked and Runtutan was the active
     *  preset, the preset becomes Dinamis. A leftover sub 6/8 under another preset is cleaned the same way
     *  without touching that preset. Idempotent; runs before preset()/sub()/theme() answer. */
    static void migrateRemoved() {
        try {
            int stored = sp().getInt(K_SUB, 0);
            if (!Nv145DiPure.removedSub(stored)) return;
            int best = Nv145DiPure.migrateSub(stored, hi(false), wh(), guest());
            android.content.SharedPreferences.Editor e = sp().edit().putInt(K_SUB, best);
            if (best == 0 && Nv145DiPure.RUNTUTAN.equals(Nv145DiPure.normPreset(sp().getString(K_PRESET, null))))
                e.putString(K_PRESET, Nv145DiPure.DINAMIS);
            e.apply();
            Log.i(TAG, "257 di: deleted preset sub " + stored + " -> " + (best == 0 ? "Dinamis" : "Tingkat " + best));
        } catch (Throwable t) { Log.w(TAG, "257 di migrate", t); }
    }

    static int radPct() { try { return Nv145DiPure.clampPct(sp().getInt(K_RAD, 100)); } catch (Throwable t) { return 100; } }
    static int hiStored() { try { return sp().getInt(K_HI, 0); } catch (Throwable t) { return 0; } }

    static volatile long hiCheckedAt;

    /** Highest flame ever reached (0..7), refreshed from the live streak (at most every 60 s; force on the page). */
    static int hi(boolean force) {
        int s = hiStored();
        long now = android.os.SystemClock.uptimeMillis();
        if (!force && hiCheckedAt != 0 && now - hiCheckedAt < 60000) return s;
        hiCheckedAt = now;
        try {
            boolean g = guest();
            if (g) return s;
            int cur = 0, best = 0;
            try { cur = Nv112.streakDays(); } catch (Throwable ignored) {}
            try { best = Nv145DiPure.longestRun(Nv134.DAYSET); } catch (Throwable ignored) {}
            int n = Nv145DiPure.newHigh(s, cur, best, false);
            if (n != s) { sp().edit().putInt(K_HI, n).apply(); Log.i(TAG, "145 di: highest flame " + s + " -> " + n); }
            return n;
        } catch (Throwable t) { return s; }
    }

    /** Theme id for the island right now. */
    static int theme() {
        try { return Nv145DiPure.resolve(preset(), sub(), hi(false), wh(), guest()); } catch (Throwable t) { return Nv145DiPure.TH_YINYANG; }
    }

    static String presetName(String id) { return t("di145_p_" + Nv145DiPure.normPreset(id)); }

    static String flameName(Context c, int i) {
        try {
            List all = com.metrolist.music.utils.StreakTiers.all;
            int nr = ((com.metrolist.music.utils.StreakTier) all.get(i)).nameRes; String s152 = Nv152Tx.str(nr); return s152 != null ? s152 : c.getString(nr);   // 1.23 C8 app language
        } catch (Throwable e) {
            String[] n = {"", "Sumbu Berasap", "Kilau Percik", "Nyala Lilin", "Gelombang Api", "Api Petir", "Kristal Es", "Mahkota Emas"};
            String r152 = i >= 1 ? Nv152Tx.res("novarion_flame_" + (i - 1)) : null; if (r152 != null && r152.length() > 0) return r152;
            return i >= 0 && i < n.length ? n[i] : "";
        }
    }

    /** "Tingkat 5 Api Petir". */
    static String subName(Context c, int s) {
        return Nv105T.f("di145_lvl", s) + " " + flameName(c, s);
    }

    /** Short label for the Tampilan row summary: "Yin-Yang" / "Runtutan · Api Petir". */
    public static String rowLabel() {
        try {
            String pr = preset();
            if (!Nv145DiPure.RUNTUTAN.equals(pr)) return presetName(pr);
            int th = theme();
            if (!Nv145DiPure.isRuntutan(th)) return presetName(Nv145DiPure.YINYANG);
            int s = th - 10;
            Context c = NvCtx.ctx();
            return presetName(pr) + " \u00B7 " + flameName(c, s);
        } catch (Throwable e) { return ""; }
    }

    static String[] demo(Context c, int th) {
        String nm, ar;
        if (Nv145DiPure.isRuntutan(th)) { nm = flameName(c, th - 10); ar = Nv112.name(); }
        else { nm = "NovarioN"; ar = Nv112.name(); }
        String l = t("di145_d" + th);
        int k = l.indexOf('\n');
        return new String[]{nm, ar, k > 0 ? l.substring(0, k) : l, k > 0 ? l.substring(k + 1) : null};
    }

    // ================================================================== synced lyrics (read-only)
    static volatile String lyrId;
    static volatile long[] lyrT;
    static volatile String[] lyrS;
    static volatile long lyrTried;

    /** {current, next} synced lines for the playing song, nulls when there are no TIMED lyrics stored. */
    static String[] lyrics(final String id, long pos, final long dur) {
        try {
            if (id == null) return new String[]{null, null};
            long now = android.os.SystemClock.uptimeMillis();
            boolean same = id.equals(lyrId);
            if (!same) { lyrId = id; lyrT = null; lyrS = null; lyrTried = 0; }
            if (lyrT == null && (lyrTried == 0 || now - lyrTried > 20000)) {
                lyrTried = now;
                new Thread(new Runnable() { public void run() {
                    try {
                        String[] st = Nv121Lrc.stored(id);
                        if (st == null || st[0] == null || !Nv121Lrc.hasTiming(st[0])) return;
                        Nv121Lrc.Lyrics L = Nv121Lrc.parse(st[0], dur);
                        if (L == null || !L.synced || L.estimated || L.lines.isEmpty()) return;
                        long[] ts = new long[L.lines.size()];
                        String[] tx = new String[ts.length];
                        for (int i = 0; i < ts.length; i++) { ts[i] = L.lines.get(i).t; tx[i] = L.lines.get(i).text; }
                        if (id.equals(lyrId)) { lyrS = tx; lyrT = ts; }
                    } catch (Throwable t) { Log.w(TAG, "145 di lyrics", t); }
                } }, "nv145-di-lyr").start();
            }
            return Nv145DiPure.lyricPair(lyrT, lyrS, pos);
        } catch (Throwable t) { return new String[]{null, null}; }
    }

    // ================================================================== page "Dynamic Island"
    static WeakReference<Runnable> pageRefresh;
    static boolean showRun;

    /** Builds and shows the full-screen page; null = ok, else a short error. */
    static String page(final Activity a) {
        final Nv120.Th th = Nv120.th(a);
        try { Nv152Di.migrate(); } catch (Throwable ignored) {}   // 1.23: before the sliders / chips read the prefs
        try { Nv153Di.migrate(); } catch (Throwable ignored) {}   // 1.23 r2 task 20: Dinamis + Menempel di atas (once)
        hi(true);
        showRun = false;
        final Dialog d = new Dialog(a, android.R.style.Theme_DeviceDefault_NoActionBar);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        final ScrollView sv = new ScrollView(a);
        sv.setBackgroundColor(th.bg);
        sv.setFillViewport(true);
        final LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(a, 16);
        col.setPadding(pad, Nv120.statusBar(a) + dp(a, 6), pad, dp(a, 28));
        sv.addView(col, new ScrollView.LayoutParams(-1, -2));

        // ---- top bar
        LinearLayout bar = new LinearLayout(a);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        View back = new BackIcon(a, th.fg);
        bar.addView(back, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
        LinearLayout tcol = new LinearLayout(a);
        tcol.setOrientation(LinearLayout.VERTICAL);
        tcol.setPadding(dp(a, 6), 0, 0, 0);
        tcol.addView(Nv120.tv(a, t("di145_page"), 22f, th.fg, true));
        final TextView sub = Nv120.tv(a, "", 13.5f, th.fg2, false);
        tcol.addView(sub);
        bar.addView(tcol, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(bar);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });

        // ---- on/off (existing 1.00 switch + permission flow)
        LinearLayout onCard = card(a, th);
        LinearLayout sr = new LinearLayout(a);
        sr.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout stx = new LinearLayout(a); stx.setOrientation(LinearLayout.VERTICAL);
        stx.addView(Nv120.tv(a, t("di137_title"), 17f, th.fg, true));
        TextView desc = Nv120.tv(a, t("di137_desc"), 13f, th.fg2, false);
        stx.addView(desc);
        final TextView ssum = Nv120.tv(a, Nv137Di.summary(), 13.5f, th.acc, true);
        stx.addView(ssum);
        final TextView diag = Nv120.tv(a, "", 12f, th.fg2, false);   // 1.23 r2 task 4: last decision outside NovarioN
        diag.setVisibility(View.GONE);
        stx.addView(diag);
        sr.addView(stx, new LinearLayout.LayoutParams(0, -2, 1f));
        final Switch sw = new Switch(a);
        try {
            int[][] states = {{android.R.attr.state_checked}, {}};
            sw.setThumbTintList(new android.content.res.ColorStateList(states, new int[]{th.acc, th.dark ? 0xFFBDBDBD : 0xFFF5F5F5}));
            sw.setTrackTintList(new android.content.res.ColorStateList(states, new int[]{(th.acc & 0x00FFFFFF) | 0x88000000, th.dark ? 0x55FFFFFF : 0x40000000}));
        } catch (Throwable ignored) {}
        sr.addView(sw);
        onCard.addView(sr);
        col.addView(onCard, lp(a, 12));

        // ---- presets
        col.addView(label(a, th, t("di145_preset")), lp(a, 18));
        LinearLayout pc = card(a, th);
        final TextView pName = Nv120.tv(a, "", 19f, th.fg, true);
        pc.addView(pName);
        pc.addView(Nv120.tv(a, t("di145_apply"), 14f, th.fg2, false));
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setClipToPadding(false);
        final LinearLayout chips = new LinearLayout(a);
        chips.setPadding(0, dp(a, 8), 0, dp(a, 4));
        hs.addView(chips);
        pc.addView(hs, lp(a, 4));
        final LinearLayout subBox = new LinearLayout(a);
        subBox.setOrientation(LinearLayout.VERTICAL);
        pc.addView(subBox);
        col.addView(pc, lp(a, 6));

        // ---- previews
        col.addView(label(a, th, t("di145_prev")), lp(a, 18));
        LinearLayout prc = card(a, th);
        prc.addView(Nv120.tv(a, t("di145_prev_d"), 15f, th.fg, false));
        col.addView(prc, lp(a, 6));

        col.addView(label(a, th, t("di145_screen")), lp(a, 18));
        final FrameLayout scr = new FrameLayout(a);
        scr.setBackground(stage(a));
        scr.setClipChildren(true);
        scr.setPadding(0, dp(a, 14), 0, dp(a, 16));
        int W = a.getResources().getDisplayMetrics().widthPixels - 2 * pad;
        final Nv137DiView pv = new Nv137DiView(a, true);
        pv.geometry(dp(a, 30), dp(a, 22), W - dp(a, 24), th.acc);
        View cam = new View(a);
        cam.setBackground(Nv120.box(0xFF000000, dp(a, 6), 0x44FFFFFF, 1));
        final FrameLayout.LayoutParams prl = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        scr.addView(pv, prl);
        FrameLayout.LayoutParams caml = new FrameLayout.LayoutParams(dp(a, 11), dp(a, 11), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        caml.topMargin = (dp(a, 30) - dp(a, 11)) / 2;
        scr.addView(cam, caml);
        scr.setMinimumHeight(dp(a, 92));
        col.addView(scr, lp(a, 6));

        // 1.23 r2 task 19 (Nova): the static "Kartu diperluas" preview section is DELETED — tapping the "Di layar"
        // preview opens the expanded card in place (hint "Ketuk pratinjau untuk membuka kartu" above).
        final Nv137DiView cv = null;

        View.OnClickListener open = new View.OnClickListener() { public void onClick(View v) { pv.setExpanded(!pv.expanded); } };
        prc.setOnClickListener(open);
        scr.setOnClickListener(open);
        pv.setOnClickListener(open);

        // ---- 1.11 vc48 task 6: size, position, collapse (saved + applied at once; live preview above)
        // 1.23 r4 (di155, Nova's S): ONE "Ukuran pulau" group = Lebar + Tinggi + Kelengkungan sudut (the corner card that
        // stood alone above it moved in here, nothing duplicated) + hint + reset; the sizes now apply in EVERY position.
        final Runnable[] geoRefresh = {null};
        LinearLayout gc = card(a, th);
        gc.addView(Nv120.tv(a, t("di148_size"), 15f, th.fg, true));
        final Object[] sw1 = geoSlider(a, gc, th, t("di148_w"), Nv148DiGeo.W_MIN, Nv148DiGeo.W_MAX, Nv148DiGeo.K_W, geoRefresh);
        final Object[] sw2 = geoSlider(a, gc, th, t("di148_h"), Nv148DiGeo.H_MIN, Nv148DiGeo.H_MAX, Nv148DiGeo.K_H, geoRefresh);
        // ---- corner radius (same pref di145_rad / listener as before; now inside the size group)
        final TextView rl = Nv120.tv(a, Nv105T.f("di145_rad", radPct()), 14.5f, th.fg, false);
        gc.addView(rl, lp(a, 10));
        SeekBar rs = new SeekBar(a);
        rs.setMax(100); rs.setProgress(radPct());
        tint(rs, th.acc);
        gc.addView(rs, new LinearLayout.LayoutParams(-1, -2));
        gc.addView(Nv120.tv(a, t("di155_size_d"), 12.5f, th.fg2, false), lp(a, 8));
        // 1.23 C20: reset = the new defaults 225 x 45 dp (sliders stay adjustable)
        TextView rst = Nv120.tv(a, Nv153Di.t("di153_reset"), 14f, th.acc, true);   // 1.23 r2 task 20: also preset + position
        rst.setGravity(Gravity.CENTER);
        rst.setPadding(dp(a, 12), dp(a, 10), dp(a, 12), dp(a, 10));
        rst.setBackground(Nv120.box(th.card2, dp(a, 18), th.line, 1));
        gc.addView(rst, lp(a, 12));
        rst.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Nv153Di.resetDefaults();   // 225 x 45 dp + Dinamis + Menempel di atas (+ floating drag position forgotten)
            geoSet(sw1, t("di148_w"), Nv148DiGeo.W_DEF, Nv148DiGeo.W_MIN);
            geoSet(sw2, t("di148_h"), Nv148DiGeo.H_DEF, Nv148DiGeo.H_MIN);
            showRun = false;
            Runnable pr = pageRefresh == null ? null : pageRefresh.get();
            if (pr != null) pr.run(); else if (geoRefresh[0] != null) geoRefresh[0].run();
            Nv137Di.restyle(false);
            Nv137Di.regeom();
            try { NvUtil.toast(Nv153Di.t("di153_reset_ok")); } catch (Throwable ignored) {}
        } });
        col.addView(gc, lp(a, 14));
        LinearLayout posc = card(a, th);
        posc.addView(Nv120.tv(a, t("di148_pos"), 15f, th.fg, true));
        final LinearLayout posChips = new LinearLayout(a);
        posChips.setOrientation(LinearLayout.VERTICAL);
        posc.addView(posChips, lp(a, 6));
        TextView posD = Nv120.tv(a, Nv153Di.t("di153_pos_d"), 12.5f, th.fg2, false);   // 1.23 r2 (drag + top panel; was di152_pos_d)
        posc.addView(posD, lp(a, 6));
        col.addView(posc, lp(a, 10));
        // r22 tasks 3/5: merged anim/content + Ikuti lanskap (own section, no duplicated rows)
        try { col.addView(Nv175Di.rows(a, th, new Runnable() { public void run() { if (geoRefresh[0] != null) geoRefresh[0].run(); } }), lp(a, 10)); }
        catch (Throwable t175) { Log.w(TAG, "175 di rows", t175); }

        // ---- positions (existing 1.00 sliders, same keys; 1.11: only active while "Mengambang")
        final LinearLayout sliders = card(a, th);
        Nv137Di.slider(a, sliders, th, t("di137_vpos"), 0, 40, sp().getInt(Nv137Di.K_Y, 0), Nv137Di.K_Y, 0, pv, prl);
        Nv137Di.slider(a, sliders, th, t("di137_hpos"), 0, 80, sp().getInt(Nv137Di.K_X, 0) + 40, Nv137Di.K_X, -40, pv, prl);
        TextView live = Nv120.tv(a, t("di137_live"), 12.5f, th.fg2, false);
        sliders.addView(live, lp(a, 6));
        col.addView(sliders, lp(a, 10));

        LinearLayout colc = card(a, th);
        colc.addView(Nv120.tv(a, t("di148_col"), 15f, th.fg, true));
        final LinearLayout colChips = new LinearLayout(a);
        colc.addView(colChips, lp(a, 6));
        colc.addView(Nv120.tv(a, t("di148_col_d"), 12.5f, th.fg2, false), lp(a, 6));
        col.addView(colc, lp(a, 10));
        geoRefresh[0] = new Runnable() { public void run() {
            try {
                boolean on = sp().getBoolean(Nv137Di.K_ON, false) && Nv137Di.canDraw();
                int pos = Nv148DiGeo.pos(sp().getInt(Nv148DiGeo.K_POS, 0));
                boolean free = on && Nv148DiGeo.freeMove(pos);
                sliders.setAlpha(free ? 1f : 0.45f);
                for (int i = 0; i < sliders.getChildCount(); i++) Nv137Di.setEnabledDeep(sliders.getChildAt(i), free);
                chips148(a, th, posChips, new String[]{t("di148_float"), t("di148_top"), t("di152_side"), Nv175Di.t("di175_merged")}, pos, Nv148DiGeo.K_POS, this);   // 1.23 C19; r22 4th: Menyatu di tepi
                chips148(a, th, colChips, new String[]{t("di148_col5"), t("di148_coltap")}, Nv148DiGeo.col(sp().getInt(Nv148DiGeo.K_COL, 0)), Nv148DiGeo.K_COL, this);
                previewGeo(a, pv, cv, prl, W);
                Nv137Di.movePreview(a, pv, prl);
            } catch (Throwable t) { Log.w(TAG, "148 geo refresh", t); }
        } };

        try { col.addView(Nv153DiCard.rows(a, th, null), lp(a, 18)); } catch (Throwable t) { Log.w(TAG, "153 dic rows", t); }   // 1.23 r2 dic
        TextView how = Nv120.tv(a, guest() ? t("di145_how_g") : t("di145_how"), 12.5f, th.fg2, false);
        how.setLineSpacing(0f, 1.15f);
        col.addView(how, lp(a, 12));

        // ---- behaviour
        final boolean[] busy = {false};
        final Runnable refresh = new Runnable() { public void run() {
            busy[0] = true;
            try {
                boolean lk = Nv158Set.locked();   // r7-set #8
                boolean on = !lk && sp().getBoolean(Nv137Di.K_ON, false) && Nv137Di.canDraw();
                sw.setChecked(on);
                sw.setEnabled(!lk);
                sw.setAlpha(lk ? 0.45f : 1f);
                ssum.setText(lk ? Nv158Set.lockedNote() : Nv137Di.summary());
                String dg = on ? Nv153Di.lastText() : null;
                diag.setText(dg == null ? "" : dg); diag.setVisibility(dg == null ? View.GONE : View.VISIBLE);
                sliders.setAlpha(on ? 1f : 0.45f);
                for (int i = 0; i < sliders.getChildCount(); i++) Nv137Di.setEnabledDeep(sliders.getChildAt(i), on);
                int theme = theme();
                String pr = preset();
                String nm = Nv145DiPure.RUNTUTAN.equals(pr) && Nv145DiPure.isRuntutan(theme) ? presetName(pr) + " \u00B7 " + subName(a, theme - 10) : presetName(Nv145DiPure.isRuntutan(theme) ? pr : (Nv145DiPure.RUNTUTAN.equals(pr) ? Nv145DiPure.YINYANG : pr));
                pName.setText(nm);
                sub.setText(Nv105T.f("di145_presetof", nm));
                String[] dm = demo(a, theme);
                for (Nv137DiView v : new Nv137DiView[]{pv}) {   // 1.23 r2: cv (Kartu diperluas) deleted
                    v.setTheme(theme, radPct());
                    v.lastId = null;
                    v.update("~demo" + theme, dm[0], dm[1], null, true, 42000, 200000);
                    v.setLyrics(dm[2], dm[3]);
                }
                buildChips(a, th, chips, subBox, this);
                if (geoRefresh[0] != null) geoRefresh[0].run();   // 1.11 vc48 (also re-applies the "Mengambang"-only slider state)
            } catch (Throwable t) { Log.w(TAG, "145 di refresh", t); }
            busy[0] = false;
        } };
        pageRefresh = new WeakReference<Runnable>(refresh);
        Nv137Di.curRefresh = new WeakReference<Runnable>(refresh);
        refresh.run();
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(android.widget.CompoundButton b, boolean v) {
                if (busy[0]) return;
                if (Nv158Set.locked()) { refresh.run(); Nv158Set.toastLocked(); return; }   // r7-set #8
                if (v && !Nv137Di.canDraw()) { refresh.run(); Nv137Di.askPermission(a); return; }
                sp().edit().putBoolean(Nv137Di.K_ON, v).putBoolean(Nv137Di.K_WANT, false).apply();
                if (!v) Nv137Di.removeWin(); else Nv137Di.demo();
                refresh.run();
                Nv144Fx.diBump();   // 1.07 vc44
                Nv137Di.kick(0);
            }
        });
        sr.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (Nv158Set.locked()) Nv158Set.toastLocked(); else sw.toggle(); } });   // r7-set #8
        rs.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) {
                rl.setText(Nv105T.f("di145_rad", v));
                if (!user) return;
                sp().edit().putInt(K_RAD, v).apply();
                pv.setTheme(pv.theme, v);   // 1.23 r4: cv (deleted in r2, always null) no longer touched -> no NullPointerException
                Nv137Di.restyle(false);
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) { Nv137Di.restyle(true); }
        });

        d.setContentView(sv);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(th.bg));
            w.setLayout(-1, -1);
            try {
                w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
                w.setStatusBarColor(Color.TRANSPARENT);
                w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | (th.dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR));
            } catch (Throwable ignored) {}
        }
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface di) { pageRefresh = null; Nv137Di.curRefresh = null; Nv144Fx.diBump(); }
        });
        d.show();
        return null;
    }

    // ================================================================== 1.11 vc48 task 6 helpers
    /** Size slider (dp); 1.23: shows the stored value or the default (225 / 45 dp, no more "Otomatis").
     *  Returns {label TextView, SeekBar} for the reset button. */
    static Object[] geoSlider(final Activity a, LinearLayout parent, Nv120.Th th, final String label, final int min, final int max, final String key,
                              final Runnable[] after) {
        int stored = sp().getInt(key, 0);
        int val = Nv148DiGeo.K_W.equals(key) ? Nv148DiGeo.width(stored) : Nv148DiGeo.height(stored, 0);
        final TextView lv = Nv120.tv(a, geoText(label, val), 14.5f, th.fg, false);
        parent.addView(lv, lp(a, 10));
        SeekBar sb = new SeekBar(a);
        sb.setMax(max - min);
        sb.setProgress(Nv148DiGeo.clamp(val, min, max) - min);
        tint(sb, th.acc);
        parent.addView(sb, new LinearLayout.LayoutParams(-1, -2));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (!user) return;
                int dpv = v + min;
                lv.setText(geoText(label, dpv));
                sp().edit().putInt(key, dpv).apply();
                if (after[0] != null) after[0].run();
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) { Nv137Di.regeom(); }
        });
        return new Object[]{lv, sb};
    }

    static void geoSet(Object[] w, String label, int dpv, int min) {
        try { ((TextView) w[0]).setText(geoText(label, dpv)); ((SeekBar) w[1]).setProgress(dpv - min); } catch (Throwable ignored) {}
    }

    static String geoText(String label, int dpv) { return label + ": " + dpv + " dp"; }

    /** One-choice chips; tap saves key = index, rebuilds the live island, refreshes. */
    static void chips148(final Activity a, Nv120.Th th, LinearLayout box, String[] names, int sel, final String key, final Runnable refresh) {
        box.removeAllViews();
        LinearLayout row = null;
        for (int i = 0; i < names.length; i++) {
            if (row == null || (names.length > 2 && i == 2)) {
                row = new LinearLayout(a);
                box.addView(row, lp(a, i == 0 ? 0 : 6));
            }
            TextView c = Nv120.tv(a, names[i], 14f, i == sel ? th.onAcc : th.fg, i == sel);
            c.setGravity(Gravity.CENTER);
            c.setPadding(dp(a, 10), dp(a, 9), dp(a, 10), dp(a, 9));
            c.setBackground(Nv120.box(i == sel ? th.acc : th.card2, dp(a, 18), i == sel ? 0 : th.line, i == sel ? 0 : 1));
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1f);
            if (row.getChildCount() > 0) cl.leftMargin = dp(a, 8);
            row.addView(c, cl);
            final int idx = i;
            c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                sp().edit().putInt(key, idx).apply();
                Nv137Di.regeom();
                refresh.run();
            } });
        }
    }

    /** Applies width / height / stuck position to the two page previews. */
    static void previewGeo(Context a, Nv137DiView pv, Nv137DiView cv, FrameLayout.LayoutParams prl, int W) {   // cv may be null (1.23 r2)
        int hs = sp().getInt(Nv148DiGeo.K_H, 0), ws = sp().getInt(Nv148DiGeo.K_W, 0);
        int h = dp(a, Nv148DiGeo.height(hs, 0));
        int w = Nv148DiGeo.width(ws);
        int pos = Nv148DiGeo.pos(sp().getInt(Nv148DiGeo.K_POS, 0));
        pv.pillW = w > 0 ? dp(a, w) : 0;
        pv.geometry(h, dp(a, 22), W - dp(a, 24), pv.acc);
        if (cv != null) cv.geometry(h, dp(a, 22), W - dp(a, 24), cv.acc, dp(a, 14));
        boolean side = pos == Nv148DiGeo.POS_SIDE, right = Nv152Di.right();   // 1.23 C19: side card docked to the stage edge
        pv.setSide(side, right, ws, hs);
        boolean top = pos == Nv148DiGeo.POS_TOP;   // 1.23 r2 task 6: the top panel hangs from the stage's top edge
        pv.setTop(top, W, dp(a, 30), W / 2, dp(a, 29));
        boolean merged = pos == Nv148DiGeo.POS_MERGED;   // r22 task 2: fused to the stage's top edge
        pv.setMerged(merged, W);
        if (merged) { pv.merged.playing = true; pv.merged.measureWant(); pv.merged.invalidate(); }   // demo lyric line via setLyrics in refresh()
        prl.gravity = Gravity.TOP | (side ? (right ? Gravity.RIGHT : Gravity.LEFT) : Gravity.CENTER_HORIZONTAL);
        prl.topMargin = (top || merged) ? -dp(a, 14) : side ? dp(a, 10) : 0;
        pv.setLayoutParams(prl);
        View scr = (View) pv.getParent();
        if (scr != null) scr.setMinimumHeight(Math.max(dp(a, 92), side ? pv.sideH + dp(a, 40) : top ? (pv.topC != null ? pv.topC.h : h) + dp(a, 30) : merged ? Nv175DiPure.mergedH(a.getResources().getDisplayMetrics().density, Nv175Di.content()) + dp(a, 44) : h + dp(a, 56)));
    }

    static void tint(SeekBar sb, int acc) {
        try {
            sb.setProgressTintList(android.content.res.ColorStateList.valueOf(acc));
            sb.setThumbTintList(android.content.res.ColorStateList.valueOf(acc));
        } catch (Throwable ignored) {}
    }

    static LinearLayout.LayoutParams lp(Context a, int topDp) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2);
        l.topMargin = dp(a, topDp);
        return l;
    }

    static LinearLayout card(Context a, Nv120.Th th) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(a, 18), dp(a, 14), dp(a, 18), dp(a, 14));
        c.setBackground(Nv120.box(th.card, dp(a, 24), 0, 0));
        return c;
    }

    static TextView label(Context a, Nv120.Th th, String s) {
        TextView v = Nv120.tv(a, s, 16f, th.fg2, true);
        v.setPadding(dp(a, 6), 0, 0, 0);
        return v;
    }

    /** Dark "stage" behind the previews (like the mockup panels). */
    static GradientDrawable stage(Context a) {
        GradientDrawable g = new Nv225Gd(GradientDrawable.Orientation.TL_BR, new int[]{0xFF1E2133, 0xFF2B2F45, 0xFF15182A});
        g.setCornerRadius(dp(a, 26));
        g.setStroke(Math.max(1, dp(a, 1)), 0x33FFFFFF);
        return g;
    }

    // ---------------------------------------------------------------- chips
    static void buildChips(final Activity a, final Nv120.Th th, LinearLayout chips, LinearLayout subBox, final Runnable refresh) {
        chips.removeAllViews();
        subBox.removeAllViews();
        final String cur = preset();
        final boolean g = guest(), w = wh();
        final int hi = hiStored();
        final int theme = theme();
        for (final String pr : Nv145DiPure.PRESETS) {
            int look = Nv145DiPure.RUNTUTAN.equals(pr) ? (Nv145DiPure.isRuntutan(theme) ? theme : 10 + Math.max(3, Nv145DiPure.bestSub(hi, w, g)))
                    : Nv145DiPure.resolve(pr, 0, 0, false, true);
            boolean sel = Nv145DiPure.RUNTUTAN.equals(pr) ? Nv145DiPure.isRuntutan(theme)
                    : (pr.equals(cur) || (Nv145DiPure.YINYANG.equals(pr) && Nv145DiPure.RUNTUTAN.equals(cur) && !Nv145DiPure.isRuntutan(theme)));
            boolean locked = Nv145DiPure.RUNTUTAN.equals(pr) && !Nv145DiPure.anySub(hi, w, g);
            Chip c = new Chip(a, th, presetName(pr), null, look, sel, locked);
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-2, dp(a, 46));
            l.rightMargin = dp(a, 10);
            chips.addView(c, l);
            c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (Nv145DiPure.RUNTUTAN.equals(pr)) {
                    showRun = true;   // sub-chips (with locks) are always shown; the preset only changes when something is unlocked
                    if (guest()) NvUtil.toast(t("di145_lock_guest"));
                    else if (!Nv145DiPure.anySub(hiStored(), wh(), false)) NvUtil.toast(Nv105T.f("di145_none", subName(a, 3)));
                    else sp().edit().putString(K_PRESET, pr).apply();
                } else { showRun = false; sp().edit().putString(K_PRESET, pr).apply(); }
                applied(a, refresh);
            } });
        }
        if (!Nv145DiPure.RUNTUTAN.equals(cur) && !showRun) return;
        // Runtutan sub-themes (Tingkat 3, 4, 5, 7; 257: 6 Kristal Es / 8 White Holes deleted)
        LinearLayout grid = new LinearLayout(a);
        grid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = null;
        int eff = Nv145DiPure.isRuntutan(theme) ? theme - 10 : 0;
        for (int k = 0; k < Nv145DiPure.SUBS.length; k++) { int s = Nv145DiPure.SUBS[k];
            if (k % 2 == 0) { row = new LinearLayout(a); grid.addView(row, lp(a, k == 0 ? 10 : 8)); }
            final int fs = s;
            final boolean open = Nv145DiPure.subUnlocked(s, hi, w, g);
            String l1 = Nv105T.f("di145_lvl", s);
            String l2 = flameName(a, s);
            Chip c = new Chip(a, th, l1, l2, 10 + s, s == eff, !open);
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, dp(a, 54), 1f);
            if (k % 2 == 1) l.leftMargin = dp(a, 10);
            row.addView(c, l);
            c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (guest()) { NvUtil.toast(t("di145_lock_guest")); return; }
                if (!Nv145DiPure.subUnlocked(fs, hiStored(), wh(), false)) {
                    NvUtil.toast(Nv105T.f("di145_lock_days", subName(a, fs), Nv145DiPure.daysFor(fs)));
                    return;
                }
                sp().edit().putString(K_PRESET, Nv145DiPure.RUNTUTAN).putInt(K_SUB, fs).apply();
                applied(a, refresh);
            } });
        }
        subBox.addView(grid);
        TextView note = Nv120.tv(a, g ? t("di145_lock_guest") : t("di145_stay"), 12.5f, th.fg2, false);
        subBox.addView(note, lp(a, 8));
    }

    static void applied(Activity a, Runnable refresh) {
        try { refresh.run(); } catch (Throwable ignored) {}
        Nv137Di.restyle(true);
        Nv144Fx.diBump();
    }

    /** Preset / sub-theme chip: selected = mini island in that look; unlocked = soft tint; locked = grey + lock. */
    static final class Chip extends TextView {
        final Nv145DiCanvas g = new Nv145DiCanvas();
        final int look; final boolean sel, locked; final Nv120.Th th;
        final long t0 = android.os.SystemClock.uptimeMillis();
        Chip(Context c, Nv120.Th th, String l1, String l2, int look, boolean sel, boolean locked) {
            super(c);
            this.th = th; this.look = look; this.sel = sel; this.locked = locked;
            setText(l2 == null ? l1 : l1 + "\n" + l2);
            setGravity(Gravity.CENTER_VERTICAL);
            setTextSize(l2 == null ? 14.5f : 13f);
            setLineSpacing(0f, 1.0f);
            setTypeface(Typeface.create("sans-serif-medium", sel ? Typeface.BOLD : Typeface.NORMAL));
            int d = dp(c, 1);
            setPadding(18 * d, 0, 34 * d, 0);
            setMinWidth(dp(c, 104));
            setTextColor(sel ? 0xFFFFFFFF : locked ? (th.fg2 & 0x00FFFFFF) | 0x99000000 : th.fg);
            if (sel) setShadowLayer(4f, 0f, 1f, 0x99000000);
        }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), r = h / 2f, d = getResources().getDisplayMetrics().density;
            float t = (android.os.SystemClock.uptimeMillis() - t0) / 1000f + 3f;
            Nv145DiCanvas gg = g.on(cv);
            try {
                if (sel) {
                    Nv145DiArt.body(gg, w, h, r, look, t, false, 1f, d);
                } else {
                    Nv145DiArt.Pal p = Nv145DiArt.pal(look);
                    int base = locked ? th.card2 : Nv145DiArt.mix(th.card2, p.a0, th.dark ? 0.28f : 0.18f);
                    gg.color(base); gg.fill(); gg.rrect(0, 0, w, h, r);
                    gg.color(locked ? (th.line | 0xFF000000) : Nv145DiArt.a(p.e0, 0.55f)); gg.stroke(1f * d); gg.rrect(d * 0.5f, d * 0.5f, w - d * 0.5f, h - d * 0.5f, r);
                }
            } catch (Throwable ignored) {}
            super.onDraw(cv);
            try {
                float br = Math.min(11f * d, h * 0.3f), bx = w - 18f * d, by = h / 2f;
                if (locked) {
                    gg.color(sel ? 0x55FFFFFF : 0x22000000); gg.fill(); gg.circle(bx, by, br);
                    Nv145DiArt.lock(gg, bx, by - br * 0.05f, br * 1.1f, sel ? 0xFFFFFFFF : th.fg2 | 0xFF000000, d);
                } else Nv145DiArt.orb(gg, bx, by, br, look, t, d);
            } catch (Throwable ignored) {}
            if (isShown() && (sel || !locked)) postInvalidateDelayed(Nv157Mode.frameDelay(sel ? 40 : 120));   // r19-perf: Efisien half rate
        }
    }

    /** "<" back arrow drawn in code. */
    static final class BackIcon extends View {
        final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        BackIcon(Context c, int col) {
            super(c);
            p.setColor(col); p.setStyle(android.graphics.Paint.Style.STROKE); p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            p.setStrokeJoin(android.graphics.Paint.Join.ROUND);
            p.setStrokeWidth(2.4f * c.getResources().getDisplayMetrics().density);
            setClickable(true);
            try {
                android.util.TypedValue tv = new android.util.TypedValue();
                c.getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tv, true);
                if (tv.resourceId != 0) setBackgroundResource(tv.resourceId);
            } catch (Throwable ignored) {}
        }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), s = Math.min(w, h) * 0.22f;
            android.graphics.Path q = new android.graphics.Path();
            q.moveTo(w / 2f + s * 0.5f, h / 2f - s); q.lineTo(w / 2f - s * 0.5f, h / 2f); q.lineTo(w / 2f + s * 0.5f, h / 2f + s);
            c.drawPath(q, p);
        }
    }
}
