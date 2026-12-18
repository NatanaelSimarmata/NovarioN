# NovarioN 1.23 r12 worker B: BitChord search shell (Jelajahi without search,
# separate black Search menu, floating search button, Hasil teratas big card).
# exec'd from patch137.py LAST, after patch162_chord.py (globals: smali, rd, wr,
# rep, prepend, LOG, W, B, os, re). Coordinator: add 'patch163_searchui.py' at
# the END of the worker list in patch137.py (after patch163_srch.py is fine;
# the two touch disjoint files). Compile java/.../Nv163Search.java +
# Nv163SearchPure.java like other nv classes. No new permissions, no manifest
# change. Idempotent: every hook is a logged no-op on a second run.
#
# Compose safety (qa162 rule): hooks substitute a lambda/invoke target or emit
# only inside the execute branch of the original restartable function/lambda
# (destination lambda, top-bar title lambda, content-column lambda). Nothing
# is emitted before a skip decision, so skipToGroupEnd stays legal.

_N163 = 'Lcom/novarion/app/nv/Nv163Search;'

def _swap163(path, old, new, count, tag):
    s = rd(path)
    if s.count(new) == count:
        # already applied (for insertion hooks `new` contains `old` verbatim)
        LOG.append('OK 163-searchui %s (idempotent skip)' % tag)
        return
    assert s.count(old) == count, '163-searchui %s: anchor %d != %d in %s' % (tag, s.count(old), count, path)
    wr(path, s.replace(old, new))
    LOG.append('OK 163-searchui %s' % tag)

# 1) floating search button install (MainActivity.onCreate)
_p = smali('com/metrolist/music/MainActivity')
if 'Nv163Search;->install(' in rd(_p):
    LOG.append('OK 163-searchui FAB install (idempotent skip)')
else:
    prepend(_p, 'public final onCreate(Landroid/os/Bundle;)V',
            '    invoke-static {p0}, ' + _N163 + '->install(Landroid/app/Activity;)V\n',
            tag='163-searchui FAB install')

# 2) nav destinations: SearchScreen (Jelajahi vs black Search menu) + result (always black)
_p = smali('com/metrolist/music/ui/screens/ComposableSingletons$HomeScreenKt$$ExternalSyntheticLambda1')
_swap163(_p,
    'Lcom/metrolist/music/ui/screens/search/SearchScreenKt;->SearchScreen(ZLandroidx/lifecycle/SavedStateHandle;Landroidx/compose/runtime/Composer;I)V',
    _N163 + '->screen(ZLandroidx/lifecycle/SavedStateHandle;Landroidx/compose/runtime/Composer;I)V',
    1, 'SearchScreen destination -> Nv163Search.screen')
_swap163(_p,
    'Lcom/metrolist/music/ui/screens/search/OnlineSearchResultKt;->OnlineSearchResult(Lcom/metrolist/music/viewmodels/OnlineSearchViewModel;Landroidx/lifecycle/SavedStateHandle;Landroidx/compose/runtime/Composer;I)V',
    _N163 + '->result(Lcom/metrolist/music/viewmodels/OnlineSearchViewModel;Landroidx/lifecycle/SavedStateHandle;Landroidx/compose/runtime/Composer;I)V',
    1, 'OnlineSearchResult destination -> Nv163Search.result')
