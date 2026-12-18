package com.novarion.app.nv;

import android.app.Activity;
import android.util.Log;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.01 vc38 task 3: Galeri Template — the STRUCTURE of a merged Video project (no photos / videos / audio /
 * media URIs / own texts). Parts = count + length + Gaya suara + Trimmer 2 flags; style = look, size, lyric font / colour /
 * animation / layout, effects, animations, Template (Standar / Gaya Spotify), Gulir Spotify, Crossfade; layer slots =
 * position / size / frame / animation of each photo / video layer (the user picks his own media).
 */
final class Nv138EdTpl {
    static final String TAG = "Nv138EdTpl";
    static final int MAX_CHARS = 7000;   // rules: data.size() <= 7000 (doc stays < 8 KB)

    static {
        Nv105T.p("tpl138_pend", "Template: part %1$d of %2$d — tap + to choose its song", "Template: bagian %1$d dari %2$d — ketuk + untuk memilih lagunya",
                "Template : partie %1$d sur %2$d — touchez + pour choisir le titre", "Sablon: %1$d. rész / %2$d — koppints a + gombra a dalhoz",
                "テンプレート: %2$d 中 %1$d パート — ＋で曲を選択", "範本：第 %1$d／%2$d 段 — 點 + 選擇歌曲");
        Nv105T.p("imp186_ready", "Song added \u2014 template slots are in Overlay, tap one to replace it with your photo/video, then export",
                "Lagu ditambahkan \u2014 slot template ada di Overlay, ketuk satu untuk menggantinya dengan foto/videomu, lalu ekspor",
                "Titre ajouté \u2014 emplacements dans Overlay", "Dal hozzáadva \u2014 helyek az Overlayban",
                "曲を追加しました — スロットは Overlay にあります", "已加入歌曲 — 插槽在 Overlay 中");
        Nv105T.p("imp186_pick_fail", "That song could not be added to the template — try another song",
                "Lagu itu tidak bisa ditambahkan ke template — coba lagu lain",
                "Ce titre n'a pas pu être ajouté", "A dal nem adható hozzá",
                "その曲を追加できませんでした", "無法將該歌曲加入範本");
        Nv105T.p("tpl138_big", "This template is too big to share (too many settings)", "Template ini terlalu besar untuk dibagikan (terlalu banyak pengaturan)",
                "Template trop volumineux à partager", "A sablon túl nagy a megosztáshoz", "このテンプレートは大きすぎて共有できません", "此範本太大，無法分享");
    }

    /** Never part of a template: media, media references, own texts, runtime caches. */
    static final Set<String> DROP = new HashSet<String>(Arrays.asList("bgPhoto", "bgUri", "bgVideo", "custom", "tag", "layers", "clips",
            "bmp", "orig", "mask", "cloud", "vbg", "open", "u", "v"));
    static final Set<String> LAYER_DROP = new HashSet<String>(Arrays.asList("u", "bmp", "orig", "mask", "iw", "ih", "mute", "vol"));

    static String pendingText(Nv122Ed e) {
        int left = e.tplParts == null ? 0 : e.tplParts.size();
        int all = e.clips.size() + left;
        return Nv105T.f("tpl138_pend", e.clips.size() + 1, all);
    }

