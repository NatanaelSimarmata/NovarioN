package com.novarion.app.nv;

import java.util.ArrayList;
import java.util.List;


public final class Nv140Yt {
    private Nv140Yt() {}


    public static final class Res<T> {
        public boolean ok; public T v; public String err; public String code;
        public static <T> Res<T> ok(T v) { Res<T> r = new Res<T>(); r.ok = true; r.v = v; return r; }
        public static <T> Res<T> err(String code, String msg) { Res<T> r = new Res<T>(); r.ok = false; r.code = code; r.err = msg; return r; }
    }


    public static final class Video {
        public String id;
        public String title;
        public String channel;
        public String channelId;
        public String channelThumb;
        public String thumb;
        public String duration;
        public String views;
        public String published;
        public boolean live;
        public boolean upcoming;
        public boolean shorts;
        public String setVideoId;
        public String feedbackToken;
        public String nvHead;
    }

    public static final class Channel {
        public String id, name, thumb, handle, subs, banner, description;
        public boolean subscribed;
        public boolean notifyOn;

        public boolean verified;
        public String videoCount;
        public String linkSummary;
        public List<String[]> links = new ArrayList<String[]>();
        public String joinDate, totalViews, country;
        public boolean hasMembership; public String joinUrl;
        public List<Tab> tabs = new ArrayList<Tab>();
    }


    public static final class Tab { public String key, title, params; }


    public static final class DlMeta {
        public String videoId, title, description, likes, views, viewsFull, dateText, published;
        public String channel, channelId, channelThumb, channelSubs;
        public long savedAt;
        public String thumb;
        public String thumbFile;
        public String channelThumbFile;
        public boolean complete;
    }


    public static final class Page<T> {
        public List<T> items = new ArrayList<T>();
        public String cont;
        public List<String> chips;
        public List<String> chipConts;
        public String note;
        public String countText;
        public String createParams;
    }


    public static final class Details {
        public Video video;
        public Channel channel;
        public String description;
        public String likes;
        public int likeStatus;
        public String viewsFull, dateText;
        public String commentsCount;
        public String commentsCont;
        public String liveChatCont;
        public boolean live;
        public boolean savedWL;
        public List<Video> related = new ArrayList<Video>();
        public String relatedCont;
        public String likeParams, dislikeParams, removeLikeParams;

        public List<Video> shortsShelf = new ArrayList<Video>();
        public String handle;
    }

    public static final class Comment {
        public String id, author, authorThumb, authorChannelId, text, published, likes;
        public int replyCount; public String repliesCont;
        public boolean byOwner, pinned, hearted, liked;
        public String actionParamsLike, actionParamsUnlike;
        public String replyParams;
        public String videoId;
    }

    public static final class ChatMsg {
        public String id, author, authorThumb, text; public long tsUsec;
        public boolean member, moderator, owner, superChat; public String amount;
    }

    public static final class ChatPage {
        public List<ChatMsg> items = new ArrayList<ChatMsg>();
        public String cont; public long pollMs = 3000;
        public String sendParams;
        public String sendBlockedReason;
    }


    public static final class Playlist {
        public String id, title, thumb, count; public boolean containsVideo; public boolean isWL;
    }


    public static final class Account {
        public String name, email, handle, thumb, channelId;
    }


    public static final class StreamOpt {
        public int height;
        public String label;
        public boolean needsMerge;
        public long approxBytes;
        public Object handle;
    }
}
