


_NV160SRCH = 'Lcom/novarion/app/nv/Nv160Srch;'
_PAGE160 = 'Lcom/metrolist/innertube/pages/SearchSummaryPage;'
_VM160 = 'Lcom/metrolist/music/viewmodels/OnlineSearchViewModel;'
_FLAGS160 = 'Lcom/metrolist/music/viewmodels/SearchFlags;'
_ONSUMMARY160 = (_NV160SRCH + '->onSummary(' + _VM160 + _PAGE160 +
                 'Ljava/lang/String;Ljava/lang/String;' + _FLAGS160 + ')' + _PAGE160)
_ONENRICHED160 = (_NV160SRCH + '->onEnriched(' + _VM160 + _PAGE160 +
                  'Ljava/lang/String;)' + _PAGE160)
_ONFILTERED160 = (_NV160SRCH + '->onFiltered(Ljava/util/List;Ljava/lang/String;'
                  'Ljava/lang/String;)Ljava/util/List;')
_RERANKPAGE159 = ('Lcom/novarion/app/nv/Nv159Srch;->rerankPage(' + _PAGE160 +
                  'Ljava/lang/String;)' + _PAGE160)


_p160 = smali('com/metrolist/music/viewmodels/OnlineSearchViewModel')
_s160 = rd(_p160)
if 'Nv160Srch' in _s160:
    LOG.append('OK 160-srch OnlineSearchViewModel already patched (idempotent no-op)')
else:
    _a160 = ('    invoke-static {v10, v3}, ' + _RERANKPAGE159 + '\n'
             '\n'
             '    move-result-object v10\n')
    assert _s160.count(_a160) == 1, '160-srch loadSummaryPage 159-hook anchor count %d' % _s160.count(_a160)
    _s160 = _s160.replace(_a160,
                          '    invoke-static {p0, v10, v3, v12, v11}, ' + _ONSUMMARY160 + '\n'
                          '\n'
                          '    move-result-object v10\n')
    _a160 = ('    if-eqz v9, :cond_6\n'
             '\n'
             '    .line 115\n'
             '    .line 116\n'
             '    invoke-virtual {v2, v9}, Landroidx/compose/runtime/ParcelableSnapshotMutableState;->setValue(Ljava/lang/Object;)V\n')
    assert _s160.count(_a160) == 1, '160-srch cache-hit anchor count %d' % _s160.count(_a160)
    _s160 = _s160.replace(_a160,
                          '    if-eqz v9, :cond_6\n'
                          '\n'
                          '    invoke-static {p0, v9, v3, v1, p1}, ' + _ONSUMMARY160 + '\n'
                          '\n'
                          '    move-result-object v9\n'
                          '\n'
                          '    .line 115\n'
                          '    .line 116\n'
                          '    invoke-virtual {v2, v9}, Landroidx/compose/runtime/ParcelableSnapshotMutableState;->setValue(Ljava/lang/Object;)V\n')
    wr(_p160, _s160)
    LOG.append('OK 160-srch All tab initial+cache-hit: onSummary (fetch/merge original)')


_p160 = smali('com/metrolist/music/viewmodels/OnlineSearchViewModel$enrichSummary$2')
_s160 = rd(_p160)
if 'Nv160Srch' in _s160:
    LOG.append('OK 160-srch enrichSummary$2 already patched (idempotent no-op)')
else:
    _a160 = ('    invoke-static {v5, v6, p0, v0, v3}, '
             'Lcom/metrolist/innertube/pages/SearchRanking;->arrange(' + _PAGE160 +
             'Ljava/lang/String;ZLio/ktor/http/cio/HttpParserKt$$ExternalSyntheticLambda0;'
             'Lcom/metrolist/innertube/models/ArtistItem;)' + _PAGE160 + '\n')
    assert _s160.count(_a160) == 1, '160-srch enrich arrange anchor count %d' % _s160.count(_a160)
    _s160 = _s160.replace(_a160,
                          '    iget-object v8, p0, Lcom/metrolist/music/viewmodels/'
                          'OnlineSearchViewModel$enrichSummary$2;->this$0:' + _VM160 + '\n'
                          '\n' + _a160)
    _a160 = ('    invoke-static {p0, v6}, ' + _RERANKPAGE159 + '\n'
             '\n'
             '    move-result-object p0\n')
    assert _s160.count(_a160) == 1, '160-srch enrich 159-hook anchor count %d' % _s160.count(_a160)
    _s160 = _s160.replace(_a160,
                          '    invoke-static {v8, p0, v6}, ' + _ONENRICHED160 + '\n'
                          '\n'
                          '    move-result-object p0\n')
    wr(_p160, _s160)
    LOG.append('OK 160-srch All tab enriched: onEnriched (sync merge if fetch landed)')


_p160 = smali('com/metrolist/music/viewmodels/OnlineSearchViewModel$1$1')
_s160 = rd(_p160)
if 'Nv160Srch' in _s160:
    LOG.append('OK 160-srch OnlineSearchViewModel$1$1 already patched (idempotent no-op)')
else:
    _a160 = ('    invoke-static {v2, v8}, Lcom/novarion/app/nv/Nv159Srch;'
             '->rerankFiltered(Ljava/util/List;Ljava/lang/String;)Ljava/util/List;\n')
    assert _s160.count(_a160) == 1, '160-srch filtered 159-hook anchor count %d' % _s160.count(_a160)
    _s160 = _s160.replace(_a160,
                          '    invoke-static {v2, v8, v4}, ' + _ONFILTERED160 + '\n')
    wr(_p160, _s160)
    LOG.append('OK 160-srch filtered tabs: onFiltered (original pinned first on Songs)')
LOG.append('OK 160-srch done')
