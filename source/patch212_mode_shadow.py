#!/usr/bin/env python3
"""212 (Nova 2026-12-15 15:45-15:46): 1.15g items 1-5 ALL T.
1) Kartu shadow follows the drag: water shadow, depth edge, reflection and
   ambient glow shift with kartuRotX/Y (same direction as the finger),
   spring back with the card.
2) Mode Efisien/Netral/Turbo presets for Tampilan & antarmuka:
   Efisien = rata kanan LOCKED (Lega/Bulat/Mati/Mati, Getaran Aktif,
   Teks jelas Aktif, Target Mati) + player layer Clasic only
   (Kartu/Piringan locked, pill dimmed, tap explains; saved view kept,
   restored on leaving Efisien via existing snapshot).
   Netral = rata tengah on entry (Nyaman/Lembut/Dikurangi/Lembut), free after.
   Turbo = rata kiri on entry (Rapat/Tajam/Penuh/Penuh), free after.
   Toggles in Netral/Turbo keep last value, free. Back path untouched.
Run once on 1.15h."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if old not in s and new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK212', name)

# ---- 1) Kartu shadow follows drag direction
edit('Nv145PlView.java', [
# ambient glow + water shadow shift with rotation (drag right -> shadow right)
("""            glow(c, w / 2f, (cy0 + cy1) / 2f, cardW * 0.95f, gamA, 130);
            glow(c, w / 2f, cy1, cardW * 0.72f, gamB, 90);""",
 """            // 212: shadow/glow follow the drag (Nova saran item 1)
            float shX = kartuRotY * dp(1.5f), shY = -kartuRotX * dp(1.1f);
            glow(c, w / 2f + shX * 0.4f, (cy0 + cy1) / 2f + shY * 0.4f, cardW * 0.95f, gamA, 130);
            glow(c, w / 2f + shX * 0.6f, cy1 + shY * 0.5f, cardW * 0.72f, gamB, 90);"""),
("""            // soft shadow the floating card casts on the water
            glow(c, w / 2f, cy1 + dp(10), cardW * 0.55f, 0xFF000000, 170);""",
 """            // soft shadow the floating card casts on the water; 212 it
            // moves with the card tilt (same direction as the finger) and
            // deepens while tilted, springs back with the card
            float tilt = Math.min(1f, (Math.abs(kartuRotY) + Math.abs(kartuRotX)) / 36f);
            glow(c, w / 2f + shX, cy1 + dp(10) + shY, cardW * (0.55f + tilt * 0.10f),
                    0xFF000000, 170 + (int) (tilt * 60));"""),
# reflection strips lean with the card
("""                        float dx = (float) Math.sin(ph * 2.6f - i * 0.55f)
                                * dp(2 + t * 9);""",
 """                        float dx = (float) Math.sin(ph * 2.6f - i * 0.55f)
                                * dp(2 + t * 9) + shX * (0.35f + t * 0.45f);   // 212"""),
# depth edge offset follows angle
("""            kartuQuad.rewind();
            kartuQuad.moveTo(q[0] + dp(9), q[1] + dp(7));
            kartuQuad.lineTo(q[2] + dp(9), q[3] + dp(7));
            kartuQuad.lineTo(q[4] + dp(9), q[5] + dp(7));
            kartuQuad.lineTo(q[6] + dp(9), q[7] + dp(7));""",
 """            float deX = dp(9) + kartuRotY * dp(0.35f), deY = dp(7) - kartuRotX * dp(0.3f);   // 212
            kartuQuad.rewind();
            kartuQuad.moveTo(q[0] + deX, q[1] + deY);
            kartuQuad.lineTo(q[2] + deX, q[3] + deY);
            kartuQuad.lineTo(q[4] + deX, q[5] + deY);
            kartuQuad.lineTo(q[6] + deX, q[7] + deY);"""),
# pill: locked segments dimmed in Efisien (Clasic only)
("""            for (int i = 0; i < n; i++) {
                float sx = r.left + pad + segW * (i + 0.5f);
                boolean on = i == sel;
                int col = on ? 0xFFFFFFFF : 0xB3FFFFFF;""",
 """            boolean effLock = Nv157Mode.efisien();   // 212: Clasic only
            for (int i = 0; i < n; i++) {
                float sx = r.left + pad + segW * (i + 0.5f);
                boolean on = i == sel;
                int col = on ? 0xFFFFFFFF : (effLock && i != 2) ? 0x4DFFFFFF : 0xB3FFFFFF;"""),
])

# ---- 2a) Efisien effective view = Clasic (VIEW_GAMBAR)
edit('Nv176PlayerPure.java', [
("""    public static int effView(boolean efisienLocked, int rawView) {
        return Nv147PtPure.view(rawView);   // 202: Efisien no longer locks Clasic (legacy Video lock removed)
    }""",
 """    public static int effView(boolean efisienLocked, int rawView) {
        // 212 (Nova 15:45): Efisien layer = Clasic only, Kartu/Piringan locked
        // (saved pt147_view kept untouched, restored on leaving Efisien).
        return efisienLocked ? Nv147PtPure.VIEW_GAMBAR : Nv147PtPure.view(rawView);
    }"""),
])
edit('Nv159SetPure.java', [
("""    public static int effView(int mode, int rawView) {
        if (locked(mode)) return Nv147PtPure.VIEW_AUDIO;
        return Nv147PtPure.view(rawView);
    }""",
 """    public static int effView(int mode, int rawView) {
        if (locked(mode)) return Nv147PtPure.VIEW_GAMBAR;   // 212: Clasic only in Efisien
        return Nv147PtPure.view(rawView);
    }"""),
])

