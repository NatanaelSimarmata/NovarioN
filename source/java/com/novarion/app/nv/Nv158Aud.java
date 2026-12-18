package com.novarion.app.nv;

import android.content.Context;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.io.File;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * NovarioN Truth Final r7 item 17 (worker aud) — video editor Audio panel:
 *  (a) "Smart Auto Mix" card directly under Crossfade: automatic level/tempo-aware transitions between song
 *      segments. Tempo/BPM analysis reuses the player's Smart AutoMix maths (Nv149MixPure Feat/Track/analyse,
 *      similarTempo, gains curves); the plan maths is Nv158AudPure. On/off + strength, default OFF.
 *  (b) "Nyanyian dulu, musik menyusul" (vocals first, music joins later) under the instrumental options of each
 *      part: singing alone, then the music fades in at the user-chosen second (default 15 s, proportionally
 *      clamped on short segments). Uses a stem separated from the same recording (AI pack instrumental, vocal =
 *      original - instrumental; labelled centre fallback like Trimmer 2). An external official/synced
 *      instrumental is never subtracted (that would fake it). 189-a (r33, Nova F: vocals+music
 *      together): the centre fallback now takes vocals DIRECTLY from the centre channel
 *      (Nv189APure.centreVocals) — original-minus-centre-instrumental inverted the stereo sides
 *      back in as audible music. When no stem can be made, preview/export wait/stop honestly
 *      (card says so + Coba lagi); the original is never substituted silently.
 * Preview, template prefetch and export all render through mix() below, so they match. With both features off
 * mix() delegates to Nv138Xfade.mix unchanged. Saved state: Smart in St.aud, vocals-first in Snd.vf/vfSec —
 * both reflection-JSON (Nv132Json), missing in old projects = defaults (off / 15 s).
 */
final class Nv158Aud {
    private Nv158Aud() {}
    static final String TAG = "Nv158Aud";

