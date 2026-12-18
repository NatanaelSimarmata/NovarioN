


_p169 = smali('com/metrolist/music/ui/component/BottomSheetKt')
_s169 = rd(_p169)
_i169 = _s169.index('.method public static final BottomSheet(')
_body169 = _s169[_i169:_s169.index('.end method', _i169)]
assert _body169.count('PredictiveBackHandler') == 1, '169-back: predictive anchor count'
assert '# r17-168: predictive handler DISABLED' in _body169, \
    '169-back: patch168_back must run first (predictive disabled)'
assert _body169.count('Lcom/novarion/app/nv/Nv166Back;->armed(') == 1, \
    '169-back: armed hook count != 1'
assert _body169.count('Lcom/novarion/app/nv/Nv168Back;->touch(') == 1, \
    '169-back: touch hook count != 1'
assert _body169.index('shouldExecute') < _body169.index('Nv168Back;->touch('), \
    '169-back: touch before skip decision (qa162 pre-skip emit)'
assert _body169.count('0x16700001') == 1 and _body169.count('0x16700002') == 1, \
    '169-back: conditional handler group keys changed'
assert _body169.count('BackHandlerKt;->BackHandler') == 1, \
    '169-back: sheet BackHandler count != 1'


def _rd169(name):
    return open(os.path.join(B, 'java/com/novarion/app/nv/' + name),
                encoding='utf-8').read()

_pure169 = _rd169('Nv169BackPure.java')
_back169 = _rd169('Nv169Back.java')
_gate169 = _rd169('Nv166BackPure.java')
_setpure169 = _rd169('Nv158SetPure.java')
_armed169 = _rd169('Nv166Back.java')
_cb169 = _rd169('Nv168Back.java')
_pl169 = _rd169('Nv145Pl.java')

assert 'public final class Nv169BackPure' in _pure169, '169-back: Nv169BackPure must be public'
for _n169 in ['public static boolean queueOpen(float progress)',
              'public static boolean shouldRetry(float progress, float minProgress, int retriesUsed)',
              'public static boolean verifyDone(float progress, float minProgress)']:
    assert _pure169.count(_n169) == 1, '169-back: Nv169BackPure missing ' + _n169
assert 'return progress > 0.02f;' in _pure169, '169-back: queueOpen threshold changed'

assert 'public final class Nv169Back' in _back169, '169-back: Nv169Back must be public'
assert _back169.count('public static void collapseVerified(final BottomSheetState state)') == 1, \
    '169-back: collapseVerified must be public, exactly once'
assert 'Nv169BackPure.shouldRetry(progress, minProgress[0], retries[0])' in _back169, \
    '169-back: retry decision not wired to pure logic'


assert 'if (progress > 0.02f) return true;' in _gate169, '169-back: gate floor/cap changed'
assert 'progress <= 1.0001f' not in _gate169 and 'upperDp + 2f' not in _gate169, \
    '169-back: old armed upper cap back in Nv166BackPure'
assert 'progress <= 1.0001f' not in _setpure169 and 'upperDp + 2f' not in _setpure169, \
    '169-back: old armed upper cap back in Nv158SetPure'
assert 'if (progress > 0.02f) return true;' in _armed169, \
    '169-back: Nv166Back short-circuit changed'
assert 'public static boolean armed(BottomSheetState s)' in _armed169, \
    '169-back: armed must stay public'
assert 'public static void touch(final BottomSheetState state, boolean armed)' in _cb169, \
    '169-back: touch must stay public'


assert _cb169.count('Nv169BackPure.queueOpen(') == 1 and 'queue.getProgress() > 0.5f' in _cb169, \
    '169-back: queueOpen touch gate + 201 visibly-open yield gate'
assert _cb169.count('Nv169Back.collapseVerified(state)') == 1, \
    '169-back: Back collapse must be verified, exactly once'
assert _pl169.count('Nv169Back.collapseVerified(s)') == 1, \
    '169-back: Vinyl collapse must be verified, exactly once'

LOG.append('OK 169-back armed gate no-upper-cap + queueOpen yield + verified collapse (guard, no smali change)')
