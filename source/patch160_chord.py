


_p160c = smali('com/metrolist/music/ui/player/PlayerKt')
if 'Nv160Chord' in rd(_p160c):
    LOG.append('OK 160-chord PlayerKt already patched (idempotent skip)')
else:
    _old160c = (
        '    move-object v4, v1\n'
        '\n'
        '    .line 194\n'
        '    invoke-static/range {v4 .. v11}, Lcom/metrolist/music/ui/component/IosMotionKt;->IconButton(Lkotlin/jvm/functions/Function0;Landroidx/compose/ui/Modifier;ZLandroidx/compose/material3/IconButtonColors;Lkotlin/jvm/functions/Function2;Landroidx/compose/runtime/Composer;II)V\n'
    )
    rep(_p160c, _old160c,
        '    move-object v4, v1\n'
        '\n'
        '    .line 194\n'
        '    invoke-static {v9}, Lcom/novarion/app/nv/Nv160Chord;->button(Landroidx/compose/runtime/Composer;)V\n'
        '\n'
        '    .line 194\n'
        '    invoke-static/range {v4 .. v11}, Lcom/metrolist/music/ui/component/IosMotionKt;->IconButton(Lkotlin/jvm/functions/Function0;Landroidx/compose/ui/Modifier;ZLandroidx/compose/material3/IconButtonColors;Lkotlin/jvm/functions/Function2;Landroidx/compose/runtime/Composer;II)V\n',
        tag='160-chord PlayerMoreMenuButton execute-branch -> Nv160Chord.button logo before ⋮')
    LOG.append('OK 160-chord done')
