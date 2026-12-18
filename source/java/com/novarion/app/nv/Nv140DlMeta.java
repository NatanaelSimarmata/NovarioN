package com.novarion.app.nv;

import com.novarion.app.nv.Nv140Yt.*;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.json.JSONObject;

/**
 * 1.04 vc41 (worker "dl") — metadata of downloaded YouTube videos (description, likes, views, date, channel + avatar),
 * so the offline watch page can show the same "Deskripsi" sheet as online.
 * Plain Java (no android.*) so it is unit-tested on the VM (qa141/dl). Context wrappers live in Nv140YtDl.
 *
 * Storage: <filesDir>/nv140_dl_meta/
 *   <videoId>.json     record (one per video; shared by several downloads of the same video in other qualities)
 *   <videoId>_ch.jpg   channel avatar (small, s88)
 *   <videoId>_v.jpg    video thumbnail, only when the download record has no thumbnail file of its own
 * The 1.03 download index (nv140_dl.json) is NOT changed, so old downloads stay listed/playable; they simply have no
 * record until the watch page opens them online (refreshMeta).
 */
final class Nv140DlMeta {
    private Nv140DlMeta() {}

    static final long MAX_AGE = 7L * 24 * 3600 * 1000;   // refresh online metadata older than 7 days
    static final long GC_GRACE = 10L * 60 * 1000;          // never GC records younger than 10 min (download in progress)
    static final Object LOCK = new Object();
    static final Map<String, Object[]> CACHE = new HashMap<String, Object[]>(); // vid -> {lastModified, DlMeta}

    // ------------------------------------------------------------------ ids / files
    /** Safe file key for a videoId, null if unusable. */
    static String key(String vid) {
        if (vid == null) return null;
        vid = vid.trim();
        if (vid.length() == 0 || vid.length() > 64 || !vid.matches("[A-Za-z0-9_-]+")) return null;
        return vid;
    }

    static File json(File dir, String vid) { return new File(dir, vid + ".json"); }
    static File chFile(File dir, String vid) { return new File(dir, vid + "_ch.jpg"); }
    static File vFile(File dir, String vid) { return new File(dir, vid + "_v.jpg"); }

    static boolean has(String s) { return s != null && s.trim().length() > 0; }
    static String pick(String nu, String old) { return has(nu) ? nu : old; }

    // ------------------------------------------------------------------ build
    /** Merge Details into an older record (new non-empty values win, empty ones never erase old data). */
    static DlMeta fromDetails(Details d, DlMeta old, long now) {
        DlMeta m = copy(old);
        Video v = d == null ? null : d.video;
        Channel ch = d == null ? null : d.channel;
        if (v != null) {
            m.videoId = pick(v.id, m.videoId);
            m.title = pick(v.title, m.title);
            m.views = pick(v.views, m.views);
            m.published = pick(v.published, m.published);
            m.thumb = pick(v.thumb, m.thumb);
            m.channel = pick(v.channel, m.channel);
            m.channelId = pick(v.channelId, m.channelId);
            m.channelThumb = pick(v.channelThumb, m.channelThumb);
        }
        if (d != null) {
            m.description = pick(d.description, m.description);
            m.likes = pick(d.likes, m.likes);
            m.viewsFull = pick(d.viewsFull, m.viewsFull);
            m.dateText = pick(d.dateText, m.dateText);
        }
        if (ch != null) {
            m.channel = pick(ch.name, m.channel);
            m.channelId = pick(ch.id, m.channelId);
            m.channelThumb = pick(ch.thumb, m.channelThumb);
            m.channelSubs = pick(ch.subs, m.channelSubs);
        }
        if (!has(m.views)) m.views = m.viewsFull;
        m.complete = d != null && (has(d.description) || has(d.likes) || has(d.viewsFull) || has(d.dateText));
        if (old != null && old.complete) m.complete = true; // a failed/thin refresh never downgrades
        m.savedAt = now;
        return m;
    }

    /** Partial record from the tile (Details failed at download time; refreshMeta completes it later). */
    static DlMeta fromVideo(Video v, DlMeta old, long now) {
        DlMeta m = copy(old);
        if (v != null) {
            m.videoId = pick(v.id, m.videoId); m.title = pick(v.title, m.title);
            m.views = pick(v.views, m.views); m.published = pick(v.published, m.published);
            m.thumb = pick(v.thumb, m.thumb); m.channel = pick(v.channel, m.channel);
            m.channelId = pick(v.channelId, m.channelId); m.channelThumb = pick(v.channelThumb, m.channelThumb);
        }
        if (old == null || !old.complete) { m.complete = false; m.savedAt = now; }
        return m;
    }

