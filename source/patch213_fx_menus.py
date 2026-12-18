#!/usr/bin/env python3
"""213 (Nova 2026-12-15 15:52 + koreksi 15:53): three new Tampilan &
antarmuka choice cards, same 3-option style:
1. Cahaya tombol pemutar: Penuh (bright as now) | Normal (dimmer) |
   Nonaktif (no button/bar glow).
2. Efek 3D: 3D (interactive card + water follows) | Normal (card still,
   water/mist stay) | Nonaktif (Kartu layer off, pill locked).
3. Efek piringan: Penuh (spin+light full) | Normal (calmer/slower) |
   Nonaktif = NO Piringan layer at all (Nova koreksi), pill locked.
Mode pattern: Efisien rata kanan locked (all Nonaktif), Netral rata
tengah (all Normal, free), Turbo rata kiri (Penuh/3D/Penuh, free).
Clasic always available so the player is never empty. Back untouched."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if old not in s and new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK213', name)

edit('Nv174Ui.java', [
("""    static final String K_BIG = "nv174_big_touch";""",
 """    static final String K_BIG = "nv174_big_touch";
    static final String K_GLOW = "nv213_glow";       // 213 Cahaya tombol pemutar
    static final String K_FX3D = "nv213_fx3d";       // 213 Efek 3D
    static final String K_FXV = "nv213_fxvinyl";     // 213 Efek piringan"""),
# i18n (id/en full, others concise)
("""        Nv105T.p("ui174_on", "On", "Aktif\"""",
 """        Nv105T.p("ui213_glow", "Player button glow", "Cahaya tombol pemutar", "Lueur des boutons", "Lejátszógomb-fény", "再生ボタンの光", "播放按鈕光暈");
        Nv105T.p("ui213_glow_d", "Glow on play buttons, progress and volume bars", "Cahaya di tombol putar, bar durasi dan volume", "Lueur sur les boutons, la progression et le volume", "Fény a gombokon és sávokon", "再生ボタンとバーの光", "播放按鈕與進度/音量條的光暈");
        Nv105T.p("ui213_normal", "Normal", "Normal", "Normal", "Normál", "通常", "一般");
        Nv105T.p("ui213_3d", "3D effect", "Efek 3D", "Effet 3D", "3D hatás", "3Dエフェクト", "3D 效果");
        Nv105T.p("ui213_3d_d", "3D: drag the Kartu card, water follows. Normal: still card. Off: no Kartu layer", "3D: kartu bisa diseret, air mengikuti. Normal: kartu diam. Nonaktif: tanpa layer Kartu", "3D : carte interactive. Normal : carte fixe. Off : pas de couche Kartu", "3D: interaktív kártya. Normál: álló. Ki: nincs Kartu", "3D：カードを操作、水が追従。通常：静止。オフ：Kartuなし", "3D：可拖動卡片、水面跟隨。一般：靜止。關閉：無 Kartu 層");
        Nv105T.p("ui213_3d_opt", "3D", "3D", "3D", "3D", "3D", "3D");
        Nv105T.p("ui213_vinyl", "Vinyl effect", "Efek piringan", "Effet vinyle", "Bakelit hatás", "レコードエフェクト", "唱片效果");
        Nv105T.p("ui213_vinyl_d", "Full: spinning record with light. Normal: calmer. Off: no Piringan layer", "Penuh: piringan berputar bercahaya. Normal: lebih tenang. Nonaktif: tanpa layer Piringan", "Plein : vinyle tournant. Normal : plus calme. Off : pas de couche Piringan", "Teljes: forgó bakelit. Normál: nyugodtabb. Ki: nincs Piringan", "フル：回転と光。通常：穏やか。オフ：Piringanなし", "完整：唱片旋轉與光。一般：較平靜。關閉：無 Piringan 層");
        Nv105T.p("ui213_nonaktif", "Off", "Nonaktif", "Désactivé", "Ki", "オフ", "關閉");
        Nv105T.p("ui213_layer_off", "This layer is off in Tampilan & antarmuka settings", "Layer ini nonaktif di pengaturan Tampilan & antarmuka", "Couche désactivée dans les réglages", "Ez a réteg ki van kapcsolva", "このレイヤーはオフです", "此層已在設定中關閉");
        Nv105T.p("ui174_on", "On", "Aktif\""""),
