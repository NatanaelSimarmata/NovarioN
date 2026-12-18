package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import com.metrolist.music.models.MediaMetadata;


public final class Nv176Player {
    private Nv176Player() {}

    static final String TAG = "Nv176Player";

    static {
        Nv105T.p("pm176_share", "Share with a friend", "Bagi ke teman", "Partager avec un ami",
                "Megosztás baráttal", "友達に共有", "分享給朋友");
    }


    public static String shareLabel() { return Nv105T.t("pm176_share"); }


    public static boolean shareToFriend(Context c, MediaMetadata md) {
        if (md == null) return false;
        String artist = "";
        try { artist = Nv119Menu.artists(md); } catch (Throwable ignored) {}
        return shareToFriend(c, md.id, md.title, artist);
    }


    public static boolean shareToFriend(Context c, String id, String title, String artist) {
        if (c == null || !Nv176PlayerPure.shareable(id)) return false;
        try {
            Intent i = new Intent(c, Nv113Share.class);
            i.setAction(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, Nv176PlayerPure.shareText(id));
            i.putExtra(Intent.EXTRA_SUBJECT, Nv176PlayerPure.shareSubject(title, artist));
            i.putExtra(Nv256Share.EXTRA_INTERNAL, true);
            if (!(c instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            Nv145Pl.shareLaunched();
            c.startActivity(i);
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "shareToFriend", t);
            return false;
        }
    }
}
