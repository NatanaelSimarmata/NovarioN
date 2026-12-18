package com.novarion.app.nv;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.GapComposer;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.02 vc39 (worker social), tasks 3 + 4: real profile photos in Dengar Bersama.
 *  - Peer data: public profiles/{id} (name, avatar 96 px JPEG, frame "gold", award "wh"/"l" from rules 1.23).
 *    Cached in memory 5 min (fail: 2 min), one GET per person, masked to the 4 fields (free Spark).
 *  - LT username -> NovarioN id: ltchat/{room}/members (u, lt). Every vc39 app in a room writes its own member
 *    doc (Nv132Chat.tick auto-join), so the list works without opening the chat. Cached 60 s per room.
 *  - Face: View drawing photo / White Holes animation / first letter + Ultimate Supporter gold frame.
 *    Self = local data (instant). Others = cache, invalidated when the lookup arrives.
 *  - Compose hook: ListenTogetherScreenKt.UserAvatar's 56 dp circle Surface is replaced by circle() (AndroidView,
 *    same modifier, one replace group, always the same structure). The crown Surface stays untouched.
 */
public final class Nv139Peer {
    private Nv139Peer() {}

    static final String TAG = NvCtx.TAG;
    static final ExecutorService EX = Executors.newSingleThreadExecutor();
    static final long TTL = 5 * 60000L, FAIL_TTL = 2 * 60000L, MEM_TTL = 60000L;

    // ================================================================== peer cache
    static final class Peer {
        String id, name; Bitmap bmp; boolean gold, award, letter; long at; boolean ok;
    }

    static final Map<String, Peer> PEERS = new HashMap<String, Peer>();
    static final Map<String, Long> LOADING = new HashMap<String, Long>();
    static final CopyOnWriteArrayList<WeakReference<View>> VIEWS = new CopyOnWriteArrayList<WeakReference<View>>();

    static void changed() {
        for (WeakReference<View> w : VIEWS) { View v = w.get(); if (v == null) VIEWS.remove(w); else v.postInvalidate(); }
    }

    /** Cached peer or null; starts a background lookup when missing/stale. Main thread safe. */
    static Peer peer(final String id) {
        if (id == null || id.length() == 0) return null;
        long now = System.currentTimeMillis();
        Peer p;
        synchronized (PEERS) {
            p = PEERS.get(id);
            boolean stale = p == null || now - p.at > (p.ok ? TTL : FAIL_TTL);
            Long l = LOADING.get(id);
            if (!stale || (l != null && now - l < 30000L)) return p;
            LOADING.put(id, now);
        }
        EX.execute(new Runnable() { public void run() {
            Peer n = new Peer(); n.id = id; n.at = System.currentTimeMillis();
            try {
                String u = Nv132Chat.FS() + "/profiles/" + id + "?mask.fieldPaths=name&mask.fieldPaths=avatar&mask.fieldPaths=frame&mask.fieldPaths=award";
                Nv132Chat.Res r = Nv132Chat.req("GET", u, null);
                if (r.code < 300) {
                    JSONObject d = r.obj();
                    n.name = Nv112Friends.fs(d, "name");
                    String av = Nv112Friends.fs(d, "avatar");
                    if (av != null && av.length() > 0) {
                        byte[] b = Base64.decode(av, Base64.DEFAULT);
                        n.bmp = BitmapFactory.decodeByteArray(b, 0, b.length);
                    }
                    n.gold = "gold".equals(Nv112Friends.fs(d, "frame"));
                    String aw = Nv112Friends.fs(d, "award");
                    n.award = "wh".equals(aw);
                    n.letter = "l".equals(aw);
                    n.ok = true;
                } else if (r.code == 404) n.ok = true;   // no profile: letter
            } catch (Throwable t) { Log.w(TAG, "139 peer " + t); }
            synchronized (PEERS) { Peer old = PEERS.get(id); if (n.ok || old == null) PEERS.put(id, n); else old.at = n.at; LOADING.remove(id); }
            NvUtil.MAIN.post(new Runnable() { public void run() { changed(); } });
        }});
        return p;
    }

    // ================================================================== LT username -> NovarioN id (room members)
    static String memRoom; static long memAt, memTry;
    static final Map<String, String> MEM = new HashMap<String, String>();

    static String norm(String s) { return s == null ? "" : s.trim().toLowerCase(Locale.ROOT); }

