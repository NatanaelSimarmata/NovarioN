


_p191 = smali('com/metrolist/music/ui/screens/YouScreenKt')
_s191 = rd(_p191)
assert 'invoke-static {v1, v0, v2, p1, v3}, Lcom/metrolist/music/ui/screens/YouScreenKt;->YouLayout' in _s191, '191 original slot order'
assert 'invoke-static {v1, v2, v0, p1, v3}, Lcom/metrolist/music/ui/screens/YouScreenKt;->YouLayout' not in _s191, '191 no swapped slots'
_anchor191 = ('    const/4 v2, 0x0\n\n    .line 361\n    move-object v3, v10\n')
assert _s191.count(_anchor191) == 1, '191 anchor v10 group'
_insert191 = (
    '    const/16 v2, 0x30\n'
    '    invoke-static {v2}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;\n'
    '    move-result-object v2\n'
    '    move-object/from16 v14, p2\n'
    '    invoke-virtual {v14, v4, v5, v2}, Landroidx/compose/runtime/internal/ComposableLambdaImpl;->invoke(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;\n'
    '    move-object/from16 v14, p1\n'
    '    invoke-static {v12, v0}, Landroidx/compose/foundation/layout/SizeKt;->height-3ABfNKs(Landroidx/compose/ui/Modifier;F)Landroidx/compose/ui/Modifier;\n'
    '    move-result-object v2\n'
    '    invoke-static {v5, v2}, Landroidx/compose/foundation/layout/OffsetKt;->Spacer(Landroidx/compose/runtime/Composer;Landroidx/compose/ui/Modifier;)V\n\n'
)
_s191 = _s191.replace(_anchor191, _insert191 + _anchor191)
_old191 = '    invoke-virtual {v10, v4, v5, v2}, Landroidx/compose/runtime/internal/ComposableLambdaImpl;->invoke(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;\n'
assert _s191.count(_old191) == 1, '191 old p2 invoke'
_s191 = _s191.replace(_old191, '    # 191: Akun/Spotify moved above Dengar/Volume\n')
assert _s191.count('ComposableLambdaImpl;->invoke(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)') == 1, '191 p2 invoked once'
assert _s191.count('ComposableLambdaImpl;->invoke(Ljava/lang/Object;Ljava/lang/Object;)') == 1, '192 p1 2-arg invoke once'
assert 'move-object/from16 v14, p2\n    invoke-virtual {v14, v4, v5, v2}' in _s191, '192 p2 invoke'
assert 'move-object/from16 v14, p1\n    invoke-static {v12, v0}' in _s191, '192 v14 restored to p1 for restart capture'

assert _s191.rindex('move-object v3, v10') < _s191.rindex('move-object v2, v14'), '192 restart capture order'
wr(_p191, _s191)
LOG.append('OK 191+192 crash fix: YouLayout p2 Akun/Spotify above Dengar/Volume, no slot swap, v14=p1 restored for restart capture')
