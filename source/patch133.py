# NovarioN 1.22 vc32 tasks 10 + 11 (Pengaturan > Konten) — exec'd from the end of patch132.py
# (globals: smali, rd, wr, rep, LOG, W, B, os, re). Java side: java/com/novarion/app/nv/Nv133.java (+1 line in Nv107Lock).
_N133 = 'Lcom/novarion/app/nv/Nv133;'
_W133 = r'(?:\s*\.line \d+\n|\s*\n)*\s*'
_GRP = 'Lcom/novarion/app/nv/Nv102;->group(Ljava/lang/String;Ljava/util/List;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;II)V'

# ================================================================ (11) ContentSettings can be drawn "embedded" (inside Tampilan)
_p = smali('com/metrolist/music/ui/screens/settings/ContentSettingsKt')
s = rd(_p)
# entry: remember whether this call is the embedded one (Nv133.umum passes its own NavHostController)
_a = '.method public static final ContentSettings(Landroidx/navigation/NavHostController;Landroidx/compose/runtime/Composer;I)V\n    .locals 167\n\n    move-object/from16 v0, p0\n'
assert s.count(_a) == 1, '133 ContentSettings entry'
s = s.replace(_a, _a + '\n    invoke-static {v0}, %s->begin(Ljava/lang/Object;)V\n' % _N133)
# column modifier (bar insets + verticalScroll + 16 dp padding) -> plain Modifier when embedded
_a = 'invoke-static {v2, v0, v3, v1}, Landroidx/compose/foundation/layout/OffsetKt;->padding-VpY3zN4$default(Landroidx/compose/ui/Modifier;FFI)Landroidx/compose/ui/Modifier;\n'
assert s.count(_a) == 1 and s.count('verticalScroll$default') == 1, '133 column modifier'
_i = s.index(_a) + len(_a)
_m = re.compile(r'\s*move-result-object v2\n').match(s, _i)
assert _m, '133 column modifier result'
s = s[:_m.end()] + '\n    invoke-static {v2}, %s->col(Landroidx/compose/ui/Modifier;)Landroidx/compose/ui/Modifier;\n\n    move-result-object v2\n' % _N133 + s[_m.end():]
# top / bottom bar spacers -> skipped when embedded
for _o, _n in [('Lcom/metrolist/music/ui/utils/ScrollUnderBarsKt;->BarsTopSpacer(ILandroidx/compose/runtime/Composer;)V', 'topSpacer'),
               ('Lcom/metrolist/music/ui/utils/ScrollUnderBarsKt;->BarsBottomSpacer(ILandroidx/compose/runtime/Composer;)V', 'bottomSpacer')]:
    assert s.count(_o) == 1, ('133 spacer', _n)
    s = s.replace(_o, '%s->%s(ILandroidx/compose/runtime/Composer;)V' % (_N133, _n))
# top app bar -> not drawn when embedded (v15 is free here: only v0..v5 are used after the bar)
_a = '    invoke-static/range {v2 .. v14}, Lcom/metrolist/music/ui/component/StyledTopAppBarKt;->TopAppBar-Fsagccs('
assert s.count(_a) == 1, '133 top bar'
_i = s.index(_a)
_e = s.index('\n', _i) + 1
assert s[_e:_e + 200].lstrip().startswith('move-object v5, v12'), '133 top bar tail'
s = s[:_i] + ('    invoke-static {}, %s->emb()Z\n\n    move-result v15\n\n    if-nez v15, :nv133_nobar\n\n' % _N133) + s[_i:_e] + '\n    :nv133_nobar\n' + s[_e:]
# groups: 1st = Umum (general) -> cgGeneral, the rest (Playlist, Halaman artis, Proksi, Lirik, Statistik, Lainnya) -> cgOther
_calls = [m.start() for m in re.finditer(re.escape(_GRP), s)]
assert len(_calls) == 7, ('133 content groups', len(_calls))
_g0 = s.rfind('const v2, 0x7f1103ff', 0, _calls[0])     # @string/general
assert _g0 > 0 and _N133 not in s[_g0:_calls[0]] and s.count('0x7f1103ff') == 1, '133 general group'
assert _GRP not in s[_g0:_calls[0]]
for _k, _pos in reversed(list(enumerate(_calls))):
    _fn = 'cgGeneral' if _k == 0 else 'cgOther'
    s = s[:_pos] + _GRP.replace('Lcom/novarion/app/nv/Nv102;->group', _N133 + '->' + _fn) + s[_pos + len(_GRP):]
wr(_p, s); LOG.append('OK 133-11 ContentSettings embeddable (begin/col/spacers/top bar) + groups: Umum only, others lyrics-mode only')

