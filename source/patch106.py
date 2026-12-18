# NovarioN 1.06 patches (exec'd at the end of patch105_part3.py; uses rd/wr/rep/smali/W/LOG from patch105.py)
import glob as _g

# ---------------------------------------------------------------- (1) app language drives NvCtx.lang() (NovarioN hl + texts)
p = smali('com/novarion/app/nv/NvCtx')
rep(p, '.method public static lang()Ljava/lang/String;\n    .locals 4\n',
    '.method public static lang()Ljava/lang/String;\n    .locals 4\n\n'
    '    invoke-static {}, Lcom/novarion/app/nv/Nv106;->lang()Ljava/lang/String;\n\n    move-result-object v0\n\n'
    '    if-eqz v0, :nv106_lang_skip\n\n    return-object v0\n\n    :nv106_lang_skip\n', tag='106-1 NvCtx.lang -> app language')
# (3) Explore requests run with a thread-local market override
rep(p, '.method public static gl()Ljava/lang/String;\n    .locals 4\n',
    '.method public static gl()Ljava/lang/String;\n    .locals 4\n\n'
    '    invoke-static {}, Lcom/novarion/app/nv/Nv106;->glOverride()Ljava/lang/String;\n\n    move-result-object v0\n\n'
    '    if-eqz v0, :nv106_gl_skip\n\n    return-object v0\n\n    :nv106_gl_skip\n', tag='106-3 NvCtx.gl override hook')

# (1) YouTube's own responses (InnerTube hl): always the app language, never the device locale / content-language pref
p = smali('com/metrolist/music/utils/NovarionLocale')
rep(p, '.method public static resolveLanguage(Ljava/lang/String;Ljava/util/Locale;)Ljava/lang/String;\n    .locals 3\n',
    '.method public static resolveLanguage(Ljava/lang/String;Ljava/util/Locale;)Ljava/lang/String;\n    .locals 3\n\n    const/4 p0, 0x0\n',
    tag='106-1 InnerTube hl = app language')

# ---------------------------------------------------------------- (3) Explore = global
n_gl = n_net = 0
for f in sorted(_g.glob(os.path.join(W, 'smali*', 'com/novarion/app/nv/NvDiscover*.smali'))):
    s = rd(f); o = s
    c = s.count('Lcom/novarion/app/nv/NvCtx;->gl()Ljava/lang/String;')
    s = s.replace('Lcom/novarion/app/nv/NvCtx;->gl()Ljava/lang/String;', 'Lcom/novarion/app/nv/Nv106;->exploreGl()Ljava/lang/String;')
    n_gl += c
    for m in ['browse(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Lorg/json/JSONObject;',
              'browseHl(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Lorg/json/JSONObject;',
              'searchPlaylists(Ljava/lang/String;Z)Ljava/util/List;',
              'searchSongs(Ljava/lang/String;)Ljava/util/List;',
              'tracks(Ljava/lang/String;)Ljava/util/List;']:
        k = 'Lcom/novarion/app/nv/NvYtm;->' + m
        n_net += s.count(k)
        s = s.replace(k, 'Lcom/novarion/app/nv/Nv106;->' + m)
    if s != o: wr(f, s)
assert n_gl == 7 and n_net == 10, (n_gl, n_net)
p = smali('com/novarion/app/nv/NvDiscover')
rep(p, '    const-string v0, "charts"\n', '    const-string v0, "charts106"\n', tag='106-3 new charts cache key')
rep(p, '    const-string v1, "trending"\n', '    const-string v1, "trending106"\n', tag='106-3 new trending cache key')
LOG.append('OK 106-3 Explore global: %d gl calls -> exploreGl, %d network calls -> Nv106 wrappers' % (n_gl, n_net))

# ---------------------------------------------------------------- (6) Theme: drop Shaded effect + Font cards
p = smali('com/metrolist/music/ui/screens/settings/ThemeScreenKt')
s = rd(p)
a = len(re.findall(r'    invoke-static \{v\d+, v\d+, v\d+\}, Lcom/metrolist/music/ui/screens/settings/CoverShadeCardKt;->CoverShadeCard\(Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I\)V\n', s))
b = len(re.findall(r'    invoke-static \{v\d+, v\d+, v\d+\}, Lcom/metrolist/music/ui/screens/settings/FontSettingsCardKt;->FontSettingsCard\(Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I\)V\n', s))
assert a == 2 and b == 2, (a, b)
s = re.sub(r'    invoke-static \{v\d+, v\d+, v\d+\}, Lcom/metrolist/music/ui/screens/settings/CoverShadeCardKt;->CoverShadeCard\(Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I\)V\n', '', s)
s = re.sub(r'    invoke-static \{v\d+, v\d+, v\d+\}, Lcom/metrolist/music/ui/screens/settings/FontSettingsCardKt;->FontSettingsCard\(Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I\)V\n', '', s)
wr(p, s); LOG.append('OK 106-6 Theme screen: Shaded effect + Font cards removed')

