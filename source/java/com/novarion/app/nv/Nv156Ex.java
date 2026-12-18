package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.media.MediaFormat;
import android.os.Build;
import android.util.Log;
import android.util.Range;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.23 r5 (worker ex, item 11): "Pengaturan ekspor" sheet shown before every MP4 export
 * (Video/Template editor Nv122Ed/Nv122Lv, Poster hidup MP4 Nv131Poster, old lyric video Nv121Ed).
 * Resolusi 720p/1080p/2K/4K · FPS 24/30/45/60/120 · Bitrate 7/12/15/20 Mbps, live size estimate, remembered choice,
 * options the phone's H.264 encoder can't do dimmed with a reason. Free, no lock.
 *
 * Interface for editors (all public, called from own Java):
 *   Pick p = Nv156Ex.gate(activity, durMs, baseW, baseH, hasAudio, again);  if (p == null) return;
 *     - first call shows the sheet and returns null; "Ekspor" re-runs `again` on the main thread, and that call
 *       returns the chosen Pick (one-shot), so the editor's export() continues unchanged.
 *   in the export job (worker thread):  Nv156Ex.use(p);  Nv121Export.run(ctx, out, p.w, p.h, ...)
 *     - frames must be rendered at p.w x p.h (all renderers are size-relative); Nv121Export reads fps/bitrate from
 *       the Pick and falls back to a lower setting automatically if the encoder still refuses (toast tells the user).
 *   Frame code that needs the frame rate: Nv121Export.fps() (valid on the export thread while run() is active).
 */
public final class Nv156Ex {
    static final String TAG = "Nv156Ex";
    private Nv156Ex() {}

