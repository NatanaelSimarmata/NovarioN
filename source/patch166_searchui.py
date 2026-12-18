# NovarioN 1.23 r15 worker A: search UI fixes (sticky search remnants in
# Jelajahi; FAB over login is fixed in Nv163Search.java, no smali needed).
# exec'd from patch137.py after the patch165 entries (globals: smali, rd, wr,
# LOG, W, B, os, re). Idempotent + self-healing: every hook is a logged
# no-op on a second run, and a partially applied tree is completed.
#
# Root cause (proven, r14 video tasks/r14test-12-sticky-search.mp4): the
# ghost "recent searches" row in Jelajahi is not a decor overlay. It is the
# history item of OnlineSearchScreen's own LazyColumn: the content lambda
# (AlbumScreenKt$$ExternalSyntheticLambda7, default case) registers
# viewState.history items UNCONDITIONALLY, then the discovery item when the
# query is blank, then suggestions/song items. Explore mode clears the
# query, so Jelajahi rendered history + discovery stacked over the themed
# background after every Search visit (and it scrolls with the content).
#
# Fix: filter every search-only section through Nv163Search.searchList /
# searchFlag, which return empty/false unless the current nav entry is the
# bound Search-menu entry. Discovery registration is untouched, so Jelajahi
# keeps its full content; the Search menu keeps history/suggestions/items.
#
# Compose safety (qa162): these invokes sit in the LazyListScope DSL lambda
# (item registration, no composition emission, same class as topPage) and
# replace nothing but the list/boolean value. No scope-block lambda is
# wrapped or re-targeted; no emission before any skip decision.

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
    # park finished occurrences, filter the rest, restore
    park = '\x00166park\x00'
    s = s.replace(iget + call, park)
    assert s.count(iget) == count - done, \
        '166-searchui %s: anchor %d != %d in %s' % (tag, s.count(iget), count - done, path)
    s = s.replace(iget, iget + call).replace(park, iget + call)
    wr(path, s)
    LOG.append('OK 166-searchui %s' % tag)

# OnlineSearchScreen LazyColumn content lambda (merged synthetic; the
# SearchSuggestionViewState igets below exist only in its default case,
# which is the OnlineSearchScreen content -- counts asserted).
_p = smali('com/metrolist/music/ui/screens/AlbumScreenKt$$ExternalSyntheticLambda7')

# parsed-URL header/item: search-only (v2 = isUrlQuery)
_filter166(_p,
    '    iget-boolean v2, v2, ' + _VS166 + '->isUrlQuery:Z\n',
    '\n    invoke-static {v2}, ' + _N166 + '->searchFlag(Z)Z\n'
    '\n    move-result v2\n',
    1, 'parsed-url flag -> Nv163Search.searchFlag')

# history items + divider size check (v0 = history list, x2)
_filter166(_p,
    '    iget-object v0, v0, ' + _VS166 + '->history:Ljava/util/List;\n',
    '\n    invoke-static {v0}, ' + _N166 + '->searchList(Ljava/util/List;)Ljava/util/List;\n'
    '\n    move-result-object v0\n',
    2, 'history list -> Nv163Search.searchList')

# suggestions items (v0) + divider size check (v2)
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

# song suggestion items + empty check (v0 = items list, x2)
_filter166(_p,
    '    iget-object v0, v0, ' + _VS166 + '->items:Ljava/util/List;\n',
    '\n    invoke-static {v0}, ' + _N166 + '->searchList(Ljava/util/List;)Ljava/util/List;\n'
    '\n    move-result-object v0\n',
    2, 'song items list -> Nv163Search.searchList')

LOG.append('OK 166-searchui done')
