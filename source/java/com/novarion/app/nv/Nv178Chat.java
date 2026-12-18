package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import org.json.JSONObject;

/**
 * NovarioN 1.23 r22 task 13: IG-style DM helpers — texts (6 languages), local media store,
 * photo compression for the chunked mailbox transport, Listen Together room creation.
 * Media files live only on the phone (filesDir/nv178media), like chat history itself.
 */
public final class Nv178Chat {
    private Nv178Chat() {}

    static {
        Nv105T.p("ch178_pin", "Pin chat", "Sematkan obrolan", "Épingler la discussion", "Csevegés rögzítése", "チャットを固定", "置頂傾偈");
        Nv105T.p("ch178_unpin", "Unpin chat", "Lepas sematan", "Désépingler", "Rögzítés feloldása", "固定を解除", "取消置頂");
        Nv105T.p("ch178_pinned", "Pinned", "Disematkan", "Épinglée", "Rögzítve", "固定済み", "已置頂");
        Nv105T.p("ch178_react", "React", "Beri reaksi", "Réagir", "Reakció", "リアクション", "俾反應");
        Nv105T.p("ch178_sticker", "Stickers", "Stiker", "Stickers", "Matricák", "スタンプ", "貼圖");
        Nv105T.p("ch178_gallery", "Gallery", "Galeri", "Galerie", "Galéria", "ギャラリー", "相簿");
        Nv105T.p("ch178_photo", "Photo", "Foto", "Photo", "Fotó", "写真", "相片");
        Nv105T.p("ch178_video", "Video", "Video", "Vidéo", "Videó", "動画", "影片");
        Nv105T.p("ch178_voice", "Voice message", "Pesan suara", "Message vocal", "Hangüzenet", "ボイスメッセージ", "語音訊息");
        Nv105T.p("ch178_loc", "Location", "Lokasi", "Position", "Helyszín", "位置情報", "位置");
        Nv105T.p("ch178_loc_note", "NovarioN has no location permission, so your position is never read automatically. Type a place name or coordinates (lat,lng); it is sent only when you tap Send.",
                "NovarioN tidak punya izin lokasi, jadi posisimu tidak pernah dibaca otomatis. Ketik nama tempat atau koordinat (lat,lng); hanya terkirim saat kamu ketuk Kirim.",
                "NovarioN n'a pas l'autorisation de position : elle n'est jamais lue automatiquement. Saisissez un lieu ou des coordonnées (lat,lng) ; envoyé seulement si vous touchez Envoyer.",
                "A NovarioN-nak nincs helyengedélye, a pozíciód sosem olvasódik be magától. Írj helynevet vagy koordinátát (lat,lng); csak a Küldés megérintésekor megy el.",
                "NovarioN には位置情報の権限がないため、現在地が自動で読まれることはありません。場所名か座標 (lat,lng) を入力してください。送信をタップした時だけ送られます。",
                "NovarioN 冇位置權限,所以永遠唔會自動讀你嘅位置。輸入地點名或者座標 (lat,lng);撳傳送先會送出。");
        Nv105T.p("ch178_loc_hint", "Place name or -6.2,106.8", "Nama tempat atau -6.2,106.8", "Lieu ou -6.2,106.8", "Hely vagy -6.2,106.8", "場所名または -6.2,106.8", "地點名或者 -6.2,106.8");
        Nv105T.p("ch178_loc_send", "Send location", "Kirim lokasi", "Envoyer la position", "Helyszín küldése", "位置を送信", "傳送位置");
        Nv105T.p("ch178_loc_open", "Open in Maps", "Buka di Maps", "Ouvrir dans Maps", "Megnyitás térképen", "マップで開く", "喺地圖開啟");
        Nv105T.p("ch178_attach", "Attach", "Lampirkan", "Joindre", "Csatolás", "添付", "附加");
        Nv105T.p("ch178_sending", "Sending…", "Mengirim…", "Envoi…", "Küldés…", "送信中…", "傳送緊…");
        Nv105T.p("ch178_media_fail", "Could not send that. Try a smaller file.", "Gagal mengirim. Coba berkas yang lebih kecil.", "Envoi impossible. Essayez un fichier plus petit.", "Nem sikerült elküldeni. Próbálj kisebb fájlt.", "送信できませんでした。小さいファイルでお試しください。", "傳送唔到。試下細啲嘅檔案。");
        Nv105T.p("ch178_vid_prev", "Video preview only — the full video is too large for chat", "Hanya pratinjau video — video penuh terlalu besar untuk obrolan", "Aperçu vidéo seulement — la vidéo complète est trop lourde", "Csak videó-előnézet — a teljes videó túl nagy a csevegéshez", "動画プレビューのみ — 本体はチャットには大きすぎます", "只係影片預覽 — 完整影片太大,傳送唔到");
        Nv105T.p("ch178_rec", "Recording… %s", "Merekam… %s", "Enregistrement… %s", "Felvétel… %s", "録音中… %s", "錄緊… %s");
        Nv105T.p("ch178_rec_send", "Send voice message", "Kirim pesan suara", "Envoyer le message vocal", "Hangüzenet küldése", "ボイスメッセージを送信", "傳送語音訊息");
        Nv105T.p("ch178_mic_denied", "Microphone permission is needed for voice messages", "Izin mikrofon diperlukan untuk pesan suara", "L'autorisation du micro est requise", "Hangüzenethez mikrofonengedély kell", "ボイスメッセージにはマイク権限が必要です", "語音訊息需要咪高峰權限");
        Nv105T.p("ch178_active", "Active %s ago", "Aktif %s lalu", "Actif il y a %s", "%s aktív volt", "%s前にアクティブ", "%s前活躍");
        Nv105T.p("ch178_offline", "Offline", "Offline", "Hors ligne", "Offline", "オフライン", "離線");
        Nv105T.p("ch178_lt", "Listen Together room", "Ruang Dengar Bersama", "Salon Écouter ensemble", "Közös hallgatás szoba", "一緒に聴くルーム", "一齊聽房間");
        Nv105T.p("ch178_lt_making", "Creating room and inviting…", "Membuat ruang dan mengundang…", "Création du salon et invitation…", "Szoba létrehozása és meghívás…", "ルームを作成して招待中…", "建立緊房間同邀請緊…");
        Nv105T.p("ch178_lt_fail", "Could not create the room here. Open Listen Together first.", "Tidak bisa membuat ruang dari sini. Buka Dengar Bersama dulu.", "Impossible de créer le salon ici. Ouvrez d'abord Écouter ensemble.", "Itt nem hozható létre szoba. Nyisd meg előbb a Közös hallgatást.", "ここではルームを作成できません。先に一緒に聴くを開いてください。", "喺呢度建立唔到房間。先開啟一齊聽。");
        Nv105T.p("ch178_copy", "Copy", "Salin", "Copier", "Másolás", "コピー", "複製");
        Nv105T.p("ch178_img_msg", "Photo", "Foto", "Photo", "Fotó", "写真", "相片");
        Nv105T.p("ch178_vid_msg", "Video", "Video", "Vidéo", "Videó", "動画", "影片");
        Nv105T.p("ch178_voice_msg", "Voice message", "Pesan suara", "Message vocal", "Hangüzenet", "ボイスメッセージ", "語音訊息");
        Nv105T.p("ch178_loc_msg", "Location", "Lokasi", "Position", "Helyszín", "位置情報", "位置");
    }

