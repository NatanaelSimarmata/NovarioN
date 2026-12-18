# NovarioN 1.23 r14 worker G "nowplaying" (Nova 2026-12-13 17:45: move the player header
# "Now Playing / <queue source>" to the exact top-centre of the screen, marked box in
# tasks/r14-nowplaying-center.jpg).
# exec'd from patch137.py LAST (globals: smali, rd, wr, LOG, os, re).
# Idempotent: already-centred file = logged no-op. Assert-checked anchor counts.
#
# Where the header lives (NOTES-165-nowplaying.md): the original Compose
# ThumbnailKt.ThumbnailHeader(queueTitle, albumTitle, color, modifier, onArtwork, ...),
# called from both ThumbnailItem branches (Audio + Video views; the Vinyl view is the
# Nv145PlView native overlay, which has no such header). Layout today:
#   Row(Modifier.fillMaxWidth().padding(start=20, top=8, end=12, bottom=12),
#       Arrangement.Start, CenterVertically) {
#       Column(Modifier.weight(1f), Arrangement.Top, Alignment.Start) {
#           MicroLabel("Now Playing" / "Listening Together" / "Hosting Listen Together")
#           if (queueTitle/album not blank) Text(title, basicMarquee, italic, titleLarge)
#       }
#       CastButton(...)   // stub in this build: emits nothing, 0 width
#   }
# The cast button Nova sees top-right is the native Nv149CastUi overlay
# (36dp, 16dp from the right edge, top inset+8 in Audio/Video), not this CastButton.
# There is no tap/clickable on the header, so nothing to preserve there.
#
# Fix (constant/field swaps only, no new Compose node, no nv call at all, so the qa162
# pre-skip rule is untouched; every edit sits in the execute branch, after shouldExecute):
#   1) Row padding start 20 -> 56 and end 12 -> 56 (top 8 / bottom 12 unchanged), so the
#      weight(1f) Column box is [56, W-56] and its centre is the exact screen centre.
#      56 = 16 margin + 36 overlay cast button + 4 clearance, mirrored on the left, so a
#      long queue title marquees inside the centred box and never slides under the cast
#      button. (End/bottom shared register v15, so end gets its own const in v3, which is
#      dead there: it held the album-title fallback, already consumed into v16, and is
#      reloaded with const/4 v3, 0x0 right after the Column measure policy is built.)
#   2) Column horizontalAlignment Alignment.Start -> Alignment.CenterHorizontally, so
#      MicroLabel and the queue-title Text centre inside that box. Short titles wrap and
#      sit dead centre; long titles fill the box and marquee as before.
# No Java change, no new permission, no duplicate header anywhere.

_p165np = smali('com/metrolist/music/ui/player/ThumbnailKt')
_s165np = rd(_p165np)
_i165np = _s165np.index('.method public static final ThumbnailHeader-T042LqI(')
_j165np = _s165np.index('\n.end method', _i165np)
_b165np = _s165np[_i165np:_j165np]

_ctr165np = 'Alignment$Companion;->CenterHorizontally'
if _b165np.count(_ctr165np) == 1 and 'const/high16 v5, 0x42600000' in _b165np:
    LOG.append('OK 165-nowplaying ThumbnailHeader already centred (idempotent no-op)')
else:
    # all anchors must be unique inside ThumbnailHeader and in the execute branch
    _skip165np = _b165np.index('GapComposer;->shouldExecute(IZ)Z')
    for _a165np in ['const/high16 v5, 0x41a00000    # 20.0f',
                    'invoke-static {v14, v5, v12, v15, v15}, Landroidx/compose/foundation/layout/OffsetKt;->padding-qDBjuR0(Landroidx/compose/ui/Modifier;FFFF)Landroidx/compose/ui/Modifier;',
                    'sget-object v1, Landroidx/compose/ui/Alignment$Companion;->Start:Landroidx/compose/ui/BiasAlignment$Horizontal;']:
        assert _b165np.count(_a165np) == 1, \
            '165-nowplaying anchor x%d: %s' % (_b165np.count(_a165np), _a165np[:70])
        assert _b165np.index(_a165np) > _skip165np, \
            '165-nowplaying anchor before skip decision: %s' % _a165np[:70]
    # 1) symmetric 56dp side padding (exact centre + cast-button clearance)
    _b165np = _b165np.replace('const/high16 v5, 0x41a00000    # 20.0f',
                              'const/high16 v5, 0x42600000    # 56.0f (r14: header centred, was start=20)')
    _b165np = _b165np.replace(
        'invoke-static {v14, v5, v12, v15, v15}, Landroidx/compose/foundation/layout/OffsetKt;->padding-qDBjuR0(Landroidx/compose/ui/Modifier;FFFF)Landroidx/compose/ui/Modifier;',
        'const/high16 v3, 0x42600000    # 56.0f (r14: end padding, was 12 in shared v15)\n\n'
        '    invoke-static {v14, v5, v12, v3, v15}, Landroidx/compose/foundation/layout/OffsetKt;->padding-qDBjuR0(Landroidx/compose/ui/Modifier;FFFF)Landroidx/compose/ui/Modifier;')
    # 2) centre the two header lines inside the column
    _b165np = _b165np.replace(
        'sget-object v1, Landroidx/compose/ui/Alignment$Companion;->Start:Landroidx/compose/ui/BiasAlignment$Horizontal;',
        'sget-object v1, Landroidx/compose/ui/Alignment$Companion;->CenterHorizontally:Landroidx/compose/ui/BiasAlignment$Horizontal;    # r14: header centred (was Start)')
    assert _b165np.count(_ctr165np) == 1 and _b165np.count('0x42600000') == 2
    wr(_p165np, _s165np[:_i165np] + _b165np + _s165np[_j165np:])
    LOG.append('OK 165-nowplaying ThumbnailHeader: padding 56/8/56/12 + Column CenterHorizontally (exact top-centre)')
LOG.append('OK 165-nowplaying done')
