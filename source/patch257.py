


import os
_p = smali('com/metrolist/music/utils/SyncUtils$executeSyncArtistsSubscriptions$2')
_s = rd(_p)
assert 'bookmarkedArtistEntitiesByNameAsc' in _s, '257 wrong file: no bookmarkedArtistEntitiesByNameAsc'
assert _s.count('Ljava/util/Set;->contains(Ljava/lang/Object;)Z') == 1, '257 subscription-set filter'
_old = '    if-nez v15, :cond_7\n'
_new = ('    # 257: never unbookmark local liked artists absent from YTM subscriptions\n'
        '    goto :cond_7\n')
assert _s.count(_old) == 1, '257 artist-sync removal filter matched %d' % _s.count(_old)
_s = _s.replace(_old, _new)
assert '    if-nez v15, :cond_7\n' not in _s
wr(_p, _s)
LOG.append('OK 257 SyncUtils artist sync union-only (no unbookmark of local liked artists)')
