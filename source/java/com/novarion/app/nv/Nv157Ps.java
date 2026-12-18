package com.novarion.app.nv;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import java.io.File;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * r6-ps item 5 (UI + export glue): the "Poster hidup" toggle is gone, motion is always on. One format row:
 * Live Photo (default for new posters) / MP4 / GIF / Gambar diam (PNG / JPG chips only under Gambar diam).
 * Old saved posters: live=false -> Gambar diam, live=true -> old liveFmt. Live Photo = Android Motion Photo written by Nv157Mp (worker mp).
 * MP4 + Live Photo get the poster song's audio (same fetch/decode path as the video editor) when obtainable, else silent + toast.
 */
public final class Nv157Ps {
    private Nv157Ps() {}
    static final String TAG = "Nv157Ps";
    static boolean inited;

    static void init() {
        if (inited) return;
        inited = true;
        Nv105T.p("ps157_still", "Still image", "Gambar diam", "Image fixe", "Állókép", "静止画", "靜態圖片");
        Nv105T.p("ps157_live_s", "Live Photo = a photo that moves, with the song's sound, in Google Photos, Gallery and WhatsApp. Apps without Live Photo support show the still picture.",
                "Live Photo = foto yang bergerak, dengan suara lagu, di Google Foto, Galeri, dan WhatsApp. Aplikasi yang belum mendukung Live Photo menampilkan gambar diamnya.",
                "Live Photo = une photo qui bouge, avec le son de la chanson, dans Google Photos, la Galerie et WhatsApp. Les applis sans Live Photo affichent l’image fixe.",
                "Live Photo = mozgó fotó a dal hangjával a Google Fotókban, a Galériában és a WhatsAppban. A Live Photót nem ismerő appok az állóképet mutatják.",
                "Live Photo = Google フォト、ギャラリー、WhatsApp で曲の音付きで動く写真。Live Photo に対応していないアプリでは静止画が表示されます。",
                "Live Photo = 在 Google 相簿、圖庫和 WhatsApp 中會動、帶有歌曲聲音的照片。不支援 Live Photo 的應用程式會顯示靜態圖片。");
        Nv105T.p("ps157_mp4_s", "MP4 = looping video with the song's sound.", "MP4 = video berulang dengan suara lagu.", "MP4 = vidéo en boucle avec le son de la chanson.",
                "MP4 = ismétlődő videó a dal hangjával.", "MP4 = 曲の音付きのループ動画。", "MP4 = 帶有歌曲聲音的循環影片。");
        Nv105T.p("ps157_gif_s", "GIF = small looping animation without sound.", "GIF = animasi berulang kecil tanpa suara.", "GIF = petite animation en boucle, sans son.",
                "GIF = kis, ismétlődő animáció hang nélkül.", "GIF = 音なしの小さなループアニメ。", "GIF = 無聲的小型循環動畫。");
        Nv105T.p("ps157_fail", "Couldn't make the Live Photo — saved as MP4 instead", "Live Photo gagal dibuat — disimpan sebagai MP4",
                "Impossible de créer la Live Photo — enregistrée en MP4", "Nem sikerült Live Photót készíteni — MP4-ként mentve",
                "Live Photo を作成できませんでした — MP4 で保存しました", "無法製作 Live Photo — 已改存為 MP4");
        Nv105T.p("ps157_noaudio", "The song's audio isn't available — saved without sound", "Audio lagu tidak tersedia — disimpan tanpa suara",
                "Le son de la chanson n’est pas disponible — enregistré sans son", "A dal hangja nem érhető el — hang nélkül mentve",
                "曲の音声を取得できません — 音なしで保存しました", "無法取得歌曲音訊 — 已存成無聲版本");
    }

    static String t(String k) { return Nv105T.t(k); }

    /** After a saved project was loaded (j = its JSON): map old live/liveFmt when the project predates r6; motion always on. */
    static void restored(Nv131PosterR.Ps st, org.json.JSONObject j) {
        if (j != null && !j.has("ofmt")) st.ofmt = Nv157PsPure.legacy(st.live, st.liveFmt);
        st.ofmt = Nv157PsPure.norm(st.ofmt);
        st.live = true;
    }

