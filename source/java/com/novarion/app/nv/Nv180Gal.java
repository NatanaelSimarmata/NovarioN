package com.novarion.app.nv;

import android.app.Activity;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.text.InputType;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * r24 task 8: Galeri Template Import. Paste a CapCut / Alight Motion / TikTok /
 * YouTube / templateviral link -> opens the video project editor directly with
 * replaceable slots (song parts + photo/video layers + text), user edits/replaces
 * media/crop/export with the existing editor.
 * HONEST LIMIT: external template formats (CapCut/Alight project files) are not
 * publicly readable, so import reads link metadata/preview (title, description,
 * duration when exposed) and builds an equivalent slot project in NovarioN's own
 * template structure — it does not reproduce the original app's exact effects.
 * Imported templates are saved locally and appear in "Punyaku".
 */
public final class Nv180Gal {
    private Nv180Gal() {}
    static final String KEY = "gal180_local";

    static {
        Nv105T.p("gal180_import", "Import from link", "Impor dari tautan", "Importer depuis un lien", "Importálás linkről", "リンクからインポート", "從連結匯入");
        Nv105T.p("gal180_import_s", "Paste a CapCut / Alight Motion / TikTok / YouTube template link — it opens in the video editor with replaceable song, photo, video and text slots.",
                "Tempel tautan template CapCut / Alight Motion / TikTok / YouTube — langsung terbuka di editor video dengan slot lagu, foto, video, dan teks yang bisa diganti.",
                "Collez un lien de template CapCut / Alight Motion / TikTok / YouTube — il s'ouvre dans l'éditeur vidéo avec des emplacements remplaçables.",
                "Illessz be CapCut / Alight Motion / TikTok / YouTube sablonlinket — megnyílik a videószerkesztőben cserélhető helyekkel.",
                "CapCut / Alight Motion / TikTok / YouTube のテンプレートリンクを貼ると、置き換え可能なスロット付きで動画エディタが開きます。",
                "貼上 CapCut / Alight Motion / TikTok / YouTube 範本連結，會直接在影片編輯器開啟並附可替換插槽。");
        Nv105T.p("gal180_note", "Note: other apps' project files can't be read directly, so the link becomes an editable NovarioN template with the same idea (title/duration when available) — replace media, crop, then export.",
                "Catatan: file proyek aplikasi lain tidak bisa dibaca langsung, jadi tautan menjadi template NovarioN yang bisa diedit (judul/durasi bila tersedia) — ganti media, potong (crop), lalu ekspor.",
                "Note : les fichiers des autres applications ne sont pas lisibles directement ; le lien devient un template NovarioN modifiable.",
                "Megjegyzés: más alkalmazások projektfájljai nem olvashatók közvetlenül, ezért a link szerkeszthető NovarioN-sablon lesz.",
                "注：他アプリのプロジェクトファイルは直接読めないため、リンクは編集可能な NovarioN テンプレートになります。",
                "注意：其他應用程式的專案檔無法直接讀取，連結會轉成可編輯的 NovarioN 範本。");
        Nv105T.p("gal180_bad", "Paste a valid template link first", "Tempel tautan template yang valid dulu", "Collez d'abord un lien valide", "Előbb illessz be érvényes linket", "有効なリンクを貼ってください", "請先貼上有效連結");
        Nv105T.p("gal180_loading", "Importing…", "Mengimpor…", "Importation…", "Importálás…", "インポート中…", "匯入中…");
        Nv105T.p("gal180_done", "Imported — replace the song/media, then export", "Terimpor — ganti lagu/media, lalu ekspor", "Importé — remplacez les médias puis exportez", "Importálva — cseréld a médiát, majd exportálj", "インポート完了 — メディアを置き換えて書き出し", "已匯入 — 替換媒體後匯出");
    }
    static String t(String k) { return Nv105T.t(k); }

    // ------------------------------------------------------------ local store (Punyaku)
    static SharedPreferences sp() { return NvCtx.prefs(); }

