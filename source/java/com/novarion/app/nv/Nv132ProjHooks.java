package com.novarion.app.nv;

import android.app.Activity;
import org.json.JSONObject;

/** NovarioN 1.22 vc32 (task 9): open saved Video lirik / Video gaya daftar putar projects.
 *  1.01 vc38 task 3: both old types (and the new "vid") open in the merged Video editor with the matching look. */
final class Nv132ProjHooks {
    static void openLv(Activity a, String id, JSONObject st) throws Exception { if (Nv139Guest.blockProject(a)) return; /* 1.02 vc39 guest */ if (!st.has("look")) st.put("look", 0); /* old Video lirik */ Nv122Ed.openSaved(new Nv122Lv(a), id, st); }   // 1.23 C7: always the playlist video (old Lyrics style migrates, Nv122Lv.restore)
    static void openPv(Activity a, String id, JSONObject st) throws Exception { if (Nv139Guest.blockProject(a)) return; /* 1.02 vc39 guest */ Nv122Ed.openSaved(new Nv122Lv(a), id, st); }
    static void openVid(Activity a, String id, JSONObject st) throws Exception { if (Nv139Guest.blockProject(a)) return; /* 1.02 vc39 guest */ Nv122Ed.openSaved(new Nv122Lv(a), id, st); }   // 1.23 C7: always the playlist video (old Lyrics style migrates, Nv122Lv.restore)
}
