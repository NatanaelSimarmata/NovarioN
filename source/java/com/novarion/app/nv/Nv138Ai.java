package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * NovarioN 1.01 vc38 task 7: manifest-driven AI model registry + the Instrumental model picker.
 *
 * Manifest = "nvai-manifest.json" in the GitHub PRE-RELEASE nvai-pack-2 (fallback: the built-in copy below = pack-1 SCNet only,
 * so vc38 works before / without pack-2). New models are added by editing the manifest in the release — no app update.
 * Files live in app-private storage: files/nvai-pack-2 (new downloads) and files/nvai-pack-1 (old vc32–vc37 installs, still used
 * as they are: an installed pack-1 SCNet shows as "Terunduh" and runs with the pack-1 engine). Every file is SHA-256 checked.
 * Choice (pref "sel"): one model id, or ENS = "Gabungkan (hasil terbaik)" (all downloaded models, combined by Nv138Mix).
 */
public final class Nv138Ai {
    static final String TAG = "Nv138Ai", TAG2 = "nvai-pack-2", ENS = "ens";
    static final String MURL = "https://github.com/NatanaelSimarmata/NovarioN/releases/download/" + TAG2 + "/nvai-manifest.json";
    static final String PREF = "nv138_ai", K_SEL = "sel", K_ENS_OK = "ens_ok";
    static final String P1 = "https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-1/";

    /**
     * 1.23 vc23 C9: built-in manifest = the published nvai-pack-2 manifest (same ids / urls / sizes / sha256, copied 2026-12-12 from
     * MURL, compact JSON), so every model (SCNet, SCNet-large, Mel-Band RoFormer) and "Gabungkan" show even offline / right after a
     * reinstall. The live manifest still replaces it when it is fetched (new models without an app update).
     * (Was: pack-1 SCNet only -> after a reinstall the picker showed only SCNet until the fetch succeeded.)
     */
    static final String BUILTIN = ""
            + "{\"v\":1,\"pack\":\"nvai-pack-2\",\"ensemble\":{\"mode\":\"min_fft\"},\"runtime\":[{\"name\":\"libonnxruntime.so.gz\",\"local\":\"libonnxruntime.so\",\"size\":13720337,\"sha25"
            + "6\":\"391fca40aa93b6c9fffe339b37e022795be26d62d5664accdc5ca003a2f88f96\",\"gz\":true,\"urls\":[\"https://github.com/NatanaelSimarmata/NovarioN/releases/downlo"
            + "ad/nvai-pack-2/libonnxruntime.so.gz\",\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-1/libonnxruntime.so.gz\"]},{\"name\":\"lib"
            + "onnxruntime4j_jni.so.gz\",\"local\":\"libonnxruntime4j_jni.so\",\"size\":35292,\"sha256\":\"2d0a53e2525648af260741b43cf6f3a1b7ab17db14e55d202e4f8406d55aa200\",\"g"
            + "z\":true,\"urls\":[\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-2/libonnxruntime4j_jni.so.gz\",\"https://github.com/NatanaelS"
            + "imarmata/NovarioN/releases/download/nvai-pack-1/libonnxruntime4j_jni.so.gz\"]},{\"name\":\"LICENSE-onnxruntime.txt\",\"local\":\"LICENSE-onnxruntime.txt\",\"siz"
            + "e\":1073,\"sha256\":\"2f07c72751aed99790b8a4869cf2311df85a860b22ded05fa22803587a48922c\",\"urls\":[\"https://github.com/NatanaelSimarmata/NovarioN/releases/do"
            + "wnload/nvai-pack-2/LICENSE-onnxruntime.txt\",\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-1/LICENSE-onnxruntime.txt\"]},{\""
            + "name\":\"ThirdPartyNotices-onnxruntime.txt\",\"local\":\"ThirdPartyNotices-onnxruntime.txt\",\"size\":341120,\"sha256\":\"bf8073fd6a112ac2a656bb60799652127e881689"
            + "e51d37ad20df446cd5188b2d\",\"urls\":[\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-2/ThirdPartyNotices-onnxruntime.txt\",\"htt"
            + "ps://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-1/ThirdPartyNotices-onnxruntime.txt\"]}],\"engines\":{\"v2\":{\"name\":\"nvai-engine-2."
            + "jar\",\"local\":\"nvai-engine-2.jar\",\"size\":72033,\"sha256\":\"570efce6481e40a6baf25461379f74df861719df990dccdad0187b32ea05762e\",\"urls\":[\"https://github.com/"
            + "NatanaelSimarmata/NovarioN/releases/download/nvai-pack-2/nvai-engine-2.jar\"]}},\"models\":[{\"id\":\"scnet\",\"name\":\"SCNet\",\"licence\":\"MIT\",\"engine\":\"v2\",\"d"
            + "efault\":true,\"speed\":1,\"desc\":{\"en\":\"Fast. Small model, quickest result (the model of 1.22).\",\"id\":\"Cepat. Model kecil, hasil paling cepat (model dari"
            + " 1.22).\"},\"files\":[{\"name\":\"nvai-scnet.int8.onnx\",\"local\":\"nvai-scnet.int8.onnx\",\"size\":12900277,\"sha256\":\"98228931494151762a1c4ab1ec7899a894b1f81fd4a"
            + "509921a9d2f9bacc50845\",\"urls\":[\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-2/nvai-scnet.int8.onnx\",\"https://github.com/"
            + "NatanaelSimarmata/NovarioN/releases/download/nvai-pack-1/nvai-scnet.int8.onnx\"]},{\"name\":\"LICENSE-scnet.txt\",\"local\":\"LICENSE-scnet.txt\",\"size\":1067,\""
            + "sha256\":\"0bdf1b69335198118ab16cfc50d337b496b8c6d90e83beeaba4643781ab62513\",\"urls\":[\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nv"
            + "ai-pack-2/LICENSE-scnet.txt\",\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-1/LICENSE-scnet.txt\"]}],\"params\":{\"io\":\"spec\","
            + "\"seg\":485100,\"step\":0.5,\"n_fft\":4096,\"hop\":1024,\"win\":\"none\",\"normalized\":1,\"frames\":476,\"stems\":4,\"target\":3,\"kind\":\"vocals\",\"in_layout\":\"B(CR)FT\",\"o"
            + "ut_layout\":\"B(SCR)FT\",\"norm\":\"std\",\"out\":\"spec\",\"beta\":2}},{\"id\":\"scnet-large\",\"name\":\"SCNet-large\",\"licence\":\"MIT\",\"engine\":\"v2\",\"speed\":5.7,\"desc\":{"
            + "\"en\":\"Balanced. Cleaner than SCNet, about 6x slower.\",\"id\":\"Seimbang. Lebih bersih dari SCNet, sekitar 6x lebih lama.\"},\"files\":[{\"name\":\"nvai-scnet-l"
            + "arge.int8.onnx\",\"local\":\"nvai-scnet-large.int8.onnx\",\"size\":45082486,\"sha256\":\"b2dc586a1e0e6c0afe4915e9057ea29111397b7bbf589edc3d85de91de79cd72\",\"urls"
            + "\":[\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-2/nvai-scnet-large.int8.onnx\"]},{\"name\":\"LICENSE-scnet.txt\",\"local\":\"LIC"
            + "ENSE-scnet.txt\",\"size\":1067,\"sha256\":\"0bdf1b69335198118ab16cfc50d337b496b8c6d90e83beeaba4643781ab62513\",\"urls\":[\"https://github.com/NatanaelSimarmata/"
            + "NovarioN/releases/download/nvai-pack-2/LICENSE-scnet.txt\",\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-1/LICENSE-scnet.t"
            + "xt\"]}],\"params\":{\"io\":\"spec\",\"seg\":485100,\"step\":0.5,\"n_fft\":4096,\"hop\":1024,\"win\":\"none\",\"normalized\":1,\"frames\":476,\"stems\":4,\"target\":3,\"kind\":\"voc"
            + "als\",\"in_layout\":\"B(CR)FT\",\"out_layout\":\"B(SCR)FT\",\"norm\":\"std\",\"out\":\"spec\",\"beta\":2}},{\"id\":\"mel-roformer\",\"name\":\"Mel-Band RoFormer\",\"licence\":\"MIT"
            + "\",\"engine\":\"v2\",\"speed\":4.2,\"desc\":{\"en\":\"Best (slow). Least vocal residue, about 4x slower than SCNet.\",\"id\":\"Terbaik (lambat). Sisa vokal paling sed"
            + "ikit, sekitar 4x lebih lama dari SCNet.\"},\"files\":[{\"name\":\"nvai-mel-roformer.int8.onnx\",\"local\":\"nvai-mel-roformer.int8.onnx\",\"size\":885874,\"sha256\":"
            + "\"90382b52031189b832484ab6232e61e9443f26636a3a95dbdce2248ddfd0c0eb\",\"urls\":[\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-"
            + "2/nvai-mel-roformer.int8.onnx\"]},{\"name\":\"nvai-mel-roformer.int8.data-01\",\"local\":\"nvai-mel-roformer.int8.data-01\",\"size\":39997440,\"sha256\":\"b307e53a8"
            + "ebc4f73825570ef7811317a98a798882e0c63f9dc7ac0c557f72301\",\"urls\":[\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-2/nvai-mel"
            + "-roformer.int8.data-01\"]},{\"name\":\"nvai-mel-roformer.int8.data-02\",\"local\":\"nvai-mel-roformer.int8.data-02\",\"size\":39997440,\"sha256\":\"18e75bd7edb67199"
            + "5a6ae4d5cfb67fbe8e5da3d0b8642c7c9c1b0bfd1127f073\",\"urls\":[\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-2/nvai-mel-roform"
            + "er.int8.data-02\"]},{\"name\":\"nvai-mel-roformer.int8.data-03\",\"local\":\"nvai-mel-roformer.int8.data-03\",\"size\":39997824,\"sha256\":\"7d14a256f38136fa519c737"
            + "39247f9d9647d4c7560cc7851540c68a6cfb0dba0\",\"urls\":[\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-2/nvai-mel-roformer.int8"
            + ".data-03\"]},{\"name\":\"nvai-mel-roformer.int8.data-04\",\"local\":\"nvai-mel-roformer.int8.data-04\",\"size\":39997696,\"sha256\":\"85ae7aad04975fb147310e9383a59c"
            + "bbe9b14588bd68d062f7ae1c50560e32cc\",\"urls\":[\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-2/nvai-mel-roformer.int8.data-0"
            + "4\"]},{\"name\":\"nvai-mel-roformer.int8.data-05\",\"local\":\"nvai-mel-roformer.int8.data-05\",\"size\":39999488,\"sha256\":\"8a5ab54c69b82b6a7d07d3704e049a6aa6dc8"
            + "3ff46f7f6fa1faef4fc3926f51e\",\"urls\":[\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-2/nvai-mel-roformer.int8.data-05\"]},{\""
            + "name\":\"nvai-mel-roformer.int8.data-06\",\"local\":\"nvai-mel-roformer.int8.data-06\",\"size\":32763904,\"sha256\":\"c37591b68b40432e8c6a6e6b42e47f093f1ec0c0fadd"
            + "7634ebd9ca38bb7274e7\",\"urls\":[\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-2/nvai-mel-roformer.int8.data-06\"]},{\"name\":\""
            + "LICENSE-mel-roformer.txt\",\"local\":\"LICENSE-mel-roformer.txt\",\"size\":1068,\"sha256\":\"cf8a86f9160cb60c80306403757806d09127d0cfa67cfec5f99fbcc4f7e3ec85\",\""
            + "urls\":[\"https://github.com/NatanaelSimarmata/NovarioN/releases/download/nvai-pack-2/LICENSE-mel-roformer.txt\"]}],\"params\":{\"io\":\"spec\",\"seg\":352800,\"s"
            + "tep\":0.5,\"n_fft\":2048,\"hop\":441,\"win\":\"hann\",\"normalized\":0,\"frames\":801,\"stems\":1,\"target\":0,\"kind\":\"vocals\",\"in_layout\":\"B(CR)FT\",\"out_layout\":\"B(SC"
            + "R)FT\",\"norm\":\"none\",\"out\":\"spec\",\"fade\":\"linear\",\"beta\":0}}]}";

