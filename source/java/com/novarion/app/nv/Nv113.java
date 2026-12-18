package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.compose.foundation.layout.SizeKt;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.GapComposer;
import androidx.compose.ui.viewinterop.AndroidView_androidKt;
import androidx.navigation.NavHostController;
import com.metrolist.music.ui.screens.Screens;
import com.metrolist.music.utils.StreakTier;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;
import kotlin.jvm.functions.Function4;
import org.json.JSONObject;

/**
 * NovarioN 1.13 (vc16) hooks and shared bits.
 *  (1) lyrics translation targets: English (US) + English (UK)      -> patch113 (aiTargetCodes) + Nv112.gtl
 *  (3) tab switching from code goes through the real bottom-nav click (no stuck search screen)
 *  (6) supporter code NV-XXXXXX, worker status check, golden winged frame (pakai/copot), secret gallery item
 *  (7) Dengar Bersama: "Undang teman" pill, incoming invites (Terima/Tolak), invited friends auto-approved
 *  (8)(9) Pengaturan > Account: slim 4x1 rows + "Akun NovarioN"
 *  (10)(11) bottom-nav tab "Obrolan" (tab 2), unread dot, conversation list, animated empty state
 */
public final class Nv113 {
    private Nv113() {}

    static final String TAG = NvCtx.TAG;
    static final String WORKER = "https://novarion-supporters.natanaelsimarmata77.workers.dev";
    /** 1.23 r2 (task 11): supporters worker on the working subdomain (old first, novarion fallback). Background thread. */
    static String worker() { try { return Nv153GateHost.resolve(Nv153HostPure.SUPP); } catch (Throwable t) { return WORKER; } }
    static final String SAWERIA = "https://saweria.co/NovarioN";
    static final String KOFI = "https://ko-fi.com/novarion31";

    static {
        Nv105T.p("ch113_title", "Chats", "Obrolan", "Discussions", "Csevegések", "チャット", "傾偈");
        Nv105T.p("ch113_empty", "No chats yet", "Belum ada obrolan", "Aucune discussion", "Még nincs csevegés", "まだチャットはありません", "暫時未有傾偈");
        Nv105T.p("ch113_empty_d", "Follow your friends, then send a message or your favourite song", "Ikuti temanmu, lalu kirim pesan atau lagu favoritmu", "Suivez vos amis, puis envoyez un message ou votre titre préféré", "Kövesd a barátaidat, aztán küldj üzenetet vagy kedvenc dalodat", "友達をフォローして、メッセージやお気に入りの曲を送ろう", "追蹤朋友,然後傳送訊息或你最愛的歌曲");
        Nv105T.p("ch113_find", "Find friends", "Cari teman", "Trouver des amis", "Barátok keresése", "友達を探す", "搵朋友");
        Nv105T.p("ch113_mutual", "Mutual followers", "Saling mengikuti", "Abonnés mutuels", "Kölcsönös követők", "相互フォロー", "互相追蹤");
        Nv105T.p("ch113_type", "Message…", "Tulis pesan…", "Message…", "Üzenet…", "メッセージ…", "訊息…");
        Nv105T.p("ch113_send_song", "Send the song playing now", "Kirim lagu yang sedang diputar", "Envoyer le titre en cours", "A most szóló dal küldése", "再生中の曲を送る", "傳送正在播放的歌曲");
        Nv105T.p("ch113_nosong", "Nothing is playing", "Tidak ada lagu yang diputar", "Rien en lecture", "Nem szól semmi", "再生中の曲はありません", "沒有播放中的歌曲");
        Nv105T.p("ch113_fail", "Not sent. Check your connection.", "Tidak terkirim. Periksa koneksi.", "Non envoyé. Vérifiez la connexion.", "Nem sikerült elküldeni. Ellenőrizd a kapcsolatot.", "送信できませんでした。接続を確認してください。", "傳送失敗,請檢查網絡。");
        Nv105T.p("ch113_denied", "You can only message mutual followers who accept messages", "Kamu hanya bisa mengirim pesan ke teman yang saling mengikuti dan menerima pesan", "Vous ne pouvez écrire qu'aux abonnés mutuels qui acceptent les messages", "Csak olyan kölcsönös követőknek írhatsz, akik fogadnak üzenetet", "メッセージを受け付けている相互フォローの相手にのみ送れます", "只可以傳訊息俾互相追蹤而且接受訊息嘅朋友");
        Nv105T.p("ch113_del", "Delete message", "Hapus pesan", "Supprimer le message", "Üzenet törlése", "メッセージを削除", "刪除訊息");
        Nv105T.p("ch113_new", "New message from %s", "Pesan baru dari %s", "Nouveau message de %s", "Új üzenet tőle: %s", "%s から新しいメッセージ", "%s 傳來新訊息");
        Nv105T.p("ch113_play", "Tap to play", "Ketuk untuk memutar", "Touchez pour lire", "Koppints a lejátszáshoz", "タップして再生", "輕按播放");
        Nv105T.p("ch113_online", "Online", "Online", "En ligne", "Online", "オンライン", "在線");
        Nv105T.p("ch113_playing", "Playing: %s", "Sedang memutar: %s", "En écoute : %s", "Most szól: %s", "再生中: %s", "正在播放:%s");
        Nv105T.p("ch113_share", "Send to a friend", "Kirim ke teman", "Envoyer à un ami", "Küldés barátnak", "友達に送る", "傳送俾朋友");
        Nv105T.p("ch113_sent", "Sent", "Terkirim", "Envoyé", "Elküldve", "送信しました", "已傳送");
        Nv105T.p("ch113_nofriends", "No mutual followers yet", "Belum ada yang saling mengikuti", "Pas encore d'abonnés mutuels", "Még nincs kölcsönös követő", "相互フォローの相手がいません", "暫時未有互相追蹤嘅朋友");
        Nv105T.p("lt113_invite", "Invite friends", "Undang teman", "Inviter des amis", "Barátok meghívása", "友達を招待", "邀請朋友");
        Nv105T.p("lt113_noroom", "Create or join a room first", "Buat atau gabung ruang dulu", "Créez ou rejoignez d'abord un salon", "Előbb hozz létre vagy lépj be egy szobába", "先にルームを作成または参加してください", "請先建立或加入房間");
        Nv105T.p("lt113_invited", "Invitation sent", "Undangan terkirim", "Invitation envoyée", "Meghívó elküldve", "招待を送信しました", "已傳送邀請");
        Nv105T.p("lt113_got", "%s invites you to Listen Together", "%s mengundangmu ke Dengar Bersama", "%s vous invite à Écouter ensemble", "%s meghívott a Közös hallgatásra", "%s から一緒に聴こうの招待が届きました", "%s 邀請你一齊聽");
        Nv105T.p("lt113_accept", "Accept", "Terima", "Accepter", "Elfogad", "参加する", "接受");
        Nv105T.p("lt113_decline", "Decline", "Tolak", "Refuser", "Elutasít", "辞退", "拒絕");
        Nv105T.p("ac113_ytm_in", "Sign in", "Masuk", "Se connecter", "Bejelentkezés", "ログイン", "登入");
        Nv105T.p("ac113_sp_in", "Connect", "Hubungkan", "Connecter", "Csatlakozás", "接続", "連結");
        Nv105T.p("ac113_manage", "Manage", "Kelola", "Gérer", "Kezelés", "管理", "管理");
        Nv105T.p("ac113_nv", "NovarioN account", "Akun NovarioN", "Compte NovarioN", "NovarioN-fiók", "NovarioN アカウント", "NovarioN 帳戶");
        Nv105T.p("ac113_nv_d", "Privacy, blocking, messages", "Privasi, blokir, pesan", "Confidentialité, blocage, messages", "Adatvédelem, tiltás, üzenetek", "プライバシー・ブロック・メッセージ", "私隱、封鎖、訊息");
        Nv105T.p("ac113_open", "Open", "Buka", "Ouvrir", "Megnyitás", "開く", "開啟");
        Nv105T.p("ac189_conn", "Connected", "Terhubung", "Connecté", "Csatlakoztatva", "接続済み", "已連結");   // r33 C5
        Nv105T.p("ac177_off", "Not connected yet", "Belum terhubung", "Non connecté", "Nincs csatlakoztatva", "未接続", "未連結");   // r22 task 11
        Nv105T.p("sp113_code", "Include this code in your donation message: %s", "Sertakan kode ini di pesan donasimu: %s", "Indiquez ce code dans votre message de don : %s", "Írd bele ezt a kódot az adományüzenetbe: %s", "寄付メッセージにこのコードを入れてください: %s", "請喺捐款留言加入呢個代碼:%s");
        Nv105T.p("sp113_copy", "Copy", "Salin", "Copier", "Másolás", "コピー", "複製");
        Nv105T.p("sp113_copied", "Code copied", "Kode disalin", "Code copié", "Kód kimásolva", "コードをコピーしました", "已複製代碼");
        Nv105T.p("sp113_qris", "QRIS", "QRIS", "QRIS", "QRIS", "QRIS", "QRIS");
        Nv105T.p("sec113_name", "Ultimate Supporter", "Ultimate Supporter", "Ultimate Supporter", "Ultimate Supporter", "Ultimate Supporter", "Ultimate Supporter");   // 1.22 vc33: never translated
        Nv105T.p("sec113_open", "Unlocked", "Terbuka", "Débloqué", "Feloldva", "解放済み", "已解鎖");
        Nv105T.p("sec113_wear", "Wear frame", "Pakai bingkai", "Porter le cadre", "Keret felvétele", "フレームを付ける", "使用相框");
        Nv105T.p("sec113_off", "Remove frame", "Copot bingkai", "Retirer le cadre", "Keret levétele", "フレームを外す", "卸下相框");
    }

