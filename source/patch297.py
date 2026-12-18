# 297 Buat Proyek Video: proyek maks 10 menit, per lagu maks 5 menit (Nova).
# Guard read-only/idempoten: batas lama total 3 menit / per lagu 1 menit
# tidak boleh kembali, clamp tambah/restore/undo/template + pesan jujur
# 6 bahasa harus tetap terpasang. NOTES-297.md.
_nv297 = 'java/com/novarion/app/nv/'
_pure297 = open(os.path.join(B, _nv297 + 'Nv297ProjPure.java'), encoding='utf-8').read()
for _n in ['MAX_TOTAL_MS = 600000L', 'MAX_SONG_MS = 300000L',
           'public static long clampTotal(', 'public static long clampSegLen(',
           'public static long clampTplDur(']:
    assert _n in _pure297, '297 pure missing ' + _n
_ed297 = open(os.path.join(B, _nv297 + 'Nv122Ed.java'), encoding='utf-8').read()
assert 'long maxSeg() { return Nv297ProjPure.MAX_SONG_MS; }' in _ed297, '297 per-lagu 5 menit hilang'
assert 'maxSeg() { return 60000' not in _ed297, '297 batas per lagu 1 menit kembali'
assert _ed297.count('clampSong297(c)') >= 4, '297 clamp tambah/restore/undo/setLen hilang'
assert 'pj297_song_max' in _ed297, '297 toast potong lagu hilang'
_lv297 = open(os.path.join(B, _nv297 + 'Nv122Lv.java'), encoding='utf-8').read()
assert 'long maxTotal() { return Nv297ProjPure.MAX_TOTAL_MS; }' in _lv297, '297 total 10 menit hilang'
assert 'return 180000' not in _lv297, '297 batas total 3 menit kembali'
_lvr297 = open(os.path.join(B, _nv297 + 'Nv122LvR.java'), encoding='utf-8').read()
assert 'Nv297ProjPure.clampTotal(Nv122.span(clips))' in _lvr297, '297 total render 10 menit hilang'
_tpl297 = open(os.path.join(B, _nv297 + 'Nv138EdTpl.java'), encoding='utf-8').read()
assert 'clampTplDur(dur, partsSum297)' in _tpl297, '297 durasi slot template tidak dijepit'
assert 'clampSegLen(c.len, c.snd.speed())' in _tpl297, '297 bagian template tidak dijepit per lagu'
_imp297 = open(os.path.join(B, _nv297 + 'Nv186Pure.java'), encoding='utf-8').read()
assert 'IMP_MAX_LEN = 300000' in _imp297, '297 impor satu bagian bukan 5 menit'
_s297 = open(os.path.join(B, _nv297 + 'Nv122.java'), encoding='utf-8').read()
assert 'maks 10 menit, per lagu maks 5 menit' in _s297, '297 pesan batas di pemilih hilang'
assert 'maks 3 menit' not in _s297, '297 teks maks 3 menit kembali'
LOG.append('297 batas proyek 10/5 menit guard ok')
