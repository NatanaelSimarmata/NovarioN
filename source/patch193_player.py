# NovarioN 1.15 patch193: structural old-player removal (portrait) + sharp
# Video + NvCtx return root-cause. Registered at END of patch137.py.
# All nv targets are PUBLIC (access_check): Nv145Pl.portraitOldHidden/oldBg193/
# oldAlpha193/picAlpha193/resume(Activity), NvCtx.init (already public).
# No Compose group is added/removed: Lambda26 returns Unit BEFORE touching
# the composer (no skipToGroupEnd); the rest are value hooks on existing
# registers. Thumbnail (video surface/controller/Cast header composition)
# and Queue (Nv145Pl.sheets hook + queue sheet) stay fully composed;
# MiniPlayerKt and landscape are untouched.
_NV193 = 'Lcom/novarion/app/nv/Nv145Pl;'

def _m193(path, head):
    s = rd(path)
    assert s.count(head) == 1, '193 head x%d %s' % (s.count(head), head[:70])
    i = s.index(head)
    j = s.index('\n.end method', i)
    return s, i, j, s[i:j]

def _sub193(body, old, new, tag, n=1):
    assert body.count(old) == n, '193 anchor %s x%d' % (tag, body.count(old))
    return body.replace(old, new)

# ---- A/B: MainActivity.onResume -> NvCtx.init(this) + Nv145Pl.resume(this)
# (onResume method itself was added by patch158_pip; Share return is
# onResume-only, so this restores NvCtx.act + arms the 15 s guard.)
_p193 = smali('com/metrolist/music/MainActivity')
_s193 = rd(_p193)
_a193 = ('    invoke-super {p0}, Lcom/metrolist/music/Hilt_MainActivity;->onResume()V\n\n'
         '    invoke-static {p0}, Lcom/novarion/app/nv/Nv158Pip;->onResume(Landroid/app/Activity;)V\n')
assert _s193.count(_a193) == 1, '193 MainActivity.onResume anchor x%d' % _s193.count(_a193)
_s193 = _s193.replace(_a193,
    '    invoke-super {p0}, Lcom/metrolist/music/Hilt_MainActivity;->onResume()V\n\n'
    '    invoke-static {p0}, Lcom/novarion/app/nv/NvCtx;->init(Landroid/content/Context;)V\n\n'
    '    invoke-static {p0}, ' + _NV193 + '->resume(Landroid/app/Activity;)V\n\n'
    '    invoke-static {p0}, Lcom/novarion/app/nv/Nv158Pip;->onResume(Landroid/app/Activity;)V\n')
wr(_p193, _s193)
LOG.append('OK 193 MainActivity.onResume: NvCtx.init(this) + Nv145Pl.resume(this) arm')

# ---- C: old controls Lambda26 gate at invoke head, before composer
_p193 = smali('com/metrolist/music/ui/player/PlayerKt$$ExternalSyntheticLambda26')
_s193, _i193, _j193, _b193 = _m193(_p193,
    '.method public final invoke(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;\n')
assert 'portraitOldHidden' not in _b193, '193 Lambda26 already gated'
_b193 = _sub193(_b193, '    .locals 75\n',
    '    .locals 75\n\n'
    '    invoke-static {}, ' + _NV193 + '->portraitOldHidden()Z\n\n'
    '    move-result v0\n\n'
    '    if-eqz v0, :nv193_old_go\n\n'
    '    sget-object v0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;\n\n'
    '    return-object v0\n\n'
    '    :nv193_old_go\n', 'Lambda26 gate')
wr(_p193, _s193[:_i193] + _b193 + _s193[_j193:])
LOG.append('OK 193 Lambda26 portrait gate (return Unit before composer, landscape intact)')

# ---- C: PlayerCoverBackground colour -> transparent in portrait
# (after patch149_pfx bg() hook on the same wide register pair v2/v3)
_p193 = smali('com/metrolist/music/ui/player/PlayerKt')
_s193, _i193, _j193, _b193 = _m193(_p193,
    '.method public static final PlayerCoverBackground-3IgeMak(IJLandroidx/compose/runtime/Composer;Ljava/lang/String;Lkotlin/jvm/functions/Function0;Z)V\n')
_b193 = _sub193(_b193,
    '    invoke-static {v2, v3}, Lcom/novarion/app/nv/Nv149Pfx;->bg(J)J  # 1.12 vc49 pfx\n\n    move-result-wide v2\n',
    '    invoke-static {v2, v3}, Lcom/novarion/app/nv/Nv149Pfx;->bg(J)J  # 1.12 vc49 pfx\n\n    move-result-wide v2\n\n'
    '    invoke-static {v2, v3}, ' + _NV193 + '->oldBg193(J)J\n\n    move-result-wide v2\n',
    'PlayerCoverBackground colour')