    /** Old pack-1 engine (vc32–vc37 installs in files/nvai-pack-1). Used only for the pack-1 SCNet file when engine v2 is not installed. */
    static final String LEGACY_ENG = "v1", LEGACY_MODEL_SHA = "98228931494151762a1c4ab1ec7899a894b1f81fd4a509921a9d2f9bacc50845";
    static FileE legacyEngine() {
        FileE f = new FileE();
        f.name = f.local = "nvai-engine.jar"; f.size = 66037L;
        f.sha = "61a53163ffd3eb8183830c092a296bbfe680d8e74ce4166187d7dd79bf2d5ae9";
        f.urls = new String[]{P1 + "nvai-engine.jar"};
        return f;
    }

    // ----------------------------------------------------------------------------------------------- model
    static final class FileE { String name, local, sha; long size; boolean gz; String[] urls; }
    static final class Model {
        String id, name, lic, engine, descEn, descId; boolean def; float speed = 1f;
        List<FileE> files = new ArrayList<FileE>();
        JSONObject params;
        long size() { long s = 0; for (FileE f : files) s += f.size; return s; }
        FileE onnx() { for (FileE f : files) if (f.local.endsWith(".onnx")) return f; return files.isEmpty() ? null : files.get(0); }
    }
    static final class Man {
        String pack = ""; String ensMode = "avg";
        List<FileE> rt = new ArrayList<FileE>();
        Map<String, FileE> engines = new HashMap<String, FileE>();
        List<Model> models = new ArrayList<Model>();
    }

    static volatile Man man;
    static volatile boolean fetching;
    /** 1.23 C9: earliest time of the next manifest fetch (10 min after success, 30 s after a failure). */
    static volatile long nextFetchAt;
    /** 1.23 C9: everyone who asked while a fetch was running gets told when the manifest changed (was: only the first caller). */
    static final java.util.concurrent.CopyOnWriteArrayList<Runnable> WAITERS = new java.util.concurrent.CopyOnWriteArrayList<Runnable>();