    /** Structure JSON of the editor (main thread). null + toast when it is too big. */
    static JSONObject export(Nv122Ed e) throws Exception {
        JSONObject full = e.projState();
        JSONObject st = new JSONObject();
        JSONArray names = full.names();
        if (names != null) for (int i = 0; i < names.length(); i++) {
            String k = names.getString(i);
            if (DROP.contains(k)) continue;
            st.put(k, full.get(k));
        }
        sanitizeTp(st);   // 1.23 vt: built-in template = id + effect flags + style numbers only (no media, no own texts)
        int bg = st.optInt("bg", Nv122LvR.BG_DARK);
        if (bg == Nv122LvR.BG_PHOTO || bg == Nv122LvR.BG_VIDEO) { st.put("bg", Nv122LvR.BG_DARK); st.put("bgWas", bg); }
        JSONArray parts = new JSONArray();
        JSONArray cs = full.optJSONArray("clips");
        long dur = 0;
        if (cs != null) for (int i = 0; i < cs.length(); i++) {
            JSONObject c = cs.getJSONObject(i), p = new JSONObject();
            p.put("len", c.optLong("len"));
            if (c.has("snd")) p.put("snd", c.get("snd"));
            if (c.has("bed")) p.put("bed", c.get("bed"));
            parts.put(p);
            dur += c.optLong("len");
        }
        JSONArray slots = new JSONArray();
        JSONArray ls = full.optJSONArray("layers");
        if (ls != null) for (int i = 0; i < ls.length(); i++) {
            JSONObject l = ls.getJSONObject(i), o = new JSONObject();
            JSONArray n = l.names();
            if (n != null) for (int k = 0; k < n.length(); k++) { String x = n.getString(k); if (!LAYER_DROP.contains(x)) o.put(x, l.get(x)); }
            slots.put(o);
        }
        JSONObject j = new JSONObject();
        j.put("v", 1);
        j.put("look", 1);   // 1.23 C7: only the playlist video exists
        j.put("st", st);
        j.put("parts", parts);
        j.put("slots", slots);
        j.put("dur", dur);
        if (j.toString().length() > MAX_CHARS) { slots = new JSONArray(); j.put("slots", slots); }   // drop layer slots first
        if (j.toString().length() > MAX_CHARS) { NvUtil.toast(Nv105T.t("tpl138_big")); return null; }
        return j;
    }

    /**
     * "Pakai" / Import: a new Video project with this structure; the user fills every part with his own song.
     * r30 task 3: returns false (with an honest toast) instead of silently doing nothing when the
     * structure is unusable, and imported timed slots are materialised as real timed overlay layers
     * (placeholder tiles in preview + timeline lanes, tap in Overlay to replace with own photo/video) —
     * before, slots were stored in tplSlots and never shown anywhere.
     */
    static boolean apply(Activity a, JSONObject j) {
        try {
            if (j == null) { NvUtil.toast(Nv105T.t("imp186_open_fail")); return false; }
            JSONArray ps0 = j.optJSONArray("parts");
            JSONArray sl0 = j.optJSONArray("slots");
            int nParts = ps0 == null ? 0 : ps0.length();
            int nSlots = sl0 == null ? 0 : sl0.length();
            if (Nv186Pure.importState(nParts, nSlots, 0) == Nv186Pure.IMP_FAIL) {
                NvUtil.toast(Nv105T.t("imp186_open_fail"));
                return false;
            }
            final Nv122Lv e = new Nv122Lv(a);   // 1.23 C7: old "look 0" (Lyrics) templates open as playlist video
            JSONObject st = j.optJSONObject("st");
            if (st != null) {
                st = new JSONObject(st.toString());
                for (String k : DROP) st.remove(k);   // a crafted template can never inject media references
                sanitizeTp(st);
                Nv132Json.from(st, e.st, Nv122Ed.SKIP);
            }
            // 1.23 vt: a gallery template brings its built-in template id + effects, never media / texts; own seed + size
            e.st.tp.a.clear(); e.st.tp.b.clear(); e.st.tp.fgl.clear(); e.st.tp.fgo.clear(); e.st.tp.cutMode = 0;
            e.st.tp.text = ""; e.st.tp.ttl = ""; e.st.tp.art = ""; e.st.tp.file = ""; e.st.tp.wm = ""; e.st.tp.wmOn = false;
            e.st.tp.cdWm = true; e.st.tp.cdWmT = "";   // r7-tmpl: CD watermark default, never from a gallery template
            e.st.tp.vizT = "";   // r7-viz: centre text default ("NovarioN"), never from a gallery template
            e.st.tp.seed = 1 + (long) (Math.random() * 1e9);
            e.st.tp.prevRatio = -1;
            e.vt.enforce();
            e.st.layers.clear();
            List<JSONObject> parts = new ArrayList<JSONObject>();
            JSONArray ps = j.optJSONArray("parts");
            if (ps != null) for (int i = 0; i < ps.length() && parts.size() < e.maxClips(); i++) parts.add(ps.getJSONObject(i));
            e.tplParts = parts;
            List<JSONObject> slots = new ArrayList<JSONObject>();
            JSONArray sl = j.optJSONArray("slots");
            if (sl != null) for (int i = 0; i < sl.length(); i++) { JSONObject o = sl.getJSONObject(i); for (String k : LAYER_DROP) o.remove(k); slots.add(o); }
            e.tplSlots = slots;
            // r30: timed slots -> visible timed overlay layers (placeholder until replaced)
            long dur = j.optLong("dur", 0);
            if (dur <= 0) { for (JSONObject o : parts) dur += o.optLong("len"); }
            // 297 (Nova): slot tidak lewat proyek 10 menit / jumlah bagian lagu (per lagu maks 5 menit)
            long partsSum297 = 0;
            for (JSONObject o : parts) partsSum297 += Nv186Pure.safePartLen(o.optLong("len"));
            dur = Nv297ProjPure.clampTplDur(dur, partsSum297);
            int made = materialiseSlots(e, slots, dur);
            if (made == 0 && nSlots > 0) Log.w(TAG, "186 slots not materialised: " + nSlots);
            e.show();   // clips empty -> song picker opens immediately (pick -> slots already visible)
            return true;
        } catch (Throwable x) {
            Log.w(TAG, "apply", x);
            NvUtil.toast(Nv105T.t("imp186_open_fail"));
            return false;
        }
    }

