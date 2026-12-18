package com.novarion.app.nv;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Base64;
import android.util.Log;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.json.JSONObject;

/**
 * NovarioN 1.13 item 10: chat history stored ONLY on the phone (nv113chat.db). Firestore is just the mailbox:
 * the recipient downloads a message and deletes it from the server; the sender removes its own undelivered
 * messages after 30 days. No push: sync runs while the app is open.
 */
final class Nv113Chat {
    private Nv113Chat() {}

    static { Nv178Chat.init(); }   // r22 task 13: register ch178_* texts before any preview is built

    static final String TAG = NvCtx.TAG;
    static final long KEEP_SERVER = 30L * 24 * 3600000L;

    static final class Msg { String id, peer, text, song, reactMine, reactPeer; boolean mine; long at; boolean onServer; }   // r22 task 13: reactions
    static final class Peer { String id, name, lastText; long last; int unread; boolean pinned; }   // r22 task 13: pin

    static final class Db extends SQLiteOpenHelper {
        Db(Context c) { super(c, "nv113chat.db", null, 2); }   // r22 task 13: v2 reactions + pin + media chunks
        @Override public void onCreate(SQLiteDatabase d) {
            d.execSQL("CREATE TABLE msg(id TEXT PRIMARY KEY, peer TEXT, mine INTEGER, text TEXT, song TEXT, at INTEGER, srv INTEGER, rm TEXT, rp TEXT)");
            d.execSQL("CREATE INDEX msg_peer ON msg(peer, at)");
            d.execSQL("CREATE TABLE peer(id TEXT PRIMARY KEY, name TEXT, last INTEGER, lastText TEXT, unread INTEGER, pinned INTEGER DEFAULT 0)");
            d.execSQL("CREATE TABLE chunk(mid TEXT, peer TEXT, idx INTEGER, n INTEGER, kind TEXT, mime TEXT, dur INTEGER, w INTEGER, h INTEGER, cap TEXT, at INTEGER, data TEXT, PRIMARY KEY(mid, idx))");
        }
        @Override public void onUpgrade(SQLiteDatabase d, int a, int b) {
            // additive only: history, unread and pins survive; each step guarded for partial migrations
            String[] sql = {
                "ALTER TABLE msg ADD COLUMN rm TEXT",
                "ALTER TABLE msg ADD COLUMN rp TEXT",
                "ALTER TABLE peer ADD COLUMN pinned INTEGER DEFAULT 0",
                "CREATE TABLE IF NOT EXISTS chunk(mid TEXT, peer TEXT, idx INTEGER, n INTEGER, kind TEXT, mime TEXT, dur INTEGER, w INTEGER, h INTEGER, cap TEXT, at INTEGER, data TEXT, PRIMARY KEY(mid, idx))"
            };
            for (String q : sql) try { d.execSQL(q); } catch (Throwable ignored) {}
        }
    }

    static Db DB;
    static synchronized SQLiteDatabase db() {
        if (DB == null) DB = new Db(NvCtx.ctx().getApplicationContext());
        return DB.getWritableDatabase();
    }

    /** Listeners (open screens) re-render after a sync. */
    static final CopyOnWriteArrayList<Runnable> LISTENERS = new CopyOnWriteArrayList<Runnable>();
    static void changed() { for (Runnable r : LISTENERS) NvUtil.MAIN.post(r); }

    static String preview(String text, String song) {
        String kind = Nv178ChatPure.envKind(song);   // r22 task 13: media/location envelope, not a song card
        if (kind.length() > 0 && !"react".equals(kind) && !"chunk".equals(kind)) {
            String g = Nv178ChatPure.previewGlyph(kind);
            if (text != null && text.length() > 0) return g + text;
            try { return g + new JSONObject(song).optString("t"); } catch (Throwable t) { return g.trim(); }
        }
        if (text != null && text.length() > 0) return text;
        try { JSONObject s = new JSONObject(song); return "\u266B " + s.optString("t"); } catch (Throwable t) { return ""; }
    }

