package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.22 vc32 task 7: group chat inside Dengar Bersama (listen together room).
 * Firestore (free Spark plan, REST, polling — no listeners, no TTL, no Cloud Functions):
 *   ltchat/{room}                 host (NovarioN id), at (server time)          — made by the host
 *   ltchat/{room}/members/{uid}   u (NovarioN id), name, lt (LT username), at   — key = Firebase auth uid
 *   ltchat/{room}/msgs/{id}       from, name, text, song, at (server time)
 * Messages vanish when the room closes: the host's app deletes msgs → members → room doc. A crashed room is
 * cleaned on the host's next app open (prefs marker nv132_rooms). Guests remove their own member doc when they leave.
 */
public final class Nv132Chat {
    private Nv132Chat() {}

    static final String TAG = NvCtx.TAG;
    static final ExecutorService EX = Executors.newSingleThreadExecutor();
    static final String K_ROOMS = "nv132_rooms", K_JOINED = "nv132_joined";
    static final int MAX_TEXT = 500, MAX_SONG = 600, KEEP = 150;

    static String t(String k) { return Nv105T.t(k); }

    static {
        Nv105T.p("lc132_btn", "Room chat", "Obrolan ruang", "Discussion du salon", "Szoba csevegés", "ルームチャット", "房間聊天");
        Nv105T.p("lc132_title", "Room chat", "Obrolan Dengar Bersama", "Discussion du salon", "Közös hallgatás csevegés", "一緒に聴くチャット", "一起聽聊天");
        Nv105T.p("lc132_people", "%d in the room", "%d orang di ruang", "%d dans le salon", "%d fő a szobában", "ルームに%d人", "房間內 %d 人");
        Nv105T.p("lc132_vanish", "Only people in this room can see this chat. It disappears when the room closes.",
                "Hanya orang di ruang ini yang bisa melihat obrolan. Obrolan hilang saat ruang ditutup.",
                "Seules les personnes du salon voient cette discussion. Elle disparaît à la fermeture du salon.",
                "Csak a szoba tagjai látják. A szoba bezárásakor eltűnik.",
                "このルームの人だけが見られます。ルームを閉じると消えます。",
                "只有房間內的人能看到。房間關閉後聊天會消失。");
        Nv105T.p("lc132_type", "Message the room…", "Tulis pesan ke ruang…", "Écrire au salon…", "Üzenet a szobának…", "ルームにメッセージ…", "傳訊息到房間…");
        Nv105T.p("lc132_wait", "Connecting to the room chat…", "Menyambung ke obrolan ruang…", "Connexion à la discussion…", "Csatlakozás a csevegéshez…", "チャットに接続中…", "正在連線到聊天…");
        Nv105T.p("lc132_off", "Room chat isn't available yet (server not updated or host not ready). Trying again…",
                "Obrolan ruang belum tersedia (server belum diperbarui atau host belum siap). Mencoba lagi…",
                "La discussion n'est pas encore disponible (serveur pas à jour ou hôte pas prêt). Nouvel essai…",
                "A csevegés még nem érhető el (szerver nincs frissítve vagy a házigazda nem kész). Újra…",
                "チャットはまだ使えません（サーバー未更新かホスト未準備）。再試行中…",
                "聊天暫時無法使用（伺服器未更新或房主未準備好）。重試中…");
        Nv105T.p("lc132_net", "No connection. Trying again…", "Tidak ada koneksi. Mencoba lagi…", "Pas de connexion. Nouvel essai…", "Nincs kapcsolat. Újra…", "接続なし。再試行中…", "沒有連線，重試中…");
        Nv105T.p("lc132_closed", "The room closed. The chat is gone.", "Ruang ditutup. Obrolan sudah dihapus.", "Le salon est fermé. La discussion a disparu.", "A szoba bezárult. A csevegés törölve.", "ルームが閉じられ、チャットは消えました。", "房間已關閉，聊天已刪除。");
        Nv105T.p("lc132_slow", "Slow down a little 🙂", "Pelan-pelan dulu ya 🙂", "Doucement 🙂", "Lassabban 🙂", "少しゆっくり 🙂", "慢一點 🙂");
        Nv105T.p("lc132_fail", "Couldn't send", "Gagal mengirim", "Échec de l'envoi", "Nem sikerült elküldeni", "送信できませんでした", "傳送失敗");
        Nv105T.p("lc132_song", "Share a song", "Bagikan lagu", "Partager un titre", "Dal megosztása", "曲を共有", "分享歌曲");
        Nv105T.p("lc132_now", "Song playing now", "Lagu yang sedang diputar", "Titre en cours", "Most szóló dal", "再生中の曲", "正在播放的歌曲");
        Nv105T.p("lc132_find", "Search a song…", "Cari lagu…", "Chercher un titre…", "Dal keresése…", "曲を検索…", "搜尋歌曲…");
        Nv105T.p("lc132_nosong", "Nothing is playing", "Tidak ada lagu yang diputar", "Rien en lecture", "Nincs lejátszás", "再生中の曲はありません", "沒有正在播放");
        Nv105T.p("lc132_play", "Play", "Putar", "Lire", "Lejátszás", "再生", "播放");
        Nv105T.p("lc132_next", "Play next", "Putar berikutnya", "Lire ensuite", "Következő", "次に再生", "下一首播放");
        Nv105T.p("lc132_queue", "Add to queue", "Tambah ke antrean", "Ajouter à la file", "Sorba", "キューに追加", "加入佇列");
        Nv105T.p("lc132_del", "Delete this message for everyone?", "Hapus pesan ini untuk semua?", "Supprimer ce message pour tous ?", "Törlöd mindenkinek?", "全員から削除しますか？", "為所有人刪除此訊息？");
        Nv105T.p("lc132_host", "host", "host", "hôte", "házigazda", "ホスト", "房主");
        Nv105T.p("lc132_empty", "No messages yet. Say hi 👋", "Belum ada pesan. Sapa yang lain 👋", "Pas encore de message. Dites bonjour 👋", "Még nincs üzenet. Köszönj 👋", "まだメッセージはありません 👋", "還沒有訊息，打個招呼 👋");
    }

