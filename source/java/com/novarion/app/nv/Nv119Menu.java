package com.novarion.app.nv;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.media3.common.PlaybackParameters;
import androidx.media3.exoplayer.ExoPlayerImpl;
import androidx.media3.exoplayer.offline.Download;
import androidx.media3.exoplayer.offline.DownloadService;
import com.metrolist.music.MainActivity;
import com.metrolist.music.db.MusicDatabase;
import com.metrolist.music.db.entities.PlaylistEntity;
import com.metrolist.music.db.entities.PlaylistSongMap;
import com.metrolist.music.db.entities.Song;
import com.metrolist.music.db.entities.SongEntity;
import com.metrolist.music.models.MediaMetadata;
import com.metrolist.music.playback.DownloadUtil;
import com.metrolist.music.playback.MusicService;
import com.metrolist.music.ui.component.BottomSheetState;
import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;

/**
 * NovarioN 1.19 (task 8): new player ⋮ sheet (Nova's mockup fb119-8-menu-mockup.jpg).
 * Header (cover, title, collapse) + transport pill, then 3 tabs: Details / Equalizer / Sound style.
 * Nothing appears twice ("Jangan ada yang double"): Start radio, Share song card, View artist, System equalizer and
 * Pin to speed dial are gone; Equalizer only as tab; Tempo & Pitch only in Sound style.
 */
public final class Nv119Menu {
    private Nv119Menu() {}

    static final String TAG = "Nv119Menu";
    // 210 palette follows the PLAYING SONG's cover (Nova: bukan tema
    // aplikasi, jangan ungu). Defaults only until first open() reads the
    // player palette; applySongPalette() re-derives every surface.
    static int BG_TOP = 0xFF221846, BG_BOT = 0xFF130D2C, CARD = 0xFF2C2258,
            SUB = 0xFFC9C0EC, ACC = 0xFF8B5CF6, PILL = 0xFF34296A,
            SHEET2 = 0xFF1A1238, OFF = 0xFF5A5185, SEEK_BG = 0xFF6A60A0,
            STYLE_ON = 0xFF4A35A0, ACC_HI = 0xFFC4A8FF;
    static final int CARD_LINE = 0x33FFFFFF, TXT = 0xFFFFFFFF, ACC_ON = 0xFFFFFFFF;

    static int mixBlack(int c, float keep) {
        return Color.rgb((int) (Color.red(c) * keep), (int) (Color.green(c) * keep),
                (int) (Color.blue(c) * keep));
    }
    /** 210: derive the whole sheet palette from the current song cover. */
    static void applySongPalette() {
        try {
            Nv145PlView v = Nv145Pl.view();
            if (v == null) return;
            int a = v.gamA, b = v.gamB, tint = v.gamTint;
            BG_TOP = mixBlack(a, 0.34f);
            BG_BOT = mixBlack(a, 0.16f);
            CARD = mixBlack(a, 0.42f);
            PILL = mixBlack(a, 0.50f);
            SHEET2 = mixBlack(a, 0.26f);
            STYLE_ON = mixBlack(a, 0.62f);
            OFF = mixBlack(tint, 0.45f);
            SEEK_BG = mixBlack(tint, 0.55f);
            SUB = tint;
            ACC = a;
            ACC_HI = b;
        } catch (Throwable t) { Log.w(TAG, "song palette", t); }
    }

    static {
        Nv105T.p("pm119_details", "Details", "Detail", "Détails", "Részletek", "詳細", "詳細資料");
        Nv105T.p("pm119_eq", "Equalizer", "Equalizer", "Égaliseur", "Hangszínszabályzó", "イコライザー", "等化器");
        Nv105T.p("pm119_style", "Sound style", "Gaya suara", "Style sonore", "Hangstílus", "サウンドスタイル", "聲音風格");
        Nv105T.p("pm119_info", "View the song's details", "Lihat detail lagu", "Voir les détails du titre", "A dal részletei", "曲の詳細を見る", "查看歌曲詳細資料");
        Nv105T.p("pm119_lt", "Listen Together", "Dengar Bersama", "Écouter ensemble", "Közös hallgatás", "一緒に聴く", "一起聽");
        Nv105T.p("pm119_amb", "Ambient mode", "Mode ambient", "Mode ambiance", "Ambient mód", "アンビエントモード", "氛圍模式");
        Nv105T.p("pm119_amb_s", "A calm full-screen view of what is playing", "Tampilan layar penuh yang tenang dari lagu yang diputar",
                "Une vue plein écran apaisante de ce qui joue", "Nyugodt teljes képernyős nézet arról, ami szól", "再生中の曲を落ち着いた全画面で表示", "以寧靜的全螢幕顯示正在播放的內容");
        Nv105T.p("pm119_vol", "Volume", "Volume", "Volume", "Hangerő", "音量", "音量");
        Nv105T.p("pm119_addpl", "Add to playlist", "Tambahkan ke playlist", "Ajouter à une playlist", "Hozzáadás lejátszási listához", "プレイリストに追加", "加入播放清單");
        Nv105T.p("pm119_copy", "Copy link", "Salin tautan", "Copier le lien", "Link másolása", "リンクをコピー", "複製連結");
        Nv105T.p("pm119_copied", "Link copied", "Tautan disalin", "Lien copié", "Link kimásolva", "リンクをコピーしました", "已複製連結");
        Nv105T.p("pm119_album", "View album", "Lihat album", "Voir l'album", "Album megtekintése", "アルバムを表示", "查看專輯");
        Nv105T.p("pm119_lib_add", "Add to library", "Tambahkan ke perpustakaan", "Ajouter à la bibliothèque", "Hozzáadás a könyvtárhoz", "ライブラリに追加", "加入音樂庫");
        Nv105T.p("pm119_lib_rm", "Remove from library", "Hapus dari perpustakaan", "Retirer de la bibliothèque", "Eltávolítás a könyvtárból", "ライブラリから削除", "從音樂庫移除");
        Nv105T.p("pm119_dl", "Download", "Unduh", "Télécharger", "Letöltés", "ダウンロード", "下載");
        Nv105T.p("pm119_dl_rm", "Remove download", "Hapus unduhan", "Supprimer le téléchargement", "Letöltés törlése", "ダウンロードを削除", "移除下載");
        Nv105T.p("pm119_dl_go", "Downloading…", "Mengunduh…", "Téléchargement…", "Letöltés…", "ダウンロード中…", "正在下載…");
        Nv105T.p("pm119_eq_t", "NovarioN Sound", "NovarioN Sound", "NovarioN Sound", "NovarioN Sound", "NovarioN Sound", "NovarioN Sound");
        Nv105T.p("pm119_eq_s", "Sound volume, bass and the 10-band equalizer with presets",
                "Volume suara, bass dan equalizer 10 band dengan preset", "Volume, basses et égaliseur 10 bandes avec préréglages",
                "Hangerő, mély hangok és 10 sávos hangszínszabályzó előbeállításokkal", "音量・低音・プリセット付き10バンドイコライザー", "音量、低音與附預設的 10 段等化器");
        Nv105T.p("pm119_eq_open", "Open the equalizer", "Buka equalizer", "Ouvrir l'égaliseur", "Hangszínszabályzó megnyitása", "イコライザーを開く", "開啟等化器");
        Nv105T.p("pm119_tempo", "Tempo", "Tempo", "Tempo", "Tempó", "テンポ", "速度");
        Nv105T.p("pm119_pitch", "Pitch", "Nada", "Hauteur", "Hangmagasság", "ピッチ", "音高");
        Nv105T.p("pm119_reset", "Reset", "Atur ulang", "Réinitialiser", "Visszaállítás", "リセット", "重設");
        Nv105T.p("pm119_newpl", "New playlist", "Playlist baru", "Nouvelle playlist", "Új lejátszási lista", "新しいプレイリスト", "新增播放清單");
        Nv105T.p("pm119_added", "Added to \"%1$s\"", "Ditambahkan ke \"%1$s\"", "Ajouté à « %1$s »", "Hozzáadva: „%1$s”", "「%1$s」に追加しました", "已加入「%1$s」");
        Nv105T.p("pm119_noact", "Open the app screen first", "Buka layar aplikasi dulu", "Ouvrez d'abord l'écran de l'application", "Először nyisd meg az alkalmazást", "先にアプリ画面を開いてください", "請先開啟應用程式畫面");
        Nv105T.p("pm119_tap_exit", "Tap to exit", "Ketuk untuk keluar", "Touchez pour quitter", "Koppints a kilépéshez", "タップして終了", "輕觸以退出");
        Nv105T.p("pm119_cancel", "Cancel", "Batal", "Annuler", "Mégse", "キャンセル", "取消");
        Nv105T.p("pm119_create", "Create", "Buat", "Créer", "Létrehozás", "作成", "建立");
    }

