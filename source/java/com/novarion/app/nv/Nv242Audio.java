package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbManager;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.ParcelableSnapshotMutableFloatState;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import com.metrolist.music.ui.component.Material3SettingsItem;
import java.util.ArrayList;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function2;

/**
 * NovarioN 1.20 task 242 — "Audio Lanjutan" panel (Volume & Equalizer › Kualitas audio row -> grouped sheet)
 * plus the DSP engine Nv119Fx calls. 265 (Nova 2026-12-16) first-listen defaults, ONLY for a
 * pref that was never set (a stored choice always wins, nothing is overwritten): TPDF dither ON
 * and HQ resampling ON; every other DSP feature stays OFF, precision follows the stream, the
 * bit-perfect mode is whatever it already was, Automix length/style/performance are
 * Otomatis/Otomatis/Seimbang and smart alignment defaults ON because that is what AutoMix
 * already did. ReplayGain/normalisation stay OFF: the original audioNormalization is already
 * locked ON at BALANCED -14 (Nv116), so a second loudness gain would double-normalise.
 * Nothing here runs while
 * a bit-perfect path is engaged (Nv172BitPerfectPipeline.dspBypass gate in Nv119Fx).
 * No new permissions. Labels are honest: 24-bit = float container quantised to 24 bits,
 * AAudio only counts when the OS granted exclusive, ReplayGain measures the previous song.
 */
public final class Nv242Audio {
    private Nv242Audio() {}
    static final String TAG = "Nv242Audio";

    // preference keys (nv242_*)
    static final String K_PREC = "nv242_precision", K_DAC = "nv242_dac_vidpid",
            K_LOWDAC = "nv242_lowdac", K_DITHER = "nv242_dither", K_RESAMPLE = "nv242_resample",
            K_RG = "nv242_replaygain", K_NORM = "nv242_loudnorm", K_CONV = "nv242_convolution",
            K_CONV_WET = "nv242_conv_wet", K_XFEED = "nv242_crossfeed", K_XFEED_AMT = "nv242_xfeed_amt",
            K_MIXLEN = "nv242_mix_len", K_MIXSTYLE = "nv242_mix_style", K_MIXPERF = "nv242_mix_perf",
            K_ALIGN = "nv242_align", K_SILENCE = "nv242_skip_silence", K_MUTE_SPK = "nv242_mute_speaker";

    static void reg(String k, String en, String id) { Nv105T.p(k, en, id, en, en, en, en); }

