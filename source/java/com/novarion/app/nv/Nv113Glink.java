package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.security.SecureRandom;
import org.json.JSONObject;

/**
 * NovarioN 1.13 item 12: "Tautkan ke Google" / "Masuk dengan Google" without Google Sign-In libraries.
 * The browser opens Nova's small Cloudflare worker page (Firebase JS Google sign-in), which returns the Google
 * id token through novarion://glink?t=…&s=…; the app then calls Firebase Auth REST accounts:signInWithIdp:
 *   link    = with the current anonymous idToken (same uid, now restorable)
 *   restore = without idToken (FEDERATED_USER_ID_ALREADY_LINKED / new phone) -> switch to the linked uid.
 * glinks/{uid} {userId} remembers which NovarioN user id the linked uid belongs to.
 * If the worker is not deployed / Google provider not enabled, a friendly "belum tersedia" message is shown.
 */
public final class Nv113Glink extends Activity {
    static final String GLINK = "https://novarion-glink.natanaelsimarmata77.workers.dev";
    static volatile String glink;   // 1.23 r2: base resolved by begin() (null = not resolved yet)
    static String glinkBase() { String b = glink; if (b != null) return b; try { return Nv153GateHost.base(Nv153HostPure.GLINK); } catch (Throwable t) { return GLINK; } }
    static final String TAG = NvCtx.TAG;

    static String t(String k) { return Nv105T.t(k); }

    static {
        Nv105T.p("gl113_link", "Link to Google", "Tautkan ke Google", "Associer à Google", "Összekapcsolás Google-lel", "Google と連携", "連結 Google");
        Nv105T.p("gl113_restore", "Sign in with Google", "Masuk dengan Google", "Se connecter avec Google", "Bejelentkezés Google-lel", "Google でログイン", "用 Google 登入");
        Nv105T.p("gl113_d", "Keep your account (name, followers, frame) after reinstalling or on a new phone", "Simpan akunmu (nama, pengikut, bingkai) saat instal ulang atau ganti HP", "Gardez votre compte (nom, abonnés, cadre) après réinstallation ou sur un nouveau téléphone", "Fiókod (név, követők, keret) megmarad újratelepítés vagy új telefon után", "再インストールや新しいスマホでもアカウント(名前・フォロワー・フレーム)を引き継げます", "重新安裝或換新手機後保留帳戶(名稱、追蹤者、相框)");
        Nv105T.p("gl113_na", "Not available yet. Try again later.", "Belum tersedia. Coba lagi nanti.", "Pas encore disponible. Réessayez plus tard.", "Még nem érhető el. Próbáld később.", "まだ利用できません。後でもう一度お試しください。", "暫未提供,請稍後再試。");
        Nv105T.p("gl113_ok", "Linked to Google", "Tertaut ke Google", "Associé à Google", "Google-fiókhoz kapcsolva", "Google と連携しました", "已連結 Google");
        Nv105T.p("gl113_switch", "This Google account belongs to another NovarioN account. Switch to it?", "Akun Google ini milik akun NovarioN lain. Pindah ke akun itu?", "Ce compte Google appartient à un autre compte NovarioN. Y basculer ?", "Ez a Google-fiók egy másik NovarioN-fiókhoz tartozik. Átváltasz rá?", "この Google アカウントは別の NovarioN アカウントに連携されています。切り替えますか?", "呢個 Google 帳戶屬於另一個 NovarioN 帳戶,要切換嗎?");
        Nv105T.p("gl113_switched", "Account restored", "Akun dipulihkan", "Compte restauré", "Fiók visszaállítva", "アカウントを復元しました", "已還原帳戶");
        Nv105T.p("gl113_none", "No NovarioN account is linked to this Google account yet", "Belum ada akun NovarioN yang tertaut ke akun Google ini", "Aucun compte NovarioN n'est encore associé à ce compte Google", "Ehhez a Google-fiókhoz még nincs NovarioN-fiók kapcsolva", "この Google アカウントに連携された NovarioN アカウントはまだありません", "呢個 Google 帳戶未連結任何 NovarioN 帳戶");
        Nv105T.p("gl113_linked", "Linked: %s", "Tertaut: %s", "Associé : %s", "Kapcsolva: %s", "連携済み: %s", "已連結:%s");
    }