    static synchronized void put(Msg m, String peerName) {
        SQLiteDatabase d = db();
        ContentValues v = new ContentValues();
        v.put("id", m.id); v.put("peer", m.peer); v.put("mine", m.mine ? 1 : 0); v.put("text", m.text); v.put("song", m.song);
        v.put("at", m.at); v.put("srv", m.onServer ? 1 : 0);
        d.insertWithOnConflict("msg", null, v, SQLiteDatabase.CONFLICT_IGNORE);
        Cursor c = d.rawQuery("SELECT name, unread, last, pinned FROM peer WHERE id=?", new String[]{m.peer});
        int unread = 0; String nm = peerName; long last = 0; int pinned = 0;
        try { if (c.moveToFirst()) { if (nm == null || nm.length() == 0) nm = c.getString(0); unread = c.getInt(1); last = c.getLong(2); pinned = c.getInt(3); } } finally { c.close(); }
        ContentValues p = new ContentValues();
        p.put("id", m.peer); p.put("name", nm == null ? "?" : nm);
        if (m.at >= last) { p.put("last", m.at); p.put("lastText", (m.mine ? "\u2713 " : "") + preview(m.text, m.song)); }
        p.put("unread", m.mine ? unread : unread + 1);
        p.put("pinned", pinned);   // r22 task 13: REPLACE must not wipe the pin
        d.insertWithOnConflict("peer", null, p, SQLiteDatabase.CONFLICT_REPLACE);
    }

    static synchronized void ensurePeer(String id, String name) {
        SQLiteDatabase d = db();
        Cursor c = d.rawQuery("SELECT id FROM peer WHERE id=?", new String[]{id});
        boolean has; try { has = c.moveToFirst(); } finally { c.close(); }
        if (has) { if (name != null) { ContentValues v = new ContentValues(); v.put("name", name); d.update("peer", v, "id=?", new String[]{id}); } return; }
        ContentValues v = new ContentValues();
        v.put("id", id); v.put("name", name == null ? "?" : name); v.put("last", 0); v.put("lastText", ""); v.put("unread", 0);
        d.insert("peer", null, v);
    }

    static synchronized List<Peer> peers() {
        List<Peer> out = new ArrayList<Peer>();
        Cursor c = db().rawQuery("SELECT id, name, last, lastText, unread, pinned FROM peer WHERE last > 0 ORDER BY pinned DESC, last DESC", null);
        try { while (c.moveToNext()) { Peer p = new Peer(); p.id = c.getString(0); p.name = c.getString(1); p.last = c.getLong(2); p.lastText = c.getString(3); p.unread = c.getInt(4); p.pinned = c.getInt(5) == 1; out.add(p); } }
        finally { c.close(); }
        return out;
    }

    static synchronized int unreadTotal() {
        try {
            Cursor c = db().rawQuery("SELECT SUM(unread) FROM peer", null);
            try { return c.moveToFirst() ? c.getInt(0) : 0; } finally { c.close(); }
        } catch (Throwable t) { return 0; }
    }

    static synchronized void markRead(String peer) {
        ContentValues v = new ContentValues(); v.put("unread", 0);
        db().update("peer", v, "id=?", new String[]{peer});
    }

    /** r22 task 13: pin/unpin a chat (local only, pinned chats sort first). Returns the new state. */
    static synchronized boolean togglePin(String peer) {
        boolean now = !isPinned(peer);
        ContentValues v = new ContentValues(); v.put("pinned", now ? 1 : 0);
        db().update("peer", v, "id=?", new String[]{peer});
        changed();
        return now;
    }

    static synchronized boolean isPinned(String peer) {
        Cursor c = db().rawQuery("SELECT pinned FROM peer WHERE id=?", new String[]{peer});
        try { return c.moveToFirst() && c.getInt(0) == 1; } finally { c.close(); }
    }

    static synchronized List<Msg> messages(String peer) {
        List<Msg> out = new ArrayList<Msg>();
        Cursor c = db().rawQuery("SELECT id, mine, text, song, at, srv, rm, rp FROM msg WHERE peer=? ORDER BY at ASC", new String[]{peer});
        try { while (c.moveToNext()) { Msg m = new Msg(); m.id = c.getString(0); m.peer = peer; m.mine = c.getInt(1) == 1; m.text = c.getString(2); m.song = c.getString(3); m.at = c.getLong(4); m.onServer = c.getInt(5) == 1; m.reactMine = c.getString(6); m.reactPeer = c.getString(7); out.add(m); } }
        finally { c.close(); }
        return out;
    }

    static synchronized void removeLocal(String peer, String id) {
        db().delete("msg", "id=? AND peer=?", new String[]{id, peer});
        refreshPeerLast(peer);
    }

