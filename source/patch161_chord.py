


_p161c = smali('com/metrolist/music/ui/player/PlayerKt')
_s161c = rd(_p161c)
_n161c = _s161c.count('Lcom/novarion/app/nv/Nv160Chord;->button(')
assert _n161c <= 1, f'161-chord: Nv160Chord.button hooked {_n161c}x in PlayerKt (duplicate logo)'
if _n161c == 1:
    LOG.append('OK 161-chord PlayerKt hook present exactly once (patch160/162 placement)')
else:
    _old161c = (
        '    move-object v4, v1\n'
        '\n'
        '    .line 194\n'
        '    invoke-static/range {v4 .. v11}, Lcom/metrolist/music/ui/component/IosMotionKt;->IconButton(Lkotlin/jvm/functions/Function0;Landroidx/compose/ui/Modifier;ZLandroidx/compose/material3/IconButtonColors;Lkotlin/jvm/functions/Function2;Landroidx/compose/runtime/Composer;II)V\n'
    )
    rep(_p161c, _old161c,
        '    move-object v4, v1\n'
        '\n'
        '    .line 194\n'
        '    invoke-static {v9}, Lcom/novarion/app/nv/Nv160Chord;->button(Landroidx/compose/runtime/Composer;)V\n'
        '\n'
        '    .line 194\n'
        '    invoke-static/range {v4 .. v11}, Lcom/metrolist/music/ui/component/IosMotionKt;->IconButton(Lkotlin/jvm/functions/Function0;Landroidx/compose/ui/Modifier;ZLandroidx/compose/material3/IconButtonColors;Lkotlin/jvm/functions/Function2;Landroidx/compose/runtime/Composer;II)V\n',
        tag='161-chord PlayerMoreMenuButton execute-branch -> Nv160Chord.button logo before ⋮ (self-heal)')
    assert rd(_p161c).count('Lcom/novarion/app/nv/Nv160Chord;->button(') == 1
    LOG.append('OK 161-chord done (hook self-healed)')
