# 305 Sampul Kartu (menu Cover & record): foto/video sendiri maks
# 7,3 detik + crop, semua lagu (Nv305Kartu/Nv305KartuPure), picker+
# trim Nv145Trim dipakai ulang; file kartu.jpg/mp4/poster terpisah
# dari Record centre (center.*) dan tema galeri (nv_bg_vid.mp4).
# Video TextureView ter-clip quad kartu, poster untuk flip/
# transisi/Efisien, berhenti saat jeda. NOTES-305-cover-kartu.md.
# Guard read-only/idempoten. JANGAN daftar sendiri ke patch137
# (koordinator).
_nv305 = 'java/com/novarion/app/nv/'
_k305 = open(os.path.join(B, _nv305 + 'Nv305Kartu.java'), encoding='utf-8').read()
_pu305 = open(os.path.join(B, _nv305 + 'Nv305KartuPure.java'), encoding='utf-8').read()
_pl305 = open(os.path.join(B, _nv305 + 'Nv145Pl.java'), encoding='utf-8').read()
_v305 = open(os.path.join(B, _nv305 + 'Nv145PlView.java'), encoding='utf-8').read()
_d305 = open(os.path.join(B, _nv305 + 'Nv145PlVid.java'), encoding='utf-8').read()
for _n in ['public final class Nv305Kartu ', 'Nv145Trim.pick(a, dir(a), "pick305", Nv145Trim.MAX_MS',
           '"kartu.mp4"', '"kartu.jpg"', '"kartu_poster.jpg"',
           'static void reset', 'cropDialog(a)', 'ScaleGestureDetector',
           'Nv105T.p("pl305_kartu"', 'Nv105T.p("pl305_crop"']:
    assert _n in _k305, '305 kartu missing ' + _n
# bukan double: tidak menyentuh file Record centre / tema galeri
assert 'centerFile' not in _k305 and 'nv_bg_vid' not in _k305, '305 double file'
for _n in ['public final class Nv305KartuPure', 'public static float[] srcRect',
           'public static boolean videoShow', 'public static boolean playing',
           'VIDEO_MAX_ROT']:
    assert _n in _pu305, '305 pure missing ' + _n
assert 'text("pl305_kartu")' in _pl305, '305 baris menu hilang'
assert _pl305.index('text("pl145_center")') < _pl305.index('text("pl305_kartu")') \
    < _pl305.index('text("pl145_land")'), '305 urutan baris menu'
for _n in ['eff305', 'kartuSrc305', 'placeKartuVideo305(q, cardX, cy0, cardW, cardH, kartuBack, rot292)',
           'Nv305KartuPure.videoShow', 'void kartuChanged()']:
    assert _n in _v305, '305 view missing ' + _n
# Piringan centre tidak berubah
assert 'centerMode == Nv145PlPure.CENTER_PHOTO && centerBmp != null ? centerBmp : cover' in _v305, \
    '305 centre Piringan berubah'
assert 'Nv305KartuPure.texTransform' in _d305, '305 crop video hilang'
assert 'float cropZoom = 1f, cropCx = 0.5f, cropCy = 0.5f' in _d305, '305 bawaan crop berubah'
LOG.append('305 sampul kartu guard ok')
