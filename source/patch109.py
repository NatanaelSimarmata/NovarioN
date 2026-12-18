# 1.09 (Nova 2026-12-05 20:17-22:29 WIB). exec'd from the end of patch108_more.py (shares rd/wr/rep/smali/prepend/replace_method/LOG).
_N9 = 'Lcom/novarion/app/nv/Nv109;'
_W = r'(?:\s*\.line \d+\n|\s*\n)*\s*'

def _in_method(path, sig, old, new, count=1, tag=''):
    s = rd(path)
    i, j = method_span(s, sig)
    body = s[i:j]
    n = body.count(old)
    assert n == count, f'{tag}: matched {n} != {count} in {path}'
    s = s[:i] + body.replace(old, new) + s[j:]
    wr(path, s)
    LOG.append(f'OK {tag} ({os.path.relpath(path, W)})')

# ================================================================ (1) stream timeout fix
p = smali('com/metrolist/music/playback/ExtractionGate')
rep(p, '    const-wide/16 v14, 0x4e20\n', '    const-wide/32 v14, 0xafc8\n', tag='109-1 resolve wait 20 s -> 45 s')

p = smali('com/metrolist/music/playback/PlaybackRecovery')
rep(p, r'(    const/4 v0, )0x4(\n' + _W + r'new-array v0, v0, \[J\n' + _W + r'fill-array-data v0, :array_1\n)',
    r'\g<1>0x6\2', regex=True, tag='109-1 SLOW_BACKOFF_MS size 6')
rep(p, '    .array-data 8\n        0x5dc\n        0xfa0\n        0x1f40\n        0x3a98\n    .end array-data\n',
    '    .array-data 8\n        0x5dc\n        0xbb8\n        0x1770\n        0x2710\n        0x3a98\n        0x4e20\n    .end array-data\n',
    tag='109-1 backoff 1.5/3/6/10/15/20 s')

p = smali('com/metrolist/music/playback/MusicService')
rep(p, r'(    :pswitch_5\n' + _W + r'invoke-virtual \{v11, v6\}, Lcom/metrolist/music/playback/PlaybackRecovery;->bump\(Ljava/lang/String;\)I\n' + _W +
       r'move-result v0\n' + _W + r')const/4 v7, 0x4(\n' + _W + r'if-gt v0, v7, :cond_19\n' + _W +
       r'new-instance v15, Lcom/metrolist/music/playback/PlaybackRecovery\$Decision;\n' + _W +
       r'add-int/lit8 v7, v0, -0x1\n' + _W + r')invoke-static \{v7, v4, v10\}, Lkotlin/io/CloseableKt;->coerceIn\(III\)I(\n' + _W +
       r'move-result v7\n' + _W + r'sget-object v9, Lcom/metrolist/music/playback/PlaybackRecovery;->SLOW_BACKOFF_MS:\[J\n' + _W +
       r'aget-wide v17, v9, v7\n' + _W + r'if-lt v0, v10, :cond_18\n' + _W + r')move/from16 v19, v5\n',
    r'\1const/4 v7, 0x6\2const/4 v9, 0x5\n\n    invoke-static {v7, v4, v9}, Lkotlin/io/CloseableKt;->coerceIn(III)I\3move/from16 v19, v4\n',
    regex=True, tag='109-1 NETWORK_SLOW: 6 retries, keep cached stream URL (freshStream=false)')

# ================================================================ (2) long-press on shuffle buttons
p = smali('com/metrolist/music/playback/queues/ListQueue$Companion')  # (hook already added in 1.08 -> Nv108.inOrder -> Nv109.orderedQueue)
p = smali('com/metrolist/music/playback/MusicService')
prepend(p, 'public final playQueue(Lcom/metrolist/music/playback/queues/Queue;ZZ[I)V',
        '    invoke-static/range {p0 .. p1}, %s->intercept(Ljava/lang/Object;Ljava/lang/Object;)Z\n\n    move-result v0\n\n'
        '    if-eqz v0, :nv109_go\n\n    return-void\n\n    :nv109_go\n' % _N9, tag='109-2 ordered choice keeps the playing song')