# cache + getters
("""    static volatile long cacheAt; static volatile int cDen=-1,cRad=-1,cMot=-1,cGla=-1,cHap=-1,cCon=-1,cBig=-1;""",
 """    static volatile long cacheAt; static volatile int cDen=-1,cRad=-1,cMot=-1,cGla=-1,cHap=-1,cCon=-1,cBig=-1;
    static volatile int cGlow=0,cFx3d=0,cFxV=0;   // 213"""),
("""        cBig=getBool(K_BIG,Nv174UiPure.BIG_TOUCH_DEFAULT)?1:0; cacheAt=System.currentTimeMillis();""",
 """        cBig=getBool(K_BIG,Nv174UiPure.BIG_TOUCH_DEFAULT)?1:0;
        cGlow=getInt(K_GLOW,0); cFx3d=getInt(K_FX3D,0); cFxV=getInt(K_FXV,0);   // 213 default Penuh/3D
        cacheAt=System.currentTimeMillis();"""),
("""    public static int minRowDp() { return Nv174UiPure.minRowDp(bigTouch()); }""",
 """    public static int minRowDp() { return Nv174UiPure.minRowDp(bigTouch()); }
    /** 213: 0 Penuh/3D, 1 Normal, 2 Nonaktif. */
    public static int glowMode() { if(!fresh()) fill(); return cGlow; }
    public static int fx3dMode() { if(!fresh()) fill(); return cFx3d; }
    public static int fxVinylMode() { if(!fresh()) fill(); return cFxV; }
    public static String layerOffNote() { return t("ui213_layer_off"); }"""),
# presets include the three
("""            if (mode == Nv157SetPure.EFISIEN) {
                e.putInt(K_DENSITY, 2).putInt(K_RADIUS, 2)
                 .putInt(K_MOTION, 2).putInt(K_GLASS, 2)
                 .putBoolean(K_HAPTIC, true).putBoolean(K_CONTRAST, true)
                 .putBoolean(K_BIG, false);
            } else if (mode == Nv157SetPure.TURBO) {
                e.putInt(K_DENSITY, 0).putInt(K_RADIUS, 0)
                 .putInt(K_MOTION, 0).putInt(K_GLASS, 0);
            } else {
                e.putInt(K_DENSITY, 1).putInt(K_RADIUS, 1)
                 .putInt(K_MOTION, 1).putInt(K_GLASS, 1);
            }""",
 """            if (mode == Nv157SetPure.EFISIEN) {
                e.putInt(K_DENSITY, 2).putInt(K_RADIUS, 2)
                 .putInt(K_MOTION, 2).putInt(K_GLASS, 2)
                 .putBoolean(K_HAPTIC, true).putBoolean(K_CONTRAST, true)
                 .putBoolean(K_BIG, false)
                 .putInt(K_GLOW, 2).putInt(K_FX3D, 2).putInt(K_FXV, 2);   // 213
            } else if (mode == Nv157SetPure.TURBO) {
                e.putInt(K_DENSITY, 0).putInt(K_RADIUS, 0)
                 .putInt(K_MOTION, 0).putInt(K_GLASS, 0)
                 .putInt(K_GLOW, 0).putInt(K_FX3D, 0).putInt(K_FXV, 0);   // 213
            } else {
                e.putInt(K_DENSITY, 1).putInt(K_RADIUS, 1)
                 .putInt(K_MOTION, 1).putInt(K_GLASS, 1)
                 .putInt(K_GLOW, 1).putInt(K_FX3D, 1).putInt(K_FXV, 1);   // 213
            }"""),
