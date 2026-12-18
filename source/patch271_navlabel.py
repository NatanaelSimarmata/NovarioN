


_nv271 = 'java/com/novarion/app/nv/'
_h271 = open(os.path.join(B, _nv271 + 'Nv271NavLabel.java'), encoding='utf-8').read()
assert 'public static float sp(String text)' in _h271, '271 helper sp harus public (dipanggil smali)'
assert 'static float fit(' in _h271 and 'static float slotDp(' in _h271, '271 helper fit/slot hilang'

_p = smali('com/metrolist/music/ui/component/AppNavigationKt$$ExternalSyntheticLambda33')


rep(_p,
    '    const v30, 0x1affa\n',
    '    const v30, 0x18aaa\n',
    tag='271 mask label tab')


rep(_p,
    '    const/16 v11, 0xa\n\n'
    '    invoke-static/range {v11 .. v11}, Landroidx/sqlite/SQLite;->getSp(I)J\n\n'
    '    move-result-wide v11\n',
    '    invoke-static {v7}, Lcom/novarion/app/nv/Nv271NavLabel;->sp(Ljava/lang/String;)F\n\n'
    '    move-result v11\n\n'
    '    invoke-static/range {v11 .. v11}, Landroidx/sqlite/SQLite;->getSp(F)J\n\n'
    '    move-result-wide v11\n',
    tag='271 fontSize auto-shrink label tab')


rep(_p,
    '    const-wide/16 v16, 0x0\n',
    '    const/16 v16, 0x0\n\n'
    '    invoke-static/range {v16 .. v16}, Landroidx/sqlite/SQLite;->getSp(I)J\n\n'
    '    move-result-wide v16\n',
    tag='271 letterSpacing 0 label tab')


rep(_p,
    '    const/16 v18, 0x0\n',
    '    const/16 v18, 0x5\n\n'
    '    invoke-static/range {v18 .. v18}, Landroidx/compose/ui/text/style/TextAlign;->box-impl(I)Landroidx/compose/ui/text/style/TextAlign;\n\n'
    '    move-result-object v18\n',
    tag='271 textAlign Start label tab')


rep(_p,
    '    const/16 v21, 0x2\n\n    .line 129\n    .line 130\n    const/16 v22, 0x0\n',
    '    const/16 v21, 0x2\n\n    .line 129\n    .line 130\n    const/16 v22, 0x1\n',
    tag='271 softWrap label tab')