p = smali('com/metrolist/music/ui/component/HeroHeaderKt')
_HSIG = 'public static final HeroIconButton(IILandroidx/compose/runtime/Composer;Landroidx/compose/ui/Modifier;Ljava/lang/String;Lkotlin/jvm/functions/Function0;)V'
prepend(p, _HSIG, '    invoke-static/range {p0 .. p0}, %s->icon(I)V\n' % _N9, tag='109-2 HeroIconButton icon')
_in_method(p, _HSIG,
    'invoke-static/range {v8 .. v13}, Landroidx/compose/foundation/ImageKt;->clickable-oSLSa3U$default(Landroidx/compose/ui/Modifier;ZLjava/lang/String;Landroidx/compose/ui/semantics/Role;Lkotlin/jvm/functions/Function0;I)Landroidx/compose/ui/Modifier;',
    'invoke-static/range {v8 .. v13}, Lcom/novarion/app/nv/Nv109;->heroClick(Landroidx/compose/ui/Modifier;ZLjava/lang/String;Landroidx/compose/ui/semantics/Role;Lkotlin/jvm/functions/Function0;I)Landroidx/compose/ui/Modifier;',
    tag='109-2 list header shuffle button: long-press')

p = smali('com/metrolist/music/ui/component/HideOnScrollFABKt')
_FSIG = 'public static final NeutralFab(Lkotlin/jvm/functions/Function0;ILjava/lang/String;Landroidx/compose/ui/Modifier;ZZLandroidx/compose/runtime/Composer;II)V'
prepend(p, _FSIG, '    invoke-static/range {p0 .. p1}, %s->fab(Lkotlin/jvm/functions/Function0;I)V\n' % _N9, tag='109-2 FAB icon/action')
for _fn in ['SmallFloatingActionButton-X-z6DiA', 'FloatingActionButton-X-z6DiA']:
    s = rd(p)
    i, j = method_span(s, _FSIG)
    body = s[i:j]
    pat = r'(\n\s*invoke-static/range \{v8 \.\. v1[89]\}, Landroidx/compose/material3/CardKt;->' + re.escape(_fn) + r'\()'
    m = list(re.finditer(pat, body))
    assert len(m) == 1, (_fn, len(m))
    body = body[:m[0].start()] + ('\n    invoke-static/range {v16 .. v17}, %s->fabContent(Landroidx/compose/runtime/internal/ComposableLambdaImpl;Landroidx/compose/runtime/Composer;)Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n\n    move-result-object v16\n' % _N9) + body[m[0].start():]
    s = s[:i] + body + s[j:]
    wr(p, s)
    LOG.append('OK 109-2 FAB long-press layer (%s)' % _fn)

# ================================================================ removed rows: banned titles + empty groups not drawn
p = smali('com/novarion/app/nv/Nv102')
rep(p, '    invoke-static {v0}, Lcom/novarion/app/nv/Nv108;->moreBanned(Ljava/util/Set;)V\n',
    '    invoke-static {v0}, Lcom/novarion/app/nv/Nv108;->moreBanned(Ljava/util/Set;)V\n\n    invoke-static {v0}, Lcom/novarion/app/nv/Nv109;->moreBanned(Ljava/util/Set;)V\n',
    tag='109 banned titles')
rep(p, 'invoke-static/range {v0 .. v5}, Lcom/metrolist/music/ui/component/Material3SettingsGroupKt;->Material3SettingsGroup(Ljava/lang/String;Ljava/util/List;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;II)V',
    'invoke-static/range {v0 .. v5}, Lcom/novarion/app/nv/Nv109;->group(Ljava/lang/String;Ljava/util/List;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;II)V',
    tag='109 Nv102.group -> Nv109.group (lyrics mode, empty groups hidden)')
_G = 'Lcom/metrolist/music/ui/component/Material3SettingsGroupKt;->Material3SettingsGroup(Ljava/lang/String;Ljava/util/List;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;II)V'
for _rel in ['com/metrolist/music/ui/screens/settings/ContentSettingsKt', 'com/metrolist/music/ui/screens/settings/StorageSettingsKt']:
    p = smali(_rel); s = rd(p); n = s.count(_G)
    assert n >= 3, (_rel, n)
    s = s.replace(_G, 'Lcom/novarion/app/nv/Nv102;->group(Ljava/lang/String;Ljava/util/List;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;II)V')
    wr(p, s); LOG.append('OK 109 %s groups -> Nv102.group (%d)' % (_rel.split('/')[-1], n))