# ---- (11) Tampilan: Umum block right below the top spacer
_p = smali('com/metrolist/music/ui/screens/settings/AppearanceSettingsKt')
_a = '    invoke-static {v0, v4}, Lcom/metrolist/music/ui/utils/ScrollUnderBarsKt;->BarsTopSpacer(ILandroidx/compose/runtime/Composer;)V\n'
rep(_p, _a, _a + '\n    invoke-static {v4}, %s->umum(Landroidx/compose/runtime/Composer;)V\n' % _N133, tag='133-11 Tampilan: Umum block (embedded ContentSettings)')

# ---- (11) hub: Konten tile removed; plain settings/content navigation -> Tampilan
_p = smali('com/metrolist/music/ui/screens/settings/SettingsHubKt')
_a = '    invoke-static {p2}, Lcom/novarion/app/nv/Nv108;->hubTiles(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object p2\n'
rep(_p, _a, _a + '\n    invoke-static {p2}, %s->hubTiles(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object p2\n' % _N133, tag='133-11 hub: Konten tile removed')
_a = '    invoke-static {p3}, Lcom/novarion/app/nv/Nv109;->nav(Lkotlin/jvm/functions/Function1;)Lkotlin/jvm/functions/Function1;\n\n    move-result-object p3\n'
rep(_p, _a, _a + '\n    invoke-static {p3}, %s->nav(Lkotlin/jvm/functions/Function1;)Lkotlin/jvm/functions/Function1;\n\n    move-result-object p3\n' % _N133, tag='133-11 hub: settings/content -> settings/appearance')

# ---- (10)(11) settings search: Umum entries -> Tampilan, removed Konten rows dropped
_p = smali('com/metrolist/music/ui/screens/settings/SettingsSearchIndexKt')
_a = '    invoke-static {v0}, Lcom/novarion/app/nv/Nv105;->search(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object v0\n'
rep(_p, _a, _a + '\n    invoke-static {v0}, %s->search(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object v0\n' % _N133, tag='133 search entries')

# ================================================================ (10) getters locked (stored values also written: Nv133.lock)
# Proksi: never applied at start
_p = smali('com/metrolist/music/App')
rep(_p, r'(sget-object v8, Lcom/metrolist/music/constants/PreferenceKeysKt;->ProxyEnabledKey:Landroidx/datastore/preferences/core/Preferences\$Key;\n' + _W133 +
        r'invoke-virtual \{v3, v8\}, Landroidx/datastore/preferences/core/MutablePreferences;->get\(Landroidx/datastore/preferences/core/Preferences\$Key;\)Ljava/lang/Object;\n' + _W133 +
        r'move-result-object v8\n' + _W133 + r'sget-object v9, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;\n' + _W133 +
        r'invoke-static \{v8, v9\}, Lkotlin/jvm/internal/Intrinsics;->areEqual\(Ljava/lang/Object;Ljava/lang/Object;\)Z\n' + _W133 + r'move-result v8\n)',
    r'\1\n    const/4 v8, 0x0\n', regex=True, tag='133-10 proxy always OFF')
# Statistik: weekly/monthly most-played playlists always ON
for _rel, _r in [('com/metrolist/music/viewmodels/StatsViewModel$syncMostPlaylistsIfNeeded$1', 'v10'),
                 ('com/metrolist/music/viewmodels/StatsViewModel$special$$inlined$map$1$2', 'p1')]:
    _p = smali(_rel)
    _rk = r'\{v3, v10\}' if _r == 'v10' else r'\{p1, p2\}'
    _rs = 'v10' if _r == 'v10' else 'p2'
    rep(_p, r'(sget-object ' + _rs + r', Lcom/metrolist/music/constants/PreferenceKeysKt;->ShowMostStatsPlaylistsKey:Landroidx/datastore/preferences/core/Preferences\$Key;\n' + _W133 +
            r'invoke-virtual ' + _rk + r', Landroidx/datastore/preferences/core/MutablePreferences;->get\(Landroidx/datastore/preferences/core/Preferences\$Key;\)Ljava/lang/Object;\n' + _W133 +
            r'move-result-object ' + _r + r'\n' + _W133 + r'check-cast ' + _r + r', Ljava/lang/Boolean;\n)',
        r'\1\n    sget-object ' + _r + r', Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;\n', regex=True, tag='133-10 most-stats playlists ON (%s)' % _rel.split('$')[1])
