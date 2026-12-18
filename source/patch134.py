# NovarioN 1.22 vc33 (go-signal 2026-12-09 14:52 WIB, + task 10 15:18) — exec'd from the end of patch133.py
# (globals: smali, rd, wr, rep, replace_method, method_span, LOG, W, B, os, re).
# Java side: java/com/novarion/app/nv/Nv134.java + Nv134Lyr.java (+ small hooks in existing Nv*.java).
_N = 'Lcom/novarion/app/nv/Nv134;'
_W = r'(?:\s*\.line \d+\n|\s*\n)*\s*'

# ================================================================ (4) tiers 10 -> 7 flames (+ hidden "no flame" tier 0)
_p = smali('com/metrolist/music/utils/StreakTiers')
rep(_p, r'(invoke-static \{v0\}, Lokhttp3/HttpUrl\$Companion;->listOf\(\[Ljava/lang/Object;\)Ljava/util/List;' + _W + r'move-result-object v0\n)(' + _W + r'sput-object v0, Lcom/metrolist/music/utils/StreakTiers;->all:Ljava/util/List;)',
    r'\1\n    invoke-static {v0}, ' + _N + r'->tiers(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object v0\n\2', regex=True, tag='134-4 StreakTiers.all -> 7 flames')

# ================================================================ (4) recoveries per flame session
_p = smali('com/metrolist/music/utils/StreakRecoveries')
replace_method(_p, 'public static left(Ljava/util/ArrayList;J)I',
               '    .locals 1\n\n    invoke-static {p0, p1, p2}, ' + _N + '->left(Ljava/util/ArrayList;J)I\n\n    move-result v0\n\n    return v0', tag='134-4 StreakRecoveries.left -> per flame session')
_p = smali('com/metrolist/music/utils/ListeningStreakManager$start$1$2$2')
rep(_p, '    invoke-static {v4, v9, v10}, Lcom/metrolist/music/utils/StreakRecoveries;->left(Ljava/util/ArrayList;J)I\n',
    '    invoke-static {v1}, ' + _N + '->days(Ljava/util/List;)V\n\n    invoke-static {v4, v9, v10}, Lcom/metrolist/music/utils/StreakRecoveries;->left(Ljava/util/ArrayList;J)I\n',
    tag='134-4 listening days for the session quota')

# ================================================================ (4) Runtutan card: "N/5" -> session quota; (7) "Streak di Beranda" switch row removed
_p = smali('com/metrolist/music/ui/screens/ListeningStreakCardKt')
rep(_p, r'    const-string v10, "/5"' + _W + r'invoke-static \{v2, v10\}, Landroidx/media3/common/Format\$\$ExternalSyntheticOutline0;->m\(ILjava/lang/String;\)Ljava/lang/String;\n',
    '    invoke-static {v2}, ' + _N + '->recText(I)Ljava/lang/String;\n', regex=True, tag='134-4 recoveries stat N/quota (or infinity)')
s = rd(_p)
_a = '    sget-object v2, Lcom/metrolist/music/constants/PreferenceKeysKt;->ShowStreakOnHomeKey:Landroidx/datastore/preferences/core/Preferences$Key;\n'
assert s.count(_a) == 1, '134-7 home switch row'
_i = s.index(_a)
_sw = s.index('Landroidx/compose/material3/CardKt;->Switch(', _i)
_g = s.index('    invoke-interface/range {p2 .. p2}, Landroidx/compose/runtime/State;->getValue()Ljava/lang/Object;\n', _sw)
assert _g - _sw < 900, '134-7 switch row end'
assert s[_sw:_g].count('GapComposer;->end(Z)V') == 2, '134-7 row groups'
_e2 = s.rindex('    invoke-virtual {v14, v13}, Landroidx/compose/runtime/GapComposer;->end(Z)V\n', _sw, _g)   # vc35: last end closes the PARENT node -> keep it
_e1 = s.rindex('    invoke-virtual {v14, v13}, Landroidx/compose/runtime/GapComposer;->end(Z)V\n', _sw, _e2)
assert _e2 > _e1 > _sw, '134-7 two row ends'
s = s[:_e2] + '    :nv134_skip_home\n\n    const/4 v13, 0x1\n\n' + s[_e2:_g] + '    const/16 v0, 0x30\n\n' + s[_g:]
s = s[:_i] + '    goto/16 :nv134_skip_home\n\n' + s[_i:]
wr(_p, s); LOG.append('OK 134-7 Streak di Beranda switch row removed from the Runtutan card')

