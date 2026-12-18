


_nv269 = 'java/com/novarion/app/nv/'
def _r269(name):
    return open(os.path.join(B, _nv269 + name), encoding='utf-8').read()


_t269 = _r269('Nv105T.java')
assert '269: override parsial' in _t269 and 'static String at(' in _t269, '269 Nv105T merge hilang'
_g269 = _r269('Nv269Glass.java')
for _n in ['public static long veil(', 'public static Modifier capsule(', 'Nv157Mode.efisien()']:
    assert _n in _g269, '269 Nv269Glass missing ' + _n
_s269 = _r269('Nv112.java')
for _n in ['static boolean streakInf()', 'static String streakText(', 'static boolean streakInfProfile(']:
    assert _n in _s269, '269 streak helper missing ' + _n
assert 'off(ctx, m, "slimNavBar")' in _r269('Nv134.java'), '269 slimNavBar harus OFF (label tampil)'


_p = smali('com/metrolist/music/ui/component/AppNavigationKt$$ExternalSyntheticLambda33')
rep(_p,
    '    const-wide/16 v11, 0x0\n\n    .line 118\n    .line 119\n    const/4 v13, 0x0\n\n    .line 120\n    const/4 v14, 0x0\n',
    '    const/16 v11, 0xa\n\n    invoke-static/range {v11 .. v11}, Landroidx/sqlite/SQLite;->getSp(I)J\n\n'
    '    move-result-wide v11\n\n    .line 118\n    .line 119\n    const/4 v13, 0x0\n\n    .line 120\n'
    '    sget-object v14, Landroidx/compose/ui/text/font/FontWeight;->SemiBold:Landroidx/compose/ui/text/font/FontWeight;    # 269 label tab 10sp SemiBold, tidak terpotong\n',
    tag='269 label tab 10sp SemiBold')


_p = smali('com/metrolist/music/ui/component/AppNavigationKt$$ExternalSyntheticLambda23')
rep(_p, '    const v21, 0x3f1eb852    # 0.62f\n',
    '    const v21, 0x3f4ccccd    # 0.8f 269 ikon+label tab lebih jelas\n',
    tag='269 tab nonaktif alpha 0.8')


_p = smali('com/metrolist/music/ui/component/AppNavigationKt')
_s = rd(_p)
_i, _j = method_span(_s, 'public static final LiquidNavBar(')
_body = _s[_i:_j]
_old = '    const/high16 v2, 0x41b00000    # 22.0f\n'
assert _body.count(_old) == 1, '269 anchor padding LiquidNavBar'
_body = _body.replace(_old, '    const/high16 v2, 0x41400000    # 12.0f 269 kapsul nav lebar, label muat\n', 1)

_old = ('    move-wide/from16 v7, v25\n\n    .line 832\n    .line 833\n    const/4 v13, 0x1\n')
assert _body.count(_old) == 1, '269 anchor veil LiquidNavBar'
_body = _body.replace(_old,
    '    move-wide/from16 v7, v25\n\n'
    '    invoke-static {v7, v8}, Lcom/novarion/app/nv/Nv269Glass;->veil(J)J\n\n'
    '    move-result-wide v7\n\n    .line 832\n    .line 833\n    const/4 v13, 0x1\n', 1)
wr(_p, _s[:_i] + _body + _s[_j:])
LOG.append('OK 269 LiquidNavBar padding 12dp + veil kaca gelembung')


