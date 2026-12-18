package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.zip.GZIPInputStream;

/**
 * NovarioN 1.22 vc32 task 1: the AI vocal-removal tools are a separate, optional download ("AI pack"), so the APK stays small.
 * Hosted as the GitHub PRE-RELEASE "nvai-pack-1" of NatanaelSimarmata/NovarioN (the updater only reads /releases/latest, which
 * never returns pre-releases, and the changelog list skips tags starting with "nvai-").
 * Files go to app-private storage (files/nvai-pack-1). Every file is checked with SHA-256; downloads resume (HTTP Range) and retry.
 * Without the pack the editor uses the old instrumental search + on-device centre removal.
 */
public final class Nv132Pack {
    static final String TAG = "Nv132Pack", TAGV = "nvai-pack-1";
    static final String BASE = "https://github.com/NatanaelSimarmata/NovarioN/releases/download/" + TAGV + "/";
    static final String MODEL = "nvai-scnet.int8.onnx", ENGINE = "nvai-engine.jar";
    static final String PREF = "nv132_pack", K_ASKED = "asked";

    /** name in the release, local name, size in the release, sha256 of the release file, gzip */
    static final Object[][] FILES = {
        {MODEL, MODEL, 12900277L, "98228931494151762a1c4ab1ec7899a894b1f81fd4a509921a9d2f9bacc50845", false},
        {"libonnxruntime.so.gz", "libonnxruntime.so", 13720337L, "391fca40aa93b6c9fffe339b37e022795be26d62d5664accdc5ca003a2f88f96", true},
        {"libonnxruntime4j_jni.so.gz", "libonnxruntime4j_jni.so", 35292L, "2d0a53e2525648af260741b43cf6f3a1b7ab17db14e55d202e4f8406d55aa200", true},
        {ENGINE, ENGINE, 66037L, "61a53163ffd3eb8183830c092a296bbfe680d8e74ce4166187d7dd79bf2d5ae9", false},
        {"LICENSE-scnet.txt", "LICENSE-scnet.txt", 1067L, "0bdf1b69335198118ab16cfc50d337b496b8c6d90e83beeaba4643781ab62513", false},
        {"LICENSE-onnxruntime.txt", "LICENSE-onnxruntime.txt", 1073L, "2f07c72751aed99790b8a4869cf2311df85a860b22ded05fa22803587a48922c", false},
    };

    static volatile boolean busy;
    static volatile int pct = -1;

