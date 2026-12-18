package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.03 vc40 — YouTube mode SHARED CONTRACT (coordinator-owned). Data models + API entry points.
 * Implementations live in the owners' files:
 *   Nv140YtApi    (worker "core")   : InnerTube WEB client with the user's cookies (no ads ever requested/rendered)
 *   Nv140YtStream (worker "dl")     : stream resolution + file download (player has its own playback path)
 * Everything is blocking: call from a background thread. Never throws: errors come back as Res.err.
 * DO NOT change existing signatures here; ask the coordinator (add new members only, comment "// added by <worker>").
 */
public final class Nv140Yt {
    private Nv140Yt() {}

    /** Generic result. ok==false -> err holds a short Indonesian message, code a machine reason ("auth","net","parse","rules"). */
    public static final class Res<T> {
        public boolean ok; public T v; public String err; public String code;
        public static <T> Res<T> ok(T v) { Res<T> r = new Res<T>(); r.ok = true; r.v = v; return r; }
        public static <T> Res<T> err(String code, String msg) { Res<T> r = new Res<T>(); r.ok = false; r.code = code; r.err = msg; return r; }
    }

    /** A video tile / list row (also used for Shorts and live). */
    public static final class Video {
        public String id;            // videoId
        public String title;
        public String channel;       // channel name
        public String channelId;     // UC...
        public String channelThumb;  // avatar url (may be null)
        public String thumb;         // best thumbnail url
        public String duration;      // "12:34" (null for live)
        public String views;         // "1,2 jt x ditonton" text as given by YouTube
        public String published;     // "2 hari yang lalu"
        public boolean live;         // currently live
        public boolean upcoming;
        public boolean shorts;
        public String setVideoId;    // playlist item id (WL/playlists) for removal; may be null
        public String feedbackToken; // added by core: "remove from watch history" token (items from Nv140YtApi.history only)
        public String nvHead;        // r6-yt: non-null = section header row of the empty-Beranda filler (id stays null), see Nv157Yt
    }

    public static final class Channel {
        public String id, name, thumb, handle, subs, banner, description;
        public boolean subscribed;
        public boolean notifyOn;
        // added by coordinator vc41 (filled by worker "chan"; watch page may fill verified/joinUrl too)
        public boolean verified;
        public String videoCount;     // "6,3 rb video"
        public String linkSummary;    // "Instagram dan 2 link lainnya"
        public List<String[]> links = new ArrayList<String[]>(); // {title, url}
        public String joinDate, totalViews, country;            // about sheet
        public boolean hasMembership; public String joinUrl;     // Gabung -> official page (null = none)
        public List<Tab> tabs = new ArrayList<Tab>();            // only tabs the channel really has (Toko only if store)
    }

    /** added by coordinator vc41: channel tab. key = home|videos|shorts|live|playlists|posts|store */
    public static final class Tab { public String key, title, params; }

    /** added by coordinator vc41: metadata saved with each download (worker "dl"). */
    public static final class DlMeta {
        public String videoId, title, description, likes, views, viewsFull, dateText, published;
        public String channel, channelId, channelThumb, channelSubs;
        public long savedAt;
        public String thumb;            // added by dl: video thumbnail url
        public String thumbFile;        // added by dl: local video thumbnail (offline), null if none
        public String channelThumbFile; // added by dl: local channel avatar (offline), null if none
        public boolean complete;        // added by dl: true = filled from watch-page Details (false = only title/channel/views from the tile)
    }

    /** A page of a feed with optional continuation token. */
    public static final class Page<T> {
        public List<T> items = new ArrayList<T>();
        public String cont;          // null = end
        public List<String> chips;   // home/search chips (optional)
        public List<String> chipConts; // added by core: continuation per chip (same order as chips); pass as cont to home()
        public String note;          // added by core: YouTube's own empty-feed note (e.g. watch history off), else null
        public String countText;     // added by core: comments page 1 -> "2.463.633 Komentar"
        public String createParams;  // added by core: comments page 1 -> createCommentParams (signed in only)
    }

    /** Watch-page details (from /next + /player metadata). */
    public static final class Details {
        public Video video;          // basic info
        public Channel channel;      // with subscribed flag
        public String description;
        public String likes;         // like count text
        public int likeStatus;       // 1 liked, -1 disliked, 0 none
        public String viewsFull, dateText;
        public String commentsCount; // text
        public String commentsCont;  // continuation for first comments page (null = disabled)
        public String liveChatCont;  // continuation for live chat (live only)
        public boolean live;
        public boolean savedWL;      // in Watch later if known
        public List<Video> related = new ArrayList<Video>();
        public String relatedCont;
        public String likeParams, dislikeParams, removeLikeParams; // optional params from /next
        // added by coordinator vc41 (worker "watch")
        public List<Video> shortsShelf = new ArrayList<Video>(); // Shorts shelf under comments (may be empty)
        public String handle;                                    // "@EpicBattle..." (null -> channel name)
    }

    public static final class Comment {
        public String id, author, authorThumb, authorChannelId, text, published, likes;
        public int replyCount; public String repliesCont;
        public boolean byOwner, pinned, hearted, liked;
        public String actionParamsLike, actionParamsUnlike; // perform_comment_action params
        public String replyParams;   // added by core: createReplyParams (signed in only)
        public String videoId;       // added by core
    }

    public static final class ChatMsg {
        public String id, author, authorThumb, text; public long tsUsec;
        public boolean member, moderator, owner, superChat; public String amount;
    }

    public static final class ChatPage {
        public List<ChatMsg> items = new ArrayList<ChatMsg>();
        public String cont; public long pollMs = 3000;
        public String sendParams;    // params for live_chat/send_message (null = can't send: members-only/slow/etc)
        public String sendBlockedReason;
    }

    /** Playlist the user owns, for the "Simpan" sheet. */
    public static final class Playlist {
        public String id, title, thumb, count; public boolean containsVideo; public boolean isWL;
    }

    /** Signed-in YouTube account summary. */
    public static final class Account {
        public String name, email, handle, thumb, channelId;
    }

    /** Stream choice for playback / download (filled by Nv140YtStream). */
    public static final class StreamOpt {
        public int height;           // 144..1440 (0 = audio only)
        public String label;         // "1080p", "2K (1440p)", "720p60"
        public boolean needsMerge;   // separate video+audio
        public long approxBytes;     // -1 unknown
        public Object handle;        // implementation-specific
    }
}
