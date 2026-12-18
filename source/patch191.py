# NovarioN 1.20 crash fix: patch190 swapped YouLayout slots, but slot p1 is a
# Function2 lambda (streak banner) and slot p2 is Function3 (Akun/Spotify
# YtmAccountSection) -> ClassCastException Lambda2 cannot cast to Function2.
# Fix at source: keep original argument order; move the p2 invoke inside
# YouLayout to BEFORE the Dengar/Volume group (v10 list), remove the later
# invoke. Order: Akun, Spotify, Dengar/Volume, Ubah/Tentang.
# 192 (crash 2026-12-15 10:04, same ClassCast at YouLayout:329 recompose):
# v14 is NOT free here — it holds p1 for the restart-lambda capture at the
# end of YouLayout (move-object v2, v14 -> Lambda5 f$1 = slot p1; v10 -> f$2
# = slot p2). The first 191 insert clobbered v14 with p2, so on recompose
# YouLayout(p0, p2, p2) ran and the 2-arg p1 invoke cast Lambda2
# (Function3) to Function2. Fix: restore v14 = p1 right after the p2 invoke
# so the restart capture keeps the original slots. Audit 189a-e/190/191:
# no other slot swap / ComposableLambdaImpl invoke / move-object insert.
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
# restart capture must still read v14 (p1) and v10 (p2), in that order
assert _s191.rindex('move-object v3, v10') < _s191.rindex('move-object v2, v14'), '192 restart capture order'
wr(_p191, _s191)
LOG.append('OK 191+192 crash fix: YouLayout p2 Akun/Spotify above Dengar/Volume, no slot swap, v14=p1 restored for restart capture')
