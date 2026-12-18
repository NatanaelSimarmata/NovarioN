# NovarioN 1.12 vc49 worker "mix" — task 13 Smart AutoMix (steers Metrolist's own crossfade engine) + task 14 A-B Loop hold.
# exec'd from patch137.py (globals of patch105.py: smali, rd, wr, LOG, method_span ...).
# All hooks call static Java methods in com.novarion.app.nv.Nv149Mix that return the ORIGINAL value when Smart AutoMix is off
# (and no A-B loop is active), so plain Crossfade is unchanged.
#   H1 scheduleCrossfade start           -> Nv149Mix.pre(svc)                 (apply AutoMix / restore user Crossfade, plan)
#   H2 scheduleCrossfade message pos     -> v5 = Nv149Mix.pos(svc, v5)        (planned start; A-B loop -> no transition)
#   H3 Lambda23 incoming seekTo(i, 0)    -> v5 = Nv149Mix.entry(svc, i)       (incoming starts at its intro downbeat)
#   H4 performCrossfadeSwap$6 ramp ms    -> v8 = Nv149Mix.rampMs(svc, v8)     (overlap in beats)
#   H5 performCrossfadeSwap$6 per step   -> v5 = gOut(i, n), v6 = gIn(i, n)   (curve; step 0 = beat-phase correction)
#   H6 onCreate$62 after crossfade prefs -> Nv149Mix.onPrefs(svc)             (snapshot of the user's Crossfade values)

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

# H1 + H2: scheduleCrossfade()V  (.locals 9; p0 = MusicService)
prepend(smali(_SVC149), 'public final scheduleCrossfade()V',
        '    invoke-static {p0}, ' + _MX149 + '->pre(' + _MS149 + ')V  # 1.12 vc49 mix: Smart AutoMix\n', tag='149-mix H1 scheduleCrossfade pre')
_ins149(_SVC149, 'public final scheduleCrossfade()V',
        '    sub-long/2addr v5, v2\n',
        '\n    invoke-static {p0, v5, v6}, ' + _MX149 + '->pos(' + _MS149 + 'J)J  # 1.12 vc49 mix: transition start / A-B hold\n\n    move-result-wide v5\n',
        'H2 scheduleCrossfade pos')

# H3: Lambda23.handleMessage (performCrossfadeSwap; p0 = MusicService after the first iget, v2 = next index)
# (anchor has a blank line between const-wide and seekTo in apktool output; insert after const-wide only, scoped by the seekTo check)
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

# H4 + H5: performCrossfadeSwap$6.invokeSuspend (v7 = MusicService, v8 = ramp ms, v2 = step i, v10 = steps n)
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

# H6: onCreate$62.invokeSuspend (p0 = MusicService after the crossfade prefs are copied)
_ins149(_SVC149 + '$onCreate$62', 'public final invokeSuspend(Ljava/lang/Object;)Ljava/lang/Object;',
        '    iput-boolean v0, p0, ' + _MS149 + '->crossfadeGapless:Z\n',
        '\n    invoke-static {p0}, ' + _MX149 + '->onPrefs(' + _MS149 + ')V  # 1.12 vc49 mix: user Crossfade snapshot\n',
        'H6 crossfade prefs')