    public static void init() {}   // touch: registers the texts above

    static String t(String k) { return Nv105T.t(k); }

    // ------------------------------------------------------------------ local media store
    static File mediaDir(Context c) {
        File d = new File(c.getFilesDir(), "nv178media");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    static File mediaFile(Context c, String id, String mime) {
        return new File(mediaDir(c), id + "." + Nv178ChatPure.extFor(mime));
    }

    static File findMedia(Context c, String id) {
        if (!Nv178ChatPure.idOk(id)) return null;
        File[] fs = mediaDir(c).listFiles();
        if (fs != null) for (File f : fs) if (f.getName().startsWith(id + ".")) return f;
        return null;
    }

    static void dropMedia(Context c, String id) {
        File f = findMedia(c, id);
        if (f != null) try { f.delete(); } catch (Throwable ignored) {}
    }

    static boolean writeMedia(Context c, String id, String mime, byte[] data) {
        try {
            FileOutputStream o = new FileOutputStream(mediaFile(c, id, mime));
            o.write(data); o.close();
            return true;
        } catch (Throwable t) { Log.w(NvCtx.TAG, "178 write media", t); return false; }
    }

    static byte[] readAll(InputStream in, int cap) throws Exception {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            o.write(buf, 0, n);
            if (o.size() > cap) return null;
        }
        return o.toByteArray();
    }

    // ------------------------------------------------------------------ envelope (song field)
    /** Final local envelope stored in msg.song; also the shape old clients see as a plain card (t = label). */
    static String envelope(String kind, String mime, int durSec, int w, int h, String label) {
        try {
            JSONObject j = new JSONObject();
            j.put("k", kind); j.put("mime", mime == null ? "" : mime);
            j.put("dur", durSec); j.put("w", w); j.put("h", h);
            j.put("t", label == null ? "" : label); j.put("a", ""); j.put("i", ""); j.put("th", "");
            return j.toString();
        } catch (Throwable t) { return ""; }
    }

