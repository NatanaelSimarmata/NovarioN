package com.novarion.app.nv;

import android.content.Context;
import android.util.Log;
import com.novarion.app.nv.Nv140CoreChan.*;
import com.novarion.app.nv.Nv140Yt.*;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.json.JSONObject;

/** 1.04 vc41 worker "chan": Android side of the channel data. Transport = Nv140YtApi.call (same signed-in WEB
 *  session, cookie + SAPISIDHASH, visitorData, client version as every other YouTube-mode call). Blocking: call off
 *  the main thread. Never throws; failed results carry Indonesian text from the core strings. */
final class Nv140ChApi {
    private Nv140ChApi() {}

    static final String TAG = "NvCh141";
    /** Channel info cache (tab params, about) for this process; header is re-read on every page open. */
    static final Map<String, Info> CACHE = new ConcurrentHashMap<String, Info>();

    static Tx tx(final Context c, final boolean auth) {
        return new Tx() { public JSONObject call(String ep, JSONObject body) throws TxErr {
            Nv140YtApi.Call k = Nv140YtApi.call(c, ep, body, auth);
            if (k.j == null) throw new TxErr(k.code == null ? "net" : k.code, k.err);
            return k.j;
        }};
    }

    static <T> Res<T> fix(Res<T> r) {
        if (r == null) return Res.err("parse", Nv105T.t("yc140_parse"));
        if (!r.ok && (r.err == null || r.err.length() == 0)) r.err = Nv105T.t("yc140_parse");
        return r;
    }

    static Res<Info> info(Context c, String channelId) {
        try {
            Res<Info> r = fix(Nv140CoreChan.info(tx(c, false), channelId));
            if (r.ok && r.v != null) {
                CACHE.put(channelId, r.v);
                if (r.v.ch.id != null) CACHE.put(r.v.ch.id, r.v);
            }
            return r;
        } catch (Throwable t) { Log.w(TAG, "info", t); return fix(null); }
    }

    static Res<ChPage> tab(Context c, Info in, String key, String cont, String query) {
        try { return fix(Nv140CoreChan.tab(tx(c, false), in, key, cont, query)); }
        catch (Throwable t) { Log.w(TAG, "tab " + key, t); return fix(null); }
    }

    static Res<Info> about(Context c, Info in) {
        try { return fix(Nv140CoreChan.about(tx(c, false), in)); }
        catch (Throwable t) { Log.w(TAG, "about", t); return fix(null); }
    }

    static Res<Boolean> notif(Context c, String params) {
        try { return fix(Nv140CoreChan.notif(tx(c, true), params)); }
        catch (Throwable t) { Log.w(TAG, "notif", t); return fix(null); }
    }

    /** Playlist page items (VL + playlist id), same parser as Tonton nanti. */
    static Res<Page<Video>> playlist(Context c, String playlistId, String cont) {
        try { return Nv140YtApi.browseVideos(c, playlistId.startsWith("VL") ? playlistId : "VL" + playlistId, null, cont, false); }
        catch (Throwable t) { Log.w(TAG, "playlist", t); return fix(null); }
    }
}