# ---------------------------------------------------------------- (7) Backup & restore: drop "Sync with NovarioN PC" row
p = smali('com/novarion/app/nv/Nv103')
rep(p, '    const/4 v4, 0x6\n\n    invoke-interface {v1, v4}, Ljava/util/List;->get(I)Ljava/lang/Object;\n\n    move-result-object v4\n\n    invoke-virtual {v3, v4}, Ljava/util/ArrayList;->add(Ljava/lang/Object;)Z\n',
    '', tag='106-7 Backup group: item 6 (Sync with NovarioN PC) not added')

# ---------------------------------------------------------------- version texts 1.04 -> 1.06 (About, updater, Firebase, dev)
nv = 0
for rel in ['com/novarion/app/nv/NvDev', 'com/novarion/app/nv/NvFb', 'com/novarion/app/upd/NvUpdate',
            'com/metrolist/music/ui/screens/settings/AboutScreenKt', 'com/metrolist/music/ui/screens/settings/AboutScreenKt$AboutScreen$1$2$1$1']:
    f = smali(rel); s = rd(f)
    c = s.count('"1.04"') + s.count('"NovarioN/1.04"')
    s = s.replace('"1.04"', '"1.16"').replace('"NovarioN/1.04"', '"NovarioN/1.16"')
    nv += c; wr(f, s)
assert nv == 10, nv
LOG.append('OK 106 version texts -> 1.14 (%d)' % nv)

# ================================================================ (8) Explore search: "YouTube | Spotify" (official Spotify Web API), local search -> Library
# tab label: search_source_device -> "Spotify" in every language
ns = 0
for f in sorted(_g.glob(os.path.join(W, 'res', 'values*', 'strings.xml'))):
    s = rd(f); o = s
    s = re.sub(r'<string name="search_source_device">[^<]*</string>', '<string name="search_source_device">Spotify</string>', s)
    if s != o: wr(f, s); ns += 1
assert ns == 6, ns
LOG.append('OK 106-8 tab label Device -> Spotify (%d languages files)' % ns)

p = smali('com/metrolist/music/ui/menu/PlayerMenuKt$$ExternalSyntheticLambda46')
rep(p, 'Lcom/metrolist/music/ui/component/SearchSourceSwitchKt;->SearchSourceSwitch(Ljava/util/List;ILkotlin/jvm/functions/Function1;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V',
    'Lcom/novarion/app/nv/Nv106Sp;->sourceSwitch(Ljava/util/List;ILkotlin/jvm/functions/Function1;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V',
    tag='106-8 search tabs hidden in library mode')
rep(p, r'(check-cast v1, Lcom/metrolist/music/constants/SearchSource;\n(?:\s*\.line \d+\n|\s*\n)*)    invoke-virtual \{v1\}, Ljava/lang/Enum;->ordinal\(\)I',
    r'\1    invoke-static {v1, v11}, Lcom/novarion/app/nv/Nv106Sp;->mode(Ljava/lang/Enum;Landroidx/compose/runtime/Composer;)I',
    regex=True, tag='106-8 search source -> library mode aware')
rep(p, 'Lcom/metrolist/music/ui/screens/search/LocalSearchScreenKt;->LocalSearchScreen(Ljava/lang/String;Lkotlin/jvm/functions/Function0;ZLcom/metrolist/music/viewmodels/LocalSearchViewModel;Landroidx/compose/runtime/Composer;I)V',
    'Lcom/novarion/app/nv/Nv106Sp;->content(Ljava/lang/String;Lkotlin/jvm/functions/Function0;ZLjava/lang/Object;Landroidx/compose/runtime/Composer;I)V',
    tag='106-8 second tab -> Spotify (library mode: local search)')

p = smali('com/metrolist/music/ui/screens/search/SearchScreenKt')
prepend(p, 'public static final SearchScreen$handleSearch(Landroidx/compose/ui/focus/FocusOwner;Lcom/metrolist/music/playback/PlayerConnection;Landroidx/navigation/NavHostController;Lkotlinx/coroutines/CoroutineScope;Landroidx/compose/runtime/MutableState;Lcom/metrolist/music/db/MusicDatabase;Ljava/lang/String;)V',
    '    invoke-static {p2}, Lcom/novarion/app/nv/Nv106Sp;->nav(Ljava/lang/Object;)V\n'
    '    invoke-static {p6}, Lcom/novarion/app/nv/Nv106Sp;->onSubmit(Ljava/lang/String;)Z\n'
    '    move-result v0\n'
    '    if-eqz v0, :nv106_sp_go\n'
    '    return-void\n'
    '    :nv106_sp_go\n', tag='106-8 keyboard search on Spotify tab')

p = smali('com/metrolist/music/MainActivity')
prepend(p, 'public static handleRecognitionIntent(Landroid/content/Intent;Landroidx/navigation/NavHostController;)V',
    '    invoke-static {p1}, Lcom/novarion/app/nv/Nv106Sp;->nav(Ljava/lang/Object;)V\n', tag='106-8 remember NavHostController')

