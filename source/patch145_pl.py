


p = smali('com/metrolist/music/ui/player/QueueKt')
_s = rd(p)
_h = ('.method public static final Queue-TBEEUPw(Lcom/metrolist/music/ui/component/BottomSheetState;Lcom/metrolist/music/ui/component/BottomSheetState;'
      'Landroidx/compose/ui/Modifier;JJJJJZZLkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V\n    .locals 41\n')
assert _s.count(_h) == 1, '145-pl queue head'
assert 'Nv145Pl;->sheets' not in _s, '145-pl queue already patched'
_s = _s.replace(_h, _h + '\n    invoke-static/range {p0 .. p1}, Lcom/novarion/app/nv/Nv145Pl;->sheets(Ljava/lang/Object;Ljava/lang/Object;)V\n')
wr(p, _s)
LOG.append('OK 145-pl Queue-TBEEUPw -> Nv145Pl.sheets(queue, player)')

p = smali('com/metrolist/music/ui/player/ThumbnailKt')
_s = rd(p)
_h = '.method public static final ThumbnailImage(Ljava/lang/String;Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V\n    .locals 8\n'
assert _s.count(_h) == 1, '145-pl ThumbnailImage head'
assert 'Nv145PlCover' not in _s, '145-pl ThumbnailImage already patched'

_i = _s.index(_h) + len(_h)
assert 'or-int/lit8 p2, p2, 0x30\n' in _s[_i:_i + 1500], '145-pl ThumbnailImage modifier flag moved'
_s = _s[:_i] + ('\n    invoke-static {p0, p1}, Lcom/novarion/app/nv/Nv145PlCover;->img(Ljava/lang/String;Landroidx/compose/ui/Modifier;)Landroidx/compose/ui/Modifier;\n'
                '\n    move-result-object p1\n') + _s[_i:]
wr(p, _s)
LOG.append('OK 145-pl ThumbnailImage modifier -> Nv145PlCover.img (Default: breathing cover)')
