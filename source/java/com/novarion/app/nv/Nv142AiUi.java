package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.media3.exoplayer.ExoPlayerImpl;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * NovarioN 1.05 vc42 — AI UI.
 *  (D) NovarioN's own AI star (✦ style, violet → pink "cosmos" gradient + small companion star; NOT Google's Gemini
 *      logo). Beranda: directly LEFT of the account circle, order api · ✦ · foto (the flame chip moves left by the
 *      star's width, greeting padding grows the same). YouTube mode: in the top bar beside the account circle.
 *      Tap = NovarioN AI chat sheet (text + mic). Guests get the existing "Tautkan dengan Google" prompt (Nv137Guest).
 *  (A) "✦ Tanya AI" sheet for the YouTube watch page: summary / questions / moments; every MM:SS in the answer is a
 *      tappable link that seeks the video.
 *  (B/C) the same sheet in voice mode (Dynamic Island).
 */
public final class Nv142AiUi {
    private Nv142AiUi() {}

    static final String TAG = "Nv142AiUi";
    static final float STAR_DP = 34f, GAP_DP = 4f;

    static {
        try {
            Nv105T.p("ai142_hint", "Ask or give a command…", "Tanya atau beri perintah…", "Posez une question ou donnez un ordre…", "Kérdezz vagy adj parancsot…", "質問やコマンドを入力…", "提問或下指令…");
            Nv105T.p("ai142_hello", "Hi! I'm NovarioN AI. Tell me a song to play, or ask me to change the volume, EQ, tempo, pitch or sound style (3D, Lo-fi…).",
                    "Hai! Aku AI NovarioN. Sebut lagu yang mau diputar, atau minta ubah volume, EQ, tempo, pitch, atau gaya suara (3D, Lo-fi…).",
                    "Salut ! Je suis NovarioN AI. Dites-moi un titre à lancer, ou demandez de changer le volume, l'EQ, le tempo, la hauteur ou le style sonore (3D, Lo-fi…).",
                    "Szia! A NovarioN AI vagyok. Mondj egy dalt, vagy kérd a hangerő, EQ, tempó, hangmagasság vagy hangstílus (3D, Lo-fi…) módosítását.",
                    "こんにちは!NovarioN AI です。再生したい曲や、音量・EQ・テンポ・ピッチ・サウンドスタイル(3D、Lo-fi…)の変更を伝えてください。",
                    "嗨!我是 NovarioN AI。告訴我要播放的歌曲,或請我調整音量、EQ、速度、音高或音效風格(3D、Lo-fi…)。");
            Nv105T.p("ai142_listen", "Listening…", "Mendengarkan…", "J'écoute…", "Figyelek…", "聞いています…", "正在聆聽…");
            Nv105T.p("ai142_think", "Thinking…", "Sedang berpikir…", "Je réfléchis…", "Gondolkodom…", "考え中…", "思考中…");
            Nv105T.p("ai142_send", "Send", "Kirim", "Envoyer", "Küldés", "送信", "傳送");
            Nv105T.p("ai142_mic", "Speak", "Bicara", "Parler", "Beszéd", "話す", "說話");
            Nv105T.p("ai142_close", "Close", "Tutup", "Fermer", "Bezárás", "閉じる", "關閉");
            Nv105T.p("ai142_island_tip", "Tip: tap the Dynamic Island for the music controls; \u2726 on its card opens me again right here.",
                    "Tips: ketuk Dynamic Island untuk kontrol musik; \u2726 di kartunya membuka aku lagi di sini.",
                    "Astuce : touchez la Dynamic Island pour les commandes de musique ; \u2726 sur sa carte me rouvre ici.",
                    "Tipp: koppints a Dynamic Islandre a zenevezérlőkért; a kártyáján lévő \u2726 itt nyit meg újra.",
                    "ヒント：Dynamic Island をタップで音楽コントロール。カードの \u2726 でここに再表示。",
                    "提示：輕觸 Dynamic Island 可開啟音樂控制；卡片上的 \u2726 會在這裡再次開啟我。");
            Nv105T.p("ai142_s1", "Play Faded by Alan Walker", "Putar Faded – Alan Walker", "Joue Faded d'Alan Walker", "Játszd: Faded – Alan Walker", "Alan Walker の Faded を再生", "播放 Alan Walker 的 Faded");
            Nv105T.p("ai142_s2", "3D sound", "Suara 3D", "Son 3D", "3D hang", "3D サウンド", "3D 音效");
            Nv105T.p("ai142_s3", "Lo-fi style", "Gaya Lo-fi", "Style Lo-fi", "Lo-fi stílus", "Lo-fi スタイル", "Lo-fi 風格");
            Nv105T.p("ai142_s4", "Volume 50%", "Volume 50%", "Volume 50 %", "Hangerő 50%", "音量 50%", "音量 50%");
            Nv105T.p("ai142_ask", "Ask AI", "Tanya AI", "Demander à l'IA", "Kérdezd az AI-t", "AI に質問", "問 AI");
            Nv105T.p("ai142_v_hello", "Ask anything about this video. Tap a time like 02:15 to jump there.",
                    "Tanya apa saja tentang video ini. Ketuk waktu seperti 02:15 untuk lompat ke momen itu.",
                    "Posez une question sur cette vidéo. Touchez une heure comme 02:15 pour y aller.",
                    "Kérdezz bármit a videóról. Koppints egy időpontra (pl. 02:15) az ugráshoz.",
                    "この動画について何でも質問してください。02:15 のような時間をタップするとその場面へ移動します。",
                    "可詢問關於這部影片的任何問題。點擊 02:15 等時間即可跳轉。");
            Nv105T.p("ai142_v1", "Summarize this video", "Ringkas video ini", "Résume cette vidéo", "Foglald össze a videót", "この動画を要約", "總結這部影片");
            Nv105T.p("ai142_v1q", "Summarize this video briefly, with the key moments and their timestamps.",
                    "Ringkas video ini secara singkat, lengkap dengan momen penting dan timestamp-nya.",
                    "Résume brièvement cette vidéo, avec les moments clés et leurs horodatages.",
                    "Foglald össze röviden a videót a fő pillanatokkal és időbélyegeikkel.",
                    "この動画を簡潔に要約し、重要な場面とタイムスタンプを示して。",
                    "簡短總結這部影片,並列出重點時刻與時間戳。");
            Nv105T.p("ai142_v2", "Key moments", "Momen penting", "Moments clés", "Fő pillanatok", "重要な場面", "重點時刻");
            Nv105T.p("ai142_v2q", "List the important moments of this video with timestamps.",
                    "Sebutkan momen-momen penting di video ini beserta timestamp-nya.",
                    "Liste les moments importants de cette vidéo avec les horodatages.",
                    "Sorold fel a videó fontos pillanatait időbélyegekkel.",
                    "この動画の重要な場面をタイムスタンプ付きで挙げて。",
                    "列出這部影片的重要時刻與時間戳。");
            Nv105T.p("ai142_v3", "Main points", "Poin utama", "Points principaux", "Fő pontok", "要点", "重點");
            Nv105T.p("ai142_v3q", "What are the main points of this video?", "Apa saja poin utama video ini?", "Quels sont les points principaux de cette vidéo ?",
                    "Mik a videó fő pontjai?", "この動画の要点は何?", "這部影片的重點是什麼?");
            Nv105T.p("ai142_v_text", "(Answered from the title, description and subtitles of the video.)",
                    "(Dijawab dari judul, deskripsi, dan subtitle video.)",
                    "(Réponse basée sur le titre, la description et les sous-titres.)",
                    "(A cím, a leírás és a feliratok alapján.)",
                    "(動画のタイトル・説明・字幕から回答しました。)",
                    "(根據影片標題、說明與字幕回答。)");
            // 1.10 vc47 (di): AI panel floating over other apps (Nv147Di)
            Nv105T.p("di147_mic_bg", "This phone doesn't let apps use the microphone over other apps. Type your request below \u2014 it works the same.",
                    "HP ini tidak mengizinkan mikrofon dipakai di atas aplikasi lain. Ketik permintaanmu di bawah \u2014 hasilnya sama.",
                    "Ce téléphone n'autorise pas le micro par-dessus d'autres applis. Tapez votre demande ci-dessous \u2014 le résultat est le même.",
                    "Ez a telefon nem engedi a mikrofont más alkalmazások felett. Írd be lent a kérésed \u2014 ugyanúgy működik.",
                    "この端末では他のアプリの上でマイクを使えません。下に入力してください \u2014 結果は同じです。",
                    "這支手機不允許在其他應用程式上使用麥克風。請在下方輸入 \u2014 效果相同。");
            Nv105T.p("di147_mic_perm", "Voice needs the microphone permission: tap \u2726 on Beranda once and allow it. You can type here meanwhile.",
                    "Suara butuh izin mikrofon: ketuk \u2726 di Beranda sekali lalu izinkan. Sementara itu kamu bisa mengetik di sini.",
                    "La voix a besoin du micro : touchez \u2726 sur l'accueil une fois et autorisez-le. En attendant, tapez ici.",
                    "A hanghoz mikrofonengedély kell: koppints egyszer a \u2726-ra a kezdőlapon, és engedélyezd. Addig írhatsz ide.",
                    "音声にはマイクの許可が必要です。ホームの \u2726 を一度タップして許可してください。それまではここに入力できます。",
                    "語音需要麥克風權限：在首頁點一次 \u2726 並允許。在此之前可以先在這裡輸入。");
            Nv105T.p("di147_type_hint", "Type what you want (voice over other apps is blocked on this phone). Tap \uD83C\uDF99 to try voice again.",
                    "Ketik yang kamu mau (suara di atas aplikasi lain diblokir HP ini). Ketuk \uD83C\uDF99 untuk mencoba suara lagi.",
                    "Tapez votre demande (la voix par-dessus d'autres applis est bloquée sur ce téléphone). Touchez \uD83C\uDF99 pour réessayer.",
                    "Írd be, mit szeretnél (a hang más alkalmazások felett tiltva van ezen a telefonon). \uD83C\uDF99 = újrapróbálás.",
                    "やりたいことを入力してください(この端末では他のアプリ上の音声がブロックされています)。\uD83C\uDF99 で再試行。",
                    "請輸入你想要的(這支手機封鎖了其他應用程式上的語音)。點 \uD83C\uDF99 再試一次語音。");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    // ================================================================== (D) the star
    static final class Star extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();
        float pad = 0.18f;
        Star(Context c) {
            super(c);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            setContentDescription(t("ai142_name"));
            setClickable(true);
        }
        static void star(Path path, float cx, float cy, float r, float waist) {
            // 4-point sparkle with concave sides (✦)
            path.moveTo(cx, cy - r);
            path.quadTo(cx + r * waist, cy - r * waist, cx + r, cy);
            path.quadTo(cx + r * waist, cy + r * waist, cx, cy + r);
            path.quadTo(cx - r * waist, cy + r * waist, cx - r, cy);
            path.quadTo(cx - r * waist, cy - r * waist, cx, cy - r);
            path.close();
        }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), s = Math.min(w, h);
            if (s <= 0) return;
            float r = s * (0.5f - pad), cx = w / 2f - s * 0.03f, cy = h / 2f + s * 0.03f;
            path.reset();
            star(path, cx, cy, r, 0.16f);
            int c0 = 0xFF8A5CFF, c1 = 0xFFFF5FA8, c2 = 0xFF45D4FF;
            p.setShader(new LinearGradient(cx - r, cy - r, cx + r, cy + r, new int[]{c2, c0, c1}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            glow.setColor(0x668A5CFF);
            glow.setShadowLayer(s * 0.10f, 0, 0, 0x888A5CFF);
            cv.drawPath(path, glow);
            cv.drawPath(path, p);
            // small companion star (top-right) = the NovarioN "cosmos" touch
            path.reset();
            star(path, cx + r * 0.95f, cy - r * 0.92f, r * 0.30f, 0.2f);
            p.setShader(null);
            p.setColor(0xFFFFD86B);
            cv.drawPath(path, p);
        }
    }

    static String askLabel() { return "✦ " + t("ai142_ask"); }

    /** Width the Beranda star takes (star + gap), used by Nv139Home for the flame chip and the greeting padding. */
    public static int homeW(Context c) { return dp(c, STAR_DP) + dp(c, GAP_DP); }

    /** From Nv112.homeView: star directly left of the profile photo (api · ✦ · foto). */
    public static void attachHome(final Context c, FrameLayout f, int avatarW, int avatarMargin) {
        Star s = new Star(c);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(c, STAR_DP), dp(c, STAR_DP), Gravity.END | Gravity.CENTER_VERTICAL);
        lp.rightMargin = avatarMargin + avatarW + dp(c, GAP_DP);
        f.addView(s, lp);
        final Runnable open = new Runnable() { public void run() {
            Activity a = Nv112.act(c);
            if (a == null) a = NvCtx.activity();
            if (a != null) openMusic(a, false, false);
        }};
        s.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { open.run(); } });
        Nv112.hot(s, open);
    }

    /** From Nv140UiPages.tabBar: star beside the account circle in YouTube mode. */
    public static View ytStar(final Activity a) {
        Star s = new Star(a);
        s.pad = 0.26f;
        s.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { openMusic(a, false, false); } });
        return s;
    }

    // ================================================================== palette
    static final class Pal { boolean dark; int bg, card, fg, fg2, acc, onAcc, line; }

    static Pal palMusic(Context c) {
        Pal p = new Pal();
        try {
            Nv120.Th th = Nv120.th(c);
            p.dark = th.dark; p.bg = th.bg; p.card = th.card; p.fg = th.fg; p.fg2 = th.fg2; p.acc = th.acc; p.onAcc = th.onAcc; p.line = th.line;
        } catch (Throwable t) { p = palYt(true); }
        return p;
    }

    static Pal palYt(boolean sysDark) {
        // r9-set: YouTube-layer AI sheet follows the same effective theme as Music (Nv160Set)
        Pal p = new Pal();
        int[] y = Nv160Set.ytPalette(sysDark);
        p.dark = y[Nv160SetPure.Y_DARK] != 0;
        p.bg = y[Nv160SetPure.Y_SHEET]; p.card = y[Nv160SetPure.Y_CHIP];
        p.fg = y[Nv160SetPure.Y_TEXT]; p.fg2 = y[Nv160SetPure.Y_TEXT2]; p.line = y[Nv160SetPure.Y_LINE];
        p.acc = y[Nv160SetPure.Y_ACCENT]; p.onAcc = y[Nv160SetPure.Y_ON_ACCENT];
        return p;
    }

    static boolean sysDark(Context c) {
        try { return (c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES; } catch (Throwable t) { return true; }
    }

    static GradientDrawable box(int col, float r) { GradientDrawable g = new Nv225Gd(); g.setColor(col); g.setCornerRadius(r); return g; }

    // ================================================================== the sheet
    interface Seek { void to(long ms); }

    static final class Sheet {
        final Context a; final Pal p; final Dialog d;   // 1.10 vc47: Context (Activity inside NovarioN; themed app context for the overlay panel)
        final boolean ov;                               // 1.10 vc47: floating over another app (TYPE_APPLICATION_OVERLAY, Nv147Di)
        int turnNo;                                     // 1.10 vc47: auto-close only for the turn it was scheduled for
        final LinearLayout list; final ScrollView sc; final EditText in; final TextView status; final Star micStar;
        final LinearLayout chips; final View micBtn; final TextView sendBtn;
        boolean busy, listening, island, autoListen;
        boolean ytLayer;   // r8-ai #10: opened in the YouTube layer (Favorit = liked videos there)
        boolean pausedForMic;
        Seek seek;
        Nv142Ai.VideoChat video;
        final List<JSONObject> history = new ArrayList<JSONObject>();
        LinearLayout explainCard;
        TextView quotaTv;   // 1.06 vc43: "Sisa x/8 hari ini" / "∞ tanpa batas"
        TextView offTv;     // 1.07 vc44: offline hint

        void refreshQuota() {
            refreshOffline();
            if (quotaTv == null) return;
            try { quotaTv.setText(Nv143AiUse.label()); quotaTv.setVisibility(View.VISIBLE); } catch (Throwable t) { quotaTv.setVisibility(View.GONE); }
        }

        void refreshOffline() {
            if (offTv == null) return;
            try { offTv.setVisibility(Nv144AiNet.online(a) ? View.GONE : View.VISIBLE); } catch (Throwable t) { offTv.setVisibility(View.GONE); }
        }

        Sheet(Activity act, Pal pal, String title, String sub) { this(act, pal, title, sub, false); }

        Sheet(Context act, Pal pal, String title, String sub, boolean overlay) {
            a = act; p = pal; ov = overlay;
            d = ov ? Nv147Di.dialog(a, p.dark)                // 1.10 vc47: overlay window over the current app
                   : Nv146DiAct.dialog((Activity) a, p.dark); // 1.09 vc46: Material dialog theme inside the translucent island panel; else new Dialog(a)
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout root = new LinearLayout(a);
            root.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable bg = new Nv225Gd();
            bg.setColor(p.bg);
            float r = dp(a, 22);
            bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
            root.setBackground(bg);
            // handle
            View hdl = new View(a);
            hdl.setBackground(box(p.fg2 & 0x66FFFFFF | 0x22000000, dp(a, 3)));
            LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(dp(a, 36), dp(a, 4));
            hl.gravity = Gravity.CENTER_HORIZONTAL; hl.topMargin = dp(a, 8);
            root.addView(hdl, hl);
            // header
            LinearLayout head = new LinearLayout(a);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.setPadding(dp(a, 14), dp(a, 6), dp(a, 6), dp(a, 6));
            Star st = new Star(a); st.setClickable(false);
            head.addView(st, new LinearLayout.LayoutParams(dp(a, 30), dp(a, 30)));
            LinearLayout tcol = new LinearLayout(a);
            tcol.setOrientation(LinearLayout.VERTICAL);
            tcol.setPadding(dp(a, 10), 0, 0, 0);
            TextView tt = tv(title, 17, p.fg, true);
            tcol.addView(tt);
            if (sub != null && sub.length() > 0) { TextView s2 = tv(sub, 12.5f, p.fg2, false); s2.setSingleLine(true); s2.setEllipsize(android.text.TextUtils.TruncateAt.END); tcol.addView(s2); }
            head.addView(tcol, new LinearLayout.LayoutParams(0, -2, 1f));
            quotaTv = tv("", 12, p.fg2, true);
            quotaTv.setBackground(box(p.card, dp(a, 999)));
            quotaTv.setPadding(dp(a, 10), dp(a, 4), dp(a, 10), dp(a, 4));
            quotaTv.setSingleLine(true);
            head.addView(quotaTv, new LinearLayout.LayoutParams(-2, -2));
            refreshQuota();
            TextView x = tv("✕", 18, p.fg2, false);
            x.setGravity(Gravity.CENTER);
            x.setContentDescription(t("ai142_close"));
            x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
            head.addView(x, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
            root.addView(head);
            View ln = new View(a); ln.setBackgroundColor(p.line);
            root.addView(ln, new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 0.7f))));
            // 1.07 vc44: offline hint (hidden when online; refreshed with the quota pill)
            Nv144AiNet.init();
            offTv = tv(t("ai144_offline"), 12.5f, p.fg, false);
            GradientDrawable og = box(p.card, dp(a, 12));
            og.setStroke(Math.max(1, dp(a, 1)), p.acc);
            offTv.setBackground(og);
            offTv.setPadding(dp(a, 12), dp(a, 7), dp(a, 12), dp(a, 7));
            LinearLayout.LayoutParams ol = new LinearLayout.LayoutParams(-1, -2);
            ol.setMargins(dp(a, 14), dp(a, 8), dp(a, 14), 0);
            root.addView(offTv, ol);
            refreshOffline();
            // messages
            sc = new ScrollView(a);
            sc.setFillViewport(true);
            list = new LinearLayout(a);
            list.setOrientation(LinearLayout.VERTICAL);
            list.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 10));
            sc.addView(list);
            root.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1f));
            // suggestion chips
            HorizontalScrollView hs = new HorizontalScrollView(a);
            hs.setHorizontalScrollBarEnabled(false);
            chips = new LinearLayout(a);
            chips.setPadding(dp(a, 12), dp(a, 4), dp(a, 12), dp(a, 4));
            hs.addView(chips);
            root.addView(hs);
            // status
            status = tv("", 13, p.fg2, false);
            status.setPadding(dp(a, 16), dp(a, 2), dp(a, 16), dp(a, 2));
            status.setVisibility(View.GONE);
            root.addView(status);
            // input row
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(a, 12), dp(a, 6), dp(a, 8), dp(a, 12));
            in = new EditText(a);
            in.setHint(t("ai142_hint"));
            in.setTextColor(p.fg);
            in.setHintTextColor(p.fg2);
            in.setTextSize(15);
            in.setMaxLines(4);
            in.setImeOptions(EditorInfo.IME_ACTION_SEND);
            in.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            in.setBackground(box(p.card, dp(a, 22)));
            in.setPadding(dp(a, 16), dp(a, 10), dp(a, 16), dp(a, 10));
            try { String pp = NvCtx.prefs().getString("nv179_ai_prompt", null);   // r23: share sheet NovarioN AI with song context
                if (pp != null && pp.length() > 0) { in.setText(pp); in.setSelection(pp.length()); NvCtx.prefs().edit().remove("nv179_ai_prompt").apply(); } } catch (Throwable ignored) {}
            row.addView(in, new LinearLayout.LayoutParams(0, -2, 1f));
            micStar = null;
            TextView mic = tv("🎙", 18, p.onAcc, false);
            mic.setGravity(Gravity.CENTER);
            mic.setContentDescription(t("ai142_mic"));
            mic.setBackground(box(p.acc, dp(a, 22)));
            LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)); ml.leftMargin = dp(a, 8);
            row.addView(mic, ml);
            micBtn = mic;
            sendBtn = tv("➤", 18, p.acc, true);
            sendBtn.setGravity(Gravity.CENTER);
            sendBtn.setContentDescription(t("ai142_send"));
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)); sl.leftMargin = dp(a, 2);
            row.addView(sendBtn, sl);
            root.addView(row);

            mic.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (listening) stopListen(); else listen(); } });
            sendBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { send(in.getText().toString()); } });
            in.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                public boolean onEditorAction(TextView v, int id, KeyEvent e) {
                    if (id == EditorInfo.IME_ACTION_SEND || (e != null && e.getKeyCode() == KeyEvent.KEYCODE_ENTER && e.getAction() == KeyEvent.ACTION_DOWN)) { send(in.getText().toString()); return true; }
                    return false;
                }
            });

            d.setContentView(root);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                int hgt = Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.66f);
                w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, hgt);
                w.setGravity(Gravity.BOTTOM);
                w.setDimAmount(0.25f);
                w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
            }
            if (ov && w != null) Nv147Di.styleWindow(this, root, w);   // 1.10 vc47: tap outside / Back close (its kb listener/mode replaced next line)
            if (w != null) Nv160Ai.kbFix(root, w, sc, in);   // r10-ai: delegates to Nv161Ai (ADJUST_NOTHING + inset pad; r9 pan+measured pad broke typing on both surfaces)
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { public void onDismiss(android.content.DialogInterface di) { onClose(); } });
        }

        /** 1.10 vc47: the 1.05 island flow sends NovarioN back after an answer; the overlay panel has nothing to send back. */
        void back() { if (a instanceof Activity) { try { ((Activity) a).moveTaskToBack(true); } catch (Throwable ignored) {} } }

        /** 1.10 vc47: put the cursor in the text field and show the keyboard (overlay panel when voice is unavailable). */
        void focusInput() {
            try {
                in.requestFocus();
                in.postDelayed(new Runnable() { public void run() {
                    try { in.requestFocus(); ((InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE)).showSoftInput(in, InputMethodManager.SHOW_IMPLICIT); } catch (Throwable ignored) {}
                }}, 280);
            } catch (Throwable ignored) {}
        }

        TextView tip(String s) { TextView tp = bubble(s, false); tp.setTextSize(12); tp.setTextColor(p.fg2); tp.setBackground(null); return tp; }

        TextView tv(String s, float sz, int col, boolean bold) {
            TextView v = new TextView(a);
            v.setText(s); v.setTextSize(sz); v.setTextColor(col);
            if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
            return v;
        }

        // r8-ai #12: chip that runs an action directly (quick chips) instead of sending query text
        void chipAction(final String label, final Runnable act) {
            TextView c = tv(label, 13, p.fg, true);
            c.setBackground(box(p.card, dp(a, 999)));
            c.setPadding(dp(a, 14), dp(a, 8), dp(a, 14), dp(a, 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.rightMargin = dp(a, 8);
            chips.addView(c, lp);
            c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { act.run(); } });
        }

        void chip(final String label, final String query) {
            TextView c = tv(label, 13, p.fg, true);
            c.setBackground(box(p.card, dp(a, 999)));
            c.setPadding(dp(a, 14), dp(a, 8), dp(a, 14), dp(a, 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.rightMargin = dp(a, 8);
            chips.addView(c, lp);
            c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { send(query); } });
        }

        TextView bubble(CharSequence s, boolean me) {
            TextView b = tv("", 15, me ? p.onAcc : p.fg, false);
            b.setText(s);
            b.setLineSpacing(0, 1.12f);
            b.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 10));
            float r = dp(a, 18);
            GradientDrawable g = new Nv225Gd();
            g.setColor(me ? p.acc : p.card);
            g.setCornerRadii(me ? new float[]{r, r, r / 4, r / 4, r, r, r, r} : new float[]{r / 4, r / 4, r, r, r, r, r, r});
            b.setBackground(g);
            b.setTextIsSelectable(!me && seek == null);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.gravity = me ? Gravity.END : Gravity.START;
            lp.topMargin = dp(a, 6);
            if (me) lp.leftMargin = dp(a, 48); else lp.rightMargin = dp(a, 32);
            list.addView(b, lp);
            sc.post(new Runnable() { public void run() { sc.fullScroll(View.FOCUS_DOWN); } });
            return b;
        }

        void ai(String text) {
            String s = Nv142AiCore.plain(text);
            if (seek == null) { bubble(s, false); return; }
            SpannableString sp = new SpannableString(s);
            for (final long[] m : Nv142AiCore.stamps(s)) {
                sp.setSpan(new ClickableSpan() {
                    public void onClick(View w) { try { seek.to(m[2]); } catch (Throwable t) { Log.w(TAG, "seek", t); } }
                    public void updateDrawState(TextPaint ds) { ds.setColor(p.dark ? 0xFF7FB8FF : 0xFF065FD4); ds.setUnderlineText(false); ds.setFakeBoldText(true); }
                }, (int) m[0], (int) m[1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            TextView b = bubble(sp, false);
            b.setMovementMethod(LinkMovementMethod.getInstance());
            b.setHighlightColor(Color.TRANSPARENT);
        }

        /** Themed notice (daily limit): accent-bordered card in the sheet's colours, not an error-red bubble. */
        void note(String s) {
            if (s == null) return;
            TextView b = bubble(s, false);
            GradientDrawable g = box(p.card, dp(a, 18));
            g.setStroke(Math.max(1, dp(a, 1.2f)), p.acc);
            b.setBackground(g);
            b.setTextColor(p.fg);
        }

        void err(String s) { if (s == null) return; TextView b = bubble(s, false); b.setTextColor(p.dark ? 0xFFFF9A9A : 0xFFC62828); }

        void setStatus(String s) {
            status.setText(s == null ? "" : s);
            status.setVisibility(s == null ? View.GONE : View.VISIBLE);
        }

        void setBusy(boolean b) {
            busy = b;
            sendBtn.setAlpha(b ? 0.4f : 1f);
            setStatus(b ? t("ai142_think") : null);
        }

        void hideKb() { try { ((InputMethodManager) a.getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(in.getWindowToken(), 0); } catch (Throwable ignored) {} }

        // ---------------------------------------------------------------- send
        void send(String q) {
            if (q == null) return;
            q = q.trim();
            if (q.length() == 0 || busy) return;
            in.setText("");
            turnNo++;
            hideKb();
            chips.setVisibility(View.GONE);
            bubble(q, true);
            setBusy(true);
            // r8-ai #10: a collection command on the watch-page sheet plays that YouTube collection
            if (video != null && Nv159AiPure.decide(q, true, null) == null) {
                Nv142Ai.video(a, video, q, new Nv142Ai.Cb() { public void on(Nv142Ai.Reply r) {
                    setBusy(false);
                    refreshQuota();
                    if (r.err != null) { if (r.limit) note(r.err); else err(r.err); }
                    else { ai(r.text); if (video.textMode && video.history.size() <= 2) { TextView n = bubble(t("ai142_v_text"), false); n.setTextSize(12); n.setTextColor(p.fg2); n.setBackground(null); } }
                }});
                return;
            }
            Nv142Ai.music(a, history, q, ytLayer, new Nv142Ai.Cb() { public void on(Nv142Ai.Reply r) {   // r8-ai #10
                setBusy(false);
                refreshQuota();
                if (r.text != null) ai(r.text);
                else if (!r.did.isEmpty()) ai(Nv142AiCore.join(r.did));
                if (r.err != null) { if (r.limit) note(r.err); else err(r.err); }
                afterTurn(r);
            }});
        }

        void afterTurn(Nv142Ai.Reply r) {
            if (r.changedPlayback) { Nv142AiVoice.musicWasPlaying = false; pausedForMic = false; }
            else resumeIfPaused();
            if (island && ov) {   // 1.10 vc47: overlay panel closes only after an executed command; answers stay readable
                boolean did = r.changedPlayback || !r.did.isEmpty();
                int len = r.text == null ? 0 : r.text.length();
                if (Nv147DiPure.autoCloseAfterTurn(r.err != null, did, len)) {
                    final int turn = turnNo;
                    Nv142Ai.MAIN.postDelayed(new Runnable() { public void run() {
                        try { if (d.isShowing() && Nv147DiPure.autoCloseNow(turn, turnNo, in.getText().length(), listening, busy)) d.dismiss(); } catch (Throwable ignored) {}
                    }}, Nv147DiPure.AUTO_CLOSE_MS);
                }
            } else if (island) {
                final boolean ok = r.err == null;
                Nv142Ai.MAIN.postDelayed(new Runnable() { public void run() {
                    try { if (d.isShowing()) d.dismiss(); } catch (Throwable ignored) {}
                    back();
                }}, ok ? 2200 : 4500);
            }
        }

        void resumeIfPaused() {
            if (pausedForMic) {
                pausedForMic = false;
                try { ExoPlayerImpl pl = Nv119Menu.player(); if (pl != null && !pl.getPlayWhenReady()) pl.play(); } catch (Throwable ignored) {}
            }
            Nv142AiVoice.resumeMusic();
        }

        // ---------------------------------------------------------------- voice
        void listen() {
            if (busy) return;
            // music pauses while the mic listens (watch page: the video keeps its own state)
            if (video == null) {
                try { ExoPlayerImpl pl = Nv119Menu.player(); if (pl != null && pl.getPlayWhenReady()) { pl.pause(); pausedForMic = true; } } catch (Throwable ignored) {}
            }
            listening = true;
            micBtn.setAlpha(0.6f);
            setStatus(t("ai142_listen"));
            Nv142AiVoice.L vl = new Nv142AiVoice.L() {
                public void ready() { setStatus(t("ai142_listen")); }
                public void partial(String s) { setStatus("🎙 " + s); }
                public void result(String s) { listening = false; micBtn.setAlpha(1f); setStatus(null); send(s); }
                public void error(String msg) {
                    listening = false; micBtn.setAlpha(1f); micBtn.setScaleX(1f); micBtn.setScaleY(1f); setStatus(null);
                    if (ov) {   // 1.10 vc47: overlay panel stays open, the user types instead (never kicked to NovarioN)
                        note(msg);
                        if (pausedForMic) {   // only undo the mic's own pause; the island pause lasts until the panel closes
                            pausedForMic = false;
                            try { ExoPlayerImpl pl = Nv119Menu.player(); if (pl != null && !pl.getPlayWhenReady()) pl.play(); } catch (Throwable ignored) {}
                        }
                        focusInput();
                        return;
                    }
                    err(msg);
                    resumeIfPaused();
                    if (island) Nv142Ai.MAIN.postDelayed(new Runnable() { public void run() {
                        try { if (d.isShowing() && !busy && !listening) { d.dismiss(); back(); } } catch (Throwable ignored) {}
                    }}, msg == null ? 600 : 4000);
                }
                public void level(float db) { micBtn.setScaleX(1f + Math.max(0f, Math.min(10f, db)) / 40f); micBtn.setScaleY(micBtn.getScaleX()); }
            };
            if (ov) Nv142AiVoice.listenOv(a, vl);   // 1.10 vc47: SpeechRecognizer from the app context, no Activity / system dialog
            else Nv142AiVoice.listen((Activity) a, vl, new Nv142AiVoice.Explain() { public void show(Runnable allow, Runnable deny) { explain(allow, deny); } });
        }

        void stopListen() {
            listening = false;
            Nv142AiVoice.stop();
            micBtn.setAlpha(1f); micBtn.setScaleX(1f); micBtn.setScaleY(1f);
            setStatus(null);
            resumeIfPaused();
        }

        /** Themed in-sheet card that explains the mic before Android's permission dialog. */
        void explain(final Runnable allow, final Runnable deny) {
            if (explainCard != null) list.removeView(explainCard);
            final LinearLayout c = new LinearLayout(a);
            explainCard = c;
            c.setOrientation(LinearLayout.VERTICAL);
            c.setBackground(box(p.card, dp(a, 18)));
            c.setPadding(dp(a, 16), dp(a, 14), dp(a, 16), dp(a, 12));
            c.addView(tv(t("ai142_mic_t"), 15.5f, p.fg, true));
            TextView m = tv(t("ai142_mic_m"), 13.5f, p.fg2, false);
            m.setPadding(0, dp(a, 6), 0, dp(a, 10));
            c.addView(m);
            LinearLayout br = new LinearLayout(a);
            br.setGravity(Gravity.END);
            TextView no = tv(t("ai142_mic_no"), 14, p.fg2, true);
            no.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 10));
            TextView ok = tv(t("ai142_mic_ok"), 14, p.onAcc, true);
            ok.setBackground(box(p.acc, dp(a, 999)));
            ok.setPadding(dp(a, 18), dp(a, 10), dp(a, 18), dp(a, 10));
            br.addView(no); br.addView(ok);
            c.addView(br);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(a, 8);
            list.addView(c, lp);
            sc.post(new Runnable() { public void run() { sc.fullScroll(View.FOCUS_DOWN); } });
            no.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { list.removeView(c); explainCard = null; deny.run(); } });
            ok.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { list.removeView(c); explainCard = null; allow.run(); } });
        }

        void onClose() {
            try { Nv142AiVoice.stop(); } catch (Throwable ignored) {}
            if (listening || pausedForMic) resumeIfPaused();
            if (island) Nv142AiVoice.resumeMusic();
            if (OPEN == this) OPEN = null;
            Nv146DiAct.sheetClosed(a);   // 1.09 vc46: island panel activity finishes back to the previous app
            if (ov) { try { Nv147Di.onClosed(this); } catch (Throwable ignored) {} }   // 1.10 vc47
        }

        void show() { try { d.show(); OPEN = this; } catch (Throwable t) { Log.w(TAG, "show", t); } }
    }

    static volatile Sheet OPEN;

    // ================================================================== entry points
    /** (B/D) NovarioN AI chat sheet. voice = start listening at once; island = opened from the Dynamic Island. */
    public static void openMusic(Activity a, boolean voice, boolean island) {
        if (a == null) return;
        if (Nv137Guest.block(a, t("ai142_name"))) { if (island) Nv142AiVoice.resumeMusic(); return; }
        try { Sheet o = OPEN; if (o != null && o.d.isShowing()) o.d.dismiss(); } catch (Throwable ignored) {}
        boolean yt = false;
        try { yt = Nv140YtMode.isOpen(); } catch (Throwable ignored) {}
        Sheet s = new Sheet(a, yt ? palYt(sysDark(a)) : palMusic(a), t("ai142_name"), null);
        s.ytLayer = yt;   // r8-ai #10
        s.island = island;
        s.bubble(t("ai142_hello"), false);
        if (island) { TextView tip = s.bubble(t("ai142_island_tip"), false); tip.setTextSize(12); tip.setTextColor(s.p.fg2); tip.setBackground(null); }
        Nv160Ai.addChips(s);   // r9-ai B/C: music Putar My Mix · Favorit · Top 70 · ≈ Gaya Suara · Mode Ambient; YouTube layer chips differ
        if (island) s.pausedForMic = false;   // the island already paused (Nv142AiVoice.musicWasPlaying)
        s.show();
        if (voice) { final Sheet fs = s; s.d.getWindow().getDecorView().postDelayed(new Runnable() { public void run() { if (fs.d.isShowing()) fs.listen(); } }, 250); }
    }

    /**
     * 1.10 vc47 (di): ✦ on the Dynamic Island card -> the same AI sheet as a window floating over the app the user is in
     * (TYPE_APPLICATION_OVERLAY from the application context, like the island itself; no Activity, NovarioN stays hidden).
     * Google users only (guests get Nv147Di.openGuest). Returns the visible sheet, or null when it could not be shown.
     */
    static Sheet openOverlay(Context app) {
        if (app == null) return null;
        try { if (Nv137Guest.isGuest()) return null; } catch (Throwable ignored) {}
        try { Sheet o = OPEN; if (o != null && o.d.isShowing()) o.d.dismiss(); } catch (Throwable ignored) {}
        boolean yt = false;
        try { yt = Nv140YtMode.isOpen(); } catch (Throwable ignored) {}
        Pal pal = yt ? palYt(sysDark(app)) : palMusic(app);
        Sheet s = new Sheet(Nv147Di.themed(app, pal.dark), pal, t("ai142_name"), null, true);
        s.ytLayer = yt;   // r8-ai #10
        s.island = true;
        s.bubble(t("ai142_hello"), false);
        s.tip(t("ai142_island_tip"));
        Nv160Ai.addChips(s);   // r9-ai B/C: music Putar My Mix · Favorit · Top 70 · ≈ Gaya Suara · Mode Ambient; YouTube layer chips differ
        s.pausedForMic = false;   // the island already paused (Nv142AiVoice.musicWasPlaying)
        s.show();
        if (!s.d.isShowing()) { if (OPEN == s) OPEN = null; return null; }
        boolean perm = Nv142AiVoice.has(app), blocked = Nv147Di.micBlocked();
        if (Nv147DiPure.autoListen(perm, blocked)) {
            final Sheet fs = s;
            s.d.getWindow().getDecorView().postDelayed(new Runnable() { public void run() { if (fs.d.isShowing() && !fs.busy) fs.listen(); } }, 300);
        } else {
            s.tip(t(perm ? "di147_type_hint" : "di147_mic_perm"));
            s.focusInput();
        }
        return s;
    }

    /** (A) ✦ Tanya AI on the YouTube watch page. */
    public static void openVideo(Activity a, String videoId, String title, String channel, String desc,
                                 List<Nv140WtCc.Track> tracks, String ua, boolean dark, Seek seek) {
        if (a == null || videoId == null) return;
        if (Nv137Guest.block(a, t("ai142_name"))) return;
        try { Sheet o = OPEN; if (o != null && o.d.isShowing()) o.d.dismiss(); } catch (Throwable ignored) {}
        Sheet s = new Sheet(a, palYt(dark), "✦ " + t("ai142_ask"), title);
        Nv142Ai.VideoChat v = new Nv142Ai.VideoChat(videoId);
        v.title = title; v.channel = channel; v.desc = desc; v.tracks = tracks; v.ua = ua;
        s.video = v; s.seek = seek; s.ytLayer = true;   // r8-ai #10
        s.bubble(t("ai142_v_hello"), false);
        s.chip(t("ai142_v1"), t("ai142_v1q"));
        s.chip(t("ai142_v2"), t("ai142_v2q"));
        s.chip(t("ai142_v3"), t("ai142_v3q"));
        s.show();
    }
}
