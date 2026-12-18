# NovarioN 1.01 vc38 task 2 (worker "di"): Antrean readable in every theme.
# Root cause + design: java Nv138Queue. The expanded queue content lambda (last ComposableLambdaImpl argument of
# BottomSheet(...) in Queue-TBEEUPw, = QueueKt$$ExternalSyntheticLambda1 in v9) is wrapped by Nv138Queue.wrap so it runs with
# LocalContentColor + a dark Kabut Batu MaterialTheme matching the forced dark sheet background (1.19 qBg).
p = smali('com/metrolist/music/ui/player/QueueKt')
_s = rd(p)
_call = '    invoke-static/range {v0 .. v12}, Lcom/metrolist/music/ui/component/BottomSheetKt;->BottomSheet(Lcom/metrolist/music/ui/component/BottomSheetState;Landroidx/compose/ui/Modifier;Lkotlin/jvm/functions/Function3;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/internal/ComposableLambdaImpl;ZLkotlin/jvm/functions/Function0;ZLkotlin/jvm/functions/Function3;Landroidx/compose/runtime/internal/ComposableLambdaImpl;Landroidx/compose/runtime/Composer;II)V\n'
assert _s.count(_call) == 1, '138-q BottomSheet call'
_i = _s.index(_call)
# v9 must be the queue content lambda (QueueKt$$ExternalSyntheticLambda1 -> rememberComposableLambda -> move-result-object v9)
_pre = _s[max(0, _i - 6000):_i]
_k = _pre.rfind('new-instance v11, Lcom/metrolist/music/ui/player/QueueKt$$ExternalSyntheticLambda1;')
assert _k >= 0, '138-q content lambda class'
assert re.search(r'rememberComposableLambda\(ILkotlin/Function;Landroidx/compose/runtime/Composer;\)Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n(?:\s*\.line \d+\n|\s*\n)*\s*move-result-object v9\n', _pre[_k:]), '138-q v9 = content lambda'
assert 'move-result-object v9\n' not in _pre[_k:].split('move-result-object v9\n', 1)[1], '138-q v9 reassigned before call'
assert 'Nv138Queue' not in _s, '138-q already patched'
_s = _s[:_i] + ('    invoke-static {v9}, Lcom/novarion/app/nv/Nv138Queue;->wrap(Landroidx/compose/runtime/internal/ComposableLambdaImpl;)Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n\n'
                '    move-result-object v9\n\n') + _s[_i:]
wr(p, _s)
LOG.append('OK 138-q Antrean: queue content wrapped with Kabut Batu content colours (Nv138Queue.wrap)')
