# NovarioN 1.05 patcher, part 2 (exec'd at the end of patch105.py; shares its helpers/state)
import shutil as _sh

# ---------------------------------------------------------------- T1 widgets: Cosmos + Kristal
p = smali('com/metrolist/music/widget/NovarionWidgetRenderer')
prepend(p, 'public static build(Landroid/content/Context;Lcom/metrolist/music/widget/NovarionWidgetConfig;Lcom/metrolist/music/widget/NovarionWidgetState;IIZ)Landroid/widget/RemoteViews;',
        '    invoke-static/range {p0 .. p5}, Lcom/novarion/app/nv/Nv105Widget;->build(Landroid/content/Context;Ljava/lang/Object;Lcom/metrolist/music/widget/NovarionWidgetState;IIZ)Landroid/widget/RemoteViews;\n'
        '    move-result-object v0\n'
        '    if-eqz v0, :nv105_old\n'
        '    return-object v0\n'
        '    :nv105_old\n', tag='T1 widget renderer -> Nv105Widget')
WMAP = {'info': 'wide', 'square': 'square', 'strip': 'strip', 'tall': 'tall', 'tiny': 'tiny'}
for xn, lay in WMAP.items():
    xp = os.path.join(W, 'res/xml/novarion_widget_%s.xml' % xn)
    rep(xp, r'android:initialLayout="@layout/aw_[a-z]+"', 'android:initialLayout="@layout/nv105_init_%s"' % lay, regex=True, tag='T1 initialLayout ' + xn)

# ---------------------------------------------------------------- T7 Smart Downloads entry in Library
p = smali('com/metrolist/music/ui/screens/library/LibraryMixScreenKt$$ExternalSyntheticLambda6')
grid_hdr = '    invoke-virtual {v6, v5, v7, v13, v3}, Landroidx/compose/foundation/lazy/grid/LazyGridIntervalContent;->item(Ljava/lang/Object;Lkotlin/jvm/functions/Function1;Ljava/lang/Integer;Landroidx/compose/runtime/internal/ComposableLambdaImpl;)V\n'
rep(p, grid_hdr, grid_hdr +
    '\n    const-string v5, "nv_smart_dl"\n'
    '    sget-object v3, Lcom/novarion/app/nv/Nv105Dl;->LIB:Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n'
    '    invoke-virtual {v6, v5, v7, v13, v3}, Landroidx/compose/foundation/lazy/grid/LazyGridIntervalContent;->item(Ljava/lang/Object;Lkotlin/jvm/functions/Function1;Ljava/lang/Integer;Landroidx/compose/runtime/internal/ComposableLambdaImpl;)V\n',
    tag='T7 Library grid: Smart Downloads row')
list_hdr = '    invoke-virtual {v6, v5, v8, v3}, Landroidx/compose/foundation/lazy/LazyListIntervalContent;->item(Ljava/lang/Object;Ljava/lang/Object;Lkotlin/jvm/functions/Function3;)V\n'
rep(p, list_hdr, list_hdr +
    '\n    const-string v5, "nv_smart_dl"\n'
    '    sget-object v3, Lcom/novarion/app/nv/Nv105Dl;->LIB:Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n'
    '    invoke-virtual {v6, v5, v8, v3}, Landroidx/compose/foundation/lazy/LazyListIntervalContent;->item(Ljava/lang/Object;Ljava/lang/Object;Lkotlin/jvm/functions/Function3;)V\n',
    tag='T7 Library list: Smart Downloads row')
p = smali('com/novarion/app/nv/NvAuto')
prepend(p, 'static sync()V', '    invoke-static {}, Lcom/novarion/app/nv/Nv105Dl;->sync()V\n    return-void\n', tag='T7 NvAuto.sync -> Nv105Dl.sync')

# ---------------------------------------------------------------- T8 Theme screen + scheme
p = smali('com/metrolist/music/ui/screens/settings/ThemeScreenKt$$ExternalSyntheticLambda7')
replace_method(p, 'public final invoke(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;',
    '    .locals 1\n'
    '    move-object v0, p2\n'
    '    check-cast v0, Landroidx/compose/runtime/Composer;\n'
    '    invoke-static {v0}, Lcom/novarion/app/nv/Nv105Theme;->content(Landroidx/compose/runtime/Composer;)V\n'
    '    sget-object v0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;\n'
    '    return-object v0\n', tag='T8 Theme screen -> 7 modes + 7 palettes')
p = smali('com/novarion/app/nv/NvTheme')
prepend(p, 'public static adjust(Landroidx/compose/material3/ColorScheme;)Landroidx/compose/material3/ColorScheme;',
    '    invoke-static/range {p0 .. p0}, Lcom/novarion/app/nv/Nv105Theme;->adjust(Landroidx/compose/material3/ColorScheme;)Landroidx/compose/material3/ColorScheme;\n'
    '    move-result-object v0\n'
    '    if-eqz v0, :nv105_keep\n'
    '    return-object v0\n'
    '    :nv105_keep\n', tag='T8 NvTheme.adjust -> Nv105Theme.adjust')

