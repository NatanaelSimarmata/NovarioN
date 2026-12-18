# NovarioN 1.23 r10 worker "srch" (fix-only; exec'd from patch137.py AFTER patch160_srch.py).
# Idempotent: already-fixed file = logged no-op. Requires patch159+patch160 to have run.
#
# BUG (r9 phone crash, tasks/r9test-5-crash.txt): VerifyError in
# OnlineSearchViewModel$enrichSummary$2.invokeSuspend at 0xD3: "instance field access on object
# that has non-reference type Boolean". Root cause: patch160 inserted
#   iget-object v8, p0, ...$enrichSummary$2;->this$0:...OnlineSearchViewModel;
# immediately before SearchRanking.arrange(v5, v6, p0, v0, v3), assuming p0 was still `this`.
# It was not: two instructions earlier the original code does
#   iget-object  v0, p0, ...->this$0:...;          (v0 = ViewModel)
#   iget-object  v6, v0, ...->query:Ljava/lang/String;
#   iget-boolean p0, p0, ...->$musicOnly:Z         (p0 clobbered: now Boolean, arrange's Z arg)
#   iget-object  v0, v0, ...->sameRecording:...;
#   invoke-static {v5, v6, p0, v0, v3}, arrange(Page, String, Z, lambda, ArtistItem)
# so patch160's iget read a field off a Boolean register -> whole class rejected -> search crash.
#
# FIX: drop the broken iget; stash the ViewModel into v8 right after v0=this$0 is loaded
# (move-object v8, v0), before p0 is clobbered. v8 is dead there (last original use is
# :cond_6 move-object v0, v8, sections list; never read again in the method) and the stash
# dominates arrange()+onEnriched(v8, p0=page, v6=query) on both resume paths (label 1 via
# :cond_6 and label 2 via goto :goto_4 converge before the v0=this$0 load). Behaviour unchanged:
# Nv160Srch.onEnriched still merges the fetched original (Top+Songs #1, variants demoted).
#
# BITChord (Nova 14:25 "Tiru BitChord ketika mencari lagu", clarified 14:27: search by TITLE and
# by LYRICS): title ranking unchanged (Nv159/Nv160). Lyrics: existing "Lagu yang cocok dengan
# lirik" section (Nv105Lyrics/LRCLIB, matched line shown) only ran for lyricLike queries; the
# Nv161Srch wrappers (section 3 reroute, identical signatures) also force it when title search
# has no exact-title song and query >=2 words (Nv161SrchPure.shouldLyricSearch). Live results
# while typing are re-ranked with the same accuracy order via Nv161Srch.onSuggestions hooked
# right after searchSuggestions() returns (v3=suggestions/null, v2=query String on both fresh
# and resumed paths: restored from L$4:String before :goto_1). Accent-insensitive matching
# already existed (Nv159SrchPure.normalize). Library filter / swipe-to-queue: UI work, not done.
# Coordinator: 'patch161_srch.py' is already in the _f161 list in patch137.py (after 160 via _f160);
# make sure java/com/novarion/app/nv/Nv161Srch.java + Nv161SrchPure.java are compiled in like
# the other nv classes (Nv105Lyrics.java Section.bind now reads Nv161Srch.forceLyricQuery).

_VM161 = 'Lcom/metrolist/music/viewmodels/OnlineSearchViewModel;'
_ENR161 = 'Lcom/metrolist/music/viewmodels/OnlineSearchViewModel$enrichSummary$2;'
_PAGE161 = 'Lcom/metrolist/innertube/pages/SearchSummaryPage;'
_ARRANGE161 = ('Lcom/metrolist/innertube/pages/SearchRanking;->arrange(' + _PAGE161 +
               'Ljava/lang/String;ZLio/ktor/http/cio/HttpParserKt$$ExternalSyntheticLambda0;'
               'Lcom/metrolist/innertube/models/ArtistItem;)' + _PAGE161)
_ONENRICHED161 = ('Lcom/novarion/app/nv/Nv160Srch;->onEnriched(' + _VM161 + _PAGE161 +
                  'Ljava/lang/String;)' + _PAGE161)

# 1) VerifyError fix: enrichSummary$2 stash this$0 from v0 before p0 becomes Boolean.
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
    # The clobber that caused the crash must still be where we think it is (guard against drift).
    assert _s161.count('iget-boolean p0, p0, ' + _ENR161 + '->$musicOnly:Z') == 1, \
        '161-srch $musicOnly clobber anchor missing'
    _s161 = _s161.replace(_broken161,
                          '    invoke-static {v5, v6, p0, v0, v3}, ' + _ARRANGE161 + '\n')
    _s161 = _s161.replace(_a161, _stash161)
    assert _broken161 not in _s161 and _s161.count('move-object v8, v0') == 1
    wr(_p161, _s161)
    LOG.append('OK 161-srch enrichSummary$2: stash this$0 v8<-v0 before p0=Boolean (VerifyError fix)')

# 2) BitChord-style live results: re-rank recommended items while typing.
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
# 3) BitChord title+lyrics: reroute the All-tab hooks through the Nv161Srch wrappers
#    (identical signatures/registers; wrapper calls Nv160Srch then decides lyric forcing).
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
