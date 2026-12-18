


_OF = 'Lcom/novarion/app/nv/Nv144Of;'


_p = smali('com/novarion/app/nv/NvHooks')
_a = '    invoke-static {p0}, Lcom/novarion/app/nv/Nv105;->init(Landroid/content/Context;)V\n'
assert rd(_p).count(_a) == 1, '144-off NvHooks anchor count %d' % rd(_p).count(_a)
rep(_p, _a, _a + '\n    invoke-static {p0}, ' + _OF + '->init(Landroid/content/Context;)V  # 1.07 vc44 offline\n', tag='144-off NvHooks.onInit -> Nv144Of.init')


_p = smali('com/metrolist/music/ui/screens/HomeScreenKt$$ExternalSyntheticLambda65')
_LW144 = r'(?:\s*\.line \d+\n|\s*\n)*\s*'
_ITEM144 = 'invoke-static {v1, v3, v5, v7, v4}, Landroidx/compose/foundation/lazy/LazyListIntervalContent;->item$default(Landroidx/compose/foundation/lazy/LazyListIntervalContent;Ljava/lang/String;Ljava/lang/String;Lkotlin/jvm/functions/Function3;I)V\n'
_rx = r'(    const-string v3, "novarion_streak"\n' + _LW144 + re.escape(_ITEM144) + ')'
_n = len(re.findall(_rx, rd(_p)))
assert _n == 1, '144-off Beranda anchor count %d' % _n
rep(_p, _rx, r'\1\n    invoke-static {v1}, ' + _OF + r'->homeItem(Landroidx/compose/foundation/lazy/LazyListIntervalContent;)V  # 1.07 vc44 offline shelf\n',
    regex=True, tag='144-off Beranda offline shelf item after novarion_streak')
