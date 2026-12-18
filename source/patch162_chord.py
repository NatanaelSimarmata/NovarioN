


_p162c = smali('com/metrolist/music/ui/player/PlayerKt')
_s162c = rd(_p162c)
_btn162c = '    invoke-static {v9}, Lcom/novarion/app/nv/Nv160Chord;->button(Landroidx/compose/runtime/Composer;)V\n'
_n162c = _s162c.count('Lcom/novarion/app/nv/Nv160Chord;->button(')
assert _n162c <= 1, f'162-chord: Nv160Chord.button hooked {_n162c}x in PlayerKt (duplicate logo)'


_old162c = (
    '    invoke-virtual {v9, v0}, Landroidx/compose/runtime/GapComposer;->startRestartGroup(I)Landroidx/compose/runtime/Composer;\n'
    '\n'
    '    .line 10\n'
    + _btn162c
)

_anchor162c = (
    '    move-object v4, v1\n'
    '\n'
    '    .line 194\n'
    '    invoke-static/range {v4 .. v11}, Lcom/metrolist/music/ui/component/IosMotionKt;->IconButton(Lkotlin/jvm/functions/Function0;Landroidx/compose/ui/Modifier;ZLandroidx/compose/material3/IconButtonColors;Lkotlin/jvm/functions/Function2;Landroidx/compose/runtime/Composer;II)V\n'
)
_new162c = (
    '    move-object v4, v1\n'
    '\n'
    '    .line 194\n'
    + _btn162c +
    '\n'
    '    .line 194\n'
    '    invoke-static/range {v4 .. v11}, Lcom/metrolist/music/ui/component/IosMotionKt;->IconButton(Lkotlin/jvm/functions/Function0;Landroidx/compose/ui/Modifier;ZLandroidx/compose/material3/IconButtonColors;Lkotlin/jvm/functions/Function2;Landroidx/compose/runtime/Composer;II)V\n'
)

if _new162c in _s162c:
    assert _n162c == 1 and _old162c not in _s162c
    LOG.append('OK 162-chord hook already inside execute branch before IconButton (idempotent skip)')
else:
    if _old162c in _s162c:

        rep(_p162c, _old162c,
            '    invoke-virtual {v9, v0}, Landroidx/compose/runtime/GapComposer;->startRestartGroup(I)Landroidx/compose/runtime/Composer;\n',
            tag='162-chord remove legacy button() before shouldExecute (r10 crash)')
    else:
        assert _n162c == 0, '162-chord: button() hooked at unknown location, refusing to guess'
    rep(_p162c, _anchor162c, _new162c,
        tag='162-chord PlayerMoreMenuButton execute-branch -> Nv160Chord.button logo before ⋮')
    _s162c = rd(_p162c)
    assert _s162c.count('Lcom/novarion/app/nv/Nv160Chord;->button(') == 1

    assert _s162c.index('shouldExecute') < _s162c.index('Nv160Chord;->button(') < _s162c.index('IosMotionKt;->IconButton')
    LOG.append('OK 162-chord done (hook inside execute branch, skip path emits nothing)')
