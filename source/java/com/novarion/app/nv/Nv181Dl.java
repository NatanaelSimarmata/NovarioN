package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.23 r25 tasks 5 (+ engine for 4): social video downloader in Perpustakaan below
 * "Buat Proyek". Own implementation: public page / Innertube parsing written for NovarioN
 * (no Seal / yt-dlp code, no third-party downloader service). No-watermark source is
 * preferred where the site itself exposes one (TikTok playAddr); watermarked sources are
 * only offered labelled. Saves via MediaStore (no new permission), progress + cancel,
 * local history. Honest per-site limits are shown in the UI.
 */
public final class Nv181Dl {
    private Nv181Dl() {}
    static final String UA = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36";
    static final String HIST = "dl181_hist";
    static final String UA_DESKTOP = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
    // r27: cookie jar. TikTok CDN answers 403 without the tt_chain_token/ttwid cookies
    // set by the page fetch (proven locally: 403 no-cookie, 206 with). r25 discarded them.
    static final Map<String, String> COOKIES = new java.util.LinkedHashMap<String, String>();

    static synchronized void storeCookies(HttpURLConnection h, String reqUrl) {
        try {
            String host = new URL(reqUrl).getHost();
            Map<String, List<String>> hdrs = h.getHeaderFields();
            for (Map.Entry<String, List<String>> e : hdrs.entrySet()) {
                if (e.getKey() == null || !"Set-Cookie".equalsIgnoreCase(e.getKey())) continue;
                for (String v : e.getValue()) {
                    String[] c = Nv183Pure.parseSetCookie(v, host);
                    if (c != null && c[2].length() > 0) COOKIES.put(c[0] + "|" + c[1], c[1] + "=" + c[2]);
                }
            }
        } catch (Throwable ignored) {}
    }
    static synchronized String cookieHeader(String url) {
        try {
            String host = new URL(url).getHost();
            StringBuilder b = new StringBuilder();
            for (Map.Entry<String, String> e : COOKIES.entrySet()) {
                String dom = e.getKey().substring(0, e.getKey().indexOf('|'));
                if (Nv183Pure.cookieMatches(dom, host)) {
                    if (b.length() > 0) b.append("; ");
                    b.append(e.getValue());
                }
            }
            return b.toString();
        } catch (Throwable ignored) { return ""; }
    }
    static void applyNet(HttpURLConnection h, String url, String ua, String referer) {
        h.setRequestProperty("User-Agent", ua);
        h.setRequestProperty("Accept-Language", "id-ID,id;q=0.9,en;q=0.8");
        String ck = cookieHeader(url);
        if (ck.length() > 0) h.setRequestProperty("Cookie", ck);
        if (referer != null && referer.length() > 0) h.setRequestProperty("Referer", referer);
        else if (url.contains("tiktok")) h.setRequestProperty("Referer", "https://www.tiktok.com/");
    }

