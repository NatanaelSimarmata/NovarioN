


for _rel165, _old165, _new165, _n165 in [

        ('com/metrolist/music/viewmodels/ArtistViewModel',
         'Lcom/novarion/app/nv/NvArtistFix;->started(',
         'Lcom/novarion/app/nv/Nv165Artist;->started(', 1),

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
