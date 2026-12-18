# NovarioN 1.20 vc24 (fix build after 1.20 vc23) — exec'd from the end of patch120.py

# Fix 2: our playlist / Favorit / Unduhan page is a NavHost destination ("nv120page"), so the mini player, sheets,
# dialogs and the Buat poster screen layer above it like on every other page. Not a top-level route.
p = smali('com/metrolist/music/MainActivity$$ExternalSyntheticLambda57')
_s = rd(p)
_rx = r'(    const-string v2, "obrolan"\n(?:.*\n){0,24}?    invoke-static/range \{v1 \.\. v9\}, Landroidx/sqlite/SQLite;->composable\$default\([^\n]*\n)'
assert len(re.findall(_rx, _s)) == 1, '124 nav route'
_ins = ('\n    new-instance v2, Lcom/novarion/app/nv/Nv120Pg$Host;\n\n'
        '    invoke-direct {v2, v10}, Lcom/novarion/app/nv/Nv120Pg$Host;-><init>(Landroidx/navigation/NavHostController;)V\n\n'
        '    new-instance v8, Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n\n'
        '    const/4 v14, 0x1\n\n'
        '    const v3, 0x4e563234\n\n'
        '    invoke-direct {v8, v14, v3, v2}, Landroidx/compose/runtime/internal/ComposableLambdaImpl;-><init>(ZILjava/lang/Object;)V\n\n'
        '    const-string v2, "nv120page"\n\n'
        '    const/4 v3, 0x0\n\n    const/4 v4, 0x0\n\n    const/4 v5, 0x0\n\n    const/4 v6, 0x0\n\n    const/4 v7, 0x0\n\n'
        '    const/16 v9, 0xfe\n\n'
        '    invoke-static/range {v1 .. v9}, Landroidx/sqlite/SQLite;->composable$default(Landroidx/navigation/NavGraphBuilder;Ljava/lang/String;Ljava/util/List;Lcom/metrolist/music/ui/screens/RecapStoryKt$$ExternalSyntheticLambda3;Lcom/metrolist/music/ui/screens/RecapStoryKt$$ExternalSyntheticLambda3;Lcom/metrolist/music/ui/screens/RecapStoryKt$$ExternalSyntheticLambda3;Lcom/metrolist/music/ui/screens/RecapStoryKt$$ExternalSyntheticLambda3;Landroidx/compose/runtime/internal/ComposableLambdaImpl;I)V\n')
wr(p, re.sub(_rx, lambda m: m.group(1) + _ins, _s))
LOG.append('OK 124-2 NavHost route "nv120page" (Nv120Pg.Host)')

# Fix 5: local cover files (file://…?v=mtime) decoded by Nv120Img instead of NvUtil's network fetcher
p = smali('com/novarion/app/nv/NvUtil')
prepend(p, 'static image(Landroid/widget/ImageView;Ljava/lang/String;I)V',
        '    invoke-static {p0, p1, p2}, Lcom/novarion/app/nv/Nv120Img;->file(Landroid/widget/ImageView;Ljava/lang/String;I)Z\n\n'
        '    move-result v0\n\n    if-eqz v0, :nv124_img\n\n    return-void\n\n    :nv124_img\n', tag='124-5 NvUtil.image local files')

# Fix 3: Lagu (Pustaka songs) — mood / genre / decade chips after Metrolist's chips, list filtered in place
p = smali('com/metrolist/music/ui/screens/library/LibrarySongsScreenKt$$ExternalSyntheticLambda9')
rep(p, '    invoke-static/range {v11 .. v19}, Lcom/metrolist/music/ui/component/ChipsRowKt;->ChipsRow-yrwZFoE(',
    '    invoke-static {v11, v12, v13}, Lcom/novarion/app/nv/Nv120Chips;->libList(Ljava/util/List;Ljava/lang/Object;Lkotlin/jvm/functions/Function1;)Ljava/util/List;\n\n'
    '    move-result-object v11\n\n'
    '    invoke-static {v12}, Lcom/novarion/app/nv/Nv120Chips;->libSel(Ljava/lang/Object;)Ljava/lang/Object;\n\n'
    '    move-result-object v12\n\n'
    '    invoke-static {v13}, Lcom/novarion/app/nv/Nv120Chips;->libClick(Lkotlin/jvm/functions/Function1;)Lkotlin/jvm/functions/Function1;\n\n'
    '    move-result-object v13\n\n'
    '    invoke-static/range {v11 .. v19}, Lcom/metrolist/music/ui/component/ChipsRowKt;->ChipsRow-yrwZFoE(', tag='124-3 Lagu chips')
