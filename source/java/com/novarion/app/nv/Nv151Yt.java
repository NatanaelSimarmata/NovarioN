package com.novarion.app.nv;

import com.metrolist.innertubex.extraction.strategy.ClientSelectionRequest;
import com.metrolist.innertubex.extraction.strategy.ClientSelectionResult;
import com.metrolist.innertubex.extraction.strategy.PlaybackClientCatalog;
import com.metrolist.innertubex.extraction.strategy.PlaybackClientManifest;
import com.metrolist.innertubex.extraction.strategy.SelectedClient;
import com.metrolist.music.utils.InnerTubeXPlayer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * 1.22 vc22 (worker yt) — YouTube fallback paths (Nova F2). Hooks (patch151_yt.py), all wrapped so any error falls back
 * to Metrolist's original behaviour:
 *  (a) PlayerClientDirector.fetchPlayerResponses: after ClientSelectionRequest is built -> req(); after selectClients -> order()
 *      = audio requests try the client that last worked first, demoted (repeatedly rejected) clients last. Video requests untouched.
 *  (b) InnerTubeXPlayer.extractOnce: when a playable audio stream was extracted -> ok(profileId, clientName).
 *  (c) InnerTubeXPlayer.markStreamClientFailed (stream URL rejected 401/403/410) -> fail(videoId, clientName).
 *  (d) InnerTubeXPlayer.rescueWithDirectClients: RESCUE_PROFILES -> rescue() = originals + extra direct clients, time-boxed.
 * All members called from smali are PUBLIC (qa150 access_check).
 */
public final class Nv151Yt {
    private Nv151Yt() {}

    /** Extra rescue profiles (manifest ids of Metrolist's own catalog; non-BROKEN, direct transport, no login). */
    public static final String[] EXTRA_RESCUE = {"MWEB", "IOS_MUSIC", "ANDROID_PRODUCER", "ANDROID_KIDS"};

    static final Nv151YtPure P = new Nv151YtPure();
    static final Nv151YtPure.Clock CLOCK = new Nv151YtPure.Clock() {
        @Override public long now() { return System.currentTimeMillis(); }
    };
    private static final ThreadLocal<Boolean> WANT_VIDEO = new ThreadLocal<>();

    private static void log(String s) {
        try { android.util.Log.i("NovarioN", "151 yt " + s); } catch (Throwable ignored) {}
    }

    /** (a1) Remember whether this selection is for video (YouTube mode) — then order() leaves it alone. */
    public static void req(ClientSelectionRequest r) {
        try {
            boolean v = r != null && r.hints != null && r.hints.wantVideo;
            WANT_VIDEO.set(v ? Boolean.TRUE : Boolean.FALSE);
        } catch (Throwable t) { WANT_VIDEO.remove(); }
    }

    /** (a2) Reorder candidates (never removes any). Returns the original object on any doubt. */
    public static ClientSelectionResult order(ClientSelectionResult r) {
        Boolean v = WANT_VIDEO.get();
        WANT_VIDEO.remove();
        if (r == null || Boolean.TRUE.equals(v)) return r;
        try {
            List<?> c = r.candidates;
            if (c == null || c.size() < 2) return r;
            int n = c.size();
            String[] ids = new String[n], cl = new String[n];
            for (int i = 0; i < n; i++) {
                SelectedClient s = (SelectedClient) c.get(i);
                ids[i] = s.manifest != null ? s.manifest.id : null;
                cl[i] = s.client != null ? s.client.clientName : null;
            }
            int[] p = P.order(ids, cl, CLOCK.now());
            if (Nv151YtPure.identity(p)) return r;
            ArrayList<Object> out = new ArrayList<>(n);
            for (int i = 0; i < n; i++) out.add(c.get(p[i]));
            log("order first=" + ids[p[0]] + " (was " + ids[0] + ")");
            return new ClientSelectionResult(out, r.rejected);
        } catch (Throwable t) {
            return r;
        }
    }

    /** (b) A playable audio stream was extracted with this profile/client. */
    public static void ok(String profileId, String clientName) {
        try { P.ok(profileId, clientName); } catch (Throwable ignored) {}
    }

    /** (c) Metrolist marked this client's stream URL as rejected for this song. */
    public static void fail(String videoId, String clientName) {
        try { P.fail(videoId, clientName, CLOCK.now()); log("fail " + clientName); } catch (Throwable ignored) {}
    }

    /** (d) Rescue profile list used by InnerTubeXPlayer.rescueWithDirectClients (only iterated). */
    public static List rescue() {
        List orig = InnerTubeXPlayer.RESCUE_PROFILES;
        try {
            HashMap<String, String> clientOf = new HashMap<>();
            ArrayList<String> extras = new ArrayList<>();
            if (orig != null) for (Object o : orig) addClient(clientOf, String.valueOf(o));
            for (String id : EXTRA_RESCUE) if (addClient(clientOf, id)) extras.add(id);
            @SuppressWarnings("unchecked") List<String> o2 = (List<String>) orig;
            return P.rescue(o2, extras.toArray(new String[0]), clientOf, CLOCK);
        } catch (Throwable t) {
            return orig;
        }
    }

    private static boolean addClient(HashMap<String, String> m, String id) {
        try {
            PlaybackClientManifest mf = PlaybackClientCatalog.findManifest(id);
            if (mf == null) return false;
            if (mf.client != null) m.put(id, mf.client.clientName);
            return true;
        } catch (Throwable t) { return false; }
    }
}
