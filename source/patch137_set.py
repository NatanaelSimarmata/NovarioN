# 1.00 vc37 task 1: Pengaturan Opsi C — hub shelf -> Nv137Hub.shelf (one AndroidView, same signature)
_p = smali('com/metrolist/music/ui/screens/settings/SettingsHubKt')
_old = 'invoke-static {p2, p3, v2, v4, p5}, Lcom/metrolist/music/ui/screens/settings/SettingsHubKt;->SettingsShelf(Ljava/util/List;Lkotlin/jvm/functions/Function1;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V'
_new = 'invoke-static {p2, p3, v2, v4, p5}, Lcom/novarion/app/nv/Nv137Hub;->shelf(Ljava/util/List;Lkotlin/jvm/functions/Function1;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V'
rep(_p, _old, _new, tag='137-1 Pengaturan hub: grid 8 tiles (Nv137Hub.shelf)')
