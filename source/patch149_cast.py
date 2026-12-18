# NovarioN 1.12 vc49 (worker cast, task 11 Google Cast) — exec'd at the end of patch137.py (patch105 globals).
# 1) QueueKt.Queue-TBEEUPw head (player UI composes): Nv149Cast.ui() -> Cast button loop (native view, no Compose change)
# 2) MusicService.createExoPlayer: right before `new DefaultMediaSourceFactory(dataSourceFactory, extractors)`:
#    Nv149CastHttp.factory(dataSourceFactory) -> the cast proxy reads songs through the player's own DataSource stack.
#    (Runs after patch149_lm.py, so a factory wrapped by lm is the one captured.)
import re as _re149c

p = smali('com/metrolist/music/ui/player/QueueKt')
_s = rd(p)
_h = ('.method public static final Queue-TBEEUPw(Lcom/metrolist/music/ui/component/BottomSheetState;Lcom/metrolist/music/ui/component/BottomSheetState;'
      'Landroidx/compose/ui/Modifier;JJJJJZZLkotlin/jvm/functions/Function0;Landroidx/compose/runtime/Composer;I)V\n    .locals 41\n')
assert _s.count(_h) == 1, '149-cast queue head'
assert 'Nv149Cast;->ui' not in _s, '149-cast queue already patched'
_s = _s.replace(_h, _h + '\n    invoke-static {}, Lcom/novarion/app/nv/Nv149Cast;->ui()V\n')
wr(p, _s)
LOG.append('OK 149-cast Queue-TBEEUPw -> Nv149Cast.ui()')

p = smali('com/metrolist/music/playback/MusicService')
_s = rd(p)
assert 'Nv149CastHttp;->factory' not in _s, '149-cast MusicService already patched'
_rx = _re149c.compile(r'\n(    invoke-direct(?:/range)? \{(v\d+), (v\d+), (v\d+)\}, Landroidx/media3/exoplayer/source/DefaultMediaSourceFactory;-><init>'
                      r'\(Landroidx/media3/datasource/DataSource\$Factory;Landroidx/media3/extractor/ExtractorsFactory;\)V\n)')
_m = _rx.findall(_s)
assert len(_m) == 1, '149-cast DefaultMediaSourceFactory init x' + str(len(_m))
_line, _r = _m[0][0], _m[0][2]
_s = _s.replace('\n' + _line, '\n    invoke-static/range {' + _r + ' .. ' + _r + '}, Lcom/novarion/app/nv/Nv149CastHttp;->factory(Ljava/lang/Object;)V\n\n' + _line, 1)
wr(p, _s)
LOG.append('OK 149-cast MusicService.createExoPlayer -> Nv149CastHttp.factory(' + _r + ')')
