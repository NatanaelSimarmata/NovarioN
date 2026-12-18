package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * NovarioN 1.23 r2 (worker acct), tasks 14 / 15 / 16 — account side:
 *  - 15: name field helper (live "x/28" counter, confirm disabled + message when < 2 or > 28 visible characters).
 *  - 16: Bio (<= 150, <= 4 lines, Chat Global profanity + link filter, Google accounts only). Stored per NovarioN id in prefs,
 *        published as profiles/{me}.bio (rules 1.26). Until rules 1.26 are live the bio stays on the phone (no profile write breaks).
 *  - 14: public copy of the followed artists: profiles/{me}/arts/{artistId} {name, thumb, at}; diffed against the last published
 *        state (only changes are written, removed artists deleted). Cleared completely while Mode privat is on. Guests: nothing.
 * Names and bios are shown exactly as typed (never translated).
 */
public final class Nv153Acct {
    private Nv153Acct() {}

    static final String TAG = "Nv153Acct";

    static {
        try {
            Nv105T.p("acct153_name_short", "At least 2 characters", "Minimal 2 karakter", "2 caractères minimum", "Legalább 2 karakter", "2 文字以上で入力してください", "最少 2 個字元");
            Nv105T.p("acct153_name_long", "Max. 28 characters", "Maksimal 28 karakter", "28 caractères maximum", "Legfeljebb 28 karakter", "28 文字までです", "最多 28 個字元");
            Nv105T.p("acct153_bio", "Bio", "Bio", "Bio", "Bemutatkozás", "自己紹介", "簡介");
            Nv105T.p("acct153_bio_add", "+ Add bio", "+ Tambah bio", "+ Ajouter une bio", "+ Bemutatkozás hozzáadása", "+ 自己紹介を追加", "+ 加入簡介");
            Nv105T.p("acct153_bio_edit", "Edit bio", "Ubah bio", "Modifier la bio", "Bemutatkozás szerkesztése", "自己紹介を編集", "編輯簡介");
            Nv105T.p("acct153_bio_hint", "Tell others a little about yourself", "Ceritakan sedikit tentang dirimu", "Parlez un peu de vous", "Írj magadról pár szót", "自分について少し書いてみましょう", "講少少關於你自己");
            Nv105T.p("acct153_bio_d", "Visible to everyone on your profile. Max. 150 characters, 4 lines, no links.",
                    "Terlihat oleh semua orang di profilmu. Maks. 150 karakter, 4 baris, tanpa tautan.",
                    "Visible par tous sur votre profil. 150 caractères, 4 lignes max., sans liens.",
                    "Mindenki látja a profilodon. Legfeljebb 150 karakter, 4 sor, linkek nélkül.",
                    "プロフィールで全員に表示されます。最大 150 文字・4 行、リンク不可。",
                    "所有人都可以喺你嘅個人檔案睇到。最多 150 個字元、4 行，唔可以有連結。");
            Nv105T.p("acct153_bio_long", "Max. 150 characters", "Maksimal 150 karakter", "150 caractères maximum", "Legfeljebb 150 karakter", "150 文字までです", "最多 150 個字元");
            Nv105T.p("acct153_bio_lines", "Max. 4 lines", "Maksimal 4 baris", "4 lignes maximum", "Legfeljebb 4 sor", "4 行までです", "最多 4 行");
            Nv105T.p("acct153_bio_link", "Links aren't allowed in the bio", "Tautan tidak boleh ada di bio", "Les liens ne sont pas autorisés dans la bio", "A bemutatkozásban nem lehet link", "自己紹介にリンクは使えません", "簡介唔可以有連結");
            Nv105T.p("acct153_bio_bad", "Your bio contains words that aren't allowed", "Bio berisi kata yang tidak diizinkan", "Votre bio contient des mots interdits", "A bemutatkozás nem megengedett szavakat tartalmaz", "自己紹介に使えない言葉が含まれています", "簡介有唔允許嘅字眼");
            Nv105T.p("acct153_bio_saved", "Bio saved", "Bio disimpan", "Bio enregistrée", "Bemutatkozás mentve", "自己紹介を保存しました", "已儲存簡介");
            Nv105T.p("acct153_bio_wait", "Bio saved on this phone. Others will see it after the server update.",
                    "Bio disimpan di HP ini. Orang lain akan melihatnya setelah server diperbarui.",
                    "Bio enregistrée sur ce téléphone. Les autres la verront après la mise à jour du serveur.",
                    "A bemutatkozás ezen a telefonon mentve. Mások a szerverfrissítés után látják.",
                    "自己紹介はこの端末に保存されました。サーバー更新後にほかの人にも表示されます。",
                    "簡介已儲存喺呢部手機，伺服器更新後其他人先會睇到。");
            Nv105T.p("acct153_bio_fail", "Couldn't save the bio. Try again.", "Bio gagal disimpan. Coba lagi.", "Impossible d'enregistrer la bio. Réessayez.",
                    "Nem sikerült menteni. Próbáld újra.", "自己紹介を保存できませんでした。もう一度お試しください。", "儲存簡介失敗，請再試一次。");
            Nv105T.p("acct153_save", "Save", "Simpan", "Enregistrer", "Mentés", "保存", "儲存");
            Nv105T.p("acct153_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        } catch (Throwable ignored) {}
    }

    static String t(String k) { return Nv105T.t(k); }
    static SharedPreferences p() { return NvCtx.prefs(); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    /** Current NovarioN id without network (merged user id or the Firebase uid); null when unknown. */
    static String meLocal() {
        try { return NvFb.p().getString("user_id", NvFb.p().getString("uid", null)); } catch (Throwable t) { return null; }
    }

    static boolean google() { try { return !Nv137Guest.isGuest(); } catch (Throwable t) { return false; } }

    // ================================================================== 15: name field
    /** Live counter + message under a name EditText; bind(ok) after the dialog is shown. */
    static final class NameWatch implements TextWatcher {
        final EditText e; final TextView info; Button ok; final int grey;
        NameWatch(EditText e, TextView info, int grey) { this.e = e; this.info = info; this.grey = grey; }
        void bind(Button b) { ok = b; update(); }
        public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
        public void onTextChanged(CharSequence s, int a, int b, int c) {}
        public void afterTextChanged(Editable s) { update(); }
        boolean valid() { String s = e.getText().toString(); return Nv153AcctPure.name(s) == Nv153AcctPure.OK && !Nv155Name.bad(s); }
        void update() {
            String s = e.getText().toString();
            int st = Nv153AcctPure.name(s);
            boolean prof = Nv155Name.bad(s);   // 1.23 r4 item 4: forbidden word -> red message + confirm disabled
            String cnt = Nv153AcctPure.counter(s, Nv153AcctPure.NAME_MAX);
            String msg = prof ? Nv155Name.msg() : st == Nv153AcctPure.SHORT ? t("acct153_name_short") : st == Nv153AcctPure.LONG ? t("acct153_name_long") : "";
            info.setText(msg.length() > 0 ? msg + "   " + cnt : cnt);
            boolean okNow = st == Nv153AcctPure.OK && !prof;
            info.setTextColor(prof || st == Nv153AcctPure.SHORT || st == Nv153AcctPure.LONG ? 0xFFE53935 : grey);
            if (ok != null) { ok.setEnabled(okNow); ok.setAlpha(okNow ? 1f : 0.4f); }
        }
    }

    /** Adds the "x/28" line right after e inside parent. Input is capped at 40 so a too long paste still shows the message. */
    static NameWatch nameWatch(Context c, EditText e, LinearLayout parent) {
        try { e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)}); } catch (Throwable ignored) {}
        TextView info = new TextView(c);
        info.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        info.setGravity(Gravity.END);
        int grey = 0xFF8A8A8A;
        try { grey = e.getCurrentHintTextColor(); } catch (Throwable ignored) {}
        int idx = parent.indexOfChild(e);
        parent.addView(info, idx < 0 ? parent.getChildCount() : idx + 1);
        NameWatch w = new NameWatch(e, info, grey);
        e.addTextChangedListener(w);
        w.update();
        return w;
    }

