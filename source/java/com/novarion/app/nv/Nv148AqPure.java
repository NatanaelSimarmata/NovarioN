package com.novarion.app.nv;

/** NovarioN 1.11 vc48 task 7 — where the Kualitas audio tier page opens (pure). */
final class Nv148AqPure {
    private Nv148AqPure() {}
    /** fromEqScreen = opened by a row inside "Volume Suara & Equalizer" (a Dialog window): the page must be a window
     *  above it (a NavHost page would sit behind the dialog). Elsewhere: normal NavHost page as before. */
    static boolean aboveCaller(boolean fromEqScreen) { return fromEqScreen; }
}
