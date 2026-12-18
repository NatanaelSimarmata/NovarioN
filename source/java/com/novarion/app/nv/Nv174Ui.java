package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.provider.Settings;
import android.util.Log;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.ParcelableSnapshotMutableFloatState;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.graphics.painter.Painter;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.util.ArrayList;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function2;

/**
 * NovarioN 1.23 r21 (Nova: "Upgrade UI/UX NovarioN" + "Tambahin fitur-fitur setingan UI/UX
 * juga di pengaturan"): Pengaturan > Tampilan > "Tampilan & antarmuka", one row in the
 * Tampilan theme group (never twice), opening an own page (Nv120Pl.page / NavHost route).
 *
 * Every setting is real and persisted (SharedPreferences via NvCtx.prefs), defaults =
 * pre-r21 look:
 *  - Kepadatan Rapat/Nyaman/Lega: factor on Nv157Set.density() (Compose LocalDensity via
 *    DataStore density_scale_factor, live) + Nv120.dp for own-code views.
 *  - Sudut kartu Tajam/Lembut/Bulat: Nv120.box radius scale (own cards/sheets/dialogs).
 *  - Animasi Penuh/Dikurangi/Mati: DataStore iosMotion + own sheet window animations.
 *  - Efek kaca Penuh/Lembut/Mati: DataStore glassBlur/glassLens (Efisien still forces off).
 *  - Getaran sentuh: light haptic on own-code taps (hub, menus, sheets, this page).
 *  - Teks lebih jelas: stronger secondary text + dividers in Nv120.th (own surfaces).
 *  - Target sentuh besar: own settings/menu rows 56 -> 64dp minimum height.
 * Locked Nova rules are NOT duplicated here: bottom-nav labels stay shown (slimNavBar off, 269),
 * grid cell stays Kecil, Ukuran tampilan/Mode stay their own rows.
 * The page also explains camera/microphone/overlay permissions (optional, asked on use).
 */
public final class Nv174Ui {
    private Nv174Ui() {}

    static final String TAG = "Nv174Ui";
    static final String K_DENSITY = "nv174_density";
    static final String K_RADIUS = "nv174_radius";
    static final String K_MOTION = "nv174_motion";
    static final String K_GLASS = "nv174_glass";
    static final String K_HAPTIC = "nv174_haptic";
    static final String K_CONTRAST = "nv174_contrast";
    static final String K_BIG = "nv174_big_touch";
    static final String K_GLOW = "nv213_glow";       // 213 Cahaya tombol pemutar
    static final String K_FX3D = "nv213_fx3d";       // 213 Efek 3D
    static final String K_FXV = "nv213_fxvinyl";     // 213 Efek piringan
    static final String K_GLASSAMT = "nv219_glass_amt";   // 219 Jumlah kaca