    // ================================================================== 16: bio
    static String bioKey(String me) { return "nv153_bio_" + me; }
    static String pubKey(String me) { return "nv153_biopub_" + me; }
    static final String K_BIO_OK = "nv153_bio_ok";       // rules 1.26 seen (a bio write passed / server profile has a bio)
    static volatile long bioDeniedAt;

    /** Local bio of the current account ("" = none / unknown). Main thread safe. */
    static String bio() {
        String me = meLocal();
        if (me == null) return "";
        String b = p().getString(bioKey(me), null);
        return b == null ? "" : b;
    }

    /** Background: the bio of this account, read once from the server when this phone doesn't know it yet. */
    static String ensureBio(String me) throws Exception {
        String b = p().getString(bioKey(me), null);
        if (b != null) return b;
        JSONObject r = Nv112Friends.call("GET", Nv112Friends.FS() + "/profiles/" + me + "?mask.fieldPaths=bio", null);
        int c = Nv112Friends.code(r);
        if (c != 200 && c != 404) throw new Exception("bio read " + c);
        String s = c == 200 ? Nv112Friends.fs(r, "bio") : null;
        SharedPreferences.Editor e = p().edit().putString(bioKey(me), s == null ? "" : s);
        if (s != null) e.putString(pubKey(me), s).putBoolean(K_BIO_OK, true);   // a bio on the server = rules 1.26 are live
        e.apply();
        return s == null ? "" : s;
    }