    static {
        Nv105T.p("ai132_q", "Download extra AI tools (±%1$d MB) to remove vocals more cleanly?",
                "Unduh alat AI tambahan (±%1$d MB) untuk hapus vokal lebih bersih?",
                "Télécharger les outils IA (±%1$d Mo) pour retirer la voix plus proprement ?",
                "Letöltöd a kiegészítő MI-eszközöket (±%1$d MB) a tisztább énekeltávolításhoz?",
                "ボーカルをよりきれいに除去する追加 AI ツール（約 %1$d MB）をダウンロードしますか？",
                "要下載額外的 AI 工具（約 %1$d MB）以更乾淨地移除人聲嗎？");
        Nv105T.p("ai132_q_s", "Used for Musik latar when no official instrumental is found. Without it the old method is used. All AI models are downloaded or deleted in one place: Settings › Storage › AI tools.",
                "Dipakai untuk Musik latar jika instrumental resmi tidak ditemukan. Tanpa ini, cara lama yang dipakai. Semua model AI diunduh atau dihapus di satu tempat: Pengaturan › Penyimpanan › Alat AI.",
                "Utilisé pour la musique de fond quand aucun instrumental officiel n'est trouvé. Sinon l'ancienne méthode est utilisée. Tous les modèles IA se gèrent dans Réglages › Stockage › Outils IA.",
                "A háttérzenéhez kell, ha nincs hivatalos instrumentális. Nélküle a régi módszer fut. Minden MI-modell egy helyen kezelhető: Beállítások › Tárhely › MI-eszközök.",
                "公式インストが見つからないときの背景音楽に使います。なしでも従来の方法で動作します。AI モデルは設定 › ストレージ › AI ツールで一括管理します。",
                "找不到官方伴奏時用於背景音樂。沒有它則使用舊方法。所有 AI 模型都在設定 › 儲存空間 › AI 工具一處管理。");
        Nv105T.p("ai132_dl", "Download", "Unduh", "Télécharger", "Letöltés", "ダウンロード", "下載");
        Nv105T.p("ai132_later", "Later", "Nanti", "Plus tard", "Később", "後で", "稍後");
        Nv105T.p("ai132_p", "Downloading AI tools… %1$d%%", "Mengunduh alat AI… %1$d%%", "Téléchargement des outils IA… %1$d %%",
                "MI-eszközök letöltése… %1$d%%", "AI ツールをダウンロード中… %1$d%%", "正在下載 AI 工具… %1$d%%");
        Nv105T.p("ai132_ok", "AI tools ready", "Alat AI siap", "Outils IA prêts", "MI-eszközök készen", "AI ツールの準備完了", "AI 工具已就緒");
        Nv105T.p("ai132_fail", "AI tools download failed — check the connection and try again", "Unduh alat AI gagal — cek koneksi lalu coba lagi",
                "Échec du téléchargement — vérifiez la connexion et réessayez", "A letöltés sikertelen — ellenőrizd a kapcsolatot", "ダウンロードに失敗しました — 接続を確認して再試行",
                "下載失敗 — 請檢查連線後重試");
        Nv105T.p("ai132_set", "AI tools", "Alat AI", "Outils IA", "MI-eszközök", "AI ツール", "AI 工具");
        Nv105T.p("ai132_row", "AI tools for removing vocals", "Alat AI hapus vokal", "Outils IA pour retirer la voix", "MI-eszközök énekeltávolításhoz", "ボーカル除去 AI ツール", "AI 移除人聲工具");
        Nv105T.p("ai132_row_off", "Not downloaded (±%1$d MB) · tap to download", "Belum diunduh (±%1$d MB) · ketuk untuk unduh",
                "Non téléchargés (±%1$d Mo) · touchez pour télécharger", "Nincs letöltve (±%1$d MB) · koppints", "未ダウンロード（約 %1$d MB）・タップで取得", "尚未下載（約 %1$d MB）· 點按下載");
        Nv105T.p("ai132_row_on", "Downloaded (%1$d MB) · tap to delete", "Sudah diunduh (%1$d MB) · ketuk untuk hapus",
                "Téléchargés (%1$d Mo) · touchez pour supprimer", "Letöltve (%1$d MB) · koppints a törléshez", "ダウンロード済み（%1$d MB）・タップで削除", "已下載（%1$d MB）· 點按刪除");
        Nv105T.p("ai132_del_q", "Delete the AI tools? Musik latar will use the old method again.", "Hapus alat AI? Musik latar kembali memakai cara lama.",
                "Supprimer les outils IA ? L'ancienne méthode sera utilisée.", "Törlöd az MI-eszközöket? A régi módszer lesz használva.", "AI ツールを削除しますか？従来の方法に戻ります。",
                "要刪除 AI 工具嗎？背景音樂將改回舊方法。");
        Nv105T.p("ai132_del", "Delete", "Hapus", "Supprimer", "Törlés", "削除", "刪除");
        Nv105T.p("ai132_deleted", "AI tools deleted", "Alat AI dihapus", "Outils IA supprimés", "MI-eszközök törölve", "AI ツールを削除しました", "已刪除 AI 工具");
        Nv105T.p("ai132_na", "AI tools need a 64-bit phone (arm64)", "Alat AI butuh HP 64-bit (arm64)", "Les outils IA nécessitent un téléphone 64 bits",
                "Az MI-eszközökhöz 64 bites telefon kell", "AI ツールには 64 ビット端末が必要です", "AI 工具需要 64 位元手機");
        Nv105T.p("ai132_chip", "Download AI tools (±%1$d MB)", "Unduh alat AI (±%1$d MB)", "Télécharger les outils IA (±%1$d Mo)",
                "MI-eszközök letöltése (±%1$d MB)", "AI ツールを取得（約 %1$d MB）", "下載 AI 工具（約 %1$d MB）");
    }

