package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;

/**
 * NovarioN 262 (Nova 2026-12-16 22:04): ONE place manages every downloadable
 * AI model — Pengaturan > Penyimpanan > Alat AI. Instrumental models
 * (SCNet / SCNet-large / Mel-Band RoFormer from the nvai-pack manifest),
 * Smart AutoMix Beat This! Tinggi/Ultra, the BTC chord model, and the shared
 * ONNX Runtime + engine jar. Everywhere else (Audio Lanjutan, panel Chord,
 * editor Musik latar) only shows status and opens this page; no download /
 * delete entry is duplicated there.
 *
 * Sizes are exact bytes (download still needed, and storage actually used).
 * The shared runtime is downloaded once for all models and can only be
 * deleted when no installed model file needs it.
 */
public final class Nv262AiTools {
    private Nv262AiTools() {}

    static final String TAG = "Nv262AiTools";

    static {
        Nv105T.p("ai262_sub", "All downloadable AI models in one place. Download or delete them here; other screens only show their status.",
                "Semua model AI unduhan di satu tempat. Unduh atau hapus di sini; layar lain hanya menampilkan statusnya.",
                "Tous les modèles IA téléchargeables au même endroit. Téléchargez ou supprimez ici ; les autres écrans n'affichent que l'état.",
                "Minden letölthető MI-modell egy helyen. Itt töltheted le vagy törölheted; más képernyők csak az állapotot mutatják.",
                "ダウンロード可能な AI モデルをすべてここで管理します。他の画面では状態のみ表示します。",
                "所有可下載的 AI 模型都在這裡管理。其他畫面只顯示狀態。");
        Nv105T.p("ai262_total", "%1$d of %2$d models downloaded · %3$s used",
                "%1$d dari %2$d model terunduh · terpakai %3$s",
                "%1$d modèle(s) sur %2$d téléchargé(s) · %3$s utilisés",
                "%1$d / %2$d modell letöltve · %3$s használatban",
                "%2$d モデル中 %1$d 個ダウンロード済み・使用 %3$s",
                "已下載 %2$d 個模型中的 %1$d 個 · 使用 %3$s");
        Nv105T.p("ai262_allneed", "Downloading everything still missing: %1$s (shared engine counted once)",
                "Unduh semua yang belum ada: %1$s (mesin bersama dihitung sekali)",
                "Tout télécharger : %1$s (moteur partagé compté une fois)",
                "Minden hiányzó letöltése: %1$s (a közös motor egyszer számít)",
                "不足分すべて: %1$s（共通エンジンは1回のみ）",
                "下載全部缺少項目：%1$s（共用引擎只算一次）");
        Nv105T.p("ai262_sec_mix", "Smart AutoMix models", "Model Smart AutoMix", "Modèles Smart AutoMix",
                "Smart AutoMix modellek", "Smart AutoMix モデル", "Smart AutoMix 模型");
        Nv105T.p("ai262_sec_chord", "Chord model", "Model chord", "Modèle d'accords",
                "Akkordmodell", "コードモデル", "和弦模型");
        Nv105T.p("ai262_sec_a3d", "Audio 3D engine", "Mesin Audio 3D", "Moteur Audio 3D",
                "3D hangmotor", "Audio 3D エンジン", "Audio 3D 引擎");
        Nv105T.p("ai262_beat1_d", "AutoMix Tinggi: beat/downbeat detection + DSP key. Without it, built-in DSP analysis is used.",
                "AutoMix Tinggi: deteksi beat/downbeat + kunci DSP. Tanpa ini, analisis DSP bawaan yang dipakai.",
                "AutoMix Élevé : détection beat/downbeat + tonalité DSP. Sans lui, l'analyse DSP intégrée est utilisée.",
                "AutoMix Magas: beat/downbeat + DSP hangnem. Nélküle a beépített DSP-elemzés fut.",
                "AutoMix 高：ビート検出＋DSPキー。ない場合は内蔵DSP解析を使います。",
                "AutoMix 高：節拍偵測＋DSP 調性。沒有時使用內建 DSP 分析。");
        Nv105T.p("ai262_beat2_d", "AutoMix Ultra: best beat/downbeat detection + DSP key/structure. Without it, built-in DSP analysis is used.",
                "AutoMix Ultra: deteksi beat/downbeat terbaik + kunci/struktur DSP. Tanpa ini, analisis DSP bawaan yang dipakai.",
                "AutoMix Ultra : meilleure détection beat/downbeat + tonalité/structure DSP. Sans lui, l'analyse DSP intégrée est utilisée.",
                "AutoMix Ultra: legjobb beat/downbeat + DSP hangnem/struktúra. Nélküle a beépített DSP-elemzés fut.",
                "AutoMix Ultra：最良のビート検出＋DSPキー/構成。ない場合は内蔵DSP解析を使います。",
                "AutoMix Ultra：最佳節拍偵測＋DSP 調性/結構。沒有時使用內建 DSP 分析。");
        Nv105T.p("ai262_btc_d", "Chords recognised from the song's own audio in the Chord panel. Without it, the web/AI chord path is used.",
                "Chord dikenali dari audio lagunya sendiri di panel Chord. Tanpa ini, jalur chord web/AI yang dipakai.",
                "Accords reconnus depuis l'audio du morceau dans le panneau Accords. Sans lui, la voie web/IA est utilisée.",
                "Akkordok a dal saját hangjából az Akkord panelen. Nélküle a web/AI út fut.",
                "コードパネルで曲の音声からコードを認識します。ない場合は Web/AI 方式を使います。",
                "在和弦面板從歌曲音訊辨識和弦。沒有時使用網路/AI 方式。");
        Nv105T.p("ai262_model_size", "Model %1$s · licence MIT", "Model %1$s · lisensi MIT",
                "Modèle %1$s · licence MIT", "Modell %1$s · MIT licenc", "モデル %1$s・MIT ライセンス", "模型 %1$s · MIT 授權");
        Nv105T.p("ai262_need", "Download needed: %1$s", "Unduhan dibutuhkan: %1$s",
                "Téléchargement nécessaire : %1$s", "Letöltendő: %1$s", "必要なダウンロード: %1$s", "需要下載：%1$s");
        Nv105T.p("ai262_need_rt", "Download needed: %1$s (includes the shared AI engine, once for all models)",
                "Unduhan dibutuhkan: %1$s (termasuk mesin AI bersama, sekali untuk semua model)",
                "Téléchargement nécessaire : %1$s (moteur IA partagé inclus, une fois pour tous)",
                "Letöltendő: %1$s (a közös MI-motorral, egyszer minden modellhez)",
                "必要なダウンロード: %1$s（共通AIエンジン含む・全モデルで1回）",
                "需要下載：%1$s（包含共用 AI 引擎，全部模型只下載一次）");
        Nv105T.p("ai262_used", "Downloaded ✓ · using %1$s", "Terunduh ✓ · terpakai %1$s",
                "Téléchargé ✓ · %1$s utilisés", "Letöltve ✓ · %1$s használatban",
                "ダウンロード済み ✓・使用 %1$s", "已下載 ✓ · 使用 %1$s");
        Nv105T.p("ai262_have_nort", "Model downloaded, but the shared AI engine is missing — download it below to use this model",
                "Model terunduh, tapi mesin AI bersama belum ada — unduh di bawah agar model ini bisa dipakai",
                "Modèle téléchargé, mais le moteur IA partagé manque — téléchargez-le ci-dessous",
                "A modell megvan, de a közös MI-motor hiányzik — töltsd le alább",
                "モデルはありますが共通AIエンジンがありません。下でダウンロードしてください",
                "模型已下載，但缺少共用 AI 引擎 — 請在下方下載");
        Nv105T.p("ai262_rt", "Shared AI engine (ONNX Runtime)", "Mesin AI bersama (ONNX Runtime)",
                "Moteur IA partagé (ONNX Runtime)", "Közös MI-motor (ONNX Runtime)",
                "共通AIエンジン（ONNX Runtime）", "共用 AI 引擎（ONNX Runtime）");
        Nv105T.p("ai262_rt_d", "One engine for every model above — downloaded once, never duplicated per model.",
                "Satu mesin untuk semua model di atas — diunduh sekali, tidak pernah dobel per model.",
                "Un seul moteur pour tous les modèles — téléchargé une fois, jamais en double.",
                "Egy motor minden modellhez — egyszer töltődik le, sosem duplán.",
                "全モデル共通のエンジンです。ダウンロードは1回のみで重複しません。",
                "全部模型共用一個引擎，只下載一次，不會重複。");
        Nv105T.p("ai262_rt_used_by", "In use by %1$d downloaded model(s) — delete those models first to remove the engine",
                "Dipakai %1$d model terunduh — hapus model itu dulu untuk menghapus mesinnya",
                "Utilisé par %1$d modèle(s) — supprimez d'abord ces modèles",
                "%1$d letöltött modell használja — előbb azokat töröld",
                "ダウンロード済みモデル %1$d 個が使用中です。先にそれらを削除してください",
                "有 %1$d 個已下載模型在使用 — 請先刪除那些模型");
        Nv105T.p("ai262_rt_none", "Not downloaded yet", "Belum terunduh", "Pas encore téléchargé",
                "Még nincs letöltve", "未ダウンロード", "尚未下載");
        Nv105T.p("ai262_rt_del_q", "Delete the shared AI engine (%1$s)? No downloaded model needs it right now.",
                "Hapus mesin AI bersama (%1$s)? Saat ini tidak ada model terunduh yang membutuhkannya.",
                "Supprimer le moteur IA partagé (%1$s) ? Aucun modèle téléchargé n'en a besoin.",
                "Törlöd a közös MI-motort (%1$s)? Most egy letöltött modellnek sem kell.",
                "共通AIエンジン（%1$s）を削除しますか？現在必要なモデルはありません。",
                "要刪除共用 AI 引擎（%1$s）嗎？目前沒有已下載模型需要它。");
        Nv105T.p("ai262_del_q", "Delete %1$s (%2$s)? You can download it again here any time.",
                "Hapus %1$s (%2$s)? Bisa diunduh lagi di sini kapan saja.",
                "Supprimer %1$s (%2$s) ? Retéléchargeable ici à tout moment.",
                "Törlöd: %1$s (%2$s)? Itt bármikor újra letöltheted.",
                "%1$s（%2$s）を削除しますか？ここでいつでも再ダウンロードできます。",
                "要刪除 %1$s（%2$s）嗎？可隨時在這裡重新下載。");
        Nv105T.p("ai262_wait", "Wait for the other AI download to finish first",
                "Tunggu unduhan AI lain selesai dulu", "Attendez la fin de l'autre téléchargement IA",
                "Várd meg a másik MI-letöltés végét", "他のAIダウンロードの完了をお待ちください",
                "請先等待其他 AI 下載完成");
        Nv105T.p("ai262_open_btn", "Open AI tools", "Buka Alat AI", "Ouvrir Outils IA",
                "MI-eszközök megnyitása", "AI ツールを開く", "開啟 AI 工具");
        Nv105T.p("ai262_open", "Manage in Settings › Storage › AI tools",
                "Kelola di Pengaturan › Penyimpanan › Alat AI",
                "Gérer dans Réglages › Stockage › Outils IA",
                "Kezelés: Beállítások › Tárhely › MI-eszközök",
                "設定 › ストレージ › AI ツールで管理", "在設定 › 儲存空間 › AI 工具管理");
        Nv105T.p("ai262_status_missing", "%1$s not downloaded yet · %2$s",
                "%1$s belum terunduh · %2$s", "%1$s pas encore téléchargé · %2$s",
                "%1$s még nincs letöltve · %2$s", "%1$s 未ダウンロード・%2$s", "%1$s 尚未下載 · %2$s");
        Nv105T.p("ai262_status_dl", "Downloading %1$s… %2$d%% · manage in AI tools",
                "Mengunduh %1$s… %2$d%% · kelola di Alat AI",
                "Téléchargement %1$s… %2$d %% · gérer dans Outils IA",
                "%1$s letöltése… %2$d%% · kezelés az MI-eszközökben",
                "%1$s ダウンロード中… %2$d%%・AI ツールで管理", "下載 %1$s 中… %2$d%% · 在 AI 工具管理");
        Nv105T.p("ai262_row", "%1$d/%2$d models · %3$s used", "%1$d/%2$d model · terpakai %3$s",
                "%1$d/%2$d modèles · %3$s utilisés", "%1$d/%2$d modell · %3$s használatban",
                "モデル %1$d/%2$d・使用 %3$s", "%1$d/%2$d 個模型 · 使用 %3$s");
        Nv105T.p("ai262_row_none", "No model downloaded · tap to manage", "Belum ada model · ketuk untuk kelola",
                "Aucun modèle · touchez pour gérer", "Nincs modell · koppints a kezeléshez",
                "モデルなし・タップで管理", "尚無模型 · 點按管理");
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }
    static void init() {}