# r14 CRASH FIX (r13: ComposeRuntimeError "Missed recording an endGroup" in
# GapComposer.end/endRoot on recompose right after submitting a search):
# SearchDiscoveryKt$$ExternalSyntheticLambda5's two OnlineSearchResult invokes
# are NOT nav destinations -- they are OnlineSearchResult's own
# RecomposeScopeImpl.block lambdas (assigned at OnlineSearchResultKt early
# return + end of function; classId 1 = pswitch_0, classId 2 = default).
# r12/r13 swapped them to Nv163Search.result, so every scope recompose
# (skeleton -> results) re-entered the recorded restart-group slot and
# emitted a NEW CompositionLocalProvider group + a nested OnlineSearchResult
# restart group where the slot table held just the restart group: group
# structure at that position changed under the reader, endRoot found a
# started group with no recorded endGroup, and the app crashed. The Search
# menu never crashed because SearchScreen's scope block was not swapped.
# Fix: never swap scope-block invokes; only the destination above is wrapped.
# The provider group recorded at initial composition stays the ancestor, so
# results stay black on recompose. Repair an r12/r13-patched tree in place.
_p = smali('com/metrolist/music/ui/screens/search/SearchDiscoveryKt$$ExternalSyntheticLambda5')
_orig163 = 'Lcom/metrolist/music/ui/screens/search/OnlineSearchResultKt;->OnlineSearchResult(Lcom/metrolist/music/viewmodels/OnlineSearchViewModel;Landroidx/lifecycle/SavedStateHandle;Landroidx/compose/runtime/Composer;I)V'
_wrap163 = _N163 + '->result(Lcom/metrolist/music/viewmodels/OnlineSearchViewModel;Landroidx/lifecycle/SavedStateHandle;Landroidx/compose/runtime/Composer;I)V'
_s = rd(_p)
if _wrap163 in _s:  # r12/r13-patched tree: restore scope blocks to original
    assert _s.count(_wrap163) == 2, '163-searchui scope-block wrap count %d' % _s.count(_wrap163)
    wr(_p, _s.replace(_wrap163, _orig163))
    LOG.append('OK 163-searchui OnlineSearchResult scope blocks restored (r13 crash fix)')
else:
    assert _s.count(_orig163) == 2, '163-searchui scope-block orig count %d' % _s.count(_orig163)
    LOG.append('OK 163-searchui OnlineSearchResult scope blocks untouched (idempotent skip)')

# 3) SearchScreen scaffold container colour -> black in the Search menu
#    (execute branch, after shouldExecute; v10 = composer, v18 = colour)
#    r13 fix (r12 VerifyError on Nova's TECNO): a wide (J) argument in a
#    non-range invoke must list BOTH halves of the register pair, i.e.
#    {v4, v5, v10}; {v4, v10} assembles but ART rejects it ("long or double
#    parameter at index 0 is not a pair: 4 + 10"). v4/v5 are genuinely dead
#    here: v4's last read is the rememberComposableLambda invoke above and
#    v5's is the pageBackgroundColor invoke; both are rewritten (move-object
#    v4, v3 / v5, v11) before their next read in the lambda46 constructor.
_p = smali('com/metrolist/music/ui/screens/search/SearchScreenKt')
_buggy163 = '    invoke-static {v4, v10}, ' + _N163 + '->bg(JLandroidx/compose/runtime/Composer;)J\n'
_fixed163 = '    invoke-static {v4, v5, v10}, ' + _N163 + '->bg(JLandroidx/compose/runtime/Composer;)J\n'
_s = rd(_p)
if _buggy163 in _s:  # r12-patched tree: repair in place, never insert a 2nd hook
    assert _s.count(_buggy163) == 1, '163-searchui bg buggy invoke count %d' % _s.count(_buggy163)
    wr(_p, _s.replace(_buggy163, _fixed163))
    LOG.append('OK 163-searchui SearchScreen scaffold bg wide-pair repaired (r12 -> r13)')
_old = ('    invoke-static {v1, v10, v5}, Lcom/metrolist/music/ui/theme/CoverShadeKt;->pageBackgroundColor(ZLandroidx/compose/runtime/Composer;I)J\n'
        '\n    .line 595\n    .line 596\n    .line 597\n    move-result-wide v18\n')
_new = (_old +
        '\n    move-wide/from16 v4, v18\n'
        '\n' + _fixed163 +
        '\n    move-result-wide v18\n')
_swap163(_p, _old, _new, 1, 'SearchScreen scaffold bg -> Nv163Search.bg')

# 4) top-bar search field -> Jelajahi title / BitChord placeholder field
_p = smali('androidx/compose/material3/ButtonKt$$ExternalSyntheticLambda5')
_swap163(_p,
    'Lcom/metrolist/music/ui/screens/search/SearchScreenKt;->SearchField(Landroidx/compose/ui/text/input/TextFieldValue;Lkotlin/jvm/functions/Function1;Ljava/lang/String;Lkotlin/jvm/functions/Function0;Landroidx/compose/ui/Modifier;Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V',
    _N163 + '->field(Landroidx/compose/ui/text/input/TextFieldValue;Lkotlin/jvm/functions/Function1;Ljava/lang/String;Lkotlin/jvm/functions/Function0;Landroidx/compose/ui/Modifier;Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V',
    1, 'SearchField -> Nv163Search.field')