    /** Nv113Social.extraFields (inside Nv112Friends.publish, background). The full profile PATCH replaces the doc, so the bio
     *  must be included every time once rules 1.26 are live; before that it is left out (rules 1.25 key list). */
    static void bioField(JSONObject f) throws Exception {
        if (!google()) return;
        String me = Nv112Friends.me();
        String b = ensureBio(me);
        if (b.length() > 0 && p().getBoolean(K_BIO_OK, false)) f.put("bio", Nv112Friends.sv(b));
    }

    /** 0 = published, 1 = kept on the phone (rules 1.26 not live yet), -1 = failed. Background only. */
    static int pushBio(String me, String b) {
        try {
            String url = Nv112Friends.FS() + "/profiles/" + me + "?updateMask.fieldPaths=bio&currentDocument.exists=true";
            JSONObject fields = new JSONObject();
            if (b.length() > 0) fields.put("bio", Nv112Friends.sv(b));
            JSONObject r;
            try { r = Nv112Friends.call("PATCH", url, new JSONObject().put("fields", fields)); }
            catch (Nv112Friends.NotReady nr) {
                if (nr.code == 403) { bioDeniedAt = System.currentTimeMillis(); return 1; }
                return -1;
            }
            int c = Nv112Friends.code(r);
            if (c == 404) { Nv112Friends.publish(NvCtx.ctx()); return b.length() == 0 || p().getBoolean(K_BIO_OK, false) ? 0 : 1; }
            if (c >= 300) return -1;
            SharedPreferences.Editor e = p().edit().putString(pubKey(me), b);
            if (b.length() > 0) e.putBoolean(K_BIO_OK, true);
            e.apply();
            return 0;
        } catch (Throwable t) { Log.w(TAG, "push bio " + t); return -1; }
    }

    static String bioError(int st) {
        switch (st) {
            case Nv153AcctPure.LONG: return t("acct153_bio_long");
            case Nv153AcctPure.LINES: return t("acct153_bio_lines");
            case Nv153AcctPure.LINK: return t("acct153_bio_link");
            case Nv153AcctPure.BAD: return t("acct153_bio_bad");
            default: return null;
        }
    }

