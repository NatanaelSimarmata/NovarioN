package com.novarion.app.nv;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;
import androidx.media3.common.MediaItem;
import androidx.media3.common.TrackSelectionParameters;
import androidx.media3.common.TrackSelectionParameters$Builder;
import androidx.media3.exoplayer.ExoPlayerImpl;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.playback.MusicService;
import java.net.InetAddress;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.12 vc49 task 11 (worker cast) — Google Cast without Google Play Services.
 *
 * Discovery: NsdManager "_googlecast._tcp" (system mDNS daemon; no multicast lock / no new permission).
 * Session: Nv149CastNet (CASTV2 over TLS :8009) -> LAUNCH Default Media Receiver CC1AD845 -> media LOAD of the current song,
 * served by the phone's own HTTP proxy (Nv149CastHttp, same DataSource stack as the player).
 *
 * "Mirror" model: the phone player keeps the queue running with its output OFF (1.13 vc50: audio+video track types
 * disabled = no sound, no decoding, no streaming; was volume 0 in 1.12), re-applied every tick. Every existing control therefore keeps working unchanged and
 * drives the cast device: Compose player, vinyl overlay, mini player, Dynamic Island, media notification, lock screen,
 * headset buttons. The controller watches the phone player and forwards:
 *   new current item -> LOAD on the receiver; play/pause -> PLAY/PAUSE; position jump (seek bar) -> SEEK;
 *   phone music volume (hardware keys / vinyl slider) -> receiver volume.
 * While the receiver plays it is the clock: the muted phone is pulled to the receiver position when they drift > 2.5 s,
 * so the queue advances together and "Hentikan transmisi" resumes on the phone at the same position (volume restored).
 * Receiver paused/resumed from the TV remote / Google Home -> phone follows. Receiver closed / Wi-Fi lost -> phone paused.
 * Note: the original Metrolist CastConnectionHandler.isCasting flow is NOT used: in this build its PlayerConnection
 * branches just return (GMS code stripped), which would disable every control.
 */
public final class Nv149Cast {
    private Nv149Cast() {}
    static final String TAG = "Nv149Cast";

