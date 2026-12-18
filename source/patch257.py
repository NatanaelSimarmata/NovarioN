# 257: liked artists must never be unbookmarked by YTM subscription sync.
#
# Root cause (Nova 1.33 video: picker adds 3, Artis briefly shows them, ~1 s
# later back to 0): opening Perpustakaan/Beranda refreshes LibraryMix/Home,
# which runs SyncUtils full sync (LibraryMixViewModel$refresh$1 ->
# performFullSyncSuspend; HomeViewModel$refresh$2 -> tryAutoSync).
# executeSyncArtistsSubscriptions fetches the YTM subscribed-artist id set,
# then collects every locally bookmarked artist NOT in that set and updates
# each with copy(bookmarkedAt = null) (mask 0x1df, bit5 clear, value v10=null
# when bookmarkedAt was non-null). Picker artists are local bookmarks only,
# never YTM subscriptions (and a different/empty YouTube account is allowed),
# so the sync that lands right after the picker wipes them. The 253 prefs
# repair cannot save the screen: it already ran in Nv110Lib.load before the
# sync finished, and mergeIfNeeded's repair is throttled to 1x/60 s.
#
# Fix: make the removal list always empty (unconditional skip of the add).
# The rest of the sync is untouched: YTM-subscribed artists are still
# inserted/bookmarked (union), so sync can only add artists, never remove.
# Deliberate removal still works via the NovarioN picker (local DB + prefs);
# a picker-removed artist that is still YTM-subscribed may be re-added by a
# later full sync, exactly as before this patch. Server data untouched.
# Integration: exec from patch137.py chain (globals: smali, rd, wr, LOG, W, B),
# after patch250 and before patch208 (which raises SystemExit).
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
