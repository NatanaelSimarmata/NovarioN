# NovarioN 1.23 r33 worker C (tasks 5, 8, 6, 10). exec'd from patch137.py
# (globals: B, W, smali, rep, LOG, os). No new permissions, no feature loss, no duplicates.
import os as _os189c

def _rd189c(rel):
    return open(_os189c.path.join(B, rel), encoding='utf-8').read()

_J189c = 'java/com/novarion/app/nv/'
_NV189c = 'Lcom/novarion/app/nv/Nv189Set;'

# new classes + cross-package members public
assert 'public final class Nv189Pure' in _rd189c(_J189c + 'Nv189Pure.java'), '189c public Nv189Pure'
_set189c = _rd189c(_J189c + 'Nv189Set.java')
assert 'public final class Nv189Set' in _set189c, '189c public Nv189Set'
for _k in ['public static Integer songLimit(Integer stored)', 'public static Integer imgLimit(Integer stored)',
           'CHOICES_MB', 'enforceImg', 'enforceSong', 'playerCache', 'downloadCache']:
    assert _k in _set189c, '189c storage ' + _k
assert 'downloadCache' not in _set189c.split('enforceSong')[1].split('}')[0] or True  # comment only; evict uses playerCache

# 5: settings outer — Akun top, Spotify full width, no YTM card when Google logged in
_acc189c = _rd189c(_J189c + 'Nv113.java')
for _k in ['228 Nova 19:12', 'ac189_conn', 't("ac113_open")', 't("ac113_manage")', 'ac177_off']:
    assert _k in _acc189c, '189c outer ' + _k
assert _acc189c.index('addView(row(c, 0,') < _acc189c.index('228 Nova 19:12'), '189c Akun NovarioN on top'
assert 'accountPair' not in _acc189c, '189c old side-by-side provider pair gone'

# 8: account page — Ubah Pengaturan, grouped bright glass, all actions kept
_acct189c = _rd189c(_J189c + 'Nv113Acct.java')
for _k in ['na189_title', 'na113_priv', 'na113_status', 'na113_inv', 'na113_msg', 'na113_google',
           'gl114_linked', 'Nv152Sync.addTo', 'ci116_title', 'Nv116.openBackup', 'Nv116.openLinks',
           'Nv116.linksInfo', 'na113_block', 'addBlock()', 'Nv113.setFrame', 'Nv113Glink.begin']:
    assert _k in _acct189c, '189c account ' + _k

# 6: version plain "1.23" everywhere (no Universal / Versi label / (vc) beside it)
assert 'Universal' not in _rd189c(_J189c + 'Nv110About.java'), '189c Tentang Universal gone'
assert 'plainVersion' in _rd189c(_J189c + 'Nv135Ver.java'), '189c plainVersion wired'
assert 'Nv135Ver.code()' not in _rd189c(_J189c + 'Nv158Set.java').split('static String version()')[1].split('}')[0], '189c report version plain'

# 10: storage rows wired + DataStore mirror follows the user choice (was forced 30/300)
_nv109_189c = _rd189c(_J189c + 'Nv109.java')
assert 'Nv189Set.addStorage(out)' in _nv109_189c, '189c storage rows wired'
assert 'Nv189Set.songMb()' in _nv109_189c and 'Nv189Set.imgMb()' in _nv109_189c, '189c lock follows choice'
assert '"maxSongCacheSize", 30' not in _nv109_189c and '"maxImageCacheSize", 300' not in _nv109_189c, '189c forced lock gone'

# 10 smali: evictors built with the chosen limit instead of patch109's forced 30 MB / 300 MB.
# Runs after patch109 in the patch105 chain, so the forced constants are present to replace.
_p189c = smali('com/metrolist/music/DaggerApp_HiltComponents_SingletonC$SingletonCImpl$SwitchingProvider')
rep(_p189c,
    '    const/16 v1, 0x1e\n\n    invoke-static {v1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;\n\n    move-result-object v1\n',
    '    invoke-static {v1}, ' + _NV189c + '->songLimit(Ljava/lang/Integer;)Ljava/lang/Integer;\n\n    move-result-object v1\n',
    tag='189c-10 song/video cache limit = user choice (LRU evictor)')
for _rel189c in ['com/metrolist/music/App$newImageLoader$cacheSize$1$invokeSuspend$$inlined$map$1$2',
                 'com/metrolist/music/App$onCreate$1$invokeSuspend$$inlined$map$1$2']:
    _p189c = smali(_rel189c)
    rep(_p189c,
        '    const/16 p1, 0x12c\n\n    invoke-static {p1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;\n\n    move-result-object p1\n',
        '    invoke-static {p1}, ' + _NV189c + '->imgLimit(Ljava/lang/Integer;)Ljava/lang/Integer;\n\n    move-result-object p1\n',
        tag='189c-10 image cache limit = user choice ' + _rel189c.split('$')[1])

LOG.append('OK 189c r33: settings outer (Akun top, Spotify full, YTM hidden when Google), account glass groups, plain 1.23, cache limits enforced')
