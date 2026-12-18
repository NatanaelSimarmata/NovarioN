package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import android.widget.Toast;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.23 r33 tasks 15+16 (Nova 2026-12-15):
 *  15. On Google login the YouTube Music library enters the NovarioN account
 *      automatically: liked songs (LM), library songs (FEmusic_liked_videos),
 *      playlists (FEmusic_liked_playlists + their tracks), followed artists
 *      (FEmusic_library_corpus_artists), albums (FEmusic_liked_albums) — the same
 *      browseIds the original SyncUtils used. SAFE MERGE only (Nv189YtmPure):
 *      union by stable id, never deletes/unlikes/unbookmarks anything local or on
 *      the server, an empty/failed fetch changes nothing, a partial failure keeps
 *      the categories that succeeded. Imported rows then sync to the NovarioN
 *      server through the existing parts (liked/pl/art/alb) on "Perbarui data".
 *  16. One Google session for every layer: the YouTube layer (nv140_ck), YouTube
 *      Music (DataStore innerTubeCookie/accountEmail) and this import share the
 *      same verified cookie (write-through both stores). A cookie whose account
 *      e-mail is unknown is verified once via account_menu instead of asking for
 *      another login; a different account is never reused silently.
 *      Honest limit: the NovarioN Google login is Firebase (worker + ID token) and
 *      yields no YouTube cookie, so a phone that never logged in to YouTube/YTM
 *      still needs that ONE WebView login — which now feeds both layers + import.
 *      No second/separate login is shown anywhere by this code.
 *
 * Triggers: Nv113Glink.ok (Google login), Nv105.checkLogin (fresh YTM login),
 * Nv140YtAuth.verify (fresh YouTube login), Nv105.init maybeRefresh (<= 1/day),
 * manual refreshNow() for the Akun row (worker C UI; no UI built here).
 * No new permissions. All entry points public, never throw, work off-main.
 */
public final class Nv189Ytm {
    private Nv189Ytm() {}

    static final String TAG = "Nv189Ytm";
    static final String ORIGIN = "https://music.youtube.com";
    static final String BASE = ORIGIN + "/youtubei/v1/";
    static final String CV = "1.20241127.01.00";   // WEB_REMIX version already used by NvYtm

