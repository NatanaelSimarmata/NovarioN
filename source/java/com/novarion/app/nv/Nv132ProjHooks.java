package com.novarion.app.nv;

import android.app.Activity;
import org.json.JSONObject;


final class Nv132ProjHooks {
    static void openLv(Activity a, String id, JSONObject st) throws Exception { if (Nv139Guest.blockProject(a)) return;  if (!st.has("look")) st.put("look", 0);  Nv122Ed.openSaved(new Nv122Lv(a), id, st); }
    static void openPv(Activity a, String id, JSONObject st) throws Exception { if (Nv139Guest.blockProject(a)) return;  Nv122Ed.openSaved(new Nv122Lv(a), id, st); }
    static void openVid(Activity a, String id, JSONObject st) throws Exception { if (Nv139Guest.blockProject(a)) return;  Nv122Ed.openSaved(new Nv122Lv(a), id, st); }
}