    static synchronized void refreshPeerLast(String peer) {
        Cursor c = db().rawQuery("SELECT mine, text, song, at FROM msg WHERE peer=? ORDER BY at DESC LIMIT 1", new String[]{peer});
        ContentValues v = new ContentValues();
        try {
            if (c.moveToFirst()) { v.put("last", c.getLong(3)); v.put("lastText", (c.getInt(0) == 1 ? "\u2713 " : "") + preview(c.getString(1), c.getString(2))); }
            else { v.put("lastText", ""); }
        } finally { c.close(); }
        db().update("peer", v, "id=?", new String[]{peer});
    }

    static synchronized void dropPeer(String peer) {
        try { db().delete("msg", "peer=?", new String[]{peer}); db().delete("peer", "id=?", new String[]{peer}); } catch (Throwable ignored) {}
        changed();
    }

    // ------------------------------------------------------------------ network (background thread)
    /** Downloads my mailbox, stores locally, deletes each message from the server. Returns number of new messages. */
    static int sync() {
        int n = 0;
        try {
            String me = Nv112Friends.me();
            Nv113Social.Graph g = Nv113Social.LAST;
            for (int round = 0; round < 3; round++) {   // r22 task 13: a media message is up to 48 mail docs; drain pages
                List<Nv113Social.Mail> box = Nv113Social.inbox();
                if (box.isEmpty()) break;
                List<Nv113Social.Mail> reacts = new ArrayList<Nv113Social.Mail>();
                for (Nv113Social.Mail m : box) {
                    boolean blocked = g != null && g.bl.contains(m.from);
                    if (m.from != null && !blocked) {
                        String kind = Nv178ChatPure.envKind(m.song);
                        if ("del".equals(m.type)) { if (m.ref != null) { removeLocal(m.from, m.ref); dropChunks(m.ref); Nv178Chat.dropMedia(NvCtx.ctx(), m.ref); } }
                        else if ("react".equals(kind)) reacts.add(m);   // applied after the messages they point at
                        else if ("chunk".equals(kind)) { if (storeChunk(m)) n++; }
                        else {
                            Msg x = new Msg();
                            x.id = m.id; x.peer = m.from; x.mine = false; x.text = m.text; x.song = m.song; x.at = m.at > 0 ? m.at : System.currentTimeMillis();
                            put(x, m.name);
                            n++;
                        }
                    }
                    Nv113Social.deleteMail(me, m.id);   // delivered -> deleted from Firestore, as before
                }
                for (Nv113Social.Mail m : reacts) if (applyReaction(m.from, m.ref, reactionOf(m), false)) n++;
                if (box.size() < 100) break;
            }
            cleanupSent();
            purgeOldChunks();
            if (n > 0) changed();
        } catch (Throwable t) { Log.w(TAG, "113 chat sync", t); }
        return n;
    }

    static String reactionOf(Nv113Social.Mail m) {
        try { return new JSONObject(m.song).optString("e"); } catch (Throwable t) { return m.text; }
    }

    /** Store one media chunk; when the set is complete, assemble the file + message. True = new message shown. */
    static synchronized boolean storeChunk(Nv113Social.Mail m) {
        try {
            JSONObject e = new JSONObject(m.song);
            String mid = e.optString("mid"), kind = e.optString("kind"), mime = e.optString("mime");
            int idx = e.optInt("idx", -1), cnt = e.optInt("n", 0);
            String cap = e.optString("cap");
            if (!Nv178ChatPure.chunkOk(mid, kind, mime, idx, cnt, m.text, cap)) return false;   // malformed/abusive: drop
            ContentValues v = new ContentValues();
            v.put("mid", mid); v.put("peer", m.from); v.put("idx", idx); v.put("n", cnt);
            v.put("kind", kind); v.put("mime", mime); v.put("dur", e.optInt("dur")); v.put("w", e.optInt("w")); v.put("h", e.optInt("h"));
            v.put("cap", cap); v.put("at", m.at > 0 ? m.at : System.currentTimeMillis()); v.put("data", m.text);
            db().insertWithOnConflict("chunk", null, v, SQLiteDatabase.CONFLICT_IGNORE);
            Cursor c = db().rawQuery("SELECT idx, data, kind, mime, dur, w, h, cap, at FROM chunk WHERE mid=? AND peer=? ORDER BY idx ASC",
                    new String[]{mid, m.from});
            StringBuilder b64 = new StringBuilder();
            String k2 = kind, mime2 = mime, cap2 = cap; int dur = 0, w = 0, h = 0; long at = 0; int got = 0;
            try {
                while (c.moveToNext()) {
                    if (c.getInt(0) != got) return false;   // a chunk is still missing
                    b64.append(c.getString(1)); k2 = c.getString(2); mime2 = c.getString(3);
                    dur = c.getInt(4); w = c.getInt(5); h = c.getInt(6); cap2 = c.getString(7); at = c.getLong(8);
                    got++;
                }
            } finally { c.close(); }
            if (got != cnt || Nv178ChatPure.decodedSizeOk(b64.length()) < 0) return false;
            byte[] data = Base64.decode(b64.toString(), Base64.DEFAULT);
            if (data.length == 0 || data.length > Nv178ChatPure.MAX_MEDIA_BYTES) { dropChunks(mid); return false; }
            if (!Nv178Chat.writeMedia(NvCtx.ctx(), mid, mime2, data)) return false;
            Msg x = new Msg();
            x.id = mid; x.peer = m.from; x.mine = false; x.text = cap2;
            x.song = Nv178Chat.envelope(k2, mime2, dur, w, h, labelFor(k2));
            x.at = at > 0 ? at : System.currentTimeMillis();
            put(x, m.name);
            dropChunks(mid);
            return true;
        } catch (Throwable t) { Log.w(TAG, "178 chunk", t); return false; }
    }