# ... and the (embedded) Konten screen never deletes them
_p = smali('com/metrolist/music/ui/screens/settings/ContentSettingsKt$ContentSettings$1$1')
_a = '    iget-boolean p1, p0, Lcom/metrolist/music/ui/screens/settings/ContentSettingsKt$ContentSettings$1$1;->$showMostStatsPlaylists:Z\n'
rep(_p, _a, _a + '\n    const/4 p1, 0x1\n', tag='133-10 most-stats playlists never cleared by the settings screen')
# Teratas Saya: 70 (1.06, was 100)
for _rel in ['com/metrolist/music/viewmodels/LibraryMixViewModel$special$$inlined$map$1$2',
             'com/metrolist/music/viewmodels/LibraryPlaylistsViewModel$special$$inlined$map$2$2']:
    rep(smali(_rel), r'(sget-object p2, Lcom/metrolist/music/constants/PreferenceKeysKt;->TopSize:Landroidx/datastore/preferences/core/Preferences\$Key;\n' + _W133 +
            r'invoke-virtual \{p1, p2\}, Landroidx/datastore/preferences/core/MutablePreferences;->get\(Landroidx/datastore/preferences/core/Preferences\$Key;\)Ljava/lang/Object;\n' + _W133 +
            r'move-result-object p1\n' + _W133 + r'check-cast p1, Ljava/lang/String;\n)',
        r'\1\n    const-string p1, "70"\n', regex=True, tag='133-10 top list 70 (%s)' % _rel.split('/')[-1].split('$')[0])
# Posisi penambahan: always the start of the playlist
rep(smali('com/metrolist/music/playback/MusicService$addToTargetPlaylist$1'),
    r'(sget-object v3, Lcom/metrolist/music/constants/PreferenceKeysKt;->AddToPlaylistPositionKey:Landroidx/datastore/preferences/core/Preferences\$Key;\n' + _W133 +
    r'const-string v8, "BEGINNING"\n' + _W133 +
    r'invoke-static \{v2, v3, v8\}, Lcom/metrolist/music/utils/DataStoreKt;->get\(Landroidx/datastore/core/DataStore;Landroidx/datastore/preferences/core/Preferences\$Key;Ljava/lang/Object;\)Ljava/lang/Object;\n' + _W133 +
    r'move-result-object v2\n' + _W133 + r'check-cast v2, Ljava/lang/String;\n)',
    r'\1\n    const-string v2, "BEGINNING"\n', regex=True, tag='133-10 add position BEGINNING (service)')
for _rel in ['com/metrolist/music/ui/menu/AddToPlaylistDialogKt$AddToPlaylistDialogBody$$inlined$rememberEnumPreference$1$2',
             'com/metrolist/music/ui/menu/AddToPlaylistDialogOnlineKt$AddToPlaylistDialogOnline$$inlined$rememberEnumPreference$1$2']:
    rep(smali(_rel), r'(invoke-virtual \{p1, p2\}, Landroidx/datastore/preferences/core/MutablePreferences;->get\(Landroidx/datastore/preferences/core/Preferences\$Key;\)Ljava/lang/Object;\n' + _W133 +
            r'move-result-object p1\n' + _W133 + r'check-cast p1, Ljava/lang/String;\n)',
        r'\1\n    const-string p1, "BEGINNING"\n', regex=True, tag='133-10 add position BEGINNING (%s)' % _rel.split('/')[-1].split('$')[0])
# Halaman artis (3x ON) + Acak urutan beranda (OFF): readers use never-written keys -> their built-in defaults
_p = smali('com/metrolist/music/ui/screens/artist/ArtistScreenKt')
for _k, _f, _r in [('ShowArtistDescriptionKey', 'K_ARTIST_DESC', 'v8'), ('ShowArtistSubscriberCountKey', 'K_ARTIST_SUBS', 'v5'),
                   ('ShowMonthlyListenersKey', 'K_ARTIST_MONTH', 'v7')]:
    rep(_p, '    sget-object %s, Lcom/metrolist/music/constants/PreferenceKeysKt;->%s:Landroidx/datastore/preferences/core/Preferences$Key;\n' % (_r, _k),
        '    sget-object %s, %s->%s:Landroidx/datastore/preferences/core/Preferences$Key;\n' % (_r, _N133, _f), tag='133-10 artist page %s ON' % _k)
s = rd(_p)
for _k, _r in [('K_ARTIST_DESC', 'v8'), ('K_ARTIST_SUBS', 'v5'), ('K_ARTIST_MONTH', 'v7')]:
    _i = s.index('%s->%s:' % (_N133, _k))
    assert 'sget-object v14, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;' in s[_i - 600:_i + 600] or 'invoke-static {%s, v14,' % _r in s[_i:_i + 400], ('133 artist default TRUE', _k)
_p = smali('com/metrolist/music/ui/screens/HomeScreenKt')
rep(_p, r'(    sget-object v14, )Lcom/metrolist/music/constants/PreferenceKeysKt;->RandomizeHomeOrderKey(:Landroidx/datastore/preferences/core/Preferences\$Key;\n' + _W133 +
        r'sget-object v1, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;\n)',
    r'\1' + _N133 + r'->K_HOME_RANDOM\2', regex=True, tag='133-10 home order not shuffled')

exec(open(os.path.join(B, 'patch134.py')).read())