    /**
     * Imported/gallery timed slots as placeholder overlay layers + text layers.
     * r31 fidelity: each slot expands into its layout cells (full / split /
     * collage / pip / letterbox / centre) in source order and timing, with
     * motion + grade + transition applied; overlay text becomes its own text
     * layer at the classified position. Every cell is replaceable in Overlay.
     * Returns layers made.
     */
    static int materialiseSlots(Nv122Lv e, List<JSONObject> slots, long durMs) {
        int made = 0;
        try {
            long dur = Math.max(1000, durMs);
            int n = Math.min(slots.size(), 32);
            for (int i = 0; i < n && made < 160; i++) {
                JSONObject o = slots.get(i);
                String kind = o.optString("kind", "photo");
                String text = o.optString("text", "");
                long[] win = Nv186Pure.slotWindow(o.optLong("t0", dur * i / Math.max(1, n)),
                        o.optLong("t1", dur * (i + 1) / Math.max(1, n)), dur);
                float cx = clampF((float) o.optDouble("cx", 0.5), 0.05f, 0.95f);
                float cy = clampF((float) o.optDouble("cy", 0.5), 0.05f, 0.95f);
                float sc = clampF((float) o.optDouble("s", 1.0), 0.1f, 1.6f);
                float rot = clampF((float) o.optDouble("rot", 0), -180f, 180f);
                int layout = o.has("layout") ? Nv187Pure.normLayout(o.optInt("layout", Nv187Pure.L_FULL))
                        : Nv187Pure.L_CENTER;   // old gallery slots keep their tile position/size
                int motion = Nv187Pure.normMotion(o.optInt("motion", Nv187Pure.MO_NONE));
                int grade = Nv187Pure.normGrade(o.optInt("grade", Nv187Pure.GR_NONE));
                int trans = Nv187Pure.normTrans(o.optInt("trans", Nv187Pure.TR_NONE));
                int ain = Nv187Pure.ainOf(trans);
                JSONObject an = o.optJSONObject("an");
                if (an != null && trans == Nv187Pure.TR_NONE) {
                    JSONArray list = an.optJSONArray("list");
                    if (list != null && list.length() > 0) {
                        int type = list.optJSONObject(0) == null ? -1 : list.optJSONObject(0).optInt("type", -1);
                        if (type >= 0 && type < Nv156VidPure.N_ANIM) ain = type;
                    }
                }
                if ("text".equals(kind) && text.trim().length() > 0) {
                    Nv156VidLay l = new Nv156VidLay();
                    l.id = e.vid.nextId++;
                    l.t0 = win[0]; l.t1 = win[1];
                    l.kind = Nv156VidLay.K_TEXT;
                    l.tx = text.trim();
                    l.cx = clampF((float) o.optDouble("textCx", cx), 0.05f, 0.95f);
                    l.cy = clampF((float) o.optDouble("textCy", cy), 0.05f, 0.95f);
                    l.s = 1f; l.ain = ain;
                    e.vid.ls.add(l); e.vid.pool.put(l.id, l); made++;
                    continue;
                }
                float[][] cells = Nv187Pure.cells(layout, cx, cy, sc);
                for (float[] cell : cells) {
                    if (made >= 160) break;
                    Nv156VidLay l = new Nv156VidLay();
                    l.id = e.vid.nextId++;
                    l.t0 = win[0]; l.t1 = win[1];
                    l.fx = cell[0]; l.fy = cell[1]; l.fw = cell[2]; l.fh = cell[3];
                    l.cx = cell[0] + cell[2] / 2f;
                    l.cy = cell[1] + cell[3] / 2f;
                    l.s = Math.max(0.1f, cell[2]);
                    l.rot = layout == Nv187Pure.L_CENTER ? rot : 0f;
                    l.mo = motion; l.gr = grade; l.ain = ain;
                    l.kind = "video".equals(kind) ? Nv156VidLay.K_VIDEO : Nv156VidLay.K_PHOTO;
                    l.u = null; l.missing = true;   // placeholder = empty slot to replace
                    l.bmp = Nv131Poster.placeholder();
                    l.iw = l.bmp.getWidth(); l.ih = l.bmp.getHeight();
                    if (l.video()) l.sd = Math.max(1000, win[1] - win[0]);
                    e.vid.ls.add(l);
                    e.vid.pool.put(l.id, l);
                    made++;
                }
                // overlay text on a media slot = its own timed text layer on top
                if (text.trim().length() > 0 && made < 160) {
                    Nv156VidLay l = new Nv156VidLay();
                    l.id = e.vid.nextId++;
                    l.t0 = win[0]; l.t1 = win[1];
                    l.kind = Nv156VidLay.K_TEXT;
                    l.tx = text.trim();
                    l.cx = clampF((float) o.optDouble("textCx", 0.5), 0.05f, 0.95f);
                    l.cy = clampF((float) o.optDouble("textCy", 0.5), 0.05f, 0.95f);
                    l.s = 1f; l.ain = ain;
                    e.vid.ls.add(l); e.vid.pool.put(l.id, l); made++;
                }
            }
            if (made > 0) e.vid.selId = e.vid.ls.get(0).id;
        } catch (Throwable x) { Log.w(TAG, "187 materialise", x); }
        return made;
    }

