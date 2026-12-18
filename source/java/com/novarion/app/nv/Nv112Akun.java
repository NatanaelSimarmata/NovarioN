package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.InputType;
import android.util.Log;
import android.view.Gravity;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.metrolist.music.utils.StreakTier;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * NovarioN 1.12 item 12: "Akun" screen (chess.com-style, tasks/tugas112-12-akun-mockup.jpg).
 * Banner (photo or video <= 7.3 s, muted loop) with gear to change it, square avatar (editable), username from the
 * login screen, join date (first install), friends count, streak card, add friend by username or QR, requests, list.
 * Photos/videos come from the system picker (no storage permission). Own activity (not exported).
 */
public final class Nv112Akun extends Activity {

    static {
        Nv114.touch();
        Nv105T.p("ak112_joined", "Joined", "Bergabung", "Inscrit", "Csatlakozott", "参加日", "加入日期");
        Nv105T.p("ak112_friends", "Friends", "Teman-teman", "Amis", "Barátok", "フレンド", "朋友");
        Nv105T.p("ak112_streak", "Streak", "Streak", "Série", "Sorozat", "連続記録", "連續紀錄");
        Nv105T.p("ak112_days", "%d days", "%d hari", "%d jours", "%d nap", "%d 日", "%d 日");
        Nv105T.p("ak112_add", "Add friend", "Tambah Teman", "Ajouter un ami", "Barát hozzáadása", "フレンドを追加", "加朋友");
        Nv105T.p("ak112_qr", "My QR", "QR saya", "Mon QR", "Saját QR", "マイ QR", "我的 QR");
        Nv105T.p("ak112_scan", "Scan QR", "Pindai QR", "Scanner un QR", "QR beolvasása", "QR をスキャン", "掃描 QR");
        Nv105T.p("ak112_qr_d", "Let a friend scan this code in NovarioN › Account › Scan QR.", "Minta teman memindai kode ini di NovarioN › Akun › Pindai QR.", "Demandez à un ami de scanner ce code dans NovarioN › Compte › Scanner un QR.", "Kérd meg a barátodat, hogy olvassa be: NovarioN › Fiók › QR beolvasása.", "フレンドに NovarioN › アカウント › QR をスキャン で読み取ってもらいましょう。", "請朋友在 NovarioN › 帳戶 › 掃描 QR 掃描此碼。");
        Nv105T.p("ak112_user", "NovarioN ID (e.g. 482915370)", "ID NovarioN (mis. 482915370)", "ID NovarioN (ex. 482915370)", "NovarioN ID (pl. 482915370)", "NovarioN ID（例：482915370）", "NovarioN ID（例如 482915370）");   // 1.22 vc30: search by ID
        Nv105T.p("ak112_find", "Search", "Cari", "Rechercher", "Keresés", "検索", "搜尋");
        Nv105T.p("ak112_send", "Send request", "Kirim permintaan", "Envoyer la demande", "Kérés küldése", "リクエストを送信", "傳送邀請");
        Nv105T.p("ak112_sent", "Friend request sent", "Permintaan pertemanan terkirim", "Demande d'ami envoyée", "Barátkérés elküldve", "フレンドリクエストを送信しました", "已傳送朋友邀請");
        Nv105T.p("ak112_already", "You are already friends", "Kalian sudah berteman", "Vous êtes déjà amis", "Már barátok vagytok", "すでにフレンドです", "你們已經是朋友");
        Nv105T.p("ak112_self", "That's you", "Itu akun kamu sendiri", "C'est vous", "Ez te vagy", "それはあなたです", "這是你自己");
        Nv105T.p("ak112_notfound", "ID not found", "ID tidak ditemukan", "ID introuvable", "Nincs ilyen ID", "ID が見つかりません", "找不到此 ID");
        Nv105T.p("ak112_req", "Friend requests", "Permintaan pertemanan", "Demandes d'ami", "Barátkérések", "フレンドリクエスト", "朋友邀請");
        Nv105T.p("ak112_accept", "Accept", "Terima", "Accepter", "Elfogad", "承認", "接受");
        Nv105T.p("ak112_decline", "Decline", "Tolak", "Refuser", "Elutasít", "拒否", "拒絕");
        Nv105T.p("ak112_list", "Friends list", "Daftar teman", "Liste d'amis", "Barátlista", "フレンド一覧", "朋友列表");
        Nv105T.p("ak112_none", "No friends yet", "Belum ada teman", "Pas encore d'amis", "Még nincsenek barátaid", "まだフレンドがいません", "暫時未有朋友");
        Nv105T.p("ak112_na", "Friends not available yet", "Fitur teman belum tersedia", "Amis pas encore disponibles", "A barátok funkció még nem érhető el", "フレンド機能はまだ利用できません", "朋友功能暫未提供");
        Nv105T.p("ak112_taken", "This username is already used by someone else. Change your name in Settings to be findable.", "Nama pengguna ini sudah dipakai orang lain. Ganti nama di Pengaturan agar bisa ditemukan.", "Ce nom est déjà utilisé. Changez votre nom dans les paramètres pour être trouvable.", "Ezt a nevet már más használja. Változtasd meg a beállításokban, hogy megtaláljanak.", "このユーザー名は既に使われています。設定で名前を変更してください。", "此用戶名稱已被使用,請在設定中更改名稱。");
        Nv105T.p("ak112_banner", "Change banner", "Ganti banner", "Changer la bannière", "Borító módosítása", "バナーを変更", "更換橫額");
        Nv105T.p("ak112_banner_pick", "Photo or video (max 7.3 s)", "Foto atau video (maks. 7,3 dtk)", "Photo ou vidéo (max 7,3 s)", "Fotó vagy videó (max. 7,3 mp)", "写真または動画 (最大 7.3 秒)", "相片或影片 (最多 7.3 秒)");
        Nv105T.p("ak112_banner_rm", "Remove banner", "Hapus banner", "Supprimer la bannière", "Borító törlése", "バナーを削除", "移除橫額");
        Nv105T.p("ak112_photo", "Change photo", "Ganti foto", "Changer la photo", "Fotó módosítása", "写真を変更", "更換相片");
        Nv105T.p("ak112_photo_rm", "Remove photo", "Hapus foto", "Supprimer la photo", "Fotó törlése", "写真を削除", "移除相片");
        Nv105T.p("ak112_long", "Video is longer than 7.3 seconds. Pick a shorter one.", "Video lebih dari 7,3 detik. Pilih video yang lebih pendek.", "La vidéo dépasse 7,3 secondes. Choisissez-en une plus courte.", "A videó hosszabb 7,3 másodpercnél. Válassz rövidebbet.", "動画が 7.3 秒を超えています。短い動画を選んでください。", "影片超過 7.3 秒,請選擇較短的影片。");
        Nv105T.p("ak112_fail", "Something went wrong", "Terjadi kesalahan", "Une erreur s'est produite", "Hiba történt", "エラーが発生しました", "發生錯誤");
        Nv105T.p("ak112_remove", "Remove friend?", "Hapus teman?", "Retirer cet ami ?", "Barát törlése?", "フレンドを削除しますか?", "移除朋友?");
        Nv105T.p("ak112_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("ak112_ok", "OK", "OK", "OK", "OK", "OK", "確定");
        Nv105T.p("ak113_followers", "Followers", "Pengikut", "Abonnés", "Követők", "フォロワー", "追蹤者");
        Nv105T.p("ak113_following", "Following", "Mengikuti", "Abonnements", "Követés", "フォロー中", "追蹤中");
        Nv105T.p("ak113_follow", "Follow", "Ikuti", "Suivre", "Követés", "フォロー", "追蹤");
        Nv105T.p("ak113_back", "Follow back", "Ikuti balik", "Suivre en retour", "Visszakövetés", "フォローバック", "回追蹤");
        Nv105T.p("ak113_requested", "Requested", "Diminta", "Demandé", "Kérelmezve", "リクエスト済み", "已要求");
        Nv105T.p("ak113_find", "Find friends", "Cari teman", "Trouver des amis", "Barátok keresése", "友達を探す", "搵朋友");
        Nv105T.p("ak113_friends", "Friends (mutual)", "Teman (saling mengikuti)", "Amis (mutuels)", "Barátok (kölcsönös)", "友達(相互フォロー)", "朋友(互相追蹤)");
        Nv105T.p("ak113_reqs", "Follow requests", "Permintaan mengikuti", "Demandes d'abonnement", "Követési kérelmek", "フォローリクエスト", "追蹤請求");
        Nv105T.p("ak113_msg", "Send message", "Kirim pesan", "Envoyer un message", "Üzenet küldése", "メッセージを送る", "傳送訊息");
        Nv105T.p("ak113_unfollow", "Unfollow", "Berhenti mengikuti", "Ne plus suivre", "Követés leállítása", "フォロー解除", "取消追蹤");
        Nv105T.p("ak113_rmfollower", "Remove follower", "Hapus pengikut", "Retirer l'abonné", "Követő eltávolítása", "フォロワーを削除", "移除追蹤者");
        Nv105T.p("ak113_block", "Block", "Blokir", "Bloquer", "Letiltás", "ブロック", "封鎖");
        Nv105T.p("ak113_followed", "You're following them now", "Kamu sekarang mengikutinya", "Vous suivez cette personne", "Mostantól követed", "フォローしました", "你而家追蹤緊佢");
        Nv105T.p("ak113_reqsent", "Follow request sent", "Permintaan mengikuti terkirim", "Demande envoyée", "Követési kérelem elküldve", "フォローリクエストを送信しました", "已傳送追蹤請求");
        Nv105T.p("ak113_cant", "You can't follow this account", "Kamu tidak bisa mengikuti akun ini", "Vous ne pouvez pas suivre ce compte", "Ezt a fiókot nem követheted", "このアカウントはフォローできません", "你唔可以追蹤呢個帳戶");
        Nv105T.p("ak113_private", "This account is private", "Akun ini privat", "Ce compte est privé", "Ez a fiók privát", "このアカウントは非公開です", "呢個帳戶係私人帳戶");
        Nv105T.p("ak113_none", "Nobody here yet", "Belum ada", "Personne pour l'instant", "Még senki", "まだいません", "暫時未有");
        Nv105T.p("ak112_bad_qr", "Not a NovarioN friend code", "Bukan kode teman NovarioN", "Ce n'est pas un code ami NovarioN", "Nem NovarioN barátkód", "NovarioN のフレンドコードではありません", "不是 NovarioN 朋友碼");
    }

    static String t(String k) { return Nv105T.t(k); }

    static final int RQ_AVATAR = 1121, RQ_BANNER = 1122, RQ_SCAN = 1123;

    FrameLayout bannerBox;
    Nv112.Round avatarV;
    TextView friendsN, followersN, status;
    LinearLayout folBox, fingBox;
    Nv113Social.Graph graph;
    LinearLayout reqBox, listBox;
    MediaPlayer mp;
    boolean ready;

    int page, card, fg, fg2, cfg, cfg2, acc, line;

    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    TextView tv(String s, float sp, int col, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(col);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    GradientDrawable box(int fill, float r, int stroke) {
        GradientDrawable g = new Nv225Gd();
        g.setColor(fill); g.setCornerRadius(dp(r));
        if (stroke != 0) g.setStroke(Math.max(1, dp(1)), stroke);
        return g;
    }

    TextView button(String s, boolean filled) {
        TextView b = tv(s, 15f, filled ? Nv111.on(acc) : cfg, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(16), dp(12), dp(16), dp(12));
        b.setBackground(box(filled ? acc : card, 14, filled ? 0 : line));
        return b;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try { NvCtx.init(this); } catch (Throwable ignored) {}
        page = Nv110Lib.pageC(this); card = Nv110Lib.cardC(this);
        fg = Nv111.on(page); fg2 = Nv111.onV(page); cfg = Nv111.on(card); cfg2 = Nv111.onV(card);
        acc = Nv110Lib.acc() | 0xFF000000; line = Nv110Lib.lineC(this);
        try {
            getWindow().setStatusBarColor(0x00000000);
            getWindow().setNavigationBarColor(page);
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        } catch (Throwable ignored) {}
        setContentView(build());
        try { Nv113.start(this); } catch (Throwable ignored) {}
        refresh();
        if (getIntent() != null && getIntent().getBooleanExtra("find", false)) {
            getWindow().getDecorView().postDelayed(new Runnable() { public void run() { if (!isFinishing()) addFriend(); } }, 400);
        }
    }

    View build() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(page);
        final ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        final LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        sv.addView(col, new FrameLayout.LayoutParams(-1, -2));
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));

