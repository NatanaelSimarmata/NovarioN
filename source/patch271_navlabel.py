# 271 (Nova 2026-12-16): label "Perpustakaan" di navigasi bawah kaca
# terpotong jadi "erpustak...". Akar masalah: patch269 memasang fontSize
# 10sp + SemiBold di Lambda33, tetapi bit default di mask Text
# (fontSize=4, fontWeight=6, letterSpacing=8, textAlign=10, softWrap=13)
# tidak dibersihkan, jadi nilai itu diabaikan Compose dan label tetap
# labelSmall 11sp + letterSpacing 0,5sp = 79,0dp untuk "Perpustakaan"
# (Plus Jakarta Sans), padahal slot tab +-65,6dp di layar 360dp
# ((360-24 padding luar kapsul-8 padding dalam)/5). Bahkan 10sp SemiBold
# saja 66,8dp, masih meluber. Lihat NOTES-271-nav-label.md.
#
# Perbaikan hanya di label tab LiquidBottomTabs (Lambda33):
#  - mask 0x1affa -> 0x18aaa (bit 4/6/8/10/13 dibersihkan) agar
#    fontSize/fontWeight/letterSpacing/textAlign/softWrap benar-benar dipakai;
#  - fontSize = Nv271NavLabel.sp(teks): auto-shrink hasil ukur teks asli
#    pada 10sp terhadap slot tab layar ini (label pendek tetap 10sp,
#    Perpustakaan/Bibliotheque mengecil secukupnya, batas bawah 7sp);
#  - letterSpacing 0sp (labelSmall 0,5sp dibuang, hemat +-5,5dp);
#  - textAlign Start (5): kotak teks wrap-content dipusatkan Column,
#    jadi label tetap di tengah tab, dan bila tetap meluber ellipsis
#    memotong di AKHIR ("Perpustaka..."), bukan di tengah;
#  - softWrap true eksplisit; overflow tetap Ellipsis (2), maxLines 1.
# Api Petir, Back, Amura, login tidak disentuh.
_nv271 = 'java/com/novarion/app/nv/'
_h271 = open(os.path.join(B, _nv271 + 'Nv271NavLabel.java'), encoding='utf-8').read()
assert 'public static float sp(String text)' in _h271, '271 helper sp harus public (dipanggil smali)'
assert 'static float fit(' in _h271 and 'static float slotDp(' in _h271, '271 helper fit/slot hilang'

_p = smali('com/metrolist/music/ui/component/AppNavigationKt$$ExternalSyntheticLambda33')

# 1) mask default: bersihkan bit fontSize/fontWeight/letterSpacing/textAlign/softWrap
rep(_p,
    '    const v30, 0x1affa\n',
    '    const v30, 0x18aaa\n',
    tag='271 mask label tab')

# 2) fontSize auto-shrink dari teks label (v7), bukan 10sp tetap yang
#    kemarin diabaikan mask dan toh masih meluber untuk Perpustakaan.
rep(_p,
    '    const/16 v11, 0xa\n\n'
    '    invoke-static/range {v11 .. v11}, Landroidx/sqlite/SQLite;->getSp(I)J\n\n'
    '    move-result-wide v11\n',
    '    invoke-static {v7}, Lcom/novarion/app/nv/Nv271NavLabel;->sp(Ljava/lang/String;)F\n\n'
    '    move-result v11\n\n'
    '    invoke-static/range {v11 .. v11}, Landroidx/sqlite/SQLite;->getSp(F)J\n\n'
    '    move-result-wide v11\n',
    tag='271 fontSize auto-shrink label tab')

# 3) letterSpacing 0sp eksplisit (buang 0,5sp dari labelSmall)
rep(_p,
    '    const-wide/16 v16, 0x0\n',
    '    const/16 v16, 0x0\n\n'
    '    invoke-static/range {v16 .. v16}, Landroidx/sqlite/SQLite;->getSp(I)J\n\n'
    '    move-result-wide v16\n',
    tag='271 letterSpacing 0 label tab')

# 4) textAlign Start: ellipsis di akhir, bukan potong tengah;
#    pemusatan tetap oleh Column CenterHorizontally LiquidBottomTab.
rep(_p,
    '    const/16 v18, 0x0\n',
    '    const/16 v18, 0x5\n\n'
    '    invoke-static/range {v18 .. v18}, Landroidx/compose/ui/text/style/TextAlign;->box-impl(I)Landroidx/compose/ui/text/style/TextAlign;\n\n'
    '    move-result-object v18\n',
    tag='271 textAlign Start label tab')

# 5) softWrap true eksplisit (dengan maxLines=1 + Ellipsis yang sudah ada)
rep(_p,
    '    const/16 v21, 0x2\n\n    .line 129\n    .line 130\n    const/16 v22, 0x0\n',
    '    const/16 v21, 0x2\n\n    .line 129\n    .line 130\n    const/16 v22, 0x1\n',
    tag='271 softWrap label tab')
