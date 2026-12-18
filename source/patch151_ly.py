


_p151l = smali('com/metrolist/music/ui/player/PlayerKt')
_s151l = rd(_p151l)
_i151l, _j151l = method_span(_s151l, 'public static final BottomSheetPlayer(Lcom/metrolist/music/ui/component/BottomSheetState;Landroidx/navigation/NavHostController;Landroidx/compose/ui/Modifier;ZLandroidx/compose/runtime/Composer;I)V')
_b151l = _s151l[_i151l:_j151l]
for _old151l, _new151l in (
        ('    check-cast v36, Lcom/metrolist/music/ui/component/MenuState;\n',
         '    check-cast v36, Lcom/metrolist/music/ui/component/MenuState;\n\n'
         '    invoke-static/range {v36 .. v36}, Lcom/novarion/app/nv/Nv151Ly;->menuState(Ljava/lang/Object;)V  # 1.22 ly task 5\n'),
        ('    check-cast v39, Lcom/metrolist/music/ui/component/BottomSheetPageState;\n',
         '    check-cast v39, Lcom/metrolist/music/ui/component/BottomSheetPageState;\n\n'
         '    invoke-static/range {v39 .. v39}, Lcom/novarion/app/nv/Nv151Ly;->pageState(Ljava/lang/Object;)V  # 1.22 ly task 5\n')):
    assert _b151l.count(_old151l) == 1, '151-ly-1 anchor count %d: %s' % (_b151l.count(_old151l), _old151l.strip())
    _b151l = _b151l.replace(_old151l, _new151l)
_s151l = _s151l[:_i151l] + _b151l + _s151l[_j151l:]
wr(_p151l, _s151l)
LOG.append('OK 151-ly-1 BottomSheetPlayer MenuState + BottomSheetPageState capture')


rep(smali('com/metrolist/music/ui/menu/LyricsMenuKt$$ExternalSyntheticLambda25'),
    '    invoke-static {v0, v5, v2, v5, v4}, Lcom/metrolist/music/ui/component/MenuKt;->Material3MenuGroup(Ljava/util/List;ILandroidx/compose/runtime/Composer;II)V\n',
    '    invoke-static {v0, v5, v2, v5, v4}, Lcom/novarion/app/nv/Nv151Ly;->group(Ljava/util/List;ILandroidx/compose/runtime/Composer;II)V  # 1.22 ly task 6\n',
    tag='151-ly-2 lyrics sheet row Animasi lirik cepat')


prepend(smali('com/metrolist/music/ui/player/PlayerMiniLyricKt'),
        'public static final PlayerMiniLyric-FU0evQE(Lcom/metrolist/music/models/MediaMetadata;ZJLandroidx/compose/ui/Modifier;Lcom/metrolist/music/ui/component/LyricsPlayheadSource;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V',
        '    invoke-static/range {p2 .. p4}, Lcom/novarion/app/nv/Nv151LyMini;->mod(JLandroidx/compose/ui/Modifier;)Landroidx/compose/ui/Modifier;  # 1.22 ly task 7\n\n'
        '    move-result-object p4\n',
        tag='151-ly-3 PlayerMiniLyric quick animation')
LOG.append('OK 151-ly done')