    static DlMeta copy(DlMeta o) {
        DlMeta m = new DlMeta();
        if (o == null) return m;
        m.videoId = o.videoId; m.title = o.title; m.description = o.description; m.likes = o.likes; m.views = o.views;
        m.viewsFull = o.viewsFull; m.dateText = o.dateText; m.published = o.published; m.channel = o.channel;
        m.channelId = o.channelId; m.channelThumb = o.channelThumb; m.channelSubs = o.channelSubs; m.savedAt = o.savedAt;
        m.thumb = o.thumb; m.thumbFile = o.thumbFile; m.channelThumbFile = o.channelThumbFile; m.complete = o.complete;
        return m;
    }

    /** Does a downloaded video's record need (re)filling from online Details? */
    static boolean needsRefresh(DlMeta m, long now) {
        if (m == null || !m.complete) return true;
        if (m.savedAt <= 0 || m.savedAt > now + 24L * 3600 * 1000) return true; // unknown / clock moved back
        return now - m.savedAt > MAX_AGE;
    }

    // ------------------------------------------------------------------ json
    static JSONObject toJson(DlMeta m) {
        JSONObject o = new JSONObject();
        try {
            o.put("v", 1).put("videoId", m.videoId).put("title", m.title).put("description", m.description)
             .put("likes", m.likes).put("views", m.views).put("viewsFull", m.viewsFull).put("dateText", m.dateText)
             .put("published", m.published).put("channel", m.channel).put("channelId", m.channelId)
             .put("channelThumb", m.channelThumb).put("channelSubs", m.channelSubs).put("thumb", m.thumb)
             .put("thumbFile", m.thumbFile).put("savedAt", m.savedAt).put("complete", m.complete);
        } catch (Throwable ignored) {}
        return o;
    }

    static String s(JSONObject o, String k) { return o.isNull(k) ? null : o.optString(k, null); }

    static DlMeta of(JSONObject o) {
        DlMeta m = new DlMeta();
        m.videoId = s(o, "videoId"); m.title = s(o, "title"); m.description = s(o, "description"); m.likes = s(o, "likes");
        m.views = s(o, "views"); m.viewsFull = s(o, "viewsFull"); m.dateText = s(o, "dateText"); m.published = s(o, "published");
        m.channel = s(o, "channel"); m.channelId = s(o, "channelId"); m.channelThumb = s(o, "channelThumb");
        m.channelSubs = s(o, "channelSubs"); m.thumb = s(o, "thumb"); m.thumbFile = s(o, "thumbFile");
        m.savedAt = o.optLong("savedAt"); m.complete = o.optBoolean("complete", false);
        return m;
    }

    // ------------------------------------------------------------------ file io
    /** Record for vid, with local image paths checked (missing files -> null). null if none / unreadable. */
    static DlMeta read(File dir, String vid) {
        vid = key(vid);
        if (vid == null || dir == null) return null;
        File f = json(dir, vid);
        synchronized (LOCK) {
            if (!f.isFile()) { CACHE.remove(vid); return null; }
            Object[] c = CACHE.get(vid);
            DlMeta m;
            if (c != null && ((Long) c[0]) == f.lastModified()) m = (DlMeta) c[1];
            else {
                try {
                    byte[] b = new byte[(int) f.length()];
                    FileInputStream in = new FileInputStream(f);
                    try { int o = 0, n; while (o < b.length && (n = in.read(b, o, b.length - o)) > 0) o += n; } finally { in.close(); }
                    m = of(new JSONObject(new String(b, "UTF-8")));
                } catch (Throwable t) { return null; }
                CACHE.put(vid, new Object[]{f.lastModified(), m});
            }
            DlMeta r = copy(m);
            if (r.videoId == null) r.videoId = vid;
            File ch = chFile(dir, vid);
            r.channelThumbFile = ch.isFile() && ch.length() > 0 ? ch.getPath() : null;
            File v = vFile(dir, vid);
            if (r.thumbFile != null && !new File(r.thumbFile).isFile()) r.thumbFile = null;
            if (r.thumbFile == null && v.isFile() && v.length() > 0) r.thumbFile = v.getPath();
            return r;
        }
    }

    /** Atomic write. */
    static boolean write(File dir, DlMeta m) {
        String vid = key(m == null ? null : m.videoId);
        if (vid == null || dir == null) return false;
        synchronized (LOCK) {
            try {
                dir.mkdirs();
                File f = json(dir, vid), tmp = new File(dir, vid + ".json.tmp");
                FileOutputStream o = new FileOutputStream(tmp);
                try { o.write(toJson(m).toString().getBytes("UTF-8")); } finally { o.close(); }
                if (!tmp.renameTo(f)) { f.delete(); if (!tmp.renameTo(f)) return false; }
                CACHE.remove(vid);
                return true;
            } catch (Throwable t) { return false; }
        }
    }

