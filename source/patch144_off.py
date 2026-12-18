# NovarioN 1.07 vc44 worker "off" — offline mode (own code: java/.../Nv144Of*.java, Nv144Lc*.java).
# exec'd at the end of patch137.py (globals of patch105.py: W, smali, rd, wr, rep, LOG, re, os).
# Two tiny smali insertions, both pure static calls into own code that never throw:
#  (a) NvHooks.onInit: start the connectivity monitor right after Nv105.init (pill/card overlay, listeners).
#  (b) Beranda LazyColumn builder: one extra LazyList item right after the "novarion_streak" item (data, not composition
#      structure — same pattern as the vc37 Recap item). The item is always added and has 0 height while online.
_OF = 'Lcom/novarion/app/nv/Nv144Of;'

# (a) NvHooks.onInit
_p = smali('com/novarion/app/nv/NvHooks')
_a = '    invoke-static {p0}, Lcom/novarion/app/nv/Nv105;->init(Landroid/content/Context;)V\n'
assert rd(_p).count(_a) == 1, '144-off NvHooks anchor count %d' % rd(_p).count(_a)
rep(_p, _a, _a + '\n    invoke-static {p0}, ' + _OF + '->init(Landroid/content/Context;)V  # 1.07 vc44 offline\n', tag='144-off NvHooks.onInit -> Nv144Of.init')

# (b) Beranda: after the "novarion_streak" item (before the Recap item that patch137_recap.py inserts there)
_p = smali('com/metrolist/music/ui/screens/HomeScreenKt$$ExternalSyntheticLambda65')
_LW144 = r'(?:\s*\.line \d+\n|\s*\n)*\s*'
_ITEM144 = 'invoke-static {v1, v3, v5, v7, v4}, Landroidx/compose/foundation/lazy/LazyListIntervalContent;->item$default(Landroidx/compose/foundation/lazy/LazyListIntervalContent;Ljava/lang/String;Ljava/lang/String;Lkotlin/jvm/functions/Function3;I)V\n'
_rx = r'(    const-string v3, "novarion_streak"\n' + _LW144 + re.escape(_ITEM144) + ')'
_n = len(re.findall(_rx, rd(_p)))
assert _n == 1, '144-off Beranda anchor count %d' % _n
rep(_p, _rx, r'\1\n    invoke-static {v1}, ' + _OF + r'->homeItem(Landroidx/compose/foundation/lazy/LazyListIntervalContent;)V  # 1.07 vc44 offline shelf\n',
    regex=True, tag='144-off Beranda offline shelf item after novarion_streak')
