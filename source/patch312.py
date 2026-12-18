


_nv312 = 'java/com/novarion/app/nv/'
_yt312 = open(os.path.join(B, _nv312 + 'Nv152Yt.java'), encoding='utf-8').read()
for _n in ['public static void noteNav(NavHostController n)',
           'NAV312.get()', 'Nv116.NAV.get()', 'Nv146Rc.NAV.get()',
           'Nv106Sp.NAV.get()', 'Nv110About.NAV.get()']:
    assert _n in _yt312, '312 Nv152Yt missing ' + _n

assert _yt312.count('toast(t("yt152_set_err"))') == 2, '312 toast yt152_set_err harus tetap 2 jalur'

_p312 = smali('com/metrolist/music/MainActivity$$ExternalSyntheticLambda57')
_s312 = rd(_p312)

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