    static String t(String k) { return Nv105T.t(k); }
    static String f(String k, Object... a) { return Nv105T.f(k, a); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    // ================================================================== (10) bottom nav
    static final String ROUTE = "obrolan";
    static int rid(String type, String name) {
        try { Context c = NvCtx.ctx(); return c.getResources().getIdentifier(name, type, c.getPackageName()); } catch (Throwable t) { return 0; }
    }

    /** End of Screens.<clinit>: Obrolan becomes tab 2. */
    public static List tabs(List l) {
        try {
            if (Nv113Tab.TITLE == 0 || Nv113Tab.OUT == 0 || Nv113Tab.FILL == 0) return l;
            ArrayList<Object> a = new ArrayList<Object>(l);
            a.add(Math.min(1, a.size()), new Nv113Tab());
            return java.util.Collections.unmodifiableList(a);
        } catch (Throwable t) { Log.w(TAG, "113 tabs", t); return l; }
    }

    /** Top-level route list in MainActivity (no back arrow, nav bar shown). */
    public static List routes(List l) {
        try { ArrayList<Object> a = new ArrayList<Object>(l); a.add(ROUTE); return a; } catch (Throwable t) { return l; }
    }

    static volatile boolean unread;

    /** Start of IosIconsKt.painterResource: Obrolan icon with a red dot while there are unread messages. */
    public static int icon(int id) {
        if (unread && (id == Nv113Tab.OUT || id == Nv113Tab.FILL)) return id == Nv113Tab.FILL ? Nv113Tab.FILL_DOT : Nv113Tab.OUT_DOT;
        return id;
    }

    /** nvIsNavIcon: the dotted variants count as nav icons too. */
    public static int navIconBase(int id) {
        if (id == Nv113Tab.OUT_DOT) return Nv113Tab.OUT;
        if (id == Nv113Tab.FILL_DOT) return Nv113Tab.FILL;
        return id;
    }

    // ================================================================== (3) tab switching through the real nav click
    static volatile Function2 NAV_CLICK;

    public static void navClick(Function2 f) { if (f != null) NAV_CLICK = f; }

    static boolean goTab(String route) {
        try {
            Function2 f = NAV_CLICK;
            if (f == null) return false;
            for (Object o : Screens.MainScreens) {
                if (o instanceof Screens && route.equals(((Screens) o).route)) { f.invoke(o, Boolean.FALSE); return true; }
            }
        } catch (Throwable t) { Log.w(TAG, "113 goTab", t); }
        return false;
    }

    // ================================================================== Obrolan page (NavHost content)
    static final Function1 PG_FACTORY = new Function1() { public Object invoke(Object o) { return new Nv113Page.PageView((Context) o); } };
    static final Function1 PG_UPDATE = new Function1() { public Object invoke(Object o) { try { ((Nv113Page.PageView) o).reload(); } catch (Throwable ignored) {} return Unit.INSTANCE; } };

    static void obrolan(NavHostController nav, Composer composer) {
        if (nav != null) Nv110Lib.NAV = new WeakReference<NavHostController>(nav);
        GapComposer g = (GapComposer) composer;
        g.startReplaceGroup(0x4e563133);
        try {
            AndroidView_androidKt.AndroidView(PG_FACTORY, SizeKt.fillMaxSize(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), PG_UPDATE, composer, 0, 0);
        } catch (Throwable t) { Log.w(TAG, "113 page", t); }
        g.end(false);
    }

    // ================================================================== (7) Dengar Bersama wrapper
    /** Wraps the listen_together content lambda: original screen + an invisible marker that shows the invite pill. */
    public static Object ltWrap(final Object orig) {
        if (!(orig instanceof Function4)) return orig;
        return new Function4() {
            public Object invoke(Object a, Object b, Object c, Object d) {
                Object r = ((Function4) orig).invoke(a, b, c, d);
                try {
                    GapComposer g = (GapComposer) c;
                    g.startReplaceGroup(0x4e563134);
                    AndroidView_androidKt.AndroidView(LT_FACTORY, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 0.01f), LT_UPDATE, (Composer) c, 0, 0);
                    g.end(false);
                } catch (Throwable t) { Log.w(TAG, "113 lt marker", t); }
                return r;
            }
        };
    }