    static {
        Nv105T.p("aud158_smart_t", "Smart Auto Mix", "Smart Auto Mix", "Smart Auto Mix", "Smart Auto Mix", "Smart Auto Mix", "Smart Auto Mix");
        Nv105T.p("aud158_smart_s", "Segments blend automatically: level and tempo are matched at every change",
                "Bagian lagu menyatu otomatis: volume dan tempo diselaraskan setiap pergantian",
                "Les segments se fondent automatiquement : niveau et tempo sont harmonisés à chaque changement",
                "A részek automatikusan összeolvadnak: hangerő és tempó minden váltásnál illeszkedik",
                "セグメントが自動でなじみます：切り替わりごとに音量とテンポを合わせます",
                "段落自動融合：每次切換都匹配音量與速度");
        Nv105T.p("aud158_smart_strength", "Strength %1$d%%", "Kekuatan %1$d%%", "Intensité %1$d %%", "Erősség %1$d%%", "強さ %1$d%%", "強度 %1$d%%");
        Nv105T.p("aud158_smart_note", "Works between parts (2 or more). Longer blends when tempos match; a quiet part and a loud part meet in the middle.",
                "Bekerja antar bagian (2 atau lebih). Menyatu lebih panjang bila tempo cocok; bagian pelan dan keras bertemu di tengah.",
                "Fonctionne entre les segments (2 ou plus). Fondu plus long si les tempos correspondent ; un segment calme et un segment fort se rejoignent au milieu.",
                "Részek között működik (2 vagy több). Hosszabb átmenet, ha a tempó illik; halk és hangos rész középen találkozik.",
                "パート間（2つ以上）で働きます。テンポが合うと長くなじみ、静かな部分と大きな部分は中間で出会います。",
                "在段落之間作用（2 段以上）。速度相符時融合更長；安靜與響亮的段落在中間相遇。");
        Nv105T.p("aud158_vf_t", "Vocals first, music joins later", "Nyanyian dulu, musik menyusul",
                "La voix d'abord, la musique ensuite", "Előbb az ének, aztán a zene", "歌が先、音楽は後から", "先唱歌，音樂隨後加入");
        Nv105T.p("aud158_vf_s", "Singing alone first, then the music fades in smoothly at the second you choose.",
                "Nyanyian saja dulu, lalu musik masuk pelan-pelan di detik yang kamu pilih.",
                "Le chant seul d'abord, puis la musique entre en douceur à la seconde choisie.",
                "Előbb csak az ének szól, majd a zene finoman belép a választott másodpercben.",
                "まず歌だけが流れ、選んだ秒で音楽がなめらかに入ります。",
                "先只有歌聲，音樂再於你選的秒數緩緩加入。");
        Nv105T.p("aud158_vf_sec", "Music enters at second %1$d", "Musik masuk di detik %1$d", "La musique entre à la seconde %1$d",
                "A zene a(z) %1$d. másodpercben lép be", "音楽は %1$d 秒で入ります", "音樂在第 %1$d 秒加入");
        Nv105T.p("aud158_vf_clamped", "This part is shorter, so the music enters at %1$s instead.",
                "Bagian ini lebih pendek, jadi musik masuk di %1$s.",
                "Ce segment est plus court, la musique entre donc à %1$s.",
                "Ez a rész rövidebb, ezért a zene %1$s-nél lép be.",
                "このパートは短いため、音楽は %1$s で入ります。",
                "此段較短，音樂改在 %1$s 加入。");
        Nv105T.p("aud158_vf_wait", "Preparing the vocal and music stems…", "Menyiapkan stem vokal & musik…",
                "Préparation des pistes voix et musique…", "Ének- és zenestem előkészítése…", "ボーカルと音楽のステムを準備中…", "正在準備人聲與音樂分軌…");
        Nv105T.p("aud158_vf_src_ai", "Source: vocals separated by AI on the phone", "Sumber: vokal dipisahkan AI di HP",
                "Source : voix séparée par l'IA sur le téléphone", "Forrás: ének MI-vel elválasztva a telefonon",
                "ソース：スマホの AI で分離したボーカル", "來源：在手機上以 AI 分離的人聲");
        Nv105T.p("aud158_vf_src_centre", "Source: vocals separated on the phone (less clean) — download the AI tools for a cleaner result",
                "Sumber: vokal dipisahkan di HP (kurang bersih) — unduh alat AI untuk hasil lebih bersih",
                "Source : voix séparée sur le téléphone (moins propre) — téléchargez les outils IA pour un résultat plus propre",
                "Forrás: ének a telefonon elválasztva (kevésbé tiszta) — töltsd le az MI-eszközöket tisztább eredményért",
                "ソース：スマホで分離したボーカル（やや不鮮明）— よりきれいにするには AI ツールをダウンロード",
                "來源：在手機上分離的人聲（較不乾淨）— 下載 AI 工具可更乾淨");
        Nv105T.p("aud158_vf_unavail", "Stems could not be made for this song. Preview/export wait — turn this off or try again. Nothing is faked.",
                "Stem tidak bisa dibuat untuk lagu ini. Pratinjau/ekspor menunggu — matikan fitur ini atau coba lagi. Tidak ada yang dipalsukan.",
                "Les pistes n'ont pas pu être créées pour ce titre. Aperçu/export en attente — désactivez ou réessayez. Rien n'est simulé.",
                "Ehhez a dalhoz nem készülhetett stem. Előnézet/export vár — kapcsold ki vagy próbáld újra. Semmi sincs hamisítva.",
                "この曲のステムを作れませんでした。プレビュー/書き出しは待機中です。オフにするか再試行してください。ごまかしはありません。",
                "無法為這首歌製作分軌。預覽/匯出等待中 — 請關閉此功能或重試。絕不造假。");
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... x) { return Nv105T.f(k, x); }

    // =================================================================== state
    /** Smart Auto Mix setting (St.aud, saved with the project; old projects = off). */
    static final class Smart {
        boolean on;
        int strength = Nv158AudPure.DEF_STRENGTH;
        Smart copy() { Smart s = new Smart(); s.on = on; s.strength = strength; return s; }
    }

