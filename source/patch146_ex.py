


p = smali('com/novarion/app/nv/NvDiscoverView')
assert rd(p).count('.method fillMoods(Landroid/widget/LinearLayout;Lorg/json/JSONObject;)V\n') == 1, '146-ex fillMoods sig'
prepend(p, 'fillMoods(Landroid/widget/LinearLayout;Lorg/json/JSONObject;)V',
        '    invoke-static {p0, p1, p2}, Lcom/novarion/app/nv/Nv146Ex;->moods(Lcom/novarion/app/nv/NvDiscoverView;Landroid/widget/LinearLayout;Lorg/json/JSONObject;)Z\n\n'
        '    move-result v0\n\n'
        '    if-eqz v0, :nv146ex_moods\n\n'
        '    return-void\n\n'
        '    :nv146ex_moods\n', tag='146-ex fillMoods -> picture cards')
assert rd(p).count('.method static moodTitle(Lcom/novarion/app/nv/NvYtm$Item;)Ljava/lang/String;\n') == 1, '146-ex moodTitle sig'
prepend(p, 'static moodTitle(Lcom/novarion/app/nv/NvYtm$Item;)Ljava/lang/String;',
        '    invoke-static {p0}, Lcom/novarion/app/nv/Nv146Ex;->moodTitle(Lcom/novarion/app/nv/NvYtm$Item;)Ljava/lang/String;\n\n'
        '    move-result-object v0\n\n'
        '    if-eqz v0, :nv146ex_mt\n\n'
        '    return-object v0\n\n'
        '    :nv146ex_mt\n', tag='146-ex moodTitle -> Nova mood names')

p = smali('com/metrolist/music/ui/screens/search/SearchDiscoveryKt')
_s = rd(p)
_i, _j = method_span(_s, 'public static final SearchDiscoveryContent(')
_body = _s[_i:_j]
_sec = '    invoke-static {v9, v13, v10, v0, v11}, Lcom/metrolist/music/ui/screens/search/SearchDiscoveryKt;->Section(Ljava/lang/String;ILandroidx/compose/runtime/internal/ComposableLambdaImpl;Landroidx/compose/runtime/Composer;I)V\n'
assert _body.count(_sec) == 1, '146-ex genre Section anchor %d' % _body.count(_sec)
_k = _body.find(_sec)
_pre = _body[:_k]

assert _pre.rfind('Lcom/novarion/app/nv/NvDiscoverUi;->content(') > _pre.rfind('->Section('), '146-ex Section is not the one after NvDiscoverUi'
assert _pre.rfind('invoke-direct {v10, v15, v6}, Lcom/metrolist/music/ui/screens/search/SearchDiscoveryKt$$ExternalSyntheticLambda6;') > _pre.rfind('NvDiscoverUi;->content('), '146-ex lambda6 not between'
assert '    move-object/from16 v6, p5\n' in _body, '146-ex v6 = p5 (onSearch)'
_body = _body[:_k] + '    invoke-static {v6, v0}, Lcom/novarion/app/nv/Nv146Ex;->genres(Ljava/lang/Object;Landroidx/compose/runtime/Composer;)V\n' + _body[_k + len(_sec):]
wr(p, _s[:_i] + _body + _s[_j:])
LOG.append('OK 146-ex SearchDiscoveryContent genre chips Section -> Nv146Ex.genres (picture cards)')
LOG.append('OK 146-ex done')
