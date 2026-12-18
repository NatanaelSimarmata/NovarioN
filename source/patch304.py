# 304 preset ekspor WhatsApp Status + Instagram di sheet Buat Proyek Video
# (Nv156Ex, hanya Nv122Ed): satu pilihan saling eksklusif Tanpa preset /
# OBX 303 / WA (720x1280, 30 FPS, video <=1,3 Mbps, ekspor dipotong 90 dtk
# pertama, proyek tidak diubah) / IG (1080x1920 H.264 20 Mbps). Bawaan
# tanpa preset, pilihan diingat (preset304, migrasi obx303), slider manual
# sesudah preset tetap menang. Label jujur 6 bahasa: platform tetap bisa
# mengompres, tidak dijamin lossless. NOTES-304-preset-wa-ig.md.
# Guard read-only/idempoten. JANGAN daftar sendiri ke patch137 (koordinator).
_nv304 = 'java/com/novarion/app/nv/'
_pure304 = open(os.path.join(B, _nv304 + 'Nv304PresetPure.java'), encoding='utf-8').read()
_ex304 = open(os.path.join(B, _nv304 + 'Nv156Ex.java'), encoding='utf-8').read()
_pure156 = open(os.path.join(B, _nv304 + 'Nv156ExPure.java'), encoding='utf-8').read()
_ed304 = open(os.path.join(B, _nv304 + 'Nv122Ed.java'), encoding='utf-8').read()
_x304 = open(os.path.join(B, _nv304 + 'Nv121Export.java'), encoding='utf-8').read()
for _n in ['public final class Nv304PresetPure',
           'NONE = 0, OBX = 1, WA = 2, IG = 3',
           'WA_W = 720, WA_H = 1280, WA_BPS = 1300000',
           'WA_MAX_MS = 90000L',
           'IG_W = 1080, IG_H = 1920, IG_BPS = 20000000',
           'public static int migrate(', 'public static long cutMs(',
           'public static void direct(', 'public static int trimSamples(']:
    assert _n in _pure304, '304 pure missing ' + _n
for _n in ['Nv105T.p("ex304_title"', 'Nv105T.p("ex304_none"', 'Nv105T.p("ex304_wa"',
           'Nv105T.p("ex304_wa_s"', 'Nv105T.p("ex304_ig"', 'Nv105T.p("ex304_ig_s"',
           'Nv105T.p("ex304_wa_cut"', 'Nv105T.p("ex304_brp"',
           'tidak dijamin lossless', 'tetap bisa mengompres',
           'public final int preset', 'public final boolean exact',
           'public final long maxDurMs', 'savedPreset', 'savePreset',
           '"preset304"', 'Nv304PresetPure.migrate', 'presetApply',
           'exact[0] = false', 's.bpsX = 0']:
    assert _n in _ex304, '304 sheet missing ' + _n
# override bitrate eksak WA tidak ikut ingatan manual + fallback tidak naik ke slider
for _n in ['public int bpsX', 'bpsX > 0 ? bpsX : MBPS[b] * 1000000',
           'n.bpsX = Math.max(100000, n.bpsX / 2)']:
    assert _n in _pure156, '304 sel missing ' + _n
# WA potong ekspor + audio mengikuti; OBX 303 tetap sebelum save
for _n in ['exP.maxDurMs', 'Nv304PresetPure.trimSamples',
           'exP.obx && !Nv303Obx.patch(out)']:
    assert _n in _ed304, '304 export missing ' + _n
assert _ed304.index('exP.maxDurMs') < _ed304.index('Nv121Export.run(ac, out, W, H, len'), \
    '304: potong WA harus sebelum run ekspor'
# fallback encoder ukuran eksak diskala proporsional
assert 'pick.exact' in _x304, '304 fallback exact hilang'
LOG.append('304 preset wa/ig guard ok')
