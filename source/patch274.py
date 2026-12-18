


_nv274 = 'java/com/novarion/app/nv/'
_h274 = open(os.path.join(B, _nv274 + 'Nv274.java'), encoding='utf-8').read()
for _n in ['public static boolean quick(', 'public static Modifier miniMod(',
           'public static final ComposableLambdaImpl QUEUE_HEAD']:
    assert _n in _h274, '274 Nv274 missing public ' + _n
assert 'on(ctx, m, "autoplay")' not in open(
    os.path.join(B, _nv274 + 'Nv109.java'), encoding='utf-8').read(), \
    '274 kunci autoplay Nv109 harus sudah dilepas (toggle antrean)'
assert 'BitChord Desktop Revived oleh Bntagaaa' in open(
    os.path.join(B, _nv274 + 'Nv144Lc.java'), encoding='utf-8').read(), \
    '274 kredit GPL BitChord di Lisensi hilang'


_p = smali('com/metrolist/music/ui/player/MiniPlayerKt')
_s = rd(_p)
_i, _j = method_span(_s, 'public static final NewMiniPlayer(')
_body = _s[_i:_j]
_old = ('    invoke-virtual {v7, v0, v1}, Landroidx/compose/foundation/layout/BoxScopeInstance;->align(Landroidx/compose/ui/Modifier;Landroidx/compose/ui/Alignment;)Landroidx/compose/ui/Modifier;\n'
        '\n    .line 2548\n    .line 2549\n    .line 2550\n    move-result-object v7\n')
assert _body.count(_old) == 1, '274 anchor modifier pita progress mini'
assert 'Nv274' not in _body, '274 mini sudah terpatch'
_body = _body.replace(_old, _old +
    '\n    invoke-static {v7}, Lcom/novarion/app/nv/Nv274;->miniMod(Landroidx/compose/ui/Modifier;)Landroidx/compose/ui/Modifier;\n'
    '\n    move-result-object v7\n', 1)
wr(_p, _s[:_i] + _body + _s[_j:])
LOG.append('OK 274 modifier pita progress mini -> Nv274.miniMod (scrub)')


_p = smali('com/metrolist/music/ui/player/QueueKt$$ExternalSyntheticLambda21')
_s = rd(_p)
_old = ('    invoke-static {v1, v2, v6, v3, v7}, Landroidx/compose/foundation/lazy/LazyListIntervalContent;->item$default(Landroidx/compose/foundation/lazy/LazyListIntervalContent;Ljava/lang/String;Ljava/lang/String;Lkotlin/jvm/functions/Function3;I)V\n')


assert _s.count(_old) >= 1, '274 anchor item antrean hilang'

_k = _s.index('    const-string v2, "queue_top_spacer"\n')
_m = _s.index(_old, _k)
assert 'Nv274' not in _s, '274 antrean sudah terpatch'
_ins = ('\n    const-string v2, "nv274_queue_head"\n'
        '    sget-object v3, Lcom/novarion/app/nv/Nv274;->QUEUE_HEAD:Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n'
        '    invoke-virtual {v1, v2, v2, v3}, Landroidx/compose/foundation/lazy/LazyListIntervalContent;->item(Ljava/lang/Object;Ljava/lang/Object;Lkotlin/jvm/functions/Function3;)V\n')
_s = _s[:_m + len(_old)] + _ins + _s[_m + len(_old):]
wr(_p, _s)
LOG.append('OK 274 header antrean Playing From + AutoPlay (item pertama LazyColumn)')
