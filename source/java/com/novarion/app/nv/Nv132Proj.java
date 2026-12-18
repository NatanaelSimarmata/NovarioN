package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.app.Fragment;
import android.app.FragmentManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import org.json.JSONObject;

/**
 * NovarioN 1.22 vc32 (task 9): saved Buat Proyek projects.
 * One JSON file per project ("*.nvproj"); photos / videos / songs are stored as references (Uri, song id), never copied.
 * Location (Pengaturan › Penyimpanan › Lokasi simpan proyek): Folder HP = Documents/NovarioN (default, stays after
 * uninstall) or Di dalam aplikasi (app files, removed with the app). Switching moves the existing projects.
 * After a reinstall Android 11+ no longer lets the app read files the old install created there, so the user is asked
 * once to allow the folder (system folder picker, SAF); the projects are then read and written through that grant.
 */
final class Nv132Proj {
    static final String TAG = "NvProj", PREF = "nv132_proj", EXT = ".nvproj";
    static final int LOC_PHONE = 0, LOC_APP = 1;
    static final String T_POSTER = "poster", T_LV = "lv", T_PV = "pv", T_VID = "vid";   // 1.01 vc38: vid = merged Video

    static void init() {
        Nv105T.p("pj132_saved", "Saved projects", "Proyek tersimpan", "Projets enregistrés", "Mentett projektek", "保存したプロジェクト", "已儲存的專案");
        Nv105T.p("pj132_exit_q", "Leave this project?", "Keluar dari proyek ini?", "Quitter ce projet ?", "Kilépsz a projektből?", "このプロジェクトを終了しますか?", "要離開這個專案嗎?");
        Nv105T.p("pj132_save", "Save", "Simpan", "Enregistrer", "Mentés", "保存", "儲存");
        Nv105T.p("pj132_discard", "Discard project", "Batalkan proyek", "Abandonner le projet", "Projekt elvetése", "プロジェクトを破棄", "捨棄專案");
        Nv105T.p("pj132_discard_s", "All changes are removed", "Semua perubahan dihapus", "Toutes les modifications sont supprimées", "Minden módosítás elvész", "すべての変更が消えます", "所有變更都會移除");
        Nv105T.p("pj132_keep", "Keep editing", "Lanjut edit", "Continuer", "Szerkesztés folytatása", "編集を続ける", "繼續編輯");
        Nv105T.p("pj132_saved_t", "Project saved", "Proyek disimpan", "Projet enregistré", "Projekt mentve", "保存しました", "已儲存專案");
        Nv105T.p("pj132_save_fail", "Couldn't save the project", "Proyek gagal disimpan", "Échec de l'enregistrement", "Nem sikerült menteni", "保存できませんでした", "無法儲存專案");
        Nv105T.p("pj132_open", "Continue editing", "Lanjut edit", "Continuer la modification", "Szerkesztés folytatása", "編集を続ける", "繼續編輯");
        Nv105T.p("pj132_del", "Delete project", "Hapus proyek", "Supprimer le projet", "Projekt törlése", "プロジェクトを削除", "刪除專案");
        Nv105T.p("pj132_del_q", "Delete this saved project? Your photos, videos and songs stay.", "Hapus proyek tersimpan ini? Foto, video, dan lagumu tetap ada.",
                "Supprimer ce projet ? Vos photos, vidéos et titres restent.", "Törlöd a mentett projektet? A fotók, videók és dalok megmaradnak.", "このプロジェクトを削除しますか?写真・動画・曲は残ります。", "要刪除這個專案嗎?你的相片、影片和歌曲會保留。");
        Nv105T.p("pj132_missing", "Some photos/videos are no longer on this phone", "Beberapa foto/video sudah tidak ada di HP", "Certaines photos/vidéos ne sont plus sur ce téléphone", "Néhány fotó/videó már nincs a telefonon", "一部の写真・動画が見つかりません", "部分相片/影片已不在手機上");
        Nv105T.p("pj132_loc", "Project save location", "Lokasi simpan proyek", "Emplacement des projets", "Projektek helye", "プロジェクトの保存先", "專案儲存位置");
        Nv105T.p("pj132_loc_phone", "Phone folder (Documents/NovarioN)", "Folder HP (Documents/NovarioN)", "Dossier du téléphone (Documents/NovarioN)", "Telefonmappa (Documents/NovarioN)", "端末のフォルダ (Documents/NovarioN)", "手機資料夾 (Documents/NovarioN)");
        Nv105T.p("pj132_loc_phone_s", "Stays after uninstalling", "Tetap ada walau aplikasi dihapus", "Conservé après désinstallation", "Eltávolítás után is megmarad", "アンインストール後も残ります", "解除安裝後仍保留");
        Nv105T.p("pj132_loc_app", "Inside the app", "Di dalam aplikasi", "Dans l'application", "Az alkalmazáson belül", "アプリ内", "應用程式內");
        Nv105T.p("pj132_loc_app_s", "Removed together with the app", "Ikut terhapus bila aplikasi dihapus", "Supprimé avec l'application", "Az alkalmazással együtt törlődik", "アプリと一緒に削除されます", "會隨應用程式一起刪除");
        Nv105T.p("pj132_loc_sub", "%1$s · %2$d projects · %3$s", "%1$s · %2$d proyek · %3$s", "%1$s · %2$d projets · %3$s", "%1$s · %2$d projekt · %3$s", "%1$s · %2$d 件 · %3$s", "%1$s · %2$d 個專案 · %3$s");
        Nv105T.p("pj132_moved", "Projects moved", "Proyek dipindahkan", "Projets déplacés", "Projektek áthelyezve", "移動しました", "已移動專案");
        Nv105T.p("pj132_phone_na", "The phone folder isn't available here; saved inside the app", "Folder HP tidak bisa dipakai di HP ini; disimpan di dalam aplikasi",
                "Dossier indisponible ; enregistré dans l'application", "A mappa nem érhető el; az alkalmazásba mentve", "端末フォルダを使えないためアプリ内に保存しました", "無法使用手機資料夾,已存在應用程式內");
        Nv105T.p("pj132_saf_q", "NovarioN found projects from before the app was reinstalled in Documents/NovarioN. Allow access to that folder to open them?",
                "NovarioN menemukan proyek lama (sebelum aplikasi dipasang ulang) di Documents/NovarioN. Izinkan akses folder itu supaya bisa dibuka?",
                "Des projets d'avant la réinstallation sont dans Documents/NovarioN. Autoriser l'accès à ce dossier ?", "Régi projektek vannak a Documents/NovarioN mappában. Engedélyezed a hozzáférést?",
                "再インストール前のプロジェクトが Documents/NovarioN にあります。フォルダへのアクセスを許可しますか?", "在 Documents/NovarioN 找到重新安裝前的專案。要允許存取該資料夾嗎?");
        Nv105T.p("pj132_saf_ok", "Allow", "Izinkan", "Autoriser", "Engedélyezés", "許可", "允許");
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }
    static SharedPreferences sp(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }
    static int loc(Context c) { return sp(c).getInt("loc", LOC_PHONE); }

