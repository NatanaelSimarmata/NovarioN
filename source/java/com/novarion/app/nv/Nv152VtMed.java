package com.novarion.app.nv;

import android.net.Uri;

/** One picked photo / clip (reference). */
final class Nv152VtMed {
    Uri u;
    boolean video;
    Nv152VtMed() {}
    Nv152VtMed(Uri u, boolean video) { this.u = u; this.video = video; }
    Nv152VtMed copy() { return new Nv152VtMed(u, video); }
    String key() { return u == null ? "" : u.toString(); }
}
