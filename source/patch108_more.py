# 1.08 additions (Nova 16:53-17:38). exec'd from the end of patch107_tampilan.py (shares rd/wr/rep/smali/prepend/replace_method/LOG).
# (i)  play in order: ListQueue.Companion.shuffled() returns an in-order queue right after the Play FAB was tapped
# (j)  HideOnScrollFAB: lists whose FAB only had shuffle (nothing was drawn) now show a big Play FAB + small Shuffle FAB
# (k)  Settings hub: "Privasi dan riwayat" tile removed
# (l)  Nv102.banned(): + titles of rows removed in 1.08 (Auto-download on like)
# (m)  Bahasa dan konten: Content language row removed; App language row moved to the top (its old group hidden)
# (n)  Tentang: "Periksa pembaruan" row removed
# (o)  automatic update check at app start disabled (no background check, no update dialog)

_NV = 'Lcom/novarion/app/nv/Nv108;'

# ---- (i)
p = smali('com/metrolist/music/playback/queues/ListQueue$Companion')
prepend(p, 'public final shuffled(Ljava/lang/String;Ljava/util/List;Lkotlin/random/Random;)Lcom/metrolist/music/playback/queues/ListQueue;',
        '    invoke-static {p1, p2}, %s->inOrder(Ljava/lang/String;Ljava/util/List;)Lcom/metrolist/music/playback/queues/ListQueue;\n\n'
        '    move-result-object v0\n\n    if-eqz v0, :nv108_go\n\n    return-object v0\n\n    :nv108_go\n' % _NV,
        tag='108 play in order: ListQueue.shuffled hook')

# ---- (j)
p = smali('com/metrolist/music/ui/component/HideOnScrollFABKt')
rep(p, r'(    if-eqz v5, :cond_1d\n(?:\s*\.line \d+\n)*\s*)if-nez v0, :cond_1d\n',
    r'\1goto :cond_1d\n', regex=True, tag='108 FAB: shuffle-only lists are drawn')
rep(p, r'(    move-object v2, v7\n(?:\s*\.line \d+\n)*\s*move v4, v8\n(?:\s*\.line \d+\n)*)(\s*invoke-direct/range \{v0 \.\. v6\}, Lcom/metrolist/music/ui/component/HideOnScrollFABKt\$\$ExternalSyntheticLambda3;)',
    r'\1\n    if-nez v1, :nv108_keep\n\n'
    r'    invoke-static {v6}, Lcom/novarion/app/nv/Nv108;->isShuffleIcon(I)Z\n\n    move-result v18\n\n    if-eqz v18, :nv108_keep\n\n'
    r'    move-object v2, v5\n\n    const/4 v3, 0x1\n\n'
    r'    invoke-static {v5}, Lcom/novarion/app/nv/Nv108;->wrap(Lkotlin/jvm/functions/Function0;)Lkotlin/jvm/functions/Function0;\n\n'
    r'    move-result-object v5\n\n    const v6, 0x7f070220\n\n    :nv108_keep\n\2',
    regex=True, tag='108 FAB: Play (in order) + small Shuffle')
rep(p, r'(HideOnScrollFABKt\$\$ExternalSyntheticLambda3;-><init>\(Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;ZZLkotlin/jvm/functions/Function0;I\)V\n(?:\s*\.line \d+\n)*\s*)move-object/from16 v18, v2\n',
    r'\1move-object/from16 v18, v7\n', regex=True, tag='108 FAB: restart block keeps original random action')

# ---- (k)
p = smali('com/metrolist/music/ui/screens/settings/SettingsHubKt')
prepend(p, 'public static final SettingsHubBody(Ljava/lang/String;Lkotlin/jvm/functions/Function1;Ljava/util/List;Lkotlin/jvm/functions/Function1;Landroidx/compose/runtime/internal/ComposableLambdaImpl;Landroidx/compose/runtime/Composer;I)V',
        '    invoke-static {p2}, %s->hubTiles(Ljava/util/List;)Ljava/util/List;\n\n    move-result-object p2\n' % _NV,
        tag='108 hub: drop Privasi dan riwayat tile')

# ---- (l)
p = smali('com/novarion/app/nv/Nv102')
rep(p, r'(\n    :cond_2\n)(\s*sput-object v0, Lcom/novarion/app/nv/Nv102;->banned:Ljava/util/Set;\n)',
    r'\1    invoke-static {v0}, Lcom/novarion/app/nv/Nv108;->moreBanned(Ljava/util/Set;)V\n\n\2',
    regex=True, tag='108 banned: + Auto-download on like')

