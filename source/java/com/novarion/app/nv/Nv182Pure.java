package com.novarion.app.nv;

import java.util.Calendar;

/**
 * NovarioN 1.23 r26 pure logic (qa182). No Android classes. Public: cross-package rule.
 * Chat photo/video preview, WhatsApp style: truly fullscreen window (r25 dialog
 * wrapped its content, so the preview only filled half the screen), header with
 * sender + time, ONE download button top-right. Pinch zoom/pan/double-tap stay
 * in Nv181Pure/Nv113ChatAct.zoomTouch, unchanged.
 */
public final class Nv182Pure {
    private Nv182Pure() {}

    /** Dialog window must be the FULL display, never wrap-content (r25 half screen). */
    public static int[] windowSize(int displayW, int displayH) {
        return new int[]{Math.max(1, displayW), Math.max(1, displayH)};
    }

    /** Header title: own media reads as "You", peer media as the peer's name. */
    public static String senderName(boolean mine, String peerName, String youLabel) {
        if (mine) return youLabel != null && youLabel.trim().length() > 0 ? youLabel.trim() : "You";
        return peerName != null && peerName.trim().length() > 0 ? peerName.trim() : "?";
    }

    /** 0 = today, 1 = yesterday, 2 = older (or invalid), in the device timezone. */
    public static int dayKind(long at, long now) {
        if (at <= 0 || now <= 0) return 2;
        Calendar a = Calendar.getInstance(); a.setTimeInMillis(at);
        Calendar n = Calendar.getInstance(); n.setTimeInMillis(now);
        if (sameDay(a, n)) return 0;
        n.add(Calendar.DAY_OF_YEAR, -1);
        return sameDay(a, n) ? 1 : 2;
    }
    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    /** The single download button only makes sense for a real local file. */
    public static boolean downloadVisible(boolean exists, long length) {
        return exists && length > 0;
    }
}
