# NovarioN 1.00 vc37 task 4 — Recap Tahunan (own code: java/.../Nv137Recap.java + Nv137RecapStory.java).
# exec'd by patch137.py (globals: smali, rd, wr, rep, prepend, replace_method, method_span, LOG, W, B, os, re).
# Two entry points, both are extra LazyList ITEMS added from the LazyListScope builder lambdas (data, not composable calls,
# so the composition structure of the screens is untouched). The items are only added in season (1 Nov–31 Dec) or for
# the owner (preview); each item renders ONE AndroidView with a static factory.
_R = 'Lcom/novarion/app/nv/Nv137Recap;'
_LW = r'(?:\s*\.line \d+\n|\s*\n)*\s*'
_ITEM = 'invoke-static {%s}, Landroidx/compose/foundation/lazy/LazyListIntervalContent;->item$default(Landroidx/compose/foundation/lazy/LazyListIntervalContent;Ljava/lang/String;Ljava/lang/String;Lkotlin/jvm/functions/Function3;I)V\n'

# (a) Beranda: right after the "novarion_streak" item (inside the no-chip branch, next to the greeting)
_p = smali('com/metrolist/music/ui/screens/HomeScreenKt$$ExternalSyntheticLambda65')
rep(_p, r'(    const-string v3, "novarion_streak"\n' + _LW + re.escape(_ITEM % 'v1, v3, v5, v7, v4') + ')',
    r'\1\n    invoke-static {v1}, ' + _R + r'->homeItem(Landroidx/compose/foundation/lazy/LazyListIntervalContent;)V  # 1.00 vc37 Recap\n',
    regex=True, tag='137-recap Beranda item after novarion_streak')

# (b) Pustaka > Statistik & Recap: right after the existing "recap_entry" item (old period Recap stays untouched)
_p = smali('com/metrolist/music/ui/screens/StatsScreenKt$$ExternalSyntheticLambda16')
rep(_p, r'(    const-string v5, "recap_entry"\n' + _LW + re.escape(_ITEM % 'v1, v5, v9, v10, v6') + ')',
    r'\1\n    invoke-static {v1}, ' + _R + r'->statsItem(Landroidx/compose/foundation/lazy/LazyListIntervalContent;)V  # 1.00 vc37 Recap\n',
    regex=True, tag='137-recap Statistik item after recap_entry')