    static boolean smartOn(Nv122LvR.St st, List<Nv122.Clip> clips) {
        return st != null && st.aud != null && st.aud.on && clips != null && clips.size() >= 2;
    }
    static boolean vfStemReady(Nv122.Clip c) {
        return c.snd.vf && Nv158AudPure.stemUsable(c.snd.vfSrc) && c.snd.vfInst != null;
    }
    static boolean vfAny(List<Nv122.Clip> clips) {
        if (clips != null) for (Nv122.Clip c : clips) if (vfStemReady(c)) return true;
        return false;
    }
    /** Preview/export gate (189-a): false while a vocals-first stem is pending OR unavailable.
     *  Unavailable used to count as ready and the original played silently (Nova F); now the
     *  card shows the honest state with Coba lagi, and nothing renders until a stem exists
     *  or the user turns vocals-first off. */
    static boolean ready(List<Nv122.Clip> clips) {
        if (clips == null) return true;
        for (Nv122.Clip c : clips) {
            if (!c.snd.vf) continue;
            if (!vfStemReady(c)) return false;
        }
        return true;
    }
    /** Extra preview-cache key material (Smart setting + stem identity; vf on/second ride in Snd.key). */
    static String key(Nv122LvR.St st, List<Nv122.Clip> clips) {
        StringBuilder b = new StringBuilder();
        if (st != null && st.aud != null && st.aud.on) b.append("sm").append(Nv158AudPure.clampStrength(st.aud.strength));
        if (clips != null) for (Nv122.Clip c : clips) if (c.snd.vf)
            b.append("|vf190").append(c.snd.vfSrc).append(':').append(c.snd.vfInst == null ? "-" : c.snd.vfInst.getName());   // 189-a: blend changed, old cached previews must not replay
        return b.toString();
    }
    static void ensure(Nv122Ed ed, Nv122.Clip c) { if (c != null && c.snd.vf) loadVf(ed, c); }

    // =================================================================== (a) Smart Auto Mix card (under Crossfade)
    static View buildSmart(final Nv122Ui ui, final Nv122LvR.St st, final Runnable onChange) {
        final LinearLayout col = new LinearLayout(ui.a);
        col.setOrientation(LinearLayout.VERTICAL);
        final Runnable[] draw = new Runnable[1];
        draw[0] = new Runnable() { public void run() {
            col.removeAllViews();
            if (st.aud == null) st.aud = new Smart();
            LinearLayout box = Nv138Style.toggle(ui, col, "aud158_smart_t", "aud158_smart_s", st.aud.on, new Runnable() { public void run() {
                st.aud.on = !st.aud.on;
                draw[0].run(); Nv138Style.run(onChange);
            }});
            if (!st.aud.on) return;
            final TextView lab = Nv120.tv(ui.a, f("aud158_smart_strength", Nv158AudPure.clampStrength(st.aud.strength)), 12, Nv120.on2(ui.th.card), false);
            lab.setPadding(0, ui.dp(6), 0, 0);
            box.addView(lab);
            SeekBar sb = ui.seek(Nv158AudPure.clampStrength(st.aud.strength), new Nv120List.Cb<Integer>() { public void on(Integer v) {
                int s = Nv158AudPure.clampStrength(v);
                if (s == st.aud.strength) return;
                st.aud.strength = s; lab.setText(f("aud158_smart_strength", s)); Nv138Style.run(onChange);
            }});
            sb.setMax(100);
            box.addView(sb, new LinearLayout.LayoutParams(-1, ui.dp(36)));
            box.addView(Nv120.tv(ui.a, t("aud158_smart_note"), 12, Nv120.on2(ui.th.card), false));
        }};
        draw[0].run();
        return col;
    }

