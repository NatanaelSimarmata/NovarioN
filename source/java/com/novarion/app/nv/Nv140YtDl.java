package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.novarion.app.nv.Nv140Yt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 1.03 vc40 — downloads (owner: worker "dl"): "Kualitas download" sheet + "Lokasi download", and the Account › Download list. */
public final class Nv140YtDl {
    private Nv140YtDl() {}

    static final String TAG = "NovarioN";
    static final Handler MAIN = new Handler(Looper.getMainLooper());

    static {
        try {
            Nv105T.p("dl140_title", "Download quality", "Kualitas download", "Qualité du téléchargement", "Letöltési minőség", "ダウンロード画質", "下載畫質");
            Nv105T.p("dl140_loc", "Download location", "Lokasi download", "Emplacement", "Letöltés helye", "保存先", "下載位置");
            Nv105T.p("dl140_app", "App", "App", "App", "App", "App", "App");
            Nv105T.p("dl140_app_s", "Watch offline in NovarioN (Account › Download)", "Tonton offline di NovarioN (Account › Download)", "Hors ligne dans NovarioN (Compte › Téléchargements)", "Offline a NovarioN-ban (Fiók › Letöltések)", "NovarioN でオフライン再生（アカウント › ダウンロード）", "喺 NovarioN 離線睇（帳戶 › 下載）");
            Nv105T.p("dl140_mv", "Internal (Movies)", "Internal (Movies)", "Interne (Movies)", "Belső (Movies)", "内部ストレージ（Movies）", "內部儲存（Movies）");
            Nv105T.p("dl140_mv_s", "Movies/NovarioN — also in Gallery & file manager", "Movies/NovarioN — juga muncul di Galeri & file manager", "Movies/NovarioN — aussi dans la Galerie", "Movies/NovarioN — a Galériában is", "Movies/NovarioN — ギャラリーにも表示", "Movies/NovarioN — 相簿都睇到");
            Nv105T.p("dl140_mv_old", "Needs Android 10+ (saved in App)", "Butuh Android 10+ (disimpan di App)", "Android 10+ requis (enregistré dans l'App)", "Android 10+ kell (az Appba ment)", "Android 10 以降が必要（App に保存）", "要 Android 10+（存喺 App）");
            Nv105T.p("dl140_merge", "Video and audio are downloaded separately and merged on your phone.", "Video dan audio diunduh terpisah lalu digabung di HP.", "Vidéo et audio téléchargés séparément puis fusionnés sur le téléphone.", "A videó és a hang külön töltődik le, majd a telefon egyesíti.", "映像と音声を別々にダウンロードしてスマホで結合します。", "影像同聲音分開下載，再喺手機合併。");
            Nv105T.p("dl140_2k", "WebM (VP9) · longer merge", "WebM (VP9) · gabung lebih lama", "WebM (VP9) · fusion plus longue", "WebM (VP9) · hosszabb egyesítés", "WebM (VP9)・結合に時間がかかります", "WebM (VP9)・合併耐啲");
            Nv105T.p("dl140_go", "Download", "Download", "Télécharger", "Letöltés", "ダウンロード", "下載");
            Nv105T.p("dl140_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
            Nv105T.p("dl140_retry", "Try again", "Coba lagi", "Réessayer", "Újra", "再試行", "再試");
            Nv105T.p("dl140_loading", "Loading qualities…", "Memuat kualitas…", "Chargement…", "Betöltés…", "読み込み中…", "載入緊…");
            Nv105T.p("dl140_what", "Download", "Download", "Téléchargement", "Letöltés", "ダウンロード", "下載");
            Nv105T.p("dl140_live", "Live streams can't be downloaded", "Siaran langsung tidak bisa diunduh", "Les directs ne peuvent pas être téléchargés", "Élő adás nem tölthető le", "ライブ配信はダウンロードできません", "直播唔可以下載");
            Nv105T.p("dl140_already", "Already downloading", "Video ini sedang diunduh", "Déjà en cours", "Már letöltés alatt", "ダウンロード中です", "下載緊");
            Nv105T.p("dl140_started", "Downloading… see Account › Download", "Mengunduh… lihat di Account › Download", "Téléchargement… voir Compte › Téléchargements", "Letöltés… lásd Fiók › Letöltések", "ダウンロード中…アカウント › ダウンロード", "下載緊…睇 帳戶 › 下載");
            Nv105T.p("dl140_wait", "Waiting", "Menunggu", "En attente", "Várakozik", "待機中", "等緊");
            Nv105T.p("dl140_st_v", "Downloading video", "Mengunduh video", "Téléchargement vidéo", "Videó letöltése", "映像をダウンロード中", "下載影像");
            Nv105T.p("dl140_st_a", "Downloading audio", "Mengunduh audio", "Téléchargement audio", "Hang letöltése", "音声をダウンロード中", "下載聲音");
            Nv105T.p("dl140_st_m", "Merging", "Menggabungkan", "Fusion", "Egyesítés", "結合中", "合併緊");
            Nv105T.p("dl140_st_save", "Saving to Movies", "Menyimpan ke Movies", "Enregistrement dans Movies", "Mentés a Movies mappába", "Movies に保存中", "存去 Movies");
            Nv105T.p("dl140_st_done", "Downloaded", "Selesai diunduh", "Téléchargé", "Letöltve", "ダウンロード完了", "下載完成");
            Nv105T.p("dl140_done", "Downloaded: %s", "Selesai diunduh: %s", "Téléchargé : %s", "Letöltve: %s", "完了: %s", "下載完成：%s");
            Nv105T.p("dl140_done_mv", "Saved to Movies/NovarioN: %s", "Tersimpan di Movies/NovarioN: %s", "Enregistré dans Movies/NovarioN : %s", "Mentve: Movies/NovarioN: %s", "Movies/NovarioN に保存: %s", "已存去 Movies/NovarioN：%s");
            Nv105T.p("dl140_done_app", "Saved in App (Movies not available): %s", "Disimpan di App (Movies tidak tersedia): %s", "Enregistré dans l'App : %s", "Az Appba mentve: %s", "App に保存: %s", "已存喺 App：%s");
            Nv105T.p("dl140_fail", "Download failed: %s — %s", "Download gagal: %s — %s", "Échec : %s — %s", "Sikertelen: %s — %s", "失敗: %s — %s", "下載失敗：%s — %s");
            Nv105T.p("dl140_err", "Download failed", "Download gagal", "Échec du téléchargement", "Sikertelen letöltés", "ダウンロード失敗", "下載失敗");
            Nv105T.p("dl140_space", "Not enough storage (needs about %s free)", "Penyimpanan tidak cukup (butuh sekitar %s kosong)", "Stockage insuffisant (%s requis)", "Kevés a tárhely (%s kell)", "空き容量不足（約 %s 必要）", "空間唔夠（要大約 %s）");
            Nv105T.p("dl140_empty", "No downloads yet", "Belum ada download", "Aucun téléchargement", "Még nincs letöltés", "ダウンロードはまだありません", "未有下載");
            Nv105T.p("dl140_empty_s", "Tap Download on a video page", "Ketuk Download di halaman video", "Touchez Télécharger sur une vidéo", "Koppints a Letöltésre a videó oldalán", "動画ページでダウンロードをタップ", "喺影片頁撳下載");
            Nv105T.p("dl140_del", "Delete", "Hapus", "Supprimer", "Törlés", "削除", "刪除");
            Nv105T.p("dl140_share", "Share", "Bagikan", "Partager", "Megosztás", "共有", "分享");
            Nv105T.p("dl140_del_q", "Delete this video from your phone?", "Hapus video ini dari HP?", "Supprimer cette vidéo du téléphone ?", "Törlöd a videót a telefonról?", "この動画をスマホから削除しますか？", "喺手機刪除呢條片？");
            Nv105T.p("dl140_del_ok", "Deleted", "Dihapus", "Supprimé", "Törölve", "削除しました", "已刪除");
            Nv105T.p("dl140_del_no", "Couldn't delete. Delete it from Gallery/file manager.", "Tidak bisa dihapus. Hapus lewat Galeri/file manager.", "Impossible. Supprimez-la depuis la Galerie.", "Nem törölhető. Töröld a Galériából.", "削除できません。ギャラリーから削除してください。", "刪唔到，請喺相簿刪除。");
            Nv105T.p("dl140_share_t", "Share video", "Bagikan video", "Partager la vidéo", "Videó megosztása", "動画を共有", "分享影片");
            Nv105T.p("dl140_open_no", "Can't open this file", "File tidak bisa dibuka", "Impossible d'ouvrir le fichier", "A fájl nem nyitható meg", "ファイルを開けません", "開唔到檔案");
            Nv105T.p("dl140_rm", "Remove", "Hapus dari daftar", "Retirer", "Eltávolítás", "リストから削除", "移除");
            Nv105T.p("dl140_n_ch", "YouTube downloads", "Download YouTube", "Téléchargements YouTube", "YouTube letöltések", "YouTube ダウンロード", "YouTube 下載");
            Nv105T.p("dl140_mv_tag", "Movies", "Movies", "Movies", "Movies", "Movies", "Movies");
            Nv105T.p("dl140_app_tag", "App", "App", "App", "App", "App", "App");
            Nv105T.p("dl140_none", "No qualities available", "Tidak ada kualitas tersedia", "Aucune qualité", "Nincs elérhető minőség", "画質がありません", "冇畫質");
        } catch (Throwable ignored) {}
    }

    static String S(String k) { return Nv105T.t(k); }

    static String size(long b) {
        if (b <= 0) return "";
        if (b >= 1L << 30) return String.format(java.util.Locale.US, "%.1f GB", b / (double) (1L << 30)).replace('.', ',');
        if (b >= 1L << 20) return Math.max(1, Math.round(b / (double) (1L << 20))) + " MB";
        return Math.max(1, b >> 10) + " KB";
    }

    static void toast(final Context c, final String s) {
        MAIN.post(new Runnable() { public void run() { try { Toast.makeText(c, s, Toast.LENGTH_SHORT).show(); } catch (Throwable ignored) {} } });
    }

    // ------------------------------------------------------------------ palette (r9-set: same effective theme as Music/YouTube)
    static final class Pal {
        boolean dark; int bg, sheet, text, text2, line, press, accent, onAccent;
        static Pal of(Context c) {
            Pal p = new Pal();
            boolean sys = false;
            try { sys = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES; } catch (Throwable t) { sys = false; }
            int[] y = Nv160Set.ytPalette(sys);
            p.dark = y[Nv160SetPure.Y_DARK] != 0;
            p.bg = y[Nv160SetPure.Y_BG]; p.sheet = y[Nv160SetPure.Y_SHEET]; p.text = y[Nv160SetPure.Y_TEXT];
            p.text2 = y[Nv160SetPure.Y_TEXT2]; p.line = y[Nv160SetPure.Y_LINE]; p.press = y[Nv160SetPure.Y_PRESS];
            p.accent = y[Nv160SetPure.Y_ACCENT]; p.onAccent = y[Nv160SetPure.Y_ON_ACCENT];
            return p;
        }
    }

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static TextView tv(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s == null ? "" : s); t.setTextSize(sp); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    static GradientDrawable round(int color, float r) { GradientDrawable g = new Nv225Gd(); g.setColor(color); g.setCornerRadius(r); return g; }

    static void pressable(View v, Pal p, float r) {
        try {
            android.content.res.ColorStateList cs = android.content.res.ColorStateList.valueOf(p.press);
            v.setBackground(new android.graphics.drawable.RippleDrawable(cs, null, round(0xFFFFFFFF, r)));
        } catch (Throwable ignored) {}
    }

    /** Radio dot: ring, filled centre when on. */
    static View radio(Context c, Pal p, boolean on) {
        FrameLayout f = new FrameLayout(c);
        GradientDrawable ring = new Nv225Gd(); ring.setShape(GradientDrawable.OVAL); ring.setStroke(dp(c, 2), on ? p.accent : p.text2);
        f.setBackground(ring);
        View dot = new View(c);
        GradientDrawable d = new Nv225Gd(); d.setShape(GradientDrawable.OVAL); d.setColor(p.accent);
        dot.setBackground(d); dot.setVisibility(on ? View.VISIBLE : View.INVISIBLE);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(c, 10), dp(c, 10), Gravity.CENTER);
        f.addView(dot, lp);
        return f;
    }

