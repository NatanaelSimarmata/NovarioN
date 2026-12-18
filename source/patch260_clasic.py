


_pl260 = open(os.path.join(B, 'java/com/novarion/app/nv/Nv145PlView.java'),
              encoding='utf-8').read()
_g0 = _pl260.index('void drawGambar(Canvas c, long dt)')
_g1 = _pl260.index('// 206 glow halo', _g0)
_gam260 = _pl260[_g0:_g1]
for _n in ['icon(c, "shuffle", pad + dp(2), volY, dp(21), now.shuffle ? gamB : gamTint);',
           'hit("shuffle", pad + dp(2), volY, dp(23));',
           'icon(c, now.repeat == 1 ? "repeat1" : "repeat", w - pad - dp(2), volY, dp(21),',
           'hit("repeat", w - pad - dp(2), volY, dp(23));',
           'volTrack.set(pad + dp(58), volY - dp(3f), w - pad - dp(58), volY + dp(3f));',
           'Nv158Pl.drawBadge(c, w / 2f + bw229 / 2f, volY - dp(24), d, false)']:
    assert _n in _gam260, '260-clasic drawGambar missing ' + _n

assert _gam260.count('hit("shuffle"') == 1, '260-clasic shuffle hit dobel/hilang'
assert _gam260.count('hit("repeat"') == 1, '260-clasic repeat hit dobel/hilang'

for _n in ['n.shuffle = p.getShuffleModeEnabled();',
           'n.repeat = p.getRepeatMode();',
           'else if ("shuffle".equals(k)) { if (p != null) { p.setShuffleModeEnabled(!p.getShuffleModeEnabled());',
           'int n = r == 0 ? 2 : (r == 2 ? 1 : 0);   // off -> all -> one -> off']:
    assert _n in _pl260, '260-clasic state/act missing ' + _n
LOG.append('260 clasic shuffle/repeat guard ok')