    static {
        Nv105T.p("cast149_title", "Cast to a device", "Transmisikan ke perangkat", "Caster sur un appareil", "Átküldés eszközre", "デバイスにキャスト", "投放到裝置");
        Nv105T.p("cast149_searching", "Searching on your Wi-Fi…", "Mencari perangkat di Wi-Fi yang sama…", "Recherche sur votre Wi-Fi…",
                "Keresés a Wi-Fi-hálózaton…", "Wi-Fi 上を検索中…", "正在 Wi-Fi 上搜尋…");
        Nv105T.p("cast149_none", "No devices found. Make sure this phone and the Chromecast / Google TV / Nest speaker are on the same Wi-Fi.",
                "Tidak ada perangkat. Pastikan HP ini dan Chromecast / Google TV / speaker Nest tersambung ke Wi-Fi yang sama.",
                "Aucun appareil. Vérifiez que ce téléphone et le Chromecast / Google TV / l’enceinte Nest sont sur le même Wi-Fi.",
                "Nincs eszköz. A telefon és a Chromecast / Google TV / Nest hangszóró legyen ugyanazon a Wi-Fi-n.",
                "デバイスが見つかりません。このスマホと Chromecast / Google TV / Nest スピーカーが同じ Wi-Fi にあるか確認してください。",
                "找不到裝置。請確認手機與 Chromecast / Google TV / Nest 喇叭連到同一個 Wi-Fi。");
        Nv105T.p("cast149_wifi", "Connect to Wi-Fi to cast", "Sambungkan ke Wi-Fi untuk transmisi", "Connectez-vous au Wi-Fi pour caster",
                "Csatlakozz Wi-Fi-hez az átküldéshez", "キャストするには Wi-Fi に接続してください", "請連上 Wi-Fi 才能投放");
        Nv105T.p("cast149_connecting", "Connecting to %s…", "Menghubungkan ke %s…", "Connexion à %s…", "Csatlakozás: %s…", "%s に接続中…", "正在連線到 %s…");
        Nv105T.p("cast149_casting", "Casting to %s", "Mentransmisikan ke %s", "Diffusion sur %s", "Átküldés ide: %s", "%s にキャスト中", "正在投放到 %s");
        Nv105T.p("cast149_stop", "Stop casting", "Hentikan transmisi", "Arrêter la diffusion", "Átküldés leállítása", "キャストを停止", "停止投放");
        Nv105T.p("cast149_failed", "Couldn't connect to %s", "Tidak bisa terhubung ke %s", "Impossible de se connecter à %s", "Nem sikerült csatlakozni: %s",
                "%s に接続できませんでした", "無法連線到 %s");
        Nv105T.p("cast149_pin", "The certificate of %s changed. Tap it again to trust the new certificate.",
                "Sertifikat %s berubah. Ketuk lagi untuk percaya sertifikat barunya.",
                "Le certificat de %s a changé. Touchez à nouveau pour faire confiance au nouveau certificat.",
                "%s tanúsítványa megváltozott. Koppints újra az új tanúsítvány elfogadásához.",
                "%s の証明書が変わりました。もう一度タップして新しい証明書を信頼してください。",
                "%s 的憑證已變更。再點一次以信任新憑證。");
        Nv105T.p("cast149_lost", "Casting ended — paused on this phone", "Transmisi berakhir — dijeda di HP ini", "Diffusion terminée — en pause sur ce téléphone",
                "Az átküldés véget ért — szüneteltetve a telefonon", "キャスト終了 — このスマホで一時停止中", "投放已結束，已在手機上暫停");
        Nv105T.p("cast149_back", "Playing on this phone again", "Kembali diputar di HP ini", "Lecture reprise sur ce téléphone", "Újra a telefonon szól",
                "このスマホで再生を再開しました", "已改回在手機上播放");
        Nv105T.p("cast149_fmt", "The cast device can't play this file format — skipped", "Perangkat transmisi tidak bisa memutar format file ini — dilewati",
                "L’appareil ne lit pas ce format — titre ignoré", "Az eszköz nem tudja lejátszani ezt a formátumot — kihagyva",
                "キャスト先はこの形式を再生できません — スキップしました", "投放裝置無法播放這種格式，已略過");
        Nv105T.p("cast149_err", "The cast device couldn't play this song — skipped", "Perangkat transmisi gagal memutar lagu ini — dilewati",
                "L’appareil n’a pas pu lire ce titre — ignoré", "Az eszköz nem tudta lejátszani a dalt — kihagyva",
                "キャスト先でこの曲を再生できませんでした — スキップしました", "投放裝置無法播放這首歌，已略過");
        Nv105T.p("cast149_reach", "The cast device can't reach this phone (guest network / AP isolation?) — playing on this phone",
                "Perangkat transmisi tidak bisa menjangkau HP ini (jaringan tamu / AP isolation?) — diputar di HP ini",
                "L’appareil ne joint pas ce téléphone (réseau invité / isolation ?) — lecture sur le téléphone",
                "Az eszköz nem éri el a telefont (vendéghálózat / AP-izoláció?) — lejátszás a telefonon",
                "キャスト先がこのスマホに接続できません（ゲストネットワーク / AP 分離？）— スマホで再生します",
                "投放裝置連不到這支手機（訪客網路 / AP 隔離？），改在手機上播放");
        Nv105T.p("cast149_tv", "TV · Chromecast", "TV · Chromecast", "TV · Chromecast", "TV · Chromecast", "テレビ · Chromecast", "電視 · Chromecast");
        Nv105T.p("cast149_speaker", "Speaker", "Speaker", "Enceinte", "Hangszóró", "スピーカー", "喇叭");
        Nv105T.p("cast149_group", "Speaker group", "Grup speaker", "Groupe d’enceintes", "Hangszórócsoport", "スピーカーグループ", "喇叭群組");
        Nv105T.p("cast149_this", "This phone", "HP ini", "Ce téléphone", "Ez a telefon", "このスマホ", "這支手機");
        Nv105T.p("cast149_vol", "Volume: phone volume buttons", "Volume: tombol volume HP", "Volume : boutons du téléphone", "Hangerő: a telefon gombjai",
                "音量：スマホの音量ボタン", "音量：手機音量鍵");
    }

    static String t(String k) { return Nv105T.t(k); }

    static final Handler MAIN = new Handler(Looper.getMainLooper());

    // ================================================================== devices / discovery
    static final class Dev {
        String key, name, model, host, id;
        int port, kind;
        long seen;
    }

    static final LinkedHashMap<String, Dev> DEVS = new LinkedHashMap<String, Dev>();
    static NsdManager nsd;
    static NsdManager.DiscoveryListener dl;
    static final ArrayDeque<NsdServiceInfo> TODO = new ArrayDeque<NsdServiceInfo>();
    static boolean resolving;
    static long searchStart;
    static final List<Runnable> WATCH = new ArrayList<Runnable>();

    static void changed() {
        for (Runnable r : new ArrayList<Runnable>(WATCH)) try { r.run(); } catch (Throwable ignored) {}
        try { Nv149CastUi.refresh(); } catch (Throwable ignored) {}
    }

    static boolean searching() { return dl != null; }

    static boolean onWifi(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkCapabilities nc = cm.getNetworkCapabilities(cm.getActiveNetwork());
            return nc != null && (nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
        } catch (Throwable t) { return true; }
    }

