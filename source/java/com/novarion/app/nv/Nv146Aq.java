package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.ParcelableSnapshotMutableFloatState;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.graphics.painter.Painter;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import com.metrolist.innertubex.models.response.PlayerResponse;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.util.ArrayList;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;

/**
 * NovarioN 1.09 vc46 task 8 (worker aq): "Kualitas audio" per network + "Suara Spasial".
 *
 * Settings (Pengaturan › Suara, in place of Metrolist's single "Kualitas audio" row, same position, never twice):
 *   [wifi]   Saat Wi-Fi          [DIPAKAI] Ultra ›  -> 3-tier page (Medium / High / Ultra, checkmark; 265 default Ultra)
 *   [signal] Saat data seluler   [DIPAKAI] Ultra ›  -> 3-tier page (265 default Ultra, ~333 MB/jam bila FLAC)
 *   [waves]  Suara Spasial       (switch)           -> on/off (default off)
 * Playback: FormatSelectorsKt.selectBestAudioFormat is wrapped by patch146_aq.py -> pick(): Metrolist picks first (unchanged),
 * then the tier of the CURRENT network re-chooses among equivalent audio formats (same track / DRC / url kind) with fallbacks.
 * Applies from the next stream (no mid-song switch). Downloads go through the same selector but use the Smart Download quality (314: markDownload around the resolver runBlocking + chooseDownload).
 * Spatial: Android Spatializer when it can spatialize this output (media3 AudioAttributes already ask AUTO), else NovarioN's
 * 3D style DSP (Nv119Fx D3) — only while "Gaya suara" is Normal (a chosen style always wins; never both).
 */
public final class Nv146Aq {
    private Nv146Aq() {}

    static final String TAG = "Nv146Aq";

