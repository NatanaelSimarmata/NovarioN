


_p165np = smali('com/metrolist/music/ui/player/ThumbnailKt')
_s165np = rd(_p165np)
_i165np = _s165np.index('.method public static final ThumbnailHeader-T042LqI(')
_j165np = _s165np.index('\n.end method', _i165np)
_b165np = _s165np[_i165np:_j165np]

_ctr165np = 'Alignment$Companion;->CenterHorizontally'
if _b165np.count(_ctr165np) == 1 and 'const/high16 v5, 0x42600000' in _b165np:
    LOG.append('OK 165-nowplaying ThumbnailHeader already centred (idempotent no-op)')
else:

    _skip165np = _b165np.index('GapComposer;->shouldExecute(IZ)Z')
    for _a165np in ['const/high16 v5, 0x41a00000    # 20.0f',
                    'invoke-static {v14, v5, v12, v15, v15}, Landroidx/compose/foundation/layout/OffsetKt;->padding-qDBjuR0(Landroidx/compose/ui/Modifier;FFFF)Landroidx/compose/ui/Modifier;',
                    'sget-object v1, Landroidx/compose/ui/Alignment$Companion;->Start:Landroidx/compose/ui/BiasAlignment$Horizontal;']:
        assert _b165np.count(_a165np) == 1, \
            '165-nowplaying anchor x%d: %s' % (_b165np.count(_a165np), _a165np[:70])
        assert _b165np.index(_a165np) > _skip165np, \
            '165-nowplaying anchor before skip decision: %s' % _a165np[:70]

    _b165np = _b165np.replace('const/high16 v5, 0x41a00000    # 20.0f',
                              'const/high16 v5, 0x42600000    # 56.0f (r14: header centred, was start=20)')
    _b165np = _b165np.replace(
        'invoke-static {v14, v5, v12, v15, v15}, Landroidx/compose/foundation/layout/OffsetKt;->padding-qDBjuR0(Landroidx/compose/ui/Modifier;FFFF)Landroidx/compose/ui/Modifier;',
        'const/high16 v3, 0x42600000    # 56.0f (r14: end padding, was 12 in shared v15)\n\n'
        '    invoke-static {v14, v5, v12, v3, v15}, Landroidx/compose/foundation/layout/OffsetKt;->padding-qDBjuR0(Landroidx/compose/ui/Modifier;FFFF)Landroidx/compose/ui/Modifier;')

    _b165np = _b165np.replace(
        'sget-object v1, Landroidx/compose/ui/Alignment$Companion;->Start:Landroidx/compose/ui/BiasAlignment$Horizontal;',
        'sget-object v1, Landroidx/compose/ui/Alignment$Companion;->CenterHorizontally:Landroidx/compose/ui/BiasAlignment$Horizontal;    # r14: header centred (was Start)')
    assert _b165np.count(_ctr165np) == 1 and _b165np.count('0x42600000') == 2
    wr(_p165np, _s165np[:_i165np] + _b165np + _s165np[_j165np:])
    LOG.append('OK 165-nowplaying ThumbnailHeader: padding 56/8/56/12 + Column CenterHorizontally (exact top-centre)')
LOG.append('OK 165-nowplaying done')
