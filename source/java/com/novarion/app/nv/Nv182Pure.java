package com.novarion.app.nv;

import java.util.Calendar;


public final class Nv182Pure {
    private Nv182Pure() {}


    public static int[] windowSize(int displayW, int displayH) {
        return new int[]{Math.max(1, displayW), Math.max(1, displayH)};
    }


    public static String senderName(boolean mine, String peerName, String youLabel) {
        if (mine) return youLabel != null && youLabel.trim().length() > 0 ? youLabel.trim() : "You";
        return peerName != null && peerName.trim().length() > 0 ? peerName.trim() : "?";
    }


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


    public static boolean downloadVisible(boolean exists, long length) {
        return exists && length > 0;
    }
}