    static void startSearch(Context c) {
        if (dl != null) return;
        try {
            nsd = (NsdManager) c.getApplicationContext().getSystemService(Context.NSD_SERVICE);
            // forget devices not seen for 2 minutes
            long now = SystemClock.uptimeMillis();
            for (java.util.Iterator<Map.Entry<String, Dev>> i = DEVS.entrySet().iterator(); i.hasNext(); )
                if (now - i.next().getValue().seen > 120000) i.remove();
            searchStart = now;
            dl = new NsdManager.DiscoveryListener() {
                public void onStartDiscoveryFailed(String s, int e) { Log.w(TAG, "discovery failed " + e); MAIN.post(new Runnable() { public void run() { dl = null; changed(); } }); }
                public void onStopDiscoveryFailed(String s, int e) {}
                public void onDiscoveryStarted(String s) {}
                public void onDiscoveryStopped(String s) {}
                public void onServiceFound(final NsdServiceInfo si) { MAIN.post(new Runnable() { public void run() { TODO.add(si); nextResolve(); } }); }
                public void onServiceLost(final NsdServiceInfo si) {
                    MAIN.post(new Runnable() { public void run() {
                        if (si.getServiceName() != null && DEVS.remove(si.getServiceName()) != null) changed();
                    } });
                }
            };
            nsd.discoverServices("_googlecast._tcp", NsdManager.PROTOCOL_DNS_SD, dl);
            changed();
            // stop on its own after 60 s (battery) unless the sheet restarts it
            MAIN.removeCallbacks(AUTO_STOP);
            MAIN.postDelayed(AUTO_STOP, 60000);
        } catch (Throwable t) { Log.w(TAG, "search", t); dl = null; }
    }

    static final Runnable AUTO_STOP = new Runnable() { public void run() { stopSearch(); } };

    static void stopSearch() {
        MAIN.removeCallbacks(AUTO_STOP);
        try { if (nsd != null && dl != null) nsd.stopServiceDiscovery(dl); } catch (Throwable ignored) {}
        dl = null;
        TODO.clear();
        changed();
    }

    @SuppressWarnings("deprecation")
    static void nextResolve() {
        if (resolving || nsd == null) return;
        final NsdServiceInfo si = TODO.poll();
        if (si == null) return;
        resolving = true;
        try {
            nsd.resolveService(si, new NsdManager.ResolveListener() {
                public void onResolveFailed(final NsdServiceInfo s, final int e) {
                    MAIN.post(new Runnable() { public void run() {
                        resolving = false;
                        if (e == NsdManager.FAILURE_ALREADY_ACTIVE && dl != null) MAIN.postDelayed(new Runnable() { public void run() { TODO.add(si); nextResolve(); } }, 300);
                        nextResolve();
                    } });
                }
                public void onServiceResolved(final NsdServiceInfo s) {
                    MAIN.post(new Runnable() { public void run() { resolving = false; adopt(s); nextResolve(); } });
                }
            });
        } catch (Throwable t) { resolving = false; Log.w(TAG, "resolve", t); }
    }

    static String txt(Map<String, byte[]> a, String k) {
        try { byte[] b = a == null ? null : a.get(k); return b == null ? null : new String(b, "UTF-8"); } catch (Throwable t) { return null; }
    }

    @SuppressWarnings("deprecation")
    static void adopt(NsdServiceInfo s) {
        try {
            InetAddress h = s.getHost();
            if (h == null || s.getPort() <= 0) return;
            Map<String, byte[]> at = s.getAttributes();
            Dev d = new Dev();
            d.key = s.getServiceName();
            d.name = Nv149CastPure.name(txt(at, "fn"), s.getServiceName());
            d.model = txt(at, "md");
            d.id = txt(at, "id");
            d.host = h.getHostAddress().replaceAll("%.*$", "");
            d.port = s.getPort();
            d.kind = Nv149CastPure.kind(d.model);
            d.seen = SystemClock.uptimeMillis();
            DEVS.put(d.key, d);
            changed();
        } catch (Throwable t) { Log.w(TAG, "adopt", t); }
    }

    static List<Dev> devices() { return new ArrayList<Dev>(DEVS.values()); }

    // ================================================================== session state (main thread)
    static final int S_NONE = 0, S_CONNECTING = 1, S_LAUNCHING = 2, S_READY = 3;
    static int state = S_NONE;
    static Nv149CastNet net;
    static Dev dev;
    static String transportId, sessionId;
    static int mediaSessionId = -1;
    static long connectAt;

    // current item
    static String curId, curUrl, castContentId;
    static long loadAt;
    static boolean loading;
    static int itemTries, failStreak;

    // receiver status
    static String castState = "IDLE";
    static long castPosMs, castStatusAt, castDurMs;
    static String pinRetryKey;   // 285: perangkat yang pin-nya berubah; ketukan berikutnya = konfirmasi ulang