    /** Format row (+ loop length or PNG/JPG) in the Efek tab. Replaces the old "Poster hidup" toggle + its two chip sets. */
    static void fmtUi(final Nv131Poster ed, LinearLayout panel) {
        init();
        final Nv131PosterR.Ps st = ed.st;
        st.live = true;
        final int f = Nv157PsPure.norm(st.ofmt);
        panel.addView(ed.ui.note(Nv131Poster.t("po131_fmt")));
        LinearLayout fr = ed.ui.row(panel);
        String[] names = {"Live Photo", "MP4", "GIF", t("ps157_still")};
        for (int i = 0; i < names.length; i++) {
            final int k = i;
            ed.ui.chip(fr, names[i], f == i, new View.OnClickListener() { public void onClick(View v) { st.ofmt = k; ed.rebuildPanel(); } });
        }
        if (f == Nv157PsPure.F_LIVE) panel.addView(ed.ui.note(t("ps157_live_s")));
        else if (f == Nv157PsPure.F_MP4) panel.addView(ed.ui.note(t("ps157_mp4_s")));
        else if (f == Nv157PsPure.F_GIF) panel.addView(ed.ui.note(t("ps157_gif_s")));
        if (Nv157PsPure.moving(f)) {
            panel.addView(ed.ui.note(Nv131Poster.t("po131_len")));
            LinearLayout dr = ed.ui.row(panel);
            for (final int s : new int[]{4, 6, 10}) ed.ui.chip(dr, s + " s", st.liveSec == s, new View.OnClickListener() { public void onClick(View v) { st.liveSec = s; ed.rebuildPanel(); } });
        } else {
            LinearLayout pr = ed.ui.row(panel);
            ed.ui.chip(pr, "PNG", st.stillFmt == 0, new View.OnClickListener() { public void onClick(View v) { st.stillFmt = 0; ed.rebuildPanel(); } });
            ed.ui.chip(pr, "JPG", st.stillFmt == 1, new View.OnClickListener() { public void onClick(View v) { st.stillFmt = 1; ed.rebuildPanel(); } });
        }
    }

    /**
     * Worker thread. PCM of the poster song (the quote's song, else the first) for lenMs, or null (no audio obtainable / cancelled).
     * Same source logic as the video editor (Nv122): phone songs from the device, others from the download cache or a temporary download.
     */
    static Nv121Audio.Pcm audio(Context ac, Nv131PosterR.Ps s, long lenMs, AtomicBoolean cx, final Nv121Export.Prog prog) {
        try {
            if (s.songs.isEmpty()) return null;
            Nv131PosterR.PSong ps = s.songs.get(Math.max(0, Math.min(s.quoteSong, s.songs.size() - 1)));
            String id = ps.s.id;
            if (id == null || id.length() == 0) return null;
            Nv121Audio.Prog pg = new Nv121Audio.Prog() { public void on(int p) { if (prog != null) prog.on(Math.max(0, Math.min(3, p * 3 / 100))); } };
            File f = Nv153Loc.isDevice(id) ? Nv153Loc.projectFile(ac, id, pg, cx) : Nv121Audio.fetch(ac, id, pg, cx);
            if (f == null || cx.get()) return null;
            Nv121Lrc.Lyrics L = ps.L;
            long[] tt = null; String[] tx = null; boolean synced = false;
            if (L != null && !L.empty() && L.synced && !L.estimated) {
                int n = L.lines.size(); tt = new long[n]; tx = new String[n];
                for (int i = 0; i < n; i++) { tt[i] = L.lines.get(i).t; tx[i] = L.lines.get(i).text; }
                synced = true;
            }
            String q = s.quote ? s.quoteText : null;
            long start = Nv157PsPure.audioStart(tt, tx, synced, q, ps.s.dur > 0 ? ps.s.dur * 1000L : 0, lenMs);
            Nv121Audio.Pcm p = Nv121Audio.segment(f, start, start + lenMs, cx);
            if (p == null || p.data == null || p.data.length < p.rate / 2) return null;   // < 0.25 s of sound -> treat as none
            return p;
        } catch (Throwable e) {
            android.util.Log.w(TAG, "poster audio", e);
            return null;
        }
    }
}