    static String idForLt(String lt) {
        final String room = Nv132Chat.roomLoose();
        if (room == null || lt == null) return null;
        String id; long now = System.currentTimeMillis();
        synchronized (MEM) {
            if (!room.equals(memRoom)) { memRoom = room; MEM.clear(); memAt = 0; memTry = 0; }
            id = MEM.get(norm(lt));
            boolean stale = now - memAt > (id == null ? 20000L : MEM_TTL);
            if (!stale || now - memTry < 15000L) return id;
            memTry = now;
        }
        EX.execute(new Runnable() { public void run() {
            try {
                if (NvFb.disabled()) return;
                String rk = Nv132Chat.key(room);
                Nv132Chat.Res r = Nv132Chat.req("GET", Nv132Chat.FS() + Nv132Chat.roomPath(rk) + "/members?pageSize=100&mask.fieldPaths=u&mask.fieldPaths=lt", null);
                if (r.code >= 300) return;   // not joined yet / rules: letters stay
                JSONArray a = r.obj().optJSONArray("documents");
                Map<String, String> m = new HashMap<String, String>();
                if (a != null) for (int i = 0; i < a.length(); i++) {
                    JSONObject d = a.optJSONObject(i);
                    String u = Nv112Friends.fs(d, "u"), l = Nv112Friends.fs(d, "lt");
                    if (u != null && u.length() > 0 && l != null && l.length() > 0) m.put(norm(l), u);
                }
                synchronized (MEM) { if (room.equals(memRoom)) { MEM.clear(); MEM.putAll(m); memAt = System.currentTimeMillis(); } }
                NvUtil.MAIN.post(new Runnable() { public void run() { changed(); } });
            } catch (Throwable t) { Log.w(TAG, "139 members " + t); }
        }});
        return id;
    }

    // ================================================================== profile field (Nv112Friends.publish)
    static volatile long awardDeniedAt;

    /** 'award': "wh" = White Holes owned + applied, "l" = letter only. Not sent otherwise (rules 1.22 key list). */
    static void awardField(JSONObject f) throws Exception {
        if (System.currentTimeMillis() - awardDeniedAt < 30 * 60000L) return;   // rules 1.23 not published yet
        String v = null;
        try { if (Nv134.awardOn()) v = "wh"; else if (Nv134.letterOnly()) v = "l"; } catch (Throwable ignored) {}
        if (v != null) f.put("award", Nv112Friends.sv(v));
    }

    // ================================================================== the face view
    static final class Face extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF fr = new RectF(), ho = new RectF();
        Bitmap shBmp; BitmapShader shCache; float shCx, shCy, shR = -1f;   // r19-perf
        final Rect bb = new Rect();   // r19-perf: was a new Rect per letter draw
        boolean self;          // own account: local photo / award / frame
        String id;             // other user: NovarioN id (chat) ...
        String lt;             // ... or LT username (connected list)
        String label;          // for the first letter
        int bg = 0;            // letter background (0 = accent)
        float circleDp;        // unframed circle diameter (0 = fill)

        Face(Context c) {
            super(c);
            if (VIEWS.size() > 150) for (WeakReference<View> w : VIEWS) if (w.get() == null) VIEWS.remove(w);
            VIEWS.add(new WeakReference<View>(this));
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTypeface(Typeface.DEFAULT_BOLD);
        }

        @Override protected void onDraw(Canvas cv) {
            try { draw0(cv); } catch (Throwable t) { Log.w(TAG, "139 face", t); }
        }

