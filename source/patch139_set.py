# NovarioN 1.02 vc39 — worker "home" (tasks 8 + 9). exec'd from patch137.py (globals: smali, rd, wr, rep, LOG, re ...).
# Java: Nv139Home.java (+ "// 1.02 vc39 home" lines in Nv112.homeView / Nv112Akun streak card / Nv110Lib lb110_stats).
# Smali here:
#  (9a) NvHome.decorate: no more Nv134.decor -> no room / no small flame after the greeting emoji (greetView stays idle).
#  (9b) LargeTitleHeaderGreeting greeting Text: modifier = Nv139Home.greetMod() (end padding = photo + big flame + number),
#       default-mask bit 0x2 (modifier) cleared -> long names wrap/ellipsize before the flame.
#  (8)  Pustaka › Statistik: the "listening_streak" LazyColumn item (ListeningStreakCard, entry to Runtutan & Pencapaian)
#       is no longer added. Recap entry + Nv137Recap.statsItem stay. Runtutan & Pencapaian = Akun (¡) only.
_H = 'Lcom/novarion/app/nv/Nv139Home;'
_LN = r'(?:\s*\.line \d+\n|\s*\n)*'

# ---------------------------------------------------------------- (9a) small greeting flame off
_p = smali('com/novarion/app/nv/NvHome')
s = rd(_p)
_i, _j = method_span(s, 'public static decorate(Ljava/lang/String;)Ljava/lang/String;')
_b = s[_i:_j]
_m = re.search(r'    invoke-static \{p0\}, Lcom/novarion/app/nv/Nv134;->decor\(Ljava/lang/String;\)Ljava/lang/String;\n' + _LN + r'    move-result-object p0\n', _b)
assert _m and _b.count('Nv134;->decor(') == 1, '139-home 9a: Nv134.decor call in NvHome.decorate'
_b = _b[:_m.start()] + '    # 1.02 vc39 home: Nv134.decor removed (big flame left of the photo instead)\n' + _b[_m.end():]
wr(_p, s[:_i] + _b + s[_j:]); LOG.append('OK 139-home 9a NvHome.decorate: small greeting flame removed')

# ---------------------------------------------------------------- (9b) greeting Text end padding
_p = smali('com/metrolist/music/ui/component/LargeTitleKt')
s = rd(_p)
_i, _j = method_span(s, 'public static final LargeTitleHeaderGreeting(')
_b = s[_i:_j]
assert _b.count('Landroidx/compose/material3/TextKt;->Text-Nvy7gAk(') == 1, '139-home 9b: one greeting Text'
_t = _b.index('Landroidx/compose/material3/TextKt;->Text-Nvy7gAk(')
assert 'Nv134;->TEXT_LAYOUT' in _b[_t - 600:_t], '139-home 9b: vc35 onTextLayout hook right before the Text'
_dm = '    const v23, 0xaffa\n'
_q = _b.rindex(_dm, 0, _t)
assert _t - _q < 3000, '139-home 9b: default mask 0xaffa'
_seg = _b[_q:_t]
_mm = re.search(r'    move-object v7, v1\n' + _LN + r'    const/4 v1, 0x0\n', _seg)
assert _mm and len(re.findall(r'const/4 v1, 0x0\n', _seg)) == 1, '139-home 9b: modifier arg v1 = null'
_seg = (_seg[:_mm.start()] + '    move-object v7, v1\n\n    invoke-static {}, ' + _H + '->greetMod()Landroidx/compose/ui/Modifier;\n\n'
        '    move-result-object v1\n' + _seg[_mm.end():])
_seg = '    const v23, 0xaff8\n' + _seg[len(_dm):]   # modifier now passed (bit 0x2 cleared)
_b = _b[:_q] + _seg + _b[_t:]
wr(_p, s[:_i] + _b + s[_j:]); LOG.append('OK 139-home 9b greeting Text modifier -> Nv139Home.greetMod (end padding)')

# ---------------------------------------------------------------- (8) Statistik: no Runtutan card
_p = smali('com/metrolist/music/ui/screens/StatsScreenKt$$ExternalSyntheticLambda16')
s = rd(_p)
_m = re.search(r'    iget v10, v10, Lcom/metrolist/music/utils/ListeningStreak;->totalDays:I\n' + _LN + r'    if-lez v10, (:cond_\w+)\n', s)
assert _m and s.count('Lcom/metrolist/music/utils/ListeningStreak;->totalDays:I') == 1, '139-home 8: totalDays guard'
_nx = s[_m.end():_m.end() + 2500]
assert 'const-string v10, "listening_streak"' in _nx and 'ChartsScreenKt$$ExternalSyntheticLambda9;-><init>' in _nx, '139-home 8: listening_streak item follows'
assert _nx.index('"listening_streak"') < _nx.index(_m.group(1) + '\n'), '139-home 8: label after the item'
s = s[:_m.start()] + s[_m.start():_m.end()].replace('    if-lez v10, ' + _m.group(1) + '\n', '    goto ' + _m.group(1) + '   # 1.02 vc39 home: Runtutan card only via Akun (i) button\n') + s[_m.end():]
assert '"recap_entry"' in s and 'Nv137Recap;->statsItem' in s, '139-home 8: Recap entry stays'
wr(_p, s); LOG.append('OK 139-home 8 Statistik: listening_streak item (Runtutan card) removed, Recap stays')