    static float clampF(float v, float lo, float hi) {
        return Float.isNaN(v) || Float.isInfinite(v) ? lo : Math.max(lo, Math.min(hi, v));
    }

    /** 1.23 vt: keeps only the built-in template's id, effect masks and style numbers in a structure's "tp". */
    static void sanitizeTp(JSONObject st) {
        try {
            JSONObject tp = st.optJSONObject("tp");
            if (tp == null) { st.remove("tp"); return; }
            JSONObject o = new JSONObject();
            for (String k : Nv152VtPure.GAL_KEEP) if (tp.has(k)) o.put(k, tp.get(k));
            String id = o.optString("id", "");
            if (!Nv152VtPure.isNew(id)) o.put("id", "");
            JSONArray fx = o.optJSONArray("fxs");
            if (fx != null) {
                JSONArray c = new JSONArray();
                for (int i = 0; i < Nv152VtPure.IDS.length; i++) {
                    long m = fx.optLong(i, -1);
                    c.put(m < 0 ? -1 : Nv152VtPure.fxClean(Nv152VtPure.IDS[i], m));
                }
                o.put("fxs", c);
            }
            if (o.has("styleA")) o.put("styleA", Math.max(0, Math.min(4, o.optInt("styleA"))));
            if (o.has("styleB")) o.put("styleB", Math.max(0, Math.min(4, o.optInt("styleB"))));
            if (o.has("lang")) o.put("lang", o.optInt("lang") == 1 ? 1 : 0);
            // 1.23 r2 (tpl): RAIN colour = opaque int; Kode editor effects = only on[6] booleans + amt[6] in 0.05..1
            if (o.has("bgc")) o.put("bgc", o.optInt("bgc", Nv152TpRain.DEF_BG) | 0xFF000000);
            if (o.has("vizCol")) o.put("vizCol", o.optInt("vizCol", Nv158VizPure.DEF_COL) | 0xFF000000);   // r7-viz theme colour
            // r8-tmpl: lyric style + viz sliders from a gallery template, clamped to the panel ranges
            if (o.has("lyrOn")) o.put("lyrOn", Math.max(-1, Math.min(1, o.optInt("lyrOn", -1))));
            if (o.has("lyrFont")) o.put("lyrFont", Nv159TmplPure.normFont(o.optInt("lyrFont", -1)));
            if (o.has("lyrCol")) o.put("lyrCol", Nv159TmplPure.normCol(o.optInt("lyrCol", 0)));
            if (o.has("lyrSize")) o.put("lyrSize", Nv159TmplPure.normSize(o.optInt("lyrSize", 100)));
            if (o.has("lyrY")) o.put("lyrY", Nv159TmplPure.normY(o.optInt("lyrY", 0)));
            if (o.has("vizBg")) o.put("vizBg", Nv159TmplPure.normVizBg(o.optInt("vizBg", 75)));
            if (o.has("vizSil")) o.put("vizSil", Nv159TmplPure.normVizSil(o.optInt("vizSil", 100)));
            if (o.has("efx")) {
                JSONObject ef = o.optJSONObject("efx"), c = new JSONObject();
                JSONArray on = ef == null ? null : ef.optJSONArray("on"), am = ef == null ? null : ef.optJSONArray("amt");
                if (on != null) { JSONArray x = new JSONArray(); for (int i = 0; i < Nv122Fx.N; i++) x.put(on.optBoolean(i, false)); c.put("on", x); }
                if (am != null) { JSONArray x = new JSONArray(); for (int i = 0; i < Nv122Fx.N; i++) x.put(Math.max(0.05, Math.min(1.0, am.optDouble(i, 0.6)))); c.put("amt", x); }
                o.put("efx", c);
            }
            st.put("tp", o);
        } catch (Throwable x) { st.remove("tp"); }
    }

