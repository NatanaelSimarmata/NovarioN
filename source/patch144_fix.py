# NovarioN 1.07 vc44 — worker "fix". exec'd at the end of patch137.py (globals of patch105.py: W, smali, rd, wr, rep, LOG, re ...).
# Java: Nv144Fx.java (+ Nv144FxPure, Nv144FxDlg; small marked edits in Nv137Recap / Nv137Di / Nv116 / Nv119Menu).
#  (1a) Pustaka › Statistik: the old period-Recap item "recap_entry" is skipped while the Recap Tahunan card is shown
#       (Nv144Fx.statsOldRecap(nav) == true). That card then carries a "Recap per periode" row -> exactly ONE Recap tile.
#       LazyList builder only (data, no Compose group touched).
#  (1b) Old Recap card onClick (YouScreenKt lambda #4 default branch = navigate("recap")): guest lock via Nv144Fx.blockOldRecap().
_F = 'Lcom/novarion/app/nv/Nv144Fx;'
_L = r'(?:[ \t]*\.line \d+\n|[ \t]*\n)*'

# ---------------------------------------------------------------- (1a) StatsScreen: skip "recap_entry" while the annual card shows
_p = smali('com/metrolist/music/ui/screens/StatsScreenKt$$ExternalSyntheticLambda16')
s = rd(_p)
assert s.count('"recap_entry"') == 1, '144-fix: recap_entry count'
assert s.count('    iget-object v15, v0, Lcom/metrolist/music/ui/screens/StatsScreenKt$$ExternalSyntheticLambda16;->f$7:Landroidx/navigation/NavHostController;\n') == 1, '144-fix: nav in v15'
_rx = (r'(    const-string v5, "recap_entry"\n' + _L +
       r'    invoke-static \{v1, v5, v9, v10, v6\}, Landroidx/compose/foundation/lazy/LazyListIntervalContent;->item\$default\(Landroidx/compose/foundation/lazy/LazyListIntervalContent;Ljava/lang/String;Ljava/lang/String;Lkotlin/jvm/functions/Function3;I\)V\n)' +
       r'(' + _L + r'    invoke-static \{v1\}, Lcom/novarion/app/nv/Nv137Recap;->statsItem\(Landroidx/compose/foundation/lazy/LazyListIntervalContent;\)V)')
_ms = list(re.finditer(_rx, s))
assert len(_ms) == 1, ('144-fix: recap_entry item + Nv137Recap.statsItem anchor', len(_ms))
_m = _ms[0]
# v15 = NavHostController (f$7, loaded just above and used for the old card's lambda); v5 is overwritten right after either path.
_pre = s[:_m.start()]
_i15 = _pre.rfind('iget-object v15, v0, Lcom/metrolist/music/ui/screens/StatsScreenKt$$ExternalSyntheticLambda16;->f$7:')
assert _i15 >= 0 and not re.search(r'^\s*(?:move\S*|const\S*|iget\S*|sget\S*|new-\S+|aget\S*)\s+v15,', _pre[_i15 + 20:], flags=re.M), '144-fix: v15 not rewritten before anchor'
_ins = ('    invoke-static {v15}, ' + _F + '->statsOldRecap(Landroidx/navigation/NavHostController;)Z\n\n'
        '    move-result v5\n\n'
        '    if-nez v5, :nv144_skip_old_recap\n\n')
s = s[:_m.start()] + _ins + _m.group(1) + '\n    :nv144_skip_old_recap\n' + _m.group(2) + s[_m.end():]
wr(_p, s); LOG.append('OK 144-fix stats: "recap_entry" skipped while Recap Tahunan card shows (Nv144Fx.statsOldRecap)')

# ---------------------------------------------------------------- (1b) old Recap card onClick: guest lock
_p = smali('com/metrolist/music/ui/screens/YouScreenKt$$ExternalSyntheticLambda4')
s = rd(_p)
_rx = (r'(    packed-switch v0, :pswitch_data_0\n)(' + _L + r'    const-string v0, "recap"\n' + _L +
       r'    invoke-static \{p0, v0, v4, v3\}, Landroidx/navigation/NavHostController;->navigate\$default\(Landroidx/navigation/NavHostController;Ljava/lang/String;Landroidx/navigation/NavOptions;I\)V\n' +
       _L + r'    return-object v5\n)')
_ms = list(re.finditer(_rx, s))
assert len(_ms) == 1 and s.count('"recap"') == 1, ('144-fix: YouScreen recap onClick anchor', len(_ms))
assert '    sget-object v5, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;\n' in s, '144-fix: v5 = Unit'
_m = _ms[0]
_ins = ('\n    invoke-static {}, ' + _F + '->blockOldRecap()Z\n\n'
        '    move-result v0\n\n'
        '    if-eqz v0, :nv144_recap_ok\n\n'
        '    return-object v5\n\n'
        '    :nv144_recap_ok\n')
s = s[:_m.start()] + _m.group(1) + _ins + _m.group(2) + s[_m.end():]
wr(_p, s); LOG.append('OK 144-fix recap: old Recap card -> guest lock (Nv144Fx.blockOldRecap)')