# cards after glass card
("""        col.addView(choiceCard(a, th, t("ui174_glass"), t("ui174_glass_d"),
                new String[]{t("ui174_penuh"), t("ui174_lembut"), t("ui174_mati")}, glassMode(),
                new Setter() { public void set(int v) { putInt(K_GLASS, v); } }));""",
 """        col.addView(choiceCard(a, th, t("ui174_glass"), t("ui174_glass_d"),
                new String[]{t("ui174_penuh"), t("ui174_lembut"), t("ui174_mati")}, glassMode(),
                new Setter() { public void set(int v) { putInt(K_GLASS, v); } }));
        col.addView(choiceCard(a, th, t("ui213_glow"), t("ui213_glow_d"),   // 213
                new String[]{t("ui174_penuh"), t("ui213_normal"), t("ui213_nonaktif")}, glowMode(),
                new Setter() { public void set(int v) { putInt(K_GLOW, v); } }));
        col.addView(choiceCard(a, th, t("ui213_3d"), t("ui213_3d_d"),   // 213
                new String[]{t("ui213_3d_opt"), t("ui213_normal"), t("ui213_nonaktif")}, fx3dMode(),
                new Setter() { public void set(int v) { putInt(K_FX3D, v); } }));
        col.addView(choiceCard(a, th, t("ui213_vinyl"), t("ui213_vinyl_d"),   // 213
                new String[]{t("ui174_penuh"), t("ui213_normal"), t("ui213_nonaktif")}, fxVinylMode(),
                new Setter() { public void set(int v) { putInt(K_FXV, v); } }));"""),
])

# layer availability + tap guards (Clasic always safe)
edit('Nv147Pt.java', [
("""    static int view() {
        // r22 task 8: Audio tab removed — Piringan is the only non-video view, and Efisien
        // locks to Piringan (saved pt147_view kept untouched; legacy Audio maps to Piringan).
        return Nv176PlayerPure.effView(Nv159Set.locked(), rawView());
    }""",
 """    static int view() {
        // 212 Efisien = Clasic only. 213: Efek 3D Nonaktif = no Kartu,
        // Efek piringan Nonaktif = no Piringan; Clasic always safe.
        int v = Nv176PlayerPure.effView(Nv159Set.locked(), rawView());
        try {
            if (v == Nv147PtPure.VIEW_KARTU && Nv174Ui.fx3dMode() == 2) v = Nv147PtPure.VIEW_GAMBAR;
            if (v == Nv147PtPure.VIEW_VINYL && Nv174Ui.fxVinylMode() == 2) v = Nv147PtPure.VIEW_GAMBAR;
        } catch (Throwable ignored) {}
        return v;
    }"""),
("""        // 212: Efisien = Clasic only; Kartu/Piringan taps explain the lock
        if (Nv159Set.locked() && disp != 2) { Nv158Set.toastLocked(); return; }""",
 """        // 212: Efisien = Clasic only; Kartu/Piringan taps explain the lock
        if (Nv159Set.locked() && disp != 2) { Nv158Set.toastLocked(); return; }
        // 213: layer switched off in Tampilan & antarmuka
        try {
            if ((disp == 0 && Nv174Ui.fx3dMode() == 2) || (disp == 1 && Nv174Ui.fxVinylMode() == 2)) {
                NvUtil.toast(Nv174Ui.layerOffNote()); return;
            }
        } catch (Throwable ignored) {}"""),
])