    // phone mirror
    static long pendingUntil, ourSeekUntil, ourPwrUntil;
    static long lastPos = -1, lastAt;
    static boolean lastPlaying, lastPwr;
    static int lastVol = -1;
    static float savedVol = 1f;
    static boolean muted;

    static boolean active() { return state != S_NONE; }
    static boolean ready() { return state == S_READY; }
    static String devName() { return dev == null ? "" : dev.name; }

    /** UI: tap on a device row. */
    static void connect(final Dev d) {
        if (d == null) return;
        if (d.key != null && d.key.equals(pinRetryKey)) {   // 285: user ketuk lagi sesudah peringatan pin
            pinRetryKey = null;
            Nv285Pin.forget("cast", d.id != null && d.id.length() > 0 ? "id:" + d.id : d.host + ":" + d.port);
        }
        if (state != S_NONE) {
            if (dev != null && d.key.equals(dev.key)) return;
            end(true, null);
        }
        dev = d;
        state = S_CONNECTING;
        connectAt = SystemClock.uptimeMillis();
        transportId = null; sessionId = null; mediaSessionId = -1;
        curId = null; curUrl = null; castContentId = null; castState = "IDLE"; failStreak = 0;
        changed();
        final Nv149CastNet n = new Nv149CastNet(d.host, d.port, d.id, new Nv149CastNet.Listener() {
            public void onMessage(final Nv149CastPure.Msg m, final JSONObject j) { MAIN.post(new Runnable() { public void run() { onMsg(m, j); } }); }
            public void onClosed(final String why) { MAIN.post(new Runnable() { public void run() { onClosedNet(why); } }); }
        });
        net = n;
        new Thread(new Runnable() { public void run() {
            try {
                n.connect();
                n.send("sender-0", "receiver-0", Nv149CastPure.NS_CONN, new JSONObject().put("type", "CONNECT").put("origin", new JSONObject()));
                n.send("sender-0", "receiver-0", Nv149CastPure.NS_RECV, new JSONObject().put("type", "LAUNCH").put("appId", Nv149CastPure.APP_DEFAULT).put("requestId", n.nextId()));
                MAIN.post(new Runnable() { public void run() { if (net == n && state == S_CONNECTING) { state = S_LAUNCHING; changed(); } } });
            } catch (Throwable t) {
                Log.w(TAG, "connect " + t);
                MAIN.post(new Runnable() { public void run() { if (net == n) fail(); } });
            }
        } }, "nv149-cast-connect").start();
        MAIN.removeCallbacks(CONNECT_TIMEOUT);
        MAIN.postDelayed(CONNECT_TIMEOUT, 20000);
        kick();
    }

    static final Runnable CONNECT_TIMEOUT = new Runnable() { public void run() { if (state == S_CONNECTING || state == S_LAUNCHING) fail(); } };

    static void fail() {
        String n = devName();
        boolean pin = net != null && net.pinMismatch && dev != null;
        if (pin) pinRetryKey = dev.key;
        end(true, null);
        NvUtil.toast(t(pin ? "cast149_pin" : "cast149_failed").replace("%s", n));
    }

    static void onClosedNet(String why) {
        if (net == null) return;
        if (state == S_CONNECTING || state == S_LAUNCHING) { fail(); return; }
        end(false, t("cast149_lost"));
    }

    // ------------------------------------------------------------------ messages
    static void onMsg(Nv149CastPure.Msg m, JSONObject j) {
        if (net == null) return;
        String type = j.optString("type");
        if (Nv149CastPure.NS_RECV.equals(m.ns)) {
            if ("RECEIVER_STATUS".equals(type)) receiverStatus(j.optJSONObject("status"));
            else if ("LAUNCH_ERROR".equals(type)) fail();
        } else if (Nv149CastPure.NS_MEDIA.equals(m.ns)) {
            if ("MEDIA_STATUS".equals(type)) mediaStatus(j.optJSONArray("status"));
            else if ("LOAD_FAILED".equals(type) || "LOAD_CANCELLED".equals(type) || "INVALID_REQUEST".equals(type)) {
                if (!"LOAD_CANCELLED".equals(type)) itemError();
            }
        } else if (Nv149CastPure.NS_CONN.equals(m.ns) && "CLOSE".equals(type)) {
            if (transportId != null && transportId.equals(m.src)) end(false, t("cast149_lost"));
        }
    }