# 5) content column: source tabs (YouTube/Perpustakaan/Spotify), explore
#    discovery forcing, Spotify/local content delegate
_p = smali('com/metrolist/music/ui/menu/PlayerMenuKt$$ExternalSyntheticLambda46')
_swap163(_p, 'Lcom/novarion/app/nv/Nv106Sp;->sourceSwitch(', _N163 + '->sourceSwitch(',
         1, 'sourceSwitch -> Nv163Search.sourceSwitch')
_swap163(_p, 'Lcom/novarion/app/nv/Nv106Sp;->mode(', _N163 + '->mode(',
         1, 'mode -> Nv163Search.mode')
_swap163(_p, 'Lcom/novarion/app/nv/Nv106Sp;->content(', _N163 + '->content(',
         1, 'content -> Nv163Search.content')

# 6) result root background -> pure black
_p = smali('com/metrolist/music/ui/screens/search/OnlineSearchResultKt')
_swap163(_p,
    'Lcom/metrolist/music/ui/theme/CoverShadeKt;->occludingPageBackground(Landroidx/compose/ui/Modifier;ZLandroidx/compose/runtime/Composer;)Landroidx/compose/ui/Modifier;',
    _N163 + '->resultBg(Landroidx/compose/ui/Modifier;ZLandroidx/compose/runtime/Composer;)Landroidx/compose/ui/Modifier;',
    1, 'result bg -> Nv163Search.resultBg')

# 7) Hasil teratas big card item (before the lyric section item, after the
#    recognition chips item; v0 = SearchSummaryPage, v1 = LazyListIntervalContent)
_p = smali('com/metrolist/music/ui/screens/search/OnlineSearchResultKt$$ExternalSyntheticLambda3')
_old = '    const-string v9, "nv_lyrics"\n'
_new = ('    invoke-static {v0, v1}, ' + _N163 + '->topPage(Lcom/metrolist/innertube/pages/SearchSummaryPage;Landroidx/compose/foundation/lazy/LazyListIntervalContent;)Lcom/metrolist/innertube/pages/SearchSummaryPage;\n'
        '\n    move-result-object v0\n'
        '\n' + _old)
_swap163(_p, _old, _new, 1, 'top result card -> Nv163Search.topPage')

# 8) Library "Cari di pustakamu" row removed: Perpustakaan now lives in the
#    Search menu source tabs (no duplicate search entry on the Library screen).
_p = smali('com/metrolist/music/ui/screens/library/LibraryMixScreenKt$$ExternalSyntheticLambda6')
_s = rd(_p)
if 'nv_lib_search' not in _s:
    LOG.append('OK 163-searchui library search row already removed (idempotent skip)')
else:
    for _blk in [
        ('\n    const-string v5, "nv_lib_search"\n'
         '    sget-object v3, Lcom/novarion/app/nv/Nv106Sp;->LIB:Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n'
         '    invoke-virtual {v6, v5, v7, v13, v3}, Landroidx/compose/foundation/lazy/grid/LazyGridIntervalContent;->item(Ljava/lang/Object;Lkotlin/jvm/functions/Function1;Ljava/lang/Integer;Landroidx/compose/runtime/internal/ComposableLambdaImpl;)V\n'),
        ('\n    const-string v5, "nv_lib_search"\n'
         '    sget-object v3, Lcom/novarion/app/nv/Nv106Sp;->LIB:Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n'
         '    invoke-virtual {v6, v5, v8, v3}, Landroidx/compose/foundation/lazy/LazyListIntervalContent;->item(Ljava/lang/Object;Ljava/lang/Object;Lkotlin/jvm/functions/Function3;)V\n'),
    ]:
        assert _s.count(_blk) == 1, '163-searchui library row block anchor %d' % _s.count(_blk)
        _s = _s.replace(_blk, '\n')
    assert 'nv_lib_search' not in _s and 'nv_smart_dl' in _s
    wr(_p, _s)
    LOG.append('OK 163-searchui library search row removed (grid + list)')

LOG.append('OK 163-searchui done')