# ================================================================ (4)(6) gallery sheet: 2x3 + Mahkota Emas centred + Pencapaian Langka
_p = smali('com/metrolist/music/ui/screens/ListeningStreakCardKt$$ExternalSyntheticLambda12')
rep(_p, r'(    invoke-static \{v7\}, Lcom/novarion/app/nv/Nv113;->galleryAdd\(Ljava/util/ArrayList;\)V' + _W +
    r'invoke-static \{v7, v1\}, Lkotlin/collections/CollectionsKt;->chunked\(Ljava/lang/Iterable;I\)Ljava/util/ArrayList;' + _W +
    r'move-result-object v1' + _W + r'invoke-virtual \{v1\}, Ljava/util/ArrayList;->size\(\)I' + _W + r'move-result v3\n)',
    r'\1\n    invoke-static {v9}, ' + _N + r'->gallery(Landroidx/compose/runtime/Composer;)V\n\n    const/4 v3, 0x0\n',
    regex=True, tag='134-4 gallery: native layout instead of FlameTile rows')

# ================================================================ (7) Beranda: flame card gone
_p = smali('com/metrolist/music/ui/screens/HomeStreakBannerKt')
replace_method(_p, 'public static final HomeStreakBanner(Lkotlin/jvm/functions/Function0;Landroidx/compose/ui/Modifier;Lcom/metrolist/music/viewmodels/StreakViewModel;Landroidx/compose/runtime/Composer;I)V',
               '    .locals 0\n\n    return-void', tag='134-7 HomeStreakBanner removed')

# ================================================================ (7) greeting: flame right after the emoji
_p = smali('com/novarion/app/nv/NvHome')
s = rd(_p)
_i, _j = method_span(s, 'public static decorate(Ljava/lang/String;)Ljava/lang/String;')
_b = s[_i:_j]
_m = re.search(r'(    :goto_0' + _W + r')(return-object p0\n)', _b)
assert _m and _b.count('return-object p0') == 2, '134-7 decorate end'
_b = _b[:_m.start(2)] + 'invoke-static {p0}, ' + _N + '->decor(Ljava/lang/String;)Ljava/lang/String;\n\n    move-result-object p0\n\n    ' + _b[_m.start(2):]
wr(_p, s[:_i] + _b + s[_j:]); LOG.append('OK 134-7 NvHome.decorate -> room for the flame')
_p = smali('com/metrolist/music/ui/component/LargeTitleKt')
s = rd(_p)
_i, _j = method_span(s, 'public static final LargeTitleHeaderGreeting(')
_b = s[_i:_j]
_a = '    move-object/from16 v0, p0\n'
_t = _b.index('Landroidx/compose/material3/TextKt;->Text-Nvy7gAk(')
_k = _b.rindex(_a, 0, _t)
assert _t - _k < 200 and _b.count('Landroidx/compose/material3/TextKt;->Text-Nvy7gAk(') == 1, '134-7 greeting text'
assert 'const/16 v18, 0x0' in _b[_k - 900:_k], '134-7 onTextLayout register'
_b = _b[:_k] + '    sget-object v18, ' + _N + '->TEXT_LAYOUT:Lkotlin/jvm/functions/Function1;\n\n' + _b[_k:]
# vc35: default-mask bit 0x10000 (onTextLayout) was set -> Text ignored our callback (flame never positioned). Clear it.
_dm = '    const v23, 0x1affa\n'
_q = _b.rindex(_dm, 0, _k)
assert _k - _q < 4000, '135-2 default mask'
_b = _b[:_q] + '    const v23, 0xaffa\n' + _b[_q + len(_dm):]
wr(_p, s[:_i] + _b + s[_j:]); LOG.append('OK 134-7 greeting onTextLayout -> flame position')

# ================================================================ (3) Teratas Saya = 70 everywhere (1.06, was 100)
_p = smali('com/metrolist/music/viewmodels/TopPlaylistViewModel')
rep(_p, r'(    check-cast p2, Ljava/lang/String;\n)(' + _W + r'iput-object p2, p0, Lcom/metrolist/music/viewmodels/TopPlaylistViewModel;->top:Ljava/lang/String;)',
    r'\1\n    const-string p2, "70"\n\2', regex=True, tag='134-3 Teratas Saya always 70 songs')