    /** Akun page: edit dialog (Google accounts only). done runs on the main thread after a successful local save. */
    static void editBio(final Activity a, final Runnable done) {
        if (Nv137Guest.block(a, Nv137Guest.friends())) return;
        try {
            LinearLayout l = new LinearLayout(a);
            l.setOrientation(LinearLayout.VERTICAL);
            int pd = dp(a, 20);
            l.setPadding(pd, dp(a, 8), pd, 0);
            TextView d0 = new TextView(a);
            d0.setText(t("acct153_bio_d"));
            d0.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            l.addView(d0);
            final EditText e = new EditText(a);
            e.setHint(t("acct153_bio_hint"));
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            e.setSingleLine(false);
            e.setMinLines(2); e.setMaxLines(6);
            e.setGravity(Gravity.TOP | Gravity.START);
            e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(400)});
            e.setText(bio());
            try { e.setSelection(e.getText().length()); } catch (Throwable ignored) {}
            l.addView(e);
            final TextView info = new TextView(a);
            info.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            info.setGravity(Gravity.END);
            final int grey = e.getCurrentHintTextColor();
            l.addView(info);
            final AlertDialog d = new AlertDialog.Builder(a).setTitle(t("acct153_bio_edit")).setView(l)
                    .setNegativeButton(t("acct153_cancel"), null)
                    .setPositiveButton(t("acct153_save"), null).create();
            final Button[] okRef = new Button[1];
            final Runnable upd = new Runnable() { public void run() {
                String s = e.getText().toString();
                String c = Nv153AcctPure.cleanBio(s);
                int st = Nv153AcctPure.bio(s);
                String err = bioError(st);
                String cnt = Nv153AcctPure.graphemes(c) + "/" + Nv153AcctPure.BIO_MAX;
                info.setText(err != null ? err + "   " + cnt : cnt);
                info.setTextColor(err != null ? 0xFFE53935 : grey);
                if (okRef[0] != null) { okRef[0].setEnabled(err == null); okRef[0].setAlpha(err == null ? 1f : 0.4f); }
            }};
            e.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int x, int y, int z) {}
                public void onTextChanged(CharSequence s, int x, int y, int z) {}
                public void afterTextChanged(Editable s) { upd.run(); }
            });
            upd.run();
            d.setOnShowListener(new android.content.DialogInterface.OnShowListener() { public void onShow(android.content.DialogInterface di) {
                Button ok = d.getButton(AlertDialog.BUTTON_POSITIVE);
                okRef[0] = ok;
                upd.run();
                ok.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                    final String b = Nv153AcctPure.cleanBio(e.getText().toString());
                    String err = bioError(Nv153AcctPure.bio(b));
                    if (err != null) { info.setText(err); return; }
                    final String me = meLocal();
                    if (me == null) { Toast.makeText(a, t("acct153_bio_fail"), Toast.LENGTH_SHORT).show(); return; }
                    p().edit().putString(bioKey(me), b).apply();
                    try { d.dismiss(); } catch (Throwable ignored) {}
                    if (done != null) done.run();
                    Nv114.SOC.execute(new Runnable() { public void run() {
                        final int r = pushBio(me, b);
                        NvUtil.MAIN.post(new Runnable() { public void run() {
                            try { Toast.makeText(a, t(r == 0 ? "acct153_bio_saved" : r == 1 ? "acct153_bio_wait" : "acct153_bio_fail"), Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {}
                        }});
                    }});
                }});
            }});
            d.show();
        } catch (Throwable t) { Log.w(TAG, "edit bio", t); }
    }

    // ================================================================== 14: public followed artists
    static final class Art { String id, name, thumb; long at; }

    static String artsKey(String me) { return "nv153_arts_" + me; }
    static volatile long artsDeniedAt, lastTick, lastPush;
    static volatile String lastWantSig;

    /** Followed artists on this phone (newest first), only ids that can be a public document. */
    static List<Art> localArts() {
        List<Art> out = new ArrayList<Art>();
        try {
            for (String[] r : Nv120.q("SELECT id, name, thumbnailUrl, bookmarkedAt FROM artist WHERE bookmarkedAt IS NOT NULL ORDER BY bookmarkedAt DESC")) {
                if (!Nv153AcctPure.artId(r[0])) continue;
                Art x = new Art();
                x.id = r[0]; x.name = Nv153AcctPure.artName(r[1]); x.thumb = Nv153AcctPure.artThumb(r[2]);
                try { x.at = Long.parseLong(r[3]); } catch (Throwable e) { x.at = 0; }
                out.add(x);
            }
        } catch (Throwable t) { Log.w(TAG, "local arts " + t); }
        return out;
    }

    /** Someone's public artists (newest first). null = not readable (rules 1.26 not live / offline). Background only. */
    static List<Art> listArts(String uid) {
        List<Art> out = new ArrayList<Art>();
        try {
            String page = null;
            for (int n = 0; n < 30; n++) {
                JSONObject r = Nv112Friends.call("GET", Nv112Friends.FS() + "/profiles/" + uid + "/arts?pageSize=300"
                        + (page != null ? "&pageToken=" + java.net.URLEncoder.encode(page, "UTF-8") : ""), null);
                if (Nv112Friends.code(r) >= 300) return n == 0 ? null : out;
                JSONArray a = r.optJSONArray("documents");
                if (a != null) for (int i = 0; i < a.length(); i++) {
                    JSONObject d = a.optJSONObject(i);
                    if (d == null) continue;
                    Art x = new Art();
                    x.id = Nv112Friends.lastSeg(d.optString("name"));
                    x.name = Nv112Friends.fs(d, "name"); x.thumb = Nv112Friends.fs(d, "thumb");
                    x.at = Nv112Friends.fl(d, "at");
                    if (x.name == null) x.name = "";
                    if (x.thumb == null) x.thumb = "";
                    out.add(x);
                }
                page = r.optString("nextPageToken", null);
                if (page == null || page.length() == 0) break;
            }
        } catch (Throwable t) { Log.w(TAG, "list arts " + t); return null; }
        java.util.Collections.sort(out, new java.util.Comparator<Art>() { public int compare(Art x, Art y) { return x.at == y.at ? 0 : (x.at > y.at ? -1 : 1); } });
        return out;
    }

    /** Called from Nv113Social.heartbeat (30 s app cycle, force after settings changes). Cheap when nothing changed. */
    static void tick(boolean force) {
        if (!google() || NvFb.disabled()) return;
        long now = System.currentTimeMillis();
        if (!force && now - lastTick < 60000L) return;
        lastTick = now;
        String me;
        try { me = Nv112Friends.me(); } catch (Throwable t) { return; }
        // bio: retry a bio that couldn't be published (rules 1.26 not live yet / offline)
        try {
            String b = p().getString(bioKey(me), null), pub = p().getString(pubKey(me), null);
            if (b != null && !b.equals(pub == null ? "" : pub) && (force || now - bioDeniedAt > 30 * 60000L)) pushBio(me, b);
        } catch (Throwable t) { Log.w(TAG, "bio retry " + t); }
        // artists
        if (!force && now - artsDeniedAt < 30 * 60000L) return;
        boolean priv = Nv113Social.priv();
        if (!priv) try { Nv114Artists.repair(); } catch (Throwable ignored) {}   // 253: pulihkan dari prefs sebelum membaca
        List<Art> want = priv ? new ArrayList<Art>() : localArts();
        StringBuilder sb = new StringBuilder(me).append(priv ? "P" : "O");
        for (Art x : want) sb.append('|').append(x.id).append(Nv153AcctPure.artSig(x.name, x.thumb, x.at));
        String sig = Integer.toHexString(sb.toString().hashCode()) + ":" + want.size();
        if (!force && sig.equals(lastWantSig) && now - lastPush < 6 * 3600000L) return;
        if (syncArts(me, want, priv)) { lastWantSig = sig; lastPush = now; }
    }

    /** Writes only the differences. true = server matches want.
     *  253: lokal kosong + tidak privat + server punya artis = artis baru hilang di HP
     *  ini (sync YTM/reset/restore), BUKAN perintah hapus — jangan hapus salinan publik
     *  di server (dulu tick menghapus semuanya, termasuk run pertama di HP baru sebelum
     *  restore). Mengosongkan daftar publik tetap bisa lewat mode privat. */
    static boolean syncArts(String me, List<Art> want, boolean priv) {
        try {
            Map<String, String> state = loadState(me);
            if (state == null) {   // first run on this phone/account: what is on the server now
                List<Art> srv = listArts(me);
                if (srv == null) { artsDeniedAt = System.currentTimeMillis(); return false; }
                state = new HashMap<String, String>();
                for (Art x : srv) state.put(x.id, Nv153AcctPure.artSig(x.name, x.thumb, x.at));
                saveState(me, state);
            }
            if (want.isEmpty() && !priv && !state.isEmpty()) {
                Log.w(TAG, "253 syncArts skipped: local empty, server keeps " + state.size() + " arts");
                return false;
            }
            Set<String> wantIds = new HashSet<String>();
            List<JSONObject> writes = new ArrayList<JSONObject>();
            List<String[]> after = new ArrayList<String[]>();   // {id, sig or null(delete)}
            String base = Nv112Friends.root() + "/profiles/" + me + "/arts/";
            for (Art x : want) {
                wantIds.add(x.id);
                String s = Nv153AcctPure.artSig(x.name, x.thumb, x.at);
                if (s.equals(state.get(x.id))) continue;
                JSONObject f = new JSONObject().put("name", Nv112Friends.sv(x.name)).put("thumb", Nv112Friends.sv(x.thumb)).put("at", Nv112Friends.iv(x.at));
                writes.add(new JSONObject().put("update", new JSONObject().put("name", base + x.id).put("fields", f)));
                after.add(new String[]{x.id, s});
            }
            for (Iterator<String> it = state.keySet().iterator(); it.hasNext(); ) {
                String id = it.next();
                if (wantIds.contains(id)) continue;
                writes.add(new JSONObject().put("delete", base + id));
                after.add(new String[]{id, null});
            }
            for (int i = 0; i < writes.size(); i += 100) {
                JSONArray w = new JSONArray();
                int end = Math.min(writes.size(), i + 100);
                for (int k = i; k < end; k++) w.put(writes.get(k));
                JSONObject r;
                try { r = Nv112Friends.call("POST", Nv112Friends.FS() + ":commit", new JSONObject().put("writes", w)); }
                catch (Nv112Friends.NotReady nr) { if (nr.code == 403) artsDeniedAt = System.currentTimeMillis(); return false; }
                if (Nv112Friends.code(r) >= 300) return false;
                for (int k = i; k < end; k++) { String[] a = after.get(k); if (a[1] == null) state.remove(a[0]); else state.put(a[0], a[1]); }
                saveState(me, state);
            }
            return true;
        } catch (Throwable t) { Log.w(TAG, "sync arts " + t); return false; }
    }

    static Map<String, String> loadState(String me) {
        String s = p().getString(artsKey(me), null);
        if (s == null) return null;
        try {
            JSONObject o = new JSONObject(s);
            Map<String, String> m = new HashMap<String, String>();
            for (Iterator<String> it = o.keys(); it.hasNext(); ) { String k = it.next(); m.put(k, o.optString(k)); }
            return m;
        } catch (Throwable t) { return null; }
    }

    static void saveState(String me, Map<String, String> m) {
        try { p().edit().putString(artsKey(me), new JSONObject(m).toString()).apply(); } catch (Throwable ignored) {}
    }
}
