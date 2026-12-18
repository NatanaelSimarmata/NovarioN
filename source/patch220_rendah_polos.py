#!/usr/bin/env python3
"""220 (Nova 17:21 rincian Rendah): Jumlah kaca Rendah luas seluruh app:
palet solid tanpa gradasi/kaca/blur/efek mahal, polos dan ringan (kartu
Spotify + bilah bawah contoh bertanda biru). Foto tetap tampil tanpa
efek di atasnya. Normal persis sekarang. Tinggi sementara kaca lebih
banyak, rincian pasti menunggu Nova."""
import os
NV = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'java/com/novarion/app/nv')
def edit(name, pairs):
    p = os.path.join(NV, name); s = open(p).read()
    for old, new in pairs:
        if new in s: continue
        assert old in s, f'{name}: NOT FOUND {old[:90]!r}'
        s = s.replace(old, new, 1)
    open(p, 'w').write(s); print('OK220', name)

# no theme art / photo backdrop in Rendah (solid palette background)
edit('Nv110Bg.java', [
('''            if (NvCtx.ctx() == null || !Nv105Theme.configured()) return false;''',
 '''            if (NvCtx.ctx() == null || !Nv105Theme.configured()) return false;
            if (Nv174Ui.glassAmtMode() == 2) return false;   // 220 Rendah polos tanpa art'''),
])

# flatten scheme surfaces to opaque solid palette colours in Rendah
edit('Nv105Theme.java', [
('''        ColorScheme r = adjustB(cs);''',
 '''        ColorScheme r = adjustB(cs);
        if (r != null && Nv174Ui.glassAmtMode() == 2) r = flatten220(r);   // 220 Rendah solid'''),
('''    static volatile String tabsKey;''',
 '''    /** 220 Rendah: semua permukaan opak solid warna palet, tanpa kaca/
     *  transparansi/gradasi (kartu, sheet, dialog, bilah bawah, menu). */
    static ColorScheme flatten220(ColorScheme o) {
        java.util.function.LongFunction<Long> op =
                v -> (v & 0x00FFFFFFL) | 0xFF000000L;
        return new ColorScheme(
                o.primary, o.onPrimary, op.apply(o.primaryContainer), o.onPrimaryContainer, o.inversePrimary,
                o.secondary, o.onSecondary, op.apply(o.secondaryContainer), o.onSecondaryContainer,
                o.tertiary, o.onTertiary, op.apply(o.tertiaryContainer), o.onTertiaryContainer,
                op.apply(o.background), o.onBackground, op.apply(o.surface), o.onSurface,
                op.apply(o.surfaceVariant), o.onSurfaceVariant, o.surfaceTint,
                op.apply(o.inverseSurface), o.inverseOnSurface,
                o.error, o.onError, op.apply(o.errorContainer), o.onErrorContainer,
                o.outline, op.apply(o.outlineVariant), o.scrim,
                op.apply(o.surfaceBright), op.apply(o.surfaceDim),
                op.apply(o.surfaceContainer), op.apply(o.surfaceContainerHigh),
                op.apply(o.surfaceContainerHighest), op.apply(o.surfaceContainerLow),
                op.apply(o.surfaceContainerLowest),
                o.primaryFixed, o.primaryFixedDim, o.onPrimaryFixed, o.onPrimaryFixedVariant,
                o.secondaryFixed, o.secondaryFixedDim, o.onSecondaryFixed, o.onSecondaryFixedVariant,
                o.tertiaryFixed, o.tertiaryFixedDim, o.onTertiaryFixed, o.onTertiaryFixedVariant);
    }

    static volatile String tabsKey;'''),
])

# player: Rendah no glow at all (solid), Normal untouched
edit('Nv145PlView.java', [
('        float glowScale() { int g = Nv174Ui.glowMode(); return g == 2 ? 0f : g == 1 ? 0.42f : 1f; }',
 '        float glowScale() { if (Nv174Ui.glassAmtMode() == 2) return 0f;   // 220 Rendah tanpa cahaya\n            int g = Nv174Ui.glowMode(); return g == 2 ? 0f : g == 1 ? 0.42f : 1f; }'),
])
print('patch220 done')
