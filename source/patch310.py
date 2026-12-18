# 310 Foto halaman Tentang (Nova 2026-12-17 13:21): foto bulat kartu
# 'Dibuat oleh' di Nv110About diganti gambar Nova apa adanya
# (1000665495_82_atpk.webp, JPEG 1600x1600) -> aset khusus
# assets_add/nv310/about310.jpg (1080x1080 JPEG q85, 252.744 B).
# Aset lama nv105/default_bg.jpg TIDAK ditimpa: berkas itu juga foto
# latar tema bawaan (Nv105Theme.installDefaultPhoto), jadi menimpanya
# akan ikut mengganti latar di luar halaman Tentang. Logo aplikasi di
# header Tentang (getApplicationIcon), splash, dan profil tidak disentuh.
# assets_add/** disalin utuh ke assets/** oleh patch105_part2.py, jadi
# aset baru ikut APK tanpa pendaftaran tambahan.
# Guard read-only/idempoten; TIDAK didaftarkan di patch137.py (tugas 310).
import hashlib as _hashlib310

_nv310 = 'java/com/novarion/app/nv/'
_about310 = open(os.path.join(B, _nv310 + 'Nv110About.java'), encoding='utf-8').read()
_theme310 = open(os.path.join(B, _nv310 + 'Nv105Theme.java'), encoding='utf-8').read()

assert _about310.count('"nv310/about310.jpg"') == 1, '310 foto Tentang harus tepat satu jalur'
assert '"nv105/default_bg.jpg"' not in _about310, '310 Tentang masih memakai foto latar lama'
assert 'getApplicationIcon' in _about310, '310 ikon/logo header Tentang hilang'
assert '"nv105/default_bg.jpg"' in _theme310, '310 foto latar tema bawaan berubah jalur'

_new310 = os.path.join(B, 'assets_add/nv310/about310.jpg')
assert os.path.isfile(_new310), '310 aset foto Tentang hilang: ' + _new310
_raw310 = open(_new310, 'rb').read()
assert _raw310[:2] == b'\xff\xd8' and _raw310[-2:] == b'\xff\xd9', '310 aset bukan JPEG utuh'
assert 0 < len(_raw310) <= 300000, '310 aset melebihi target 300KB: %d' % len(_raw310)
assert len(_raw310) == 252744, '310 ukuran aset berubah: %d' % len(_raw310)
assert _hashlib310.md5(_raw310).hexdigest() == 'e4edeb5c7a8a9fc5166fe7fb4458b3ca', \
    '310 isi aset foto Tentang berubah dari gambar Nova'

_old310 = os.path.join(B, 'assets_add/nv105/default_bg.jpg')
assert os.path.isfile(_old310), '310 default_bg.jpg hilang (latar tema rusak)'
_rawold310 = open(_old310, 'rb').read()
assert len(_rawold310) == 161028, '310 default_bg.jpg berubah ukuran: %d' % len(_rawold310)
assert _hashlib310.md5(_rawold310).hexdigest() == 'e616a820fddfc9d275333271f7c36b37', \
    '310 default_bg.jpg tertimpa (latar tema ikut berubah)'
LOG.append('310 foto Tentang guard ok')
