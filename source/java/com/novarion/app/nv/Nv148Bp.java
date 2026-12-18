package com.novarion.app.nv;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.AudioMixerAttributes;
import android.os.Build;
import android.util.Log;
import java.util.List;

/**
 * NovarioN 1.11 vc48 task 9 (Nova 13:06) — "Bit-perfect USB DAC" (Volume Suara & Equalizer › Kualitas audio, default off).
 * Android 14+ only: AudioManager.getSupportedMixerAttributes(usb) -> a MIXER_BEHAVIOR_BIT_PERFECT entry with the current
 * stream's decoded rate / PCM encoding -> setPreferredMixerAttributes(media attributes, usb, it). Cleared when switched off,
 * when the DAC is unplugged (AudioDeviceCallback) and when the stream rate has no bit-perfect entry. No permission needed.
 * While applied, NovarioN's own DSP is skipped (bypass()): NvSound EQ/bass/virtualizer/gain (Proc, patch148_bp.py),
 * Gaya suara + Suara Spasial (Nv119Fx), tempo/pitch (Nv119Menu.applyParams -> 1.0). Stored settings are not changed.
 */
public final class Nv148Bp {
    private Nv148Bp() {}
    static final String TAG = "Nv148Bp";
    static final String K_ON = "bp148_on";

    static {
        Nv105T.p("bp148_title", "Bit-perfect USB DAC", "Bit-perfect USB DAC", "Bit-perfect USB DAC", "Bit-perfect USB DAC", "Bit-perfect USB DAC", "Bit-perfect USB DAC");
        Nv105T.p("bp148_off", "Plays the original audio unchanged through a USB DAC", "Memutar audio asli tanpa diubah lewat USB DAC", "Lit l'audio d'origine sans modification via un DAC USB", "Az eredeti hangot változatlanul játssza USB DAC-on", "USB DAC で元の音をそのまま再生", "透過 USB DAC 原樣播放音訊");
        Nv105T.p("bp148_active", "Bit-perfect active · %s", "Bit-perfect aktif · %s", "Bit-perfect actif · %s", "Bit-perfect aktív · %s", "ビットパーフェクト有効 · %s", "位元完美已啟用 · %s");
        Nv105T.p("bp148_wait", "On · starts with the next song", "Aktif · mulai di lagu berikutnya", "Activé · dès le prochain titre", "Be · a következő dalnál indul", "オン · 次の曲から", "開啟 · 從下一首開始");
        Nv105T.p("bp148_sdk", "Needs Android 14 or newer", "Butuh Android 14 atau lebih baru", "Nécessite Android 14 ou plus", "Android 14 vagy újabb kell", "Android 14 以降が必要", "需要 Android 14 以上");
        Nv105T.p("bp148_nodac", "Connect a USB DAC first", "Sambungkan USB DAC dulu", "Branchez d'abord un DAC USB", "Előbb csatlakoztass USB DAC-ot", "先に USB DAC を接続してください", "請先連接 USB DAC");
        Nv105T.p("bp148_nobp", "This DAC / phone does not offer bit-perfect", "DAC / HP ini tidak mendukung bit-perfect", "Ce DAC / téléphone ne propose pas le bit-perfect", "Ez a DAC / telefon nem támogatja a bit-perfectet", "この DAC / 端末はビットパーフェクト非対応", "此 DAC／手機不支援位元完美");
        Nv105T.p("bp148_rate", "The DAC can't play %s bit-perfect", "DAC tidak bisa memutar %s secara bit-perfect", "Le DAC ne peut pas lire %s en bit-perfect", "A DAC nem tud %s-et bit-perfect módon", "DAC は %s をビットパーフェクト再生できません", "DAC 無法以位元完美播放 %s");
        Nv105T.p("bp148_note", "While active: EQ, Gaya suara, Suara Spasial, volume normalisation, crossfade and tempo/pitch are skipped. Volume is set on the DAC.", "Saat aktif: EQ, Gaya suara, Suara Spasial, normalisasi volume, crossfade, tempo/pitch dilewati. Volume diatur di DAC.", "Actif : EQ, Gaya suara, Suara Spasial, normalisation, fondu et tempo/hauteur sont ignorés. Le volume se règle sur le DAC.", "Aktív állapotban az EQ, Gaya suara, Suara Spasial, hangerő-kiegyenlítés, áttűnés és tempó/hangmagasság kimarad. A hangerő a DAC-on állítható.", "有効中は EQ・Gaya suara・Suara Spasial・音量正規化・クロスフェード・テンポ/ピッチを通しません。音量は DAC 側で調整。", "啟用時略過 EQ、Gaya suara、Suara Spasial、音量正規化、交叉淡化與速度/音高，音量由 DAC 控制。");
    }