# ================================================================ (7) lyrics settings: hub navigation + screen titles
p = smali('com/metrolist/music/ui/screens/settings/SettingsHubKt')
prepend(p, 'public static final SettingsHubBody(Ljava/lang/String;Lkotlin/jvm/functions/Function1;Ljava/util/List;Lkotlin/jvm/functions/Function1;Landroidx/compose/runtime/internal/ComposableLambdaImpl;Landroidx/compose/runtime/Composer;I)V',
        '    invoke-static {p3}, %s->nav(Lkotlin/jvm/functions/Function1;)Lkotlin/jvm/functions/Function1;\n\n    move-result-object p3\n' % _N9,
        tag='109-7 hub navigation (Lirik dan terjemahan)')
for _rel, _lam, _fn in [('AppearanceSettingsKt', 'lambda$268630690', 'titleA'), ('ContentSettingsKt', 'lambda$1153676912', 'titleC'),
                        ('PlayerSettingsKt', 'lambda$52178506', 'titleP')]:
    p = smali('com/metrolist/music/ui/screens/settings/' + _rel)
    old = '    sget-object v2, Lcom/metrolist/music/ui/screens/settings/ComposableSingletons$%s;->%s:Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n' % (_rel, _lam)
    rep(p, old, old + '\n    invoke-static {v2}, %s->%s(Ljava/lang/Object;)Ljava/lang/Object;\n\n    move-result-object v2\n\n    check-cast v2, Lkotlin/jvm/functions/Function2;\n' % (_N9, _fn),
        tag='109-7 screen title ' + _rel)

# ================================================================ (16) song menu "Hapus dari cache" removed
p = smali('com/metrolist/music/ui/menu/SongMenuKt$$ExternalSyntheticLambda26')
rep(p, r'(sget-object v10, Lcom/metrolist/music/ui/menu/ComposableSingletons\$SongMenuKt;->lambda\$1526916347:Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n(?:[^\n]*\n){0,40}?\s*invoke-direct/range \{v8 \.\. v15\}, Lcom/metrolist/music/ui/component/Material3MenuItemData;-><init>[^\n]*\n' + _W + r')invoke-virtual \{v0, v8\}, Lkotlin/collections/builders/ListBuilder;->add\(Ljava/lang/Object;\)Z\n',
    r'\1nop\n', regex=True, tag='109-16 song menu: Hapus dari cache hidden')
rep(p, r'(sget-object v30, Lcom/metrolist/music/ui/menu/ComposableSingletons\$SelectionSongsMenuKt;->lambda\$-1336102868:Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n(?:[^\n]*\n){0,40}?\s*invoke-direct/range \{v28 \.\. v35\}, Lcom/metrolist/music/ui/component/Material3MenuItemData;-><init>[^\n]*\n' + _W + r'move-object/from16 v4, v28\n' + _W + r')invoke-virtual \{v0, v4\}, Lkotlin/collections/builders/ListBuilder;->add\(Ljava/lang/Object;\)Z\n',
    r'\1nop\n', regex=True, tag='109-16 song menu: Hapus dari cache hidden (2)')

# ================================================================ (16)(17) cache sizes forced: songs 30 MB, images 300 MB
p = smali('com/metrolist/music/DaggerApp_HiltComponents_SingletonC$SingletonCImpl$SwitchingProvider')
rep(p, r'(sget-object v2, Lcom/metrolist/music/constants/PreferenceKeysKt;->MaxSongCacheSizeKey:Landroidx/datastore/preferences/core/Preferences\$Key;\n' + _W +
       r'invoke-static \{v1, v2\}, Lcom/metrolist/music/utils/DataStoreKt;->get\(Landroidx/datastore/core/DataStore;Landroidx/datastore/preferences/core/Preferences\$Key;\)Ljava/lang/Object;\n' + _W +
       r'move-result-object v1\n' + _W + r'check-cast v1, Ljava/lang/Integer;\n)',
    r'\1\n    const/16 v1, 0x1e\n\n    invoke-static {v1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;\n\n    move-result-object v1\n',
    regex=True, tag='109-16 song cache max 30 MB (LRU evictor)')
