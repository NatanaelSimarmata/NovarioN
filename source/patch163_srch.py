


for _rel163, _old163, _new163, _n163 in [

        ('com/metrolist/music/viewmodels/OnlineSearchViewModel',
         'Lcom/novarion/app/nv/Nv161Srch;->onSummary(',
         'Lcom/novarion/app/nv/Nv163Srch;->onSummary(', 2),

        ('com/metrolist/music/viewmodels/OnlineSearchViewModel$enrichSummary$2',
         'Lcom/novarion/app/nv/Nv161Srch;->onEnriched(',
         'Lcom/novarion/app/nv/Nv163Srch;->onEnriched(', 1),

        ('com/metrolist/music/viewmodels/OnlineSearchViewModel$1$1',
         'Lcom/novarion/app/nv/Nv160Srch;->onFiltered(',
         'Lcom/novarion/app/nv/Nv163Srch;->onFiltered(', 1),

        ('com/metrolist/music/viewmodels/'
         'OnlineSearchSuggestionViewModel$1$invokeSuspend$$inlined$flatMapLatest$1',
         'Lcom/novarion/app/nv/Nv161Srch;->onSuggestions(',
         'Lcom/novarion/app/nv/Nv163Srch;->onSuggestions(', 1)]:
    _p163 = smali(_rel163)
    _s163 = rd(_p163)
    if _s163.count(_new163) == _n163 and _old163 not in _s163:
        LOG.append('OK 163-srch %s already rerouted (idempotent no-op)'
                   % _rel163.rsplit('/', 1)[-1])
    else:
        assert _s163.count(_old163) == _n163, \
            '163-srch reroute anchor %s count %d != %d (run patch159+160+161 first)' \
            % (_rel163, _s163.count(_old163), _n163)
        wr(_p163, _s163.replace(_old163, _new163))
        LOG.append('OK 163-srch %s: hook -> Nv163Srch (decoration-aware accuracy)'
                   % _rel163.rsplit('/', 1)[-1])
LOG.append('OK 163-srch done')
