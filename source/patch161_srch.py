


_VM161 = 'Lcom/metrolist/music/viewmodels/OnlineSearchViewModel;'
_ENR161 = 'Lcom/metrolist/music/viewmodels/OnlineSearchViewModel$enrichSummary$2;'
_PAGE161 = 'Lcom/metrolist/innertube/pages/SearchSummaryPage;'
_ARRANGE161 = ('Lcom/metrolist/innertube/pages/SearchRanking;->arrange(' + _PAGE161 +
               'Ljava/lang/String;ZLio/ktor/http/cio/HttpParserKt$$ExternalSyntheticLambda0;'
               'Lcom/metrolist/innertube/models/ArtistItem;)' + _PAGE161)
_ONENRICHED161 = ('Lcom/novarion/app/nv/Nv160Srch;->onEnriched(' + _VM161 + _PAGE161 +
                  'Ljava/lang/String;)' + _PAGE161)


_p161 = smali('com/metrolist/music/viewmodels/OnlineSearchViewModel$enrichSummary$2')
_s161 = rd(_p161)
_broken161 = ('    iget-object v8, p0, ' + _ENR161 + '->this$0:' + _VM161 + '\n'
              '\n'
              '    invoke-static {v5, v6, p0, v0, v3}, ' + _ARRANGE161 + '\n')
_stash161 = ('    iget-object v0, p0, ' + _ENR161 + '->this$0:' + _VM161 + '\n'
             '\n'
             '    move-object v8, v0\n'
             '\n'
             '    .line 205\n'
             '    .line 206\n'
             '    iget-object v6, v0, ' + _VM161 + '->query:Ljava/lang/String;\n')
_ONENRICHED161B = _ONENRICHED161.replace('Nv160Srch', 'Nv161Srch')
if _broken161 not in _s161 and 'move-object v8, v0' in _s161 \
        and (_ONENRICHED161 in _s161 or _ONENRICHED161B in _s161):
    LOG.append('OK 161-srch enrichSummary$2 already fixed (idempotent no-op)')
else:
    assert _ONENRICHED161 in _s161 or _ONENRICHED161B in _s161, \
        '161-srch: patch160 onEnriched hook missing (run patch160 first)'
    assert _s161.count(_broken161) == 1, \
        '161-srch broken iget anchor count %d' % _s161.count(_broken161)
    _a161 = ('    iget-object v0, p0, ' + _ENR161 + '->this$0:' + _VM161 + '\n'
             '\n'
             '    .line 205\n'
             '    .line 206\n'
             '    iget-object v6, v0, ' + _VM161 + '->query:Ljava/lang/String;\n')
    assert _s161.count(_a161) == 1, '161-srch this$0/query anchor count %d' % _s161.count(_a161)

    assert _s161.count('iget-boolean p0, p0, ' + _ENR161 + '->$musicOnly:Z') == 1, \
        '161-srch $musicOnly clobber anchor missing'
    _s161 = _s161.replace(_broken161,
                          '    invoke-static {v5, v6, p0, v0, v3}, ' + _ARRANGE161 + '\n')
    _s161 = _s161.replace(_a161, _stash161)
    assert _broken161 not in _s161 and _s161.count('move-object v8, v0') == 1
    wr(_p161, _s161)
    LOG.append('OK 161-srch enrichSummary$2: stash this$0 v8<-v0 before p0=Boolean (VerifyError fix)')


_p161 = smali('com/metrolist/music/viewmodels/'
              'OnlineSearchSuggestionViewModel$1$invokeSuspend$$inlined$flatMapLatest$1')
_s161 = rd(_p161)
if 'Nv161Srch' in _s161:
    LOG.append('OK 161-srch suggestions already patched (idempotent no-op)')
else:
    _a161 = ('    check-cast v3, Lcom/metrolist/innertube/models/SearchSuggestions;\n'
             '\n'
             '    .line 190\n'
             '    .line 191\n'
             '    iget-object v4, v4, Lcom/metrolist/music/viewmodels/'
             'OnlineSearchSuggestionViewModel;->context:Landroid/content/Context;\n')
    assert _s161.count(_a161) == 1, '161-srch suggestions anchor count %d' % _s161.count(_a161)
    _s161 = _s161.replace(_a161,
                          '    check-cast v3, Lcom/metrolist/innertube/models/SearchSuggestions;\n'
                          '\n'
                          '    invoke-static {v3, v2}, Lcom/novarion/app/nv/Nv161Srch;'
                          '->onSuggestions(Lcom/metrolist/innertube/models/SearchSuggestions;'
                          'Ljava/lang/String;)Lcom/metrolist/innertube/models/SearchSuggestions;\n'
                          '\n'
                          '    move-result-object v3\n'
                          '\n'
                          '    .line 190\n'
                          '    .line 191\n'
                          '    iget-object v4, v4, Lcom/metrolist/music/viewmodels/'
                          'OnlineSearchSuggestionViewModel;->context:Landroid/content/Context;\n')
    wr(_p161, _s161)
    LOG.append('OK 161-srch live suggestions: onSuggestions re-rank (BitChord-style live results)')


for _rel161, _old161, _new161, _n161 in [
        ('com/metrolist/music/viewmodels/OnlineSearchViewModel',
         'Lcom/novarion/app/nv/Nv160Srch;->onSummary(', 'Lcom/novarion/app/nv/Nv161Srch;->onSummary(', 2),
        ('com/metrolist/music/viewmodels/OnlineSearchViewModel$enrichSummary$2',
         'Lcom/novarion/app/nv/Nv160Srch;->onEnriched(', 'Lcom/novarion/app/nv/Nv161Srch;->onEnriched(', 1)]:
    _p161 = smali(_rel161)
    _s161 = rd(_p161)
    if _s161.count(_new161) == _n161 and _old161 not in _s161:
        LOG.append('OK 161-srch %s already rerouted (idempotent no-op)' % _rel161.rsplit('/', 1)[-1])
    else:
        assert _s161.count(_old161) == _n161, \
            '161-srch reroute anchor %s count %d != %d' % (_rel161, _s161.count(_old161), _n161)
        wr(_p161, _s161.replace(_old161, _new161))
        LOG.append('OK 161-srch %s: hook -> Nv161Srch wrapper (title+lyrics)' % _rel161.rsplit('/', 1)[-1])
LOG.append('OK 161-srch done')
