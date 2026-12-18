# NovarioN 1.09 vc46 (worker aq, task 8): audio quality per network — exec'd at the end of patch137.py (patch105 globals).
# FormatSelectorsKt.selectBestAudioFormat(List, AudioQuality, Z) is renamed to selectBestAudioFormat$nv146o (body untouched) and a
# new method with the ORIGINAL signature calls it, then Nv146Aq.pick(list, quality, needUrl, origPick) re-chooses by tier
# (Medium 140 / High 251 / Ultra 141 -> highest) among equivalent audio formats. pick never throws and returns origPick on any
# doubt -> playback can never fail because of this hook. All callers (InnerTubeExtractor x4, $default) keep calling the old name.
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