    static void receiverStatus(JSONObject st) {
        if (st == null) return;
        JSONArray apps = st.optJSONArray("applications");
        JSONObject app = null;
        if (apps != null) for (int i = 0; i < apps.length(); i++) {
            JSONObject a = apps.optJSONObject(i);
            if (a != null && Nv149CastPure.APP_DEFAULT.equals(a.optString("appId"))) app = a;
        }
        if (state == S_LAUNCHING || state == S_CONNECTING) {
            if (app == null) return;
            transportId = app.optString("transportId", null);
            sessionId = app.optString("sessionId", null);
            if (transportId == null) return;
            net.send("sender-0", transportId, Nv149CastPure.NS_CONN, json("type", "CONNECT"));
            InetAddress loc = net.local();
            if (loc == null || Nv149CastHttp.start(loc) == null) { fail(); return; }
            MAIN.removeCallbacks(CONNECT_TIMEOUT);
            state = S_READY;
            locks(true);
            notif(true);
            lastPos = -1; lastVol = -1;
            ExoPlayerImpl p = Nv119Menu.player();
            lastPwr = p != null && p.getPlayWhenReady();
            changed();
            kick();
        } else if (state == S_READY) {
            if (app == null || (sessionId != null && !sessionId.equals(app.optString("sessionId")))) end(false, t("cast149_lost"));
        }
    }

    static void mediaStatus(JSONArray arr) {
        JSONObject s = arr != null && arr.length() > 0 ? arr.optJSONObject(0) : null;
        if (s == null) return;
        mediaSessionId = s.optInt("mediaSessionId", mediaSessionId);
        JSONObject media = s.optJSONObject("media");
        if (media != null) {
            castContentId = media.optString("contentId", castContentId);
            double d = media.optDouble("duration", -1);
            if (d > 0) castDurMs = (long) (d * 1000);
        }
        castState = s.optString("playerState", castState);
        castPosMs = (long) (s.optDouble("currentTime", 0) * 1000);
        castStatusAt = SystemClock.uptimeMillis();
        if ("PLAYING".equals(castState) && curUrl != null && curUrl.equals(castContentId)) { failStreak = 0; itemTries = 0; }
        if ("IDLE".equals(castState) && "ERROR".equals(s.optString("idleReason")) && curUrl != null && curUrl.equals(castContentId)) itemError();
        // 1.13 vc50: phone output is off, so the TV finishing the song advances the phone queue (if the phone clock hasn't yet)
        if ("IDLE".equals(castState) && "FINISHED".equals(s.optString("idleReason")) && curUrl != null && curUrl.equals(castContentId)) {
            ExoPlayerImpl fp = Nv119Menu.player();
            if (fp != null && curId != null && curId.equals(curMediaId(fp))) skipOnPhone();
        }
        changed();
    }

    /** Receiver couldn't play the current item: retry once, then skip on the phone (mirror follows); 3 songs in a row -> phone. */
    static void itemError() {
        if (state != S_READY || curId == null) return;
        if (++itemTries <= 1) { String id = curId; curId = null; Log.i(TAG, "retry load " + id); return; }   // tick reloads
        itemTries = 0;
        if (++failStreak >= 3) { end(true, t("cast149_reach")); return; }
        NvUtil.toast(t("cast149_err"));
        skipOnPhone();
    }

    static void skipOnPhone() {
        try {
            ExoPlayerImpl p = Nv119Menu.player();
            if (p != null && p.getCurrentMediaItemIndex() + 1 < p.getMediaItemCount()) { ourSeekUntil = SystemClock.uptimeMillis() + 1500; p.seekTo(p.getCurrentMediaItemIndex() + 1, 0L); }
        } catch (Throwable t) { Log.w(TAG, "skip", t); }
    }

    static JSONObject json(String k, Object v) { try { return new JSONObject().put(k, v); } catch (Throwable t) { return new JSONObject(); } }

    static void media(JSONObject o) {
        if (net == null || transportId == null) return;
        try {
            o.put("requestId", net.nextId());
            if (mediaSessionId >= 0 && !o.has("mediaSessionId") && !"LOAD".equals(o.optString("type"))) o.put("mediaSessionId", mediaSessionId);
        } catch (Throwable ignored) {}
        net.send("sender-0", transportId, Nv149CastPure.NS_MEDIA, o);
    }