    static final Function1 LT_FACTORY = new Function1() { public Object invoke(Object o) { return ltMarker((Context) o); } };
    static final Function1 LT_UPDATE = new Function1() { public Object invoke(Object o) { return Unit.INSTANCE; } };

    static View ltMarker(final Context c) {
        View m = new View(c);
        m.setMinimumHeight(1);
        m.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            TextView pill;
            View cover;   // 1.00 vc37 guest
            final ViewTreeObserver.OnPreDrawListener pd = new ViewTreeObserver.OnPreDrawListener() {
                public boolean onPreDraw() {
                    if (pill != null) { int v = Nv112.sheetOpen() ? View.GONE : View.VISIBLE; if (pill.getVisibility() != v) pill.setVisibility(v); }
                    return true;
                }
            };
            public void onViewAttachedToWindow(View v) {
                try {
                    Activity a = Nv112.act(v.getContext());
                    if (a == null) return;
                    cover = Nv137Guest.ltCover(a);   // 1.00 vc37 guest: Dengar Bersama locked
                    if (cover != null) return;
                    ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
                    pill = new TextView(a);
                    pill.setText("+  " + t("lt113_invite"));
                    pill.setTextSize(15f);
                    pill.setTypeface(Typeface.DEFAULT_BOLD);
                    int acc = Nv110Lib.acc() | 0xFF000000;
                    pill.setTextColor(Nv111.on(acc));
                    pill.setGravity(Gravity.CENTER);
                    pill.setPadding(dp(a, 18), dp(a, 12), dp(a, 18), dp(a, 12));
                    GradientDrawable g = new Nv225Gd(); g.setColor(acc); g.setCornerRadius(dp(a, 26));
                    pill.setBackground(g);
                    pill.setElevation(dp(a, 6));
                    pill.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { inviteDialog(x.getContext()); } });
                    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
                    lp.rightMargin = dp(a, 18); lp.bottomMargin = dp(a, 190);
                    decor.addView(pill, lp);
                    v.getViewTreeObserver().addOnPreDrawListener(pd);
                } catch (Throwable t) { Log.w(TAG, "113 lt pill", t); }
            }
            public void onViewDetachedFromWindow(View v) {
                try {
                    v.getViewTreeObserver().removeOnPreDrawListener(pd);
                    if (pill != null && pill.getParent() != null) ((ViewGroup) pill.getParent()).removeView(pill);
                    if (cover != null && cover.getParent() != null) ((ViewGroup) cover.getParent()).removeView(cover);   // 1.00 vc37 guest
                } catch (Throwable ignored) {}
                pill = null; cover = null;
            }
        });
        return m;
    }

    static Object ltManager() {
        try {
            Activity a = NvCtx.activity();
            if (a instanceof com.metrolist.music.MainActivity) return ((com.metrolist.music.MainActivity) a).listenTogetherManager;
        } catch (Throwable ignored) {}
        return null;
    }

    static String roomCode() {
        try {
            com.metrolist.music.listentogether.ListenTogetherClient c = com.metrolist.music.listentogether.ListenTogetherClient.instance;
            Object m = ltManager();
            if (m != null) c = ((com.metrolist.music.listentogether.ListenTogetherManager) m).client;
            if (c == null) return null;
            Object st = c.roomState.getValue();
            if (st != null) {
                try {
                    Object rc = st.getClass().getMethod("getRoomCode").invoke(st);
                    if (rc instanceof String && ((String) rc).length() > 0) return (String) rc;
                } catch (Throwable ignored) {}
            }
            String s = c.storedRoomCode;
            return s != null && s.length() > 0 && c.isInRoom() ? s : null;
        } catch (Throwable t) { Log.w(TAG, "113 room", t); return null; }
    }

    /** name (lowercase) -> time invited; the host auto-approves these join requests for 30 minutes. */
    static final Map<String, Long> INVITED = new HashMap<String, Long>();

    /** ListenTogetherClient join request: auto-approve invited friends. */
    public static boolean autoOk(boolean orig, Object payload) {
        if (orig) return true;
        try {
            Object uo = payload == null ? null : payload.getClass().getMethod("getUsername").invoke(payload);
            String u = uo instanceof String ? (String) uo : null;
            if (u == null) return false;
            Long at;
            synchronized (INVITED) { at = INVITED.get(u.trim().toLowerCase(Locale.ROOT)); }
            return at != null && System.currentTimeMillis() - at < 30 * 60000L;
        } catch (Throwable t) { return false; }
    }

    static void inviteDialog(final Context c) { inviteDialog(c, null); }

    /** 1.14 (4): roomHint = the code shown on the room card (roomState can lag right after creating). */
    static void inviteDialog(final Context c, String roomHint) {
        if (Nv137Guest.block(c, Nv137Guest.lt())) return;   // 1.00 vc37 guest
        String r0 = roomCode();
        if (r0 == null && roomHint != null && roomHint.length() > 0) r0 = roomHint;
        final String room = r0;
        Toast.makeText(c, t("ak114_loading"), Toast.LENGTH_SHORT).show();
        if (room == null) { Toast.makeText(c, t("lt113_noroom"), Toast.LENGTH_SHORT).show(); return; }
        Nv114.SOC.execute(new Runnable() { public void run() {
            List<Nv113Social.Edge> m = null;
            try { m = Nv113Social.graph().mutual(); } catch (Throwable t) { Log.w(TAG, "113 invite list", t); }
            final List<Nv113Social.Edge> fm = m;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                if (fm == null) { Toast.makeText(c, t("ak112_na") + code(), Toast.LENGTH_SHORT).show(); return; }
                if (fm.isEmpty()) { Toast.makeText(c, t("ch113_nofriends"), Toast.LENGTH_SHORT).show(); return; }
                String[] names = new String[fm.size()];
                final boolean[] sel = new boolean[fm.size()];
                for (int i = 0; i < names.length; i++) names[i] = fm.get(i).name == null ? "?" : fm.get(i).name;
                new AlertDialog.Builder(c).setTitle(t("lt113_invite"))
                        .setMultiChoiceItems(names, sel, new android.content.DialogInterface.OnMultiChoiceClickListener() {
                            public void onClick(android.content.DialogInterface d, int w, boolean on) { sel[w] = on; }
                        })
                        .setNegativeButton(t("ak112_cancel"), null)
                        .setPositiveButton(t("lt113_invite"), new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface d, int w) {
                                final List<Nv113Social.Edge> to = new ArrayList<Nv113Social.Edge>();
                                for (int i = 0; i < sel.length; i++) if (sel[i]) to.add(fm.get(i));
                                if (to.isEmpty()) return;
                                Nv114.SOC.execute(new Runnable() { public void run() {
                                    int ok = 0;
                                    for (Nv113Social.Edge e : to) {
                                        try {
                                            if (Nv113Social.invite(e.id, room)) {
                                                ok++;
                                                Nv113Social.Prof p = Nv113Social.cached(e.id);
                                                String nm = p != null && p.name != null ? p.name : e.name;
                                                if (nm != null) synchronized (INVITED) { INVITED.put(nm.trim().toLowerCase(Locale.ROOT), System.currentTimeMillis()); }
                                            }
                                        } catch (Throwable t) { Log.w(TAG, "113 invite", t); }
                                    }
                                    final int fok = ok;
                                    NvUtil.MAIN.post(new Runnable() { public void run() {
                                        Toast.makeText(c, fok > 0 ? t("lt113_invited") : t("ch113_fail"), Toast.LENGTH_SHORT).show();
                                    }});
                                }});
                            }
                        }).show();
            }});
        }});
    }

    static String code() { String w = Nv114.whyS(); if (w.length() > 0) return w; int c = Nv112Friends.lastCode; return c != 0 && c != 200 ? " (" + c + ")" : ""; }

    static final Set<String> SHOWN_INV = new HashSet<String>();

    static void showInvite(final Nv113Social.Invite v) {
        if (Nv137Guest.isGuest()) return;   // 1.00 vc37 guest
        final Activity a = NvCtx.activity();
        if (a == null || a.isFinishing()) return;
        String key = v.from + "@" + v.at;
        synchronized (SHOWN_INV) { if (!SHOWN_INV.add(key)) return; }
        new AlertDialog.Builder(a).setTitle(f("lt113_got", v.name == null ? "?" : v.name))
                .setNegativeButton(t("lt113_decline"), new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) { Nv114.SOC.execute(new Runnable() { public void run() { Nv113Social.dropInvite(v.from); } }); }
                })
                .setPositiveButton(t("lt113_accept"), new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) { join(a, v); }
                }).show();
    }

    static void join(Context c, final Nv113Social.Invite v) {
        try {
            Object m = ltManager();
            if (m != null && v.room != null) ((com.metrolist.music.listentogether.ListenTogetherManager) m).joinRoom(v.room, Nv112.name());
            Nv110Lib.go("listen_together");
        } catch (Throwable t) { Log.w(TAG, "113 join", t); Toast.makeText(c, t("ch113_fail"), Toast.LENGTH_SHORT).show(); }
        Nv114.SOC.execute(new Runnable() { public void run() { Nv113Social.dropInvite(v.from); } });
    }

    // ================================================================== background loop (only while an activity is resumed)
    static volatile int resumed;
    static volatile boolean started;
    static long lastGraph, lastSup;

    static void start(Context c) {
        if (started) return;
        started = true;
        try {
            Activity a = Nv112.act(c);
            Application app = a != null ? a.getApplication() : (Application) c.getApplicationContext();
            if (a != null) resumed = 1;
            app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                public void onActivityResumed(Activity x) { resumed++; kick(); }
                public void onActivityPaused(Activity x) { resumed = Math.max(0, resumed - 1); }
                public void onActivityCreated(Activity x, Bundle b) {}
                public void onActivityStarted(Activity x) {}
                public void onActivityStopped(Activity x) {}
                public void onActivitySaveInstanceState(Activity x, Bundle b) {}
                public void onActivityDestroyed(Activity x) {}
            });
        } catch (Throwable t) { Log.w(TAG, "113 lifecycle", t); }
        unread = safeUnread() > 0;
        NvUtil.MAIN.postDelayed(TICK, 3000);
        try { Nv132Chat.boot(); } catch (Throwable ignored) {}   // vc32 task 7: room chat cleanup monitor
    }

    static int safeUnread() { try { return Nv113Chat.unreadTotal(); } catch (Throwable t) { return 0; } }

    static volatile boolean busy;
    static long lastKick;

    static void kick() {
        long now = System.currentTimeMillis();
        if (now - lastKick < 8000) return;
        lastKick = now;
        NvUtil.MAIN.removeCallbacks(TICK);
        // r15-perf: resume cycle (heartbeat + chat sync + graph, network) deferred past the
        // enter-app transition burst; the 30 s periodic cycle is unchanged.
        NvUtil.MAIN.postDelayed(TICK, Nv166PerfPure.resumeCycleDelayMs());
    }

    static final Runnable TICK = new Runnable() { public void run() {
        NvUtil.MAIN.removeCallbacks(this);
        NvUtil.MAIN.postDelayed(this, 30000);
        if (resumed <= 0 || busy || NvFb.disabled()) return;
        busy = true;
        Nv114.SOC.execute(new Runnable() { public void run() {
            try { cycle(); } catch (Throwable t) { Log.w(TAG, "113 cycle", t); }
            finally { busy = false; }
        }});
    }};

    static void cycle() {
        long now = System.currentTimeMillis();
        if (now - lastSup > 6 * 3600000L) { lastSup = now; checkSupporter(false); }
        try {
            if (now - lastGraph > 5 * 60000L) { lastGraph = now; Nv112Friends.publish(NvCtx.ctx()); Nv113Social.graph(); }
        } catch (Throwable t) { Log.w(TAG, "113 graph", t); return; }
        Nv113Social.heartbeat(false);
        final int before = safeUnread();
        int n = Nv113Chat.sync();
        final int after = safeUnread();
        unread = after > 0;
        if (n > 0 && after > before && Nv113ChatAct.OPEN == null) {
            final List<Nv113Chat.Peer> ps = Nv113Chat.peers();
            NvUtil.MAIN.post(new Runnable() { public void run() {
                Context c = NvCtx.activity();
                if (c != null && !ps.isEmpty()) Toast.makeText(c, f("ch113_new", ps.get(0).name), Toast.LENGTH_SHORT).show();
            }});
        }
        try {
            if (!"none".equals(Nv113Social.invitePolicy())) {
                for (final Nv113Social.Invite v : Nv113Social.invites()) NvUtil.MAIN.post(new Runnable() { public void run() { showInvite(v); } });
            }
        } catch (Throwable t) { Log.w(TAG, "113 invites", t); }
    }

    // ================================================================== (6) supporter
    static String code6() {
        android.content.SharedPreferences p = NvCtx.prefs();
        String c = p.getString("nv113_code", null);
        if (c == null || !c.matches("NV-[A-Z0-9]{6}")) {
            String ab = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
            SecureRandom r = new SecureRandom();
            StringBuilder b = new StringBuilder("NV-");
            for (int i = 0; i < 6; i++) b.append(ab.charAt(r.nextInt(ab.length())));
            c = b.toString();
            p.edit().putString("nv113_code", c).apply();
        }
        return c;
    }

    static boolean supporter() { if (Nv137Guest.isGuest()) return false;   // 1.00 vc37 guest: Ultimate Supporter locked
        return NvCtx.prefs().getBoolean("nv113_sup", false); }
    static boolean frameOn() { return supporter() && NvCtx.prefs().getBoolean("nv113_frame", true); }
    static void setFrame(boolean on) {
        if (on && Nv137Guest.block(NvCtx.activity(), Nv137Guest.US)) return;   // 1.00 vc37 guest
        NvCtx.prefs().edit().putBoolean("nv113_frame", on).apply();
        Nv112.avatarChanged();
        lastGraph = 0;
        Nv114.SOC.execute(new Runnable() { public void run() { try { Nv112Friends.publish(NvCtx.ctx()); } catch (Throwable ignored) {} } });
    }

    /** GET {worker}/status/NV-XXXXXX -> {"supporter":true} unlocks (once unlocked it stays). Background thread. */
    static boolean checkSupporter(boolean force) {
        if (supporter()) return true;
        if (Nv137Guest.isGuest()) return false;   // 1.00 vc37 guest: no donation code for guests
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(worker() + "/status/" + code6()).openConnection();
            h.setConnectTimeout(6000); h.setReadTimeout(8000);
            if (h.getResponseCode() != 200) return false;
            InputStream in = h.getInputStream();
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
            byte[] b = new byte[4096]; int n;
            while ((n = in.read(b)) > 0) o.write(b, 0, n);
            in.close();
            boolean s = new JSONObject(o.toString("UTF-8")).optBoolean("supporter", false);
            if (s) {
                NvCtx.prefs().edit().putBoolean("nv113_sup", true).apply();
                NvUtil.MAIN.post(new Runnable() { public void run() { Nv112.avatarChanged(); } });
                lastGraph = 0;
            }
            return s;
        } catch (Throwable t) { return false; }
        finally { if (h != null) try { h.disconnect(); } catch (Throwable ignored) {} }
    }

    static void copyCode(Context c) {
        try {
            ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("NovarioN", code6()));
            Toast.makeText(c, t("sp113_copied"), Toast.LENGTH_SHORT).show();
        } catch (Throwable t) { Log.w(TAG, "113 copy", t); }
    }

    static void donate(Context c, String url) {
        if (!Nv137Guest.isGuest()) copyCode(c);   // 1.00 vc37 guest: no code to copy
        try { c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (Throwable t) { Log.w(TAG, "113 donate", t); }
        lastSup = 0;
    }

    /** Traktir Kopi card additions (Nv110About): code line + copy, Saweria + Ko-fi buttons. */
    static View supportBox(final Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        final boolean guest = Nv137Guest.isGuest();   // 1.00 vc37 guest: donation code (Ultimate Supporter) locked, donating stays possible
        TextView tx = new TextView(c);
        tx.setText(guest ? Nv105T.f("gs137_block", Nv137Guest.US) : f("sp113_code", code6()));
        tx.setTextSize(13.5f); tx.setTextColor(0xFFE4E6FF);
        tx.setTextIsSelectable(true);
        row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView cp = new TextView(c);
        cp.setText(t("sp113_copy")); cp.setTextSize(13f); cp.setTypeface(Typeface.DEFAULT_BOLD); cp.setTextColor(0xFFFFFFFF);
        cp.setPadding(dp(c, 12), dp(c, 7), dp(c, 12), dp(c, 7));
        GradientDrawable cg = new Nv225Gd(); cg.setCornerRadius(dp(c, 16)); cg.setStroke(Math.max(1, dp(c, 1)), 0x99FFFFFF);
        cp.setBackground(cg);
        if (guest) cp.setText(t("gs137_link"));   // 1.00 vc37 guest
        cp.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (guest) { Activity ga = Nv112.act(v.getContext()); if (ga == null) ga = NvCtx.activity(); if (ga != null) Nv137Guest.link(ga); return; } copyCode(v.getContext()); } });
        LinearLayout.LayoutParams cpl = new LinearLayout.LayoutParams(-2, -2); cpl.leftMargin = dp(c, 10);
        row.addView(cp, cpl);
        l.addView(row);
        LinearLayout bt = new LinearLayout(c);
        bt.addView(donBtn(c, "Saweria", SAWERIA, 0xFFFAAE2B, 0xFF1A1A1A), new LinearLayout.LayoutParams(0, -2, 1f));
        View gap = new View(c);
        bt.addView(gap, new LinearLayout.LayoutParams(dp(c, 10), 1));
        bt.addView(donBtn(c, "Ko-fi", KOFI, 0xFF29ABE0, 0xFFFFFFFF), new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams btl = new LinearLayout.LayoutParams(-1, -2); btl.topMargin = dp(c, 12);
        l.addView(bt, btl);
        if (!guest) Nv114.SOC.execute(new Runnable() { public void run() { checkSupporter(true); } });   // 1.00 vc37 guest
        return l;
    }

    static TextView donBtn(Context c, String label, final String url, int bg, int fg) {
        TextView b = new TextView(c);
        b.setText(label); b.setTextSize(15f); b.setTypeface(Typeface.DEFAULT_BOLD); b.setTextColor(fg); b.setGravity(Gravity.CENTER);
        b.setPadding(dp(c, 12), dp(c, 11), dp(c, 12), dp(c, 11));
        GradientDrawable g = new Nv225Gd(); g.setColor(bg); g.setCornerRadius(dp(c, 30));
        b.setBackground(g);
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { donate(v.getContext(), url); } });
        return b;
    }

    // ------------------------------------------------------------------ frame images (assets nv113/*.png)
    static Bitmap FR_ROUND, FR_SQUARE;
    /** hole of the frame image as fractions: x, y, w, h (measured on the images). */
    static final float[] HOLE_ROUND = {0.2641f, 0.2223f, 0.4699f, 0.6370f};
    static final float[] HOLE_SQUARE = {0.2556f, 0.2200f, 0.4888f, 0.6492f};

    static Bitmap frame(Context c, boolean square) {
        try {
            if (square) { if (FR_SQUARE == null) FR_SQUARE = load(c, "nv113/frame_square.png"); return FR_SQUARE; }
            if (FR_ROUND == null) FR_ROUND = load(c, "nv113/frame_round.png");
            return FR_ROUND;
        } catch (Throwable t) { return null; }
    }

    static Bitmap load(Context c, String a) throws Exception {
        InputStream in = c.getAssets().open(a);
        try { return BitmapFactory.decodeStream(in); } finally { in.close(); }
    }

    /** Frame rect (fit inside w x h, centered) and the matching avatar rect. Returns false if no frame image. */
    static boolean layout(Context c, boolean square, float w, float h, RectF frameOut, RectF holeOut) {
        Bitmap b = frame(c, square);
        if (b == null) return false;
        float s = Math.min(w / b.getWidth(), h / b.getHeight());
        float fw = b.getWidth() * s, fh = b.getHeight() * s, fx = (w - fw) / 2f, fy = (h - fh) / 2f;
        frameOut.set(fx, fy, fx + fw, fy + fh);
        float[] H = square ? HOLE_SQUARE : HOLE_ROUND;
        holeOut.set(fx + H[0] * fw, fy + H[1] * fh, fx + (H[0] + H[2]) * fw, fy + (H[1] + H[3]) * fh);
        float ex = holeOut.width() * 0.03f;
        holeOut.inset(-ex, -ex);
        return true;
    }

    static final Paint FP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    static void drawFrame(Canvas cv, Context c, boolean square, RectF fr) {
        Bitmap b = frame(c, square);
        if (b != null) cv.drawBitmap(b, null, fr, FP);
    }

    // ------------------------------------------------------------------ secret gallery item (Gaya api)
    static volatile StreakTier SECRET;
    static volatile boolean lastSecret;

    /** Before chunked() in the gallery sheet: the secret item goes right after Abadi. */
    public static void galleryAdd(ArrayList list) {
        try {
            if (list == null || list.isEmpty()) return;
            StreakTier ab = (StreakTier) list.get(list.size() - 1);
            boolean s = supporter();
            SECRET = new StreakTier(10, s ? 0 : 32767, ab.nameRes, ab.outer, ab.mid, ab.core, ab.glow, ab.tongues, ab.embers, ab.halo);
            list.add(SECRET);
        } catch (Throwable t) { Log.w(TAG, "113 gallery", t); }
    }

    static boolean isSecret(Object t) { return t != null && t == SECRET; }

    /** FlameTile: name text. */
    public static String tierName(String s, Object tier) {
        lastSecret = isSecret(tier);
        if (!lastSecret) return s;
        return supporter() ? t("sec113_name") : "{!}";
    }

    /** FlameTile: "x days" text. */
    public static String tierHow(String s) {
        if (!lastSecret) return s;
        return "{!}";   // 1.10 vc47: border symbols swapped (Nova 07:40). 1.22 vc33: after unlocking only the name is revealed
    }

    static void drawSecret(Canvas c, float w, float h, boolean lit, float ph) {
        Context ctx = NvCtx.ctx();
        if (lit && ctx != null) {
            RectF fr = new RectF(), ho = new RectF();
            if (layout(ctx, false, w, h, fr, ho)) {
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                float pulse = 0.5f + 0.5f * (float) Math.sin(ph * 6.2832f);
                p.setColor(0x33FFD24A + ((int) (0x40 * pulse) << 24));
                c.drawCircle(ho.centerX(), ho.centerY(), ho.width() * 0.5f, p);
                drawFrame(c, ctx, false, fr);
                return;
            }
        }
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float cx = w / 2f, cy = h / 2f, r = Math.min(w, h) * 0.30f;
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(r * 0.16f); p.setColor(0x55A0A4B8);
        c.drawCircle(cx, cy, r, p);
        Path wl = new Path();
        wl.moveTo(cx - r * 1.05f, cy - r * 0.1f); wl.quadTo(cx - r * 1.75f, cy - r * 0.6f, cx - r * 1.6f, cy - r * 0.05f);
        wl.quadTo(cx - r * 1.5f, cy + r * 0.35f, cx - r * 1.05f, cy + r * 0.25f);
        c.drawPath(wl, p);
        Path wr = new Path();
        wr.moveTo(cx + r * 1.05f, cy - r * 0.1f); wr.quadTo(cx + r * 1.75f, cy - r * 0.6f, cx + r * 1.6f, cy - r * 0.05f);
        wr.quadTo(cx + r * 1.5f, cy + r * 0.35f, cx + r * 1.05f, cy + r * 0.25f);
        c.drawPath(wr, p);
        p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(r * 1.1f); p.setTypeface(Typeface.DEFAULT_BOLD);
        c.drawText("?", cx, cy + r * 0.4f, p);
    }

    // ================================================================== (8)(9) Pengaturan > Account rows
    static volatile List ACC_TILES;

    static final Function1 AC_FACTORY = new Function1() { public Object invoke(Object o) { return new AccRows((Context) o); } };
    static final Function1 AC_UPDATE = new Function1() { public Object invoke(Object o) { try { ((AccRows) o).bind(ACC_TILES); } catch (Throwable ignored) {} return Unit.INSTANCE; } };

    /** Replaces AccountKitKt.AccountTilesSection(List, Modifier, Composer, int). */
    public static void accounts(List tiles, Composer composer) {
        ACC_TILES = tiles;
        GapComposer g = (GapComposer) composer;
        g.startReplaceGroup(0x4e563136);
        try {
            AndroidView_androidKt.AndroidView(AC_FACTORY, SizeKt.fillMaxWidth(androidx.compose.ui.Modifier$Companion.$$INSTANCE, 1.0f), AC_UPDATE, composer, 0, 0);
        } catch (Throwable t) { Log.w(TAG, "113 accounts", t); }
        g.end(false);
    }

    static final class AccRows extends LinearLayout {
        List bound;
        AccRows(Context c) { super(c); setOrientation(VERTICAL); }

        void bind(List tiles) {
            if (tiles == bound && getChildCount() > 0) return;
            bound = tiles;
            removeAllViews();
            Context c = getContext();
            // r33 task 5 (ref 8d): Akun NovarioN on top, then the Spotify card full width.
            // No YouTube Music card when Google is logged in (auto-connected); without Google
            // the YTM card stays once so login is still reachable. Each card is a direct child,
            // so Nv152Yt.hideAccounts still hides provider cards in YouTube mode.
            addView(row(c, 0, Nv110Lib.acc() | 0xFF000000, t("ac113_nv"), t("ac113_nv_d"), t("ac113_open"), new Runnable() { public void run() {
                try { Context x = getContext(); Intent i = new Intent(x, Nv113Acct.class); if (!(x instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); x.startActivity(i); }
                catch (Throwable t) { Log.w(TAG, "113 open acct", t); }
            } }));
            boolean google = false;
            try { google = Nv137Guest.google(); } catch (Throwable ignored) {}
            if (tiles != null) for (Object o : tiles) {
                try {
                    final com.metrolist.music.ui.component.AccountTileState s = (com.metrolist.music.ui.component.AccountTileState) o;
                    com.metrolist.music.ui.component.AccountProvider pr = s.provider;
                    boolean ytm = pr == com.metrolist.music.ui.component.AccountProvider.YOUTUBE_MUSIC;
                    if (ytm) continue;   // 228 Nova 19:12: tamu tidak ada tautkan akun YouTube di pengaturan; akun YouTube otomatis tersambung saat login YouTube
                    String name = Nv152Tx.str(pr.nameRes); if (name == null) name = c.getString(pr.nameRes);
                    int brand = (int) (pr.brand >>> 32);
                    View v = card(c, pr.mark, brand, name, s, ytm, new Runnable() { public void run() { try { if (s.onClick != null) s.onClick.invoke(); } catch (Throwable t) { Log.w(TAG, "113 acc click", t); } } });
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                    lp.topMargin = Nv120.dp(c, 10);
                    addView(v, lp);
                } catch (Throwable t) { Log.w(TAG, "113 acc row", t); }
            }
        }

        /** Bright glass gradient: theme card lifted toward white + brand tint (ref 8d/b7), r21 radius honoured. */
        GradientDrawable cardBg(Context c, int card, int accent) {
            boolean dark = Nv111.lum(card) < 0.5f;
            int top = Nv120.mix(card, accent, dark ? 0.20f : 0.13f);
            top = Nv120.mix(top, 0xFFFFFFFF, dark ? 0.06f : 0.35f);
            int bot = Nv120.mix(card, 0xFFFFFFFF, dark ? 0.02f : 0.18f);
            GradientDrawable g = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bot});
            float rr = Nv120.dp(c, 24);
            try { rr = Nv174UiPure.scaledRadius(rr, Nv174Ui.radiusMode()); } catch (Throwable ignored) {}
            g.setCornerRadius(rr);
            g.setStroke(Math.max(1, Nv120.dp(c, 1)), Nv110Lib.lineC(c));
            return g;
        }

        TextView pill(Context c, String label, int card, int cfg, View.OnClickListener l) {
            TextView b = new TextView(c); b.setText(label); b.setTextSize(14.5f); b.setTypeface(Typeface.DEFAULT_BOLD);
            b.setTextColor(cfg); b.setGravity(Gravity.CENTER);
            b.setPadding(Nv120.dp(c, 16), Nv120.dp(c, 11), Nv120.dp(c, 16), Nv120.dp(c, 11));
            b.setMinHeight(Nv120.dp(c, 46));
            int fill = Nv120.mix(card, 0xFFFFFFFF, Nv111.lum(card) < 0.5f ? 0.14f : 0.55f);
            GradientDrawable bg = new Nv225Gd(); bg.setColor(fill); bg.setCornerRadius(Nv120.dp(c, 23));
            bg.setStroke(Math.max(1, Nv120.dp(c, 1)), Nv110Lib.lineC(c));
            b.setBackground(bg);
            b.setOnClickListener(l);
            return b;
        }

        /** Provider card full width (ref 8d Spotify): brand badge, name + check, status line, Buka/Kelola. */
        View card(Context c, int mark, int brand, String name, com.metrolist.music.ui.component.AccountTileState s, boolean ytm, final Runnable click) {
            int card = Nv110Lib.cardC(c), cfg = Nv111.on(card), cfg2 = Nv111.onV(card);
            LinearLayout v = new LinearLayout(c);
            v.setOrientation(VERTICAL);
            int p = Nv120.dp(c, 16);
            v.setPadding(p, p, p, p);
            v.setBackground(cardBg(c, card, brand | 0xFF000000));
            v.setClipToOutline(true);
            v.setElevation(Nv120.dp(c, 2));
            v.setContentDescription(name);
            FrameLayout ic = new FrameLayout(c);
            GradientDrawable ig = new Nv225Gd(); ig.setShape(GradientDrawable.OVAL); ig.setColor(brand | 0xFF000000);
            ic.setBackground(ig);
            if (mark != 0) {
                ImageView iv = new ImageView(c);
                try { iv.setImageResource(mark); } catch (Throwable ignored) {}
                iv.setColorFilter(Nv111.on(brand | 0xFF000000));
                ic.addView(iv, new FrameLayout.LayoutParams(Nv120.dp(c, 28), Nv120.dp(c, 28), Gravity.CENTER));
            }
            v.addView(ic, new LinearLayout.LayoutParams(Nv120.dp(c, 52), Nv120.dp(c, 52)));
            LinearLayout nr = new LinearLayout(c);
            nr.setGravity(Gravity.CENTER_VERTICAL);
            TextView n = new TextView(c); n.setText(name); n.setTextSize(17f); n.setTypeface(Typeface.DEFAULT_BOLD); n.setTextColor(cfg);
            n.setSingleLine(true); n.setEllipsize(android.text.TextUtils.TruncateAt.END);
            nr.addView(n);
            if (s.connected) {
                TextView ck = new TextView(c); ck.setText(" \u2714"); ck.setTextSize(15f); ck.setTypeface(Typeface.DEFAULT_BOLD);
                ck.setTextColor(0xFF1DB954);
                nr.addView(ck);
            }
            LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(-1, -2); nl.topMargin = Nv120.dp(c, 10);
            v.addView(nr, nl);
            LinearLayout st = new LinearLayout(c);
            st.setGravity(Gravity.CENTER_VERTICAL);
            View dot = new View(c);
            GradientDrawable dg = new Nv225Gd(); dg.setShape(GradientDrawable.OVAL);
            dg.setColor(s.connected ? 0xFF1DB954 : (cfg2 & 0x00FFFFFF) | 0x66000000);
            dot.setBackground(dg);
            st.addView(dot, new LinearLayout.LayoutParams(Nv120.dp(c, 8), Nv120.dp(c, 8)));
            String sub = s.connected
                    ? t("ac189_conn") + (s.accountName != null && s.accountName.length() > 0 ? " \u2022 " + s.accountName : "")
                    : t("ac177_off");
            TextView sv = new TextView(c); sv.setText(sub); sv.setTextSize(13.5f); sv.setTextColor(cfg2);
            sv.setSingleLine(true); sv.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(0, -2, 1f); sl.leftMargin = Nv120.dp(c, 6);
            st.addView(sv, sl);
            LinearLayout.LayoutParams stl = new LinearLayout.LayoutParams(-1, -2); stl.topMargin = Nv120.dp(c, 4);
            v.addView(st, stl);
            View.OnClickListener l = new View.OnClickListener() { public void onClick(View x) { try { Nv174Ui.haptic(x); } catch (Throwable ignored) {} click.run(); } };
            LinearLayout bt = new LinearLayout(c);
            bt.setGravity(Gravity.CENTER_VERTICAL);
            if (s.connected) {
                // ref: Buka (wide) + Kelola; both open the existing provider page (single tile action, none lost)
                bt.addView(pill(c, t("ac113_open"), card, cfg, l), new LinearLayout.LayoutParams(0, -2, 1f));
                TextView kel = pill(c, t("ac113_manage"), card, cfg, l);
                LinearLayout.LayoutParams kl = new LinearLayout.LayoutParams(-2, -2); kl.leftMargin = Nv120.dp(c, 10);
                bt.addView(kel, kl);
            } else {
                bt.addView(pill(c, t(ytm ? "ac113_ytm_in" : "ac113_sp_in"), card, cfg, l), new LinearLayout.LayoutParams(-1, -2));
            }
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2); bl.topMargin = Nv120.dp(c, 14);
            v.addView(bt, bl);
            v.setOnClickListener(l);
            v.setClickable(true);
            return v;
        }

        /** NovarioN account: full-width glass card on top (ref 8d). */
        View row(Context c, int mark, int brand, String name, String sub, String btn, final Runnable click) {
            int card = Nv110Lib.cardC(c), cfg = Nv111.on(card), cfg2 = Nv111.onV(card);
            LinearLayout r = new LinearLayout(c);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(Nv120.dp(c, 14), Nv120.dp(c, 12), Nv120.dp(c, 12), Nv120.dp(c, 12));
            r.setBackground(cardBg(c, card, brand));
            r.setClipToOutline(true);
            r.setElevation(Nv120.dp(c, 2));
            r.setMinimumHeight(Nv120.dp(c, Nv174Ui.minRowDp()));   // r21 touch target
            r.setContentDescription(name);
            FrameLayout ic = new FrameLayout(c);
            GradientDrawable ig = new Nv225Gd(); ig.setShape(GradientDrawable.OVAL); ig.setColor(brand | 0xFF000000);
            ic.setBackground(ig);
            if (mark != 0) {
                ImageView iv = new ImageView(c);
                try { iv.setImageResource(mark); } catch (Throwable ignored) {}
                iv.setColorFilter(Nv111.on(brand | 0xFF000000));
                FrameLayout.LayoutParams il = new FrameLayout.LayoutParams(Nv120.dp(c, 22), Nv120.dp(c, 22), Gravity.CENTER);
                ic.addView(iv, il);
            } else {
                Nv112.Round av = new Nv112.Round(c, false);
                ic.addView(av, new FrameLayout.LayoutParams(-1, -1));
            }
            r.addView(ic, new LinearLayout.LayoutParams(Nv120.dp(c, 48), Nv120.dp(c, 48)));
            LinearLayout tx = new LinearLayout(c);
            tx.setOrientation(VERTICAL);
            TextView n = new TextView(c); n.setText(name); n.setTextSize(17f); n.setTypeface(Typeface.DEFAULT_BOLD); n.setTextColor(cfg); n.setSingleLine(true);
            tx.addView(n);
            if (sub != null && sub.length() > 0) { TextView s = new TextView(c); s.setText(sub); s.setTextSize(12.5f); s.setTextColor(cfg2); s.setSingleLine(true); s.setEllipsize(android.text.TextUtils.TruncateAt.END); tx.addView(s); }
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f); tl.leftMargin = Nv120.dp(c, 12); tl.rightMargin = Nv120.dp(c, 8);
            r.addView(tx, tl);
            View.OnClickListener l = new View.OnClickListener() { public void onClick(View v) { try { Nv174Ui.haptic(v); } catch (Throwable ignored) {} click.run(); } };
            r.addView(pill(c, btn, card, cfg, l));
            r.setOnClickListener(l);
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
            r.setLayoutParams(rl);
            return r;
        }
    }

    // ================================================================== (2) artist picker inside Perpustakaan
    static void artistPicker(final Context c0) {
        final Context c = NvCtx.activity() != null ? NvCtx.activity() : c0;
        final android.app.Dialog d = new android.app.Dialog(c, android.R.style.Theme_DeviceDefault_NoActionBar);
        final int page = Nv110Lib.pageC(c), fg = Nv111.on(page), fg2 = Nv111.onV(page), card = Nv110Lib.cardC(c);
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(page);
        root.setPadding(dp(c, 14), dp(c, 36), dp(c, 14), 0);
        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = new TextView(c); back.setText("\u2039"); back.setTextSize(32f); back.setTextColor(fg); back.setPadding(dp(c, 4), 0, dp(c, 14), dp(c, 4));
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        bar.addView(back);
        final android.widget.EditText q = new android.widget.EditText(c);
        q.setHint(t("lb110_artists") + "…"); q.setSingleLine(true); q.setTextColor(fg); q.setHintTextColor(fg2);
        q.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        q.setBackground(Nv110Lib.box(c, card, 22, Nv110Lib.lineC(c)));
        q.setPadding(dp(c, 16), dp(c, 10), dp(c, 16), dp(c, 10));
        bar.addView(q, new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(bar);
        final TextView st = new TextView(c); st.setTextColor(fg2); st.setPadding(dp(c, 6), dp(c, 10), 0, dp(c, 6));
        root.addView(st);
        android.widget.ScrollView sv = new android.widget.ScrollView(c);
        final LinearLayout list = new LinearLayout(c); list.setOrientation(LinearLayout.VERTICAL); list.setPadding(0, 0, 0, dp(c, 40));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        final Runnable[] run = new Runnable[1];
        run[0] = new Runnable() { public void run() {
            final String s = q.getText().toString().trim();
            if (s.length() == 0) return;
            st.setText("…");
            Nv114.SOC.execute(new Runnable() { public void run() {
                List<NvYtm.Item> r = null;
                try { r = searchArtists(s); } catch (Throwable t) { Log.w(TAG, "113 artist search", t); }
                final List<NvYtm.Item> fr = r;
                NvUtil.MAIN.post(new Runnable() { public void run() {
                    list.removeAllViews();
                    if (fr == null || fr.isEmpty()) { st.setText(t("lb110_none")); return; }
                    st.setText("");
                    for (final NvYtm.Item it : fr) {
                        LinearLayout row = new LinearLayout(c);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setPadding(dp(c, 10), dp(c, 8), dp(c, 10), dp(c, 8));
                        row.setBackground(Nv110Lib.box(c, card, 16, Nv110Lib.lineC(c)));
                        ImageView iv = new ImageView(c);
                        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                        iv.setClipToOutline(true);
                        GradientDrawable ov = new Nv225Gd(); ov.setShape(GradientDrawable.OVAL); ov.setColor(0x22888888); iv.setBackground(ov);
                        if (it.thumb != null) NvUtil.image(iv, it.thumb, dp(c, 52));
                        row.addView(iv, new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48)));
                        TextView n = new TextView(c); n.setText(it.title); n.setTextSize(16f); n.setTypeface(Typeface.DEFAULT_BOLD); n.setTextColor(Nv111.on(card)); n.setSingleLine(true);
                        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(0, -2, 1f); nl.leftMargin = dp(c, 12);
                        row.addView(n, nl);
                        row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); Nv110Lib.go("artist/" + it.id); } });
                        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2); rl.bottomMargin = dp(c, 8);
                        list.addView(row, rl);
                    }
                }});
            }});
        }};
        q.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int a, android.view.KeyEvent e) { run[0].run(); return true; }
        });
        d.setContentView(root);
        d.show();
        q.requestFocus();
        try { d.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE); } catch (Throwable ignored) {}
    }

    /** YouTube Music search with the artists filter; returns artist items (id = browseId UC…). */
    static List<NvYtm.Item> searchArtists(String s) throws Exception {
        JSONObject body = new JSONObject();
        body.put("query", s);
        body.put("params", java.net.URLDecoder.decode(Nv112.F_ARTISTS, "UTF-8"));
        JSONObject r = NvYtm.call("search", body, NvCtx.gl(), NvCtx.hl());
        List<NvYtm.Item> out = new ArrayList<NvYtm.Item>();
        List<JSONObject> rows = new ArrayList<JSONObject>();
        NvYtm.collect(r, "musicResponsiveListItemRenderer", rows);
        for (JSONObject o : rows) {
            JSONObject ne = o.optJSONObject("navigationEndpoint");
            JSONObject be = ne == null ? null : ne.optJSONObject("browseEndpoint");
            String id = be == null ? null : be.optString("browseId", null);
            if (id == null || !id.startsWith("UC")) continue;
            NvYtm.Item it = new NvYtm.Item();
            it.kind = "artist"; it.id = id;
            try {
                JSONObject col = o.optJSONArray("flexColumns").optJSONObject(0).optJSONObject("musicResponsiveListItemFlexColumnRenderer");
                it.title = NvYtm.firstRun(col.optJSONObject("text"));
            } catch (Throwable ignored) {}
            try { it.thumb = NvYtm.thumb(o); } catch (Throwable ignored) {}
            if (it.title != null) out.add(it);
            if (out.size() >= 30) break;
        }
        return out;
    }
}
