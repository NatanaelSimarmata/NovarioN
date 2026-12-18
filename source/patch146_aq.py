


p = smali('com/metrolist/innertubex/extraction/FormatSelectorsKt')
_s = rd(p)
_F = 'Lcom/metrolist/innertubex/models/response/PlayerResponse$StreamingData$Format;'
_sig = '(Ljava/util/List;Lcom/metrolist/innertubex/extraction/AudioQuality;Z)' + _F
_h = '.method public static final selectBestAudioFormat' + _sig + '\n'
assert _s.count(_h) == 1, '146-aq selectBestAudioFormat head'
assert 'selectBestAudioFormat$nv146o' not in _s, '146-aq already patched'
_s = _s.replace(_h, '.method public static final selectBestAudioFormat$nv146o' + _sig + '\n')
_w = ('\n.method public static final selectBestAudioFormat' + _sig + '\n'
      '    .locals 1\n\n'
      '    invoke-static {p0, p1, p2}, Lcom/metrolist/innertubex/extraction/FormatSelectorsKt;->selectBestAudioFormat$nv146o' + _sig + '\n\n'
      '    move-result-object v0\n\n'
      '    invoke-static {p0, p1, p2, v0}, Lcom/novarion/app/nv/Nv146Aq;->pick(Ljava/util/List;Ljava/lang/Object;ZLjava/lang/Object;)Ljava/lang/Object;\n\n'
      '    move-result-object v0\n\n'
      '    check-cast v0, ' + _F + '\n\n'
      '    return-object v0\n'
      '.end method\n')
_s = _s.rstrip('\n') + '\n' + _w
wr(p, _s)
LOG.append('OK 146-aq selectBestAudioFormat -> wrapper + Nv146Aq.pick (tier per network)')