    static {
        reg("au242_title", "Advanced Audio", "Audio Lanjutan");
        reg("au242_desc", "Bit-perfect output, precision, DAC, dither, loudness, convolution, Automix",
                "Output bit-perfect, presisi, DAC, dither, kenyaringan, konvolusi, Automix"); // 323: crossfeed sudah dihapus
        reg("au242_g_output", "OUTPUT", "OUTPUT");
        reg("au242_g_dsp", "SOUND PROCESSING", "PEMROSESAN SUARA");
        reg("au242_g_loud", "LOUDNESS", "KENYARINGAN");
        reg("au242_g_mix", "AUTOMIX", "AUTOMIX");
        reg("au242_g_other", "OTHER", "LAINNYA");
        reg("au242_out", "Bit-perfect output", "Output bit-perfect");
        reg("au242_out_d", "Off / Auto / Android 14 / Driver NovarioN / Oboe exclusive (built-in).",
                "Mati / Otomatis / Android 14 / Driver NovarioN / Oboe exclusive (built-in).");
        reg("au242_off", "Off", "Nonaktif");
        reg("au242_on", "On", "Aktif");
        reg("au242_auto", "Auto", "Otomatis");
        reg("au242_a14", "Android 14", "Android 14");
        reg("au242_driver", "Driver NovarioN (USB)", "Driver NovarioN (USB)");
        reg("au242_aaudio", "Oboe exclusive (built-in)", "Oboe exclusive (built-in)");
        // 328: deskripsi tiap pilihan output bit-perfect (kata NovarioN sendiri, sesuai kode)
        reg("au242_out_off_d", "Normal Android output through the system mixer. All NovarioN DSP (EQ, effects, normalisation) works as usual.",
                "Output Android biasa lewat mixer sistem. Semua DSP NovarioN (EQ, efek, normalisasi) berjalan seperti biasa.");
        reg("au242_out_auto_d", "Tries the NovarioN driver to a USB DAC first, then Android 14 bit-perfect. If both fail, normal Android output is used and labelled fallback.",
                "Mencoba Driver NovarioN ke USB DAC dulu, lalu bit-perfect Android 14. Bila keduanya gagal, output Android biasa dipakai dan dilabeli fallback.");
        reg("au242_out_a14_d", "Asks the Android 14+ mixer to play the song's exact sample rate to a USB DAC without resampling. Needs a DAC that offers bit-perfect; inactive without one.",
                "Meminta mixer Android 14+ memutar sample rate persis lagu ke USB DAC tanpa resampling. Butuh DAC yang menawarkan bit-perfect; tanpa DAC tidak aktif.");
        reg("au242_out_driver_d", "NovarioN talks directly to the USB DAC, bypassing the Android mixer, at the song's exact format. Needs USB permission; volume can be full-scale, turn it down first.",
                "NovarioN bicara langsung ke USB DAC melewati mixer Android, dengan format persis lagu. Butuh izin USB; volume bisa full-scale, kecilkan dulu.");
        reg("au242_out_oboe_d", "Requests a Google Oboe exclusive low-latency stream on the active route. Only engages if the OS really grants exclusive at the song's exact rate/format; if downgraded to shared, it falls back. Many phones never grant exclusive on the speaker.",
                "Meminta stream eksklusif low-latency Google Oboe ke route aktif. Hanya aktif bila OS benar-benar memberi exclusive pada rate/format persis lagu; bila diturunkan ke shared, fallback. Di banyak HP speaker tidak pernah diberi exclusive.");
        reg("au242_out_note", "While a bit-perfect path is really engaged, NovarioN EQ, Gaya suara, Suara Spasial/Audio 3D, volume normalisation, crossfade/Smart AutoMix and tempo/pitch are skipped; your settings are kept and apply again on fallback. NovarioN DSP gain is skipped too; set volume on the system/DAC.",
                "Saat jalur bit-perfect benar-benar aktif, EQ, Gaya suara, Suara Spasial/Audio 3D, normalisasi volume, crossfade/Smart AutoMix, dan tempo/pitch NovarioN dilewati; setelanmu tidak dihapus dan berlaku lagi saat fallback. Gain DSP NovarioN ikut dilewati; atur volume di sistem/DAC.");
        reg("au242_prec", "Output precision", "Presisi output");
        reg("au242_prec_d", "Applies now, music pauses briefly then resumes. 24-bit = float container quantised to 24 bits + dither (not packed 24-bit PCM).",
                "Berlaku sekarang, musik berhenti sebentar lalu lanjut. 24-bit = wadah float terkuantisasi 24-bit + dither (bukan PCM 24-bit packed).");
        reg("au242_prec_stream", "Follow stream", "Ikuti stream");
        reg("au242_prec16", "16-bit PCM", "16-bit PCM");
        reg("au242_prec24", "24-bit (float container)", "24-bit (wadah float)");
        reg("au242_prec32", "32-bit float", "32-bit float");
        reg("au242_prec_fb", "Float output is not smooth on this device · automatic fallback to 16-bit PCM + dither (DSP stays float, quality kept)",
                "Output float tidak mulus di perangkat ini · fallback otomatis ke 16-bit PCM + dither (DSP tetap float, kualitas terjaga)");
        reg("au242_dac", "Choose USB DAC", "Pilih DAC USB");
        reg("au242_dac_d", "The USB driver uses this DAC when attached", "Driver USB memakai DAC ini bila tersambung");
        reg("au242_dac_any", "Automatic (first DAC)", "Otomatis (DAC pertama)");
        reg("au242_dac_none", "No USB DAC attached", "Tidak ada DAC USB tersambung");
        reg("au242_lowdac", "Low-spec DAC conversion", "Konversi DAC spesifikasi rendah");
        reg("au242_lowdac_d", "Convert down to the highest DAC rate not above the song (never upsample into a low-spec DAC)",
                "Turunkan ke sample rate DAC tertinggi yang tidak melebihi lagu (tidak pernah upsample ke DAC spesifikasi rendah)");
        reg("au242_dither", "TPDF dither", "Dither TPDF");
        reg("au242_dither_d", "Dither when reducing to 16-bit, so quiet tails do not distort",
                "Dither saat turun ke 16-bit, agar ekor suara pelan tidak distorsi");
        reg("au242_resample", "Resampling", "Resampling");
        reg("au242_resample_d", "High-quality windowed-sinc to the device/DAC rate, applies now",
                "Windowed-sinc berkualitas tinggi ke sample rate perangkat/DAC, berlaku sekarang");
        reg("au242_resample_hq", "High quality", "Berkualitas tinggi");
        reg("au242_xfeed", "Crossfeed", "Crossfeed");
        reg("au242_xfeed_d", "For headphones: a little of each channel reaches the other ear, delayed and low-passed, like loudspeakers",
                "Untuk headphone: sedikit kanal seberang sampai ke telinga lain, tertunda dan low-pass, seperti speaker");
        reg("au242_amt", "Amount", "Kekuatan");
        reg("au242_low", "Low", "Rendah");
        reg("au242_med", "Medium", "Sedang");
        reg("au242_high", "High", "Tinggi");
        reg("au242_conv", "Convolution (hall)", "Konvolusi (hall)");
        reg("au242_conv_d", "FFT convolution with a generated hall impulse response",
                "Konvolusi FFT dengan impulse response hall ter-generate");
        reg("au242_spatial", "Spatial audio / Audio 3D", "Audio spasial / Audio 3D");
        reg("au242_spatial_d", "Same switch as in Volume & Equalizer (one state, two places)",
                "Sakelar yang sama seperti di Volume & Equalizer (satu state, dua tempat)");
        reg("au242_rg", "ReplayGain (R128)", "ReplayGain (R128)");
        reg("au242_rg_d", "Measures each song (BS.1770 gated loudness) and applies the gain from the next song, target -14 LUFS",
                "Mengukur tiap lagu (kenyaringan gated BS.1770) dan menerapkan gain mulai lagu berikutnya, target -14 LUFS");
        reg("au242_norm", "Loudness normalisation", "Normalisasi kenyaringan");
        reg("au242_norm_d", "Adapts gain within the song toward -14 LUFS with a lookahead limiter",
                "Menyesuaikan gain di dalam lagu menuju -14 LUFS dengan limiter lookahead");
        reg("au242_mix", "Smart AutoMix", "Smart AutoMix"); // 248 Nova 11:59 no BETA
        reg("au242_mix_d", "Same switch as Smart AutoMix in Sound (one state)",
                "Sakelar yang sama seperti Smart AutoMix di Suara (satu state)");
        reg("au242_mixperf", "Smart AutoMix level", "Tingkat Smart AutoMix");
        // 1.32 (Nova foto 1.31: label tingkat kepanjangan -> kartu kosong raksasa, teks
        // meluber): nama tingkat PENDEK saja di chip/pilihan, keterangan pendek terpisah
        // di bawah judul baris dan di bawah nama pada dialog pilihan. Kunci lama
        // (max=Seimbang 0, bal=Tinggi 1, saver=Ultra 2) dipertahankan.
        reg("au242_perf_max", "Balanced", "Seimbang");
        reg("au242_perf_bal", "High", "Tinggi");
        reg("au242_perf_saver", "Ultra", "Ultra");
        reg("au242_perf_max_d", "Built-in DSP · 0 MB download · lightest battery",
                "DSP bawaan · unduhan 0 MB · baterai paling ringan");
        reg("au242_perf_bal_d", "Beat This! small0 + DSP key · separate download · medium battery",
                "Beat This! small0 + kunci DSP · unduhan terpisah · baterai sedang");
        reg("au242_perf_saver_d", "Beat This! final0 + DSP key + DSP structure · separate download · more battery",
                "Beat This! final0 + kunci DSP + struktur DSP · unduhan terpisah · baterai lebih besar");
        // 259 model packs: real Beat This! downloads (hash-pinned), honest status.
        reg("au242_model_builtin", "Built-in DSP analysis · 0 MB download",
                "Analisis DSP bawaan · unduhan 0 MB");
        reg("au242_model_missing", "%1$s not downloaded yet · %2$s download · built-in DSP is used until then",
                "%1$s belum diunduh · unduhan %2$s · sampai terunduh memakai DSP bawaan");
        reg("au242_model_ready", "%1$s downloaded ✓ · model beat/downbeat + DSP key apply after a song is analysed (first play: about 45 s in, then cached)",
                "%1$s terunduh ✓ · beat/downbeat model + kunci DSP berlaku setelah lagu teranalisis (putaran pertama: ±45 dtk, lalu tersimpan)");
        reg("au242_model_battery", "Analysis runs once per song on the phone (seconds of CPU), never streams extra audio. Download size above includes the shared AI engine when it is not downloaded yet.",
                "Analisis jalan sekali per lagu di HP (CPU beberapa detik), tidak streaming audio tambahan. Ukuran unduhan di atas termasuk mesin AI bersama bila belum terunduh.");
        reg("au242_model_credit", "Beat This! © Institute of Computational Perception, JKU Linz — MIT licence (code + weights). Key: DSP chroma. S-KEY / SongFormer / Demucs are not used (non-commercial weights). Stem/structure AI and Rubber Band are not available yet.",
                "Beat This! © Institute of Computational Perception, JKU Linz — lisensi MIT (kode + bobot). Kunci: DSP chroma. S-KEY / SongFormer / Demucs tidak dipakai (bobot non-komersial). Stem/struktur AI dan Rubber Band belum tersedia.");
        reg("au242_mixlen", "Automix length", "Panjang Automix");
        reg("au242_len_short", "Short", "Pendek");
        reg("au242_len_long", "Long", "Panjang");
        reg("au242_mixstyle", "Automix style", "Gaya Automix");
        reg("au242_style_smooth", "Smooth", "Halus");
        reg("au242_style_dj", "DJ", "DJ");
        reg("au242_style_firm", "Firm", "Tegas");
        reg("au242_align", "Smart audio alignment", "Penyelarasan audio cerdas");
        reg("au242_align_d", "Beat-aligns the incoming song at the Automix transition",
                "Menyelaraskan ketukan lagu masuk saat transisi Automix");
        reg("au242_silence", "Skip silence", "Lewati keheningan");
        reg("au242_silence_d", "Skips leading silence longer than 1 second in the first 15 seconds",
                "Melewati keheningan awal lebih dari 1 detik dalam 15 detik pertama");
        reg("au242_mutespk", "Disable on phone speaker", "Nonaktifkan di speaker ponsel");
        reg("au242_mutespk_d", "Silent while the phone speaker is the output; headphones/DAC unaffected",
                "Diam saat output speaker ponsel; headphone/DAC tidak terpengaruh");
        reg("au242_st_stream", "Stream", "Stream");
        reg("au242_st_device", "Device", "Perangkat");
        reg("au242_st_fallback", "Fallback · normal Android output, not bit-perfect",
                "Fallback · output Android biasa, tidak bit-perfect");
        reg("au242_st_aaudio_ok", "Oboe exclusive active", "Oboe exclusive aktif");
        reg("au242_st_aaudio_shared", "Oboe was downgraded to shared by the phone · fallback",
                "Oboe diturunkan ke shared oleh ponsel · fallback");
        reg("au242_st_aaudio_wait", "Oboe exclusive · applying…",
                "Oboe exclusive · menerapkan…");
        reg("au242_warn_t", "Turn on bit-perfect output?", "Aktifkan output bit-perfect?");
        reg("au242_warn_d", "The DAC gets the music at full scale, and the phone volume buttons may stop working. Turn the DAC or amplifier down before you play. Music will pause briefly and resume from the same position with the new output.",
                "DAC menerima musik pada skala penuh, dan tombol volume HP mungkin berhenti bekerja. Kecilkan DAC atau amplifier dulu sebelum memutar. Musik berhenti sebentar lalu lanjut dari posisi yang sama dengan output baru.");
        reg("au242_enable", "Enable", "Aktifkan");
        reg("au242_cancel", "Cancel", "Batal");
        reg("au242_applied", "Applied now", "Berlaku sekarang");
        reg("au242_st_lufs", "Last measured", "Terakhir terukur");
        reg("au242_close", "Close", "Tutup");
        // 275 P0-5: signal-chain card (read-only state, honest fallback reasons)
        Nv105T.p("sc275_g", "SIGNAL CHAIN", "RANTAI SINYAL", "CHAÎNE DU SIGNAL", "JELLÁNC", "信号チェーン", "訊號鏈");
        Nv105T.p("sc275_src", "Source", "Sumber", "Source", "Forrás", "ソース", "來源");
        Nv105T.p("sc275_dsp", "Processing", "Pemrosesan", "Traitement", "Feldolgozás", "処理", "處理");
        Nv105T.p("sc275_out", "Output", "Output", "Sortie", "Kimenet", "出力", "輸出");
        Nv105T.p("sc275_bp_on", "Bit-perfect active — DSP bypassed", "Bit-perfect aktif — DSP dilewati", "Bit-perfect actif — DSP contourné", "Bit-perfect aktív — DSP megkerülve", "ビットパーフェクト有効 — DSP バイパス", "Bit-perfect 已啟用 — 略過 DSP");
        Nv105T.p("sc275_bp_fb", "Bit-perfect on, but not engaged — normal Android output", "Bit-perfect hidup, tapi belum aktif — output Android biasa", "Bit-perfect activé mais non engagé — sortie Android normale", "Bit-perfect be, de nem aktív — normál Android kimenet", "ビットパーフェクト ON だが未作動 — 通常の Android 出力", "Bit-perfect 已開啟但未生效 — 一般 Android 輸出");
        Nv105T.p("sc275_bp_off", "Bit-perfect off — normal Android output", "Bit-perfect mati — output Android biasa", "Bit-perfect désactivé — sortie Android normale", "Bit-perfect ki — normál Android kimenet", "ビットパーフェクト OFF — 通常の Android 出力", "Bit-perfect 關閉 — 一般 Android 輸出");
        Nv105T.p("sc275_none", "none", "tidak ada", "aucun", "nincs", "なし", "無");
        Nv105T.p("sc275_skipped", "skipped (bit-perfect)", "dilewati (bit-perfect)", "contourné (bit-perfect)", "megkerülve (bit-perfect)", "バイパス（ビットパーフェクト）", "略過（bit-perfect）");
        Nv105T.p("sc275_norm", "Loudness normalisation −14 dB", "Normalisasi kenyaringan −14 dB", "Normalisation −14 dB", "Hangerő-normalizálás −14 dB", "音量正規化 −14 dB", "響度正規化 −14 dB");
        Nv105T.p("sc275_spk", "Phone speaker", "Speaker ponsel", "Haut-parleur du téléphone", "Telefon hangszórója", "スマホのスピーカー", "手機喇叭");
        Nv105T.p("sc275_ext", "External output", "Output eksternal", "Sortie externe", "Külső kimenet", "外部出力", "外部輸出");
        Nv105T.p("sc275_lock", "Lock volume at 100%", "Kunci volume di 100%", "Verrouiller le volume à 100 %", "Hangerő rögzítése 100%-on", "音量を 100% に固定", "將音量鎖定為 100%");
        Nv105T.p("sc275_lock_d", "Only while bit-perfect is really active; volume is then set on the DAC/amplifier", "Hanya saat bit-perfect benar-benar aktif; volume lalu diatur di DAC/amplifier", "Uniquement quand le bit-perfect est réellement actif ; le volume se règle alors sur le DAC/ampli", "Csak amikor a bit-perfect tényleg aktív; a hangerőt ilyenkor a DAC/erősítő állítja", "ビットパーフェクトが実際に有効なときだけ。その場合音量は DAC/アンプ側で調整", "僅在 bit-perfect 真正生效時；屆時音量由 DAC/擴大機控制");
        Nv105T.p("sc275_lock_wait", "Waiting for bit-perfect to engage — not locking yet", "Menunggu bit-perfect aktif — belum mengunci", "En attente de l'engagement bit-perfect — pas encore de verrouillage", "Várakozás a bit-perfect aktiválására — még nem rögzít", "ビットパーフェクトの作動待ち — まだ固定していません", "等待 bit-perfect 生效 — 尚未鎖定");
    }
    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }

    /** 262: model status only here; download/delete live in Penyimpanan > Alat AI (button opens that page). */
    static void modelPackRow(LinearLayout root, final Activity a, final Nv120.Th th, final int level) {
        final TextView st = Nv120.tv(a, "", 12, th.fg2, false);
        st.setPadding(Nv120.dp(a, 4), 0, Nv120.dp(a, 4), Nv120.dp(a, 2));
        root.addView(st);
        final TextView btn = Nv120Pl.pill(a, th, "", true);
        LinearLayout btnRow = new LinearLayout(a);
        btnRow.setGravity(Gravity.END);
        btnRow.setPadding(0, Nv120.dp(a, 2), Nv120.dp(a, 4), Nv120.dp(a, 2));
        btnRow.addView(btn);
        root.addView(btnRow);
        TextView batt = Nv120.tv(a, t("au242_model_battery"), 11, th.fg2, false);
        batt.setPadding(Nv120.dp(a, 4), 0, Nv120.dp(a, 4), Nv120.dp(a, 2));
        root.addView(batt);
        TextView credit = Nv120.tv(a, t("au242_model_credit"), 11, th.fg2, false);
        credit.setPadding(Nv120.dp(a, 4), 0, Nv120.dp(a, 4), Nv120.dp(a, 8));
        root.addView(credit);
        final long[] frozenNeed = {0};
        final Runnable[] refresh = new Runnable[1];
        refresh[0] = new Runnable() { public void run() {
            if (!st.isAttachedToWindow() && st.getWindowToken() == null) return;
            String name = Nv259BeatPure.MODEL_NAME[level];
            int status = Nv259Beat.status(a, level);
            if (status == Nv259Beat.ST_UNSUPPORTED) {
                st.setText(Nv259Beat.t("bt259_na"));
                btn.setVisibility(View.GONE);
                return;
            }
            if (status == Nv259Beat.ST_READY) {
                st.setText(f("au242_model_ready", name));
                btn.setVisibility(View.GONE);   // ready: status only, nothing to manage here
            } else if (status == Nv259Beat.ST_DOWNLOADING) {
                Nv259Beat.Job j = Nv259Beat.job;
                if (frozenNeed[0] == 0) frozenNeed[0] = Nv259Beat.needBytes(a, level);
                st.setText(f("au242_model_missing", name, Nv259Beat.mb(frozenNeed[0])));
                btn.setVisibility(View.VISIBLE);
                btn.setText(Nv105T.f("ai262_status_dl", name, j == null ? 0 : j.pct));
                NvUtil.MAIN.postDelayed(refresh[0], 700);
            } else {
                frozenNeed[0] = 0;
                long need = Nv259Beat.needBytes(a, level);
                st.setText(f("au242_model_missing", name, Nv259Beat.mb(need)));
                btn.setVisibility(View.VISIBLE);
                btn.setText(Nv105T.t("ai262_open"));
            }
        }};
        btn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Nv262AiTools.open(a, new Runnable() { public void run() { refresh[0].run(); } });
        }});
        refresh[0].run();
        NvUtil.MAIN.postDelayed(refresh[0], 400);   // first attach
    }

    // ================================================================ prefs (cached volatiles)
    static SharedPreferences sp() { try { return NvCtx.prefs(); } catch (Throwable t) { return null; } }
    static volatile boolean loaded;
    static volatile int prec, resample, mixLen, mixStyle, mixPerf, xfeedAmt, convWet;
    static volatile boolean lowDac, dither, rg, norm, conv, xfeed, align = true, skipSilence, muteSpk;
    static volatile String dacPref = "";

    static void load() {
        if (loaded) return;
        loaded = true;
        SharedPreferences p = sp();
        if (p == null) return;
        prec = p.getInt(K_PREC, Nv242AudioPure.PREC_STREAM);
        resample = p.getInt(K_RESAMPLE, Nv242AudioPure.RESAMPLE_HQ);   // 265: HQ resampling default (unset only)
        mixLen = p.getInt(K_MIXLEN, Nv242AudioPure.MIXLEN_AUTO);
        mixStyle = p.getInt(K_MIXSTYLE, Nv242AudioPure.MIXSTYLE_AUTO);
        mixPerf = p.getInt(K_MIXPERF, Nv242AudioPure.MIXPERF_MAX);
        xfeedAmt = p.getInt(K_XFEED_AMT, 1);
        convWet = p.getInt(K_CONV_WET, 1);
        lowDac = p.getBoolean(K_LOWDAC, false);
        dither = p.getBoolean(K_DITHER, true);   // 265: TPDF dither default (unset only)
        rg = p.getBoolean(K_RG, false);
        norm = p.getBoolean(K_NORM, false);
        conv = p.getBoolean(K_CONV, false);
        xfeed = false; // 248 Crossfeed deleted (Nova 12:01)
        align = p.getBoolean(K_ALIGN, true);
        skipSilence = p.getBoolean(K_SILENCE, false);
        muteSpk = p.getBoolean(K_MUTE_SPK, false);
        String d = p.getString(K_DAC, "");
        dacPref = d == null ? "" : d;
    }
    static void putInt(String k, int v) { SharedPreferences p = sp(); if (p != null) p.edit().putInt(k, v).apply(); loaded = false; load(); }
    static void putBool(String k, boolean v) { SharedPreferences p = sp(); if (p != null) p.edit().putBoolean(k, v).apply(); loaded = false; load(); }

    // getters used by other classes (same package)
    static int mixLen() { return 0; } // 248 automatic internal
    static int mixStyle() { return 0; } // 248 automatic internal
    static int mixPerfStride() { load(); return 1; } // 248 Seimbang=current stride; Tinggi/Ultra deeper, not coarser
    static int mixLevel() { load(); return mixPerf; }
    static boolean alignOn() { load(); return align; }
    static String dacPref() { load(); return dacPref; }

    /** Any new DSP that needs the float path in Nv119Fx (never while bypassed). */
    static boolean dspActive() {
        load();
        return xfeed || conv || rg || norm || muteSpk || skipSilence
                || prec == Nv242AudioPure.PREC_24 || dither   // 1.22: dither alone was a shell (passthrough returned before encode)
                || Nv325.on();   // 325: AutoEQ pintar (impor ParametricEQ) butuh jalur float DSP
    }

    // ================================================================ output choice / status
    static final int OUT_OFF = 0, OUT_AUTO = 1, OUT_A14 = 2, OUT_DRIVER = 3, OUT_AAUDIO = 4;
    static int outputChoice() {
        if (!Nv148Bp.on()) return OUT_OFF;
        switch (Nv172BitPerfectPipeline.mode()) {
            case Nv172BitPerfectPure.MODE_ANDROID14: return OUT_A14;
            case Nv172BitPerfectPure.MODE_DRIVER: return OUT_DRIVER;
            case Nv172BitPerfectPure.MODE_AAUDIO: return OUT_AAUDIO;
            default: return OUT_AUTO;
        }
    }
    static void setOutputChoice(int c) {
        switch (c) {
            case OUT_OFF:
                Nv242Aaudio.streamReset();
                Nv148Bp.set(false);
                break;
            case OUT_A14: Nv172BitPerfectPipeline.setMode(Nv172BitPerfectPure.MODE_ANDROID14); Nv148Bp.set(true); break;
            case OUT_DRIVER: Nv172BitPerfectPipeline.setMode(Nv172BitPerfectPure.MODE_DRIVER); Nv148Bp.set(true); break;
            case OUT_AAUDIO: Nv172BitPerfectPipeline.setMode(Nv172BitPerfectPure.MODE_AAUDIO); Nv148Bp.set(true); break;
            default: Nv172BitPerfectPipeline.setMode(Nv172BitPerfectPure.MODE_AUTO); Nv148Bp.set(true); break;
        }
        bump();
    }
    /**
     * 1.22: apply an output/format change NOW. Root cause of "only a shell": the AAudio/USB tap
     * and the precision/resampling format were only (re)configured in onConfigure/onFlush, i.e.
     * at the next song. Re-preparing the same queue at the same position reconfigures the audio
     * sink: music stops briefly and resumes from the same position with the new output.
     */
    static void applyNow() {
        try {
            final androidx.media3.exoplayer.ExoPlayerImpl p = Nv119Menu.player();
            if (p == null || p.getCurrentMediaItem() == null) { bump(); return; }
            final long pos = Math.max(0, p.getCurrentPosition());
            final int idx = p.getCurrentMediaItemIndex();
            final boolean was = p.getPlayWhenReady();
            // stop+prepare keeps the whole queue and forces the audio sink to reconfigure
            // (onConfigure -> new output/format), then resume at the same position.
            p.stop();
            p.prepare();
            p.seekTo(idx, pos);
            p.setPlayWhenReady(was);
            Log.i(TAG, "applyNow pos=" + pos + " was=" + was);
        } catch (Throwable t) { Log.w(TAG, "applyNow", t); }
        bump();
        // status line refresh once the new stream has had a chance to engage/fall back
        try {
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                bump();
                try { if (dlg != null && dlg.isShowing()) refreshSheet(NvCtx.activity(), dlg); } catch (Throwable ignored) {}
            } }, 900);
        } catch (Throwable ignored) {}
    }

    /** Warning dialog like the reference app, in the app language, before enabling bit-perfect. */
    static void warnThenApply(final Activity a, final Dialog parent, final int choice) {
        if (choice == OUT_OFF || choice == outputChoice()) { setOutputChoice(choice); applyNow(); return; }
        Nv120.Th th = Nv120.th(a);
        final Dialog d = new Dialog(a);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(solidBox(th.bg, Nv120.dp(a, 24), th.line));
        root.setPadding(Nv120.dp(a, 22), Nv120.dp(a, 22), Nv120.dp(a, 22), Nv120.dp(a, 14));
        TextView tt = Nv120.tv(a, t("au242_warn_t"), 18, th.fg, true);
        tt.setGravity(Gravity.CENTER);
        root.addView(tt);
        TextView dd = Nv120.tv(a, t("au242_warn_d") + "\n\n" + outputName(choice), 14, th.fg2, false);
        dd.setGravity(Gravity.CENTER);
        dd.setPadding(0, Nv120.dp(a, 12), 0, Nv120.dp(a, 18));
        root.addView(dd);
        TextView en = Nv120.tv(a, t("au242_enable"), 16, th.onAcc, true);
        en.setGravity(Gravity.CENTER);
        en.setBackground(solidBox(th.acc, Nv120.dp(a, 18), 0));
        en.setPadding(0, Nv120.dp(a, 13), 0, Nv120.dp(a, 13));
        en.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try { d.dismiss(); } catch (Throwable ignored) {}
            setOutputChoice(choice);
            applyNow();
            try { refreshSheet(a, parent); } catch (Throwable ignored) {}
        } });
        root.addView(en);
        TextView ca = Nv120.tv(a, t("au242_cancel"), 16, th.fg, true);
        ca.setGravity(Gravity.CENTER);
        ca.setPadding(0, Nv120.dp(a, 14), 0, Nv120.dp(a, 10));
        ca.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try { d.dismiss(); } catch (Throwable ignored) {}
        } });
        root.addView(ca);
        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.86f),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(0.6f);
        }
        d.show();
    }

    /**
     * Opaque bubble-glass box for this sheet: Nv120.box at Jumlah kaca Tinggi uses alpha
     * 0x66/0x4D, so the settings text behind the sheet showed through and overlapped (Nova
     * photo 08:42). Same glossy edge/highlight, near-opaque fill, readable at Tinggi.
     */
    static android.graphics.drawable.GradientDrawable solidBox(int fill, float rPx, int stroke) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        int rgb = fill & 0x00FFFFFF;
        boolean bubble = false;
        try { bubble = Nv174Ui.glassAmtMode() == 0; } catch (Throwable ignored) {}
        if (bubble) {
            g.setOrientation(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM);
            g.setColors(new int[]{0xF2FFFFFF & (0xFF000000 | rgb) | 0xE6000000,
                    0xF5000000 | rgb, 0xFA000000 | rgb});
            g.setStroke(3, 0xCCFFFFFF);
        } else {
            g.setColor(0xFF000000 | rgb);
            if (stroke != 0) g.setStroke(1, stroke);
        }
        g.setCornerRadius(rPx);
        return g;
    }

    static String outputName(int c) {
        switch (c) {
            case OUT_OFF: return t("au242_off");
            case OUT_A14: return t("au242_a14");
            case OUT_DRIVER: return t("au242_driver");
            case OUT_AAUDIO: return t("au242_aaudio");
            default: return t("au242_auto");
        }
    }
    static String outputStatus() {
        int c = outputChoice();
        if (c == OUT_OFF) return t("au242_off");
        if (c == OUT_AAUDIO) {
            if (Nv242Aaudio.engaged) return t("au242_st_aaudio_ok") + " · " + Nv242Aaudio.state();
            if (Nv242Aaudio.lastReason == Nv242Aaudio.R_SHARED) return t("au242_st_aaudio_shared");
            if (Nv242Aaudio.lastReason == Nv242Aaudio.R_FAIL || Nv242Aaudio.lastReason == Nv242Aaudio.R_NOLIB
                    || Nv242Aaudio.lastReason == Nv242Aaudio.R_RATE) return t("au242_st_fallback");
            return t("au242_st_aaudio_wait");
        }
        try { return Nv148Bp.state(); } catch (Throwable t) { return outputName(c); }
    }
    static String precisionName(int p) {
        switch (p) {
            case Nv242AudioPure.PREC_16: return t("au242_prec16");
            case Nv242AudioPure.PREC_24: return t("au242_prec24");
            case Nv242AudioPure.PREC_FLOAT32: return t("au242_prec32");
            default: return t("au242_prec_stream");
        }
    }
    /** Honest device/stream precision line. */
    static String precisionStatus() {
        load();
        String stream = Nv172BitPerfectPure.formatLabel(Nv148Bp.streamRate, Nv148Bp.streamEnc, Nv148Bp.streamCh);
        StringBuilder sb = new StringBuilder();
        sb.append(t("au242_st_stream")).append(' ').append(stream);
        int path = Nv172BitPerfectPipeline.path();
        if (path == Nv172BitPerfectPure.PATH_ANDROID14 && Nv148Bp.appliedEnc != 0)
            sb.append(" → ").append(Nv172BitPerfectPure.formatLabel(Nv148Bp.appliedRate, Nv148Bp.appliedEnc, Nv148Bp.appliedCh));
        else if (path == Nv172BitPerfectPure.PATH_AAUDIO)
            sb.append(" → AAudio ").append(Nv242Aaudio.state());
        else if (path == Nv172BitPerfectPure.PATH_DRIVER)
            sb.append(" → ").append(t("au242_driver"));
        else {
            int nativeRate = deviceNativeRate();
            if (nativeRate > 0) sb.append(" · ").append(t("au242_st_device")).append(' ')
                    .append(Nv172BitPerfectPure.khz(nativeRate));
            sb.append(" · ").append(precisionName(prec));
            // 258: honest float fallback label (24-bit float container too)
            if (floatFallbackActive() && (prec == Nv242AudioPure.PREC_FLOAT32
                    || prec == Nv242AudioPure.PREC_24 || conv || rg || norm))
                sb.append("\n").append(t("au242_prec_fb"));
        }
        return sb.toString();
    }
    static int deviceNativeRate() {
        try {
            Context c = NvCtx.ctx();
            if (c == null) return 0;
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            String v = am == null ? null : am.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE);
            return v == null ? 0 : Integer.parseInt(v);
        } catch (Throwable t) { return 0; }
    }
    static int[] usbDacRates() {
        try {
            Context c = NvCtx.ctx();
            if (c == null) return null;
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return null;
            for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                int ty = d.getType();
                if (ty == AudioDeviceInfo.TYPE_USB_DEVICE || ty == AudioDeviceInfo.TYPE_USB_HEADSET)
                    return d.getSampleRates();
            }
        } catch (Throwable ignored) {}
        return null;
    }

    /**
     * Nv119Fx.onConfigure: {outRate, outEnc} to declare downstream. Precision float/24 and HQ
     * resampling only when not bypassed and stereo/mono; otherwise the stream format unchanged.
     * Downstream taps accept float (Nv152A3dTap formatOk, Nv151UsbTap srcBits float=24).
     */
    static int[] outputFormat(int inRate, int inEnc, int ch, boolean bypass) {
        load();
        int outRate = inRate, outEnc = inEnc;
        // AAudio exclusive must receive the exact stream; precision/resampling would defeat it.
        // If the exclusive open then fails, DSP still applies at the stream format (fallback).
        try { if (Nv242Aaudio.wanted() || Nv148Bp.onCache) return new int[]{inRate, inEnc}; } catch (Throwable ignored) {}   // any bit-perfect path wanted: exact stream
        if (!bypass && ch >= 1 && ch <= 2) {
            outEnc = Nv242AudioPure.precisionEnc(prec, inEnc, false);
            if (resample == Nv242AudioPure.RESAMPLE_HQ || lowDac) {
                int target = 0;
                int[] dacRates = usbDacRates();
                if (lowDac && dacRates != null && dacRates.length > 0)
                    target = Nv242AudioPure.lowDacRate(inRate, dacRates);
                if (target <= 0 && resample == Nv242AudioPure.RESAMPLE_HQ)
                    target = deviceNativeRate();
                if (target > 0 && target != inRate) outRate = target;
            }
            // DSP that needs float headroom forces a float container
            if ((xfeed || conv || rg || norm) && outEnc == 2 && prec == Nv242AudioPure.PREC_STREAM)
                outEnc = 4;
        }
        // 258 (Nova 19:52+19:53): 32-bit float AND 24-bit (float container)
        // both lag on the TECNO LI7 and end in AUDIO_OUTPUT "output not
        // responding" — the float AudioTrack path, not the DSP maths. Probe
        // the float output before declaring it; if it is not usable, or it
        // already failed once this session (floatBroken, set by the
        // Nv152Aq watchdog on a 5xxx error), declare 16-bit PCM instead.
        // DSP still runs in float internally and Nv119Fx encodes with TPDF
        // dither in fallback, so quality is kept; precisionStatus() labels
        // the fallback honestly. Bit-perfect/bypass paths never reach here
        // (exact stream returned above), USB DAC bit-perfect unaffected.
        floatFallback = false;
        if (outEnc == 4 && !bypass) {
            if (floatBroken || !probeFloat(outRate, ch)) {
                outEnc = 2;
                floatFallback = true;
                Log.w(TAG, "258 float output fallback -> PCM16+dither rate=" + outRate
                        + " broken=" + floatBroken);
            }
        }
        return new int[]{outRate, outEnc};
    }

    // 258 float-output probe/fallback state (see outputFormat)
    static volatile boolean floatBroken;     // AUDIO_OUTPUT seen with float declared
    static volatile boolean floatFallback;   // last outputFormat fell back to PCM16
    static int probeRate = -1, probeCh = -1;
    static boolean probeOk;

    static boolean probeFloat(int rate, int ch) {
        if (rate == probeRate && ch == probeCh) return probeOk;
        boolean ok = false;
        try {
            int chanMask = ch == 1 ? android.media.AudioFormat.CHANNEL_OUT_MONO
                    : android.media.AudioFormat.CHANNEL_OUT_STEREO;
            int min = android.media.AudioTrack.getMinBufferSize(rate, chanMask,
                    android.media.AudioFormat.ENCODING_PCM_FLOAT);
            ok = Nv258SerakPure.floatOutputOk(min, rate, ch);
            Log.i(TAG, "258 float probe rate=" + rate + " ch=" + ch + " minBuf=" + min + " ok=" + ok);
        } catch (Throwable t) { ok = false; }
        probeRate = rate; probeCh = ch; probeOk = ok;
        return ok;
    }

    /** Nv152Aq watchdog: float output failed at runtime; latch + report. */
    static boolean markFloatBroken() {
        load();
        boolean wasFloat = prec == Nv242AudioPure.PREC_FLOAT32
                || prec == Nv242AudioPure.PREC_24 || conv || rg || norm || xfeed;
        if (!wasFloat || floatBroken) return false;
        floatBroken = true;
        return true;
    }

    static boolean floatFallbackActive() { return floatFallback || floatBroken; }

    // ================================================================ DSP engine (per audio thread)
    static final class Engine {
        int rate;
        final Nv242AudioPure.Crossfeed xf = new Nv242AudioPure.Crossfeed();
        final Nv242AudioPure.Conv cv = new Nv242AudioPure.Conv();
        final Nv242AudioPure.Loudness loud = new Nv242AudioPure.Loudness();
        final Nv242AudioPure.Limiter lim = new Nv242AudioPure.Limiter();
        final Nv242AudioPure.Silence sil = new Nv242AudioPure.Silence();
        final Nv242AudioPure.Dither dithL = new Nv242AudioPure.Dither(0x2421);
        final Nv242AudioPure.Dither dithR = new Nv242AudioPure.Dither(0x2422);
        float gainLin = 1f, muteLin = 1f;
        long framesSinceFlush;
        long lufsAtMs;          // 258: integratedLufs() throttle (was per buffer)
        double lufsCache = Double.NaN;
        float normDbCache;
        void configure(int r) {
            rate = r;
            xf.configure(r, xfeedAmt == 0 ? 0.3f : xfeedAmt == 2 ? 0.65f : 0.45f);
            cv.configure(r, convWet == 0 ? 0.12f : convWet == 2 ? 0.35f : 0.22f);
            loud.configure(r);
            lim.configure(r);
            sil.reset();
            framesSinceFlush = 0;
            gainLin = 1f;
        }
    }
    static final ThreadLocal<Engine> ENG = new ThreadLocal<Engine>();
    static Engine engine(int rate) {
        Engine e = ENG.get();
        if (e == null) { e = new Engine(); ENG.set(e); }
        if (e.rate != rate) e.configure(rate);
        return e;
    }
    static volatile double lastLufs = Double.NaN;
    static volatile float lastPeak;
    static volatile float rgGainDb;

    /** Nv119Fx.onFlush: finalise loudness of the song that just ended, re-arm silence. */
    static void onFlush() {
        try { Nv325.resetEngine(); } catch (Throwable ignored) {}   // 325: state filter AutoEQ bersih antar lagu
        try {
            Engine e = ENG.get();
            if (e == null) return;
            double l = e.loud.integratedLufs();
            if (!Double.isNaN(l) && e.loud.seconds() >= 20) {
                lastLufs = l;
                lastPeak = e.loud.peak;
                rgGainDb = Nv242AudioPure.replayGainDb(l, e.loud.peak, -14.0);
            }
            e.loud.reset();
            e.sil.reset();
            e.xf.reset();
            e.cv.reset();
            e.lim.reset();
            e.framesSinceFlush = 0;
            e.gainLin = 1f;
        } catch (Throwable ignored) {}
    }

    static volatile boolean speakerRoute = true;
    static volatile long routeCheckedAt;
    static boolean onSpeaker() {
        long now = SystemClock.uptimeMillis();
        if (now - routeCheckedAt < 1000) return speakerRoute;
        routeCheckedAt = now;
        try {
            Context c = NvCtx.ctx();
            if (c == null) return speakerRoute;
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return speakerRoute;
            boolean external = false;
            for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                int ty = d.getType();
                if (ty == AudioDeviceInfo.TYPE_WIRED_HEADPHONES || ty == AudioDeviceInfo.TYPE_WIRED_HEADSET
                        || ty == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || ty == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                        || ty == AudioDeviceInfo.TYPE_USB_DEVICE || ty == AudioDeviceInfo.TYPE_USB_HEADSET
                        || ty == AudioDeviceInfo.TYPE_HDMI || ty == AudioDeviceInfo.TYPE_LINE_ANALOG
                        || ty == AudioDeviceInfo.TYPE_LINE_DIGITAL) external = true;
            }
            speakerRoute = !external;
        } catch (Throwable ignored) {}
        return speakerRoute;
    }

    /**
     * In-place stereo DSP from Nv119Fx (not bypassed, dspActive). Order: measure (pre-gain) ->
     * crossfeed -> convolution -> loudness gain (smoothed) -> limiter -> speaker mute ->
     * 24-bit quantise. Dither is applied at 16-bit encode (encode16).
     */
    static void process(float[] l, float[] r, int n, int rate) {
        load();
        Engine e = engine(rate);
        if (rg || norm) {
            try { e.loud.add(l, r, n); } catch (Throwable ignored) {}
        }
        if (skipSilence) {
            float pk = 0;
            for (int i = 0; i < n; i++) {
                float a = Math.abs(l[i]), b = Math.abs(r[i]);
                if (a > pk) pk = a;
                if (b > pk) pk = b;
            }
            long posMs = rate > 0 ? e.framesSinceFlush * 1000L / rate : 0;
            long durMs = rate > 0 ? n * 1000L / rate : 0;
            long target = e.sil.feed(pk, posMs, durMs);
            if (target >= 0) requestSilenceSeek(target);
        }
        e.framesSinceFlush += n;
        if (xfeed) { e.xf.configure(rate, xfeedAmt == 0 ? 0.3f : xfeedAmt == 2 ? 0.65f : 0.45f); e.xf.process(l, r, n); }
        Nv325.process(l, r, n, rate);   // 325: AutoEQ pintar sebelum konvolusi (no-op bila mati)
        if (conv) { e.cv.wet = convWet == 0 ? 0.12f : convWet == 2 ? 0.35f : 0.22f; e.cv.process(l, r, n); }
        // loudness gain
        float wantDb = 0f;
        if (rg) wantDb += rgGainDb;
        if (norm && e.loud.seconds() >= 5) {
            // 258: integratedLufs() allocates and rescans every 100 ms
            // sub-block; calling it per audio buffer (~50-100x/s) burned CPU
            // on the playback thread for a value that moves slowly. Once a
            // second is plenty (gain already glides over ~0.5 s).
            long nowMs = SystemClock.uptimeMillis();
            if (nowMs - e.lufsAtMs >= 1000L) {
                e.lufsAtMs = nowMs;
                e.lufsCache = e.loud.integratedLufs();
                e.normDbCache = Double.isNaN(e.lufsCache) ? 0f
                        : Nv242AudioPure.replayGainDb(e.lufsCache, e.loud.peak, -14.0);
            }
            wantDb += e.normDbCache;
        }
        wantDb = Math.max(-15f, Math.min(12f, wantDb));
        float wantLin = Nv242AudioPure.dbToLin(wantDb);
        boolean gainOn = wantLin != 1f || e.gainLin != 1f;
        if (gainOn) {
            float step = (wantLin - e.gainLin) / Math.max(1, rate / 2);   // ~0.5 s glide, per frame below
            for (int i = 0; i < n; i++) {
                e.gainLin += step;
                // 258: never overshoot the target inside one large buffer
                if ((step > 0 && e.gainLin > wantLin) || (step < 0 && e.gainLin < wantLin))
                    e.gainLin = wantLin;
                l[i] *= e.gainLin;
                r[i] *= e.gainLin;
            }
            if (Math.abs(e.gainLin - wantLin) < 0.001f) e.gainLin = wantLin;
        }
        // 258: limiter whenever anything upstream can push peaks over 1.0 —
        // convolution adds wet on top of full-level dry and crossfeed sums
        // channels, but before only the loudness-gain branch ran the
        // limiter, so conv/xfeed overshoots hard-clipped at encode (harsh
        // serak edge). Ceiling/lookahead unchanged; below-ceiling audio is
        // only delayed 5 ms, not reshaped.
        if (gainOn || conv || xfeed || Nv325.on()) e.lim.process(l, r, n);   // 325: boost AutoEQ juga bisa lewat 1.0
        if (muteSpk) {
            float want = onSpeaker() ? 0f : 1f;
            if (want != e.muteLin) {
                float step = (want - e.muteLin) / Math.max(1, rate / 20);   // 50 ms fade
                for (int i = 0; i < n; i++) {
                    e.muteLin += step;
                    if ((step > 0 && e.muteLin > want) || (step < 0 && e.muteLin < want)) e.muteLin = want;
                    l[i] *= e.muteLin;
                    r[i] *= e.muteLin;
                }
            } else if (want == 0f) {
                java.util.Arrays.fill(l, 0, n, 0f);
                java.util.Arrays.fill(r, 0, n, 0f);
            }
        }
        if (prec == Nv242AudioPure.PREC_24) {
            for (int i = 0; i < n; i++) {
                l[i] = Nv242AudioPure.quantize(l[i], 24, e.dithL, dither);
                r[i] = Nv242AudioPure.quantize(r[i], 24, e.dithR, dither);
            }
        }
    }

    /** 16-bit encode with optional TPDF dither (Nv119Fx encode path). */
    static short encode16(float x, boolean left) {
        load();
        // 258: caller only calls this when dither is wanted (pref or float fallback)
        if (!dither && !floatFallbackActive()) return (short) Math.max(-32768, Math.min(32767, Math.round(x * 32767f)));
        Engine e = ENG.get();
        if (e == null) { e = new Engine(); ENG.set(e); }
        return Nv242AudioPure.quantize16(x, left ? e.dithL : e.dithR, true);
    }
    static boolean ditherOn() { load(); return dither; }

    // ---- skip-silence seek (main thread, cooldown, never loops)
    static volatile String lastSeekId;
    static volatile long lastSeekAt;
    static void requestSilenceSeek(final long targetMs) {
        try {
            NvUtil.MAIN.post(new Runnable() { public void run() {
                try {
                    if (Nv148Bp.bypass()) return;   // died while posting
                    androidx.media3.exoplayer.ExoPlayerImpl p = Nv119Menu.player();
                    if (p == null || !p.isPlaying()) return;
                    long pos = p.getCurrentPosition(), dur = p.getDuration();
                    String id = p.getCurrentMediaItem() == null ? null : p.getCurrentMediaItem().mediaId;
                    long now = SystemClock.uptimeMillis();
                    if (id != null && id.equals(lastSeekId) && now - lastSeekAt < 60000) return;
                    if (pos > 15000 || pos >= targetMs) return;          // music already audible
                    if (dur > 0 && targetMs >= dur - 1000) return;
                    lastSeekId = id;
                    lastSeekAt = now;
                    p.seekTo(targetMs);
                    Log.i(TAG, "skip silence -> " + targetMs + "ms (was " + pos + ")");
                } catch (Throwable t) { Log.w(TAG, "silence seek", t); }
            } });
        } catch (Throwable ignored) {}
    }

    // ================================================================ settings row + sheet
    static final ParcelableSnapshotMutableFloatState VER = new ParcelableSnapshotMutableFloatState(0f);
    private static List<Object> rows;
    static void bump() {
        try { NvUtil.MAIN.post(new Runnable() { public void run() { VER.setFloatValue(VER.getFloatValue() + 1f); } }); }
        catch (Throwable ignored) {}
    }

    /** One row in Pengaturan › Suara (after Nv184Focus/Nv146Aq via Nv137Hub), opens the sheet. */
    static List addRows(List out) {
        if (out == null || out.isEmpty()) return out;
        try {
            androidx.compose.ui.graphics.painter.Painter icon = null;
            for (Object o : out) {
                if (rows != null && rows.contains(o)) return out;   // never twice
                if (icon == null && o instanceof Material3SettingsItem) icon = ((Material3SettingsItem) o).icon;
            }
            if (rows == null) {
                rows = new ArrayList<Object>();
                rows.add(new Material3SettingsItem(icon,
                        new Function2() { public Object invoke(Object c, Object i) {
                            com.novarion.app.nvc.NvC.text(t("au242_title"), (Composer) c);
                            return Unit.INSTANCE;
                        } },
                        new Function2() { public Object invoke(Object c, Object i) {
                            try { VER.getFloatValue(); } catch (Throwable ignored) {}
                            String s;
                            try { s = outputName(outputChoice()) + " · " + precisionStatus(); }
                            catch (Throwable t) { s = t("au242_desc"); }
                            com.novarion.app.nvc.NvC.text(s, (Composer) c);
                            return Unit.INSTANCE;
                        } },
                        (ComposableLambdaImpl) null, false, false, true,
                        new Function0() { public Object invoke() {
                            try { openSheet(NvCtx.activity()); } catch (Throwable t) { Log.w(TAG, "sheet", t); }
                            return Unit.INSTANCE;
                        } }, 0));
            }
            ArrayList<Object> r = new ArrayList<Object>(out.size() + 1);
            r.addAll(out);
            r.addAll(rows);
            return r;
        } catch (Throwable t) { Log.w(TAG, "row", t); return out; }
    }

    // ---- sheet UI (own views, theme colours from Nv120.th like the other sheets)
    static Dialog dlg;
    static ScrollView sheetSc;   // 1.32: ScrollView yang sama dipakai ulang saat refresh (scroll tidak reset)
    static void openSheet(final Activity a) {
        if (a == null) return;
        load();
        sheetSc = null;   // buka baru = mulai dari atas
        final Dialog d = new Dialog(a);
        dlg = d;
        d.setContentView(sheetContent(a, d));
        d.setCanceledOnTouchOutside(true);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, (int) (a.getResources().getDisplayMetrics().heightPixels * 0.92f));
            w.setDimAmount(0.55f);
        }
        d.show();
    }
    static void refreshSheet(Activity a, Dialog d) {
        if (d == null || d != dlg) return;   // jangan rebut ScrollView sheet yang sedang tampil
        // 1.32 (Nova 12:58): toggle/pilihan dulu membangun ScrollView BARU lewat
        // setContentView, jadi scrollY reset 0 dan menu lompat ke atas. Sekarang
        // ScrollView yang sama dipakai ulang (hanya isinya diganti) + jangkar baris
        // teratas dipulihkan setelah layout, jadi perubahan tinggi konten di atas
        // posisi layar (mis. baris kredit Automix muncul/hilang) tidak menggeser tampilan.
        int[] an = scrollAnchor(sheetSc);
        try { d.setContentView(sheetContent(a, d)); } catch (Throwable ignored) {}
        restoreScroll(sheetSc, an);
        bump();
    }

    /** {scrollY, indeks anak teratas yang terlihat, offset anak itu dari atas viewport} atau null di atas. */
    static int[] scrollAnchor(ScrollView sc) {
        try {
            if (sc == null) return null;
            int y = sc.getScrollY();
            if (y <= 0) return null;
            View c = sc.getChildCount() > 0 ? sc.getChildAt(0) : null;
            if (!(c instanceof ViewGroup)) return new int[]{y, -1, 0};
            ViewGroup root = (ViewGroup) c;
            for (int i = 0; i < root.getChildCount(); i++) {
                View ch = root.getChildAt(i);
                if (ch.getBottom() > y) return new int[]{y, i, ch.getTop() - y};
            }
            return new int[]{y, -1, 0};
        } catch (Throwable t) { return null; }
    }

    static void applyScroll(ScrollView sc, int[] an) {
        try {
            View c = sc.getChildCount() > 0 ? sc.getChildAt(0) : null;
            if (c == null || sc.getHeight() <= 0 || c.getHeight() <= 0) return;
            int target = an[0];
            if (an[1] >= 0 && c instanceof ViewGroup && an[1] < ((ViewGroup) c).getChildCount())
                target = ((ViewGroup) c).getChildAt(an[1]).getTop() - an[2];
            int max = Math.max(0, c.getHeight() - sc.getHeight());
            if (target > max) target = max;
            if (target < 0) target = 0;
            sc.scrollTo(0, target);
        } catch (Throwable ignored) {}
    }

    static void restoreScroll(final ScrollView sc, final int[] an) {
        if (sc == null || an == null) return;
        try { sc.scrollTo(0, an[0]); } catch (Throwable ignored) {}
        try {
            sc.getViewTreeObserver().addOnGlobalLayoutListener(
                    new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
                        public void onGlobalLayout() {
                            try { sc.getViewTreeObserver().removeOnGlobalLayoutListener(this); }
                            catch (Throwable ignored) {}
                            applyScroll(sc, an);
                        }
                    });
        } catch (Throwable ignored) {}
        try { sc.post(new Runnable() { public void run() { applyScroll(sc, an); } }); }
        catch (Throwable ignored) {}
    }

    // ================================================================ 275 P0-5 signal chain
    static final String K_VOLLOCK = "nv275_vol_lock";
    static boolean volLockOn() {
        SharedPreferences p = sp();
        return p != null && p.getBoolean(K_VOLLOCK, false);
    }
    static volatile boolean volLockTicking;
    /** From Nv105.init: enforce a saved volume lock after restart (ticker only runs while the lock is on). */
    static void initVolLock() { if (volLockOn()) volLockTick(); }
    static void volLockTick() {
        if (volLockTicking) return;
        volLockTicking = true;
        NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
            volLockTicking = false;
            if (!volLockOn()) return;
            enforceVolLock();
            volLockTick();
        } }, 2000);
    }
    /** Lock bites only while a bit-perfect path is really engaged (Nv275Pure.volLockApplies). */
    static void enforceVolLock() {
        try {
            boolean bypass = false;
            try { bypass = Nv148Bp.bypass(); } catch (Throwable ignored) {}
            if (!Nv275Pure.volLockApplies(volLockOn(), bypass)) return;
            com.metrolist.music.playback.MusicService svc = Nv119Menu.service();
            if (svc == null || svc.playerVolume == null) return;
            Object v = svc.playerVolume.getValue();
            if (!(v instanceof Float) || ((Float) v).floatValue() != 1f)
                svc.playerVolume.setValue(Float.valueOf(1f));
        } catch (Throwable ignored) {}
    }

    /** One readable card: source -> processing (active/skipped) -> output + honest bit-perfect verdict. */
    static void signalChain(LinearLayout root, Activity a, Nv120.Th th, final Dialog d) {
        load();
        group(root, a, th, t("sc275_g"));
        boolean bypass = false;
        try { bypass = Nv148Bp.bypass(); } catch (Throwable ignored) {}
        int verdict = Nv275Pure.bpVerdict(Nv148Bp.on(), bypass);

        String src = Nv172BitPerfectPure.formatLabel(Nv148Bp.streamRate, Nv148Bp.streamEnc, Nv148Bp.streamCh);
        try {
            com.metrolist.music.models.MediaMetadata m = Nv119Ambient.now();
            if (m != null && m.title != null && m.title.length() > 0) src = m.title + "\n" + src;
        } catch (Throwable ignored) {}
        try { if (Nv152Aq.bitExactNow()) src += " · Lossless"; } catch (Throwable ignored) {}

        String dsp;
        if (bypass) {
            dsp = t("sc275_skipped");
        } else {
            StringBuilder b = new StringBuilder();
            try { if (Nv152A3d.on()) addDsp(b, "Audio 3D (" + t(Nv152A3d.effectiveEngine() == Nv152A3d.ENGINE_STEAM ? "a3d152_amu"
                    : Nv152A3d.effectiveEngine() == Nv152A3d.ENGINE_OPENAL ? "a3d152_oal" : "a3d152_res") + ")"); } catch (Throwable ignored) {}
            try { if (NvSound.eqOn || NvSound.bass > 0 || NvSound.virt > 0) addDsp(b, "EQ"); } catch (Throwable ignored) {}
            if (conv) addDsp(b, t("au242_conv"));
            if (resample == 1) addDsp(b, t("au242_resample") + " HQ");
            if (dither) addDsp(b, t("au242_dither"));
            if (rg) addDsp(b, t("au242_rg"));
            if (norm) addDsp(b, t("au242_norm"));
            addDsp(b, t("sc275_norm"));   // Nv116 locked BALANCED -14, always on outside bypass
            dsp = b.length() == 0 ? t("sc275_none") : b.toString();
        }

        String out = (onSpeaker() ? t("sc275_spk") : t("sc275_ext"));
        int nativeRate = deviceNativeRate();
        if (nativeRate > 0) out += " · " + Nv172BitPerfectPure.khz(nativeRate);
        out += "\n" + (verdict == 2 ? t("sc275_bp_on") : verdict == 1 ? t("sc275_bp_fb") : t("sc275_bp_off"));
        String st = outputStatus();
        if (st != null && st.length() > 0 && !st.equals(t("au242_off"))) out += "\n" + st;

        root.addView(rowBase(a, th, t("sc275_src"), src, null));
        root.addView(rowBase(a, th, t("sc275_dsp"), dsp, null));
        root.addView(rowBase(a, th, t("sc275_out"), out, null));
        boolean lock = volLockOn();
        String lockDesc = t("sc275_lock_d") + (lock && verdict != 2 ? "\n" + t("sc275_lock_wait") : "");
        toggleRow(root, a, th, d, t("sc275_lock"), lockDesc, lock,
                new Tog() { public void set(boolean v) {
                    SharedPreferences p = sp();
                    if (p != null) p.edit().putBoolean(K_VOLLOCK, v).apply();
                    if (v) { enforceVolLock(); volLockTick(); }
                } });
    }
    static void addDsp(StringBuilder b, String s) {
        if (b.length() > 0) b.append(" · ");
        b.append(s);
    }

    static View sheetContent(final Activity a, final Dialog d) {
        Nv120.Th th = Nv120.th(a);
        ScrollView sc = sheetSc;
        if (sc == null || sc.getContext() != a) sc = new ScrollView(a);
        sheetSc = sc;
        sc.setBackground(solidBox(th.bg, Nv120.dp(a, 24), th.line));
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Nv120.dp(a, 18), Nv120.dp(a, 18), Nv120.dp(a, 18), Nv120.dp(a, 24));
        sc.removeAllViews();
        sc.addView(root);

        TextView title = Nv120.tv(a, t("au242_title"), 20, th.fg, true);
        root.addView(title);
        TextView sub = Nv120.tv(a, t("au242_desc"), 13, th.fg2, false);
        sub.setPadding(0, Nv120.dp(a, 4), 0, Nv120.dp(a, 6));
        root.addView(sub);

        // 275 P0-5: signal chain first — what is really happening to the audio right now
        try { signalChain(root, a, th, d); } catch (Throwable t) { Log.w(TAG, "signal chain", t); }

        // OUTPUT
        group(root, a, th, t("au242_g_output"));
        choiceRow(root, a, th, d, t("au242_out"), t("au242_out_d") + "\n" + outputStatus(),
                outputName(outputChoice()),
                new String[]{t("au242_off"), t("au242_auto"), t("au242_a14"), t("au242_driver"), t("au242_aaudio")},
                new String[]{t("au242_out_off_d"), t("au242_out_auto_d"), t("au242_out_a14_d"),
                        t("au242_out_driver_d"), t("au242_out_oboe_d")},
                t("au242_out_note"),
                outputChoice(), new Pick() { public void pick(int i) { warnThenApply(a, d, i); } });
        choiceRow(root, a, th, d, t("au242_prec"), t("au242_prec_d") + "\n" + precisionStatus(),
                precisionName(prec),
                new String[]{t("au242_prec_stream"), t("au242_prec16"), t("au242_prec24"), t("au242_prec32")},
                prec, new Pick() { public void pick(int i) { prec = i; floatBroken = false; probeRate = -1; putInt(K_PREC, i); applyNow(); } });   // 258: explicit re-pick retries float once
        dacRow(root, a, th, d);
        toggleRow(root, a, th, d, t("au242_lowdac"), t("au242_lowdac_d"), lowDac,
                new Tog() { public void set(boolean v) { lowDac = v; putBool(K_LOWDAC, v); applyNow(); } });
        choiceRow(root, a, th, d, t("au242_resample"), t("au242_resample_d"),
                resample == 1 ? t("au242_resample_hq") : t("au242_off"),
                new String[]{t("au242_off"), t("au242_resample_hq")},
                resample, new Pick() { public void pick(int i) { resample = i; putInt(K_RESAMPLE, i); applyNow(); } });
        toggleRow(root, a, th, d, t("au242_dither"), t("au242_dither_d"), dither,
                new Tog() { public void set(boolean v) { dither = v; putBool(K_DITHER, v); } });

        // DSP
        group(root, a, th, t("au242_g_dsp"));
        // 248: Crossfeed + Kekuatan Crossfeed deleted (Nova 12:01)
        toggleRow(root, a, th, d, t("au242_conv"), t("au242_conv_d"), conv,
                new Tog() { public void set(boolean v) { conv = v; putBool(K_CONV, v); } });
        choiceRow(root, a, th, d, t("au242_conv") + " · " + t("au242_amt"), "",
                amtName(convWet), amtNames(), convWet,
                new Pick() { public void pick(int i) { convWet = i; putInt(K_CONV_WET, i); } });
        toggleRow(root, a, th, d, t("au242_spatial"), t("au242_spatial_d"), Nv152A3d.on(),
                new Tog() { public void set(boolean v) { Nv152A3d.setOn(v); } });
        // 325: satu baris ke sheet AutoEQ pintar + Audiophile Profile (Nv325)
        TextView eqChip = Nv120.tv(a, "›", 16, th.fg, true);
        eqChip.setPadding(Nv120.dp(a, 10), Nv120.dp(a, 6), Nv120.dp(a, 10), Nv120.dp(a, 6));
        LinearLayout eqRow = rowBase(a, th, Nv325.title(), Nv325.rowDesc(), eqChip);
        eqRow.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try { Nv325.sheet(a, d); } catch (Throwable t) { Log.w(TAG, "325 sheet", t); }
            }
        });
        root.addView(eqRow);

        // LOUDNESS
        group(root, a, th, t("au242_g_loud"));
        String lufs = Double.isNaN(lastLufs) ? "" : "\n" + t("au242_st_lufs") + ": "
                + String.format(java.util.Locale.ROOT, "%.1f LUFS", lastLufs);
        toggleRow(root, a, th, d, t("au242_rg"), t("au242_rg_d") + lufs, rg,
                new Tog() { public void set(boolean v) { rg = v; putBool(K_RG, v); } });
        toggleRow(root, a, th, d, t("au242_norm"), t("au242_norm_d"), norm,
                new Tog() { public void set(boolean v) { norm = v; putBool(K_NORM, v); } });

        // AUTOMIX
        group(root, a, th, t("au242_g_mix"));
        toggleRow(root, a, th, d, t("au242_mix"), t("au242_mix_d"), Nv149Mix.on(),
                new Tog() { public void set(boolean v) { Nv149Mix.set(v); } });
        choiceRow(root, a, th, d, t("au242_mixperf"),
                mixPerf == 1 ? t("au242_perf_bal_d") : mixPerf == 2 ? t("au242_perf_saver_d") : t("au242_perf_max_d"),
                mixPerf == 1 ? t("au242_perf_bal") : mixPerf == 2 ? t("au242_perf_saver") : t("au242_perf_max"),
                new String[]{t("au242_perf_max"), t("au242_perf_bal"), t("au242_perf_saver")},
                new String[]{t("au242_perf_max_d"), t("au242_perf_bal_d"), t("au242_perf_saver_d")},
                mixPerf, new Pick() { public void pick(int i) {
                    mixPerf = i; putInt(K_MIXPERF, i);
                    try { Nv149Mix.levelChanged(); } catch (Throwable ignored) {}   // apply to the current transition too
                } });
        // 259: real model-pack status + download/delete for the selected level.
        // Exact bytes (model + shared AI engine when missing), quota and battery
        // are stated; without the model the level honestly runs built-in DSP.
        if (mixPerf >= 1) modelPackRow(root, a, th, mixPerf);
        else {
            TextView modelSt = Nv120.tv(a, t("au242_model_builtin"), 12, th.fg2, false);
            modelSt.setPadding(Nv120.dp(a, 4), 0, Nv120.dp(a, 4), Nv120.dp(a, 8));
            root.addView(modelSt);
        }
        // 248: Panjang/Gaya Automix deleted, automatic internal (Nova 11:58)
        toggleRow(root, a, th, d, t("au242_align"), t("au242_align_d"), align,
                new Tog() { public void set(boolean v) { align = v; putBool(K_ALIGN, v); } });

        // OTHER
        group(root, a, th, t("au242_g_other"));
        // 243 readable architecture + buffer stats (auditability, no double entry)
        TextView arch = Nv120.tv(a, NovarioNAudioArchitecture.summary(), 12, th.fg2, false);
        arch.setPadding(Nv120.dp(a, 4), Nv120.dp(a, 2), Nv120.dp(a, 4), Nv120.dp(a, 8));
        root.addView(arch);
        toggleRow(root, a, th, d, t("au242_silence"), t("au242_silence_d"), skipSilence,
                new Tog() { public void set(boolean v) { skipSilence = v; putBool(K_SILENCE, v); } });
        toggleRow(root, a, th, d, t("au242_mutespk"), t("au242_mutespk_d"), muteSpk,
                new Tog() { public void set(boolean v) { muteSpk = v; putBool(K_MUTE_SPK, v); } });

        TextView close = Nv120.tv(a, t("au242_close"), 15, th.onAcc, true);
        close.setGravity(Gravity.CENTER);
        close.setBackground(solidBox(th.acc, Nv120.dp(a, 22), 0));
        close.setPadding(0, Nv120.dp(a, 12), 0, Nv120.dp(a, 12));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
        cl.topMargin = Nv120.dp(a, 20);
        close.setLayoutParams(cl);
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignored) {} }
        });
        root.addView(close);
        return sc;
    }

    interface Tog { void set(boolean v); }
    interface Pick { void pick(int i); }
    static String amtName(int i) { return i == 0 ? t("au242_low") : i == 2 ? t("au242_high") : t("au242_med"); }
    static String[] amtNames() { return new String[]{t("au242_low"), t("au242_med"), t("au242_high")}; }

    static void group(LinearLayout root, Activity a, Nv120.Th th, String s) {
        TextView h = Nv120.tv(a, s, 12, th.accFg, true);
        h.setLetterSpacing(0.08f);
        h.setPadding(Nv120.dp(a, 4), Nv120.dp(a, 18), Nv120.dp(a, 4), Nv120.dp(a, 6));
        root.addView(h);
    }

    static LinearLayout rowBase(Activity a, Nv120.Th th, String title, String desc, View trailing) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(solidBox(th.card, Nv120.dp(a, 16), th.line));
        row.setPadding(Nv120.dp(a, 14), Nv120.dp(a, 12), Nv120.dp(a, 14), Nv120.dp(a, 12));
        LinearLayout tx = new LinearLayout(a);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Nv120.tv(a, title, 15, th.fg, true));
        if (desc != null && desc.length() > 0) {
            TextView dv = Nv120.tv(a, desc, 12.5f, th.fg2, false);
            dv.setPadding(0, Nv120.dp(a, 3), Nv120.dp(a, 8), 0);
            tx.addView(dv);
        }
        row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        if (trailing != null) row.addView(trailing);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Nv120.dp(a, 8);
        row.setLayoutParams(lp);
        return row;
    }

    static void toggleRow(LinearLayout root, final Activity a, Nv120.Th th, final Dialog d,
                          String title, String desc, final boolean on, final Tog tog) {
        TextView chip = Nv120.tv(a, on ? t("au242_on") : t("au242_off"), 13, on ? th.onAcc : th.fg2, true);
        chip.setBackground(solidBox(on ? th.acc : th.card2, Nv120.dp(a, 14), th.line));
        chip.setPadding(Nv120.dp(a, 12), Nv120.dp(a, 6), Nv120.dp(a, 12), Nv120.dp(a, 6));
        LinearLayout row = rowBase(a, th, title, desc, chip);
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                try { tog.set(!on); } catch (Throwable t) { Log.w(TAG, "toggle", t); }
                refreshSheet(a, d);
            }
        });
        root.addView(row);
    }

    static void choiceRow(LinearLayout root, final Activity a, Nv120.Th th, final Dialog d,
                          String title, String desc, String value,
                          final String[] options, final int selected, final Pick pick) {
        choiceRow(root, a, th, d, title, desc, value, options, null, selected, pick);
    }

    /** 328: choiceRow with per-option descriptions + a footnote under the options. */
    static void choiceRow(LinearLayout root, final Activity a, Nv120.Th th, final Dialog d,
                          String title, String desc, String value,
                          final String[] options, final String[] optionDescs, final String footnote,
                          final int selected, final Pick pick) {
        TextView chip = Nv120.tv(a, value + "  ›", 13, th.fg, true);
        chip.setBackground(solidBox(th.card2, Nv120.dp(a, 14), th.line));
        chip.setPadding(Nv120.dp(a, 12), Nv120.dp(a, 6), Nv120.dp(a, 12), Nv120.dp(a, 6));
        chip.setSingleLine(true);
        chip.setEllipsize(android.text.TextUtils.TruncateAt.END);
        chip.setMaxWidth((int) (a.getResources().getDisplayMetrics().widthPixels * 0.46f));
        chip.setGravity(Gravity.CENTER);
        final String ttl = title;
        LinearLayout row = rowBase(a, th, title, desc, chip);
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { pickDialog(a, d, ttl, options, optionDescs, footnote, selected, pick); }
        });
        root.addView(row);
    }

    /** optionDescs (may be null): short description under each option name in the picker. */
    static void choiceRow(LinearLayout root, final Activity a, Nv120.Th th, final Dialog d,
                          String title, String desc, String value,
                          final String[] options, final String[] optionDescs,
                          final int selected, final Pick pick) {
        TextView chip = Nv120.tv(a, value + "  ›", 13, th.fg, true);
        chip.setBackground(solidBox(th.card2, Nv120.dp(a, 14), th.line));
        chip.setPadding(Nv120.dp(a, 12), Nv120.dp(a, 6), Nv120.dp(a, 12), Nv120.dp(a, 6));
        // 1.32 root cause of the giant empty card: the chip carried the full long level
        // label, LinearLayout measured it first at almost the whole row width, the text
        // wrapped into many lines and squeezed the weighted title column to a sliver
        // (title wrapping per word -> huge card, label overflowing). The chip is now
        // single-line, ellipsised and capped at 46% of the screen; the row height stays
        // wrap-content (rowBase) and the title/description keep the remaining width.
        chip.setSingleLine(true);
        chip.setEllipsize(android.text.TextUtils.TruncateAt.END);
        chip.setMaxWidth((int) (a.getResources().getDisplayMetrics().widthPixels * 0.46f));
        chip.setGravity(Gravity.CENTER);
        final String ttl = title;
        LinearLayout row = rowBase(a, th, title, desc, chip);
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { pickDialog(a, d, ttl, options, optionDescs, selected, pick); }
        });
        root.addView(row);
    }

    static void pickDialog(final Activity a, final Dialog parent, String title,
                           String[] options, final String[] optionDescs, int selected, final Pick pick) {
        pickDialog(a, parent, title, options, optionDescs, null, selected, pick);
    }

    static void pickDialog(final Activity a, final Dialog parent, String title,
                           String[] options, final String[] optionDescs, String footnote,
                           int selected, final Pick pick) {
        Nv120.Th th = Nv120.th(a);
        final Dialog d = new Dialog(a);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(solidBox(th.bg, Nv120.dp(a, 24), th.line));
        root.setPadding(Nv120.dp(a, 18), Nv120.dp(a, 18), Nv120.dp(a, 18), Nv120.dp(a, 18));
        root.addView(Nv120.tv(a, title, 17, th.fg, true));
        for (int i = 0; i < options.length; i++) {
            final int idx = i;
            // 1.32: short name on its own line, short description below it; the card is
            // wrap-content height (never a fixed/match-parent height), text wraps inside
            // the card instead of overflowing it.
            LinearLayout o = new LinearLayout(a);
            o.setOrientation(LinearLayout.VERTICAL);
            o.setBackground(solidBox(th.card, Nv120.dp(a, 14), th.line));
            o.setPadding(Nv120.dp(a, 14), Nv120.dp(a, 12), Nv120.dp(a, 14), Nv120.dp(a, 12));
            TextView nm = Nv120.tv(a, (i == selected ? "●  " : "○  ") + options[i], 15,
                    i == selected ? th.accFg : th.fg, i == selected);
            nm.setSingleLine(true);
            nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
            o.addView(nm, new LinearLayout.LayoutParams(-1, -2));
            if (optionDescs != null && i < optionDescs.length
                    && optionDescs[i] != null && optionDescs[i].length() > 0) {
                TextView ds = Nv120.tv(a, optionDescs[i], 12.5f, th.fg2, false);
                ds.setSingleLine(false);
                ds.setPadding(Nv120.dp(a, 22), Nv120.dp(a, 3), 0, 0);
                o.addView(ds, new LinearLayout.LayoutParams(-1, -2));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = Nv120.dp(a, 8);
            o.setLayoutParams(lp);
            o.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    try { pick.pick(idx); } catch (Throwable t) { Log.w(TAG, "pick", t); }
                    try { d.dismiss(); } catch (Throwable ignored) {}
                    refreshSheet(a, parent);
                }
            });
            root.addView(o);
        }
        if (footnote != null && footnote.length() > 0) {
            TextView fn = Nv120.tv(a, footnote, 12.5f, th.fg2, false);
            fn.setPadding(Nv120.dp(a, 4), Nv120.dp(a, 12), Nv120.dp(a, 4), 0);
            root.addView(fn);
        }
        ScrollView pickSc = new ScrollView(a);   // 328: 5 descriptions + footnote must scroll
        pickSc.addView(root);
        d.setContentView(pickSc);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(0.55f);
        }
        d.show();
    }

    static void dacRow(LinearLayout root, final Activity a, Nv120.Th th, final Dialog d) {
        final ArrayList<String> names = new ArrayList<String>();
        final ArrayList<String> ids = new ArrayList<String>();
        names.add(t("au242_dac_any"));
        ids.add("");
        try {
            UsbManager m = (UsbManager) a.getSystemService(Context.USB_SERVICE);
            if (m != null) for (UsbDevice dev : m.getDeviceList().values()) {
                if (!Nv151Usb.isDac(dev)) continue;
                String id = dev.getVendorId() + ":" + dev.getProductId();
                String name = dev.getProductName();
                names.add((name != null && name.length() > 0 ? name : "USB DAC") + " (" + id + ")");
                ids.add(id);
            }
        } catch (Throwable ignored) {}
        int sel = Math.max(0, ids.indexOf(dacPref));
        String desc = t("au242_dac_d") + (names.size() <= 1 ? "\n" + t("au242_dac_none") : "");
        choiceRow(root, a, th, d, t("au242_dac"), desc, names.get(sel),
                names.toArray(new String[0]), sel, new Pick() {
                    public void pick(int i) {
                        dacPref = ids.get(i);
                        SharedPreferences p = sp();
                        if (p != null) p.edit().putString(K_DAC, dacPref).apply();
                        try { Nv151Usb.onUsbAudioAdded(); } catch (Throwable ignored) {} applyNow();
                    }
                });
    }
}