    static String loc() { try { return NvCtx.prefs().getString("nv140_dl_loc", "app"); } catch (Throwable t) { return "app"; } }
    static void setLoc(String l) { try { NvCtx.prefs().edit().putString("nv140_dl_loc", l).apply(); } catch (Throwable ignored) {} }
    static int lastH() { try { return NvCtx.prefs().getInt("nv140_dl_h", 0); } catch (Throwable t) { return 0; } }
    static void setLastH(int h) { try { NvCtx.prefs().edit().putInt("nv140_dl_h", h).apply(); } catch (Throwable ignored) {} }

    // ================================================================== sheet
    public static void showSheet(final Activity a, final Video v) {
        try {
            if (a == null || a.isFinishing() || v == null || v.id == null) return;
            if (Nv137Guest.isGuest()) { Nv137Guest.block(a, S("dl140_what")); return; }
            if (v.live || v.upcoming) { toast(a, S("dl140_live")); return; }
            if (Nv140DlTask.running(v.id) != null) { toast(a, S("dl140_already")); return; }
            new Sheet(a, v).show();
        } catch (Throwable t) { Log.w(TAG, "140 dl sheet", t); }
    }

    static final class Sheet {
        final Activity a; final Video v; final Pal p; final Dialog d;
        final LinearLayout qBox, locBox; final TextView go;
        List<StreamOpt> opts; int sel = -1; String location;

