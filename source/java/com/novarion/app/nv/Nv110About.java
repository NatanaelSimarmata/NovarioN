package com.novarion.app.nv;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SurfaceTexture;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.util.Log;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.GapComposer;
import androidx.compose.runtime.NeverEqualPolicy;
import androidx.compose.runtime.ParcelableSnapshotMutableState;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import androidx.navigation.NavHostController;
import com.metrolist.music.ui.component.SupportDialogKt;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;

/**
 * NovarioN 1.10 item 5 (Nova 08:50): new Tentang screen like tasks/tugas110-tentang-mockup.jpg.
 * Background = the existing Nanami video (res/raw/dev_banner), looping, muted, darkened.
 * "Traktir Kopi" opens the existing QRIS dialog (SupportDialog) unchanged.
 */
public final class Nv110About {
    private Nv110About() {}

    static String VER() { return Nv135Ver.name(); } // 1.02 vc39: real versionName (was hardcoded "1.00")
    static final int RAW_BANNER = 0x7f100001; // R.raw.dev_banner
    static final String WA = "https://wa.me/62882017090938";
    static final String TT = "https://www.tiktok.com/@novarion.cosmos6";
    static final String GH = "https://github.com/NatanaelSimarmata/NovarioN";

    static {
        Nv105T.p("ab110_title", "About", "Tentang", "À propos", "Névjegy", "情報", "關於");
        Nv105T.p("ab110_tag", "Music beyond listening", "Musik lebih dari sekadar didengar", "La musique au-delà de l'écoute", "Zene a hallgatáson túl", "聴くだけじゃない音楽", "超越聆聽的音樂");
        Nv105T.p("ab110_by", "Made by", "Dibuat oleh", "Créé par", "Készítette", "制作", "製作");
        Nv105T.p("ab110_role", "THE CREATOR", "THE CREATOR", "LE CRÉATEUR", "AZ ALKOTÓ", "クリエイター", "創作者");
        Nv105T.p("ab110_quote", "Sometimes wisdom works better than brutal strength", "Terkadang kebijaksanaan lebih ampuh daripada kekuatan brutal", "Parfois, la sagesse fonctionne mieux que la force brute", "Néha a bölcsesség többet ér a nyers erőnél", "時には、知恵は力ずくよりも効く", "有時智慧比蠻力更有效");
        Nv105T.p("ab110_contact", "Contact ME", "Hubungi GW", "Contacte-MOI", "Lépj kapcsolatba VELEM", "私に連絡", "聯絡我");
        Nv105T.p("ab110_wa", "Chat with ME", "Chat dengan GW", "Discute avec MOI", "Írj NEKEM", "私とチャット", "與我聊天");
        Nv105T.p("ab110_tt", "Follow ME", "Ikuti GW", "Suis-MOI", "Kövess ENGEM", "私をフォロー", "追蹤我");
        Nv105T.p("ab110_gh", "See MY project", "Lihat proyek GW", "Vois MON projet", "Nézd meg az ÉN projektemet", "私のプロジェクトを見る", "查看我的專案");
        Nv105T.p("ab110_sup", "Support Novarion development", "Dukung Pengembangan Novarion", "Soutenir le développement de Novarion", "Támogasd a Novarion fejlesztését", "Novarion の開発を応援", "支持 Novarion 開發");
        Nv105T.p("ab110_sup_d", "Help ME keep growing with your support.", "Bantu GW terus berkembang melalui dukunganmu.", "Aide-MOI à continuer de grandir grâce à ton soutien.", "Segíts NEKEM tovább fejlődni a támogatásoddal.", "あなたの応援で、私は成長し続けられます。", "你的支持讓我持續成長。");
        Nv105T.p("ab110_coffee", "Buy a coffee", "Traktir Kopi", "Offrir un café", "Meghívsz egy kávéra", "コーヒーをおごる", "請喝咖啡");
        Nv105T.p("ab110_made", "NovarioN \u2022 You say I AM? I AM {\u0337\u0334\u0335\u0336\u0337\u0338\u0322\u0321\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27c1\u0338\u0334\u0335\u0336\u0337\u0338\u0321\u0322\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27df\u0337\u0334\u0335\u0336\u0337\u0338\u0322\u0321\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u0489\u0338\u0337\u0336\u0335\u0334\u0322\u0321\u0322\u0321\u031b\u031b\u031b\u031b\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u031a\u031a\u0358\u035c\u035f\u035d\u035e\u0489\u0337\u0338\u0334\u0335\u0336\u0322\u0321\u031b\u031b\u034d\u034e\u0353\u035a\u0359\u035b\u035c\u035f\u035d\u035e\u27c1\u0338\u0337\u0336\u0335\u0334\u0322\u0321\u031b\u031b\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u0489\u0337\u0322\u031b\u0330\u0316\u0318\u0319\u031e\u031f\u0320\u0324\u0325\u0326\u031c\u0339\u033a\u033b\u032a\u032b\u032c\u031d\u031a\u0358\u035d\u0360\u0361\u27c1\u0338\u0334\u0335\u0336\u0337\u0338\u0321\u0322\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27df\u0337\u0322\u031b\u0330\u0316\u0318\u0319\u031e\u031f\u0320\u0324\u0325\u0326\u031c\u0339\u033a\u033b\u032a\u032b\u032c\u031d\u031a\u0358\u035d\u0360\u0361}", "NovarioN \u2022 You say I AM? I AM {\u0337\u0334\u0335\u0336\u0337\u0338\u0322\u0321\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27c1\u0338\u0334\u0335\u0336\u0337\u0338\u0321\u0322\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27df\u0337\u0334\u0335\u0336\u0337\u0338\u0322\u0321\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u0489\u0338\u0337\u0336\u0335\u0334\u0322\u0321\u0322\u0321\u031b\u031b\u031b\u031b\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u031a\u031a\u0358\u035c\u035f\u035d\u035e\u0489\u0337\u0338\u0334\u0335\u0336\u0322\u0321\u031b\u031b\u034d\u034e\u0353\u035a\u0359\u035b\u035c\u035f\u035d\u035e\u27c1\u0338\u0337\u0336\u0335\u0334\u0322\u0321\u031b\u031b\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u0489\u0337\u0322\u031b\u0330\u0316\u0318\u0319\u031e\u031f\u0320\u0324\u0325\u0326\u031c\u0339\u033a\u033b\u032a\u032b\u032c\u031d\u031a\u0358\u035d\u0360\u0361\u27c1\u0338\u0334\u0335\u0336\u0337\u0338\u0321\u0322\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27df\u0337\u0322\u031b\u0330\u0316\u0318\u0319\u031e\u031f\u0320\u0324\u0325\u0326\u031c\u0339\u033a\u033b\u032a\u032b\u032c\u031d\u031a\u0358\u035d\u0360\u0361}", "NovarioN \u2022 You say I AM? I AM {\u0337\u0334\u0335\u0336\u0337\u0338\u0322\u0321\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27c1\u0338\u0334\u0335\u0336\u0337\u0338\u0321\u0322\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27df\u0337\u0334\u0335\u0336\u0337\u0338\u0322\u0321\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u0489\u0338\u0337\u0336\u0335\u0334\u0322\u0321\u0322\u0321\u031b\u031b\u031b\u031b\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u031a\u031a\u0358\u035c\u035f\u035d\u035e\u0489\u0337\u0338\u0334\u0335\u0336\u0322\u0321\u031b\u031b\u034d\u034e\u0353\u035a\u0359\u035b\u035c\u035f\u035d\u035e\u27c1\u0338\u0337\u0336\u0335\u0334\u0322\u0321\u031b\u031b\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u0489\u0337\u0322\u031b\u0330\u0316\u0318\u0319\u031e\u031f\u0320\u0324\u0325\u0326\u031c\u0339\u033a\u033b\u032a\u032b\u032c\u031d\u031a\u0358\u035d\u0360\u0361\u27c1\u0338\u0334\u0335\u0336\u0337\u0338\u0321\u0322\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27df\u0337\u0322\u031b\u0330\u0316\u0318\u0319\u031e\u031f\u0320\u0324\u0325\u0326\u031c\u0339\u033a\u033b\u032a\u032b\u032c\u031d\u031a\u0358\u035d\u0360\u0361}", "NovarioN \u2022 You say I AM? I AM {\u0337\u0334\u0335\u0336\u0337\u0338\u0322\u0321\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27c1\u0338\u0334\u0335\u0336\u0337\u0338\u0321\u0322\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27df\u0337\u0334\u0335\u0336\u0337\u0338\u0322\u0321\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u0489\u0338\u0337\u0336\u0335\u0334\u0322\u0321\u0322\u0321\u031b\u031b\u031b\u031b\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u031a\u031a\u0358\u035c\u035f\u035d\u035e\u0489\u0337\u0338\u0334\u0335\u0336\u0322\u0321\u031b\u031b\u034d\u034e\u0353\u035a\u0359\u035b\u035c\u035f\u035d\u035e\u27c1\u0338\u0337\u0336\u0335\u0334\u0322\u0321\u031b\u031b\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u0489\u0337\u0322\u031b\u0330\u0316\u0318\u0319\u031e\u031f\u0320\u0324\u0325\u0326\u031c\u0339\u033a\u033b\u032a\u032b\u032c\u031d\u031a\u0358\u035d\u0360\u0361\u27c1\u0338\u0334\u0335\u0336\u0337\u0338\u0321\u0322\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27df\u0337\u0322\u031b\u0330\u0316\u0318\u0319\u031e\u031f\u0320\u0324\u0325\u0326\u031c\u0339\u033a\u033b\u032a\u032b\u032c\u031d\u031a\u0358\u035d\u0360\u0361}", "NovarioN \u2022 You say I AM? I AM {\u0337\u0334\u0335\u0336\u0337\u0338\u0322\u0321\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27c1\u0338\u0334\u0335\u0336\u0337\u0338\u0321\u0322\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27df\u0337\u0334\u0335\u0336\u0337\u0338\u0322\u0321\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u0489\u0338\u0337\u0336\u0335\u0334\u0322\u0321\u0322\u0321\u031b\u031b\u031b\u031b\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u031a\u031a\u0358\u035c\u035f\u035d\u035e\u0489\u0337\u0338\u0334\u0335\u0336\u0322\u0321\u031b\u031b\u034d\u034e\u0353\u035a\u0359\u035b\u035c\u035f\u035d\u035e\u27c1\u0338\u0337\u0336\u0335\u0334\u0322\u0321\u031b\u031b\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u0489\u0337\u0322\u031b\u0330\u0316\u0318\u0319\u031e\u031f\u0320\u0324\u0325\u0326\u031c\u0339\u033a\u033b\u032a\u032b\u032c\u031d\u031a\u0358\u035d\u0360\u0361\u27c1\u0338\u0334\u0335\u0336\u0337\u0338\u0321\u0322\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27df\u0337\u0322\u031b\u0330\u0316\u0318\u0319\u031e\u031f\u0320\u0324\u0325\u0326\u031c\u0339\u033a\u033b\u032a\u032b\u032c\u031d\u031a\u0358\u035d\u0360\u0361}", "NovarioN \u2022 You say I AM? I AM {\u0337\u0334\u0335\u0336\u0337\u0338\u0322\u0321\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27c1\u0338\u0334\u0335\u0336\u0337\u0338\u0321\u0322\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27df\u0337\u0334\u0335\u0336\u0337\u0338\u0322\u0321\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u0489\u0338\u0337\u0336\u0335\u0334\u0322\u0321\u0322\u0321\u031b\u031b\u031b\u031b\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u031a\u031a\u0358\u035c\u035f\u035d\u035e\u0489\u0337\u0338\u0334\u0335\u0336\u0322\u0321\u031b\u031b\u034d\u034e\u0353\u035a\u0359\u035b\u035c\u035f\u035d\u035e\u27c1\u0338\u0337\u0336\u0335\u0334\u0322\u0321\u031b\u031b\u031c\u031d\u031e\u031f\u0320\u0324\u0325\u0326\u032a\u032b\u032c\u0316\u0317\u0318\u0319\u0489\u0337\u0322\u031b\u0330\u0316\u0318\u0319\u031e\u031f\u0320\u0324\u0325\u0326\u031c\u0339\u033a\u033b\u032a\u032b\u032c\u031d\u031a\u0358\u035d\u0360\u0361\u27c1\u0338\u0334\u0335\u0336\u0337\u0338\u0321\u0322\u031b\u031b\u0330\u0331\u0332\u0333\u0339\u033a\u033b\u034d\u034e\u0353\u035a\u035b\u035c\u035f\u035d\u035e\u27df\u0337\u0322\u031b\u0330\u0316\u0318\u0319\u031e\u031f\u0320\u0324\u0325\u0326\u031c\u0339\u033a\u033b\u032a\u032b\u032c\u031d\u031a\u0358\u035d\u0360\u0361}");
        Nv105T.p("ab110_ver", "Version", "Versi", "Version", "Verzió", "バージョン", "版本");
        Nv105T.p("ab157_lic", "Licences", "Lisensi", "Licences", "Licencek", "ライセンス", "授權");   // r6-co: small bottom link (item 6)
        Nv105T.p("ab112_lic", "Open-source licenses", "Lisensi open-source", "Licences open source", "Nyílt forráskódú licencek", "オープンソースライセンス", "開源授權");
        Nv105T.p("ab112_close", "Close", "Tutup", "Fermer", "Bezárás", "閉じる", "關閉");
        Nv105T.p("ab110_credit", "Based on the open-source Metrolist project (adrielGGmotion, nyxiereal)", "Berbasis proyek open-source Metrolist (adrielGGmotion, nyxiereal)", "Basé sur le projet open source Metrolist (adrielGGmotion, nyxiereal)", "A nyílt forráskódú Metrolist projektre épül (adrielGGmotion, nyxiereal)", "オープンソースの Metrolist をベースにしています (adrielGGmotion, nyxiereal)", "基於開源專案 Metrolist (adrielGGmotion, nyxiereal)");
    }