wr(_p193, _s193[:_i193] + _b193 + _s193[_j193:])
LOG.append('OK 193 PlayerCoverBackground alpha 0 in portrait (value hook)')

# ---- C/D: VideoModeBackdrop alpha target -> 0 in portrait;
#           Lambda13 Backdrop branch (classId 1) alpha -> 0, Picture
#           branch (classId 0) alpha -> 1 in portrait VIDEO.
_p193 = smali('com/metrolist/music/video/VideoModeUiKt')
_s193, _i193, _j193, _b193 = _m193(_p193,
    '.method public static final VideoModeBackdrop(Lcom/metrolist/music/video/VideoModeController;Ljava/lang/String;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V\n')
_b193 = _sub193(_b193, '    :goto_5\n    const/16 v3, 0x12c\n',
    '    :goto_5\n'
    '    invoke-static {v5}, ' + _NV193 + '->oldAlpha193(F)F\n\n'
    '    move-result v5\n\n'
    '    const/16 v3, 0x12c\n', 'VideoModeBackdrop alpha target')
wr(_p193, _s193[:_i193] + _b193 + _s193[_j193:])
LOG.append('OK 193 VideoModeBackdrop alpha 0 in portrait (value hook)')

_p193 = smali('com/metrolist/music/video/VideoModeUiKt$$ExternalSyntheticLambda13')
_s193 = rd(_p193)
assert '193' not in _s193 and 'Nv145Pl' not in _s193, '193 Lambda13 already patched'
# default branch = Backdrop (classId 1): first setAlpha
_a193 = ('    move-result p0\n\n    .line 25\n    invoke-interface {p1, p0}, '
         'Landroidx/compose/ui/graphics/GraphicsLayerScope;->setAlpha(F)V\n')
assert _s193.count(_a193) == 1, '193 Lambda13 backdrop anchor x%d' % _s193.count(_a193)
_s193 = _s193.replace(_a193,
    '    move-result p0\n\n'
    '    invoke-static {p0}, ' + _NV193 + '->oldAlpha193(F)F\n\n'
    '    move-result p0\n\n    .line 25\n'
    '    invoke-interface {p1, p0}, Landroidx/compose/ui/graphics/GraphicsLayerScope;->setAlpha(F)V\n')
# pswitch_0 branch = Picture (classId 0): second setAlpha
_a193 = ('    move-result p0\n\n    .line 42\n    invoke-interface {p1, p0}, '
         'Landroidx/compose/ui/graphics/GraphicsLayerScope;->setAlpha(F)V\n')
assert _s193.count(_a193) == 1, '193 Lambda13 picture anchor x%d' % _s193.count(_a193)
_s193 = _s193.replace(_a193,
    '    move-result p0\n\n'
    '    invoke-static {p0}, ' + _NV193 + '->picAlpha193(F)F\n\n'
    '    move-result p0\n\n    .line 42\n'
    '    invoke-interface {p1, p0}, Landroidx/compose/ui/graphics/GraphicsLayerScope;->setAlpha(F)V\n')
wr(_p193, _s193)
LOG.append('OK 193 Lambda13 alpha: Backdrop 0 / Picture 1 in portrait')

# ---- C: ThumbnailHeader colour -> transparent in portrait.
# Cast stays reachable: the header CastButton is a stub (emits nothing,
# patch165); the real Cast entry is the native Nv149CastUi overlay button,
# which is independent of Thumbnail composition. Header text was already
# covered by the opaque overlay / video strip in portrait.
_p193 = smali('com/metrolist/music/ui/player/ThumbnailKt')
_s193, _i193, _j193, _b193 = _m193(_p193,
    '.method public static final ThumbnailHeader-T042LqI(Ljava/lang/String;Ljava/lang/String;JLandroidx/compose/ui/Modifier;ZLandroidx/compose/runtime/Composer;II)V\n')
# gate the colour param itself at the head: changed(J) and both later
# move-wide copies then see the gated value (rotation toggles recompose)
_b193 = _sub193(_b193, '    .locals 48\n',
    '    .locals 48\n\n'
    '    move-wide/from16 v8, p2\n\n'
    '    invoke-static {v8, v9}, ' + _NV193 + '->oldBg193(J)J\n\n'
    '    move-result-wide v8\n\n'
    '    move-wide/from16 p2, v8\n', 'ThumbnailHeader colour')
wr(_p193, _s193[:_i193] + _b193 + _s193[_j193:])
LOG.append('OK 193 ThumbnailHeader alpha 0 in portrait (Cast = native Nv149CastUi, header CastButton is stub)')