p = smali('com/metrolist/music/ui/screens/library/LibrarySongsScreenKt')
rep(p, r'(    :cond_21\n(?:\s*\.line \d+\n|\s*\n)*)(    new-instance v2, Ljava/util/ArrayList;\n)',
    r'\1    invoke-static {v6}, Lcom/novarion/app/nv/Nv120Chips;->filterSongs(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object v6\n\n\2',
    regex=True, tag='124-3 Lagu filter')

# Fix 6: YouTube Music playlist pages (shared HeroHeader): cover starts below the status bar (no art text under the
# clock/icons), and the title is no longer pulled 72dp up over the cover art (drawn once, readable)
p = smali('com/metrolist/music/ui/component/HeroHeaderKt')
rep(p, r'(    move-object v9, v8\n(?:\s*\.line \d+\n|\s*\n)*)    move v8, v5\n', r'\1    const/4 v8, 0x0\n',
    regex=True, tag='124-6 hero cover below status bar')
rep(p, '    const/high16 v3, 0x42900000    # 72.0f\n', '    const/4 v3, 0x0\n', tag='124-6 hero title not over the cover')

# Fix 7: album / playlist ⋯ menus -> Nv120LM glass sheet (each feature once)
p = smali('com/metrolist/music/ui/menu/AlbumMenuKt')
prepend(p, 'public static final AlbumMenu(Lcom/metrolist/music/db/entities/Album;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V',
        '    move-object/from16 v0, p0\n\n    move-object/from16 v1, p1\n\n'
        '    invoke-static {v0, v1}, Lcom/novarion/app/nv/Nv120LM;->openAlbum(Ljava/lang/Object;Lkotlin/jvm/functions/Function0;)Z\n\n'
        '    move-result v0\n\n    if-eqz v0, :nv124_am\n\n    return-void\n\n    :nv124_am\n', tag='124-7 AlbumMenu')
p = smali('com/metrolist/music/ui/menu/YouTubeAlbumMenuKt')
prepend(p, 'public static final YouTubeAlbumMenu(Lcom/metrolist/innertube/models/AlbumItem;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V',
        '    move-object/from16 v0, p0\n\n    move-object/from16 v1, p1\n\n'
        '    invoke-static {v0, v1}, Lcom/novarion/app/nv/Nv120LM;->openYtAlbum(Ljava/lang/Object;Lkotlin/jvm/functions/Function0;)Z\n\n'
        '    move-result v0\n\n    if-eqz v0, :nv124_yam\n\n    return-void\n\n    :nv124_yam\n', tag='124-7 YouTubeAlbumMenu')
p = smali('com/metrolist/music/ui/menu/YouTubePlaylistMenuKt')
prepend(p, 'public static final YouTubePlaylistMenu(Lcom/metrolist/innertube/models/PlaylistItem;Ljava/util/List;Lkotlinx/coroutines/CoroutineScope;Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;II)V',
        '    move-object/from16 v0, p0\n\n    move-object/from16 v1, p1\n\n    move-object/from16 v2, p3\n\n'
        '    invoke-static {v0, v1, v2}, Lcom/novarion/app/nv/Nv120LM;->openYtPl(Ljava/lang/Object;Ljava/util/List;Lkotlin/jvm/functions/Function0;)Z\n\n'
        '    move-result v0\n\n    if-eqz v0, :nv124_ypm\n\n    return-void\n\n    :nv124_ypm\n', tag='124-7 YouTubePlaylistMenu')
LOG.append('OK 124 vc24 fixes applied')
exec(open(os.path.join(B, "patch121.py")).read())