    static {
        Nv105T.p("aq146_sec", "Audio quality", "Kualitas audio", "Qualité audio", "Hangminőség", "音質", "音訊品質");
        Nv105T.p("aq146_wifi", "On Wi-Fi", "Saat Wi-Fi", "En Wi-Fi", "Wi-Fi-n", "Wi-Fi接続時", "使用 Wi-Fi 時");
        Nv105T.p("aq146_cell", "On mobile data", "Saat data seluler", "En données mobiles", "Mobilneten", "モバイルデータ使用時", "使用行動數據時");
        Nv105T.p("aq146_inuse", "IN USE", "DIPAKAI", "UTILISÉ", "HASZNÁLATBAN", "使用中", "使用中");
        Nv105T.p("aq146_med", "Medium", "Medium", "Medium", "Medium", "Medium", "Medium");
        Nv105T.p("aq146_high", "High", "High", "High", "High", "High", "High");
        Nv105T.p("aq146_ultra", "Ultra", "Ultra", "Ultra", "Ultra", "Ultra", "Ultra");
        Nv105T.p("aq146_med_d", "AAC · ~128 kbps · ~58 MB/hr", "AAC · ~128 kbps · ~58 MB/jam", "AAC · ~128 kbps · ~58 Mo/h",
                "AAC · ~128 kbps · ~58 MB/óra", "AAC · 約128 kbps · 約58 MB/時", "AAC · 約 128 kbps · 約 58 MB/小時");
        Nv105T.p("aq146_high_d", "Opus · ~160 kbps · ~72 MB/hr", "Opus · ~160 kbps · ~72 MB/jam", "Opus · ~160 kbps · ~72 Mo/h",
                "Opus · ~160 kbps · ~72 MB/óra", "Opus · 約160 kbps · 約72 MB/時", "Opus · 約 160 kbps · 約 72 MB/小時");
        Nv105T.p("aq146_ultra_d", "Best available · AAC 256 kbps (Premium) / highest Opus · ~72–115 MB/hr",
                "Terbaik yang tersedia · AAC 256 kbps (Premium) / Opus tertinggi · ~72–115 MB/jam",
                "Meilleure disponible · AAC 256 kbps (Premium) / Opus le plus élevé · ~72–115 Mo/h",
                "Legjobb elérhető · AAC 256 kbps (Premium) / legmagasabb Opus · ~72–115 MB/óra",
                "利用可能な最高音質 · AAC 256 kbps（Premium）/ 最高の Opus · 約72–115 MB/時",
                "最佳可用 · AAC 256 kbps（Premium）/ 最高 Opus · 約 72–115 MB/小時");
        Nv105T.p("aq146_ultra_s", "Best available · ~72–115 MB/hr", "Terbaik yang tersedia · ~72–115 MB/jam", "Meilleure disponible · ~72–115 Mo/h",
                "Legjobb elérhető · ~72–115 MB/óra", "利用可能な最高音質 · 約72–115 MB/時", "最佳可用 · 約 72–115 MB/小時");
        Nv105T.p("aq146_foot_wifi", "While on Wi-Fi", "Dipakai saat terhubung ke Wi-Fi", "Utilisé en Wi-Fi", "Wi-Fi-kapcsolat esetén",
                "Wi-Fi接続中に使用", "連接 Wi-Fi 時使用");
        Nv105T.p("aq146_foot_cell", "While on mobile data", "Dipakai saat memakai data seluler", "Utilisé en données mobiles",
                "Mobilnet használatakor", "モバイルデータ使用中に使用", "使用行動數據時使用");
        Nv105T.p("aq146_note", "Applies from the next song. If a song doesn’t have that format, NovarioN picks the closest one — playback never fails because of this setting. Downloads use the download quality chosen in Smart Download.",
                "Berlaku mulai lagu berikutnya. Bila sebuah lagu tidak punya format itu, NovarioN memilih yang terdekat — pemutaran tidak pernah gagal karena pengaturan ini. Unduhan memakai kualitas download yang dipilih di Unduhan Pintar.",
                "S’applique à partir du titre suivant. Si un titre n’a pas ce format, NovarioN choisit le plus proche — la lecture n’échoue jamais à cause de ce réglage. Les téléchargements utilisent la qualité choisie dans Téléchargement intelligent.",
                "A következő dalnál lép életbe. Ha egy dalnak nincs ilyen formátuma, a NovarioN a legközelebbit választja — a lejátszás emiatt sosem hiúsul meg. A letöltések az Okos letöltésben választott minőséget használják.",
                "次の曲から適用されます。その形式がない曲では NovarioN が最も近い形式を選ぶため、この設定で再生が失敗することはありません。ダウンロードはスマートダウンロードで選んだ品質を使います。",
                "從下一首歌開始生效。若歌曲沒有該格式，NovarioN 會選擇最接近的格式，不會因此設定而無法播放。下載使用智慧下載中選擇的品質。");
        Nv105T.p("aq152_ultra", "Ultra / Lossless", "Ultra / Lossless", "Ultra / Lossless", "Ultra / Lossless", "Ultra / Lossless", "Ultra / Lossless");
        Nv105T.p("aq152_ultra_d", "Lossless FLAC via GD Studio (Netease/JOOX) where available", "FLAC lossless via GD Studio (Netease/JOOX) bila tersedia",
                "FLAC lossless via GD Studio (Netease/JOOX) si disponible", "Lossless FLAC GD Studio (Netease/JOOX) útján, ahol elérhető",
                "可能な場合は GD Studio（Netease/JOOX）の lossless FLAC", "可用時為 GD Studio（Netease/JOOX）的 lossless FLAC");
        Nv105T.p("aq152_high_d", "JioSaavn up to 320 kbps, YouTube fallback ±144 MB/hr", "JioSaavn hingga 320 kbps, cadangan YouTube ±144 MB/jam",
                "JioSaavn jusqu’à 320 kbps, repli YouTube ±144 Mo/h", "JioSaavn akár 320 kbps, YouTube tartalék ±144 MB/óra",
                "JioSaavn 最大 320 kbps、予備は YouTube ±144 MB/時", "JioSaavn 最高 320 kbps，備援 YouTube ±144 MB/小時");
        Nv105T.p("aq152_med_d", "Best available Opus ±78 MB/hr", "Opus terbaik yang tersedia ±78 MB/jam", "Meilleur Opus disponible ±78 Mo/h",
                "Legjobb elérhető Opus ±78 MB/óra", "利用可能な最高の Opus ±78 MB/時", "最佳可用 Opus ±78 MB/小時");
        Nv105T.p("aq152_size", "FLAC lossless via GD Studio (Netease/JOOX) when available · ~333 MB/hr", "FLAC lossless via GD Studio (Netease/JOOX) bila tersedia · ~333 MB/jam", "FLAC lossless via GD Studio (Netease/JOOX) si disponible · ~333 Mo/h", "FLAC lossless GD Studio (Netease/JOOX), ha elérhető · ~333 MB/óra", "GD Studio（Netease/JOOX）のFLACロスレス（利用可能な場合）· ~333 MB/時", "GD Studio（Netease/JOOX）FLAC 無損（可用時）· ~333 MB/小時");
        Nv105T.p("aq152_note",
                "Applies from the next song. High and Ultra only use the exact same recording (artist, title and length ±3 s) — covers, karaoke, remixes, live, sped-up or slowed versions are never used unless the song itself is one. Ultra first looks for a lossless copy: your own files (Musik lokal, WebDAV/SMB), FLAC from Netease/JOOX (GD Studio), then Internet Archive. If nothing matches, YouTube plays — playback never fails because of this setting. The gold “Lossless” badge appears only for real lossless sources.",
                "Berlaku mulai lagu berikutnya. High dan Ultra hanya memakai rekaman yang persis sama (artis, judul, dan durasi ±3 dtk) — versi cover, karaoke, remix, live, sped up, atau slowed tidak pernah dipakai kecuali lagunya memang versi itu. Ultra lebih dulu mencari salinan lossless: file milik Anda (Musik lokal, WebDAV/SMB), FLAC dari Netease/JOOX (GD Studio), lalu Internet Archive. Bila tidak ada yang cocok, YouTube yang diputar — pemutaran tidak pernah gagal karena pengaturan ini. Lencana emas “Lossless” hanya muncul untuk sumber yang benar-benar lossless.",
                "S’applique à partir du titre suivant. High et Ultra n’utilisent que le même enregistrement exact (artiste, titre et durée ±3 s) — reprises, karaoké, remix, live, versions accélérées ou ralenties ne sont jamais utilisés, sauf si le titre en est une. Ultra cherche d’abord une copie lossless : vos propres fichiers (Musik lokal, WebDAV/SMB), le FLAC de Netease/JOOX (GD Studio), puis Internet Archive. Sans correspondance, YouTube est lu — la lecture n’échoue jamais à cause de ce réglage. Le badge doré « Lossless » n’apparaît que pour une vraie source lossless.",
                "A következő dalnál lép életbe. A High és az Ultra csak pontosan ugyanazt a felvételt használja (előadó, cím és hossz ±3 mp) — feldolgozás, karaoke, remix, élő, gyorsított vagy lassított változat sosem kerül elő, hacsak maga a dal nem ilyen. Az Ultra először lossless példányt keres: saját fájlok (Musik lokal, WebDAV/SMB), FLAC a Netease/JOOX-ról (GD Studio), majd Internet Archive. Ha nincs egyezés, a YouTube szól — a lejátszás emiatt sosem hiúsul meg. Az arany „Lossless” jelvény csak valódi lossless forrásnál jelenik meg.",
                "次の曲から適用されます。High と Ultra はまったく同じ録音（アーティスト・曲名・長さ ±3 秒）だけを使います。カバー、カラオケ、リミックス、ライブ、スピードアップ／スロー版は、その曲自体がそうでない限り使いません。Ultra はまず lossless のコピーを探します：自分のファイル（Musik lokal、WebDAV/SMB）、Netease/JOOX（GD Studio）の FLAC、次に Internet Archive。一致しなければ YouTube を再生するため、この設定で再生が失敗することはありません。金色の「Lossless」バッジは本当の lossless ソースのときだけ表示されます。",
                "從下一首歌開始生效。High 與 Ultra 只使用完全相同的錄音（演出者、歌名與長度 ±3 秒）——翻唱、卡拉 OK、混音、現場、加速或放慢版本一律不用，除非歌曲本身就是該版本。Ultra 會先尋找 lossless 版本：你自己的檔案（Musik lokal、WebDAV/SMB）、Netease/JOOX（GD Studio）的 FLAC，再來是 Internet Archive。若找不到相符版本就播放 YouTube，不會因此設定而無法播放。金色「Lossless」徽章只會在真正的 lossless 來源時顯示。");
        Nv105T.p("aq315_extreme", "Extreme Hi-Res", "Extreme Hi-Res", "Extreme Hi-Res", "Extreme Hi-Res", "Extreme Hi-Res", "Extreme Hi-Res");
        Nv105T.p("aq315_extreme_d", "24-bit / 48–192 kHz FLAC/WAV when available · ~0.5–2.5 GB/hr, else Ultra fallback",
                "FLAC/WAV 24-bit / 48–192 kHz bila tersedia · ~0,5–2,5 GB/jam, bila tidak ada turun ke Ultra",
                "FLAC/WAV 24 bits / 48–192 kHz si disponible · ~0,5–2,5 Go/h, sinon repli Ultra",
                "24-bit / 48–192 kHz FLAC/WAV, ha elérhető · ~0,5–2,5 GB/óra, különben Ultra",
                "24-bit / 48–192 kHz FLAC/WAV（可能な場合）· 約0.5–2.5 GB/時、なければ Ultra",
                "24-bit / 48–192 kHz FLAC/WAV（可用時）· 約 0.5–2.5 GB/小時，否則降至 Ultra");
        Nv105T.p("aq315_impossible", "Impossible Master", "Impossible Master", "Impossible Master", "Impossible Master", "Impossible Master", "Impossible Master");
        Nv105T.p("aq315_impossible_d", "DSD/DXD master from your files or archives when available · can exceed 2–20 GB/hr, else Extreme Hi-Res/Ultra fallback",
                "Master DSD/DXD dari file Anda atau arsip bila tersedia · bisa di atas 2–20 GB/jam, bila tidak ada turun ke Extreme Hi-Res/Ultra",
                "Master DSD/DXD de vos fichiers ou archives si disponible · peut dépasser 2–20 Go/h, sinon repli Extreme Hi-Res/Ultra",
                "DSD/DXD master saját fájlból vagy archívumból, ha elérhető · 2–20 GB/óra felett is lehet, különben Extreme Hi-Res/Ultra",
                "自分のファイル／アーカイブの DSD/DXD マスター（可能な場合）· 2–20 GB/時超の場合あり、なければ Extreme Hi-Res/Ultra",
                "你檔案或檔案庫中的 DSD/DXD 母帶（可用時）· 可超過 2–20 GB/小時，否則降至 Extreme Hi-Res/Ultra");
        Nv105T.p("aq315_note", "Extreme Hi-Res and Impossible Master never upscale: they only pick a real hi-res/master copy when one is found. Without a hi-res USB DAC, Android may resample the output.",
                "Extreme Hi-Res dan Impossible Master tidak pernah meng-upscale: keduanya hanya memilih salinan hi-res/master asli bila ditemukan. Tanpa DAC USB hi-res, Android bisa mengubah sample rate keluaran.",
                "Extreme Hi-Res et Impossible Master n’upscalent jamais : ils ne choisissent qu’une vraie copie hi-res/master si elle existe. Sans DAC USB hi-res, Android peut rééchantillonner la sortie.",
                "Az Extreme Hi-Res és az Impossible Master sosem upscalel: csak valódi hi-res/master példányt választ, ha van. Hi-res USB DAC nélkül az Android átmintavételezheti a kimenetet.",
                "Extreme Hi-Res と Impossible Master はアップスケールしません。本物の hi-res／マスターがある場合だけ選び。hi-res USB DAC がない場合、Android が出力をリサンプリングすることがあります。",
                "Extreme Hi-Res 與 Impossible Master 永不升頻：只會在找到真正的 hi-res／母帶時選用。沒有 hi-res USB DAC 時，Android 可能對輸出重新取樣。");
        Nv105T.p("aq146_sp", "Spatial Sound", "Suara Spasial", "Son spatial", "Térhatású hang", "空間サウンド", "空間音效");
        Nv105T.p("aq146_sp_d", "Wider, surrounding sound, best with headphones", "Suara lebih luas dan mengelilingi, terbaik dengan headset",
                "Son plus large et enveloppant, idéal avec un casque", "Szélesebb, körülölelő hang, fejhallgatóval a legjobb",
                "より広く包み込むサウンド、ヘッドホン推奨", "更寬廣、環繞的聲音，搭配耳機效果最佳");
        Nv105T.p("aq146_sp_sys", "Android spatial audio", "Audio Spasial Android", "Audio spatial Android", "Android térhatású hang",
                "Android 空間オーディオ", "Android 空間音訊");
        Nv105T.p("aq146_sp_own", "NovarioN 3D effect", "efek 3D NovarioN", "effet 3D NovarioN", "NovarioN 3D-effekt", "NovarioN 3D エフェクト", "NovarioN 3D 效果");
        Nv105T.p("aq146_sp_style", "paused: a sound style is active", "dijeda: Gaya suara sedang dipakai", "en pause : un style sonore est actif",
                "szünetel: hangstílus aktív", "停止中：サウンドスタイル使用中", "暫停：正在使用音效風格");
    }