    // ------------------------------------------------------------------ load current song
    static void load(ExoPlayerImpl p) {
        MediaItem mi = p.getCurrentMediaItem();
        if (mi == null || mi.localConfiguration == null) return;
        final String id = mi.mediaId;
        String uri = String.valueOf(mi.localConfiguration.uri);
        String key = mi.localConfiguration.customCacheKey != null ? mi.localConfiguration.customCacheKey : id;
        final Nv149CastHttp.Item it = new Nv149CastHttp.Item(id, uri, key);
        String title = "", artist = "", album = null, cover = null;
        int durS = 0;
        try {
            MusicService s = Nv119Menu.service();
            MediaMetadata md = s == null ? null : (MediaMetadata) s.currentMediaMetadata.getValue();
            if (md != null && id.equals(md.id)) {
                title = md.title == null ? "" : md.title;
                artist = Nv119Menu.artists(md);
                album = md.album != null ? md.album.title : null;
                cover = md.thumbnailUrl;
                durS = md.duration;
            } else if (mi.mediaMetadata != null) {
                title = mi.mediaMetadata.title == null ? "" : String.valueOf(mi.mediaMetadata.title);
                artist = mi.mediaMetadata.artist == null ? "" : String.valueOf(mi.mediaMetadata.artist);
            }
        } catch (Throwable t) { Log.w(TAG, "meta", t); }
        curId = id;
        curUrl = null;
        loading = true;
        loadAt = SystemClock.uptimeMillis();
        final String fTitle = title, fArtist = artist, fAlbum = album, fCover = cover;
        final int fDur = durS;
        new Thread(new Runnable() { public void run() {
            final String mime = Nv149CastHttp.probe(it);
            MAIN.post(new Runnable() { public void run() { loaded(it, mime, fTitle, fArtist, fAlbum, fCover, fDur); } });
        } }, "nv149-cast-probe").start();
        mute(p, true);
    }

    static void loaded(Nv149CastHttp.Item it, String mime, String title, String artist, String album, String cover, int durS) {
        if (state != S_READY || !it.id.equals(curId)) return;
        loading = false;
        if (mime == null) { itemError(); return; }
        if (!Nv149CastPure.castable(mime)) { NvUtil.toast(t("cast149_fmt")); itemTries = 0; skipOnPhone(); return; }
        String url = Nv149CastHttp.url(it);
        if (url == null) { end(true, t("cast149_lost")); return; }
        curUrl = url;
        ExoPlayerImpl p = Nv119Menu.player();
        long pos = p != null && it.id.equals(curMediaId(p)) ? Math.max(0, p.getCurrentPosition()) : 0;
        boolean play = p == null || p.getPlayWhenReady();
        try {
            JSONObject md = new JSONObject().put("metadataType", 3).put("title", title).put("artist", artist);
            if (album != null) md.put("albumName", album);
            if (cover != null && cover.startsWith("http")) md.put("images", new JSONArray().put(new JSONObject().put("url", cover)));
            JSONObject m = new JSONObject().put("contentId", url).put("contentUrl", url).put("streamType", "BUFFERED").put("contentType", mime).put("metadata", md);
            if (durS > 0) m.put("duration", durS);
            JSONObject o = new JSONObject().put("type", "LOAD").put("media", m).put("autoplay", play).put("currentTime", pos / 1000.0);
            if (sessionId != null) o.put("sessionId", sessionId);
            media(o);
            loadAt = SystemClock.uptimeMillis();
            pendingUntil = loadAt + 4000;
            castContentId = null;
            notif(true);
        } catch (Throwable t) { Log.w(TAG, "load", t); }
    }

    static String curMediaId(ExoPlayerImpl p) {
        try { MediaItem mi = p.getCurrentMediaItem(); return mi == null ? null : mi.mediaId; } catch (Throwable t) { return null; }
    }

    // ------------------------------------------------------------------ mute
    static float userVol() {
        try {
            MusicService s = Nv119Menu.service();
            Object v = s != null && s.playerVolume != null ? s.playerVolume.getValue() : null;
            if (v instanceof Float) return Math.max(0f, Math.min(1f, (Float) v));
        } catch (Throwable ignored) {}
        return savedVol > 0f ? savedVol : 1f;
    }

    /**
     * 1.13 vc50 (Nova 2026-12-11 16:30: "HP harus pause, bukan mute"): while casting the phone produces NO output at all.
     * Instead of volume 0 the phone player's AUDIO + VIDEO track types are disabled (TrackSelectionParameters).
     * With no enabled renderer ExoPlayer stops loading/decoding (ProgressiveMediaPeriod cancels its loader when no track is
     * selected) and only runs its standalone clock, so: no sound, no decoding, no stream download (only the small header
     * read when an item is prepared), but the queue/position/play state stay alive and every existing control
     * (player UI, mini player, notification, lock screen, Dynamic Island, headset) keeps driving the TV via the mirror.
     * on=false restores exactly the track types that were enabled before casting (sound back at the same position).
     */
    static boolean outWasAudioDisabled, outWasVideoDisabled;
    static void mute(ExoPlayerImpl p, boolean on) {
        try {
            if (p == null) return;
            TrackSelectionParameters cur = p.getTrackSelectionParameters();
            boolean a = cur.disabledTrackTypes.contains(Integer.valueOf(1)), v = cur.disabledTrackTypes.contains(Integer.valueOf(2));
            if (on) {
                if (!muted) { outWasAudioDisabled = a; outWasVideoDisabled = v; muted = true; Log.i(TAG, "phone output off (tracks disabled)"); }
                if (!a || !v) {
                    TrackSelectionParameters$Builder b = cur.buildUpon();
                    b.disabledTrackTypes.add(Integer.valueOf(1));
                    b.disabledTrackTypes.add(Integer.valueOf(2));
                    p.setTrackSelectionParameters(b.build());
                }
            } else if (muted) {
                muted = false;
                TrackSelectionParameters$Builder b = cur.buildUpon();
                if (!outWasAudioDisabled) b.disabledTrackTypes.remove(Integer.valueOf(1));
                if (!outWasVideoDisabled) b.disabledTrackTypes.remove(Integer.valueOf(2));
                p.setTrackSelectionParameters(b.build());
                Log.i(TAG, "phone output restored");
            }
        } catch (Throwable t) { Log.w(TAG, "output", t); }
    }