    static SharedPreferences fb() { return NvFb.p(); }

    static String apiKey(Context c) {
        // 1.14 (5): the app has no "google_api_key" resource; patch114 adds "nv114_fbk" (the key NvFb already uses)
        for (String n : new String[]{"nv114_fbk", "google_api_key"}) {
            try { int id = c.getResources().getIdentifier(n, "string", c.getPackageName()); if (id != 0) { String k = c.getString(id); if (k != null && k.length() > 10) return k; } }
            catch (Throwable ignored) {}
        }
        return null;
    }

    /** 1.17 (hotfix): own threads for Google login, so other work (social, chat, supporter) can never hold it up. */
    static final java.util.concurrent.ExecutorService GL = java.util.concurrent.Executors.newCachedThreadPool(
            new java.util.concurrent.ThreadFactory() { public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "nv117-glink"); t.setDaemon(true); return t; } });
    static volatile long opening;


    /** Runs c on GL and waits at most ms; null on timeout / error (never blocks longer). */
    static <T> T timed(java.util.concurrent.Callable<T> c, long ms) {
        java.util.concurrent.Future<T> f = null;
        try { f = GL.submit(c); return f.get(ms, java.util.concurrent.TimeUnit.MILLISECONDS); }
        catch (Throwable t) { if (f != null) f.cancel(true); Log.w(TAG, "117 timed " + Nv114.exName(t)); return null; }
    }

    /** Web OAuth client id proyek novarion31 (identifier publik, sama yang
     *  dipakai worker untuk 302 ke Google — terverifikasi dari redirect hidup). */
    static final String WEB_CLIENT_ID = "724703166448-4j97vqc7iq8fanpdbsqa8tdg6ieufvc8.apps.googleusercontent.com";

    /** 283: URL auth Google dibangun langsung di aplikasi, persis yang worker
     *  hasilkan (state link.<s>.<nonce>, form_post ke /cb worker). */
    static String authUrl(String base, String st, String nonce) throws Exception {
        return "https://accounts.google.com/o/oauth2/v2/auth"
                + "?client_id=" + URLEncoder.encode(WEB_CLIENT_ID, "UTF-8")
                + "&response_type=id_token&scope=" + URLEncoder.encode("openid email profile", "UTF-8")
                + "&prompt=select_account&nonce=" + nonce
                + "&state=" + URLEncoder.encode("link." + st + "." + nonce, "UTF-8")
                + "&redirect_uri=" + URLEncoder.encode(base + "/cb", "UTF-8")
                + "&response_mode=form_post";
    }

    /** 283 — login Google putih lama (video Nova 2026-12-17 07:33, 1.19):
     *  ketuk "Tautkan" -> "Menghubungkan…" ~7 dtk -> dialog putih >15 dtk.
     *  Akar: begin lama menunggu resolve+health worker sampai 7 dtk (timed
     *  penuh di jaringan Nova), lalu WebView masih harus memuat
     *  <worker>/?m=link yang 302 ke Google — dua hop workers.dev yang di
     *  jaringan Nova lambat/putus (1.18: ERR_CONNECTION_ABORTED). Padahal
     *  worker hanya meng-302 ke URL auth Google yang bisa dibangun aplikasi
     *  sendiri; worker sungguhan hanya dibutuhkan di /cb (form_post kecil).
     *  Sekarang: dialog dibuka SEKETIKA langsung ke accounts.google.com,
     *  resolve host + warm-up Firebase jalan di latar belakang untuk
     *  pemakaian berikutnya, tidak pernah menghalangi login. */
    static void begin(final Activity a, final String mode) {
        Nv114.touch();
        long now = System.currentTimeMillis();
        if (now - opening < 6000) return; // double tap
        opening = now;
        try { Nv156Acc.userLogin(); } catch (Throwable ignored) {}   // r5-acc: user-started sign-in never waits for a stale refresh backoff
        GL.execute(new Runnable() { public void run() { try { NvFb.auth(); } catch (Throwable ignored) {} } });
        GL.execute(new Runnable() { public void run() {
            try { glink = Nv153GateHost.resolve(Nv153HostPure.GLINK); } catch (Throwable ignored) {}
        }});
        byte[] r = new byte[12]; new SecureRandom().nextBytes(r);
        String st = Base64.encodeToString(r, Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
        byte[] nb = new byte[16]; new SecureRandom().nextBytes(nb);
        StringBuilder nh = new StringBuilder();
        for (byte b : nb) nh.append(String.format("%02x", b & 0xff));
        NvCtx.prefs().edit().putString("nv113_gstate", st).putString("nv113_gmode", "link").apply();
        try {
            String auth = authUrl(glinkBase(), st, nh.toString());
            // 284: jalur utama Custom Tab Chrome asli — foto Nova 07:55
            // login WebView tertanam stuck "Memproses permintaan Anda…"
            // (pemeriksaan sesi Google tidak selesai di WebView UA samaran).
            // Di Chrome: sesi Google + JS sungguhan; balik intent://glink
            // dari worker diterjemahkan Chrome ke Nv113Glink (manifest).
            // Browser default HP yang JS-nya mati (258) tidak dipakai:
            // paket Chrome/browser Custom Tab dituju eksplisit.
            // 286: di 1.22 jalur ini tidak pernah terpicu — gerbang
            // resolveActivity selalu null oleh package visibility Android
            // 11+ (<queries> manifest tanpa browser), jadi selalu jatuh ke
            // WebView putih. openCustomTab kini mencoba startActivity
            // langsung per paket. Toast menandai jalur browser benar-benar
            // terbuka (bukan dialog in-app), supaya tes HP bisa membedakan.
            if (Nv258LoginWeb.openCustomTab(a, auth)) {
                opening = 0;
                try { Toast.makeText(a, t("login286_opened"), Toast.LENGTH_LONG).show(); }
                catch (Throwable ignored) {}
                return;
            }
            // Cadangan tanpa browser Custom Tab: WebView in-app (258/272/
            // 277/283 + detektor stuck 284); URL balik novarion://glink
            // dicegat di dalam aplikasi dan diteruskan ke process() yang sama.
            Nv258LoginWeb.show(a, t("gl113_link"), auth,
                    "novarion://glink", new Nv258LoginWeb.Cb() {
                public void onReturn(Uri u) {
                    try {
                        Intent i = new Intent(Intent.ACTION_VIEW, u);
                        i.setClass(a, Nv113Glink.class);
                        a.startActivity(i);
                    } catch (Throwable e) { Log.w(TAG, "258 glink return " + Nv114.exName(e)); }
                }
            });
        } catch (Throwable e) { Log.w(TAG, "258 login web " + Nv114.exName(e)); Toast.makeText(a, Nv149Acct.browserMsg(), Toast.LENGTH_LONG).show(); }
        opening = 0;
    }

    static volatile boolean busy;   // 1.06 vc43: a link is being handled (onNewIntent while busy is ignored)

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try { if (NvCtx.ctx() == null) NvCtx.init(getApplicationContext()); } catch (Throwable ignored) {}   // 193: never init(this), see Nv146DiAct
        if (!process(getIntent())) finish();
    }

    /** 1.06 vc43: singleTask activity already open (e.g. dialog showing) -> the new deep link arrives here. */
    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (busy) { try { Toast.makeText(this, t("gl116_wait"), Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {} return; }
        process(i);
    }

    /** novarion://glink?t=<google id token>&s=<state>[&n=<raw nonce>] -> true if accepted. */
    boolean process(Intent in) {
        Uri u = in == null ? null : in.getData();
        String tok = u == null ? null : u.getQueryParameter("t");
        String st = u == null ? null : u.getQueryParameter("s");
        String nonce = u == null ? null : u.getQueryParameter("n");   // 1.06 vc43: new worker (optional; old worker has none)
        String want = NvCtx.prefs().getString("nv113_gstate", null);
        if (tok == null || st == null || want == null || !want.equals(st)) return false;
        NvCtx.prefs().edit().remove("nv113_gstate").apply();
        final String gtok = tok, gn = nonce;
        busy = true;
        Toast.makeText(this, t("gl116_wait"), Toast.LENGTH_SHORT).show();
        GL.execute(new Runnable() { public void run() { try { handle(gtok, gn); } catch (Throwable t) { Log.w(TAG, "143 glink", t); } } });
        return true;
    }

    @Override protected void onDestroy() { busy = false; super.onDestroy(); }

    void ui(final Runnable r) { runOnUiThread(new Runnable() { public void run() { if (!isFinishing()) r.run(); } }); }

    void done(final String msg) { busy = false; ui(new Runnable() { public void run() { Toast.makeText(getApplicationContext(), msg, Toast.LENGTH_LONG).show(); finish(); } }); }

    /** Success: the app now has a Google-linked NovarioN account. */
    void ok(final String msg) {
        Nv116.afterLogin();
        Nv139Sync.kick();   // r16: restore/force-merge from the server right after login
        try { Nv189Ytm.onGoogleLogin(this); } catch (Throwable ignored) {}   // r33 task 15+16: YTM library import + one Google session
        done(msg);
    }

    static String errOf(JSONObject r) {
        if (r == null) return "net";
        JSONObject e = r.optJSONObject("error");
        return r.optString("errorMessage", e != null ? e.optString("message") : "");
    }

    static boolean serverDown(JSONObject r) { return r == null || r.optInt("_code", 0) >= 500; }

    JSONObject idp(String key, String postBody, String idToken) throws Exception {
        JSONObject body = new JSONObject().put("postBody", postBody).put("requestUri", "http://localhost")
                .put("returnSecureToken", true).put("returnIdpCredential", true);
        if (idToken != null) body.put("idToken", idToken);
        return post("https://identitytoolkit.googleapis.com/v1/accounts:signInWithIdp?key=" + key, body);
    }

    /** postBody for signInWithIdp; 1.06 vc43: + nonce when the new worker sent one (unchanged without it). */
    static String postBody(String gtok, String nonce) throws Exception {
        String pb = "id_token=" + URLEncoder.encode(gtok, "UTF-8") + "&providerId=google.com";
        if (nonce != null && nonce.length() > 0) pb += "&nonce=" + URLEncoder.encode(nonce, "UTF-8");
        return pb;
    }

    /** 1.16 (2, 8) / 1.06 vc43 (Nova 15:31): link the current account; if this Google account already has a NovarioN
     *  account: current empty -> switch to it (temporary anonymous account deleted); Google account without NovarioN
     *  account -> phone moves to it keeping its local data; both have data -> themed dialog Batal / Hapus akun tamu.
     *  A Google-linked Firebase account is NEVER deleted or moved (vc42 moveLink / accounts:delete removed). */
    void handle(String gtok, String nonce) {
        String key = apiKey(this);
        if (key == null) { done(Nv149Acct.msg("key")); return; }   // 1.12 vc49 task 4: explanation, never a bare code
        try {
            // 1.17: hard limit, a stuck Firebase login shows "Server sedang sibuk" instead of hanging
            final String uid = timed(new java.util.concurrent.Callable<String>() { public String call() throws Exception {
                return NvFb.auth(); } }, 20000);
            final String anon = uid == null ? null : NvFb.token();
            if (uid == null || anon == null) {
                // 1.23 r3 (item 6): the Google session was refused by the server -> sign the SAME account in again
                if (Nv154Acct.needReauth()) { relogin(key, gtok, nonce); return; }
                done(t("gl116_busy")); return;
            }
            final String me = NvDev.userId(uid);
            final String postBody = postBody(gtok, nonce);
            JSONObject r = idp(key, postBody, anon);
            boolean linkOk = r != null && r.has("idToken") && uid.equals(r.optString("localId"));
            if (linkOk) { linked(r, uid, me); return; }
            String err = errOf(r);
            if (serverDown(r)) { done(t("gl116_busy")); return; }
            if (!err.contains("FEDERATED_USER_ID_ALREADY_LINKED") && !err.contains("CREDENTIAL_TOO_OLD")) {
                Log.w(TAG, "116 glink link failed: " + err);
                done(Nv149Acct.msg(err));   // 1.12 vc49 task 4 (EMAIL_EXISTS, INVALID_IDP_RESPONSE, USER_DISABLED, ...)
                return;
            }
            // the Google account already belongs to a NovarioN (Firebase) account g
            final JSONObject gr = idp(key, postBody, null);
            if (gr == null || !gr.has("idToken")) {
                if (serverDown(gr)) { done(t("gl116_busy")); return; }
                String e2 = errOf(gr);
                Log.w(TAG, "149 glink restore failed: " + e2);
                done(Nv149Acct.msg(e2.length() > 0 ? e2 : "FEDERATED_USER_ID_ALREADY_LINKED"));
                return;
            }
            final String g = gr.optString("localId");
            if (g.equals(uid)) { linked(gr, uid, me); return; }
            final String gTok = gr.optString("idToken");
            // 1.12 vc49 (task 8): vc43 fell back to g on ANY glinks read problem (and when glinks/{g} had been deleted
            // together with the old profile) -> Nova's phone moved to 5naKu. Now: read error = busy, nothing changes;
            // the creator's Google account without glinks goes to the profile ids/∞ points to (if it still exists).
            final String otherId = pickOther(g, gTok);
            if (otherId == null) { done(t("gl116_busy")); return; }
            // 1.23 r3 (item 6): this Google account restores the NovarioN account this phone already is (e.g. r2 had replaced
            // the Google session by an anonymous uid) -> take its session back: no "Dua akun" dialog, no reset, nothing deleted
            if (Nv154AcctPure.sameAccount(otherId, me, g, null)) { rejoin(gr, otherId); return; }
            // "has data": a username on this phone, a public profile or a users/ doc with a name
            // 1.22 vc30: "Pengguna <ID>" only counts as data once this phone has used the account for a day
            String ln = Nv122Id.realName();
            String pn = ln != null ? ln : Nv116.profileName(me, anon);
            if (ln == null && Nv122Id.isPlaceholder(pn) && System.currentTimeMillis() - Nv122Id.firstSeen() < 86400000L) pn = null;
            final boolean curHas = pn != null;
            final Nv143Ac.Info info = Nv143Ac.readProfile(otherId, gTok);
            int dec = Nv143AcPure.decide(false, g, uid, curHas, info.code, info.has());
            Log.i(TAG, "143 glink cur=" + curHas + " other=" + info.code + "/" + info.has() + " -> " + dec);
            final Nv143AcPure.Claims cc = Nv143Ac.claims(anon);
            final boolean curGoogle = cc != null && uid.equals(cc.sub) && (cc.google || (cc.email != null && cc.email.length() > 0));
            if (dec == Nv143AcPure.D_BUSY) { done(t("gl116_busy")); return; }
            if (dec == Nv143AcPure.D_SWITCH) {
                // fresh / empty current account: restore the Google account, delete the temporary (anonymous) one
                // r16: snapshot first + force a fresh server merge for the restored account (stale m_ must
                // not skip the restore when the local library was wiped/reinstalled)
                Nv167Data.snapshot(getApplicationContext(), "switch");
                Nv143Ac.forgetSync(otherId);
                switchTo(gr, otherId);
                Nv143Ac.deleteAccount(key, uid, me, anon, g);
                ok(t("gl113_switched"));
                return;
            }
            if (dec == Nv143AcPure.D_ADOPT) {
                // Google identity without a NovarioN account: this phone moves to it, its local data/name stay
                Nv167Data.snapshot(getApplicationContext(), "switch");   // r16: snapshot before any account switch
                adopt(gr, otherId);
                Nv143Ac.deleteAccount(key, uid, me, anon, g);
                ok(t("gl114_linked"));
                return;
            }
            ui(new Runnable() { public void run() {
                Nv143AcDlg.show(Nv113Glink.this, info, curGoogle, new Nv143AcDlg.Cb() {
                    public void go() { GL.execute(new Runnable() { public void run() {
                        try {
                            String k = apiKey(Nv113Glink.this);
                            if (!curGoogle) {
                                // r16 DATA SAFETY: read + verify the Google account's server library FIRST,
                                // with its own token, while the guest session/data are still untouched.
                                // Offline / 403 / 5xx -> abort the whole switch: no reset, no switch,
                                // guest data stays exactly as it was.
                                Nv139Sync.Fetch fetch = Nv139Sync.fetchVerified(otherId, gTok);
                                if (!fetch.ok) {
                                    Log.w(TAG, "167 switch aborted, server fetch code=" + fetch.code + " (guest data untouched)");
                                    done(Nv167Data.t("data167_abort"));
                                    return;
                                }
                                synchronized (Nv139Sync.LOCK) {      // guest data goes: nothing of it may be merged/uploaded
                                    Nv143Ac.resetLocal(Long.MIN_VALUE);   // snapshots song.db first (r16), then plays/likes/playlists/bookmarks/Runtutan of the guest
                                    try { Nv112.avatarFile(getApplicationContext()).delete(); } catch (Throwable ignored) {}
                                    Nv143Ac.forgetSync(otherId);          // pend_: empty server answer can never mark this merged
                                    switchTo(gr, otherId);                // tokens, user_id, glinks, name/photo/ID/join date from its profile
                                    Nv139Sync.applyFetched(otherId, fetch, true);   // restore the verified server library now
                                }
                                Nv143Ac.deleteAccount(k, uid, me, anon, g);
                            } else {
                                Nv167Data.snapshot(getApplicationContext(), "switch");   // r16
                                Nv143Ac.forgetSync(otherId);          // re-merge the restored account from the server
                                switchTo(gr, otherId);
                            }
                            ok(t("ac143_done"));
                        } catch (Throwable e) { Log.w(TAG, "143 delete guest", e); done(t("gl116_busy")); }
                    } }); }
                    public void cancel() { busy = false; finish(); }
                });
            }});
        } catch (Throwable t) { Log.w(TAG, "116 glink", t); done(t("gl116_busy")); }
    }

    static int codeOf(JSONObject r) {
        if (r == null) return -1;
        int c = r.optInt("_code", 200);
        if (c < 300 && !r.has("fields")) return 404;
        return c;
    }

    /** 1.12 vc49 (task 8): NovarioN id the Google account g restores, or null = server busy (change nothing). */
    static String pickOther(String g, String gTok) {
        try {
            JSONObject d = NvFb.http("GET", NvFb.FS + "/glinks/" + g, null, null, gTok);
            int gc = codeOf(d);
            String u = gc == 200 ? Nv112Friends.fs(d, "userId") : null;
            boolean creator = Nv143AcPure.creatorToken(g, Nv143Ac.claims(gTok));
            int ic = 0, pc = 0; String iu = null;
            if (creator && (gc == 404 || (gc == 200 && (u == null || u.length() == 0)))) {
                JSONObject i = NvFb.http("GET", NvFb.FS + "/ids/" + URLEncoder.encode(Nv149AcctPure.INF, "UTF-8"), null, null, gTok);
                ic = codeOf(i);
                iu = ic == 200 ? Nv112Friends.fs(i, "uid") : null;
                if (iu != null && iu.length() > 0) pc = codeOf(NvFb.http("GET", NvFb.FS + "/profiles/" + iu, null, null, gTok));
                // the ∞ profile is only usable if g may write it (its own id or a member): otherwise stay on g
                if (pc == 200 && !iu.equals(g) && codeOf(NvFb.http("GET", NvFb.FS + "/users/" + iu + "/members/" + g, null, null, gTok)) != 200) pc = 404;
            }
            String o = Nv149AcctPure.pickOther(gc, u, g, creator, ic, iu, pc);
            Log.i(TAG, "149 glink other: glinks=" + gc + " creator=" + creator + " ids=" + ic + "/" + pc + " -> " + (o == null ? "busy" : o.equals(g) ? "g" : "id"));
            return o;
        } catch (Throwable t) { Log.w(TAG, "149 pickOther " + t); return null; }
    }

    /** Current uid is now linked to Google. */
    void linked(JSONObject r, String uid, String me) {
        save(r);
        Nv143Ac.onGoogle(uid, r.optString("email", "Google"));   // 1.06 vc43: + uid that owns Google
        fb().edit().putString("user_id", me).putBoolean("restore_done", true).putBoolean("restore_pending", false).apply();
        writeGlink(uid);
        Nv116.restoreFromServer(getApplicationContext(), me);
        Nv137Guest.linked();   // 1.00 vc37 guest: same uid -> ID is created now, nothing reset
        ok(t("gl114_linked"));
    }

    /** 1.06 vc43: replaces vc42 moveLink (which DELETED the Google-linked Firebase user). The Google identity's account g has
     *  no NovarioN account: the phone signs in as g and keeps its local data, name and join date (published under g's id). */
    void adopt(JSONObject r, String userId) {
        try {
            String g = r.optString("localId");
            if (userId == null || userId.length() == 0) userId = g;
            Nv143Ac.onAccountSwitch(getApplicationContext(), Nv154AcctPure.W_ADOPT);
            save(r);
            fb().edit().putString("user_id", userId).putBoolean("created_" + userId, true)
                    .putBoolean("restore_done", true).putBoolean("restore_pending", false).remove("reg_user").apply();
            Nv143Ac.onGoogle(g, r.optString("email", "Google"));
            writeGlink(g);
            Nv137Guest.linked();   // guest flag off, Runtutan from today, profile published (name kept)
            Nv113.lastGraph = 0;
        } catch (Throwable t) { Log.w(TAG, "143 adopt", t); }
    }

    void switchTo(JSONObject r, String userId) {
        try {
            Nv143Ac.onAccountSwitch(getApplicationContext(), Nv154AcctPure.W_SWITCH);   // 1.06 vc43: no identity of the previous account survives
            save(r);
            String g = r.optString("localId");
            if (userId == null || userId.length() == 0) userId = g;
            fb().edit().putString("user_id", userId).putBoolean("created_" + userId, true)
                    .putBoolean("restore_done", true).putBoolean("restore_pending", false).remove("reg_user").apply();
            NvCtx.prefs().edit().remove("nv112_name_key").remove("user_name").remove("nv116_joined").remove(Nv137Guest.K_GUEST).apply();
            Nv143Ac.onGoogle(g, r.optString("email", "Google"));
            Nv122Id.forgetAccount();   // 1.22 vc30: the other account brings its own ID (and name)
            // glinks/{g} is (re)written so the next restore finds the same NovarioN id
            writeGlink(g);
            Nv116.restoreFromServer(getApplicationContext(), userId);
            Nv113.lastGraph = 0;
        } catch (Throwable t) { Log.w(TAG, "116 switch", t); }
    }

    /** 1.23 r3 (item 6): the Google session of the SAME NovarioN account comes back. Only the session (uid, tokens),
     *  nv113_gmail/guid and glinks are (re)written; local library, name, ID, Runtutan and settings stay as they are
     *  (profile fields are re-read from the server exactly like linked() does). Nothing is deleted. */
    void rejoin(JSONObject gr, String userId) {
        try {
            String g = gr.optString("localId");
            if (userId == null || userId.length() == 0) userId = g;
            save(gr);
            fb().edit().putString("user_id", userId).putBoolean("created_" + userId, true)
                    .putBoolean("restore_done", true).putBoolean("restore_pending", false).apply();
            NvCtx.prefs().edit().remove(Nv137Guest.K_GUEST).apply();
            Nv143Ac.onGoogle(g, gr.optString("email", "Google"));   // + session backup, "sign in again" flag cleared
            Nv154Acct.clearReauth();
            writeGlink(g);
            Nv116.restoreFromServer(getApplicationContext(), userId);
            Nv113.lastGraph = 0;
            Log.i(TAG, "154 rejoin: same account, session restored");
            ok(t("acct154_back"));
        } catch (Throwable t) { Log.w(TAG, "154 rejoin", t); done(t("gl116_busy")); }
    }

    /** 1.23 r3 (item 6): no working session (Google session refused by the server): sign in without an ID token and
     *  accept only the SAME account (this phone's NovarioN id or the uid whose session was lost). Another Google account
     *  is refused with a message — no switch, no reset (a switch needs a working session for the "Dua akun" checks). */
    void relogin(String key, String gtok, String nonce) {
        try {
            JSONObject gr = idp(key, postBody(gtok, nonce), null);
            if (gr == null || !gr.has("idToken")) {
                if (serverDown(gr)) { done(t("gl116_busy")); return; }
                String e2 = errOf(gr);
                Log.w(TAG, "154 relogin failed: " + e2);
                done(Nv149Acct.msg(e2));
                return;
            }
            String g = gr.optString("localId");
            String otherId = pickOther(g, gr.optString("idToken"));
            if (otherId == null) { done(t("gl116_busy")); return; }
            String uid = fb().getString("uid", null);
            String me = uid == null ? fb().getString("user_id", null) : NvDev.userId(uid);
            if (Nv154AcctPure.sameAccount(otherId, me, g, uid)) { rejoin(gr, otherId); return; }
            String mail = NvCtx.prefs().getString("nv113_gmail", "");
            done(Nv105T.f("acct154_other", mail == null ? "" : mail));
        } catch (Throwable t) { Log.w(TAG, "154 relogin", t); done(t("gl116_busy")); }
    }

    static void save(JSONObject r) {
        long exp = System.currentTimeMillis() + Long.parseLong(r.optString("expiresIn", "3600")) * 1000L;
        fb().edit().putString("uid", r.optString("localId")).putString("idt", r.optString("idToken"))
                .putString("rt", r.optString("refreshToken")).putLong("exp", exp).apply();
    }

    static void writeGlink(String uid) {
        try {
            String me = Nv112Friends.me();
            JSONObject f = new JSONObject().put("userId", Nv112Friends.sv(me)).put("at", Nv112Friends.tv(System.currentTimeMillis()));
            NvFb.http("PATCH", NvFb.FS + "/glinks/" + uid, new JSONObject().put("fields", f).toString(), "application/json", NvFb.token());
        } catch (Throwable t) { Log.w(TAG, "113 glinks", t); }
    }

    /** POST JSON and return the body for errors too (NvFb.http drops error bodies). */
    static JSONObject post(String url, JSONObject body) {
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(url).openConnection();
            h.setConnectTimeout(15000); h.setReadTimeout(20000);
            h.setRequestMethod("POST");
            h.setDoOutput(true);
            h.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            h.setRequestProperty("X-Android-Package", "com.NovarioN.app");
            OutputStream o = h.getOutputStream();
            o.write(body.toString().getBytes("UTF-8"));
            o.close();
            int code = h.getResponseCode();
            String s = read(code >= 400 ? h.getErrorStream() : h.getInputStream());
            JSONObject j = s.trim().startsWith("{") ? new JSONObject(s) : new JSONObject();
            j.put("_code", code);
            return j;
        } catch (Throwable t) { Log.w(TAG, "113 post", t); return null; }
        finally { if (h != null) try { h.disconnect(); } catch (Throwable ignored) {} }
    }

    static String read(InputStream in) throws Exception {
        if (in == null) return "";
        java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[8192]; int n;
        while ((n = in.read(b)) > 0) o.write(b, 0, n);
        in.close();
        return o.toString("UTF-8");
    }
}