    static {
        Nv105T.p("ai138_title", "Instrumental AI model", "Model AI instrumental", "Modèle IA instrumental", "Instrumentális MI-modell", "インスト用 AI モデル", "伴奏 AI 模型");
        Nv105T.p("ai138_sub", "Used for Musik latar when no official instrumental is found. Without a model the old method is used.",
                "Dipakai untuk Musik latar jika instrumental resmi tidak ditemukan. Tanpa model, cara lama yang dipakai.",
                "Utilisé pour la musique de fond sans instrumental officiel. Sans modèle, l'ancienne méthode est utilisée.",
                "A háttérzenéhez kell, ha nincs hivatalos instrumentális. Modell nélkül a régi módszer fut.",
                "公式インストがないときの背景音楽に使います。モデルなしでは従来の方法です。", "找不到官方伴奏時用於背景音樂。沒有模型則使用舊方法。");
        Nv105T.p("ai138_dl", "Download", "Unduh", "Télécharger", "Letöltés", "ダウンロード", "下載");
        Nv105T.p("ai138_have", "Downloaded \u2713", "Terunduh \u2713", "Téléchargé \u2713", "Letöltve \u2713", "ダウンロード済み \u2713", "已下載 \u2713");
        Nv105T.p("ai138_del", "Delete", "Hapus", "Supprimer", "Törlés", "削除", "刪除");
        Nv105T.p("ai138_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("ai138_use", "Use", "Pakai", "Utiliser", "Használat", "使用", "使用");
        Nv105T.p("ai138_used", "In use", "Dipakai", "Utilisé", "Használatban", "使用中", "使用中");
        Nv105T.p("ai138_p", "Downloading… %1$d%%", "Mengunduh… %1$d%%", "Téléchargement… %1$d %%", "Letöltés… %1$d%%", "ダウンロード中… %1$d%%", "下載中… %1$d%%");
        Nv105T.p("ai138_wait", "Waiting…", "Menunggu…", "En attente…", "Várakozás…", "待機中…", "等待中…");
        Nv105T.p("ai138_ens", "Combine (best result)", "Gabungkan (hasil terbaik)", "Combiner (meilleur résultat)", "Kombinálás (legjobb eredmény)", "組み合わせ（最良の結果）", "合併（最佳結果）");
        Nv105T.p("ai138_ens_s", "Runs all %1$d downloaded models and combines them. Cleanest, but takes about %1$d× as long.",
                "Menjalankan semua %1$d model terunduh lalu menggabungkannya. Paling bersih, tapi butuh waktu ±%1$d× lebih lama.",
                "Lance les %1$d modèles téléchargés et les combine. Plus propre, mais environ %1$d× plus long.",
                "Mind a(z) %1$d letöltött modellt futtatja és kombinálja. Legtisztább, de kb. %1$d× tovább tart.",
                "ダウンロード済みの %1$d モデルをすべて実行して合成します。最もきれいですが約 %1$d 倍の時間がかかります。",
                "執行全部 %1$d 個已下載模型並合併。最乾淨，但約需 %1$d 倍時間。");
        Nv105T.p("ai138_ens_need", "Download at least 2 models to combine them.", "Unduh minimal 2 model untuk bisa digabungkan.",
                "Téléchargez au moins 2 modèles pour les combiner.", "Legalább 2 modell kell a kombináláshoz.", "組み合わせるには 2 つ以上のモデルが必要です。", "至少下載 2 個模型才能合併。");
        Nv105T.p("ai138_ens_q", "Combining takes a long time (about %1$d× one model; a 4-minute song can take many minutes on a phone). Keep NovarioN open while it runs. You can cancel any time. Use it?",
                "Gabungkan butuh waktu lama (±%1$d× satu model; lagu 4 menit bisa makan banyak menit di HP). Biarkan NovarioN tetap terbuka selama proses. Bisa dibatalkan kapan saja. Pakai?",
                "La combinaison est longue (environ %1$d× un modèle). Gardez NovarioN ouvert. Annulable à tout moment. Utiliser ?",
                "A kombinálás sokáig tart (kb. %1$d× egy modell). Hagyd nyitva a NovarioN-t. Bármikor megszakítható. Használod?",
                "組み合わせは時間がかかります（1 モデルの約 %1$d 倍）。実行中は NovarioN を開いたままにしてください。いつでもキャンセルできます。使いますか？",
                "合併需要很長時間（約單一模型的 %1$d 倍）。執行期間請保持 NovarioN 開啟。可隨時取消。要使用嗎？");
        Nv105T.p("ai138_del_q", "Delete %1$s (%2$d MB)?", "Hapus %1$s (%2$d MB)?", "Supprimer %1$s (%2$d Mo) ?", "Törlöd: %1$s (%2$d MB)?", "%1$s（%2$d MB）を削除しますか？", "要刪除 %1$s（%2$d MB）嗎？");
        Nv105T.p("ai138_none", "No model downloaded · old method", "Belum ada model · cara lama", "Aucun modèle · ancienne méthode", "Nincs modell · régi módszer", "モデルなし・従来の方法", "尚無模型 · 舊方法");
        Nv105T.p("ai138_sum", "%1$s · %2$d model(s), %3$d MB", "%1$s · %2$d model, %3$d MB", "%1$s · %2$d modèle(s), %3$d Mo", "%1$s · %2$d modell, %3$d MB", "%1$s・%2$d モデル、%3$d MB", "%1$s · %2$d 個模型，%3$d MB");
        Nv105T.p("ai138_lic", "Licence %1$s · %2$d MB", "Lisensi %1$s · %2$d MB", "Licence %1$s · %2$d Mo", "Licenc %1$s · %2$d MB", "ライセンス %1$s・%2$d MB", "授權 %1$s · %2$d MB");
        Nv105T.p("ai138_rt", "+ AI engine %1$d MB (once, shared by all models)", "+ mesin AI %1$d MB (sekali, dipakai semua model)",
                "+ moteur IA %1$d Mo (une fois, partagé)", "+ MI-motor %1$d MB (egyszer, közös)", "+ AI エンジン %1$d MB（初回のみ・共通）", "+ AI 引擎 %1$d MB（一次，所有模型共用）");
        Nv105T.p("ai138_fail", "Download failed — check the connection and try again", "Unduh gagal — cek koneksi lalu coba lagi",
                "Échec du téléchargement — réessayez", "A letöltés sikertelen — próbáld újra", "ダウンロードに失敗しました — 再試行してください", "下載失敗 — 請重試");
        Nv105T.p("ai138_ok", "%1$s ready", "%1$s siap", "%1$s prêt", "%1$s kész", "%1$s の準備完了", "%1$s 已就緒");
        Nv105T.p("ai138_deleted", "%1$s deleted", "%1$s dihapus", "%1$s supprimé", "%1$s törölve", "%1$s を削除しました", "已刪除 %1$s");
        Nv105T.p("ai138_busy", "Wait until the AI process finishes", "Tunggu sampai proses AI selesai", "Attendez la fin du traitement IA", "Várd meg az MI-feldolgozás végét", "AI 処理の完了をお待ちください", "請等待 AI 處理完成");
        Nv105T.p("ai138_prog1", "AI removing vocals… %1$d%%", "AI menghapus vokal… %1$d%%", "L'IA retire la voix… %1$d %%", "MI énekeltávolítás… %1$d%%", "AI がボーカル除去中… %1$d%%", "AI 移除人聲中… %1$d%%");
        Nv105T.p("ai138_progE", "Combining %2$d models… %1$d%%", "Menggabungkan %2$d model… %1$d%%", "Combinaison de %2$d modèles… %1$d %%", "%2$d modell kombinálása… %1$d%%", "%2$d モデルを合成中… %1$d%%", "合併 %2$d 個模型中… %1$d%%");
        Nv105T.p("ai138_old", "Without a model: old method (centre removal)", "Tanpa model: cara lama (hapus tengah)", "Sans modèle : ancienne méthode", "Modell nélkül: régi módszer", "モデルなし：従来の方法", "無模型：舊方法");
        // 262: exact sizes on the one Alat AI page (Penyimpanan > Alat AI)
        Nv105T.p("ai138_exact", "Licence %1$s · model %2$s", "Lisensi %1$s · model %2$s", "Licence %1$s · modèle %2$s", "Licenc %1$s · modell %2$s", "ライセンス %1$s・モデル %2$s", "授權 %1$s · 模型 %2$s");
        Nv105T.p("ai138_used", "Using %1$s", "Terpakai %1$s", "%1$s utilisés", "%1$s használatban", "使用 %1$s", "使用 %1$s");
    }

    static void init() {}
    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }
    static SharedPreferences sp(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }
    static int mb(long b) { return (int) Math.max(b > 0 ? 1 : 0, Math.round(b / 1048576.0)); }

