# 312 (Nova 2026-12-17 14:53): "Pengaturan gagal dibuka saat menekan
# pengaturan YouTube NovarioN" — toast yt152_set_err dari
# Nv152Yt.openSettings. Akar: nav() hanya tahu NavHostController yang
# kebetulan disimpan layar lain (Nv120Pg=nv120page pernah compose,
# Nv119Menu=kartu Playlist Statistik, Nv110Lib=Perpustakaan/Obrolan
# pernah compose). Jalur Beranda -> tile YouTube -> gear (apalagi sejak
# 298 tile tetap tampil saat musik diputar) dan cold start yang langsung
# dipulihkan ke mode YouTube (C6) tidak pernah melewati layar-layar itu,
# jadi nav()==null dan openSettings toast SEBELUM mencoba klik tab asli
# (Nv113.goTab, yang sebenarnya sudah tertangkap dari nav bar).
# Perbaikan: tangkap controller di sumbernya. Lambda57 adalah lambda
# builder graf NavHost (Function1 yang diteruskan ke NavHost(...) di
# Lambda39, f$0 = NavHostController); invoke-nya jalan pada komposisi
# pertama tiap MainActivity, sebelum tab mana pun. Prepend invoke dengan
# Nv152Yt.noteNav(f$0) (public static, dipanggil smali). Sisi Java juga
# menambah sumber cadangan Nv116/Nv146Rc/Nv106Sp/Nv110About di nav().
# Back path + Api Petir tidak disentuh. Lihat NOTES-312-yt-settings.md.
_nv312 = 'java/com/novarion/app/nv/'
_yt312 = open(os.path.join(B, _nv312 + 'Nv152Yt.java'), encoding='utf-8').read()
for _n in ['public static void noteNav(NavHostController n)',
           'NAV312.get()', 'Nv116.NAV.get()', 'Nv146Rc.NAV.get()',
           'Nv106Sp.NAV.get()', 'Nv110About.NAV.get()']:
    assert _n in _yt312, '312 Nv152Yt missing ' + _n
# toast jujur tetap ada sebagai fallback terakhir (bukan dihapus)
assert _yt312.count('toast(t("yt152_set_err"))') == 2, '312 toast yt152_set_err harus tetap 2 jalur'

_p312 = smali('com/metrolist/music/MainActivity$$ExternalSyntheticLambda57')
_s312 = rd(_p312)
# anchor terbukti: f$0 memang NavHostController dan invoke adalah builder graf
assert '.field public final synthetic f$0:Landroidx/navigation/NavHostController;' in _s312, \
    '312 Lambda57 f$0 bukan NavHostController lagi, anchor berubah'
assert '.method public final invoke(Ljava/lang/Object;)Ljava/lang/Object;' in _s312, \
    '312 Lambda57 invoke hilang'
if 'Nv152Yt;->noteNav(' in _s312:
    assert _s312.count('Nv152Yt;->noteNav(') == 1, '312 noteNav terpasang dobel'
    LOG.append('OK 312 noteNav Lambda57 (idempotent skip)')
else:
    prepend(_p312, 'public final invoke(Ljava/lang/Object;)Ljava/lang/Object;',
            '    iget-object v0, p0, Lcom/metrolist/music/MainActivity$$ExternalSyntheticLambda57;'
            '->f$0:Landroidx/navigation/NavHostController;\n\n'
            '    invoke-static {v0}, Lcom/novarion/app/nv/Nv152Yt;'
            '->noteNav(Landroidx/navigation/NavHostController;)V\n',
            tag='312 tangkap NavHostController di builder NavHost (Lambda57)')
    assert rd(_p312).count('Nv152Yt;->noteNav(') == 1, '312 noteNav tidak terpasang tepat sekali'