    static String t(String k) { return Nv105T.t(k); }
    static volatile Context app;
    static volatile boolean applied;
    static volatile int appliedRate, appliedEnc, appliedCh, streamRate = 48000, streamEnc = Nv148BpPure.ENC_16, streamCh = 2;
    static volatile int lastReason = Nv148BpPure.R_OFF;

    static SharedPreferences sp() { try { return NvCtx.prefs(); } catch (Throwable t) { return null; } }
    static boolean on() { SharedPreferences p = sp(); return p != null && p.getBoolean(K_ON, false); }

    /** Audio thread / player: true = leave the audio untouched (no NovarioN DSP). Cheap (volatile reads). */
    public static boolean bypass() { return Nv172BitPerfectPipeline.dspBypass(); }   // 1.23 r20: one BitPerfect gate (EQ/normalisation/crossfade/AutoMix/tempo)
    static volatile boolean onCache;

    static AudioManager am() { Context c = app != null ? app : NvCtx.ctx(); return c == null ? null : (AudioManager) c.getSystemService(Context.AUDIO_SERVICE); }

    static AudioDeviceInfo usb() {
        try {
            AudioManager a = am(); if (a == null) return null;
            for (AudioDeviceInfo d : a.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                int ty = d.getType();
                if (ty == AudioDeviceInfo.TYPE_USB_DEVICE || ty == AudioDeviceInfo.TYPE_USB_HEADSET) return d;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    static AudioAttributes attrs() {
        return new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
    }

    /** Current availability reason (OK = the switch can work now). */
    static int reason() {
        if (Build.VERSION.SDK_INT < 34) return Nv148BpPure.R_SDK;
        AudioDeviceInfo d = usb();
        boolean offers = false;
        if (d != null) {
            try { offers = Nv148BpPure.offers(behaviors(am().getSupportedMixerAttributes(d))); } catch (Throwable ignored) {}
        }
        return Nv148BpPure.reason(Build.VERSION.SDK_INT, d != null, offers);
    }

    static int[] behaviors(List<AudioMixerAttributes> l) {
        if (l == null) return new int[0];
        int[] b = new int[l.size()];
        for (int i = 0; i < b.length; i++) b[i] = l.get(i).getMixerBehavior();
        return b;
    }

    /** Applies or clears the preference for the current state. Main thread or any; never throws. */
    static synchronized void apply() {
        try {
            onCache = on();
            if (Build.VERSION.SDK_INT < 34) { applied = false; lastReason = Nv148BpPure.R_SDK; return; }
            AudioManager a = am(); if (a == null) return;
            AudioDeviceInfo d = usb();
            // 1.22 vc22: mode Driver NovarioN owns the DAC while engaged; when the driver is not running (failed / no permission /
            // unsupported rate) the Android 14 bit-perfect path below is the automatic fallback.
            int bpMode = Nv172BitPerfectPipeline.mode();   // 1.23 r20 modes: AUTO / ANDROID14 / DRIVER
            if (onCache && Nv172BitPerfectPure.driverAllowed(bpMode) && Nv151Usb.engaged) { clear(a, d); lastReason = Nv148BpPure.OK; return; }
            if (onCache && !Nv172BitPerfectPure.android14Allowed(bpMode)) { clear(a, d); lastReason = Nv148BpPure.R_NOBP; return; }   // DRIVER-only: no Android 14 fallback, honest label
            if (!onCache || d == null) { clear(a, d); lastReason = !onCache ? Nv148BpPure.R_OFF : Nv148BpPure.R_NODAC; return; }
            List<AudioMixerAttributes> l = a.getSupportedMixerAttributes(d);
            int n = l == null ? 0 : l.size();
            int[] beh = new int[n], rates = new int[n], encs = new int[n], chans = new int[n];
            for (int i = 0; i < n; i++) {
                AudioMixerAttributes m = l.get(i);
                beh[i] = m.getMixerBehavior();
                rates[i] = m.getFormat().getSampleRate();
                encs[i] = m.getFormat().getEncoding();
                chans[i] = m.getFormat().getChannelCount();
            }
            if (!Nv172BitPerfectPure.offersBitPerfect(beh)) { clear(a, d); lastReason = Nv148BpPure.R_NOBP; return; }
            // DAC format negotiation: exact rate + channels only, never a silent resample.
            int k = Nv172BitPerfectPure.negotiate(beh, rates, encs, chans, streamRate, streamEnc, streamCh);
            if (k < 0) { clear(a, d); lastReason = Nv148BpPure.R_RATE; return; }
            if (applied && appliedRate == streamRate && appliedEnc == encs[k] && appliedCh == chans[k]) { lastReason = Nv148BpPure.OK; return; }
            boolean ok = a.setPreferredMixerAttributes(attrs(), d, l.get(k));
            applied = ok; appliedRate = ok ? streamRate : 0; appliedEnc = ok ? encs[k] : 0; appliedCh = ok ? chans[k] : 0;
            lastReason = ok ? Nv148BpPure.OK : Nv148BpPure.R_NOBP;
            Log.i(TAG, "bit-perfect " + (ok ? "set " + streamRate : "refused"));
            try { NvUtil.MAIN.post(new Runnable() { public void run() { Nv119Menu.applyParams(); } }); } catch (Throwable ignored) {}
            try { Nv149Mix.reschedule(); } catch (Throwable ignored) {}   // 1.23 r20: drop/restore queued crossfade
        } catch (Throwable t) { Log.w(TAG, "apply " + t.getClass().getSimpleName()); applied = false; }
    }

    static void clear(AudioManager a, AudioDeviceInfo d) {
        boolean was = applied;
        applied = false; appliedRate = 0; appliedEnc = 0; appliedCh = 0;
        if (Build.VERSION.SDK_INT >= 34 && a != null && d != null && was) {
            try { a.clearPreferredMixerAttributes(attrs(), d); } catch (Throwable ignored) {}
        }
        if (was) { try { NvUtil.MAIN.post(new Runnable() { public void run() { Nv119Menu.applyParams(); } }); } catch (Throwable ignored) {} try { Nv149Mix.reschedule(); } catch (Throwable ignored) {} }
    }

    /** Nv119Fx.onConfigure: decoded stream format of the song being prepared. */
    public static void onStream(int rate, int enc) { onStream(rate, enc, streamCh); }

    public static void onStream(int rate, int enc, int ch) {
        if (rate <= 0) return;
        boolean changed = rate != streamRate || enc != streamEnc || (ch > 0 && ch != streamCh);
        streamRate = rate; streamEnc = enc; if (ch > 0) streamCh = ch;
        if (changed && onCache) NvUtil.MAIN.post(new Runnable() { public void run() { apply(); } });
    }

    static void set(boolean v) {
        SharedPreferences p = sp(); if (p != null) p.edit().putBoolean(K_ON, v).apply();
        onCache = v;
        apply();
    }

    /** From Nv105.init: restores the preference, watches plug / unplug. */
    public static void init(Context c) {
        if (app != null || c == null) return;
        app = c.getApplicationContext() != null ? c.getApplicationContext() : c;
        onCache = on();
        try { Nv151Usb.init(app); } catch (Throwable t) { Log.w(TAG, "usb151 " + t); }   // 1.22 vc22 Driver NovarioN receivers
        if (Build.VERSION.SDK_INT < 23) return;
        try {
            am().registerAudioDeviceCallback(new AudioDeviceCallback() {
                @Override public void onAudioDevicesAdded(AudioDeviceInfo[] a) {
                    for (AudioDeviceInfo d : a) if (d.getType() == AudioDeviceInfo.TYPE_USB_DEVICE || d.getType() == AudioDeviceInfo.TYPE_USB_HEADSET) Nv151Usb.onUsbAudioAdded();   // 1.22
                    apply();
                }
                @Override public void onAudioDevicesRemoved(AudioDeviceInfo[] r) {
                    boolean usbGone = false;
                    for (AudioDeviceInfo d : r) if (d.getType() == AudioDeviceInfo.TYPE_USB_DEVICE || d.getType() == AudioDeviceInfo.TYPE_USB_HEADSET) usbGone = true;
                    if (usbGone) { applied = false; appliedRate = 0; lastReason = Nv148BpPure.R_NODAC; try { Nv119Menu.applyParams(); } catch (Throwable ignored) {} }
                    apply();
                }
            }, NvUtil.MAIN);
        } catch (Throwable t) { Log.w(TAG, "cb " + t.getClass().getSimpleName()); }
        if (onCache) apply();
    }

    /** 1.22: the switch can be turned on = Android 14 bit-perfect available OR a USB DAC for Driver NovarioN is attached. */
    static boolean canEnable() { return reason() == Nv148BpPure.OK || Nv151Usb.dacPresent(); }

    /** Row subtitle. */
    static String state() {
        if (!on()) {
            int r = reason();
            return r == Nv148BpPure.OK || Nv151Usb.dacPresent() ? t("bp148_off") : why(r);
        }
        int bpMode = Nv172BitPerfectPipeline.mode();
        if (bpMode == Nv172BitPerfectPure.MODE_AAUDIO) {   // 1.20 task 242
            try { return Nv242Audio.outputStatus(); } catch (Throwable ignored) {}
        }
        String fmt = Nv172BitPerfectPure.formatLabel(appliedRate, appliedEnc, appliedCh);
        if (Nv172BitPerfectPure.driverAllowed(bpMode)) {   // AUTO / DRIVER: driver first
            if (Nv151Usb.engaged) return Nv151Usb.state();
            if (applied) return Nv151Usb.state() + " · " + t("bp148_active").replace("%s", fmt);   // AUTO fell back to Android 14
            int dr = Nv151Usb.lastReason;   // waiting/ready is not fallback yet; a real failure is
            boolean failed = dr == Nv151Usb.R_DENIED || dr == Nv151Usb.R_UNSUP || dr == Nv151Usb.R_RATE
                    || dr == Nv151Usb.R_FAIL || dr == Nv151Usb.R_NOLIB || dr == Nv151Usb.R_NODAC;
            return failed ? Nv151Usb.state() + " · " + Nv172BitPerfectPipeline.t("bp172_fallback") : Nv151Usb.state();
        }
        if (applied) return t("bp148_active").replace("%s", fmt);
        int r = lastReason == Nv148BpPure.R_OFF ? reason() : lastReason;
        if (r == Nv148BpPure.OK) return t("bp148_wait");
        return why(r) + " · " + Nv172BitPerfectPipeline.t("bp172_fallback");
    }

    static String why(int r) {
        switch (r) {
            case Nv148BpPure.R_SDK: return t("bp148_sdk");
            case Nv148BpPure.R_NODAC: return t("bp148_nodac");
            case Nv148BpPure.R_RATE: return t("bp148_rate").replace("%s", Nv148BpPure.khz(streamRate));
            default: return t("bp148_nobp");
        }
    }
}
