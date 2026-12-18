# 262 Alat AI satu tempat (Nova 2026-12-16 22:04: pindahkan semua jenis alat
# AI unduhan ke Penyimpanan > Alat AI, satu tempat kelola unduh/hapus/ukuran
# semua model AI, jangan dobel di tempat lain).
# Read-only/idempotent guard: asserts the unified page exists (instrumental
# SCNet/SCNet-large/Mel-Band picker + Beat This! Tinggi/Ultra + BTC + shared
# runtime card, exact byte sizes), that download/delete entries exist ONLY
# there (Audio Lanjutan / panel Chord / editor Musik latar = status + open
# Alat AI), that the shared runtime cannot be deleted under an installed
# model, and that AI downloads never run concurrently (same runtime files).
# No smali, no new permissions, no version change here. See NOTES-262.md.
_nv262 = 'java/com/novarion/app/nv/'
def _r262(name):
    return open(os.path.join(B, _nv262 + name), encoding='utf-8').read()
_page262 = _r262('Nv262AiTools.java')
_pure262 = _r262('Nv262AiToolsPure.java')
_ai262 = _r262('Nv138Ai.java')
_beat262 = _r262('Nv259Beat.java')
_btc262 = _r262('Nv260Btc.java')
_pack262 = _r262('Nv132Pack.java')
_aud262 = _r262('Nv242Audio.java')
_ch262 = _r262('Nv160Chord.java')
_snd262 = _r262('Nv122Snd.java')
_vf262 = _r262('Nv158Aud.java')
_t262 = _r262('Nv105T.java')

# --- the one page: all models + shared runtime, exact sizes, progress/cancel/delete
for _n in ['public static void open(', 'public static void openFrom(',
           'Nv138Ai.buildPicker(a, changed)', 'beatCard(a, th, 1', 'beatCard(a, th, 2',
           'btcCard(a, th, changed)', 'runtimeCard(a, th, changed)',
           'Nv262AiToolsPure.exact(', 'canDeleteRuntime(',
           'Nv259Beat.download(', 'Nv259Beat.delete(', 'Nv260Btc.download(',
           'Nv260Btc.delete(', 'Nv260Btc.cancelDownload()',
           'ai262_total', 'ai262_allneed', 'ai262_rt_used_by']:
    assert _n in _page262, '262 page missing ' + _n
for _n in ['static String exact(', 'static long allNeed(', 'static boolean canDeleteRuntime(']:
    assert _n in _pure262, '262 pure missing ' + _n
assert '"Nv262AiTools"' in _t262, '262 TEXT_CLASSES missing Nv262AiTools'

# --- Penyimpanan row opens the unified page and summarises every model
assert 'Nv262AiTools.open(a, refresh)' in _pack262, '262 storage row must open Alat AI page'
assert 'Nv262AiTools.summary(c)' in _pack262, '262 storage row summary must cover all models'
assert 'Nv138Ai.openSheet' not in _pack262, '262 old picker sheet entry still wired'
assert 'static void openSheet' not in _ai262, '262 standalone picker sheet must stay removed'
assert 'downloadDefault' not in _ai262 and 'downloadDefault' not in _pack262, \
    '262 one-button download flow must stay removed'

# --- no download/delete/cancel entries outside the Alat AI page
for _name, _src in [('Nv242Audio', _aud262), ('Nv160Chord', _ch262),
                    ('Nv122Snd', _snd262), ('Nv158Aud', _vf262)]:
    for _bad in ['Nv259Beat.download(', 'Nv259Beat.delete(', 'Nv260Btc.download(',
                 'Nv260Btc.delete(', 'Nv260Btc.cancelDownload(',
                 'Nv132Pack.download(', 'Nv138Ai.buildPicker(',
                 'bt259_dl', 'bt259_have', 'bt259_prog',
                 'btc260_dl', 'btc260_have', 'btc260_prog', 'ai132_chip']:
        assert _bad not in _src, '262 duplicate AI download entry in %s: %s' % (_name, _bad)
    assert 'Nv262AiTools.open' in _src, '262 %s must direct to Alat AI page' % _name
# function that USES the models stays where it was
assert 'makeWithBtc()' in _ch262 and 'Nv260Btc.analyse(c, fmeta' in _ch262, \
    '262 BTC chord function must stay in the Chord panel'
assert 'au242_model_ready' in _aud262, '262 AutoMix model status must stay in Audio Lanjutan'

# --- shared runtime safety: delete only with no installed model, shared files kept
for _n in ['static boolean modelFilePresent(', 'static long runtimeNeedBytes(',
           'static long runtimeInstalledBytes(', 'static void deleteRuntimeFiles(',
           'shared.contains(f.local)', 'Nv259Beat.modelFilePresent(c, 1)',
           'Nv260Btc.modelFilePresent(c)']:
    assert _n in _ai262, '262 runtime safety missing ' + _n
assert 'static boolean modelFilePresent(' in _beat262, '262 beat modelFilePresent missing'
assert 'static boolean modelFilePresent(' in _btc262, '262 btc modelFilePresent missing'
# exact sizes in the instrumental picker (not rounded MB)
assert 'Nv262AiToolsPure.exact(md.size())' in _ai262, '262 picker exact model size missing'
assert 'ai262_need_rt' in _ai262, '262 picker exact download-needed missing'

# --- one AI download at a time (all write the same shared runtime files)
assert 'Nv259Beat.job != null || Nv260Btc.downloading()' in _ai262, '262 ai download guard missing'
assert 'Nv138Ai.job != null || Nv260Btc.downloading()' in _beat262, '262 beat download guard missing'
assert 'Nv138Ai.job != null || Nv259Beat.job != null' in _btc262, '262 btc download guard missing'

LOG.append('262 alat AI satu tempat guard ok')
