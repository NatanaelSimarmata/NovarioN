package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.01 vc38 task 3: Galeri Template (Firestore, free Spark plan).
 *  templates/{id}  {by, an, name, nameLc, kind:'video', parts, dur, data (structure JSON <= 7000 chars), at}
 *  tplcount/{uid}  {n (0..10), last}   — every create / delete moves the counter by one in the same commit (rules check it)
 * Browse newest / search by name prefix / mine: everyone (also guests). Upload: Google-linked users only. Delete: owner.
 * Rules not published yet -> 403: friendly message, no crash.
 */
final class Nv138Gal {
    static final String TAG = "Nv138Gal";
    static final int MAX_MINE = 10;

    static {
        Nv105T.p("gal138_title", "Template Gallery", "Galeri Template", "Galerie de templates", "Sablongaléria", "テンプレートギャラリー", "範本庫");
        Nv105T.p("gal138_s", "Video templates from other users — use one and fill in your own songs and media",
                "Template video dari pengguna lain — pakai dan isi dengan lagu & media sendiri", "Templates vidéo d'autres utilisateurs — utilisez-en un avec vos titres",
                "Más felhasználók videósablonjai — használd a saját dalaiddal", "他のユーザーの動画テンプレート — 自分の曲とメディアで使えます", "其他使用者的影片範本 — 套用後放入自己的歌曲與媒體");
        Nv105T.p("gal138_up", "Upload this template", "Unggah template ini", "Publier ce template", "Sablon feltöltése", "このテンプレートをアップロード", "上傳此範本");
        Nv105T.p("gal138_up_s", "Only the structure is shared (parts, lengths, style, effects) — never your photos, videos or songs",
                "Hanya struktur yang dibagikan (bagian, durasi, gaya, efek) — foto, video, dan lagu kamu tidak ikut",
                "Seule la structure est partagée — jamais vos photos, vidéos ou titres", "Csak a szerkezet kerül megosztásra — a fotóid, videóid, dalaid nem",
                "共有されるのは構成だけです（写真・動画・曲は含まれません）", "只分享結構（片段、長度、風格、效果），不含你的相片、影片或歌曲");
        Nv105T.p("gal138_open", "Open the Template Gallery", "Buka Galeri Template", "Ouvrir la galerie", "Sablongaléria megnyitása", "ギャラリーを開く", "開啟範本庫");
        Nv105T.p("gal138_name", "Template name", "Nama template", "Nom du template", "Sablon neve", "テンプレート名", "範本名稱");
        Nv105T.p("gal138_send", "Upload", "Unggah", "Publier", "Feltöltés", "アップロード", "上傳");
        Nv105T.p("gal138_search", "Search by name", "Cari nama template", "Rechercher par nom", "Keresés név szerint", "名前で検索", "依名稱搜尋");
        Nv105T.p("gal138_new", "Newest", "Terbaru", "Récents", "Legújabb", "新着", "最新");
        Nv105T.p("gal138_mine", "Mine", "Punyaku", "Les miens", "Saját", "自分の", "我的");
        Nv105T.p("gal138_use", "Use", "Pakai", "Utiliser", "Használat", "使う", "套用");
        Nv105T.p("gal138_del", "Delete", "Hapus", "Supprimer", "Törlés", "削除", "刪除");
        Nv105T.p("gal138_del_q", "Delete this template from the gallery?", "Hapus template ini dari galeri?", "Supprimer ce template de la galerie ?",
                "Törlöd a sablont a galériából?", "このテンプレートをギャラリーから削除しますか？", "要從範本庫刪除此範本嗎？");
        Nv105T.p("gal138_load", "Loading…", "Memuat…", "Chargement…", "Betöltés…", "読み込み中…", "載入中…");
        Nv105T.p("gal138_empty", "No templates yet", "Belum ada template", "Aucun template", "Még nincs sablon", "テンプレートはまだありません", "尚無範本");
        Nv105T.p("gal138_off", "The Template Gallery is not active on the server yet — try again after the next update",
                "Galeri Template belum aktif di server — coba lagi setelah pembaruan berikutnya", "La galerie n'est pas encore active sur le serveur",
                "A sablongaléria még nem aktív a szerveren", "ギャラリーはまだサーバーで有効になっていません", "範本庫尚未在伺服器上啟用");
        Nv105T.p("gal138_net", "Couldn't reach the server — check the internet", "Tidak bisa menghubungi server — cek internet", "Serveur injoignable — vérifiez internet",
                "A szerver nem érhető el — ellenőrizd a netet", "サーバーに接続できません", "無法連線伺服器，請檢查網路");
        Nv105T.p("gal138_full", "You already have %1$d templates — delete one first", "Kamu sudah punya %1$d template — hapus satu dulu",
                "Vous avez déjà %1$d templates — supprimez-en un", "Már %1$d sablonod van — törölj egyet", "テンプレートは %1$d 個までです。先に1つ削除してください", "你已有 %1$d 個範本，請先刪除一個");
        Nv105T.p("gal138_done", "Template uploaded", "Template diunggah", "Template publié", "Sablon feltöltve", "アップロードしました", "已上傳範本");
        Nv105T.p("gal138_deleted", "Template deleted", "Template dihapus", "Template supprimé", "Sablon törölve", "削除しました", "已刪除範本");
        Nv105T.p("gal138_need", "Add at least one song part first", "Tambahkan minimal satu bagian lagu dulu", "Ajoutez d'abord une partie",
                "Előbb adj hozzá legalább egy részt", "先にパートを1つ追加してください", "請先新增至少一個片段");
        Nv105T.p("gal138_parts", "%1$d parts · %2$s", "%1$d bagian · %2$s", "%1$d parties · %2$s", "%1$d rész · %2$s", "%1$d パート · %2$s", "%1$d 段 · %2$s");
        Nv105T.p("gal138_by", "by %1$s", "oleh %1$s", "par %1$s", "készítette: %1$s", "作成: %1$s", "作者：%1$s");
        Nv105T.p("gal138_bad", "Name: 1–40 characters", "Nama: 1–40 karakter", "Nom : 1 à 40 caractères", "Név: 1–40 karakter", "名前: 1〜40 文字", "名稱：1–40 個字元");
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... x) { return Nv105T.f(k, x); }

