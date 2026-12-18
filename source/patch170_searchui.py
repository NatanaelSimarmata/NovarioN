


def _rd170(name):
    return open(os.path.join(B, 'java/com/novarion/app/nv/' + name),
                encoding='utf-8').read()

_s170 = _rd170('Nv163Search.java')
_p170 = _rd170('Nv163SearchPure.java')
_sp170 = _rd170('Nv106Sp.java')
_ly170 = _rd170('Nv105Lyrics.java')


for _bad170 in ['Function1 TABS_UPDATE', ', TABS_UPDATE,',
                'Function1 TOP_UPDATE', ', TOP_UPDATE,']:
    assert _bad170 not in _s170, '170-searchui: static %s returned' % _bad170
assert 'Function1 SP_UPDATE' not in _sp170 and ', SP_UPDATE,' not in _sp170, \
    '170-searchui: static SP_UPDATE returned'
assert 'Function1 SEC_UPDATE' not in _ly170 and ', SEC_UPDATE,' not in _ly170, \
    '170-searchui: static SEC_UPDATE returned'


assert _s170.count('new Function1() { public Object invoke(Object o) { bindTabs((View) o);') == 1, \
    '170-searchui: tabs fresh update lambda'
assert _s170.count('new Function1() { public Object invoke(Object o) { bindTop((View) o);') == 1, \
    '170-searchui: top-card fresh update lambda'
assert '((SpView) o).bind(fq, false)' in _sp170, \
    '170-searchui: Spotify content fresh update lambda'
assert '((Section) o).bind(query)' in _ly170, \
    '170-searchui: lyric section fresh update lambda'


for _n170 in ['bindLiveTabs();', 'static void placePill(', 'pillShouldAnimate(',
              'sourceRefreshNeeded(prev, cur)', 'topItemKey(topSong.id, topSong.title)']:
    assert _n170 in _s170, '170-searchui: Nv163Search missing ' + _n170
for _n170 in ['public static int pillXPx(', 'public static boolean pillShouldAnimate(',
              'public static boolean sourceRefreshNeeded(',
              'public static String topItemKey(']:
    assert _n170 in _p170, '170-searchui: Nv163SearchPure missing ' + _n170


for _n170 in ['tabTapGuarded(syntheticFocus, tappedRoute, selected)',
              'focusSearchGuarded()', 'TEARDOWN_POP_THROUGH', 'openGate(']:
    assert _n170 in _s170, '170-searchui: r18 invariant lost: ' + _n170

LOG.append('OK 170-searchui glass pill follows selected tab (guard, no smali)')
