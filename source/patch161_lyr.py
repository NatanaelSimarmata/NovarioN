


_p161 = smali('com/metrolist/music/ui/menu/LyricsMenuKt$$ExternalSyntheticLambda25')
_s161 = rd(_p161)
if 'Nv161Lyr' in _s161:
    LOG.append('OK 161-lyr lyrics sheet panel pill already patched (idempotent skip)')
else:
    _ins161 = '    invoke-static {v2}, Lcom/novarion/app/nv/Nv161Lyr;->panel(Landroidx/compose/runtime/Composer;)V\n\n'
    _grp161 = '    invoke-static {v0, v5, v2, v5, v4}, Lcom/novarion/app/nv/Nv151Ly;->group(Ljava/util/List;ILandroidx/compose/runtime/Composer;II)V  # 1.22 ly task 6\n'
    _orig161 = '    invoke-static {v0, v5, v2, v5, v4}, Lcom/metrolist/music/ui/component/MenuKt;->Material3MenuGroup(Ljava/util/List;ILandroidx/compose/runtime/Composer;II)V\n'
    if _grp161 in _s161:
        rep(_p161, _grp161, _ins161 + _grp161,
            tag='161-lyr lyrics sheet -> Nv161Lyr.panel pill above settings group')
    elif _orig161 in _s161:
        rep(_p161, _orig161, _ins161 + _orig161,
            tag='161-lyr lyrics sheet -> Nv161Lyr.panel pill above settings group (pre-151 anchor)')
    else:
        raise AssertionError('161-lyr anchor not found in LyricsMenuKt$$ExternalSyntheticLambda25')

LOG.append('OK 161-lyr done')