    static File phoneDir() { return new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "NovarioN"); }
    static File appDir(Context c) { return new File(c.getFilesDir(), "projects"); }
    /** Folder HP needs direct file access to Documents (Android 11+, or 8–9 with the storage permission). */
    static boolean phoneOk(Context c) {
        if (Build.VERSION.SDK_INT == 29) return false;
        if (Build.VERSION.SDK_INT < 29 && c.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) return false;
        return true;
    }
    static File dir(Context c) {
        File d = loc(c) == LOC_PHONE && phoneOk(c) ? phoneDir() : appDir(c);
        if (!d.exists()) d.mkdirs();
        return d;
    }
    static Uri tree(Context c) { String s = sp(c).getString("tree", null); return s == null ? null : Uri.parse(s); }

    // =================================================================== entries
    static final class Meta {
        String id, type, name; long updated, size; File file; Uri doc;
    }

    static List<Meta> list(Context c) {
        List<Meta> out = new ArrayList<Meta>();
        java.util.Set<String> seen = new java.util.HashSet<String>();
        File d = dir(c);
        File[] fs = d.listFiles();
        if (fs != null) for (File x : fs) {
            if (!x.getName().endsWith(EXT)) continue;
            Meta m = new Meta(); m.file = x; m.id = x.getName().substring(0, x.getName().length() - EXT.length()); m.size = x.length(); m.updated = x.lastModified();
            if (!x.canRead()) continue;   // made by an earlier install -> read through the folder grant below
            if (head(c, m)) { out.add(m); seen.add(m.id); }
        }
        if (loc(c) == LOC_PHONE && tree(c) != null) for (Meta m : listTree(c)) if (!seen.contains(m.id) && head(c, m)) out.add(m);
        Collections.sort(out, new Comparator<Meta>() { public int compare(Meta a, Meta b) { return Long.compare(b.updated, a.updated); } });
        return out;
    }

    static boolean head(Context c, Meta m) {
        try { JSONObject j = new JSONObject(read(c, m)); m.type = j.optString("type"); m.name = j.optString("name"); m.updated = j.optLong("updated", m.updated); return m.type.length() > 0; }
        catch (Throwable e) { return false; }
    }

    static List<Meta> listTree(Context c) {
        List<Meta> out = new ArrayList<Meta>();
        Uri tr = tree(c);
        if (tr == null) return out;
        Cursor q = null;
        try {
            Uri ch = DocumentsContract.buildChildDocumentsUriUsingTree(tr, DocumentsContract.getTreeDocumentId(tr));
            q = c.getContentResolver().query(ch, new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_SIZE, DocumentsContract.Document.COLUMN_LAST_MODIFIED}, null, null, null);
            while (q != null && q.moveToNext()) {
                String nm = q.getString(1);
                if (nm == null || !nm.endsWith(EXT)) continue;
                Meta m = new Meta(); m.id = nm.substring(0, nm.length() - EXT.length()); m.size = q.getLong(2); m.updated = q.getLong(3);
                m.doc = DocumentsContract.buildDocumentUriUsingTree(tr, q.getString(0));
                out.add(m);
            }
        } catch (Throwable e) { Log.w(TAG, "tree list", e); }
        finally { if (q != null) q.close(); }
        return out;
    }

    static String read(Context c, Meta m) throws Exception {
        InputStream in = m.doc != null ? c.getContentResolver().openInputStream(m.doc) : new FileInputStream(m.file);
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[16384]; int n;
            while ((n = in.read(b)) > 0) bo.write(b, 0, n);
            return bo.toString("UTF-8");
        } finally { in.close(); }
    }

    static JSONObject load(Context c, Meta m) throws Exception { return new JSONObject(read(c, m)); }

    /** Saves (new id when id == null); returns the id. */
    static String save(Context c, String id, String type, String name, JSONObject state) throws Exception {
        if (id == null) id = type + "-" + System.currentTimeMillis();
        JSONObject j = new JSONObject();
        j.put("v", 1); j.put("type", type); j.put("name", name == null ? "" : name); j.put("updated", System.currentTimeMillis()); j.put("state", state);
        byte[] data = j.toString().getBytes("UTF-8");
        if (loc(c) == LOC_PHONE && !phoneOk(c)) { sp(c).edit().putInt("loc", LOC_APP).apply(); NvUtil.toast(t("pj132_phone_na")); }
        // an old-install file in the phone folder: write through the folder grant
        for (Meta m : loc(c) == LOC_PHONE ? listTree(c) : new ArrayList<Meta>()) {
            if (id.equals(m.id)) {
                OutputStream o = c.getContentResolver().openOutputStream(m.doc, "wt");
                try { o.write(data); } finally { o.close(); }
                return id;
            }
        }
        File d = dir(c), tmp = new File(d, id + EXT + ".tmp"), out = new File(d, id + EXT);
        OutputStream o = new FileOutputStream(tmp);
        try { o.write(data); } finally { o.close(); }
        if (out.exists() && !out.delete()) throw new IllegalStateException("replace");
        if (!tmp.renameTo(out)) throw new IllegalStateException("rename");
        return id;
    }

    static boolean delete(Context c, Meta m) {
        try { if (m.doc != null) return DocumentsContract.deleteDocument(c.getContentResolver(), m.doc); return m.file.delete(); }
        catch (Throwable e) { Log.w(TAG, "delete", e); return false; }
    }

    static long size(Context c) { long s = 0; for (Meta m : list(c)) s += m.size; return s; }

    /** Moves every project to the other location (Pengaturan › Penyimpanan). */
    static void move(Context c, int to) {
        if (to == loc(c)) return;
        if (to == LOC_PHONE && !phoneOk(c)) { NvUtil.toast(t("pj132_phone_na")); return; }
        List<Meta> all = list(c);
        List<String[]> data = new ArrayList<String[]>();
        for (Meta m : all) { try { data.add(new String[]{m.id, read(c, m)}); } catch (Throwable e) { Log.w(TAG, "move read", e); } }
        sp(c).edit().putInt("loc", to).apply();
        File d = dir(c);
        int ok = 0;
        for (String[] x : data) {
            try {
                OutputStream o = new FileOutputStream(new File(d, x[0] + EXT));
                try { o.write(x[1].getBytes("UTF-8")); } finally { o.close(); }
                ok++;
            } catch (Throwable e) { Log.w(TAG, "move write", e); }
        }
        if (ok == data.size()) for (Meta m : all) delete(c, m);   // remove the old copies only when every copy succeeded
        NvUtil.toast(t("pj132_moved"));
    }

    static String human(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return String.format(java.util.Locale.ROOT, "%.1f KB", b / 1024.0);
        return String.format(java.util.Locale.ROOT, "%.1f MB", b / 1048576.0);
    }

    // =================================================================== after a reinstall: one-time folder access (SAF)
    static void checkOld(final Activity a) {
        try {
            if (a == null || Build.VERSION.SDK_INT < 30 || loc(a) != LOC_PHONE || tree(a) != null || sp(a).getBoolean("saf_asked", false)) return;
            File[] fs = phoneDir().listFiles();
            boolean foreign = false;
            if (fs != null) for (File x : fs) if (x.getName().endsWith(EXT) && !x.canRead()) { foreign = true; break; }
            if (!foreign) {
                // listFiles hides files of other installs on some Android versions: also try a cheap existence probe
                String[] names = phoneDir().list();
                if (names == null || names.length == 0) return;
            }
            sp(a).edit().putBoolean("saf_asked", true).apply();
            Nv120Pl.confirm(a, t("pj132_saf_q"), t("pj132_saf_ok"), new Runnable() { public void run() { Grant.ask(a); } });
        } catch (Throwable e) { Log.w(TAG, "checkOld", e); }
    }

    public static final class Grant extends Fragment {
        static final int RQ = 0x4E84;
        public Grant() {}
        static void ask(Activity a) {
            try {
                FragmentManager fm = a.getFragmentManager();
                fm.beginTransaction().add(new Grant(), "nv132grant").commitAllowingStateLoss();
            } catch (Throwable t) { Log.w(TAG, "grant", t); }
        }
        @Override public void onCreate(android.os.Bundle b) {
            super.onCreate(b);
            if (b != null) return;
            try {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                if (Build.VERSION.SDK_INT >= 26) i.putExtra(DocumentsContract.EXTRA_INITIAL_URI, Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADocuments%2FNovarioN"));
                startActivityForResult(i, RQ);
            } catch (Throwable t) { Log.w(TAG, "tree", t); done(); }
        }
        @Override public void onActivityResult(int rq, int res, Intent data) {
            super.onActivityResult(rq, res, data);
            Uri u = data == null ? null : data.getData();
            if (rq == RQ && res == Activity.RESULT_OK && u != null) {
                try {
                    getActivity().getContentResolver().takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                    sp(getActivity()).edit().putString("tree", u.toString()).apply();
                } catch (Throwable t) { Log.w(TAG, "persist", t); }
            }
            done();
        }
        void done() { try { getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss(); } catch (Throwable ignored) {} }
    }

    // =================================================================== UI
    /** "Simpan / Batalkan proyek / Lanjut edit" when leaving an editor. */
    static void exitAsk(Activity a, final Runnable save, final Runnable discard) {
        Nv120.Th th = Nv120.th(a);
        LinearLayout col = Nv120Pl.col(a);
        col.setPadding(0, Nv120.dp(a, 18), 0, Nv120.dp(a, 18));
        TextView h = Nv120.tv(a, t("pj132_exit_q"), 18, th.fg, true);
        h.setPadding(Nv120.dp(a, 20), 0, Nv120.dp(a, 20), Nv120.dp(a, 8));
        col.addView(h);
        final Dialog[] d = new Dialog[1];
        col.addView(Nv120Pl.row(a, th, "save", t("pj132_save"), null, new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); save.run(); } }, true));
        col.addView(Nv120Pl.row(a, th, "trash", t("pj132_discard"), t("pj132_discard_s"), new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); discard.run(); } }, true));
        col.addView(Nv120Pl.row(a, th, "edit", t("pj132_keep"), null, new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); } }, true));
        d[0] = Nv120Pl.sheet(a, th, col);
        d[0].show();
    }

    /** Adds the "Proyek tersimpan" list to the Buat Proyek chooser. */
    static void addSaved(final Activity a, final Nv120.Th th, LinearLayout col, final Dialog[] d) {
        List<Meta> l;
        try { l = list(a); } catch (Throwable e) { Log.w(TAG, "list", e); return; }
        if (l.isEmpty()) return;
        TextView h = Nv120.tv(a, t("pj132_saved"), 15, th.fg2, true);
        h.setPadding(Nv120.dp(a, 20), Nv120.dp(a, 14), Nv120.dp(a, 20), Nv120.dp(a, 4));
        col.addView(h);
        java.text.DateFormat df = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT);
        for (final Meta m : l) {
            String icon = T_POSTER.equals(m.type) ? "image" : "play";
            String kind = T_POSTER.equals(m.type) ? t("po131_title") : t("vd138_title");   // 1.01 vc38: lv / pv / vid = Video
            String nm = m.name == null || m.name.length() == 0 ? kind : m.name;
            col.addView(Nv120Pl.row(a, th, icon, nm, kind + " \u00B7 " + df.format(new java.util.Date(m.updated)), new View.OnClickListener() { public void onClick(View v) {
                Nv120Pl.dismiss(d[0]);
                manage(a, m);
            }}, true));
        }
    }

    static void manage(final Activity a, final Meta m) {
        Nv120.Th th = Nv120.th(a);
        LinearLayout col = Nv120Pl.col(a);
        col.setPadding(0, Nv120.dp(a, 18), 0, Nv120.dp(a, 18));
        TextView h = Nv120.tv(a, m.name == null ? "" : m.name, 18, th.fg, true);
        h.setPadding(Nv120.dp(a, 20), 0, Nv120.dp(a, 20), Nv120.dp(a, 8));
        col.addView(h);
        final Dialog[] d = new Dialog[1];
        col.addView(Nv120Pl.row(a, th, "edit", t("pj132_open"), null, new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); open(a, m); } }, true));
        col.addView(Nv120Pl.row(a, th, "trash", t("pj132_del"), null, new View.OnClickListener() { public void onClick(View v) {
            Nv120Pl.dismiss(d[0]);
            Nv120Pl.confirm(a, t("pj132_del_q"), t("pj132_del"), new Runnable() { public void run() { delete(a, m); } });
        }}, true));
        d[0] = Nv120Pl.sheet(a, th, col);
        d[0].show();
    }

    static void open(Activity a, Meta m) {
        try {
            JSONObject j = load(a, m);
            JSONObject st = j.getJSONObject("state");
            if (T_POSTER.equals(m.type)) Nv131Poster.openSaved(a, m.id, st);
            else if (T_LV.equals(m.type)) Nv132ProjHooks.openLv(a, m.id, st);
            else if (T_VID.equals(m.type)) Nv132ProjHooks.openVid(a, m.id, st);
            else Nv132ProjHooks.openPv(a, m.id, st);
        } catch (Throwable e) { Log.w(TAG, "open", e); NvUtil.toast(t("lv121_fail")); }
    }

    /** Settings row text: location · count · size. */
    static String locSub(Context c) {
        List<Meta> l = list(c);
        long s = 0; for (Meta m : l) s += m.size;
        return f("pj132_loc_sub", t(loc(c) == LOC_PHONE ? "pj132_loc_phone" : "pj132_loc_app"), l.size(), human(s));
    }

    static void locPick(final Activity a, final Runnable refresh) {
        Nv120.Th th = Nv120.th(a);
        LinearLayout col = Nv120Pl.col(a);
        col.setPadding(0, Nv120.dp(a, 18), 0, Nv120.dp(a, 18));
        TextView h = Nv120.tv(a, t("pj132_loc"), 18, th.fg, true);
        h.setPadding(Nv120.dp(a, 20), 0, Nv120.dp(a, 20), Nv120.dp(a, 8));
        col.addView(h);
        final Dialog[] d = new Dialog[1];
        int cur = loc(a);
        String[] k = {"pj132_loc_phone", "pj132_loc_app"}, ks = {"pj132_loc_phone_s", "pj132_loc_app_s"};
        for (int i = 0; i < 2; i++) {
            final int to = i;
            col.addView(Nv120Pl.row(a, th, "library", (cur == i ? "\u2713  " : "") + t(k[i]), t(ks[i]), new View.OnClickListener() { public void onClick(View v) {
                Nv120Pl.dismiss(d[0]);
                new Thread(new Runnable() { public void run() { move(a.getApplicationContext(), to); NvUtil.MAIN.post(refresh); } }, "nv132-move").start();
            }}, true));
        }
        d[0] = Nv120Pl.sheet(a, th, col);
        d[0].show();
    }

    /** Takes a persistable read grant for a picked photo / video so a saved project can open it again later. */
    static void keep(Context c, Uri u) {
        try { c.getContentResolver().takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Throwable ignored) {}
    }
}
