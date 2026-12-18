# 306 Badge kualitas per mode (Nova 2026-12-17 13:04): Piringan/Clasic hanya
# Lossless (Medium/High dihapus dari tampilan), Kartu Medium/High/Lossless tetap
# di belakang kartu. Hanya gerbang tampilan — NOTES-306-badge.md.
# Guard read-only/idempoten; TIDAK didaftarkan di patch137.py (tugas 306).
_nv306 = 'java/com/novarion/app/nv/'
_pure306 = open(os.path.join(B, _nv306 + 'Nv158PlPure.java'), encoding='utf-8').read()
_pl306 = open(os.path.join(B, _nv306 + 'Nv158Pl.java'), encoding='utf-8').read()
_view306 = open(os.path.join(B, _nv306 + 'Nv145PlView.java'), encoding='utf-8').read()
_amb306 = open(os.path.join(B, _nv306 + 'Nv119Ambient.java'), encoding='utf-8').read()
# aturan murni: Kartu semua, luar Kartu hanya Lossless
assert 'public static boolean showBadge(int quality, boolean kartu)' in _pure306, \
    '306 pure showBadge hilang'
assert 'return kartu || quality == Q_LOSSLESS;' in _pure306, '306 aturan badge berubah'
# gerbang di label() sebelum label Medium/High lahir; tanda tangan eksplisit per permukaan
for _n in ['static String label(boolean kartu)',
           'if (!Nv158PlPure.showBadge(q, kartu)) return null;',
           'static float badgeW(float density, boolean kartu)',
           'static float drawBadge(Canvas c, float rightX, float cy, float density, boolean kartu)',
           'Nv147Pt.view() == Nv147PtPure.VIEW_KARTU']:
    assert _n in _pl306, '306 Nv158Pl missing ' + _n
assert _pl306.index('showBadge(q, kartu)') < _pl306.index('aq146_high'), \
    '306 gerbang harus sebelum label High/Medium'
# situs: Piringan + Clasic false, Kartu belakang + ambient true, landscape ikut mode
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
# tidak ada sisa tanda tangan lama (badgeW/drawBadge tanpa argumen kartu)
import re as _re306
for _s306 in (_pl306, _view306, _amb306):
    assert not _re306.search(r'\.badgeW\([^,()]*\)', _s306), '306 badgeW lama tersisa'
    assert not _re306.search(r'\.drawBadge\([^,]*,[^,]*,[^,]*,[^,()]*\)', _s306), \
        '306 drawBadge lama tersisa'
LOG.append('306 badge per mode guard ok')