    static {
        Nv105T.p("dl181_card", "Video Downloader", "Pengunduh Video", "Téléchargeur vidéo", "Videóletöltő", "動画ダウンローダー", "影片下載器");
        Nv105T.p("dl181_card_s", "TikTok / Instagram / YouTube / CapCut links, no watermark when available",
                "Tautan TikTok / Instagram / YouTube / CapCut, tanpa watermark bila tersedia",
                "Liens TikTok / Instagram / YouTube / CapCut, sans filigrane si possible",
                "TikTok / Instagram / YouTube / CapCut linkek, vízjel nélkül ha lehet",
                "TikTok / Instagram / YouTube / CapCut リンク、可能な場合は透かしなし",
                "TikTok / Instagram / YouTube / CapCut 連結，可用時無浮水印");
        Nv105T.p("dl181_hint", "Paste a video link (TikTok, Instagram, YouTube, CapCut, Facebook, X…)",
                "Tempel tautan video (TikTok, Instagram, YouTube, CapCut, Facebook, X…)",
                "Collez un lien vidéo", "Illessz be videólinket", "動画リンクを貼る", "貼上影片連結");
        Nv105T.p("dl181_paste", "Paste", "Tempel", "Coller", "Beillesztés", "貼り付け", "貼上");
        Nv105T.p("dl181_fetch", "Get formats", "Ambil format", "Formats", "Formátumok", "形式を取得", "取得格式");
        Nv105T.p("dl181_loading", "Reading the link…", "Membaca tautan…", "Lecture du lien…", "Link olvasása…", "リンクを読み込み中…", "讀取連結中…");
        Nv105T.p("dl181_bad", "Paste a valid video link first", "Tempel tautan video yang valid dulu", "Collez d'abord un lien valide", "Előbb illessz be érvényes linket", "有効なリンクを貼ってください", "請先貼上有效連結");
        Nv105T.p("dl181_none", "No downloadable video found on that link. It may be private, login-walled, or the site changed its page — try another link or the app's own share/download.",
                "Tidak ada video yang bisa diunduh dari tautan itu. Mungkin privat, butuh login, atau situs mengubah halamannya — coba tautan lain.",
                "Aucune vidéo téléchargeable sur ce lien (privé ou connexion requise).",
                "Nincs letölthető videó ezen a linken (privát vagy bejelentkezés kell).",
                "このリンクからダウンロードできる動画がありません（非公開またはログイン必要）。",
                "此連結找不到可下載的影片（可能為私人或需登入）。");
        Nv105T.p("dl181_download", "Download to gallery", "Unduh ke galeri", "Télécharger", "Letöltés", "ギャラリーへ保存", "下載到相簿");
        Nv105T.p("dl181_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("dl181_cancelled", "Download cancelled", "Unduhan dibatalkan", "Téléchargement annulé", "Letöltés megszakítva", "キャンセルしました", "已取消下載");
        Nv105T.p("dl181_saved", "Saved to gallery (NovarioN folder)", "Tersimpan di galeri (folder NovarioN)", "Enregistré dans la galerie", "Mentve a galériába", "ギャラリーに保存しました", "已儲存到相簿");
        Nv105T.p("dl181_fail", "Download failed — check the internet and try again", "Unduhan gagal — cek internet lalu coba lagi", "Échec du téléchargement", "Letöltés sikertelen", "ダウンロードに失敗しました", "下載失敗");
        Nv105T.p("dl181_hist", "History", "Riwayat", "Historique", "Előzmények", "履歴", "歷史紀錄");
        Nv105T.p("dl181_limits", "Limits: only public videos. TikTok/Instagram/CapCut use the clean source the site itself plays (no watermark) when exposed. YouTube: only formats with a direct link are listed (some videos only offer ciphered formats, and video-only formats have no sound — pick video+audio). Private/login-walled posts can't be read.",
                "Batasan: hanya video publik. TikTok/Instagram/CapCut memakai sumber bersih yang diputar situs itu sendiri (tanpa watermark) bila tersedia. YouTube: hanya format berlink langsung yang ditampilkan (sebagian video hanya punya format tersandi, dan format video saja tidak bersuara — pilih video+audio). Postingan privat/butuh login tidak bisa dibaca.",
                "Limites : vidéos publiques uniquement. YouTube : seuls les formats avec lien direct sont listés.",
                "Korlátok: csak nyilvános videók. YouTube: csak közvetlen linkes formátumok.",
                "制限：公開動画のみ。YouTube は直接リンクのある形式のみ表示します。",
                "限制：僅限公開影片。YouTube 只列出有直接連結的格式。");
        Nv105T.p("dl181_pick", "Choose quality / format:", "Pilih kualitas / format:", "Choisissez la qualité :", "Válassz minőséget:", "画質／形式を選択：", "選擇畫質／格式：");
        Nv105T.p("ch181_save", "Save to gallery", "Simpan ke galeri", "Enregistrer", "Mentés a galériába", "ギャラリーに保存", "儲存到相簿");
        Nv105T.p("ch182_you", "You", "Anda", "Vous", "Te", "\u3042\u306a\u305f", "\u4f60");
        Nv105T.p("ch182_today", "Today at", "Hari ini pukul", "Aujourd\u2019hui \u00e0", "Ma", "\u4eca\u65e5", "\u4eca\u5929");
        Nv105T.p("ch182_yesterday", "Yesterday at", "Kemarin pukul", "Hier \u00e0", "Tegnap", "\u6628\u65e5", "\u6628\u5929");
        // r27 Seal-style sheet + quality choices
        Nv105T.p("dl183_title", "Configure before download", "Konfigurasikan sebelum unduh", "Configurer avant le téléchargement", "Beállítás letöltés előtt", "ダウンロード前の設定", "下載前設定");
        Nv105T.p("dl183_sub", "Adjust this download", "Sesuaikan unduhan ini", "Ajustez ce téléchargement", "Állítsd be a letöltést", "このダウンロードを調整", "調整此下載");
        Nv105T.p("dl183_kind", "Download type", "Jenis pengunduhan", "Type de téléchargement", "Letöltés típusa", "ダウンロードの種類", "下載類型");
        Nv105T.p("dl183_audio", "Audio", "Audio", "Audio", "Hang", "音声", "音訊");
        Nv105T.p("dl183_video", "Video", "Video", "Vidéo", "Videó", "動画", "影片");
        Nv105T.p("dl183_pref", "Format preference", "Preferensi format", "Préférence de format", "Formátum", "形式の希望", "格式偏好");
        Nv105T.p("dl183_quality", "Quality", "Kualitas", "Qualité", "Minőség", "画質", "畫質");
        Nv105T.p("dl183_best", "Best quality", "Kualitas terbaik", "Meilleure qualité", "Legjobb minőség", "最高画質", "最佳畫質");
        Nv105T.p("dl183_format", "Format…", "Format…", "Format…", "Formátum…", "形式…", "格式…");
        Nv105T.p("dl183_link", "Enter the link you want to download", "Masukkan link yg ingin di download", "Entrez le lien à télécharger", "Add meg a letöltendő linket", "ダウンロードしたいリンクを入力", "輸入要下載的連結");
        Nv105T.p("dl183_cancel2", "Cancel", "Batalkan", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("dl183_go", "Download", "Unduh", "Télécharger", "Letöltés", "ダウンロード", "下載");
        Nv105T.p("dl183_actual", "Actual quality", "Kualitas asli", "Qualité réelle", "Tényleges minőség", "実際の画質", "實際畫質");
        Nv105T.p("dl183_noaudio", "No audio track found on that link", "Tidak ada trek audio di tautan itu", "Aucune piste audio sur ce lien", "Nincs hangsáv ezen a linken", "このリンクに音声がありません", "此連結沒有音訊軌");
        Nv105T.p("ch181_zoom", "Pinch to zoom · double-tap to reset", "Cubit untuk zoom · ketuk 2× untuk reset", "Pincez pour zoomer", "Csípéssel nagyítható", "ピンチでズーム", "捏合縮放");
    }
    static String t(String k) { return Nv105T.t(k); }

    public interface Prog { void on(int pct, long done, long total); boolean cancelled(); }

    public static final class Result {
        public String site = "", title = "", finalUrl = "", note = "", blob = "";
        public long durMs;
        public final List<Nv181Pure.Fmt> formats = new ArrayList<Nv181Pure.Fmt>();
    }

    // ============================================================ network helpers
    static final class Page { String body = "", finalUrl = ""; int code; }

    static Page fetch(String url, int capBytes) { return fetch(url, capBytes, UA); }
    static Page fetch(String url, int capBytes, String ua) {
        Page p = new Page();
        String cur = url;
        for (int hop = 0; hop < 6; hop++) {
            HttpURLConnection h = null;
            try {
                h = (HttpURLConnection) new URL(cur).openConnection();
                h.setConnectTimeout(10000); h.setReadTimeout(15000);
                h.setInstanceFollowRedirects(false);
                applyNet(h, cur, ua, null);
                h.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/json;q=0.9,*/*;q=0.8");
                h.setRequestProperty("Upgrade-Insecure-Requests", "1");
                p.code = h.getResponseCode();
                storeCookies(h, cur);   // r27: keep tt_chain_token/ttwid for the CDN
                p.finalUrl = cur;
                if (p.code >= 300 && p.code < 400) {
                    String loc = h.getHeaderField("Location");
                    if (loc == null || loc.length() == 0) break;
                    cur = new URL(new URL(cur), loc).toString();
                    continue;
                }
                if (p.code >= 400) break;
                InputStream in = h.getInputStream();
                BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                StringBuilder sb = new StringBuilder();
                char[] buf = new char[8192]; int n;
                while ((n = r.read(buf)) > 0 && sb.length() < capBytes) sb.append(buf, 0, n);
                r.close();
                p.body = sb.toString();
                break;
            } catch (Throwable e) { Log.w(NvCtx.TAG, "181 fetch " + cur, e); break; }
            finally { if (h != null) try { h.disconnect(); } catch (Throwable ignored) {} }
        }
        return p;
    }

    static String postJson(String url, String json) {
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(url).openConnection();
            h.setConnectTimeout(10000); h.setReadTimeout(20000);
            h.setRequestMethod("POST");
            h.setDoOutput(true);
            applyNet(h, url, UA, null);
            h.setRequestProperty("Content-Type", "application/json");
            OutputStream o = h.getOutputStream();
            o.write(json.getBytes("UTF-8")); o.close();
            int pc = h.getResponseCode(); storeCookies(h, url);
            if (pc >= 400) return "";
            BufferedReader r = new BufferedReader(new InputStreamReader(h.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            char[] buf = new char[8192]; int n;
            while ((n = r.read(buf)) > 0 && sb.length() < 3000000) sb.append(buf, 0, n);
            r.close();
            return sb.toString();
        } catch (Throwable e) { Log.w(NvCtx.TAG, "181 post", e); return ""; }
        finally { if (h != null) try { h.disconnect(); } catch (Throwable ignored) {} }
    }

    // ============================================================ resolve (blocking)
    /** Resolve a pasted link to downloadable formats. Blocking; call off the main thread. */
    public static Result resolve(String rawUrl) {
        Result r = new Result();
        String url = Nv181Pure.cleanUrl(rawUrl);
        r.site = Nv181Pure.site(url);
        r.finalUrl = url;
        if (url.length() == 0) return r;
        String low = url.toLowerCase(java.util.Locale.ROOT);
        if (low.contains(".mp4") || low.contains(".m3u8") || low.contains(".webm") || low.contains(".mov")) {
            r.formats.add(new Nv181Pure.Fmt("Video · tanpa watermark", url,
                    low.contains(".m3u8") ? "application/x-mpegURL" : "video/mp4", "video", true));
            r.title = Nv181Pure.siteLabel(r.site);
            return r;
        }
        if ("youtube".equals(r.site)) { resolveYoutube(url, r); return r; }
        Page p = fetch(url, 2500000);
        if ((p.code >= 400 || p.body.length() == 0) && "tiktok".equals(r.site)) {
            Page p2 = fetch(url, 2500000, UA_DESKTOP);   // r27: desktop UA retry
            if (p2.body.length() > 0) p = p2;
        }
        r.finalUrl = p.finalUrl.length() > 0 ? p.finalUrl : url;
        if (p.code >= 400) r.note = "HTTP " + p.code;   // 256: alasan jujur ke pemanggil
        r.blob = p.body;
        String site2 = Nv181Pure.site(r.finalUrl);
        if (site2.length() > 0 && !"generic".equals(site2)) r.site = site2;
        r.title = Nv181Pure.pageTitle(p.body);
        r.durMs = Nv181Pure.pageDurMs(p.body);
        if ("tiktok".equals(r.site)) r.formats.addAll(Nv181Pure.tiktokFormats(p.body));
        else if ("instagram".equals(r.site) || "facebook".equals(r.site)) {
            r.formats.addAll(Nv181Pure.socialFormats(p.body, r.site));
            if (r.formats.isEmpty() && "instagram".equals(r.site)) {
                // public web JSON variant of the same post page (no login, no token)
                String u2 = r.finalUrl.split("\\?")[0];
                if (!u2.endsWith("/")) u2 += "/";
                Page j = fetch(u2 + "?__a=1&__d=dis", 1500000);
                if (j.body.length() > 0) {
                    r.formats.addAll(Nv181Pure.socialFormats(j.body, r.site));
                    if (r.title.length() == 0) r.title = Nv181Pure.pageTitle(j.body);
                }
            }
        } else r.formats.addAll(Nv181Pure.genericFormats(p.body));
        if (r.formats.isEmpty() && p.body.length() > 0) r.formats.addAll(Nv181Pure.genericFormats(p.body));
        List<Nv181Pure.Fmt> dd = Nv181Pure.dedupeLabels(r.formats);
        r.formats.clear(); r.formats.addAll(dd);
        for (Nv181Pure.Fmt f : r.formats) if (f.ref.length() == 0) f.ref = r.finalUrl;
        if (r.title.length() == 0) r.title = Nv181Pure.siteLabel(r.site);
        return r;
    }

    static void resolveYoutube(String url, Result r) {
        String id = Nv181Pure.youtubeId(url);
        if (id.length() == 0) return;
        Page p = fetch("https://www.youtube.com/watch?v=" + id, 3000000);
        if (p.code >= 400) r.note = "HTTP " + p.code;   // 256
        r.finalUrl = "https://www.youtube.com/watch?v=" + id;
        r.blob = p.body;
        r.title = Nv181Pure.pageTitle(p.body);
        String t2 = Nv181Pure.jsonVal(p.body, "title");
        if (t2.length() > 0 && (r.title.length() == 0 || r.title.contains("YouTube"))) r.title = t2;
        r.durMs = Nv181Pure.pageDurMs(p.body);
        r.formats.addAll(Nv181Pure.youtubeFormats(p.body));
        if (r.formats.isEmpty()) {
            // Innertube player (the same public endpoint the web/Android clients call).
            try {
                JSONObject ctx = new JSONObject().put("client", new JSONObject()
                        .put("clientName", "ANDROID").put("clientVersion", "19.09.37")
                        .put("androidSdkVersion", 30).put("hl", "id").put("gl", "ID"));
                JSONObject body = new JSONObject().put("context", ctx).put("videoId", id)
                        .put("playbackContext", new JSONObject().put("contentPlaybackContext",
                                new JSONObject().put("html5Preference", "HTML5_PREF_WANTS")));
                String resp = postJson("https://www.youtube.com/youtubei/v1/player?prettyPrint=false", body.toString());
                if (resp.length() > 0) {
                    r.formats.addAll(Nv181Pure.youtubeFormats(resp));
                    String tt = Nv181Pure.jsonVal(resp, "title");
                    if (tt.length() > 0) r.title = tt;
                    long d = Nv181Pure.pageDurMs(resp);
                    if (d > 0) r.durMs = d;
                }
            } catch (Throwable e) { Log.w(NvCtx.TAG, "181 yt innertube", e); }
        }
        List<Nv181Pure.Fmt> dd = Nv181Pure.dedupeLabels(r.formats);
        r.formats.clear(); r.formats.addAll(dd);
        if (r.title.length() == 0) r.title = "YouTube";
    }

    // ============================================================ download
    /** Stream a format into the gallery (Movies/Pictures/Music /NovarioN). Blocking. */
    public static String downloadToGallery(Context c, Nv181Pure.Fmt f, String title, Prog prog) throws Exception {
        boolean audio = "audio".equals(f.kind);
        boolean image = f.mime.startsWith("image");
        String name = Nv181Pure.safeName(title, "NovarioN video") + "." + f.ext();
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = c.getContentResolver();
            Uri coll = audio ? MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                    : image ? MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    : MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
            String dir = (audio ? Environment.DIRECTORY_MUSIC : image ? Environment.DIRECTORY_PICTURES : Environment.DIRECTORY_MOVIES) + "/NovarioN";
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, f.mime.contains("mpegURL") ? "video/mp2t" : f.mime.split(";")[0].trim());
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, dir);
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri uri = cr.insert(coll, v);
            if (uri == null) throw new Exception("MediaStore insert failed");
            try {
                OutputStream out = cr.openOutputStream(uri);
                if (out == null) throw new Exception("no stream");
                try { stream(f, out, prog); } finally { out.close(); }
                ContentValues v2 = new ContentValues();
                v2.put(MediaStore.MediaColumns.IS_PENDING, 0);
                cr.update(uri, v2, null, null);
                return name;
            } catch (Exception e) {
                try { cr.delete(uri, null, null); } catch (Throwable ignored) {}
                throw e;
            }
        }
        File dir = new File(Environment.getExternalStoragePublicDirectory(
                audio ? Environment.DIRECTORY_MUSIC : Environment.DIRECTORY_MOVIES), "NovarioN");
        if (!dir.exists()) dir.mkdirs();
        File dst = new File(dir, name);
        OutputStream out = new FileOutputStream(dst);
        try { stream(f, out, prog); } finally { out.close(); }
        try {
            android.media.MediaScannerConnection.scanFile(c, new String[]{dst.getAbsolutePath()}, null, null);
        } catch (Throwable ignored) {}
        return name;
    }

    /** Download a format to a cache file (Import v2). Blocking, capped. */
    public static File downloadToFile(Context c, Nv181Pure.Fmt f, long capBytes, Prog prog) throws Exception {
        File dst = new File(c.getCacheDir(), "nv181-import." + f.ext());
        OutputStream out = new FileOutputStream(dst);
        final long[] done = {0};
        try {
            stream(f, out, new Prog() {
                public void on(int pct, long d, long total) { done[0] = d; if (prog != null) prog.on(pct, d, total); }
                public boolean cancelled() { return done[0] > capBytes || (prog != null && prog.cancelled()); }
            });
        } finally { out.close(); }
        if (done[0] > capBytes) { dst.delete(); throw new Exception("too big"); }
        return dst;
    }

    static void stream(Nv181Pure.Fmt f, OutputStream out, Prog prog) throws Exception {
        if (f.url.contains(".m3u8") || f.mime.contains("mpegURL")) { streamHls(f.url, out, prog); return; }
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(f.url).openConnection();
            h.setConnectTimeout(12000); h.setReadTimeout(30000);
            h.setInstanceFollowRedirects(true);
            applyNet(h, f.url, UA, f.ref);
            h.setRequestProperty("Accept", "*/*");
            int code = h.getResponseCode();
            storeCookies(h, f.url);
            if (code >= 400) throw new Exception("HTTP " + code);
            long total = h.getContentLengthLong();
            InputStream in = h.getInputStream();
            byte[] buf = new byte[65536];
            long done = 0; int n;
            while ((n = in.read(buf)) > 0) {
                if (prog != null && prog.cancelled()) throw new Exception("cancelled");
                out.write(buf, 0, n);
                done += n;
                if (prog != null) prog.on(total > 0 ? (int) (done * 100 / total) : -1, done, total);
            }
            in.close();
            out.flush();
        } finally { if (h != null) try { h.disconnect(); } catch (Throwable ignored) {} }
    }

    /** HLS: pick the best variant playlist, concat its segments (saved as .ts). */
    static void streamHls(String url, OutputStream out, Prog prog) throws Exception {
        Page p = fetch(url, 500000);
        String body = p.body;
        if (body.contains("#EXT-X-STREAM-INF")) {
            String best = null; long bestBr = -1;
            String[] lines = body.split("\n");
            for (int i = 0; i < lines.length - 1; i++) {
                if (!lines[i].contains("#EXT-X-STREAM-INF")) continue;
                long br = 0;
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("BANDWIDTH=(\\d+)").matcher(lines[i]);
                if (m.find()) br = Long.parseLong(m.group(1));
                String u = lines[i + 1].trim();
                if (u.length() > 0 && !u.startsWith("#") && br >= bestBr) { bestBr = br; best = u; }
            }
            if (best != null) {
                url = new URL(new URL(url), best).toString();
                body = fetch(url, 500000).body;
            }
        }
        List<String> segs = new ArrayList<String>();
        for (String ln : body.split("\n")) {
            ln = ln.trim();
            if (ln.length() > 0 && !ln.startsWith("#")) segs.add(new URL(new URL(url), ln).toString());
        }
        if (segs.isEmpty()) throw new Exception("HLS: no segments");
        long done = 0;
        for (int i = 0; i < segs.size(); i++) {
            if (prog != null && prog.cancelled()) throw new Exception("cancelled");
            HttpURLConnection h = null;
            try {
                h = (HttpURLConnection) new URL(segs.get(i)).openConnection();
                h.setConnectTimeout(12000); h.setReadTimeout(30000);
                applyNet(h, segs.get(i), UA, null);
                InputStream in = h.getInputStream();
                byte[] buf = new byte[65536]; int n;
                while ((n = in.read(buf)) > 0) { out.write(buf, 0, n); done += n; }
                in.close();
            } finally { if (h != null) try { h.disconnect(); } catch (Throwable ignored) {} }
            if (prog != null) prog.on((i + 1) * 100 / segs.size(), done, 0);
        }
        out.flush();
    }

    /** Save an existing local file (chat photo/video) to the gallery. Blocking. */
    public static String saveFileToGallery(Context c, File src, boolean video) throws Exception {
        String ext = video ? "mp4" : "jpg";
        String nm = src.getName();
        int dot = nm.lastIndexOf('.');
        if (dot > 0 && nm.length() - dot <= 5) ext = nm.substring(dot + 1).toLowerCase(java.util.Locale.ROOT);
        Nv181Pure.Fmt f = new Nv181Pure.Fmt("", "", video ? "video/mp4" : "image/jpeg", video ? "video" : "image", true);
        String name = "NovarioN " + System.currentTimeMillis() / 1000 + "." + ext;
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = c.getContentResolver();
            Uri coll = video ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, f.mime);
            v.put(MediaStore.MediaColumns.RELATIVE_PATH,
                    (video ? Environment.DIRECTORY_MOVIES : Environment.DIRECTORY_PICTURES) + "/NovarioN");
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri uri = cr.insert(coll, v);
            if (uri == null) throw new Exception("MediaStore insert failed");
            try {
                OutputStream out = cr.openOutputStream(uri);
                InputStream in = new java.io.FileInputStream(src);
                byte[] buf = new byte[65536]; int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                in.close(); out.close();
                ContentValues v2 = new ContentValues();
                v2.put(MediaStore.MediaColumns.IS_PENDING, 0);
                cr.update(uri, v2, null, null);
                return name;
            } catch (Exception e) {
                try { cr.delete(uri, null, null); } catch (Throwable ignored) {}
                throw e;
            }
        }
        File dir = new File(Environment.getExternalStoragePublicDirectory(
                video ? Environment.DIRECTORY_MOVIES : Environment.DIRECTORY_PICTURES), "NovarioN");
        if (!dir.exists()) dir.mkdirs();
        File dst = new File(dir, name);
        InputStream in = new java.io.FileInputStream(src);
        OutputStream out = new FileOutputStream(dst);
        byte[] buf = new byte[65536]; int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close(); out.close();
        try { android.media.MediaScannerConnection.scanFile(c, new String[]{dst.getAbsolutePath()}, null, null); } catch (Throwable ignored) {}
        return name;
    }

    /**
     * r27 Audio mode + 257 fix macet-macetan: ambil trek audio file apa pun
     * (video, audio langsung fMP4/DASH, HLS .ts hasil concat segmen, webm/opus)
     * jadi .m4a BERSIH satu moov biasa. Remux tanpa re-encode bila codec-nya
     * diterima MediaMuxer, dengan PTS dinormalisasi (Nv256SharePure.PtsFix:
     * mulai 0, monoton, celah/lompatan segmen dirapatkan) — kode lama menulis
     * PTS mentah, yang di player jadi celah hening/stall berulang. Codec yang
     * muxer tolak (Vorbis/MP3/FLAC/Opus lama) atau remux gagal -> re-encode
     * AAC (decode -> encode, PTS dari hitungan frame PCM = kontinu).
     * Nama file unik per panggilan (dulu satu nama cache bersama: dua alur
     * bersamaan bisa saling menimpa file yang sedang dibaca).
     */
    public static File extractAudio(Context c, File src) throws Exception {
        String mime = audioMime(src);
        if (mime == null) throw new Exception("no audio track");
        if (Nv256SharePure.muxableMime(mime, Build.VERSION.SDK_INT)) {
            try { return remuxAudio(c, src); }
            catch (Throwable t) { Log.w("Nv181Dl", "257 remux gagal, re-encode: " + t); }
        }
        return reencodeAac(c, src);
    }

    static String audioMime(File src) {
        MediaExtractor ex = new MediaExtractor();
        try {
            ex.setDataSource(src.getAbsolutePath());
            for (int i = 0; i < ex.getTrackCount(); i++) {
                String mime = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) return mime;
            }
        } catch (Throwable ignored) {
        } finally { try { ex.release(); } catch (Throwable ignored) {} }
        return null;
    }

    static File tmpM4a(Context c) {
        return new File(c.getCacheDir(), "nv257-audio-" + System.nanoTime() + ".m4a");
    }

    /** Remux trek audio -> .m4a, PTS bersih. Melempar bila gagal (file parsial dihapus). */
    static File remuxAudio(Context c, File src) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        MediaMuxer mux = null;
        File dst = tmpM4a(c);
        boolean ok = false;
        try {
            ex.setDataSource(src.getAbsolutePath());
            int track = -1; MediaFormat fmt = null;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                MediaFormat f = ex.getTrackFormat(i);
                String mime = f.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) { track = i; fmt = f; break; }
            }
            if (track < 0) throw new Exception("no audio track");
            int sr = 0;
            try { sr = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE); } catch (Throwable ignored) {}
            Nv256SharePure.PtsFix pts = new Nv256SharePure.PtsFix(
                    Nv256SharePure.frameDurUs(fmt.getString(MediaFormat.KEY_MIME), sr));
            int cap = 512 * 1024;
            try { cap = Math.max(cap, fmt.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)); }
            catch (Throwable ignored) {}
            mux = new MediaMuxer(dst.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            int outTrack = mux.addTrack(fmt);
            ex.selectTrack(track);
            mux.start();
            java.nio.ByteBuffer buf = java.nio.ByteBuffer.allocate(cap);
            android.media.MediaCodec.BufferInfo info = new android.media.MediaCodec.BufferInfo();
            long samples = 0;
            while (true) {
                int n = ex.readSampleData(buf, 0);
                if (n < 0) break;
                if (n == buf.capacity()) {
                    // sample mungkin terpotong buffer: besarkan & baca ulang sample yang sama
                    // (belum advance) — frame terpotong = bunyi putus-putus.
                    java.nio.ByteBuffer big = java.nio.ByteBuffer.allocate(cap * 2);
                    int n2 = ex.readSampleData(big, 0);
                    if (n2 > n) { buf = big; cap = big.capacity(); n = n2; }
                }
                if (n > 0) {
                    info.offset = 0; info.size = n;
                    info.presentationTimeUs = pts.fix(ex.getSampleTime());
                    info.flags = (ex.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0
                            ? android.media.MediaCodec.BUFFER_FLAG_KEY_FRAME : 0;
                    mux.writeSampleData(outTrack, buf, info);
                    samples++;
                }
                if (!ex.advance()) break;
            }
            mux.stop();
            if (samples == 0 || dst.length() == 0) throw new Exception("empty audio");
            ok = true;
            return dst;
        } finally {
            try { ex.release(); } catch (Throwable ignored) {}
            if (mux != null) try { mux.release(); } catch (Throwable ignored) {}
            if (!ok) try { dst.delete(); } catch (Throwable ignored) {}
        }
    }

    /**
     * 257: decode trek audio apa pun -> encode AAC-LC .m4a. PTS ditulis dari
     * hitungan frame PCM yang benar-benar di-encode, jadi timeline kontinu
     * walau sumbernya fMP4/TS/webm bertimestamp lompat-lompat.
     */
    static final class EncDrain { int track = -1; long samples; boolean done; }

    /** Satu langkah encoder -> muxer (dipanggil juga saat menunggu buffer input encoder, anti-deadlock). */
    static void drainEncoder(android.media.MediaCodec enc, MediaMuxer mux,
                             Nv256SharePure.PtsFix pts, EncDrain d, long timeoutUs) throws Exception {
        android.media.MediaCodec.BufferInfo ei = new android.media.MediaCodec.BufferInfo();
        int idx = enc.dequeueOutputBuffer(ei, timeoutUs);
        if (idx == android.media.MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
            if (d.track < 0) { d.track = mux.addTrack(enc.getOutputFormat()); mux.start(); }
        } else if (idx >= 0) {
            java.nio.ByteBuffer out = enc.getOutputBuffer(idx);
            if (out != null && ei.size > 0 && d.track >= 0
                    && (ei.flags & android.media.MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                out.position(ei.offset); out.limit(ei.offset + ei.size);
                android.media.MediaCodec.BufferInfo wi = new android.media.MediaCodec.BufferInfo();
                wi.offset = 0; wi.size = ei.size;
                wi.presentationTimeUs = pts.fix(ei.presentationTimeUs);
                wi.flags = ei.flags & android.media.MediaCodec.BUFFER_FLAG_KEY_FRAME;
                mux.writeSampleData(d.track, out, wi);
                d.samples++;
            }
            boolean eos = (ei.flags & android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
            enc.releaseOutputBuffer(idx, false);
            if (eos) d.done = true;
        }
    }

    static android.media.MediaCodec aacEncoder(int sr, int ch) throws Exception {
        MediaFormat f = MediaFormat.createAudioFormat(
                android.media.MediaFormat.MIMETYPE_AUDIO_AAC, sr, ch);
        f.setInteger(MediaFormat.KEY_AAC_PROFILE,
                android.media.MediaCodecInfo.CodecProfileLevel.AACObjectLC);
        f.setInteger(MediaFormat.KEY_BIT_RATE, ch > 1 ? 192000 : 128000);
        f.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 64 * 1024);
        android.media.MediaCodec e = android.media.MediaCodec.createEncoderByType(
                android.media.MediaFormat.MIMETYPE_AUDIO_AAC);
        e.configure(f, null, null, android.media.MediaCodec.CONFIGURE_FLAG_ENCODE);
        e.start();
        return e;
    }

    static File reencodeAac(Context c, File src) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        android.media.MediaCodec dec = null, enc = null;
        MediaMuxer mux = null;
        File dst = tmpM4a(c);
        boolean ok = false;
        try {
            ex.setDataSource(src.getAbsolutePath());
            int track = -1; MediaFormat fmt = null;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                MediaFormat f = ex.getTrackFormat(i);
                String mime = f.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) { track = i; fmt = f; break; }
            }
            if (track < 0) throw new Exception("no audio track");
            int sr = 44100, ch = 2;
            try { sr = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE); } catch (Throwable ignored) {}
            try { ch = Math.max(1, Math.min(2, fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT))); }
            catch (Throwable ignored) {}
            if (sr <= 0) sr = 44100;
            ex.selectTrack(track);
            try { fmt.setInteger(MediaFormat.KEY_PCM_ENCODING,
                    android.media.AudioFormat.ENCODING_PCM_16BIT); } catch (Throwable ignored) {}
            dec = android.media.MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));
            dec.configure(fmt, null, null, 0);
            dec.start();
            // Encoder dibuat malas sesudah format output decoder diketahui:
            // HE-AAC/SBR sample rate output bisa 2x rate trek; encode dengan
            // rate trek = suara melambat/cepat. sr/ch diperbarui di bawah.
            mux = new MediaMuxer(dst.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            EncDrain drain = new EncDrain();
            Nv256SharePure.PtsFix pts = new Nv256SharePure.PtsFix(
                    Nv256SharePure.frameDurUs("audio/mp4a-latm", sr));
            android.media.MediaCodec.BufferInfo di = new android.media.MediaCodec.BufferInfo();
            boolean srcDone = false, decDone = false, encEosPending = false;
            long pcmFrames = 0;
            long deadline = System.currentTimeMillis() + 10L * 60 * 1000;
            while (!drain.done) {
                if (System.currentTimeMillis() > deadline) throw new Exception("re-encode timeout");
                // sumber -> decoder
                if (!srcDone) {
                    int idx = dec.dequeueInputBuffer(10000);
                    if (idx >= 0) {
                        java.nio.ByteBuffer in = dec.getInputBuffer(idx);
                        int n = in == null ? -1 : ex.readSampleData(in, 0);
                        if (n < 0) {
                            dec.queueInputBuffer(idx, 0, 0, 0,
                                    android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            srcDone = true;
                        } else {
                            dec.queueInputBuffer(idx, 0, n, Math.max(0, ex.getSampleTime()), 0);
                            if (!ex.advance()) { /* EOS dikirim di putaran berikut */ }
                        }
                    }
                }
                // decoder -> encoder (PCM16, potong sesuai buffer encoder)
                if (!decDone) {
                    int idx = dec.dequeueOutputBuffer(di, 10000);
                    if (idx == android.media.MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        try {
                            MediaFormat of = dec.getOutputFormat();
                            int osr = of.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                            int och = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                            if (osr > 0) sr = osr;
                            if (och > 0) ch = Math.max(1, Math.min(2, och));
                        } catch (Throwable ignored) {}
                    } else if (idx >= 0) {
                        if (enc == null) enc = aacEncoder(sr, ch);
                        java.nio.ByteBuffer pcm = dec.getOutputBuffer(idx);
                        int off = di.offset, left = di.size;
                        while (pcm != null && left > 0) {
                            int eidx = enc.dequeueInputBuffer(10000);
                            if (eidx < 0) { drainEncoder(enc, mux, pts, drain, 10000); continue; }
                            java.nio.ByteBuffer ein = enc.getInputBuffer(eidx);
                            int take = Math.min(left, ein.capacity());
                            take -= take % (2 * ch);
                            if (take <= 0) { enc.queueInputBuffer(eidx, 0, 0, 0, 0); break; }
                            pcm.position(off); pcm.limit(off + take);
                            ein.clear(); ein.put(pcm);
                            long t = pcmFrames * 1000000L / sr;
                            enc.queueInputBuffer(eidx, 0, take, t, 0);
                            pcmFrames += take / (2 * ch);
                            off += take; left -= take;
                        }
                        boolean eos = (di.flags
                                & android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                        dec.releaseOutputBuffer(idx, false);
                        if (eos) { decDone = true; encEosPending = true; }
                    }
                }
                if (enc == null) { if (decDone) throw new Exception("no audio track"); continue; }
                if (encEosPending) {
                    int eidx = enc.dequeueInputBuffer(10000);
                    if (eidx >= 0) {
                        enc.queueInputBuffer(eidx, 0, 0, pcmFrames * 1000000L / sr,
                                android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                        encEosPending = false;
                    }
                }
                drainEncoder(enc, mux, pts, drain, 10000);
            }
            if (drain.track < 0 || drain.samples == 0) throw new Exception("empty audio");
            mux.stop();
            if (dst.length() == 0) throw new Exception("empty audio");
            ok = true;
            return dst;
        } finally {
            try { ex.release(); } catch (Throwable ignored) {}
            if (dec != null) try { dec.stop(); dec.release(); } catch (Throwable ignored) {}
            if (enc != null) try { enc.stop(); enc.release(); } catch (Throwable ignored) {}
            if (mux != null) try { mux.release(); } catch (Throwable ignored) {}
            if (!ok) try { dst.delete(); } catch (Throwable ignored) {}
        }
    }

    /** Save an extracted audio file to Music/NovarioN via MediaStore. Blocking. */
    public static String saveAudioToGallery(Context c, File src, String title) throws Exception {
        String name = Nv181Pure.safeName(title, "NovarioN audio") + ".m4a";
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = c.getContentResolver();
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, "audio/mp4");
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/NovarioN");
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri uri = cr.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, v);
            if (uri == null) throw new Exception("MediaStore insert failed");
            try {
                OutputStream out = cr.openOutputStream(uri);
                InputStream in = new java.io.FileInputStream(src);
                byte[] buf = new byte[65536]; int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                in.close(); out.close();
                ContentValues v2 = new ContentValues();
                v2.put(MediaStore.MediaColumns.IS_PENDING, 0);
                cr.update(uri, v2, null, null);
                return name;
            } catch (Exception e) {
                try { cr.delete(uri, null, null); } catch (Throwable ignored) {}
                throw e;
            }
        }
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "NovarioN");
        if (!dir.exists()) dir.mkdirs();
        File dst = new File(dir, name);
        InputStream in = new java.io.FileInputStream(src);
        OutputStream out = new FileOutputStream(dst);
        byte[] buf = new byte[65536]; int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close(); out.close();
        try { android.media.MediaScannerConnection.scanFile(c, new String[]{dst.getAbsolutePath()}, null, null); } catch (Throwable ignored) {}
        return name;
    }

    // ============================================================ history
    static List<String[]> history() {
        List<String[]> out = new ArrayList<String[]>();
        try {
            JSONArray a = new JSONArray(NvCtx.prefs().getString(HIST, "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o != null) out.add(new String[]{o.optString("u"), o.optString("t"), o.optString("s")});
            }
        } catch (Throwable ignored) {}
        return out;
    }
    static void addHistory(String url, String title, String site) {
        try {
            JSONArray keep = new JSONArray();
            keep.put(new JSONObject().put("u", url).put("t", title).put("s", site).put("at", System.currentTimeMillis()));
            for (String[] h : history()) {
                if (keep.length() >= 12) break;
                if (!h[0].equals(url)) keep.put(new JSONObject().put("u", h[0]).put("t", h[1]).put("s", h[2]));
            }
            NvCtx.prefs().edit().putString(HIST, keep.toString()).apply();
        } catch (Throwable ignored) {}
    }

    // ============================================================ UI: Perpustakaan card + sheet
    /** Card placed in Perpustakaan directly below "Buat Proyek". */
    public static View libCard(final Context c, int card, int fg, int fg2, int line, int acc) {
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        int p = Nv120.dp(c, 14);
        r.setPadding(p, p, p, p);
        r.setBackground(Nv120.box(card, Nv120.dp(c, 20), line, 1));
        TextView ic = Nv120.one(c, "\u2193", 22, Nv120.on(acc | 0xFF000000), true);
        ic.setGravity(Gravity.CENTER);
        GradientDrawable g = new Nv225Gd();
        g.setShape(GradientDrawable.OVAL); g.setColor(acc | 0xFF000000);
        ic.setBackground(g);
        r.addView(ic, new LinearLayout.LayoutParams(Nv120.dp(c, 46), Nv120.dp(c, 46)));
        LinearLayout tx = new LinearLayout(c);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Nv120.one(c, t("dl181_card"), 17, fg, true));
        tx.addView(Nv120.one(c, t("dl181_card_s"), 13, fg2, false));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
        tl.leftMargin = Nv120.dp(c, 14);
        r.addView(tx, tl);
        r.addView(Nv120.one(c, "\u203A", 24, fg2, false));
        r.setContentDescription(t("dl181_card"));
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Activity a = c instanceof Activity ? (Activity) c : Nv120.act();
            if (a != null) show(a);
        }});
        return r;
    }

    /** r27 Seal-style bottom sheet (Nova photo): "Konfigurasikan sebelum unduh" /
     *  "Sesuaikan unduhan ini", Jenis pengunduhan Audio|Video (Video default),
     *  Preferensi format chips (Kualitas 480/720/1080/2K, Kualitas terbaik, Format…),
     *  link input, Batalkan / Unduh. Progress + cancel + history kept. */
    public static void show(final Activity a) {
        if (a == null) return;
        final Nv120.Th th = Nv120.th(a);
        LinearLayout col = Nv120Pl.col(a);
        int p = Nv120.dp(a, 20);
        col.setPadding(p, Nv120.dp(a, 18), p, Nv120.dp(a, 18));
        col.addView(Nv120.tv(a, t("dl183_title"), 19, th.fg, true));
        col.addView(Nv120.tv(a, t("dl183_sub"), 13, th.fg2, false));

        final boolean[] audioMode = {false};          // Video default selected
        final int[] pref = {0};                        // 0 Kualitas(cap) 1 Terbaik 2 Format…
        final int[] cap = {720};

        TextView kindLab = Nv120.tv(a, t("dl183_kind"), 14, th.fg, true);
        kindLab.setPadding(0, Nv120.dp(a, 16), 0, Nv120.dp(a, 8));
        col.addView(kindLab);
        LinearLayout seg = new LinearLayout(a);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setBackground(Nv120.box(th.card2, Nv120.dp(a, 16), th.line, 1));
        seg.setPadding(Nv120.dp(a, 4), Nv120.dp(a, 4), Nv120.dp(a, 4), Nv120.dp(a, 4));
        final TextView segAudio = segBtn(a, th, t("dl183_audio"));
        final TextView segVideo = segBtn(a, th, t("dl183_video"));
        seg.addView(segAudio, new LinearLayout.LayoutParams(0, -2, 1f));
        seg.addView(segVideo, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(seg, new LinearLayout.LayoutParams(-1, -2));

        TextView prefLab = Nv120.tv(a, t("dl183_pref"), 14, th.fg, true);
        prefLab.setPadding(0, Nv120.dp(a, 16), 0, Nv120.dp(a, 8));
        col.addView(prefLab);
        final LinearLayout chipRow = new LinearLayout(a);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        final TextView[] prefChips = new TextView[3];
        String[] prefNames = {t("dl183_quality"), t("dl183_best"), t("dl183_format")};
        for (int i = 0; i < 3; i++) {
            prefChips[i] = chip(a, th, prefNames[i]);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
            if (i > 0) cl.leftMargin = Nv120.dp(a, 8);
            chipRow.addView(prefChips[i], cl);
        }
        col.addView(chipRow);
        final LinearLayout qRow = new LinearLayout(a);
        qRow.setOrientation(LinearLayout.HORIZONTAL);
        qRow.setPadding(0, Nv120.dp(a, 10), 0, 0);
        final TextView[] qChips = new TextView[Nv183Pure.QUALITIES.length];
        for (int i = 0; i < qChips.length; i++) {
            qChips[i] = chip(a, th, Nv183Pure.qualityLabel(Nv183Pure.QUALITIES[i]));
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
            if (i > 0) cl.leftMargin = Nv120.dp(a, 8);
            qRow.addView(qChips[i], cl);
        }
        col.addView(qRow);

        final EditText in = new EditText(a);
        in.setHint(t("dl183_link"));
        in.setSingleLine(false); in.setMaxLines(3);
        in.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        in.setTextColor(Nv120.on(th.card)); in.setHintTextColor(Nv120.on2(th.card));
        in.setBackground(Nv120.box(th.card2, Nv120.dp(a, 14), th.line, 1));
        in.setPadding(Nv120.dp(a, 14), Nv120.dp(a, 12), Nv120.dp(a, 14), Nv120.dp(a, 12));
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(-1, -2);
        il.topMargin = Nv120.dp(a, 16);
        col.addView(in, il);
        final TextView paste = btn(a, th, t("dl181_paste"), false);
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-2, -2);
        pl.topMargin = Nv120.dp(a, 8);
        col.addView(paste, pl);

        final TextView status = Nv120.tv(a, "", 13, th.fg2, false);
        status.setPadding(0, Nv120.dp(a, 10), 0, 0);
        col.addView(status);
        final LinearLayout fmtBox = Nv120Pl.col(a);
        col.addView(fmtBox);
        final ProgressBar bar = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100); bar.setVisibility(View.GONE);
        LinearLayout.LayoutParams bal = new LinearLayout.LayoutParams(-1, -2);
        bal.topMargin = Nv120.dp(a, 12);
        col.addView(bar, bal);
        final TextView cancel = btn(a, th, t("dl181_cancel"), false);
        cancel.setVisibility(View.GONE);
        LinearLayout.LayoutParams cal = new LinearLayout.LayoutParams(-1, -2);
        cal.topMargin = Nv120.dp(a, 8);
        col.addView(cancel, cal);
        TextView lim = Nv120.tv(a, t("dl181_limits"), 12, th.fg2, false);
        lim.setPadding(0, Nv120.dp(a, 14), 0, 0);
        col.addView(lim);
        final List<String[]> hist = history();
        if (!hist.isEmpty()) {
            TextView hh = Nv120.tv(a, t("dl181_hist"), 15, th.fg, true);
            hh.setPadding(0, Nv120.dp(a, 16), 0, Nv120.dp(a, 6));
            col.addView(hh);
            for (final String[] h : hist) {
                TextView row = Nv120.one(a, Nv181Pure.siteLabel(h[2]) + " · " + (h[1].length() > 0 ? h[1] : h[0]), 13, th.fg2, false);
                row.setPadding(0, Nv120.dp(a, 7), 0, Nv120.dp(a, 7));
                row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { in.setText(h[0]); } });
                col.addView(row);
            }
        }
        // Batalkan / Unduh pinned as the last row of the sheet
        LinearLayout btnRow = new LinearLayout(a);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        final TextView batal = btn(a, th, t("dl183_cancel2"), false);
        final TextView unduh = btn(a, th, t("dl183_go"), true);
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, -2, 1f);
        b1.rightMargin = Nv120.dp(a, 10);
        btnRow.addView(batal, b1);
        btnRow.addView(unduh, new LinearLayout.LayoutParams(0, -2, 1.4f));
        LinearLayout.LayoutParams brl = new LinearLayout.LayoutParams(-1, -2);
        brl.topMargin = Nv120.dp(a, 18);
        col.addView(btnRow, brl);

        ScrollView sv = new ScrollView(a);
        sv.addView(col);
        final Dialog d = Nv120Pl.sheet(a, th, sv);
        final boolean[] cancelled = {false};
        final boolean[] busy = {false};

        final Runnable paint = new Runnable() { public void run() {
            paintSeg(a, th, segAudio, audioMode[0]);
            paintSeg(a, th, segVideo, !audioMode[0]);
            for (int i = 0; i < 3; i++) paintChip(a, th, prefChips[i], pref[0] == i);
            qRow.setVisibility(!audioMode[0] && pref[0] == 0 ? View.VISIBLE : View.GONE);
            for (int i = 0; i < qChips.length; i++)
                paintChip(a, th, qChips[i], cap[0] == Nv183Pure.QUALITIES[i]);
        }};
        segAudio.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { audioMode[0] = true; paint.run(); } });
        segVideo.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { audioMode[0] = false; paint.run(); } });
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            prefChips[i].setOnClickListener(new View.OnClickListener() { public void onClick(View v) { pref[0] = idx; paint.run(); } });
        }
        for (int i = 0; i < qChips.length; i++) {
            final int q = Nv183Pure.QUALITIES[i];
            qChips[i].setOnClickListener(new View.OnClickListener() { public void onClick(View v) { cap[0] = q; pref[0] = 0; paint.run(); } });
        }
        paint.run();
        paste.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try {
                ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData cd = cm == null ? null : cm.getPrimaryClip();
                if (cd != null && cd.getItemCount() > 0) in.setText(String.valueOf(cd.getItemAt(0).coerceToText(a)));
            } catch (Throwable ignored) {}
        }});
        batal.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            if (busy[0]) cancelled[0] = true; else d.dismiss();
        }});
        cancel.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { cancelled[0] = true; } });
        unduh.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            if (busy[0]) return;
            final String url = Nv181Pure.cleanUrl(in.getText().toString());
            if (url.length() == 0 || Nv181Pure.site(url).length() == 0) { NvUtil.toast(t("dl181_bad")); return; }
            busy[0] = true; cancelled[0] = false;
            unduh.setEnabled(false); fmtBox.removeAllViews();
            status.setText(t("dl181_loading"));
            bar.setVisibility(View.VISIBLE); bar.setIndeterminate(true);
            cancel.setVisibility(View.VISIBLE);
            final boolean audio = audioMode[0];
            final int prefSel = pref[0], capSel = cap[0];
            new Thread(new Runnable() { public void run() {
                final Result r = resolve(url);
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    if (r.formats.isEmpty()) {
                        busy[0] = false; unduh.setEnabled(true);
                        bar.setVisibility(View.GONE); cancel.setVisibility(View.GONE);
                        status.setText(t("dl181_none"));
                        return;
                    }
                    if (prefSel == 2 && !audio) {
                        // Format…: list every format, tap one to download it
                        busy[0] = false; unduh.setEnabled(true);
                        bar.setVisibility(View.GONE); cancel.setVisibility(View.GONE);
                        status.setText(Nv181Pure.siteLabel(r.site) + " · " + r.title + "\n" + t("dl181_pick"));
                        for (final Nv181Pure.Fmt f : r.formats) {
                            final TextView row = Nv120.tv(a, f.label, 14, th.fg, false);
                            row.setPadding(Nv120.dp(a, 12), Nv120.dp(a, 11), Nv120.dp(a, 12), Nv120.dp(a, 11));
                            row.setBackground(Nv120.box(th.card, Nv120.dp(a, 14), th.line, 1));
                            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
                            rl.topMargin = Nv120.dp(a, 8);
                            row.setOnClickListener(new View.OnClickListener() { public void onClick(View vv) {
                                startDownload(a, th, r, f, false, status, bar, cancel, unduh, busy, cancelled);
                            }});
                            fmtBox.addView(row, rl);
                        }
                        return;
                    }
                    Nv181Pure.Fmt f;
                    if (audio) {
                        f = Nv183Pure.pickAudio(r.formats);
                        if (f == null) f = Nv183Pure.pickForQuality(r.formats, 0);   // extract from video
                        if (f == null) {
                            busy[0] = false; unduh.setEnabled(true);
                            bar.setVisibility(View.GONE); cancel.setVisibility(View.GONE);
                            status.setText(t("dl183_noaudio"));
                            return;
                        }
                    } else {
                        f = Nv183Pure.pickForQuality(r.formats, prefSel == 1 ? 0 : capSel);
                    }
                    if (f == null) {
                        busy[0] = false; unduh.setEnabled(true);
                        bar.setVisibility(View.GONE); cancel.setVisibility(View.GONE);
                        status.setText(t("dl181_none"));
                        return;
                    }
                    startDownload(a, th, r, f, audio, status, bar, cancel, unduh, busy, cancelled);
                }});
            }}, "nv183-resolve").start();
        }});
        d.show();
    }

    static void startDownload(final Activity a, final Nv120.Th th, final Result r,
                              final Nv181Pure.Fmt f, final boolean audio,
                              final TextView status, final ProgressBar bar, final TextView cancel,
                              final TextView unduh, final boolean[] busy, final boolean[] cancelled) {
        busy[0] = true; cancelled[0] = false;
        unduh.setEnabled(false);
        cancel.setVisibility(View.VISIBLE);
        bar.setVisibility(View.VISIBLE); bar.setIndeterminate(true);
        final String actual = audio ? t("dl183_audio") : Nv183Pure.actualLabel(f);
        status.setText(Nv181Pure.siteLabel(r.site) + " · " + r.title + "\n"
                + t("dl183_actual") + ": " + actual + " · " + f.label);
        new Thread(new Runnable() { public void run() {
            String err = null;
            try {
                Prog prog = new Prog() {
                    public void on(final int pct, long done, long total) {
                        NvUtil.MAIN.post(new Runnable() { public void run() {
                            if (pct >= 0) { bar.setIndeterminate(false); bar.setProgress(pct); }
                            status.setText(t("dl183_go") + " " + actual + (pct >= 0 ? " " + pct + "%" : "…"));
                        }});
                    }
                    public boolean cancelled() { return cancelled[0]; }
                };
                if (audio && !"audio".equals(f.kind)) {
                    File vid = downloadToFile(a, f, 300L * 1024 * 1024, prog);
                    try {
                        File m4a = extractAudio(a, vid);
                        saveAudioToGallery(a, m4a, r.title);
                        m4a.delete();
                    } finally { vid.delete(); }
                } else {
                    downloadToGallery(a, f, r.title, prog);
                }
                addHistory(r.finalUrl, r.title + " [" + actual + "]", r.site);
            } catch (Throwable e) { err = String.valueOf(e.getMessage()); Log.w(NvCtx.TAG, "183 dl", e); }
            final String fe = err;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                busy[0] = false; unduh.setEnabled(true);
                cancel.setVisibility(View.GONE); bar.setVisibility(View.GONE);
                if (fe == null) {
                    status.setText(t("dl181_saved") + " · " + t("dl183_actual") + ": " + actual);
                    NvUtil.toast(t("dl181_saved"));
                } else if ("cancelled".equals(fe)) status.setText(t("dl181_cancelled"));
                else status.setText(t("dl181_fail") + " (" + fe + ")");
            }});
        }}, "nv183-download").start();
    }

    static TextView segBtn(Activity a, Nv120.Th th, String s) {
        TextView v = Nv120.tv(a, s, 15, th.fg, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(Nv120.dp(a, 10), Nv120.dp(a, 11), Nv120.dp(a, 10), Nv120.dp(a, 11));
        return v;
    }
    static void paintSeg(Activity a, Nv120.Th th, TextView v, boolean sel) {
        v.setTextColor(sel ? Nv120.on(th.acc | 0xFF000000) : th.fg2);
        v.setBackground(sel ? Nv120.box(th.acc | 0xFF000000, Nv120.dp(a, 13), 0, 1) : null);
    }
    static TextView chip(Activity a, Nv120.Th th, String s) {
        TextView v = Nv120.tv(a, s, 14, th.fg, false);
        v.setGravity(Gravity.CENTER);
        v.setPadding(Nv120.dp(a, 14), Nv120.dp(a, 9), Nv120.dp(a, 14), Nv120.dp(a, 9));
        return v;
    }
    static void paintChip(Activity a, Nv120.Th th, TextView v, boolean sel) {
        v.setTextColor(sel ? Nv120.on(th.acc | 0xFF000000) : th.fg);
        v.setBackground(Nv120.box(sel ? th.acc | 0xFF000000 : th.card2, Nv120.dp(a, 999), sel ? 0 : th.line, 1));
    }

    static TextView btn(Activity a, Nv120.Th th, String s, boolean main) {
        TextView v = Nv120.tv(a, s, 15, main ? Nv120.on(th.acc | 0xFF000000) : th.fg, true);
        v.setGravity(Gravity.CENTER);
        v.setPadding(Nv120.dp(a, 10), Nv120.dp(a, 13), Nv120.dp(a, 10), Nv120.dp(a, 13));
        v.setBackground(Nv120.box(main ? th.acc | 0xFF000000 : th.card, Nv120.dp(a, 16), main ? 0 : th.line, 1));
        return v;
    }
}
