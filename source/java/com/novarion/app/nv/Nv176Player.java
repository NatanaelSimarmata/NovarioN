package com.novarion.app.nv;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import com.metrolist.music.models.MediaMetadata;

/**
 * NovarioN 1.23 r22 worker B (task 7): "Bagi ke teman" shared helper for every player menu
 * (Nv119Menu Detail tab — Audio/Video/Vinyl/landscape all use it — and the Dynamic Island
 * menu in Nv154DiFx, which only needs the one hook documented in NOTES-176-player.md).
 *
 * Launches Nv113Share DIRECTLY (explicit component, EXTRA_TEXT = YouTube Music link,
 * EXTRA_SUBJECT = "Title — Artist"): no Android share sheet, the friend picker opens at once.
 * PUBLIC class + methods: callable cross-package (DI overlay context included; a non-Activity
 * context gets FLAG_ACTIVITY_NEW_TASK).
 */
public final class Nv176Player {
    private Nv176Player() {}

    static final String TAG = "Nv176Player";

    static {
        Nv105T.p("pm176_share", "Share with a friend", "Bagi ke teman", "Partager avec un ami",
                "Megosztás baráttal", "友達に共有", "分享給朋友");
    }

    /** Localized row label (6 languages). Reading it also registers the text (static init). */
    public static String shareLabel() { return Nv105T.t("pm176_share"); }

    /** Bagi ke teman for a song. Returns false when there is nothing shareable / launch failed. */
    public static boolean shareToFriend(Context c, MediaMetadata md) {
        if (md == null) return false;
        String artist = "";
        try { artist = Nv119Menu.artists(md); } catch (Throwable ignored) {}
        return shareToFriend(c, md.id, md.title, artist);
    }

    /** Bagi ke teman by id/title/artist (DI menu has the same MediaMetadata; kept for reuse). */
    public static boolean shareToFriend(Context c, String id, String title, String artist) {
        if (c == null || !Nv176PlayerPure.shareable(id)) return false;
        try {
            Intent i = new Intent(c, Nv113Share.class);
            i.setAction(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, Nv176PlayerPure.shareText(id));
            i.putExtra(Intent.EXTRA_SUBJECT, Nv176PlayerPure.shareSubject(title, artist));
            i.putExtra(Nv256Share.EXTRA_INTERNAL, true);   // 256: Bagi ke teman, bukan share masuk
            if (!(c instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            Nv145Pl.shareLaunched();   // r33 task 13: Vinyl must be back on return, menu gate or not
            c.startActivity(i);
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "shareToFriend", t);
            return false;
        }
    }
}