for _rel in ['com/metrolist/music/App$newImageLoader$cacheSize$1$invokeSuspend$$inlined$map$1$2', 'com/metrolist/music/App$onCreate$1$invokeSuspend$$inlined$map$1$2']:
    p = smali(_rel)
    rep(p, r'(sget-object p2, Lcom/metrolist/music/constants/PreferenceKeysKt;->MaxImageCacheSizeKey:Landroidx/datastore/preferences/core/Preferences\$Key;\n' + _W +
           r'invoke-virtual \{p1, p2\}, Landroidx/datastore/preferences/core/MutablePreferences;->get\(Landroidx/datastore/preferences/core/Preferences\$Key;\)Ljava/lang/Object;\n' + _W +
           r'move-result-object p1\n' + _W + r'check-cast p1, Ljava/lang/Integer;\n)',
        r'\1\n    const/16 p1, 0x12c\n\n    invoke-static {p1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;\n\n    move-result-object p1\n',
        regex=True, tag='109-17 image cache max 300 MB ' + _rel.split('$')[1])

# ================================================================ (9) hub captions (all languages)
_CAPS = {
    '':       ('Theme, app icon, player', 'Lyrics display, sources, romanization, AI translation', 'Language, country, proxy', 'Downloads'),
    '-in':    ('Tema, ikon aplikasi, pemutar', 'Tampilan lirik, sumber, romanisasi, terjemahan AI', 'Bahasa, negara, proxy', 'Unduhan'),
    '-fr':    ('Thème, icône de l’appli, lecteur', 'Affichage des paroles, sources, romanisation, traduction IA', 'Langue, pays, proxy', 'Téléchargements'),
    '-hu':    ('Téma, alkalmazásikon, lejátszó', 'Dalszöveg megjelenítése, források, átírás, MI-fordítás', 'Nyelv, ország, proxy', 'Letöltések'),
    '-ja':    ('テーマ、アプリアイコン、プレーヤー', '歌詞の表示、ソース、ローマ字化、AI 翻訳', '言語、国、プロキシ', 'ダウンロード'),
    '-zh-rHK': ('主題、應用程式圖示、播放器', '歌詞顯示、來源、羅馬拼音、AI 翻譯', '語言、國家／地區、代理伺服器', '下載'),
}
for _suf, (_ap, _ai, _co, _st) in _CAPS.items():
    f = os.path.join(W, 'res', 'values' + _suf, 'strings.xml')
    s = rd(f); o = s
    for _name, _val in [('hub_cap_appearance', _ap), ('hub_cap_ai', _ai), ('hub_cap_content', _co), ('hub_cap_storage', _st)]:
        s2 = re.sub(r'<string name="%s">[^<]*</string>' % _name, '<string name="%s">%s</string>' % (_name, _val), s)
        assert s2 != s or ('<string name="%s">%s</string>' % (_name, _val)) in s, (_suf, _name)
        s = s2
    assert 'Dynamic Island' not in re.search(r'<string name="hub_cap_appearance">[^<]*</string>', s).group(0)
    wr(f, s); LOG.append('OK 109-9 hub captions values%s' % _suf)

# ================================================================ (19) NovarioN Waves: 7 styles (Nv109W) + landscape placement
p = smali('com/novarion/app/nv/NvVis$Edge')
prepend(p, 'protected onDraw(Landroid/graphics/Canvas;)V',
        '    invoke-static/range {p0 .. p1}, Lcom/novarion/app/nv/Nv109W;->draw(Landroid/view/View;Landroid/graphics/Canvas;)Z\n\n    move-result v0\n\n'
        '    if-eqz v0, :nv109w_go\n\n    return-void\n\n    :nv109w_go\n', tag='109-19 Edge.onDraw -> Nv109W.draw (styles 1-6)')

# ---- 1.10 additions
exec(open(os.path.join(B, "patch110.py")).read())