    // ------------------------------------------------------------------ inventory
    /** Model files present on disk (ready or not): instrumental + Beat Tinggi/Ultra + BTC. */
    static int installedModelFiles(Context c) {
        int n = 0;
        try { for (Nv138Ai.Model md : Nv138Ai.man(c).models) if (Nv138Ai.modelFilePresent(c, md)) n++; } catch (Throwable ignored) {}
        if (Nv259Beat.modelFilePresent(c, 1)) n++;
        if (Nv259Beat.modelFilePresent(c, 2)) n++;
        if (Nv260Btc.modelFilePresent(c)) n++;
        return n;
    }

    static int totalModels(Context c) {
        int n = 3;   // Beat Tinggi + Beat Ultra + BTC
        try { n += Nv138Ai.man(c).models.size(); } catch (Throwable ignored) {}
        return n;
    }

    static boolean anyJob() {
        return Nv138Ai.job != null || Nv259Beat.job != null || Nv260Btc.downloading()
                || Nv264Amura.downloading();   // 264: Amura engine download redraws the page too
    }

    /** Actual storage used by every AI download folder (partial downloads included, manifest excluded). */
    static long totalUsedBytes(Context c) {
        long s = 0;
        File[] dirs = {new File(c.getFilesDir(), Nv138Ai.TAG2), Nv138Ai.dir1(c),
                Nv259Beat.dir(c), Nv260Btc.dir(c), Nv264Amura.dir(c)};   // 264
        for (File d : dirs) {
            File[] l = d.listFiles();
            if (l != null) for (File x : l)
                if (x.isFile() && !"manifest.json".equals(x.getName())) s += x.length();
        }
        return s;
    }

