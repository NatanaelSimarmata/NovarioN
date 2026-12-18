


def _rd168(name):
    return open(os.path.join(B, 'java/com/novarion/app/nv/' + name),
                encoding='utf-8').read()

_sync168 = _rd168('Nv139Sync.java')
_data168 = _rd168('Nv167Data.java')
_pure168 = _rd168('Nv168PerfPure.java')
_glink168 = _rd168('Nv113Glink.java')
_ac168 = _rd168('Nv143Ac.java')
_back168 = _rd168('Nv166Back.java')
_srch168 = _rd168('Nv163Search.java')


for _n168 in ['public static boolean skipLibraryCheck(long now, long lastNonEmptyAt)',
              'public static Boolean emptyFromExists(String likedExists, String playlistExists)',
              'public static long retryDelayMs(int consecutiveFailures)']:
    assert _n168 in _pure168, '168-perf: Nv168PerfPure missing ' + _n168
assert 'public final class Nv168PerfPure' in _pure168, '168-perf: Nv168PerfPure must be public'

for _n168 in ['public static boolean libraryEmptyForForce()',
              'public static void invalidateLibraryCache()',
              'EXISTS(SELECT 1 FROM song WHERE liked = 1)']:
    assert _data168.count(_n168) == 1, '168-perf: Nv167Data wiring ' + _n168

assert _data168.count('invalidateLibraryCache();') == 1, '168-perf: snapshot cache invalidation'


_i168 = _sync168.index('Nv167DataPure.forceDue(now')
_j168 = _sync168.index('Nv167Data.libraryEmptyForForce()')
assert _i168 < _j168, '168-perf: forceDue must be checked before the library query'
assert _sync168.count('Nv167Data.libraryEmptyForForce()') == 1, '168-perf: force-check call count'

for _n168 in ['Nv168PerfPure.retryDelayMs(++failStreak)',
              'public static void resetRetry()',
              'failStreak = 0;   // r17-perf: merged']:
    assert _n168 in _sync168, '168-perf: Nv139Sync missing ' + _n168


assert '|| Nv167Data.libraryEmpty() || artistsMissing(me))' in _sync168, '168-perf: upload fresh empty check gone'
assert 'Nv167DataPure.refusedParts(locN, srvN)' in _sync168, '168-perf: upload guard gone'
assert 'Nv167DataPure.deleteAllowed(di.next(), refused)' in _sync168, '168-perf: chunk-delete guard gone'
assert 'public static Fetch fetchVerified(String userId, String token)' in _sync168, \
    '168-perf: fetchVerified gone'
assert 'Nv139Sync.fetchVerified(otherId, gTok)' in _glink168, '168-perf: fetch-before-reset gone'
assert 'if (!fetch.ok)' in _glink168, '168-perf: switch abort on unverified fetch gone'
assert 'Nv167Data.snapshot(NvCtx.ctx()' in _ac168, '168-perf: snapshot before reset gone'
assert 'Nv167Data.invalidateLibraryCache();' in _ac168, '168-perf: forgetSync cache invalidation gone'
assert 'Nv139Sync.resetRetry();' in _ac168, '168-perf: forgetSync retry reset gone'

assert 'Nv167DataPure.setMerged(f.ok, f.library(), pend, localEmpty, known)' in _sync168, \
    '168-perf: setMerged semantics changed'


assert 'if (progress > 0.02f) return true;' in _back168, \
    '168-perf: armed short-circuit gone'
assert 'public static boolean armed(BottomSheetState s)' in _back168, '168-perf: armed must stay public'
assert 'boolean clearWanted = bound != null' in _srch168, \
    '168-perf: maybeClearStaleBinding bound gating gone'
assert 'gateMaintField' in _srch168, '168-perf: fabAuthBlocked field cache gone'
assert _srch168.count('Class.forName("com.novarion.app.nv.NvGate")') == 1, \
    '168-perf: NvGate reflection must be resolve-once'


_p137168 = open(os.path.join(B, 'patch137.py'), encoding='utf-8').read()
assert 'patch166_perf.py' in _p137168, '168-perf: r15 buffer clamp patch unregistered'
assert 'patch168_perf.py' in _p137168, '168-perf: patch168_perf not registered in patch137.py'

LOG.append('OK 168-perf lag-regression guards (force-check cache/backoff, data safety intact, no smali)')