    static synchronized void dropChunks(String mid) {
        try { db().delete("chunk", "mid=?", new String[]{mid}); } catch (Throwable ignored) {}
    }

    /** Incomplete media (sender gave up / never finished) is dropped locally after 30 days. */
    static synchronized void purgeOldChunks() {
        try { db().delete("chunk", "at < ?", new String[]{String.valueOf(System.currentTimeMillis() - KEEP_SERVER)}); }
        catch (Throwable ignored) {}
    }

    static String labelFor(String kind) {
        if ("img".equals(kind)) return Nv105T.t("ch178_img_msg");
        if ("vid".equals(kind) || "vidprev".equals(kind)) return Nv105T.t("ch178_vid_msg");
        if ("voice".equals(kind)) return Nv105T.t("ch178_voice_msg");
        if ("loc".equals(kind)) return Nv105T.t("ch178_loc_msg");
        return "";
    }

    /** Apply a reaction to a local message. mine=true is my own reaction, false is the peer's. */
    static synchronized boolean applyReaction(String peer, String msgId, String emoji, boolean mine) {
        if (peer == null || msgId == null || !Nv178ChatPure.reactionOk(emoji)) return false;
        ContentValues v = new ContentValues();
        v.put(mine ? "rm" : "rp", emoji);
        return db().update("msg", v, "id=? AND peer=?", new String[]{msgId, peer}) > 0;
    }

    static long lastCleanup;

    /** Sender side: my undelivered messages older than 30 days are deleted from the friend's mailbox. */
    static void cleanupSent() {
        long now = System.currentTimeMillis();
        if (now - lastCleanup < 3600000L) return;
        lastCleanup = now;
        List<String[]> old = new ArrayList<String[]>();
        synchronized (Nv113Chat.class) {
            Cursor c = db().rawQuery("SELECT id, peer, song FROM msg WHERE mine=1 AND srv=1 AND at < ?", new String[]{String.valueOf(now - KEEP_SERVER)});
            try { while (c.moveToNext()) old.add(new String[]{c.getString(0), c.getString(1), c.getString(2)}); } finally { c.close(); }
        }
        for (String[] o : old) {
            boolean gone = true;
            for (String cid : chunkMailIds(o[0], o[2])) gone &= Nv113Social.deleteMail(o[1], cid);   // r22 task 13: every chunk doc
            if (gone) {
                synchronized (Nv113Chat.class) { ContentValues v = new ContentValues(); v.put("srv", 0); db().update("msg", v, "id=?", new String[]{o[0]}); }
            }
        }
    }

    /** Returns null when sent, otherwise a translation key for the error. */
    static String send(String peer, String peerName, String text, String song) {
        String am157 = Nv157Am.block(); if (am157 != null) return am157;   // r6-am: muted (text, shown as-is by t())
        try {
            String id = Nv113Social.send(peer, text, song, "msg", null);
            if (id == null) return Nv157Am.denied("ch113_fail");   // r6-am: refused by the server -> maybe muted
            Msg m = new Msg();
            m.id = id; m.peer = peer; m.mine = true; m.text = text; m.song = song; m.at = System.currentTimeMillis(); m.onServer = true;
            put(m, peerName);
            changed();
            return null;
        } catch (Nv112Friends.NotReady n) {
            return n.code == 403 ? Nv157Am.denied("ch113_denied") : "ch113_fail";   // r6-am
        } catch (Throwable t) { Log.w(TAG, "113 send", t); return "ch113_fail"; }
    }

