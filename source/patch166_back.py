


_p166 = smali('com/metrolist/music/ui/component/BottomSheetKt')
_s166 = rd(_p166)
_hook166 = 'Lcom/novarion/app/nv/Nv166Back;->armed('
_n166 = _s166.count(_hook166)
assert _n166 <= 1, f'166-back: Nv166Back.armed hooked {_n166}x in BottomSheetKt'

_i166 = _s166.index('.method public static final BottomSheet(')
_j166 = _s166.index('.end method', _i166)
_body166 = _s166[_i166:_j166]
assert _body166.count('PredictiveBackHandler') == 1, '166-back: predictive anchor count'

_insert166 = (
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

if _n166 == 1:

    assert _insert166 in _body166 or 'cond_167_off' in _body166, \
        '166-back: existing hook malformed/outside BottomSheet'
    LOG.append('OK 166-back already hooked (idempotent)')
else:
    _anchor166 = (
        '    :goto_28\n'
        '    invoke-virtual {v1}, Lcom/metrolist/music/ui/component/BottomSheetState;->isCollapsed()Z\n'
    )
    assert _body166.count(_anchor166) == 1, '166-back: :goto_28 anchor not unique in BottomSheet'

    assert _body166.index('PredictiveBackHandler') < _body166.index(_anchor166), \
        '166-back: anchor before PredictiveBackHandler'
    _body166 = _body166.replace(_anchor166,
                                '    :goto_28\n' + _insert166 +
                                '    invoke-virtual {v1}, Lcom/metrolist/music/ui/component/BottomSheetState;->isCollapsed()Z\n')
    _s166 = _s166[:_i166] + _body166 + _s166[_j166:]
    wr(_p166, _s166)
    LOG.append('OK 166-back plain BackHandler after PredictiveBackHandler in BottomSheet (collapseSoft)')


_s166 = rd(_p166)
_i166 = _s166.index('.method public static final BottomSheet(')
_body166 = _s166[_i166:_s166.index('.end method', _i166)]
assert _body166.count(_hook166) == 1, '166-back: hook count != 1 after patch'
assert _body166.index('PredictiveBackHandler') < _body166.index(_hook166), \
    '166-back: hook not after predictive handler'
assert _body166.index('shouldExecute') < _body166.index(_hook166), \
    '166-back: hook before skip decision (qa162 pre-skip emit)'