    static {
        Nv105T.p("ui174_title", "Display & interface", "Tampilan & antarmuka", "Affichage et interface", "Megjelenés és felület", "表示とインターフェース", "顯示與介面");
        Nv105T.p("ui174_sub", "Density, corners, animation, glass and touch", "Kepadatan, sudut, animasi, kaca dan sentuhan", "Densité, coins, animation, verre et toucher", "Sűrűség, sarkok, animáció, üveg és érintés", "密度・角・ アニメーション・ガラス・タッチ", "密度、圓角、動畫、玻璃與觸控");
        Nv105T.p("ui174_density", "Display density", "Kepadatan tampilan", "Densité d'affichage", "Megjelenítési sűrűség", "表示密度", "顯示密度");
        Nv105T.p("ui174_density_d", "How much fits on screen, on top of Display size", "Seberapa banyak muat di layar, di atas Ukuran tampilan", "Quantité affichée à l'écran, en plus de la taille d'affichage", "Mennyi fér a képernyőre, a megjelenítési méreten felül", "表示サイズに加えて、画面に収まる量", "在顯示大小之外，畫面能容納多少");
        Nv105T.p("ui174_rapat", "Compact", "Rapat", "Compact", "Tömör", "コンパクト", "緊湊");
        Nv105T.p("ui174_nyaman", "Comfortable", "Nyaman", "Confortable", "Kényelmes", "標準", "舒適");
        Nv105T.p("ui174_lega", "Roomy", "Lega", "Aéré", "Tágas", "ゆったり", "寬鬆");
        Nv105T.p("ui174_radius", "Card corners", "Sudut kartu", "Coins des cartes", "Kártyasarkok", "カードの角", "卡片圓角");
        Nv105T.p("ui174_radius_d", "Roundness of cards, sheets and dialogs", "Kebulatan kartu, sheet dan dialog", "Arrondi des cartes, feuilles et dialogues", "A kártyák, lapok és párbeszédek kerekítése", "カード・シート・ダイアログの丸み", "卡片、工作表與對話框的圓潤程度");
        Nv105T.p("ui174_tajam", "Sharp", "Tajam", "Net", "Éles", "シャープ", "銳利");
        Nv105T.p("ui174_lembut", "Soft", "Lembut", "Doux", "Lágy", "ソフト", "柔和");
        Nv105T.p("ui174_bulat", "Round", "Bulat", "Rond", "Kerek", "ラウンド", "圓潤");
        Nv105T.p("ui174_motion", "Interface animation", "Animasi antarmuka", "Animation de l'interface", "Felületanimáció", "インターフェースアニメーション", "介面動畫");
        Nv105T.p("ui174_motion_d", "Reduced/off calms movement; Efficient mode also reduces it", "Dikurangi/mati membuat gerakan lebih tenang; Mode Efisien juga menguranginya", "Réduite/désactivée calme les mouvements ; le mode Économe la réduit aussi", "A csökkentett/kikapcsolt nyugodtabb; a Takarékos mód is csökkenti", "控えめ/オフで動きが穏やかに。省電力モードでも控えめになります", "減少/關閉讓動態更平靜；省電模式也會減少");
        Nv105T.p("ui174_penuh", "Full", "Penuh", "Complète", "Teljes", "フル", "完整");
        Nv105T.p("ui174_kurang", "Reduced", "Dikurangi", "Réduite", "Csökkentett", "控えめ", "減少");
        Nv105T.p("ui174_mati", "Off", "Mati", "Désactivée", "Kikapcsolva", "オフ", "關閉");
        Nv105T.p("ui174_glass", "Glass effect", "Efek kaca", "Effet verre", "Üveghatás", "ガラス効果", "玻璃效果");
        Nv105T.p("ui174_glass_d", "Blur behind glass bars and cards; Efficient mode forces it off", "Blur di belakang bilah dan kartu kaca; Mode Efisien memaksanya mati", "Flou derrière les barres et cartes en verre ; le mode Économe le désactive", "Elmosás az üvegsávok és kártyák mögött; Takarékos módban kikapcsol", "ガラスバーやカード背後のぼかし。省電力モードではオフ固定", "玻璃列與卡片背後的模糊；省電模式強制關閉");
        Nv105T.p("ui174_haptic", "Touch vibration", "Getaran sentuh", "Vibration tactile", "Érintési rezgés", "タッチ振動", "觸控震動");
        Nv105T.p("ui174_haptic_d", "A light tick when you tap menus and settings", "Getaran ringan saat mengetuk menu dan pengaturan", "Légère vibration au toucher des menus et réglages", "Enyhe rezgés menük és beállítások koppintásakor", "メニューや設定をタップしたときの軽い振動", "點按選單與設定時的輕微震動");
        Nv105T.p("ui174_contrast", "Clearer text", "Teks lebih jelas", "Texte plus clair", "Tisztább szöveg", "文字をはっきり", "更清晰的文字");
        Nv105T.p("ui174_contrast_d", "Stronger secondary text and dividers", "Teks pendukung dan garis pemisah lebih tegas", "Texte secondaire et séparateurs plus marqués", "Erősebb másodlagos szöveg és elválasztók", "補助テキストと区切り線を濃く", "加強次要文字與分隔線");
        Nv105T.p("ui174_big", "Bigger touch targets", "Target sentuh besar", "Cibles tactiles plus grandes", "Nagyobb érintési célok", "タッチ領域を大きく", "更大的觸控目標");
        Nv105T.p("ui174_big_d", "Taller rows in NovarioN menus and settings", "Baris lebih tinggi di menu dan pengaturan NovarioN", "Lignes plus hautes dans les menus et réglages NovarioN", "Magasabb sorok a NovarioN menükben és beállításokban", "NovarioN のメニューと設定の行を高く", "NovarioN 選單與設定中的列更高");
        Nv105T.p("ui213_glow", "Player button glow", "Cahaya tombol pemutar", "Lueur des boutons", "Lejátszógomb-fény", "再生ボタンの光", "播放按鈕光暈");
        Nv105T.p("ui213_glow_d", "Glow on play buttons, progress and volume bars", "Cahaya di tombol putar, bar durasi dan volume", "Lueur sur les boutons, la progression et le volume", "Fény a gombokon és sávokon", "再生ボタンとバーの光", "播放按鈕與進度/音量條的光暈");
        Nv105T.p("ui213_normal", "Normal", "Normal", "Normal", "Normál", "通常", "一般");
        Nv105T.p("ui213_3d", "3D effect", "Efek 3D", "Effet 3D", "3D hatás", "3Dエフェクト", "3D 效果");
        Nv105T.p("ui213_3d_d", "3D: drag the Kartu card, water follows. Normal: still card. Off: no Kartu layer", "3D: kartu bisa diseret, air mengikuti. Normal: kartu diam. Nonaktif: tanpa layer Kartu", "3D : carte interactive. Normal : carte fixe. Off : pas de couche Kartu", "3D: interaktív kártya. Normál: álló. Ki: nincs Kartu", "3D：カードを操作、水が追従。通常：静止。オフ：Kartuなし", "3D：可拖動卡片、水面跟隨。一般：靜止。關閉：無 Kartu 層");
        Nv105T.p("ui213_3d_opt", "3D", "3D", "3D", "3D", "3D", "3D");
        Nv105T.p("ui213_vinyl", "Vinyl effect", "Efek piringan", "Effet vinyle", "Bakelit hatás", "レコードエフェクト", "唱片效果");
        Nv105T.p("ui213_vinyl_d", "Full: spinning record with light. Normal: calmer. Off: no Piringan layer", "Penuh: piringan berputar bercahaya. Normal: lebih tenang. Nonaktif: tanpa layer Piringan", "Plein : vinyle tournant. Normal : plus calme. Off : pas de couche Piringan", "Teljes: forgó bakelit. Normál: nyugodtabb. Ki: nincs Piringan", "フル：回転と光。通常：穏やか。オフ：Piringanなし", "完整：唱片旋轉與光。一般：較平靜。關閉：無 Piringan 層");
        Nv105T.p("ui213_nonaktif", "Off", "Nonaktif", "Désactivé", "Ki", "オフ", "關閉");
        Nv105T.p("ui219_glass_amt", "Glass amount", "Jumlah kaca", "Quantité de verre", "Üvegmennyiség", "ガラスの量", "玻璃量");
        Nv105T.p("ui219_glass_amt_d", "High: more glass surfaces. Normal: exactly as now. Low: no glass at all, solid surfaces", "Tinggi: permukaan kaca lebih banyak. Normal: persis seperti sekarang. Rendah: tidak ada kaca sama sekali, permukaan solid", "Élevée : plus de verre. Normal : comme maintenant. Faible : aucun verre", "Magas: több üveg. Normál: mint most. Alacsony: nincs üveg", "高：ガラス面が多い。通常：今のまま。低：ガラスなし", "高：玻璃面更多。一般：與現在相同。低：完全沒有玻璃");
        Nv105T.p("ui219_tinggi", "High", "Tinggi", "Élevée", "Magas", "高", "高");
        Nv105T.p("ui219_rendah", "Low", "Rendah", "Faible", "Alacsony", "低", "低");
        Nv105T.p("ui213_layer_off", "This layer is off in Tampilan & antarmuka settings", "Layer ini nonaktif di pengaturan Tampilan & antarmuka", "Couche désactivée dans les réglages", "Ez a réteg ki van kapcsolva", "このレイヤーはオフです", "此層已在設定中關閉");
        Nv105T.p("ui174_on", "On", "Aktif", "Activé", "Be", "オン", "開啟");
        Nv105T.p("ui174_perm", "Permissions & privacy", "Izin & privasi", "Autorisations et confidentialité", "Engedélyek és adatvédelem", "権限とプライバシー", "權限與隱私");
        Nv105T.p("ui174_perm_d", "NovarioN declares 19 permissions. The three below are optional: each is asked only when you open the feature that needs it, and the app keeps working if you refuse. You can change them any time in the phone Settings > Apps > NovarioN > Permissions.",
                "NovarioN menyatakan 19 izin. Tiga di bawah ini opsional: masing-masing hanya diminta saat kamu membuka fitur yang membutuhkannya, dan aplikasi tetap jalan kalau kamu menolak. Kamu bisa mengubahnya kapan saja di Pengaturan HP > Aplikasi > NovarioN > Izin.",
                "NovarioN déclare 19 autorisations. Les trois ci-dessous sont facultatives : chacune n'est demandée que lorsque tu ouvres la fonction qui en a besoin, et l'app continue de fonctionner si tu refuses. Tu peux les changer à tout moment dans Réglages du téléphone > Applications > NovarioN > Autorisations.",
                "A NovarioN 19 engedélyt deklarál. Az alábbi három opcionális: mindegyiket csak akkor kéri, amikor megnyitod a hozzá tartozó funkciót, és elutasításkor is működik az app. Bármikor módosíthatod a telefon Beállításaiban > Alkalmazások > NovarioN > Engedélyek.",
                "NovarioN は19の権限を宣言しています。以下の3つは任意です。必要な機能を開いたときだけ求められ、拒否してもアプリは動作します。端末の設定 > アプリ > NovarioN > 権限 でいつでも変更できます。",
                "NovarioN 宣告 19 項權限。以下三項為選用：只在你開啟需要它的功能時才會詢問，拒絕後應用程式仍可運作。你可隨時在手機設定 > 應用程式 > NovarioN > 權限 中變更。");
        Nv105T.p("ui174_cam", "Camera", "Kamera", "Appareil photo", "Kamera", "カメラ", "相機");
        Nv105T.p("ui174_cam_d", "Only for scanning a QR code (for example a shared list or sync code). No photo is taken or uploaded by scanning.",
                "Hanya untuk memindai kode QR (misalnya daftar yang dibagikan atau kode sinkron). Memindai tidak mengambil atau mengunggah foto.",
                "Uniquement pour scanner un code QR (par exemple une liste partagée ou un code de synchro). Le scan ne prend ni n'envoie de photo.",
                "Csak QR-kód beolvasására (például megosztott lista vagy szinkronkód). A beolvasás nem készít és nem tölt fel fotót.",
                "QRコードの読み取り専用です（共有リストや同期コードなど）。読み取りで写真が撮影・送信されることはありません。",
                "僅用於掃描 QR 碼（例如分享清單或同步碼）。掃描不會拍照或上傳照片。");
        Nv105T.p("ui174_mic", "Microphone", "Mikrofon", "Microphone", "Mikrofon", "マイク", "麥克風");
        Nv105T.p("ui174_mic_d", "Only for Penelusuran Lagu (recognising a song playing around you), humming/singing search and voice input to the AI. Listening starts only when you tap it and stops when you leave.",
                "Hanya untuk Penelusuran Lagu (mengenali lagu yang diputar di sekitarmu), pencarian dengan bersenandung/bernyanyi dan input suara ke AI. Mendengarkan hanya mulai saat kamu mengetuknya dan berhenti saat kamu keluar.",
                "Uniquement pour Penelusuran Lagu (reconnaître un titre joué autour de toi), la recherche en fredonnant/chantant et la saisie vocale pour l'IA. L'écoute ne démarre que lorsque tu appuies dessus et s'arrête quand tu quittes.",
                "Csak a Penelusuran Laguhoz (a körülötted szóló dal felismerése), dúdolós/éneklős kereséshez és az AI hangbeviteléhez. A hallgatás csak koppintásra indul, és kilépéskor leáll.",
                "Penelusuran Lagu（周囲で流れている曲の認識）、ハミング/歌唱検索、AIへの音声入力専用です。聞き取りはタップしたときだけ始まり、離れると止まります。",
                "僅用於 Penelusuran Lagu（辨識周遭播放的歌曲）、哼唱搜尋與 AI 語音輸入。只有點按時才開始聆聽，離開即停止。");
        Nv105T.p("ui174_ovl", "Display over other apps", "Tampil di atas aplikasi lain", "Afficher par-dessus les autres apps", "Megjelenítés más appok felett", "他のアプリの上に表示", "顯示在其他應用程式上方");
        Nv105T.p("ui174_ovl_d", "Only for Dynamic Island and the Penelusuran Lagu effect floating above other apps. Without it, both simply stay inside NovarioN.",
                "Hanya untuk Dynamic Island dan efek Penelusuran Lagu yang melayang di atas aplikasi lain. Tanpa izin ini, keduanya cukup tampil di dalam NovarioN.",
                "Uniquement pour Dynamic Island et l'effet Penelusuran Lagu flottant au-dessus des autres apps. Sans elle, les deux restent simplement dans NovarioN.",
                "Csak a Dynamic Islandhoz és a más appok felett lebegő Penelusuran Lagu effekthez. Nélküle mindkettő a NovarioN-on belül marad.",
                "Dynamic Island と、他のアプリの上に浮かぶ Penelusuran Lagu エフェクト専用です。許可がなければどちらも NovarioN 内に表示されます。",
                "僅用於 Dynamic Island 與漂浮在其他應用程式上方的 Penelusuran Lagu 效果。沒有此權限，兩者只會顯示在 NovarioN 內。");
        Nv105T.p("ui174_app_settings", "Open app settings", "Buka pengaturan aplikasi", "Ouvrir les réglages de l'app", "Alkalmazásbeállítások megnyitása", "アプリ設定を開く", "開啟應用程式設定");
        Nv105T.p("ui174_back", "Back", "Kembali", "Retour", "Vissza", "戻る", "返回");
    }

