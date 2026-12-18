package com.novarion.app.nv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.ColorDrawable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * r23 task 7 + r24 task 5: 🌙 = proper sleep-timer setting. Uses the app's native
 * SleepTimer (MusicService.sleepTimer: start(min, pauseWhenSongEnd, fadeOut)) so
 * fade-out / stop-after-song / volume multiplier behave like the settings page;
 * own handler only as fallback. Options: minutes, custom, end of this song,
 * toggles Berhenti di akhir lagu + Redupkan volume, status + Mati.
 */
public final class Nv179Sleep {
    private Nv179Sleep() {}
    static final Handler MAIN = new Handler(Looper.getMainLooper());
    static volatile long endAt;
    static volatile boolean endOfSong;
    static final Runnable FIRE = new Runnable() { public void run() {
        endAt = 0; endOfSong = false;
        try { Object p = Nv119Menu.player(); if (p != null) ((androidx.media3.exoplayer.ExoPlayerImpl) p).pause(); } catch (Throwable ignored) {}
        try { NvUtil.toast(Nv105T.t("sl179_done")); } catch (Throwable ignored) {}
    }};
    static {
        Nv105T.p("sl179_title", "Sleep timer", "Timer tidur", "Minuteur de sommeil", "Elalvásidőzítő", "スリープタイマー", "睡眠計時器");
        Nv105T.p("sl179_off", "Off", "Mati", "Désactivé", "Ki", "オフ", "關閉");
        Nv105T.p("sl179_min", "%d minutes", "%d menit", "%d minutes", "%d perc", "%d 分", "%d 分鐘");
        Nv105T.p("sl179_left", "Stops in about %d min", "Berhenti dalam ±%d menit", "Arrêt dans ±%d min", "Leáll kb. %d perc múlva", "約%d分後に停止", "約 %d 分鐘後停止");
        Nv105T.p("sl179_done", "Sleep timer: playback paused", "Timer tidur: pemutaran dijeda", "Minuteur : lecture en pause", "Elalvásidőzítő: lejátszás szünetel", "スリープタイマー：再生を一時停止", "睡眠計時器：已暫停播放");
        Nv105T.p("sl179_set", "Sleep timer set: %d min", "Timer tidur diatur: %d menit", "Minuteur réglé : %d min", "Elalvásidőzítő: %d perc", "スリープタイマー設定：%d分", "睡眠計時器已設定：%d 分鐘");
        Nv105T.p("sl180_eos", "End of this song", "Akhir lagu ini", "Fin de ce titre", "A szám végén", "この曲の終わり", "這首歌結束時");
        Nv105T.p("sl180_custom", "Custom minutes", "Menit sendiri", "Minutes personnalisées", "Egyéni perc", "カスタム分数", "自訂分鐘");
        Nv105T.p("sl180_stop_end", "Stop at end of song", "Berhenti di akhir lagu", "Arrêter à la fin du titre", "Leállás a szám végén", "曲の終わりで停止", "歌曲結束時停止");
        Nv105T.p("sl180_stop_end_d", "Wait for the current song to finish before pausing", "Tunggu lagu yang sedang diputar selesai, baru jeda", "Attendre la fin du titre en cours", "Megvárja a szám végét", "再生中の曲が終わるまで待つ", "等目前歌曲播完再暫停");
        Nv105T.p("sl180_fade", "Fade volume out", "Redupkan volume", "Fondu du volume", "Hangerő elhalkítása", "音量をフェードアウト", "音量淡出");
        Nv105T.p("sl180_fade_d", "Lower the volume gradually before stopping", "Volume diturunkan perlahan sebelum berhenti", "Baisser progressivement le volume", "Fokozatosan halkít leállás előtt", "停止前に少しずつ音量を下げる", "停止前逐漸降低音量");
        Nv105T.p("sl180_active_eos", "Active: stops at end of this song", "Aktif: berhenti di akhir lagu ini", "Actif : arrêt à la fin du titre", "Aktív: a szám végén áll le", "有効：この曲の終わりで停止", "已啟用：這首歌結束時停止");
        Nv105T.p("sl180_hint", "Music pauses automatically when the timer ends.", "Musik otomatis dijeda saat timer selesai.", "La musique se met en pause à la fin du minuteur.", "A zene automatikusan szünetel az időzítő végén.", "タイマー終了時に自動で一時停止します。", "計時結束時音樂會自動暫停。");
    }

