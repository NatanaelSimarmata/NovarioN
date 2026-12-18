# NovarioN 1.23 r8 worker "srch" (#13 search accuracy).
# exec'd from patch137.py (globals: smali, rd, wr, rep, LOG, W, os, re).
# Root cause: SearchRanking.arrange() never scores query match; it keeps YouTube order unless the top
# song looks like a medley / is suspiciously long ("blinding lights" -> Top result "Flashing Lights").
# Fix: after each arrange() call (All tab, initial + enriched) run Nv159Srch.rerankPage(page, query);
# for filtered tabs (Songs/Videos/Albums/Artists/...) run Nv159Srch.rerankFiltered(list, query) right
# before the ItemsPage is stored. Exact title first, exact title+artist above that, cover/slowed/sped
# up/acoustic/remix/karaoke/... demoted unless typed. Logic: Nv159SrchPure (+ qa159/srch tests).
# Coordinator: add 'patch159_srch.py' to the _f159 list in patch137.py (after patch158_* block).

_NV159SRCH = 'Lcom/novarion/app/nv/Nv159Srch;'
_PAGE159 = 'Lcom/metrolist/innertube/pages/SearchSummaryPage;'
_ARRANGE159 = ('Lcom/metrolist/innertube/pages/SearchRanking;->arrange(' + _PAGE159 +
               'Ljava/lang/String;ZLio/ktor/http/cio/HttpParserKt$$ExternalSyntheticLambda0;'
               'Lcom/metrolist/innertube/models/ArtistItem;)' + _PAGE159)

# 1) All tab, initial page: OnlineSearchViewModel.loadSummaryPage, arrange(v0, v3=query, ...) -> v10.
_p159 = smali('com/metrolist/music/viewmodels/OnlineSearchViewModel')
_s159 = rd(_p159)
_a159 = ('    invoke-static {v0, v3, v1, v4, v5}, ' + _ARRANGE159 + '\n'
         '\n'
         '    .line 327\n'
         '    .line 328\n'
         '    .line 329\n'
         '    move-result-object v10\n')
assert _s159.count(_a159) == 1, '159-srch loadSummaryPage arrange anchor count %d' % _s159.count(_a159)
assert 'Nv159Srch' not in _s159, '159-srch OnlineSearchViewModel already patched'
_s159 = _s159.replace(_a159, _a159 +
                      '\n'
                      '    invoke-static {v10, v3}, ' + _NV159SRCH +
                      '->rerankPage(' + _PAGE159 + 'Ljava/lang/String;)' + _PAGE159 + '\n'
                      '\n'
                      '    move-result-object v10\n')
wr(_p159, _s159)
LOG.append('OK 159-srch All tab initial: rerankPage after arrange (OnlineSearchViewModel)')

# 2) All tab, enriched page: OnlineSearchViewModel$enrichSummary$2, arrange(v5, v6=query, ...) -> p0.
_p159 = smali('com/metrolist/music/viewmodels/OnlineSearchViewModel$enrichSummary$2')
_s159 = rd(_p159)
_a159 = ('    invoke-static {v5, v6, p0, v0, v3}, ' + _ARRANGE159 + '\n'
         '\n'
         '    .line 213\n'
         '    .line 214\n'
         '    .line 215\n'
         '    move-result-object p0\n')
assert _s159.count(_a159) == 1, '159-srch enrichSummary arrange anchor count %d' % _s159.count(_a159)
assert 'Nv159Srch' not in _s159, '159-srch enrichSummary$2 already patched'
_s159 = _s159.replace(_a159, _a159 +
                      '\n'
                      '    invoke-static {p0, v6}, ' + _NV159SRCH +
                      '->rerankPage(' + _PAGE159 + 'Ljava/lang/String;)' + _PAGE159 + '\n'
                      '\n'
                      '    move-result-object p0\n')
wr(_p159, _s159)
LOG.append('OK 159-srch All tab enriched: rerankPage after arrange (enrichSummary$2)')

# 3) Filtered tabs: OnlineSearchViewModel$1$1 emit, v2 = filtered list, v3 = ViewModel (query field),
#    v8 is dead here (reused for the ItemsPage right after). Rerank before ItemsPage is stored/cached.
_p159 = smali('com/metrolist/music/viewmodels/OnlineSearchViewModel$1$1')
_s159 = rd(_p159)
_a159 = ('    .line 382\n'
         '    :cond_14\n'
         '    iget-object v6, v6, Lcom/metrolist/innertube/pages/SearchResult;->continuation:Ljava/lang/String;\n')
assert _s159.count(_a159) == 1, '159-srch filtered ItemsPage anchor count %d' % _s159.count(_a159)
assert 'Nv159Srch' not in _s159, '159-srch OnlineSearchViewModel$1$1 already patched'
_s159 = _s159.replace(_a159,
                      '    .line 382\n'
                      '    :cond_14\n'
                      '    iget-object v8, v3, Lcom/metrolist/music/viewmodels/OnlineSearchViewModel;->query:Ljava/lang/String;\n'
                      '\n'
                      '    invoke-static {v2, v8}, ' + _NV159SRCH +
                      '->rerankFiltered(Ljava/util/List;Ljava/lang/String;)Ljava/util/List;\n'
                      '\n'
                      '    move-result-object v2\n'
                      '\n'
                      '    iget-object v6, v6, Lcom/metrolist/innertube/pages/SearchResult;->continuation:Ljava/lang/String;\n')
wr(_p159, _s159)
LOG.append('OK 159-srch filtered tabs: rerankFiltered before ItemsPage store (OnlineSearchViewModel$1$1)')
LOG.append('OK 159-srch done')
