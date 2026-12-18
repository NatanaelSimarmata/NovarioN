#!/usr/bin/env python3
"""221: (a) Jumlah kaca Tinggi luas (Nova 17:30): kaca makin bening di
tab/menu/obrolan/pesan/tombol/kartu lagu-album-artis/bilah bawah/mini
player via permukaan skema translusen berjenjang (sebagian tetap lebih
pekat bergradasi halus, tidak semua bening total, teks terbaca).
Normal persis sekarang, Rendah polos solid (220).
(b) Pustaka -> Perpustakaan di seluruh UI Bahasa Indonesia (Nova 17:31),
bahasa lain tetap, fungsi tidak berubah."""
import os, glob
B = os.path.dirname(os.path.abspath(__file__))
NV = os.path.join(B, 'java/com/novarion/app/nv')

# (a) Tinggi glassify in theme adjust
p = os.path.join(NV, 'Nv105Theme.java'); s = open(p).read()
old = '        if (r != null && Nv174Ui.glassAmtMode() == 2) r = flatten220(r);   // 220 Rendah solid'
new = '''        if (r != null && Nv174Ui.glassAmtMode() == 2) r = flatten220(r);   // 220 Rendah solid
        else if (r != null && Nv174Ui.glassAmtMode() == 0) r = glassify221(r);   // 221 Tinggi bening'''
if new not in s:
    assert old in s; s = s.replace(old, new, 1)
anchor = '    static volatile String tabsKey;'
glassify = '''    /** 221 Tinggi: permukaan kaca bening berjenjang (tab/menu/obrolan/
     *  pesan/tombol/kartu/bilah bawah/mini player memakai skema ini);
     *  sebagian tetap lebih pekat agar bergradasi halus dan teks terbaca. */
    static ColorScheme glassify221(ColorScheme o) {
        java.util.function.LongUnaryOperator a59 = v -> (v & 0x00FFFFFFL) | 0x59000000L;
        java.util.function.LongUnaryOperator a66 = v -> (v & 0x00FFFFFFL) | 0x66000000L;
        java.util.function.LongUnaryOperator a80 = v -> (v & 0x00FFFFFFL) | 0x80000000L;
        java.util.function.LongUnaryOperator a99 = v -> (v & 0x00FFFFFFL) | 0x99000000L;
        return new ColorScheme(
                o.primary, o.onPrimary, a80.applyAsLong(o.primaryContainer), o.onPrimaryContainer, o.inversePrimary,
                o.secondary, o.onSecondary, a80.applyAsLong(o.secondaryContainer), o.onSecondaryContainer,
                o.tertiary, o.onTertiary, a80.applyAsLong(o.tertiaryContainer), o.onTertiaryContainer,
                o.background, o.onBackground, o.surface, o.onSurface,
                a59.applyAsLong(o.surfaceVariant), o.onSurfaceVariant, o.surfaceTint,
                a99.applyAsLong(o.inverseSurface), o.inverseOnSurface,
                o.error, o.onError, a80.applyAsLong(o.errorContainer), o.onErrorContainer,
                o.outline, a66.applyAsLong(o.outlineVariant), o.scrim,
                a66.applyAsLong(o.surfaceBright), a59.applyAsLong(o.surfaceDim),
                a66.applyAsLong(o.surfaceContainer), a80.applyAsLong(o.surfaceContainerHigh),
                a99.applyAsLong(o.surfaceContainerHighest), a59.applyAsLong(o.surfaceContainerLow),
                a59.applyAsLong(o.surfaceContainerLowest),
                o.primaryFixed, o.primaryFixedDim, o.onPrimaryFixed, o.onPrimaryFixedVariant,
                o.secondaryFixed, o.secondaryFixedDim, o.onSecondaryFixed, o.onSecondaryFixedVariant,
                o.tertiaryFixed, o.tertiaryFixedDim, o.onTertiaryFixed, o.onTertiaryFixedVariant);
    }

'''
if 'glassify221(ColorScheme' not in s:
    assert anchor in s; s = s.replace(anchor, glassify + anchor, 1)
open(p, 'w').write(s); print('OK221 glassify')

# (b) Perpustakaan: Indonesian UI strings in java + values-in
def rename(path):
    s = open(path, encoding='utf-8').read(); o = s
    s = s.replace('Perpustakaan', '\x01').replace('perpustakaan', '\x02')
    for a, b in [('Pustakamu', 'Perpustakaanmu'), ('pustakamu', 'perpustakaanmu'),
                 ('Pustaka', 'Perpustakaan'), ('pustaka', 'perpustakaan')]:
        s = s.replace(a, b)
    s = s.replace('\x01', 'Perpustakaan').replace('\x02', 'perpustakaan')
    if s != o:
        open(path, 'w', encoding='utf-8').write(s); return 1
    return 0

n = 0
for f in glob.glob(os.path.join(NV, '*.java')):
    n += rename(f)
for f in glob.glob(os.path.join(B, 'dec/res/values-in/*.xml')):
    n += rename(f)
for f in glob.glob(os.path.join(B, 'res_add/**/*.xml'), recursive=True):
    n += rename(f)
print('OK221 Perpustakaan files changed:', n)
print('patch221 done')