    // =================================================================== (b) vocals-first card (under instrumental options)
    static void vfCard(final Nv122Ed ed, LinearLayout box, final Nv122.Clip c) {
        final Nv122Ui ui = ed.ui;
        final int fg = Nv120.on(ed.th.card), fg2 = Nv120.on2(ed.th.card);
        final Nv122Snd.Snd s = c.snd;
        LinearLayout r = ui.row(box);
        ui.chip(r, (s.vf ? "\u2713 " : "") + t("aud158_vf_t"), s.vf, new View.OnClickListener() { public void onClick(View v) {
            s.vf = !s.vf;
            if (s.vf) {
                s.vfSec = Nv158AudPure.clampEntrySec(s.vfSec);
                if (s.vfSrc == Nv158AudPure.SRC_UNAVAIL) s.vfSrc = Nv158AudPure.SRC_NONE;   // retry on re-enable
                loadVf(ed, c);
            }
            ed.timelineChanged(); ed.rebuildClips();
        }});
        if (!s.vf) return;
        box.addView(Nv122Snd.note(ed, t("aud158_vf_s"), fg2));
        final TextView secLab = Nv122Snd.note(ed, f("aud158_vf_sec", Nv158AudPure.clampEntrySec(s.vfSec)), fg);
        box.addView(secLab);
        final TextView clampLab = Nv122Snd.note(ed, clampedText(c), fg2);
        box.addView(clampLab);
        SeekBar sb = ui.seek(Math.round((Nv158AudPure.clampEntrySec(s.vfSec) - Nv158AudPure.MIN_ENTRY_SEC) * 100f
                / (Nv158AudPure.MAX_ENTRY_SEC - Nv158AudPure.MIN_ENTRY_SEC)), new Nv120List.Cb<Integer>() { public void on(Integer v) {
            int sec = Nv158AudPure.MIN_ENTRY_SEC + Math.round(v * (Nv158AudPure.MAX_ENTRY_SEC - Nv158AudPure.MIN_ENTRY_SEC) / 100f);
            if (sec == s.vfSec) return;
            s.vfSec = sec;
            secLab.setText(f("aud158_vf_sec", sec));
            clampLab.setText(clampedText(c));
            ed.timelineChanged();
        }});
        box.addView(sb, new LinearLayout.LayoutParams(-1, ed.dp(36)));
        String status = s.vfBusy && s.vfAiPct >= 0 ? f("bd131_ai_p", s.vfAiPct)
                : s.vfBusy || s.vfSrc == Nv158AudPure.SRC_NONE ? t("aud158_vf_wait")
                : s.vfSrc == Nv158AudPure.SRC_AI ? t("aud158_vf_src_ai")
                : s.vfSrc == Nv158AudPure.SRC_CENTRE ? t("aud158_vf_src_centre")
                : t("aud158_vf_unavail");
        TextView sv = Nv122Snd.note(ed, status, fg);
        s.vfView = sv;
        box.addView(sv);
        if (s.vfBusy && s.vfAiPct >= 0) {
            LinearLayout ar = ui.row(box);
            ui.chip(ar, t("bd131_ai_stop"), false, new View.OnClickListener() { public void onClick(View v) { s.vfStop.set(true); } });
        }
        if (!s.vfBusy && s.vfSrc == Nv158AudPure.SRC_UNAVAIL) {   // 189-a: honest retry, no silent original
            LinearLayout ar = ui.row(box);
            ui.chip(ar, t("pj122_retry"), false, new View.OnClickListener() { public void onClick(View v) {
                s.vfInst = null; s.vfSrc = Nv158AudPure.SRC_NONE; loadVf(ed, c); ed.rebuildClips();
            }});
        }
        // 262: status only here — downloading lives in Penyimpanan > Alat AI (chip opens that page)
        if (!s.vfBusy && s.vfSrc != Nv158AudPure.SRC_AI && Nv132Pack.supported() && !Nv132Pack.ready(ed.a)) {
            LinearLayout ar = ui.row(box);
            ui.chip(ar, Nv132Pack.busy ? f("ai132_p", Math.max(0, Nv132Pack.pct))
                    : Nv105T.t("ai262_open"), false, new View.OnClickListener() { public void onClick(View v) {
                Nv262AiTools.open(ed.a, new Runnable() { public void run() {
                    if (!ed.closed && s.vf && !s.vfBusy && Nv132Pack.ready(ed.a)) {
                        s.vfInst = null; s.vfSrc = Nv158AudPure.SRC_NONE; loadVf(ed, c);
                    } else if (!ed.closed) ed.rebuildClips();
                }});
            }});
        }
    }