    static {
        Nv105T.p("ex156_title", "Export settings", "Pengaturan ekspor", "Paramètres d'export", "Exportálási beállítások", "書き出し設定", "匯出設定");
        Nv105T.p("ex156_go", "Export", "Ekspor", "Exporter", "Exportálás", "書き出す", "匯出");
        Nv105T.p("ex156_res", "Resolution", "Resolusi", "Résolution", "Felbontás", "解像度", "解析度");
        Nv105T.p("ex156_fps", "Frame rate (FPS)", "Kecepatan bingkai (FPS)", "Images par seconde (FPS)", "Képkockasebesség (FPS)", "フレームレート (FPS)", "影格速率 (FPS)");
        Nv105T.p("ex156_br", "Bitrate (Mbps)", "Bitrate (Mbps)", "Débit (Mbit/s)", "Bitráta (Mbps)", "ビットレート (Mbps)", "位元速率 (Mbps)");
        Nv105T.p("ex156_px", "%1$d × %2$d px", "%1$d × %2$d px", "%1$d × %2$d px", "%1$d × %2$d px", "%1$d × %2$d px", "%1$d × %2$d 像素");
        Nv105T.p("ex156_f24", "Cinematic look", "Kesan sinematik", "Rendu cinéma", "Filmes hatás", "映画のような質感", "電影質感");
        Nv105T.p("ex156_f30", "Standard", "Standar", "Standard", "Normál", "標準", "標準");
        Nv105T.p("ex156_f60", "Smoother motion", "Gerakan lebih halus", "Mouvements plus fluides", "Simább mozgás", "より滑らかな動き", "動作更流暢");
        Nv105T.p("ex156_f120", "Very smooth · export takes longer", "Sangat halus · ekspor lebih lama", "Très fluide · export plus long", "Nagyon sima · lassabb exportálás", "非常に滑らか・書き出しに時間がかかります", "非常流暢 · 匯出較久");
        Nv105T.p("ex156_bh", "Higher = sharper, bigger file", "Lebih tinggi = lebih tajam, file lebih besar", "Plus haut = plus net, fichier plus lourd", "Magasabb = élesebb, nagyobb fájl", "高いほど鮮明・ファイルが大きくなります", "越高越清晰，檔案越大");
        Nv105T.p("ex156_size", "Estimated file size: %s", "Perkiraan ukuran file: %s", "Taille estimée du fichier : %s", "Becsült fájlméret: %s", "推定ファイルサイズ：%s", "預估檔案大小：%s");
        Nv105T.p("ex156_dec", ".", ",", ",", ",", ".", ".");
        Nv105T.p("ex156_r_size", "%s: not supported by this phone's video encoder", "%s: tidak didukung encoder video ponsel ini",
                "%s : non pris en charge par l'encodeur vidéo de ce téléphone", "%s: a telefon videókódolója nem támogatja", "%s：この端末の動画エンコーダーは非対応です", "%s：此手機的影片編碼器不支援");
        Nv105T.p("ex156_r_mem", "%s: not enough app memory on this phone", "%s: memori aplikasi di ponsel ini tidak cukup",
                "%s : mémoire de l'appli insuffisante sur ce téléphone", "%s: nincs elég alkalmazásmemória ezen a telefonon", "%s：この端末ではアプリのメモリが足りません", "%s：此手機的應用程式記憶體不足");
        Nv105T.p("ex156_r_fps", "%1$d FPS not supported at %2$s", "%1$d FPS tidak didukung di %2$s", "%1$d FPS non pris en charge en %2$s", "%1$d FPS nem támogatott %2$s felbontásban", "%2$s では %1$d FPS に非対応", "%2$s 不支援 %1$d FPS");
        Nv105T.p("ex156_r_fpsm", "%1$d FPS not supported at %2$s (max %3$d FPS)", "%1$d FPS tidak didukung di %2$s (maks %3$d FPS)", "%1$d FPS non pris en charge en %2$s (max %3$d FPS)", "%1$d FPS nem támogatott %2$s felbontásban (max. %3$d FPS)", "%2$s では %1$d FPS に非対応（最大 %3$d FPS）", "%2$s 不支援 %1$d FPS（最高 %3$d FPS）");
        Nv105T.p("ex156_r_br", "%1$d Mbps not supported at %2$s", "%1$d Mbps tidak didukung di %2$s", "%1$d Mbit/s non pris en charge en %2$s", "%1$d Mbps nem támogatott %2$s felbontásban", "%2$s では %1$d Mbps に非対応", "%2$s 不支援 %1$d Mbps");
        Nv105T.p("ex156_r_brm", "%1$d Mbps not supported at %2$s (max %3$d Mbps)", "%1$d Mbps tidak didukung di %2$s (maks %3$d Mbps)", "%1$d Mbit/s non pris en charge en %2$s (max %3$d Mbit/s)", "%1$d Mbps nem támogatott %2$s felbontásban (max. %3$d Mbps)", "%2$s では %1$d Mbps に非対応（最大 %3$d Mbps）", "%2$s 不支援 %1$d Mbps（最高 %3$d Mbps）");
        Nv105T.p("ex156_adj", "Your last choice was adjusted to what this phone can export", "Pilihan terakhir disesuaikan dengan kemampuan ponsel ini",
                "Votre dernier choix a été adapté aux capacités de ce téléphone", "Az utolsó választás a telefon képességeihez igazítva", "前回の設定をこの端末で書き出せる内容に調整しました", "已依此手機的能力調整上次的選擇");
        Nv105T.p("ex156_fb", "This phone couldn't export %1$s, so it was exported at %2$s", "Ponsel ini tidak bisa mengekspor %1$s, jadi diekspor dengan %2$s",
                "Ce téléphone ne pouvait pas exporter en %1$s, export en %2$s", "A telefon nem tudott %1$s beállítással exportálni, ezért %2$s lett", "この端末では %1$s で書き出せないため、%2$s で書き出しました", "此手機無法以 %1$s 匯出，已改用 %2$s 匯出");
        // 303: toggle opsional "Siap TikTok (OBX)" (hanya sheet Buat Proyek Video, bawaan mati)
        Nv105T.p("ex303_obx", "TikTok-ready (OBX)", "Siap TikTok (OBX)", "Prêt pour TikTok (OBX)", "TikTokra kész (OBX)", "TikTok向け（OBX）", "TikTok 就緒（OBX）");
        Nv105T.p("ex303_obx_s", "Patches the MP4 container after export (1080p60 recommended) so TikTok may keep the original quality. Not guaranteed — TikTok can still compress the upload.",
                "Menambal container MP4 setelah ekspor (disarankan 1080p60) supaya TikTok mungkin mempertahankan kualitas asli. Tidak dijamin — TikTok tetap bisa mengompres unggahan.",
                "Modifie le conteneur MP4 après l'export (1080p60 recommandé) pour que TikTok conserve peut-être la qualité d'origine. Sans garantie : TikTok peut toujours compresser l'envoi.",
                "Exportálás után módosítja az MP4-konténert (ajánlott: 1080p60), hogy a TikTok esetleg megőrizze az eredeti minőséget. Nem garantált — a TikTok továbbra is tömörítheti a feltöltést.",
                "書き出し後にMP4コンテナを調整します（1080p60推奨）。TikTokが元の画質を保つ可能性がありますが、保証はありません。圧縮される場合があります。",
                "匯出後調整 MP4 容器（建議 1080p60），讓 TikTok 有機會保留原始畫質。不保證——TikTok 仍可能壓縮上傳的影片。");
        Nv105T.p("ex303_obx_fail", "OBX patch failed — the original export was kept", "Tambalan OBX gagal — hasil ekspor asli tetap disimpan",
                "Échec du patch OBX — l'export d'origine est conservé", "Az OBX-javítás nem sikerült — az eredeti export megmaradt",
                "OBXパッチに失敗しました。元の書き出しを保持しました", "OBX 修補失敗——已保留原始匯出檔案");
        // 304: preset tujuan WhatsApp Status + Instagram (saling eksklusif dengan OBX, bawaan tanpa preset)
        Nv105T.p("ex304_title", "Destination preset (optional)", "Preset tujuan (opsional)", "Préréglage de destination (facultatif)",
                "Cél-előbeállítás (opcionális)", "投稿先プリセット（任意）", "目的地預設（可選）");
        Nv105T.p("ex304_none", "No preset", "Tanpa preset", "Aucun préréglage", "Nincs előbeállítás", "プリセットなし", "無預設");
        Nv105T.p("ex304_none_s", "Manual settings as usual.", "Pengaturan manual seperti biasa.", "Réglages manuels habituels.",
                "Kézi beállítások a szokásos módon.", "通常どおり手動設定です。", "照常手動設定。");
        Nv105T.p("ex304_wa", "WhatsApp Status", "WhatsApp Status", "Statut WhatsApp", "WhatsApp-státusz", "WhatsApp ステータス", "WhatsApp 狀態");
        Nv105T.p("ex304_wa_s", "720×1280 · 30 FPS · max 1.3 Mbps · max 90 seconds. Helps WhatsApp keep quality, but WhatsApp can still compress — not guaranteed lossless.",
                "720×1280 · 30 FPS · maks 1,3 Mbps · maks 90 detik. Membantu WhatsApp mempertahankan kualitas, tapi WhatsApp tetap bisa mengompres — tidak dijamin lossless.",
                "720×1280 · 30 FPS · max 1,3 Mbit/s · max 90 secondes. Aide WhatsApp à garder la qualité, mais WhatsApp peut toujours compresser : sans garantie lossless.",
                "720×1280 · 30 FPS · max. 1,3 Mbps · max. 90 másodperc. Segít megőrizni a minőséget, de a WhatsApp továbbra is tömöríthet — a veszteségmentesség nem garantált.",
                "720×1280・30 FPS・最大1.3 Mbps・最大90秒。画質維持に役立ちますが、WhatsAppで圧縮される場合があり、ロスレスは保証されません。",
                "720×1280 · 30 FPS · 最高 1.3 Mbps · 最長 90 秒。有助保留畫質，但 WhatsApp 仍可能壓縮——不保證無損。");
        Nv105T.p("ex304_ig", "Instagram", "Instagram", "Instagram", "Instagram", "Instagram", "Instagram");
        Nv105T.p("ex304_ig_s", "1080×1920 · H.264 · 20 Mbps. Helps Instagram keep quality, but Instagram can still compress — not guaranteed lossless.",
                "1080×1920 · H.264 · 20 Mbps. Membantu Instagram mempertahankan kualitas, tapi Instagram tetap bisa mengompres — tidak dijamin lossless.",
                "1080×1920 · H.264 · 20 Mbit/s. Aide Instagram à garder la qualité, mais Instagram peut toujours compresser : sans garantie lossless.",
                "1080×1920 · H.264 · 20 Mbps. Segít megőrizni a minőséget, de az Instagram továbbra is tömöríthet — a veszteségmentesség nem garantált.",
                "1080×1920・H.264・20 Mbps。画質維持に役立ちますが、Instagramで圧縮される場合があり、ロスレスは保証されません。",
                "1080×1920 · H.264 · 20 Mbps。有助保留畫質，但 Instagram 仍可能壓縮——不保證無損。");
        Nv105T.p("ex304_wa_cut", "This project is %1$d seconds: the export is cut to the first 90 seconds. The project itself is not changed.",
                "Proyek ini %1$d detik: ekspor dipotong ke 90 detik pertama. Proyeknya sendiri tidak diubah.",
                "Ce projet dure %1$d secondes : l'export est coupé aux 90 premières secondes. Le projet lui-même n'est pas modifié.",
                "Ez a projekt %1$d másodperces: az export az első 90 másodpercre vágódik. Maga a projekt nem változik.",
                "このプロジェクトは%1$d秒です。書き出しは最初の90秒に切り取られます。プロジェクト自体は変更されません。",
                "此專案長 %1$d 秒：匯出將裁切為前 90 秒。專案本身不會被更改。");
        Nv105T.p("ex304_brp", "%s Mbps · preset", "%s Mbps · preset", "%s Mbit/s · préréglage", "%s Mbps · előbeállítás",
                "%s Mbps・プリセット", "%s Mbps · 預設");
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }

