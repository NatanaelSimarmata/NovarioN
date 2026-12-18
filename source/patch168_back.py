# NovarioN 1.23 r17 worker A: Back shrinks the full player to mini (Nova r16 verdict F,
# TECNO LI7 / Android 15). exec'd from patch137.py after patch167_back.py
# (globals: smali, rd, wr, LOG, B, os, re). Idempotent. See NOTES-168-back.md.
#
# Proven: the BottomSheet PredictiveBackHandler coroutine is the only cancel->expandSoft
# path (collect -> collapseSoft, CancellationException -> expandSoft, stale-channel race
# in ComposePredictiveBackHandler.onBackCompleted). r14/r15/r16 each shuffled Compose
# handler order on an assumption about registration/effect-apply order; all F on device.
# r17 stops guessing: (1) disable the predictive handler outright (enabled=false), so a
# cancelled gesture does nothing and a completed Back can only collapse; (2) hook
# Nv168Back.touch(state, armed) right after armed() is computed in BottomSheet(), which
# maintains an activity-level OnBackPressedCallback re-registered on each expand rising
# edge (last-registered enabled handler wins, by construction, bypassing Compose order).
# The r16 conditional Compose handler and PlayerKt's plain handler stay as backup layers
# with the same collapseSoft action. Queue sheet: same BottomSheet(), its callback
# registers on queue expand and collapses the queue first. Dialogs/menu sheets/YouTube/
# editor are separate windows, untouched. Samsung Android 12: KEYCODE_BACK -> dispatcher
# completed, same callback path.
#
# qa162 safety: no group structure changes. Predictive call args only ($default bit0
# cleared; enabled arg v13 is already 0, so enabled=false explicitly). touch() is a plain
# invoke in the execute branch at :goto_28 (past shouldExecute), emits no compose node,
# registers v1=state/v2=armed are read-only here and v2 is overwritten on both following
# paths before any read (same proof as patch166/167). Nv168Back.touch is PUBLIC.
#
# Anchor in dec naming (com/metrolist/...); the coordinator rename maps it like patch166.

_p168 = smali('com/metrolist/music/ui/component/BottomSheetKt')
_s168 = rd(_p168)
_i168 = _s168.index('.method public static final BottomSheet(')
_j168 = _s168.index('.end method', _i168)
_body168 = _s168[_i168:_j168]
assert _body168.count('PredictiveBackHandler') == 1, '168-back: predictive anchor count'
assert 'cond_167_off' in _body168, '168-back: patch167_back must run first'

# --- 1. disable PredictiveBackHandler: $default bit0 (v2=1 -> 0), enabled arg already 0
_pred_on168 = (
    '    const/4 v2, 0x1\n'
    '\n'
    '    .line 875\n'
    '    const/4 v13, 0x0\n'
    '\n'
    '    .line 876\n'
    '    invoke-static {v13, v12, v0, v13, v2}, Lcoil3/network/ConnectivityCheckerKt;->PredictiveBackHandler(ZLkotlin/jvm/functions/Function2;Landroidx/compose/runtime/Composer;II)V\n'
)
_pred_off168 = (
    '    # r17-168: predictive handler DISABLED (cancel->expandSoft was the sticky path; patch168_back.py)\n'
    '    const/4 v2, 0x0\n'
    '\n'
    '    .line 875\n'
    '    const/4 v13, 0x0\n'
    '\n'
    '    .line 876\n'
    '    invoke-static {v13, v12, v0, v13, v2}, Lcoil3/network/ConnectivityCheckerKt;->PredictiveBackHandler(ZLkotlin/jvm/functions/Function2;Landroidx/compose/runtime/Composer;II)V\n'
)
if _pred_off168 in _body168:
    LOG.append('OK 168-back predictive already disabled (idempotent)')
else:
    assert _body168.count(_pred_on168) == 1, '168-back: predictive call anchor not unique verbatim'
    _body168 = _body168.replace(_pred_on168, _pred_off168)
    LOG.append('OK 168-back PredictiveBackHandler disabled in BottomSheet')

# --- 2. Nv168Back.touch(state, armed) right after armed() in the r16 conditional insert
_touch168 = 'Lcom/novarion/app/nv/Nv168Back;->touch('
_armed168 = (
    '    invoke-static {v1}, Lcom/novarion/app/nv/Nv166Back;->armed(Lcom/metrolist/music/ui/component/BottomSheetState;)Z\n'
    '\n'
    '    move-result v2\n'
    '\n'
    '    if-eqz v2, :cond_167_off\n'
)
_armed_touch168 = (
    '    invoke-static {v1}, Lcom/novarion/app/nv/Nv166Back;->armed(Lcom/metrolist/music/ui/component/BottomSheetState;)Z\n'
    '\n'
    '    move-result v2\n'
    '\n'
    '    # r17-168: activity Back callback sync (re-register on expand; patch168_back.py)\n'
    '    invoke-static {v1, v2}, Lcom/novarion/app/nv/Nv168Back;->touch(Lcom/metrolist/music/ui/component/BottomSheetState;Z)V\n'
    '\n'
    '    if-eqz v2, :cond_167_off\n'
)
if _touch168 in _body168:
    assert _body168.count(_touch168) == 1, '168-back: touch hooked more than once'
    LOG.append('OK 168-back touch already hooked (idempotent)')
else:
    assert _body168.count(_armed168) == 1, '168-back: armed/cond_167 anchor not unique verbatim'
    _body168 = _body168.replace(_armed168, _armed_touch168)
    LOG.append('OK 168-back Nv168Back.touch hooked after armed in BottomSheet')

_s168 = _s168[:_i168] + _body168 + _s168[_j168:]
wr(_p168, _s168)

# Structural proof on the result.
_s168 = rd(_p168)
_i168 = _s168.index('.method public static final BottomSheet(')
_body168 = _s168[_i168:_s168.index('.end method', _i168)]
assert _body168.count(_pred_off168) == 1, '168-back: disabled predictive count != 1 after patch'
assert _body168.count(_touch168) == 1, '168-back: touch count != 1 after patch'
assert _body168.index('PredictiveBackHandler') < _body168.index(_touch168), \
    '168-back: touch not after predictive handler'
assert _body168.index('shouldExecute') < _body168.index(_touch168), \
    '168-back: touch before skip decision (qa162 pre-skip emit)'
# group balance unchanged: patch167 insert still 2 replace groups / 1 BackHandler
assert _body168.count('0x16700001') == 1 and _body168.count('0x16700002') == 1
assert _body168.count('BackHandlerKt;->BackHandler') == 1, '168-back: sheet BackHandler count'