    /** Next template part for a freshly picked song (length, Gaya suara, Trimmer 2 flags). */
    static void fillPart(Nv122Ed e, Nv122.Clip c) {
        if (!e.tplPending()) return;
        JSONObject o = e.tplParts.remove(0);
        try {
            long len = o.optLong("len", c.len);
            if (len > 0) c.len = Nv186Pure.safePartLen(len);   // r30: never below editor minimum (silent-empty bug)
            JSONObject snd = o.optJSONObject("snd");
            if (snd != null) Nv132Json.from(snd, c.snd, Nv122Ed.SKIP);
            c.len = Nv297ProjPure.clampSegLen(c.len, c.snd.speed());   // 297: maks 5 menit di video (tempo lambat ikut)
            JSONObject b = o.optJSONObject("bed");
            if (b != null) { c.bed.on = b.optBoolean("on"); c.bed.len = b.optLong("len"); c.bed.mode = b.optInt("mode"); c.bed.vol = b.optInt("vol", 80); c.bed.fade = b.optBoolean("fade", true); }
            Nv158Aud.ensure(e, c);   // r7-aud: template part with vocals-first
        } catch (Throwable x) { Log.w(TAG, "part", x); }
    }

    /** Layer slot n (position / size / frame / animation) for the n-th photo / video the user adds. */
    static void fillSlot(Nv122Lv e, Nv122LvR.Layer l, int n) {
        if (e.tplSlots == null || n < 0 || n >= e.tplSlots.size()) return;
        try {
            boolean video = l.video; android.net.Uri u = l.u; int seed = l.seed;
            Nv132Json.from(e.tplSlots.get(n), l, LAYER_DROP);
            l.video = video; l.u = u; l.seed = seed;   // own media; the slot only gives place and style
        } catch (Throwable x) { Log.w(TAG, "slot", x); }
    }
}