    // ------------------------------------------------------------------ the chosen setting
    /** Chosen export setting: output size (frames are rendered at w x h), fps, bitrate; base = the editor canvas size. */
    public static final class Pick {
        public final int w, h, fps, bps, baseW, baseH;
        public final Nv156ExPure.Sel sel;
        public final boolean real;
        public final boolean obx;   // 303: patch OBX setelah ekspor (Nv303Obx), hanya Buat Proyek Video
        public final int preset;    // 304: Nv304PresetPure.NONE/OBX/WA/IG (saling eksklusif)
        public final boolean exact; // 304: w/h eksak preset (WA 720x1280 / IG 1080x1920), bukan aspek proyek
        public final long maxDurMs; // 304: batas durasi ekspor preset (WA 90 dtk); 0 = tanpa batas
        Pick(Nv156ExPure.Sel s, int baseW, int baseH, boolean real) { this(s, baseW, baseH, real, false); }
        Pick(Nv156ExPure.Sel s, int baseW, int baseH, boolean real, boolean obx) {
            this(s, baseW, baseH, real, obx ? Nv304PresetPure.OBX : Nv304PresetPure.NONE, false);
        }
        Pick(Nv156ExPure.Sel s, int baseW, int baseH, boolean real, int preset, boolean exact) {
            this.sel = s.copy(); this.baseW = baseW; this.baseH = baseH; this.real = real;
            this.preset = Nv304PresetPure.valid(preset) ? preset : Nv304PresetPure.NONE;
            this.obx = this.preset == Nv304PresetPure.OBX;
            int[] ex = exact ? Nv304PresetPure.exactSize(this.preset) : null;
            this.exact = ex != null;
            int[] wh = ex != null ? ex : Nv156ExPure.size(baseW, baseH, Nv156ExPure.RES[s.r], 2);
            w = wh[0]; h = wh[1]; fps = s.fps(); bps = s.bps();
            maxDurMs = Nv304PresetPure.maxDurMs(this.preset);
        }
    }
    /** Placeholder for non-MP4 exports (still / GIF) so callers can keep one code path; never passed to use(). */
    public static final Pick NONE = new Pick(new Nv156ExPure.Sel(), 1080, 1920, false);

    static Pick pending;
    static final ThreadLocal<Pick> CUR = new ThreadLocal<Pick>();

    /** Export thread: the next Nv121Export.run on this thread uses p. */
    public static void use(Pick p) { if (p != null && p.real) CUR.set(p); else CUR.remove(); }
    /** Nv121Export: takes (and clears) the setting of this thread; null = legacy (30 FPS, old bitrate). */
    static Pick take() { Pick p = CUR.get(); CUR.remove(); return p; }

