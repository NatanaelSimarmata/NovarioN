package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/**
 * NovarioN 1.12 vc49 worker "acct".
 *  task 4: msg(err) — clear explanation for Google-login errors (6 languages) instead of "Belum tersedia (EMAIL_EXISTS)".
 *  task 6: one-time migration Negara konten -> US (pref nv149_us_done), afterwards the user may change it.
 *  task 8: the ∞ (creator) account's join date is always REC_JOINED (08 Nov 2008) locally, and its profile is fixed to it
 *          with the rules-1.24 creator PATCH (only joined + jl) when the server holds anything else.
 * tick() is called from Nv143Ac.audit() (Nv116.gate, throttled to 15 s).
 */
public final class Nv149Acct {
    private Nv149Acct() {}

    static final String TAG = "Nv149Acct";
    static final String K_US = "nv149_us_done";

    static {
        try {
            Nv105T.p("acct149_e_net",
                    "No internet connection, or the server didn't answer. Check your connection and try again.",
                    "Tidak ada koneksi internet atau server tidak menjawab. Periksa koneksimu lalu coba lagi.",
                    "Pas de connexion Internet ou le serveur n'a pas répondu. Vérifiez votre connexion et réessayez.",
                    "Nincs internetkapcsolat, vagy a szerver nem válaszolt. Ellenőrizd a kapcsolatot, és próbáld újra.",
                    "インターネットに接続されていないか、サーバーが応答しませんでした。接続を確認して、もう一度お試しください。",
                    "冇網絡連線，或者伺服器冇回應。請檢查連線再試。");
            Nv105T.p("acct149_e_email",
                    "This Google email is already used by another NovarioN sign-in (email & password), so it can't be linked here yet. Choose another Google account, or try again later.",
                    "Email Google ini sudah dipakai akun NovarioN lain yang masuk dengan email & kata sandi, jadi belum bisa ditautkan di sini. Pilih akun Google lain, atau coba lagi nanti.",
                    "Cette adresse Google est déjà utilisée par une autre connexion NovarioN (e-mail et mot de passe) : elle ne peut pas encore être associée ici. Choisissez un autre compte Google ou réessayez plus tard.",
                    "Ezt a Google e-mail-címet már egy másik NovarioN-belépés (e-mail és jelszó) használja, ezért itt még nem kapcsolható. Válassz másik Google-fiókot, vagy próbáld később.",
                    "この Google メールは別の NovarioN ログイン（メールとパスワード）で使用されているため、ここではまだ連携できません。別の Google アカウントを選ぶか、後でもう一度お試しください。",
                    "呢個 Google 電郵已經用喺另一個 NovarioN 登入（電郵同密碼），暫時未能喺度連結。請揀另一個 Google 帳戶，或者遲啲再試。");
            Nv105T.p("acct149_e_fed",
                    "This Google account is already linked to another NovarioN account and couldn't be opened. Try again; if it keeps happening, sign in with that Google account on the sign-in screen.",
                    "Akun Google ini sudah tertaut ke akun NovarioN lain dan belum bisa dibuka. Coba lagi; kalau terus terjadi, masuk dengan akun Google itu dari layar masuk.",
                    "Ce compte Google est déjà associé à un autre compte NovarioN et n'a pas pu être ouvert. Réessayez ; si cela continue, connectez-vous avec ce compte Google depuis l'écran de connexion.",
                    "Ez a Google-fiók már egy másik NovarioN-fiókhoz van kapcsolva, és nem sikerült megnyitni. Próbáld újra; ha továbbra is így van, lépj be ezzel a Google-fiókkal a belépési képernyőn.",
                    "この Google アカウントは別の NovarioN アカウントに連携済みで、開けませんでした。もう一度お試しください。続く場合はログイン画面からその Google アカウントでログインしてください。",
                    "呢個 Google 帳戶已經連結咗另一個 NovarioN 帳戶，開唔到。請再試；如果一直咁，請喺登入畫面用嗰個 Google 帳戶登入。");
            Nv105T.p("acct149_e_idp",
                    "The Google sign-in expired or was interrupted. Tap the Google button again and pick your account.",
                    "Masuk Google kedaluwarsa atau terputus. Ketuk tombol Google lagi lalu pilih akunmu.",
                    "La connexion Google a expiré ou a été interrompue. Touchez à nouveau le bouton Google et choisissez votre compte.",
                    "A Google-belépés lejárt vagy megszakadt. Koppints újra a Google gombra, és válaszd ki a fiókodat.",
                    "Google ログインの期限が切れたか、中断されました。もう一度 Google ボタンをタップしてアカウントを選んでください。",
                    "Google 登入過期或者中斷咗。請再撳 Google 掣，揀返你嘅帳戶。");
            Nv105T.p("acct149_e_disabled",
                    "This account has been disabled by the NovarioN developer. Contact the developer if you think this is a mistake.",
                    "Akun ini dinonaktifkan oleh pengembang NovarioN. Hubungi pengembang kalau menurutmu ini keliru.",
                    "Ce compte a été désactivé par le développeur de NovarioN. Contactez-le si vous pensez qu'il s'agit d'une erreur.",
                    "Ezt a fiókot a NovarioN fejlesztője letiltotta. Ha szerinted ez tévedés, vedd fel vele a kapcsolatot.",
                    "このアカウントは NovarioN の開発者によって無効にされています。間違いだと思う場合は開発者に連絡してください。",
                    "呢個帳戶已經俾 NovarioN 開發者停用。如果你覺得搞錯咗，請聯絡開發者。");
            Nv105T.p("acct149_e_many",
                    "Too many attempts. Wait a few minutes, then try again.",
                    "Terlalu banyak percobaan. Tunggu beberapa menit, lalu coba lagi.",
                    "Trop de tentatives. Patientez quelques minutes, puis réessayez.",
                    "Túl sok próbálkozás. Várj néhány percet, majd próbáld újra.",
                    "試行回数が多すぎます。数分待ってから、もう一度お試しください。",
                    "嘗試次數太多。請等幾分鐘再試。");
            Nv105T.p("acct149_e_session",
                    "Your sign-in session has expired. Sign in with Google again.",
                    "Sesi masukmu sudah berakhir. Masuk dengan Google lagi.",
                    "Votre session a expiré. Reconnectez-vous avec Google.",
                    "A belépési munkamenet lejárt. Lépj be újra Google-lel.",
                    "ログインセッションの期限が切れました。もう一度 Google でログインしてください。",
                    "登入時段已過期。請再用 Google 登入。");
            Nv105T.p("acct149_e_setup",
                    "Google sign-in is temporarily unavailable on the server. Try again later.",
                    "Masuk dengan Google sedang tidak tersedia di server. Coba lagi nanti.",
                    "La connexion Google est momentanément indisponible sur le serveur. Réessayez plus tard.",
                    "A Google-belépés a szerveren átmenetileg nem érhető el. Próbáld később.",
                    "Google ログインは現在サーバー側で一時的に利用できません。後でもう一度お試しください。",
                    "伺服器暫時用唔到 Google 登入。請遲啲再試。");
            Nv105T.p("acct149_e_other",
                    "Google sign-in didn't work. Try again in a moment.",
                    "Masuk dengan Google gagal. Coba lagi sebentar lagi.",
                    "La connexion Google n'a pas fonctionné. Réessayez dans un instant.",
                    "A Google-belépés nem sikerült. Próbáld újra egy kicsit később.",
                    "Google ログインに失敗しました。少ししてからもう一度お試しください。",
                    "Google 登入唔成功。請稍後再試。");
            Nv105T.p("acct149_e_browser",
                    "The browser for Google sign-in couldn't be opened. Make sure a browser (e.g. Chrome) is installed and enabled.",
                    "Browser untuk masuk Google tidak bisa dibuka. Pastikan ada browser (mis. Chrome) yang terpasang dan aktif.",
                    "Impossible d'ouvrir le navigateur pour la connexion Google. Vérifiez qu'un navigateur (par ex. Chrome) est installé et activé.",
                    "Nem sikerült megnyitni a böngészőt a Google-belépéshez. Ellenőrizd, hogy van-e telepített és engedélyezett böngésző (pl. Chrome).",
                    "Google ログイン用のブラウザを開けませんでした。ブラウザ（Chrome など）がインストールされ、有効になっているか確認してください。",
                    "開唔到 Google 登入用嘅瀏覽器。請確認已安裝並啟用瀏覽器（例如 Chrome）。");
            Nv105T.p("acct149_code", "Code: %1$s", "Kode: %1$s", "Code : %1$s", "Kód: %1$s", "コード：%1$s", "代碼：%1$s");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }

    // ================================================================== task 4
    /** Explanation + what to do, then the short code in brackets (never the code alone). */
    static String msg(String err) {
        String key = Nv149AcctPure.errKey(err);
        String m = t("acct149_e_" + key);
        String c = Nv149AcctPure.E_NET.equals(key) ? null : Nv149AcctPure.errCode(err);
        if (c != null) { try { m = m + "\n(" + Nv105T.f("acct149_code", c) + ")"; } catch (Throwable x) { m = m + "\n(" + c + ")"; } }
        return m;
    }

    static String browserMsg() { return t("acct149_e_browser"); }

    // ================================================================== background
    static final ScheduledExecutorService EX = Executors.newSingleThreadScheduledExecutor(new ThreadFactory() {
        public Thread newThread(Runnable r) { Thread t = new Thread(r, "nv149-acct"); t.setDaemon(true); return t; } });

    static volatile boolean usRunning;
    static volatile long fixAt;          // next allowed join-fix attempt (0 = now)
    static volatile boolean fixOk;       // fixed / verified in this process

    static boolean creator() { try { return Nv143Ac.isCreatorToken(); } catch (Throwable t) { return false; } }

    /** From Nv143Ac.audit (main thread, every 15 s). Cheap; network work goes to EX. */
    static void tick() {
        try { migrateCountry(); } catch (Throwable t) { Log.w(TAG, "us", t); }
        try {
            if (creator()) {
                enforceLocalJoined();
                long now = System.currentTimeMillis();
                if (!fixOk && now >= fixAt) {
                    fixAt = now + 10 * 60000L;
                    EX.schedule(new Runnable() { public void run() { joinFix(); } }, 3, TimeUnit.SECONDS);
                }
            }
        } catch (Throwable t) { Log.w(TAG, "tick", t); }
    }

    // ---------------------------------------------------------------- task 6
    /** Everyone once: Bahasa & Konten › Negara konten = United States (US). Later changes by the user stay. */
    static void migrateCountry() {
        final SharedPreferences p = NvCtx.prefs();
        if (!Nv149AcctPure.needUsMigration(p.getBoolean(K_US, false)) || usRunning) return;
        usRunning = true;
        EX.execute(new Runnable() { public void run() {
            try {
                Context c = NvCtx.ctx();
                if (c == null) return;
                boolean ok = NvDs.put(c, "contentCountry", "US");
                if (ok) {
                    try { NvCtx.setGl("US"); } catch (Throwable ignored) {}
                    p.edit().putBoolean(K_US, true).putBoolean(Nv112.US_FLAG, true).apply();
                    Log.i(TAG, "content country -> US (one-time 1.12 migration)");
                }
            } catch (Throwable t) { Log.w(TAG, "us migrate", t); }
            finally { usRunning = false; }
        }});
    }

    // ---------------------------------------------------------------- task 8
    /** ∞ account: local join date always REC_JOINED (Nv112.joined reads nv116_joined). */
    static void enforceLocalJoined() {
        try {
            SharedPreferences p = NvCtx.prefs();
            if (p.getLong("nv116_joined", 0) != Nv143AcPure.REC_JOINED) p.edit().putLong("nv116_joined", Nv143AcPure.REC_JOINED).apply();
        } catch (Throwable ignored) {}
    }

    /** Value shown on the Akun page. */
    static long shownJoined(long v) { return Nv149AcctPure.infJoined(creator(), v); }

    /** Background: the ∞ profile on the server gets joined = REC_JOINED, jl = true (rules 1.24 creator + member PATCH,
     *  only these two fields). Nothing else is written; a refused PATCH is retried at most every 10 minutes. */
    static void joinFix() {
        try {
            if (!creator()) return;
            String tok = Nv112Friends.token();
            String me = Nv112Friends.me();
            if (me == null || tok == null) return;
            JSONObject r = NvFb.http("GET", NvFb.FS + "/profiles/" + me, null, null, tok);
            int c = r == null ? -1 : r.optInt("_code", 200);
            if (c < 300 && r != null && !r.has("fields")) c = 404;
            long j = c == 200 ? Nv112Friends.fl(r, "joined") : 0;
            boolean jl = c == 200 && Nv116.bool(r, "jl");
            if (c == 404) return;   // profile not published yet: next tick (publish writes the profile first)
            if (!Nv149AcctPure.needJoinFix(true, c, j, jl)) { if (c == 200) fixOk = true; return; }
            JSONObject f = new JSONObject().put("joined", Nv112Friends.iv(Nv143AcPure.REC_JOINED))
                    .put("jl", new JSONObject().put("booleanValue", true));
            JSONObject w = NvFb.http("PATCH", NvFb.FS + "/profiles/" + me + "?updateMask.fieldPaths=joined&updateMask.fieldPaths=jl",
                    new JSONObject().put("fields", f).toString(), "application/json", tok);
            int wc = w == null ? -1 : w.optInt("_code", 200);
            if (wc < 300) { fixOk = true; Log.i(TAG, "∞ join date fixed on the server"); }
            else Log.w(TAG, "∞ join date fix refused " + wc + " (rules 1.24 creator PATCH needed)");
        } catch (Throwable t) { Log.w(TAG, "joinFix " + t); }
    }

    /** After a publish of the creator profile (from Nv116.serverJoined): check again soon. */
    static void joinFixSoon() {
        try {
            if (fixOk) return;
            fixAt = System.currentTimeMillis() + 10 * 60000L;
            EX.schedule(new Runnable() { public void run() { joinFix(); } }, 8, TimeUnit.SECONDS);
        } catch (Throwable ignored) {}
    }
}