    // ================================================================== room state (local, from ListenTogetherClient)
    static com.metrolist.music.listentogether.ListenTogetherClient client() {
        try {
            Object m = Nv113.ltManager();
            if (m != null) return ((com.metrolist.music.listentogether.ListenTogetherManager) m).client;
        } catch (Throwable ignored) {}
        return com.metrolist.music.listentogether.ListenTogetherClient.instance;
    }

    /** Room code while in a room (also during a short reconnect: stored code counts). */
    static String roomLoose() {
        try {
            String r = Nv113.roomCode();
            if (r != null) return r;
            com.metrolist.music.listentogether.ListenTogetherClient c = client();
            String s = c == null ? null : c.storedRoomCode;
            return s != null && s.length() > 0 ? s : null;
        } catch (Throwable t) { return null; }
    }

    static boolean isHost() {
        try {
            com.metrolist.music.listentogether.ListenTogetherClient c = client();
            if (c == null) return false;
            Object r = c.role.getValue();
            return r == com.metrolist.music.listentogether.RoomRole.HOST;
        } catch (Throwable t) { return false; }
    }

    static com.metrolist.music.listentogether.proto.Listentogether.RoomState state() {
        try {
            com.metrolist.music.listentogether.ListenTogetherClient c = client();
            Object s = c == null ? null : c.roomState.getValue();
            return s instanceof com.metrolist.music.listentogether.proto.Listentogether.RoomState ? (com.metrolist.music.listentogether.proto.Listentogether.RoomState) s : null;
        } catch (Throwable t) { return null; }
    }

    static int people() { com.metrolist.music.listentogether.proto.Listentogether.RoomState s = state(); return s == null ? 0 : s.getUsersCount(); }

    /** Usernames (lowercase) the LT server says are in the room. Null when unknown. */
    static Set<String> ltNames() {
        com.metrolist.music.listentogether.proto.Listentogether.RoomState s = state();
        if (s == null || s.getUsersCount() == 0) return null;
        Set<String> out = new HashSet<String>();
        for (com.metrolist.music.listentogether.proto.Listentogether.UserInfo u : s.getUsersList()) {
            if (u != null && u.getUsername() != null) out.add(u.getUsername().trim().toLowerCase(Locale.ROOT));
        }
        return out;
    }