    /** Human label "4K · 60 FPS · 20 Mbps" (304: override preset mis. "720p · 30 FPS · 1.3 Mbps"). */
    static String label(Nv156ExPure.Sel s) {
        String br = s.bpsX > 0 ? bpsText(s.bpsX, '.') : String.valueOf(Nv156ExPure.MBPS[s.b]);
        return Nv156ExPure.RES_LABEL[s.r] + " · " + Nv156ExPure.FPS[s.f] + " FPS · " + br + " Mbps";
    }
    /** Bitrate bps -> teks Mbps ringkas ("1,3" / "20") dengan pemisah desimal bahasa. */
    static String bpsText(int bps, char dec) {
        int whole = bps / 1000000, tenth = (bps % 1000000) / 100000;
        return tenth == 0 ? String.valueOf(whole) : whole + "" + dec + tenth;
    }

    // ------------------------------------------------------------------ encoder capabilities
    static final class Enc { String name; MediaCodecInfo.VideoCapabilities vc; boolean hw; }
    static volatile List<Enc> encs;

    /** H.264 encoders, hardware first (same preference MediaCodec.createEncoderByType uses: list order). */
    static List<Enc> encoders() {
        List<Enc> l = encs;
        if (l != null) return l;
        List<Enc> hw = new ArrayList<Enc>(), sw = new ArrayList<Enc>();
        try {
            for (MediaCodecInfo ci : new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()) {
                if (!ci.isEncoder()) continue;
                boolean avc = false;
                for (String ty : ci.getSupportedTypes()) if (MediaFormat.MIMETYPE_VIDEO_AVC.equalsIgnoreCase(ty)) avc = true;
                if (!avc) continue;
                if (Build.VERSION.SDK_INT >= 29 && ci.isAlias()) continue;
                Enc e = new Enc();
                e.name = ci.getName();
                try { e.vc = ci.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC).getVideoCapabilities(); } catch (Throwable x) { continue; }
                if (e.vc == null) continue;
                String n = e.name.toLowerCase(java.util.Locale.ROOT);
                e.hw = Build.VERSION.SDK_INT >= 29 ? ci.isHardwareAccelerated() : !(n.startsWith("omx.google.") || n.startsWith("c2.android.") || n.contains(".sw."));
                (e.hw ? hw : sw).add(e);
            }
        } catch (Throwable t) { Log.w(TAG, "codec list", t); }
        hw.addAll(sw);
        encs = hw;
        return hw;
    }

    static boolean sizeOk(MediaCodecInfo.VideoCapabilities v, int w, int h) {
        try { return v.isSizeSupported(w, h) || v.isSizeSupported(h, w); } catch (Throwable t) { return false; }
    }
    static boolean rateOk(MediaCodecInfo.VideoCapabilities v, int w, int h, int fps) {
        try {
            if (v.isSizeSupported(w, h) && v.areSizeAndRateSupported(w, h, fps)) return true;
            return v.isSizeSupported(h, w) && v.areSizeAndRateSupported(h, w, fps);
        } catch (Throwable t) { return false; }
    }
    static boolean brOk(MediaCodecInfo.VideoCapabilities v, int bps) {
        try { return v.getBitrateRange().contains(bps); } catch (Throwable t) { return true; }
    }
    static boolean encOk(Enc e, int w, int h, int fps, int bps) {
        if (!sizeOk(e.vc, w, h)) return false;
        if (fps > 0 && !rateOk(e.vc, w, h, fps)) return false;
        return bps <= 0 || brOk(e.vc, bps);
    }

    /** Name of the preferred encoder that supports the setting; null = none claims it (caller uses createEncoderByType). */
    static String codecFor(int w, int h, int fps, int bps) {
        for (Enc e : encoders()) if (encOk(e, w, h, fps, bps)) return e.name;
        return null;
    }

    static final Nv156ExPure.Caps CAPS = new Nv156ExPure.Caps() {
        public boolean ok(int w, int h, int fps, int bps) {
            List<Enc> l = encoders();
            if (l.isEmpty()) return true;   // caps unknown: don't dim, the export fallback still protects
            for (Enc e : l) if (encOk(e, w, h, fps, bps)) return true;
            return false;
        }
        public int maxFps(int w, int h) {
            double m = 0;
            for (Enc e : encoders()) {
                try {
                    int a = w, b = h;
                    if (!e.vc.isSizeSupported(a, b)) { a = h; b = w; }
                    if (!e.vc.isSizeSupported(a, b)) continue;
                    Range<Double> r = e.vc.getSupportedFrameRatesFor(a, b);
                    if (r != null && r.getUpper() > m) m = r.getUpper();
                } catch (Throwable ignored) {}
            }
            return (int) Math.floor(m + 0.01);
        }
        public int maxBps(int w, int h) {
            int m = 0;
            for (Enc e : encoders()) {
                if (!sizeOk(e.vc, w, h)) continue;
                try { int u = e.vc.getBitrateRange().getUpper(); if (u > m) m = u; } catch (Throwable ignored) {}
            }
            return m;
        }
        public boolean mem(int w, int h) {
            Runtime rt = Runtime.getRuntime();
            long avail = rt.maxMemory() - (rt.totalMemory() - rt.freeMemory());
            // frame canvas + composite grab (bitmap + buffer) + renderer scratch, ARGB_8888
            return avail > (long) w * h * 4L * 4L;
        }
        public int align() { return 2; }   // even sizes; the pre-r5 1080-wide exports already worked with this
    };

    // ------------------------------------------------------------------ prefs
    static SharedPreferences prefs(Context c) { return c.getApplicationContext().getSharedPreferences("nv156ex", Context.MODE_PRIVATE); }
    // r8-tmpl item 7: lyric (built-in) templates have their OWN remembered export choice; its
    // initial value is 120 FPS (Nv159TmplPure.initialSel). The normal choice is untouched.
    static Nv156ExPure.Sel saved(Context c) { return saved(c, false); }
    static Nv156ExPure.Sel saved(Context c, boolean lyricTpl) {
        try { return Nv159TmplPure.initialSel(lyricTpl, prefs(c).getString(Nv159TmplPure.selKey(lyricTpl), null)); }
        catch (Throwable t) { return Nv159TmplPure.initialSel(lyricTpl, null); }
    }
    static void save(Context c, Nv156ExPure.Sel s) { save(c, s, false); }
    static void save(Context c, Nv156ExPure.Sel s, boolean lyricTpl) {
        try { prefs(c).edit().putString(Nv159TmplPure.selKey(lyricTpl), Nv156ExPure.enc(s)).apply(); } catch (Throwable ignored) {}
    }
    // 303: pilihan OBX diingat, bawaan MATI
    static boolean savedObx(Context c) {
        try { return prefs(c).getBoolean("obx303", false); } catch (Throwable t) { return false; }
    }
    static void saveObx(Context c, boolean on) {
        try { prefs(c).edit().putBoolean("obx303", on).apply(); } catch (Throwable ignored) {}
    }
    // 304: preset tujuan diingat (satu pilihan: NONE/OBX/WA/IG), bawaan tanpa preset;
    // toggle OBX lama dimigrasi, dan obx303 tetap disinkronkan untuk build lama.
    static int savedPreset(Context c) {
        try {
            SharedPreferences p = prefs(c);
            return Nv304PresetPure.migrate(p.contains("preset304"), p.getInt("preset304", 0), savedObx(c));
        } catch (Throwable t) { return Nv304PresetPure.NONE; }
    }
    static void savePreset(Context c, int preset) {
        int p = Nv304PresetPure.valid(preset) ? preset : Nv304PresetPure.NONE;
        try {
            prefs(c).edit().putInt("preset304", p)
                    .putBoolean("obx303", p == Nv304PresetPure.OBX).apply();
        } catch (Throwable ignored) {}
    }
    /** Pick jalur cadangan gate (sheet gagal/tidak ada activity): preset tersimpan tetap diarahkan. */
    static Pick presetPick(Context c, Nv156ExPure.Sel s, int baseW, int baseH, boolean offered) {
        int p = offered ? savedPreset(c) : Nv304PresetPure.NONE;
        Nv156ExPure.Sel d = s.copy();
        if (p != Nv304PresetPure.NONE) Nv304PresetPure.direct(d, p);
        return new Pick(d, baseW, baseH, true, p, Nv304PresetPure.exactSize(p) != null);
    }

    // ------------------------------------------------------------------ gate + sheet
    static boolean showing;

    /**
     * Editors call this at the start of their MP4 export. Returns the chosen Pick when re-entered from the sheet's
     * "Ekspor" button; otherwise opens the sheet and returns null (the caller returns). If anything about the sheet
     * fails, returns the remembered/default setting so the export is never blocked.
     */
    public static Pick gate(final Activity a, final long durMs, final int baseW, final int baseH, final boolean audio, final Runnable again) {
        return gate(a, durMs, baseW, baseH, audio, again, false);   // r8-tmpl
    }

    /** r8-tmpl item 7: lyricTpl = a built-in lyric template (initial FPS 120, own remembered choice). */
    public static Pick gate(final Activity a, final long durMs, final int baseW, final int baseH, final boolean audio, final Runnable again, final boolean lyricTpl) {
        return gate(a, durMs, baseW, baseH, audio, again, lyricTpl, false);
    }

    /** 303+304: obxOffered = tampilkan preset tujuan OBX/WA/IG (hanya Buat Proyek Video / Nv122Ed). */
    public static Pick gate(final Activity a, final long durMs, final int baseW, final int baseH, final boolean audio, final Runnable again, final boolean lyricTpl, final boolean obxOffered) {
        Pick p = pending;
        pending = null;
        if (p != null) return p;
        if (a == null || again == null)
            return presetPick(NvCtx.ctx(), saved(NvCtx.ctx(), lyricTpl), baseW, baseH, obxOffered);   // 304
        if (showing) return null;
        showing = true;
        new Thread(new Runnable() { public void run() {
            encoders();   // MediaCodecList is slow on some phones: build it off the UI thread (cached afterwards)
            NvUtil.MAIN.post(new Runnable() { public void run() {
                try {
                    if (a.isFinishing()) { showing = false; return; }
                    sheet(a, durMs, baseW, baseH, audio, again, lyricTpl, obxOffered);   // r8-tmpl + 303
                } catch (Throwable t) {
                    Log.w(TAG, "sheet", t);
                    showing = false;
                    pending = presetPick(a, saved(a, lyricTpl), baseW, baseH, obxOffered);   // r8-tmpl + 304
                    again.run();
                }
            }});
        }}, "nv156-caps").start();
        return null;
    }

    static void sheet(final Activity a, final long durMs, final int baseW, final int baseH, final boolean audio, final Runnable again, final boolean lyricTpl, final boolean obxOffered) {   // r8-tmpl + 303
        final Nv120.Th th = Nv120.th(a);
        final Nv156ExPure.Sel s = saved(a, lyricTpl);   // r8-tmpl: lyric templates start at 120 FPS
        final int wantF = s.f;   // r8-tmpl: an encoder-forced FPS drop is not a user choice (below)
        final boolean[] fpsTouched = {false};
        // 304 preset tujuan (pengganti toggle OBX 303, saling eksklusif): pilihan manual
        // sebelum preset mengarahkan, supaya ingatan normal pengguna tidak tertimpa.
        final int[] preset = {obxOffered ? savedPreset(a) : Nv304PresetPure.NONE};
        final boolean[] directed = {false};   // preset sedang mengarahkan slider
        final boolean[] exact = {false};      // ukuran eksak WA/IG masih berlaku (slider resolusi belum disentuh)
        final Nv156ExPure.Sel prePreset = s.copy();   // snapshot sebelum fix(): keinginan manual asli
        final boolean[] rowTouched = {false, false, false};   // sentuhan slider sejak preset terakhir diterapkan
        final boolean adjusted = Nv156ExPure.fix(CAPS, baseW, baseH, s);
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        final int pad = Nv120.dp(a, 20);

        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(pad, Nv120.dp(a, 10), pad, Nv120.dp(a, 18));
        GradientDrawable bg = Nv120.box(th.card, 0, 0, 0);
        float r = Nv120.dp(a, 22);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        box.setBackground(bg);

        View grip = new View(a);
        grip.setBackground(Nv120.box(Nv120.alpha(th.fg2, 0x66), Nv120.dp(a, 3), 0, 0));
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(Nv120.dp(a, 40), Nv120.dp(a, 5));
        gl.gravity = Gravity.CENTER_HORIZONTAL; gl.bottomMargin = Nv120.dp(a, 8);
        box.addView(grip, gl);

        // header: title + Ekspor
        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = Nv120.one(a, t("ex156_title"), 19, th.fg, true);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView go = Nv120.one(a, t("ex156_go"), 16, th.onAcc, true);
        go.setGravity(Gravity.CENTER);
        go.setPadding(Nv120.dp(a, 22), 0, Nv120.dp(a, 22), 0);
        go.setBackground(Nv120.box(th.acc, Nv120.dp(a, 14), 0, 0));
        head.addView(go, new LinearLayout.LayoutParams(-2, Nv120.dp(a, 44)));
        box.addView(head);

        final TextView adj = Nv120.tv(a, t("ex156_adj"), 12.5f, th.accFg, false);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2); al.topMargin = Nv120.dp(a, 8);
        box.addView(adj, al);
        adj.setVisibility(adjusted ? View.VISIBLE : View.GONE);

        final TextView[] hint = new TextView[3];
        final Nv156ExStep[] step = new Nv156ExStep[3];
        String[] names = {t("ex156_res"), t("ex156_fps"), t("ex156_br")};
        for (int i = 0; i < 3; i++) {
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(Nv120.one(a, names[i], 15.5f, th.fg, true), new LinearLayout.LayoutParams(-2, -2));
            hint[i] = Nv120.one(a, "", 12.5f, th.fg2, false);
            hint[i].setGravity(Gravity.END);
            LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(0, -2, 1f); hl.leftMargin = Nv120.dp(a, 10);
            row.addView(hint[i], hl);
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.topMargin = Nv120.dp(a, i == 0 ? 16 : 20);
            box.addView(row, rl);
            step[i] = new Nv156ExStep(a, th.acc, th.fg, th.fg2, th.line);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, Nv120.dp(a, 58)); sl.topMargin = Nv120.dp(a, 6);
            box.addView(step[i], sl);
        }

        // 304: preset tujuan — satu pilihan saling eksklusif (Tanpa preset / OBX 303 /
        // WhatsApp Status / Instagram), hanya Buat Proyek Video, bawaan tanpa preset, diingat.
        final LinearLayout[] presetRow = new LinearLayout[4];
        final TextView[] presetDot = new TextView[4];
        final TextView waCut = Nv120.tv(a, "", 12.5f, th.accFg, false);
        final int[] presetWant = {preset[0]};
        final Runnable[] presetApply = new Runnable[1];
        if (obxOffered) {
            TextView pt = Nv120.one(a, t("ex304_title"), 15.5f, th.fg, true);
            LinearLayout.LayoutParams ptl = new LinearLayout.LayoutParams(-1, -2); ptl.topMargin = Nv120.dp(a, 20);
            box.addView(pt, ptl);
            String[] pTitle = {t("ex304_none"), t("ex303_obx"), t("ex304_wa"), t("ex304_ig")};
            String[] pDesc = {t("ex304_none_s"), t("ex303_obx_s"), t("ex304_wa_s"), t("ex304_ig_s")};
            for (int i = 0; i < 4; i++) {
                final int pv = i;   // urutan = konstanta Nv304PresetPure NONE/OBX/WA/IG
                LinearLayout row = new LinearLayout(a);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(Nv120.dp(a, 12), Nv120.dp(a, 9), Nv120.dp(a, 12), Nv120.dp(a, 9));
                presetDot[i] = Nv120.one(a, "\u25cb", 16, th.fg2, false);
                row.addView(presetDot[i], new LinearLayout.LayoutParams(-2, -2));
                LinearLayout txt = new LinearLayout(a);
                txt.setOrientation(LinearLayout.VERTICAL);
                txt.addView(Nv120.one(a, pTitle[i], 15.5f, th.fg, true), new LinearLayout.LayoutParams(-1, -2));
                TextView ds = Nv120.tv(a, pDesc[i], 12.5f, th.fg2, false);
                LinearLayout.LayoutParams dsl = new LinearLayout.LayoutParams(-1, -2); dsl.topMargin = Nv120.dp(a, 2);
                txt.addView(ds, dsl);
                LinearLayout.LayoutParams txl = new LinearLayout.LayoutParams(0, -2, 1f); txl.leftMargin = Nv120.dp(a, 10);
                row.addView(txt, txl);
                row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    if (preset[0] == pv) return;
                    presetWant[0] = pv;
                    if (presetApply[0] != null) presetApply[0].run();
                }});
                presetRow[i] = row;
                LinearLayout.LayoutParams prl = new LinearLayout.LayoutParams(-1, -2); prl.topMargin = Nv120.dp(a, 8);
                box.addView(row, prl);
            }
            LinearLayout.LayoutParams wcl = new LinearLayout.LayoutParams(-1, -2); wcl.topMargin = Nv120.dp(a, 8);
            box.addView(waCut, wcl);
            waCut.setVisibility(View.GONE);
        }

        View div = new View(a);
        div.setBackgroundColor(th.line);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, Math.max(1, Nv120.dp(a, 1))); dl.topMargin = Nv120.dp(a, 8);
        box.addView(div, dl);
        final TextView why = Nv120.tv(a, "", 12f, th.fg2, false);
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(-1, -2); wl.topMargin = Nv120.dp(a, 10);
        box.addView(why, wl);
        final TextView est = Nv120.tv(a, "", 14, th.fg2, false);
        est.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(-1, -2); el.topMargin = Nv120.dp(a, 10);
        box.addView(est, el);

        final String[] resL = Nv156ExPure.RES_LABEL.clone();
        final String[] fpsL = new String[Nv156ExPure.FPS.length];
        for (int i = 0; i < fpsL.length; i++) fpsL[i] = String.valueOf(Nv156ExPure.FPS[i]);
        final String[] brL = new String[Nv156ExPure.MBPS.length];
        for (int i = 0; i < brL.length; i++) brL[i] = String.valueOf(Nv156ExPure.MBPS[i]);
        final char dec = t("ex156_dec").length() > 0 ? t("ex156_dec").charAt(0) : '.';

        final Runnable[] refresh = new Runnable[1];
        refresh[0] = new Runnable() { public void run() {
            Nv156ExPure.fix(CAPS, baseW, baseH, s);
            Nv156ExPure.Eval e = Nv156ExPure.eval(CAPS, baseW, baseH, s);
            step[0].set(resL, e.res, s.r);
            step[1].set(fpsL, e.fps, s.f);
            step[2].set(brL, e.br, s.b);
            // 304: ukuran eksak preset tampil apa adanya; estimasi ikut bitrate eksak + potongan WA
            int[] exWh = exact[0] ? Nv304PresetPure.exactSize(preset[0]) : null;
            int[] wh = exWh != null ? exWh : Nv156ExPure.size(baseW, baseH, Nv156ExPure.RES[s.r], 2);
            hint[0].setText(f("ex156_px", wh[0], wh[1]));
            int fv = Nv156ExPure.FPS[s.f];
            hint[1].setText(t(fv < 30 ? "ex156_f24" : fv == 30 ? "ex156_f30" : fv < 120 ? "ex156_f60" : "ex156_f120"));
            hint[2].setText(s.bpsX > 0 ? f("ex304_brp", bpsText(s.bpsX, dec)) : t("ex156_bh"));
            est.setText(f("ex156_size", Nv156ExPure.sizeText(
                    Nv156ExPure.estimate(s.bps(), Nv304PresetPure.cutMs(durMs, preset[0]), audio), dec)));
            why.setText(reasons(e, s));
            why.setVisibility(why.length() > 0 ? View.VISIBLE : View.GONE);
            if (obxOffered) {
                for (int i = 0; i < 4; i++) {
                    boolean sel = preset[0] == i;
                    presetDot[i].setText(sel ? "●" : "○");
                    presetDot[i].setTextColor(sel ? th.accFg : th.fg2);
                    presetRow[i].setBackground(Nv120.box(
                            sel ? Nv120.alpha(th.acc, 0x33) : th.card2, Nv120.dp(a, 14),
                            sel ? th.acc : th.line, sel ? Math.max(1, Nv120.dp(a, 1)) : 1));
                }
                boolean cut = Nv304PresetPure.cuts(durMs, preset[0]);
                if (cut) waCut.setText(f("ex304_wa_cut", (durMs + 999) / 1000));
                waCut.setVisibility(cut ? View.VISIBLE : View.GONE);
            }
        }};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            step[i].on = new Nv156ExStep.On() {
                public void sel(int v) {
                    rowTouched[k] = true;   // 304
                    // slider manual sesudah preset tetap menang: resolusi melepas ukuran
                    // eksak, bitrate melepas override preset (WA 1,3 Mbps)
                    if (k == 0) { s.r = v; exact[0] = false; }
                    else if (k == 1) { s.f = v; fpsTouched[0] = true; }   // r8-tmpl
                    else { s.b = v; s.bpsX = 0; }
                    adj.setVisibility(View.GONE);
                    refresh[0].run();
                }
                public void blocked(int v) {
                    Nv156ExPure.Eval e = Nv156ExPure.eval(CAPS, baseW, baseH, s);
                    String m = k == 0 ? reason(0, v, e, s) : k == 1 ? reason(1, v, e, s) : reason(2, v, e, s);
                    if (m.length() > 0) NvUtil.toast(m);
                }
            };
        }
        // 304 preset: memilih preset mengarahkan baris slidernya (fix() di refresh
        // menurunkan ke yang encoder dukung); baris yang tidak diarahkan preset baru
        // kembali ke pilihan manual sebelum preset bila belum disentuh. Tanpa preset
        // -> semua baris belum disentuh kembali ke manual. Slider tetap bisa diubah
        // sesudahnya (sentuhan melepas bagian preset itu, lihat step listener).
        presetApply[0] = new Runnable() { public void run() {
            int p = presetWant[0];
            if (!Nv304PresetPure.valid(p)) p = Nv304PresetPure.NONE;
            if (p == Nv304PresetPure.NONE) {
                if (directed[0]) {
                    if (!rowTouched[0]) s.r = prePreset.r;
                    if (!rowTouched[1]) s.f = prePreset.f;
                    if (!rowTouched[2]) { s.b = prePreset.b; s.bpsX = 0; }
                }
                exact[0] = false;
                directed[0] = false;
            } else {
                if (!directed[0]) {
                    // snapshot manual saat ini (baris disentuh sebelum preset = pilihan
                    // manual pengguna); baris belum disentuh tetap snapshot pra-fix di atas
                    if (rowTouched[0]) prePreset.r = s.r;
                    if (rowTouched[1]) prePreset.f = s.f;
                    if (rowTouched[2]) prePreset.b = s.b;
                    prePreset.bpsX = 0;
                }
                boolean[] dir = Nv304PresetPure.directs(p);
                if (!dir[0] && !rowTouched[0]) s.r = prePreset.r;
                if (!dir[1] && !rowTouched[1]) s.f = prePreset.f;
                if (!dir[2] && !rowTouched[2]) { s.b = prePreset.b; s.bpsX = 0; }
                if (p == Nv304PresetPure.OBX) {
                    s.r = 1;   // 1080p (303)
                    s.f = 3;   // 60 FPS (303)
                    s.bpsX = 0;
                } else Nv304PresetPure.direct(s, p);   // WA 720p30+1,3Mbps / IG 1080p+20Mbps
                exact[0] = Nv304PresetPure.exactSize(p) != null;
                directed[0] = true;
            }
            preset[0] = p;
            rowTouched[0] = rowTouched[1] = rowTouched[2] = false;
            if (obxOffered) savePreset(a, p);   // 304: pilihan diingat walau sheet ditutup tanpa ekspor
            adj.setVisibility(View.GONE);
            refresh[0].run();
        }};
        if (obxOffered && preset[0] != Nv304PresetPure.NONE) {
            presetWant[0] = preset[0];
            presetApply[0].run();   // preset tersimpan langsung mengarahkan seperti OBX 303
        } else refresh[0].run();

        go.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Nv156ExPure.fix(CAPS, baseW, baseH, s);
            // r8-tmpl: remember this kind of export separately; if the encoder forced the FPS down
            // and the user never touched FPS, keep the wanted FPS for next time (e.g. 120 at a
            // lower resolution) instead of silently turning the 120 default into 60 forever.
            Nv156ExPure.Sel remember = s.copy();
            remember.bpsX = 0;   // 304: override preset bukan pilihan manual yang diingat
            if (!fpsTouched[0] && !directed[0]) remember.f = wantF;
            // 304: arahan preset bukan pilihan normal pengguna — baris yang belum
            // disentuh sesudah preset jangan menimpa ingatan manualnya
            if (directed[0]) {
                if (!rowTouched[0]) remember.r = prePreset.r;
                if (!rowTouched[1]) remember.f = prePreset.f;
                if (!rowTouched[2]) remember.b = prePreset.b;
            }
            save(a, remember, lyricTpl);
            if (obxOffered) savePreset(a, preset[0]);
            pending = new Pick(s, baseW, baseH, true,
                    obxOffered ? preset[0] : Nv304PresetPure.NONE, exact[0]);
            showing = false;
            try { d.dismiss(); } catch (Throwable ignored) {}
            try { again.run(); } finally { pending = null; }
        }});
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface di) { showing = false; }
        });

        ScrollView sv = new ScrollView(a);
        sv.addView(box);
        d.setContentView(sv);
        d.setCanceledOnTouchOutside(true);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0.45f);
        }
        d.show();
        if (w != null) w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        try { Nv122Ui.immersive(d); } catch (Throwable ignored) {}
    }

    /** Reason text for one dimmed option (row 0 res, 1 fps, 2 bitrate); "" when it is available. */
    static String reason(int row, int i, Nv156ExPure.Eval e, Nv156ExPure.Sel s) {
        String cur = Nv156ExPure.RES_LABEL[s.r];
        if (row == 0) {
            if (e.res[i] == Nv156ExPure.R_SIZE) return f("ex156_r_size", Nv156ExPure.RES_LABEL[i]);
            if (e.res[i] == Nv156ExPure.R_MEM) return f("ex156_r_mem", Nv156ExPure.RES_LABEL[i]);
            return "";
        }
        if (row == 1) {
            if (e.fps[i] == Nv156ExPure.OK) return "";
            return e.maxFps > 0 ? f("ex156_r_fpsm", Nv156ExPure.FPS[i], cur, e.maxFps) : f("ex156_r_fps", Nv156ExPure.FPS[i], cur);
        }
        if (e.br[i] == Nv156ExPure.OK) return "";
        return e.maxMbps > 0 ? f("ex156_r_brm", Nv156ExPure.MBPS[i], cur, e.maxMbps) : f("ex156_r_br", Nv156ExPure.MBPS[i], cur);
    }

    /** All reasons for currently dimmed options (shown under the sliders). */
    static String reasons(Nv156ExPure.Eval e, Nv156ExPure.Sel s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < e.res.length; i++) add(b, reason(0, i, e, s));
        int fi = -1; for (int i = 0; i < e.fps.length; i++) if (e.fps[i] != Nv156ExPure.OK) { fi = i; break; }
        if (fi >= 0) add(b, reason(1, fi, e, s));   // the lowest refused fps says it all ("maks N FPS")
        int bi = -1; for (int i = 0; i < e.br.length; i++) if (e.br[i] != Nv156ExPure.OK) { bi = i; break; }
        if (bi >= 0) add(b, reason(2, bi, e, s));
        return b.toString();
    }
    static void add(StringBuilder b, String s) { if (s.length() == 0) return; if (b.length() > 0) b.append('\n'); b.append("• ").append(s); }

    /** Nv121Export: tells the user (main thread) that a lower setting was used. */
    static void fellBack(final Nv156ExPure.Sel want, final Nv156ExPure.Sel used) {
        NvUtil.MAIN.post(new Runnable() { public void run() {
            try { NvUtil.toast(f("ex156_fb", label(want), label(used))); } catch (Throwable ignored) {}
        }});
    }
}