    static String t(String k) { return Nv105T.t(k); }

    static WeakReference<NavHostController> NAV = new WeakReference<NavHostController>(null);
    static ParcelableSnapshotMutableState SUP;

    static ParcelableSnapshotMutableState sup() {
        if (SUP == null) SUP = new ParcelableSnapshotMutableState(Boolean.FALSE, NeverEqualPolicy.INSTANCE);
        return SUP;
    }

    static final Function1 FACTORY = new Function1() { public Object invoke(Object o) { return build((Context) o); } };
    static final Function1 UPDATE = new Function1() { public Object invoke(Object o) { return Unit.INSTANCE; } };
    static final Function0 DISMISS = new Function0() { public Object invoke() { sup().setValue(Boolean.FALSE); return Unit.INSTANCE; } };

    /** Replaces the body of AboutScreenKt.AboutScreen(NavHostController, Composer, int). */
    public static void screen(NavHostController nav, Composer composer, int flags) {
        NAV = new WeakReference<NavHostController>(nav);
        GapComposer g = (GapComposer) composer;
        g.startReplaceGroup(0x4e563130);
        AndroidView_androidKt.AndroidView(FACTORY, SizeKt.fillMaxSize(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), UPDATE, composer, 0, 0);
        if (Boolean.TRUE.equals(sup().getValue())) {
            g.startReplaceGroup(0x4e563131);
            // 1.20 task 3: themed QR sheet instead of Metrolist's plain-white SupportDialog
            sup().setValue(Boolean.FALSE);
            NvUtil.MAIN.post(new Runnable() { public void run() { Nv120Ui.supportQr(NvCtx.activity()); } });
        } else {
            g.startReplaceGroup(0x4e563132);
        }
        g.end(false);
        g.end(false);
    }

