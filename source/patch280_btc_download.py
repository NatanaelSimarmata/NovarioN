# 280 unduhan BTC tanpa release chord-btc-1 (404): checkpoint resmi upstream
# jayg996/BTC-ISMIR19 (MIT, commit+SHA terpin) diunduh, byte tensornya
# di-splice di HP ke skeleton ONNX tanpa bobot (assets/nv280, 109.180 B gz),
# hasil wajib hash persis MODEL_SHA ekspor terbukti atau dibuang. Release
# hanya fallback. Lisensi dari upstream raw. NOTES-280.md.
_nv280 = 'java/com/novarion/app/nv/'
_pu280 = open(os.path.join(B, _nv280 + 'Nv260BtcPure.java'), encoding='utf-8').read()
_cl280 = open(os.path.join(B, _nv280 + 'Nv260Btc.java'), encoding='utf-8').read()
for _n in ['CKPT_URL', 'CKPT_SHA', 'SKELETON_ASSET', 'SKELETON_SHA',
           'static byte[] splice(', 'raw.githubusercontent.com/jayg996/BTC-ISMIR19']:
    assert _n in _pu280, '280-btc pure missing ' + _n
for _n in ['installFromCheckpoint', 'fetchClassified', 'btc280_err404',
           'btc280_errhash', 'getAssets().open']:
    assert _n in _cl280, '280-btc client missing ' + _n
assert _cl280.index('CKPT_URL') < _cl280.index('MODEL_URL'), \
    '280-btc: release chord-btc-1 masih sumber utama'
_skel280 = os.path.join(B, 'assets_add/nv280/btc-skeleton.onnx.gz')
assert os.path.exists(_skel280), '280-btc skeleton asset missing'
import hashlib as _h280
_gz280 = open(_skel280, 'rb').read()
assert len(_gz280) == 109180 and _h280.sha256(_gz280).hexdigest() == \
    '09ba53949ee21d25ad55904853ef28bbb3e4bc213f18fbe6126d18be12f4f383', \
    '280-btc skeleton asset size/sha mismatch'
LOG.append('280 btc download guard ok')