        void draw0(Canvas cv) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            Bitmap b = null; boolean gold = false, award = false;
            String nm = label;
            if (self) {
                try { award = Nv134.awardOn(); } catch (Throwable ignored) {}
                try { gold = Nv113.frameOn(); } catch (Throwable ignored) {}
                boolean lo = false; try { lo = Nv134.letterOnly(); } catch (Throwable ignored) {}
                if (!award && !lo) b = Nv112.avatar(getContext());
                if (nm == null) nm = Nv112.name();
            } else {
                String pid = id != null ? id : idForLt(lt);
                Peer pe = peer(pid);
                if (pe != null) {
                    gold = pe.gold; award = pe.award;
                    if (!pe.award && !pe.letter) b = pe.bmp;
                    if (nm == null) nm = pe.name;
                }
            }
            boolean f = gold && Nv113.layout(getContext(), false, w, h, fr, ho);
            float cx, cy, r;
            if (f) { cx = ho.centerX(); cy = ho.centerY(); r = Math.min(ho.width(), ho.height()) / 2f; }
            else {
                cx = w / 2f; cy = h / 2f;
                float d = circleDp > 0 ? circleDp * getResources().getDisplayMetrics().density : Math.min(w, h);
                r = Math.min(d, Math.min(w, h)) / 2f;
            }
            if (award) {
                Nv134.drawWhCircle(cv, cx, cy, r);
                if (isShown()) postInvalidateDelayed(Nv157Mode.frameDelay(50));   // r19-perf: Efisien half rate
            } else if (b != null) {
                // r19-perf: cached shader (bitmap identity + geometry), same transform
                if (shBmp != b || shCx != cx || shCy != cy || shR != r) {
                    shBmp = b; shCx = cx; shCy = cy; shR = r;
                    BitmapShader sh = new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                    float sc = Math.max(2 * r / b.getWidth(), 2 * r / b.getHeight());
                    Matrix m = new Matrix();
                    m.setScale(sc, sc);
                    m.postTranslate(cx - b.getWidth() * sc / 2f, cy - b.getHeight() * sc / 2f);
                    sh.setLocalMatrix(m);
                    shCache = sh;
                }
                p.setShader(shCache);
                cv.drawCircle(cx, cy, r, p);
                p.setShader(null);
            } else {
                int c = bg;
                if (c == 0) { c = 0xFF5B6CFF; try { c = Nv110W.accent() | 0xFF000000; } catch (Throwable ignored) {} }
                p.setShader(null); p.setColor(c);
                cv.drawCircle(cx, cy, r, p);
                tp.setColor(Nv111.on(c));
                tp.setTextSize(r * 0.95f);
                String s = Nv112.initial(nm != null && nm.length() > 0 ? nm : (lt != null ? lt : "N"));
                tp.getTextBounds(s, 0, s.length(), bb);
                cv.drawText(s, cx, cy - bb.exactCenterY(), tp);
            }
            if (f) Nv113.drawFrame(cv, getContext(), false, fr);
        }
    }

    /** Chat: avatar slot for another sender (NovarioN id). */
    static Face chatFace(Context c, String id, String name) {
        Face v = new Face(c);
        v.id = id; v.label = name; v.circleDp = 36f;
        return v;
    }

    // ================================================================== Compose hook (ListenTogetherScreenKt.UserAvatar)
    static volatile String curName; static volatile boolean curMe;

    /** smali: right before the circle Surface call (v1 = UserInfo, v2 = isCurrentUser). */
    public static void cur(com.metrolist.music.listentogether.proto.Listentogether.UserInfo u, boolean me) {
        String n = null;
        try { n = u == null ? null : u.getUsername(); } catch (Throwable ignored) {}
        curName = n; curMe = me;
    }

    static long argb(long c) {
        // Compose Color (sRGB: colour space id 0 in the low 6 bits, ARGB in the high 32 bits)
        return (c & 0x3FL) == 0 ? (c >>> 32) : 0;
    }

    static volatile java.lang.reflect.Method REQ;

    static androidx.compose.ui.Modifier big(androidx.compose.ui.Modifier m) {
        try {
            if (REQ == null) {
                for (java.lang.reflect.Method mm : androidx.compose.foundation.layout.SizeKt.class.getMethods()) {
                    String nm = mm.getName();
                    if ((nm.equals("requiredSize-VpY3zN4") || nm.equals("requiredSize_VpY3zN4")) && mm.getParameterTypes().length == 3) { REQ = mm; break; }
                }
            }
            // 56 dp circle slot stays 56 dp for the layout; the view draws 96 x 72 dp around it (gold frame room).
            if (REQ != null) return (androidx.compose.ui.Modifier) REQ.invoke(null, m, 96f, 72f);
        } catch (Throwable t) { Log.w(TAG, "139 big " + t); }
        return m;
    }

    /** Same signature as SurfaceKt.Surface-T9BRK9s (replaces the 56 dp circle in UserAvatar). */
    public static void circle(androidx.compose.ui.Modifier mod, androidx.compose.ui.graphics.Shape shape, long color, long contentColor,
                              float tonal, float shadow, androidx.compose.foundation.BorderStroke border,
                              androidx.compose.runtime.internal.ComposableLambdaImpl content, Composer composer, int ch, int def) {
        GapComposer g = (GapComposer) composer;
        g.startReplaceGroup(0x4e563139);
        try {
            final String name = curName; final boolean me = curMe;
            final int bg = (int) argb(color);
            Function1 factory = new Function1() { public Object invoke(Object o) {
                Face v = new Face((Context) o);
                v.circleDp = 56f;
                return v;
            }};
            Function1 update = new Function1() { public Object invoke(Object o) {
                try {
                    Face v = (Face) o;
                    v.self = me; v.lt = name; v.label = me ? null : name; v.id = null; v.bg = bg;
                    v.invalidate();
                } catch (Throwable ignored) {}
                return Unit.INSTANCE;
            }};
            AndroidView_androidKt.AndroidView(factory, big(mod), update, composer, 0, 0);
        } catch (Throwable t) { Log.w(TAG, "139 circle", t); }
        g.end(false);
    }
}