    public static List<Nv138Gal.Tpl> local() {
        List<Nv138Gal.Tpl> out = new ArrayList<Nv138Gal.Tpl>();
        try {
            JSONArray a = new JSONArray(sp().getString(KEY, "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o == null) continue;
                Nv138Gal.Tpl x = new Nv138Gal.Tpl();
                x.id = "local:" + o.optString("id");
                x.by = "local"; x.an = o.optString("src");
                x.name = o.optString("name");
                x.at = o.optLong("at");
                x.data = o.optJSONObject("data");
                if (x.data == null) continue;
                JSONArray parts = x.data.optJSONArray("parts");
                x.parts = parts == null ? 0 : parts.length();
                x.dur = x.data.optLong("dur");
                out.add(x);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    static void saveLocal(String name, String src, String url, JSONObject data) {
        try {
            JSONArray a = new JSONArray(sp().getString(KEY, "[]"));
            JSONArray keep = new JSONArray();
            JSONObject o = new JSONObject()
                    .put("id", Long.toString(System.currentTimeMillis(), 36))
                    .put("name", name).put("src", src).put("url", url)
                    .put("at", System.currentTimeMillis()).put("data", data);
            keep.put(o);
            for (int i = 0; i < a.length() && keep.length() < 30; i++) keep.put(a.get(i));
            sp().edit().putString(KEY, keep.toString()).apply();
        } catch (Throwable ignored) {}
    }

    public static void deleteLocal(String id) {
        try {
            String raw = id != null && id.startsWith("local:") ? id.substring(6) : id;
            JSONArray a = new JSONArray(sp().getString(KEY, "[]"));
            JSONArray keep = new JSONArray();
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o != null && !raw.equals(o.optString("id"))) keep.put(o);
            }
            sp().edit().putString(KEY, keep.toString()).apply();
        } catch (Throwable ignored) {}
    }

    // ------------------------------------------------------------ import
    /** Build a NovarioN template structure from link metadata (replaceable slots). */
    public static JSONObject buildData(String url, String title, long durMs) throws Exception {
        // r30 task 3: ONE song part (whole duration); slots are timed + materialised on open
        long dur = Nv180Pure.importDurMs(durMs);
        JSONArray ps = new JSONArray();
        ps.put(new JSONObject().put("len", Nv186Pure.importPartLen(dur)));
        JSONArray slots = new JSONArray();
        slots.put(new JSONObject().put("cx", 0.5).put("cy", 0.38).put("s", 0.82).put("rot", 0)
                .put("t0", 0).put("t1", dur / 3).put("kind", "photo").put("text", ""));
        slots.put(new JSONObject().put("cx", 0.5).put("cy", 0.62).put("s", 0.62).put("rot", 0)
                .put("t0", dur / 3).put("t1", dur * 2 / 3).put("kind", "photo").put("text", ""));
        slots.put(new JSONObject().put("cx", 0.5).put("cy", 0.5).put("s", 0.45).put("rot", 0)
                .put("t0", dur * 2 / 3).put("t1", dur).put("kind", "photo").put("text", ""));
        JSONObject st = new JSONObject();
        // r25: editor field is "ratio" (0=9:16, 2=16:9); r24 wrote "size" inverted
        try { st.put("ratio", Nv180Pure.importVertical(url) ? 0 : 2); } catch (Throwable ignored) {}
        JSONObject j = new JSONObject();
        j.put("v", 1); j.put("look", 1); j.put("st", st);
        j.put("parts", ps); j.put("slots", slots);
        j.put("dur", Nv180Pure.importDurMs(durMs));
        j.put("imp", new JSONObject().put("src", Nv180Pure.importSource(url)).put("title", title == null ? "" : title));
        return j;
    }

    static final Pattern P_TITLE = Pattern.compile("(?is)<meta[^>]+(?:property|name)=\"(?:og:title|twitter:title|title)\"[^>]+content=\"([^\"]+)\"");
    static final Pattern P_TITLE2 = Pattern.compile("(?is)<title[^>]*>([^<]+)</title>");
    static final Pattern P_DUR = Pattern.compile("\"(?:duration|lengthSeconds|videoDuration)\"\\s*:\\s*\"?(\\d{1,5})");

    /** Fetch title/duration metadata only (bounded, no media download). */
    static String[] fetchMeta(String url) {
        String title = "", dur = "";
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(url).openConnection();
            h.setConnectTimeout(8000); h.setReadTimeout(10000);
            h.setInstanceFollowRedirects(true);
            h.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) NovarioN");
            if (h.getResponseCode() < 400) {
                InputStream in = h.getInputStream();
                BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                StringBuilder sb = new StringBuilder();
                char[] buf = new char[4096]; int n;
                while ((n = r.read(buf)) > 0 && sb.length() < 262144) sb.append(buf, 0, n);
                r.close();
                String html = sb.toString();
                Matcher m = P_TITLE.matcher(html);
                if (m.find()) title = unesc(m.group(1));
                else { m = P_TITLE2.matcher(html); if (m.find()) title = unesc(m.group(1)); }
                m = P_DUR.matcher(html);
                if (m.find()) dur = m.group(1);
            }
        } catch (Throwable t) { Log.w(NvCtx.TAG, "180 import meta", t); }
        finally { if (h != null) try { h.disconnect(); } catch (Throwable ignored) {} }
        return new String[]{title, dur};
    }