    static String t(String k) { return Nv105T.t(k); }

    // ------------------------------------------------------------------ store
    static SharedPreferences sp() { try { return NvCtx.prefs(); } catch (Throwable e) { return null; } }

    static int getInt(String k, int def) {
        try { SharedPreferences p = sp(); if (p != null) return Nv174UiPure.sanitize(p.getInt(k, def), def); } catch (Throwable ignored) {}
        return def;
    }
    static boolean getBool(String k, boolean def) {
        try { SharedPreferences p = sp(); if (p != null) return p.getBoolean(k, def); } catch (Throwable ignored) {}
        return def;
    }

    // r23 task 4 (Back delay): volatile TTL cache — Nv120.dp/box/th called these per view/frame
    // during sheet collapse, each a synchronized SharedPreferences read on the main thread.
    static volatile long cacheAt; static volatile int cDen=-1,cRad=-1,cMot=-1,cGla=-1,cHap=-1,cCon=-1,cBig=-1;
    static volatile int cGlow=0,cFx3d=0,cFxV=0,cGlassAmt=1;   // 213/219 Normal default
    static boolean fresh() { return cacheAt>0 && System.currentTimeMillis()-cacheAt<2000; }
    static void fill() {
        cDen=getInt(K_DENSITY,Nv174UiPure.DENSITY_DEFAULT); cRad=getInt(K_RADIUS,Nv174UiPure.RADIUS_DEFAULT);
        cMot=getInt(K_MOTION,Nv174UiPure.MOTION_DEFAULT); cGla=getInt(K_GLASS,Nv174UiPure.GLASS_DEFAULT);
        cHap=getBool(K_HAPTIC,Nv174UiPure.HAPTIC_DEFAULT)?1:0; cCon=getBool(K_CONTRAST,Nv174UiPure.CONTRAST_DEFAULT)?1:0;
        cBig=getBool(K_BIG,Nv174UiPure.BIG_TOUCH_DEFAULT)?1:0;
        cGlow=getInt(K_GLOW,0); cFx3d=getInt(K_FX3D,0); cFxV=getInt(K_FXV,0);   // 213 default Penuh/3D
        cGlassAmt=getInt(K_GLASSAMT,1);   // 219 Normal = saat ini
        cacheAt=System.currentTimeMillis();
    }
    public static int densityMode() { if(!fresh()) fill(); return cDen; }
    public static int radiusMode() { if(!fresh()) fill(); return cRad; }
    public static int motionMode() { if(!fresh()) fill(); return cMot; }
    public static int glassMode() { if(!fresh()) fill(); return cGla; }
    public static boolean hapticOn() { if(!fresh()) fill(); return cHap==1; }
    public static boolean contrastOn() { if(!fresh()) fill(); return cCon==1; }
    public static boolean bigTouch() { if(!fresh()) fill(); return cBig==1; }
    public static int minRowDp() { return Nv174UiPure.minRowDp(bigTouch()); }
    /** 213: 0 Penuh/3D, 1 Normal, 2 Nonaktif. */
    public static int glowMode() { if(!fresh()) fill(); return cGlow; }
    public static int fx3dMode() { if(!fresh()) fill(); return cFx3d; }
    public static int fxVinylMode() { if(!fresh()) fill(); return cFxV; }
    /** 219 Jumlah kaca: 0 Tinggi, 1 Normal (persis sekarang), 2 Rendah tanpa kaca. */
    public static int glassAmtMode() { if(!fresh()) fill(); return cGlassAmt; }
    public static String layerOffNote() { return t("ui213_layer_off"); }