    /** Delete my message: from the server if still there, plus a "del" note so a delivered copy disappears too. */
    static void deleteMine(Msg m) {
        try {
            for (String cid : chunkMailIds(m.id, m.song)) Nv113Social.deleteMail(m.peer, cid);   // r22 task 13: media chunks too
            try { Nv113Social.send(m.peer, "", "", "del", m.id); } catch (Throwable ignored) {}
        } catch (Throwable t) { Log.w(TAG, "113 del", t); }
        Nv178Chat.dropMedia(NvCtx.ctx(), m.id);
        removeLocal(m.peer, m.id);
        changed();
    }

    /** Mail doc ids to delete for one of my messages: the chunk ids for media, else the message id itself. */
    static List<String> chunkMailIds(String id, String song) {
        List<String> out = new ArrayList<String>();
        try {
            String cids = new JSONObject(song == null ? "{}" : song).optString("cids");
            if (cids.length() > 0) for (String c : cids.split(",")) if (c.length() > 0) out.add(c);
        } catch (Throwable ignored) {}
        if (out.isEmpty()) out.add(id);
        return out;
    }

    static String newMid() {
        return Long.toString(System.currentTimeMillis(), 36) + Long.toHexString(Double.doubleToLongBits(Math.random())).substring(0, 8);
    }

    /**
     * r22 task 13: send photo/video/voice as base64 chunks over the existing mailbox
     * (rules 1.27: text<=2000, song<=2000, type msg/del — no rules change, no new path).
     * The local message appears only after every chunk was accepted; chunk mail ids are
     * kept in the local envelope so the 30-day cleanup and delete-for-everyone still work.
     * Returns null when sent, otherwise a translation key.
     */
    static String sendMedia(String peer, String peerName, String kind, String mime, byte[] data, int durSec, int w, int h, String caption) {
        return sendMedia(peer, peerName, kind, mime, data, durSec, w, h, caption, null);
    }
    static String sendMedia(String peer, String peerName, String kind, String mime, byte[] data, int durSec, int w, int h, String caption, String localPath) {
        String am157 = Nv157Am.block(); if (am157 != null) return am157;
        if (data == null || data.length == 0 || data.length > Nv178ChatPure.MAX_MEDIA_BYTES
                || !Nv178ChatPure.isMediaKind(kind) || !Nv178ChatPure.mimeOk(kind, mime)) return "ch178_media_fail";
        String cap = caption == null ? "" : caption.trim();
        if (cap.length() > Nv178ChatPure.MAX_CAPTION) cap = cap.substring(0, Nv178ChatPure.MAX_CAPTION);
        String b64 = Base64.encodeToString(data, Base64.NO_WRAP);
        List<String> parts = Nv178ChatPure.split(b64);
        if (parts.isEmpty()) return "ch178_media_fail";
        String mid = newMid();
        List<String> cids = new ArrayList<String>();
        try {
            for (int i = 0; i < parts.size(); i++) {
                String env = Nv178Chat.chunkEnvelope(mid, kind, mime, i, parts.size(), durSec, w, h, cap, labelFor(kind));
                String cid = Nv113Social.send(peer, parts.get(i), env, "msg", mid);
                if (cid == null) return Nv157Am.denied("ch113_fail");
                cids.add(cid);
            }
        } catch (Nv112Friends.NotReady nr) {
            return nr.code == 403 ? Nv157Am.denied("ch113_denied") : "ch113_fail";
        } catch (Throwable t) { Log.w(TAG, "178 sendMedia", t); return "ch113_fail"; }
        if (!Nv178Chat.writeMedia(NvCtx.ctx(), mid, mime, data)) return "ch178_media_fail";
        Msg m = new Msg();
        m.id = mid; m.peer = peer; m.mine = true; m.text = cap; m.at = System.currentTimeMillis(); m.onServer = true;
        try {
            JSONObject env = new JSONObject(Nv178Chat.envelope(kind, mime, durSec, w, h, labelFor(kind)));
            StringBuilder sb = new StringBuilder();
            for (String c : cids) { if (sb.length() > 0) sb.append(','); sb.append(c); }
            env.put("cids", sb.toString());   // local only, never sent
            if (localPath != null) env.put("lp", localPath);   // r23: sender's local original video, never sent
            m.song = env.toString();
        } catch (Throwable t) { m.song = Nv178Chat.envelope(kind, mime, durSec, w, h, labelFor(kind)); }
        put(m, peerName);
        changed();
        return null;
    }