    static File dir2(Context c) { File d = new File(c.getFilesDir(), TAG2); d.mkdirs(); return d; }
    static File dir1(Context c) { return new File(c.getFilesDir(), Nv132Pack.TAGV); }

    // ----------------------------------------------------------------------------------------------- manifest
    static Man parse(String js) throws Exception {
        JSONObject o = new JSONObject(js);
        if (o.optInt("v", 0) < 1) throw new Exception("manifest v");
        Man m = new Man();
        m.pack = o.optString("pack", "");
        JSONObject en = o.optJSONObject("ensemble");
        if (en != null) m.ensMode = en.optString("mode", "avg");
        JSONArray rt = o.optJSONArray("runtime");
        if (rt != null) for (int i = 0; i < rt.length(); i++) m.rt.add(file(rt.getJSONObject(i)));
        JSONObject eg = o.optJSONObject("engines");
        if (eg != null) for (Iterator<String> it = eg.keys(); it.hasNext(); ) { String k = it.next(); m.engines.put(k, file(eg.getJSONObject(k))); }
        JSONArray ms = o.getJSONArray("models");
        for (int i = 0; i < ms.length(); i++) {
            JSONObject x = ms.getJSONObject(i);
            Model md = new Model();
            md.id = x.getString("id");
            if (ENS.equals(md.id) || !md.id.matches("[a-z0-9_\\-]{1,40}")) continue;
            md.name = x.optString("name", md.id);
            md.lic = x.optString("licence", "?");
            md.engine = x.optString("engine", "v2");
            md.def = x.optBoolean("default", false);
            md.speed = (float) x.optDouble("speed", 1.0);
            JSONObject d = x.optJSONObject("desc");
            if (d != null) { md.descEn = d.optString("en", null); md.descId = d.optString("id", md.descEn); }
            JSONArray fs = x.getJSONArray("files");
            for (int k = 0; k < fs.length(); k++) md.files.add(file(fs.getJSONObject(k)));
            md.params = x.optJSONObject("params");
            if (md.params == null) md.params = new JSONObject();
            if (md.onnx() == null || !m.engines.containsKey(md.engine)) continue;   // unknown engine: needs a newer app
            m.models.add(md);
        }
        if (m.models.isEmpty()) throw new Exception("no models");
        return m;
    }

    static FileE file(JSONObject x) throws Exception {
        FileE f = new FileE();
        f.name = x.getString("name");
        f.local = x.optString("local", f.name);
        if (!f.local.matches("[A-Za-z0-9._\\-]{1,80}") || f.local.startsWith(".")) throw new Exception("bad name " + f.local);
        f.size = x.getLong("size");
        f.sha = x.getString("sha256").toLowerCase();
        f.gz = x.optBoolean("gz", false);
        JSONArray u = x.getJSONArray("urls");
        ArrayList<String> ok = new ArrayList<String>();
        for (int i = 0; i < u.length(); i++) { String s = u.getString(i); if (hostOk(s)) ok.add(s); }
        if (ok.isEmpty()) throw new Exception("no url " + f.name);
        f.urls = ok.toArray(new String[0]);
        return f;
    }

    /** Only https from the release host / its asset CDN / Hugging Face. */
    static boolean hostOk(String u) {
        try {
            URL x = new URL(u);
            if (!"https".equals(x.getProtocol())) return false;
            String h = x.getHost().toLowerCase();
            return h.equals("github.com") || h.endsWith(".githubusercontent.com") || h.equals("huggingface.co") || h.endsWith(".hf.co");
        } catch (Throwable t) { return false; }
    }

    /** Current manifest: cached pack-2 copy, else built-in. Never null. */
    static Man man(Context c) {
        Man m = man;
        if (m != null) return m;
        try {
            File f = new File(dir2(c), "manifest.json");
            if (f.exists()) m = parse(readAll(f));
        } catch (Throwable e) { Log.w(TAG, "cached manifest", e); }
        if (m == null) try { m = parse(BUILTIN); } catch (Throwable e) { Log.e(TAG, "builtin", e); m = new Man(); }
        man = m;
        return m;
    }

    /**
     * Fetch the pack-2 manifest in the background (at most every 10 min after a success, retry 30 s after a failure — 1.23 C9).
     * onDone runs on the main thread if the manifest changed; onFail (may be null) on the main thread when the fetch failed.
     */
    static void refresh(final Context c, final Runnable onDone) { refresh(c, onDone, null); }

    static void refresh(final Context c, final Runnable onDone, final Runnable onFail) {
        if (c == null) return;
        synchronized (WAITERS) {
            if (fetching) { if (onDone != null && !WAITERS.contains(onDone)) WAITERS.add(onDone); return; }
            if (!Nv152FixPure.mayFetch(System.currentTimeMillis(), nextFetchAt, false)) return;
            fetching = true;
            if (onDone != null) WAITERS.add(onDone);
        }
        final Context ac = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        new Thread(new Runnable() { public void run() {
            boolean changed = false, ok = false;
            try {
                File part = new File(dir2(ac), "manifest.json.part");
                part.delete();
                fetch(MURL, part, 256 * 1024, null, null, true);
                String js = readAll(part);
                Man m = parse(js);
                File f = new File(dir2(ac), "manifest.json");
                String old = f.exists() ? readAll(f) : null;
                if (!js.equals(old)) { f.delete(); if (!part.renameTo(f)) throw new Exception("rename"); changed = true; }
                else part.delete();
                man = m;   // also when unchanged: replaces a built-in copy parsed before the cache existed
                ok = true;
            } catch (Throwable e) { Log.i(TAG, "manifest not available, retry in 30 s: " + e); }
            nextFetchAt = Nv152FixPure.nextAt(System.currentTimeMillis(), ok);
            final java.util.ArrayList<Runnable> w;
            synchronized (WAITERS) { w = new java.util.ArrayList<Runnable>(WAITERS); WAITERS.clear(); fetching = false; }
            if (changed) for (Runnable r : w) NvUtil.MAIN.post(r);
            if (!ok && onFail != null) NvUtil.MAIN.post(onFail);
        }}, "nv138-man").start();
    }

