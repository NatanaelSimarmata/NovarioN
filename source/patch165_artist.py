# NovarioN 1.23 r14 worker B "artist" (favourite artist tap -> "Artist page could not be loaded").
# exec'd from patch137.py LAST (globals: smali, rd, wr, LOG, os, re).
# Idempotent: already-rerouted file = logged no-op. Assert-checked anchor counts.
#
# Root cause (NOTES-165-artist.md): Explore > Your favourite artists rows are still fake
# "LA…" artist rows (grey circles, no photo); YouTube browse of an LA… id is HTTP 400, so
# ArtistViewModel.fetchArtistsFromYTM fails, and the old NvArtistFix dialog resolve is
# dead (song-search runs no longer carry an artist browseId). Nv165Artist resolves a
# non-channel id on demand by exact name via artist search, remaps the DB row to the
# UC… browseId and opens the real page; UC…/LOCAL_ARTIST_… ids delegate to NvArtistFix
# unchanged. This patch only reroutes the two existing hook call sites to Nv165Artist
# with identical signatures/registers. No Compose emission anywhere (plain invoke-static
# reroutes in ViewModel code; qa162 pre-skip rule untouched), no new permissions.
# Coordinator: compile java/com/novarion/app/nv/Nv165Artist.java + Nv165ArtistPure.java
# in like the other nv classes (build105.sh already globs java/).

for _rel165, _old165, _new165, _n165 in [
        # fetchArtistsFromYTM entry: NvArtistFix.started(vm) -> Nv165Artist.started(vm)
        ('com/metrolist/music/viewmodels/ArtistViewModel',
         'Lcom/novarion/app/nv/NvArtistFix;->started(',
         'Lcom/novarion/app/nv/Nv165Artist;->started(', 1),
        # fetch coroutine failure: NvArtistFix.failed(err) -> Nv165Artist.failed(err)
        ('com/metrolist/music/viewmodels/ArtistViewModel$fetchArtistsFromYTM$1',
         'Lcom/novarion/app/nv/NvArtistFix;->failed(',
         'Lcom/novarion/app/nv/Nv165Artist;->failed(', 1)]:
    _p165 = smali(_rel165)
    _s165 = rd(_p165)
    if _s165.count(_new165) == _n165 and _old165 not in _s165:
        LOG.append('OK 165-artist %s already rerouted (idempotent no-op)'
                   % _rel165.rsplit('/', 1)[-1])
    else:
        assert _s165.count(_old165) == _n165, \
            '165-artist reroute anchor %s count %d != %d' \
            % (_rel165, _s165.count(_old165), _n165)
        wr(_p165, _s165.replace(_old165, _new165))
        LOG.append('OK 165-artist %s: hook -> Nv165Artist (on-demand LA-id resolve)'
                   % _rel165.rsplit('/', 1)[-1])
LOG.append('OK 165-artist done')