    static String ltName() {
        try { com.metrolist.music.listentogether.ListenTogetherClient c = client(); if (c != null && c.storedUsername != null && c.storedUsername.length() > 0) return c.storedUsername; } catch (Throwable ignored) {}
        return Nv112.name();
    }

    static String key(String room) { return Nv112Friends.key(room); }

    // ================================================================== HTTP (own helper: NvFb.http drops JSON arrays)
    static final class Res { int code; String body = ""; JSONObject obj() { try { return new JSONObject(body); } catch (Throwable t) { return new JSONObject(); } } }

    static volatile int lastCode;

    static Res req(String method, String url, String body) throws Exception {
        String tok = Nv112Friends.token();
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        Res r = new Res();
        try {
            h.setConnectTimeout(15000); h.setReadTimeout(20000);
            h.setRequestMethod(method);
            h.setRequestProperty("Authorization", "Bearer " + tok);
            h.setRequestProperty("X-Android-Package", "com.NovarioN.app");
            if (body != null) {
                h.setDoOutput(true);
                h.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                OutputStream o = h.getOutputStream();
                try { o.write(body.getBytes("UTF-8")); } finally { o.close(); }
            }
            r.code = h.getResponseCode();
            InputStream in = r.code >= 400 ? h.getErrorStream() : h.getInputStream();
            if (in != null) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] b = new byte[8192]; int n;
                try { while ((n = in.read(b)) > 0) bo.write(b, 0, n); } finally { in.close(); }
                r.body = bo.toString("UTF-8");
            }
        } finally { h.disconnect(); }
        lastCode = r.code;
        if (r.code >= 400) Log.w(TAG, "132 " + method + " " + r.code + " " + r.body.substring(0, Math.min(160, r.body.length())));
        return r;
    }

    static String FS() { return NvFb.FS; }
    static String root() { return Nv112Friends.root(); }
    static String roomPath(String rk) { return "/ltchat/" + rk; }
    static JSONObject sv(String s) throws Exception { return new JSONObject().put("stringValue", s == null ? "" : s); }
    static String fs(JSONObject doc, String k) {
        try { JSONObject f = doc.getJSONObject("fields").optJSONObject(k); if (f == null) return ""; return f.has("stringValue") ? f.optString("stringValue") : f.optString("timestampValue"); }
        catch (Throwable t) { return ""; }
    }
    static String seg(String name) { return name == null ? "" : name.substring(name.lastIndexOf('/') + 1); }

    static JSONObject upd(String path, JSONObject fields, Boolean mustExist, boolean atNow) throws Exception {
        JSONObject w = new JSONObject().put("update", new JSONObject().put("name", root() + path).put("fields", fields));
        if (mustExist != null) w.put("currentDocument", new JSONObject().put("exists", mustExist.booleanValue()));
        if (atNow) w.put("updateTransforms", new JSONArray().put(new JSONObject().put("fieldPath", "at").put("setToServerValue", "REQUEST_TIME")));
        return w;
    }

    static Res commit(JSONArray writes) throws Exception {
        return req("POST", FS() + ":commit", new JSONObject().put("writes", writes).toString());
    }

    // ================================================================== join / room doc
    static final class JoinErr extends Exception { final int code; JoinErr(int c) { super("132 join " + c); code = c; } }

    /** Host: make sure ltchat/{room} is ours. A stale doc (crash, > 12 h) is taken over and wiped first. */
    static void ensureRoom(String room) throws Exception {
        String rk = key(room), me = Nv112Friends.me();
        JSONObject f = new JSONObject().put("host", sv(me));
        Res r = commit(new JSONArray().put(upd(roomPath(rk), f, Boolean.FALSE, true)));
        if (r.code < 300) { mark(room, true); return; }
        // Exists already: ours (session restored) or someone's old room.
        Res g = req("GET", FS() + roomPath(rk), null);
        if (g.code < 300 && me.equals(fs(g.obj(), "host"))) { mark(room, true); return; }
        Res tk = commit(new JSONArray().put(upd(roomPath(rk), f, Boolean.TRUE, true)));
        if (tk.code >= 300) throw new JoinErr(tk.code);
        mark(room, true);
        wipe(rk, false);   // old leftovers, keep the room doc (now ours)
    }

    static volatile String JOINED;     // room key whose member doc is mine

    static void join(String room) throws Exception {
        if (NvFb.disabled()) throw new JoinErr(0);
        boolean host = isHost();
        if (host) ensureRoom(room);
        String rk = key(room), uid = NvFb.p().getString("uid", null);
        if (uid == null) throw new JoinErr(-1);
        String me = Nv112Friends.me();
        String nm = Nv112.name(); if (nm.length() > 30) nm = nm.substring(0, 30);
        String lt = ltName(); if (lt.length() > 60) lt = lt.substring(0, 60);
        JSONObject f = new JSONObject().put("u", sv(me)).put("name", sv(nm)).put("lt", sv(lt));
        Res r = commit(new JSONArray().put(upd(roomPath(rk) + "/members/" + uid, f, null, true)));
        if (r.code >= 300) throw new JoinErr(r.code);
        JOINED = rk;
        if (!host) NvCtx.prefs().edit().putString(K_JOINED, rk + "|" + uid).apply();
    }

    // ================================================================== messages
    static final class Msg { String id, from, name, text, song, at; boolean mine; long ms; }

    static Msg parse(JSONObject d, String me) {
        Msg m = new Msg();
        m.id = seg(d.optString("name"));
        m.from = fs(d, "from"); m.name = fs(d, "name"); m.text = fs(d, "text"); m.song = fs(d, "song"); m.at = fs(d, "at");
        m.mine = me != null && me.equals(m.from);
        m.ms = parseIso(m.at);
        return m;
    }

    static long parseIso(String s) {
        try {
            if (s == null || s.length() < 19) return System.currentTimeMillis();
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            long ms = f.parse(s.substring(0, 19)).getTime();
            int dot = s.indexOf('.', 19);
            if (dot > 0 && s.length() > dot + 3) ms += Integer.parseInt(s.substring(dot + 1, dot + 4));
            return ms;
        } catch (Throwable t) { return System.currentTimeMillis(); }
    }

    /** since == null: the last 100 (newest first, returned oldest first). Otherwise at >= since, oldest first, max 100. */
    static List<Msg> fetch(String rk, String since) throws Exception {
        JSONObject q = new JSONObject().put("from", new JSONArray().put(new JSONObject().put("collectionId", "msgs")));
        JSONObject at = new JSONObject().put("fieldPath", "at");
        if (since != null) q.put("where", new JSONObject().put("fieldFilter", new JSONObject().put("field", at)
                .put("op", "GREATER_THAN_OR_EQUAL").put("value", new JSONObject().put("timestampValue", since))));
        q.put("orderBy", new JSONArray().put(new JSONObject().put("field", at).put("direction", since == null ? "DESCENDING" : "ASCENDING")));
        q.put("limit", 100);
        Res r = req("POST", FS() + roomPath(rk) + ":runQuery", new JSONObject().put("structuredQuery", q).toString());
        if (r.code >= 300) throw new JoinErr(r.code);
        List<Msg> out = new ArrayList<Msg>();
        String me = null; try { me = Nv112Friends.me(); } catch (Throwable ignored) {}
        JSONArray a = new JSONArray(r.body.trim().startsWith("[") ? r.body : "[]");
        for (int i = 0; i < a.length(); i++) {
            JSONObject d = a.optJSONObject(i) == null ? null : a.optJSONObject(i).optJSONObject("document");
            if (d != null) out.add(parse(d, me));
        }
        if (since == null) java.util.Collections.reverse(out);
        return out;
    }

    static long lastSend; static final long[] SENT = new long[12]; static int sentI;

    /** Returns null when ok, otherwise a text key. Background thread. */
    static String send(String room, String text, String song) {
        // r33-D 7: Studio mute blocks room chat (like private/global chat and voice),
        // but joining the room stays allowed: join()/ensureRoom() have no mute gate.
        String am189 = Nv157Am.block(); if (am189 != null) return am189;
        long now = System.currentTimeMillis();
        synchronized (SENT) {
            if (now - lastSend < 1200 || now - SENT[sentI] < 60000L) return "lc132_slow";   // ≤ 12 per minute
            lastSend = now; SENT[sentI] = now; sentI = (sentI + 1) % SENT.length;
        }
        try {
            String rk = key(room);
            if (!rk.equals(JOINED)) join(room);
            String id = Long.toString(now, 36) + Long.toHexString(Double.doubleToLongBits(Math.random())).substring(0, 6);
            String nm = Nv112.name(); if (nm.length() > 30) nm = nm.substring(0, 30);
            if (text != null && text.length() > MAX_TEXT) text = text.substring(0, MAX_TEXT);
            if (song != null && song.length() > MAX_SONG) song = null;
            JSONObject f = new JSONObject().put("from", sv(Nv112Friends.me())).put("name", sv(nm))
                    .put("text", sv(text)).put("song", sv(song));
            Res r = commit(new JSONArray().put(upd(roomPath(rk) + "/msgs/" + id, f, Boolean.FALSE, true)));
            if (r.code == 403 || r.code == 401) { JOINED = null; return "lc132_off"; }
            return r.code < 300 ? null : "lc132_fail";
        } catch (JoinErr e) { return e.code == 403 || e.code == 401 ? "lc132_off" : "lc132_net";
        } catch (Throwable t) { Log.w(TAG, "132 send", t); return "lc132_net"; }
    }

    static boolean delete(String room, Msg m) {
        try { Res r = req("DELETE", FS() + roomPath(key(room)) + "/msgs/" + m.id, null); return r.code < 300 || r.code == 404; }
        catch (Throwable t) { return false; }
    }

    /** Song card JSON (short: ≤ 600 chars for the rules). */
    static String songJson(String id, String title, String artist, String thumb) {
        if (id == null || id.length() == 0) return null;
        if (title != null && title.length() > 120) title = title.substring(0, 120);
        if (artist != null && artist.length() > 120) artist = artist.substring(0, 120);
        if (thumb != null && thumb.length() > 280) thumb = null;
        return Nv113Chat.songJson(id, title, artist, thumb);
    }

    static String currentSong() {
        try { String[] s = NvFb.currentSong(); if (s == null || s[0] == null) return null; return songJson(s[0], s[1], s[2], null); }
        catch (Throwable t) { return null; }
    }

    static NvYtm.Item item(String song) {
        try {
            JSONObject s = new JSONObject(song);
            NvYtm.Item it = new NvYtm.Item();
            it.kind = "song"; it.id = s.optString("i"); it.title = s.optString("t");
            String a = s.optString("a");
            if (a.length() > 0) { it.artistName = a; it.subtitle = a; }
            String th = s.optString("th");
            it.thumb = th.length() > 0 ? th : "https://i.ytimg.com/vi/" + it.id + "/hqdefault.jpg";
            return it;
        } catch (Throwable t) { return null; }
    }

    /** how: 0 play, 1 next, 2 queue. Main thread. */
    static void use(String song, int how) {
        try {
            if (how == 0) { Nv113Chat.play(song); return; }
            NvYtm.Item it = item(song);
            if (it == null) return;
            List<com.metrolist.music.models.MediaMetadata> l = new ArrayList<com.metrolist.music.models.MediaMetadata>();
            l.add(Nv120.md(it));
            if (how == 1) Nv120.playNext(l); else Nv120.addQueue(l);
        } catch (Throwable t) { Log.w(TAG, "132 use", t); }
    }

    // ================================================================== cleanup (messages vanish with the room)
    static Set<String> marks() { return new HashSet<String>(NvCtx.prefs().getStringSet(K_ROOMS, new HashSet<String>())); }

    static synchronized void mark(String room, boolean on) {
        Set<String> s = marks();
        if (on ? s.add(room) : s.remove(room)) NvCtx.prefs().edit().putStringSet(K_ROOMS, s).apply();
    }

    /** Delete all docs of a sub collection (host). Returns false on a server/permission error. */
    static boolean wipeSub(String rk, String sub) throws Exception {
        for (int loop = 0; loop < 30; loop++) {
            Res r = req("GET", FS() + roomPath(rk) + "/" + sub + "?pageSize=300&mask.fieldPaths=at", null);
            if (r.code == 404) return true;
            if (r.code >= 300) return false;
            JSONArray a = r.obj().optJSONArray("documents");
            if (a == null || a.length() == 0) return true;
            JSONArray w = new JSONArray();
            for (int i = 0; i < a.length(); i++) {
                JSONObject d = a.optJSONObject(i);
                if (d != null) w.put(new JSONObject().put("delete", d.optString("name")));
            }
            if (commit(w).code >= 300) return false;
        }
        return true;
    }

    /** Host: delete messages, then members, then (dropRoom) the room doc. True when everything is gone. */
    static boolean wipe(String rk, boolean dropRoom) {
        try {
            if (!wipeSub(rk, "msgs")) return false;
            if (!wipeSub(rk, "members")) return false;
            if (dropRoom) { Res r = req("DELETE", FS() + roomPath(rk), null); return r.code < 300 || r.code == 404; }
            return true;
        } catch (Throwable t) { Log.w(TAG, "132 wipe", t); return false; }
    }

    /** Host prunes member docs of people the LT server no longer lists (joined > 60 s ago). */
    static void prune(String room) {
        try {
            Set<String> names = ltNames();
            if (names == null || !isHost()) return;
            String rk = key(room), myUid = NvFb.p().getString("uid", "");
            Res r = req("GET", FS() + roomPath(rk) + "/members?pageSize=100", null);
            if (r.code >= 300) return;
            JSONArray a = r.obj().optJSONArray("documents");
            if (a == null) return;
            JSONArray w = new JSONArray();
            long now = System.currentTimeMillis();
            for (int i = 0; i < a.length(); i++) {
                JSONObject d = a.optJSONObject(i);
                if (d == null || myUid.equals(seg(d.optString("name")))) continue;
                String lt = fs(d, "lt").trim().toLowerCase(Locale.ROOT);
                if (!names.contains(lt) && now - parseIso(fs(d, "at")) > 60000L) w.put(new JSONObject().put("delete", d.optString("name")));
            }
            if (w.length() > 0) commit(w);
        } catch (Throwable t) { Log.w(TAG, "132 prune", t); }
    }

    static void leaveGuest() {
        String j = NvCtx.prefs().getString(K_JOINED, null);
        if (j == null) return;
        int bar = j.indexOf('|');
        try {
            if (bar > 0) {
                Res r = req("DELETE", FS() + roomPath(j.substring(0, bar)) + "/members/" + j.substring(bar + 1), null);
                if (r.code >= 500 || r.code == 0) return;   // retry later
            }
        } catch (Throwable t) { return; }
        NvCtx.prefs().edit().remove(K_JOINED).apply();
        if (JOINED != null && bar > 0 && JOINED.equals(j.substring(0, bar))) JOINED = null;
    }

    // ================================================================== monitor (local only, every 5 s)
    static volatile boolean booted;
    static long bootAt, lastTry, nextCleanup;
    static String lastRoom; static int awayTicks;
    static final Set<String> MADE = new HashSet<String>();
    static volatile long autoJoinAt;   // 1.02 vc39 social
    static boolean guest139() { try { return Nv137Guest.isGuest(); } catch (Throwable t) { return true; } }

    /** Hook: Nv113.start (app open) and the room card. */
    public static void boot() {
        if (booted) return;
        booted = true;
        bootAt = System.currentTimeMillis();
        NvUtil.MAIN.postDelayed(TICK, 5000);
    }

    static final Runnable TICK = new Runnable() { public void run() {
        NvUtil.MAIN.removeCallbacks(this);
        // r19-perf: 5 s screen-on (unchanged); 30 s heartbeat screen-off
        // (was 5 s forever: roomLoose + prefs marks copy + joined read on
        // the main thread, 12 wakeups/min with the display off).
        NvUtil.MAIN.postDelayed(this, Nv170PerfPure.roomTickMs(Nv166Perf.screenOn(null)));
        try { tick(); } catch (Throwable t) { Log.w(TAG, "132 tick", t); }
    }};

    static void tick() {
        final String room = roomLoose();
        final boolean host = room != null && isHost();
        long now = System.currentTimeMillis();
        // Host of a fresh room: make the room doc so guests can join the chat.
        if (host && !MADE.contains(room) && now - lastTry > 30000L && !NvFb.disabled()) {
            lastTry = now;
            EX.execute(new Runnable() { public void run() {
                try { ensureRoom(room); synchronized (MADE) { MADE.add(room); } } catch (Throwable t) { Log.w(TAG, "132 room " + t); lastTry = System.currentTimeMillis() + 270000L; }   // rules not published / offline: try again in ~5 min
            }});
        }
        // 1.02 vc39 social: everyone in a room writes its member doc (LT name -> NovarioN id) once, so
        // 'Pengguna tersambung' and the chat can show real profile photos without opening the chat first.
        if (room != null && !key(room).equals(JOINED) && now > autoJoinAt && !NvFb.disabled()
                && (!host || MADE.contains(room)) && !guest139()) {
            autoJoinAt = now + 60000L;
            EX.execute(new Runnable() { public void run() {
                try { if (!key(room).equals(JOINED)) join(room); }
                catch (Throwable t) { Log.w(TAG, "139 autojoin " + t); autoJoinAt = System.currentTimeMillis() + 5 * 60000L; }
            }});
        }
        // Closed rooms (or a crashed one): wait ≥ 30 s after app open and 3 ticks away, then wipe.
        if (room == null || !room.equals(lastRoom)) awayTicks++; else awayTicks = 0;
        if (room != null) lastRoom = room;
        if (now - bootAt < 30000L || now < nextCleanup) return;
        final Set<String> old = marks();
        if (room != null) old.remove(room);
        final String j = NvCtx.prefs().getString(K_JOINED, null);
        final boolean guestGone = j != null && (room == null || !j.startsWith(key(room) + "|"));
        if ((old.isEmpty() && !guestGone) || (room == null && awayTicks < 3)) return;
        nextCleanup = now + 60000L;
        EX.execute(new Runnable() { public void run() {
            boolean ok = true;
            for (String r : old) {
                if (wipe(key(r), true)) { mark(r, false); synchronized (MADE) { MADE.remove(r); } }
                else ok = false;
            }
            if (guestGone) leaveGuest();
            if (!ok) nextCleanup = System.currentTimeMillis() + 5 * 60000L;
            Log.i(TAG, "132 cleanup " + old.size() + " ok=" + ok);
        }});
    }

    // ================================================================== room card hook (Nv114Lt)
    static int dp(Context c, float v) { return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f); }

    /** Room card: the existing invite button row + a "Obrolan ruang" button below it. */
    public static View cardRow(Context c, View inviteRow) {
        try {
            boot();
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(LinearLayout.VERTICAL);
            col.addView(inviteRow, new LinearLayout.LayoutParams(-1, -2));
            LinearLayout box = new LinearLayout(c);
            box.setPadding(dp(c, 16), 0, dp(c, 16), dp(c, 14));
            TextView b = new TextView(c);
            b.setText("\uD83D\uDCAC  " + t("lc132_btn"));
            b.setTextSize(15f);
            b.setTypeface(Typeface.DEFAULT_BOLD);
            int acc = Nv110Lib.acc() | 0xFF000000;
            b.setTextColor(acc);
            b.setGravity(Gravity.CENTER);
            b.setPadding(dp(c, 18), dp(c, 11), dp(c, 18), dp(c, 11));
            GradientDrawable g = new Nv225Gd(); g.setColor(0x00000000); g.setStroke(dp(c, 2), acc); g.setCornerRadius(dp(c, 24));
            b.setBackground(g);
            b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv132ChatUi.open(v.getContext()); } });
            box.addView(b, new LinearLayout.LayoutParams(-1, -2));
            col.addView(box, new LinearLayout.LayoutParams(-1, -2));
            // inviteRow had bottom padding 14; tighten it so the two buttons sit together.
            inviteRow.setPadding(inviteRow.getPaddingLeft(), inviteRow.getPaddingTop(), inviteRow.getPaddingRight(), dp(c, 8));
            return col;
        } catch (Throwable t) { Log.w(TAG, "132 card", t); return inviteRow; }
    }
}
