


p = smali('com/metrolist/music/ui/screens/recognition/RecognitionScreenKt')
assert rd(p).count('.method public static final RecognitionScreen(Landroidx/navigation/NavHostController;ZLandroidx/compose/runtime/Composer;I)V') == 1, '146-rc RecognitionScreen sig'
replace_method(p, 'public static final RecognitionScreen(Landroidx/navigation/NavHostController;ZLandroidx/compose/runtime/Composer;I)V',
    '    .locals 0\n'
    '    invoke-static {p0, p1, p2}, Lcom/novarion/app/nv/Nv146Rc;->screen(Landroidx/navigation/NavHostController;ZLandroidx/compose/runtime/Composer;)V\n'
    '    return-void\n', tag='146-rc RecognitionScreen -> Nv146Rc.screen')

p = smali('com/metrolist/music/ui/screens/search/OnlineSearchResultKt$$ExternalSyntheticLambda3')
_anc = '    const-string v9, "nv_lyrics"\n'
assert rd(p).count(_anc) == 1, '146-rc nv_lyrics anchor'
rep(p, _anc,
    '    const-string v9, "nv146_rc_chips"\n'
    '    sget-object v10, Lcom/novarion/app/nv/Nv146Rc;->CHIPS:Landroidx/compose/runtime/internal/ComposableLambdaImpl;\n'
    '    invoke-virtual {v1, v9, v9, v10}, Landroidx/compose/foundation/lazy/LazyListIntervalContent;->item(Ljava/lang/Object;Ljava/lang/Object;Lkotlin/jvm/functions/Function3;)V\n\n'
    + _anc, tag='146-rc results: Pilihan pencarian suara chips item')
LOG.append('OK 146-rc done')