    /** Removes record + cached images of vid. */
    static void delete(File dir, String vid) {
        vid = key(vid);
        if (vid == null || dir == null) return;
        synchronized (LOCK) {
            json(dir, vid).delete(); chFile(dir, vid).delete(); vFile(dir, vid).delete();
            new File(dir, vid + ".json.tmp").delete();
            CACHE.remove(vid);
        }
    }

    /** Deletes records/images of videos no longer downloaded (keep = videoIds still in the index or downloading). */
    static int gc(File dir, Set<String> keep, long now) {
        int n = 0;
        if (dir == null) return 0;
        File[] fs = dir.listFiles();
        if (fs == null) return 0;
        synchronized (LOCK) {
            for (File f : fs) {
                String name = f.getName();
                int cut = name.endsWith("_ch.jpg") ? name.length() - 7 : name.endsWith("_v.jpg") ? name.length() - 6
                        : name.endsWith(".json.tmp") ? name.length() - 9 : name.endsWith(".jpg.tmp") ? name.length() - 8
                        : name.endsWith(".json") ? name.length() - 5 : -1;
                if (cut <= 0) continue;
                String vid = name.substring(0, cut);
                if (name.endsWith(".jpg.tmp")) { int u = vid.lastIndexOf('_'); if (u > 0) vid = vid.substring(0, u); }
                if (keep != null && keep.contains(vid)) continue;
                if (now - f.lastModified() < GC_GRACE) continue;
                if (f.delete()) n++;
                CACHE.remove(vid);
            }
        }
        return n;
    }

    // ------------------------------------------------------------------ images
    static String absUrl(String u) {
        if (u == null) return null;
        u = u.trim();
        if (u.startsWith("//")) u = "https:" + u;
        return u.startsWith("http") ? u : null;
    }

    /** Fetches avatar (and video thumbnail if the record has no local one). Best effort; blocking (bg thread). */
    static void fetchImages(File dir, DlMeta m, boolean refresh) {
        String vid = key(m == null ? null : m.videoId);
        if (vid == null) return;
        dir.mkdirs();
        String cu = absUrl(m.channelThumb);
        File ch = chFile(dir, vid);
        if (cu != null && (refresh || !ch.isFile() || ch.length() == 0)) fetch(cu, ch);
        boolean haveThumb = m.thumbFile != null && new File(m.thumbFile).isFile();
        File v = vFile(dir, vid);
        String tu = absUrl(m.thumb);
        if (!haveThumb && tu != null && (!v.isFile() || v.length() == 0)) fetch(tu, v);
    }

    static boolean fetch(String url, File out) {
        File tmp = new File(out.getPath() + ".tmp");
        try {
            Nv140DlNet.fetchUrl(url, "Mozilla/5.0", tmp);
            if (tmp.length() == 0) { tmp.delete(); return false; }
            synchronized (LOCK) { if (!tmp.renameTo(out)) { out.delete(); return tmp.renameTo(out); } }
            return true;
        } catch (Throwable t) { tmp.delete(); return false; }
    }

    // ------------------------------------------------------------------ file -> record
    /** Same downloaded file? Exact/canonical path, else same name in a "NovarioN" folder with the same size. */
    static boolean samePath(String recordPath, long recordBytes, File f) {
        if (recordPath == null || f == null) return false;
        if (recordPath.equals(f.getPath())) return true;
        File r = new File(recordPath);
        try { if (r.getCanonicalPath().equals(f.getCanonicalPath())) return true; } catch (Throwable ignored) {}
        // /storage/emulated/0/... vs /sdcard/... vs /storage/self/primary/... for Movies/NovarioN files
        if (!r.getName().equals(f.getName())) return false;
        File rp = r.getParentFile(), fp = f.getParentFile();
        if (rp == null || fp == null || !rp.getName().equals(fp.getName())) return false;
        return recordBytes <= 0 || !f.exists() || f.length() == recordBytes;
    }

    // ------------------------------------------------------------------ list line
    /** "Channel · 6 Mei 2026" (or relative date); null if nothing. Never repeats the channel. */
    static String listLine(String channel, DlMeta m) {
        String ch = m != null && has(m.channel) ? m.channel : channel;
        String date = m == null ? null : (has(m.dateText) ? m.dateText : m.published);
        StringBuilder b = new StringBuilder();
        if (has(ch)) b.append(ch.trim());
        if (has(date)) { if (b.length() > 0) b.append(" \u00b7 "); b.append(date.trim()); }
        return b.length() == 0 ? null : b.toString();
    }
}
