# NovarioN 1.23 r19 worker C: search source-tab glass pill must follow the
# selected tab (Nova S, tasks/r18test-search-tabs.jpg: Spotify content but
# pill/labels/"Recent searches" stuck on YouTube) + r14-r18 audit fixes of
# the same defect class. exec'd from patch137.py (globals: B, LOG, os).
# Coordinator: append 'patch170_searchui.py' AFTER 'patch169_searchui.py'
# in patch137.py (not edited here).
#
# Proven mechanism (NOTES-170-searchui.md): AndroidView(factory, modifier,
# update) is skippable on factory/modifier/update identity (smali:
# changedInstance/changed/shouldExecute/skipToGroupEnd), so the static
# TABS_UPDATE/SP_UPDATE/TOP_UPDATE/SEC_UPDATE constants meant bindTabs /
# SpView.bind / bindTop / lyric Section.bind never re-ran after first
# composition. Fix is Java-only: fresh update lambda per recomposition +
# direct bindLiveTabs() from selectSource() + one sliding glass pill +
# per-song top-result Lazy key. No smali hook, no new Compose emission
# (same AndroidView call sites/groups, qa162 structure unchanged), no
# manifest/permission change, no feature removed, no duplicate entry.
# This patch is the idempotent read-only guard that the wiring stays.

def _rd170(name):
    return open(os.path.join(B, 'java/com/novarion/app/nv/' + name),
                encoding='utf-8').read()

_s170 = _rd170('Nv163Search.java')
_p170 = _rd170('Nv163SearchPure.java')
_sp170 = _rd170('Nv106Sp.java')
_ly170 = _rd170('Nv105Lyrics.java')

# static update constants must not come back (the defect itself)
for _bad170 in ['Function1 TABS_UPDATE', ', TABS_UPDATE,',
                'Function1 TOP_UPDATE', ', TOP_UPDATE,']:
    assert _bad170 not in _s170, '170-searchui: static %s returned' % _bad170
assert 'Function1 SP_UPDATE' not in _sp170 and ', SP_UPDATE,' not in _sp170, \
    '170-searchui: static SP_UPDATE returned'
assert 'Function1 SEC_UPDATE' not in _ly170 and ', SEC_UPDATE,' not in _ly170, \
    '170-searchui: static SEC_UPDATE returned'

# fresh update lambdas at the four AndroidView sites
assert _s170.count('new Function1() { public Object invoke(Object o) { bindTabs((View) o);') == 1, \
    '170-searchui: tabs fresh update lambda'
assert _s170.count('new Function1() { public Object invoke(Object o) { bindTop((View) o);') == 1, \
    '170-searchui: top-card fresh update lambda'
assert '((SpView) o).bind(fq, false)' in _sp170, \
    '170-searchui: Spotify content fresh update lambda'
assert '((Section) o).bind(query)' in _ly170, \
    '170-searchui: lyric section fresh update lambda'

# pill follows selection: direct bind on tap + sliding glass + pure geometry
for _n170 in ['bindLiveTabs();', 'static void placePill(', 'pillShouldAnimate(',
              'sourceRefreshNeeded(prev, cur)', 'topItemKey(topSong.id, topSong.title)']:
    assert _n170 in _s170, '170-searchui: Nv163Search missing ' + _n170
for _n170 in ['public static int pillXPx(', 'public static boolean pillShouldAnimate(',
              'public static boolean sourceRefreshNeeded(',
              'public static String topItemKey(']:
    assert _n170 in _p170, '170-searchui: Nv163SearchPure missing ' + _n170

# r18 invariants kept (FAB gate / synthetic-focus guard / teardown)
for _n170 in ['tabTapGuarded(syntheticFocus, tappedRoute, selected)',
              'focusSearchGuarded()', 'TEARDOWN_POP_THROUGH', 'openGate(']:
    assert _n170 in _s170, '170-searchui: r18 invariant lost: ' + _n170

LOG.append('OK 170-searchui glass pill follows selected tab (guard, no smali)')
