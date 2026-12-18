


_nv306 = 'java/com/novarion/app/nv/'
_pure306 = open(os.path.join(B, _nv306 + 'Nv158PlPure.java'), encoding='utf-8').read()
_pl306 = open(os.path.join(B, _nv306 + 'Nv158Pl.java'), encoding='utf-8').read()
_view306 = open(os.path.join(B, _nv306 + 'Nv145PlView.java'), encoding='utf-8').read()
_amb306 = open(os.path.join(B, _nv306 + 'Nv119Ambient.java'), encoding='utf-8').read()

assert 'public static boolean showBadge(int quality, boolean kartu)' in _pure306, \
    '306 pure showBadge hilang'
assert 'return kartu || quality == Q_LOSSLESS;' in _pure306, '306 aturan badge berubah'

for _n in ['static String label(boolean kartu)',
           'if (!Nv158PlPure.showBadge(q, kartu)) return null;',
           'static float badgeW(float density, boolean kartu)',
           'static float drawBadge(Canvas c, float rightX, float cy, float density, boolean kartu)',
           'Nv147Pt.view() == Nv147PtPure.VIEW_KARTU']:
    assert _n in _pl306, '306 Nv158Pl missing ' + _n
assert _pl306.index('showBadge(q, kartu)') < _pl306.index('aq146_high'), \
    '306 gerbang harus sebelum label High/Medium'

for _n in ['Nv158Pl.badgeW(d, false)', 'Nv158Pl.drawBadge(c, w - dp(16), badgeCy, d, false)',
           'Nv158Pl.badgeW(d, false)', 'volY - dp(24), d, false)',
           'Nv158Pl.badgeW(bd244, true)', 'Nv158Pl.drawBadge(c, bw244 / 2f, 0f, bd244, true)',
           'boolean kartu306 = Nv147Pt.view() == Nv147PtPure.VIEW_KARTU;',
           'Nv158Pl.badgeW(d, kartu306)',
           'by + dp(Nv165BadgePure.landBadgeCyOffset()), d, kartu306)']:
    assert _n in _view306, '306 PlView missing ' + _n
assert _view306.count('badgeW(d, false)') == 2, '306 situs false harus Piringan+Clasic saja'
for _n in ['Nv158Pl.badgeW(d * 1.25f, true)',
           'Nv158Pl.drawBadge(c, bw244 / 2f, 30 * d, d * 1.25f, true)']:
    assert _n in _amb306, '306 ambient missing ' + _n

import re as _re306
for _s306 in (_pl306, _view306, _amb306):
    assert not _re306.search(r'\.badgeW\([^,()]*\)', _s306), '306 badgeW lama tersisa'
    assert not _re306.search(r'\.drawBadge\([^,]*,[^,]*,[^,]*,[^,()]*\)', _s306), \
        '306 drawBadge lama tersisa'
LOG.append('306 badge per mode guard ok')
