# 298 Penelusuran Lagu gaya Google (bar biru ikut amplitudo mic asli,
# lagu ketemu langsung membuka Search terisi judul+artis), tombol mic
# di atas tombol cari melayang, tile YouTube tetap tampil saat musik
# diputar — NOTES-298.md. Guard read-only/idempoten.
_nv298 = 'java/com/novarion/app/nv/'
_pure298 = open(os.path.join(B, _nv298 + 'Nv168QsPure.java'), encoding='utf-8').read()
_ov298 = open(os.path.join(B, _nv298 + 'Nv169Qs.java'), encoding='utf-8').read()
_svc298 = open(os.path.join(B, _nv298 + 'Nv159QsSvc.java'), encoding='utf-8').read()
_rc298 = open(os.path.join(B, _nv298 + 'Nv146Rc.java'), encoding='utf-8').read()
_fab298 = open(os.path.join(B, _nv298 + 'Nv163Search.java'), encoding='utf-8').read()
_tile298 = open(os.path.join(B, _nv298 + 'Nv140UiTile.java'), encoding='utf-8').read()
for _n in ['levelBarHeight(', 'smoothLevel(', 'clampLevel(']:
    assert _n in _pure298, '298 pure missing ' + _n
for _n in ['public static void setLevel(', 'rc298_prompt',
           'Nv168QsPure.levelBarHeight(i, t, shownLevel)', '0x662E7CF6']:
    assert _n in _ov298, '298 overlay missing ' + _n
# bar overlay tidak boleh kembali ke animasi waktu saja
assert 'Nv168QsPure.barHeight(i, t)' not in _ov298, '298: bar overlay palsu kembali'
for _n in ['Nv169Qs.setLevel(l)', '298 auto-open Search',
           'Nv159Qs.launchResult(this, i)', 'openedToken != token']:
    assert _n in _svc298, '298 svc missing ' + _n
for _n in ['rc298_prompt', 'drawBars298(', 'Nv169Qs.setLevel(']:
    assert _n in _rc298, '298 panel missing ' + _n
for _n in ['attachMic(', 'public static void openRecognition()',
           'recognition?autoStart=true', 's298_mic', 'micBottomPx(',
           'public static boolean fabSheetBlocks()']:
    assert _n in _fab298, '298 fab missing ' + _n
# tile YouTube: miniplayer runtuh tidak boleh menyembunyikan tile lagi
assert 'Nv163Search.fabSheetBlocks()' in _tile298, '298 tile sheet check missing'
assert 'if (Nv112.sheetOpen()) return false;' not in _tile298, \
    '298: tile hilang lagi saat musik diputar'
LOG.append('298 penelusuran/mic/tile guard ok')
