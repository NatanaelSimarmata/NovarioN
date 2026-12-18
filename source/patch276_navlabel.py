# 276 (Nova tes 1.18, 2026-12-17): label Perpustakaan nav kaca MASIH
# terpotong dua sisi (P kiri, n kanan) walau patch271 terpasang terbukti
# di work/ hasil build 1.18 (mask Text 0x18aaa, Nv271NavLabel.sp terpanggil
# di Lambda33). Root cause sebenarnya dua hal yang tidak dihitung 271
# (bukti + angka di NOTES-276.md):
#  1. Slot ditaksir dari lebar layar sistem, padahal LocalDensity aplikasi
#     = density sistem x faktor Ukuran tampilan (100% = 1,0625) x Kepadatan
#     (Nv157Set.density). Slot asli lebih sempit: layar sistem 360dp/100%
#     slot 61,4dp, teks shrink 271 61,5dp. Diperbaiki di sisi Java
#     Nv271NavLabel (composeScreenDp + faktor di kunci cache + MIN 6sp).
#  2. Tiap tab di-clip RoundedCornerShape(50%) di LiquidBottomTabKt
#     (radius 50% dimensi terkecil tab, ~32dp). Label di bawah ikon ada di
#     zona lengkung bawah clip: lebar bebas di garis bawah glyph hanya
#     slot - ~11dp, jadi ujung label pas-slot dipotong lengkung dua sisi
#     tanpa ellipsis. Di sini clip tab 50% -> 25% (inset <0,3dp/sisi).
#     Kapsul kaca, indikator lens, mini player tidak berubah; yang berubah
#     hanya bentuk clip/ripple tiap tab (tetap membulat).
# Api Petir, login, QuickSearch, Back tidak disentuh.
_nv276 = 'java/com/novarion/app/nv/'
_h276 = open(os.path.join(B, _nv276 + 'Nv271NavLabel.java'), encoding='utf-8').read()
for _n276 in ['public static float sp(String text)', 'static float composeScreenDp(',
              'Nv157Set.density()', 'static float fallbackSp(', 'MIN_SP = 6f']:
    assert _n276 in _h276, '276 Nv271NavLabel missing ' + _n276

_p = smali('com/metrolist/music/ui/component/backdrop/catalog/components/LiquidBottomTabKt')
rep(_p,
    '    .line 117\n'
    '    .line 118\n'
    '    const/16 v7, 0x32\n\n'
    '    .line 119\n'
    '    .line 120\n'
    '    invoke-static {v7}, Landroidx/compose/foundation/shape/RoundedCornerShapeKt;->RoundedCornerShape(I)Landroidx/compose/foundation/shape/RoundedCornerShape;\n',
    '    .line 117\n'
    '    .line 118\n'
    '    const/16 v7, 0x19    # 276 clip tab 25%: label Perpustakaan tidak dipotong lengkung clip 50%\n\n'
    '    .line 119\n'
    '    .line 120\n'
    '    invoke-static {v7}, Landroidx/compose/foundation/shape/RoundedCornerShapeKt;->RoundedCornerShape(I)Landroidx/compose/foundation/shape/RoundedCornerShape;\n',
    tag='276 clip tab nav 25%')