# ---- (m)
p = smali('com/metrolist/music/ui/screens/settings/ContentSettingsKt')
_W = r'(?:\s*\.line \d+\n)*\s*'
rep(p, r'(    new-instance v3, Lcom/metrolist/music/ui/screens/settings/AlarmSettingsKt\$\$ExternalSyntheticLambda6;\n' + _W +
       r')move-object/from16 v4, v152\n' + _W + r'const/4 v6, 0x3\n(' + _W +
       r'invoke-direct \{v3, v4, v6\}, Lcom/metrolist/music/ui/screens/settings/AlarmSettingsKt\$\$ExternalSyntheticLambda6;-><init>\(Ljava/lang/String;B\)V\n' + _W +
       r'const v4, 0x244a985e\n' + _W +
       r'invoke-static \{v4, v3, v5\}, Landroidx/compose/runtime/internal/Expect_jvmKt;->rememberComposableLambda\(ILkotlin/Function;Landroidx/compose/runtime/Composer;\)Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n' + _W +
       r'move-result-object v18\n' + _W + r')move-object/from16 v3, v153\n',
    r'\1move-object/from16 v4, v151\n\n    const/4 v6, 0x5\n\2move-object/from16 v3, v149\n',
    regex=True, tag='108 content: first row = App language (description + dialog state)')
rep(p, r'(    new-instance v6, Lcom/metrolist/music/ui/screens/settings/ContentSettingsKt\$\$ExternalSyntheticLambda1;\n' + _W +
       r')(invoke-direct \{v6, v3, v9\}, Lcom/metrolist/music/ui/screens/settings/ContentSettingsKt\$\$ExternalSyntheticLambda1;-><init>\(Landroidx/compose/runtime/MutableState;B\)V\n)' +
       r'(' + _W + r'invoke-virtual \{v5, v6\}, Landroidx/compose/runtime/GapComposer;->updateRememberedValue\(Ljava/lang/Object;\)V\n' + _W +
       r':cond_59\n' + _W + r'move-object/from16 v22, v6\n' + _W + r'check-cast v22, Lkotlin/jvm/functions/Function0;\n' + _W +
       r'new-instance v14, Lcom/metrolist/music/ui/component/Material3SettingsItem;\n' + _W +
       r'sget-object v16, Lcom/metrolist/music/ui/screens/settings/ComposableSingletons\$ContentSettingsKt;)->lambda\$270365276:',
    r'\1const/16 v9, 0xb\n\n    \2\n    const/4 v9, 0x6\n\3->lambda$1596118304:',
    regex=True, tag='108 content: first row = App language (click + title)')
rep(p, r'(    invoke-static/range \{v16 \.\. v16\}, Lokhttp3/HttpUrl\$Companion;->listOf\(Ljava/lang/Object;\)Ljava/util/List;\n' + _W +
       r'move-result-object v3\n' + _W + r'const/4 v4, 0x0\n' + _W + r'const/16 v7, 0xc\n' + _W +
       r')invoke-static/range \{v2 \.\. v7\}, Lcom/metrolist/music/ui/component/Material3SettingsGroupKt;->Material3SettingsGroup\(',
    r'\1invoke-static/range {v2 .. v7}, Lcom/novarion/app/nv/Nv102;->noGroup(',
    regex=True, tag='108 content: old App language group hidden')

# ---- (n)
p = smali('com/metrolist/music/ui/screens/settings/AboutScreenKt')
rep(p, r'(    const/high16 v26, 0x41400000    # 12\.0f\n' + _W +
       r')invoke-static/range \{v2 \.\. v7\}, Lcom/metrolist/music/ui/component/Material3SettingsGroupKt;->Material3SettingsGroup\(',
    r'\1invoke-static/range {v2 .. v7}, Lcom/novarion/app/nv/Nv102;->noGroup(',
    regex=True, tag='108 about: Periksa pembaruan row hidden')

# ---- (o)
p = smali('com/metrolist/music/MainActivity$MetrolistApp$2$1')
replace_method(p, 'public final invokeSuspend(Ljava/lang/Object;)Ljava/lang/Object;',
               '    .locals 0\n\n    sget-object p0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;\n\n    return-object p0',
               tag='108 no automatic update check at start')

# ---- 1.09 additions
exec(open(os.path.join(B, "patch109.py")).read())