    /** Download still needed for everything missing, shared runtime counted once. */
    static long allNeedBytes(Context c) {
        java.util.ArrayList<Long> needs = new java.util.ArrayList<Long>();
        try {
            for (Nv138Ai.Model md : Nv138Ai.man(c).models)
                if (!Nv138Ai.ready(c, md)) needs.add(Nv138Ai.mdNeed(c, md));
        } catch (Throwable ignored) {}
        for (int lvl = 1; lvl <= 2; lvl++)
            if (Nv259Beat.locateModel(c, lvl) == null)
                needs.add(Nv259BeatPure.MODEL_SIZE[lvl] + licenceNeed(Nv259Beat.dir(c),
                        Nv259BeatPure.LICENSE_FILE, Nv259BeatPure.LICENSE_SIZE));
        if (Nv260BtcPure.MODEL_PINNED && Nv260Btc.locateModel(c) == null)
            needs.add(Nv260BtcPure.CKPT_SIZE + licenceNeed(Nv260Btc.dir(c),   // 280 wire size
                    Nv260BtcPure.LICENSE_FILE, Nv260BtcPure.LICENSE_SIZE));
        long[] arr = new long[needs.size()];
        for (int i = 0; i < arr.length; i++) arr[i] = needs.get(i);
        long rt = needs.isEmpty() ? 0 : Nv138Ai.runtimeNeedBytes(c);
        return Nv262AiToolsPure.allNeed(arr, rt);
    }

