


_G = 'Lcom/novarion/app/nv/Nv139Guest;'


_p = smali('com/metrolist/music/utils/ListeningStreakManager$start$1$2$2')
s = rd(_p)
_a = '    invoke-static/range {p1 .. p1}, Lkotlin/ResultKt;->throwOnFailure(Ljava/lang/Object;)V\n'
assert s.count(_a) == 1, '139 guest: throwOnFailure anchor'
assert '    iget-object v1, v0, Lcom/metrolist/music/utils/ListeningStreakManager$start$1$2$2;->L$0:Ljava/util/List;\n' in s, '139 guest: days list in v1'
s = s.replace(_a, _a + '\n    invoke-static {v1}, ' + _G + '->days(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object v1\n')
_m = re.search(r'    invoke-static \{v4\}, Lcom/metrolist/music/utils/StreakRecoveries;->parse\(Ljava/lang/String;\)Ljava/util/ArrayList;\n(?:\s*\.line \d+\n|\s*\n)*\s*move-result-object v4\n', s)
assert _m and s.count('StreakRecoveries;->parse(') == 1, '139 guest: recoveries parse anchor'
s = s[:_m.end()] + '\n    invoke-static {v4}, ' + _G + '->rec(Ljava/util/ArrayList;)Ljava/util/ArrayList;\n\n    move-result-object v4\n' + s[_m.end():]
assert s.index(_G + '->days') < s.index('Lcom/novarion/app/nv/Nv134;->days('), '139 guest: filter before Nv134.days'
wr(_p, s); LOG.append('OK 139-guest streak: days + recoveries -> Nv139Guest (guest = 0, ex-guest from link day)')


_p = smali('com/metrolist/music/ui/screens/ListeningStreakCardKt')
s = rd(_p)
_L = r'(?:\s*\.line \d+\n|\s*\n)*'
_old = (re.escape('    new-instance v8, Lcom/metrolist/music/ui/screens/RecapStoryKt$$ExternalSyntheticLambda6;\n') + _L +
        re.escape('    const/4 v9, 0x3\n') + _L + re.escape('    move-object/from16 v10, v38\n') + _L +
        re.escape('    invoke-direct {v8, v10, v9}, Lcom/metrolist/music/ui/screens/RecapStoryKt$$ExternalSyntheticLambda6;-><init>(Landroidx/compose/runtime/MutableState;B)V\n'))
_ms = list(re.finditer(_old, s))
assert len(_ms) == 1, ('139 guest: gallery onClick anchor', len(_ms))

_k = s.index('    move-object/from16 p2, v38\n', _ms[0].end())
_f = s.index('ListeningStreakCardKt;->FlameGallerySheet(', _k)
assert '    invoke-interface/range {p2 .. p2}, Landroidx/compose/runtime/State;->getValue()Ljava/lang/Object;\n' in s[_k:_f], '139 guest: gallery state = p2'
_new = ('    move-object/from16 v10, v38\n\n'
        '    invoke-static {v10}, ' + _G + '->galleryOpen(Ljava/lang/Object;)Lkotlin/jvm/functions/Function0;\n\n'
        '    move-result-object v8\n\n'
        '    const/4 v9, 0x3\n')
s = s[:_ms[0].start()] + _new + s[_ms[0].end():]
wr(_p, s); LOG.append('OK 139-guest Runtutan & Pencapaian gallery button -> Nv139Guest.galleryOpen')