    static String clampedText(Nv122.Clip c) {
        long out = c.out(), entry = Nv158AudPure.entryMs(c.snd.vfSec, out);
        return entry == Nv158AudPure.clampEntrySec(c.snd.vfSec) * 1000L ? "" : f("aud158_vf_clamped", Nv122Ui.mmss(entry));
    }

    /** Make the stems for one part: reuse Trimmer 2's AI instrumental when it is already there, else run the AI
     *  separation (cached per song by Nv131Ai), else the labelled centre-removal fallback, else unavailable. */
    static void loadVf(final Nv122Ed ed, final Nv122.Clip c) {
        final Nv122Snd.Snd s = c.snd;
        if (!s.vf || s.vfBusy) return;
        if (Nv158AudPure.stemUsable(s.vfSrc) && s.vfInst != null) return;
        if (s.vfSrc == Nv158AudPure.SRC_UNAVAIL) return;
        final int g = ++s.vfGen;
        s.vfBusy = true; s.vfAiPct = -1; s.vfStop.set(false);
        final Context ac = ed.a.getApplicationContext();
        new Thread(new Runnable() { public void run() {
            while (c.audio == null && !c.failed && !ed.cancel.get()) { try { Thread.sleep(400); } catch (Throwable ignored) { break; } }
            File ai = null;
            if (c.audio != null && !ed.cancel.get() && s.vfGen == g) {
                s.vfAiPct = 0;
                NvUtil.MAIN.post(new Runnable() { public void run() { if (!ed.closed && s.vfGen == g) ed.rebuildClips(); } });
                try {
                    ai = Nv131Ai.separateVf(ac, c.audio, c.s.dur, new Nv131Ai.Cb() { public void progress(int pct) {
                        s.vfAiPct = pct;
                        NvUtil.MAIN.post(new Runnable() { public void run() {
                            TextView v = s.vfView;
                            if (v != null && s.vfAiPct >= 0) v.setText(f("bd131_ai_p", s.vfAiPct));
                        }});
                    }}, ed.cancel, s.vfStop);
                } catch (Throwable e) { Log.w(TAG, "vf ai", e); }
            }
            final File fai = ai;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (s.vfGen != g) return;
                s.vfBusy = false; s.vfAiPct = -1;
                if (fai != null) { s.vfInst = fai; s.vfSrc = Nv158AudPure.SRC_AI; }
                else if (s.vfStop.get()) { s.vfInst = null; s.vfSrc = Nv158AudPure.SRC_UNAVAIL; }   // 189-a: user stopped = honest stop, not a silent centre stem
                else if (c.audio != null) { s.vfInst = c.audio; s.vfSrc = Nv158AudPure.SRC_CENTRE; }
                else { s.vfInst = null; s.vfSrc = Nv158AudPure.SRC_UNAVAIL; }
                if (!ed.closed) { ed.timelineChanged(); ed.rebuildClips(); }
            }});
        }}, "nv158-vf").start();
    }

    // =================================================================== mix (preview = prefetch = export)
    /**
     * Drop-in for Nv138Xfade.mix(clips, cap, cancel, st.xf). Both new features off -> that exact code.
     * Otherwise one renderer generalising it: per-boundary transition windows centred on the switch point
     * (Smart plan or the plain Crossfade/800 ms window), vocals-first stem blend in the source domain before
     * Gaya suara processing (so tempo/pitch/style/EQ/volume apply to the blended song and g=1 is the original),
     * instrumental beds unchanged (Nv122Snd.addBeds).
     */
    static Nv121Audio.Pcm mix(List<Nv122.Clip> clips, long capMs, AtomicBoolean cancel, Nv122LvR.St st) throws Exception {
        boolean sm = smartOn(st, clips);
        // 189-a: vocals-first on but a stem is pending/unavailable -> stop honestly.
        // Delegating here played vocals+music together with no sign anything was wrong.
        if (clips != null) for (Nv122.Clip c : clips)
            if (c.snd.vf && !vfStemReady(c)) throw new IllegalStateException("vocals-first stem not ready");
        if (!sm && !vfAny(clips)) return Nv138Xfade.mix(clips, capMs, cancel, st.xf);
        final int RATE = Nv122.RATE;
        int n = clips.size();
        long maxDur = sm ? Nv158AudPure.MAX_DUR : st.xf != null && st.xf.on ? st.xf.ms() : Nv122.XF;
        long ext = Math.max(0, maxDur / 2 - Nv122.XF / 2);
        // 300: dulu semua bagian terproses ditahan sekaligus (short[][] seg,
        // total proyek 10 menit ~106 MB) di atas akumulator float ~212 MB +
        // hasil ~106 MB — OOM/crash. Sekarang: Smart = dua lintasan
        // (lintasan 1 analisis head/tail/BPM lalu buang, lintasan 2 decode+
        // proses ulang per bagian langsung ke akumulator short hasil);
        // vocals-first saja = satu lintasan. Decode/proses deterministik,
        // jadi hasil sama; tukarannya CPU decode Smart 2x demi memori.
        long[] preOut = new long[n];
        float[] headDb = new float[n], tailDb = new float[n], bpm = new float[n], conf = new float[n];
        if (sm) {
            for (int i = 0; i < n; i++) {
                if (cancel.get()) throw new InterruptedException("cancel");
                Nv122.Clip c = clips.get(i);
                short[] seg = decodePart(clips, i, ext, cancel, preOut);
                int coreFrom = (int) (preOut[i] * RATE / 1000L), coreLen = (int) (c.out() * RATE / 1000L);
                int win = (int) (6L * RATE);
                headDb[i] = Nv158AudPure.rmsDb(seg, coreFrom + RATE * 3 / 10, coreFrom + Math.min(coreLen, win));
                tailDb[i] = Nv158AudPure.rmsDb(seg, coreFrom + Math.max(0, coreLen - win), coreFrom + coreLen);
                float[] bc = bpmOf(seg, coreFrom, coreLen);
                bpm[i] = bc[0]; conf[i] = bc[1];
            }
        }
        // boundary plans (index i = transition into part i)
        Nv158AudPure.Plan[] plans = new Nv158AudPure.Plan[n];
        for (int i = 1; i < n; i++) {
            if (sm) plans[i] = Nv158AudPure.plan(st.aud.strength, st.xf != null && st.xf.on, st.xf == null ? 1500 : st.xf.ms(),
                    tailDb[i - 1], headDb[i], bpm[i - 1], conf[i - 1], bpm[i], conf[i], clips.get(i - 1).out(), clips.get(i).out());
            else {
                plans[i] = new Nv158AudPure.Plan();
                plans[i].durMs = maxDur;
                plans[i].curve = st.xf != null && st.xf.on ? Nv149MixPure.C_EQ : Nv158AudPure.C_LINEAR;
            }
        }
        long totalMs = Math.min(capMs, Nv122.span(clips));
        int frames = Nv300MixPure.framesForMs(totalMs, RATE);
        Nv121Audio.Pcm p = new Nv121Audio.Pcm();
        p.rate = RATE; p.ch = 2;
        p.data = new short[frames * 2];
        short[] acc = p.data;
        int edge = (int) (0.3 * RATE), safe = (int) (0.02 * RATE), xfF = (int) (Nv122.XF * RATE / 1000L);
        for (int i = 0; i < n; i++) {
            if (cancel.get()) throw new InterruptedException("cancel");
            Nv122.Clip c = clips.get(i);
            short[] s = decodePart(clips, i, ext, cancel, preOut);
            int len = s.length / 2;
            long offMs = Nv122.offset(clips, i);
            int off = (int) ((offMs - preOut[i]) * RATE / 1000L);
            boolean first = i == 0, last = i == n - 1;
            long inMid = offMs + Nv122.XF / 2, outMid = last ? 0 : Nv122.offset(clips, i + 1) + Nv122.XF / 2;
            int lastFade = !c.bed.on ? edge : xfF;
            for (int k = 0; k < len; k++) {
                int dst = off + k;
                if (dst < 0) continue;
                if (dst >= frames) break;
                long tTl = offMs - preOut[i] + (long) k * 1000L / RATE;   // timeline ms of this frame
                float g = 1f;
                if (first) { if (k < edge) g = k / (float) edge; }
                else {
                    long d = plans[i].durMs;
                    float u = (tTl - (inMid - d / 2)) / (float) d;
                    g = u <= 0 ? 0f : u >= 1 ? 1f : Nv158AudPure.gainIn(plans[i], u);
                    if (ext > 0 && k < safe) g = Math.min(g, k / (float) safe);
                }
                if (last) { if (len - k < lastFade) g = Math.min(g, (len - k) / (float) lastFade); }
                else {
                    long d = plans[i + 1].durMs;
                    float u = (tTl - (outMid - d / 2)) / (float) d;
                    if (u >= 1) g = 0f;
                    else if (u > 0) g = Math.min(g, Nv158AudPure.gainOut(plans[i + 1], u));
                    if (ext > 0 && len - k < safe) g = Math.min(g, (len - k) / (float) safe);
                }
                if (g <= 0f) continue;
                Nv300MixPure.addSat(acc, 2 * dst, s[2 * k], g);
                Nv300MixPure.addSat(acc, 2 * dst + 1, s[2 * k + 1], g);
            }
        }
        Nv122Snd.addBeds(acc, frames, clips, cancel);
        // Smart dulu soft-clip dari akumulator float; sekarang saturasi saat
        // menambah lalu soft-clip sekali di akhir (sama seperti withVideos).
        if (sm) Nv122Snd.softPass(acc, cancel);
        return p;
    }

    /** 300: decode + (vocals-first blend) + Gaya suara satu bagian, dengan
     *  pre/post roll untuk jendela transisi. preOut[i] diisi di sini. */
    static short[] decodePart(List<Nv122.Clip> clips, int i, long ext, AtomicBoolean cancel, long[] preOut) throws Exception {
        final int RATE = Nv122.RATE;
        int n = clips.size();
        Nv122.Clip c = clips.get(i);
        float sp = Math.max(0.05f, c.snd.speed());
        boolean first = i == 0, last = i == n - 1;
        long preSrc = first ? 0 : Math.min(c.start, Math.round(ext * sp));
        long postSrc = last ? 0 : Math.round(ext * sp);
        int dur = c.durMs();
        if (dur > 0) postSrc = Math.max(0, Math.min(postSrc, dur - (c.start + c.len)));
        preOut[i] = Math.round(preSrc / sp);
        long postOut = Math.round(postSrc / sp);
        short[] raw = Nv122.seg(c.audio, c.start - preSrc, c.start + c.len + postSrc, cancel);
        if (vfStemReady(c)) raw = vfBlend(c, raw, preSrc, cancel);
        return Nv122Snd.process(raw, c.snd, true, (preOut[i] + c.out() + postOut) * RATE / 1000L);
    }

    /**
     * Vocals-first in the source domain (189-a):
     *  AI stem:      out = original - (1-g) * instrumental  (= vocal + g*instrumental, g=1 is the original)
     *  Centre stem:  out = (1-g) * centreVocals + g * original — vocals taken directly, so no
     *                inverted stereo-side music leaks into the vocals-only part (Nova F).
     * g rises at the user-chosen second (entryMs/fadeMs). A stem that cannot be read or does
     * not cover the entry region marks the part unavailable and aborts the render honestly;
     * the original is never substituted silently.
     */
    static short[] vfBlend(Nv122.Clip c, short[] raw, long preSrc, AtomicBoolean cancel) throws Exception {
        long out = c.out();
        long entry = Nv158AudPure.entryMs(c.snd.vfSec, out), fade = Nv158AudPure.fadeMs(entry, out);
        float sp = Math.max(0.05f, c.snd.speed());
        try {
            if (c.snd.vfSrc == Nv158AudPure.SRC_CENTRE) {
                short[] vocal = Nv189APure.centreVocals(raw, Nv122.RATE);
                for (int k = 0; k < raw.length / 2; k++) {
                    long relOutMs = Math.round((-preSrc + (long) k * 1000L / Nv122.RATE) / sp);
                    float g = Nv158AudPure.instGain(relOutMs, entry, fade);
                    if (g >= 1f) continue;
                    raw[2 * k] = Nv189APure.vocalBlendSample(raw[2 * k], vocal[2 * k], g);
                    raw[2 * k + 1] = Nv189APure.vocalBlendSample(raw[2 * k + 1], vocal[2 * k + 1], g);
                }
                return raw;
            }
            short[] inst = Nv122.seg(c.snd.vfInst, c.start - preSrc,
                    c.start - preSrc + raw.length / 2 * 1000L / Nv122.RATE, cancel);
            int frames = Math.min(raw.length, inst.length) / 2;
            // the stem must cover at least until the music has fully entered; a shorter stem
            // would leave original music in the vocals-only part
            long coverMs = Math.round((-preSrc + (long) frames * 1000L / Nv122.RATE) / sp);
            if (coverMs < entry + fade) throw new IllegalStateException("vocals-first stem too short");
            for (int k = 0; k < frames; k++) {
                long relOutMs = Math.round((-preSrc + (long) k * 1000L / Nv122.RATE) / sp);
                float g = Nv158AudPure.instGain(relOutMs, entry, fade);
                if (g >= 1f) continue;
                raw[2 * k] = Nv158AudPure.blendSample(raw[2 * k], inst[2 * k], g);
                raw[2 * k + 1] = Nv158AudPure.blendSample(raw[2 * k + 1], inst[2 * k + 1], g);
            }
            return raw;
        } catch (InterruptedException e) {
            throw e;
        } catch (Throwable e) {
            Log.w(TAG, "vf blend failed -> unavailable (no silent original)", e);
            c.snd.vfInst = null;
            c.snd.vfSrc = Nv158AudPure.SRC_UNAVAIL;
            throw new IllegalStateException("vocals-first stem unreadable", e);
        }
    }

    /** BPM/confidence of a processed segment core via the player's Smart AutoMix analysis (Nv149MixPure). */
    static float[] bpmOf(short[] s, int fromFrame, int coreFrames) {
        try {
            long coreMs = (long) coreFrames * 1000L / Nv122.RATE;
            if (coreMs < 6000) return new float[]{0, 0};
            final Nv149MixPure.Track tr = new Nv149MixPure.Track("aud158", coreMs);
            final int[] idx = {0};
            Nv149MixPure.Feat feat = new Nv149MixPure.Feat(Nv122.RATE);
            Nv149MixPure.Sink sink = new Nv149MixPure.Sink() { public void slot(float all, float low, float vm, float vs) {
                tr.put(idx[0]++, all, low, vm, vs);
            }};
            int end = Math.min(s.length / 2, fromFrame + coreFrames);
            for (int i = Math.max(0, fromFrame); i < end; i++) {
                float l = s[2 * i] / 32768f, r = s[2 * i + 1] / 32768f;
                feat.add((l + r) * 0.5f, (l - r) * 0.5f, sink);
            }
            Nv149MixPure.Result res = Nv149MixPure.analyse(tr, coreMs);
            return new float[]{res.bpm, res.conf};
        } catch (Throwable e) {
            Log.w(TAG, "bpm", e);
            return new float[]{0, 0};
        }
    }
}
