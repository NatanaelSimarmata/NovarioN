# NovarioN 1.12 vc49 (worker pfx): Video pill fix + imported-song covers / player background / mini player text.
# exec'd at the end of patch137.py (patch105 globals: smali, rd, wr). All hooks are static calls on existing registers;
# no Compose group is added, removed or moved.
#  1) PlayerKt.BottomSheetPlayer : inline-lyrics rememberSaveable state (v41) -> Nv149Pfx.lyr(state)
#  2) PlayerKt.PlayerCoverBackground head : colour p1 -> Nv149Pfx.bg(color)   (never transparent)
#  3) PlayerKt$$ExternalSyntheticLambda7 (player sheet background): colour f$1 -> bg(); thumbnailUrl -> Nv149Pfx.thumb(md)
#  4) MiniPlayerKt.NewMiniPlayerCover head : MediaMetadata -> Nv149Pfx.md(md)   (fetched cover for imported songs)
#  5) MiniPlayerKt.NewMiniPlayerSongInfo : both Modifier.basicMarquee(...) -> Nv149Pfx.mq(...) (no overlapping copies)
_X = 'Lcom/novarion/app/nv/Nv149Pfx;'

def _pfx_method(s, head):
    assert s.count(head) == 1, '149-pfx head x%d %s' % (s.count(head), head[:70])
    i = s.index(head)
    j = s.index('\n.end method', i)
    return i, j

def _pfx_sub(body, old, new, tag, n=1):
    assert body.count(old) == n, '149-pfx anchor %s x%d' % (tag, body.count(old))
    return body.replace(old, new)

# ---- PlayerKt (1, 2)
_p = smali('com/metrolist/music/ui/player/PlayerKt')
_s = rd(_p)
assert 'Nv149Pfx;' not in _s, '149-pfx PlayerKt already patched'
_a = '    check-cast v41, Landroidx/compose/runtime/MutableState;\n'
assert _s.count(_a) == 1, '149-pfx lyr anchor x%d' % _s.count(_a)
_s = _s.replace(_a, _a + '\n    invoke-static/range {v41 .. v41}, ' + _X + '->lyr(Ljava/lang/Object;)V  # 1.12 vc49 pfx\n')
_h = '.method public static final PlayerCoverBackground-3IgeMak(IJLandroidx/compose/runtime/Composer;Ljava/lang/String;Lkotlin/jvm/functions/Function0;Z)V\n'
_i, _j = _pfx_method(_s, _h)
_b = _s[_i:_j]
_a = '    move-wide/from16 v2, p1\n'
assert _b.count(_a) == 1, '149-pfx PlayerCoverBackground colour x%d' % _b.count(_a)
_b = _b.replace(_a, _a + '\n    invoke-static {v2, v3}, ' + _X + '->bg(J)J  # 1.12 vc49 pfx\n\n    move-result-wide v2\n')
_s = _s[:_i] + _b + _s[_j:]
wr(_p, _s)
print('[149-pfx] PlayerKt: lyr + PlayerCoverBackground bg')

# ---- PlayerKt$$ExternalSyntheticLambda7 (3)
_p = smali('com/metrolist/music/ui/player/PlayerKt$$ExternalSyntheticLambda7')
_s = rd(_p)
assert 'Nv149Pfx;' not in _s, '149-pfx Lambda7 already patched'
_s = _pfx_sub(_s, '    iget-wide v4, p0, Lcom/metrolist/music/ui/player/PlayerKt$$ExternalSyntheticLambda7;->f$1:J\n',
              '    iget-wide v4, p0, Lcom/metrolist/music/ui/player/PlayerKt$$ExternalSyntheticLambda7;->f$1:J\n\n'
              '    invoke-static {v4, v5}, ' + _X + '->bg(J)J  # 1.12 vc49 pfx\n\n    move-result-wide v4\n', 'L7 colour')
_s = _pfx_sub(_s, '    iget-object p1, p1, Lcom/metrolist/music/models/MediaMetadata;->thumbnailUrl:Ljava/lang/String;\n',
              '    invoke-static {p1}, ' + _X + '->thumb(Ljava/lang/Object;)Ljava/lang/String;  # 1.12 vc49 pfx\n\n    move-result-object p1\n', 'L7 thumb')
wr(_p, _s)
print('[149-pfx] PlayerKt$$ExternalSyntheticLambda7: bg + thumb')

# ---- MiniPlayerKt (4, 5)
_p = smali('com/metrolist/music/ui/player/MiniPlayerKt')
_s = rd(_p)
assert 'Nv149Pfx;' not in _s, '149-pfx MiniPlayerKt already patched'
_h = '.method public static final NewMiniPlayerCover-RPmYEkk(Lcom/metrolist/music/models/MediaMetadata;JLandroidx/compose/runtime/Composer;I)V\n'
_i, _j = _pfx_method(_s, _h)
_b = _s[_i:_j]
_b = _pfx_sub(_b, '    move-object/from16 v1, p0\n',
              '    move-object/from16 v1, p0\n\n    invoke-static {v1}, ' + _X + '->md(Ljava/lang/Object;)Ljava/lang/Object;  # 1.12 vc49 pfx\n\n'
              '    move-result-object v1\n\n    check-cast v1, Lcom/metrolist/music/models/MediaMetadata;\n', 'mini cover')
_s = _s[:_i] + _b + _s[_j:]
_h = '.method public static final NewMiniPlayerSongInfo-eopBjH0(Lcom/metrolist/music/models/MediaMetadata;JJLandroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V\n'
_i, _j = _pfx_method(_s, _h)
_b = _s[_i:_j]
_b = _pfx_sub(_b, 'Landroidx/compose/foundation/ImageKt;->basicMarquee-1Mj1MLw$default(Landroidx/compose/ui/Modifier;IIFI)Landroidx/compose/ui/Modifier;',
              _X + '->mq(Landroidx/compose/ui/Modifier;IIFI)Landroidx/compose/ui/Modifier;', 'mini marquee', 2)
_s = _s[:_i] + _b + _s[_j:]
wr(_p, _s)
print('[149-pfx] MiniPlayerKt: cover md + song info without marquee (2)')