    static {
        try {
            Nv105T.p("ytm189_label", "Import from YouTube Music", "Impor dari YouTube Music", "Importer depuis YouTube Music",
                    "Importálás a YouTube Musicból", "YouTube Music からインポート", "由 YouTube Music 匯入");
            Nv105T.p("ytm189_start", "Importing from YouTube Music…", "Mengimpor dari YouTube Music…", "Import depuis YouTube Music…",
                    "Importálás a YouTube Musicból…", "YouTube Music からインポート中…", "匯入 YouTube Music 中…");
            Nv105T.p("ytm189_done", "YouTube Music imported: +%d liked, +%d songs, +%d playlists, +%d artists, +%d albums",
                    "YouTube Music terimpor: +%d disukai, +%d lagu, +%d playlist, +%d artis, +%d album",
                    "YouTube Music importé : +%d aimés, +%d titres, +%d playlists, +%d artistes, +%d albums",
                    "YouTube Music importálva: +%d kedvelt, +%d dal, +%d lejátszási lista, +%d előadó, +%d album",
                    "YouTube Music をインポート:高評価 +%d、曲 +%d、プレイリスト +%d、アーティスト +%d、アルバム +%d",
                    "已匯入 YouTube Music:+%d 已讚、+%d 首歌、+%d 個播放清單、+%d 位歌手、+%d 張專輯");
            Nv105T.p("ytm189_none", "YouTube Music is already in sync (nothing new)", "YouTube Music sudah sinkron (tidak ada yang baru)",
                    "YouTube Music est déjà synchronisé (rien de nouveau)", "A YouTube Music már szinkronban van (nincs új)",
                    "YouTube Music は同期済みです(新しいものはありません)", "YouTube Music 已同步(冇新嘢)");
            Nv105T.p("ytm189_fail", "YouTube Music import failed. Your NovarioN data was not changed; try again later.",
                    "Impor YouTube Music gagal. Data NovarioN tidak berubah, coba lagi nanti.",
                    "Échec de l'import YouTube Music. Vos données NovarioN n'ont pas changé ; réessayez plus tard.",
                    "A YouTube Music importálása nem sikerült. A NovarioN-adataid nem változtak; próbáld újra később.",
                    "YouTube Music のインポートに失敗しました。NovarioN のデータは変更されていません。後でもう一度お試しください。",
                    "匯入 YouTube Music 失敗。NovarioN 資料冇被更改,請稍後再試。");
            Nv105T.p("ytm189_nosession", "Sign in to Google / YouTube once so your YouTube Music songs can be imported.",
                    "Masuk Google / YouTube sekali dulu agar lagu YouTube Music kamu bisa diimpor.",
                    "Connectez-vous une fois à Google / YouTube pour importer vos titres YouTube Music.",
                    "Jelentkezz be egyszer a Google / YouTube fiókba, hogy importálhassuk a YouTube Music dalaidat.",
                    "YouTube Music の曲をインポートするには、Google / YouTube に一度ログインしてください。",
                    "請先登入 Google / YouTube 一次,先可以匯入你嘅 YouTube Music 歌曲。");
            Nv105T.p("ytm189_last", "Last imported: %s", "Terakhir diimpor: %s", "Dernier import : %s",
                    "Utolsó importálás: %s", "最終インポート:%s", "上次匯入:%s");
            Nv105T.p("ytm189_never", "Not imported yet", "Belum pernah diimpor", "Pas encore importé",
                    "Még nem volt importálás", "まだインポートされていません", "仲未匯入過");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }

    static final ScheduledExecutorService EX = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(
            new java.util.concurrent.ThreadFactory() { public Thread newThread(Runnable r) {
                Thread th = new Thread(r, "nv189-ytm"); th.setDaemon(true); th.setPriority(Thread.MIN_PRIORITY); return th; } });
    static final AtomicBoolean RUN = new AtomicBoolean();
    static volatile String stage = "";

    static Context app(Context c) {
        try {
            if (c != null) return c.getApplicationContext() != null ? c.getApplicationContext() : c;
        } catch (Throwable ignored) {}
        try { return NvCtx.ctx(); } catch (Throwable t) { return null; }
    }

    static SharedPreferences sp(Context c) { return app(c).getSharedPreferences("nv189ytm", 0); }

    static String acctKey(Context c) {
        String m = null;
        try { m = Nv140YtAuth.linkedEmail(); } catch (Throwable ignored) {}
        return m == null ? "yt" : m.trim().toLowerCase(java.util.Locale.ROOT);
    }

    static boolean guest() { try { return Nv137Guest.isGuest(); } catch (Throwable t) { return false; } }

    // ================================================================== public API (worker C Akun row + login hooks)
    /** Row label for the manual refresh entry in Akun (worker C owns the layout). */
    public static String labelText() { return t("ytm189_label"); }

    public static boolean running() { return RUN.get(); }

    public static long lastAt(Context c) {
        try { return sp(c).getLong("ok_" + acctKey(c), 0); } catch (Throwable t) { return 0; }
    }

    /** Status line for the Akun row: running / last imported / never. */
    public static String statusText(Context c) {
        try {
            if (RUN.get()) return t("ytm189_start");
            long last = lastAt(c);
            if (last <= 0) return t("ytm189_never");
            return Nv105T.f("ytm189_last", Nv152SyncPure.fmt(last, TimeZone.getDefault(), Nv105T.col()));
        } catch (Throwable t) { return ""; }
    }

    /** Manual refresh (Akun row tap). Returns false when a run is already going. */
    public static boolean refreshNow(Context c) { return schedule(c, true, true, 0); }

    /** Google login succeeded (Nv113Glink.ok): same session everywhere + import. */
    public static void onGoogleLogin(Context c) {
        try { NvCtx.prefs().edit().remove(Nv140YtAuth.K_OUT).apply(); } catch (Throwable ignored) {}
        schedule(c, true, false, 8);   // let the server restore (Nv139Sync.kick) land first
    }

    /** Fresh YouTube Music login detected (Nv105.checkLogin): unify + import. */
    public static void onYtmLogin(Context c) {
        try { NvCtx.prefs().edit().remove(Nv140YtAuth.K_OUT).apply(); } catch (Throwable ignored) {}
        schedule(c, true, false, 2);
    }

    /** Fresh YouTube-layer login verified (Nv140YtAuth.verify): write through to YTM + import. */
    public static void onYtLogin(Context c, String cookie, String email) {
        final Context ctx = app(c);
        if (ctx == null || cookie == null) return;
        try {
            EX.execute(new Runnable() { public void run() {
                try { writeThrough(ctx, cookie, email); } catch (Throwable t) { Log.w(TAG, "writeThrough", t); }
            } });
        } catch (Throwable ignored) {}
        schedule(ctx, true, false, 1);
    }

    /** App start (Nv105.init): refresh at most once a day, never hammer on open. */
    public static void maybeRefresh(Context c) { schedule(c, false, false, 20); }

    static boolean schedule(final Context c, final boolean force, final boolean manual, int delaySec) {
        final Context ctx = app(c);
        if (ctx == null) return false;
        if (RUN.get()) { if (manual) toast(ctx, t("ytm189_start")); return false; }
        try {
            EX.schedule(new Runnable() { public void run() { runImport(ctx, force, manual); } },
                    Math.max(0, delaySec), TimeUnit.SECONDS);
            return true;
        } catch (Throwable t) { Log.w(TAG, "schedule", t); return false; }
    }

    // ================================================================== one Google session (task 16)
    /** Verified shared cookie without network (YouTube layer resolution), or null. */
    public static String unifiedCookie(Context c) {
        try { return Nv140YtAuth.cookie(app(c)); } catch (Throwable t) { return null; }
    }

    static String dsString(Context c, String key) {
        try { NvPrefs.invalidate(); return NvPrefs.string(c, key); } catch (Throwable t) { return null; }
    }

    /**
     * Background: resolve ONE verified Google cookie from whichever layer logged in
     * first, write it through to the other layer, and return it (null = no usable
     * session / different account / explicit YouTube sign-out respected by caller).
     */
    static String ensureSession(Context c) {
        String linked = null;
        try { linked = Nv140YtAuth.linkedEmail(); } catch (Throwable ignored) {}
        boolean signedOut = false;
        try { signedOut = NvCtx.prefs().getBoolean(Nv140YtAuth.K_OUT, false); } catch (Throwable ignored) {}
        // candidates in order: YouTube layer cookie, then YTM innerTubeCookie
        String[][] cand = new String[2][2];
        try {
            cand[0][0] = NvCtx.prefs().getString(Nv140YtAuth.K_CK, null);
            cand[0][1] = NvCtx.prefs().getString(Nv140YtAuth.K_MAIL, null);
        } catch (Throwable ignored) {}
        cand[1][0] = dsString(c, "innerTubeCookie");
        cand[1][1] = dsString(c, "accountEmail");
        for (String[] x : cand) {
            String ck = x[0], mail = x[1];
            boolean has = ck != null && ck.contains("SAPISID");
            int d = Nv189YtmPure.sessionDecision(has, mail, linked, signedOut && cand[0][0] == null);
            if (d == Nv189YtmPure.S_USE) {
                writeThrough(c, ck, mail != null ? mail : linked);
                return ck;
            }
            if (d == Nv189YtmPure.S_VERIFY) {
                String got = verifyEmail(ck);
                if (got != null && (linked == null || Nv189YtmPure.sameEmail(got, linked))) {
                    writeThrough(c, ck, got);
                    return ck;
                }
                Log.w(TAG, "session verify mismatch/unknown, not reusing");
                return null;   // never import another account's library silently
            }
            if (d == Nv189YtmPure.S_MISMATCH) {
                Log.w(TAG, "session belongs to a different Google account, not reusing");
                return null;
            }
        }
        return null;
    }

    /** account_menu (+ accounts_list fallback) with this cookie: the account e-mail, or null. */
    static String verifyEmail(String cookie) {
        try {
            Nv140CoreHttp.Session s = new Nv140CoreHttp.Session(cookie, null);
            JSONObject j = Nv140CoreHttp.post("account/account_menu", new JSONObject(), s);
            if (j != null && j.optInt("_code", 200) < 400) {
                Nv140Yt.Account a = Nv140CoreParse.account(j);
                if (a != null && a.email != null) return a.email;
            }
            JSONObject l = Nv140CoreHttp.post("account/accounts_list", new JSONObject(), s);
            if (l != null && l.optInt("_code", 200) < 400) return Nv140CoreParse.selectedEmail(l);
        } catch (Throwable t) { Log.w(TAG, "verifyEmail", t); }
        return null;
    }

    /** Same cookie+e-mail into both stores: YouTube layer prefs + YTM DataStore. */
    static void writeThrough(Context c, String cookie, String email) {
        if (cookie == null || !cookie.contains("SAPISID")) return;
        try {
            SharedPreferences.Editor e = NvCtx.prefs().edit()
                    .putString(Nv140YtAuth.K_CK, cookie).remove(Nv140YtAuth.K_OUT);
            if (email != null && email.contains("@")) e.putString(Nv140YtAuth.K_MAIL, email.trim());
            e.apply();
        } catch (Throwable t) { Log.w(TAG, "writeThrough yt", t); }
        try {
            String prevMail = dsString(c, "accountEmail");
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("innerTubeCookie", cookie);
            if (email != null && email.contains("@")) {
                m.put("accountEmail", email.trim());
                // a stale dataSyncId of another account would point YTM at the wrong library
                if (prevMail != null && !Nv189YtmPure.sameEmail(prevMail, email)) m.put("dataSyncId", "");
            }
            NvDs.put(c, m);
            NvPrefs.invalidate();
        } catch (Throwable t) { Log.w(TAG, "writeThrough ytm", t); }
    }

    // ================================================================== import run
    static void runImport(Context c, boolean force, boolean manual) {
        if (!RUN.compareAndSet(false, true)) return;
        try {
            if (guest()) { if (manual) toast(c, t("ytm189_nosession")); return; }
            SharedPreferences p = sp(c);
            String key = acctKey(c);
            long now = System.currentTimeMillis();
            if (!Nv189YtmPure.due(p.getLong("ok_" + key, 0), p.getLong("try_" + key, 0), now, force)) return;
            String cookie = ensureSession(c);
            if (cookie == null) {
                p.edit().putBoolean("pend_" + key, true).apply();
                Log.i(TAG, "import pending: no usable Google/YouTube session yet");
                if (manual) toast(c, t("ytm189_nosession"));
                return;
            }
            p.edit().putLong("try_" + key, now).remove("pend_" + key).apply();
            if (manual || force) toast(c, t("ytm189_start"));
            int[] before = counts();
            int[] fetched = new int[5];
            boolean[] okCat = new boolean[5];
            // each category independent: partial failure keeps the successes
            stage = "liked";
            List<NvYtm.Item> liked = fetch(c, cookie, "VLLM", Nv189YtmPure.K_SONG, Nv189YtmPure.MAX_LIKED, okCat, 0);
            fetched[0] = liked.size();
            if (okCat[0] && !liked.isEmpty()) mergeSongs(liked, true, false);
            stage = "library";
            List<NvYtm.Item> lib = fetch(c, cookie, "FEmusic_liked_videos", Nv189YtmPure.K_SONG, Nv189YtmPure.MAX_LIBRARY_SONGS, okCat, 1);
            fetched[1] = lib.size();
            if (okCat[1] && !lib.isEmpty()) mergeSongs(lib, false, true);
            stage = "playlists";
            List<NvYtm.Item> pls = fetch(c, cookie, "FEmusic_liked_playlists", Nv189YtmPure.K_PLAYLIST, Nv189YtmPure.MAX_PLAYLISTS, okCat, 2);
            fetched[2] = pls.size();
            if (okCat[2] && !pls.isEmpty()) mergePlaylists(c, cookie, pls);
            stage = "artists";
            List<NvYtm.Item> arts = fetch(c, cookie, "FEmusic_library_corpus_artists", Nv189YtmPure.K_ARTIST, Nv189YtmPure.MAX_ARTISTS, okCat, 3);
            fetched[3] = arts.size();
            if (okCat[3] && !arts.isEmpty()) mergeArtists(arts);
            stage = "albums";
            List<NvYtm.Item> albs = fetch(c, cookie, "FEmusic_liked_albums", Nv189YtmPure.K_ALBUM, Nv189YtmPure.MAX_ALBUMS, okCat, 4);
            fetched[4] = albs.size();
            if (okCat[4] && !albs.isEmpty()) mergeAlbums(albs);
            int[] after = counts();
            int dLiked = Nv189YtmPure.added(before[0], after[0]);
            int dSongs = Nv189YtmPure.added(before[1], after[1]);
            int dPl = Nv189YtmPure.added(before[2], after[2]);
            int dArt = Nv189YtmPure.added(before[3], after[3]);
            int dAlb = Nv189YtmPure.added(before[4], after[4]);
            boolean allOk = okCat[0] && okCat[1] && okCat[2] && okCat[3] && okCat[4];
            boolean anyOk = okCat[0] || okCat[1] || okCat[2] || okCat[3] || okCat[4];
            Log.i(TAG, "import fetched liked=" + fetched[0] + " lib=" + fetched[1] + " pl=" + fetched[2]
                    + " art=" + fetched[3] + " alb=" + fetched[4] + " ok=" + java.util.Arrays.toString(okCat)
                    + " added +" + dLiked + "/+" + dSongs + "/+" + dPl + "/+" + dArt + "/+" + dAlb);
            if (allOk) p.edit().putLong("ok_" + key, System.currentTimeMillis()).apply();
            // honest toast: counts actually added; failure only when nothing could be read
            if (!anyOk) { if (manual || force) toast(c, t("ytm189_fail")); return; }
            int addedAll = dLiked + dSongs + dPl + dArt + dAlb;
            if (addedAll > 0) toast(c, Nv105T.f("ytm189_done", dLiked, dSongs, dPl, dArt, dAlb));
            else if (manual || force) toast(c, Nv189YtmPure.anyFetched(fetched) ? t("ytm189_none") : t("ytm189_fail"));
        } catch (Throwable t) {
            Log.w(TAG, "run " + stage, t);
            if (manual) toast(c, t("ytm189_fail"));
        } finally {
            stage = "";
            RUN.set(false);
        }
    }

    /** [liked, inLibrary, playlists, bookmarkedArtists, bookmarkedAlbums]; -1 = unknown. */
    static int[] counts() {
        int[] out = new int[]{-1, -1, -1, -1, -1};
        try {
            List<String[]> r = Nv120.q("SELECT (SELECT COUNT(*) FROM song WHERE liked = 1),"
                    + " (SELECT COUNT(*) FROM song WHERE inLibrary IS NOT NULL),"
                    + " (SELECT COUNT(*) FROM playlist WHERE id NOT LIKE 'LP\\_%' ESCAPE '\\'),"
                    + " (SELECT COUNT(*) FROM artist WHERE bookmarkedAt IS NOT NULL),"
                    + " (SELECT COUNT(*) FROM album WHERE bookmarkedAt IS NOT NULL)");
            if (!r.isEmpty() && r.get(0).length >= 5)
                for (int i = 0; i < 5; i++) out[i] = Integer.parseInt(r.get(0)[i]);
        } catch (Throwable t) { Log.w(TAG, "counts", t); }
        return out;
    }

    static void toast(final Context c, final String s) {
        try {
            NvUtil.MAIN.post(new Runnable() { public void run() {
                try { Toast.makeText(c.getApplicationContext(), s, Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {}
            } });
        } catch (Throwable ignored) {}
    }

    // ================================================================== YTM browse (authenticated WEB_REMIX)
    /** Paginated browse of one library page; items of the wanted kind, deduped, capped. */
    static List<NvYtm.Item> fetch(Context c, String cookie, String browseId, int wantKind, int cap,
                                  boolean[] okCat, int catIdx) {
        return fetchPages(c, cookie, browseId, wantKind, cap, Nv189YtmPure.MAX_PAGES, okCat, catIdx);
    }

    static List<NvYtm.Item> fetchPages(Context c, String cookie, String browseId, int wantKind, int cap,
                                       int maxPages, boolean[] okCat, int catIdx) {
        List<NvYtm.Item> out = new ArrayList<NvYtm.Item>();
        Set<String> seenIds = new HashSet<String>();
        Set<String> seenTokens = new HashSet<String>();
        String token = null;
        for (int page = 0; page < maxPages; page++) {
            JSONObject resp = browse(c, cookie, browseId, token);
            if (resp == null || resp.optInt("_code", 200) >= 400) {
                Log.w(TAG, "browse " + browseId + " page " + page + " code "
                        + (resp == null ? "net" : String.valueOf(resp.optInt("_code", 0))));
                if (page == 0 && okCat != null) okCat[catIdx] = false;
                break;
            }
            if (page == 0 && okCat != null) okCat[catIdx] = true;
            int beforePage = out.size();
            try {
                for (NvYtm.Shelf sh : NvYtm.shelves(resp)) {
                    if (sh == null || sh.items == null) continue;
                    for (NvYtm.Item it : sh.items) {
                        if (it == null || it.id == null) continue;
                        if (Nv189YtmPure.classify(it.kind, it.id) != wantKind) continue;
                        String id = wantKind == Nv189YtmPure.K_PLAYLIST ? Nv189YtmPure.stripVl(it.id) : Nv189YtmPure.normId(it.id);
                        if (id == null || !seenIds.add(id)) continue;
                        it.id = id;
                        out.add(it);
                        if (out.size() >= cap) return out;
                    }
                }
            } catch (Throwable t) { Log.w(TAG, "parse " + browseId, t); break; }
            token = continuation(resp);
            if (!Nv189YtmPure.morePages(page + 1, maxPages, out.size() - beforePage, token, seenTokens)) break;
            seenTokens.add(token);
        }
        return out;
    }

    /** First continuation token in the response (continuationItemRenderer / nextContinuationData). */
    static String continuation(Object o) {
        String tok = findToken(o, "continuationItemRenderer");
        return tok != null ? tok : findToken(o, "nextContinuationData");
    }

    static String findToken(Object o, String key) {
        try {
            if (o instanceof JSONObject) {
                JSONObject j = (JSONObject) o;
                JSONObject hit = j.optJSONObject(key);
                if (hit != null) {
                    String tok = tokenIn(hit);
                    if (tok != null) return tok;
                }
                Iterator<String> it = j.keys();
                while (it.hasNext()) {
                    String tok = findToken(j.opt(it.next()), key);
                    if (tok != null) return tok;
                }
            } else if (o instanceof JSONArray) {
                JSONArray a = (JSONArray) o;
                for (int i = 0; i < a.length(); i++) {
                    String tok = findToken(a.opt(i), key);
                    if (tok != null) return tok;
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    static String tokenIn(JSONObject hit) {
        try {
            JSONObject ep = hit.optJSONObject("continuationEndpoint");
            JSONObject cmd = ep == null ? null : ep.optJSONObject("continuationCommand");
            String tok = cmd == null ? null : cmd.optString("token", null);
            if (tok != null && tok.length() > 0) return tok;
            tok = hit.optString("continuation", null);
            return tok != null && tok.length() > 0 ? tok : null;
        } catch (Throwable t) { return null; }
    }

    /** One authenticated WEB_REMIX browse. JSON with _code, or null on network failure. */
    static JSONObject browse(Context c, String cookie, String browseId, String token) {
        HttpURLConnection conn = null;
        try {
            JSONObject client = new JSONObject()
                    .put("clientName", "WEB_REMIX").put("clientVersion", CV)
                    .put("hl", hl(c)).put("gl", gl(c));
            String vd = dsString(c, "visitorData");
            if (vd != null && vd.length() > 0) client.put("visitorData", vd);
            JSONObject user = new JSONObject();
            String dsid = dsString(c, "dataSyncId");
            if (dsid != null && dsid.length() > 0) user.put("onBehalfOfUser", dsid);
            JSONObject body = new JSONObject()
                    .put("context", new JSONObject().put("client", client).put("user", user));
            if (token != null) body.put("continuation", token);
            else body.put("browseId", browseId);
            String url = BASE + "browse?prettyPrint=false";
            if (token != null) {
                String enc = URLEncoder.encode(token, "UTF-8");
                url += "&ctoken=" + enc + "&continuation=" + enc + "&type=next";
            }
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(15000); conn.setReadTimeout(30000);
            conn.setRequestMethod("POST"); conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Accept-Encoding", "gzip");
            conn.setRequestProperty("User-Agent", Nv140CoreHttp.UA);
            conn.setRequestProperty("X-YouTube-Client-Name", "67");
            conn.setRequestProperty("X-YouTube-Client-Version", CV);
            conn.setRequestProperty("Origin", ORIGIN);
            conn.setRequestProperty("X-Origin", ORIGIN);
            conn.setRequestProperty("Referer", ORIGIN + "/");
            conn.setRequestProperty("Cookie", cookie);
            String auth = Nv140CoreHttp.authHeader(cookie, ORIGIN);
            if (auth != null) conn.setRequestProperty("Authorization", auth);
            conn.setRequestProperty("X-Goog-AuthUser", "0");
            byte[] data = body.toString().getBytes("UTF-8");
            OutputStream os = conn.getOutputStream(); os.write(data); os.close();
            int code = conn.getResponseCode();
            java.io.InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            String txt = in == null ? "" : Nv140CoreHttp.read(in, "gzip".equalsIgnoreCase(conn.getContentEncoding()));
            JSONObject j;
            try { j = new JSONObject(txt); } catch (Throwable pe) { j = new JSONObject(); }
            j.put("_code", code);
            return j;
        } catch (Throwable t) {
            Log.w(TAG, "browse " + browseId, t);
            return null;
        } finally { if (conn != null) try { conn.disconnect(); } catch (Throwable ignored) {} }
    }

    static String hl(Context c) {
        try { String h = NvCtx.hl(); if (h != null && h.length() >= 2) return h; } catch (Throwable ignored) {}
        return "id";
    }

    static String gl(Context c) {
        try { String g = NvCtx.gl(); if (g != null && g.length() == 2) return g; } catch (Throwable ignored) {}
        return "ID";
    }

    // ================================================================== safe merge into song.db (union only, no deletes)
    static final class Sql {
        final List<String> s = new ArrayList<String>(); final List<Object[]> a = new ArrayList<Object[]>();
        void add(String q, Object... x) { s.add(q); a.add(x); }
        boolean run() { return s.isEmpty() || Nv120.w(s.toArray(new String[0]), a.toArray(new Object[0][])); }
    }

    static long nowLocal() { long n = System.currentTimeMillis(); return n + TimeZone.getDefault().getOffset(n); }

    static String cut(String s, int n) { return s == null ? null : (s.length() > n ? s.substring(0, n) : s); }

    /** Insert missing song rows + artist links; fill only empty metadata, never overwrite. */
    static void ensureSongs(Sql q, List<NvYtm.Item> items, long nowL) {
        for (NvYtm.Item it : items) {
            if (it == null || !Nv189YtmPure.validSongId(it.id)) continue;
            String title = it.title != null && it.title.length() > 0 ? cut(it.title, 300) : it.id;
            q.add("INSERT OR IGNORE INTO song (id, title, duration, thumbnailUrl, albumId, albumName, explicit, liked, totalPlayTime, isVideo) "
                    + "VALUES (?, ?, ?, ?, ?, ?, 0, 0, 0, ?)", it.id, title, Math.max(0, it.duration), cut(it.thumb, 600),
                    Nv189YtmPure.normId(it.albumId), cut(it.albumName, 300), "video".equals(it.kind) ? 1 : 0);
            // fill gaps only (existing local metadata always wins)
            q.add("UPDATE song SET thumbnailUrl = ? WHERE id = ? AND (thumbnailUrl IS NULL OR thumbnailUrl = '') AND ? IS NOT NULL",
                    cut(it.thumb, 600), it.id, cut(it.thumb, 600));
            q.add("UPDATE song SET duration = ? WHERE id = ? AND IFNULL(duration, 0) = 0 AND ? > 0",
                    Math.max(0, it.duration), it.id, Math.max(0, it.duration));
            String aid = Nv189YtmPure.normId(it.artistId);
            if (aid != null && aid.startsWith("UC")) {
                q.add("INSERT OR IGNORE INTO artist (id, name, channelId, lastUpdateTime) VALUES (?, ?, ?, ?)",
                        aid, cut(it.artistName, 200), aid, nowL);
                q.add("INSERT OR IGNORE INTO song_artist_map (songId, artistId, position) VALUES (?, ?, 0)", it.id, aid);
            }
        }
    }

    static void mergeSongs(List<NvYtm.Item> items, boolean liked, boolean inLibrary) {
        long nowL = nowLocal();
        Sql q = new Sql();
        ensureSongs(q, items, nowL);
        for (NvYtm.Item it : items) {
            if (it == null || !Nv189YtmPure.validSongId(it.id)) continue;
            if (liked) q.add("UPDATE song SET liked = 1, likedDate = COALESCE(likedDate, ?) WHERE id = ? AND liked = 0", nowL, it.id);
            if (inLibrary) q.add("UPDATE song SET inLibrary = COALESCE(inLibrary, ?) WHERE id = ?", nowL, it.id);
        }
        if (!q.run()) Log.w(TAG, "mergeSongs write failed liked=" + liked);
    }

    static void mergeArtists(List<NvYtm.Item> items) {
        long nowL = nowLocal();
        Sql q = new Sql();
        for (NvYtm.Item it : items) {
            String id = Nv189YtmPure.normId(it.id);
            if (id == null || !id.startsWith("UC")) continue;
            q.add("INSERT OR IGNORE INTO artist (id, name, thumbnailUrl, channelId, lastUpdateTime, bookmarkedAt) VALUES (?, ?, ?, ?, ?, ?)",
                    id, cut(it.title, 200), cut(it.thumb, 600), id, nowL, nowL);
            q.add("UPDATE artist SET bookmarkedAt = ? WHERE id = ? AND bookmarkedAt IS NULL", nowL, id);
            q.add("UPDATE artist SET thumbnailUrl = ? WHERE id = ? AND (thumbnailUrl IS NULL OR thumbnailUrl = '') AND ? IS NOT NULL",
                    cut(it.thumb, 600), id, cut(it.thumb, 600));
        }
        if (!q.run()) Log.w(TAG, "mergeArtists write failed");
        else try { Nv114Artists.repair(); } catch (Throwable ignored) {}   // 253: artis impor masuk prefs anti-hilang
    }

    static void mergeAlbums(List<NvYtm.Item> items) {
        long nowL = nowLocal();
        Sql q = new Sql();
        for (NvYtm.Item it : items) {
            String id = Nv189YtmPure.normId(it.id);
            if (id == null || !(id.startsWith("MPRE") || id.startsWith("OLAK"))) continue;
            Integer year = yearOf(it.subtitle);
            q.add("INSERT OR IGNORE INTO album (id, playlistId, title, year, thumbnailUrl, songCount, duration, explicit, lastUpdateTime, bookmarkedAt) "
                    + "VALUES (?, NULL, ?, ?, ?, 0, 0, 0, ?, ?)", id, cut(it.title, 300), year, cut(it.thumb, 600), nowL, nowL);
            q.add("UPDATE album SET bookmarkedAt = ? WHERE id = ? AND bookmarkedAt IS NULL", nowL, id);
            q.add("UPDATE album SET thumbnailUrl = ? WHERE id = ? AND (thumbnailUrl IS NULL OR thumbnailUrl = '') AND ? IS NOT NULL",
                    cut(it.thumb, 600), id, cut(it.thumb, 600));
        }
        if (!q.run()) Log.w(TAG, "mergeAlbums write failed");
    }

    static Integer yearOf(String sub) {
        if (sub == null) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(19|20)\\d\\d").matcher(sub);
        if (!m.find()) return null;
        try { return Integer.valueOf(m.group()); } catch (Throwable t) { return null; }
    }

    static void mergePlaylists(Context c, String cookie, List<NvYtm.Item> pls) {
        long nowL = nowLocal();
        Set<String> existingIds = new HashSet<String>();
        Set<String> existingBrowse = new HashSet<String>();
        for (String[] r : Nv120.q("SELECT id, browseId FROM playlist")) {
            if (r[0] != null) existingIds.add(r[0]);
            if (r[1] != null) existingBrowse.add(r[1]);
        }
        for (NvYtm.Item pl : pls) {
            String ytId = Nv189YtmPure.stripVl(pl.id);
            String target = Nv189YtmPure.playlistTarget(ytId, existingIds, existingBrowse);
            if (target == null) continue;
            boolean isNew = Nv189YtmPure.playlistIsNew(ytId, target, existingIds);
            // tracks first: a failed/empty track fetch must not create an empty playlist
            boolean[] ok = new boolean[1];
            List<NvYtm.Item> tracks = fetchPages(c, cookie, "VL" + ytId, Nv189YtmPure.K_SONG,
                    Nv189YtmPure.MAX_PLAYLIST_SONGS, Nv189YtmPure.MAX_PLAYLIST_PAGES, ok, 0);
            if (!ok[0]) { Log.w(TAG, "playlist tracks failed " + ytId + " (kept existing, nothing removed)"); continue; }
            Sql q = new Sql();
            if (isNew) {
                q.add("INSERT OR IGNORE INTO playlist (id, name, browseId, createdAt, lastUpdateTime, isEditable, bookmarkedAt, thumbnailUrl) "
                        + "VALUES (?, ?, NULL, ?, ?, 1, ?, ?)", target,
                        pl.title != null && pl.title.length() > 0 ? cut(pl.title, 300) : "YouTube Music",
                        nowL, nowL, nowL, cut(pl.thumb, 600));
                existingIds.add(target);
            }
            ensureSongs(q, tracks, nowL);
            // append missing songs in YTM order after the current order; never remove/reorder
            int pos = 0;
            Set<String> have = new HashSet<String>();
            for (String[] r : Nv120.q("SELECT songId, position FROM playlist_song_map WHERE playlistId = ?", target)) {
                have.add(r[0]);
                try { pos = Math.max(pos, Integer.parseInt(r[1]) + 1); } catch (Throwable ignored) {}
            }
            for (NvYtm.Item tr : tracks) {
                if (tr == null || !Nv189YtmPure.validSongId(tr.id) || !have.add(tr.id)) continue;
                q.add("INSERT INTO playlist_song_map (playlistId, songId, position) VALUES (?, ?, ?)", target, tr.id, pos++);
            }
            if (!q.run()) Log.w(TAG, "mergePlaylist write failed " + target);
        }
    }
}