    static final ParcelableSnapshotMutableFloatState VER = new ParcelableSnapshotMutableFloatState(0f);
    public static float ver() { try { return VER.getFloatValue(); } catch (Throwable e) { return 0f; } }

    static void changed() {
        cacheAt = 0;   // r23: invalidate TTL cache at once on any UI-setting change
        try { VER.setFloatValue(VER.getFloatValue() + 1f); } catch (Throwable ignored) {}
        // density / glass / motion live in DataStore: re-run the startup lock (writes only diffs)
        try { Nv157Set.relock(); } catch (Throwable ignored) {}
    }

    // 212 (Nova 15:45): Mode presets — Efisien rata kanan terkunci,
    // Netral rata tengah, Turbo rata kiri (keduanya bebas diubah sesudahnya)
    public static boolean uiLocked() { return Nv157Mode.efisien(); }

    /** Apply the Mode preset for Tampilan & antarmuka. Called on every mode
     *  change (Nv158Set.setMode) and at start while Efisien (lock holds). */
    public static void applyModePreset(int mode) {
        try {
            SharedPreferences p = sp(); if (p == null) return;
            SharedPreferences.Editor e = p.edit();
            if (mode == Nv157SetPure.EFISIEN) {
                e.putInt(K_DENSITY, 2).putInt(K_RADIUS, 2)
                 .putInt(K_MOTION, 2).putInt(K_GLASS, 2)
                 .putBoolean(K_HAPTIC, true).putBoolean(K_CONTRAST, true)
                 .putBoolean(K_BIG, false)
                 .putInt(K_GLOW, 2).putInt(K_FX3D, 2).putInt(K_FXV, 2)
                 .putInt(K_GLASSAMT, 2);   // 219 Efisien Rendah terkunci
            } else if (mode == Nv157SetPure.TURBO) {
                e.putInt(K_DENSITY, 0).putInt(K_RADIUS, 0)
                 .putInt(K_MOTION, 0).putInt(K_GLASS, 0)
                 .putInt(K_GLOW, 0).putInt(K_FX3D, 0).putInt(K_FXV, 0)
                 .putInt(K_GLASSAMT, 0);   // 219 Turbo Tinggi
            } else {
                e.putInt(K_DENSITY, 1).putInt(K_RADIUS, 1)
                 .putInt(K_MOTION, 1).putInt(K_GLASS, 1)
                 .putInt(K_GLOW, 1).putInt(K_FX3D, 1).putInt(K_FXV, 1)
                 .putInt(K_GLASSAMT, 1);   // 219 Netral Normal
            }
            e.apply();
            changed();
        } catch (Throwable t) { Log.w(TAG, "preset", t); }
    }

