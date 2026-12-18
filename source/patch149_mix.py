


_MS149 = 'Lcom/metrolist/music/playback/MusicService;'
_MX149 = 'Lcom/novarion/app/nv/Nv149Mix;'


def _ins149(rel, sig, anchor, code, tag, before=False):
    p = smali(rel)
    s = rd(p)
    i, j = method_span(s, sig)
    body = s[i:j]
    n = body.count(anchor)
    assert n == 1, '149-mix %s: anchor count %d' % (tag, n)
    body = body.replace(anchor, (code + anchor) if before else (anchor + code))
    wr(p, s[:i] + body + s[j:])
    LOG.append('OK 149-mix %s (%s)' % (tag, os.path.relpath(p, W)))


_SVC149 = 'com/metrolist/music/playback/MusicService'


prepend(smali(_SVC149), 'public final scheduleCrossfade()V',
        '    invoke-static {p0}, ' + _MX149 + '->pre(' + _MS149 + ')V  # 1.12 vc49 mix: Smart AutoMix\n', tag='149-mix H1 scheduleCrossfade pre')
_ins149(_SVC149, 'public final scheduleCrossfade()V',
        '    sub-long/2addr v5, v2\n',
        '\n    invoke-static {p0, v5, v6}, ' + _MX149 + '->pos(' + _MS149 + 'J)J  # 1.12 vc49 mix: transition start / A-B hold\n\n    move-result-wide v5\n',
        'H2 scheduleCrossfade pos')


_p149m = smali(_SVC149 + '$$ExternalSyntheticLambda23')
_s149m = rd(_p149m)
_i, _j = method_span(_s149m, 'public handleMessage(ILjava/lang/Object;)V')
_b = _s149m[_i:_j]
_k = _b.find('Landroidx/media3/exoplayer/ExoPlayerImpl;->seekTo(IJZ)V')
assert _k > 0 and _b.count('ExoPlayerImpl;->seekTo(IJZ)V') == 1, '149-mix H3 seekTo count'
_c = _b.rfind('    const-wide/16 v5, 0x0\n', 0, _k)
assert _c > 0 and _b[_c:_k].count('\n') <= 6, '149-mix H3 const-wide not right before seekTo'
_e = _c + len('    const-wide/16 v5, 0x0\n')
_b = _b[:_e] + '\n    invoke-static {p0, v2}, ' + _MX149 + '->entry(' + _MS149 + 'I)J  # 1.12 vc49 mix: incoming entry point\n\n    move-result-wide v5\n' + _b[_e:]
wr(_p149m, _s149m[:_i] + _b + _s149m[_j:])
LOG.append('OK 149-mix H3 crossfade entry (%s)' % os.path.relpath(_p149m, W))


_SW149 = _SVC149 + '$performCrossfadeSwap$6'
_ins149(_SW149, 'public final invokeSuspend(Ljava/lang/Object;)Ljava/lang/Object;',
        '    iget v8, v7, ' + _MS149 + '->crossfadeDuration:F\n',
        '\n    invoke-static {v7, v8}, ' + _MX149 + '->rampMs(' + _MS149 + 'F)F  # 1.12 vc49 mix: overlap in beats\n\n    move-result v8\n',
        'H4 ramp length')
_ins149(_SW149, 'public final invokeSuspend(Ljava/lang/Object;)Ljava/lang/Object;',
        '    sub-float v6, v14, v5\n',
        '\n    invoke-static {v2, v10}, ' + _MX149 + '->gOut(II)F  # 1.12 vc49 mix: AutoMix curve (original when off)\n\n    move-result v5\n\n'
        '    invoke-static {v2, v10}, ' + _MX149 + '->gIn(II)F\n\n    move-result v6\n',
        'H5 ramp curve')


_ins149(_SVC149 + '$onCreate$62', 'public final invokeSuspend(Ljava/lang/Object;)Ljava/lang/Object;',
        '    iput-boolean v0, p0, ' + _MS149 + '->crossfadeGapless:Z\n',
        '\n    invoke-static {p0}, ' + _MX149 + '->onPrefs(' + _MS149 + ')V  # 1.12 vc49 mix: user Crossfade snapshot\n',
        'H6 crossfade prefs')