    private static long licenceNeed(File dir, String name, long size) {
        File lic = new File(dir, name);
        return (!lic.exists() || lic.length() != size) ? size : 0;
    }

    /** Penyimpanan row subtitle: every model, not just the instrumental pack. */
    public static String summary(Context c) {
        if (c == null) return "";
        if (Nv264Amura.downloading())
            return f("amu264_dl_status", Nv264Amura.downloadPct());
        if (!Nv132Pack.supported()) {
            // 264: AI models need arm64, but the Amura engine download still lives here
            if (!Nv264Amura.supported()) return t("ai132_na");
            return Nv264Amura.ready(c)
                    ? f("amu264_row_ready", Nv262AiToolsPure.shortSize(Nv264Amura.installedBytes(c)))
                    : t("amu264_row_missing");
        }
        if (Nv138Ai.job != null) return f("ai138_p", Math.max(0, Nv138Ai.job.pct));
        if (Nv259Beat.job != null)
            return f("ai262_status_dl", Nv259BeatPure.MODEL_NAME[Nv259Beat.job.level], Math.max(0, Nv259Beat.job.pct));
        if (Nv260Btc.downloading())
            return f("ai262_status_dl", Nv260BtcPure.MODEL_NAME, Nv260Btc.downloadPct());
        int have = installedModelFiles(c);
        if (have == 0) return t("ai262_row_none");
        return f("ai262_row", have, totalModels(c),
                Nv262AiToolsPure.shortSize(totalUsedBytes(c)));
    }

