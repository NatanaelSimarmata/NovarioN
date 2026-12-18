# 295 Chord BTC: Nova pilih BTC tapi dapat AI -- decode kena cap tetap
# 30 dtk di 32% (Teardrop), resample sinc double 71,7 dtk/329 dtk di host.
# Guard read-only/idempoten: budget skala durasi + stall per tahap (tahap
# yang progres tidak dipotong), decode cepat FFmpeg/batched MediaCodec
# non-realtime + software decoder, resampler polyphase streaming, CQT
# paralel + progres per bin. NOTES-295-btc.md.
_nv295 = 'java/com/novarion/app/nv/'
_cl295 = open(os.path.join(B, _nv295 + 'Nv260Btc.java'), encoding='utf-8').read()
_pu295 = open(os.path.join(B, _nv295 + 'Nv260BtcPure.java'), encoding='utf-8').read()
_en295 = open(os.path.join(B, _nv295 + 'Nv260BtcEng.java'), encoding='utf-8').read()
for _n in ['budgetsMs(', 'decodeFast(', 'decodeFfmpeg(', 'decodeMediaCodec(',
           'KEY_PRIORITY', 'isSoftwareOnly', 'Nv149Ff.wav(',
           'Nv260BtcPure.Resampler', 'armStage(', 'timeoutKind',
           'ERR_DECODE_TIMEOUT']:
    assert _n in _cl295, '295-btc client missing ' + _n
for _n in ['static final class Resampler', 'budgetsMs(', 'CqtProg',
           'logCqt(final float[] x, final CqtProg prog']:
    assert _n in _pu295, '295-btc pure missing ' + _n
assert 'CqtProg' in _en295 and 'prog.at(100, 100)' in _en295, \
    '295-btc engine progress missing'
# the fixed 290 caps that killed a progressing BTC must not come back
for _bad in ['DECODE_MS = 30000', 'TOTAL_MS = 240000', 'FETCH_MS = 75000']:
    assert _bad not in _cl295, '295-btc: cap tetap lama kembali ' + _bad
# whole-song float blocks + trig-per-tap resample must not come back
assert 'ArrayList<float[]> blocks' not in _cl295, '295-btc: blok float lagu penuh kembali'
assert 'Math.sin(Math.PI * cutoff * d)' not in _cl295
LOG.append('295 chord BTC guard ok')
