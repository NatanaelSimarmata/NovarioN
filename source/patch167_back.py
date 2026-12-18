# NovarioN 1.23 r16 worker B: Back shrinks the full player to mini (Nova r15 verdict F,
# TECNO LI7 / Android 15, video tasks/r15test-sticky-back-vinyl.mp4). exec'd from
# patch137.py after patch166_back.py (globals: smali, rd, wr, LOG, B, os, re). Idempotent.
#
# Proven root cause (NOTES-167-back.md): registration order is not code order.
# NavigationEventDispatcher.addHandler$default does defaultHandlers.addFirst (LIFO), and a
# Compose BackHandler registers when its DisposableEffect first runs = when it ENTERS
# composition. patch166 inserted its handler unconditionally in BottomSheet(), so it
# registered once while the sheet was the mini player. BottomSheet's PredictiveBackHandler
# is conditional (!isCollapsed && !isDismissed): it enters on expand, registers AFTER the
# 166 handler, and always wins. The predictive coroutine is the sticky path (cancelled
# gesture or mid-gesture handler removal -> CancellationException -> expandSoft()).
#
# Fix: make the sheet handler conditional on the same gate, if (Nv166Back.armed(state)),
# still composed after the predictive block. It now enters composition on expand, after
# nav/screen/PlayerKt-plain/predictive handlers, so it registers last and wins a completed
# Back -> collapseSoft() (PlayerKt$$ExternalSyntheticLambda5 case 3). A cancelled predictive
# gesture resolves to this plain handler and does nothing (no expandSoft snap). Content
# handlers opened later (queue menu / lyrics selection) register after it and still win.
# At mini the handler is not composed: Back keeps its navigation meaning. In the adjusting
# window armed() is true from the raw value, so the handler is present there too.
#
# qa162 safety: mirrors the predictive if/else structure exactly — one startReplaceGroup
# per branch, BackHandler (restart group) only inside the armed branch, end(0) closing each
# branch, unconditional join after. Insert sits in BottomSheet's execute branch at :goto_28
# (past shouldExecute), emits nothing before any skipToGroupEnd. Registers v0=composer,
# v1=state (live, read-only); v2/v12/v13 dead at :goto_28 (same proof as patch166).
# Nv166Back.armed is PUBLIC (cross-package call from ui.component).
#
# Anchor in dec naming (com/metrolist/...); the coordinator rename maps it like patch166.

_p167 = smali('com/metrolist/music/ui/component/BottomSheetKt')
_s167 = rd(_p167)

_old167 = (
    '    # r15-166: authoritative Back -> collapseSoft (see patch166_back.py)\n'
    '    invoke-static {v1}, Lcom/novarion/app/nv/Nv166Back;->armed(Lcom/metrolist/music/ui/component/BottomSheetState;)Z\n'
    '\n'
    '    move-result v2\n'
    '\n'
    '    new-instance v13, Lcom/metrolist/music/ui/player/PlayerKt$$ExternalSyntheticLambda5;\n'
    '\n'
    '    const/4 v12, 0x3\n'
    '\n'
    '    invoke-direct {v13, v1, v12}, Lcom/metrolist/music/ui/player/PlayerKt$$ExternalSyntheticLambda5;-><init>(Lcom/metrolist/music/ui/component/BottomSheetState;B)V\n'
    '\n'
    '    const/4 v12, 0x0\n'
    '\n'
    '    invoke-static {v12, v12, v0, v13, v2}, Landroidx/activity/compose/BackHandlerKt;->BackHandler(IILandroidx/compose/runtime/Composer;Lkotlin/jvm/functions/Function0;Z)V\n'
    '\n'
)