    static String chunkEnvelope(String mid, String kind, String mime, int idx, int n, int durSec, int w, int h, String cap, String label) {
        try {
            JSONObject j = new JSONObject();
            j.put("k", "chunk"); j.put("mid", mid); j.put("kind", kind); j.put("mime", mime);
            j.put("idx", idx); j.put("n", n); j.put("dur", durSec); j.put("w", w); j.put("h", h);
            j.put("cap", cap == null ? "" : cap);
            j.put("t", label == null ? "" : label); j.put("a", ""); j.put("i", ""); j.put("th", "");
            return j.toString();
        } catch (Throwable t) { return ""; }
    }

    static String reactEnvelope(String emoji) {
        try {
            JSONObject j = new JSONObject();
            j.put("k", "react"); j.put("e", emoji);
            j.put("t", emoji); j.put("a", ""); j.put("i", ""); j.put("th", "");
            return j.toString();
        } catch (Throwable t) { return ""; }
    }

    static String locEnvelope(double lat, double lng, String label) {
        try {
            JSONObject j = new JSONObject();
            j.put("k", "loc"); j.put("lat", lat); j.put("lng", lng);
            j.put("t", label == null ? "" : label); j.put("a", ""); j.put("i", ""); j.put("th", "");
            return j.toString();
        } catch (Throwable t) { return ""; }
    }

    // ------------------------------------------------------------------ photo compression
    /** Decode + rotate + shrink a picked photo to a JPEG that fits the mailbox cap. Null on failure. */
    static byte[] compressPhoto(Context c, Uri uri, int[] whOut) {
        try {
            BitmapFactory.Options bo = new BitmapFactory.Options();
            bo.inJustDecodeBounds = true;
            InputStream in = c.getContentResolver().openInputStream(uri);
            BitmapFactory.decodeStream(in, null, bo);
            if (in != null) in.close();
            int sample = 1;
            while (Math.max(bo.outWidth, bo.outHeight) / (sample * 2) >= 720) sample *= 2;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            in = c.getContentResolver().openInputStream(uri);
            Bitmap bm = BitmapFactory.decodeStream(in, null, o);
            if (in != null) in.close();
            if (bm == null) return null;
            bm = rotate(c, uri, bm);
            return shrinkJpeg(bm, whOut);
        } catch (Throwable t) { Log.w(NvCtx.TAG, "178 photo", t); return null; }
    }

    static Bitmap rotate(Context c, Uri uri, Bitmap bm) {
        try {
            InputStream in = c.getContentResolver().openInputStream(uri);
            if (in == null) return bm;
            int ori = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            in.close();
            int deg = ori == ExifInterface.ORIENTATION_ROTATE_90 ? 90 : ori == ExifInterface.ORIENTATION_ROTATE_180 ? 180
                    : ori == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
            if (deg == 0) return bm;
            Matrix m = new Matrix(); m.postRotate(deg);
            Bitmap r = Bitmap.createBitmap(bm, 0, 0, bm.getWidth(), bm.getHeight(), m, true);
            if (r != bm) bm.recycle();
            return r;
        } catch (Throwable t) { return bm; }
    }

    /** JPEG bytes <= ~48 KB (<=36 mailbox chunks), stepping quality then size down. */
    static byte[] shrinkJpeg(Bitmap bm, int[] whOut) {
        Bitmap cur = bm;
        for (int round = 0; round < 6; round++) {
            for (int q = 72; q >= 34; q -= 12) {
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                cur.compress(Bitmap.CompressFormat.JPEG, q, o);
                byte[] b = o.toByteArray();
                if (b.length <= 48000) {
                    if (whOut != null && whOut.length >= 2) { whOut[0] = cur.getWidth(); whOut[1] = cur.getHeight(); }
                    return b;
                }
            }
            int w = Math.max(160, cur.getWidth() * 3 / 4), h = Math.max(160, cur.getHeight() * 3 / 4);
            if (w == cur.getWidth()) break;
            cur = Bitmap.createScaledBitmap(cur, w, h, true);
        }
        return null;
    }

    // ------------------------------------------------------------------ Listen Together room
    /** Manager captured while MainActivity is in front (chat opens on top of it). Reflection: rebranded class. */
    static volatile Object LT_MGR;

    static void captureLtMgr() {
        try {
            Object m = Nv113.ltManager();
            if (m != null) LT_MGR = m;
        } catch (Throwable ignored) {}
    }

    /** Create a room (or reuse the current one). Returns false when no manager was captured. */
    static boolean createRoom() {
        captureLtMgr();
        Object m = LT_MGR;
        if (m == null) return false;
        if (Nv113.roomCode() != null) return true;
        try {
            m.getClass().getMethod("createRoom", String.class).invoke(m, Nv112.name());
            return true;
        } catch (Throwable t) { Log.w(NvCtx.TAG, "178 createRoom", t); return false; }
    }
}