    // ----------------------------------------------------------------------------------------------- local state
    /** Installed copy of f (pack-2 dir first, then the old pack-1 dir), or null. */
    static File locate(Context c, FileE f) {
        File[] dirs = {new File(c.getFilesDir(), TAG2), dir1(c)};
        for (File d : dirs) {
            File x = new File(d, f.local);
            if (!x.exists() || x.length() == 0) continue;
            if (f.gz) {
                if (new File(d, f.local + ".v-" + f.sha.substring(0, 12)).exists()) return x;
                if (new File(d, f.local + ".v").exists() && legacySha(f.sha)) return x;   // pack-1 marker: only for the identical pack-1 file
                continue;
            }
            if (x.length() != f.size) continue;
            if (verified(c, x, f.sha)) return x;
        }
        return null;
    }

    /** sha256 of an installed file, checked once and remembered (by path + size + mtime). */
    static boolean verified(Context c, File x, String sha) {
        String k = "v:" + x.getPath() + ":" + x.length() + ":" + x.lastModified();
        SharedPreferences p = sp(c);
        if (sha.equals(p.getString(k, null))) return true;
        if (!sha.equals(Nv132Pack.sha(x))) return false;
        p.edit().putString(k, sha).apply();
        return true;
    }

    static boolean legacySha(String sha) { for (Object[] r : Nv132Pack.FILES) if (sha.equals(r[3])) return true; return false; }

    /** 1.23 C9: only files needed to run (native libs) — licence/notice texts never block a model (pack-1 had no ThirdPartyNotices). */
    static boolean rtReady(Context c, Man m) { for (FileE f : m.rt) if (Nv152FixPure.rtRequired(f.local) && locate(c, f) == null) return false; return true; }

    /** 1.23 C9: engine id the model runs with (declared, or "v1" for an old pack-1 SCNet install without engine v2). */
    static String effEngine(Context c, Man m, Model md) {
        FileE e = m.engines.get(md.engine);
        boolean declOk = e != null && locate(c, e) != null;
        if (declOk) return md.engine;
        FileE o = md.onnx();
        boolean legacy = o != null && LEGACY_MODEL_SHA.equals(o.sha) && locate(c, legacyEngine()) != null;
        return Nv152FixPure.effEngine(md.engine, false, o == null ? null : o.sha, LEGACY_MODEL_SHA, legacy);
    }

    static FileE engineFile(Man m, String eng) {
        FileE e = m.engines.get(eng);
        if (e == null && LEGACY_ENG.equals(eng)) e = legacyEngine();
        return e;
    }

    static boolean ready(Context c, Model md) {
        if (c == null || md == null || !Nv132Pack.supported()) return false;
        Man m = man(c);
        FileE e = engineFile(m, effEngine(c, m, md));
        if (e == null || locate(c, e) == null || !rtReady(c, m)) return false;
        for (FileE f : md.files) if (locate(c, f) == null) return false;
        return true;
    }

    static List<Model> readyModels(Context c) {
        List<Model> r = new ArrayList<Model>();
        for (Model md : man(c).models) if (ready(c, md)) r.add(md);
        return r;
    }

    static Model byId(Context c, String id) { for (Model md : man(c).models) if (md.id.equals(id)) return md; return null; }

    static Model defModel(Context c) {
        Man m = man(c);
        for (Model md : m.models) if (md.def) return md;
        return m.models.isEmpty() ? null : m.models.get(0);
    }

    static String sel(Context c) { return sp(c).getString(K_SEL, ""); }
    static void setSel(Context c, String id) { sp(c).edit().putString(K_SEL, id).apply(); }

    /** The models the next separation will run (empty = none usable -> old method). */
    static List<Model> plan(Context c) {
        List<Model> rd = readyModels(c);
        List<Model> r = new ArrayList<Model>();
        if (rd.isEmpty()) return r;
        String s = sel(c);
        if (ENS.equals(s)) { List<Model> e = ensModels(c); if (e.size() >= 2) return e; }
        Model md = byId(c, s);
        if (md != null && ready(c, md)) { r.add(md); return r; }
        Model d = defModel(c);
        r.add(d != null && ready(c, d) ? d : rd.get(0));
        return r;
    }

    /** Models usable together: the largest group sharing one engine (one ONNX Runtime per process). */
    static List<Model> ensModels(Context c) {
        List<Model> rd = readyModels(c), best = new ArrayList<Model>();
        Man m = man(c);
        Map<Model, String> eng = new HashMap<Model, String>();
        for (Model a : rd) eng.put(a, effEngine(c, m, a));
        for (Model a : rd) {
            List<Model> g = new ArrayList<Model>();
            for (Model b : rd) if (eng.get(b).equals(eng.get(a))) g.add(b);
            if (g.size() > best.size()) best = g;
        }
        return best;
    }

    static boolean anyReady(Context c) { return c != null && !plan(c).isEmpty(); }

    /** Cache key of the current plan, so results of another model / Gabungkan are not reused. */
    static String planKey(List<Model> pl, Man m) {
        StringBuilder sb = new StringBuilder();
        for (Model md : pl) sb.append(md.id).append(':').append(md.onnx().sha, 0, 8).append('+');
        if (pl.size() > 1) sb.append(m.ensMode);
        return sb.toString();
    }

    /** Progress text for the Musik latar card (editor). */
    public static String progressLabel(Context c, int pct) {
        int n = c == null ? 1 : plan(c).size();
        return n > 1 ? f("ai138_progE", pct, n) : f("ai138_prog1", pct);
    }

    /** One-line summary for the settings row. */
    static String summary(Context c) {
        if (!Nv132Pack.supported()) return t("ai132_na");
        if (job != null) return f("ai138_p", Math.max(0, job.pct));
        List<Model> rd = readyModels(c);
        if (rd.isEmpty()) return t("ai138_none");
        List<Model> pl = plan(c);
        String use = pl.size() > 1 ? t("ai138_ens") : pl.get(0).name;
        return f("ai138_sum", use, rd.size(), mb(installedBytes(c)));
    }

    static long installedBytes(Context c) {
        long s = 0;
        for (File d : new File[]{new File(c.getFilesDir(), TAG2), dir1(c)}) {
            File[] l = d.listFiles();
            if (l != null) for (File x : l) if (!x.getName().equals("manifest.json")) s += x.length();
        }
        return s;
    }

    /** Bytes still to download for md (missing runtime / engine counted). */
    static long need(Context c, Model md) {
        Man m = man(c);
        long s = 0;
        for (FileE f : m.rt) if (locate(c, f) == null) s += f.size;
        FileE e = engineFile(m, effEngine(c, m, md));
        if (e != null && locate(c, e) == null) s += e.size;
        for (FileE f : md.files) if (locate(c, f) == null) s += f.size;
        return s;
    }
    static long rtNeed(Context c, Model md) { return need(c, md) - mdNeed(c, md); }
    static long mdNeed(Context c, Model md) { long s = 0; for (FileE f : md.files) if (locate(c, f) == null) s += f.size; return s; }

