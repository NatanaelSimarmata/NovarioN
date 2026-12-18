package com.novarion.app.nv;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.internal.ComposableLambdaImpl;
import androidx.compose.ui.Modifier;
import androidx.compose.ui.layout.LayoutCoordinates;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.playback.PlayerConnection;
import com.metrolist.music.utils.SearchRoutes;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function3;


public final class Nv274 {
    private Nv274() {}

    static final String TAG = "Nv274";
    static final Handler MAIN = new Handler(Looper.getMainLooper());

    static {
        Nv105T.p("q274_title", "Quick search", "Cari cepat", "Recherche rapide", "Gyorskeresés", "クイック検索", "快速搜尋");
        Nv105T.p("q274_hint", "Search songs…", "Cari lagu…", "Rechercher des chansons…", "Dalok keresése…", "曲を検索…", "搜尋歌曲…");
        Nv105T.p("q274_all", "See all results", "Lihat semua hasil", "Voir tous les résultats", "Összes találat", "すべての結果", "查看所有結果");
        Nv105T.p("q274_none", "No songs found", "Tidak ada lagu ditemukan", "Aucune chanson trouvée", "Nincs találat", "曲が見つかりません", "找不到歌曲");
        Nv105T.p("q274_searching", "Searching…", "Mencari…", "Recherche…", "Keresés…", "検索中…", "搜尋中…");
        Nv105T.p("q274_error", "Search failed. Check your connection.", "Pencarian gagal. Periksa koneksimu.", "Échec de la recherche. Vérifie ta connexion.", "A keresés sikertelen. Ellenőrizd a kapcsolatot.", "検索に失敗しました。接続を確認してください。", "搜尋失敗，請檢查連線。");
        Nv105T.p("q274_close", "Close", "Tutup", "Fermer", "Bezárás", "閉じる", "關閉");
        Nv105T.p("q274_from", "Playing from %s", "Diputar dari %s", "Lecture depuis %s", "Lejátszás innen: %s", "%s から再生中", "正在播放自 %s");
        Nv105T.p("q274_autoplay", "AutoPlay", "Putar otomatis", "Lecture automatique", "Automatikus lejátszás", "自動再生", "自動播放");
        Nv105T.p("q274_autoplay_d", "Keep playing similar songs when the queue ends", "Lanjut memutar lagu serupa saat antrean habis", "Continuer avec des chansons similaires à la fin de la file", "Hasonló dalok folytatása a várólista végén", "キューの終了後も似た曲を再生", "佇列結束後繼續播放相似歌曲");
        Nv105T.p("q274_scrub_cancel", "Release to cancel", "Lepas untuk batal", "Relâche pour annuler", "Engedd el a megszakításhoz", "離すとキャンセル", "放開以取消");
    }

    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }


    static int amt() {
        try { return Nv269Glass.amt(); } catch (Throwable e) { return 1; }
    }


    static int animTier(Context c) {
        int motion = 0;
        try { motion = Nv174Ui.motionMode(); } catch (Throwable ignored) {}
        boolean systemOff = false;
        try {
            systemOff = Settings.Global.getFloat(c.getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
        } catch (Throwable ignored) {}
        return Nv274Pure.animTier(amt(), motion, systemOff);
    }

    static boolean dark(Context c) {
        try { return Nv160Set.effDark(NvUtil.dark(c)); } catch (Throwable e) { return true; }
    }

    static GradientDrawable panel(Context c, float radiusDp) {
        GradientDrawable g = new Nv225Gd();
        boolean d = dark(c);
        int a = amt();

        int alpha = a == 0 ? 0xB8 : a == 1 ? 0xE6 : 0xFF;
        g.setColor((alpha << 24) | (d ? 0x14161E : 0xF4F5F8));
        g.setCornerRadius(dp(c, radiusDp));
        g.setStroke(Math.max(1, dp(c, 1)), d ? 0x55FFFFFF : 0x33000000);
        return g;
    }

    static int fg(Context c) { return dark(c) ? 0xFFFFFFFF : 0xFF14181F; }
    static int fg2(Context c) { return dark(c) ? 0xB3FFFFFF : 0x9914181F; }

    static TextView tv(Context c, String s, float sp, int col, boolean bold) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(col);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }


    private static Dialog quickDlg;


    public static boolean quick(final Activity a) {
        if (a == null || a.isFinishing()) return false;
        try {
            if (quickDlg != null && quickDlg.isShowing()) return true;
            final Quick q = new Quick(a);
            QuickDialog d = new QuickDialog(a, q);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            d.setContentView(q.root);
            Window w = d.getWindow();
            if (w != null) {


                try { w.setWindowAnimations(0); } catch (Throwable ignored) {}
                w.setBackgroundDrawable(q.scrim);
                w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
                w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
                        | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            }
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                public void onDismiss(android.content.DialogInterface x) {
                    q.closed = true;
                    q.revision++;
                    MAIN.removeCallbacks(q.debounce);
                    MAIN.removeCallbacks(q.forceDismiss);
                    if (q.scrimAnim != null) q.scrimAnim.cancel();
                    if (quickDlg == q.dlg) quickDlg = null;
                }
            });
            q.dlg = d;
            quickDlg = d;
            d.show();
            q.enter();
            q.input.requestFocus();
            return true;
        } catch (Throwable e) {
            Log.w(TAG, "quick", e);
            return false;
        }
    }


    static final class QuickDialog extends Dialog {
        final Quick q;

        QuickDialog(Activity a, Quick q) {
            super(a, android.R.style.Theme_Translucent_NoTitleBar);
            this.q = q;
        }

        public void dismiss() {
            if (q != null) q.requestDismiss(null);
            else super.dismiss();
        }

        void dismissNow() { super.dismiss(); }
    }

    static final class Quick {
        final Activity a;
        final LinearLayout root;
        final LinearLayout card;
        final EditText input;
        final LinearLayout list;
        final TextView status;
        final TextView seeAll;
        final Runnable debounce;

        final ColorDrawable scrim;

        final int tier;
        final int glass;
        Dialog dlg;
        boolean closed;

        boolean closing;
        boolean dismissed;
        Runnable pendingAfter;
        ValueAnimator scrimAnim;
        final Runnable forceDismiss = new Runnable() {
            public void run() { dismissNow(); }
        };
        int revision;
        String query = "";

        Quick(final Activity a) {
            this.a = a;
            glass = amt();
            tier = animTier(a);


            scrim = new ColorDrawable(tier == Nv274Pure.ANIM_OFF ? 0x66000000 : 0x00000000);
            root = new LinearLayout(a);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(dp(a, 14), dp(a, 28), dp(a, 14), dp(a, 14));
            root.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { close(); }
            });

            card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(panel(a, 24));
            card.setPadding(dp(a, 16), dp(a, 14), dp(a, 16), dp(a, 10));
            card.setClickable(true);
            if (tier != Nv274Pure.ANIM_OFF) card.setAlpha(0f);
            root.addView(card, new LinearLayout.LayoutParams(-1, -2));

            LinearLayout head = new LinearLayout(a);
            head.setGravity(Gravity.CENTER_VERTICAL);
            TextView title = tv(a, t("q274_title"), 17f, fg(a), true);
            head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView x = tv(a, "✕", 18f, fg2(a), true);
            x.setContentDescription(t("q274_close"));
            x.setPadding(dp(a, 10), dp(a, 4), dp(a, 2), dp(a, 4));
            x.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { close(); }
            });
            head.addView(x);
            card.addView(head);

            input = new EditText(a);
            input.setHint(t("q274_hint"));
            input.setTextColor(fg(a));
            input.setHintTextColor(fg2(a));
            input.setTextSize(16f);
            input.setSingleLine(true);
            input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
            GradientDrawable ig = new Nv225Gd();
            ig.setColor(dark(a) ? 0x26FFFFFF : 0x14000000);
            ig.setCornerRadius(dp(a, 14));
            input.setBackground(ig);
            input.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 10));
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, -2);
            ilp.topMargin = dp(a, 10);
            card.addView(input, ilp);

            status = tv(a, "", 13f, fg2(a), false);
            status.setPadding(dp(a, 2), dp(a, 8), dp(a, 2), dp(a, 2));
            status.setVisibility(View.GONE);
            card.addView(status);

            ScrollView sv = new ScrollView(a);
            list = new LinearLayout(a);
            list.setOrientation(LinearLayout.VERTICAL);
            sv.addView(list, new FrameLayout.LayoutParams(-1, -2));
            card.addView(sv, new LinearLayout.LayoutParams(-1, dp(a, 420)));

            seeAll = tv(a, t("q274_all"), 15f, fg(a), true);
            seeAll.setGravity(Gravity.CENTER);
            seeAll.setPadding(dp(a, 12), dp(a, 12), dp(a, 12), dp(a, 12));
            seeAll.setVisibility(View.GONE);
            seeAll.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { openAll(); }
            });
            card.addView(seeAll);

            debounce = new Runnable() { public void run() { fetch(); } };
            input.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int st, int c, int af) {}
                public void onTextChanged(CharSequence s, int st, int b, int c) {}
                public void afterTextChanged(Editable s) {
                    if (closing) return;
                    query = Nv274Pure.normQuery(s == null ? "" : s.toString());
                    revision++;
                    MAIN.removeCallbacks(debounce);
                    boolean allVis = Nv274Pure.seeAllVisible(query);
                    if (allVis && seeAll.getVisibility() != View.VISIBLE
                            && tier != Nv274Pure.ANIM_OFF) {

                        seeAll.setAlpha(0f);
                        seeAll.animate().alpha(1f)
                                .setDuration(Nv274Pure.rowMs(tier)).start();
                    }
                    seeAll.setVisibility(allVis ? View.VISIBLE : View.GONE);
                    if (!Nv274Pure.queryOk(query)) {
                        list.removeAllViews();
                        status.setVisibility(View.GONE);
                        return;
                    }
                    status.animate().cancel();
                    status.setAlpha(1f);
                    status.setTranslationY(0f);
                    status.setText(t("q274_searching"));
                    status.setVisibility(View.VISIBLE);
                    MAIN.postDelayed(debounce, Nv274Pure.DEBOUNCE_MS);
                }
            });
            input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
                public boolean onEditorAction(TextView v, int actionId, KeyEvent ev) {
                    if (actionId == EditorInfo.IME_ACTION_SEARCH) { openAll(); return true; }
                    return false;
                }
            });

            input.setOnKeyListener(new View.OnKeyListener() {
                public boolean onKey(View v, int code, KeyEvent ev) {
                    if (code == KeyEvent.KEYCODE_ESCAPE && ev.getAction() == KeyEvent.ACTION_DOWN) {
                        close();
                        return true;
                    }
                    return false;
                }
            });
        }

        void close() {
            try { if (dlg != null) dlg.dismiss(); } catch (Throwable ignored) {}
        }


        void enter() {
            if (tier == Nv274Pure.ANIM_OFF) {
                card.setAlpha(1f);
                scrim.setAlpha(0x66);
                return;
            }
            final long ms = Nv274Pure.enterMs(tier, glass);
            scrimTo(0x66, ms);

            card.post(new Runnable() {
                public void run() {
                    if (closing || closed) return;
                    float w = card.getWidth(), h = card.getHeight();
                    if (w <= 0 || h <= 0) { card.setAlpha(1f); return; }


                    float screenH = a.getResources().getDisplayMetrics().heightPixels;
                    float pivotX = Math.max(w * 0.55f, w - dp(a, 30));
                    float pivotY = screenH - dp(a, 184) - dp(a, 28);
                    pivotY = Math.max(h * 0.55f, Math.min(h + dp(a, 150), pivotY));
                    card.setPivotX(pivotX);
                    card.setPivotY(pivotY);
                    float sc = Nv274Pure.enterScale(tier, glass);
                    card.setScaleX(sc);
                    card.setScaleY(sc);
                    card.setTranslationX(dp(a, tier == Nv274Pure.ANIM_REDUCED ? 5 : 14));
                    card.setTranslationY(dp(a, tier == Nv274Pure.ANIM_REDUCED ? 10 : 26));
                    card.animate().alpha(1f).scaleX(1f).scaleY(1f)
                            .translationX(0f).translationY(0f)
                            .setDuration(ms)
                            .setInterpolator(new DecelerateInterpolator(1.7f))
                            .start();
                }
            });
        }


        void scrimTo(int targetAlpha, long ms) {
            if (scrimAnim != null) scrimAnim.cancel();
            if (ms <= 0) { scrim.setAlpha(targetAlpha); return; }
            scrimAnim = ValueAnimator.ofInt(scrim.getAlpha(), targetAlpha);
            scrimAnim.setDuration(ms);
            scrimAnim.setInterpolator(new DecelerateInterpolator(1.4f));
            scrimAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                public void onAnimationUpdate(ValueAnimator v) {
                    scrim.setAlpha(((Integer) v.getAnimatedValue()).intValue());
                }
            });
            scrimAnim.start();
        }


        void requestDismiss(Runnable after) {
            if (dismissed) { runAfter(after); return; }
            if (after != null) pendingAfter = after;
            if (closing) return;
            boolean gone = a.isFinishing()
                    || (Build.VERSION.SDK_INT >= 17 && a.isDestroyed());
            if (tier == Nv274Pure.ANIM_OFF || gone || dlg == null || !dlg.isShowing()) {
                dismissNow();
                return;
            }
            closing = true;
            closed = true;
            revision++;
            MAIN.removeCallbacks(debounce);
            try {
                InputMethodManager imm = (InputMethodManager)
                        a.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null && input.getWindowToken() != null)
                    imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
            } catch (Throwable ignored) {}
            final long ms = Nv274Pure.exitMs(tier);
            scrimTo(0, ms);
            card.animate().cancel();
            float sc = Nv274Pure.exitScale(tier);
            card.animate().alpha(0f).scaleX(sc).scaleY(sc)
                    .translationX(dp(a, tier == Nv274Pure.ANIM_REDUCED ? 4 : 10))
                    .translationY(dp(a, tier == Nv274Pure.ANIM_REDUCED ? 8 : 22))
                    .setDuration(ms)
                    .setInterpolator(new AccelerateInterpolator(1.25f))
                    .withEndAction(new Runnable() {
                        public void run() { dismissNow(); }
                    })
                    .start();
            MAIN.postDelayed(forceDismiss, ms + 120);
        }


        void dismissNow() {
            if (dismissed) return;
            dismissed = true;
            MAIN.removeCallbacks(forceDismiss);
            if (scrimAnim != null) scrimAnim.cancel();
            try {
                if (dlg instanceof QuickDialog) ((QuickDialog) dlg).dismissNow();
                else if (dlg != null) dlg.dismiss();
            } catch (Throwable ignored) {}
            Runnable after = pendingAfter;
            pendingAfter = null;
            runAfter(after);
        }

        void runAfter(Runnable r) {
            if (r == null) return;
            try { r.run(); } catch (Throwable e) { Log.w(TAG, "quick after", e); }
        }

        void fetch() {
            if (closed || !Nv274Pure.queryOk(query)) return;
            final int rev = revision;
            final String q = query;
            try {
                NvUtil.NET.execute(new Runnable() {
                    public void run() {
                        List<NvYtm.Item> raw = null;
                        boolean failed = false;
                        try { raw = NvYtm.searchSongs(q); }
                        catch (Throwable e) { failed = true; Log.w(TAG, "quick search", e); }
                        final List<NvYtm.Item> items = dedup(raw);
                        final boolean f = failed;
                        MAIN.post(new Runnable() {
                            public void run() {
                                if (closed || !Nv274Pure.accept(rev, revision)) return;
                                render(items, f);
                            }
                        });
                    }
                });
            } catch (Throwable e) {
                render(null, true);
            }
        }

        List<NvYtm.Item> dedup(List<NvYtm.Item> raw) {
            List<NvYtm.Item> out = new ArrayList<NvYtm.Item>();
            if (raw == null) return out;
            List<String> ids = new ArrayList<String>();
            Map<String, NvYtm.Item> byId = new HashMap<String, NvYtm.Item>();
            for (NvYtm.Item it : raw) {
                if (it == null) continue;
                ids.add(it.id);
                if (it.id != null && !byId.containsKey(it.id)) byId.put(it.id, it);
            }
            for (String id : Nv274Pure.dedupIds(ids)) {
                NvYtm.Item it = byId.get(id);
                if (it != null) out.add(it);
            }
            return out;
        }

        void render(List<NvYtm.Item> items, boolean failed) {
            list.removeAllViews();
            if (failed) {
                showStatus(t("q274_error"));
                return;
            }
            if (items == null || items.isEmpty()) {
                showStatus(t("q274_none"));
                return;
            }
            status.setVisibility(View.GONE);
            for (int i = 0; i < items.size(); i++) {
                View r = row(items.get(i));
                list.addView(r);


                if (tier != Nv274Pure.ANIM_OFF) {
                    r.setAlpha(0f);
                    r.setTranslationY(dp(a, tier == Nv274Pure.ANIM_REDUCED ? 6 : 14));
                    r.animate().alpha(1f).translationY(0f)
                            .setStartDelay(Nv274Pure.rowDelayMs(tier, i))
                            .setDuration(Nv274Pure.rowMs(tier))
                            .setInterpolator(new DecelerateInterpolator(1.6f))
                            .start();
                }
            }
        }


        void showStatus(String s) {
            status.setText(s);
            status.setVisibility(View.VISIBLE);
            if (tier != Nv274Pure.ANIM_OFF) {
                status.animate().cancel();
                status.setAlpha(0f);
                status.setTranslationY(dp(a, 6));
                status.animate().alpha(1f).translationY(0f)
                        .setDuration(Nv274Pure.rowMs(tier))
                        .setInterpolator(new DecelerateInterpolator(1.6f))
                        .start();
            } else {
                status.setAlpha(1f);
                status.setTranslationY(0f);
            }
        }

        View row(final NvYtm.Item it) {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(dp(a, 4), dp(a, 7), dp(a, 4), dp(a, 7));
            ImageView iv = new ImageView(a);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            GradientDrawable ig = new Nv225Gd();
            ig.setCornerRadius(dp(a, 8));
            ig.setColor(dark(a) ? 0x26FFFFFF : 0x14000000);
            iv.setBackground(ig);
            iv.setClipToOutline(true);
            String th = it.thumb != null && it.thumb.length() > 0
                    ? it.thumb : "https://i.ytimg.com/vi/" + it.id + "/hqdefault.jpg";
            try { NvUtil.image(iv, th, dp(a, 96)); } catch (Throwable ignored) {}
            r.addView(iv, new LinearLayout.LayoutParams(dp(a, 48), dp(a, 48)));
            LinearLayout tx = new LinearLayout(a);
            tx.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f);
            tlp.leftMargin = dp(a, 12);
            TextView ti = tv(a, it.title == null ? it.id : it.title, 15f, fg(a), true);
            ti.setSingleLine(true);
            ti.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tx.addView(ti);
            String sub = it.artistName != null ? it.artistName : (it.subtitle == null ? "" : it.subtitle);
            if (it.duration > 0) sub = sub.length() > 0
                    ? sub + " • " + Nv274Pure.fmt(it.duration * 1000L)
                    : Nv274Pure.fmt(it.duration * 1000L);
            TextView ar = tv(a, sub, 13f, fg2(a), false);
            ar.setSingleLine(true);
            ar.setEllipsize(android.text.TextUtils.TruncateAt.END);
            tx.addView(ar);
            r.addView(tx, tlp);
            r.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (closing) return;
                    if (play(it)) close();
                }
            });
            return r;
        }


        boolean play(NvYtm.Item it) {
            try {
                PlayerConnection pc = Nv120.pc();
                if (pc == null) return false;
                MediaMetadata md = Nv120.md(it);
                com.metrolist.innertube.models.WatchEndpoint we =
                        new com.metrolist.innertube.models.WatchEndpoint(0, it.id, null, null);
                pc.playQueueSafely(new com.metrolist.music.playback.queues.YouTubeQueue(we, md));
                return true;
            } catch (Throwable e) {
                Log.w(TAG, "quick play", e);
                return false;
            }
        }


        void openAll() {
            if (closing || !Nv274Pure.queryOk(query)) return;
            final String q = query;
            requestDismiss(new Runnable() {
                public void run() {
                    try {
                        Nv163Search.arm(Nv163SearchPure.SRC_YOUTUBE, false);
                        String rt = SearchRoutes.resultRoute(q);
                        androidx.navigation.NavHostController n = Nv146Rc.nav();
                        if (n != null) androidx.navigation.NavHostController.navigate$default(n, rt, null, 6);
                        else Nv110Lib.go(rt);
                    } catch (Throwable e) {
                        Log.w(TAG, "quick all", e);
                        try { Nv163Search.openSearch(); } catch (Throwable ignored) {}
                    }
                }
            });
        }
    }


    public static Modifier miniMod(Modifier mod) {
        if (mod == null) return null;
        try {
            Constructor<?> ctor = Class.forName(
                    "androidx.compose.ui.layout.OnGloballyPositionedElement")
                    .getDeclaredConstructor(Function1.class);
            ctor.setAccessible(true);
            Object el = ctor.newInstance(new Function1() {
                public Object invoke(Object o) {
                    try { onMiniBounds((LayoutCoordinates) o); } catch (Throwable ignored) {}
                    return Unit.INSTANCE;
                }
            });
            return mod.then((Modifier) el);
        } catch (Throwable e) {
            Log.w(TAG, "miniMod", e);
            return mod;
        }
    }

    private static WeakReference<ScrubStrip> stripRef = new WeakReference<ScrubStrip>(null);
    private static volatile long boundsAt;


    private static int pendX, pendY, pendW;
    private static boolean boundsPending;
    private static long boundsPostAt;
    private static final Runnable BOUNDS_RUN = new Runnable() {
        public void run() {
            int x, y, w;
            synchronized (Nv274.class) {
                x = pendX; y = pendY; w = pendW; boundsPending = false;
            }
            placeStrip(x, y, w);
        }
    };

    static void onMiniBounds(LayoutCoordinates lc) {
        if (lc == null || !lc.isAttached$1()) return;
        long pos = lc.localToWindow_MK_Hz9U(0L);
        float x = Float.intBitsToFloat((int) (pos >> 32));
        float y = Float.intBitsToFloat((int) pos);
        long size = lc.getSize_YbymL2g();
        int w = (int) (size >> 32);
        if (w <= 0) return;
        boundsAt = System.currentTimeMillis();
        long now = android.os.SystemClock.uptimeMillis();
        long delay;
        synchronized (Nv274.class) {
            pendX = Math.round(x); pendY = Math.round(y); pendW = w;
            if (boundsPending) return;
            boundsPending = true;


            delay = Nv279BackPure.boundsPostDue(boundsPostAt, now, false)
                    ? 0L : Math.max(1L, boundsPostAt + Nv279BackPure.BOUNDS_POST_MS - now);
            boundsPostAt = now + delay;
        }
        if (delay == 0L) MAIN.post(BOUNDS_RUN);
        else MAIN.postDelayed(BOUNDS_RUN, delay);
    }

    static void placeStrip(int x, int y, int w) {
        try {
            Activity a = NvCtx.activity();
            if (a == null || a.isFinishing() || a.getWindow() == null) return;
            ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
            ScrubStrip s = stripRef.get();
            if (s == null || s.getParent() != decor) {
                if (s != null && s.getParent() instanceof ViewGroup)
                    ((ViewGroup) s.getParent()).removeView(s);
                s = new ScrubStrip(a);
                stripRef = new WeakReference<ScrubStrip>(s);
                decor.addView(s, new FrameLayout.LayoutParams(w, dp(a, 28)));
            }


            if (!s.dragging && Nv163Search.fabSheetBlocks()) {
                if (s.getVisibility() != View.GONE) s.setVisibility(View.GONE);
                return;
            }
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) s.getLayoutParams();
            int h = dp(a, 28);

            int top = Math.max(0, y - h / 2 + dp(a, 1));
            if (lp.width != w || lp.height != h || lp.leftMargin != x || lp.topMargin != top) {
                lp.width = w; lp.height = h; lp.leftMargin = x; lp.topMargin = top;
                lp.gravity = Gravity.TOP | Gravity.LEFT;
                s.setLayoutParams(lp);
            }
            s.refreshVisibility();
        } catch (Throwable e) {
            Log.w(TAG, "placeStrip", e);
        }
    }


    static final class ScrubStrip extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean dragging, cancelled;
        float frac;
        long targetMs = -1, durMs;
        float downY;
        Bitmap art;
        String artId;
        final Runnable tick = new Runnable() {
            public void run() {
                refreshVisibility();
                MAIN.postDelayed(this, 600);
            }
        };

        ScrubStrip(Context c) {
            super(c);
            setClickable(true);
        }

        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            MAIN.removeCallbacks(tick);
            MAIN.postDelayed(tick, 600);
        }

        protected void onDetachedFromWindow() {
            MAIN.removeCallbacks(tick);
            super.onDetachedFromWindow();
        }


        void refreshVisibility() {
            boolean show = false;
            try {


                show = boundsAt > 0
                        && !Nv163Search.fabSheetBlocks()
                        && player() != null
                        && duration() > 0
                        && getContext() instanceof Activity
                        && ((Activity) getContext()).hasWindowFocus();
            } catch (Throwable ignored) {}


            if (!dragging) {
                int want = show ? View.VISIBLE : View.GONE;
                if (getVisibility() != want) setVisibility(want);
            }
        }

        androidx.media3.exoplayer.ExoPlayerImpl player() {
            try { return Nv119Menu.player(); } catch (Throwable e) { return null; }
        }

        long duration() {
            try {
                androidx.media3.exoplayer.ExoPlayerImpl pl = player();
                return pl == null ? -1 : pl.getDuration();
            } catch (Throwable e) { return -1; }
        }

        long position() {
            try {
                androidx.media3.exoplayer.ExoPlayerImpl pl = player();
                return pl == null ? 0 : Math.max(0, pl.getCurrentPosition());
            } catch (Throwable e) { return 0; }
        }

        public boolean onTouchEvent(MotionEvent ev) {
            Context c = getContext();
            float density = c.getResources().getDisplayMetrics().density;
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    durMs = duration();
                    if (durMs <= 0) return false;
                    dragging = true;
                    cancelled = false;
                    downY = ev.getY();
                    frac = Nv274Pure.fraction(ev.getX(), getWidth());
                    targetMs = Nv274Pure.seekMs(frac, durMs);
                    loadArt();
                    getParent().requestDisallowInterceptTouchEvent(true);
                    invalidate();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (!dragging) return false;
                    frac = Nv274Pure.fraction(ev.getX(), getWidth());
                    targetMs = Nv274Pure.seekMs(frac, durMs);
                    cancelled = Nv274Pure.cancelled((ev.getY() - downY) / density);
                    invalidate();
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!dragging) return false;
                    dragging = false;
                    if (Nv274Pure.shouldSeek(cancelled, targetMs)) {
                        try {
                            androidx.media3.exoplayer.ExoPlayerImpl pl = player();
                            if (pl != null) pl.seekTo(targetMs);
                        } catch (Throwable e) { Log.w(TAG, "mini seek", e); }
                    }
                    cancelled = false;
                    invalidate();
                    refreshVisibility();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    cancelled = false;
                    invalidate();
                    refreshVisibility();
                    return true;
                default:
                    return super.onTouchEvent(ev);
            }
        }


        void loadArt() {
            try {
                PlayerConnection pc = Nv120.pc();
                if (pc == null || pc.mediaMetadata == null) return;
                Object v = pc.mediaMetadata.getValue();
                if (!(v instanceof MediaMetadata)) return;
                MediaMetadata md = (MediaMetadata) v;
                if (md.id == null || md.id.equals(artId)) return;
                artId = md.id;
                art = null;
                final String url = md.thumbnailUrl;
                if (url == null || url.length() == 0) return;
                final ImageView probe = new ImageView(getContext());
                NvUtil.image(probe, url, dp(getContext(), 160));

                MAIN.postDelayed(new Runnable() {
                    public void run() {
                        try {
                            if (probe.getDrawable() instanceof android.graphics.drawable.BitmapDrawable)
                                art = ((android.graphics.drawable.BitmapDrawable) probe.getDrawable()).getBitmap();
                            if (dragging) invalidate();
                        } catch (Throwable ignored) {}
                    }
                }, 350);
            } catch (Throwable ignored) {}
        }

        protected void onDraw(Canvas cv) {
            if (!dragging) return;
            Context c = getContext();
            float w = getWidth(), h = getHeight();
            float cy = h / 2f;


            if (amt() != 2 && art != null && !art.isRecycled()) {
                p.setAlpha(cancelled ? 90 : 170);
                RectF dst = new RectF(0, cy - dp(c, 26), w, cy + dp(c, 26));
                cv.save();
                cv.clipRect(0, 0, w, h);
                cv.drawBitmap(art, null, dst, p);
                cv.restore();
                p.setAlpha(255);
                p.setColor(0x99000000);
                cv.drawRect(0, 0, w, h, p);
            } else {
                p.setColor(dark(c) ? 0xE614161E : 0xE6F4F5F8);
                cv.drawRect(0, 0, w, h, p);
            }

            float trackH = dp(c, 6);
            p.setColor(0x55FFFFFF);
            cv.drawRoundRect(new RectF(dp(c, 12), cy - trackH / 2, w - dp(c, 12), cy + trackH / 2),
                    trackH / 2, trackH / 2, p);
            float fx = dp(c, 12) + frac * (w - dp(c, 24));
            p.setColor(cancelled ? 0xFF9AA3B2 : 0xFFFFFFFF);
            cv.drawRoundRect(new RectF(dp(c, 12), cy - trackH / 2, Math.max(dp(c, 12), fx), cy + trackH / 2),
                    trackH / 2, trackH / 2, p);
            cv.drawCircle(fx, cy, dp(c, 9), p);

            p.setColor(0xFFFFFFFF);
            p.setTextSize(dp(c, 12));
            p.setTypeface(Typeface.DEFAULT_BOLD);
            p.setShadowLayer(dp(c, 3), 0, dp(c, 1), 0xAA000000);
            String label = cancelled ? t("q274_scrub_cancel")
                    : Nv274Pure.fmt(targetMs) + " / " + Nv274Pure.fmt(durMs);
            float tw = p.measureText(label);
            float tx = Math.max(dp(c, 12), Math.min(w - dp(c, 12) - tw, fx - tw / 2f));
            cv.drawText(label, tx, cy - dp(c, 14) + dp(c, 4), p);
            p.clearShadowLayer();
        }
    }


    public static final ComposableLambdaImpl QUEUE_HEAD = new ComposableLambdaImpl(true, 0x4e763274,
            new Function3() {
                public Object invoke(Object scope, Object composer, Object flags) {
                    AndroidView_androidKt.AndroidView(HEAD_FACTORY,
                            SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f),
                            new Function1() {
                                public Object invoke(Object o) {
                                    try { ((QueueHead) o).bind(); } catch (Throwable ignored) {}
                                    return Unit.INSTANCE;
                                }
                            },
                            (Composer) composer, 0, 0);
                    return Unit.INSTANCE;
                }
            });

    static final Function1 HEAD_FACTORY = new Function1() {
        public Object invoke(Object o) { return new QueueHead((Context) o); }
    };


    static String playingFrom() {
        String queueTitle = null, album = null;
        try {
            PlayerConnection pc = Nv120.pc();
            if (pc != null) {
                if (pc.service != null) queueTitle = pc.service.queueTitle;
                if (pc.mediaMetadata != null) {
                    Object v = pc.mediaMetadata.getValue();
                    if (v instanceof MediaMetadata) {
                        MediaMetadata md = (MediaMetadata) v;
                        if (md.album != null) album = md.album.title;
                    }
                }
            }
        } catch (Throwable ignored) {}
        return Nv274Pure.playingFrom(queueTitle, album);
    }


    static boolean autoplayOn(Context c) {
        Boolean stored = null;
        try { stored = NvPrefs.bool(c, "autoplay"); } catch (Throwable ignored) {}
        return Nv274Pure.autoplay(stored);
    }

    static void setAutoplay(final boolean on) {
        try {


            NvDs.putAsync("autoplay", Boolean.valueOf(on), new Runnable() {
                public void run() { try { NvPrefs.invalidate(); } catch (Throwable ignored) {} }
            });
        } catch (Throwable e) {
            Log.w(TAG, "autoplay", e);
        }
    }

    static final class QueueHead extends LinearLayout {
        final TextView from;
        final Switch sw;
        boolean binding;

        QueueHead(final Context c) {
            super(c);
            setOrientation(VERTICAL);
            setPadding(dp(c, 20), dp(c, 6), dp(c, 20), dp(c, 10));

            from = tv(c, "", 13f, 0xFFC3CEDA, false);
            from.setSingleLine(true);
            from.setEllipsize(android.text.TextUtils.TruncateAt.END);
            addView(from);
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout tx = new LinearLayout(c);
            tx.setOrientation(VERTICAL);
            tx.addView(tv(c, t("q274_autoplay"), 15f, 0xFFF1F4F8, true));
            tx.addView(tv(c, t("q274_autoplay_d"), 12.5f, 0xFFC3CEDA, false));
            row.addView(tx, new LayoutParams(0, -2, 1f));
            sw = new Switch(c);
            sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                    if (!binding) setAutoplay(checked);
                }
            });
            row.addView(sw);
            LayoutParams rlp = new LayoutParams(-1, -2);
            rlp.topMargin = dp(c, 8);
            addView(row, rlp);
            bind();
        }

        void bind() {
            String src = playingFrom();
            if (src == null) {
                from.setVisibility(GONE);
            } else {
                from.setText(String.format(t("q274_from"), src));
                from.setVisibility(VISIBLE);
            }
            binding = true;
            try { sw.setChecked(autoplayOn(getContext())); } finally { binding = false; }
        }
    }
}
