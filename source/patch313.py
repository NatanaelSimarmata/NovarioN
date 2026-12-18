


_nv313 = 'java/com/novarion/app/nv/'
_pure313 = open(os.path.join(B, _nv313 + 'Nv313CachePure.java'), encoding='utf-8').read()
_page313 = open(os.path.join(B, _nv313 + 'Nv313Cache.java'), encoding='utf-8').read()
_set313 = open(os.path.join(B, _nv313 + 'Nv189Set.java'), encoding='utf-8').read()
_txt313 = open(os.path.join(B, _nv313 + 'Nv105T.java'), encoding='utf-8').read()
assert 'public final class Nv313CachePure' in _pure313, '313 pure hilang/PUBLIC'
assert 'public final class Nv313Cache' in _page313, '313 page hilang/PUBLIC'
for _n in ['public static void open(final Activity a, final Runnable onChange)',
           'Nv189Set.playerCache()', 'pc.getKeys()', 'pc.getCachedSpans(key)',
           's.isCached && s.length > 0', 'Nv313CachePure.songIdOf(key)',
           'pc.removeResource(ki.key)', 'pc.removeResource(String.valueOf(ko))',
           'Nv120.playAll(t("cache313_title"), mds, start, false)']:
    assert _n in _page313, '313 Nv313Cache missing ' + _n
assert 'ExoPlayer' not in _page313, '313 membuat player kedua'

assert _set313.count('out.add(cacheRow)') == 1, '313 baris cache dobel/hilang'
assert _set313.index('out.add(imgRow)') < _set313.index('out.add(cacheRow)') \
    < _set313.index('out.add(songRow)'), '313 urutan baris Penyimpanan salah'
assert 'Nv313Cache.open(NvCtx.activity()' in _set313, '313 tap baris belum membuka halaman'
assert '"Nv313Cache"' in _txt313, '313 belum terdaftar di TEXT_CLASSES'
LOG.append('313 lagu tersimpan di cache guard ok')
