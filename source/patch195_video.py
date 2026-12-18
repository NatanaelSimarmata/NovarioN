# NovarioN 1.15 patch195: Video utuh/bergerak (Nova foto 12:56 + 12:36).
# Compose clipToBounds (VideoModeSurface + VideoModeBackdrop) and the rounded
# clip on the ThumbnailItem box sliced the scaled TextureView at ~38% of the
# screen. Route them through Nv145Pl.clip195 (PUBLIC): portrait = no clip,
# landscape = original clip. Value hooks only, no Compose group change.
_NV195 = 'Lcom/novarion/app/nv/Nv145Pl;'

_p195 = smali('com/metrolist/music/video/VideoModeUiKt')
_s195 = rd(_p195)
assert 'clip195' not in _s195, '195 VideoModeUiKt already patched'
_a195 = 'invoke-static {v6}, Landroidx/compose/ui/draw/ClipKt;->clipToBounds(Landroidx/compose/ui/Modifier;)Landroidx/compose/ui/Modifier;'
assert _s195.count(_a195) == 1, '195 Backdrop clipToBounds anchor x%d' % _s195.count(_a195)
_s195 = _s195.replace(_a195,
    'invoke-static {v6}, ' + _NV195 + '->clip195(Landroidx/compose/ui/Modifier;)Landroidx/compose/ui/Modifier;')
_a195 = 'invoke-static {p2}, Landroidx/compose/ui/draw/ClipKt;->clipToBounds(Landroidx/compose/ui/Modifier;)Landroidx/compose/ui/Modifier;'
assert _s195.count(_a195) == 1, '195 Surface clipToBounds anchor x%d' % _s195.count(_a195)
_s195 = _s195.replace(_a195,
    'invoke-static {p2}, ' + _NV195 + '->clip195(Landroidx/compose/ui/Modifier;)Landroidx/compose/ui/Modifier;')
wr(_p195, _s195)
LOG.append('OK 195 VideoModeUiKt clipToBounds x2 -> clip195 (portrait no clip)')

_p195 = smali('com/metrolist/music/ui/player/ThumbnailKt')
_s195 = rd(_p195)
assert 'clip195' not in _s195, '195 ThumbnailKt already patched'
# ThumbnailItem rounded clips (glass + plain branches): both clip the box
# that contains VideoModeSurface.
for _r195 in ('v0, v13', 'v0, v3'):
    _a195 = ('invoke-static {' + _r195 + '}, Landroidx/compose/ui/draw/ClipKt;->clip'
             '(Landroidx/compose/ui/Modifier;Landroidx/compose/ui/graphics/Shape;)Landroidx/compose/ui/Modifier;')
    assert _s195.count(_a195) == 1, '195 Thumbnail clip {%s} anchor x%d' % (_r195, _s195.count(_a195))
    _s195 = _s195.replace(_a195,
        'invoke-static {' + _r195 + '}, ' + _NV195 + '->clip195'
        '(Landroidx/compose/ui/Modifier;Landroidx/compose/ui/graphics/Shape;)Landroidx/compose/ui/Modifier;')
wr(_p195, _s195)
LOG.append('OK 195 ThumbnailKt rounded clip x2 -> clip195 (portrait no clip)')