    static SharedPreferences sp() { return NvCtx.prefs(); }
    static boolean opt(String k, boolean def) { try { return sp().getBoolean(k, def); } catch (Throwable e) { return def; } }
    static int dp(Activity a, float v) { return Math.round(v * a.getResources().getDisplayMetrics().density); }

    /** Native SleepTimer object via MusicService.sleepTimer, or null. */
    static Object nativeTimer() {
        try {
            Object svc = Nv119Menu.service();
            if (svc == null) return null;
            Field f = svc.getClass().getField("sleepTimer");
            return f.get(svc);
        } catch (Throwable e) { return null; }
    }
    static boolean nativeStart(int min, boolean pauseWhenSongEnd, boolean fade) {
        try {
            Object t = nativeTimer();
            if (t == null) return false;
            Method m = t.getClass().getMethod("start", int.class, boolean.class, boolean.class);
            m.invoke(t, Integer.valueOf(min), Boolean.valueOf(pauseWhenSongEnd), Boolean.valueOf(fade));
            return true;
        } catch (Throwable e) { return false; }
    }
    static boolean nativeActive() {
        try {
            Object t = nativeTimer();
            if (t == null) return false;
            Object r = t.getClass().getMethod("isActive").invoke(t);
            return r instanceof Boolean && ((Boolean) r).booleanValue();
        } catch (Throwable e) { return false; }
    }