    static void putInt(String k, int v) {
        if (uiLocked()) { Nv158Set.toastLocked(); return; }   // 212
        try { SharedPreferences p = sp(); if (p != null) p.edit().putInt(k, Nv174UiPure.sanitize(v, 0)).apply(); } catch (Throwable e) { Log.w(TAG, "put " + k, e); }
        changed();
    }
    static void putBool(String k, boolean v) {
        if (uiLocked()) { Nv158Set.toastLocked(); return; }   // 212
        try { SharedPreferences p = sp(); if (p != null) p.edit().putBoolean(k, v).apply(); } catch (Throwable e) { Log.w(TAG, "put " + k, e); }
        changed();
    }

    /** Light tap feedback for own-code surfaces, only when the user keeps it on. */
    public static void haptic(View v) {
        if (v == null || !hapticOn()) return;
        try { v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); } catch (Throwable ignored) {}
    }

    static String densityName(int m) { return t(m == 0 ? "ui174_rapat" : m == 2 ? "ui174_lega" : "ui174_nyaman"); }
    static String radiusName(int m) { return t(m == 0 ? "ui174_tajam" : m == 2 ? "ui174_bulat" : "ui174_lembut"); }
    static String motionName(int m) { return t(m == 1 ? "ui174_kurang" : m == 2 ? "ui174_mati" : "ui174_penuh"); }
    static String glassName(int m) { return t(m == 1 ? "ui174_lembut" : m == 2 ? "ui174_mati" : "ui174_penuh"); }

    static String summary() {
        return densityName(densityMode()) + " · " + radiusName(radiusMode()) + " · " + motionName(motionMode());
    }

    // ------------------------------------------------------------------ settings row (Tampilan theme group)
    private static List<Object> rows;
    private static String lastLog;

    static Function2 text(final String key) {
        return new Function2() { public Object invoke(Object c, Object i) { com.novarion.app.nvc.NvC.text(t(key), (Composer) c); return Unit.INSTANCE; } };
    }

    /** Hook in Nv109.filter after Nv157Set.add: our row at the end of the Tampilan theme group, never twice. */
    public static void add(List<Object> out) {
        if (out == null || out.isEmpty()) return;
        try {
            if (Nv109.mode != Nv109.MODE_NORMAL && Nv109.mode != Nv109.MODE_TAMPILAN) return;
            Painter icon = null;
            for (Object o : out) {
                if (rows != null && rows.contains(o)) return;   // already here
                if (icon == null && o instanceof Material3SettingsItem && ((Material3SettingsItem) o).icon != null)
                    icon = ((Material3SettingsItem) o).icon;
            }
            if (!Nv157Set.isThemeGroup(out)) return;
            if (rows == null) {
                rows = new ArrayList<Object>();
                Function2 desc = new Function2() {
                    public Object invoke(Object c, Object i) {
                        ver();   // snapshot read: summary recomposes on change
                        com.novarion.app.nvc.NvC.text(summary() + " · " + t("ui174_sub"), (Composer) c);
                        return Unit.INSTANCE;
                    }
                };
                rows.add(new Material3SettingsItem(icon, text("ui174_title"), desc, (ComposableLambdaImpl) null,
                        false, false, true, new Function0() {
                    public Object invoke() {
                        try { open(Nv157Set.act()); } catch (Throwable e) { Log.w(TAG, "row click", e); }
                        return Unit.INSTANCE;
                    }
                }, 0));
            }
            out.addAll(rows);
            String msg = "ui174 row @" + (out.size() - rows.size()) + "/" + out.size();
            if (!msg.equals(lastLog)) { lastLog = msg; Log.i(TAG, msg); }
        } catch (Throwable e) { Log.w(TAG, "add", e); }
    }

    // ------------------------------------------------------------------ page
    static Dialog pageDlg;
    static ScrollView pageSc;   // 1.32: ScrollView yang sama dipakai ulang saat refresh (scroll tidak reset)

    public static void open(final Activity a) {
        if (a == null) return;
        try {
            pageSc = null;   // buka baru = mulai dari atas
            Nv120.Th th = Nv120.th(a);
            pageDlg = Nv120Pl.page(a, th, content(a));
            pageDlg.show();
        } catch (Throwable e) { Log.w(TAG, "open", e); }
    }

    static void refresh(final Activity a) {
        try {
            if (pageDlg == null || !pageDlg.isShowing()) return;
            // 1.32 (Nova 12:58): toggle/pilihan dulu membangun ScrollView BARU lewat
            // setContentView, jadi scrollY reset 0 dan menu lompat ke atas. Sekarang
            // ScrollView yang sama dipakai ulang (hanya isinya diganti) + jangkar kartu
            // teratas dipulihkan setelah layout, jadi perubahan tinggi konten (mis.
            // Kepadatan Lega/Rapat mengubah tinggi semua kartu di atas) tidak
            // menggeser kartu yang sedang dilihat dari posisi layarnya.
            int[] an = scrollAnchor(pageSc);
            pageDlg.setContentView(content(a));
            restoreScroll(pageSc, an);
        } catch (Throwable e) { Log.w(TAG, "refresh", e); }
    }

    /** {scrollY, indeks anak teratas yang terlihat, offset anak itu dari atas viewport} atau null di atas. */
    static int[] scrollAnchor(ScrollView sc) {
        try {
            if (sc == null) return null;
            int y = sc.getScrollY();
            if (y <= 0) return null;
            View c = sc.getChildCount() > 0 ? sc.getChildAt(0) : null;
            if (!(c instanceof ViewGroup)) return new int[]{y, -1, 0};
            ViewGroup root = (ViewGroup) c;
            for (int i = 0; i < root.getChildCount(); i++) {
                View ch = root.getChildAt(i);
                if (ch.getBottom() > y) return new int[]{y, i, ch.getTop() - y};
            }
            return new int[]{y, -1, 0};
        } catch (Throwable t) { return null; }
    }

    static void applyScroll(ScrollView sc, int[] an) {
        try {
            View c = sc.getChildCount() > 0 ? sc.getChildAt(0) : null;
            if (c == null || sc.getHeight() <= 0 || c.getHeight() <= 0) return;
            int target = an[0];
            if (an[1] >= 0 && c instanceof ViewGroup && an[1] < ((ViewGroup) c).getChildCount())
                target = ((ViewGroup) c).getChildAt(an[1]).getTop() - an[2];
            int max = Math.max(0, c.getHeight() - sc.getHeight());
            if (target > max) target = max;
            if (target < 0) target = 0;
            sc.scrollTo(0, target);
        } catch (Throwable ignored) {}
    }

    static void restoreScroll(final ScrollView sc, final int[] an) {
        if (sc == null || an == null) return;
        try { sc.scrollTo(0, an[0]); } catch (Throwable ignored) {}
        try {
            sc.getViewTreeObserver().addOnGlobalLayoutListener(
                    new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
                        public void onGlobalLayout() {
                            try { sc.getViewTreeObserver().removeOnGlobalLayoutListener(this); }
                            catch (Throwable ignored) {}
                            applyScroll(sc, an);
                        }
                    });
        } catch (Throwable ignored) {}
        try { sc.post(new Runnable() { public void run() { applyScroll(sc, an); } }); }
        catch (Throwable ignored) {}
    }

    static View content(final Activity a) {
        final Nv120.Th th = Nv120.th(a);
        ScrollView sc = pageSc;
        if (sc == null || sc.getContext() != a) sc = new ScrollView(a);
        pageSc = sc;
        sc.setBackgroundColor(th.bg);
        sc.setFillViewport(true);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = Nv120.dp(a, 20);
        col.setPadding(pad, Nv120.dp(a, 12), pad, Nv120.dp(a, 36));
        sc.removeAllViews();
        sc.addView(col, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // header: back + title + subtitle
        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = Nv120.tv(a, "‹", 30f, th.fg, false);
        back.setGravity(Gravity.CENTER);
        back.setContentDescription(t("ui174_back"));
        back.setClickable(true);
        back.setBackground(Nv137Hub.ripple(Nv120.box(th.card, Nv120.dp(a, 16), th.line, Math.max(1, Nv120.dp(a, 1))), th.fg, Nv120.dp(a, 16)));
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { haptic(v); try { if (pageDlg != null) pageDlg.dismiss(); } catch (Throwable ignored) {} }
        });
        head.addView(back, new LinearLayout.LayoutParams(Nv120.dp(a, 48), Nv120.dp(a, 48)));
        LinearLayout ht = new LinearLayout(a);
        ht.setOrientation(LinearLayout.VERTICAL);
        ht.addView(Nv120.tv(a, t("ui174_title"), 22f, th.fg, true));
        TextView hs = Nv120.tv(a, t("ui174_sub"), 13.5f, th.fg2, false);
        hs.setPadding(0, Nv120.dp(a, 2), 0, 0);
        ht.addView(hs);
        LinearLayout.LayoutParams htl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        htl.leftMargin = Nv120.dp(a, 14);
        head.addView(ht, htl);
        col.addView(head);
        if (uiLocked()) {   // 212: jelas terkunci di Efisien
            TextView lk = Nv120.tv(a, "\uD83D\uDD12 " + Nv158Set.lockedNote(), 13.5f, th.fg2, true);
            lk.setPadding(Nv120.dp(a, 4), Nv120.dp(a, 12), Nv120.dp(a, 4), 0);
            col.addView(lk);
        }

        // choice cards
        col.addView(choiceCard(a, th, t("ui174_density"), t("ui174_density_d"),
                new String[]{t("ui174_rapat"), t("ui174_nyaman"), t("ui174_lega")}, densityMode(),
                new Setter() { public void set(int v) { putInt(K_DENSITY, v); } }));
        col.addView(choiceCard(a, th, t("ui174_radius"), t("ui174_radius_d"),
                new String[]{t("ui174_tajam"), t("ui174_lembut"), t("ui174_bulat")}, radiusMode(),
                new Setter() { public void set(int v) { putInt(K_RADIUS, v); } }));
        col.addView(choiceCard(a, th, t("ui174_motion"), t("ui174_motion_d"),
                new String[]{t("ui174_penuh"), t("ui174_kurang"), t("ui174_mati")}, motionMode(),
                new Setter() { public void set(int v) { putInt(K_MOTION, v); } }));
        col.addView(choiceCard(a, th, t("ui174_glass"), t("ui174_glass_d"),
                new String[]{t("ui174_penuh"), t("ui174_lembut"), t("ui174_mati")}, glassMode(),
                new Setter() { public void set(int v) { putInt(K_GLASS, v); } }));
        col.addView(choiceCard(a, th, t("ui219_glass_amt"), t("ui219_glass_amt_d"),   // 219
                new String[]{t("ui219_tinggi"), t("ui213_normal"), t("ui219_rendah")}, glassAmtMode(),
                new Setter() { public void set(int v) { putInt(K_GLASSAMT, v); } }));
        col.addView(choiceCard(a, th, t("ui213_glow"), t("ui213_glow_d"),   // 213
                new String[]{t("ui174_penuh"), t("ui213_normal"), t("ui213_nonaktif")}, glowMode(),
                new Setter() { public void set(int v) { putInt(K_GLOW, v); } }));
        col.addView(choiceCard(a, th, t("ui213_3d"), t("ui213_3d_d"),   // 213
                new String[]{t("ui213_3d_opt"), t("ui213_normal"), t("ui213_nonaktif")}, fx3dMode(),
                new Setter() { public void set(int v) { putInt(K_FX3D, v); } }));
        col.addView(choiceCard(a, th, t("ui213_vinyl"), t("ui213_vinyl_d"),   // 213
                new String[]{t("ui174_penuh"), t("ui213_normal"), t("ui213_nonaktif")}, fxVinylMode(),
                new Setter() { public void set(int v) { putInt(K_FXV, v); } }));

        // toggle card
        LinearLayout toggles = card(a, th);
        toggles.addView(toggleRow(a, th, t("ui174_haptic"), t("ui174_haptic_d"), hapticOn(),
                new Toggle() { public void set(boolean v) { putBool(K_HAPTIC, v); } }));
        toggles.addView(divider(a, th));
        toggles.addView(toggleRow(a, th, t("ui174_contrast"), t("ui174_contrast_d"), contrastOn(),
                new Toggle() { public void set(boolean v) { putBool(K_CONTRAST, v); } }));
        toggles.addView(divider(a, th));
        toggles.addView(toggleRow(a, th, t("ui174_big"), t("ui174_big_d"), bigTouch(),
                new Toggle() { public void set(boolean v) { putBool(K_BIG, v); } }));
        col.addView(toggles);

        // permission rationale
        TextView pt = Nv120.tv(a, t("ui174_perm"), 18f, th.fg, true);
        pt.setPadding(Nv120.dp(a, 4), Nv120.dp(a, 28), Nv120.dp(a, 4), Nv120.dp(a, 6));
        col.addView(pt);
        TextView pd = Nv120.tv(a, t("ui174_perm_d"), 13.5f, th.fg2, false);
        pd.setLineSpacing(0, 1.25f);
        pd.setPadding(Nv120.dp(a, 4), 0, Nv120.dp(a, 4), Nv120.dp(a, 12));
        col.addView(pd);
        LinearLayout perms = card(a, th);
        perms.addView(permRow(a, th, t("ui174_cam"), t("ui174_cam_d")));
        perms.addView(divider(a, th));
        perms.addView(permRow(a, th, t("ui174_mic"), t("ui174_mic_d")));
        perms.addView(divider(a, th));
        perms.addView(permRow(a, th, t("ui174_ovl"), t("ui174_ovl_d")));
        col.addView(perms);

        TextView btn = Nv120.tv(a, t("ui174_app_settings"), 15.5f, th.onAcc, true);
        btn.setGravity(Gravity.CENTER);
        btn.setMinimumHeight(Nv120.dp(a, 52));
        btn.setClickable(true);
        btn.setBackground(Nv137Hub.ripple(Nv120.box(th.acc, Nv120.dp(a, 18), 0, 0), th.onAcc, Nv120.dp(a, 18)));
        btn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptic(v);
                try {
                    Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + a.getPackageName()));
                    a.startActivity(i);
                } catch (Throwable e) { Log.w(TAG, "app settings", e); }
            }
        });
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bl.topMargin = Nv120.dp(a, 18);
        col.addView(btn, bl);
        return sc;
    }

    interface Setter { void set(int v); }
    interface Toggle { void set(boolean v); }

    static LinearLayout card(Activity a, Nv120.Th th) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(Nv120.box(th.card, Nv120.dp(a, 22), th.line, Math.max(1, Nv120.dp(a, 1))));
        c.setClipToOutline(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Nv120.dp(a, 14);
        c.setLayoutParams(lp);
        return c;
    }

    static View divider(Activity a, Nv120.Th th) {
        View v = new View(a);
        v.setBackgroundColor(th.line);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Nv120.dp(a, 1)));
        lp.leftMargin = Nv120.dp(a, 18);
        lp.rightMargin = Nv120.dp(a, 18);
        v.setLayoutParams(lp);
        return v;
    }

    static View choiceCard(final Activity a, final Nv120.Th th, String title, String desc,
                           final String[] labels, final int selected, final Setter setter) {
        LinearLayout c = card(a, th);
        int p = Nv120.dp(a, 18);
        c.setPadding(p, Nv120.dp(a, 16), p, p);
        c.addView(Nv120.tv(a, title, 16.5f, th.fg, true));
        TextView d = Nv120.tv(a, desc, 13.5f, th.fg2, false);
        d.setLineSpacing(0, 1.25f);
        d.setPadding(0, Nv120.dp(a, 3), 0, Nv120.dp(a, 14));
        c.addView(d);
        LinearLayout seg = new LinearLayout(a);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setBackground(Nv120.box(th.card2, Nv120.dp(a, 16), 0, 0));
        seg.setPadding(Nv120.dp(a, 4), Nv120.dp(a, 4), Nv120.dp(a, 4), Nv120.dp(a, 4));
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            boolean sel = idx == selected;
            TextView chip = Nv120.tv(a, labels[i], 14.5f, sel ? th.onAcc : th.fg, sel);
            chip.setGravity(Gravity.CENTER);
            chip.setSingleLine(true);
            chip.setEllipsize(android.text.TextUtils.TruncateAt.END);
            chip.setMinimumHeight(Nv120.dp(a, 48));
            chip.setClickable(true);
            chip.setContentDescription(title + ": " + labels[i]);
            if (sel) chip.setBackground(Nv120.box(th.acc, Nv120.dp(a, 13), 0, 0));
            if (uiLocked() && !sel) chip.setAlpha(0.45f);   // 212
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (uiLocked()) { Nv158Set.toastLocked(); return; }   // 212
                    if (idx == selected) return;
                    setter.set(idx);
                    haptic(v);
                    refresh(a);   // show the new density/radius/contrast on this page at once
                }
            });
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) cl.leftMargin = Nv120.dp(a, 4);
            seg.addView(chip, cl);
        }
        c.addView(seg);
        return c;
    }

    static View toggleRow(final Activity a, final Nv120.Th th, String title, String desc,
                          final boolean on, final Toggle toggle) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(Nv120.dp(a, minRowDp()));
        int p = Nv120.dp(a, 18);
        r.setPadding(p, Nv120.dp(a, 12), p, Nv120.dp(a, 12));
        LinearLayout tx = new LinearLayout(a);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Nv120.tv(a, title, 16f, th.fg, false));
        TextView d = Nv120.tv(a, desc, 13.5f, th.fg2, false);
        d.setLineSpacing(0, 1.25f);
        d.setPadding(0, Nv120.dp(a, 2), 0, 0);
        tx.addView(d);
        r.addView(tx, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView pill = Nv120.tv(a, on ? t("ui174_on") : t("ui174_mati"), 13.5f, on ? th.onAcc : th.fg2, true);
        pill.setGravity(Gravity.CENTER);
        pill.setMinimumWidth(Nv120.dp(a, 64));
        pill.setMinimumHeight(Nv120.dp(a, 40));
        pill.setBackground(Nv120.box(on ? th.acc : th.card2, Nv120.dp(a, 20), 0, 0));
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pl.leftMargin = Nv120.dp(a, 14);
        r.addView(pill, pl);
        r.setClickable(true);
        if (uiLocked()) r.setAlpha(0.75f);   // 212
        r.setContentDescription(title + ": " + (on ? t("ui174_on") : t("ui174_mati")));
        r.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (uiLocked()) { Nv158Set.toastLocked(); return; }   // 212
                toggle.set(!on);
                haptic(v);
                refresh(a);
            }
        });
        return r;
    }

    static View permRow(Activity a, Nv120.Th th, String title, String desc) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.VERTICAL);
        int p = Nv120.dp(a, 18);
        r.setPadding(p, Nv120.dp(a, 14), p, Nv120.dp(a, 14));
        r.addView(Nv120.tv(a, title, 16f, th.fg, true));
        TextView d = Nv120.tv(a, desc, 13.5f, th.fg2, false);
        d.setLineSpacing(0, 1.3f);
        d.setPadding(0, Nv120.dp(a, 3), 0, 0);
        r.addView(d);
        return r;
    }
}
