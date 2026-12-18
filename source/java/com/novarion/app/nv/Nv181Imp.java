package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.text.InputType;
import android.util.Base64;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.23 r28 task 3: Import RECREATE for Galeri Template (r25 v2 rebuilt).
 * Paste a TikTok / CapCut / Alight Motion / YouTube / templateviral link (or pick an
 * Alight Motion XML file) -> the video is downloaded with the r25 downloader engine
 * (no-watermark source when exposed) -> Gemini analyses sampled frames in the
 * background (existing AI rules: login/quota check first, token -1 ONLY on a usable
 * plan, no charge on any failure) -> a video project opens with parts/timing, media
 * slots, texts and effects ready; the user pastes photo/video/music and exports.
 * Alight XML: layers/keyframes/text translated where feasible, no AI token used.
 * Honest fallbacks: download failure and Gemini failure are reported as such, and a
 * basic slot project (no AI charge) is still offered from duration/metadata.
 */
public final class Nv181Imp {
    private Nv181Imp() {}

    static {
        Nv105T.p("imp181_title", "Use a viral template with your own photos", "Pakai template viral dengan fotomu sendiri", "Utilise un modèle viral avec tes photos", "Használj virális sablont a saját fotóiddal", "バイラルテンプレートを自分の写真で", "用自己的照片套用熱門範本");
        Nv105T.p("imp181_s", "Paste a TikTok / CapCut / Alight Motion / YouTube template link. NovarioN downloads the video (no watermark when available), Gemini analyses it in the background (1 AI token, only charged on success), then the project opens with slots ready for your photo/video/music.",
                "Tempel tautan template TikTok / CapCut / Alight Motion / YouTube. NovarioN mengunduh videonya (tanpa watermark bila tersedia), Gemini menganalisis di latar belakang (1 token AI, hanya terpotong bila berhasil), lalu proyek terbuka dengan slot siap untuk foto/video/musikmu.",
                "Collez un lien TikTok / CapCut / Alight Motion / YouTube. Gemini analyse la vidéo (1 jeton IA, seulement en cas de succès).",
                "Illessz be TikTok / CapCut / Alight Motion / YouTube linket. A Gemini elemzi (1 AI-token, csak siker esetén).",
                "TikTok / CapCut / Alight Motion / YouTube リンクを貼ると、Gemini が解析します（成功時のみ AI トークン1）。",
                "貼上 TikTok / CapCut / Alight Motion / YouTube 連結，Gemini 會分析（成功才扣 1 個 AI 代幣）。");
        Nv105T.p("imp181_xml", "Pick Alight Motion XML file", "Pilih file XML Alight Motion", "Choisir un XML Alight Motion", "Alight Motion XML fájl", "Alight Motion XML を選択", "選擇 Alight Motion XML 檔");
        Nv105T.p("imp181_xml_s", "XML layers/keyframes/text are translated to slots where feasible (no AI token).",
                "Layer/keyframe/teks XML diterjemahkan jadi slot sebisa mungkin (tanpa token AI).",
                "Les calques XML sont traduits en emplacements (sans jeton IA).",
                "Az XML rétegek helyekké alakulnak (AI-token nélkül).",
                "XML のレイヤーをスロットに変換します（AI トークン不要）。",
                "XML 圖層會轉成插槽（不扣 AI 代幣）。");
        Nv105T.p("imp187_hint", "Paste a TikTok / CapCut / Alight link here", "Tempel tautan TikTok / CapCut / Alight di sini",
                "Colle un lien TikTok / CapCut / Alight ici", "Illessz be TikTok / CapCut / Alight linket ide",
                "TikTok / CapCut / Alight リンクをここに貼る", "在此貼上 TikTok / CapCut / Alight 連結");
        Nv105T.p("imp181_go", "Create template", "Buat template", "Créer le modèle", "Sablon készítése", "テンプレートを作成", "建立範本");
        Nv105T.p("imp181_dl", "Downloading the video…", "Mengunduh video…", "Téléchargement…", "Videó letöltése…", "動画をダウンロード中…", "下載影片中…");
        Nv105T.p("imp181_ai", "Gemini is analysing the edit…", "Gemini menganalisis editnya…", "Gemini analyse…", "Gemini elemzi…", "Gemini が解析中…", "Gemini 分析中…");
        Nv105T.p("imp181_done", "Imported — paste your photo/video/music into the slots, then export",
                "Terimpor — tempel foto/video/musikmu ke slot, lalu ekspor",
                "Importé — remplissez les emplacements puis exportez",
                "Importálva — töltsd ki a helyeket, majd exportálj",
                "インポート完了 — スロットに素材を入れて書き出し",
                "已匯入 — 將素材放入插槽後匯出");
        Nv105T.p("imp181_dl_fail", "Couldn't download that video (private, login-walled, or no direct source). No AI token was charged. A basic slot project from the link info was opened instead.",
                "Video itu tidak bisa diunduh (privat, butuh login, atau tidak ada sumber langsung). Token AI tidak terpotong. Proyek slot dasar dari info tautan dibuka sebagai gantinya.",
                "Téléchargement impossible. Aucun jeton IA débité.",
                "A videó nem tölthető le. Nem vontunk le AI-tokent.",
                "ダウンロードできませんでした。AI トークンは消費されていません。",
                "無法下載該影片，未扣除 AI 代幣。");
        Nv105T.p("imp181_ai_fail", "Gemini analysis failed, so no AI token was charged. A basic slot project from the video duration was opened instead.",
                "Analisis Gemini gagal, jadi token AI tidak terpotong. Proyek slot dasar dari durasi video dibuka sebagai gantinya.",
                "Analyse Gemini échouée, aucun jeton débité.",
                "A Gemini-elemzés sikertelen, nem vontunk le tokent.",
                "Gemini 解析に失敗したため、トークンは消費されていません。",
                "Gemini 分析失敗，未扣除代幣。");
        Nv105T.p("imp181_fail", "Import failed — try another link or file", "Impor gagal — coba tautan atau file lain", "Import échoué", "Importálás sikertelen", "インポートに失敗しました", "匯入失敗");
        Nv105T.p("imp181_bad", "Paste a valid template link first", "Tempel tautan template yang valid dulu", "Collez d'abord un lien valide", "Előbb illessz be érvényes linket", "有効なリンクを貼ってください", "請先貼上有效連結");
        Nv105T.p("imp186_open_fail", "Template was created and saved in Punyaku, but the project could not be opened — open it from Galeri Template > Punyaku",
                "Template berhasil dibuat dan tersimpan di Punyaku, tapi proyeknya tidak bisa dibuka — buka dari Galeri Template > Punyaku",
                "Modèle créé et enregistré, mais le projet n'a pas pu s'ouvrir", "A sablon elkészült, de a projekt nem nyílt meg",
                "テンプレートは作成されましたがプロジェクトを開けませんでした", "範本已建立並儲存，但專案無法開啟");
        Nv105T.p("imp186_slots", "%1$d media slots ready — pick a song, then tap a slot in Overlay to replace it with your photo/video",
                "%1$d slot media siap — pilih lagu, lalu ketuk slot di Overlay untuk menggantinya dengan foto/videomu",
                "%1$d emplacements prêts", "%1$d hely kész", "スロット %1$d 個の準備完了", "%1$d 個插槽已就緒");
        Nv105T.p("imp181_xml_bad", "That file doesn't look like an Alight Motion XML project", "File itu sepertinya bukan proyek XML Alight Motion", "Ce fichier n'est pas un XML Alight Motion", "Ez nem Alight Motion XML", "Alight Motion XML ではありません", "該檔案不是 Alight Motion XML");
    }
    static String t(String k) { return Nv105T.t(k); }