    static String unesc(String s) {
        if (s == null) return "";
        return s.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'")
                .replace("&lt;", "<").replace("&gt;", ">").trim();
    }

    /** r25 task 4: Import v2 (download + Gemini analysis + Alight XML) in Nv181Imp. */
    public static void askImport(final Activity a) { Nv181Imp.askImport(a); }

    /** r24 metadata-only import dialog (kept as fallback reference, no longer wired). */
    static void askImportLegacy(final Activity a) {
        if (a == null) return;
        final Nv120.Th th = Nv120.th(a);
        LinearLayout col = Nv120Pl.col(a);
        int p = Nv120.dp(a, 20);
        col.setPadding(p, Nv120.dp(a, 18), p, Nv120.dp(a, 18));
        col.addView(Nv120.tv(a, t("gal180_import"), 18, th.fg, true));
        col.addView(Nv120.tv(a, t("gal180_import_s"), 13, th.fg2, false));
        final EditText in = new EditText(a);
        in.setHint("https://…");
        in.setSingleLine(true);
        in.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        in.setTextColor(Nv120.on(th.card)); in.setHintTextColor(Nv120.on2(th.card));
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(-1, -2);
        il.topMargin = Nv120.dp(a, 12);
        col.addView(in, il);
        TextView note = Nv120.tv(a, t("gal180_note"), 12, th.fg2, false);
        note.setPadding(0, Nv120.dp(a, 10), 0, 0);
        col.addView(note);
        final TextView go = Nv120.tv(a, t("gal180_import"), 15, Nv120.on(th.acc | 0xFF000000), true);
        go.setGravity(android.view.Gravity.CENTER);
        go.setPadding(0, Nv120.dp(a, 13), 0, Nv120.dp(a, 13));
        go.setBackground(Nv120.box(th.acc | 0xFF000000, Nv120.dp(a, 16), 0, 0));
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, -2);
        gl.topMargin = Nv120.dp(a, 14);
        col.addView(go, gl);
        final Dialog d = Nv120Pl.sheet(a, th, col);
        go.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            final String url = in.getText().toString().trim();
            if (!Nv180Pure.importUrlOk(url)) { NvUtil.toast(t("gal180_bad")); return; }
            go.setEnabled(false); go.setText(t("gal180_loading"));
            new Thread(new Runnable() { public void run() {
                final String src = Nv180Pure.importSource(url);
                String[] meta = fetchMeta(url);
                long durMs = 0;
                try { if (meta[1].length() > 0) durMs = Long.parseLong(meta[1]) * 1000L; } catch (Throwable ignored) {}
                final String name = Nv180Pure.importTitle(meta[0], src);
                final JSONObject data;
                try { data = buildData(url, name, durMs); }
                catch (Throwable e) {
                    NvUtil.MAIN.post(new Runnable() { public void run() {
                        go.setEnabled(true); go.setText(t("gal180_import")); NvUtil.toast(t("gal180_bad"));
                    }});
                    return;
                }
                saveLocal(name, src, url, data);
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    // r30: open first, honest failure keeps the dialog (never silent)
                    if (Nv138EdTpl.apply(a, data)) {
                        Nv120Pl.dismiss(d);
                        NvUtil.toast(t("gal180_done"));
                    } else { go.setEnabled(true); go.setText(t("gal180_import")); }
                }});
            }}, "nv180-import").start();
        }});
        d.show();
    }
}