    /** r22 task 13: emoji reaction on a message, synced through the same mailbox (ref = message id). */
    static String sendReaction(String peer, String msgId, String emoji) {
        String am157 = Nv157Am.block(); if (am157 != null) return am157;
        if (!Nv178ChatPure.reactionOk(emoji) || msgId == null) return "ch113_fail";
        try {
            String id = Nv113Social.send(peer, emoji, Nv178Chat.reactEnvelope(emoji), "msg", msgId);
            if (id == null) return Nv157Am.denied("ch113_fail");
            applyReaction(peer, msgId, emoji, true);
            changed();
            return null;
        } catch (Nv112Friends.NotReady nr) {
            return nr.code == 403 ? Nv157Am.denied("ch113_denied") : "ch113_fail";
        } catch (Throwable t) { Log.w(TAG, "178 react", t); return "ch113_fail"; }
    }

    /** r22 task 13: location card. Only ever called from the explicit Send tap in the location sheet. */
    static String sendLocation(String peer, String peerName, double lat, double lng, String label) {
        String am157 = Nv157Am.block(); if (am157 != null) return am157;
        String lab = label == null ? "" : label.trim();
        if (lab.length() > 120) lab = lab.substring(0, 120);
        String env = Nv178Chat.locEnvelope(lat, lng, lab.length() > 0 ? lab : labelFor("loc"));
        String text = "\uD83D\uDCCD " + (lab.length() > 0 ? lab : labelFor("loc"));
        try {
            String id = Nv113Social.send(peer, text, env, "msg", null);
            if (id == null) return Nv157Am.denied("ch113_fail");
            Msg m = new Msg();
            m.id = id; m.peer = peer; m.mine = true; m.text = text; m.song = env;
            m.at = System.currentTimeMillis(); m.onServer = true;
            put(m, peerName);
            changed();
            return null;
        } catch (Nv112Friends.NotReady nr) {
            return nr.code == 403 ? Nv157Am.denied("ch113_denied") : "ch113_fail";
        } catch (Throwable t) { Log.w(TAG, "178 loc", t); return "ch113_fail"; }
    }

    static String songJson(String id, String title, String artist, String thumb) {
        try { return new JSONObject().put("i", id).put("t", title == null ? "" : title).put("a", artist == null ? "" : artist).put("th", thumb == null ? "" : thumb).toString(); }
        catch (Throwable t) { return ""; }
    }

    static void play(final String song) {
        // r23 task 11: was NvUtil.play -> PlayerConnection of the CURRENT activity (chat act
        // is not MainActivity) -> "Pemutar belum siap". Play via pc, else MusicService
        // directly (Nv142Ai.pcLess path), else bring MainActivity front and retry.
        try {
            JSONObject s = new JSONObject(song);
            NvYtm.Item it = new NvYtm.Item();
            it.kind = "song"; it.id = s.optString("i"); it.title = s.optString("t");
            String a = s.optString("a");
            if (a.length() > 0) { it.artistName = a; it.subtitle = a; }
            String th = s.optString("th");
            it.thumb = th.length() > 0 ? th : "https://i.ytimg.com/vi/" + it.id + "/hqdefault.jpg";
            if (it.id == null || it.id.length() == 0) return;
            if (Nv142Ai.play(it)) return;
            try {
                android.content.Context c = NvCtx.ctx();
                android.content.Intent in = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
                if (in != null) { in.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK); c.startActivity(in); }
            } catch (Throwable ignored) {}
            final NvYtm.Item fit = it;
            NvUtil.MAIN.postDelayed(new Runnable() { public void run() {
                if (!Nv142Ai.play(fit)) NvUtil.toast(Nv105T.t("of144_noplayer"));
            }}, 900);
        } catch (Throwable t) { Log.w(TAG, "113 play", t); }
    }

    /** The song playing now as a song card, or null. */
    static String currentSongJson() {
        try {
            String[] s = NvFb.currentSong();
            if (s == null || s[0] == null) return null;
            return songJson(s[0], s[1], s[2], "https://i.ytimg.com/vi/" + s[0] + "/hqdefault.jpg");
        } catch (Throwable t) { return null; }
    }
}
