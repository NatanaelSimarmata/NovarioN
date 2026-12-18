# NovarioN 1.23 r12 worker A "srch" (r11: "Blinding Lights" original STILL absent).
# exec'd from patch137.py AFTER patch161_srch.py (globals: smali, rd, wr, LOG, os, re).
# Idempotent: already-rerouted file = logged no-op. Assert-checked anchor counts.
#
# Root cause (proven, NOTES-163-srch.md): "(Afro Soul)" bracket-stripping made the Ruve
# cover score exact and its own Top-result artist row made it a "known artist", so
# Nv160 needsFetch never fired; accept()/pickCandidate() would have preferred the cover
# (10850) over the Weeknd original (10150) anyway. Nv163Srch/Nv163SrchPure fix the
# scoring (decoration penalty, known-artist bonus only for clean titles, clean-exact
# gate, rank-aware accept) and keep fetch+merge, live-suggestion re-rank/prefetch and
# the r10 lyric-section gate. This patch only reroutes the four existing hook call
# sites to Nv163Srch with identical signatures/registers. No Compose emission anywhere
# (plain invoke-static reroutes in ViewModel code; qa162 pre-skip rule untouched),
# no new permissions, no manifest/TEXT_CLASSES changes.
#
# Coordinator: add 'patch163_srch.py' to patch137.py AFTER patch161_srch.py has run
# (e.g. a _f163 list after _f162), and compile java/com/novarion/app/nv/Nv163Srch.java
# + Nv163SrchPure.java in like the other nv classes. Do not remove 159/160/161: Nv163
# reuses Nv159SrchPure scoring, Nv160SrchPure.SONGS_FILTER/askedVariantExact and
# Nv161Srch.forceLyricQuery/Nv161SrchPure.shouldLyricSearch.

for _rel163, _old163, _new163, _n163 in [
        # All tab initial + summary-cache hit (patch160 hooks, rerouted by 161 to Nv161Srch)
        ('com/metrolist/music/viewmodels/OnlineSearchViewModel',
         'Lcom/novarion/app/nv/Nv161Srch;->onSummary(',
         'Lcom/novarion/app/nv/Nv163Srch;->onSummary(', 2),
        # All tab enriched (v8 stash from patch161 untouched; only the callee changes)
        ('com/metrolist/music/viewmodels/OnlineSearchViewModel$enrichSummary$2',
         'Lcom/novarion/app/nv/Nv161Srch;->onEnriched(',
         'Lcom/novarion/app/nv/Nv163Srch;->onEnriched(', 1),
        # Filtered tabs incl. Songs (patch160 hook, still Nv160Srch until now)
        ('com/metrolist/music/viewmodels/OnlineSearchViewModel$1$1',
         'Lcom/novarion/app/nv/Nv160Srch;->onFiltered(',
         'Lcom/novarion/app/nv/Nv163Srch;->onFiltered(', 1),
        # Live suggestions while typing (patch161 hook)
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