# pill dim + glow scale + 3D normal + vinyl normal
edit('Nv145PlView.java', [
("""            boolean effLock = Nv157Mode.efisien();   // 212: Clasic only
            for (int i = 0; i < n; i++) {
                float sx = r.left + pad + segW * (i + 0.5f);
                boolean on = i == sel;
                int col = on ? 0xFFFFFFFF : (effLock && i != 2) ? 0x4DFFFFFF : 0xB3FFFFFF;""",
 """            boolean effLock = Nv157Mode.efisien();   // 212: Clasic only
            for (int i = 0; i < n; i++) {
                float sx = r.left + pad + segW * (i + 0.5f);
                boolean on = i == sel;
                boolean segOff = (effLock && i != 2)   // 213 layer off
                        || (i == 0 && Nv174Ui.fx3dMode() == 2)
                        || (i == 1 && Nv174Ui.fxVinylMode() == 2);
                int col = on ? 0xFFFFFFFF : segOff ? 0x4DFFFFFF : 0xB3FFFFFF;"""),
# glow scale helper + glowBar
("""        /** 206 glowing filled bar: wide soft halo under a bright gradient core. */
        void glowBar(Canvas c, RectF track, float frac, float cy) {""",
 """        /** 213 Cahaya tombol: 0 Penuh, 1 Normal (dimmer), 2 Nonaktif. */
        float glowScale() { int g = Nv174Ui.glowMode(); return g == 2 ? 0f : g == 1 ? 0.42f : 1f; }
        int ga(int a) { return (int) (a * glowScale()); }

        /** 206 glowing filled bar: wide soft halo under a bright gradient core. */
        void glowBar(Canvas c, RectF track, float frac, float cy) {"""),
("""                tmpR.set(track.left, cy - dp(7), fx, cy + dp(7));
                p.setShader(barGrad); p.setAlpha(90);   // spreading halo
                c.drawRoundRect(tmpR, dp(7), dp(7), p);
                tmpR.set(track.left, cy - dp(4.5f), fx, cy + dp(4.5f));
                p.setAlpha(150);""",
 """                tmpR.set(track.left, cy - dp(7), fx, cy + dp(7));
                p.setShader(barGrad); p.setAlpha(ga(90));   // spreading halo (213)
                c.drawRoundRect(tmpR, dp(7), dp(7), p);
                tmpR.set(track.left, cy - dp(4.5f), fx, cy + dp(4.5f));
                p.setAlpha(ga(150));"""),
("""            glow(c, fx, cy, dp(17), gamB, 170);   // glowing knob""",
 """            glow(c, fx, cy, dp(17), gamB, ga(170));   // glowing knob (213)"""),
# transport/bottom halos (Clasic)
("""            glow(c, w * 0.21f, yTransport, dp(46), gamB, 110);
            glow(c, w / 2f, yTransport, dp(58), gamB, 160);
            glow(c, w * 0.79f, yTransport, dp(46), gamB, 110);""",
 """            glow(c, w * 0.21f, yTransport, dp(46), gamB, ga(110));
            glow(c, w / 2f, yTransport, dp(58), gamB, ga(160));
            glow(c, w * 0.79f, yTransport, dp(46), gamB, ga(110));"""),
("""            glow(c, w * 0.20f, iconCy, dp(30), gamB, 80);   // 206 bottom icons glow
            glow(c, w * 0.80f, iconCy, dp(30), gamB, 80);
            glow(c, w / 2f, iconCy, dp(30), gamB, 80);""",
 """            glow(c, w * 0.20f, iconCy, dp(30), gamB, ga(80));   // 206/213
            glow(c, w * 0.80f, iconCy, dp(30), gamB, ga(80));
            glow(c, w / 2f, iconCy, dp(30), gamB, ga(80));"""),
# transport halos (Kartu)
("""            glow(c, w * 0.27f, yTransport, dp(48), gamB, 100);   // 206 halos
            glow(c, w * 0.73f, yTransport, dp(48), gamB, 100);
            glow(c, w / 2f, yTransport, dp(66), gamB, 190);""",
 """            glow(c, w * 0.27f, yTransport, dp(48), gamB, ga(100));   // 206/213 halos
            glow(c, w * 0.73f, yTransport, dp(48), gamB, ga(100));
            glow(c, w / 2f, yTransport, dp(66), gamB, ga(190));"""),
# Efek 3D Normal: no card interaction
("""                    else if (layout == Nv145PlPure.LAYOUT_KARTU && !lyricsOpen
                            && kartuRect.contains(x, y)) {   // 209 drag rotates card in place""",
 """                    else if (layout == Nv145PlPure.LAYOUT_KARTU && !lyricsOpen
                            && Nv174Ui.fx3dMode() == 0   // 213: Normal = still card
                            && kartuRect.contains(x, y)) {   // 209 drag rotates card in place"""),
# Efek piringan Normal: calmer spin (half rate), Penuh as now
("""            Nv145PlPure.spinInto(spinOut, spinA, spinV, now.playing && active && !efisien, dt);""",
 """            // 213 Efek piringan Normal = calmer half-rate spin
            long spinDt = Nv174Ui.fxVinylMode() == 1 ? dt / 2 : dt;
            Nv145PlPure.spinInto(spinOut, spinA, spinV, now.playing && active && !efisien, spinDt);"""),
])
print('patch213 done')