    static String t(String k) { return Nv105T.t(k); }

    // ================================================================== prefs (own file: also readable when only the service runs)
    static final String K_WIFI = "aq146_wifi", K_CELL = "aq146_cell", K_SP = "aq146_spatial", K_MIG = "aq146_mig", K_FIX147 = "aq147_fix";
    private static volatile SharedPreferences prefs;

    static Context app() {
        try { Context c = NvCtx.ctx(); if (c != null) return c.getApplicationContext() != null ? c.getApplicationContext() : c; } catch (Throwable ignored) {}
        try { return (Context) Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null); } catch (Throwable t) { return null; }
    }

    static SharedPreferences sp() {
        SharedPreferences p = prefs;
        if (p != null) return p;
        Context c = app();
        if (c == null) return null;
        p = c.getSharedPreferences("nv146_aq", Context.MODE_PRIVATE);
        if (!p.getBoolean(K_MIG, false)) {
            // one-time migration of Metrolist's DataStore "audioQuality" (AUTO / HIGH / LOW)
            String old = null;
            try { old = NvPrefs.string(c, "audioQuality"); } catch (Throwable ignored) {}
            int[] m = Nv146AqPure.migrate(old);
            p.edit().putInt(K_WIFI, m[0]).putInt(K_CELL, m[1]).putBoolean(K_MIG, true).apply();
            Log.i(TAG, "migrated audioQuality=" + old + " -> wifi " + m[0] + " cell " + m[1]);
        }
        if (!p.getBoolean(K_FIX147, false)) {
            // 1.10 vc47: original Nv103.forceHigh writes audioQuality=HIGH on every start, so the vc46 migration always gave
            // Ultra/High. Nobody could pick a tier in 1.09 (rows never rendered) -> once: Nova's defaults.
            // 265: DEF_WIFI/DEF_CELL are now Ultra/Ultra, so a fresh install (K_FIX147 absent) starts Ultra/Ultra;
            // existing users already have K_FIX147=true and stored tiers, which are never rewritten here.
            p.edit().putInt(K_WIFI, Nv146AqPure.DEF_WIFI).putInt(K_CELL, Nv146AqPure.DEF_CELL).putBoolean(K_FIX147, true).apply();
            Log.i(TAG, "147/265 defaults: wifi " + Nv146AqPure.DEF_WIFI + ", cell " + Nv146AqPure.DEF_CELL);
        }
        prefs = p;
        return p;
    }

    static int tier(boolean cell) {
        SharedPreferences p = sp();
        int def = cell ? Nv146AqPure.DEF_CELL : Nv146AqPure.DEF_WIFI;
        if (p == null) return def;
        return Nv146AqPure.tier(p.getInt(cell ? K_CELL : K_WIFI, def), def);
    }

    static void setTier(boolean cell, int v) {
        SharedPreferences p = sp();
        if (p != null) p.edit().putInt(cell ? K_CELL : K_WIFI, Nv146AqPure.tier(v, Nv146AqPure.HIGH)).apply();
        changed();
    }

    static boolean spatial() { SharedPreferences p = sp(); return p != null && p.getBoolean(K_SP, false); }

    static void setSpatial(boolean on) {
        SharedPreferences p = sp();
        if (p != null) p.edit().putBoolean(K_SP, on).apply();
        spAt = 0;
        changed();
    }

    // 1.23 vc23 C13/C14: Ultra = "Ultra / Lossless"; texts match the real per-song chain (Nv152Aq). Old aq146_*_d keys stay unused.
    static String name(int tier) {
        return t(tier == Nv146AqPure.MEDIUM ? "aq146_med" : tier == Nv146AqPure.ULTRA ? "aq152_ultra"
                : tier == Nv146AqPure.EXTREME ? "aq315_extreme" : tier == Nv146AqPure.IMPOSSIBLE ? "aq315_impossible" : "aq146_high");
    }
    static String desc(int tier) {
        // 1.32 (Nova tes 1.31: "~333 MB/jam belum muncul"): aq152_size is the FULL Ultra
        // description including the size, so it is used directly and always (Wi-Fi and
        // mobile data alike; desc() is shared by both tier pages/rows). The old code used
        // aq152_ultra_d (no size) and only appended aq152_size while the Lossless badge
        // was active, which both hid the size and would have doubled the sentence.
        if (tier == Nv146AqPure.ULTRA) return t("aq152_size");
        if (tier == Nv146AqPure.EXTREME) return t("aq315_extreme_d");
        if (tier == Nv146AqPure.IMPOSSIBLE) return t("aq315_impossible_d");
        return t(tier == Nv146AqPure.MEDIUM ? "aq152_med_d" : "aq152_high_d");
    }
    static String shortDesc(int tier) { return desc(tier); }

    // ================================================================== network (ACCESS_NETWORK_STATE is in the original manifest)
    /** true = the "Saat data seluler" list applies right now. */
    static boolean onCell(Context c) {
        try {
            if (c == null) c = app();
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            Network n = cm.getActiveNetwork();
            NetworkCapabilities nc = n == null ? null : cm.getNetworkCapabilities(n);
            if (nc == null) return false;
            return Nv146AqPure.cellular(nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
                    nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET),
                    nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
                    cm.isActiveNetworkMetered());
        } catch (Throwable t) { return false; }
    }

    public static int currentTier() { return tier(onCell(null)); }

    // ================================================================== stream format selection (patch146_aq.py wrapper)
    /**
     * Called by FormatSelectorsKt.selectBestAudioFormat (wrapper) AFTER Metrolist's own selector. Never throws, never returns null
     * when orig is non-null. quality = innertubex AudioQuality (MP4 requests are left untouched).
     */
    public static Object pick(List list, Object quality, boolean needUrl, Object orig) {
        try {
            if (!(orig instanceof PlayerResponse.StreamingData.Format) || list == null || list.size() < 2) return orig;
            if (quality instanceof Enum && "MP4".equals(((Enum) quality).name())) return orig;
            PlayerResponse.StreamingData.Format o = (PlayerResponse.StreamingData.Format) orig;
            boolean oUrl = has(o.url);
            String oTrack = o.audioTrack == null ? null : o.audioTrack.id;
            ArrayList<PlayerResponse.StreamingData.Format> c = new ArrayList<PlayerResponse.StreamingData.Format>();
            int origIdx = -1;
            for (Object x : list) {
                if (!(x instanceof PlayerResponse.StreamingData.Format)) continue;
                PlayerResponse.StreamingData.Format f = (PlayerResponse.StreamingData.Format) x;
                if (f == o) { origIdx = c.size(); c.add(f); continue; }
                if (f.width != null) continue;                                   // video
                if (f.mimeType == null || !f.mimeType.startsWith("audio/")) continue;
                boolean u = has(f.url);
                if (needUrl && !u) continue;
                if (u != oUrl) continue;                                         // same url / cipher kind as Metrolist's pick
                if (!u && !has(f.signatureCipher) && !has(f.cipher)) continue;
                if (f.isDrc != o.isDrc) continue;                                // keep "stable volume" choice
                String tr = f.audioTrack == null ? null : f.audioTrack.id;
                if (oTrack == null ? tr != null : !oTrack.equals(tr)) continue;  // same audio track (language)
                c.add(f);
            }
            if (origIdx < 0) { origIdx = c.size(); c.add(o); }
            int n = c.size();
            if (n < 2) return orig;
            int[] it = new int[n], br = new int[n]; String[] mi = new String[n];
            for (int i = 0; i < n; i++) { it[i] = c.get(i).itag; br[i] = c.get(i).bitrate; mi[i] = c.get(i).mimeType; }
            // 223+314: unduhan memakai Kualitas download pilihan Nova
            // (Medium/High/Ultra), pemutaran tetap tier per jaringan.
            // 314: deteksi stack 223 saja tidak pernah kena di unduhan nyata —
            // resolver DownloadUtil runBlocking(Dispatchers.IO) lalu ekstraksi
            // suspend di fetchPlayerResponses (jaringan); selectBestAudioFormat
            // jalan sesudah resume di thread jaringan/IO, frame DownloadUtil
            // sudah tidak ada di stack. Sinyal utama sekarang markDownload()
            // (patch314 di resolver, mengelilingi runBlocking); stack tetap
            // sebagai cadangan jalur sinkron. Tier unduhan juga memakai
            // chooseDownload (Medium/High/Ultra benar-benar beda file),
            // bukan choose() pemutaran yang ketiganya sama.
            boolean dl = downloadActive(o);
            if (!dl) {
                try {
                    for (StackTraceElement e : Thread.currentThread().getStackTrace()) {
                        String cn = e.getClassName();
                        if (cn.contains("DownloadUtil") || cn.contains("offline.Download")) { dl = true; break; }
                    }
                } catch (Throwable ignored) {}
            }
            int tier = dl ? Nv105Dl.dlQuality() : currentTier();
            int k = dl ? Nv146AqPure.chooseDownload(tier, it, br, mi, origIdx)
                    : Nv146AqPure.choose(tier, it, br, mi, origIdx);
            PlayerResponse.StreamingData.Format r = k >= 0 && k < n ? c.get(k) : o;
            if (r != o || dl) Log.i(TAG, (dl ? "download tier " : "tier ") + tier + ": itag " + o.itag + " -> " + r.itag);
            return r;
        } catch (Throwable t) {
            Log.w(TAG, "pick", t);
            return orig;
        }
    }

    static boolean has(String s) { return s != null && s.trim().length() > 0; }

    // ================================================================== 314 download mark (patch314)
    // The DownloadUtil resolver (DownloadUtil$$ExternalSyntheticLambda1.resolveDataSpec) is the one place that
    // knows a resolve is for a download: it runBlocking()s the extraction, so marking around that call covers
    // every selectBestAudioFormat the extraction makes, on whatever thread it resumes. pick() itself receives
    // no song id (Format has none), so a mark also carries the song duration and only matches formats of about
    // the same length — a concurrent playback extraction of a different-length song is not misread as a
    // download. Marks expire on their own if unmark is skipped (runBlocking threw).
    private static final ArrayList<Object[]> DL_MARKS = new ArrayList<Object[]>();   // {id, durationMs, deadlineMs}

    /** patch314: called by the DownloadUtil resolver right before runBlocking extraction. Public: smali, other package. */
    public static void markDownload(String id) {
        try {
            long durMs = 0;
            try {
                Context c = app();
                java.io.File f = c == null ? null : c.getDatabasePath("song.db");
                if (f != null && f.exists() && id != null) {
                    android.database.sqlite.SQLiteDatabase db = android.database.sqlite.SQLiteDatabase.openDatabase(
                            f.getPath(), null, android.database.sqlite.SQLiteDatabase.OPEN_READONLY);
                    try {
                        android.database.Cursor cur = db.rawQuery("SELECT duration FROM song WHERE id=?", new String[]{id});
                        try { if (cur.moveToFirst()) durMs = cur.getLong(0) * 1000L; } finally { cur.close(); }
                    } finally { db.close(); }
                }
            } catch (Throwable ignored) {}
            synchronized (DL_MARKS) {
                DL_MARKS.add(new Object[]{id, durMs, SystemClock.uptimeMillis() + 180000L});
            }
            Log.i(TAG, "314 markDownload " + id + " durMs=" + durMs + " quality=" + Nv105Dl.dlQuality());
        } catch (Throwable t) { Log.w(TAG, "314 markDownload", t); }
    }

    /** patch314: called by the DownloadUtil resolver right after runBlocking returns. Public: smali, other package. */
    public static void unmarkDownload(String id) {
        try {
            synchronized (DL_MARKS) {
                for (int i = DL_MARKS.size() - 1; i >= 0; i--) {
                    Object mId = DL_MARKS.get(i)[0];
                    if (id == null ? mId == null : id.equals(mId)) { DL_MARKS.remove(i); break; }
                }
            }
        } catch (Throwable ignored) {}
    }

    static boolean downloadActive(PlayerResponse.StreamingData.Format o) {
        try {
            long now = SystemClock.uptimeMillis();
            long fmtMs = 0;
            try { if (o.approxDurationMs != null) fmtMs = Long.parseLong(o.approxDurationMs.trim()); } catch (Throwable ignored) {}
            synchronized (DL_MARKS) {
                for (int i = DL_MARKS.size() - 1; i >= 0; i--) {
                    Object[] m = DL_MARKS.get(i);
                    if (now > (Long) m[2]) { DL_MARKS.remove(i); continue; }
                    long durMs = (Long) m[1];
                    if (durMs <= 0 || fmtMs <= 0 || Math.abs(durMs - fmtMs) <= 2500L) return true;
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    // ================================================================== Suara Spasial (hook in Nv119Fx.queueInput)
    private static volatile long spAt;
    private static volatile boolean spSys, spOn;

    /** Nv119Fx: int s = Nv146Aq.dspStyle(style()); — audio thread, cheap (values refreshed on the main thread every 3 s). */
    public static int dspStyle(int style) {
        try {
            long now = SystemClock.uptimeMillis();
            if (now - spAt > 3000) {
                spAt = now;
                spOn = spatial();
                NvUtil.MAIN.post(new Runnable() { public void run() { spSys = systemSpatial(); } });
            }
            // 1.23 vc23 C15: "Suara Spasial" is replaced by Dol by Amura › Audio 3D (Nv152A3d, own audio processor).
            // The old NovarioN D3 fill-in is off so 3D is never applied twice; a chosen "Gaya suara" (incl. 3D) is unchanged.
            return Nv146AqPure.dsp(style, Nv119Fx.NORMAL, Nv119Fx.D3, false, spSys);
        } catch (Throwable t) { return style; }
    }

    /** Android 12L+ Spatializer is on and can spatialize stereo music on the current output (e.g. supported headphones). */
    static boolean systemSpatial() {
        if (Build.VERSION.SDK_INT < 32) return false;
        try {
            Context c = app();
            android.media.AudioManager am = (android.media.AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            android.media.Spatializer s = am.getSpatializer();
            if (s == null || s.getImmersiveAudioLevel() == android.media.Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_NONE) return false;
            if (!s.isAvailable() || !s.isEnabled()) return false;
            android.media.AudioAttributes aa = new android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC).build();
            android.media.AudioFormat f = new android.media.AudioFormat.Builder()
                    .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT).setSampleRate(48000)
                    .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_STEREO).build();
            return s.canBeSpatialized(aa, f);
        } catch (Throwable t) { return false; }
    }

    static String spatialState() {
        if (!spatial()) return t("aq146_sp_d");
        int st = 0;
        try { st = Nv119Fx.style(); } catch (Throwable ignored) {}
        String s;
        if (st != Nv119Fx.NORMAL) s = t("aq146_sp_style");
        else s = systemSpatial() ? t("aq146_sp_sys") : t("aq146_sp_own");
        return t("aq146_sp_d") + " · " + s;
    }

    // ================================================================== settings rows (hook in Nv137Hub.filterPlayer, MODE_SUARA)
    static final String PS = "com.metrolist.music.ui.screens.settings.ComposableSingletons$PlayerSettingsKt";
    static final String AQ_ROW = "lambda$-1628091228";   // original "Kualitas audio" title lambda (PlayerSettingsKt, AudioQualityKey row)
    private static List<Object> rows;

    static final ParcelableSnapshotMutableFloatState VER = new ParcelableSnapshotMutableFloatState(0f);
    static void changed() { try { NvUtil.MAIN.post(new Runnable() { public void run() { VER.setFloatValue(VER.getFloatValue() + 1f); } }); } catch (Throwable ignored) {} }

    /** 1.10 vc47: removes Metrolist's "Kualitas audio" row if it ever reaches Pengaturan › Suara (normally already removed by the
     *  original Nv102.BANNED filter — the vc46 root cause). Our rows are in Volume Suara & Equalizer (Nv147Aq). */
    public static List replaceRow(List out) {
        if (out == null || out.isEmpty()) return out;
        try {
            Object aq = Nv109.field(PS, AQ_ROW);
            if (aq == null) return out;
            int at = -1;
            for (int i = 0; i < out.size(); i++) {
                Object o = out.get(i);
                if (rows != null && rows.contains(o)) return out;   // never twice
                if (o instanceof Material3SettingsItem && ((Material3SettingsItem) o).title == aq) at = i;
            }
            if (at < 0) return out;
            // 1.10 vc47: the section lives in Volume Suara & Equalizer (Nv147Aq) -> here the old row is only removed (never doubled)
            ArrayList<Object> r = new ArrayList<Object>(out);
            r.remove(at);
            return r;
        } catch (Throwable t) { Log.w(TAG, "rows", t); return out; }
    }

    static Function2 text(final String key) {
        return new Function2() { public Object invoke(Object c, Object i) { com.novarion.app.nvc.NvC.text(t(key), (Composer) c); return Unit.INSTANCE; } };
    }

    interface Desc { String get(); }

    static Function2 live(final Desc d) {
        return new Function2() {
            public Object invoke(Object c, Object i) {
                try { VER.getFloatValue(); } catch (Throwable ignored) {}
                String s;
                try { s = d.get(); } catch (Throwable t) { s = ""; }
                com.novarion.app.nvc.NvC.text(s, (Composer) c);
                return Unit.INSTANCE;
            }
        };
    }

    static Function0 click(final Runnable r) {
        return new Function0() { public Object invoke() { try { r.run(); } catch (Throwable t) { Log.w(TAG, "click", t); } return Unit.INSTANCE; } };
    }

    static final int K_WIFI_ROW = 0, K_CELL_ROW = 1, K_SP_ROW = 2, K_SRC_ROW = 3;

    static List<Object> buildRows() {
        Context c = app();
        List<Object> l = new ArrayList<Object>();
        l.add(new Material3SettingsItem(icon(c, K_WIFI_ROW), text("aq146_wifi"), live(new Desc() { public String get() {
            return t("aq146_sec") + " · " + shortDesc(tier(false));
        } }), trailing(K_WIFI_ROW), false, false, true, click(new Runnable() { public void run() { open(false); } }), 0));
        l.add(new Material3SettingsItem(icon(c, K_CELL_ROW), text("aq146_cell"), live(new Desc() { public String get() {
            return t("aq146_sec") + " · " + shortDesc(tier(true));
        } }), trailing(K_CELL_ROW), false, false, true, click(new Runnable() { public void run() { open(true); } }), 0));
        l.add(new Material3SettingsItem(icon(c, K_SP_ROW), text("aq146_sp"), live(new Desc() { public String get() {
            return spatialState();
        } }), trailing(K_SP_ROW), false, false, true, click(new Runnable() { public void run() { setSpatial(!spatial()); } }), 0));
        return l;
    }

    // ---- trailing: one AndroidView per row (same call on every composition; the view refreshes itself)
    static ComposableLambdaImpl trailing(final int kind) {
        final Function1 factory = new Function1() { public Object invoke(Object o) { return trailView((Context) o, kind); } };
        final Function1 update = new Function1() {
            public Object invoke(Object o) {
                try { VER.getFloatValue(); } catch (Throwable ignored) {}   // snapshot read -> re-run after a change
                try { refresh((View) o); } catch (Throwable ignored) {}
                return Unit.INSTANCE;
            }
        };
        return new ComposableLambdaImpl(true, 0x4e5a1460 + kind, new Function2() {
            public Object invoke(Object composer, Object flags) {
                AndroidView_androidKt.AndroidView(factory, androidx.compose.ui.Modifier$Companion.$$INSTANCE, update, (Composer) composer, 0, 0);
                return Unit.INSTANCE;
            }
        });
    }

    static final class Trail extends LinearLayout {
        final int kind;
        TextView badge, value;
        Sw sw;
        ConnectivityManager.NetworkCallback cb;
        Trail(Context c, int kind) { super(c); this.kind = kind; }
        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            refresh(this);
            if (kind == K_SP_ROW || cb != null) return;
            try {
                ConnectivityManager cm = (ConnectivityManager) getContext().getSystemService(Context.CONNECTIVITY_SERVICE);
                cb = new ConnectivityManager.NetworkCallback() {
                    @Override public void onCapabilitiesChanged(Network n, NetworkCapabilities nc) { post(); }
                    @Override public void onLost(Network n) { post(); }
                    void post() { Trail.this.post(new Runnable() { public void run() { refresh(Trail.this); } }); }
                };
                cm.registerDefaultNetworkCallback(cb);
            } catch (Throwable t) { cb = null; }
        }
        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            if (cb != null) {
                try { ((ConnectivityManager) getContext().getSystemService(Context.CONNECTIVITY_SERVICE)).unregisterNetworkCallback(cb); } catch (Throwable ignored) {}
                cb = null;
            }
        }
    }

    static View trailView(Context c, final int kind) {
        Nv120.Th th = Nv120.th(c);
        Trail v = new Trail(c, kind);
        v.setOrientation(LinearLayout.HORIZONTAL);
        v.setGravity(Gravity.CENTER_VERTICAL);
        if (kind == K_SP_ROW) {
            v.sw = new Sw(c);
            v.addView(v.sw, new LinearLayout.LayoutParams(Nv120.dp(c, 46), Nv120.dp(c, 28)));
            v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { setSpatial(!spatial()); } });
        } else {
            v.badge = Nv120.one(c, t("aq146_inuse"), 10.5f, th.fg, true);
            v.badge.setLetterSpacing(0.06f);
            v.badge.setPadding(Nv120.dp(c, 7), Nv120.dp(c, 2), Nv120.dp(c, 7), Nv120.dp(c, 2));
            v.badge.setBackground(Nv120.box(th.card2, Nv120.dp(c, 7), 0, 0));
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2);
            bl.rightMargin = Nv120.dp(c, 8);
            v.addView(v.badge, bl);
            v.value = Nv120.one(c, "", 15f, th.fg2, false);
            v.addView(v.value);
            Chev ch = new Chev(c, th.fg2);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(Nv120.dp(c, 18), Nv120.dp(c, 18));
            cl.leftMargin = Nv120.dp(c, 4);
            v.addView(ch, cl);
            v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { open(kind == K_CELL_ROW); } });
        }
        refresh(v);
        return v;
    }

    static void refresh(View o) {
        if (!(o instanceof Trail)) return;
        Trail v = (Trail) o;
        Context c = v.getContext();
        if (v.kind == K_SP_ROW) {
            if (v.sw != null) v.sw.set(spatial(), Nv120.th(c));
            return;
        }
        boolean cell = v.kind == K_CELL_ROW;
        if (v.value != null) v.value.setText(name(tier(cell)));
        if (v.badge != null) v.badge.setVisibility(onCell(c) == cell ? View.VISIBLE : View.GONE);
    }

    /** Small pill switch (drawn, theme accent). */
    static final class Sw extends View {
        boolean on; int acc = 0xFF8A5CFF, off = 0x55888888, knob = 0xFFFFFFFF;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        Sw(Context c) { super(c); }
        void set(boolean v, Nv120.Th th) { on = v; acc = th.acc; off = Nv120.alpha(th.fg2, 0x66); invalidate(); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), pad = h * 0.08f;
            r.set(pad, pad, w - pad, h - pad);
            p.setStyle(Paint.Style.FILL);
            p.setColor(on ? acc : off);
            c.drawRoundRect(r, r.height() / 2, r.height() / 2, p);
            float kr = r.height() / 2 - h * 0.09f;
            float cx = on ? r.right - r.height() / 2 : r.left + r.height() / 2;
            p.setColor(knob);
            p.setShadowLayer(h * 0.06f, 0, h * 0.02f, 0x40000000);
            c.drawCircle(cx, h / 2, kr, p);
            p.clearShadowLayer();
        }
    }

    static final class Chev extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();
        Chev(Context c, int col) { super(c); p.setColor(col); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            p.setStrokeWidth(w * 0.11f);
            path.reset();
            path.moveTo(w * 0.38f, h * 0.22f); path.lineTo(w * 0.66f, h * 0.5f); path.lineTo(w * 0.38f, h * 0.78f);
            c.drawPath(path, p);
        }
    }

    static final class Check extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();
        Check(Context c, int col) { super(c); p.setColor(col); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            p.setStrokeWidth(w * 0.09f);
            path.reset();
            path.moveTo(w * 0.18f, h * 0.54f); path.lineTo(w * 0.42f, h * 0.76f); path.lineTo(w * 0.84f, h * 0.26f);
            c.drawPath(path, p);
        }
    }

    static final class Back extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();
        int fill, col;
        Back(Context c, int fill, int col) { super(c); this.fill = fill; this.col = col; }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            p.setStyle(Paint.Style.FILL); p.setColor(fill);
            c.drawCircle(w / 2, h / 2, Math.min(w, h) / 2, p);
            p.setStyle(Paint.Style.STROKE); p.setColor(col); p.setStrokeWidth(w * 0.06f);
            p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
            path.reset();
            path.moveTo(w * 0.56f, h * 0.32f); path.lineTo(w * 0.40f, h * 0.5f); path.lineTo(w * 0.56f, h * 0.68f);
            c.drawPath(path, p);
        }
    }

    /**
     * 317 Nova: animasi Extreme dan Impossible TIDAK sama.
     * Extreme = equalizer cyan/mint (bar vertikal naik-turun + sapuan cahaya diagonal).
     * Impossible = cincin orbit emas berputar berlawanan arah + titik orbit + berlian tengah.
     * Animasi antarmuka Penuh bergerak penuh, Dikurangi lambat/kecil, Mati/Efisien diam (frame akhir tetap terbaca).
     */
    static final class TierFx extends View {
        final int tier;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        final Path path = new Path();
        boolean attached;
        TierFx(Context c, int tier) { super(c); this.tier = tier; setContentDescription(name(tier)); }
        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); attached = true; invalidate(); }
        @Override protected void onDetachedFromWindow() { attached = false; super.onDetachedFromWindow(); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            int motion = 0;
            try { motion = Nv157Mode.efisien() ? 2 : Nv174Ui.motionMode(); } catch (Throwable ignored) {}
            long now = SystemClock.uptimeMillis();
            double t = motion == 2 ? 0.85 : now / (motion == 1 ? 2600.0 : 1150.0);   // putaran fase
            float amp = motion == 2 ? 0f : motion == 1 ? 0.45f : 1f;
            if (tier == Nv146AqPure.EXTREME) {
                // Extreme: 7 bar equalizer cyan -> mint, fase bergeser kiri ke kanan
                int bars = 7;
                float bw = w * 0.085f, gap = w * 0.045f;
                float x0 = (w - (bars * bw + (bars - 1) * gap)) / 2f;
                float mid = h * 0.54f;
                for (int i = 0; i < bars; i++) {
                    double ph = t * Math.PI * 2 + i * 0.85;
                    float env = 0.34f + 0.30f * (float) Math.sin(i / (bars - 1.0) * Math.PI);
                    float bh = h * (env + amp * 0.20f * (float) Math.sin(ph));
                    bh = Math.max(h * 0.10f, Math.min(h * 0.86f, bh));
                    int col = i < 3 ? 0xFF35D6FF : i < 5 ? 0xFF2FF2C4 : 0xFF8FF7FF;
                    p.setStyle(Paint.Style.FILL); p.setColor(col);
                    p.setShadowLayer(h * 0.05f, 0, 0, 0x8835D6FF);
                    float x = x0 + i * (bw + gap);
                    r.set(x, mid - bh / 2, x + bw, mid + bh / 2);
                    c.drawRoundRect(r, bw / 2, bw / 2, p);
                }
                p.clearShadowLayer();
                // sapuan cahaya diagonal melintasi bar
                float sx = (float) ((t % 1.0) * (w * 1.5) - w * 0.25);
                p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(Math.max(1f, w * 0.035f)); p.setColor(0xCCFFFFFF);
                c.drawLine(sx, h * 0.88f, sx + w * 0.30f, h * 0.12f, p);
            } else {
                // Impossible: cincin orbit emas + icy white berputar berlawanan, titik orbit, berlian tengah
                float cx = w / 2, cy = h / 2, rad = Math.min(w, h) * 0.40f;
                float rot = (float) (t * 360.0);
                p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(Math.max(1.2f, w * 0.055f)); p.setColor(0xFFFFC94D);
                p.setShadowLayer(h * 0.05f, 0, 0, 0x88FFB300);
                r.set(cx - rad, cy - rad, cx + rad, cy + rad);
                c.drawArc(r, -90 + rot, 245, false, p);
                p.setStrokeWidth(Math.max(1f, w * 0.04f)); p.setColor(0xFFEAF7FF);
                float rad2 = rad * 0.68f;
                r.set(cx - rad2, cy - rad2, cx + rad2, cy + rad2);
                c.drawArc(r, 90 - rot * 1.35f, 205, false, p);
                p.clearShadowLayer();
                // tiga titik orbit pada cincin luar
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 3; i++) {
                    double a = Math.toRadians(rot + i * 120);
                    p.setColor(i == 0 ? 0xFFFFE29A : 0xFFBFEFFF);
                    c.drawCircle(cx + (float) Math.cos(a) * rad, cy + (float) Math.sin(a) * rad, w * (i == 0 ? 0.055f : 0.04f), p);
                }
                // berlian tengah berdenyut pelan
                float ds = rad * (0.34f + amp * 0.05f * (float) Math.sin(t * Math.PI * 2));
                path.reset();
                path.moveTo(cx, cy - ds); path.lineTo(cx + ds * 0.72f, cy); path.lineTo(cx, cy + ds); path.lineTo(cx - ds * 0.72f, cy); path.close();
                p.setColor(0xFFFFD166);
                c.drawPath(path, p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(cx, cy, Math.max(1f, w * 0.028f), p);
            }
            if (attached && motion < 2 && getVisibility() == VISIBLE) postInvalidateDelayed(motion == 1 ? 66 : 33);
        }
    }

    // ---- icons (own line icons drawn white; Material3SettingsItemRow tints them like the other icons)
    private static final Painter[] ICONS = new Painter[3];

    static Painter icon(Context c, int kind) {
        Painter p = ICONS[kind];
        if (p != null) return p;
        try {
            int s = 96;
            Bitmap b = iconBitmap(kind, s);
            p = new androidx.compose.ui.graphics.painter.BitmapPainter(new androidx.compose.ui.graphics.AndroidImageBitmap(b), ((long) s << 32) | s);
            ICONS[kind] = p;
            return p;
        } catch (Throwable t) { Log.w(TAG, "icon", t); return null; }
    }

    static Bitmap iconBitmap(int kind, int s) {
        Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFFFFFFFF);
        p.setStrokeCap(Paint.Cap.ROUND);
        float u = s / 24f;
        if (kind == K_WIFI_ROW) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.1f * u);
            float cx = 12 * u, cy = 19.2f * u;
            for (int i = 1; i <= 3; i++) {
                float r = (4.6f * i) * u;
                c.drawArc(new RectF(cx - r, cy - r, cx + r, cy + r), 225, 90, false, p);
            }
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(cx, cy, 1.7f * u, p);
        } else if (kind == K_CELL_ROW) {
            p.setStyle(Paint.Style.FILL);
            float bw = 3.2f * u, gap = 1.6f * u, x = 3.4f * u, base = 20f * u;
            float[] hs = {4.5f, 8f, 11.5f, 15f};
            for (float hh : hs) {
                c.drawRoundRect(new RectF(x, base - hh * u, x + bw, base), 1.0f * u, 1.0f * u, p);
                x += bw + gap;
            }
        } else if (kind == K_SRC_ROW) {
            // 1.23 vc23: "Lagu ini" source line — disc with a play wedge (own mark)
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.9f * u);
            c.drawCircle(12 * u, 12 * u, 8.6f * u, p);
            p.setStrokeWidth(1.2f * u); p.setAlpha(150);
            c.drawCircle(12 * u, 12 * u, 5.4f * u, p);
            p.setAlpha(255); p.setStyle(Paint.Style.FILL);
            Path w = new Path();
            w.moveTo(10.4f * u, 9.2f * u); w.lineTo(15.2f * u, 12f * u); w.lineTo(10.4f * u, 14.8f * u); w.close();
            c.drawPath(w, p);
        } else {
            // Suara Spasial: listener dot with sound waves on both sides + an orbit ring (own mark)
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(12 * u, 12 * u, 2.3f * u, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.9f * u);
            for (int i = 1; i <= 2; i++) {
                float r = (3.6f + 3.4f * i) * u;
                RectF o = new RectF(12 * u - r, 12 * u - r, 12 * u + r, 12 * u + r);
                c.drawArc(o, 140, 80, false, p);
                c.drawArc(o, -40, 80, false, p);
            }
            p.setStrokeWidth(1.2f * u);
            p.setAlpha(150);
            c.drawOval(new RectF(4.2f * u, 9.6f * u, 19.8f * u, 14.4f * u), p);
        }
        return b;
    }

    // ================================================================== 3-tier page (BitChord-style, themed)
    static long lastOpen;

    static void open(final boolean cell) { open(null, cell); }

    /** 1.10 vc47: the activity of the caller (NvSound dialog) first, NvCtx.activity() as fallback. */
    static void open(Activity from, final boolean cell) {
        long now = SystemClock.uptimeMillis();
        if (now - lastOpen < 600) return;
        lastOpen = now;
        Activity a0 = from;
        if (a0 == null || a0.isFinishing()) a0 = NvCtx.activity();
        final Activity a = a0;
        if (a == null) return;
        final Nv120.Th th = Nv120.th(a);
        final Nv120Pg d = new Nv120Pg(a, th);
        d.setContentView(page(a, th, cell, d));
        // 1.11 vc48 task 7: called from the EQ screen (a Dialog window over the activity) -> own window on top of it
        if (Nv148AqPure.aboveCaller(from != null)) d.showAbove(); else d.show();
    }

    static View page(final Activity a, final Nv120.Th th, final boolean cell, final Nv120Pg d) {
        ScrollView sc = new ScrollView(a);
        sc.setFillViewport(true);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        int pad = Nv120.dp(a, 18);
        col.setPadding(pad, Nv120.dp(a, 10), pad, Nv120.dp(a, 24));
        sc.addView(col, new FrameLayout.LayoutParams(-1, -2));

        Back back = new Back(a, th.card, th.fg);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignored) {} } });
        back.setContentDescription("Back");
        col.addView(back, new LinearLayout.LayoutParams(Nv120.dp(a, 52), Nv120.dp(a, 52)));

        TextView title = Nv120.tv(a, t(cell ? "aq146_cell" : "aq146_wifi"), 32f, th.fg, true);
        title.setPadding(Nv120.dp(a, 4), Nv120.dp(a, 22), 0, Nv120.dp(a, 18));
        col.addView(title);

        final LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Nv120.box(th.card, Nv120.dp(a, 22), 0, 0));
        card.setClipToOutline(true);
        col.addView(card, new LinearLayout.LayoutParams(-1, -2));

        final int[] order = {Nv146AqPure.MEDIUM, Nv146AqPure.HIGH, Nv146AqPure.ULTRA, Nv146AqPure.EXTREME, Nv146AqPure.IMPOSSIBLE};   // 315
        final Check[] checks = new Check[order.length];
        for (int i = 0; i < order.length; i++) {
            final int tier = order[i];
            if (i > 0) {
                View div = new View(a);
                div.setBackgroundColor(th.line);
                LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, Math.max(1, Nv120.dp(a, 0.7f)));
                dl.leftMargin = Nv120.dp(a, 20);
                card.addView(div, dl);
            }
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Nv120.dp(a, 20), Nv120.dp(a, 14), Nv120.dp(a, 18), Nv120.dp(a, 14));
            row.setMinimumHeight(Nv120.dp(a, 64));
            LinearLayout tx = new LinearLayout(a);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.addView(Nv120.one(a, name(tier), 17f, th.fg, false));
            TextView sub = Nv120.tv(a, desc(tier), 13.5f, th.fg2, false);
            sub.setPadding(0, Nv120.dp(a, 2), 0, 0);
            tx.addView(sub);
            row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            if (tier >= Nv146AqPure.EXTREME) {   // 317: animasi Extreme != Impossible, terlihat di barisnya
                TierFx fx = new TierFx(a, tier);
                LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(Nv120.dp(a, 46), Nv120.dp(a, 46));
                fl.leftMargin = Nv120.dp(a, 8);
                row.addView(fx, fl);
            }
            Check ck = new Check(a, th.accFg);
            checks[i] = ck;
            LinearLayout.LayoutParams kl = new LinearLayout.LayoutParams(Nv120.dp(a, 24), Nv120.dp(a, 24));
            kl.leftMargin = Nv120.dp(a, 12);
            row.addView(ck, kl);
            row.setBackground(Nv120Pl.ripple(a));
            row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                setTier(cell, tier);
                mark(checks, order, tier(cell));
            } });
            card.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }
        mark(checks, order, tier(cell));

        TextView foot = Nv120.tv(a, t(cell ? "aq146_foot_cell" : "aq146_foot_wifi"), 14f, th.fg2, false);
        foot.setPadding(Nv120.dp(a, 6), Nv120.dp(a, 10), Nv120.dp(a, 6), 0);
        col.addView(foot);
        TextView note = Nv120.tv(a, t("aq152_note"), 12.5f, Nv120.alpha(th.fg2, 0xB0), false);
        note.setPadding(Nv120.dp(a, 6), Nv120.dp(a, 14), Nv120.dp(a, 6), 0);
        col.addView(note);
        TextView note315 = Nv120.tv(a, t("aq315_note"), 12.5f, Nv120.alpha(th.fg2, 0xB0), false);
        note315.setPadding(Nv120.dp(a, 6), Nv120.dp(a, 10), Nv120.dp(a, 6), 0);
        col.addView(note315);
        return sc;
    }

    static void mark(Check[] checks, int[] order, int sel) {
        for (int i = 0; i < checks.length; i++) if (checks[i] != null) checks[i].setVisibility(order[i] == sel ? View.VISIBLE : View.INVISIBLE);
    }
}