# ================================================================ (10) Pemutar dan audio: spacers + Alarm follow the regrouped sections
_p = smali('com/metrolist/music/ui/screens/settings/PlayerSettingsKt')
s = rd(_p)
_G = 'Lcom/novarion/app/nv/Nv102;->group(Ljava/lang/String;Ljava/util/List;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;II)V'
assert s.count(_G) == 4, '134-10 four groups'
_g1 = s.index(_G); _g2 = s.index(_G, _g1 + 1); _g3 = s.index(_G, _g2 + 1)
_SP = 'Landroidx/compose/foundation/layout/OffsetKt;->Spacer(Landroidx/compose/runtime/Composer;Landroidx/compose/ui/Modifier;)V'
_AL = 'Lcom/metrolist/music/ui/screens/settings/AlarmSettingsKt;->AlarmSettingsSection(ZLandroidx/compose/runtime/Composer;I)V'
_mid = s[_g1:_g3]
assert _mid.count(_SP) == 2 and _mid.count(_AL) == 1, '134-10 spacers/alarm'
_mid = _mid.replace(_SP, _N + '->psSpacer(Landroidx/compose/runtime/Composer;Landroidx/compose/ui/Modifier;)V')
_mid = _mid.replace(_AL, _N + '->psAlarm(ZLandroidx/compose/runtime/Composer;I)V')
wr(_p, s[:_g1] + _mid + s[_g3:]); LOG.append('OK 134-10 PlayerSettings spacers + alarm -> Nv134')

# ================================================================ texts (7 languages)
_res = os.path.join(W, 'res')
def _set134(path, name, val):
    s = rd(path)
    v = val.replace('&', '&amp;').replace('<', '&lt;').replace("'", "\\'")
    pat = r'(<string name="' + re.escape(name) + r'">)[^<]*(</string>)'
    if re.search(pat, s):
        s, k = re.subn(pat, lambda m: m.group(1) + v + m.group(2), s)
        assert k == 1, (path, name, k)
    else:
        s = s.replace('</resources>', '    <string name="%s">%s</string>\n</resources>' % (name, v), 1)
    wr(path, s)
_T = {
    'values':        ('Streak & Achievements', 'Keep your streak going every day and watch your flame evolve, up to 300 days.', 'No recoveries left for this flame, so the old streak ended'),
    'values-en-rGB': ('Streak & Achievements', 'Keep your streak going every day and watch your flame evolve, up to 300 days.', 'No recoveries left for this flame, so the old streak ended'),
    'values-in':     ('Runtutan & Pencapaian', 'Jaga runtutanmu setiap hari dan saksikan apimu berevolusi, hingga 300 hari.', 'Jatah pemulihan api ini habis, jadi streak lama berakhir'),
    'values-fr':     ('Série et succès', 'Entretenez votre série chaque jour et regardez votre flamme évoluer, jusqu’à 300 jours.', 'Plus de récupération pour cette flamme, l’ancienne série est terminée'),
    'values-hu':     ('Sorozat és eredmények', 'Tartsd fenn a sorozatod minden nap, és nézd, ahogy a lángod fejlődik, egészen 300 napig.', 'Ennél a lángnál nincs több helyreállítás, a régi sorozat véget ért'),
    'values-ja':     ('連続記録と実績', '毎日連続記録を守って、炎が進化していく様子を見届けよう。最大300日まで。', 'この炎の回復回数がなくなったため、以前の連続記録は終了しました'),
    'values-zh-rHK': ('連續紀錄與成就', '每日保持連續紀錄，見證你的火焰不斷進化，最多 300 天。', '此火焰的恢復次數已用完，舊的連續紀錄已結束'),
}
for _d, (_ti, _su, _bl) in _T.items():
    _f = os.path.join(_res, _d, 'strings.xml')
    assert os.path.exists(_f), _f
    _set134(_f, 'novarion_streak_gallery_title', _ti)
    _set134(_f, 'novarion_streak_gallery_subtitle', _su)
    _set134(_f, 'novarion_streak_recovery_blocked', _bl)
LOG.append('OK 134 texts: Runtutan & Pencapaian, 300 days, per-flame recovery text (7 languages)')

# ================================================================ vc35 task 6: real app version in crash / playback-error reports
for _cls, _reg, _txt in [('com/metrolist/music/utils/CrashHandler', 'v8', '\\nApp version: 1.15 (18)\\n'),
                         ('com/metrolist/music/ui/player/PlaybackErrorKt', 'v5', '\\nApp version: 1.15 (18)\\nArchitecture: universal\\n')]:
    _p = smali(_cls)
    _o = '    const-string %s, "%s"\n' % (_reg, _txt)
    rep(_p, _o, _o + '\n    invoke-static {%s}, Lcom/novarion/app/nv/Nv135Ver;->line(Ljava/lang/String;)Ljava/lang/String;\n\n    move-result-object %s\n' % (_reg, _reg),
        tag='135-6 real version label (' + _cls.split('/')[-1] + ')')

# NovarioN 1.00 vc37 (go-signal 2026-12-09 20:36 WIB)
exec(open(os.path.join(B, "patch137.py")).read())