        // banner + buttons
        final FrameLayout head = new FrameLayout(this);
        bannerBox = new FrameLayout(this);
        head.addView(bannerBox, new FrameLayout.LayoutParams(-1, -1));
        View shade = new View(this);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x66000000, 0x00000000, 0x55000000}));
        head.addView(shade, new FrameLayout.LayoutParams(-1, -1));
        final LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = tv("\u2039", 34f, 0xFFFFFFFF, false);
        back.setPadding(dp(14), 0, dp(14), dp(4));
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        bar.addView(back);
        bar.addView(tv(t("ak112_title"), 20f, 0xFFFFFFFF, true), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView qr = round("\u25A6");
        qr.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { showQr(); } });
        bar.addView(qr, new LinearLayout.LayoutParams(dp(40), dp(40)));
        TextView gear = round("\u2699");
        gear.setContentDescription(t("ak112_banner"));
        gear.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { bannerMenu(); } });
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(dp(40), dp(40));
        gl.leftMargin = dp(8); gl.rightMargin = dp(12);
        bar.addView(gear, gl);
        head.addView(bar, new FrameLayout.LayoutParams(-1, dp(56), Gravity.TOP));
        col.addView(head, new LinearLayout.LayoutParams(-1, dp(200)));

        // avatar row (overlaps the banner)
        LinearLayout ar = new LinearLayout(this);
        ar.setGravity(Gravity.BOTTOM);
        ar.setPadding(dp(18), 0, dp(18), 0);
        FrameLayout af = new FrameLayout(this);
        af.setPadding(dp(4), dp(4), dp(4), dp(4));
        af.setBackground(box(page, 26, 0));
        avatarV = new Nv112.Round(this, true);
        boolean framed = false;
        try { framed = Nv113.frameOn(); } catch (Throwable ignored) {}
        if (framed) { af.setBackground(null); af.setPadding(0, 0, 0, 0); }
        af.addView(avatarV, framed ? new FrameLayout.LayoutParams(dp(176), dp(128)) : new FrameLayout.LayoutParams(dp(96), dp(96)));
        View dot = new View(this);
        GradientDrawable dg = new Nv225Gd();
        dg.setShape(GradientDrawable.OVAL); dg.setColor(0xFF3BD16F); dg.setStroke(dp(3), page);
        dot.setBackground(dg);
        FrameLayout.LayoutParams dl = new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.BOTTOM | Gravity.END);
        af.addView(dot, dl);
        af.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { avatarMenu(); } });
        ar.addView(af);
        LinearLayout.LayoutParams arl = new LinearLayout.LayoutParams(-1, -2);
        arl.topMargin = -dp(52);
        col.addView(ar, arl);

        TextView nm = tv(Nv153AcctPure.cut(Nv112.name(), Nv153AcctPure.NAME_MAX), 26f, fg, true);   // 1.23 r2 acct: old names > 28 cut with …
        nm.setPadding(dp(20), dp(8), dp(20), 0);
        col.addView(nm);
        if (!Nv137Guest.isGuest()) col.addView(Nv122Id.idRow(this, fg));
        if (!Nv137Guest.isGuest()) col.addView(bioRow());   // 1.23 r2 acct (task 16): bio, tap = edit   // 1.00 vc37 guest: no ID until Google is linked;   // 1.22 vc30: "ID: 482915370 ⧉" directly under the name

        // stats row
        LinearLayout stats = new LinearLayout(this);
        stats.setPadding(dp(14), dp(14), dp(14), 0);
        String joined = DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(Nv149Acct.shownJoined(Nv112.joined(this))));   // 1.12 vc49 task 8: ∞ = 08 Nov 2008 always
        stats.addView(stat(t("ak112_joined"), joined, null), new LinearLayout.LayoutParams(0, -2, 1.3f));
        followersN = (TextView) ((LinearLayout) addStat(stats, t("ak113_followers"), "–")).getChildAt(1);
        friendsN = (TextView) ((LinearLayout) addStat(stats, t("ak113_following"), "–")).getChildAt(1);
        final int days = Nv112.streakDays();
        addStat(stats, t("ak112_streak"), Nv112.streakDaysText("ak112_days", days));   // 269 Nova \u221E
        col.addView(stats);

        // buttons
        LinearLayout bt = new LinearLayout(this);
        bt.setPadding(dp(18), dp(16), dp(18), 0);
        TextView add = button("+  " + t("ak113_find"), true);
        add.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { addFriend(); } });
        bt.addView(add, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView sc = button("\u2316  " + t("ak112_scan"), false);
        sc.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { scan(); } });
        LinearLayout.LayoutParams scl = new LinearLayout.LayoutParams(-2, -2);
        scl.leftMargin = dp(10);
        bt.addView(sc, scl);
        col.addView(bt);

        // streak card
        LinearLayout sk = new LinearLayout(this);
        sk.setGravity(Gravity.CENTER_VERTICAL);
        sk.setPadding(dp(14), dp(12), dp(16), dp(12));
        sk.setBackground(box(card, 20, line));
        sk.addView(new FlameV(this, Nv112.tier(Nv112.streakTierDays(days))), new LinearLayout.LayoutParams(dp(72), dp(80)));   // 269
        LinearLayout skt = new LinearLayout(this);
        skt.setOrientation(LinearLayout.VERTICAL);
        skt.addView(tv(t("ak112_streak"), 14f, cfg2, false));
        skt.addView(tv(Nv112.streakDaysText("ak112_days", days), 24f, cfg, true));   // 269 Nova \u221E
        StreakTier tr = Nv112.tier(Nv112.streakTierDays(days));
        if (tr != null && (days > 0 || Nv112.streakInf())) { try { skt.addView(tv(getString(tr.nameRes), 14f, acc, true)); } catch (Throwable ignored) {} }   // 1.22 vc33: 0 days = no flame
        LinearLayout.LayoutParams sktl = new LinearLayout.LayoutParams(0, -2, 1f);
        sktl.leftMargin = dp(14);
        sk.addView(skt, sktl);
        try { sk.addView(Nv139Home.infoButton(this, cfg, line)); } catch (Throwable t139) {}   // 1.02 vc39 home: (¡) -> Runtutan & Pencapaian (only entry point; guest -> Tautkan dialog)
        LinearLayout.LayoutParams skl = new LinearLayout.LayoutParams(-1, -2);
        skl.setMargins(dp(18), dp(18), dp(18), 0);
        col.addView(sk, skl);

        status = tv("", 14f, fg2, false);
        status.setPadding(dp(20), dp(14), dp(20), 0);
        status.setVisibility(View.GONE);
        col.addView(status);

        reqBox = new LinearLayout(this);
        reqBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(reqBox);
        TextView lt = tv(t("ak113_friends"), 19f, fg, true);
        lt.setPadding(dp(20), dp(22), dp(20), dp(8));
        col.addView(lt);
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        listBox.setPadding(dp(18), 0, dp(18), 0);
        col.addView(listBox);
        TextView fh = tv(t("ak113_followers"), 19f, fg, true);
        fh.setPadding(dp(20), dp(22), dp(20), dp(8));
        col.addView(fh);
        folBox = new LinearLayout(this);
        folBox.setOrientation(LinearLayout.VERTICAL);
        folBox.setPadding(dp(18), 0, dp(18), 0);
        col.addView(folBox);
        TextView gh = tv(t("ak113_following"), 19f, fg, true);
        gh.setPadding(dp(20), dp(22), dp(20), dp(8));
        col.addView(gh);
        fingBox = new LinearLayout(this);
        fingBox.setOrientation(LinearLayout.VERTICAL);
        fingBox.setPadding(dp(18), 0, dp(18), 0);
        col.addView(fingBox);

        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                int top = in.getSystemWindowInsetTop(), bot = in.getSystemWindowInsetBottom();
                FrameLayout.LayoutParams bl = (FrameLayout.LayoutParams) bar.getLayoutParams();
                bl.topMargin = top; bar.setLayoutParams(bl);
                ViewGroup.LayoutParams hl = head.getLayoutParams();
                hl.height = dp(200) + top; head.setLayoutParams(hl);
                col.setPadding(0, 0, 0, bot + dp(32));
                return in;
            }
        });
        loadBanner();
        return root;
    }

    TextView round(String s) {
        TextView b = tv(s, 18f, 0xFFFFFFFF, true);
        b.setGravity(Gravity.CENTER);
        GradientDrawable g = new Nv225Gd();
        g.setShape(GradientDrawable.OVAL); g.setColor(0x66000000); g.setStroke(Math.max(1, dp(1)), 0x55FFFFFF);
        b.setBackground(g);
        return b;
    }

    View stat(String label, String value, Object unused) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(6), 0, dp(6), 0);
        l.addView(tv(label, 12.5f, fg2, false));
        TextView v = tv(value, 16f, fg, true);
        v.setSingleLine(true);
        l.addView(v);
        return l;
    }

    View addStat(LinearLayout row, String label, String value) {
        View v = stat(label, value, null);
        row.addView(v, new LinearLayout.LayoutParams(0, -2, 1f));
        return v;
    }

    void toast(String k) { Toast.makeText(this, t(k), Toast.LENGTH_SHORT).show(); }

    // 1.14 (2): loading vs failed
    boolean loading, failedOnce;
    void notReadyToast() {
        if (loading || !failedOnce) { Toast.makeText(this, t("ak114_loading"), Toast.LENGTH_SHORT).show(); return; }
        Toast.makeText(this, t("ak112_na") + Nv113.code(), Toast.LENGTH_SHORT).show();
        refresh();
    }

    // ------------------------------------------------------------------ banner
    void loadBanner() {
        releaseVideo();
        bannerBox.removeAllViews();
        File vid = Nv112.bannerVid(this), img = Nv112.bannerImg(this);
        if (vid.exists()) {
            final TextureView tx = new TextureView(this);
            tx.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
                public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) { play(tx, st); }
                public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) {}
                public boolean onSurfaceTextureDestroyed(SurfaceTexture st) { releaseVideo(); return true; }
                public void onSurfaceTextureUpdated(SurfaceTexture st) {}
            });
            bannerBox.addView(tx, new FrameLayout.LayoutParams(-1, -1));
        } else if (img.exists()) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            try { iv.setImageBitmap(BitmapFactory.decodeFile(img.getPath())); } catch (Throwable ignored) {}
            bannerBox.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        } else {
            View g = new View(this);
            g.setBackground(new Nv225Gd(GradientDrawable.Orientation.TL_BR, new int[]{Nv111.mix(acc, 0xFF000000, 0.35f), Nv111.mix(acc, 0xFFFFFFFF, 0.15f)}));
            bannerBox.addView(g, new FrameLayout.LayoutParams(-1, -1));
        }
    }

    void play(final TextureView tx, SurfaceTexture st) {
        try {
            releaseVideo();
            mp = new MediaPlayer();
            mp.setDataSource(Nv112.bannerVid(this).getPath());
            mp.setSurface(new Surface(st));
            mp.setLooping(true);
            mp.setVolume(0f, 0f);
            mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                public void onPrepared(MediaPlayer m) {
                    try {
                        float vw = m.getVideoWidth(), vh = m.getVideoHeight(), w = tx.getWidth(), h = tx.getHeight();
                        if (vw > 0 && vh > 0 && w > 0 && h > 0) {
                            float s = Math.max(w / vw, h / vh);
                            Matrix mx = new Matrix();
                            mx.setScale(vw * s / w, vh * s / h, w / 2f, h / 2f);
                            tx.setTransform(mx);
                        }
                        m.start();
                    } catch (Throwable t) { Log.w(NvCtx.TAG, "112 banner start", t); }
                }
            });
            mp.prepareAsync();
        } catch (Throwable t) { Log.w(NvCtx.TAG, "112 banner video", t); }
    }

    void releaseVideo() {
        try { if (mp != null) mp.release(); } catch (Throwable ignored) {}
        mp = null;
    }

    void bannerMenu() {
        final boolean has = Nv112.bannerVid(this).exists() || Nv112.bannerImg(this).exists();
        String[] items = has ? new String[]{t("ak112_banner_pick"), t("ak112_banner_rm")} : new String[]{t("ak112_banner_pick")};
        new AlertDialog.Builder(this).setTitle(t("ak112_banner")).setItems(items, new android.content.DialogInterface.OnClickListener() {
            public void onClick(android.content.DialogInterface d, int w) {
                if (w == 0) pick(RQ_BANNER, true);
                else { Nv112.bannerVid(Nv112Akun.this).delete(); Nv112.bannerImg(Nv112Akun.this).delete(); loadBanner(); }
            }
        }).show();
    }

    /** 1.22 vc33: profile photo = foto dari galeri / Pencapaian (White Holes, owners only) / huruf pertama nama. */
    void avatarMenu() {
        final boolean has = Nv112.avatarFile(this).exists();
        final boolean sup = Nv113.supporter();
        final boolean wh = Nv134.whOwned();
        final List<String> it = new ArrayList<String>();
        final List<Integer> act = new ArrayList<Integer>();
        it.add(t("pf134_gallery")); act.add(0);
        if (wh) { it.add(Nv134.awardOn() ? t("pf134_award_off") : t("pf134_award")); act.add(1); }
        it.add(t("pf134_initial")); act.add(2);
        if (has) { it.add(t("ak112_photo_rm")); act.add(3); }
        if (sup) { it.add(Nv113.frameOn() ? t("sec113_off") : t("sec113_wear")); act.add(4); }
        String[] items = it.toArray(new String[0]);
        new AlertDialog.Builder(this).setItems(items, new android.content.DialogInterface.OnClickListener() {
            public void onClick(android.content.DialogInterface d, int w) {
                int a = act.get(w);
                if (a == 0) { Nv134.setPhotoMode(0); pick(RQ_AVATAR, false); }
                else if (a == 1) { Nv134.setPhotoMode(Nv134.awardOn() ? 0 : 1); Nv112.avatarChanged(); avatarV.invalidate(); }
                else if (a == 2) { Nv134.setPhotoMode(2); Nv112.avatarChanged(); avatarV.invalidate(); }
                else if (a == 4) { Nv113.setFrame(!Nv113.frameOn()); avatarV.invalidate(); }
                else { Nv112.avatarFile(Nv112Akun.this).delete(); Nv112.avatarChanged(); avatarV.invalidate(); publishLater(); }
            }
        }).show();
    }

    /** System photo picker (Android 13+ / SDK ext) or the document picker; no storage permission needed. */
    void pick(int rq, boolean video) {
        Intent i;
        if (Build.VERSION.SDK_INT >= 33) {
            i = new Intent(MediaStore.ACTION_PICK_IMAGES);
            if (!video) i.setType("image/*");
        } else {
            i = new Intent(Intent.ACTION_GET_CONTENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            if (video) { i.setType("*/*"); i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "video/*"}); }
            else i.setType("image/*");
        }
        try { startActivityForResult(i, rq); }
        catch (Throwable t) {
            try {
                Intent g = new Intent(Intent.ACTION_GET_CONTENT);
                g.addCategory(Intent.CATEGORY_OPENABLE);
                g.setType(video ? "*/*" : "image/*");
                startActivityForResult(g, rq);
            } catch (Throwable t2) { toast("ak112_fail"); }
        }
    }

    @Override protected void onActivityResult(int rq, int res, Intent data) {
        super.onActivityResult(rq, res, data);
        if (res != RESULT_OK || data == null) return;
        if (rq == RQ_SCAN) { onScan(data); return; }
        final Uri u = data.getData();
        if (u == null) return;
        if (rq == RQ_AVATAR) {
            final Context c = getApplicationContext();
            Nv114.SOC.execute(new Runnable() { public void run() {
                final boolean ok = saveSquare(c, u, Nv112.avatarFile(c), 512);
                runOnUiThread(new Runnable() { public void run() {
                    if (!ok) { toast("ak112_fail"); return; }
                    Nv112.avatarChanged(); avatarV.invalidate(); publishLater();
                } });
            }});
        } else if (rq == RQ_BANNER) {
            final Context c = getApplicationContext();
            String type = null;
            try { type = getContentResolver().getType(u); } catch (Throwable ignored) {}
            final boolean isVideo = type != null && type.startsWith("video");
            Nv114.SOC.execute(new Runnable() { public void run() {
                final int r = isVideo ? saveVideo(c, u) : (saveBannerImage(c, u) ? 0 : -1);
                runOnUiThread(new Runnable() { public void run() {
                    if (r == 1) toast("ak112_long"); else if (r < 0) toast("ak112_fail"); else loadBanner();
                } });
            }});
        }
    }

    static Bitmap decode(Context c, Uri u, int maxSide) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        InputStream in = c.getContentResolver().openInputStream(u);
        try { BitmapFactory.decodeStream(in, null, o); } finally { in.close(); }
        int s = 1;
        while (Math.max(o.outWidth, o.outHeight) / (s * 2) >= maxSide) s *= 2;
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = s;
        in = c.getContentResolver().openInputStream(u);
        try { return BitmapFactory.decodeStream(in, null, o2); } finally { in.close(); }
    }

    static boolean saveSquare(Context c, Uri u, File out, int px) {
        try {
            Bitmap b = decode(c, u, px);
            if (b == null) return false;
            int side = Math.min(b.getWidth(), b.getHeight());
            Bitmap sq = Bitmap.createBitmap(b, (b.getWidth() - side) / 2, (b.getHeight() - side) / 2, side, side);
            Bitmap sc = Bitmap.createScaledBitmap(sq, Math.min(px, side), Math.min(px, side), true);
            return write(sc, out);
        } catch (Throwable t) { Log.w(NvCtx.TAG, "112 avatar save", t); return false; }
    }

    static boolean saveBannerImage(Context c, Uri u) {
        try {
            Bitmap b = decode(c, u, 1440);
            if (b == null) return false;
            if (!write(b, Nv112.bannerImg(c))) return false;
            Nv112.bannerVid(c).delete();
            return true;
        } catch (Throwable t) { Log.w(NvCtx.TAG, "112 banner save", t); return false; }
    }

    static boolean write(Bitmap b, File out) throws Exception {
        File tmp = new File(out.getPath() + ".tmp");
        OutputStream o = new FileOutputStream(tmp);
        try { b.compress(Bitmap.CompressFormat.JPEG, 88, o); } finally { o.close(); }
        return tmp.renameTo(out);
    }

    /** 0 ok, 1 too long (> 7.3 s), -1 error. */
    static int saveVideo(Context c, Uri u) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(c, u);
            String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            long ms = d == null ? -1 : Long.parseLong(d);
            if (ms <= 0) return -1;
            if (ms > 7350) return 1;
        } catch (Throwable t) { Log.w(NvCtx.TAG, "112 video meta", t); return -1; }
        finally { try { r.release(); } catch (Throwable ignored) {} }
        File out = Nv112.bannerVid(c), tmp = new File(out.getPath() + ".tmp");
        try {
            InputStream in = c.getContentResolver().openInputStream(u);
            OutputStream o = new FileOutputStream(tmp);
            long total = 0;
            try {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) {
                    total += n;
                    if (total > 80L * 1024 * 1024) throw new Exception("too big");
                    o.write(buf, 0, n);
                }
            } finally { in.close(); o.close(); }
            if (!tmp.renameTo(out)) return -1;
            Nv112.bannerImg(c).delete();
            return 0;
        } catch (Throwable t) { tmp.delete(); Log.w(NvCtx.TAG, "112 video copy", t); return -1; }
    }

    // ------------------------------------------------------------------ follow (1.13 item 7)
    void notReady() {
        ready = false; loading = false; failedOnce = true;
        status.setText(t("ak112_na") + Nv113.code());
        status.setVisibility(View.VISIBLE);
        friendsN.setText("–"); followersN.setText("–");
    }

    void publishLater() {
        final Context c = getApplicationContext();
        Nv114.SOC.execute(new Runnable() { public void run() {
            try { Nv112Friends.publish(c); } catch (Throwable t) { Nv112Friends.log("publish", t); }
        }});
    }

    void refresh() {
        final Context c = getApplicationContext();
        if (loading) return;
        loading = true;
        if (!ready) {
            status.setText(t("ak114_loading"));
            status.setVisibility(View.VISIBLE);
            friendsN.setText("…"); followersN.setText("…");
        }
        Nv114.SOC.execute(new Runnable() { public void run() {
            boolean okName = true;
            Nv113Social.Graph g = null;
            Throwable err = null;
            Nv114.resetWhy();
            try {
                okName = Nv112Friends.publish(c);
                g = Nv113Social.graph();
                try { Nv153Acct.tick(false); } catch (Throwable ignored) {}   // 1.23 r2 acct: public followed artists / bio retry
            } catch (Throwable t) {
                err = t; Nv112Friends.log("refresh", t);
                if (!(t instanceof Nv112Friends.NotReady)) Nv114.why(Nv114.exName(t));
            }
            if (err == null && g == null) Nv114.why("graph");
            final boolean fOk = okName;
            final Nv113Social.Graph fg0 = g;
            final boolean failed = err != null || g == null;
            runOnUiThread(new Runnable() { public void run() {
                loading = false;
                if (isFinishing()) return;
                if (failed) { notReady(); return; }
                ready = true;
                graph = fg0;
                avatarV.invalidate();
                status.setVisibility(fOk ? View.GONE : View.VISIBLE);
                if (!fOk) status.setText(t("ak112_taken"));
                showAll();
            } });
            if (!failed) {
                // supporter check runs separately and never holds the friends UI back
                Nv114.SOC.execute(new Runnable() { public void run() {
                    try {
                        if (Nv113.checkSupporter(false)) runOnUiThread(new Runnable() { public void run() { if (!isFinishing() && avatarV != null) avatarV.invalidate(); } });
                    } catch (Throwable ignored) {}
                }});
            }
        }});
    }

    void showAll() {
        Nv113Social.Graph g = graph;
        if (g == null) return;
        followersN.setText(String.valueOf(g.followers.size()));
        friendsN.setText(String.valueOf(g.following.size()));
        // requests (Mode Privat)
        reqBox.removeAllViews();
        if (!g.requests.isEmpty()) {
            TextView h = tv(t("ak113_reqs"), 19f, fg, true);
            h.setPadding(dp(20), dp(22), dp(20), dp(8));
            reqBox.addView(h);
            for (final Nv113Social.Edge e : g.requests) {
                LinearLayout r = row(e.id, e.name);
                r.addView(small(t("ak112_accept"), true, new Runnable() { public void run() { act(new Job() { public boolean run() throws Exception { return Nv113Social.approve(e); } }); } }));
                LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-2, -2); dl.leftMargin = dp(8);
                r.addView(small(t("ak112_decline"), false, new Runnable() { public void run() { act(new Job() { public boolean run() throws Exception { return Nv113Social.declineReq(e); } }); } }), dl);
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
                rl.setMargins(dp(18), 0, dp(18), dp(8));
                reqBox.addView(r, rl);
            }
        }
        fill(listBox, g.mutual(), 0);
        List<Nv113Social.Edge> fo = new ArrayList<Nv113Social.Edge>();
        for (Nv113Social.Edge e : g.followers) if (!g.fi.contains(e.id)) fo.add(e);
        fill(folBox, fo, 1);
        List<Nv113Social.Edge> fi = new ArrayList<Nv113Social.Edge>();
        for (Nv113Social.Edge e : g.following) if (!g.fo.contains(e.id)) fi.add(e);
        fill(fingBox, fi, 2);
    }

    /** kind 0 = mutual (teman), 1 = follower I don't follow back, 2 = I follow, not back. */
    void fill(LinearLayout box, List<Nv113Social.Edge> l, final int kind) {
        box.removeAllViews();
        if (l.isEmpty()) { box.addView(tv(kind == 0 ? t("ak112_none") : t("ak113_none"), 14f, fg2, false)); return; }
        for (final Nv113Social.Edge e : l) {
            LinearLayout r = row(e.id, e.name);
            if (kind == 0) r.addView(small("\u2709", false, new Runnable() { public void run() { Nv113ChatAct.open(Nv112Akun.this, e.id, e.name); } }));
            if (kind == 1) r.addView(small(t("ak113_back"), true, new Runnable() { public void run() { follow(e.id); } }));
            if (kind == 2) r.addView(small(t("ak113_following"), false, new Runnable() { public void run() { menu(e, kind); } }));
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { showProfile(e.id); } });
            r.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) { menu(e, kind); return true; } });
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
            rl.bottomMargin = dp(8);
            box.addView(r, rl);
        }
    }

    TextView small(String s, boolean filled, final Runnable r) {
        TextView b = button(s, filled);
        b.setTextSize(13.5f);
        b.setPadding(dp(12), dp(7), dp(12), dp(7));
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); } });
        return b;
    }

    void menu(final Nv113Social.Edge e, int kind) {
        final List<String> labels = new ArrayList<String>();
        final List<Runnable> acts = new ArrayList<Runnable>();
        final Nv113Social.Graph g = graph;
        if (g != null && g.isMutual(e.id)) { labels.add(t("ak113_msg")); acts.add(new Runnable() { public void run() { Nv113ChatAct.open(Nv112Akun.this, e.id, e.name); } }); }
        if (g != null && g.fi.contains(e.id)) { labels.add(t("ak113_unfollow")); acts.add(new Runnable() { public void run() { act(new Job() { public boolean run() throws Exception { return Nv113Social.unfollow(e.id); } }); } }); }
        if (g != null && g.fo.contains(e.id)) { labels.add(t("ak113_rmfollower")); acts.add(new Runnable() { public void run() { act(new Job() { public boolean run() throws Exception { return Nv113Social.removeFollower(e.id); } }); } }); }
        labels.add(t("ak113_block")); acts.add(new Runnable() { public void run() { act(new Job() { public boolean run() throws Exception { return Nv113Social.block(e.id, e.name); } }); } });
        new AlertDialog.Builder(this).setTitle(e.name).setItems(labels.toArray(new String[0]), new android.content.DialogInterface.OnClickListener() {
            public void onClick(android.content.DialogInterface d, int w) { acts.get(w).run(); }
        }).show();
    }

    interface Job { boolean run() throws Exception; }

    void act(final Job j) {
        Nv114.SOC.execute(new Runnable() { public void run() {
            boolean ok;
            try { ok = j.run(); } catch (Throwable t) { ok = false; Nv112Friends.log("act", t); }
            final boolean fOk = ok;
            runOnUiThread(new Runnable() { public void run() { if (!fOk) Toast.makeText(Nv112Akun.this, t("ak112_fail") + Nv113.code(), Toast.LENGTH_SHORT).show(); refresh(); } });
        }});
    }

    void follow(final String id) {
        if (Nv137Guest.block(this, Nv137Guest.friends())) return;   // 1.00 vc37 guest
        Nv114.SOC.execute(new Runnable() { public void run() {
            int r;
            try { r = Nv113Social.follow(id); } catch (Throwable t) { r = -1; Nv112Friends.log("follow", t); }
            final int fr = r;
            runOnUiThread(new Runnable() { public void run() { result(fr); refresh(); } });
        }});
    }

    LinearLayout row(String id, String name) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(12), dp(10), dp(12), dp(10));
        r.setBackground(box(card, 16, line));
        Nv112.Round face = new Nv112.Round(this, false);
        face.forName = name == null ? "?" : name;
        face.setTag("face");
        r.addView(face, new LinearLayout.LayoutParams(dp(42), dp(42)));
        TextView n = tv(name == null ? "?" : Nv153AcctPure.cut(name, Nv153AcctPure.NAME_MAX), 16f, cfg, true);   // 1.23 r2 acct
        n.setSingleLine(true);
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(0, -2, 1f);
        nl.leftMargin = dp(12);
        r.addView(n, nl);
        loadFace(id, face);
        return r;
    }

    void loadFace(final String id, final Nv112.Round f) {
        Nv113Social.Prof cp = Nv113Social.cached(id);
        if (cp != null) { f.bmp = cp.bmp(); f.gold = "gold".equals(cp.frame); f.online = cp.online(); return; }
        Nv114.SOC.execute(new Runnable() { public void run() {
            try {
                final Nv113Social.Prof p = Nv113Social.prof(id);
                if (p == null) return;
                final Bitmap b = p.bmp();
                runOnUiThread(new Runnable() { public void run() { f.bmp = b; f.gold = "gold".equals(p.frame); f.online = p.online(); f.invalidate(); } });
            } catch (Throwable ignored) {}
        }});
    }

    // 1.23 r2 acct (task 16): own bio under the ID (Google accounts), tap = edit. Shown exactly as typed.
    TextView bioV;
    View bioRow() {
        bioV = new TextView(this);
        bioV.setTextSize(15f);
        bioV.setPadding(dp(20), dp(8), dp(20), 0);
        bioV.setMaxLines(4);
        fillBio();
        bioV.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            Nv153Acct.editBio(Nv112Akun.this, new Runnable() { public void run() { fillBio(); } });
        }});
        if (Nv153Acct.bio().length() == 0) {   // first open on a new phone: bio from the server profile
            Nv114.SOC.execute(new Runnable() { public void run() {
                try { Nv153Acct.ensureBio(Nv112Friends.me()); } catch (Throwable ignored) {}
                runOnUiThread(new Runnable() { public void run() { if (!isFinishing()) fillBio(); } });
            }});
        }
        return bioV;
    }
    void fillBio() {
        if (bioV == null) return;
        String b = Nv153Acct.bio();
        if (b.length() > 0) { bioV.setText(b); bioV.setTextColor(fg); bioV.setTypeface(Typeface.DEFAULT); }
        else { bioV.setText(t("acct153_bio_add")); bioV.setTextColor(acc); bioV.setTypeface(Typeface.DEFAULT_BOLD); }
    }

    /** 1.23 r2 acct (task 14): full profile page (Nv153AcctProf) instead of the small dialog. */
    void showProfile(final String id) {
        try { Nv153AcctProf.open(this, id, null); return; } catch (Throwable t) { Nv112Friends.log("prof153", t); }
        Nv114.SOC.execute(new Runnable() { public void run() {
            Nv113Social.Prof p = null;
            try { p = Nv113Social.prof(id); } catch (Throwable t) { Nv112Friends.log("prof", t); }
            final Nv113Social.Prof fp = p;
            runOnUiThread(new Runnable() { public void run() { if (fp == null) toast("ak112_notfound"); else profileDialog(fp); } });
        }});
    }

    void profileDialog(final Nv113Social.Prof p) {
        final Nv113Social.Graph g = graph;
        String me = null;
        try { me = NvFb.p().getString("user_id", NvFb.p().getString("uid", null)); } catch (Throwable ignored) {}
        boolean iFollow = g != null && g.fi.contains(p.id), followsMe = g != null && g.fo.contains(p.id);
        boolean canSee = !p.priv || iFollow;
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setPadding(dp(20), dp(18), dp(20), dp(4));
        Nv112.Round f = new Nv112.Round(this, true);
        f.forName = p.name == null ? "?" : p.name;
        f.bmp = p.bmp(); f.gold = "gold".equals(p.frame); f.online = canSee && p.online();
        l.addView(f, new LinearLayout.LayoutParams(f.gold ? dp(200) : dp(110), f.gold ? dp(146) : dp(110)));
        TextView n = new TextView(this); n.setText(f.forName); n.setTextSize(20f); n.setTypeface(Typeface.DEFAULT_BOLD); n.setGravity(Gravity.CENTER);
        n.setPadding(0, dp(10), 0, dp(4));
        l.addView(n);
        StringBuilder sb = new StringBuilder();
        if (canSee) {
            if (p.joined > 0) sb.append(t("ak112_joined")).append(": ").append(DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(p.joined))).append('\n');
            if (p.streak > 0 || Nv112.streakInfProfile(p.id, p.nid)) sb.append(t("ak112_streak")).append(": ")
                    .append(Nv112.streakInfProfile(p.id, p.nid) ? Nv105T.t("ak112_days").replaceAll("%d", "\u221E") : Nv105T.f("ak112_days", p.streak)).append('\n');   // 269 profil Nova \u221E
            if (p.online()) sb.append(p.playing != null && p.playing.length() > 0 ? Nv105T.f("ch113_playing", p.playing) : t("ch113_online"));
        } else sb.append(t("ak113_private"));
        TextView d = new TextView(this); d.setText(sb.toString().trim()); d.setGravity(Gravity.CENTER);
        l.addView(d);
        AlertDialog.Builder bd = new AlertDialog.Builder(this).setView(l).setNegativeButton(t("ak112_ok"), null);
        boolean self = me != null && me.equals(p.id);
        if (!self) {
            if (!iFollow) bd.setPositiveButton(followsMe ? t("ak113_back") : t("ak113_follow"), new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface di, int w) { follow(p.id); }
            });
            else if (g != null && g.isMutual(p.id)) bd.setPositiveButton(t("ak113_msg"), new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface di, int w) { Nv113ChatAct.open(Nv112Akun.this, p.id, p.name); }
            });
            final Nv113Social.Edge e = new Nv113Social.Edge(); e.id = p.id; e.name = p.name;
            bd.setNeutralButton("\u22EF", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface di, int w) { menu(e, 0); }
            });
        }
        bd.show();
    }

    void addFriend() {
        if (Nv137Guest.block(this, Nv137Guest.friends())) return;   // 1.00 vc37 guest
        if (!ready) { notReadyToast(); return; }
        final EditText e = new EditText(this);
        e.setHint(t("ak112_user"));
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);   // digits, "∞" or "inf"
        FrameLayout w = new FrameLayout(this);
        w.setPadding(dp(20), dp(8), dp(20), 0);
        w.addView(e);
        new AlertDialog.Builder(this).setTitle(t("ak113_find")).setView(w)
                .setNegativeButton(t("ak112_cancel"), null)
                .setPositiveButton(t("ak112_find"), new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int which) {
                        final String q = e.getText().toString().trim();
                        if (q.length() == 0) return;
                        Nv114.SOC.execute(new Runnable() { public void run() {
                            String id = null;
                            try { id = Nv122Id.find(q); } catch (Throwable t) { Nv112Friends.log("find", t); }
                            final String fid = id;
                            runOnUiThread(new Runnable() { public void run() { if (fid == null) toast("ak112_notfound"); else showProfile(fid); } });
                        }});
                    }
                }).show();
    }

    void result(int r) {
        switch (r) {
            case 0: toast("ak113_followed"); break;
            case 1: toast("ak113_reqsent"); break;
            case 2: toast("ak112_self"); break;
            case 3: toast("ak113_cant"); break;
            default: Toast.makeText(this, t("ak112_fail") + Nv113.code(), Toast.LENGTH_SHORT).show(); break;
        }
    }

    void showQr() {
        if (Nv137Guest.block(this, Nv137Guest.friends())) return;   // 1.00 vc37 guest
        if (!ready) { notReadyToast(); return; }
        final Context c = getApplicationContext();
        Nv114.SOC.execute(new Runnable() { public void run() {
            String me = null;
            try { me = Nv112Friends.me(); } catch (Throwable t) { Nv112Friends.log("qr", t); }
            final Bitmap b = me == null ? null : Nv112Qr.bitmap(Nv112Friends.qrText(me), 720, 0xFF000000, 0xFFFFFFFF);
            runOnUiThread(new Runnable() { public void run() {
                if (b == null) { toast("ak112_fail"); return; }
                LinearLayout l = new LinearLayout(Nv112Akun.this);
                l.setOrientation(LinearLayout.VERTICAL);
                l.setGravity(Gravity.CENTER_HORIZONTAL);
                l.setPadding(dp(20), dp(16), dp(20), 0);
                ImageView iv = new ImageView(Nv112Akun.this);
                iv.setImageBitmap(b);
                iv.setAdjustViewBounds(true);
                l.addView(iv, new LinearLayout.LayoutParams(dp(240), dp(240)));
                TextView n = new TextView(Nv112Akun.this);
                n.setText(Nv112.name());
                n.setTextSize(18f); n.setTypeface(Typeface.DEFAULT_BOLD); n.setGravity(Gravity.CENTER);
                n.setPadding(0, dp(10), 0, dp(4));
                l.addView(n);
                TextView d = new TextView(Nv112Akun.this);
                d.setText(t("ak112_qr_d")); d.setGravity(Gravity.CENTER);
                l.addView(d);
                new AlertDialog.Builder(Nv112Akun.this).setTitle(t("ak112_qr")).setView(l)
                        .setNegativeButton(t("ak112_ok"), null)
                        .setPositiveButton(t("ak112_scan"), new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface di, int w) { scan(); }
                        }).show();
            } });
        }});
    }

    void scan() {
        if (Nv137Guest.block(this, Nv137Guest.friends())) return;   // 1.00 vc37 guest
        if (!ready) { notReadyToast(); return; }
        try {
            Intent i = new Intent("com.google.zxing.client.android.SCAN");
            i.setClassName(this, "com.journeyapps.barcodescanner.CaptureActivity");
            i.putExtra("SCAN_FORMATS", "QR_CODE");
            i.putExtra("BEEP_ENABLED", false);
            startActivityForResult(i, RQ_SCAN);
        } catch (Throwable t) { Log.w(NvCtx.TAG, "112 scan", t); toast("ak112_fail"); }
    }

    void onScan(Intent data) {
        String s = data.getStringExtra("SCAN_RESULT");
        if (s == null && data.getExtras() != null) {
            for (String k : data.getExtras().keySet()) {
                Object o = data.getExtras().get(k);
                if (o instanceof String && ((String) o).startsWith("novarion://")) { s = (String) o; break; }
            }
        }
        final String id = Nv112Friends.fromQr(s);
        if (id == null) { toast("ak112_bad_qr"); return; }
        showProfile(id);
    }

    @Override protected void onDestroy() { releaseVideo(); super.onDestroy(); }
    @Override protected void onPause() { super.onPause(); try { if (mp != null && mp.isPlaying()) mp.pause(); } catch (Throwable ignored) {} }
    @Override protected void onResume() { super.onResume(); try { if (mp != null) mp.start(); } catch (Throwable ignored) {} }

    // ------------------------------------------------------------------ streak flame
    static final class FlameV extends View {
        final StreakTier tier;
        FlameV(Context c, StreakTier t) { super(c); tier = t; }
        @Override protected void onDraw(Canvas c) {
            if (tier == null) return;
            try { Nv110Flame.draw(c, getWidth(), getHeight(), tier, true, 0f); } catch (Throwable ignored) {}   // 1.22 vc33: same flame animation everywhere
            // r19-perf: was every vsync; the pack crossfades at its own fps
            // and every other flame surface runs 50-66 ms (Efisien half).
            if (isShown()) postInvalidateDelayed(Nv157Mode.frameDelay(50));
        }
    }
}