    // ------------------------------------------------------------------ mirror loop (main thread)
    static volatile boolean looping;
    static void kick() { MAIN.removeCallbacks(LOOP); looping = true; MAIN.post(LOOP); }

    static final Runnable LOOP = new Runnable() {
        public void run() {
            if (state == S_NONE) { looping = false; return; }
            try { tick(); } catch (Throwable t) { Log.w(TAG, "tick", t); }
            MAIN.postDelayed(this, 250);
        }
    };

    static void tick() {
        if (state != S_READY) return;
        ExoPlayerImpl p = Nv119Menu.player();
        if (p == null) return;
        long now = SystemClock.uptimeMillis();
        String id = curMediaId(p);
        if (curId != null || loading) mute(p, true);
        if (id != null && !id.equals(curId)) { lastPos = -1; load(p); return; }
        if (curUrl == null) return;   // probing
        boolean pwr = p.getPlayWhenReady();
        long pos = Math.max(0, p.getCurrentPosition());
        int ps = p.getPlaybackState();
        boolean playing = pwr && ps == 3;
        // phone -> receiver: play / pause
        if (pwr != lastPwr) {
            if (now > ourPwrUntil) { media(json("type", pwr ? "PLAY" : "PAUSE")); pendingUntil = now + 2500; castState = pwr ? "PLAYING" : "PAUSED"; castPosMs = pos; castStatusAt = now; }
            lastPwr = pwr;
        }
        // phone -> receiver: seek
        if (now > ourSeekUntil && Nv149CastPure.userSeek(lastPos, lastAt, lastPlaying, pos, now, 2000)) {
            try { media(new JSONObject().put("type", "SEEK").put("currentTime", pos / 1000.0)); } catch (Throwable ignored) {}
            pendingUntil = now + 3000;
            castPosMs = pos; castStatusAt = now;
        }
        boolean same = curUrl.equals(castContentId);
        if (now > pendingUntil && same) {
            if ("PLAYING".equals(castState)) {
                // receiver is the clock
                long cp = Nv149CastPure.castPos(castPosMs, castStatusAt, true, now, castDurMs);
                // not while the phone is still buffering (would re-seek forever)
                if (ps == 3 && Nv149CastPure.needSync(pos, cp, 2500)) { ourSeekUntil = now + 1500; p.seekTo(cp); pos = cp; }
                if (!pwr) { ourPwrUntil = now + 1500; lastPwr = true; p.play(); }          // resumed from the TV / Google Home
            } else if ("PAUSED".equals(castState) && pwr) { ourPwrUntil = now + 1500; lastPwr = false; p.pause(); }
        }
        // volume keys / vinyl slider -> receiver volume
        try {
            AudioManager am = (AudioManager) NvCtx.ctx().getSystemService(Context.AUDIO_SERVICE);
            int v = am.getStreamVolume(AudioManager.STREAM_MUSIC), mx = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            if (lastVol >= 0 && v != lastVol)
                net.send("sender-0", "receiver-0", Nv149CastPure.NS_RECV, new JSONObject().put("type", "SET_VOLUME").put("requestId", net.nextId())
                        .put("volume", new JSONObject().put("level", Nv149CastPure.level(v, mx))));
            lastVol = v;
        } catch (Throwable ignored) {}
        lastPos = pos; lastAt = now; lastPlaying = playing;
    }

