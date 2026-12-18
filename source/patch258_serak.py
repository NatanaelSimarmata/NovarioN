


_p = smali('com/metrolist/music/playback/MusicService')
_s = rd(_p)
assert 'bufferForPlaybackAfterRebufferMs' in _s, '258serak wrong file'
_old1 = '    const/16 v14, 0x2ee\n\n    .line 328\n    .line 329\n    const-string v2, "bufferForPlaybackMs"'
_new1 = '    const/16 v14, 0x5dc\n\n    .line 328\n    .line 329\n    const-string v2, "bufferForPlaybackMs"'
assert _s.count(_old1) == 1, '258serak bufferForPlayback anchor %d' % _s.count(_old1)
_s = _s.replace(_old1, _new1)
_old2 = '    const/16 v12, 0x7d0\n\n    .line 338\n    .line 339\n    const-string v13, "bufferForPlaybackAfterRebufferMs"'
_new2 = '    const/16 v12, 0x1770\n\n    .line 338\n    .line 339\n    const-string v13, "bufferForPlaybackAfterRebufferMs"'
assert _s.count(_old2) == 1, '258serak afterRebuffer anchor %d' % _s.count(_old2)
_s = _s.replace(_old2, _new2)
wr(_p, _s)
LOG.append('OK 258 serak bufferForPlayback 750->1500 afterRebuffer 2000->6000 (anti underrun, kualitas tetap)')