    // ================================================================== data
    static final class Tpl { String id, by, an, name; int parts; long dur, at; JSONObject data; }

    static String uid() { try { return NvFb.p().getString("uid", null); } catch (Throwable e) { return null; } }

    static JSONObject sv(String s) throws Exception { return new JSONObject().put("stringValue", s == null ? "" : s); }
    static JSONObject iv(long n) throws Exception { return new JSONObject().put("integerValue", String.valueOf(n)); }
    static String gs(JSONObject flds, String k) { JSONObject o = flds == null ? null : flds.optJSONObject(k); return o == null ? "" : o.optString("stringValue", ""); }
    static long gi(JSONObject flds, String k) { JSONObject o = flds == null ? null : flds.optJSONObject(k); if (o == null) return 0; try { return Long.parseLong(o.optString("integerValue", "0")); } catch (Throwable e) { return 0; } }
    static long gt(JSONObject flds, String k) {
        JSONObject o = flds == null ? null : flds.optJSONObject(k);
        if (o == null) return 0;
        try { java.text.SimpleDateFormat p = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US); p.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            return p.parse(o.optString("timestampValue", "").substring(0, 19)).getTime(); } catch (Throwable e) { return 0; }
    }

    static Tpl parse(JSONObject doc) {
        if (doc == null || !doc.has("fields")) return null;
        JSONObject fl = doc.optJSONObject("fields");
        Tpl x = new Tpl();
        x.id = Nv132Chat.seg(doc.optString("name"));
        x.by = gs(fl, "by"); x.an = gs(fl, "an"); x.name = gs(fl, "name");
        x.parts = (int) gi(fl, "parts"); x.dur = gi(fl, "dur"); x.at = gt(fl, "at");
        try { x.data = new JSONObject(gs(fl, "data")); } catch (Throwable e) { return null; }
        return x;
    }

    /** Thrown on 401/403 (rules not published / not allowed) and network errors; code 0 = network. */
    static final class Err extends Exception { final int code; Err(int c) { super("gal " + c); code = c; } }

    static List<Tpl> query(JSONObject structured) throws Exception {
        Nv132Chat.Res r;
        try { r = Nv132Chat.req("POST", Nv132Chat.FS() + ":runQuery", new JSONObject().put("structuredQuery", structured).toString()); }
        catch (Nv112Friends.NotReady e) { throw new Err(0); }
        catch (java.io.IOException e) { throw new Err(0); }
        if (r.code >= 300) throw new Err(r.code);
        List<Tpl> out = new ArrayList<Tpl>();
        JSONArray a = new JSONArray(r.body.trim().length() == 0 ? "[]" : r.body);
        for (int i = 0; i < a.length(); i++) { Tpl x = parse(a.getJSONObject(i).optJSONObject("document")); if (x != null) out.add(x); }
        return out;
    }

    static JSONObject from() throws Exception { return new JSONObject().put("collectionId", "templates"); }
    static JSONObject fp(String f) throws Exception { return new JSONObject().put("fieldPath", f); }

    static List<Tpl> newest() throws Exception {
        JSONObject q = new JSONObject().put("from", new JSONArray().put(from()))
                .put("orderBy", new JSONArray().put(new JSONObject().put("field", fp("at")).put("direction", "DESCENDING"))).put("limit", 30);
        return query(q);
    }

    /** Prefix search on nameLc (single-field range = automatic index, no composite index needed). */
    static List<Tpl> search(String s) throws Exception {
        String lo = s.trim().toLowerCase(java.util.Locale.ROOT);
        JSONObject a = new JSONObject().put("fieldFilter", new JSONObject().put("field", fp("nameLc")).put("op", "GREATER_THAN_OR_EQUAL").put("value", sv(lo)));
        JSONObject b = new JSONObject().put("fieldFilter", new JSONObject().put("field", fp("nameLc")).put("op", "LESS_THAN").put("value", sv(lo + "\uf8ff")));
        JSONObject q = new JSONObject().put("from", new JSONArray().put(from()))
                .put("where", new JSONObject().put("compositeFilter", new JSONObject().put("op", "AND").put("filters", new JSONArray().put(a).put(b))))
                .put("orderBy", new JSONArray().put(new JSONObject().put("field", fp("nameLc")).put("direction", "ASCENDING"))).put("limit", 30);
        return query(q);
    }

    static List<Tpl> mine() throws Exception {
        String me = uid();
        if (me == null) throw new Err(0);
        JSONObject q = new JSONObject().put("from", new JSONArray().put(from()))
                .put("where", new JSONObject().put("fieldFilter", new JSONObject().put("field", fp("by")).put("op", "EQUAL").put("value", sv(me)))).put("limit", MAX_MINE + 5);
        List<Tpl> l = query(q);
        Collections.sort(l, new Comparator<Tpl>() { public int compare(Tpl x, Tpl y) { return Long.compare(y.at, x.at); } });
        return l;
    }

    /** Counter of my templates (0 when the doc is not there). */
    static long count(String me) throws Exception {
        Nv132Chat.Res r;
        try { r = Nv132Chat.req("GET", Nv132Chat.FS() + "/tplcount/" + me, null); }
        catch (Nv112Friends.NotReady e) { throw new Err(0); }
        catch (java.io.IOException e) { throw new Err(0); }
        if (r.code == 404) return -1;
        if (r.code >= 300) throw new Err(r.code);
        return gi(r.obj().optJSONObject("fields"), "n");
    }

    static String newId() {
        String cs = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        java.security.SecureRandom r = new java.security.SecureRandom();
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 20; i++) b.append(cs.charAt(r.nextInt(cs.length())));
        return b.toString();
    }

    static void upload(String name, JSONObject data) throws Exception {
        String me = uid();
        if (me == null) throw new Err(0);
        long n = count(me);
        boolean had = n >= 0;
        if (n < 0) n = 0;
        if (n >= MAX_MINE) throw new Err(-10);
        String id = newId();
        JSONObject fl = new JSONObject()
                .put("by", sv(me)).put("an", sv(Nv112.name())).put("name", sv(name)).put("nameLc", sv(name.toLowerCase(java.util.Locale.ROOT)))
                .put("kind", sv("video")).put("parts", iv(data.optJSONArray("parts") == null ? 0 : data.optJSONArray("parts").length()))
                .put("dur", iv(data.optLong("dur"))).put("data", sv(data.toString()));
        JSONArray w = new JSONArray();
        w.put(Nv132Chat.upd("/templates/" + id, fl, Boolean.FALSE, true));
        w.put(Nv132Chat.upd("/tplcount/" + me, new JSONObject().put("n", iv(n + 1)).put("last", sv(id)), had ? Boolean.TRUE : Boolean.FALSE, false));
        Nv132Chat.Res r;
        try { r = Nv132Chat.commit(w); } catch (Nv112Friends.NotReady e) { throw new Err(0); } catch (java.io.IOException e) { throw new Err(0); }
        if (r.code >= 300) throw new Err(r.code);
    }

    static void delete(String id) throws Exception {
        String me = uid();
        if (me == null) throw new Err(0);
        long n = count(me);
        JSONArray w = new JSONArray();
        w.put(new JSONObject().put("delete", Nv132Chat.root() + "/templates/" + id).put("currentDocument", new JSONObject().put("exists", true)));
        if (n > 0) w.put(Nv132Chat.upd("/tplcount/" + me, new JSONObject().put("n", iv(n - 1)).put("last", sv(id)), Boolean.TRUE, false));
        Nv132Chat.Res r;
        try { r = Nv132Chat.commit(w); } catch (Nv112Friends.NotReady e) { throw new Err(0); } catch (java.io.IOException e) { throw new Err(0); }
        if (r.code >= 300) throw new Err(r.code);
    }

    static String msg(Throwable e) {
        if (e instanceof Err) {
            int c = ((Err) e).code;
            if (c == -10) return f("gal138_full", MAX_MINE);
            if (c == 401 || c == 403) return t("gal138_off");   // rules 1.22 not published yet / not allowed
            if (c == 0) return t("gal138_net");
            return t("gal138_net") + " (" + c + ")";
        }
        return t("gal138_net");
    }

    interface Job<T> { T run() throws Exception; }
    interface Done<T> { void on(T v, Throwable err); }

    static <T> void bg(final Job<T> j, final Done<T> d) {
        new Thread(new Runnable() { public void run() {
            T v = null; Throwable err = null;
            try { v = j.run(); } catch (Throwable e) { err = e; Log.w(TAG, "job " + e); }
            final T fv = v; final Throwable fe = err;
            NvUtil.MAIN.post(new Runnable() { public void run() { try { d.on(fv, fe); } catch (Throwable x) { Log.w(TAG, "done", x); } } });
        }}, "nv138-gal").start();
    }

    // ================================================================== editor entry (Template panel)
    static void entry(final Nv122Ed e, LinearLayout panel) {
        final Nv122Ui ui = e.ui;
        panel.addView(ui.head(t("gal138_title")));
        panel.addView(ui.note(t("gal138_up_s")));
        LinearLayout r = ui.row(panel);
        ui.chip(r, t("gal138_up"), false, new View.OnClickListener() { public void onClick(View v) { askUpload(e); } });
        ui.chip(r, t("gal138_open"), false, new View.OnClickListener() { public void onClick(View v) { browse(e.a); } });
        // r32: template Import removed (Nova cancelled) — gallery own/other stays, no import entry
    }

    static void askUpload(final Nv122Ed e) {
        if (Nv137Guest.block(e.a, t("gal138_up"))) return;   // guest = anonymous auth -> "Tautkan dengan Google"
        if (e.clips.isEmpty()) { NvUtil.toast(t("gal138_need")); return; }
        final JSONObject data;
        try { data = Nv138EdTpl.export(e); } catch (Throwable x) { Log.w(TAG, "export", x); NvUtil.toast(t("lv121_fail")); return; }
        if (data == null) return;
        final Activity a = e.a;
        Nv120.Th th = e.th;
        LinearLayout col = Nv120Pl.col(a);
        int p = Nv120.dp(a, 20);
        col.setPadding(p, Nv120.dp(a, 18), p, Nv120.dp(a, 18));
        col.addView(Nv120.tv(a, t("gal138_up"), 18, th.fg, true));
        col.addView(Nv120.tv(a, t("gal138_up_s"), 13, th.fg2, false));
        final EditText name = new EditText(a);
        name.setHint(t("gal138_name"));
        name.setSingleLine(true);
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(40)});
        name.setText(e.projName());
        name.setTextColor(Nv120.on(th.card)); name.setHintTextColor(Nv120.on2(th.card));
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(-1, -2); nl.topMargin = Nv120.dp(a, 12);
        col.addView(name, nl);
        col.addView(card(a, th, null, data, null, null), nl);
        final TextView go = e.ui.button(t("gal138_send"), true);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, Nv120.dp(a, 46)); gl.topMargin = Nv120.dp(a, 14);
        col.addView(go, gl);
        final Dialog d = Nv120Pl.sheet(a, th, col);
        go.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            final String nm = name.getText().toString().trim();
            if (nm.length() < 1 || nm.length() > 40) { NvUtil.toast(t("gal138_bad")); return; }
            go.setEnabled(false); go.setText(t("gal138_load"));
            bg(new Job<Boolean>() { public Boolean run() throws Exception { upload(nm, data); return true; } }, new Done<Boolean>() { public void on(Boolean ok, Throwable err) {
                if (err != null) { go.setEnabled(true); go.setText(t("gal138_send")); NvUtil.toast(msg(err)); return; }
                NvUtil.toast(t("gal138_done"));
                Nv120Pl.dismiss(d);
            }});
        }});
        d.show();
    }

    // ================================================================== gallery sheet (everyone, also guests)
    static void browse(final Activity a) {
        if (Nv139Guest.blockProject(a)) return;   // 1.02 vc39 guest: Galeri Template is part of Buat Proyek
        if (a == null) return;
        Nv122Lv.init();   // vd138 strings (look names)
        final Nv120.Th th = Nv120.th(a);
        final LinearLayout col = Nv120Pl.col(a);
        final int p = Nv120.dp(a, 16);
        col.setPadding(p, Nv120.dp(a, 18), p, Nv120.dp(a, 18));
        col.addView(Nv120.tv(a, t("gal138_title"), 18, th.fg, true));
        col.addView(Nv120.tv(a, t("gal138_s"), 13, th.fg2, false));
        final EditText q = new EditText(a);
        q.setHint(t("gal138_search"));
        q.setSingleLine(true);
        q.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        q.setTextColor(Nv120.on(th.card)); q.setHintTextColor(Nv120.on2(th.card));
        q.setBackground(Nv120.box(th.bg, Nv120.dp(a, 14), th.line, 1));
        q.setPadding(Nv120.dp(a, 12), Nv120.dp(a, 10), Nv120.dp(a, 12), Nv120.dp(a, 10));
        LinearLayout.LayoutParams ql = new LinearLayout.LayoutParams(-1, -2); ql.topMargin = Nv120.dp(a, 12);
        col.addView(q, ql);
        // r32: no Import button here either (Nova cancelled template Import)
        final LinearLayout tabs = new LinearLayout(a);
        LinearLayout.LayoutParams tbl = new LinearLayout.LayoutParams(-1, -2); tbl.topMargin = Nv120.dp(a, 10);
        col.addView(tabs, tbl);
        final LinearLayout list = Nv120Pl.col(a);
        col.addView(list, new LinearLayout.LayoutParams(-1, -2));
        final Dialog[] d = new Dialog[1];
        final int[] mode = {0};   // 0 newest, 1 mine, 2 search
        final int[] gen = {0};
        final Runnable[] load = new Runnable[1];
        final Runnable tabsR = new Runnable() { public void run() {
            tabs.removeAllViews();
            String[] n = {t("gal138_new"), t("gal138_mine")};
            for (int i = 0; i < 2; i++) {
                final int k = i;
                boolean on = mode[0] == i;
                TextView c = Nv120.tv(a, n[i], 14, on ? Nv120.on(th.acc | 0xFF000000) : th.fg, true);
                c.setPadding(Nv120.dp(a, 16), Nv120.dp(a, 8), Nv120.dp(a, 16), Nv120.dp(a, 8));
                c.setBackground(Nv120.box(on ? th.acc | 0xFF000000 : th.bg, Nv120.dp(a, 18), th.line, on ? 0 : 1));
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2); cl.rightMargin = Nv120.dp(a, 8);
                tabs.addView(c, cl);
                c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { mode[0] = k; q.setText(""); load[0].run(); } });
            }
        }};
        load[0] = new Runnable() { public void run() {
            tabsR.run();
            list.removeAllViews();
            list.addView(Nv120.tv(a, t("gal138_load"), 13, th.fg2, false));
            final int g = ++gen[0];
            final String s = q.getText().toString().trim();
            final int m = s.length() > 0 ? 2 : mode[0];
            bg(new Job<List<Tpl>>() { public List<Tpl> run() throws Exception {
                if (m == 2) return search(s);
                if (m == 0) return newest();
                // r24 task 8: Punyaku = local imported/saved first + server mine
                List<Tpl> out = new ArrayList<Tpl>(Nv180Gal.local());
                try { out.addAll(mine()); } catch (Exception e) { if (out.isEmpty()) throw e; }
                return out;
            } },
                    new Done<List<Tpl>>() { public void on(List<Tpl> l, Throwable err) {
                if (g != gen[0]) return;
                list.removeAllViews();
                if (err != null) { list.addView(Nv120.tv(a, msg(err), 14, th.fg2, false)); return; }
                if (l == null || l.isEmpty()) { list.addView(Nv120.tv(a, t("gal138_empty"), 14, th.fg2, false)); return; }
                String me = uid();
                for (final Tpl x : l) {
                    View.OnClickListener use = new View.OnClickListener() { public void onClick(View v) { Nv120Pl.dismiss(d[0]); Nv138EdTpl.apply(a, x.data); } };
                    View.OnClickListener del = "local".equals(x.by) ? new View.OnClickListener() { public void onClick(View v) {
                        Nv180Gal.deleteLocal(x.id);
                        NvUtil.toast(t("gal138_deleted"));
                        load[0].run();
                    }} : me != null && me.equals(x.by) ? new View.OnClickListener() { public void onClick(View v) {
                        Nv120Pl.confirm(a, t("gal138_del_q"), t("gal138_del"), new Runnable() { public void run() {
                            bg(new Job<Boolean>() { public Boolean run() throws Exception { delete(x.id); return true; } }, new Done<Boolean>() { public void on(Boolean ok, Throwable e2) {
                                NvUtil.toast(e2 != null ? msg(e2) : t("gal138_deleted"));
                                load[0].run();
                            }});
                        }});
                    }} : null;
                    LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2); cl.topMargin = Nv120.dp(a, 10);
                    list.addView(card(a, th, x, x.data, use, del), cl);
                }
            }});
        }};
        q.setOnEditorActionListener(new TextView.OnEditorActionListener() { public boolean onEditorAction(TextView v, int id, android.view.KeyEvent e) { load[0].run(); return true; } });
        q.addTextChangedListener(new TextWatcher() {
            final Runnable later = new Runnable() { public void run() { load[0].run(); } };
            public void beforeTextChanged(CharSequence s, int x, int y, int z) {}
            public void onTextChanged(CharSequence s, int x, int y, int z) {}
            public void afterTextChanged(Editable s) { NvUtil.MAIN.removeCallbacks(later); NvUtil.MAIN.postDelayed(later, 500); }
        });
        d[0] = Nv120Pl.sheet(a, th, col);
        d[0].show();
        load[0].run();
    }

    /** Preview card: name, author, look, parts as bars, style chips + Pakai / Hapus. */
    static View card(Activity a, Nv120.Th th, Tpl x, JSONObject data, View.OnClickListener use, View.OnClickListener del) {
        LinearLayout c = Nv120Pl.col(a);
        int p = Nv120.dp(a, 14);
        c.setPadding(p, p, p, p);
        c.setBackground(Nv120.box(th.bg, Nv120.dp(a, 18), th.line, 1));
        if (x != null) {
            c.addView(Nv120.one(a, x.name, 16, th.fg, true));
            if (x.an != null && x.an.length() > 0) c.addView(Nv120.one(a, f("gal138_by", x.an), 12, th.fg2, false));
        }
        final JSONArray parts = data.optJSONArray("parts");
        int n = parts == null ? 0 : parts.length();
        int look = data.optInt("look", 0);
        String tid152 = ""; try { JSONObject st152 = data.optJSONObject("st"); JSONObject tp152 = st152 == null ? null : st152.optJSONObject("tp"); tid152 = tp152 == null ? "" : tp152.optString("id", ""); } catch (Throwable ignored) {}
        String lbl152 = Nv152VtPure.isNew(tid152) ? Nv152VtUi.name(tid152) : t("vd138_look_pv");   // 1.23 C7: no "Lyrics" label
        c.addView(Nv120.one(a, lbl152 + "  \u00B7  " + f("gal138_parts", n, Nv138EdTl.mmss(data.optLong("dur"))), 13, th.fg2, false));
        final int acc = th.acc | 0xFF000000, line = th.line;
        View bars = new View(a) {
            final Paint pa = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas cv) {
                int W = getWidth(), H = getHeight();
                if (parts == null || parts.length() == 0 || W <= 0) return;
                long tot = 0; for (int i = 0; i < parts.length(); i++) tot += Math.max(1, parts.optJSONObject(i).optLong("len"));
                float x0 = 0, gap = getResources().getDisplayMetrics().density * 3;
                for (int i = 0; i < parts.length(); i++) {
                    float w = W * Math.max(1, parts.optJSONObject(i).optLong("len")) / (float) tot;
                    JSONObject b = parts.optJSONObject(i).optJSONObject("bed");
                    pa.setColor(i % 2 == 0 ? acc : Nv120.mix(acc, line, 0.35f));
                    cv.drawRoundRect(new RectF(x0, 0, Math.max(x0 + 2, x0 + w - gap), H * (b != null && b.optBoolean("on") ? 0.62f : 1f)), H / 3f, H / 3f, pa);
                    if (b != null && b.optBoolean("on")) { pa.setColor(line); cv.drawRoundRect(new RectF(x0, H * 0.72f, Math.max(x0 + 2, x0 + w - gap), H), H / 6f, H / 6f, pa); }
                    x0 += w;
                }
            }
        };
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, Nv120.dp(a, 22)); bl.topMargin = Nv120.dp(a, 8);
        c.addView(bars, bl);
        List<String> chips = new ArrayList<String>();
        JSONObject st = data.optJSONObject("st");
        if (st != null) {
            JSONObject sin = st.optJSONObject("sin"); if (look == 1 && sin != null && sin.optBoolean("spot")) chips.add(t("sn132_sin"));
            JSONObject gul = st.optJSONObject("gul"); if (gul != null && gul.optBoolean("on")) chips.add(t("gl138_t"));
            JSONObject xf = st.optJSONObject("xf"); if (xf != null && xf.optBoolean("on")) chips.add(t("xf138_t") + " " + Nv138Style.label(xf.optInt("ms")));
            JSONObject fx = st.optJSONObject("fx"); JSONArray on = fx == null ? null : fx.optJSONArray("on");
            if (on != null) for (int i = 0; i < on.length() && i < Nv122Fx.KEYS.length; i++) if (on.optBoolean(i)) chips.add(t(Nv122Fx.KEYS[i]));
            int font = st.optInt("font", -1);
            if (font >= 0 && font < Nv122Font.NAMES.length && !Nv122Font.none(font)) chips.add(Nv122Font.NAMES[font]);
        }
        if (!chips.isEmpty()) {
            StringBuilder b = new StringBuilder();
            for (String s : chips) { if (b.length() > 0) b.append("  \u00B7  "); b.append(s); }
            TextView ct = Nv120.tv(a, b.toString(), 12, th.fg, false);
            ct.setPadding(0, Nv120.dp(a, 6), 0, 0);
            c.addView(ct);
        }
        if (use != null || del != null) {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.topMargin = Nv120.dp(a, 10);
            c.addView(r, rl);
            if (del != null) r.addView(pill(a, th, t("gal138_del"), false, del));
            if (use != null) r.addView(pill(a, th, t("gal138_use"), true, use));
        }
        return c;
    }

    static TextView pill(Activity a, Nv120.Th th, String s, boolean main, View.OnClickListener l) {
        TextView v = Nv120.tv(a, s, 14, main ? Nv120.on(th.acc | 0xFF000000) : th.fg, true);
        v.setPadding(Nv120.dp(a, 18), Nv120.dp(a, 8), Nv120.dp(a, 18), Nv120.dp(a, 8));
        v.setBackground(Nv120.box(main ? th.acc | 0xFF000000 : th.card, Nv120.dp(a, 18), th.line, main ? 0 : 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.leftMargin = Nv120.dp(a, 8);
        v.setLayoutParams(lp);
        v.setOnClickListener(l);
        return v;
    }
}
