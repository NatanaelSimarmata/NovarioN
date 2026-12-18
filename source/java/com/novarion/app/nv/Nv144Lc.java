package com.novarion.app.nv;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.InputStream;

/**
 * NovarioN 1.07 vc44 worker "off" — Tentang › "Lisensi & kredit".
 * Replaces the plain AlertDialog "Lisensi open-source" of Nv110About (same entry, renamed; no second licence screen).
 * NovarioN is based on Metrolist (GPL-3.0): credit, short GPL notice, the open-source libraries verified in the APK
 * (qa144/off/libs-verified.txt) and the full licence texts shipped in assets/.
 * 259-audit (Nova 2026-12-16): first card is provenance — developer, official repo, package/version and the signing
 * certificate actually installed on this phone (SHA-256 fingerprint read at runtime from PackageManager, never
 * hardcoded), so a user/auditor can verify this APK really is Nova's build. Signing key itself is unchanged
 * (changing it would break updates for every installed copy).
 */
public final class Nv144Lc {
    private Nv144Lc() {}

    static {
        Nv105T.p("lc144_title", "Licences & credits", "Lisensi & kredit", "Licences et crédits", "Licencek és köszönetnyilvánítás", "ライセンスとクレジット", "授權與致謝");
        // 259-audit provenance card
        Nv105T.p("lc259_prov_t", "Provenance & signing", "Asal-usul & tanda tangan", "Provenance et signature", "Eredet és aláírás", "由来と署名", "來源與簽名");
        Nv105T.p("lc259_prov", "NovarioN is developed by Nova (Natanael Simarmata). Official updates are published from the repository below and are always signed with the same certificate — the fingerprint of the copy installed on this phone is shown here, read from Android itself. If an APK claiming to be NovarioN has a different fingerprint, it is not Nova's build: do not install it.",
                "NovarioN dikembangkan oleh Nova (Natanael Simarmata). Update resmi diterbitkan dari repositori di bawah dan selalu ditandatangani sertifikat yang sama — sidik jari salinan yang terpasang di ponsel ini ditampilkan di sini, dibaca langsung dari Android. Kalau ada APK mengaku NovarioN tapi sidik jarinya beda, itu bukan build Nova: jangan pasang.",
                "NovarioN est développé par Nova (Natanael Simarmata). Les mises à jour officielles sont publiées depuis le dépôt ci-dessous et toujours signées avec le même certificat — l'empreinte de la copie installée sur ce téléphone est affichée ici, lue directement depuis Android. Si un APK se disant NovarioN a une empreinte différente, ce n'est pas la version de Nova : ne l'installe pas.",
                "A NovarioN-t Nova (Natanael Simarmata) fejleszti. A hivatalos frissítések az alábbi tárolóból jelennek meg, mindig ugyanazzal a tanúsítvánnyal aláírva — az ezen a telefonon telepített példány ujjlenyomata itt látható, közvetlenül az Androidtól olvasva. Ha egy NovarioN-nek mondott APK ujjlenyomata eltér, az nem Nova buildje: ne telepítsd.",
                "NovarioN は Nova（Natanael Simarmata）が開発しています。公式アップデートは下のリポジトリから公開され、常に同じ証明書で署名されます。この端末にインストールされたコピーのフィンガープリントを Android から直接読み取ってここに表示します。NovarioN を名乗る APK のフィンガープリントが違う場合、それは Nova のビルドではありません。インストールしないでください。",
                "NovarioN 由 Nova（Natanael Simarmata）開發。官方更新從下方儲存庫發布，並一律以相同憑證簽名——此處顯示安裝在此手機上這份副本的指紋，直接讀自 Android。若有自稱 NovarioN 的 APK 指紋不同，那不是 Nova 的版本：請勿安裝。");
        Nv105T.p("lc259_dev", "Developer", "Pengembang", "Développeur", "Fejlesztő", "開発者", "開發者");
        Nv105T.p("lc259_repo", "Official repository", "Repositori resmi", "Dépôt officiel", "Hivatalos tároló", "公式リポジトリ", "官方儲存庫");
        Nv105T.p("lc259_pkg", "Package", "Paket", "Paquet", "Csomag", "パッケージ", "套件");
        Nv105T.p("lc259_ver", "Version", "Versi", "Version", "Verzió", "バージョン", "版本");
        Nv105T.p("lc259_fp", "Signing certificate SHA-256", "Sertifikat tanda tangan SHA-256", "Certificat de signature SHA-256", "Aláíró tanúsítvány SHA-256", "署名証明書 SHA-256", "簽名憑證 SHA-256");
        Nv105T.p("lc144_base_t", "NovarioN is based on Metrolist", "NovarioN berbasis Metrolist", "NovarioN est basé sur Metrolist", "A NovarioN a Metrolistre épül", "NovarioN は Metrolist をベースにしています", "NovarioN 基於 Metrolist");
        Nv105T.p("lc144_base", "NovarioN is built on Metrolist, an open-source YouTube Music app licensed under the GNU General Public License v3.0 (GPL-3.0). Thank you to the Metrolist project and all of its contributors (including adrielGGmotion and nyxiereal).",
                "NovarioN dibangun dari Metrolist, aplikasi YouTube Music open-source berlisensi GNU General Public License v3.0 (GPL-3.0). Terima kasih kepada proyek Metrolist dan semua kontributornya (di antaranya adrielGGmotion dan nyxiereal).",
                "NovarioN est construit à partir de Metrolist, une application YouTube Music open source sous licence GNU General Public License v3.0 (GPL-3.0). Merci au projet Metrolist et à tous ses contributeurs (dont adrielGGmotion et nyxiereal).",
                "A NovarioN a Metrolistre épül, egy GNU General Public License v3.0 (GPL-3.0) licencű, nyílt forráskódú YouTube Music alkalmazásra. Köszönet a Metrolist projektnek és minden közreműködőjének (köztük adrielGGmotion és nyxiereal).",
                "NovarioN は、GNU General Public License v3.0（GPL-3.0）で公開されているオープンソースの YouTube Music アプリ Metrolist をもとに作られています。Metrolist プロジェクトとすべての貢献者（adrielGGmotion、nyxiereal ほか）に感謝します。",
                "NovarioN 以 Metrolist 為基礎打造，Metrolist 是採用 GNU General Public License v3.0（GPL-3.0）授權的開源 YouTube Music 應用程式。感謝 Metrolist 專案及其所有貢獻者（包括 adrielGGmotion 與 nyxiereal）。");
        Nv105T.p("lc144_gpl_t", "Licence (GPL-3.0)", "Lisensi (GPL-3.0)", "Licence (GPL-3.0)", "Licenc (GPL-3.0)", "ライセンス（GPL-3.0）", "授權（GPL-3.0）");
        Nv105T.p("lc144_gpl", "This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 of the License or (at your option) any later version. This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.",
                "Program ini adalah perangkat lunak bebas: kamu boleh menyebarkan dan/atau mengubahnya menurut ketentuan GNU General Public License yang diterbitkan Free Software Foundation, versi 3 atau (sesuai pilihanmu) versi yang lebih baru. Program ini disebarkan dengan harapan bermanfaat, tetapi TANPA GARANSI APA PUN; bahkan tanpa garansi tersirat DAPAT DIPERDAGANGKAN atau COCOK UNTUK TUJUAN TERTENTU. Lihat GNU General Public License untuk detailnya.",
                "Ce programme est un logiciel libre : tu peux le redistribuer et/ou le modifier selon les termes de la GNU General Public License publiée par la Free Software Foundation, version 3 ou (à ton choix) toute version ultérieure. Ce programme est distribué dans l'espoir qu'il sera utile, mais SANS AUCUNE GARANTIE ; sans même la garantie implicite de QUALITÉ MARCHANDE ou d'ADÉQUATION À UN USAGE PARTICULIER. Voir la GNU General Public License pour plus de détails.",
                "Ez a program szabad szoftver: terjesztheted és/vagy módosíthatod a Free Software Foundation által kiadott GNU General Public License 3. verziója vagy (választásod szerint) bármely későbbi verziója szerint. A programot abban a reményben terjesztjük, hogy hasznos lesz, de MINDENFÉLE GARANCIA NÉLKÜL, még az ELADHATÓSÁGRA vagy egy ADOTT CÉLRA VALÓ ALKALMASSÁGRA vonatkozó hallgatólagos garanciát is beleértve. A részleteket lásd a GNU General Public Licenseben.",
                "このプログラムはフリーソフトウェアです。Free Software Foundation が公表した GNU General Public License のバージョン 3、または（任意で）それ以降のバージョンの条件に従って再頒布・改変できます。このプログラムは有用であることを願って頒布されますが、商品性や特定目的への適合性の黙示の保証も含め、いかなる保証もありません。詳しくは GNU General Public License をご覧ください。",
                "本程式為自由軟體：你可以依照自由軟體基金會發布的 GNU General Public License 第 3 版或（由你選擇）任何更新版本的條款重新散布及／或修改。本程式散布的目的是希望它有用，但不提供任何擔保；亦不含適銷性或特定用途適用性的默示擔保。詳情請參閱 GNU General Public License。");
        Nv105T.p("lc144_gpl_link", "Read the GPL-3.0 licence text", "Baca teks lisensi GPL-3.0", "Lire le texte de la licence GPL-3.0", "A GPL-3.0 licenc szövege", "GPL-3.0 ライセンス本文を読む", "閱讀 GPL-3.0 授權條文");
        Nv105T.p("lc144_libs_t", "Open-source libraries", "Perpustakaan open-source", "Bibliothèques open source", "Nyílt forráskódú könyvtárak", "オープンソースライブラリ", "開源程式庫");
        Nv105T.p("lc144_libs_s", "Used inside the app, each under its own licence.", "Dipakai di dalam aplikasi, masing-masing dengan lisensinya sendiri.", "Utilisées dans l'application, chacune sous sa propre licence.", "Az alkalmazásban használva, mindegyik a saját licence alatt.", "アプリ内で使用。それぞれ独自のライセンスに従います。", "於應用程式中使用，各自依其授權條款。");
        Nv105T.p("lc144_other_t", "Other components", "Komponen lain", "Autres composants", "Egyéb összetevők", "その他のコンポーネント", "其他元件");
        Nv105T.p("lc144_full_t", "Full licence texts", "Teks lisensi lengkap", "Textes complets des licences", "Teljes licencszövegek", "ライセンス全文", "完整授權條文");
        Nv105T.p("lc144_tap", "Tap to open", "Ketuk untuk membuka", "Touche pour ouvrir", "Koppints a megnyitáshoz", "タップして開く", "點按開啟");
        Nv105T.p("lc144_ai", "ONNX Runtime (MIT) and the vocal-separation models: only in the optional AI pack, downloaded separately on request (details in the texts below).",
                "ONNX Runtime (MIT) dan model pemisah vokal: hanya ada di paket AI opsional yang diunduh terpisah bila diminta (detail di teks di bawah).",
                "ONNX Runtime (MIT) et les modèles de séparation vocale : uniquement dans le pack IA facultatif, téléchargé à part sur demande (détails ci-dessous).",
                "ONNX Runtime (MIT) és az énekleválasztó modellek: csak az opcionális, kérésre külön letöltött AI-csomagban (részletek lent).",
                "ONNX Runtime（MIT）とボーカル分離モデル：必要なときに別途ダウンロードする任意の AI パックにのみ含まれます（詳細は下記）。",
                "ONNX Runtime（MIT）與人聲分離模型：僅包含於需要時另行下載的選用 AI 套件中（詳見下方條文）。");
        Nv105T.p("lc144_gms", "Google Play Integrity / Play services libraries: Google's Android SDK terms (not open source).",
                "Perpustakaan Google Play Integrity / Play services: ketentuan Android SDK dari Google (bukan open-source).",
                "Bibliothèques Google Play Integrity / services Play : conditions du SDK Android de Google (non open source).",
                "Google Play Integrity / Play-szolgáltatások könyvtárak: a Google Android SDK feltételei (nem nyílt forráskódú).",
                "Google Play Integrity / Play 開発者サービスのライブラリ：Google の Android SDK 利用規約（オープンソースではありません）。",
                "Google Play Integrity / Play 服務程式庫：適用 Google 的 Android SDK 條款（非開源）。");
    }

