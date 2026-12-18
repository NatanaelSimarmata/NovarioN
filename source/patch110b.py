# NovarioN 1.10 smali hooks for items 1 and 4-7 — exec'd at the end of patch110.py (same globals).
# Item 1 (Waves picker cards / Sound Wave / subtitle) lives entirely in Java (Nv109W.pick -> Nv110W.show; Nv109W.draw style 0),
# already reached through the 1.09 hooks.

# ================================================================ (6) theme backgrounds: colour modes get the welcome art
p = smali('com/novarion/app/nv/NvBg')
prepend(p, 'static apply(Landroid/app/Activity;)V',
        '    invoke-static {p0}, Lcom/novarion/app/nv/Nv110Bg;->apply(Landroid/app/Activity;)Z\n\n    move-result v0\n\n'
        '    if-eqz v0, :nv110bg_go\n\n    return-void\n\n    :nv110bg_go\n', tag='110-6 NvBg.apply -> Nv110Bg art for colour modes')

# ================================================================ (7) new flame designs
p = smali('com/metrolist/music/utils/FlameArt')
prepend(p, 'public static draw(Landroid/graphics/Canvas;FFLcom/metrolist/music/utils/StreakTier;ZF)V',
        '    invoke-static/range {p0 .. p5}, Lcom/novarion/app/nv/Nv110Flame;->draw(Landroid/graphics/Canvas;FFLcom/metrolist/music/utils/StreakTier;ZF)Z\n\n'
        '    move-result v0\n\n    if-eqz v0, :nv110fl_go\n\n    return-void\n\n    :nv110fl_go\n', tag='110-7 FlameArt.draw -> Nv110Flame')

# ================================================================ (5) Tentang redesign
p = smali('com/metrolist/music/ui/screens/settings/AboutScreenKt')
replace_method(p, 'public static final AboutScreen(Landroidx/navigation/NavHostController;Landroidx/compose/runtime/Composer;I)V',
        '    .locals 0\n\n    invoke-static {p0, p1, p2}, Lcom/novarion/app/nv/Nv110About;->screen(Landroidx/navigation/NavHostController;Landroidx/compose/runtime/Composer;I)V\n\n    return-void',
        tag='110-5 AboutScreen -> Nv110About.screen')

# ================================================================ (4) Pustaka dashboard + chip row removed
p = smali('androidx/compose/animation/CrossfadeKt$$ExternalSyntheticLambda3')
rep(p, '    invoke-static/range {v6 .. v11}, Lcom/metrolist/music/ui/screens/library/LibraryMixScreenKt;->LibraryMixScreen(Landroidx/navigation/NavHostController;Lcom/metrolist/music/constants/LibraryViewType;Lkotlin/jvm/functions/Function1;Lcom/metrolist/music/viewmodels/LibraryMixViewModel;Landroidx/compose/runtime/Composer;I)V\n',
       '    invoke-static {v6, v10}, Lcom/novarion/app/nv/Nv110Lib;->dash(Landroidx/navigation/NavHostController;Landroidx/compose/runtime/Composer;)V\n',
       tag='110-4 LIBRARY view -> Nv110Lib.dash')
p = smali('com/metrolist/music/ui/screens/library/LibraryEditorialKt')
replace_method(p, 'public static final LibraryTabsFromScope(Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V',
        '    .locals 0\n\n    invoke-static {p1}, Lcom/novarion/app/nv/Nv110Lib;->tabs(Landroidx/compose/runtime/Composer;)V\n\n    return-void',
        tag='110-4 LibraryTabsFromScope -> Nv110Lib.tabs (back header, no chip row)')

# 1.11
exec(open(os.path.join(B, "patch111.py")).read())