    // ------------------------------------------------------------------ end
    /** resume = true: user stopped (phone continues at the same position, sound back); false: lost -> phone paused. */
    static void end(boolean resume, String toast) {
        final Nv149CastNet n = net;
        final String tid = sessionId;
        boolean wasReady = state == S_READY;
        net = null;
        state = S_NONE;
        MAIN.removeCallbacks(CONNECT_TIMEOUT);
        ExoPlayerImpl p = Nv119Menu.player();
        try {
            if (p != null && wasReady && curUrl != null && curUrl.equals(castContentId) && "PLAYING".equals(castState)) {
                long cp = Nv149CastPure.castPos(castPosMs, castStatusAt, true, SystemClock.uptimeMillis(), castDurMs);
                if (Math.abs(cp - p.getCurrentPosition()) > 1500) p.seekTo(cp);
            }
            if (p != null && !resume) p.pause();
        } catch (Throwable t) { Log.w(TAG, "end pos", t); }
        mute(p, false);
        if (n != null) new Thread(new Runnable() { public void run() {
            try { if (tid != null) n.send("sender-0", "receiver-0", Nv149CastPure.NS_RECV, new JSONObject().put("type", "STOP").put("sessionId", tid).put("requestId", n.nextId())); Thread.sleep(300); } catch (Throwable ignored) {}
            n.close("user");
        } }).start();
        Nv149CastHttp.stop();
        locks(false);
        notif(false);
        curId = null; curUrl = null; castContentId = null; transportId = null; sessionId = null; mediaSessionId = -1; loading = false;
        dev = null;
        if (toast != null) NvUtil.toast(toast);
        changed();
    }

    /** UI "Hentikan transmisi". */
    static void stop() { if (state != S_NONE) end(true, state == S_READY ? t("cast149_back") : null); }

    // ------------------------------------------------------------------ wake / wifi locks
    static PowerManager.WakeLock wl;
    static WifiManager.WifiLock wfl;

    @SuppressWarnings("deprecation")
    static void locks(boolean on) {
        try {
            Context c = NvCtx.ctx().getApplicationContext();
            if (on) {
                if (wl == null) { wl = ((PowerManager) c.getSystemService(Context.POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NovarioN:cast"); wl.setReferenceCounted(false); }
                wl.acquire(6 * 3600 * 1000L);
                if (wfl == null) { wfl = ((WifiManager) c.getSystemService(Context.WIFI_SERVICE)).createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "NovarioN:cast"); wfl.setReferenceCounted(false); }
                wfl.acquire();
            } else {
                if (wl != null && wl.isHeld()) wl.release();
                if (wfl != null && wfl.isHeld()) wfl.release();
            }
        } catch (Throwable t) { Log.w(TAG, "locks " + t); }
    }

    // ------------------------------------------------------------------ "Mentransmisikan ke …" notification with Stop
    static final String CH = "nv149_cast", ACT_STOP = "com.NovarioN.app.nv149.CAST_STOP";
    static final int NID = 149011;
    static BroadcastReceiver rx;

    static void notif(boolean on) {
        try {
            Context c = NvCtx.ctx().getApplicationContext();
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (!on) { nm.cancel(NID); return; }
            if (rx == null) {
                rx = new BroadcastReceiver() { public void onReceive(Context cc, Intent i) { MAIN.post(new Runnable() { public void run() { stop(); } }); } };
                IntentFilter f = new IntentFilter(ACT_STOP);
                if (Build.VERSION.SDK_INT >= 33) c.registerReceiver(rx, f, 4 /* RECEIVER_NOT_EXPORTED */);
                else c.registerReceiver(rx, f, c.getPackageName() + ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION", null);
            }
            if (nm.getNotificationChannel(CH) == null) {
                NotificationChannel ch = new NotificationChannel(CH, t("cast149_title"), NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
            int icon = c.getResources().getIdentifier("cast_connected", "drawable", c.getPackageName());
            if (icon == 0) icon = c.getApplicationInfo().icon;
            PendingIntent stopPi = PendingIntent.getBroadcast(c, 1491, new Intent(ACT_STOP).setPackage(c.getPackageName()),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Intent open = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
            if (open != null) open.putExtra("nv152_norestore", true);   // 1.23 C6
            PendingIntent openPi = open == null ? null : PendingIntent.getActivity(c, 1492, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            String song = "";
            try { MusicService s = Nv119Menu.service(); MediaMetadata md = s == null ? null : (MediaMetadata) s.currentMediaMetadata.getValue(); if (md != null && md.title != null) song = md.title; } catch (Throwable ignored) {}
            Notification.Builder b = new Notification.Builder(c, CH)
                    .setSmallIcon(icon)
                    .setContentTitle(t("cast149_casting").replace("%s", devName()))
                    .setContentText(song)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setShowWhen(false)
                    .addAction(new Notification.Action.Builder(null, t("cast149_stop"), stopPi).build());
            if (openPi != null) b.setContentIntent(openPi);
            nm.notify(NID, b.build());
        } catch (Throwable t) { Log.w(TAG, "notif " + t); }
    }

    // ================================================================== smali hook (player Queue composable)
    /** smali hook, first line of QueueKt.Queue-TBEEUPw (runs while the player UI composes). Cheap, never throws. */
    public static void ui() {
        try { Nv149CastUi.kick(); } catch (Throwable ignored) {}
    }
}