    // ------------------------------------------------------------------ 262: one Alat AI page helpers
    /** True when the model's own .onnx file is on disk (even if the shared engine is missing). */
    static boolean modelFilePresent(Context c, Model md) {
        FileE o = md == null ? null : md.onnx();
        if (o == null) return false;
        for (File d : new File[]{new File(c.getFilesDir(), TAG2), dir1(c)}) {
            File x = new File(d, o.local);
            if (x.exists() && x.length() == o.size) return true;
        }
        return false;
    }

    /** Storage actually used by this model's installed files (exact bytes). */
    static long modelInstalledBytes(Context c, Model md) {
        long s = 0;
        java.util.HashSet<String> seen = new java.util.HashSet<String>();
        for (FileE f : md.files) {
            if (!seen.add(f.local)) continue;
            File x = locate(c, f);
            if (x != null) s += x.length();
        }
        return s;
    }

    /** Exact bytes still missing of the shared runtime + engine v2 (downloaded once for all models). */
    static long runtimeNeedBytes(Context c) {
        Man m = man(c);
        long s = 0;
        for (FileE f : m.rt) if (locate(c, f) == null) s += f.size;
        FileE e = m.engines.get("v2");
        if (e != null && locate(c, e) == null) s += e.size;
        return s;
    }

    /** Storage actually used by the shared runtime + engines on disk (exact bytes, each file once). */
    static long runtimeInstalledBytes(Context c) {
        Man m = man(c);
        long s = 0;
        java.util.HashSet<String> seen = new java.util.HashSet<String>();
        List<FileE> all = new ArrayList<FileE>(m.rt);
        all.addAll(m.engines.values());
        all.add(legacyEngine());
        for (FileE f : all) {
            if (!seen.add(f.local)) continue;
            for (File d : new File[]{new File(c.getFilesDir(), TAG2), dir1(c)}) {
                File x = new File(d, f.local);
                if (x.exists() && x.length() > 0) { s += x.length(); break; }
            }
        }
        return s;
    }

    /**
     * Delete ONLY the shared runtime/engine files. Caller (Nv262AiTools) must
     * have checked no installed model needs them; model files are never touched.
     */
    static void deleteRuntimeFiles(Context c) {
        Man m = man(c);
        List<FileE> all = new ArrayList<FileE>(m.rt);
        all.addAll(m.engines.values());
        all.add(legacyEngine());
        for (FileE f : all) for (File d : new File[]{new File(c.getFilesDir(), TAG2), dir1(c)}) {
            for (String n : new String[]{f.local, f.local + ".part",
                    f.local + ".v", f.local + ".v-" + f.sha.substring(0, 12)}) {
                File x = new File(d, n);
                if (x.exists()) { x.setWritable(true); x.delete(); }
            }
        }
        new File(dir1(c), "ok").delete();
    }

    // ----------------------------------------------------------------------------------------------- download / delete
    static final class Job { final String id; volatile int pct; final AtomicBoolean cancel = new AtomicBoolean(); Job(String id) { this.id = id; } }
    static volatile Job job;
    public interface Cb { void done(boolean ok); }

