# 260 chord BTC (Nova 1.36 item 2: chord tidak akurat, sarankan BTC ONNX MIT).
# Read-only/idempotent guard: asserts the BTC model-pack wiring (separate
# hash-pinned download like 259 Beat This!, :nvai inference, audio via
# Nv121Audio.fetch, honest BTC source label, AI/web fallback intact, licence
# credit) and that no rejected chord source (madmom NC weights, Essentia
# AGPL, chord sites) is wired in. No smali, no new permissions, no version
# change here. While MODEL_PINNED is false nothing is offered for download
# and the panel honestly falls back (see NOTES-260-chord-btc.md).
_nv260 = 'java/com/novarion/app/nv/'
_pu260 = open(os.path.join(B, _nv260 + 'Nv260BtcPure.java'), encoding='utf-8').read()
_cl260 = open(os.path.join(B, _nv260 + 'Nv260Btc.java'), encoding='utf-8').read()
_en260 = open(os.path.join(B, _nv260 + 'Nv260BtcEng.java'), encoding='utf-8').read()
_ch260 = open(os.path.join(B, _nv260 + 'Nv160Chord.java'), encoding='utf-8').read()
_sv260 = open(os.path.join(B, _nv260 + 'Nv131AiSvc.java'), encoding='utf-8').read()
_lc260 = open(os.path.join(B, _nv260 + 'Nv144Lc.java'), encoding='utf-8').read()
for _n in ['NBINS = 144', 'TIMESTEP = 108', 'NCHORD = 170', 'static float[] logCqt(',
           'static List<Seg> segments(', 'static Nv160ChordPure.Sheet sheet(',
           'MODEL_PINNED', 'LICENSE-btc.txt', 'CC BY-NC-SA']:
    assert _n in _pu260, '260-btc pure missing ' + _n
for _n in ['public static boolean ready(', 'public static void download(',
           'public static List<Nv260BtcPure.Seg> analyse(', 'Nv121Audio.fetch',
           'Nv259Beat.fetchVerified', 'btc260_label']:
    assert _n in _cl260, '260-btc client missing ' + _n
for _n in ['public static void run(', '"features"', 'Nv260BtcPure.logCqt']:
    assert _n in _en260, '260-btc engine missing ' + _n
assert '"btc".equals(it.getStringExtra("mode"))' in _sv260, '260-btc svc mode missing'
for _n in ['makeWithBtc()', 'onBtcTap()', 'btc260_label', 'Nv260Btc.analyse(c, fmeta',
           'Nv260BtcPure.sheet(segs, ls, le, wc)', 'Chord dibuat AI, bisa tidak akurat',
           'Nv259ChordRef.lookup(title, artist, durSec)']:
    assert _n in _ch260, '260-btc chord wiring missing ' + _n
assert 'BTC chord recognition (Jonggwon Park et al., ISMIR 2019)' in _lc260, \
    '260-btc licence credit missing'
for _bad in ['ultimate-guitar', 'chordify', 'hooktheory', 'madmom', 'essentia', 'crema']:
    assert _bad not in (_pu260 + _cl260 + _en260).lower(), '260-btc rejected source: ' + _bad
LOG.append('260 chord BTC guard ok')