    static void init() {}
    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }

    static File dir(Context c) { File d = new File(c.getFilesDir(), TAGV); d.mkdirs(); return d; }

    static boolean supported() {
        try { for (String a : Build.SUPPORTED_64_BIT_ABIS) if ("arm64-v8a".equals(a)) return true; } catch (Throwable ignored) {}
        return false;
    }

    /** 1.01 vc38: MB still needed for the default model (engine + model), from the manifest. */
    static int sizeMb() {
        try { Context c = Nv120.ctx(); if (c != null) return Nv138Ai.defaultNeedMb(c); } catch (Throwable ignored) {}
        long s = 0; for (Object[] r : FILES) s += (Long) r[2]; return (int) Math.round(s / 1048576.0);
    }

    static int installedMb(Context c) { long s = 0; File[] l = dir(c).listFiles(); if (l != null) for (File x : l) s += x.length(); return (int) Math.round(s / 1048576.0); }

    /** 1.01 vc38: true when any AI model from the registry (Nv138Ai) is usable (was: pack-1 complete). */
    static boolean ready(Context c) { try { return Nv138Ai.anyReady(c); } catch (Throwable t) { return ready1(c); } }

    /** The old vc32 check: pack-1 complete (used for old intents without a plan). */
    static boolean ready1(Context c) {
        if (c == null || !supported()) return false;
        File d = new File(c.getFilesDir(), TAGV);
        if (!new File(d, "ok").exists()) return false;
        for (Object[] r : FILES) if (!new File(d, (String) r[1]).exists()) return false;
        return true;
    }

    static void delete(Context c) {
        File d = new File(c.getFilesDir(), TAGV);
        File[] l = d.listFiles();
        if (l != null) for (File x : l) { x.setWritable(true); x.delete(); }
        d.delete();
    }

    public interface Cb { void done(boolean ok); }

    // 262: no one-button download here any more — models download only on the
    // Penyimpanan > Alat AI page (Nv262AiTools), never duplicated elsewhere.

    static void fetch(String url, File part, long size, long done0, long total) throws Exception {
        long have = part.exists() ? part.length() : 0;
        if (have > size) { part.delete(); have = 0; }
        if (have == size) return;
        HttpURLConnection h = null;
        for (int hop = 0; hop < 6; hop++) {   // follow GitHub's redirect to its asset host (https only)
            h = (HttpURLConnection) new URL(url).openConnection();
            h.setInstanceFollowRedirects(false);
            h.setConnectTimeout(20000); h.setReadTimeout(30000);
            h.setRequestProperty("User-Agent", "NovarioN");
            if (have > 0) h.setRequestProperty("Range", "bytes=" + have + "-");
            int code = h.getResponseCode();
            if (code >= 300 && code < 400) {
                String loc = h.getHeaderField("Location"); h.disconnect();
                if (loc == null || !loc.startsWith("https://")) throw new Exception("bad redirect");
                url = loc; continue;
            }
            if (code == 200) { have = 0; break; }          // no resume support: start over
            if (code == 206) break;
            if (code == 416) { h.disconnect(); part.delete(); throw new Exception("range"); }
            h.disconnect(); throw new Exception("http " + code);
        }
        InputStream is = h.getInputStream();
        OutputStream os = new FileOutputStream(part, have > 0);
        try {
            byte[] b = new byte[1 << 16]; int n; long got = have;
            while ((n = is.read(b)) > 0) {
                os.write(b, 0, n); got += n;
                if (got > size) throw new Exception("too big");
                pct = (int) ((done0 + got) * 100 / Math.max(1, total));
            }
        } finally { try { os.close(); } catch (Throwable ignored) {} try { is.close(); } catch (Throwable ignored) {} h.disconnect(); }
    }

    static String sha(File f) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            FileInputStream is = new FileInputStream(f);
            try { byte[] b = new byte[1 << 16]; int n; while ((n = is.read(b)) > 0) md.update(b, 0, n); } finally { is.close(); }
            StringBuilder sb = new StringBuilder();
            for (byte x : md.digest()) sb.append(String.format("%02x", x & 0xff));
            return sb.toString();
        } catch (Throwable t) { return ""; }
    }

    static void gunzip(File in, File out) throws Exception {
        InputStream is = new GZIPInputStream(new FileInputStream(in), 1 << 16);
        OutputStream os = new FileOutputStream(out);
        try { byte[] b = new byte[1 << 16]; int n; while ((n = is.read(b)) > 0) os.write(b, 0, n); } finally { os.close(); is.close(); }
    }

    // =================================================================== UI
    static SharedPreferences sp(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    /** First time any Buat Proyek project is opened: ask once (Unduh / Nanti). */
    static void offerOnce(final Activity a) {
        try {
            if (a == null || !supported() || ready(a) || busy) return;
            if (sp(a).getBoolean(K_ASKED, false)) return;
            sp(a).edit().putBoolean(K_ASKED, true).apply();
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() { ask(a, null); } }, 600);
        } catch (Throwable e) { Log.w(TAG, "offer", e); }
    }

    /** The Buka Alat AI / Nanti sheet (262: downloading itself only happens on the Alat AI page). */
    static void ask(final Activity a, final Cb cb) {
        if (a == null || a.isFinishing()) return;
        if (!supported()) { NvUtil.toast(t("ai132_na")); return; }
        Nv120.Th th = Nv120.th(a);
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(Nv120.dp(a, 22), Nv120.dp(a, 22), Nv120.dp(a, 22), Nv120.dp(a, 16));
        c.addView(Nv120.tv(a, f("ai132_q", sizeMb()), 17f, th.fg, true));
        TextView s = Nv120.tv(a, t("ai132_q_s"), 13.5f, th.fg2, false);
        s.setPadding(0, Nv120.dp(a, 8), 0, 0);
        c.addView(s);
        LinearLayout btns = new LinearLayout(a);
        btns.setGravity(Gravity.END);
        final Dialog[] d = new Dialog[1];
        TextView no = Nv120Pl.pill(a, th, t("ai132_later"), false), go = Nv120Pl.pill(a, th, Nv105T.t("ai262_open_btn"), true);
        btns.addView(no);
        LinearLayout.LayoutParams yl = new LinearLayout.LayoutParams(-2, -2); yl.leftMargin = Nv120.dp(a, 10);
        btns.addView(go, yl);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = Nv120.dp(a, 18);
        c.addView(btns, bl);
        d[0] = Nv120Pl.sheet(a, th, c);
        no.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); } });
        go.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Nv120Pl.dismiss(d[0]);
            Nv262AiTools.open(a, cb == null ? null : new Runnable() {
                public void run() { cb.done(ready(a)); }
            });
        } });
        d[0].show();
    }

    /** Settings row text (262: ALL downloadable AI models, not just the instrumental pack). */
    static String rowSub(Context c) { return Nv262AiTools.summary(c); }

    /** Settings row tap (262): the one Alat AI page managing every downloadable AI model. */
    static void rowTap(final Activity a, final Runnable refresh) {
        if (a == null) return;
        // 264: non-arm64 devices still manage the Amura engine download here
        if (!supported() && !Nv264Amura.supported()) { NvUtil.toast(t("ai132_na")); return; }
        Nv262AiTools.open(a, refresh);
    }
}