# ---- 2b) pill tap guard + note text Clasic
edit('Nv147Pt.java', [
("""    static void apply(Function1 onSelect, int disp) {
        // 196: no tap path to Video in any mode; a stale Video state is forced back to Piringan""",
 """    static void apply(Function1 onSelect, int disp) {
        // 212: Efisien = Clasic only; Kartu/Piringan taps explain the lock
        if (Nv159Set.locked() && disp != 2) { Nv158Set.toastLocked(); return; }
        // 196: no tap path to Video in any mode; a stale Video state is forced back to Piringan"""),
])
edit('Nv159Set.java', [
("""        Nv105T.p("set159_audio_only", "Vinyl view only in Efficient mode",
                "Tampilan Piringan saja di Mode Efisien",
                "Vue Vinyle uniquement en mode Économe",
                "Csak Bakelit nézet Takarékos módban",
                "省電力モードではレコード表示のみ",
                "省電模式下僅唱片檢視");""",
 """        Nv105T.p("set159_audio_only", "Clasic view only in Efficient mode",
                "Tampilan Clasic saja di Mode Efisien",
                "Vue Clasic uniquement en mode Économe",
                "Csak Clasic nézet Takarékos módban",
                "省電力モードではClasic表示のみ",
                "省電模式下僅Clasic檢視");"""),
])
edit('Nv157Set.java', [
('tampilan Piringan saja (semua kembali seperti semula di Netral)',
 'tampilan Clasic saja (semua kembali seperti semula di Netral)'),
('Vinyl view only (all restored in Neutral)',
 'Clasic view only (all restored in Neutral)'),
])

# ---- 2c) UI presets + lock in Nv174Ui
edit('Nv174Ui.java', [
# preset API + lock guard on writes
("""    static void putInt(String k, int v) {""",
 """    // 212 (Nova 15:45): Mode presets — Efisien rata kanan terkunci,
    // Netral rata tengah, Turbo rata kiri (keduanya bebas diubah sesudahnya)
    public static boolean uiLocked() { return Nv157Mode.efisien(); }

    /** Apply the Mode preset for Tampilan & antarmuka. Called on every mode
     *  change (Nv158Set.setMode) and at start while Efisien (lock holds). */
    public static void applyModePreset(int mode) {
        try {
            SharedPreferences p = sp(); if (p == null) return;
            SharedPreferences.Editor e = p.edit();
            if (mode == Nv157SetPure.EFISIEN) {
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
            }
            e.apply();
            changed();
        } catch (Throwable t) { Log.w(TAG, "preset", t); }
    }

    static void putInt(String k, int v) {
        if (uiLocked()) { Nv158Set.toastLocked(); return; }   // 212"""),
("""    static void putBool(String k, boolean v) {""",
 """    static void putBool(String k, boolean v) {
        if (uiLocked()) { Nv158Set.toastLocked(); return; }   // 212"""),
# locked note under header + dim cards
("""        col.addView(head);

        // choice cards""",
 """        col.addView(head);
        if (uiLocked()) {   // 212: jelas terkunci di Efisien
            TextView lk = Nv120.tv(a, "\\uD83D\\uDD12 " + Nv158Set.lockedNote(), 13.5f, th.fg2, true);
            lk.setPadding(Nv120.dp(a, 4), Nv120.dp(a, 12), Nv120.dp(a, 4), 0);
            col.addView(lk);
        }

        // choice cards"""),
# choice chips dimmed + click explains when locked
("""            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (idx == selected) return;""",
 """            if (uiLocked() && !sel) chip.setAlpha(0.45f);   // 212
            chip.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (uiLocked()) { Nv158Set.toastLocked(); return; }   // 212
                    if (idx == selected) return;"""),
# toggle rows dimmed + click explains when locked
("""        r.setClickable(true);
        r.setContentDescription(title + ": " + (on ? t("ui174_on") : t("ui174_mati")));
        r.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                toggle.set(!on);""",
 """        r.setClickable(true);
        if (uiLocked()) r.setAlpha(0.75f);   // 212
        r.setContentDescription(title + ": " + (on ? t("ui174_on") : t("ui174_mati")));
        r.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (uiLocked()) { Nv158Set.toastLocked(); return; }   // 212
                toggle.set(!on);"""),
])

# ---- 2d) hook preset into mode change + start-while-Efisien
edit('Nv158Set.java', [
("""        Nv159Set.beforeMode(old, newMode);   // r8-set #4: snapshot theme/view/video before the flip
        Nv157Mode.set(newMode);""",
 """        Nv159Set.beforeMode(old, newMode);   // r8-set #4: snapshot theme/view/video before the flip
        Nv157Mode.set(newMode);
        Nv174Ui.applyModePreset(newMode);   // 212: Efisien kanan terkunci / Netral tengah / Turbo kiri"""),
("""            int act = Nv158SetPure.startAction(Nv157Mode.mode(), hasSnapshot());
            if (act == Nv158SetPure.ACT_SAVE_AND_FORCE) { snapshot(); force(); }
            else if (act == Nv158SetPure.ACT_FORCE_ONLY) force();""",
 """            int act = Nv158SetPure.startAction(Nv157Mode.mode(), hasSnapshot());
            if (act == Nv158SetPure.ACT_SAVE_AND_FORCE) { snapshot(); force(); }
            else if (act == Nv158SetPure.ACT_FORCE_ONLY) force();
            if (locked()) Nv174Ui.applyModePreset(Nv157SetPure.EFISIEN);   // 212: lock holds at start"""),
])
print('patch212 done')
