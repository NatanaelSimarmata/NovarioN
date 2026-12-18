


_p168 = smali('com/metrolist/music/ui/component/BottomSheetKt')
_s168 = rd(_p168)
_i168 = _s168.index('.method public static final BottomSheet(')
_j168 = _s168.index('.end method', _i168)
_body168 = _s168[_i168:_j168]
assert _body168.count('PredictiveBackHandler') == 1, '168-back: predictive anchor count'
assert 'cond_167_off' in _body168, '168-back: patch167_back must run first'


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


_s168 = rd(_p168)
_i168 = _s168.index('.method public static final BottomSheet(')
_body168 = _s168[_i168:_s168.index('.end method', _i168)]
assert _body168.count(_pred_off168) == 1, '168-back: disabled predictive count != 1 after patch'
assert _body168.count(_touch168) == 1, '168-back: touch count != 1 after patch'
assert _body168.index('PredictiveBackHandler') < _body168.index(_touch168), \
    '168-back: touch not after predictive handler'
assert _body168.index('shouldExecute') < _body168.index(_touch168), \
    '168-back: touch before skip decision (qa162 pre-skip emit)'

assert _body168.count('0x16700001') == 1 and _body168.count('0x16700002') == 1
assert _body168.count('BackHandlerKt;->BackHandler') == 1, '168-back: sheet BackHandler count'