    static void download(final Context c, final Model md, final Cb cb) {
        if (md == null || job != null) return;
        // 262: one AI download at a time — Beat/BTC downloads write the same shared runtime files
        if (Nv259Beat.job != null || Nv260Btc.downloading() || Nv264Amura.downloading()) { NvUtil.toast(Nv105T.t("ai262_wait")); return; }
        if (!Nv132Pack.supported()) { NvUtil.toast(t("ai132_na")); return; }
        final Job j = new Job(md.id);
        job = j; Nv132Pack.busy = true; Nv132Pack.pct = 0;
        final Context ac = c.getApplicationContext();
        new Thread(new Runnable() { public void run() {
            boolean ok = false;
            try {
                Man m = man(ac);
                List<FileE> todo = new ArrayList<FileE>();
                for (FileE f : m.rt) if (locate(ac, f) == null) todo.add(f);
                FileE e = m.engines.get(md.engine);
                if (e != null && locate(ac, e) == null) todo.add(e);
                for (FileE f : md.files) if (locate(ac, f) == null) todo.add(f);
                long total = 0, done = 0;
                for (FileE f : todo) total += f.size;
                File d = dir2(ac);
                for (FileE f : todo) {
                    if (j.cancel.get()) throw new InterruptedException("cancel");
                    File part = new File(d, f.local + ".part"), fin = new File(d, f.local);
                    boolean got = false;
                    for (int attempt = 0; attempt < 5 && !got; attempt++) {
                        if (j.cancel.get()) throw new InterruptedException("cancel");
                        if (attempt > 0) Thread.sleep(1500L * attempt);
                        String url = f.urls[attempt % f.urls.length];
                        try { fetch(url, part, f.size, new long[]{done, total}, j, false); } catch (InterruptedException ie) { throw ie; } catch (Throwable ex) { Log.w(TAG, "fetch " + f.name + " #" + attempt, ex); continue; }
                        if (part.length() != f.size || !f.sha.equals(Nv132Pack.sha(part))) { Log.w(TAG, "sha mismatch " + f.name); part.delete(); continue; }
                        got = true;
                    }
                    if (!got) throw new Exception("download " + f.name);
                    fin.setWritable(true); fin.delete();
                    if (f.gz) {
                        Nv132Pack.gunzip(part, fin); part.delete();
                        new FileOutputStream(new File(d, f.local + ".v-" + f.sha.substring(0, 12))).close();
                    } else {
                        if (!part.renameTo(fin)) throw new Exception("rename " + f.name);
                        verified(ac, fin, f.sha);
                    }
                    done += f.size;
                    j.pct = (int) (done * 100 / Math.max(1, total));
                }
                ok = ready(ac, md);
            } catch (InterruptedException ie) {
                Log.i(TAG, "download cancelled " + md.id);
            } catch (Throwable ex) { Log.w(TAG, "download " + md.id, ex); }
            final boolean fok = ok, cancelled = j.cancel.get();
            if (cancelled) cleanParts(ac);
            job = null; Nv132Pack.busy = false; Nv132Pack.pct = -1;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (!cancelled) NvUtil.toast(fok ? f("ai138_ok", md.name) : t("ai138_fail"));
                if (cb != null) try { cb.done(fok); } catch (Throwable ignored) {}
            }});
        }}, "nv138-dl").start();
    }

    static void cleanParts(Context c) {
        File[] l = new File(c.getFilesDir(), TAG2).listFiles();
        if (l != null) for (File x : l) if (x.getName().endsWith(".part")) x.delete();
    }

    /**
     * Delete one model's files. 262 safety: a file shared with another installed
     * model (e.g. LICENSE-scnet.txt for SCNet + SCNet-large) stays, and the
     * shared engine/runtime only go when NO installed AI model needs them —
     * including Beat This! / BTC, which the old code would have silently broken.
     */
    static void delete(Context c, Model md) {
        Man m = man(c);
        java.util.HashSet<String> shared = new java.util.HashSet<String>();
        for (Model other : m.models) {
            if (other == md || other.id.equals(md.id)) continue;
            if (!modelFilePresent(c, other)) continue;
            for (FileE f : other.files) shared.add(f.local);
        }
        for (FileE f : md.files) {
            if (shared.contains(f.local)) continue;
            for (File d : new File[]{new File(c.getFilesDir(), TAG2), dir1(c)}) {
                File x = new File(d, f.local);
                if (x.exists()) { x.setWritable(true); x.delete(); }
                new File(d, f.local + ".part").delete();
            }
        }
        new File(dir1(c), "ok").delete();   // old vc32–vc37 marker: pack-1 is no longer complete
        boolean anyLeft = false;
        for (Model other : m.models) if (modelFilePresent(c, other)) { anyLeft = true; break; }
        if (!anyLeft && !Nv259Beat.modelFilePresent(c, 1) && !Nv259Beat.modelFilePresent(c, 2)
                && !Nv260Btc.modelFilePresent(c)) {
            deleteRuntimeFiles(c);
            // licence/notice leftovers of deleted models go too; manifest stays for offline sizes
            for (File d : new File[]{new File(c.getFilesDir(), TAG2), dir1(c)}) {
                File[] l = d.listFiles();
                if (l != null) for (File x : l)
                    if (!x.getName().equals("manifest.json")) { x.setWritable(true); x.delete(); }
            }
            dir1(c).delete();
        }
        if (md.id.equals(sel(c))) setSel(c, "");
        if (ENS.equals(sel(c)) && readyModels(c).size() < 2) setSel(c, "");
    }

    /** Downloads (resume via Range, GitHub redirect https only, cancel). prog = {done0, total} for the overall percentage. */
    static void fetch(String url, File part, long size, long[] prog, Job j, boolean small) throws Exception {
        long have = part.exists() ? part.length() : 0;
        if (!small && have > size) { part.delete(); have = 0; }
        if (!small && have == size) return;
        HttpURLConnection h = null;
        for (int hop = 0; hop < 6; hop++) {
            if (!hostOk(url)) throw new Exception("host");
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
            if (code == 200) { have = 0; break; }
            if (code == 206) break;
            if (code == 416) { h.disconnect(); part.delete(); throw new Exception("range"); }
            h.disconnect(); throw new Exception("http " + code);
        }
        InputStream is = h.getInputStream();
        OutputStream os = new FileOutputStream(part, have > 0);
        try {
            byte[] b = new byte[1 << 16]; int n; long got = have;
            while ((n = is.read(b)) > 0) {
                if (j != null && j.cancel.get()) throw new InterruptedException("cancel");
                os.write(b, 0, n); got += n;
                if (got > size) throw new Exception("too big");
                if (j != null && prog != null) { j.pct = (int) ((prog[0] + got) * 100 / Math.max(1, prog[1])); Nv132Pack.pct = j.pct; }
            }
        } finally { try { os.close(); } catch (Throwable ignored) {} try { is.close(); } catch (Throwable ignored) {} h.disconnect(); }
    }

    static String readAll(File f) throws Exception {
        FileInputStream is = new FileInputStream(f);
        try {
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] b = new byte[8192]; int n;
            while ((n = is.read(b)) > 0) bo.write(b, 0, n);
            return new String(bo.toByteArray(), "UTF-8");
        } finally { is.close(); }
    }

    // ----------------------------------------------------------------------------------------------- separation plan (for Nv131AiSvc)
    /** JSON handed to the :nvai process: lib dirs + one job per model (+ ensemble mode). Null when nothing is usable. */
    static String planJson(Context c, List<Model> pl) { return planJson(c, pl, false); }
    static String planJson(Context c, List<Model> pl, boolean vfExact) {
        try {
            Man m = man(c);
            JSONObject o = new JSONObject();
            String libs = "";
            for (FileE f : m.rt) {
                if (!Nv152FixPure.rtRequired(f.local)) continue;   // 1.23 C9: notice texts are not libraries
                File x = locate(c, f); if (x == null) return null;
                String p = x.getParentFile().getPath(); if (!libs.contains(p)) libs += (libs.length() > 0 ? File.pathSeparator : "") + p;
            }
            o.put("libs", libs);
            JSONArray js = new JSONArray();
            for (Model md : pl) {
                JSONObject x = new JSONObject();
                String eng = effEngine(c, m, md);
                FileE ef = engineFile(m, eng);
                File jar = ef == null ? null : locate(c, ef), onnx = locate(c, md.onnx());
                if (jar == null || onnx == null) return null;
                if (vfExact && "v1".equals(eng)) return null;   // 1.20: legacy engine hardcodes beta=2, cannot make exact vocal stem
                JSONObject prm = new JSONObject(md.params.toString());
                if (vfExact) prm.put("beta", 0);   // 1.20: inst = orig - vocal exactly, editor subtraction = AI vocal only
                x.put("id", md.id).put("eng", eng).put("jar", jar.getPath()).put("model", onnx.getPath()).put("params", prm);
                js.put(x);
            }
            o.put("jobs", js);
            o.put("ens", vfExact ? "avg" : m.ensMode);
            return o.toString();
        } catch (Throwable e) { Log.w(TAG, "plan", e); return null; }
    }

    // ----------------------------------------------------------------------------------------------- picker UI
    /**
     * Self-contained picker (own Android views, no Compose): list of models (size, licence, state Unduh / Terunduh ✓ / Hapus,
     * download progress + Batal, Pakai) and "Gabungkan (hasil terbaik)" when ≥2 models are downloaded. onChange runs on the main
     * thread after every change of choice / downloaded set. Refreshes itself while a download runs (only while attached).
     */
    public static View buildPicker(final Context cx, final Runnable onChange) {
        init();
        final LinearLayout root = Nv120Pl.col(cx);
        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] = new Runnable() { public void run() {
            try { fill(cx, root, rebuild[0], onChange); } catch (Throwable e) { Log.w(TAG, "picker", e); }
        }};
        rebuild[0].run();
        refreshWhileShown(cx, root, rebuild[0], 0);
        return root;
    }

    /**
     * 1.23 C9: fetch the live manifest; on failure retry every 30 s while the picker is on screen (max 10 tries), and rebuild the
     * picker as soon as a (changed) manifest arrives — including when another caller started the fetch.
     */
    static void refreshWhileShown(final Context cx, final View root, final Runnable rebuild, final int tries) {
        refresh(cx, rebuild, new Runnable() { public void run() {
            if (tries >= 9) return;
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                if (!shown(root)) return;
                refreshWhileShown(cx, root, rebuild, tries + 1);
            }}, Nv152FixPure.RETRY_MS + 500);
        }});
    }

    static boolean shown(View root) { return root != null && (root.isAttachedToWindow() || root.getWindowToken() != null); }

    static Activity act(Context cx) { return cx instanceof Activity ? (Activity) cx : Nv120.act(); }

    static void fill(final Context cx, final LinearLayout root, final Runnable rebuild, final Runnable onChange) {
        root.removeAllViews();
        final Nv120.Th th = Nv120.th(cx);
        int pad = Nv120.dp(cx, 4);
        root.setPadding(0, pad, 0, pad);
        root.addView(Nv120.tv(cx, t("ai138_title"), 17f, th.fg, true));
        TextView sub = Nv120.tv(cx, t("ai138_sub"), 13f, th.fg2, false);
        sub.setPadding(0, Nv120.dp(cx, 4), 0, Nv120.dp(cx, 6));
        root.addView(sub);
        if (!Nv132Pack.supported()) { root.addView(Nv120.tv(cx, t("ai132_na"), 14f, th.fg, false)); return; }
        final Man m = man(cx);
        final List<Model> rd = readyModels(cx);
        final List<Model> pl = plan(cx);
        final List<Model> ens = ensModels(cx);
        final Job jb = job;
        final Runnable changed = new Runnable() { public void run() { rebuild.run(); if (onChange != null) try { onChange.run(); } catch (Throwable ignored) {} } };
        for (final Model md : m.models) {
            final boolean have = rd.contains(md);
            boolean using = have && pl.size() == 1 && pl.get(0) == md;
            LinearLayout card = Nv120Pl.col(cx);
            card.setPadding(Nv120.dp(cx, 14), Nv120.dp(cx, 10), Nv120.dp(cx, 14), Nv120.dp(cx, 10));
            card.setBackground(Nv120.box(th.card2, Nv120.dp(cx, 16), using ? th.acc : th.line, Nv120.dp(cx, using ? 2 : 1)));
            card.addView(Nv120.tv(cx, md.name + (have ? "  \u00b7  " + t("ai138_have") : ""), 15.5f, th.fg, true));
            String d = "id".equals(lang()) ? md.descId : md.descEn;
            if (d != null && d.length() > 0) card.addView(Nv120.tv(cx, d, 13f, th.fg2, false));
            // 262: exact bytes, not rounded MB — model size, storage used, download still needed
            String info = f("ai138_exact", md.lic, Nv262AiToolsPure.exact(md.size()));
            if (have) info += "\n" + f("ai138_used",
                    Nv262AiToolsPure.exact(modelInstalledBytes(cx, md)));
            else {
                long rn = rtNeed(cx, md);
                info += "\n" + f(rn > 0 ? "ai262_need_rt" : "ai262_need",
                        Nv262AiToolsPure.exact(need(cx, md)));
            }
            card.addView(Nv120.tv(cx, info, 12.5f, th.fg2, false));
            LinearLayout btns = new LinearLayout(cx);
            btns.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            if (jb != null && jb.id.equals(md.id)) {
                TextView pv = Nv120.tv(cx, f("ai138_p", Math.max(0, jb.pct)), 13.5f, th.fg, false);
                btns.addView(pv, new LinearLayout.LayoutParams(0, -2, 1f));
                TextView cancel = Nv120Pl.pill(cx, th, t("ai138_cancel"), false);
                cancel.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { jb.cancel.set(true); } });
                btns.addView(cancel);
            } else if (have) {
                TextView del = Nv120Pl.pill(cx, th, t("ai138_del"), false);
                del.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    Activity a = act(cx);
                    if (Nv131Ai.running()) { NvUtil.toast(t("ai138_busy")); return; }
                    Runnable go = new Runnable() { public void run() { delete(cx, md); NvUtil.toast(f("ai138_deleted", md.name)); changed.run(); } };
                    if (a != null) Nv120Pl.confirm(a, f("ai262_del_q", md.name,
                            Nv262AiToolsPure.exact(modelInstalledBytes(cx, md))), t("ai138_del"), go); else go.run();
                }});
                btns.addView(del);
                TextView use = Nv120Pl.pill(cx, th, using ? "\u2713 " + t("ai138_used") : t("ai138_use"), using);
                if (!using) use.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { setSel(cx, md.id); changed.run(); } });
                LinearLayout.LayoutParams ul = new LinearLayout.LayoutParams(-2, -2); ul.leftMargin = Nv120.dp(cx, 8);
                btns.addView(use, ul);
            } else {
                boolean busyOther = jb == null && (Nv259Beat.job != null || Nv260Btc.downloading());
                TextView dl = Nv120Pl.pill(cx, th, jb != null || busyOther ? t("ai138_wait")
                        : t("ai138_dl") + " · " + Nv262AiToolsPure.shortSize(need(cx, md)),
                        jb == null && !busyOther);
                if (jb == null && !busyOther) dl.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    download(cx, md, new Cb() { public void done(boolean ok) {
                        if (ok && rd.isEmpty()) setSel(cx, md.id);
                        changed.run();
                    }});
                    follow(root, rebuild);
                    rebuild.run();
                }});
                btns.addView(dl);
            }
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = Nv120.dp(cx, 8);
            card.addView(btns, bl);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2); cl.topMargin = Nv120.dp(cx, 8);
            root.addView(card, cl);
        }
        // ---- Gabungkan (hasil terbaik): only with ≥2 downloaded models
        if (ens.size() >= 2) {
            final boolean on = pl.size() > 1;
            LinearLayout card = Nv120Pl.col(cx);
            card.setPadding(Nv120.dp(cx, 14), Nv120.dp(cx, 10), Nv120.dp(cx, 14), Nv120.dp(cx, 10));
            card.setBackground(Nv120.box(th.card2, Nv120.dp(cx, 16), on ? th.acc : th.line, Nv120.dp(cx, on ? 2 : 1)));
            card.addView(Nv120.tv(cx, t("ai138_ens"), 15.5f, th.fg, true));
            card.addView(Nv120.tv(cx, f("ai138_ens_s", ens.size()), 13f, th.fg2, false));
            LinearLayout btns = new LinearLayout(cx);
            btns.setGravity(Gravity.END);
            TextView use = Nv120Pl.pill(cx, th, on ? "\u2713 " + t("ai138_used") : t("ai138_use"), on);
            if (!on) use.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                Activity a = act(cx);
                Runnable go = new Runnable() { public void run() { setSel(cx, ENS); changed.run(); } };
                if (a != null) Nv120Pl.confirm(a, f("ai138_ens_q", ens.size()), t("ai138_use"), go); else go.run();
            }});
            btns.addView(use);
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = Nv120.dp(cx, 8);
            card.addView(btns, bl);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2); cl.topMargin = Nv120.dp(cx, 12);
            root.addView(card, cl);
        } else if (m.models.size() >= 2) {
            TextView n = Nv120.tv(cx, t("ai138_ens") + ": " + t("ai138_ens_need"), 12.5f, th.fg2, false);
            n.setPadding(0, Nv120.dp(cx, 10), 0, 0);
            root.addView(n);
        }
        TextView old = Nv120.tv(cx, t("ai138_old"), 12.5f, th.fg2, false);
        old.setPadding(0, Nv120.dp(cx, 10), 0, 0);
        root.addView(old);
        if (jb != null) follow(root, rebuild);
    }

    static String lang() { try { return Nv105T.col() == 1 ? "id" : "en"; } catch (Throwable t) { return "id"; } }

    /** Redraw every 500 ms while a download runs and the view is on screen. */
    static void follow(final View root, final Runnable rebuild) {
        if (root.getTag() != null) return;
        root.setTag(Boolean.TRUE);
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
            if (!root.isAttachedToWindow() && root.getWindowToken() == null && root.getParent() == null) { root.setTag(null); return; }
            rebuild.run();
            if (job != null) NvUtil.MAIN.postDelayed(this, 500); else root.setTag(null);
        }}, 500);
    }

    // 262: no standalone picker sheet any more — buildPicker is embedded only
    // in the one Alat AI page (Nv262AiTools, Penyimpanan > Alat AI).

    static int defaultNeedMb(Context c) { Model md = defModel(c); return md == null ? 0 : mb(need(c, md)); }
}
