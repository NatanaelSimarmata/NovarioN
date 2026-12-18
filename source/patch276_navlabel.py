


_nv276 = 'java/com/novarion/app/nv/'
_h276 = open(os.path.join(B, _nv276 + 'Nv271NavLabel.java'), encoding='utf-8').read()
for _n276 in ['public static float sp(String text)', 'static float composeScreenDp(',
              'Nv157Set.density()', 'static float fallbackSp(', 'MIN_SP = 6f']:
    assert _n276 in _h276, '276 Nv271NavLabel missing ' + _n276

_p = smali('com/metrolist/music/ui/component/backdrop/catalog/components/LiquidBottomTabKt')
rep(_p,
    '    .line 117\n'
    '    .line 118\n'
    '    const/16 v7, 0x32\n\n'
    '    .line 119\n'
    '    .line 120\n'
    '    invoke-static {v7}, Landroidx/compose/foundation/shape/RoundedCornerShapeKt;->RoundedCornerShape(I)Landroidx/compose/foundation/shape/RoundedCornerShape;\n',
    '    .line 117\n'
    '    .line 118\n'
    '    const/16 v7, 0x19    # 276 clip tab 25%: label Perpustakaan tidak dipotong lengkung clip 50%\n\n'
    '    .line 119\n'
    '    .line 120\n'
    '    invoke-static {v7}, Landroidx/compose/foundation/shape/RoundedCornerShapeKt;->RoundedCornerShape(I)Landroidx/compose/foundation/shape/RoundedCornerShape;\n',
    tag='276 clip tab nav 25%')