    static String t(String k) { return Nv105T.t(k); }
    /** Entry label for Tentang (loads this class, so its strings are registered). */
    static String title() { return t("lc144_title"); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    /** {name, licence} — every entry verified in work/smali* (package dirs) or lib/; see qa144/off/libs-verified.txt. */
    static final String[][] LIBS = {
            {"Android Jetpack / AndroidX (Compose, Navigation, Room, DataStore, Lifecycle, Palette, …)", "Apache-2.0"},
            {"AndroidX Media3 (ExoPlayer, Media session)", "Apache-2.0"},
            {"Kotlin, kotlinx.coroutines, kotlinx.serialization, kotlinx-io", "Apache-2.0"},
            {"OkHttp, Okio", "Apache-2.0"},
            {"Ktor", "Apache-2.0"},
            {"Coil 3", "Apache-2.0"},
            {"Dagger / Hilt", "Apache-2.0"},
            {"Guava", "Apache-2.0"},
            {"Protocol Buffers", "BSD-3-Clause"},
            {"ZXing, ZXing Android Embedded", "Apache-2.0"},
            {"QuickJS (quickjs-kt)", "Apache-2.0 / MIT"},
            {"Accompanist", "Apache-2.0"},
            {"MaterialKolor", "MIT"},
            {"Reorderable (sh.calvin)", "Apache-2.0"},
            {"Compose Shimmer", "Apache-2.0"},
            {"uCrop", "Apache-2.0"},
            {"Kuromoji", "Apache-2.0"},
            {"kaml", "Apache-2.0"},
            {"Colormath", "MIT"},
            {"TinyPinyin", "Apache-2.0"},
            {"Timber", "Apache-2.0"},
            {"SLF4J", "MIT"},
            // 1.12 vc49
            {"FFmpeg 7.1.1 (audio-only build: DSD/DST/ALAC/APE/WavPack/TTA/WMA) — https://ffmpeg.org", "LGPL-2.1-or-later"},
            {"smbj 0.14.0 (SMB2/3, Musik lokal)", "Apache-2.0"},
            {"asn-one 0.6.0", "Apache-2.0"},
            {"MBassador 1.3.0", "MIT"},
            // 1.23 vc23: Dol by Amura (Audio 3D) — libnva3d.so; OpenAL Soft statically linked, source + relink scripts available (LGPL)
            {"Google Resonance Audio (incl. SADIE HRTF) — Dol by Amura", "Apache-2.0"},
            {"OpenAL Soft 1.24.3 (source available) — Dol by Amura", "LGPL-2.0-or-later"},
            // 249 (1.32): Steam Audio by Valve (mesin "Amura" di Dol by Amura), libphonon.so resmi, Apache-2.0
            {"Steam Audio 4.8.1 by Valve Corporation — Dol by Amura (Amura)", "Apache-2.0"},
            {"Google Oboe 1.10.0 (exclusive low-latency output) — https://github.com/google/oboe", "Apache-2.0"},
            {"Eigen 3.4.0", "MPL-2.0"},
            {"pffft", "BSD-like"},
            {"fmt", "MIT"},
            // 1.23 r2: MP4->MP3 (libnvlame.so); LAME source + build script available (LGPL)
            {"LAME MP3 encoder 3.100 (source available) — https://lame.sourceforge.io", "LGPL-2.0-or-later"},
            // 259: Beat This! beat/downbeat model (Smart AutoMix Tinggi/Ultra), code + weights MIT,
            // downloaded separately on request — not inside the APK (see Nv259Beat).
            {"Beat This! (CPJKU, JKU Linz) — Smart AutoMix model, separate download", "MIT"},
            // 260: BTC chord recognition (Park et al., ISMIR 2019), repo + pretrained
            // checkpoints MIT, downloaded separately on request — not inside the APK
            // (see Nv260Btc; training-annotation caveat in NOTES-260-chord-btc.md).
            {"BTC chord recognition (Jonggwon Park et al., ISMIR 2019) — chord model, separate download", "MIT"},
            // 275 P0-7: per-feature authors for the scrobble ideas (exact credit line is in the
            // Metrolist card above, 274 — not duplicated here). Rewritten, no code copied.
            {"Ide endpoint scrobble kustom terinspirasi Disguised01; anti-salah scrobble saat crossfade terinspirasi Judzim (BitChord Desktop Revived)", "GPL-3.0"},
            // 303: metode OBX "Siap TikTok" — implementasi ulang Java sendiri, tanpa kode mereka disalin
            {"Metode OBX \"Siap TikTok\" terinspirasi tiktok-lossless-upload oleh buwryme — https://github.com/buwryme/tiktok-lossless-upload", "MIT"},
    };

    /** Licence / notice files shipped in assets/ (all verified present in the APK assets). */
    static final String[][] FILES = {
            {"nv173/README-NovarioN.txt", "NovarioN — README fitur & keamanan"},   // 1.23 r20: in-APK feature/security documentation
            {"licenses/NOTICE-poster.txt", "MODNet (Poster lagu)"},
            {"licenses/PlusJakartaSans-OFL.txt", "Plus Jakarta Sans (OFL-1.1)"},
            {"nv122/OFL-fonts.txt", "Font lirik (OFL-1.1)"},
            {"nv122/WATER-texture.txt", "Pantulan air (CC0-1.0)"},
            {"nv131/README-AI.txt", "Paket AI (opsional)"},
            {"nv131/LICENSE-mel-roformer.txt", "Mel-Band RoFormer (MIT)"},   // 1.23
            {"nv131/LICENSE-scnet.txt", "SCNet (MIT)"},
            {"nv131/LICENSE-onnxruntime.txt", "ONNX Runtime (MIT)"},
            {"nv131/ThirdPartyNotices-onnxruntime.txt", "ONNX Runtime — third-party notices"},
            {"nv152/resonance-audio.LICENSE.txt", "Resonance Audio (Apache-2.0)"},
            {"nv152/SADIE.LICENSE.txt", "SADIE HRTF"},
            {"nv152/openal-soft.COPYING.LGPL.txt", "OpenAL Soft (LGPL)"},
            {"nv152/openal-soft.BSD-3Clause.txt", "OpenAL Soft (BSD-3-Clause parts)"},
            {"nv152/openal-soft.LICENSE-pffft.txt", "OpenAL Soft — pffft"},
            {"nv152/eigen.COPYING.MPL2.txt", "Eigen (MPL-2.0)"},
            {"nv152/pffft.LICENSE.txt", "pffft"},
            {"nv152/fmt.LICENSE.txt", "fmt (MIT)"},
            {"nv249/steam-audio.LICENSE.txt", "Steam Audio by Valve (Apache-2.0)"},
            {"nv153/lame.COPYING.LGPL.txt", "LAME (LGPL)"},
    };

    static final String GPL_URL = "https://www.gnu.org/licenses/gpl-3.0.html";

    static volatile Dialog open;

    /** Entry from Tentang (Nv110About). Main thread. false = could not open (caller falls back to the old dialog). */
    public static boolean show(Context c) {
        try {
            android.app.Activity a = Nv144Of.act(c);
            Context ctx = a != null ? a : c;
            Dialog d = new Dialog(ctx, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            d.setContentView(build(ctx, d));
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(0xFF05060F));
                w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
                try { w.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN); w.setStatusBarColor(0xFF05060F); w.setNavigationBarColor(0xFF05060F); } catch (Throwable ignored) {}
            }
            open = d;
            d.show();
            return true;
        } catch (Throwable e) {
            Log.w(NvCtx.TAG, "144 licences", e);
            return false;
        }
    }

    // Tentang palette (dark cosmic glass, same as Nv110About)
    static final int BG = 0xFF05060F, FG = 0xFFFFFFFF, FG2 = 0xFFC4C7E6, MARK = 0xFF7C8CFF, LINK = 0xFF9EA8FF;

    static GradientDrawable glass(Context c) {
        GradientDrawable g = new Nv225Gd();
        g.setColor(0xB0141633);
        g.setCornerRadius(dp(c, 20));
        g.setStroke(Math.max(1, dp(c, 1)), 0x664F5BFF);
        return g;
    }

    static TextView tv(Context c, String s, float sp, int col, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(col);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLineSpacing(0, 1.15f);
        return t;
    }

    static LinearLayout card(Context c, String mark, String title) {
        LinearLayout k = new LinearLayout(c);
        k.setOrientation(LinearLayout.VERTICAL);
        k.setPadding(dp(c, 18), dp(c, 14), dp(c, 18), dp(c, 16));
        k.setBackground(glass(c));
        LinearLayout h = new LinearLayout(c);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(tv(c, mark, 16f, MARK, true));
        TextView tt = tv(c, title, 17f, FG, true);
        tt.setPadding(dp(c, 10), 0, 0, 0);
        h.addView(tt);
        k.addView(h);
        return k;
    }

    static LinearLayout.LayoutParams gap(Context c, float top) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, -2);
        l.topMargin = dp(c, top);
        return l;
    }

    static View build(final Context c, final Dialog d) {
        FrameLayout root = new FrameLayout(c);
        root.setBackgroundColor(BG);
        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        final LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        int side = dp(c, 18);
        col.setPadding(side, dp(c, 8), side, Nv110About.navBar(c) + dp(c, 32));
        sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = tv(c, "\u2039", 34f, FG, false);
        back.setPadding(dp(c, 6), 0, dp(c, 18), dp(c, 4));
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { try { d.dismiss(); } catch (Throwable ignored) {} } });
        bar.addView(back);
        bar.addView(tv(c, t("lc144_title"), 24f, FG, true));
        col.addView(bar, new LinearLayout.LayoutParams(-1, dp(c, 60)));

        // 0 provenance & signing (259-audit): who made this, where official builds live,
        // and the fingerprint of the certificate this installed copy is really signed with.
        LinearLayout k0 = card(c, "\u25C6", t("lc259_prov_t"));
        TextView b0 = tv(c, t("lc259_prov"), 14f, FG2, false);
        b0.setPadding(0, dp(c, 10), 0, 0);
        k0.addView(b0);
        provRow(c, k0, t("lc259_dev"), "Nova (Natanael Simarmata)", null);
        provRow(c, k0, t("lc259_repo"), "github.com/NatanaelSimarmata/NovarioN", "https://github.com/NatanaelSimarmata/NovarioN");
        provRow(c, k0, t("lc259_pkg"), c.getPackageName(), null);
        provRow(c, k0, t("lc259_ver"), Nv135Ver.name() + " (" + Nv135Ver.code() + ")", null);
        String[] cert = certLines(c);
        provRow(c, k0, t("lc259_fp"), cert[0], null);
        if (cert[1].length() > 0) {
            TextView cd = tv(c, cert[1], 12f, FG2, false);
            cd.setPadding(0, dp(c, 2), 0, 0);
            cd.setTextIsSelectable(true);
            k0.addView(cd);
        }
        col.addView(k0, gap(c, 6));

        // 1 Metrolist credit
        LinearLayout k1 = card(c, "\u2726", t("lc144_base_t"));
        TextView b1 = tv(c, t("lc144_base"), 14f, FG2, false);
        b1.setPadding(0, dp(c, 10), 0, 0);
        k1.addView(b1);
        // 274 P0-7 (NOTES-273 §3): kredit ide BitChord, baris persis usulan
        // riset; tidak ada kode/logo/nama fitur BitChord dipakai.
        TextView b1b = tv(c, "Sebagian ide fitur terinspirasi BitChord Desktop Revived oleh Bntagaaa (fork BitChord oleh kushagrasinghx) — GNU GPL v3.0 — https://github.com/Bntagaaa/BitChord-Desktop-Revived", 13f, FG2, false);
        b1b.setPadding(0, dp(c, 10), 0, 0);
        k1.addView(b1b);
        col.addView(k1, gap(c, 14));

        // 2 GPL notice
        LinearLayout k2 = card(c, "\u00A7", t("lc144_gpl_t"));
        TextView b2 = tv(c, t("lc144_gpl"), 13.5f, FG2, false);
        b2.setPadding(0, dp(c, 10), 0, 0);
        k2.addView(b2);
        TextView link = tv(c, t("lc144_gpl_link") + "  \u203A", 14f, LINK, true);
        link.setPadding(0, dp(c, 12), 0, dp(c, 2));
        link.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv110About.open(v.getContext(), GPL_URL); } });
        k2.addView(link);
        col.addView(k2, gap(c, 14));

        // 3 libraries
        LinearLayout k3 = card(c, "\u25A4", t("lc144_libs_t"));
        TextView s3 = tv(c, t("lc144_libs_s"), 12.5f, FG2, false);
        s3.setPadding(0, dp(c, 6), 0, dp(c, 6));
        k3.addView(s3);
        for (String[] l : LIBS) {
            LinearLayout r = new LinearLayout(c);
            r.setPadding(0, dp(c, 7), 0, dp(c, 7));
            r.setGravity(Gravity.CENTER_VERTICAL);
            TextView n = tv(c, Nv152Tx.lc(l[0]), 14f, FG, false);   // 1.23 C8
            r.addView(n, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView lic = tv(c, l[1], 12f, MARK, true);
            lic.setPadding(dp(c, 10), 0, 0, 0);
            r.addView(lic);
            k3.addView(r);
        }
        col.addView(k3, gap(c, 14));

        // 4 other components
        LinearLayout k4 = card(c, "\u25CB", t("lc144_other_t"));
        TextView ai = tv(c, "\u2022 " + t("lc144_ai"), 13f, FG2, false);
        ai.setPadding(0, dp(c, 10), 0, 0);
        k4.addView(ai);
        TextView gms = tv(c, "\u2022 " + t("lc144_gms"), 13f, FG2, false);
        gms.setPadding(0, dp(c, 6), 0, 0);
        k4.addView(gms);
        col.addView(k4, gap(c, 14));

        // 5 full texts (lazy, expandable)
        LinearLayout k5 = card(c, "\u2261", t("lc144_full_t"));
        for (final String[] f : FILES) {
            if (!exists(c, f[0])) continue;
            final LinearLayout item = new LinearLayout(c);
            item.setOrientation(LinearLayout.VERTICAL);
            final TextView h = tv(c, "\u25B8  " + Nv152Tx.lc(f[1]), 14f, FG, false);   // 1.23 C8
            h.setPadding(0, dp(c, 9), 0, dp(c, 9));
            item.addView(h);
            h.setOnClickListener(new View.OnClickListener() {
                boolean openNow;
                public void onClick(View v) {
                    openNow = !openNow;
                    h.setText((openNow ? "\u25BE  " : "\u25B8  ") + Nv152Tx.lc(f[1]));
                    while (item.getChildCount() > 1) item.removeViewAt(1);
                    if (!openNow) return;
                    String s = Nv110About.asset(c, f[0]);
                    if (s == null) return;
                    for (String part : Nv144LcPure.chunks(s.trim(), 16000)) {   // big notices: several TextViews, never one huge layout
                        TextView x = tv(c, part, 11.5f, FG2, false);
                        x.setTextIsSelectable(true);
                        item.addView(x);
                    }
                }
            });
            k5.addView(item);
        }
        col.addView(k5, gap(c, 14));
        return root;
    }

    /** One provenance row: small label over a selectable value (link colour + tap when url != null). */
    static void provRow(final Context c, LinearLayout k, String label, String value, final String url) {
        TextView l = tv(c, label, 12f, MARK, true);
        l.setPadding(0, dp(c, 12), 0, 0);
        k.addView(l);
        TextView v = tv(c, value, 13.5f, url != null ? LINK : FG, url != null);
        v.setPadding(0, dp(c, 2), 0, 0);
        v.setTextIsSelectable(true);
        if (url != null) v.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) { Nv110About.open(x.getContext(), url); }
        });
        k.addView(v);
    }

    /**
     * {SHA-256 fingerprint (colon hex), detail lines} of the signing certificate of THIS installed
     * copy, read from PackageManager at runtime — never hardcoded, so it cannot claim a provenance
     * the APK does not have. Detail: subject/issuer, key algorithm+size, signature algorithm, validity.
     * Empty detail / "-" fingerprint only if Android refuses the query (shown honestly, not faked).
     */
    static String[] certLines(Context c) {
        try {
            android.content.pm.PackageManager pm = c.getPackageManager();
            byte[] der = null;
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                android.content.pm.PackageInfo pi = pm.getPackageInfo(c.getPackageName(),
                        android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES);
                if (pi.signingInfo != null) {
                    android.content.pm.Signature[] sigs = pi.signingInfo.getApkContentsSigners();
                    if (sigs != null && sigs.length > 0) der = sigs[0].toByteArray();
                }
            }
            if (der == null) {
                @SuppressWarnings("deprecation")
                android.content.pm.PackageInfo pi = pm.getPackageInfo(c.getPackageName(),
                        android.content.pm.PackageManager.GET_SIGNATURES);
                if (pi.signatures != null && pi.signatures.length > 0) der = pi.signatures[0].toByteArray();
            }
            if (der == null) return new String[]{"-", ""};
            byte[] h = java.security.MessageDigest.getInstance("SHA-256").digest(der);
            StringBuilder fp = new StringBuilder();
            for (int i = 0; i < h.length; i++) {
                if (i > 0) fp.append(':');
                fp.append(String.format(java.util.Locale.ROOT, "%02X", h[i] & 0xFF));
            }
            String detail = "";
            try {
                java.security.cert.X509Certificate x = (java.security.cert.X509Certificate)
                        java.security.cert.CertificateFactory.getInstance("X.509")
                                .generateCertificate(new java.io.ByteArrayInputStream(der));
                String key = x.getPublicKey().getAlgorithm();
                if (x.getPublicKey() instanceof java.security.interfaces.RSAPublicKey)
                    key += "-" + ((java.security.interfaces.RSAPublicKey) x.getPublicKey()).getModulus().bitLength();
                detail = x.getSubjectX500Principal().getName()
                        + "\n" + key + " · " + x.getSigAlgName()
                        + "\n" + x.getNotBefore() + " → " + x.getNotAfter();
            } catch (Throwable ignored) {}
            return new String[]{fp.toString(), detail};
        } catch (Throwable e) {
            Log.w(NvCtx.TAG, "259 cert", e);
            return new String[]{"-", ""};
        }
    }

    static boolean exists(Context c, String name) {
        InputStream in = null;
        try { in = c.getAssets().open(name); return true; }
        catch (Throwable t) { return false; }
        finally { try { if (in != null) in.close(); } catch (Throwable ignored) {} }
    }
}