        Sheet(Activity a, Video v) {
            this.a = a; this.v = v; this.p = Pal.of(a);
            location = loc();
            if ("movies".equals(location) && !Nv140DlStore.moviesOk(a)) location = "app";
            d = new Dialog(a);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout root = new LinearLayout(a);
            root.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable bg = new Nv225Gd(); bg.setColor(p.sheet);
            float r = dp(a, 16); bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
            root.setBackground(bg);
            root.setPadding(0, dp(a, 8), 0, dp(a, 12));
            View handle = new View(a); handle.setBackground(round(p.line, dp(a, 2)));
            LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(dp(a, 36), dp(a, 4)); hl.gravity = Gravity.CENTER_HORIZONTAL; hl.bottomMargin = dp(a, 10);
            root.addView(handle, hl);

            ScrollView sc = new ScrollView(a);
            LinearLayout col = new LinearLayout(a); col.setOrientation(LinearLayout.VERTICAL);
            sc.addView(col);
            TextView title = tv(a, S("dl140_title"), 18f, p.text, true);
            title.setPadding(dp(a, 20), dp(a, 4), dp(a, 20), 0);
            col.addView(title);
            if (v.title != null) {
                TextView st = tv(a, v.title, 13f, p.text2, false); st.setSingleLine(true); st.setEllipsize(TextUtils.TruncateAt.END);
                st.setPadding(dp(a, 20), dp(a, 2), dp(a, 20), dp(a, 8));
                col.addView(st);
            }
            qBox = new LinearLayout(a); qBox.setOrientation(LinearLayout.VERTICAL);
            col.addView(qBox);
            View ln = new View(a); ln.setBackgroundColor(p.line);
            LinearLayout.LayoutParams lnp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 1))); lnp.topMargin = dp(a, 8); lnp.bottomMargin = dp(a, 8);
            col.addView(ln, lnp);
            TextView lt = tv(a, S("dl140_loc"), 16f, p.text, true);
            lt.setPadding(dp(a, 20), dp(a, 4), dp(a, 20), dp(a, 4));
            col.addView(lt);
            locBox = new LinearLayout(a); locBox.setOrientation(LinearLayout.VERTICAL);
            col.addView(locBox);
            int maxH = (int) (a.getResources().getDisplayMetrics().heightPixels * 0.72f);
            root.addView(sc, new LinearLayout.LayoutParams(-1, -2));
            sc.getLayoutParams().height = -2;
            final ScrollView fsc = sc; final int fmax = maxH;
            sc.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
                public void onGlobalLayout() {
                    try { if (fsc.getHeight() > fmax) { fsc.getLayoutParams().height = fmax; fsc.requestLayout(); } } catch (Throwable ignored) {}
                }
            });

            LinearLayout btns = new LinearLayout(a); btns.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            btns.setPadding(dp(a, 12), dp(a, 10), dp(a, 16), 0);
            TextView cancel = tv(a, S("dl140_cancel"), 15f, p.text, true);
            cancel.setPadding(dp(a, 16), dp(a, 9), dp(a, 16), dp(a, 9)); pressable(cancel, p, dp(a, 18));
            cancel.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { try { d.dismiss(); } catch (Throwable ignored) {} } });
            btns.addView(cancel);
            go = tv(a, S("dl140_go"), 15f, p.onAccent, true);
            go.setPadding(dp(a, 20), dp(a, 9), dp(a, 20), dp(a, 9));
            go.setBackground(round(p.accent, dp(a, 18)));
            LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-2, -2); gl.leftMargin = dp(a, 8);
            btns.addView(go, gl);
            go.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { start(); } });
            root.addView(btns);
            d.setContentView(root);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(0));
                w.setGravity(Gravity.BOTTOM);
                w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
                w.setWindowAnimations(android.R.style.Animation_InputMethod);
                w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND); w.setDimAmount(0.5f);
            }
            renderLoc();
            loading();
        }

        void show() { try { d.show(); load(); } catch (Throwable t) { Log.w(TAG, "140 sheet show", t); } }

        void setGo(boolean on) { go.setEnabled(on); go.setAlpha(on ? 1f : 0.4f); }

        void loading() {
            qBox.removeAllViews(); setGo(false);
            LinearLayout r = new LinearLayout(a); r.setGravity(Gravity.CENTER_VERTICAL); r.setPadding(dp(a, 20), dp(a, 14), dp(a, 20), dp(a, 14));
            ProgressBar pb = new ProgressBar(a);
            try { pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(p.accent)); } catch (Throwable ignored) {}
            r.addView(pb, new LinearLayout.LayoutParams(dp(a, 24), dp(a, 24)));
            TextView t = tv(a, S("dl140_loading"), 14f, p.text2, false); t.setPadding(dp(a, 14), 0, 0, 0);
            r.addView(t);
            qBox.addView(r);
        }

        void load() {
            loading();
            new Thread(new Runnable() { public void run() {
                final Res<List<StreamOpt>> res = Nv140YtStream.downloadOptions(a.getApplicationContext(), v.id);
                MAIN.post(new Runnable() { public void run() { try { if (d.isShowing()) loaded(res); } catch (Throwable t) { Log.w(TAG, "140 sheet loaded", t); } } });
            } }, "nv140-dl-opts").start();
        }

        void loaded(Res<List<StreamOpt>> res) {
            qBox.removeAllViews();
            if (res == null || !res.ok || res.v == null || res.v.isEmpty()) {
                TextView e = tv(a, res != null && res.err != null ? res.err : S("dl140_none"), 14f, p.text2, false);
                e.setPadding(dp(a, 20), dp(a, 12), dp(a, 20), dp(a, 6));
                qBox.addView(e);
                TextView rt = tv(a, S("dl140_retry"), 14f, p.accent, true);
                rt.setPadding(dp(a, 20), dp(a, 8), dp(a, 20), dp(a, 10)); pressable(rt, p, dp(a, 8));
                rt.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { load(); } });
                qBox.addView(rt, new LinearLayout.LayoutParams(-2, -2));
                setGo(false);
                return;
            }
            opts = res.v;
            sel = 0;
            int want = lastH();
            if (want > 0) for (int i = 0; i < opts.size(); i++) if (opts.get(i).height <= want) { sel = i; break; }
            renderQ();
            setGo(true);
        }

        void renderQ() {
            qBox.removeAllViews();
            for (int i = 0; i < opts.size(); i++) {
                final int idx = i; StreamOpt o = opts.get(i);
                String sub = "webm".equals(Nv140YtStream.ext(o)) ? S("dl140_2k") : null;
                qBox.addView(row(o.label, sub, size(o.approxBytes), i == sel, true, new View.OnClickListener() {
                    public void onClick(View x) { sel = idx; renderQ(); }
                }));
            }
            TextView note = tv(a, S("dl140_merge"), 12f, p.text2, false);
            note.setPadding(dp(a, 20), dp(a, 4), dp(a, 20), dp(a, 2));
            qBox.addView(note);
        }

        void renderLoc() {
            locBox.removeAllViews();
            boolean mvOk = Nv140DlStore.moviesOk(a);
            locBox.addView(row(S("dl140_app"), S("dl140_app_s"), null, "app".equals(location), true, new View.OnClickListener() {
                public void onClick(View x) { location = "app"; setLoc(location); renderLoc(); }
            }));
            locBox.addView(row(S("dl140_mv"), mvOk ? S("dl140_mv_s") : S("dl140_mv_old"), null, "movies".equals(location), mvOk, new View.OnClickListener() {
                public void onClick(View x) { location = "movies"; setLoc(location); renderLoc(); }
            }));
        }

        View row(String label, String sub, String right, boolean on, boolean enabled, View.OnClickListener click) {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(dp(a, 20), dp(a, 10), dp(a, 20), dp(a, 10));
            r.setMinimumHeight(dp(a, 48));
            r.addView(radio(a, p, on), new LinearLayout.LayoutParams(dp(a, 20), dp(a, 20)));
            LinearLayout tx = new LinearLayout(a); tx.setOrientation(LinearLayout.VERTICAL); tx.setPadding(dp(a, 16), 0, dp(a, 8), 0);
            tx.addView(tv(a, label, 15f, p.text, on));
            if (sub != null) tx.addView(tv(a, sub, 12f, p.text2, false));
            r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            if (right != null && right.length() > 0) r.addView(tv(a, "~" + right, 13f, p.text2, false));
            if (enabled) { pressable(r, p, 0); r.setOnClickListener(click); } else r.setAlpha(0.45f);
            return r;
        }

        void start() {
            try {
                if (opts == null || sel < 0 || sel >= opts.size()) return;
                if (Nv140DlTask.running(v.id) != null) { toast(a, S("dl140_already")); d.dismiss(); return; }
                StreamOpt o = opts.get(sel);
                setLastH(o.height);
                Nv140DlTask.start(a.getApplicationContext(), v, o, "movies".equals(location));
                toast(a, S("dl140_started"));
                d.dismiss();
            } catch (Throwable t) { Log.w(TAG, "140 dl start", t); toast(a, S("dl140_err")); }
        }
    }

    // ================================================================== Account › Download list
    /** Account › Download list view (in-app + Movies/NovarioN). A fresh View on every call. */
    public static View listView(final Activity a) {
        final Pal p = Pal.of(a);
        final ScrollView sc = new ScrollView(a);
        sc.setBackgroundColor(p.bg);
        sc.setFillViewport(true);
        final LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, dp(a, 4), 0, dp(a, 24));
        sc.addView(col, new ViewGroup.LayoutParams(-1, -2));
        final ListUi ui = new ListUi(a, p, col);
        final Runnable l = new Runnable() { public void run() { ui.onChange(); } };
        sc.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            public void onViewAttachedToWindow(View v) { Nv140DlTask.LISTENERS.addIfAbsent(l); ui.reload(); }
            public void onViewDetachedFromWindow(View v) { Nv140DlTask.LISTENERS.remove(l); }
        });
        return sc;
    }

    static final class ListUi {
        final Activity a; final Pal p; final LinearLayout col;
        final Map<String, Object[]> live = new HashMap<String, Object[]>(); // task id -> {ProgressBar, TextView}
        String shape = ""; boolean loadingNow;
        volatile Map<String, String> metaLines = new HashMap<String, String>(); // vc41 (dl): item id -> "channel · date"

        ListUi(Activity a, Pal p, LinearLayout col) { this.a = a; this.p = p; this.col = col; }

        String shapeNow() {
            StringBuilder b = new StringBuilder();
            for (Nv140DlTask.Task t : Nv140DlTask.visible()) b.append(t.id).append(':').append(t.state).append(',');
            return b.toString();
        }

        void onChange() {
            String s = shapeNow();
            if (!s.equals(shape)) { reload(); return; }
            for (Nv140DlTask.Task t : Nv140DlTask.visible()) {
                Object[] o = live.get(t.id);
                if (o == null) continue;
                ((ProgressBar) o[0]).setProgress(t.permille);
                ((TextView) o[1]).setText(stageText(t));
            }
        }

        String stageText(Nv140DlTask.Task t) {
            if (t.state == Nv140DlTask.ST_FAIL) return t.err;
            String s = t.stage == null ? "" : t.stage;
            return t.state == Nv140DlTask.ST_WAIT ? s : s + " · " + (t.permille / 10) + "%";
        }

        void reload() {
            if (loadingNow) return;
            loadingNow = true;
            final Context app = a.getApplicationContext();
            new Thread(new Runnable() { public void run() {
                List<Nv140DlStore.Item> items;
                try { items = Nv140DlStore.list(app); } catch (Throwable t) { items = new ArrayList<Nv140DlStore.Item>(); }
                final List<Nv140DlStore.Item> fi = items;
                final Map<String, String> lines = new HashMap<String, String>(); // vc41: item id -> "channel · date"
                for (Nv140DlStore.Item it : items) {
                    try {
                        Nv140Yt.DlMeta m = it.vid == null ? null : Nv140DlMeta.read(metaDir(app), it.vid);
                        String ln = Nv140DlMeta.listLine(it.channel, m);
                        if (ln != null && it.id != null) lines.put(it.id, ln);
                    } catch (Throwable ignored) {}
                }
                metaLines = lines;
                MAIN.post(new Runnable() { public void run() { loadingNow = false; try { build(fi); } catch (Throwable t) { Log.w(TAG, "140 dl list", t); } } });
            } }, "nv140-dl-list").start();
        }

        void build(List<Nv140DlStore.Item> items) {
            col.removeAllViews(); live.clear();
            shape = shapeNow();
            List<Nv140DlTask.Task> tasks = Nv140DlTask.visible();
            for (Nv140DlTask.Task t : tasks) col.addView(taskRow(t));
            for (Nv140DlStore.Item it : items) col.addView(itemRow(it));
            if (tasks.isEmpty() && items.isEmpty()) {
                LinearLayout e = new LinearLayout(a); e.setOrientation(LinearLayout.VERTICAL); e.setGravity(Gravity.CENTER);
                e.setPadding(dp(a, 32), dp(a, 96), dp(a, 32), dp(a, 32));
                TextView t1 = tv(a, S("dl140_empty"), 17f, p.text, true); t1.setGravity(Gravity.CENTER);
                TextView t2 = tv(a, S("dl140_empty_s"), 14f, p.text2, false); t2.setGravity(Gravity.CENTER); t2.setPadding(0, dp(a, 6), 0, 0);
                e.addView(t1); e.addView(t2);
                col.addView(e, new LinearLayout.LayoutParams(-1, -2));
            }
        }

        LinearLayout baseRow() {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(dp(a, 12), dp(a, 8), dp(a, 4), dp(a, 8));
            return r;
        }

        ImageView thumb(String file, String url, String uri) {
            final ImageView iv = new ImageView(a);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackground(round(p.line, dp(a, 8)));
            iv.setClipToOutline(true);
            loadThumb(iv, file, url, uri);
            return iv;
        }

        void loadThumb(final ImageView iv, final String file, final String url, final String uri) {
            final Context app = a.getApplicationContext();
            new Thread(new Runnable() { public void run() {
                Bitmap b = null;
                try {
                    if (file != null && new File(file).exists()) {
                        BitmapFactory.Options o = new BitmapFactory.Options(); o.inSampleSize = 2;
                        b = BitmapFactory.decodeFile(file, o);
                    }
                    if (b == null && uri != null && Build.VERSION.SDK_INT >= 29)
                        b = app.getContentResolver().loadThumbnail(Uri.parse(uri), new android.util.Size(320, 180), null);
                } catch (Throwable ignored) {}
                final Bitmap fb = b;
                if (fb != null) MAIN.post(new Runnable() { public void run() { iv.setImageBitmap(fb); } });
                else if (url != null) MAIN.post(new Runnable() { public void run() { try { NvUtil.image(iv, url, dp(a, 128)); } catch (Throwable ignored) {} } });
            } }, "nv140-dl-thumb").start();
        }

        TextView dots(final View.OnClickListener l) {
            TextView m = tv(a, "\u22EE", 22f, p.text, true);
            m.setGravity(Gravity.CENTER);
            pressable(m, p, dp(a, 20));
            m.setOnClickListener(l);
            return m;
        }

        View text(String title, String sub) {
            LinearLayout tx = new LinearLayout(a); tx.setOrientation(LinearLayout.VERTICAL); tx.setPadding(dp(a, 12), 0, dp(a, 4), 0);
            TextView t = tv(a, title, 14.5f, p.text, false); t.setMaxLines(2); t.setEllipsize(TextUtils.TruncateAt.END);
            tx.addView(t);
            if (sub != null) { TextView s = tv(a, sub, 12f, p.text2, false); s.setSingleLine(true); s.setEllipsize(TextUtils.TruncateAt.END); s.setPadding(0, dp(a, 3), 0, 0); tx.addView(s); }
            return tx;
        }

        View taskRow(final Nv140DlTask.Task t) {
            LinearLayout r = baseRow();
            r.addView(thumb(null, t.v.thumb, null), new LinearLayout.LayoutParams(dp(a, 128), dp(a, 72)));
            LinearLayout mid = new LinearLayout(a); mid.setOrientation(LinearLayout.VERTICAL);
            mid.addView(text(t.v.title, t.opt.label + (t.opt.approxBytes > 0 ? " · ~" + size(t.opt.approxBytes) : "") + " · " + (t.movies ? S("dl140_mv_tag") : S("dl140_app_tag"))));
            TextView st = tv(a, stageText(t), 12f, t.state == Nv140DlTask.ST_FAIL ? 0xFFE53935 : p.accent, false);
            st.setPadding(dp(a, 12), dp(a, 4), dp(a, 4), dp(a, 2)); st.setMaxLines(2);
            mid.addView(st);
            ProgressBar pb = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal);
            pb.setMax(1000); pb.setProgress(t.permille);
            try { pb.setProgressTintList(android.content.res.ColorStateList.valueOf(p.accent)); } catch (Throwable ignored) {}
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-1, dp(a, 4)); pl.leftMargin = dp(a, 12); pl.rightMargin = dp(a, 4);
            if (t.state != Nv140DlTask.ST_FAIL) mid.addView(pb, pl);
            r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
            live.put(t.id, new Object[]{pb, st});
            if (t.state == Nv140DlTask.ST_FAIL) {
                r.addView(dots(new View.OnClickListener() { public void onClick(View v) {
                    try {
                        PopupMenu m = new PopupMenu(a, v);
                        m.getMenu().add(0, 1, 0, S("dl140_retry"));
                        m.getMenu().add(0, 2, 1, S("dl140_rm"));
                        m.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
                            public boolean onMenuItemClick(android.view.MenuItem mi) {
                                Nv140DlTask.dismiss(t);
                                if (mi.getItemId() == 1) showSheet(a, t.v);
                                return true;
                            }
                        });
                        m.show();
                    } catch (Throwable e) { Log.w(TAG, "140 menu", e); }
                } }), new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)));
            } else {
                TextView x = tv(a, "\u2715", 18f, p.text, false);
                x.setGravity(Gravity.CENTER); pressable(x, p, dp(a, 20));
                x.setContentDescription(S("dl140_cancel"));
                x.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { Nv140DlTask.cancel(t); } });
                r.addView(x, new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)));
            }
            return r;
        }

        View itemRow(final Nv140DlStore.Item it) {
            LinearLayout r = baseRow();
            r.addView(thumb(it.thumbFile, it.thumbUrl, it.movies() ? it.uri : null), new LinearLayout.LayoutParams(dp(a, 128), dp(a, 72)));
            StringBuilder sub = new StringBuilder();
            if (it.quality != null) sub.append(it.quality).append(" · ");
            if (it.bytes > 0) sub.append(size(it.bytes)).append(" · ");
            sub.append(it.movies() ? S("dl140_mv_tag") : S("dl140_app_tag"));
            String title = it.title == null ? "" : it.title;
            LinearLayout mid = new LinearLayout(a); mid.setOrientation(LinearLayout.VERTICAL);
            mid.addView(text(title, sub.toString()));
            String chLine = it.id == null ? null : metaLines.get(it.id);
            if (chLine == null && it.channel != null && it.channel.length() > 0) chLine = it.channel;
            if (chLine != null) {
                TextView ch = tv(a, chLine, 12f, p.text2, false); ch.setSingleLine(true); ch.setEllipsize(TextUtils.TruncateAt.END);
                ch.setPadding(dp(a, 12), dp(a, 1), dp(a, 4), 0);
                mid.addView(ch);
            }
            r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
            final View.OnClickListener menu = new View.OnClickListener() { public void onClick(View v) { itemMenu(v, it); } };
            r.addView(dots(menu), new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)));
            pressable(r, p, 0);
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { open(it); } });
            r.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) { itemMenu(v, it); return true; } });
            return r;
        }

        void open(Nv140DlStore.Item it) {
            try {
                File f = it.file();
                if (f != null && f.exists() && f.canRead()) { Nv140YtUi.openFile(a, f, it.title); return; }
                Intent vi = Nv140DlStore.viewIntent(it);
                if (vi != null) { a.startActivity(vi); return; }
                toast(a, S("dl140_open_no"));
            } catch (Throwable t) { Log.w(TAG, "140 open", t); toast(a, S("dl140_open_no")); }
        }

        void itemMenu(View anchor, final Nv140DlStore.Item it) {
            try {
                PopupMenu m = new PopupMenu(a, anchor);
                m.getMenu().add(0, 1, 0, S("dl140_share"));
                m.getMenu().add(0, 2, 1, S("dl140_del"));
                m.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
                    public boolean onMenuItemClick(android.view.MenuItem mi) {
                        if (mi.getItemId() == 1) share(it); else confirmDelete(it);
                        return true;
                    }
                });
                m.show();
            } catch (Throwable t) { Log.w(TAG, "140 item menu", t); }
        }

        void share(final Nv140DlStore.Item it) {
            final Context app = a.getApplicationContext();
            new Thread(new Runnable() { public void run() {
                final Uri u = Nv140DlStore.shareUri(app, it);
                MAIN.post(new Runnable() { public void run() {
                    try {
                        if (u == null) { toast(a, S("dl140_open_no")); return; }
                        Intent s = new Intent(Intent.ACTION_SEND);
                        s.setType(it.mime == null ? "video/*" : it.mime);
                        s.putExtra(Intent.EXTRA_STREAM, u);
                        if (it.title != null) s.putExtra(Intent.EXTRA_TITLE, it.title);
                        s.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        a.startActivity(Intent.createChooser(s, S("dl140_share_t")));
                    } catch (Throwable t) { Log.w(TAG, "140 share", t); toast(a, S("dl140_open_no")); }
                } });
            } }, "nv140-dl-share").start();
        }

        void confirmDelete(final Nv140DlStore.Item it) {
            try {
                new AlertDialog.Builder(a).setMessage(S("dl140_del_q"))
                        .setNegativeButton(S("dl140_cancel"), null)
                        .setPositiveButton(S("dl140_del"), new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dd, int w) {
                                final Context app = a.getApplicationContext();
                                new Thread(new Runnable() { public void run() {
                                    boolean ok = Nv140DlStore.delete(app, it);
                                    toast(a, S(ok ? "dl140_del_ok" : "dl140_del_no"));
                                    MAIN.post(new Runnable() { public void run() { reload(); } });
                                } }, "nv140-dl-del").start();
                            }
                        }).show();
            } catch (Throwable t) { Log.w(TAG, "140 del dlg", t); }
        }
    }

    // ---- vc41 contract stubs (owner: worker "dl")
    // vc41 (worker "dl"): metadata of downloaded videos — storage/logic in Nv140DlMeta (plain Java, unit-tested).
    static File metaDir(Context c) { return new File(c.getFilesDir(), "nv140_dl_meta"); }

    /** Saved metadata of a downloaded video; null if none (e.g. 1.03 download not yet opened online). Local, any thread. */
    public static Nv140Yt.DlMeta meta(android.content.Context c, String videoId) {
        try {
            if (c == null || videoId == null) return null;
            Nv140Yt.DlMeta m = Nv140DlMeta.read(metaDir(c), videoId);
            if (m != null && m.thumbFile == null) { // thumbnail of another download of the same video
                for (Nv140DlStore.Item it : Nv140DlStore.load(c))
                    if (videoId.equals(it.vid) && it.thumbFile != null && new File(it.thumbFile).isFile()) { m.thumbFile = it.thumbFile; break; }
            }
            return m;
        } catch (Throwable t) { Log.w(TAG, "141 meta", t); return null; }
    }

    /** Download record of a file (App or Movies/NovarioN) -> its metadata; null if none. */
    public static Nv140Yt.DlMeta metaForFile(android.content.Context c, java.io.File f) {
        try {
            String vid = vidForFile(c, f);
            return vid == null ? null : meta(c, vid);
        } catch (Throwable t) { Log.w(TAG, "141 metaForFile", t); return null; }
    }

    static String vidForFile(Context c, File f) {
        if (c == null || f == null) return null;
        List<Nv140DlStore.Item> l = Nv140DlStore.load(c);
        for (Nv140DlStore.Item it : l) if (it.vid != null && it.path != null && it.path.equals(f.getPath())) return it.vid;
        for (Nv140DlStore.Item it : l) if (it.vid != null && Nv140DlMeta.samePath(it.path, it.bytes, f)) return it.vid;
        return null;
    }

    static final java.util.Set<String> REFRESHING = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());

    /** Watch page, bg thread, after details load: fill/refresh the record if this video is downloaded and its
     *  metadata is missing (1.03 downloads), partial, or older than 7 days. No-op otherwise. */
    public static void refreshMeta(android.content.Context c, Nv140Yt.Details d) {
        String vid = d == null || d.video == null ? null : d.video.id;
        if (c == null || Nv140DlMeta.key(vid) == null) return;
        if (!REFRESHING.add(vid)) return;
        try {
            String thumbFile = null; boolean downloaded = false;
            for (Nv140DlStore.Item it : Nv140DlStore.load(c)) if (vid.equals(it.vid)) {
                downloaded = true;
                if (thumbFile == null && it.thumbFile != null && new File(it.thumbFile).isFile()) thumbFile = it.thumbFile;
            }
            if (!downloaded) return;
            File dir = metaDir(c);
            long now = System.currentTimeMillis();
            Nv140Yt.DlMeta old = Nv140DlMeta.read(dir, vid);
            if (!Nv140DlMeta.needsRefresh(old, now)) return;
            Nv140Yt.DlMeta m = Nv140DlMeta.fromDetails(d, old, now);
            if (!m.complete) return; // Details carried nothing useful: keep what we have
            m.videoId = vid;
            if (m.thumbFile == null) m.thumbFile = thumbFile;
            if (Nv140DlMeta.write(dir, m)) Nv140DlMeta.fetchImages(dir, m, old != null);
        } catch (Throwable t) { Log.w(TAG, "141 refreshMeta", t); }
        finally { REFRESHING.remove(vid); }
    }

    /** Download task (bg thread, before the index entry is added): store the record + images. Never throws. */
    static void saveMetaAtDownload(Context c, Video v, Nv140Yt.Details det, String thumbFile) {
        try {
            if (v == null || Nv140DlMeta.key(v.id) == null) return;
            File dir = metaDir(c);
            long now = System.currentTimeMillis();
            Nv140Yt.DlMeta old = Nv140DlMeta.read(dir, v.id);
            Nv140Yt.DlMeta m = det != null ? Nv140DlMeta.fromDetails(det, Nv140DlMeta.fromVideo(v, old, now), now)
                                           : Nv140DlMeta.fromVideo(v, old, now);
            m.videoId = v.id;
            if (thumbFile != null) m.thumbFile = thumbFile;
            if (Nv140DlMeta.write(dir, m)) Nv140DlMeta.fetchImages(dir, m, false);
        } catch (Throwable t) { Log.w(TAG, "141 meta save", t); }
    }

    /** After deleting a download: drop the record + images if no other download of the same video remains. */
    static void dropMetaIfUnused(Context c, String vid) {
        try {
            if (vid == null) return;
            for (Nv140DlStore.Item it : Nv140DlStore.load(c)) if (vid.equals(it.vid)) return;
            if (Nv140DlTask.running(vid) != null) return;
            Nv140DlMeta.delete(metaDir(c), vid);
        } catch (Throwable t) { Log.w(TAG, "141 meta drop", t); }
    }

    /** Orphan cleanup (files removed from Gallery etc.). keep = vids still indexed. */
    static void gcMeta(Context c, List<Nv140DlStore.Item> indexed) {
        try {
            java.util.Set<String> keep = new java.util.HashSet<String>();
            for (Nv140DlStore.Item it : indexed) if (it.vid != null) keep.add(it.vid);
            for (Nv140DlTask.Task t : Nv140DlTask.TASKS) if (t.v != null && t.v.id != null) keep.add(t.v.id);
            Nv140DlMeta.gc(metaDir(c), keep, System.currentTimeMillis());
        } catch (Throwable t) { Log.w(TAG, "141 meta gc", t); }
    }

}
