# 308 Lagu Lossless tidak bisa disukai (Nova 2026-12-17 13:12):
# toggleLike lama batal diam-diam bila baris lagu belum ada di DB
# (currentSong null) — lagu lossless lokal/server ber-id nvl: tidak pernah
# di-insert, streaming Lossless bisa belum berbaris. Ensure-insert pola
# Nv120Song.like lalu delegasi toggleLike lama; ensure baris lokal saat
# lagu mulai diputar (hook Nv160Pl.noteItem yang sudah ada).
# Guard read-only/idempoten; TIDAK didaftarkan di patch137.py (tugas 308).
_nv308 = 'java/com/novarion/app/nv/'
_pure308 = open(os.path.join(B, _nv308 + 'Nv308Pure.java'), encoding='utf-8').read()
_like308 = open(os.path.join(B, _nv308 + 'Nv308Like.java'), encoding='utf-8').read()
_view308 = open(os.path.join(B, _nv308 + 'Nv145PlView.java'), encoding='utf-8').read()
_note308 = open(os.path.join(B, _nv308 + 'Nv160Pl.java'), encoding='utf-8').read()
assert 'public final class Nv308Pure' in _pure308, '308 pure hilang/PUBLIC'
assert 'public final class Nv308Like' in _like308, '308 like hilang/PUBLIC'
for _n in ['public static void toggle(final MediaMetadata md, final MusicService s, final Cb cb)',
           'public static void ensureOnPlay(final MediaItem item)',
           'db.insert(md, Nv119Menu.SAME)',
           'Nv308Pure.canDelegate(md.id, currentId(s), flowSongId(s))',
           'Nv308Pure.ensureOnPlay(item.mediaId)']:
    assert _n in _like308, '308 Nv308Like missing ' + _n
assert 'toggleLike(true)' not in _like308 and 'SET liked' not in _like308, \
    '308 jalur like kedua/tulis liked langsung'
assert 'Nv308Like.toggle(now.md, s,' in _view308, '308 hati overlay belum lewat 308'
assert 's.toggleLike()' not in _view308, '308 hati overlay masih toggleLike langsung'
assert 'Nv308Like.ensureOnPlay(item);' in _note308, '308 ensure-on-play belum terpasang'
LOG.append('308 lagu lossless bisa disukai guard ok')