p = smali('com/metrolist/music/ui/screens/settings/SpotifySettingsKt')
rep(p, r'(    move-object/from16 v10, v24\n(?:\s*\.line \d+\n|\s*\n)*)(    invoke-virtual \{v10, v0\}, Landroidx/compose/runtime/GapComposer;->end\(Z\)V\n)',
    r'\1    invoke-static {v10}, Lcom/novarion/app/nv/Nv106Sp;->keyCard(Landroidx/compose/runtime/Composer;)V\n\n\2',
    regex=True, tag='106-8 Settings > Spotify: search key card')

p = smali('com/metrolist/music/ui/screens/library/LibraryMixScreenKt$$ExternalSyntheticLambda6')
g_old = ('    const-string v5, "nv_smart_dl"\n'
         '    sget-object v3, Lcom/novarion/app/nv/Nv105Dl;->LIB:Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n'
         '    invoke-virtual {v6, v5, v7, v13, v3}, Landroidx/compose/foundation/lazy/grid/LazyGridIntervalContent;->item(Ljava/lang/Object;Lkotlin/jvm/functions/Function1;Ljava/lang/Integer;Landroidx/compose/runtime/internal/ComposableLambdaImpl;)V\n')
rep(p, g_old, g_old.replace('nv_smart_dl', 'nv_lib_search').replace('Nv105Dl;->LIB', 'Nv106Sp;->LIB') + g_old, tag='106-8 Library grid: search row')
l_old = ('    const-string v5, "nv_smart_dl"\n'
         '    sget-object v3, Lcom/novarion/app/nv/Nv105Dl;->LIB:Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n'
         '    invoke-virtual {v6, v5, v8, v3}, Landroidx/compose/foundation/lazy/LazyListIntervalContent;->item(Ljava/lang/Object;Ljava/lang/Object;Lkotlin/jvm/functions/Function3;)V\n')
rep(p, l_old, l_old.replace('nv_smart_dl', 'nv_lib_search').replace('Nv105Dl;->LIB', 'Nv106Sp;->LIB') + l_old, tag='106-8 Library list: search row')

# ---------------------------------------------------------------- (2b, Nova 14:02) gallery background = SHARP (no blur); bundled default stays blurred (asset)
p = smali('com/novarion/app/nv/NvBg')
# drop the 1/12 downscale + 3x boxBlur; keep full-resolution rotated bitmap in p1 (v2=w, v3=h)
rep(p, r'    \.line 145\n    div-int/lit8 v2, v2, 0xc\n[\s\S]*?    invoke-static \{p1, v5\}, Lcom/novarion/app/nv/NvBg;->boxBlur\(Landroid/graphics/Bitmap;I\)V\n\n    invoke-static \{p1, v5\}, Lcom/novarion/app/nv/NvBg;->boxBlur\(Landroid/graphics/Bitmap;I\)V\n\n    invoke-static \{p1, v5\}, Lcom/novarion/app/nv/NvBg;->boxBlur\(Landroid/graphics/Bitmap;I\)V\n\n    const/high16 v5, 0x44340000    # 720\.0f\n',
    '    const/high16 v5, 0x44870000    # 1080.0f\n', regex=True, tag='106-2b gallery bg: no blur, 1080 wide')
rep(p, '    const/16 v3, 0x2d0\n', '    const/16 v3, 0x438\n', tag='106-2b gallery bg width 1080')
rep(p, r'(    invoke-static \{p1, v3, v2, v1\}, Landroid/graphics/Bitmap;->createScaledBitmap\(Landroid/graphics/Bitmap;IIZ\)Landroid/graphics/Bitmap;\n\n    move-result-object v2\n)\n    \.line 152\n    invoke-virtual \{p1\}, Landroid/graphics/Bitmap;->recycle\(\)V\n\n    \.line 153\n    sget-object p1, Landroid/graphics/Bitmap\$Config;->ARGB_8888:Landroid/graphics/Bitmap\$Config;\n\n    invoke-virtual \{v2, p1, v1\}, Landroid/graphics/Bitmap;->copy\(Landroid/graphics/Bitmap\$Config;Z\)Landroid/graphics/Bitmap;\n\n    move-result-object p1\n\n    \.line 154\n    invoke-virtual \{v2\}, Landroid/graphics/Bitmap;->recycle\(\)V\n',
    r'\1\n    sget-object v6, Landroid/graphics/Bitmap$Config;->ARGB_8888:Landroid/graphics/Bitmap$Config;\n\n    invoke-virtual {v2, v6, v1}, Landroid/graphics/Bitmap;->copy(Landroid/graphics/Bitmap$Config;Z)Landroid/graphics/Bitmap;\n\n    move-result-object v6\n\n    if-eq v2, p1, :nv106_bg_same\n\n    invoke-virtual {v2}, Landroid/graphics/Bitmap;->recycle()V\n\n    :nv106_bg_same\n    invoke-virtual {p1}, Landroid/graphics/Bitmap;->recycle()V\n\n    move-object p1, v6\n',
    regex=True, tag='106-2b gallery bg: safe scale/copy/recycle')
exec(open(os.path.join(B, "patch107_tampilan.py")).read())