# ---------------------------------------------------------------- T4 Welcome screen
p = smali('com/metrolist/music/ui/component/WelcomeScreenKt')
replace_method(p, 'public static final WelcomeScreen(Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V',
    '    .locals 0\n'
    '    invoke-static {p0, p1, p2}, Lcom/novarion/app/nv/Nv105Welcome;->content(Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;)V\n'
    '    return-void\n', tag='T4 WelcomeScreen -> cream/dark-red')

# ---------------------------------------------------------------- T5 Home follows content country
p = smali('com/metrolist/innertube/pages/HomePage')
rep(p, '    iput-object p2, p0, Lcom/metrolist/innertube/pages/HomePage;->sections:Ljava/util/List;\n',
    '    invoke-static {p2}, Lcom/novarion/app/nv/Nv105Home;->sections(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object p2\n\n'
    '    iput-object p2, p0, Lcom/metrolist/innertube/pages/HomePage;->sections:Ljava/util/List;\n', tag='T5 HomePage sections filter')
p = smali('com/metrolist/music/viewmodels/HomeViewModel')
for fld, reg in [('communityPlaylists', 'v8'), ('dailyDiscover', 'v5')]:
    rep(p, ('    iget-object p0, p0, Lcom/metrolist/music/viewmodels/HomeViewModel;->%s:Lkotlinx/coroutines/flow/StateFlowImpl;\n' % fld),
        ('    invoke-static {p1}, Lcom/novarion/app/nv/Nv105Home;->filterList(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object p1\n\n'
         '    iget-object p0, p0, Lcom/metrolist/music/viewmodels/HomeViewModel;->%s:Lkotlinx/coroutines/flow/StateFlowImpl;\n' % fld),
        tag='T5 HomeViewModel %s filter' % fld)

# ---------------------------------------------------------------- T10 free song recognition + lyrics search
p = smali('com/metrolist/music/ui/screens/recognition/RecognitionScreenKt')
replace_method(p, 'public static final NoMatchState(Ljava/lang/String;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V',
    '    .locals 0\n'
    '    invoke-static {p0, p1, p2}, Lcom/novarion/app/nv/Nv105Lyrics;->noMatch(Ljava/lang/String;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;)V\n'
    '    return-void\n', tag='T10 NoMatch -> sing the lyrics')
p = smali('com/metrolist/music/viewmodels/OnlineSearchViewModel')
rep(p, '    iput-object p1, p0, Lcom/metrolist/music/viewmodels/OnlineSearchViewModel;->query:Ljava/lang/String;\n',
    '    iput-object p1, p0, Lcom/metrolist/music/viewmodels/OnlineSearchViewModel;->query:Ljava/lang/String;\n\n'
    '    invoke-static {p1}, Lcom/novarion/app/nv/Nv105Lyrics;->setQuery(Ljava/lang/String;)V\n', tag='T10 search query -> lyrics')
p = smali('com/metrolist/music/ui/screens/search/OnlineSearchResultKt$$ExternalSyntheticLambda3')
s = rd(p)
i = s.index('    :pswitch_0\n')
anchor = '    check-cast v1, Landroidx/compose/foundation/lazy/LazyListIntervalContent;'
a = s.index(anchor, i)
g = s.index('    invoke-virtual {v1}, Ljava/lang/Object;->getClass()Ljava/lang/Class;\n', a)
assert g - a < 200, 'lambda3 layout changed'
g2 = g + len('    invoke-virtual {v1}, Ljava/lang/Object;->getClass()Ljava/lang/Class;\n')
ins = ('\n    const-string v9, "nv_lyrics"\n'
       '    sget-object v10, Lcom/novarion/app/nv/Nv105Lyrics;->SECTION:Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n'
       '    invoke-virtual {v1, v9, v9, v10}, Landroidx/compose/foundation/lazy/LazyListIntervalContent;->item(Ljava/lang/Object;Ljava/lang/Object;Lkotlin/jvm/functions/Function3;)V\n')
wr(p, s[:g2] + ins + s[g2:]); LOG.append('OK T10 search results: Songs matching lyrics section')

mp = os.path.join(W, 'AndroidManifest.xml')
m = rd(mp)
if 'android.speech.RecognitionService' not in m:
    if '<queries>' in m:
        rep(mp, '<queries>', '<queries>\n        <intent>\n            <action android:name="android.speech.RecognitionService"/>\n        </intent>', tag='T10 manifest queries')
    else:
        rep(mp, '    <application', '    <queries>\n        <intent>\n            <action android:name="android.speech.RecognitionService"/>\n        </intent>\n    </queries>\n    <application', tag='T10 manifest queries (new)')

# ---------------------------------------------------------------- assets + resources
for src, dst in [('assets_add', 'assets'), ('res_add', 'res')]:
    S = os.path.join(B, src)
    for root, dirs, files in os.walk(S):
        for fn in files:
            rel = os.path.relpath(os.path.join(root, fn), S)
            d = os.path.join(W, dst, rel)
            os.makedirs(os.path.dirname(d), exist_ok=True)
            _sh.copyfile(os.path.join(root, fn), d)
            LOG.append('ADD %s/%s' % (dst, rel))

# build 2
exec(open(os.path.join(B, "patch105_part3.py")).read())