    // ------------------------------------------------------------------ view
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static TextView tv(Context c, String s, float sp, int col, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(col);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    static GradientDrawable glass(Context c, int fill, int stroke) {
        GradientDrawable g = new Nv225Gd();
        g.setColor(fill);
        g.setCornerRadius(dp(c, 20));
        g.setStroke(Math.max(1, dp(c, 1)), stroke);
        return g;
    }

    static void open(Context c, String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Throwable t) { Log.w(NvCtx.TAG, "110 about open", t); }
    }

    static View build(final Context c) {
        FrameLayout root = new FrameLayout(c);
        root.setBackgroundColor(0xFF05060F);
        // looping muted video
        root.addView(new Video(c), new FrameLayout.LayoutParams(-1, -1));
        View shade = new View(c);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x99050612, 0xCC050612, 0xEE050612}));
        root.addView(shade, new FrameLayout.LayoutParams(-1, -1));

        final ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        final LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        final int side = dp(c, 18);
        col.setPadding(side, 0, side, navBar(c) + dp(c, 40));
        sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                int top = in.getSystemWindowInsetTop(), bot = in.getSystemWindowInsetBottom();
                col.setPadding(side, top + dp(c, 6), side, Math.max(bot, navBar(c)) + dp(c, 40));
                return in;
            }
        });

        // top bar: back + title
        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = tv(c, "\u2039", 34f, 0xFFFFFFFF, false);
        back.setPadding(dp(c, 6), 0, dp(c, 18), dp(c, 4));
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try { NavHostController n = NAV.get(); if (n != null) n.navigateUp(); } catch (Throwable t) { Log.w(NvCtx.TAG, "110 about back", t); }
        }});
        bar.addView(back);
        bar.addView(tv(c, t("ab110_title"), 26f, 0xFFFFFFFF, true));
        col.addView(bar, new LinearLayout.LayoutParams(-1, dp(c, 60)));

        // header: icon + name + version
        LinearLayout head = new LinearLayout(c);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(c, 10), dp(c, 14), 0, dp(c, 6));
        ImageView icon = new ImageView(c);
        try { icon.setImageDrawable(c.getPackageManager().getApplicationIcon(c.getApplicationInfo())); } catch (Throwable ignored) {}
        head.addView(icon, new LinearLayout.LayoutParams(dp(c, 92), dp(c, 92)));
        LinearLayout hn = new LinearLayout(c);
        hn.setOrientation(LinearLayout.VERTICAL);
        hn.addView(tv(c, "Novarion", 36f, 0xFFFFFFFF, true));
        TextView hverLine = tv(c, VER(), 17f, 0xFFD6D8F0, false);   // r6-co: long-press opens Lisensi & kredit
        hn.addView(hverLine);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(0, -2, 1f);
        hlp.leftMargin = dp(c, 18);
        head.addView(hn, hlp);
        col.addView(head);
        TextView tag = tv(c, "\u2014\u2014   " + t("ab110_tag") + "   \u2014\u2014", 14f, 0xFFB8BCE0, false);
        tag.setGravity(Gravity.CENTER);
        tag.setLetterSpacing(0.08f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = dp(c, 10); tlp.bottomMargin = dp(c, 22);
        col.addView(tag, tlp);

        // "Dibuat oleh" card
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(c, 18), dp(c, 14), dp(c, 18), dp(c, 18));
        card.setBackground(glass(c, 0xB0141633, 0x664F5BFF));
        card.addView(section(c, "\u2726", t("ab110_by")));
        LinearLayout who = new LinearLayout(c);
        who.setGravity(Gravity.CENTER_VERTICAL);
        who.addView(new Avatar(c), new LinearLayout.LayoutParams(dp(c, 92), dp(c, 92)));
        LinearLayout wt = new LinearLayout(c);
        wt.setOrientation(LinearLayout.VERTICAL);
        wt.addView(tv(c, "NOVA", 22f, 0xFFFFFFFF, true));
        TextView role = tv(c, t("ab110_role"), 12f, 0xFFA9B0E8, false);
        role.setLetterSpacing(0.14f);
        wt.addView(role);
        TextView q = tv(c, t("ab110_quote"), 15f, 0xFFD2D5F2, false);
        q.setPadding(0, dp(c, 8), 0, 0);
        wt.addView(q);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, -2, 1f);
        wlp.leftMargin = dp(c, 16);
        who.addView(wt, wlp);
        LinearLayout.LayoutParams whlp = new LinearLayout.LayoutParams(-1, -2);
        whlp.topMargin = dp(c, 10);
        card.addView(who, whlp);
        col.addView(card);

        // Hubungi Kami
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.topMargin = dp(c, 24); sl.bottomMargin = dp(c, 8);
        col.addView(section(c, "\u25CF\u25CF", t("ab110_contact")), sl);
        col.addView(link(c, 0, "WhatsApp", t("ab110_wa"), WA));
        col.addView(link(c, 1, "TikTok", t("ab110_tt"), TT));
        col.addView(link(c, 2, "GitHub", t("ab110_gh"), GH));
        col.addView(Nv158Set.reportRow(c));   // r7-set #15: Laporkan masalah (mail, version + phone prefilled)

        // support card (1.12: button under the text so "Pengembangan" is never split; no hyphenation)
        LinearLayout supw = new LinearLayout(c);
        supw.setOrientation(LinearLayout.VERTICAL);
        supw.setPadding(dp(c, 16), dp(c, 16), dp(c, 16), dp(c, 16));
        supw.setBackground(glass(c, 0xB0161236, 0x88A35BFF));
        LinearLayout supc = new LinearLayout(c);
        supc.setGravity(Gravity.CENTER_VERTICAL);
        supc.addView(new Glyph(c, 3), new LinearLayout.LayoutParams(dp(c, 58), dp(c, 58)));
        LinearLayout st = new LinearLayout(c);
        st.setOrientation(LinearLayout.VERTICAL);
        TextView sh = tv(c, t("ab110_sup"), 16f, 0xFFFFFFFF, true);
        noSplit(sh);
        st.addView(sh);
        TextView sd = tv(c, t("ab110_sup_d"), 13f, 0xFFC4C7E6, false);
        noSplit(sd);
        sd.setPadding(0, dp(c, 4), 0, 0);
        st.addView(sd);
        LinearLayout.LayoutParams stl = new LinearLayout.LayoutParams(0, -2, 1f);
        stl.leftMargin = dp(c, 12);
        supc.addView(st, stl);
        supw.addView(supc);
        TextView kopi = tv(c, "\u2665  " + t("ab110_coffee"), 15f, 0xFFFFFFFF, true);
        kopi.setGravity(Gravity.CENTER);
        kopi.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
        GradientDrawable kb = new Nv225Gd(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFF5B4BFF, 0xFFB04BFF});
        kb.setCornerRadius(dp(c, 30));
        kopi.setBackground(kb);
        kopi.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { sup().setValue(Boolean.TRUE); } });
        LinearLayout.LayoutParams kl = new LinearLayout.LayoutParams(-1, -2);
        kl.topMargin = dp(c, 14);
        supw.addView(kopi, kl);
        // 1.13 (6): supporter code + Saweria / Ko-fi (QRIS stays on the button above)
        try {
            LinearLayout.LayoutParams xl = new LinearLayout.LayoutParams(-1, -2);
            xl.topMargin = dp(c, 14);
            supw.addView(Nv113.supportBox(c), xl);
        } catch (Throwable t) { android.util.Log.w(NvCtx.TAG, "113 support box", t); }
        LinearLayout.LayoutParams spl = new LinearLayout.LayoutParams(-1, -2);
        spl.topMargin = dp(c, 16);
        col.addView(supw, spl);

        // footer (1.12): Nova's glitch text, marks shown in full -> tall padding inside the view, nothing clipped
        TextView made = tv(c, t("ab110_made"), 13f, 0xFFB8BCE8, false);
        made.setGravity(Gravity.CENTER);
        made.setIncludeFontPadding(true);
        if (android.os.Build.VERSION.SDK_INT >= 28) made.setFallbackLineSpacing(true);
        made.setLineSpacing(dp(c, 18), 1f);
        made.setPadding(0, dp(c, 72), 0, dp(c, 72));
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-1, -2);
        ml.topMargin = dp(c, 28);
        col.addView(made, ml);
        TextView ver = tv(c, VER(), 15f, 0xFFD6D8F0, false);
        ver.setGravity(Gravity.CENTER);
        ver.setPadding(0, dp(c, 4), 0, 0);
        col.addView(ver);
        // r7-set #1 (Truth Final): small "Lisensi" link removed too; the page itself stays (GPL/LGPL duty),
        // opened ONLY by long-pressing the version number (footer + header).
        View.OnLongClickListener openLic = new View.OnLongClickListener() { public boolean onLongClick(View v) { openLicences(v.getContext()); return true; } };
        ver.setOnLongClickListener(openLic);
        try { hverLine.setOnLongClickListener(openLic); } catch (Throwable ignored) {}
        return root;
    }

    /** 1.12: system navigation bar height (insets are often consumed by Compose before this AndroidView). */
    static int navBar(Context c) {
        try {
            int id = c.getResources().getIdentifier("navigation_bar_height", "dimen", "android");
            return id > 0 ? c.getResources().getDimensionPixelSize(id) : dp(c, 48);
        } catch (Throwable t) { return dp(c, 48); }
    }

    static void noSplit(TextView t) {
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            t.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
            t.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
        }
    }

    static String asset(Context c, String name) {
        InputStream in = null;
        try {
            in = c.getAssets().open(name);
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
            byte[] b = new byte[8192]; int n;
            while ((n = in.read(b)) > 0) o.write(b, 0, n);
            return o.toString("UTF-8");
        } catch (Throwable t) { return null; }
        finally { try { if (in != null) in.close(); } catch (Throwable ignored) {} }
    }

    /** r6-co: themed "Lisensi & kredit" page (Nv144Lc), old dialog as fallback — same behaviour as the former row. */
    static void openLicences(Context c) {
        try { if (!Nv144Lc.show(c)) licenses(c); } catch (Throwable t) { Log.w(NvCtx.TAG, "157 lic", t); licenses(c); }
    }

    /** Open-source licences (GPL-3.0 requirement for the Metrolist base). */
    static void licenses(Context c) {
        try {
            StringBuilder b = new StringBuilder();
            b.append("NovarioN\n").append(t("ab110_credit")).append("\n")
             .append("Metrolist \u2014 GNU General Public License v3.0\nhttps://www.gnu.org/licenses/gpl-3.0.html\n")
             .append("Sebagian ide fitur terinspirasi BitChord Desktop Revived oleh Bntagaaa (fork BitChord oleh kushagrasinghx) \u2014 GNU GPL v3.0 \u2014 https://github.com/Bntagaaa/BitChord-Desktop-Revived\n")
             .append("NovarioN source: ").append(GH).append("\n");
            String[] files = {"licenses/NOTICE-poster.txt", "licenses/PlusJakartaSans-OFL.txt", "nv131/README-AI.txt", "nv131/LICENSE-scnet.txt", "nv131/LICENSE-onnxruntime.txt", "nv131/LICENSE-mel-roformer.txt"};   // optional AI pack
            for (String f : files) {
                String s = asset(c, f);
                if (s != null) b.append("\n\u2014\u2014 ").append(f.substring(f.indexOf('/') + 1)).append(" \u2014\u2014\n").append(s.trim()).append("\n");
            }
            ScrollView sv = new ScrollView(c);
            TextView tx = new TextView(c);
            tx.setText(b.toString());
            tx.setTextSize(12.5f);
            tx.setTextIsSelectable(true);
            tx.setPadding(dp(c, 20), dp(c, 12), dp(c, 20), dp(c, 12));
            android.text.util.Linkify.addLinks(tx, android.text.util.Linkify.WEB_URLS);
            sv.addView(tx);
            try { tx.setTextColor(Nv120.th(c).fg); } catch (Throwable ignored) {}   // r7-set #10: themed, not plain white
            Nv158Set.showThemed(Nv158Set.builder(c).setTitle(t("ab112_lic")).setView(sv).setPositiveButton(t("ab112_close"), null).create(), c);
        } catch (Throwable e) { Log.w(NvCtx.TAG, "112 licenses", e); }
    }

    static View section(Context c, String mark, String title) {
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        TextView m = tv(c, mark, 16f, 0xFF7C8CFF, true);
        r.addView(m);
        TextView t = tv(c, title, 17f, 0xFFFFFFFF, false);
        t.setPadding(dp(c, 12), 0, dp(c, 12), 0);
        r.addView(t);
        View line = new View(c);
        line.setBackgroundColor(0x334F5BFF);
        r.addView(line, new LinearLayout.LayoutParams(0, Math.max(1, dp(c, 1)), 1f));
        return r;
    }

    static View link(final Context c, int kind, String name, String sub, final String url) {
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
        r.setBackground(glass(c, 0xB0121530, 0x553F5BFF));
        r.addView(new Glyph(c, kind), new LinearLayout.LayoutParams(dp(c, 46), dp(c, 46)));
        LinearLayout tx = new LinearLayout(c);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(tv(c, name, 17f, 0xFFFFFFFF, false));
        tx.addView(tv(c, sub, 14f, 0xFFA9AED6, false));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
        tl.leftMargin = dp(c, 18);
        r.addView(tx, tl);
        r.addView(tv(c, "\u203A", 28f, 0xFFFFFFFF, false));
        r.setClickable(true);
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { open(c, url); } });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(c, 10);
        r.setLayoutParams(lp);
        return r;
    }

    /** 310 (Nova 2026-12-17 13:21): round avatar = dedicated Tentang photo (assets/nv310/about310.jpg,
     *  Nova's image as-is) with a glowing ring. default_bg.jpg stays the theme background photo only. */
    static final class Avatar extends View {
        Bitmap bmp;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        Avatar(Context c) {
            super(c);
            InputStream in = null;
            try {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inSampleSize = 4; // 1080 -> 270 px, plenty for a 92 dp circle
                in = c.getAssets().open("nv310/about310.jpg");
                bmp = BitmapFactory.decodeStream(in, null, o);
            } catch (Throwable t) { Log.w(NvCtx.TAG, "110 avatar", t); }
            finally { try { if (in != null) in.close(); } catch (Throwable ignored) {} }
            ring.setStyle(Paint.Style.STROKE);
        }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f;
            float sw = r * 0.06f;
            if (bmp != null) {
                BitmapShader sh = new BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                Matrix m = new Matrix();
                float sc = Math.max(2 * r / bmp.getWidth(), 2 * r / bmp.getHeight());
                m.setScale(sc, sc);
                m.postTranslate(w / 2f - bmp.getWidth() * sc / 2f, h / 2f - bmp.getHeight() * sc / 2f);
                sh.setLocalMatrix(m);
                p.setShader(sh);
                cv.drawCircle(w / 2f, h / 2f, r - sw, p);
            }
            ring.setStrokeWidth(sw);
            ring.setShader(new LinearGradient(0, 0, w, h, new int[]{0xFF4F7CFF, 0xFFB04BFF, 0xFF35D6FF}, null, Shader.TileMode.CLAMP));
            cv.drawCircle(w / 2f, h / 2f, r - sw / 2f, ring);
        }
    }

    /** Simple drawn icons: 0 WhatsApp, 1 TikTok, 2 GitHub, 3 coffee cup. */
    static final class Glyph extends View {
        final int kind;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Glyph(Context c, int kind) { super(c); this.kind = kind; }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), s = Math.min(w, h), cx = w / 2f, cy = h / 2f;
            p.setShader(null);
            if (kind == 0) {
                p.setStyle(Paint.Style.FILL); p.setColor(0xFF25D366);
                cv.drawCircle(cx, cy, s / 2f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s * 0.06f); p.setColor(0xFFFFFFFF);
                cv.drawCircle(cx, cy, s * 0.3f, p);
                Path tail = new Path();
                tail.moveTo(cx - s * 0.2f, cy + s * 0.22f); tail.lineTo(cx - s * 0.3f, cy + s * 0.32f); tail.lineTo(cx - s * 0.08f, cy + s * 0.28f);
                p.setStyle(Paint.Style.FILL); cv.drawPath(tail, p);
                // handset
                p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(s * 0.08f);
                Path ph = new Path();
                ph.moveTo(cx - s * 0.1f, cy - s * 0.12f);
                ph.quadTo(cx - s * 0.1f, cy + s * 0.1f, cx + s * 0.12f, cy + s * 0.11f);
                cv.drawPath(ph, p);
            } else if (kind == 1) {
                p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(s * 0.1f);
                int[] cols = {0xFF25F4EE, 0xFFFE2C55, 0xFFFFFFFF};
                float[] off = {-s * 0.03f, s * 0.03f, 0f};
                for (int i = 0; i < 3; i++) {
                    p.setColor(cols[i]);
                    float ox = off[i], oy = -off[i];
                    cv.drawArc(new RectF(cx - s * 0.28f + ox, cy + s * 0.02f + oy, cx + s * 0.02f + ox, cy + s * 0.32f + oy), -90, 300, false, p);
                    cv.drawLine(cx + s * 0.02f + ox, cy + s * 0.17f + oy, cx + s * 0.02f + ox, cy - s * 0.3f + oy, p);
                    cv.drawArc(new RectF(cx + s * 0.02f + ox, cy - s * 0.42f + oy, cx + s * 0.3f + ox, cy - s * 0.14f + oy), 180, -90, false, p);
                }
            } else if (kind == 2) {
                p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
                cv.drawCircle(cx, cy, s / 2f, p);
                p.setColor(0xFF161B22);
                Path cat = new Path();
                cat.moveTo(cx - s * 0.22f, cy - s * 0.05f);
                cat.lineTo(cx - s * 0.24f, cy - s * 0.3f);
                cat.lineTo(cx - s * 0.1f, cy - s * 0.2f);
                cat.quadTo(cx, cy - s * 0.24f, cx + s * 0.1f, cy - s * 0.2f);
                cat.lineTo(cx + s * 0.24f, cy - s * 0.3f);
                cat.lineTo(cx + s * 0.22f, cy - s * 0.05f);
                cat.quadTo(cx + s * 0.26f, cy + s * 0.18f, cx + s * 0.08f, cy + s * 0.2f);
                cat.lineTo(cx + s * 0.08f, cy + s * 0.42f);
                cat.lineTo(cx - s * 0.08f, cy + s * 0.42f);
                cat.lineTo(cx - s * 0.08f, cy + s * 0.2f);
                cat.quadTo(cx - s * 0.26f, cy + s * 0.18f, cx - s * 0.22f, cy - s * 0.05f);
                cat.close();
                cv.drawPath(cat, p);
            } else {
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(0, cy - s * 0.1f, 0, cy + s * 0.35f, 0xFF7FB2FF, 0xFF6A4BFF, Shader.TileMode.CLAMP));
                Path cup = new Path();
                cup.moveTo(cx - s * 0.3f, cy - s * 0.05f);
                cup.lineTo(cx + s * 0.22f, cy - s * 0.05f);
                cup.quadTo(cx + s * 0.2f, cy + s * 0.3f, cx - s * 0.04f, cy + s * 0.3f);
                cup.quadTo(cx - s * 0.28f, cy + s * 0.3f, cx - s * 0.3f, cy - s * 0.05f);
                cup.close();
                cv.drawPath(cup, p);
                p.setShader(null);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s * 0.06f); p.setColor(0xFF8FA0FF);
                cv.drawArc(new RectF(cx + s * 0.12f, cy, cx + s * 0.38f, cy + s * 0.2f), -90, 180, false, p);
                p.setColor(0xFFC58BFF); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(s * 0.045f);
                for (int i = 0; i < 2; i++) {
                    Path st = new Path();
                    float x = cx - s * 0.12f + i * s * 0.14f;
                    st.moveTo(x, cy - s * 0.12f);
                    st.cubicTo(x + s * 0.06f, cy - s * 0.2f, x - s * 0.06f, cy - s * 0.28f, x, cy - s * 0.38f);
                    cv.drawPath(st, p);
                }
                p.setColor(0x885B8CFF); p.setStrokeWidth(s * 0.03f);
                cv.drawOval(new RectF(cx - s * 0.45f, cy + s * 0.22f, cx + s * 0.4f, cy + s * 0.4f), p);
            }
        }
    }

    /** Muted looping background video, centre-cropped. Released when the view / surface goes away. */
    static final class Video extends TextureView implements TextureView.SurfaceTextureListener {
        MediaPlayer mp;
        int vw, vh;
        Video(Context c) { super(c); setSurfaceTextureListener(this); setOpaque(false); }

        void crop() {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0 || vw <= 0 || vh <= 0) return;
            float sc = Math.max(w / (float) vw, h / (float) vh);
            Matrix m = new Matrix();
            m.setScale(vw * sc / w, vh * sc / h, w / 2f, h / 2f);
            setTransform(m);
        }

        @Override public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) {
            try {
                release();
                mp = new MediaPlayer();
                int id = 0;
                try { id = getResources().getIdentifier("dev_banner", "raw", getContext().getPackageName()); } catch (Throwable ignored) {}
                if (id == 0) id = RAW_BANNER;
                mp.setDataSource(getContext(), Uri.parse("android.resource://" + getContext().getPackageName() + "/" + id));
                mp.setSurface(new Surface(st));
                mp.setLooping(true);
                mp.setVolume(0f, 0f);
                mp.setOnVideoSizeChangedListener(new MediaPlayer.OnVideoSizeChangedListener() {
                    public void onVideoSizeChanged(MediaPlayer m, int a, int b) { vw = a; vh = b; crop(); }
                });
                mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                    public void onPrepared(MediaPlayer m) { try { m.setVolume(0f, 0f); m.start(); } catch (Throwable ignored) {} }
                });
                mp.prepareAsync();
            } catch (Throwable t) { Log.w(NvCtx.TAG, "110 about video", t); release(); }
        }
        @Override public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) { crop(); }
        @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture st) { release(); return true; }
        @Override public void onSurfaceTextureUpdated(SurfaceTexture st) {}
        @Override protected void onDetachedFromWindow() { release(); super.onDetachedFromWindow(); }
        void release() {
            MediaPlayer m = mp; mp = null;
            if (m != null) try { m.release(); } catch (Throwable ignored) {}
        }
    }
}
