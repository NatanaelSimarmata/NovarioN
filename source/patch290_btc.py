# 290 Chord BTC macet di "Mendengarkan lagu untuk chord (BTC)…" sampai lagu
# berganti lalu "BTC gagal" generik (Nova, Somebody That I Used To Know).
# Guard read-only/idempoten: progres tahap jujur diteruskan ke panel, batas
# waktu per tahap + total, deteksi model macet, error spesifik, hasil cache
# per lagu walau lagu berganti, fallback AI/web otomatis. NOTES-290-btc.md.
_nv290 = 'java/com/novarion/app/nv/'
_cl290 = open(os.path.join(B, _nv290 + 'Nv260Btc.java'), encoding='utf-8').read()
_ch290 = open(os.path.join(B, _nv290 + 'Nv160Chord.java'), encoding='utf-8').read()
# 295: cap tetap 240/75/30 dtk diganti budget skala durasi + stall
# (patch295_btc.py menjaga bentuk barunya); sisa guard 290 tetap berlaku.
for _n in ['public static int lastError()',
           'public static String errKey(', 'ERR_FETCH_TIMEOUT', 'ERR_STALL',
           'ERR_SHEET', 'progPct(', 'btc290_fetch', 'btc290_model',
           'btc290_fallback', 'btc290_err_stall']:
    assert _n in _cl290, '290-btc client missing ' + _n
# the old unbounded waits must not come back
assert '600000' not in _cl290, '290-btc: model wait 10 menit kembali'
assert 'analyse(c, fmeta, cancel, null)' not in _ch290, \
    '290-btc: progres BTC dibuang lagi (prog null)'
for _n in ['static String btcJobId', 'static String aiJobId',
           'makeWithAiFor(', 'new Nv260Btc.Prog()', 'Nv260Btc.errKey(fErr)',
           'rememberFail(', 'btc290_err_busy', 'ch290_aibusy']:
    assert _n in _ch290, '290-btc chord wiring missing ' + _n
# one shared loading flag froze the panel across song changes
assert 'boolean loading;' not in _ch290, '290-btc: flag loading bersama kembali'
LOG.append('290 chord BTC guard ok')
