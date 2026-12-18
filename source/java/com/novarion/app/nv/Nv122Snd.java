package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * NovarioN 1.22c (vc29): sound for project moments/songs.
 *  - task 7: per moment "Gaya suara" (tempo, pitch, the 10 player Sound Style presets, volume, the player's 5-band EQ),
 *    rendered offline (resample + WSOLA + biquads), so preview and export sound the same.
 *  - task 8+9: "Lanjutkan instrumental (Trimmer 2)" — an instrumental bed that starts at the same second as the sung part.
 *  - task 4+5: the original sound of picked videos, mixed into the export.
 */
final class Nv122Snd {
    static final String TAG = "Nv122Snd";
    private Nv122Snd() {}

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... x) { return Nv105T.f(k, x); }

    static {
        Nv105T.p("sn122_sec", "Sound style", "Gaya suara", "Style sonore", "Hangstílus", "サウンドスタイル", "聲音風格");
        Nv105T.p("sn122_presets", "Presets", "Preset", "Préréglages", "Előbeállítások", "プリセット", "預設");
        Nv105T.p("sn122_vol", "Sound volume %1$d%%", "Volume suara %1$d%%", "Volume du son %1$d %%", "Hangerő %1$d%%", "音量 %1$d%%", "音量 %1$d%%");
        Nv105T.p("sn122_tempo_v", "Tempo %1$s×", "Tempo %1$s×", "Tempo %1$s×", "Tempó %1$s×", "テンポ %1$s×", "速度 %1$s×");
        Nv105T.p("sn122_pitch_v", "Pitch %1$s", "Nada %1$s", "Hauteur %1$s", "Hangmagasság %1$s", "ピッチ %1$s", "音高 %1$s");
        Nv105T.p("sn122_len_note", "Tempo changes how long this part is in the video", "Tempo mengubah panjang bagian ini di video",
                "Le tempo change la durée de ce moment dans la vidéo", "A tempó megváltoztatja a részlet hosszát a videóban",
                "テンポでこの部分の動画内の長さが変わります", "速度會改變此段在影片中的長度");
        Nv105T.p("bd122_t", "Continue instrumental (Trimmer 2)", "Lanjutkan instrumental (Trimmer 2)", "Continuer en instrumental (Trimmer 2)",
                "Folytatás instrumentálisan (Trimmer 2)", "インストで続ける（トリマー 2）", "接續伴奏（剪輯 2）");
        Nv105T.p("bd122_s", "The song's instrumental starts at the same second as the sung part and keeps playing after it. Drag the right handle to set its length.",
                "Instrumental lagu ini mulai di detik yang sama dengan bagian yang dinyanyikan dan berlanjut setelahnya. Geser pegangan kanan untuk mengatur panjangnya.",
                "L'instrumental démarre à la même seconde que la partie chantée et continue après. Glissez la poignée droite pour régler sa durée.",
                "Az instrumentális változat az énekelt résszel egy másodpercben indul, és utána is szól. A jobb fogantyúval állíthatod a hosszát.",
                "インストが歌の部分と同じ秒から始まり、その後も続きます。右のハンドルで長さを調整します。",
                "伴奏與演唱部分在同一秒開始，並在其後繼續播放。拖曳右側把手設定長度。");
        Nv105T.p("bd122_find", "Looking for an instrumental and syncing it…", "Mencari & menyinkronkan instrumental…", "Recherche et synchronisation de l'instrumental…",
                "Instrumentális keresése és szinkronizálása…", "インストを検索して同期中…", "正在尋找並同步伴奏…");
        Nv105T.p("bd122_src_yt", "Source: YouTube Music (official) · %1$s", "Sumber: YouTube Music (resmi) · %1$s", "Source : YouTube Music (officiel) · %1$s",
                "Forrás: YouTube Music (hivatalos) · %1$s", "ソース：YouTube Music（公式）· %1$s", "來源：YouTube Music（官方）· %1$s");
        Nv105T.p("bd122_src_sync", "Source: YouTube Music (synced) · %1$s", "Sumber: YouTube Music (disinkronkan) · %1$s", "Source : YouTube Music (synchronisé) · %1$s",
                "Forrás: YouTube Music (szinkronizálva) · %1$s", "ソース：YouTube Music（同期済み）· %1$s", "來源：YouTube Music（已同步）· %1$s");
        Nv105T.p("bd122_src_dev", "Source: vocals removed on the phone (less clean)", "Sumber: Vokal dihapus di HP (kurang bersih)",
                "Source : voix retirée sur le téléphone (moins propre)", "Forrás: ének eltávolítva a telefonon (kevésbé tiszta)",
                "ソース：スマホでボーカルを除去（やや不鮮明）", "來源：在手機上移除人聲（較不乾淨）");
        Nv105T.p("bd131_src_ai", "Source: vocals removed by AI on the phone", "Sumber: Vokal dihapus AI di HP", "Source : voix retirée par l'IA sur le téléphone",
                "Forrás: ének eltávolítva MI-vel a telefonon", "ソース：スマホの AI でボーカルを除去", "來源：在手機上以 AI 移除人聲");
        Nv105T.p("bd131_ai_p", "Removing vocals with AI on the phone… %1$d%%", "Menghapus vokal dengan AI di HP… %1$d%%", "Suppression de la voix par l'IA… %1$d %%",
                "Ének eltávolítása MI-vel… %1$d%%", "AI でボーカルを除去中… %1$d%%", "正在以 AI 移除人聲… %1$d%%");
        Nv105T.p("bd131_ai_stop", "Cancel AI", "Batalkan AI", "Annuler l'IA", "MI leállítása", "AI を中止", "取消 AI");
        Nv105T.p("bd122_duck", "Lower gently while singing", "Turun pelan saat bernyanyi", "Baisser doucement pendant le chant",
                "Halkítás éneklés közben", "歌の間はゆっくり下げる", "演唱時緩緩降低");
        Nv105T.p("bd122_mute", "Mute while singing", "Matikan saat bernyanyi", "Couper pendant le chant", "Némítás éneklés közben", "歌の間は消す", "演唱時靜音");
        Nv105T.p("bd122_vol", "Instrumental volume %1$d%%", "Volume instrumental %1$d%%", "Volume de l'instrumental %1$d %%", "Instrumentális hangerő %1$d%%",
                "インストの音量 %1$d%%", "伴奏音量 %1$d%%");
        Nv105T.p("bd122_fade", "Fade in / out", "Fade masuk / keluar", "Fondu entrée / sortie", "Be- / kiúsztatás", "フェードイン／アウト", "淡入／淡出");
        Nv105T.p("bd122_len", "Instrumental %1$s · sung %2$s + %3$s more", "Instrumental %1$s · nyanyi %2$s + lanjut %3$s",
                "Instrumental %1$s · chanté %2$s + %3$s de plus", "Instrumentális %1$s · ének %2$s + még %3$s", "インスト %1$s ・歌 %2$s ＋ %3$s",
                "伴奏 %1$s · 演唱 %2$s ＋ 續 %3$s");
        Nv105T.p("bd122_wait", "Wait — the instrumental is still loading", "Tunggu — instrumental masih dimuat", "Patientez — l'instrumental se charge",
                "Várj — az instrumentális még töltődik", "お待ちください — インストを読み込み中", "請稍候 — 伴奏仍在載入");
        Nv105T.p("vd122_mute_q", "Mute the video's sound?", "Bisukan suara video?", "Couper le son de la vidéo ?", "Lenémítod a videó hangját?",
                "動画の音を消しますか？", "要將影片靜音嗎？");
        Nv105T.p("vd122_yes", "Yes", "Ya", "Oui", "Igen", "はい", "是");
        Nv105T.p("vd122_yes_s", "The video plays without its own sound", "Video diputar tanpa suaranya sendiri", "La vidéo est lue sans son propre son",
                "A videó saját hang nélkül szól", "動画は自分の音なしで再生されます", "影片播放時不含原聲");
        Nv105T.p("vd122_no", "No", "Tidak", "Non", "Nem", "いいえ", "否");
        Nv105T.p("vd122_no_s", "The video's sound plays in the preview and goes into the exported video",
                "Suara video ikut diputar di pratinjau dan masuk ke video hasil ekspor", "Le son de la vidéo est lu dans l'aperçu et ajouté à l'export",
                "A videó hangja szól az előnézetben és bekerül az exportba", "動画の音はプレビューで再生され、書き出しにも入ります", "影片聲音會在預覽中播放並加入匯出影片");
        Nv105T.p("vd122_muted", "Mute video sound", "Bisukan suara video", "Couper le son de la vidéo", "Videó hangjának némítása", "動画の音を消す", "影片靜音");
        Nv105T.p("vd122_vol", "Video's original sound volume %1$d%%", "Volume suara asli video %1$d%%", "Volume du son d'origine %1$d %%",
                "A videó eredeti hangereje %1$d%%", "動画の元の音量 %1$d%%", "影片原聲音量 %1$d%%");
    }

    static final int RATE = Nv122.RATE;
    static final String[] F5_L = {"60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz"};

    // =================================================================== models
    /** Gaya suara of one moment / song. */
    static final class Snd {
        float tempo = 1f;          // 0.30 .. 3.00
        int semi = 0;              // -7 .. +7
        int style = 0;             // Nv119Fx style index (names in Nv119Menu.ST_T)
        int vol = 100;             // 0 .. 150 %
        final float[] eq = new float[5];   // dB, the player's 5 bands (NvSound.F5)
        int eqPreset = -1;         // index into NvSound.PRESET_KEYS, -1 = none / own
        boolean open;              // section expanded (UI only)
        // r7-aud: "Nyanyian dulu, musik menyusul" (saved in snd JSON; old projects = off / 15 s)
        boolean vf; int vfSec = 15;
        transient volatile File vfInst; transient volatile boolean vfBusy;   // r7-aud: stem runtime (never saved)
        transient volatile int vfSrc = -1, vfAiPct = -1, vfGen;              // r7-aud: Nv158AudPure SRC_*
        transient final AtomicBoolean vfStop = new AtomicBoolean();          // r7-aud
        transient volatile TextView vfView;                                  // r7-aud

        float styleK() { return style >= 0 && style < Nv119Menu.ST_SPEED.length ? Nv119Menu.ST_SPEED[style] : 1f; }
        float speed() { return tempo * styleK(); }
        float pitch() { return (float) Math.pow(2, semi / 12.0) * styleK(); }
        boolean eqOn() { for (float v : eq) if (Math.abs(v) > 0.01f) return true; return false; }
        String key() {
            StringBuilder b = new StringBuilder();
            b.append(Math.round(tempo * 100)).append('/').append(semi).append('/').append(style).append('/').append(vol);
            for (float v : eq) b.append('/').append(Math.round(v * 10));
            if (vf) b.append("/vf").append(vfSec);   // r7-aud
            return b.toString();
        }
        void reset() { tempo = 1f; semi = 0; style = 0; vol = 100; for (int i = 0; i < 5; i++) eq[i] = 0; eqPreset = -1; }
    }

    /** Instrumental bed of one moment / song (Trimmer 2). */
    static final class Bed {
        boolean on;
        long len;                  // source ms from clip.start (covers the sung part and the continuation)
        int mode;                  // 1.22 vc30: 0 = full volume always (default, no ducking), 1 = mute while singing
        int vol = 80;              // %
        boolean fade = true;
        volatile File audio;       // instrumental file (YTM) or the song itself (on-device removal)
        volatile boolean centre;   // true = on-device vocal removal
        volatile boolean busy;
        volatile String name;
        volatile int gen;
        volatile long shift;       // 1.22 vc30: instrumental time = original time + shift (auto-aligned)
        volatile int src;          // SRC_OFFICIAL / SRC_SYNC / SRC_AI / SRC_DEV
        volatile int aiPct = -1;   // 1.22 vc31 task 1: AI separation running (0..99), -1 = not running
        final AtomicBoolean aiStop = new AtomicBoolean();
        volatile TextView srcView; // the card's source line (progress updates without rebuilding the cards)
        String key() { return on ? "B" + len + "/" + mode + "/" + vol + "/" + fade + "/" + centre + "/" + shift + "/" + (audio == null ? "-" : audio.getName()) : ""; }
        boolean ready() { return !on || (audio != null && !busy); }
    }

    static long bedLen(Nv122.Clip c) {
        long min = c.len + 2000;
        long l = Math.max(min, c.bed.len);
        int d = c.durMs();
        if (d > 0) l = Math.min(l, d - c.start);
        return Math.max(c.len, l);
    }
    static long bedOut(Nv122.Clip c) { return Math.round(bedLen(c) / c.snd.speed()); }

    /** End (timeline ms) of clip i's bed: its own end, or when a later moment's bed takes over. */
    static long bedEnd(List<Nv122.Clip> l, int i) {
        Nv122.Clip c = l.get(i);
        long end = Nv122.offset(l, i) + bedOut(c);
        for (int j = i + 1; j < l.size(); j++) if (l.get(j).bed.on) { end = Math.min(end, Nv122.offset(l, j) + l.get(j).out()); break; }
        return end;
    }

    static boolean bedsReady(List<Nv122.Clip> l) { for (Nv122.Clip c : l) if (!c.bed.ready()) return false; return true; }

    // =================================================================== DSP
    static short[] process(short[] in, Snd s, boolean full, long wantFrames) {
        int n = in.length / 2;
        double pf = s.pitch(), sp = s.speed();
        boolean pitchFx = Math.abs(pf - 1) > 0.002;
        double ratio = sp / pf;
        boolean tempoFx = Math.abs(ratio - 1) > 0.002;
        float g = full ? s.vol / 100f : 1f;
        boolean clip = full && (g > 1.001f || s.eqOn() || s.style != 0);
        boolean styleFxOn = full && s.style != Nv119Fx.NORMAL && s.style != Nv119Fx.NIGHTCORE && s.style != Nv119Fx.DAYCORE;
        int m = wantFrames > 0 ? Nv300MixPure.clampFrames(wantFrames) : n;
        // 300: tanpa tempo/pitch/style/EQ/volume/clip = identitas. Cara lama
        // tetap membuat float L/R penuh (~106 MB untuk 5 menit) + salinan out;
        // sekarang array yang sama dipakai (pemanggil mengganti referensinya,
        // isi lama tidak dipakai lagi), dipotong/dipad hanya bila perlu.
        if (!pitchFx && !tempoFx && !styleFxOn && !(full && s.eqOn()) && g == 1f && !clip) {
            if (m == n) return in;
            short[] o = new short[m * 2];
            System.arraycopy(in, 0, o, 0, Math.min(in.length, m * 2));
            return o;
        }
        // 300: style/EQ/volume saja (tempo/pitch tetap) diproses per chunk
        // 1 detik dengan state filter/reverb/echo yang sama persis urutannya,
        // jadi tidak ada float L/R penuh. Bila m == n ditulis di tempat
        // (chunk dibaca habis ke float dulu sebelum ditulis kembali).
        if (!pitchFx && !tempoFx) {
            short[] o = m == n ? in : new short[m * 2];
            StyleFx fx = styleFxOn ? new StyleFx(s.style) : null;
            EqFx eq = full && s.eqOn() ? new EqFx(s.eq) : null;
            final int CH = RATE;
            float[] L = new float[CH], R = new float[CH];
            for (int a = 0; a < m; a = Nv300MixPure.chunkEnd(a, m, CH)) {
                int b = Nv300MixPure.chunkEnd(a, m, CH), len = b - a;
                for (int i = 0; i < len; i++) {
                    int k = a + i;
                    L[i] = k < n ? in[2 * k] / 32768f : 0f;
                    R[i] = k < n ? in[2 * k + 1] / 32768f : 0f;
                }
                if (fx != null) fx.run(L, R, len);
                if (eq != null) eq.run(L, R, len);
                for (int i = 0; i < len; i++) {
                    float l = L[i] * g, r = R[i] * g;
                    if (clip) { l = Nv119Fx.soft(l); r = Nv119Fx.soft(r); }
                    o[2 * (a + i)] = (short) Math.max(-32768, Math.min(32767, Math.round(l * 32767f)));
                    o[2 * (a + i) + 1] = (short) Math.max(-32768, Math.min(32767, Math.round(r * 32767f)));
                }
            }
            return o;
        }
        // tempo/pitch: float penuh tetap perlu (WSOLA/resample global), tapi
        // salinan dikurangi: resample k>=1 di tempat, WSOLA tanpa array mono
        // dan tanpa salinan akhir (lihat wsola).
        float[] L = new float[n], R = new float[n];
        for (int i = 0; i < n; i++) { L[i] = in[2 * i] / 32768f; R[i] = in[2 * i + 1] / 32768f; }
        int cur = n;
        if (pitchFx) {
            if (pf >= 1) cur = resampleInPlace(L, R, cur, pf);
            else { float[][] r = resample(L, R, pf); L = r[0]; R = r[1]; cur = L.length; }
        }
        if (tempoFx) { float[][] r = wsola(L, R, cur, ratio); L = r[0]; R = r[1]; cur = L.length; }
        if (styleFxOn) new StyleFx(s.style).run(L, R, cur);
        if (full && s.eqOn()) new EqFx(s.eq).run(L, R, cur);
        if (wantFrames <= 0) m = cur;
        short[] o = new short[m * 2];
        for (int i = 0; i < m && i < cur; i++) {
            float l = L[i] * g, r = R[i] * g;
            if (clip) { l = Nv119Fx.soft(l); r = Nv119Fx.soft(r); }
            o[2 * i] = (short) Math.max(-32768, Math.min(32767, Math.round(l * 32767f)));
            o[2 * i + 1] = (short) Math.max(-32768, Math.min(32767, Math.round(r * 32767f)));
        }
        return o;
    }

    /** 300: resample k>=1 di tempat (tulis selalu di belakang baca), hasil = jumlah frame baru. */
    static int resampleInPlace(float[] L, float[] R, int n, double k) {
        int m = (int) Math.max(1, Math.floor((n - 1) / k));
        for (int i = 0; i < m; i++) {
            double x = i * k; int i0 = (int) x; float fr = (float) (x - i0);
            int i1 = Math.min(n - 1, i0 + 1);
            L[i] = L[i0] + (L[i1] - L[i0]) * fr;
            R[i] = R[i0] + (R[i1] - R[i0]) * fr;
        }
        return m;
    }

    /** Plays the audio k times faster (speed and pitch both x k), linear interpolation. */
    static float[][] resample(float[] L, float[] R, double k) {
        int n = L.length, m = (int) Math.max(1, Math.floor((n - 1) / k));
        float[] a = new float[m], b = new float[m];
        for (int i = 0; i < m; i++) {
            double x = i * k; int i0 = (int) x; float fr = (float) (x - i0);
            int i1 = Math.min(n - 1, i0 + 1);
            a[i] = L[i0] + (L[i1] - L[i0]) * fr;
            b[i] = R[i0] + (R[i1] - R[i0]) * fr;
        }
        return new float[][]{a, b};
    }

    /** WSOLA time stretch: rate r > 1 = shorter (faster) without changing pitch.
     *  300: mono korelasi dihitung langsung dari L/R (tanpa array M penuh) dan
     *  keluaran tepat outN (tanpa salinan a/b di akhir) — 3 array float penuh
     *  lebih sedikit untuk bagian 5 menit. Matematika sama. */
    static float[][] wsola(float[] L, float[] R, int n, double r) {
        final int W = 2048, HS = W / 2, S = 400;
        int outN = (int) (n / r);
        float[] oL = new float[outN], oR = new float[outN];
        float[] win = new float[W];
        for (int j = 0; j < W; j++) win[j] = (float) (0.5 - 0.5 * Math.cos(2 * Math.PI * j / W));
        int prev = -1;
        for (int op = 0; op < outN; op += HS) {
            int nom = (int) Math.round(op * r);
            if (nom + W > n) nom = n - W;
            if (nom < 0) break;
            int best = nom;
            if (prev >= 0) {
                int nat = prev + HS;
                if (nat + HS <= n) {
                    double bc = -1e30;
                    for (int d = -S; d <= S; d += 2) {
                        int p = nom + d;
                        if (p < 0 || p + W > n) continue;
                        double c = 0, e = 1e-9;
                        for (int j = 0; j < HS; j += 8) {
                            float v = (L[p + j] + R[p + j]) * 0.5f;
                            c += (L[nat + j] + R[nat + j]) * 0.5f * v; e += v * v;
                        }
                        c = c / Math.sqrt(e);
                        if (c > bc) { bc = c; best = p; }
                    }
                }
            }
            int lim = Math.min(W, outN - op);
            for (int j = 0; j < lim; j++) { oL[op + j] += L[best + j] * win[j]; oR[op + j] += R[best + j] * win[j]; }
            prev = best;
        }
        // the first half window has no partner: undo the fade-in
        for (int j = 0; j < HS && j < outN; j++) { float w = Math.max(0.05f, win[j]); oL[j] /= w; oR[j] /= w; }
        return new float[][]{oL, oR};
    }

    /** The player's Sound Style effects (same building blocks and values as Nv119Fx), offline.
     *  300: stateful supaya process() bisa jalan per chunk tanpa float penuh;
     *  urutan sampel/filter/random sama persis dengan versi sekali jalan. */
    static final class StyleFx {
        final int s;
        final Nv119Fx.Bq[] f1 = new Nv119Fx.Bq[2], f2 = new Nv119Fx.Bq[2], f3 = new Nv119Fx.Bq[2];
        final Nv119Fx.Verb[] verb = new Nv119Fx.Verb[2];
        final Nv119Fx.Echo[] echo = new Nv119Fx.Echo[2];
        float gain = 1f, wet = 0f, dry = 1f, ew = 0f, width = 1f, crackle = 0f;
        final Random rnd = new Random(119);
        double lfo = 0;
        final double dl = 2 * Math.PI * 0.15 / RATE;
        float click = 0;
        final float[] v = new float[2];
        boolean dead;

        StyleFx(int s) {
        this.s = s;
        int rate = RATE;
        for (int c = 0; c < 2; c++) {
            switch (s) {
                case Nv119Fx.LOFI:
                    f1[c] = Nv119Fx.Bq.lp(rate, 3500, 0.707); f2[c] = Nv119Fx.Bq.shelf(rate, 150, 2.0, true);
                    echo[c] = new Nv119Fx.Echo(rate, 300 + c * 23, 0.25f); ew = 0.18f; gain = 0.95f; width = 0.8f; break;
                case Nv119Fx.D3:
                    verb[c] = new Nv119Fx.Verb(rate, 0.6f, 0.70f, 0.4f, c * 23); wet = 0.14f; dry = 0.95f; break;
                case Nv119Fx.CONCERT:
                    verb[c] = new Nv119Fx.Verb(rate, 1.6f, 0.86f, 0.3f, c * 23); wet = 0.42f; dry = 0.8f; gain = 0.9f; break;
                case Nv119Fx.BASS:
                    f1[c] = Nv119Fx.Bq.shelf(rate, 100, 9.0, true); f2[c] = Nv119Fx.Bq.peak(rate, 60, 1.0, 2.0); gain = 0.62f; break;
                case Nv119Fx.ROOM:
                    f1[c] = Nv119Fx.Bq.lp(rate, 800, 0.707); f2[c] = Nv119Fx.Bq.lp(rate, 1100, 0.6);
                    verb[c] = new Nv119Fx.Verb(rate, 0.45f, 0.62f, 0.55f, c * 23); wet = 0.30f; dry = 0.85f; gain = 0.708f; width = 0.6f; break;
                case Nv119Fx.VINYL:
                    f1[c] = Nv119Fx.Bq.shelf(rate, 220, 3.0, true); f2[c] = Nv119Fx.Bq.shelf(rate, 6000, -5.0, false); f3[c] = Nv119Fx.Bq.hp(rate, 40, 0.707);
                    gain = 0.85f; width = 0.75f; crackle = 1f; break;
                case Nv119Fx.VOCAL:
                    f1[c] = Nv119Fx.Bq.peak(rate, 2000, 0.9, 4.5); f2[c] = Nv119Fx.Bq.hp(rate, 90, 0.707); f3[c] = Nv119Fx.Bq.shelf(rate, 9000, -2.0, false);
                    gain = 0.85f; width = 0.6f; break;
                default: dead = true; return;
            }
        }
        }

        void run(float[] L, float[] R, int len) {
        if (dead) return;
        int rate = RATE;
        for (int i = 0; i < len; i++) {
            float l = L[i], r = R[i];
            if (width != 1f) { float m = (l + r) * 0.5f, sd = (l - r) * 0.5f * width; l = m + sd; r = m - sd; }
            v[0] = l; v[1] = r;
            for (int c = 0; c < 2; c++) {
                float x = v[c];
                if (f3[c] != null) x = f3[c].run(x);
                if (f2[c] != null) x = f2[c].run(x);
                if (f1[c] != null) x = f1[c].run(x);
                if (echo[c] != null) x = x + echo[c].run(x) * ew;
                if (verb[c] != null) x = x * dry + verb[c].run(x) * wet;
                v[c] = x;
            }
            if (s == Nv119Fx.D3) {
                lfo += dl; if (lfo > 2 * Math.PI) lfo -= 2 * Math.PI;
                float pan = (float) Math.sin(lfo);
                float m = (v[0] + v[1]) * 0.5f, sd = (v[0] - v[1]) * 0.5f;
                double a = (pan + 1) * Math.PI / 4;
                float gl = (float) (Math.cos(a) * 1.41421356), gr = (float) (Math.sin(a) * 1.41421356);
                v[0] = m * (0.35f + 0.65f * gl) + sd; v[1] = m * (0.35f + 0.65f * gr) - sd;
            }
            if (crackle > 0) {
                if (rnd.nextInt(Math.max(1, rate / 5)) == 0) click = (rnd.nextFloat() * 0.06f + 0.02f) * (rnd.nextBoolean() ? 1 : -1);
                float noise = (rnd.nextFloat() - 0.5f) * 0.004f + click;
                click *= 0.82f;
                v[0] += noise; v[1] += noise;
            }
            L[i] = v[0] * gain; R[i] = v[1] * gain;
        }
        }
    }

    /** The player's 5 EQ bands (NvSound.F5) as peaking biquads.
     *  300: stateful per chunk. Urutan lama per band atas seluruh lagu;
     *  per chunk band tetap berurutan dalam chunk, state biquad sama,
     *  hasil per sampel sama. */
    static final class EqFx {
        final Nv119Fx.Bq[] x = new Nv119Fx.Bq[5], y = new Nv119Fx.Bq[5];
        EqFx(float[] db) {
            double[] F = NvSound.F5;
            for (int b = 0; b < 5 && b < F.length; b++) {
                if (Math.abs(db[b]) < 0.01f) continue;
                x[b] = Nv119Fx.Bq.peak(RATE, F[b], 1.0, db[b]);
                y[b] = Nv119Fx.Bq.peak(RATE, F[b], 1.0, db[b]);
            }
        }
        void run(float[] L, float[] R, int len) {
            for (int b = 0; b < 5; b++) {
                if (x[b] == null) continue;
                for (int i = 0; i < len; i++) { L[i] = x[b].run(L[i]); R[i] = y[b].run(R[i]); }
            }
        }
    }

    /** On-device vocal removal: mid/side centre cancellation, keeping the bass (< ~150 Hz) and the stereo sides. */
    static void removeCentre(short[] s) {
        int n = s.length / 2;
        Nv119Fx.Bq a = Nv119Fx.Bq.lp(RATE, 150, 0.707), b = Nv119Fx.Bq.lp(RATE, 150, 0.707);
        for (int i = 0; i < n; i++) {
            float l = s[2 * i] / 32768f, r = s[2 * i + 1] / 32768f;
            float m = (l + r) * 0.5f, sd = (l - r) * 0.5f;
            float bass = b.run(a.run(m));
            float ol = bass + sd * 1.35f, or = bass - sd * 1.35f;
            s[2 * i] = (short) Math.max(-32768, Math.min(32767, Math.round(Nv119Fx.soft(ol) * 32767f)));
            s[2 * i + 1] = (short) Math.max(-32768, Math.min(32767, Math.round(Nv119Fx.soft(or) * 32767f)));
        }
    }

    // =================================================================== beds in the mix
    static void addBeds(short[] acc, int frames, List<Nv122.Clip> l, AtomicBoolean cancel) throws Exception {   // 300: akumulator short saturasi
        long xf = Nv122.XF;
        for (int i = 0; i < l.size(); i++) {
            if (cancel.get()) throw new InterruptedException("cancel");
            Nv122.Clip c = l.get(i);
            Bed bd = c.bed;
            File f = bd.audio;
            if (!bd.on || f == null) continue;
            long b0 = Nv122.offset(l, i), own = c.out(), end = bedEnd(l, i);
            boolean takeover = end < b0 + bedOut(c);
            long ramp = bd.fade ? 1500 : xf;
            long fadeOut = takeover ? xf : (bd.fade ? 2500 : 300);
            if (end <= b0 + own) continue;
            long sh = bd.centre ? 0 : bd.shift;   // 1.22 vc30: auto-aligned instrumental
            long src0 = c.start + sh, src1 = c.start + bedLen(c) + sh;
            short[] s;
            try {
                // 300: pad hening langsung di buffer seg, tanpa salinan kedua
                int padF = Nv300MixPure.framesForMs(Math.max(0, -src0), RATE);
                s = Nv122.seg(f, Math.max(0, src0), Math.max(1, src1), cancel, padF);
            }
            catch (Throwable e) {
                // 300: OOM diteruskan agar pemanggil memberi pesan jujur,
                // bukan bed hilang diam-diam dari hasil ekspor
                if (cancel.get() || e instanceof OutOfMemoryError) throw e;
                Log.w(TAG, "bed seg", e); continue;
            }
            if (bd.centre) removeCentre(s);
            Snd tp = new Snd(); tp.tempo = c.snd.tempo; tp.semi = c.snd.semi; tp.style = c.snd.style;   // same tempo/pitch only -> stays in sync
            s = process(s, tp, false, bedOut(c) * RATE / 1000L);
            float vol = bd.vol / 100f; final boolean muteSing = bd.mode == 1;
            int off = (int) (b0 * RATE / 1000L), n = s.length / 2;
            for (int k = 0; k < n; k++) {
                int dst = off + k;
                if (dst >= frames) break;
                long t = b0 + (long) k * 1000L / RATE;
                if (t >= end) break;
                // silent under its own sung part, rising as the singing fades out
                float g;
                long rs = b0 + own - ramp;
                if (t < rs) g = 0f; else if (t < b0 + own) g = (t - rs) / (float) ramp; else g = 1f;
                // later sung parts: optional "Matikan saat bernyanyi" (no ducking otherwise)
                if (muteSing) for (int j = i + 1; j < l.size(); j++) {
                    long j0 = Nv122.offset(l, j), j1 = j0 + l.get(j).out();
                    if (t < j0 - 400 || t > j1 + 400) continue;
                    float w;
                    if (t < j0) w = (j0 - t) / 400f; else if (t > j1) w = (t - j1) / 400f; else w = 0f;
                    float dg = w;
                    if (dg < g) g = dg;
                }
                if (end - t < fadeOut) g *= (end - t) / (float) fadeOut;
                g *= vol;
                Nv300MixPure.addSat(acc, 2 * dst, s[2 * k], g);
                Nv300MixPure.addSat(acc, 2 * dst + 1, s[2 * k + 1], g);
            }
        }
    }

    // =================================================================== instrumental source
    static String core(String s) {
        if (s == null) return "";
        String x = s.replaceAll("\\(.*?\\)|\\[.*?\\]", " ");
        int d = x.indexOf(" - "); if (d > 0) x = x.substring(0, d);
        return norm(x);
    }
    static String norm(String s) { return s == null ? "" : s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim(); }
    static boolean instWord(String t) {
        String x = t.toLowerCase(Locale.ROOT);
        return x.contains("instrumental") || x.contains("karaoke") || x.contains("off vocal") || x.contains("off-vocal") || x.contains("inst.")
                || x.contains("backing track") || x.contains("minus one");
    }

    static String artistOf(Nv122.Song s) { return s.artist == null ? "" : s.artist.split(",|&| feat| x ")[0].trim(); }

    /** 1.22 vc30 task 5A: candidate instrumentals, official ones (same artist, same length) first, then other channels'
     *  instrumental / karaoke / off vocal / backing track uploads (songs + videos) with a length close to the original. */
    static List<NvYtm.Item>[] candidates(Nv122.Song s) {
        @SuppressWarnings("unchecked") List<NvYtm.Item>[] out = new List[]{new ArrayList<NvYtm.Item>(), new ArrayList<NvYtm.Item>()};
        String base = core(s.title);
        if (base.length() == 0) return out;
        String art = artistOf(s), an = norm(art);
        String[] qs = {s.title + " " + art + " instrumental", base + " " + art + " karaoke", base + " " + art + " off vocal",
                base + " " + art + " backing track"};
        java.util.HashSet<String> seen = new java.util.HashSet<String>();
        for (int pass = 0; pass < 2; pass++) {
            for (String q : qs) {
                List<NvYtm.Item> r;
                try {
                    if (pass == 0) r = NvYtm.searchSongs(q);
                    else r = Nv105Home.searchGl(q, java.net.URLDecoder.decode(F_VIDEOS, "UTF-8"), NvCtx.gl());
                } catch (Throwable e) { Log.w(TAG, "search", e); continue; }
                if (r == null) continue;
                for (NvYtm.Item it : r) {
                    if (it == null || it.id == null || it.id.equals(s.id) || it.title == null || seen.contains(it.id)) continue;
                    if (!instWord(it.title)) continue;
                    if (!norm(it.title).contains(base)) continue;
                    String ia = norm(it.artistName) + " " + norm(it.subtitle);
                    boolean sameArtist = an.length() > 0 && (ia.contains(an) || norm(it.title).contains(an));
                    long dd = s.dur > 0 && it.duration > 0 ? Math.abs(it.duration - s.dur) : -1;
                    if (pass == 0 && sameArtist && dd >= 0 && dd <= 4) { out[0].add(it); seen.add(it.id); continue; }
                    // other uploads: length close to the original (or unknown); alignment decides
                    long lim = s.dur > 0 ? Math.max(12, s.dur / 12) : 30;
                    if (dd > lim) continue;
                    out[1].add(it); seen.add(it.id);
                }
                if (out[0].size() >= 2) break;
            }
        }
        return out;
    }
    static final String F_VIDEOS = "EgWKAQIQAWoKEAkQChAFEAMQBA%3D%3D";   // YouTube Music search filter: videos

    // ------------------------------------------------------------------ audio matching (task 5A auto-align)
    static final int ER = 50;   // envelope frames per second (20 ms)

    /** Onset envelope (spectral-flux-like, 3 bands) of [fromMs, toMs) at ER frames per second. */
    static float[] onsets(File f, long fromMs, long toMs, final AtomicBoolean cancel) throws Exception {
        final int maxN = (int) ((toMs - fromMs) * ER / 1000L) + 2;
        final float[] e0 = new float[maxN], e1 = new float[maxN], e2 = new float[maxN];
        final int[] st = {0, 0, 0};   // frame index, samples in frame, hop
        final float[] fz = new float[4];   // filter state
        Nv121Audio.decode(f, fromMs * 1000L, toMs * 1000L, cancel, new Nv121Audio.Sink() { public void pcm(short[] b, int n, int rate, int ch, long pts) {
            int hop = Math.max(1, rate / ER); ch = Math.max(1, ch);
            float aL = (float) (1 - Math.exp(-2 * Math.PI * 200.0 / rate)), aH = (float) (1 - Math.exp(-2 * Math.PI * 3000.0 / rate));
            for (int i = 0; i + ch - 1 < n; i += ch) {
                if (st[0] >= maxN) return;
                float x = ch > 1 ? (b[i] + b[i + 1]) * (0.5f / 32768f) : b[i] / 32768f;
                fz[0] += aL * (x - fz[0]);            // < 200 Hz
                fz[1] += aH * (x - fz[1]);            // < 3 kHz
                float lo = fz[0], mid = fz[1] - fz[0], hi = x - fz[1];
                e0[st[0]] += lo * lo; e1[st[0]] += mid * mid; e2[st[0]] += hi * hi;
                if (++st[1] >= hop) { st[1] = 0; st[0]++; }
            }
        }});
        int n = Math.min(st[0], maxN);
        if (n < 4) return new float[0];
        float[] o = new float[n];
        float p0 = 0, p1 = 0, p2 = 0;
        for (int i = 0; i < n; i++) {
            float l0 = (float) Math.log(1e-7 + e0[i]), l1 = (float) Math.log(1e-7 + e1[i]), l2 = (float) Math.log(1e-7 + e2[i]);
            if (i > 0) o[i] = Math.max(0, l0 - p0) + Math.max(0, l1 - p1) + 1.3f * Math.max(0, l2 - p2);
            p0 = l0; p1 = l1; p2 = l2;
        }
        // remove the slow trend (local mean over 0.5 s) so only rhythmic events correlate
        float[] m = new float[n]; int w = ER / 4; double acc = 0;
        for (int i = 0; i < n + w; i++) {
            if (i < n) acc += o[i];
            if (i - 2 * w - 1 >= 0) acc -= o[i - 2 * w - 1];
            int c = i - w; if (c >= 0 && c < n) m[c] = (float) (acc / Math.min(n, 2 * w + 1));
        }
        for (int i = 0; i < n; i++) o[i] = Math.max(0, o[i] - m[i]);
        return o;
    }

    /** Pearson correlation of a[a0..a0+len) with b[b0..), b0 may be out of range (treated as 0). */
    static float corr(float[] a, int a0, int len, float[] b, int b0) {
        double sa = 0, sb = 0, saa = 0, sbb = 0, sab = 0; int n = 0;
        for (int i = 0; i < len; i++) {
            int j = b0 + i; if (j < 0 || j >= b.length) continue;
            float x = a[a0 + i], y = b[j];
            sa += x; sb += y; saa += x * x; sbb += y * y; sab += x * y; n++;
        }
        if (n < len / 2 || n < 10) return -1f;
        double cv = sab - sa * sb / n, va = saa - sa * sa / n, vb = sbb - sb * sb / n;
        if (va <= 1e-9 || vb <= 1e-9) return -1f;
        return (float) (cv / Math.sqrt(va * vb));
    }

    /** Best lag (frames) of a[a0..a0+len) inside b, searching [lo, hi]; r[0] = lag (sub-frame), r[1] = peak, r[2] = 2nd peak. */
    static float[] bestLag(float[] a, int a0, int len, float[] b, int lo, int hi, AtomicBoolean cancel) {
        int nl = hi - lo + 1; float[] cs = new float[nl];
        int best = -1;
        for (int k = 0; k < nl; k++) {
            if ((k & 63) == 0 && cancel.get()) return null;
            cs[k] = corr(a, a0, len, b, lo + k);
            if (best < 0 || cs[k] > cs[best]) best = k;
        }
        if (best < 0) return null;
        float second = -1f;
        for (int k = 0; k < nl; k++) if (Math.abs(k - best) > ER / 5 && cs[k] > second) second = cs[k];
        float d = 0;
        if (best > 0 && best < nl - 1) {
            float y0 = cs[best - 1], y1 = cs[best], y2 = cs[best + 1], den = y0 - 2 * y1 + y2;
            if (Math.abs(den) > 1e-6) d = Math.max(-0.5f, Math.min(0.5f, 0.5f * (y0 - y2) / den));
        }
        return new float[]{lo + best + d, cs[best], second};
    }

    /** Offset in ms (candidate time = original time + shift) or Long.MIN_VALUE when the match is not trustworthy. */
    static long align(File orig, File cand, Nv122.Clip c, AtomicBoolean cancel) {
        try {
            int dur = c.durMs();
            long o0 = Math.max(0, c.start - 10000), o1 = c.start + Math.max(bedLen(c), 30000) + 10000;
            if (dur > 0) o1 = Math.min(o1, dur);
            if (o1 - o0 > 70000) o1 = o0 + 70000;
            if (o1 - o0 < 12000) { o0 = Math.max(0, o1 - 12000); }
            long SR = 20000;   // search range +-20 s
            long c0 = Math.max(0, o0 - SR), c1 = o1 + SR;
            float[] a = onsets(orig, o0, o1, cancel), b = onsets(cand, c0, c1, cancel);
            if (a.length < ER * 8 || b.length < ER * 8 || cancel.get()) return Long.MIN_VALUE;
            int base = (int) ((o0 - c0) * ER / 1000L);   // frame of o0 inside b when shift = 0
            int R = (int) (SR * ER / 1000L);
            float[] g = bestLag(a, 0, a.length, b, base - R, base + R, cancel);
            if (g == null) return Long.MIN_VALUE;
            // confidence: clear single peak, and both halves agree (same tempo, no drift)
            int h = a.length / 2;
            float[] g1 = bestLag(a, 0, h, b, Math.round(g[0]) - ER, Math.round(g[0]) + ER, cancel);
            float[] g2 = bestLag(a, h, a.length - h, b, Math.round(g[0]) + h - ER, Math.round(g[0]) + h + ER, cancel);
            if (g1 == null || g2 == null) return Long.MIN_VALUE;
            float drift = Math.abs((g2[0] - h) - g1[0]);
            Log.i(TAG, "align peak=" + g[1] + " 2nd=" + g[2] + " drift=" + drift + " halves=" + g1[1] + "/" + g2[1]);
            boolean ok = g[1] >= 0.30f && g[1] - g[2] >= 0.08f && drift <= 3f && g1[1] >= 0.22f && g2[1] >= 0.22f;
            if (!ok) return Long.MIN_VALUE;
            float lagFrames = g[0] - base;
            return Math.round(lagFrames * 1000.0 / ER) + (0);
        } catch (Throwable e) { Log.w(TAG, "align", e); return Long.MIN_VALUE; }
    }

    static void loadBed(final Nv122Ed ed, final Nv122.Clip c) {
        final Bed bd = c.bed;
        final int g = ++bd.gen;
        bd.busy = true; bd.audio = null; bd.name = null; bd.shift = 0; bd.src = 0;
        final Context ac = ed.a.getApplicationContext();
        new Thread(new Runnable() { public void run() {
            File f = null; String nm = null; long sh = 0; int src = SRC_DEV;
            try {
                List<NvYtm.Item>[] cs = candidates(c.s);
                // the original song is needed for matching
                while (c.audio == null && !c.failed && !ed.cancel.get()) { try { Thread.sleep(400); } catch (Throwable ignored) { break; } }
                int tried = 0;
                for (int pass = 0; pass < 2 && f == null; pass++) {
                    for (NvYtm.Item it : cs[pass]) {
                        if (ed.cancel.get() || bd.gen != g || tried >= 5) break;
                        tried++;
                        File cf;
                        try { cf = Nv121Audio.fetch(ac, it.id, Nv120.md(it), null, ed.cancel); } catch (Throwable e) { Log.w(TAG, "fetch inst", e); continue; }
                        if (cf == null) continue;
                        long a = c.audio != null ? align(c.audio, cf, c, ed.cancel) : Long.MIN_VALUE;
                        if (a != Long.MIN_VALUE) { f = cf; sh = a; nm = it.title; src = pass == 0 && Math.abs(a) <= 300 ? SRC_OFFICIAL : SRC_SYNC; break; }
                        if (pass == 0 && c.audio == null) { f = cf; sh = 0; nm = it.title; src = SRC_OFFICIAL; break; }   // song itself failed: trust the official one as before
                        Log.i(TAG, "instrumental rejected (no reliable match): " + it.title);
                    }
                }
            } catch (Throwable e) { Log.w(TAG, "instrumental", e); f = null; }
            while (f == null && c.audio == null && !c.failed && !ed.cancel.get()) { try { Thread.sleep(400); } catch (Throwable ignored) { break; } }
            // B) 1.22 vc31 task 1: on-device AI separation (own process; any failure -> C, the old centre cancellation, labelled)
            if (f == null && c.audio != null && !ed.cancel.get() && bd.gen == g) {
                bd.aiStop.set(false);
                bd.aiPct = 0;
                NvUtil.MAIN.post(new Runnable() { public void run() { if (!ed.closed && bd.gen == g) ed.rebuildClips(); } });   // shows the progress + "Batalkan AI"
                File ai = null;
                try {
                    ai = Nv131Ai.separate(ac, c.audio, c.s.dur, new Nv131Ai.Cb() { public void progress(int pct) { bd.aiPct = pct; aiLabel(bd); } },
                            ed.cancel, bd.aiStop);
                } catch (Throwable e) { Log.w(TAG, "ai", e); }
                bd.aiPct = -1;
                if (ai != null && bd.gen == g) { f = ai; sh = 0; nm = null; src = SRC_AI; }
            }
            final File ff = f != null ? f : c.audio;
            final boolean centre = f == null;
            final String fn = nm; final long fsh = centre ? 0 : sh; final int fsrc = centre ? SRC_DEV : src;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (ed.closed || bd.gen != g) return;
                bd.audio = ff; bd.centre = centre; bd.name = fn; bd.shift = fsh; bd.src = fsrc; bd.busy = false;
                ed.timelineChanged(); ed.rebuildClips();
            }});
        }}, "nv122-bed").start();
    }
    static final int SRC_OFFICIAL = 0, SRC_SYNC = 1, SRC_AI = 2, SRC_DEV = 3;

    /** 1.22 vc31 task 1: AI progress on the card's source line; first update rebuilds once so the "Batalkan" chip appears. */
    static void aiLabel(final Bed bd) {
        NvUtil.MAIN.post(new Runnable() { public void run() {
            TextView v = bd.srcView;
            if (v != null && bd.aiPct >= 0) v.setText(f("bd131_ai_p", bd.aiPct));
        }});
    }

    // =================================================================== video sound (task 4+5)
    static final class VA { Uri u; int vol; VA(Uri u, int vol) { this.u = u; this.vol = vol; } }

    /** Decode the video's sound to 44.1 kHz stereo (max maxMs), or null when it has none.
     *  300: streaming ke satu buffer yang tumbuh bertahap (cara lama: blok +
     *  float L/R penuh + salinan out, ~4x ukuran suara video). Panjang hasil
     *  = frame tertulis (loop di withVideos sama seperti sebelumnya). */
    static short[] videoPcm(Context c, Uri u, long maxMs, AtomicBoolean cancel) throws Exception {
        int cap = Nv300MixPure.framesForMs(maxMs, RATE);
        final Nv300MixPure.StreamPcm sp = new Nv300MixPure.StreamPcm(RATE, 0, cap, false);
        try {
            Nv121Audio.decodeUri(c, u, 0, Math.max(0, maxMs) * 1000L, cancel, new Nv121Audio.Sink() { public void pcm(short[] s, int n, int rate, int ch, long pts) {
                sp.feed(s, 0, n / Math.max(1, ch), ch, rate);
            }});
        } catch (Exception e) { if ("NO_AUDIO".equals(e.getMessage())) return null; throw e; }
        if (sp.written() <= 0) return null;
        return sp.finish();
    }

    /** New PCM = mix + each unmuted video's sound, looped from 0 like the picture.
     *  300: tanpa akumulator float penuh. Hasil disalin sekali (cache pratinjau
     *  pemanggil tidak boleh ikut berubah / dobel saat ekspor ulang), suara
     *  video ditambah saturasi, soft-clip sekali di akhir per chunk seperti
     *  cara lama. OOM diteruskan jujur, bukan video diam-diam tanpa suara. */
    static Nv121Audio.Pcm withVideos(Context ac, Nv121Audio.Pcm p, List<VA> vs, AtomicBoolean cancel) throws Exception {
        if (vs == null || vs.isEmpty()) return p;
        int frames = p.data.length / 2;
        long ms = (long) frames * 1000L / RATE;
        short[] acc = null;
        for (VA v : vs) {
            if (cancel.get()) throw new InterruptedException("cancel");
            short[] s;
            try { s = videoPcm(ac, v.u, ms + 200, cancel); }
            catch (Throwable e) {
                if (cancel.get() || e instanceof OutOfMemoryError) throw e;
                Log.w(TAG, "video sound", e); continue;
            }
            if (s == null || s.length < 2) continue;
            if (acc == null) { acc = new short[p.data.length]; System.arraycopy(p.data, 0, acc, 0, p.data.length); }
            int n = s.length / 2;
            float g = v.vol / 100f;
            for (int k = 0; k < frames; k++) {
                int q = k % n;
                Nv300MixPure.addSat(acc, 2 * k, s[2 * q], g);
                Nv300MixPure.addSat(acc, 2 * k + 1, s[2 * q + 1], g);
            }
        }
        if (acc == null) return p;
        softPass(acc, cancel);
        Nv121Audio.Pcm o = new Nv121Audio.Pcm();
        o.rate = p.rate; o.ch = p.ch; o.data = acc;
        return o;
    }

    /** 300: soft-clip akhir di tempat, per chunk (cek batal di antaranya). */
    static void softPass(short[] acc, AtomicBoolean cancel) throws Exception {
        final int CH = RATE * 2;   // 1 detik stereo
        for (int a = 0; a < acc.length; a = Nv300MixPure.chunkEnd(a, acc.length, CH)) {
            if (cancel != null && cancel.get()) throw new InterruptedException("cancel");
            int b = Nv300MixPure.chunkEnd(a, acc.length, CH);
            for (int i = a; i < b; i++)
                acc[i] = (short) Math.round(Math.max(-32768, Math.min(32767, Nv119Fx.soft(acc[i] / 32768f) * 32767f)));
        }
    }

    /** "Bisukan suara video?" Ya / Tidak. cb gets true = mute. */
    static void askMute(android.app.Activity a, Nv120.Th th, final Nv120List.Cb<Boolean> cb) {
        LinearLayout col = Nv120Pl.col(a);
        col.setPadding(0, Nv120.dp(a, 18), 0, Nv120.dp(a, 18));
        TextView h = Nv120.tv(a, t("vd122_mute_q"), 18, th.fg, true);
        h.setPadding(Nv120.dp(a, 20), 0, Nv120.dp(a, 20), Nv120.dp(a, 8));
        col.addView(h);
        final android.app.Dialog[] d = new android.app.Dialog[1];
        final boolean[] done = {false};
        col.addView(Nv120Pl.row(a, th, "x", t("vd122_yes"), t("vd122_yes_s"), new View.OnClickListener() { public void onClick(View v) {
            done[0] = true; d[0].dismiss(); cb.on(true);
        }}, true));
        col.addView(Nv120Pl.row(a, th, "note", t("vd122_no"), t("vd122_no_s"), new View.OnClickListener() { public void onClick(View v) {
            done[0] = true; d[0].dismiss(); cb.on(false);
        }}, true));
        d[0] = Nv120Pl.sheet(a, th, col);
        d[0].setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { public void onDismiss(android.content.DialogInterface x) {
            if (!done[0]) { done[0] = true; cb.on(true); }   // closed without choosing = muted, as before
        }});
        d[0].show();
    }

    // =================================================================== card UI (inside each moment / song card)
    static String tempoS(float t) { return String.format(Locale.ROOT, "%.2f", t); }
    static String semiS(int s) { return s > 0 ? "+" + s : String.valueOf(s); }

    static {
        Nv105T.p("bd138_model", "AI model: %1$s", "Model AI: %1$s", "Modèle IA : %1$s", "MI-modell: %1$s", "AIモデル: %1$s", "AI 模型：%1$s");
    }

    static void card(final Nv122Ed ed, LinearLayout box, final Nv122.Clip c) {
        final Nv122Ui ui = ed.ui;
        final Nv120.Th th = ed.th;
        final android.app.Activity a = ed.a;
        final int fg = Nv120.on(th.card), fg2 = Nv120.on2(th.card);
        // ---- Gaya suara (collapsible)
        final Snd s = c.snd;
        TextView hd = Nv120.tv(a, (s.open ? "\u25BE  " : "\u25B8  ") + t("sn122_sec") + (s.open ? "" : summary(s)), 14, fg, true);
        hd.setPadding(0, ed.dp(10), 0, ed.dp(6));
        hd.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { s.open = !s.open; ed.rebuildClips(); } });
        box.addView(hd);
        if (s.open) {
            final LinearLayout in = new LinearLayout(a);
            in.setOrientation(LinearLayout.VERTICAL);
            box.addView(in, new LinearLayout.LayoutParams(-1, -2));
            final Runnable changed = new Runnable() { public void run() { ed.soundChanged(c); } };
            final TextView tl = note(ed, f("sn122_tempo_v", tempoS(s.tempo)), fg2);
            in.addView(tl);
            in.addView(ui.seek(Math.round((s.tempo - 0.3f) / 2.7f * 100), new Nv120List.Cb<Integer>() { public void on(Integer v) {
                s.tempo = Math.round((0.3f + 2.7f * v / 100f) * 10) / 10f; tl.setText(f("sn122_tempo_v", tempoS(s.tempo))); changed.run();
            }}), new LinearLayout.LayoutParams(-1, ed.dp(36)));
            in.addView(note(ed, t("sn122_len_note"), fg2));
            final TextView pl = note(ed, f("sn122_pitch_v", semiS(s.semi)), fg2);
            in.addView(pl);
            in.addView(ui.seek(Math.round((s.semi + 7) / 14f * 100), new Nv120List.Cb<Integer>() { public void on(Integer v) {
                s.semi = Math.round(v / 100f * 14) - 7; pl.setText(f("sn122_pitch_v", semiS(s.semi))); changed.run();
            }}), new LinearLayout.LayoutParams(-1, ed.dp(36)));
            in.addView(note(ed, t("sn122_presets"), fg2));
            LinearLayout pr = ui.row(in);
            for (int i = 0; i < Nv119Menu.ST_T.length; i++) {
                final int k = i;
                String nm = Nv119Menu.ST_T[i] + (i == Nv119Fx.NIGHTCORE ? " 1.4x" : i == Nv119Fx.DAYCORE ? " 0.8x" : "");
                ui.chip(pr, nm, s.style == i, new View.OnClickListener() { public void onClick(View v) { s.style = k; changed.run(); ed.rebuildClips(); } });
            }
            final TextView vl = note(ed, f("sn122_vol", s.vol), fg2);
            in.addView(vl);
            in.addView(ui.seek(Math.round(s.vol / 150f * 100), new Nv120List.Cb<Integer>() { public void on(Integer v) {
                s.vol = Math.round(v * 1.5f); vl.setText(f("sn122_vol", s.vol)); changed.run();
            }}), new LinearLayout.LayoutParams(-1, ed.dp(36)));
            // equalizer: the player's presets + 5 bands
            in.addView(note(ed, t("pm119_eq"), fg2));
            LinearLayout er = ui.row(in);
            String[] keys = NvSound.PRESET_KEYS;
            for (int i = 0; i < keys.length && i < NvSound.PRESET_DB.length; i++) {
                final int k = i;
                ui.chip(er, NvText.t("eq_p_" + keys[i]), s.eqPreset == i, new View.OnClickListener() { public void onClick(View v) {
                    s.eqPreset = k; System.arraycopy(NvSound.PRESET_DB[k], 0, s.eq, 0, 5); changed.run(); ed.rebuildClips();
                }});
            }
            for (int b = 0; b < 5; b++) {
                final int k = b;
                final TextView bl = note(ed, F5_L[b] + "  " + db(s.eq[b]), fg2);
                in.addView(bl);
                in.addView(ui.seek(Math.round((s.eq[b] + 12) / 24f * 100), new Nv120List.Cb<Integer>() { public void on(Integer v) {
                    s.eq[k] = Math.round(v / 100f * 24 - 12); s.eqPreset = -1; bl.setText(F5_L[k] + "  " + db(s.eq[k])); changed.run();
                }}), new LinearLayout.LayoutParams(-1, ed.dp(32)));
            }
            LinearLayout rr = ui.row(in);
            ui.chip(rr, t("pm119_reset"), false, new View.OnClickListener() { public void onClick(View v) { s.reset(); s.open = true; changed.run(); ed.rebuildClips(); } });
        }
        // ---- Trimmer 2 / Lanjutkan instrumental
        final Bed bd = c.bed;
        LinearLayout br = ui.row(box);
        ui.chip(br, (bd.on ? "\u2713 " : "") + t("bd122_t"), bd.on, new View.OnClickListener() { public void onClick(View v) {
            bd.on = !bd.on;
            if (bd.on) {
                if (bd.len <= c.len) bd.len = c.len + 15000;
                ed.fitBed(c);
                if (bd.audio == null && !bd.busy) loadBed(ed, c);
            }
            ed.timelineChanged(); ed.rebuildClips();
        }});
        if (!bd.on) { Nv158Aud.vfCard(ed, box, c); return; }   // r7-aud: vocals-first under instrumental options
        box.addView(note(ed, t("bd122_s"), fg2));
        String src = bd.busy && bd.aiPct >= 0 ? f("bd131_ai_p", bd.aiPct)
                : bd.busy || bd.audio == null ? t("bd122_find") : bd.centre ? t("bd122_src_dev") : bd.src == SRC_AI ? t("bd131_src_ai")
                : f(bd.src == SRC_SYNC ? "bd122_src_sync" : "bd122_src_yt", bd.name == null ? "" : bd.name);   // 1.22 vc30 task 5 / vc31 task 1
        TextView sv = note(ed, src, fg);
        bd.srcView = sv;
        box.addView(sv);
        if (bd.busy && bd.aiPct >= 0) {
            LinearLayout ar = ui.row(box);
            ui.chip(ar, t("bd131_ai_stop"), false, new View.OnClickListener() { public void onClick(View v) { bd.aiStop.set(true); } });
        }
        // 262: status only here — download/delete/choose models live in Penyimpanan > Alat AI;
        // the chip opens that one page and re-runs the removal when a model became ready there.
        if (Nv132Pack.supported()) {
            LinearLayout mp = ui.row(box);
            String label = Nv132Pack.busy ? f("ai132_p", Math.max(0, Nv132Pack.pct))
                    : f("bd138_model", Nv138Ai.summary(ed.a));
            ui.chip(mp, label, false, new View.OnClickListener() { public void onClick(View v) {
                Nv262AiTools.open(ed.a, new Runnable() { public void run() {
                    if (ed.closed) return;
                    if (bd.on && !bd.busy && (bd.centre || bd.src == SRC_AI)
                            && Nv132Pack.ready(ed.a)) loadBed(ed, c);
                    else ed.rebuildClips();
                }});
            }});
        }
        final TextView ll = note(ed, "", fg);
        final Runnable lab = new Runnable() { public void run() {
            long tot = bedOut(c), own = c.out();
            ll.setText(f("bd122_len", Nv122Ui.mmss(tot), Nv122Ui.mmss(own), Nv122Ui.mmss(Math.max(0, tot - own))));
        }};
        lab.run();
        BedWave bw = new BedWave(ed, c, new Runnable() { public void run() { lab.run(); ed.timelineChanged(); } });
        final BedWave fbw = bw;
        ed.bedRefresh.put(c, new Runnable() { public void run() { fbw.invalidate(); lab.run(); } });
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(-1, ed.dp(40)); wl.topMargin = ed.dp(4);
        box.addView(bw, wl);
        box.addView(ll);
        LinearLayout mr = ui.row(box);
        ui.chip(mr, (bd.mode == 1 ? "\u2713 " : "") + t("bd122_mute"), bd.mode == 1, new View.OnClickListener() { public void onClick(View v) { bd.mode = bd.mode == 1 ? 0 : 1; ed.timelineChanged(); ed.rebuildClips(); } });   // 1.22 vc30: toggle, "Turun pelan" removed
        ui.chip(mr, (bd.fade ? "\u2713 " : "") + t("bd122_fade"), bd.fade, new View.OnClickListener() { public void onClick(View v) { bd.fade = !bd.fade; ed.timelineChanged(); ed.rebuildClips(); } });
        final TextView vl = note(ed, f("bd122_vol", bd.vol), fg2);
        box.addView(vl);
        box.addView(ui.seek(bd.vol, new Nv120List.Cb<Integer>() { public void on(Integer v) {
            bd.vol = v; vl.setText(f("bd122_vol", bd.vol)); ed.timelineChanged();
        }}), new LinearLayout.LayoutParams(-1, ed.dp(36)));
        Nv158Aud.vfCard(ed, box, c);   // r7-aud: vocals-first under instrumental options
    }

    static String db(float v) { return (v > 0 ? "+" : "") + Math.round(v) + " dB"; }

    static String summary(Snd s) {
        StringBuilder b = new StringBuilder();
        if (Math.abs(s.tempo - 1f) > 0.01f) b.append(" · ").append(tempoS(s.tempo)).append('×');
        if (s.semi != 0) b.append(" · ").append(semiS(s.semi));
        if (s.style != 0 && s.style < Nv119Menu.ST_T.length) b.append(" · ").append(Nv119Menu.ST_T[s.style]);
        if (s.vol != 100) b.append(" · ").append(s.vol).append('%');
        if (s.eqOn()) b.append(" · EQ");
        return b.toString();
    }

    static TextView note(Nv122Ed ed, String s, int col) {
        TextView v = Nv120.tv(ed.a, s, 12, col, false);
        v.setPadding(0, ed.dp(4), 0, ed.dp(2));
        return v;
    }

    /** Trimmer 2: the instrumental's length. Left edge is locked to the sung start; drag to move the end. */
    static final class BedWave extends View {
        final Nv122Ed ed; final Nv122.Clip c; final Runnable changed;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        BedWave(Nv122Ed ed, Nv122.Clip c, Runnable changed) { super(ed.a); this.ed = ed; this.c = c; this.changed = changed; }

        @Override protected void onDraw(Canvas cv) {
            int W = getWidth(), H = getHeight();
            Nv120.Th th = ed.th;
            p.setColor(th.card2);
            cv.drawRoundRect(new RectF(0, 0, W, H), ed.dp(10), ed.dp(10), p);
            float[] w = c.wave; int dur = c.durMs();
            if (w == null || dur <= 0) return;
            float x0 = W * c.start / (float) dur, xs = W * (c.start + c.len) / (float) dur, x1 = W * (c.start + bedLen(c)) / (float) dur;
            int bars = Math.max(20, W / ed.dp(4));
            float bw = W / (float) bars;
            for (int i = 0; i < bars; i++) {
                int k0 = (int) ((long) i * w.length / bars), k1 = Math.max(k0 + 1, (int) ((long) (i + 1) * w.length / bars));
                float v = 0; for (int k = k0; k < k1 && k < w.length; k++) v = Math.max(v, w[k]);
                float x = i * bw + bw / 2, bh = Math.max(ed.dp(2), v * (H - ed.dp(12)));
                boolean in = x >= x0 && x <= x1;
                p.setColor(in ? (x <= xs ? Nv120.alpha(th.accFg, 150) : th.accFg) : Nv120.alpha(Nv120.on2(th.card2), 120));
                cv.drawRoundRect(new RectF(x - bw * 0.3f, (H - bh) / 2, x + bw * 0.3f, (H + bh) / 2), ed.dp(1), ed.dp(1), p);
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(ed.dp(2)); p.setColor(th.accFg);
            cv.drawRect(new RectF(x0, ed.dp(1), x1, H - ed.dp(1)), p);
            p.setStyle(Paint.Style.FILL);
            float hw = ed.dp(10);
            RectF r = new RectF(x1, 0, x1 + hw, H);
            if (r.right > W) r.offset(W - r.right, 0);
            cv.drawRoundRect(r, ed.dp(4), ed.dp(4), p);
            p.setColor(Nv120.on(th.accFg));
            cv.drawRoundRect(new RectF(r.centerX() - ed.dp(1), H / 2f - ed.dp(7), r.centerX() + ed.dp(1), H / 2f + ed.dp(7)), ed.dp(1), ed.dp(1), p);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int dur = c.durMs();
            if (c.wave == null || dur <= 0) return false;
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) getParent().requestDisallowInterceptTouchEvent(true);
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
                long ms = (long) (Math.max(0, Math.min(getWidth(), e.getX())) / getWidth() * dur);
                c.bed.len = ms - c.start;
                ed.fitBed(c);
                invalidate(); changed.run();
                return true;
            }
            return a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL;
        }
    }
}
