# NovarioN 1.11 smali hooks — exec'd at the end of patch110b.py (same globals: smali, rd, wr, rep, prepend, LOG, W).
# Items: 1 contrast (text/icons vs the surface they sit on), 3 parallax tab hook + gallery drawable,
#        4 Home floating mic/shuffle removed + collapsed title hidden on art/gallery backgrounds (also fixes item 2 old "Pustaka" title).
# Item 2 colours/padding and item 5 art live in Java (Nv110Lib, Nv110Bg, Nv111) + assets_add/nv105/bg111_*.webp.
import re as _re

_N111 = 'Lcom/novarion/app/nv/Nv111;'
_CS = 'Landroidx/compose/material3/ColorScheme;'


def _recolor(rel, sig, field, hook, expect, tag):
    """Inside one method: iget-wide vA, vB, ColorScheme;->field:J  ->  Nv111.hook(ColorScheme) into vA."""
    path = smali(rel)
    s = rd(path)
    i, j = method_span(s, sig)
    body = s[i:j]
    pat = _re.compile(r'^(\s*)iget-wide (\w+), (\w+), ' + _re.escape(_CS) + '->' + field + r':J$', _re.M)
    n = len(pat.findall(body))
    assert n == expect, f'{tag}: {n} != {expect} ({field} in {sig[:60]})'
    body = pat.sub(lambda m: f'{m.group(1)}invoke-static/range {{{m.group(3)} .. {m.group(3)}}}, {_N111}->{hook}({_CS})J\n\n{m.group(1)}move-result-wide {m.group(2)}', body)
    wr(path, s[:i] + body + s[j:])
    LOG.append(f'OK {tag} x{n} ({os.path.relpath(path, W)})')


# ================================================================ (1) contrast
M3 = 'com/metrolist/music/ui/component/Material3SettingsGroupKt'
ROW = 'public static final Material3SettingsItemRow(Lcom/metrolist/music/ui/component/Material3SettingsItem;Landroidx/compose/runtime/Composer;I)V'
GRP = 'public static final Material3SettingsGroup(Ljava/lang/String;Ljava/util/List;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;II)V'
_recolor(M3, ROW, 'onSurface', 'onCard', 3, '111-1 settings row title/icon -> onCard')
_recolor(M3, ROW, 'onSurfaceVariant', 'onCardV', 2, '111-1 settings row description -> onCardV')
_recolor(M3, ROW, 'outline', 'onCardO', 1, '111-1 settings row chevron -> onCardO')
_recolor(M3, GRP, 'onSurfaceVariant', 'onPageV', 1, '111-1 settings group label (on page) -> onPageV')

AK = 'com/metrolist/music/ui/component/AccountKitKt'
_recolor(AK, 'public static final AccountTile(Lcom/metrolist/music/ui/component/AccountTileState;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V',
         'onSurface', 'onCard', 1, '111-1 account tile title -> onCard')
_recolor(AK, 'public static final AccountTile(Lcom/metrolist/music/ui/component/AccountTileState;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V',
         'onSurfaceVariant', 'onCardV', 1, '111-1 account tile description -> onCardV')
_recolor(AK, 'public static final AccountTilesSection(Ljava/util/List;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V',
         'onSurfaceVariant', 'onPageV', 1, '111-1 "Akun" label (on page) -> onPageV')
_recolor(AK, 'public static final AccountCard(Ljava/lang/String;Ljava/lang/String;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V',
         'onSurface', 'onCard', 1, '111-1 account card title -> onCard')
_recolor(AK, 'public static final AccountCard(Ljava/lang/String;Ljava/lang/String;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V',
         'onSurfaceVariant', 'onCardV', 1, '111-1 account card description -> onCardV')

# bottom nav bar: labels / icons on the bar contrast with the bar
NAV = 'com/metrolist/music/ui/component/AppNavigationKt'
INV3 = 'public final invoke(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;'
_recolor(NAV + '$$ExternalSyntheticLambda38', INV3, 'onSurface', 'onCard', 8, '111-1 nav bar items -> onCard')
_recolor(NAV + '$$ExternalSyntheticLambda23', INV3, 'onSurface', 'onCard', 2, '111-1 nav bar (liquid) items -> onCard')
_recolor(NAV + '$$ExternalSyntheticLambda6', INV3, 'onSurface', 'onCard', 3, '111-1 nav rail items -> onCard')
_recolor(NAV, 'public static final LiquidTabsBar-w1UEO1U(Ljava/util/List;ILkotlin/jvm/functions/Function2;Lcom/metrolist/music/ui/component/backdrop/backdrops/LayerBackdrop;ZLkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;JFLcom/metrolist/music/ui/component/LensMode;Landroidx/compose/runtime/Composer;I)V',
         'onSurface', 'onCard', 1, '111-1 LiquidTabsBar -> onCard')