    /** r29: import progress stages (Nv185Pure ST_*), reported from the worker thread. */
    interface Stage { void on(int stage); }
    static void stage(Stage s, int st) { if (s != null) try { s.on(st); } catch (Throwable ignored) {} }

    // ============================================================ dialog
    public static void askImport(final Activity a) {
        if (a == null) return;
        Nv105T.p("imp185_s0", "Downloading video", "Mengunduh video", "Téléchargement", "Videó letöltése", "動画をダウンロード", "下載影片");
        Nv105T.p("imp185_s1", "Analysing cuts & beats", "Menganalisis potongan & beat", "Analyse des coupes", "Vágások elemzése", "カット解析", "分析剪接點");
        Nv105T.p("imp185_s2", "Gemini classifying slots", "Gemini mengklasifikasi slot", "Gemini classe les emplacements", "Gemini osztályoz", "Gemini 分類中", "Gemini 分類中");
        Nv105T.p("imp185_s3", "Building project", "Membuat proyek", "Création du projet", "Projekt készítése", "プロジェクト作成", "建立專案");
        final Nv120.Th th = Nv120.th(a);
        LinearLayout col = Nv120Pl.col(a);
        int p = Nv120.dp(a, 20);
        col.setPadding(p, Nv120.dp(a, 18), p, Nv120.dp(a, 18));
        col.addView(Nv120.tv(a, t("imp181_title"), 18, th.fg, true));
        col.addView(Nv120.tv(a, t("imp181_s"), 13, th.fg2, false));
        final EditText in = new EditText(a);
        in.setHint(t("imp187_hint"));   // r31 paste-link field
        in.setSingleLine(false); in.setMaxLines(3);
        in.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        in.setTextColor(Nv120.on(th.card)); in.setHintTextColor(Nv120.on2(th.card));
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(-1, -2);
        il.topMargin = Nv120.dp(a, 12);
        col.addView(in, il);
        final TextView status = Nv120.tv(a, "", 13, th.fg2, false);
        status.setPadding(0, Nv120.dp(a, 10), 0, 0);
        col.addView(status);
        // r29: animated progress — stage rows + percent + creeping/shimmering fill,
        // clearly alive even while a stage (download/Gemini) reports no numbers.
        final LinearLayout progBox = new LinearLayout(a);
        progBox.setOrientation(LinearLayout.VERTICAL);
        progBox.setVisibility(View.GONE);
        final TextView pctTv = Nv120.tv(a, "0%", 20, th.acc, true);
        progBox.addView(pctTv);
        final android.widget.FrameLayout track = new android.widget.FrameLayout(a);
        android.graphics.drawable.GradientDrawable trackBg = new android.graphics.drawable.GradientDrawable();
        trackBg.setCornerRadius(Nv120.dp(a, 6)); trackBg.setColor(th.card2);
        track.setBackground(trackBg);
        final View fill = new View(a);
        android.graphics.drawable.GradientDrawable fillBg = new android.graphics.drawable.GradientDrawable();
        fillBg.setCornerRadius(Nv120.dp(a, 6)); fillBg.setColor(th.acc);
        fill.setBackground(fillBg);
        fill.setPivotX(0f); fill.setScaleX(0f);
        track.addView(fill, new android.widget.FrameLayout.LayoutParams(-1, -1));
        final View shimmer = new View(a);
        shimmer.setBackgroundColor(0x59FFFFFF);
        track.addView(shimmer, new android.widget.FrameLayout.LayoutParams(Nv120.dp(a, 56), -1));
        LinearLayout.LayoutParams trl = new LinearLayout.LayoutParams(-1, Nv120.dp(a, 12));
        trl.topMargin = Nv120.dp(a, 6);
        progBox.addView(track, trl);
        final TextView[] stageRows = new TextView[4];
        for (int i = 0; i < 4; i++) {
            stageRows[i] = Nv120.tv(a, "\u25CB  " + t("imp185_s" + i), 13, th.fg2, false);
            stageRows[i].setPadding(0, Nv120.dp(a, 5), 0, 0);
            progBox.addView(stageRows[i]);
        }
        LinearLayout.LayoutParams bal = new LinearLayout.LayoutParams(-1, -2);
        bal.topMargin = Nv120.dp(a, 10);
        col.addView(progBox, bal);
        final int[] curStage = {0};
        final float[] shownPct = {0f}, targetPct = {0f};
        final boolean[] animOn = {false};
        final Runnable[] animTick = new Runnable[1];
        final TextView go = Nv181Dl.btn(a, th, t("imp181_go"), true);
        go.setTextSize(16);   // r31 templateviral-style flow: one big primary action
        go.setPadding(0, Nv120.dp(a, 14), 0, Nv120.dp(a, 14));
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, -2);
        gl.topMargin = Nv120.dp(a, 14);
        col.addView(go, gl);
        final TextView xml = Nv181Dl.btn(a, th, t("imp181_xml"), false);
        LinearLayout.LayoutParams xl = new LinearLayout.LayoutParams(-1, -2);
        xl.topMargin = Nv120.dp(a, 8);
        col.addView(xml, xl);
        TextView xs = Nv120.tv(a, t("imp181_xml_s"), 12, th.fg2, false);
        xs.setPadding(0, Nv120.dp(a, 8), 0, 0);
        col.addView(xs);
        final Dialog d = Nv120Pl.sheet(a, th, col);
        final boolean[] busy = {false};
        // r29 progress engine: creep toward the stage cap, shimmer sweep, dots.
        animTick[0] = new Runnable() { public void run() {
            if (!animOn[0]) return;
            shownPct[0] = Nv185Pure.creep(shownPct[0], targetPct[0]);
            fill.setScaleX(Math.max(0f, Math.min(1f, shownPct[0] / 100f)));
            pctTv.setText(Math.round(shownPct[0]) + "%");
            int tw = track.getWidth();
            if (tw > 0) {
                float ph = (android.os.SystemClock.uptimeMillis() % 1100) / 1100f;
                shimmer.setTranslationX(-Nv120.dp(a, 56) + ph * (tw + Nv120.dp(a, 56)));
                shimmer.setAlpha(0.25f + 0.45f * (float) Math.sin(ph * Math.PI));
            }
            String dots = new String[]{"", ".", "..", "..."}[(int) ((android.os.SystemClock.uptimeMillis() / 350) % 4)];
            status.setText(t("imp185_s" + Math.min(3, curStage[0])) + dots);
            NvUtil.MAIN.postDelayed(this, 90);
        }};
        final Runnable startProg = new Runnable() { public void run() {
            curStage[0] = 0; shownPct[0] = 0f;
            targetPct[0] = Nv185Pure.creepTarget(0);
            for (int i = 0; i < 4; i++) {
                stageRows[i].setText((i == 0 ? "\u25CF  " : "\u25CB  ") + t("imp185_s" + i));
                stageRows[i].setTextColor(i == 0 ? th.acc : th.fg2);
            }
            progBox.setVisibility(View.VISIBLE);
            if (!animOn[0]) { animOn[0] = true; NvUtil.MAIN.post(animTick[0]); }
        }};
        final int[] pendingStage = {0};
        final Runnable applyStage = new Runnable() { public void run() {
            int st = Math.max(curStage[0], Math.min(3, pendingStage[0]));
            curStage[0] = st;
            targetPct[0] = Math.max(targetPct[0], Nv185Pure.creepTarget(st));
            shownPct[0] = Math.max(shownPct[0], Nv185Pure.stageRange(st)[0]);
            for (int i = 0; i < 4; i++) {
                stageRows[i].setText((i < st ? "\u2713  " : i == st ? "\u25CF  " : "\u25CB  ") + t("imp185_s" + i));
                stageRows[i].setTextColor(i <= st ? th.acc : th.fg2);
            }
        }};
        final Stage stageCb = new Stage() { public void on(final int st) {
            NvUtil.MAIN.post(new Runnable() { public void run() { pendingStage[0] = st; applyStage.run(); } });
        }};
        go.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            if (busy[0]) return;
            final String url = Nv181Pure.cleanUrl(in.getText().toString());
            if (url.length() == 0 || Nv181Pure.site(url).length() == 0) { NvUtil.toast(t("imp181_bad")); return; }
        Nv105T.p("imp184_dsp", "Analysing cuts and beats on this phone\u2026", "Menganalisis potongan dan beat di HP ini\u2026", "Analyse des coupes et du rythme\u2026", "Vágások és ütem elemzése\u2026", "カットとビートを解析中\u2026", "正在分析剪接點與節拍\u2026");
        Nv105T.p("imp184_done", "New template created from that video \u2014 paste your photo/video/music into the slots, then export",
                "Template baru dibuat dari video itu \u2014 tempel foto/video/musikmu ke slot, lalu ekspor",
                "Nouveau modèle créé depuis cette vidéo", "Új sablon készült a videóból",
                "その動画から新しいテンプレートを作成しました", "已從該影片建立新範本");
        Nv105T.p("imp184_dsp_only", "New template created from on-device cut/beat analysis (Gemini was unavailable, so no AI token was charged) \u2014 paste your media into the slots",
                "Template baru dibuat dari analisis potongan/beat di perangkat (Gemini tidak tersedia, token AI tidak terpotong) \u2014 tempel mediamu ke slot",
                "Modèle créé par analyse locale, aucun jeton débité", "Helyi elemzéssel készült, nem vontunk le tokent",
                "端末内解析で作成しました（トークン未消費）", "已用裝置內分析建立（未扣代幣）");
        Nv105T.p("imp184_meta", "Preview video could not be downloaded, so a new template skeleton was made from the template info (clip count/duration, no AI token charged) \u2014 adjust the slots, then paste your media",
                "Video pratinjau tidak bisa diunduh, jadi kerangka template baru dibuat dari info template (jumlah klip/durasi, token AI tidak terpotong) \u2014 sesuaikan slotnya, lalu tempel mediamu",
                "Squelette créé depuis les infos du modèle, aucun jeton débité", "Váz készült a sablon adataiból, token nélkül",
                "テンプレート情報から骨組みを作成しました（トークン未消費）", "已依範本資訊建立骨架（未扣代幣）");
        Nv105T.p("imp184_dl_fail", "Couldn't download that video (private, login-walled, or no direct source), so no template was created. No AI token was charged. Try the CapCut template link or another public link.",
                "Video itu tidak bisa diunduh (privat, butuh login, atau tidak ada sumber langsung), jadi template tidak dibuat. Token AI tidak terpotong. Coba tautan template CapCut atau tautan publik lain.",
                "Téléchargement impossible, aucun modèle créé, aucun jeton débité.", "Nem tölthető le, nem készült sablon, nem vontunk le tokent.",
                "ダウンロードできず、テンプレートは作成されませんでした（トークン未消費）。", "無法下載，未建立範本，未扣代幣。");
        Nv105T.p("imp184_analyse_fail", "That video could not be analysed, so no template was created. No AI token was charged.",
                "Video itu tidak bisa dianalisis, jadi template tidak dibuat. Token AI tidak terpotong.",
                "Analyse impossible, aucun modèle créé, aucun jeton débité.", "Nem elemezhető, nem készült sablon, nem vontunk le tokent.",
                "解析できず、テンプレートは作成されませんでした（トークン未消費）。", "無法分析，未建立範本，未扣代幣。");
            busy[0] = true; go.setEnabled(false); xml.setEnabled(false);
            startProg.run();
            new Thread(new Runnable() { public void run() {
                final Outcome o = importLink(a, url, new Nv181Dl.Prog() {
                    public void on(final int pct, long done, long total) {
                        NvUtil.MAIN.post(new Runnable() { public void run() {
                            if (pct >= 0) targetPct[0] = Math.max(targetPct[0],
                                    Nv185Pure.overallPct(Nv185Pure.ST_DL, pct));
                        }});
                    }
                    public boolean cancelled() { return false; }
                }, stageCb);
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    busy[0] = false; go.setEnabled(true); xml.setEnabled(true);
                    animOn[0] = false; progBox.setVisibility(View.GONE); status.setText("");
                    finish(a, d, o);
                }});
            }}, "nv181-import").start();
        }});
        xml.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            if (busy[0]) return;
            Nv181Pick.pick(a, new Nv120List.Cb<Uri>() { public void on(final Uri u) {
                busy[0] = true; startProg.run();
                pendingStage[0] = Nv185Pure.ST_ANALYSE; applyStage.run();
                new Thread(new Runnable() { public void run() {
                    final Outcome o = importXml(a, u);
                    NvUtil.MAIN.post(new Runnable() { public void run() {
                        busy[0] = false; animOn[0] = false;
                        progBox.setVisibility(View.GONE); status.setText("");
                        finish(a, d, o);
                    }});
                }}, "nv181-xml").start();
            }});
        }});
        d.show();
    }

    static final class Outcome {
        JSONObject data; String name = "", src = "", url = "", msg = "";
        boolean ok;
    }

    static void finish(Activity a, Dialog d, Outcome o) {
        if (o == null || !o.ok || o.data == null) { NvUtil.toast(o != null && o.msg.length() > 0 ? o.msg : t("imp181_fail")); return; }
        Nv180Gal.saveLocal(o.name, o.src, o.url, o.data);
        // r30 task 3: open FIRST and check; failure keeps this dialog + honest toast
        int slots = o.data.optJSONArray("slots") == null ? 0 : o.data.optJSONArray("slots").length();
        boolean opened = false;
        try { opened = Nv138EdTpl.apply(a, o.data); } catch (Throwable e) { Log.w(NvCtx.TAG, "186 import open", e); }
        if (!opened) { NvUtil.toast(t("imp186_open_fail")); return; }
        Nv120Pl.dismiss(d);
        NvUtil.toast((o.msg.length() > 0 ? o.msg : t("imp181_done")) + " \u00B7 " + Nv105T.f("imp186_slots", slots));
    }

    // ============================================================ link import (blocking)
    static Outcome importLink(Activity a, String url, Nv181Dl.Prog prog, Stage onStage) {
        Outcome o = new Outcome();
        o.url = url;
        o.src = Nv181Pure.siteLabel(Nv181Pure.site(url));
        try {
            stage(onStage, Nv185Pure.ST_DL);
            Nv181Dl.Result r = Nv181Dl.resolve(url);
            o.src = Nv181Pure.siteLabel(r.site);
            o.name = Nv180Pure.importTitle(r.title, o.src);
            if (r.blob != null && Nv181Pure.looksAlightXml(r.blob)) {
                Nv181Pure.Plan plan = Nv181Pure.parseAlight(r.blob);
                if (plan.ok()) { stage(onStage, Nv185Pure.ST_PROJECT); o.data = buildData(plan, o.src, o.name); o.ok = true; o.msg = t("imp184_done"); return o; }
            }
            // r28: CapCut public metadata prior (clip count / duration / ratio).
            Nv184Pure.CapMeta meta = "capcut".equals(r.site) ? Nv184Pure.capcutMeta(r.blob) : new Nv184Pure.CapMeta();
            if (meta.title.length() > 0 && (r.title == null || r.title.length() == 0)) o.name = Nv180Pure.importTitle(meta.title, o.src);
            // r27 cookie fix kept: try every video format in order (no-watermark first).
            java.util.List<Nv181Pure.Fmt> tries = new java.util.ArrayList<Nv181Pure.Fmt>();
            for (Nv181Pure.Fmt f : r.formats) if ("video".equals(f.kind)) tries.add(f);
            if (tries.isEmpty()) for (Nv181Pure.Fmt f : r.formats) if (!"audio".equals(f.kind)) tries.add(f);
            File vid = null;
            for (Nv181Pure.Fmt f : tries) {
                try { vid = Nv181Dl.downloadToFile(a, f, 120L * 1024 * 1024, prog); break; }
                catch (Throwable e) { Log.w(NvCtx.TAG, "184 import download try", e); vid = null; }
            }
            if (vid == null) {
                // No preview video. A CapCut metadata skeleton is still a NEW template
                // (never an existing one offered for picking); otherwise honest failure.
                if (meta.clipCount > 1 && (meta.durMs > 0 || r.durMs > 0)) {
                    long d = meta.durMs > 0 ? meta.durMs : r.durMs;
                    Nv181Pure.Plan plan = skeletonPlan(meta, d);
                    stage(onStage, Nv185Pure.ST_PROJECT);
                    o.data = buildData(plan, o.src, o.name);
                    o.ok = true; o.msg = t("imp184_meta");
                    return o;
                }
                o.msg = t("imp184_dl_fail");
                return o;
            }
            long durMs = r.durMs > 0 ? r.durMs : meta.durMs;
            int[] wh = new int[2];
            long realDur = probe(vid, wh);
            if (realDur > 0) durMs = realDur;
            if (durMs <= 0) durMs = 15000;
            // ---- on-device DSP: cuts (frame-diff) + beats (audio onset) own the clock
            stage(onStage, Nv185Pure.ST_ANALYSE);
            Dsp dsp = analyse(vid, durMs);
            if (dsp == null || dsp.parts.isEmpty()) {
                try { vid.delete(); } catch (Throwable ignored) {}
                o.msg = t("imp184_analyse_fail");
                return o;
            }
            // reconcile with the CapCut clip-count prior when present
            if (meta.clipCount > 1) {
                List<Long> cuts = Nv184Pure.reconcile(dsp.cuts, meta.clipCount, durMs, dsp.beats.times);
                dsp.cuts = cuts;
                dsp.parts = Nv184Pure.partsFromCuts(cuts, durMs);
            }
            stage(onStage, Nv185Pure.ST_GEMINI);
            // ---- Gemini classifies semantics only; DSP times are never overridden
            Nv181Pure.Plan plan = geminiClassify(a, vid, durMs, wh, r.title, dsp);
            try { vid.delete(); } catch (Throwable ignored) {}
            boolean aiUsed = plan != null && plan.ok();
            if (!aiUsed) plan = dspPlan(dsp, durMs);
            plan.durMs = durMs;
            plan.parts.clear();
            plan.parts.addAll(dsp.parts);   // DSP parts win over anything Gemini said
            ensureSlots(plan, dsp);
            if (wh[0] > 0 && wh[1] > 0) plan.ratio = wh[0] > wh[1] * 1.2f ? 2 : Math.abs(wh[0] - wh[1]) < wh[0] * 0.15f ? 1 : 0;
            else if (Nv184Pure.ratioIndex(meta.ratio) >= 0) plan.ratio = Nv184Pure.ratioIndex(meta.ratio);
            stage(onStage, Nv185Pure.ST_PROJECT);
            o.data = buildData(plan, o.src, o.name);
            try {
                JSONObject imp = o.data.optJSONObject("imp");
                if (imp != null) {
                    imp.put("cuts", dsp.cuts.size());
                    imp.put("bpm", Math.round(dsp.beats.bpm));
                    imp.put("clips", meta.clipCount);
                    imp.put("ai", aiUsed);
                }
            } catch (Throwable ignored) {}
            o.ok = true;
            o.msg = t(aiUsed ? "imp184_done" : "imp184_dsp_only");
            return o;
        } catch (Throwable e) {
            Log.w(NvCtx.TAG, "184 import", e);
            o.msg = t("imp181_fail");
            return o;
        }
    }

    /** Metadata-only NEW template skeleton (equal slots from clip count/duration). */
    static Nv181Pure.Plan skeletonPlan(Nv184Pure.CapMeta meta, long durMs) {
        Nv181Pure.Plan p = new Nv181Pure.Plan();
        p.durMs = Math.max(3000L, Math.min(300000L, durMs));   // 297: satu bagian lagu maks 5 menit
        int n = Math.max(2, Math.min(24, meta.clipCount));
        long each = Math.max(200L, p.durMs / n);
        long acc = 0;
        for (int i = 0; i < n; i++) {
            long len = i == n - 1 ? Math.max(200L, p.durMs - acc) : each;
            p.parts.add(len);
            acc += len;
            Nv181Pure.Slot sl = new Nv181Pure.Slot();
            sl.kind = "photo"; sl.cx = 0.5f; sl.cy = 0.5f; sl.s = 1f; sl.layout = Nv187Pure.L_FULL; sl.motion = Nv187Pure.MO_ZOOM_IN;
            sl.startMs = acc - len; sl.endMs = acc;
            p.slots.add(sl);
        }
        int ri = Nv184Pure.ratioIndex(meta.ratio);
        p.ratio = ri >= 0 ? ri : 0;
        p.note = "capcut-metadata";
        return p;
    }

    /** DSP-only plan (Gemini unavailable/failed): slots at the detected timings. */
    static Nv181Pure.Plan dspPlan(Dsp dsp, long durMs) {
        Nv181Pure.Plan p = new Nv181Pure.Plan();
        p.durMs = durMs;
        p.note = "dsp";
        return p;
    }

    /** One replaceable slot per part, keeping Gemini's per-slot classification. */
    static void ensureSlots(Nv181Pure.Plan plan, Dsp dsp) {
        List<Nv181Pure.Slot> src = new ArrayList<Nv181Pure.Slot>(plan.slots);
        plan.slots.clear();
        long acc = 0;
        for (int i = 0; i < dsp.parts.size() && plan.slots.size() < 32; i++) {
            long len = dsp.parts.get(i);
            boolean classified = i < src.size();
            Nv181Pure.Slot sl = classified ? src.get(i) : new Nv181Pure.Slot();
            if ("music".equals(sl.kind)) sl.kind = "photo";
            if (!classified) {
                // r31 DSP-only slot: full-frame in source order (never a generic
                // collage), gentle alternating zoom, on-device grade guess.
                sl.layout = Nv187Pure.L_FULL;
                sl.motion = i % 2 == 0 ? Nv187Pure.MO_ZOOM_IN : Nv187Pure.MO_ZOOM_OUT;
                sl.grade = dsp.gradeAt(i);
                sl.cx = 0.5f; sl.cy = 0.5f; sl.s = 1f;
            }
            sl.startMs = acc;
            sl.endMs = acc + len;
            acc += len;
            plan.slots.add(sl);
            if (sl.text != null && sl.text.length() > 0 && !plan.texts.contains(sl.text)) plan.texts.add(sl.text);
        }
    }

    // ============================================================ on-device DSP
    static final class Dsp {
        List<Long> cuts = new ArrayList<Long>();
        List<Long> parts = new ArrayList<Long>();
        List<Integer> grades = new ArrayList<Integer>();   // r31 per-part grade guess
        Nv184Pure.Beats beats = new Nv184Pure.Beats();
        int gradeAt(int i) { return i >= 0 && i < grades.size() ? grades.get(i) : Nv187Pure.GR_NONE; }
    }

    /**
     * Cut detection: sample frames every 100 ms (max 90 s), 32x32 grayscale,
     * adjacent-frame difference -> Nv184Pure.detectCuts. Beat detection: decode the
     * audio track to PCM (MediaExtractor+MediaCodec), 20 ms RMS -> onset envelope
     * -> autocorrelation tempo/phase. Cuts snap to beats within 120 ms.
     */
    static Dsp analyse(File vid, long durMs) {
        try {
            long stepMs = 100;
            int n = (int) Math.max(2, Math.min(900, durMs / stepMs));
            List<int[]> frames = new ArrayList<int[]>();
            List<float[]> means = new ArrayList<float[]>();   // r31 mean RGB per sample
            MediaMetadataRetriever m = new MediaMetadataRetriever();
            int got = 0;
            try {
                m.setDataSource(vid.getAbsolutePath());
                for (int i = 0; i < n; i++) {
                    Bitmap bm = m.getFrameAtTime(i * stepMs * 1000L,
                            MediaMetadataRetriever.OPTION_CLOSEST);
                    if (bm == null) { frames.add(frames.isEmpty() ? new int[32 * 32] : frames.get(frames.size() - 1));
                        means.add(means.isEmpty() ? new float[3] : means.get(means.size() - 1)); continue; }
                    Bitmap sc = Bitmap.createScaledBitmap(bm, 32, 32, true);
                    if (sc != bm) bm.recycle();
                    int[] px = new int[32 * 32];
                    sc.getPixels(px, 0, 32, 0, 0, 32, 32);
                    sc.recycle();
                    int[] gray = new int[px.length];
                    long sr = 0, sg = 0, sb = 0;
                    for (int k = 0; k < px.length; k++) {
                        int c = px[k];
                        gray[k] = (int) (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c));
                        sr += Color.red(c); sg += Color.green(c); sb += Color.blue(c);
                    }
                    frames.add(gray);
                    means.add(new float[]{sr / (float) px.length, sg / (float) px.length, sb / (float) px.length});
                    got++;
                }
            } finally { try { m.release(); } catch (Throwable ignored) {} }
            if (got < 3) return null;
            Dsp dsp = new Dsp();
            // r31: adjacent-peak + reference-drift cuts (same-grade beat edits)
            dsp.cuts = Nv187Pure.detectCuts(frames, stepMs, durMs);
            dsp.beats = audioBeats(vid, durMs);
            if (dsp.beats.ok()) dsp.cuts = Nv184Pure.snapToBeats(dsp.cuts, dsp.beats.times, 120, durMs, 240);
            dsp.parts = Nv184Pure.partsFromCuts(dsp.cuts, durMs);
            long accG = 0;
            for (long len : dsp.parts) {
                int mid = (int) Math.min(means.size() - 1, Math.max(0, (accG + len / 2) / stepMs));
                float[] mn = means.isEmpty() ? new float[3] : means.get(mid);
                dsp.grades.add(Nv187Pure.gradeFromMean(mn[0], mn[1], mn[2]));
                accG += len;
            }
            return dsp;
        } catch (Throwable e) {
            Log.w(NvCtx.TAG, "184 dsp", e);
            return null;
        }
    }

    /** Decode audio to 20 ms RMS levels -> onset envelope -> beat grid. Best effort. */
    static Nv184Pure.Beats audioBeats(File vid, long durMs) {
        MediaExtractor ex = new MediaExtractor();
        MediaCodec codec = null;
        try {
            ex.setDataSource(vid.getAbsolutePath());
            int track = -1;
            MediaFormat fmt = null;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                MediaFormat f = ex.getTrackFormat(i);
                String mime = f.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) { track = i; fmt = f; break; }
            }
            if (track < 0 || fmt == null) return new Nv184Pure.Beats();
            ex.selectTrack(track);
            int sampleRate = fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)
                    ? fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE) : 44100;
            int channels = fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)
                    ? Math.max(1, fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)) : 1;
            codec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME));
            codec.configure(fmt, null, null, 0);
            codec.start();
            long hopMs = 20;
            int hopSamples = Math.max(1, (int) (sampleRate * hopMs / 1000));
            List<Float> rms = new ArrayList<Float>();
            double acc = 0; int accN = 0;
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            boolean inDone = false, outDone = false;
            long deadline = System.currentTimeMillis() + 60000;
            while (!outDone && System.currentTimeMillis() < deadline && rms.size() < 4500) {
                if (!inDone) {
                    int in = codec.dequeueInputBuffer(10000);
                    if (in >= 0) {
                        java.nio.ByteBuffer buf = codec.getInputBuffer(in);
                        int size = buf == null ? -1 : ex.readSampleData(buf, 0);
                        if (size < 0) {
                            codec.queueInputBuffer(in, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            inDone = true;
                        } else {
                            codec.queueInputBuffer(in, 0, size, ex.getSampleTime(), 0);
                            ex.advance();
                        }
                    }
                }
                int out = codec.dequeueOutputBuffer(info, 10000);
                if (out >= 0) {
                    java.nio.ByteBuffer buf = codec.getOutputBuffer(out);
                    if (buf != null && info.size > 0) {
                        buf.position(info.offset);
                        buf.limit(info.offset + info.size);
                        java.nio.ShortBuffer sb = buf.asShortBuffer();
                        int frames = sb.remaining() / channels;
                        for (int i = 0; i < frames; i++) {
                            double v = sb.get(i * channels) / 32768.0;
                            acc += v * v;
                            if (++accN >= hopSamples) {
                                rms.add((float) Math.sqrt(acc / accN));
                                acc = 0; accN = 0;
                                if (rms.size() >= 4500) break;
                            }
                        }
                    }
                    codec.releaseOutputBuffer(out, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outDone = true;
                }
            }
            if (rms.size() < 40) return new Nv184Pure.Beats();
            float[] levels = new float[rms.size()];
            for (int i = 0; i < levels.length; i++) levels[i] = rms.get(i);
            return Nv184Pure.detectBeats(Nv184Pure.onsetEnvelope(levels), hopMs, durMs);
        } catch (Throwable e) {
            Log.w(NvCtx.TAG, "184 beats", e);
            return new Nv184Pure.Beats();
        } finally {
            try { if (codec != null) { codec.stop(); codec.release(); } } catch (Throwable ignored) {}
            try { ex.release(); } catch (Throwable ignored) {}
        }
    }

    static Outcome importXml(Activity a, Uri u) {
        Outcome o = new Outcome();
        o.src = "Alight Motion"; o.url = "xml:" + u;
        try {
            String xml = readText(a, u, 4000000);
            if (!Nv181Pure.looksAlightXml(xml)) { o.msg = t("imp181_xml_bad"); return o; }
            Nv181Pure.Plan plan = Nv181Pure.parseAlight(xml);
            if (!plan.ok()) { o.msg = t("imp181_xml_bad"); return o; }
            o.name = Nv180Pure.importTitle("", o.src);
            o.data = buildData(plan, o.src, o.name);
            o.ok = true; o.msg = t("imp181_done");
            return o;
        } catch (Throwable e) {
            Log.w(NvCtx.TAG, "181 xml", e);
            o.msg = t("imp181_fail");
            return o;
        }
    }

    static String readText(Context c, Uri u, int cap) throws Exception {
        InputStream in = c.getContentResolver().openInputStream(u);
        if (in == null) return "";
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[16384]; int n;
        while ((n = in.read(buf)) > 0 && b.size() < cap) b.write(buf, 0, Math.min(n, cap - b.size()));
        in.close();
        return b.toString("UTF-8");
    }

    static long probe(File vid, int[] wh) {
        MediaMetadataRetriever m = new MediaMetadataRetriever();
        try {
            m.setDataSource(vid.getAbsolutePath());
            String d = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            String w = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);
            String h = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);
            if (w != null) wh[0] = Integer.parseInt(w);
            if (h != null) wh[1] = Integer.parseInt(h);
            return d == null ? 0 : Long.parseLong(d);
        } catch (Throwable e) { return 0; }
        finally { try { m.release(); } catch (Throwable ignored) {} }
    }

    // ============================================================ Gemini classification
    /**
     * Gemini classifies each DSP slot (kind/layout/animation/text/effects) from
     * timestamped contact sheets. It is told the exact DSP cut/beat times and must
     * not change them; the caller overwrites parts with the DSP parts regardless.
     * Quota/login rules are the app's: check first, commit (token -1) ONLY after a
     * usable classification parses; every failure returns null with no charge.
     */
    static Nv181Pure.Plan geminiClassify(Context c, File vid, long durMs, int[] wh, String title, Dsp dsp) {
        try {
            if (!Nv144AiNet.online(c)) { Nv144AiNet.init(); return null; }
            Nv142Ai.readConfig();
            if (!Nv142Ai.cfgEnabled || Nv142Ai.allExhausted()) return null;
            Nv144AiCount.Ticket tk = Nv143AiUse.check();
            if (!tk.allow) return null;
            List<String> sheets = contactSheets(vid, dsp);
            if (sheets.isEmpty()) return null;
            StringBuilder cuts = new StringBuilder();
            long acc = 0;
            for (int i = 0; i < dsp.parts.size(); i++) {
                if (i > 0) cuts.append(", ");
                cuts.append("slot ").append(i + 1).append(": ").append(acc)
                        .append("-").append(acc + dsp.parts.get(i)).append("ms")
                        .append(" (on-device grade guess ").append(dsp.gradeAt(i)).append(")");
                acc += dsp.parts.get(i);
            }
            JSONArray parts = new JSONArray();
            String prompt = "You are classifying the slots of a short template video so another user can recreate the edit with their own media in the NovarioN video editor. "
                    + "The attached contact sheet(s) show one frame per slot, labelled with its slot number and time. "
                    + "Slot timings were measured on-device and are EXACT - do not change, merge or split them: " + cuts + ". "
                    + "Video durationMs=" + durMs + ", size=" + wh[0] + "x" + wh[1]
                    + (dsp.beats.ok() ? ", music tempo about " + Math.round(dsp.beats.bpm) + " BPM" : "")
                    + ", title=\"" + (title == null ? "" : title.replace("\"", "'")) + "\". "
                    + "Reply with ONLY one JSON object, no prose: {\"ratio\":\"9:16|16:9|1:1\","
                    + "\"slots\":[{\"kind\":\"photo|video|text\",\"cx\":0..1,\"cy\":0..1,\"s\":0.15..1.1,\"rot\":degrees,"
                    + "\"layout\":\"full|letterbox|splitH|splitV|collage3|collage4|pip|center\","
                    + "\"motion\":\"none|zoomIn|zoomOut|panLeft|panRight|flash|shake|glitch\","
                    + "\"grade\":\"none|darkSepia|bw|vivid|warm|cool\","
                    + "\"transition\":\"cut|fade|zoom|slide|flash|glitch\","
                    + "\"anim\":\"fade|slideLeft|slideRight|rise|drop|zoomIn|zoomOut|spin|bounce|flash|glow|glitch|shake|none\","
                    + "\"text\":\"visible overlay text or empty\",\"textCx\":0..1,\"textCy\":0..1,\"label\":\"slot purpose\"}],"
                    + "\"texts\":[\"visible overlay texts\"],\"effects\":[\"glow|stars|clouds|sunlight|water|glitch|shake\"],"
                    + "\"note\":\"one short sentence\"}. "
                    + "Return exactly " + dsp.parts.size() + " slots, in order. cx/cy = media centre as fraction of frame, "
                    + "s = media width as fraction of the shorter side. layout = how media fills the frame in that slot "
                    + "(full = one media covers the whole frame; splitH/splitV = two media stacked/side by side; "
                    + "collage3/collage4 = grid of media; pip = full media + small inset; center = one framed tile; "
                    + "letterbox = media band with black bars). motion = camera/media movement during the slot. "
                    + "grade = colour look. transition = how this slot enters from the previous one. "
                    + "textCx/textCy = overlay text centre. Map every field to the nearest listed value; "
                    + "judge layout from the frame itself, not from the title. Early slots of beat edits often "
                    + "build a collage tile by tile (collage3/collage4/pip) before switching to full-frame "
                    + "flash/zoom/shake slots — classify each slot as shown. Never suggest using an existing template.";
            parts.put(new JSONObject().put("text", prompt));
            for (String f : sheets) {
                parts.put(new JSONObject().put("inlineData",
                        new JSONObject().put("mimeType", "image/jpeg").put("data", f)));
            }
            List<JSONObject> conv = new ArrayList<JSONObject>();
            conv.add(new JSONObject().put("role", "user").put("parts", parts));
            // r31 research: DSP owns timing (Gemini video is ~1 fps and misses
            // sub-second cuts); Gemini only semantics, constrained by a JSON
            // responseSchema into NovarioN enums. Never gemini-2.5-pro (Nova rule;
            // model choice stays in Nv142Ai config). Schema rejected -> one plain
            // retry; token commits only on a usable classification either way.
            Nv181Pure.Plan plan = null;
            for (int attempt = 0; attempt < 2 && plan == null; attempt++) {
                JSONObject body = Nv142AiCore.body(
                        "You classify template video slots and answer with strict JSON only.", conv, null);
                JSONObject gc = new JSONObject().put("temperature", 0.2).put("maxOutputTokens", 8192);
                if (attempt == 0) {
                    gc.put("responseMimeType", "application/json");
                    gc.put("responseSchema", slotSchema187());
                }
                body.put("generationConfig", gc);
                JSONObject r = Nv142Ai.generate(c, body, true);
                if (Nv142AiCore.classify(r) != Nv142AiCore.E_OK) continue;
                String ans = Nv143AiPure.answer(r, Nv143AiPure.isGemma(r.optString("_model", null)));
                if (ans == null) continue;
                Nv181Pure.Plan p = Nv181Pure.parsePlan(ans, durMs);
                // validate: usable slots, timestamps clamped in-range, DSP times win later
                if (!p.ok() || p.slots.isEmpty()) continue;
                for (Nv181Pure.Slot sl : p.slots) {
                    sl.startMs = Math.max(0, Math.min(durMs, sl.startMs));
                    sl.endMs = Math.max(sl.startMs, Math.min(durMs, sl.endMs));
                }
                plan = p;
            }
            if (plan == null) return null;
            Nv143AiUse.commit(tk);   // usable classification: token -1, only now
            return plan;
        } catch (Throwable e) {
            Log.w(NvCtx.TAG, "184 gemini", e);
            return null;
        }
    }

    /** r31: Gemini responseSchema constraining classification to NovarioN enums. */
    static JSONObject slotSchema187() throws Exception {
        JSONObject slot = new JSONObject().put("type", "OBJECT");
        JSONObject sp = new JSONObject();
        sp.put("kind", enum187("photo", "video", "text"));
        sp.put("layout", enum187("full", "letterbox", "splitH", "splitV", "collage3", "collage4", "pip", "center"));
        sp.put("motion", enum187("none", "zoomIn", "zoomOut", "panLeft", "panRight", "flash", "shake", "glitch"));
        sp.put("grade", enum187("none", "darkSepia", "bw", "vivid", "warm", "cool"));
        sp.put("transition", enum187("cut", "fade", "zoom", "slide", "flash", "glitch"));
        sp.put("anim", new JSONObject().put("type", "STRING"));
        sp.put("cx", new JSONObject().put("type", "NUMBER"));
        sp.put("cy", new JSONObject().put("type", "NUMBER"));
        sp.put("s", new JSONObject().put("type", "NUMBER"));
        sp.put("rot", new JSONObject().put("type", "NUMBER"));
        sp.put("text", new JSONObject().put("type", "STRING"));
        sp.put("textCx", new JSONObject().put("type", "NUMBER"));
        sp.put("textCy", new JSONObject().put("type", "NUMBER"));
        sp.put("label", new JSONObject().put("type", "STRING"));
        slot.put("properties", sp);
        slot.put("required", new JSONArray().put("kind").put("layout").put("motion").put("grade").put("transition"));
        JSONObject root = new JSONObject().put("type", "OBJECT");
        JSONObject rp = new JSONObject();
        rp.put("ratio", enum187("9:16", "16:9", "1:1"));
        rp.put("slots", new JSONObject().put("type", "ARRAY").put("items", slot));
        rp.put("texts", new JSONObject().put("type", "ARRAY")
                .put("items", new JSONObject().put("type", "STRING")));
        rp.put("effects", new JSONObject().put("type", "ARRAY")
                .put("items", new JSONObject().put("type", "STRING")));
        rp.put("note", new JSONObject().put("type", "STRING"));
        root.put("properties", rp);
        root.put("required", new JSONArray().put("slots"));
        return root;
    }

    static JSONObject enum187(String... vals) throws Exception {
        JSONArray a = new JSONArray();
        for (String v : vals) a.put(v);
        return new JSONObject().put("type", "STRING").put("enum", a);
    }

    /**
     * Timestamped contact sheets: one labelled frame per slot (midpoint), 3 columns,
     * max 12 slots per sheet, JPEG base64. Labels burn slot number + start time in.
     */
    static List<String> contactSheets(File vid, Dsp dsp) {
        List<String> out = new ArrayList<String>();
        MediaMetadataRetriever m = new MediaMetadataRetriever();
        try {
            m.setDataSource(vid.getAbsolutePath());
            int total = dsp.parts.size();
            long[] starts = new long[total];
            long acc = 0;
            for (int i = 0; i < total; i++) { starts[i] = acc; acc += dsp.parts.get(i); }
            for (int base = 0; base < total && out.size() < 4; base += 12) {   // r31: up to 48 slots classified
                int count = Math.min(12, total - base);
                int cols = 3, rows = (count + cols - 1) / cols;
                int cellW = 240, cellH = 320, labelH = 34;
                Bitmap sheet = Bitmap.createBitmap(cols * cellW, rows * (cellH + labelH),
                        Bitmap.Config.ARGB_8888);
                Canvas cv = new Canvas(sheet);
                cv.drawColor(Color.BLACK);
                Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
                paint.setColor(Color.WHITE);
                paint.setTextSize(26f);
                for (int k = 0; k < count; k++) {
                    int idx = base + k;
                    // r31: 75% into the slot — collage builds are complete there,
                    // the midpoint can still show a half-built layout
                    long midUs = (starts[idx] + dsp.parts.get(idx) * 3 / 4) * 1000L;
                    Bitmap bm = m.getFrameAtTime(midUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                    int x = (k % cols) * cellW, y = (k / cols) * (cellH + labelH);
                    if (bm != null) {
                        // r31: preserve aspect (letterbox in cell) so Gemini judges
                        // the real layout, not a stretched one
                        float bs = Math.min(cellW / (float) Math.max(1, bm.getWidth()),
                                cellH / (float) Math.max(1, bm.getHeight()));
                        int dw = Math.max(1, Math.round(bm.getWidth() * bs));
                        int dh = Math.max(1, Math.round(bm.getHeight() * bs));
                        Bitmap sc = Bitmap.createScaledBitmap(bm, dw, dh, true);
                        if (sc != bm) bm.recycle();
                        cv.drawBitmap(sc, x + (cellW - dw) / 2f, y + (cellH - dh) / 2f, null);
                        sc.recycle();
                    }
                    cv.drawText("#" + (idx + 1) + " " + (starts[idx] / 1000.0) + "s",
                            x + 8, y + cellH + 26, paint);
                }
                ByteArrayOutputStream b = new ByteArrayOutputStream();
                sheet.compress(Bitmap.CompressFormat.JPEG, 72, b);
                sheet.recycle();
                out.add(Base64.encodeToString(b.toByteArray(), Base64.NO_WRAP));
            }
        } catch (Throwable e) { Log.w(NvCtx.TAG, "184 sheets", e); }
        finally { try { m.release(); } catch (Throwable ignored) {} }
        return out;
    }

    // ============================================================ plan -> editor template data
    /**
     * Editor template structure (same shape as gallery templates): parts = song slots
     * with timing, slots = layer positions/size/rotation/animation for the user's own
     * photo/video, texts kept as the lyric/custom text seed, effects mapped to fx flags.
     */
    public static JSONObject buildData(Nv181Pure.Plan plan, String src, String title) throws Exception {
        // r30 task 3 (root cause): cuts are NOT song parts. The old data made one
        // song part per cut (often < 5 s, below the editor minimum, capped at 5),
        // so after picking a song the project looked empty / nothing happened.
        // Now: ONE song part for the whole template; cuts become timed slots.
        JSONArray ps = new JSONArray();
        ps.put(new JSONObject().put("len", Nv186Pure.importPartLen(plan.durMs)));
        JSONArray slots = new JSONArray();
        for (Nv181Pure.Slot sl : plan.slots) {
            if ("music".equals(sl.kind)) continue;
            long[] win = Nv186Pure.slotWindow(sl.startMs, sl.endMs > sl.startMs ? sl.endMs : plan.durMs, Math.max(1000, plan.durMs));
            JSONObject o = new JSONObject()
                    .put("cx", sl.cx).put("cy", sl.cy).put("s", sl.s).put("rot", sl.rot)
                    .put("t0", win[0]).put("t1", win[1])
                    .put("kind", sl.kind == null ? "photo" : sl.kind)
                    .put("text", sl.text == null ? "" : sl.text)
                    .put("layout", Nv187Pure.normLayout(sl.layout))
                    .put("motion", Nv187Pure.normMotion(sl.motion))
                    .put("grade", Nv187Pure.normGrade(sl.grade))
                    .put("trans", Nv187Pure.normTrans(sl.trans))
                    .put("textCx", sl.textCx).put("textCy", sl.textCy);
            if (sl.anim >= 0) {
                // layer animation set shape used by Nv131Anim.Set via Nv132Json reflection
                o.put("an", new JSONObject()
                        .put("list", new JSONArray().put(new JSONObject().put("kind", 0).put("type", sl.anim)))
                        .put("dur", new JSONArray().put(1000).put(1000).put(2000)));
            }
            slots.put(o);
        }
        if (slots.length() == 0) {
            long d = Math.max(1000, plan.durMs);
            // r31: no generic collage fallback — full-frame slots in order
            slots.put(new JSONObject().put("cx", 0.5).put("cy", 0.5).put("s", 1).put("rot", 0)
                    .put("t0", 0).put("t1", d / 2).put("kind", "photo").put("text", "")
                    .put("layout", Nv187Pure.L_FULL).put("motion", Nv187Pure.MO_ZOOM_IN));
            slots.put(new JSONObject().put("cx", 0.5).put("cy", 0.5).put("s", 1).put("rot", 0)
                    .put("t0", d / 2).put("t1", d).put("kind", "photo").put("text", "")
                    .put("layout", Nv187Pure.L_FULL).put("motion", Nv187Pure.MO_ZOOM_OUT));
        }
        JSONObject st = new JSONObject();
        st.put("ratio", plan.ratio);   // editor field (r24 wrote "size": wrong field + inverted value)
        if (!plan.texts.isEmpty()) st.put("custom", joinTexts(plan.texts));
        // effects -> Nv122Fx flags (stars0 glow1 shatter2 clouds3 sun4 water5)
        boolean[] on = new boolean[6];
        for (String e : plan.effects) {
            if (e.contains("star")) on[0] = true;
            else if (e.contains("glow")) on[1] = true;
            else if (e.contains("shatter")) on[2] = true;
            else if (e.contains("cloud")) on[3] = true;
            else if (e.contains("sun")) on[4] = true;
            else if (e.contains("water")) on[5] = true;
        }
        JSONArray onA = new JSONArray();
        for (boolean b : on) onA.put(b);
        st.put("fx", new JSONObject().put("on", onA));
        JSONObject j = new JSONObject();
        j.put("v", 1); j.put("look", 1); j.put("st", st);
        j.put("parts", ps); j.put("slots", slots);
        j.put("dur", plan.durMs);
        j.put("imp", new JSONObject().put("src", src).put("title", title == null ? "" : title)
                .put("note", plan.note == null ? "" : plan.note));
        return j;
    }

    static String joinTexts(List<String> texts) {
        StringBuilder b = new StringBuilder();
        for (String s : texts) {
            if (b.length() > 0) b.append('\n');
            b.append(s);
            if (b.length() > 300) break;
        }
        return b.toString();
    }

}