    // ------------------------------------------------------------------ page
    /** The one management page, as a bottom sheet (Penyimpanan row and status entries open this). */
    public static void open(final Activity a, final Runnable onChange) {
        if (a == null || a.isFinishing()) return;
        init(); Nv138Ai.init(); Nv264Amura.init();
        if (!Nv132Pack.supported() && !Nv264Amura.supported()) { NvUtil.toast(t("ai132_na")); return; }
        final Nv120.Th th = Nv120.th(a);
        final LinearLayout root = Nv120Pl.col(a);
        root.setPadding(Nv120.dp(a, 20), Nv120.dp(a, 18), Nv120.dp(a, 20), Nv120.dp(a, 20));
        final Runnable[] rebuild = new Runnable[1];
        final Runnable changed = new Runnable() { public void run() {
            rebuild[0].run();
            if (onChange != null) try { onChange.run(); } catch (Throwable ignored) {}
        }};
        rebuild[0] = new Runnable() { public void run() {
            try { fill(a, root, th, rebuild[0], changed); } catch (Throwable e) { Log.w(TAG, "fill", e); }
        }};
        rebuild[0].run();
        Dialog d = Nv120Pl.sheet(a, th, root);
        d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface di) {
                if (onChange != null) try { onChange.run(); } catch (Throwable ignored) {}
            }
        });
        d.show();
        follow(root, rebuild[0]);
    }

    /** Open from any context (status entries elsewhere); resolves the current activity. */
    public static void openFrom(Context c, Runnable onChange) {
        Activity a = c instanceof Activity ? (Activity) c : Nv120.act();
        if (a != null) open(a, onChange);
        else NvUtil.toast(t("ai262_open"));
    }

    /** Redraw while any AI download runs and the page is on screen (progress / cancel state). */
    static void follow(final View root, final Runnable rebuild) {
        if (root.getTag() != null) return;
        root.setTag(Boolean.TRUE);
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
            if (!root.isAttachedToWindow() && root.getWindowToken() == null && root.getParent() == null) {
                root.setTag(null); return;
            }
            if (anyJob()) { rebuild.run(); NvUtil.MAIN.postDelayed(this, 700); }
            else root.setTag(null);
        }}, 700);
    }

    static void fill(final Activity a, final LinearLayout root, final Nv120.Th th,
                     final Runnable rebuild, final Runnable changed) {
        root.removeAllViews();
        root.addView(Nv120.tv(a, t("ai132_set"), 19f, th.fg, true));
        TextView sub = Nv120.tv(a, t("ai262_sub"), 13f, th.fg2, false);
        sub.setPadding(0, Nv120.dp(a, 4), 0, Nv120.dp(a, 2));
        root.addView(sub);
        if (!Nv132Pack.supported()) {
            // 264: AI models need arm64; the Amura engine (per-ABI) still downloads here
            section(a, root, th, t("ai262_sec_a3d"));
            root.addView(amuraCard(a, th, changed));
            TextView na = Nv120.tv(a, t("ai132_na"), 12.5f, th.fg2, false);
            na.setPadding(0, Nv120.dp(a, 14), 0, 0);
            root.addView(na);
            if (anyJob()) follow(root, rebuild);
            return;
        }
        int have = installedModelFiles(a), total = totalModels(a);
        root.addView(Nv120.tv(a, f("ai262_total", have, total,
                Nv262AiToolsPure.exact(totalUsedBytes(a))), 13.5f, th.fg, true));
        long allNeed = allNeedBytes(a);
        if (allNeed > 0) root.addView(Nv120.tv(a, f("ai262_allneed",
                Nv262AiToolsPure.exact(allNeed)), 12.5f, th.fg2, false));

        // Instrumental models (SCNet / SCNet-large / Mel-Band + Gabungkan + Pakai):
        // the existing picker, now only ever shown on this page.
        root.addView(Nv138Ai.buildPicker(a, changed));

        section(a, root, th, t("ai262_sec_mix"));
        root.addView(beatCard(a, th, 1, changed));
        root.addView(beatCard(a, th, 2, changed));

        section(a, root, th, t("ai262_sec_chord"));
        root.addView(btcCard(a, th, changed));

        section(a, root, th, t("ai262_sec_a3d"));
        root.addView(amuraCard(a, th, changed));

        root.addView(runtimeCard(a, th, changed));
        if (anyJob()) follow(root, rebuild);
    }

    static void section(Activity a, LinearLayout root, Nv120.Th th, String title) {
        TextView v = Nv120.tv(a, title, 17f, th.fg, true);
        v.setPadding(0, Nv120.dp(a, 18), 0, Nv120.dp(a, 2));
        root.addView(v);
    }

    static LinearLayout card(Activity a, Nv120.Th th, String title, String desc) {
        LinearLayout c = Nv120Pl.col(a);
        c.setPadding(Nv120.dp(a, 14), Nv120.dp(a, 10), Nv120.dp(a, 14), Nv120.dp(a, 10));
        c.setBackground(Nv120.box(th.card2, Nv120.dp(a, 16), th.line, Nv120.dp(a, 1)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Nv120.dp(a, 8);
        c.setLayoutParams(lp);
        c.addView(Nv120.tv(a, title, 15.5f, th.fg, true));
        if (desc != null && desc.length() > 0) c.addView(Nv120.tv(a, desc, 13f, th.fg2, false));
        return c;
    }

    static void info(Activity a, LinearLayout c, Nv120.Th th, String s) {
        c.addView(Nv120.tv(a, s, 12.5f, th.fg2, false));
    }

    static LinearLayout btnRow(Activity a, LinearLayout c) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Nv120.dp(a, 8);
        c.addView(r, lp);
        return r;
    }

    /** Download / progress+cancel / delete buttons shared by the Beat and BTC cards. */
    static void modelButtons(final Activity a, LinearLayout c, final Nv120.Th th,
                             final String name, final boolean have, final boolean ready,
                             final long need, final long used, final boolean downloading,
                             final int pct, final Runnable onDownload, final Runnable onCancel,
                             final Runnable onDelete, final Runnable changed) {
        LinearLayout r = btnRow(a, c);
        if (downloading) {
            TextView pv = Nv120.tv(a, f("ai138_p", Math.max(0, pct)), 13.5f, th.fg, false);
            r.addView(pv, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView cancel = Nv120Pl.pill(a, th, t("ai138_cancel"), false);
            cancel.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { onCancel.run(); }
            });
            r.addView(cancel);
        } else if (have) {
            TextView del = Nv120Pl.pill(a, th, t("ai138_del"), false);
            del.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (Nv131Ai.running()) { NvUtil.toast(t("ai138_busy")); return; }
                Nv120Pl.confirm(a, f("ai262_del_q", name, Nv262AiToolsPure.exact(used)),
                        t("ai138_del"), new Runnable() { public void run() {
                            onDelete.run(); changed.run();
                        }});
            }});
            r.addView(del);
            if (!ready) {   // model present, shared engine missing: offer only the engine part
                TextView dl = Nv120Pl.pill(a, th, t("ai138_dl") + " · "
                        + Nv262AiToolsPure.shortSize(need), true);
                dl.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { onDownload.run(); }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
                lp.leftMargin = Nv120.dp(a, 8);
                r.addView(dl, lp);
            }
        } else {
            boolean busyOther = anyJob();
            TextView dl = Nv120Pl.pill(a, th, busyOther ? t("ai138_wait")
                    : t("ai138_dl") + " · " + Nv262AiToolsPure.shortSize(need), !busyOther);
            if (!busyOther) dl.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { onDownload.run(); }
            });
            r.addView(dl);
        }
    }

    static View beatCard(final Activity a, final Nv120.Th th, final int level, final Runnable changed) {
        final String name = Nv259BeatPure.MODEL_NAME[level];
        boolean have = Nv259Beat.modelFilePresent(a, level);
        boolean ready = Nv259Beat.ready(a, level);
        long need = Nv259Beat.needBytes(a, level);
        long used = Nv259Beat.installedBytes(a, level);
        LinearLayout c = card(a, th, name + (ready ? "  ·  " + t("ai138_have") : ""),
                t(level == 1 ? "ai262_beat1_d" : "ai262_beat2_d"));
        info(a, c, th, f("ai262_model_size",
                Nv262AiToolsPure.exact(Nv259BeatPure.MODEL_SIZE[level])));
        if (have) info(a, c, th, f("ai262_used", Nv262AiToolsPure.exact(used)));
        if (have && !ready) info(a, c, th, t("ai262_have_nort"));
        if (!ready) info(a, c, th, f(Nv138Ai.runtimeNeedBytes(a) > 0
                ? "ai262_need_rt" : "ai262_need", Nv262AiToolsPure.exact(need)));
        Nv259Beat.Job j = Nv259Beat.job;
        boolean dl = j != null && j.level == level;
        modelButtons(a, c, th, name, have, ready, need, used, dl, dl ? j.pct : 0,
                new Runnable() { public void run() {
                    Nv259Beat.download(a, level, new Nv259Beat.Cb() {
                        public void done(boolean ok) { changed.run(); }
                    });
                    changed.run();
                }},
                new Runnable() { public void run() {
                    Nv259Beat.Job jj = Nv259Beat.job;
                    if (jj != null) jj.cancel.set(true);
                }},
                new Runnable() { public void run() { Nv259Beat.delete(a, level); } },
                changed);
        return c;
    }

    static View btcCard(final Activity a, final Nv120.Th th, final Runnable changed) {
        final String name = Nv260BtcPure.MODEL_NAME;
        LinearLayout c = card(a, th, name + (Nv260Btc.ready(a) ? "  ·  " + t("ai138_have") : ""),
                t("ai262_btc_d"));
        if (!Nv260BtcPure.MODEL_PINNED) {
            info(a, c, th, t("btc260_na"));
            return c;
        }
        boolean have = Nv260Btc.modelFilePresent(a);
        boolean ready = Nv260Btc.ready(a);
        long need = Nv260Btc.needBytes(a);
        long used = Nv260Btc.installedBytes(a);
        info(a, c, th, f("ai262_model_size",
                Nv262AiToolsPure.exact(Nv260BtcPure.MODEL_SIZE)));
        if (have) info(a, c, th, f("ai262_used", Nv262AiToolsPure.exact(used)));
        if (have && !ready) info(a, c, th, t("ai262_have_nort"));
        if (!ready) info(a, c, th, f(Nv138Ai.runtimeNeedBytes(a) > 0
                ? "ai262_need_rt" : "ai262_need", Nv262AiToolsPure.exact(need)));
        modelButtons(a, c, th, name, have, ready, need, used,
                Nv260Btc.downloading(), Nv260Btc.downloadPct(),
                new Runnable() { public void run() {
                    Nv260Btc.download(a, new Nv260Btc.Cb() {
                        public void done(boolean ok) { changed.run(); }
                    });
                    changed.run();
                }},
                new Runnable() { public void run() { Nv260Btc.cancelDownload(); } },
                new Runnable() { public void run() { Nv260Btc.delete(a); } },
                changed);
        return c;
    }

    /** 264: Amura (Steam Audio) engine — only this device's ABI, exact size,
     *  Apache 2.0. Without it Audio 3D honestly falls back to Resonance. */
    static View amuraCard(final Activity a, final Nv120.Th th, final Runnable changed) {
        boolean have = Nv264Amura.filePresent(a);
        boolean ready = Nv264Amura.ready(a);
        long need = Nv264Amura.needBytes(a);
        long used = Nv264Amura.installedBytes(a);
        LinearLayout c = card(a, th, t("amu264_name") + (ready ? "  ·  " + t("ai138_have") : ""),
                Nv264Amura.supported() ? f("amu264_d", Nv264Amura.abiName()) : t("amu264_na"));
        if (!Nv264Amura.supported()) return c;
        info(a, c, th, f("amu264_size", Nv262AiToolsPure.exact(Nv264Amura.libSize())));
        if (have) info(a, c, th, f("ai262_used", Nv262AiToolsPure.exact(used)));
        if (Nv264Amura.bundled(a) && !have) {
            info(a, c, th, t("amu264_bundled"));
            return c;
        }
        if (!ready) {
            info(a, c, th, f("amu270_need", Nv262AiToolsPure.exact(need)));
            info(a, c, th, t("amu270_src"));
            String err = Nv264Amura.lastErrorText(a);   // 270: specific reason, tap Download = retry
            if (err != null) info(a, c, th, err);
        }
        if (Nv152A3d.amuraLoaded() && !have) info(a, c, th, t("amu264_loaded_note"));
        modelButtons(a, c, th, Nv264AmuraPure.NAME, have, ready, need, used,
                Nv264Amura.downloading(), Nv264Amura.downloadPct(),
                new Runnable() { public void run() {
                    Nv264Amura.download(a, new Nv264Amura.Cb() {
                        public void done(boolean ok) { changed.run(); }
                    });
                    changed.run();
                }},
                new Runnable() { public void run() { Nv264Amura.cancelDownload(); } },
                new Runnable() { public void run() { Nv264Amura.delete(a); } },
                changed);
        return c;
    }

    static View runtimeCard(final Activity a, final Nv120.Th th, final Runnable changed) {
        LinearLayout c = card(a, th, t("ai262_rt"), t("ai262_rt_d"));
        c.setLayoutParams(marginTop(a, 18));
        long need = Nv138Ai.runtimeNeedBytes(a);
        long used = Nv138Ai.runtimeInstalledBytes(a);
        int users = installedModelFiles(a);
        if (used > 0) info(a, c, th, f("ai262_used", Nv262AiToolsPure.exact(used)));
        else info(a, c, th, t("ai262_rt_none"));
        if (need > 0) info(a, c, th, f("ai262_need", Nv262AiToolsPure.exact(need)));
        if (users > 0) info(a, c, th, f("ai262_rt_used_by", users));
        LinearLayout r = btnRow(a, c);
        if (Nv262AiToolsPure.canDeleteRuntime(users, anyJob()) && used > 0) {
            TextView del = Nv120Pl.pill(a, th, t("ai138_del"), false);
            final long fUsed = used;
            del.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                if (Nv131Ai.running()) { NvUtil.toast(t("ai138_busy")); return; }
                Nv120Pl.confirm(a, f("ai262_rt_del_q", Nv262AiToolsPure.exact(fUsed)),
                        t("ai138_del"), new Runnable() { public void run() {
                            // re-check at tap time: a model may have appeared meanwhile
                            if (!Nv262AiToolsPure.canDeleteRuntime(
                                    installedModelFiles(a), anyJob())) {
                                NvUtil.toast(f("ai262_rt_used_by", installedModelFiles(a)));
                                changed.run();
                                return;
                            }
                            Nv138Ai.deleteRuntimeFiles(a);
                            changed.run();
                        }});
            }});
            r.addView(del);
        }
        return c;
    }

    static LinearLayout.LayoutParams marginTop(Activity a, int dp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Nv120.dp(a, dp);
        return lp;
    }
}
