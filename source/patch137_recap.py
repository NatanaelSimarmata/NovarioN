


_R = 'Lcom/novarion/app/nv/Nv137Recap;'
_LW = r'(?:\s*\.line \d+\n|\s*\n)*\s*'
_ITEM = 'invoke-static {%s}, Landroidx/compose/foundation/lazy/LazyListIntervalContent;->item$default(Landroidx/compose/foundation/lazy/LazyListIntervalContent;Ljava/lang/String;Ljava/lang/String;Lkotlin/jvm/functions/Function3;I)V\n'


_p = smali('com/metrolist/music/ui/screens/HomeScreenKt$$ExternalSyntheticLambda65')
rep(_p, r'(    const-string v3, "novarion_streak"\n' + _LW + re.escape(_ITEM % 'v1, v3, v5, v7, v4') + ')',
    r'\1\n    invoke-static {v1}, ' + _R + r'->homeItem(Landroidx/compose/foundation/lazy/LazyListIntervalContent;)V  # 1.00 vc37 Recap\n',
    regex=True, tag='137-recap Beranda item after novarion_streak')


_p = smali('com/metrolist/music/ui/screens/StatsScreenKt$$ExternalSyntheticLambda16')
rep(_p, r'(    const-string v5, "recap_entry"\n' + _LW + re.escape(_ITEM % 'v1, v5, v9, v10, v6') + ')',
    r'\1\n    invoke-static {v1}, ' + _R + r'->statsItem(Landroidx/compose/foundation/lazy/LazyListIntervalContent;)V  # 1.00 vc37 Recap\n',
    regex=True, tag='137-recap Statistik item after recap_entry')