_new167 = (
    '    # r16-167: conditional Back -> collapseSoft; enters on expand, registers last (patch167_back.py)\n'
    '    invoke-static {v1}, Lcom/novarion/app/nv/Nv166Back;->armed(Lcom/metrolist/music/ui/component/BottomSheetState;)Z\n'
    '\n'
    '    move-result v2\n'
    '\n'
    '    if-eqz v2, :cond_167_off\n'
    '\n'
    '    const v12, 0x16700001\n'
    '\n'
    '    invoke-virtual {v0, v12}, Landroidx/compose/runtime/GapComposer;->startReplaceGroup(I)V\n'
    '\n'
    '    new-instance v13, Lcom/metrolist/music/ui/player/PlayerKt$$ExternalSyntheticLambda5;\n'
    '\n'
    '    const/4 v12, 0x3\n'
    '\n'
    '    invoke-direct {v13, v1, v12}, Lcom/metrolist/music/ui/player/PlayerKt$$ExternalSyntheticLambda5;-><init>(Lcom/metrolist/music/ui/component/BottomSheetState;B)V\n'
    '\n'
    '    const/4 v12, 0x1\n'
    '\n'
    '    const/4 v2, 0x0\n'
    '\n'
    '    invoke-static {v2, v2, v0, v13, v12}, Landroidx/activity/compose/BackHandlerKt;->BackHandler(IILandroidx/compose/runtime/Composer;Lkotlin/jvm/functions/Function0;Z)V\n'
    '\n'
    '    const/4 v12, 0x0\n'
    '\n'
    '    invoke-virtual {v0, v12}, Landroidx/compose/runtime/GapComposer;->end(Z)V\n'
    '\n'
    '    goto :goto_167_done\n'
    '\n'
    '    :cond_167_off\n'
    '    const v12, 0x16700002\n'
    '\n'
    '    invoke-virtual {v0, v12}, Landroidx/compose/runtime/GapComposer;->startReplaceGroup(I)V\n'
    '\n'
    '    const/4 v12, 0x0\n'
    '\n'
    '    invoke-virtual {v0, v12}, Landroidx/compose/runtime/GapComposer;->end(Z)V\n'
    '\n'
    '    :goto_167_done\n'
)

_i167 = _s167.index('.method public static final BottomSheet(')
_j167 = _s167.index('.end method', _i167)
_body167 = _s167[_i167:_j167]
assert _body167.count('PredictiveBackHandler') == 1, '167-back: predictive anchor count'
assert _body167.count('Lcom/novarion/app/nv/Nv166Back;->armed(') == 1, \
    '167-back: patch166_back must run first (exactly one armed hook)'

if _new167 in _body167 or ('cond_167_off' in _body167 and 'Nv168Back;->touch(' in _body167):
    # r17: patch168_back.py inserts Nv168Back.touch after armed(); accept that form too
    LOG.append('OK 167-back already conditional (idempotent)')
else:
    assert _body167.count(_old167) == 1, '167-back: r15 unconditional insert not found verbatim'
    assert 'cond_167_off' not in _body167 and 'goto_167_done' not in _body167, \
        '167-back: label collision in BottomSheet'
    assert '0x16700001' not in _body167 and '0x16700002' not in _body167, \
        '167-back: group key collision in BottomSheet'
    _body167 = _body167.replace(_old167, _new167)
    _s167 = _s167[:_i167] + _body167 + _s167[_j167:]
    wr(_p167, _s167)
    LOG.append('OK 167-back sheet BackHandler conditional on armed (registers last on expand)')

# Structural proof on the result.
_s167 = rd(_p167)
_i167 = _s167.index('.method public static final BottomSheet(')
_body167 = _s167[_i167:_s167.index('.end method', _i167)]
assert _body167.count(_new167) == 1 or 'Nv168Back;->touch(' in _body167, \
    '167-back: conditional insert count != 1 after patch'
assert _body167.count('Lcom/novarion/app/nv/Nv166Back;->armed(') == 1, '167-back: armed hook count'
assert _body167.index('PredictiveBackHandler') < _body167.index('cond_167_off'), \
    '167-back: conditional handler not after predictive handler'
assert _body167.index('shouldExecute') < _body167.index('cond_167_off'), \
    '167-back: insert before skip decision (qa162 pre-skip emit)'
# group balance of the insert itself: 2 replace groups opened, 2 closed, 1 BackHandler inside
assert _new167.count('startReplaceGroup') == 2 and _new167.count('GapComposer;->end(Z)') == 2
assert _new167.count('BackHandlerKt;->BackHandler') == 1
