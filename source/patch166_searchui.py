


_N166 = 'Lcom/novarion/app/nv/Nv163Search;'
_VS166 = 'Lcom/metrolist/music/viewmodels/SearchSuggestionViewState;'

def _filter166(path, iget, call, count, tag):
    """Insert `call` right after each `iget` line (value filtered in place).
    Already-filtered occurrences are skipped; a partial tree is completed."""
    s = rd(path)
    done = s.count(iget + call)
    if done == count:
        LOG.append('OK 166-searchui %s (idempotent skip)' % tag)
        return
    assert done < count, '166-searchui %s: %d filtered > %d expected' % (tag, done, count)

    park = '\x00166park\x00'
    s = s.replace(iget + call, park)
    assert s.count(iget) == count - done, \
        '166-searchui %s: anchor %d != %d in %s' % (tag, s.count(iget), count - done, path)
    s = s.replace(iget, iget + call).replace(park, iget + call)
    wr(path, s)
    LOG.append('OK 166-searchui %s' % tag)


_p = smali('com/metrolist/music/ui/screens/AlbumScreenKt$$ExternalSyntheticLambda7')


_filter166(_p,
    '    iget-boolean v2, v2, ' + _VS166 + '->isUrlQuery:Z\n',
    '\n    invoke-static {v2}, ' + _N166 + '->searchFlag(Z)Z\n'
    '\n    move-result v2\n',
    1, 'parsed-url flag -> Nv163Search.searchFlag')


_filter166(_p,
    '    iget-object v0, v0, ' + _VS166 + '->history:Ljava/util/List;\n',
    '\n    invoke-static {v0}, ' + _N166 + '->searchList(Ljava/util/List;)Ljava/util/List;\n'
    '\n    move-result-object v0\n',
    2, 'history list -> Nv163Search.searchList')


_filter166(_p,
    '    iget-object v0, v0, ' + _VS166 + '->suggestions:Ljava/util/List;\n',
    '\n    invoke-static {v0}, ' + _N166 + '->searchList(Ljava/util/List;)Ljava/util/List;\n'
    '\n    move-result-object v0\n',
    1, 'suggestions list -> Nv163Search.searchList')
_filter166(_p,
    '    iget-object v2, v2, ' + _VS166 + '->suggestions:Ljava/util/List;\n',
    '\n    invoke-static {v2}, ' + _N166 + '->searchList(Ljava/util/List;)Ljava/util/List;\n'
    '\n    move-result-object v2\n',
    1, 'suggestions size -> Nv163Search.searchList')


_filter166(_p,
    '    iget-object v0, v0, ' + _VS166 + '->items:Ljava/util/List;\n',
    '\n    invoke-static {v0}, ' + _N166 + '->searchList(Ljava/util/List;)Ljava/util/List;\n'
    '\n    move-result-object v0\n',
    2, 'song items list -> Nv163Search.searchList')

LOG.append('OK 166-searchui done')
