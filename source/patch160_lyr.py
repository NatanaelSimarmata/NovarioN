


_spin160 = '    invoke-static {%s}, Lcom/novarion/app/nv/Nv160Lyr;->spinner(Landroidx/compose/runtime/Composer;)V\n\n'


_p160a = smali('com/metrolist/music/ui/component/OriginalLyricsKt$$ExternalSyntheticLambda24')
if 'Nv160Lyr' in rd(_p160a):
    LOG.append('OK 160-lyr experimental header already patched (idempotent skip)')
else:
    _old160a = (
        '    instance-of v1, v0, Lcom/metrolist/music/lyrics/LyricsTranslationHelper$TranslationStatus$Translating;\n'
        '\n'
        '    .line 182\n'
        '    .line 183\n'
        '    if-eqz v1, :cond_4\n'
        '\n'
        '    .line 184\n'
        '    .line 185\n'
        '    const v0, -0x10373615\n'
        '\n'
        '    .line 186\n'
        '    .line 187\n'
        '    .line 188\n'
        '    invoke-virtual {v14, v0}, Landroidx/compose/runtime/GapComposer;->startReplaceGroup(I)V\n'
    )
    rep(_p160a, _old160a, _old160a + '\n    .line 188\n' + (_spin160 % 'v14'),
        tag='160-lyr experimental Translating branch -> Nv160Lyr.spinner dots row')


_p160b = smali('com/metrolist/music/ui/component/OriginalLyricsKt$$ExternalSyntheticLambda7')
if 'Nv160Lyr' in rd(_p160b):
    LOG.append('OK 160-lyr original lyrics already patched (idempotent skip)')
else:
    _old160b = (
        '    instance-of v10, v4, Lcom/metrolist/music/lyrics/LyricsTranslationHelper$TranslationStatus$Translating;\n'
        '\n'
        '    .line 166\n'
        '    .line 167\n'
        '    const/high16 v16, 0x40800000    # 4.0f\n'
        '\n'
        '    .line 168\n'
        '    .line 169\n'
        '    const/high16 v17, 0x41800000    # 16.0f\n'
        '\n'
        '    .line 170\n'
        '    .line 171\n'
        '    if-eqz v10, :cond_4\n'
        '\n'
        '    .line 172\n'
        '    .line 173\n'
        '    const v4, 0x9cd133a\n'
        '\n'
        '    .line 174\n'
        '    .line 175\n'
        '    .line 176\n'
        '    invoke-virtual {v12, v4}, Landroidx/compose/runtime/GapComposer;->startReplaceGroup(I)V\n'
    )
    rep(_p160b, _old160b, _old160b + '\n    .line 176\n' + (_spin160 % 'v12'),
        tag='160-lyr original Translating branch -> Nv160Lyr.spinner dots row')

LOG.append('OK 160-lyr done')