    // Sound style cards: English titles + subtexts exactly as Nova wrote them (names are kept in every language).
    static final String[] ST_T = {"Normal", "Nightcore", "Daycore", "Lo-fi", "3D", "Concert", "Bass Boosted", "Next Room", "Vinyl", "Vocal Boost"};
    static final String[] ST_S = {"The song as it is", "Much faster and higher, 1.4x", "Much slower and deeper, 0.8x",
            "Warm and mellow, a little slower, with a light echo", "The sound circles around your head. Best with headphones",
            "The echo of a big hall", "Heavy, punchy low-end that shakes", "Muffled and distant, like playing from another room",
            "Warm retro tone with a soft classic crackle", "Crisp and clear singing, softer background music"};
    static final float[] ST_SPEED = {1f, 1.4f, 0.8f, 0.93f, 1f, 1f, 1f, 1f, 1f, 1f};

    static String t(String k) { return Nv105T.t(k); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    static SharedPreferences sp() { return NvCtx.prefs(); }

    // ------------------------------------------------------------------ playback parameters (tempo / pitch / style speed)
    public static float tempo() { try { return Math.max(0.3f, Math.min(3f, sp().getFloat("fx119_tempo", 1f))); } catch (Throwable t) { return 1f; } }
    public static int semis() { try { return Math.max(-7, Math.min(7, sp().getInt("fx119_semi", 0))); } catch (Throwable t) { return 0; } }

    static ExoPlayerImpl player() {
        try {
            Object s = NvSound.service;
            if (s instanceof MusicService && ((MusicService) s).player != null) return ((MusicService) s).player;
        } catch (Throwable ignored) {}
        try { return Nv109.player(); } catch (Throwable t) { return null; }
    }

    static MusicService service() {
        Object s = NvSound.service;
        if (s instanceof MusicService) return (MusicService) s;
        try {
            Activity a = NvCtx.activity();
            if (a instanceof MainActivity && ((MainActivity) a).playerConnection != null) return ((MainActivity) a).playerConnection.service;
        } catch (Throwable ignored) {}
        return null;
    }

    // 1.23 r14 (worker I): last DSP excess pitch applied, for the recovery flush below.
    static volatile float lastPitchQ = 1f;

    /**
     * Must run on the main thread. Applies tempo x style speed, pitch semitones x style pitch.
     * 1.23 r14: the pitch/speed ratio sent to the player is clamped to a device-safe band and the
     * excess pitch shift runs in Nv119Fx DSP (Nv165PitchPure) — Nada -5..-7 (ratio 0.749..0.667)
     * killed audio and latched silent until relogin; -4 (0.794) worked. Returning Nada to normal
     * from the DSP range flushes the sink once (seek to current position) so sound recovers
     * immediately, no relogin/restart. Speed and in-band pitch are exactly as before.
     */
    public static void applyParams() {
        try {
            ExoPlayerImpl p = player();
            if (p == null) return;
            int st = Nv119Fx.style();
            float k = st >= 0 && st < ST_SPEED.length ? ST_SPEED[st] : 1f;
            // 1.11 vc48: bit-perfect USB DAC -> no tempo / pitch / style speed (settings kept)
            Nv165PitchPure.Map m = Nv148Bp.bypass() ? Nv165PitchPure.bypass()
                    : Nv165PitchPure.map(tempo(), semis(), k);
            float prevQ = lastPitchQ;
            lastPitchQ = m.q;
            Nv119Fx.setPitchQ(m.q);
            PlaybackParameters cur = p.getPlaybackParameters();
            boolean same = cur != null && Math.abs(cur.speed - m.speed) < 0.001f && Math.abs(cur.pitch - m.pitch) < 0.001f;
            if (!same) p.setPlaybackParameters(new PlaybackParameters(m.speed, m.pitch));
            if (Nv165PitchPure.needsRecoveryFlush(prevQ, m.q) && p.isPlaying()) {
                long pos = p.getCurrentPosition();
                if (pos > 0) p.seekTo(pos);   // flush sink/Sonic/AudioTrack: un-latch silent audio
            }
        } catch (Throwable t) { Log.w(TAG, "params", t); }
    }

    // ------------------------------------------------------------------ open
    static volatile Dialog dlg;
    static volatile WeakReference<Object> NAVC = new WeakReference<Object>(null);

    static void noteNav(Object ctl) { if (ctl != null) NAVC = new WeakReference<Object>(ctl); }

    static boolean nav(String route) {
        try {
            Object c = NAVC.get();
            if (c instanceof androidx.navigation.internal.NavControllerImpl) {
                ((androidx.navigation.internal.NavControllerImpl) c).navigate$navigation_runtime_release(route, null);
                return true;
            }
        } catch (Throwable t) { Log.w(TAG, "nav " + route, t); }
        return false;
    }

    /** Hook in the player ⋮ button (QueueKt lambda 31). true = shown here, the old Compose PlayerMenu is skipped. */
    public static boolean open(Object md0, Object sheet, Object page, Object menuState) {
        applySongPalette();   // 210 song colours, not app theme
        try {
            Activity a = NvCtx.activity();
            if (a == null || !(md0 instanceof MediaMetadata)) return false;
            show(a, (MediaMetadata) md0, sheet, page);
            return true;
        } catch (Throwable t) { Log.w(TAG, "open", t); return false; }
    }

    static TextView tv(Context c, String s, float sz, int col, boolean bold) {
        TextView v = new TextView(c);
        v.setText(s); v.setTextSize(sz); v.setTextColor(col);
        v.setShadowLayer(dp(c, 2.5f), 0, 0, 0xCC000000);   // 211 black edge, readable on bright song themes
        if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        return v;
    }

    static GradientDrawable box(int col, float r, int stroke, Context c) {
        GradientDrawable g = new Nv225Gd();
        g.setColor(col); g.setCornerRadius(r);
        if (stroke != 0) g.setStroke(Math.max(1, dp(c, 1)), stroke);
        return g;
    }

    static void round(View v, final float r) {
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline o) { o.setRoundRect(0, 0, view.getWidth(), view.getHeight(), r); }
        });
        v.setClipToOutline(true);
    }

    static void show(final Activity a, final MediaMetadata md, final Object sheet, final Object page) {
        try { if (dlg != null) dlg.dismiss(); } catch (Throwable ignored) {}
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dlg = d;
        final LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{BG_TOP, BG_BOT});
        float r28 = dp(a, 28);
        bg.setCornerRadii(new float[]{r28, r28, r28, r28, 0, 0, 0, 0});
        root.setBackground(bg);
        int pad = dp(a, 16);
        root.setPadding(pad, dp(a, 10), pad, dp(a, 12));

        // drag handle
        View handle = new View(a);
        handle.setBackground(box(0x66FFFFFF, dp(a, 3), 0, a));
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(dp(a, 40), dp(a, 5));
        hl.gravity = Gravity.CENTER_HORIZONTAL; hl.bottomMargin = dp(a, 12);
        root.addView(handle, hl);

        // header: cover + title/artist + collapse
        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView cover = new ImageView(a);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.setBackground(box(CARD, dp(a, 12), 0, a));
        round(cover, dp(a, 12));
        try { NvUtil.image(cover, md.thumbnailUrl, 240); } catch (Throwable ignored) {}
        head.addView(cover, new LinearLayout.LayoutParams(dp(a, 58), dp(a, 58)));
        LinearLayout tt = new LinearLayout(a);
        tt.setOrientation(LinearLayout.VERTICAL);
        tt.setPadding(dp(a, 14), 0, dp(a, 10), 0);
        TextView title = tv(a, md.title, 17, TXT, true); title.setSingleLine(true); title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        TextView art = tv(a, artists(md), 14, SUB, false); art.setSingleLine(true); art.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tt.addView(title); tt.addView(art);
        head.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
        Ico down = new Ico(a, "down", TXT);
        down.setBackground(box(0x26FFFFFF, dp(a, 22), CARD_LINE, a));
        down.setContentDescription("Close");
        down.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        head.addView(down, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
        root.addView(head);

        // transport pill
        LinearLayout pill = new LinearLayout(a);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackground(box(PILL, dp(a, 36), CARD_LINE, a));
        pill.setPadding(dp(a, 10), dp(a, 8), dp(a, 10), dp(a, 8));
        final Ico shuf = new Ico(a, "shuffle", SUB), prev = new Ico(a, "prev", TXT), next = new Ico(a, "next", TXT), rep = new Ico(a, "repeat", SUB);
        final Ico play = new Ico(a, "pause", BG_BOT);   // 210
        play.setBackground(box(0xFFFFFFFF, dp(a, 30), 0, a));
        View[] row = {shuf, prev, play, next, rep};
        for (View v : row) {
            int s = v == play ? 60 : 46;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(a, s), 1f);
            if (v == play) { lp = new LinearLayout.LayoutParams(dp(a, 60), dp(a, 60)); lp.leftMargin = dp(a, 8); lp.rightMargin = dp(a, 8); }
            pill.addView(v, lp);
        }
        shuf.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            ExoPlayerImpl p = player(); if (p != null) p.setShuffleModeEnabled(!p.getShuffleModeEnabled()); }});
        prev.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { ExoPlayerImpl p = player(); if (p != null) p.seekToPrevious(); }});
        next.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { ExoPlayerImpl p = player(); if (p != null) p.seekToNext(); }});
        play.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            ExoPlayerImpl p = player(); if (p == null) return; if (p.getPlayWhenReady()) p.pause(); else p.play(); }});
        rep.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            ExoPlayerImpl p = player(); if (p != null) p.setRepeatMode((p.getRepeatMode() + 1) % 3); }});
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-1, -2);
        pl.topMargin = dp(a, 14);
        root.addView(pill, pl);
        final Runnable tick = new Runnable() { public void run() {
            try {
                ExoPlayerImpl p = player();
                if (p != null) {
                    play.setKind(p.getPlayWhenReady() ? "pause" : "play");
                    shuf.setCol(p.getShuffleModeEnabled() ? ACC_HI : SUB);
                    int rm = p.getRepeatMode();
                    rep.setKind(rm == 1 ? "repeat1" : "repeat");
                    rep.setCol(rm != 0 ? ACC_HI : SUB);
                }
            } catch (Throwable ignored) {}
            if (d.isShowing()) NvUtil.MAIN.postDelayed(this, 500);
        }};

        // second sheet: tabs + content
        LinearLayout sheet2 = new LinearLayout(a);
        sheet2.setOrientation(LinearLayout.VERTICAL);
        sheet2.setBackground(box(SHEET2, dp(a, 24), CARD_LINE, a));   // 210
        sheet2.setPadding(dp(a, 8), dp(a, 8), dp(a, 8), dp(a, 8));
        LinearLayout.LayoutParams s2 = new LinearLayout.LayoutParams(-1, 0, 1f);
        s2.topMargin = dp(a, 14);
        root.addView(sheet2, s2);
        LinearLayout tabs = new LinearLayout(a);
        tabs.setGravity(Gravity.CENTER);
        sheet2.addView(tabs, new LinearLayout.LayoutParams(-1, -2));
        final ScrollView sc = new ScrollView(a);
        sc.setFillViewport(false);
        final LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(a, 4), dp(a, 10), dp(a, 4), dp(a, 4));
        sc.addView(body, new ViewGroup.LayoutParams(-1, -2));
        sheet2.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1f));
        final String[] keys = {"pm119_details", "pm119_eq", "pm119_style"};
        final String[] icons = {"info", "sliders", "palette"};
        final Tab[] tb = new Tab[3];
        for (int i = 0; i < 3; i++) {
            final int k = i;
            tb[i] = new Tab(a, icons[i], t(keys[i]));
            tb[i].setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                for (int j = 0; j < 3; j++) tb[j].sel(j == k);
                sp().edit().putInt("pm119_tab", k).apply();
                fill(a, d, body, k, md, sheet, page);
                sc.scrollTo(0, 0);
            }});
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.leftMargin = dp(a, 3); lp.rightMargin = dp(a, 3);
            tabs.addView(tb[i], lp);
        }
        int start = 0;
        try { start = Math.max(0, Math.min(2, sp().getInt("pm119_tab", 0))); } catch (Throwable ignored) {}
        for (int j = 0; j < 3; j++) tb[j].sel(j == start);
        fill(a, d, body, start, md, sheet, page);

        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0));
            w.setGravity(Gravity.BOTTOM);
            int h = Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.86f);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, h);
            w.setDimAmount(0.55f);
            try { w.setWindowAnimations(android.R.style.Animation_InputMethod); } catch (Throwable ignored) {}
        }
        d.show();
        NvUtil.MAIN.post(tick);
    }


    static String artists(MediaMetadata md) {
        StringBuilder sb = new StringBuilder();
        try {
            for (Object o : md.artists) {
                MediaMetadata.Artist ar = (MediaMetadata.Artist) o;
                if (ar.name == null) continue;
                if (sb.length() > 0) sb.append(", ");
                sb.append(ar.name);
            }
        } catch (Throwable ignored) {}
        return sb.toString();
    }

    // ------------------------------------------------------------------ tab contents
    static void fill(final Activity a, final Dialog d, LinearLayout body, int tab, final MediaMetadata md, final Object sheet, final Object page) {
        body.removeAllViews();
        if (tab == 0) details(a, d, body, md, sheet, page);
        else if (tab == 1) eq(a, d, body);
        else style(a, body);
    }

    static LinearLayout card(Context c, LinearLayout body) {
        LinearLayout g = new LinearLayout(c);
        g.setOrientation(LinearLayout.VERTICAL);
        g.setBackground(box(CARD, dp(c, 18), CARD_LINE, c));
        g.setPadding(0, dp(c, 4), 0, dp(c, 4));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(c, 10);
        body.addView(g, lp);
        return g;
    }

    static View line(Context c) {
        View v = new View(c);
        v.setBackgroundColor(0x1FFFFFFF);
        return v;
    }

    /** Row: icon, title, optional subtitle, trailing chevron (or the given trailing view). */
    static LinearLayout rowV(Context c, LinearLayout g, String icon, String title, String sub, View trailing, View.OnClickListener click) {
        if (g.getChildCount() > 0) {
            LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, Math.max(1, dp(c, 1)));
            ll.leftMargin = dp(c, 60);
            g.addView(line(c), ll);
        }
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(dp(c, 58));
        r.setPadding(dp(c, 14), dp(c, 8), dp(c, 12), dp(c, 8));
        Ico ic = new Ico(c, icon, TXT);
        ic.setBackground(box(0x24FFFFFF, dp(c, 12), 0, c));
        r.addView(ic, new LinearLayout.LayoutParams(dp(c, 36), dp(c, 36)));
        LinearLayout tx = new LinearLayout(c);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(dp(c, 14), 0, dp(c, 8), 0);
        TextView tt = tv(c, title, 15.5f, TXT, true);
        tx.addView(tt);
        if (sub != null) { TextView st = tv(c, sub, 13, SUB, false); tx.addView(st); }
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        if (trailing == null) trailing = new Ico(c, "chev", SUB);
        if (trailing instanceof Ico) r.addView(trailing, new LinearLayout.LayoutParams(dp(c, 22), dp(c, 22)));
        else r.addView(trailing);
        if (click != null) {
            r.setOnClickListener(click);
            try {
                android.util.TypedValue tv = new android.util.TypedValue();
                c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
                r.setForeground(c.getDrawable(tv.resourceId));
            } catch (Throwable ignored) {}
        }
        g.addView(r, new LinearLayout.LayoutParams(-1, -2));
        r.setTag(tt);
        return r;
    }

    static void collapse(Object sheet) {
        // r22 task 9: verified collapse (latest instance + retry + overlay follow kick).
        // Plain collapseSoft was cancelled by the bounds-recreate animateTo that navigation
        // (Lihat album / Dengar Bersama) triggers, leaving Vinyl covering the destination.
        try {
            if (sheet instanceof BottomSheetState)
                Nv169Back.collapseVerified(Nv168Back.latest((BottomSheetState) sheet));
        } catch (Throwable ignored) {}
    }

    static MusicDatabase db(Activity a) { return a instanceof MainActivity ? ((MainActivity) a).database : null; }

    static final Function1 SAME = new Function1() { public Object invoke(Object o) { return o; } };

    static void details(final Activity a, final Dialog d, LinearLayout body, final MediaMetadata md, final Object sheet, final Object page) {
        LinearLayout g1 = card(a, body);
        rowV(a, g1, "info", t("pm119_info"), null, null, new View.OnClickListener() { public void onClick(View v) {
            d.dismiss();
            // r22 task 9: from Vinyl/landscape page == null (Nv145PlView opens the menu with
            // no Compose page), so the original lambda threw and Lihat detail lagu did
            // nothing. Own detail sheet then (and as fallback if the lambda ever fails).
            if (page != null) {
                try {
                    Class<?> k = Class.forName("com.metrolist.music.ui.player.QueueKt$$ExternalSyntheticLambda8");
                    Function0 f = (Function0) k.getConstructor(Object.class, Object.class, byte.class).newInstance(md, page, (byte) 5);
                    f.invoke();
                    return;
                } catch (Throwable t) { Log.w(TAG, "details", t); }
            }
            showSongDetails(a, md);
        }});
        // r22 task 7 (Nova): Bagi ke teman takes the Dengar Bersama position; LT moves below
        // it (not deleted). Direct Nv113Share launch, no Android share sheet.
        rowV(a, g1, "share", Nv176Player.shareLabel(), null, null, new View.OnClickListener() { public void onClick(View v) {
            d.dismiss();
            if (!Nv176Player.shareToFriend(a, md))
                Toast.makeText(a, t("pm119_noact"), Toast.LENGTH_SHORT).show();
        }});
        // r23 task 5: Dengar Bersama removed from this spot (Bagi ke teman occupies it);
        // LT stays reachable from the chat header and its own screen/route.
        final Switch sw = new Switch(a);
        sw.setChecked(false);
        try {
            sw.setThumbTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{0xFFFFFFFF, SUB}));   // 210
            sw.setTrackTintList(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{ACC, OFF}));   // 210
        } catch (Throwable ignored) {}
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(android.widget.CompoundButton b, boolean on) {
                if (!on) return;
                d.dismiss();
                Nv119Ambient.show(a);
            }
        });
        rowV(a, g1, "moon", t("pm119_amb"), t("pm119_amb_s"), sw, new View.OnClickListener() { public void onClick(View v) { sw.setChecked(!sw.isChecked()); }});
        try { Nv149Ab.menuRow(a, d, g1, md); } catch (Throwable t) { Log.w(TAG, "149 ab", t); } // 1.12 vc49 mix

        // volume
        LinearLayout g2 = card(a, body);
        final SeekBar sb = new SeekBar(a);
        sb.setMax(100);
        float vol = 1f;
        try { MusicService s = service(); if (s != null) vol = ((Float) s.playerVolume.getValue()).floatValue(); } catch (Throwable ignored) {}
        sb.setProgress(Math.round(vol * 100));
        try {
            sb.setProgressTintList(android.content.res.ColorStateList.valueOf(ACC_HI));
            sb.setThumbTintList(android.content.res.ColorStateList.valueOf(0xFFFFFFFF));
            sb.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(SEEK_BG));   // 210
        } catch (Throwable ignored) {}
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s0, int p, boolean u) {
                if (!u) return;
                try { MusicService s = service(); if (s != null) s.playerVolume.setValue(Float.valueOf(p / 100f)); } catch (Throwable t) { Log.w(TAG, "vol", t); }
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        View vz = new View(a); vz.setLayoutParams(new LinearLayout.LayoutParams(0, 0));   // 1.23 r3: empty trailing view ate the row width (label invisible)
        LinearLayout vr = rowV(a, g2, "volume", t("pm119_vol"), null, vz, null);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, dp(a, 40));
        sl.leftMargin = dp(a, 8); sl.rightMargin = dp(a, 8);
        g2.addView(sb, sl);
        vr.setMinimumHeight(dp(a, 48));

        // song actions
        LinearLayout g3 = card(a, body);
        rowV(a, g3, "plus", t("pm119_addpl"), null, null, new View.OnClickListener() { public void onClick(View v) { d.dismiss(); addToPlaylist(a, md); }});
        rowV(a, g3, "link", t("pm119_copy"), null, null, new View.OnClickListener() { public void onClick(View v) {
            try {
                ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText(md.title, "https://music.youtube.com/watch?v=" + md.id));
                Toast.makeText(a, t("pm119_copied"), Toast.LENGTH_SHORT).show();
            } catch (Throwable t) { Log.w(TAG, "copy", t); }
        }});
        final String albumId = md.album != null ? md.album.id : null;
        if (albumId != null && albumId.length() > 0) {
            rowV(a, g3, "album", t("pm119_album"), md.album.title, null, new View.OnClickListener() { public void onClick(View v) {
                d.dismiss();
                if (nav("album/" + albumId)) { collapse(sheet); return; }
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/browse/" + albumId));
                    i.setClass(a, a.getClass());
                    a.startActivity(i);
                    collapse(sheet);
                } catch (Throwable t) { Log.w(TAG, "album", t); }
            }});
        }
        final LinearLayout lib = rowV(a, g3, "library", t("pm119_lib_add"), null, null, null);
        final boolean[] inLib = {false};
        lib.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            final MusicDatabase db = db(a);
            if (db == null) return;
            Nv114.SOC.execute(new Runnable() { public void run() {
                try {
                    Song s = db.getSongByIdBlocking(md.id);
                    if (s == null) { db.insert(md, SAME); s = db.getSongByIdBlocking(md.id); }
                    if (s != null && s.song != null) {
                        boolean was = s.song.inLibrary != null;
                        db.update(SongEntity.toggleLibrary$default(s.song));
                        final boolean now = !was;
                        NvUtil.MAIN.post(new Runnable() { public void run() {
                            inLib[0] = now;
                            ((TextView) lib.getTag()).setText(t(now ? "pm119_lib_rm" : "pm119_lib_add"));
                        }});
                    }
                } catch (Throwable t) { Log.w(TAG, "lib", t); }
            }});
        }});
        final LinearLayout dl = rowV(a, g3, "download", t("pm119_dl"), null, null, null);
        final int[] dstate = {-1};
        dl.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try {
                DownloadUtil u = Nv105Dl.util();
                if (u == null) return;
                if (dstate[0] == 3 || dstate[0] == 2 || dstate[0] == 0) {
                    DownloadService.sendRemoveDownload(a, md.id);
                    dstate[0] = -1;
                    ((TextView) dl.getTag()).setText(t("pm119_dl"));
                } else {
                    u.download(md);
                    dstate[0] = 0;
                    ((TextView) dl.getTag()).setText(t("pm119_dl_rm"));
                    Toast.makeText(a, t("pm119_dl_go"), Toast.LENGTH_SHORT).show();
                }
            } catch (Throwable t) { Log.w(TAG, "dl", t); }
        }});
        // current states (library / download) off the main thread
        Nv114.SOC.execute(new Runnable() { public void run() {
            boolean il = false; int ds = -1;
            try { MusicDatabase db = db(a); if (db != null) { Song s = db.getSongByIdBlocking(md.id); il = s != null && s.song != null && s.song.inLibrary != null; } } catch (Throwable ignored) {}
            try { DownloadUtil u = Nv105Dl.util(); if (u != null) { Download x = Nv119.get(u, md.id); if (x != null) ds = x.state; } } catch (Throwable ignored) {}
            final boolean fil = il; final int fds = ds;
            NvUtil.MAIN.post(new Runnable() { public void run() {
                inLib[0] = fil; dstate[0] = fds;
                ((TextView) lib.getTag()).setText(t(fil ? "pm119_lib_rm" : "pm119_lib_add"));
                boolean has = fds == 3 || fds == 2 || fds == 0;
                ((TextView) dl.getTag()).setText(t(has ? "pm119_dl_rm" : "pm119_dl"));
            }});
        }});
    }

    /** r22 task 9: own Lihat detail lagu sheet (Vinyl/landscape have no Compose page). */
    static void showSongDetails(final Activity a, final MediaMetadata md) {
        try {
            final Dialog d = new Dialog(a);
            d.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout root = new LinearLayout(a);
            root.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable bg = new Nv225Gd(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{BG_TOP, BG_BOT});
            float r28 = dp(a, 28);
            bg.setCornerRadii(new float[]{r28, r28, r28, r28, 0, 0, 0, 0});
            root.setBackground(bg);
            root.setPadding(dp(a, 22), dp(a, 20), dp(a, 22), dp(a, 24));
            root.addView(tv(a, t("pm119_info"), 19, TXT, true));
            String[][] f = {
                    {t("sm120_d_title"), md.title},
                    {t("sm120_d_artist"), artists(md)},
                    {t("sm120_d_album"), md.album == null ? null : md.album.title},
                    {t("sm120_d_len"), md.duration > 0 ? Nv120.dur(md.duration) : null},
                    {t("sm120_d_id"), md.id}};
            for (String[] r : f) {
                if (r[1] == null || r[1].length() == 0) continue;
                TextView k = tv(a, r[0], 13, SUB, false);
                k.setPadding(0, dp(a, 14), 0, 0);
                root.addView(k);
                TextView v = tv(a, r[1], 16, TXT, false);
                v.setTextIsSelectable(true);
                root.addView(v);
            }
            // 255: statistik asli YouTube (subscriber/like/dislike/share/views/tanggal/komentar)
            LinearLayout stats = new LinearLayout(a);
            stats.setOrientation(LinearLayout.VERTICAL);
            root.addView(stats);
            Nv255Detail.attach(a, stats, md, 1, SUB, TXT, 13f, 16f, false, 0, 14, 0);
            TextView close = tv(a, t("pm119_cancel"), 15, ACC_HI, true);
            close.setGravity(Gravity.CENTER);
            close.setPadding(0, dp(a, 22), 0, dp(a, 4));
            close.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
            root.addView(close);
            ScrollView sc = new ScrollView(a);
            sc.addView(root);
            d.setContentView(sc);
            Window w = d.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(0));
                w.setGravity(Gravity.BOTTOM);
                w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                w.setDimAmount(0.55f);
            }
            d.show();
        } catch (Throwable t) { Log.w(TAG, "songDetails", t); }
    }

    static void eq(final Activity a, final Dialog d, LinearLayout body) {
        LinearLayout g = card(a, body);
        LinearLayout in = new LinearLayout(a);
        in.setOrientation(LinearLayout.VERTICAL);
        in.setPadding(dp(a, 18), dp(a, 16), dp(a, 18), dp(a, 18));
        Bars bars = new Bars(a);
        in.addView(bars, new LinearLayout.LayoutParams(-1, dp(a, 96)));
        TextView h = tv(a, t("pm119_eq_t"), 18, TXT, true);
        h.setPadding(0, dp(a, 12), 0, dp(a, 2));
        in.addView(h);
        in.addView(tv(a, t("pm119_eq_s"), 13.5f, SUB, false));
        TextView b = tv(a, t("pm119_eq_open"), 15, ACC_ON, true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(box(ACC, dp(a, 24), 0, a));
        b.setPadding(dp(a, 16), dp(a, 12), dp(a, 16), dp(a, 12));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2);
        bl.topMargin = dp(a, 16);
        in.addView(b, bl);
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            d.dismiss();
            if (!nav("equalizer")) {
                try { NvSound.show(a, null); } catch (Throwable t) { Log.w(TAG, "eq", t); }
            }
        }});
        g.addView(in);
    }

    static void style(final Activity a, final LinearLayout body) {
        // Tempo & Pitch (only here)
        LinearLayout g = card(a, body);
        final TextView[] val = new TextView[2];
        for (int i = 0; i < 2; i++) {
            final int k = i;
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(dp(a, 14), dp(a, 8), dp(a, 10), dp(a, 8));
            Ico ic = new Ico(a, i == 0 ? "tempo" : "note", TXT);
            ic.setBackground(box(0x24FFFFFF, dp(a, 12), 0, a));
            r.addView(ic, new LinearLayout.LayoutParams(dp(a, 36), dp(a, 36)));
            TextView tt = tv(a, t(i == 0 ? "pm119_tempo" : "pm119_pitch"), 15.5f, TXT, true);
            tt.setPadding(dp(a, 14), 0, 0, 0);
            r.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView minus = stepBtn(a, "−"), plus = stepBtn(a, "+");
            val[i] = tv(a, "", 15, TXT, true);
            val[i].setGravity(Gravity.CENTER);
            r.addView(minus, new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)));
            r.addView(val[i], new LinearLayout.LayoutParams(dp(a, 72), -2));
            r.addView(plus, new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)));
            View.OnClickListener step = new View.OnClickListener() { public void onClick(View v) {
                int dir = ((TextView) v).getText().toString().equals("+") ? 1 : -1;
                if (k == 0) {
                    int tv10 = Math.round(tempo() * 10) + dir;
                    tv10 = Math.max(3, Math.min(30, tv10));
                    sp().edit().putFloat("fx119_tempo", tv10 / 10f).apply();
                } else {
                    int s = Math.max(-7, Math.min(7, semis() + dir));
                    sp().edit().putInt("fx119_semi", s).apply();
                }
                showVals(val);
                applyParams();
            }};
            minus.setOnClickListener(step); plus.setOnClickListener(step);
            if (i == 1) {
                LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(-1, Math.max(1, dp(a, 1)));
                ll.leftMargin = dp(a, 60);
                g.addView(line(a), ll);
            }
            g.addView(r);
        }
        TextView reset = tv(a, t("pm119_reset"), 14, ACC_HI, true);
        reset.setPadding(dp(a, 64), dp(a, 4), dp(a, 14), dp(a, 10));
        reset.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            sp().edit().putFloat("fx119_tempo", 1f).putInt("fx119_semi", 0).apply();
            showVals(val); applyParams();
        }});
        g.addView(reset);
        showVals(val);

        // 10 presets, 2 per row
        final List<View> cards = new ArrayList<View>();
        LinearLayout rowL = null;
        for (int i = 0; i < ST_T.length; i++) {
            if (i % 2 == 0) {
                rowL = new LinearLayout(a);
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
                rl.bottomMargin = dp(a, 10);
                body.addView(rowL, rl);
            }
            final int k = i;
            LinearLayout c = new LinearLayout(a);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setPadding(dp(a, 14), dp(a, 12), dp(a, 12), dp(a, 14));
            c.addView(tv(a, ST_T[i], 15.5f, TXT, true));
            TextView s = tv(a, ST_S[i], 12.5f, SUB, false);
            s.setPadding(0, dp(a, 3), 0, 0);
            c.addView(s);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -1, 1f);
            if (i % 2 == 0) cl.rightMargin = dp(a, 5); else cl.leftMargin = dp(a, 5);
            rowL.addView(c, cl);
            cards.add(c);
            c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
                Nv119Fx.style = k;
                sp().edit().putInt("fx119_style", k).apply();
                paint(a, cards);
                applyParams();
            }});
        }
        paint(a, cards);
    }

    static void paint(Context a, List<View> cards) {
        int sel = Nv119Fx.style();
        for (int i = 0; i < cards.size(); i++) {
            boolean on = i == sel;
            View c = cards.get(i);
            GradientDrawable g = box(on ? STYLE_ON : CARD, dp(a, 18), on ? ACC_HI : CARD_LINE, a);   // 210
            if (on) g.setStroke(dp(a, 2), ACC_HI);
            c.setBackground(g);
        }
    }

    static void showVals(TextView[] val) {
        val[0].setText(String.format(java.util.Locale.US, "%.2fx", tempo()));
        int s = semis();
        val[1].setText((s > 0 ? "+" : "") + s);
    }

    static TextView stepBtn(Context c, String s) {
        TextView b = tv(c, s, 20, TXT, true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(box(0x2EFFFFFF, dp(c, 20), CARD_LINE, c));
        return b;
    }

    // ------------------------------------------------------------------ add to playlist
    static void addToPlaylist(final Activity a, final MediaMetadata md) {
        if (Nv144FxDlg.addToPlaylist(a, md)) return;   // 1.07 vc44 (worker fix): NovarioN-themed sheet; old dialog = fallback
        addToPlaylistOld(a, md);
    }

    static void addToPlaylistOld(final Activity a, final MediaMetadata md) {
        final List<String[]> pls = new ArrayList<String[]>();
        SQLiteDatabase sq = null; Cursor c = null;
        try {
            File f = a.getDatabasePath("song.db");
            sq = SQLiteDatabase.openDatabase(f.getPath(), null, SQLiteDatabase.OPEN_READONLY);
            c = sq.rawQuery("SELECT id, name FROM playlist WHERE isEditable = 1 AND id NOT LIKE 'LP\\_%' ESCAPE '\\' ORDER BY lastUpdateTime DESC", null);
            while (c.moveToNext()) pls.add(new String[]{c.getString(0), c.getString(1)});
        } catch (Throwable t) { Log.w(TAG, "pl list", t); }
        finally { try { if (c != null) c.close(); } catch (Throwable ignored) {} try { if (sq != null) sq.close(); } catch (Throwable ignored) {} }
        String[] names = new String[pls.size() + 1];
        names[0] = "+  " + t("pm119_newpl");
        for (int i = 0; i < pls.size(); i++) names[i + 1] = pls.get(i)[1];
        new AlertDialog.Builder(a).setTitle(t("pm119_addpl")).setItems(names, new android.content.DialogInterface.OnClickListener() {
            public void onClick(android.content.DialogInterface di, int w) {
                if (w == 0) newPlaylist(a, md);
                else addTo(a, pls.get(w - 1)[0], pls.get(w - 1)[1], md);
            }
        }).setNegativeButton(t("pm119_cancel"), null).show();
    }

    static void newPlaylist(final Activity a, final MediaMetadata md) {
        final EditText et = new EditText(a);
        et.setSingleLine(true);
        et.setHint(t("pm119_newpl"));
        FrameLayout fl = new FrameLayout(a);
        fl.setPadding(dp(a, 20), dp(a, 8), dp(a, 20), 0);
        fl.addView(et);
        new AlertDialog.Builder(a).setTitle(t("pm119_newpl")).setView(fl)
                .setPositiveButton(t("pm119_create"), new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface di, int w) {
                        final String name = et.getText().toString().trim().length() == 0 ? md.title : et.getText().toString().trim();
                        final MusicDatabase db = db(a);
                        if (db == null) return;
                        Nv114.SOC.execute(new Runnable() { public void run() {
                            try {
                                PlaylistEntity pl = new PlaylistEntity(null, name, null, null, null, false, null, null, null, null, null, null, 0xFFD);
                                db.insert(pl);
                                NvUtil.MAIN.post(new Runnable() { public void run() { addTo(a, pl.id, name, md); } });
                            } catch (Throwable t) { Log.w(TAG, "new pl", t); }
                        }});
                    }
                }).setNegativeButton(t("pm119_cancel"), null).show();
    }

    static void addTo(final Activity a, final String plId, final String plName, final MediaMetadata md) {
        final MusicDatabase db = db(a);
        if (db == null) return;
        Nv114.SOC.execute(new Runnable() { public void run() {
            try {
                try { if (db.getSongByIdBlocking(md.id) == null) db.insert(md, SAME); } catch (Throwable t) { Log.w(TAG, "song insert", t); }
                int pos = 0;
                SQLiteDatabase sq = null; Cursor c = null;
                try {
                    sq = SQLiteDatabase.openDatabase(a.getDatabasePath("song.db").getPath(), null, SQLiteDatabase.OPEN_READONLY);
                    c = sq.rawQuery("SELECT IFNULL(MAX(position), -1) + 1 FROM playlist_song_map WHERE playlistId = ?", new String[]{plId});
                    if (c.moveToFirst()) pos = c.getInt(0);
                } catch (Throwable ignored) {}
                finally { try { if (c != null) c.close(); } catch (Throwable ignored) {} try { if (sq != null) sq.close(); } catch (Throwable ignored) {} }
                db.insert(new PlaylistSongMap(0, plId, md.id, pos, null));
                NvUtil.toast(Nv105T.f("pm119_added", plName));
            } catch (Throwable t) { Log.w(TAG, "add to pl", t); }
        }});
    }

    // ------------------------------------------------------------------ views
    static final class Tab extends LinearLayout {
        final Ico ic; final TextView lb; final View under;
        Tab(Context c, String icon, String label) {
            super(c);
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);
            LinearLayout pill = new LinearLayout(c);
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(dp(c, 8), dp(c, 9), dp(c, 8), dp(c, 9));
            ic = new Ico(c, icon, SUB);
            pill.addView(ic, new LayoutParams(dp(c, 20), dp(c, 20)));
            lb = tv(c, label, 13.5f, SUB, true);
            lb.setSingleLine(true);
            lb.setEllipsize(android.text.TextUtils.TruncateAt.END);
            lb.setPadding(dp(c, 6), 0, 0, 0);
            pill.addView(lb);
            addView(pill, new LayoutParams(-1, -2));
            under = new View(c);
            LayoutParams ul = new LayoutParams(dp(c, 22), dp(c, 3));
            ul.topMargin = dp(c, 4);
            addView(under, ul);
            setTag(pill);
        }
        void sel(boolean on) {
            View pill = (View) getTag();
            pill.setBackground(on ? box(ACC, dp(getContext(), 18), 0, getContext()) : null);
            ic.setCol(on ? ACC_ON : SUB);
            lb.setTextColor(on ? ACC_ON : SUB);
            under.setBackground(on ? box(ACC_HI, dp(getContext(), 2), 0, getContext()) : null);
        }
    }

    /** Decorative equalizer bars for the Equalizer tab. */
    static final class Bars extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Bars(Context c) { super(c); }
        @Override protected void onDraw(Canvas c) {
            float[] h = {0.45f, 0.7f, 0.9f, 0.6f, 0.4f, 0.55f, 0.8f, 0.65f, 0.5f, 0.35f};
            float w = getWidth(), H = getHeight(), bw = w / (h.length * 1.6f);
            for (int i = 0; i < h.length; i++) {
                float x = i * bw * 1.6f + bw * 0.3f;
                p.setColor(i % 2 == 0 ? ACC_HI : ACC);
                c.drawRoundRect(new RectF(x, H * (1 - h[i]), x + bw, H), bw / 2, bw / 2, p);
            }
        }
    }

    /** Simple line icons drawn in code (no extra resources). */
    static final class Ico extends View {
        String kind; int col;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path = new Path();
        Ico(Context c, String kind, int col) { super(c); this.kind = kind; this.col = col; }
        void setKind(String k) { if (!k.equals(kind)) { kind = k; invalidate(); } }
        void setCol(int c) { if (c != col) { col = c; invalidate(); } }
        @Override protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight());
            float big = "pause".equals(kind) || "play".equals(kind) ? 0.42f : ("chev".equals(kind) ? 0.9f : 0.56f);
            float box = s * big, u = box / 24f;
            c.save();
            c.translate((getWidth() - box) / 2f, (getHeight() - box) / 2f);
            p.setColor(col);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2f * u);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            path.reset();
            switch (kind) {
                case "down": path.moveTo(6 * u, 9 * u); path.lineTo(12 * u, 15 * u); path.lineTo(18 * u, 9 * u); c.drawPath(path, p); break;
                case "chev": path.moveTo(9 * u, 6 * u); path.lineTo(15 * u, 12 * u); path.lineTo(9 * u, 18 * u); c.drawPath(path, p); break;
                case "play": p.setStyle(Paint.Style.FILL); path.moveTo(7 * u, 4 * u); path.lineTo(20 * u, 12 * u); path.lineTo(7 * u, 20 * u); path.close(); c.drawPath(path, p); break;
                case "pause": p.setStyle(Paint.Style.FILL); c.drawRoundRect(new RectF(5 * u, 4 * u, 10 * u, 20 * u), u, u, p); c.drawRoundRect(new RectF(14 * u, 4 * u, 19 * u, 20 * u), u, u, p); break;
                case "prev": p.setStyle(Paint.Style.FILL); path.moveTo(18 * u, 5 * u); path.lineTo(8 * u, 12 * u); path.lineTo(18 * u, 19 * u); path.close(); c.drawPath(path, p);
                    c.drawRoundRect(new RectF(5 * u, 5 * u, 7.5f * u, 19 * u), u, u, p); break;
                case "next": p.setStyle(Paint.Style.FILL); path.moveTo(6 * u, 5 * u); path.lineTo(16 * u, 12 * u); path.lineTo(6 * u, 19 * u); path.close(); c.drawPath(path, p);
                    c.drawRoundRect(new RectF(16.5f * u, 5 * u, 19 * u, 19 * u), u, u, p); break;
                case "shuffle":
                    path.moveTo(3 * u, 7 * u); path.lineTo(7 * u, 7 * u); path.cubicTo(12 * u, 7 * u, 12 * u, 17 * u, 17 * u, 17 * u); path.lineTo(21 * u, 17 * u);
                    path.moveTo(3 * u, 17 * u); path.lineTo(7 * u, 17 * u); path.cubicTo(12 * u, 17 * u, 12 * u, 7 * u, 17 * u, 7 * u); path.lineTo(21 * u, 7 * u);
                    path.moveTo(18 * u, 4 * u); path.lineTo(21 * u, 7 * u); path.lineTo(18 * u, 10 * u);
                    path.moveTo(18 * u, 14 * u); path.lineTo(21 * u, 17 * u); path.lineTo(18 * u, 20 * u); c.drawPath(path, p); break;
                case "repeat": case "repeat1":
                    path.moveTo(4 * u, 11 * u); path.lineTo(4 * u, 9 * u); path.quadTo(4 * u, 6 * u, 7 * u, 6 * u); path.lineTo(19 * u, 6 * u);
                    path.moveTo(16 * u, 3 * u); path.lineTo(19 * u, 6 * u); path.lineTo(16 * u, 9 * u);
                    path.moveTo(20 * u, 13 * u); path.lineTo(20 * u, 15 * u); path.quadTo(20 * u, 18 * u, 17 * u, 18 * u); path.lineTo(5 * u, 18 * u);
                    path.moveTo(8 * u, 15 * u); path.lineTo(5 * u, 18 * u); path.lineTo(8 * u, 21 * u); c.drawPath(path, p);
                    if ("repeat1".equals(kind)) { p.setStrokeWidth(1.6f * u); c.drawLine(12 * u, 10 * u, 12 * u, 14.5f * u, p); }
                    break;
                case "info": c.drawCircle(12 * u, 12 * u, 9 * u, p); c.drawLine(12 * u, 11 * u, 12 * u, 16.5f * u, p);
                    p.setStyle(Paint.Style.FILL); c.drawCircle(12 * u, 7.8f * u, 1.2f * u, p); break;
                case "sliders":
                    c.drawLine(4 * u, 7 * u, 20 * u, 7 * u, p); c.drawLine(4 * u, 12 * u, 20 * u, 12 * u, p); c.drawLine(4 * u, 17 * u, 20 * u, 17 * u, p);
                    p.setStyle(Paint.Style.FILL); c.drawCircle(9 * u, 7 * u, 2.4f * u, p); c.drawCircle(15 * u, 12 * u, 2.4f * u, p); c.drawCircle(7 * u, 17 * u, 2.4f * u, p); break;
                case "palette":
                    path.moveTo(12 * u, 3 * u); path.cubicTo(6 * u, 3 * u, 3 * u, 7.5f * u, 3 * u, 12 * u); path.cubicTo(3 * u, 17 * u, 7 * u, 21 * u, 12 * u, 21 * u);
                    path.cubicTo(14 * u, 21 * u, 14 * u, 18 * u, 13 * u, 17 * u); path.cubicTo(12 * u, 15.5f * u, 13 * u, 14 * u, 15 * u, 14 * u);
                    path.lineTo(17 * u, 14 * u); path.cubicTo(19.5f * u, 14 * u, 21 * u, 12.5f * u, 21 * u, 10.5f * u); path.cubicTo(21 * u, 6 * u, 17 * u, 3 * u, 12 * u, 3 * u);
                    c.drawPath(path, p); p.setStyle(Paint.Style.FILL);
                    c.drawCircle(7.5f * u, 11 * u, 1.3f * u, p); c.drawCircle(10 * u, 7 * u, 1.3f * u, p); c.drawCircle(15 * u, 7.5f * u, 1.3f * u, p); break;
                case "share": c.drawCircle(6 * u, 12 * u, 3 * u, p); c.drawCircle(18 * u, 5.5f * u, 3 * u, p);
                    c.drawCircle(18 * u, 18.5f * u, 3 * u, p);
                    c.drawLine(8.6f * u, 10.6f * u, 15.4f * u, 6.9f * u, p);
                    c.drawLine(8.6f * u, 13.4f * u, 15.4f * u, 17.1f * u, p); break;
                case "people": c.drawCircle(9 * u, 8 * u, 3.2f * u, p); path.moveTo(3 * u, 19 * u); path.quadTo(9 * u, 11 * u, 15 * u, 19 * u); c.drawPath(path, p);
                    c.drawCircle(16.5f * u, 8.5f * u, 2.6f * u, p); c.drawLine(17 * u, 13.5f * u, 21 * u, 18 * u, p); break;
                case "moon": path.moveTo(15 * u, 3.5f * u); path.cubicTo(7 * u, 4 * u, 4 * u, 13 * u, 9 * u, 18 * u); path.cubicTo(13 * u, 22 * u, 19 * u, 20 * u, 21 * u, 15 * u);
                    path.cubicTo(15 * u, 17 * u, 10 * u, 10 * u, 15 * u, 3.5f * u); c.drawPath(path, p); break;
                case "volume": path.moveTo(4 * u, 9.5f * u); path.lineTo(8 * u, 9.5f * u); path.lineTo(13 * u, 5 * u); path.lineTo(13 * u, 19 * u); path.lineTo(8 * u, 14.5f * u);
                    path.lineTo(4 * u, 14.5f * u); path.close(); c.drawPath(path, p); path.reset(); path.moveTo(16.5f * u, 9 * u); path.quadTo(18.5f * u, 12 * u, 16.5f * u, 15 * u);
                    path.moveTo(19 * u, 6.5f * u); path.quadTo(23 * u, 12 * u, 19 * u, 17.5f * u); c.drawPath(path, p); break;
                case "plus": c.drawLine(4 * u, 7 * u, 14 * u, 7 * u, p); c.drawLine(4 * u, 12 * u, 14 * u, 12 * u, p); c.drawLine(4 * u, 17 * u, 10 * u, 17 * u, p);
                    c.drawLine(17 * u, 12 * u, 17 * u, 20 * u, p); c.drawLine(13 * u, 16 * u, 21 * u, 16 * u, p); break;
                case "link": c.drawRoundRect(new RectF(3 * u, 8.5f * u, 12.5f * u, 15.5f * u), 3.5f * u, 3.5f * u, p);
                    c.drawRoundRect(new RectF(11.5f * u, 8.5f * u, 21 * u, 15.5f * u), 3.5f * u, 3.5f * u, p); break;
                case "album": c.drawCircle(12 * u, 12 * u, 9 * u, p); c.drawCircle(12 * u, 12 * u, 2.5f * u, p); break;
                case "library": c.drawLine(5 * u, 4 * u, 5 * u, 20 * u, p); c.drawLine(10 * u, 4 * u, 10 * u, 20 * u, p);
                    c.drawLine(14.5f * u, 5 * u, 19.5f * u, 19.5f * u, p); break;
                case "download": c.drawLine(12 * u, 4 * u, 12 * u, 15 * u, p); path.moveTo(7 * u, 10.5f * u); path.lineTo(12 * u, 15.5f * u); path.lineTo(17 * u, 10.5f * u);
                    c.drawPath(path, p); c.drawLine(5 * u, 19.5f * u, 19 * u, 19.5f * u, p); break;
                case "tempo": c.drawCircle(12 * u, 13 * u, 8 * u, p); c.drawLine(12 * u, 13 * u, 15.5f * u, 9.5f * u, p); c.drawLine(10 * u, 2.5f * u, 14 * u, 2.5f * u, p); break;
                case "note": c.drawLine(15 * u, 4 * u, 15 * u, 16 * u, p); c.drawLine(15 * u, 4 * u, 20 * u, 6 * u, p);
                    p.setStyle(Paint.Style.FILL); c.drawCircle(11.5f * u, 16.5f * u, 3.5f * u, p); break;
                default: c.drawCircle(12 * u, 12 * u, 8 * u, p);
            }
            c.restore();
        }
    }
}