    public static void show(final Activity a) {
        if (a == null) return;
        final Nv120.Th th = Nv120.th(a);
        LinearLayout col = new LinearLayout(a);
        // 236 Nova 19:49: bukan putih polos — gradien gelap tema/aplikasi,
        // kartu kaca (Nv120.box ikut Jumlah kaca), chip bercahaya aksen
        GradientDrawable bg236 = new Nv225Gd();
        bg236.setOrientation(GradientDrawable.Orientation.TL_BR);
        bg236.setColors(new int[]{th.bg, th.card, th.bg});
        bg236.setCornerRadius(dp(a, 24));
        col.setBackground(bg236);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(a, 20), dp(a, 16), dp(a, 20), dp(a, 8));
        TextView title = Nv120.tv(a, "🌙  " + Nv105T.t("sl179_title"), 18f, th.fg, true);
        col.addView(title);
        int left = Nv179Pure.sleepLeftMin(System.currentTimeMillis(), endAt);
        String status = endOfSong ? Nv105T.t("sl180_active_eos")
                : left > 0 ? Nv105T.f("sl179_left", left) : Nv105T.t("sl180_hint");
        TextView st = Nv120.tv(a, status, 13f, th.fg2, false);
        st.setPadding(0, dp(a, 4), 0, dp(a, 10));
        col.addView(st);
        final AlertDialog[] dlg = new AlertDialog[1];
        final Switch swEnd = toggle(a, th, col, "sl180_stop_end", "sl180_stop_end_d", opt("sl180_end", true));
        final Switch swFade = toggle(a, th, col, "sl180_fade", "sl180_fade_d", opt("sl180_fade", true));
        // minute chips: 5 10 15 30 / 45 60 90 Akhir lagu
        int[] opts = {5, 10, 15, 30, 45, 60, 90, -1};
        for (int r = 0; r < 2; r++) {
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
            rl.topMargin = dp(a, r == 0 ? 12 : 8);
            for (int c = 0; c < 4; c++) {
                final int min = opts[r * 4 + c];
                TextView chip = Nv120.tv(a, min < 0 ? Nv105T.t("sl180_eos") : Nv105T.f("sl179_min", min), 13.5f, th.fg, true);
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(dp(a, 4), dp(a, 10), dp(a, 4), dp(a, 10));
                chip.setBackground(Nv120.box(th.card, dp(a, 14), th.line, 1));
                chip.setOnClickListener(new android.view.View.OnClickListener() {
                    public void onClick(android.view.View v) {
                        saveOpts(swEnd, swFade);
                        set(min, swEnd.isChecked(), swFade.isChecked());
                        if (dlg[0] != null) dlg[0].dismiss();
                    }
                });
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1f);
                if (c > 0) cl.leftMargin = dp(a, 8);
                row.addView(chip, cl);
            }
            col.addView(row, rl);
        }
        // custom minutes + set
        LinearLayout crow = new LinearLayout(a);
        crow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams crl = new LinearLayout.LayoutParams(-1, -2);
        crl.topMargin = dp(a, 12);
        final EditText custom = new EditText(a);
        custom.setHint(Nv105T.t("sl180_custom"));
        custom.setInputType(InputType.TYPE_CLASS_NUMBER);
        custom.setSingleLine(true);
        custom.setTextColor(th.fg); custom.setHintTextColor(th.fg2);
        custom.setBackground(Nv120.box(th.card, dp(a, 14), th.line, 1));
        custom.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 10));
        crow.addView(custom, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView go = Nv120.tv(a, "OK", 14f, Nv120.on(th.acc | 0xFF000000), true);
        go.setGravity(Gravity.CENTER);
        go.setPadding(dp(a, 18), dp(a, 10), dp(a, 18), dp(a, 10));
        go.setBackground(Nv120.box(th.acc | 0xFF000000, dp(a, 14), 0, 0));
        go.setOnClickListener(new android.view.View.OnClickListener() {
            public void onClick(android.view.View v) {
                int min = 0;
                try { min = Integer.parseInt(custom.getText().toString().trim()); } catch (Throwable ignored) {}
                min = Nv180Pure.sleepCustomMin(min);
                if (min <= 0) return;
                saveOpts(swEnd, swFade);
                set(min, swEnd.isChecked(), swFade.isChecked());
                if (dlg[0] != null) dlg[0].dismiss();
            }
        });
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-2, -2);
        gl.leftMargin = dp(a, 8);
        crow.addView(go, gl);
        col.addView(crow, crl);
        dlg[0] = new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert).setView(col)
                .setNegativeButton(Nv105T.t("ak112_cancel"), null)
                .setNeutralButton(Nv105T.t("sl179_off"), new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) { set(0, false, false); }
                }).show();
        try {
            if (dlg[0].getWindow() != null)
                dlg[0].getWindow().setBackgroundDrawable(new ColorDrawable(0x00000000));
        } catch (Throwable ignored) {}
    }

    static Switch toggle(Activity a, Nv120.Th th, LinearLayout col, String label, String desc, boolean on) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout tx = new LinearLayout(a);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(Nv120.tv(a, Nv105T.t(label), 15f, th.fg, true));
        tx.addView(Nv120.tv(a, Nv105T.t(desc), 12.5f, th.fg2, false));
        row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        Switch sw = new Switch(a);
        sw.setChecked(on);
        row.addView(sw);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
        rl.topMargin = dp(a, 8);
        col.addView(row, rl);
        return sw;
    }
    static void saveOpts(Switch end, Switch fade) {
        try { sp().edit().putBoolean("sl180_end", end.isChecked()).putBoolean("sl180_fade", fade.isChecked()).apply(); }
        catch (Throwable ignored) {}
    }

    /** min > 0 minutes; min < 0 end of this song; 0 off. */
    public static void set(int min, boolean pauseWhenSongEnd, boolean fade) {
        MAIN.removeCallbacks(FIRE);
        endOfSong = Nv180Pure.sleepEndOfSong(min);
        if (min == 0) {
            endAt = 0; endOfSong = false;
            nativeStart(0, false, false);
            return;
        }
        if (endOfSong) {
            endAt = 0;
            // native: 0 minutes + pauseWhenSongEnd pauses at song end; fallback flag only
            if (!nativeStart(0, true, fade)) {
                try { NvUtil.toast(Nv105T.t("sl180_active_eos")); } catch (Throwable ignored) {}
            } else {
                try { NvUtil.toast(Nv105T.t("sl180_active_eos")); } catch (Throwable ignored) {}
            }
            return;
        }
        endAt = Nv179Pure.sleepEnd(System.currentTimeMillis(), min);
        boolean ok = nativeStart(min, pauseWhenSongEnd, fade);
        if (!ok) MAIN.postDelayed(FIRE, min * 60000L);   // fallback only when native unavailable
        try { NvUtil.toast(Nv105T.f("sl179_set", min)); } catch (Throwable ignored) {}
    }
    public static void set(int min) { set(min, opt("sl180_end", true), opt("sl180_fade", true)); }
}