_recolor(NAV, 'public static final FoldedNavPill-jb-40ds(Lcom/metrolist/music/ui/screens/Screens;Lcom/metrolist/music/ui/component/backdrop/backdrops/LayerBackdrop;JFZLkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Lcom/metrolist/music/ui/component/LensMode;Landroidx/compose/runtime/Composer;I)V',
         'onSurface', 'onCard', 1, '111-1 folded nav pill -> onCard')

# ================================================================ (3) parallax: tab index from the nav bars, gallery drawable
p = smali(NAV)
prepend(p, 'public static final PillNavBar(Ljava/util/List;ILcom/metrolist/music/ui/component/LensController;Lkotlin/jvm/functions/Function2;ZZLkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V',
        '    invoke-static/range {p0 .. p1}, ' + _N111 + '->tab(Ljava/util/List;I)V\n', tag='111-3 PillNavBar -> Nv111.tab')
prepend(p, 'public static final LiquidTabsBar-w1UEO1U(Ljava/util/List;ILkotlin/jvm/functions/Function2;Lcom/metrolist/music/ui/component/backdrop/backdrops/LayerBackdrop;ZLkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;JFLcom/metrolist/music/ui/component/LensMode;Landroidx/compose/runtime/Composer;I)V',
        '    invoke-static/range {p0 .. p1}, ' + _N111 + '->tab(Ljava/util/List;I)V\n', tag='111-3 LiquidTabsBar -> Nv111.tab')
prepend(p, 'public static final AppNavigationRail(Ljava/util/List;Ljava/lang/String;Lkotlin/jvm/functions/Function2;Landroidx/compose/ui/Modifier;ZLkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V',
        '    invoke-static/range {p0 .. p1}, ' + _N111 + '->rail(Ljava/util/List;Ljava/lang/String;)V\n', tag='111-3 AppNavigationRail -> Nv111.rail')
p = smali('com/novarion/app/nv/NvBg')
rep(p, '    new-instance v1, Lcom/novarion/app/nv/NvBg$Crop;\n\n    invoke-direct {v1, v0}, Lcom/novarion/app/nv/NvBg$Crop;-><init>(Landroid/graphics/Bitmap;)V\n',
       '    invoke-static {v0}, ' + _N111 + '->gallery(Landroid/graphics/Bitmap;)Landroid/graphics/drawable/Drawable;\n\n    move-result-object v1\n',
       tag='111-3 gallery background -> Nv111.gallery (oversized, sliding)')

# ================================================================ (4) Home: floating mic + shuffle buttons removed
p = smali('com/metrolist/music/ui/screens/HomeScreenKt$$ExternalSyntheticLambda10')
rep(p, r'^\s*invoke-static/range \{v5 \.\. v15\}, Lcom/metrolist/music/ui/component/HideOnScrollFABKt;->HideOnScrollFAB\(.*\)V$\n',
       '', regex=True, count=1, tag='111-4 Home HideOnScrollFAB (mic + shuffle) removed')

# ================================================================ (4)+(2) collapsed top title hidden on art / gallery backgrounds
p = smali('com/metrolist/music/ui/component/LargeTitleKt$$ExternalSyntheticLambda0')
rep(p, '    :cond_4\n    invoke-interface {v1, v3}, Landroidx/compose/ui/graphics/GraphicsLayerScope;->setAlpha(F)V\n',
       '    :cond_4\n    invoke-static {v3, v2}, ' + _N111 + '->titleAlpha(FZ)F\n\n    move-result v3\n\n    invoke-interface {v1, v3}, Landroidx/compose/ui/graphics/GraphicsLayerScope;->setAlpha(F)V\n',
       tag='111-4 collapsed title alpha -> Nv111.titleAlpha')

# 1.12
exec(open(os.path.join(B, "patch112.py")).read())