_p = smali('com/metrolist/music/ui/component/backdrop/catalog/components/LiquidBottomTabsKt$$ExternalSyntheticLambda0')
rep(_p,
    '    iget-object v4, v5, Lcom/metrolist/music/ui/component/backdrop/catalog/utils/InteractiveHighlight;->modifier:Landroidx/compose/ui/Modifier;\n\n'
    '    .line 639\n    .line 640\n    invoke-interface {v1, v4}, Landroidx/compose/ui/Modifier;->then(Landroidx/compose/ui/Modifier;)Landroidx/compose/ui/Modifier;\n\n'
    '    .line 641\n    .line 642\n    .line 643\n    move-result-object v1\n\n'
    '    .line 644\n    iget v4, v0, Lcom/metrolist/music/ui/component/backdrop/catalog/components/LiquidBottomTabsKt$$ExternalSyntheticLambda0;->f$7:F\n',
    '    iget-object v4, v5, Lcom/metrolist/music/ui/component/backdrop/catalog/utils/InteractiveHighlight;->modifier:Landroidx/compose/ui/Modifier;\n\n'
    '    .line 639\n    invoke-interface {v1, v4}, Landroidx/compose/ui/Modifier;->then(Landroidx/compose/ui/Modifier;)Landroidx/compose/ui/Modifier;\n\n'
    '    .line 640\n    .line 641\n    move-result-object v1\n\n'
    '    sget-object v4, Lcom/metrolist/music/ui/component/backdrop/catalog/components/LiquidBottomTabsKt;->CapsuleShape:Landroidx/compose/foundation/shape/RoundedCornerShape;\n\n'
    '    invoke-static {v1, v4}, Lcom/novarion/app/nv/Nv269Glass;->capsule(Landroidx/compose/ui/Modifier;Landroidx/compose/ui/graphics/Shape;)Landroidx/compose/ui/Modifier;\n\n'
    '    move-result-object v1\n\n'
    '    .line 644\n    iget v4, v0, Lcom/metrolist/music/ui/component/backdrop/catalog/components/LiquidBottomTabsKt$$ExternalSyntheticLambda0;->f$7:F\n',
    tag='269 kapsul nav highlight+rim')


_p = smali('com/metrolist/music/ui/component/GlassComponentsKt')
_s = rd(_p)
_i, _j = method_span(_s, 'public static final glassBlur-TN_CM5M(')
_body = _s[_i:_j]
_old = ('    invoke-static {v10, v11, v0}, Lcom/metrolist/music/ui/component/GlassLensKt;->thinned-DxMtmZc(JF)J\n\n'
        '    .line 325\n    .line 326\n    .line 327\n    move-result-wide v8\n')
assert _body.count(_old) == 1, '269 anchor veil glassBlur'
_body = _body.replace(_old, _old +
    '\n    invoke-static {v8, v9}, Lcom/novarion/app/nv/Nv269Glass;->veil(J)J\n\n'
    '    move-result-wide v8\n', 1)
wr(_p, _s[:_i] + _body + _s[_j:])
LOG.append('OK 269 glassBlur veil kaca gelembung (mini player)')


_p = smali('com/metrolist/music/ui/player/MiniPlayerKt')
_s = rd(_p)
_i, _j = method_span(_s, 'public static final NewMiniPlayer(')
_body = _s[_i:_j]
assert not re.search(r'\bv59\b', _body), '269 v59 NewMiniPlayer sudah dipakai, pilih register aman lain'
for _a269, _b269 in re.findall(r'\{v(\d+) \.\. v(\d+)\}', _body):
    assert not (int(_a269) <= 59 <= int(_b269)), '269 v59 tercakup invoke-range NewMiniPlayer'
_old = ('    invoke-virtual/range {v49 .. v49}, Ljava/lang/Enum;->ordinal()I\n')
assert _body.count(_old) == 1, '269 anchor salin shape mini player'
_body = _body.replace(_old,
    '    move-object/from16 v59, v7\n\n'
    + _old, 1)
_old = ('    :goto_23\n    invoke-virtual {v11, v3}, Landroidx/compose/runtime/GapComposer;->end(Z)V\n')
assert _body.count(_old) == 1, '269 anchor kapsul mini player'
_body = _body.replace(_old,
    '    :goto_23\n'
    '    move-object/from16 v7, v59\n\n'
    '    invoke-static {v1, v7}, Lcom/novarion/app/nv/Nv269Glass;->capsule(Landroidx/compose/ui/Modifier;Landroidx/compose/ui/graphics/Shape;)Landroidx/compose/ui/Modifier;\n\n'
    '    move-result-object v1\n\n'
    '    invoke-virtual {v11, v3}, Landroidx/compose/runtime/GapComposer;->end(Z)V\n', 1)
wr(_p, _s[:_i] + _body + _s[_j:])
LOG.append('OK 269 kapsul mini player highlight+rim (shape via v59)')


_res269 = os.path.join(W, 'res/values-in/strings.xml')
_s = rd(_res269)
_old = '<string name="nav_explore">Jelajahi</string>'
assert _s.count(_old) == 1, '269 anchor nav_explore id'
wr(_res269, _s.replace(_old, '<string name="nav_explore">Jelajah</string>', 1))
LOG.append('OK 269 label tab id Jelajah')
