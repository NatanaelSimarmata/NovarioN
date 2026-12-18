# NovarioN 1.22 vc22 (worker yt) — task 2 "YouTube fallback paths". exec'd from patch137.py (globals of patch105.py).
# Logic lives in java/com/novarion/app/nv/Nv151Yt.java (+ Nv151YtPure). Every hook falls back to Metrolist's original
# behaviour on any error (try/catch inside Nv151Yt). Nothing removed from Metrolist's own client fallback.
# (a) PlayerClientDirector.fetchPlayerResponses: remember request kind + reorder selected clients (last-worked first,
#     repeatedly-rejected clients last; audio only).
# (b) InnerTubeXPlayer.extractOnce: report the profile/client that produced a playable audio stream.
# (c) InnerTubeXPlayer.markStreamClientFailed$app$default: report stream rejection (401/403/410).
# (d) InnerTubeXPlayer.rescueWithDirectClients: RESCUE_PROFILES (VISIONOS_0_1, VISIONOS) -> Nv151Yt.rescue()
#     = originals + MWEB / IOS_MUSIC / ANDROID_PRODUCER / ANDROID_KIDS, time-boxed 15 s for the extras.

def _yt_one(path, old, new, tag):
    s = rd(path)
    n = s.count(old)
    assert n == 1, '151-yt %s anchor count %d' % (tag, n)
    wr(path, s.replace(old, new, 1))
    LOG.append('OK 151-yt ' + tag)

_NV = 'Lcom/novarion/app/nv/Nv151Yt;'

# (a)
_p = smali('com/metrolist/innertubex/extraction/PlayerClientDirector')
_yt_one(_p,
'''    invoke-direct/range {v2 .. v10}, Lcom/metrolist/innertubex/extraction/strategy/ClientSelectionRequest;-><init>(Lcom/metrolist/innertubex/extraction/ContentHints;ZLjava/util/Set;ZZZLcom/metrolist/innertubex/extraction/strategy/PlaybackTransportPreference;Ljava/util/Set;)V
''',
'''    invoke-direct/range {v2 .. v10}, Lcom/metrolist/innertubex/extraction/strategy/ClientSelectionRequest;-><init>(Lcom/metrolist/innertubex/extraction/ContentHints;ZLjava/util/Set;ZZZLcom/metrolist/innertubex/extraction/strategy/PlaybackTransportPreference;Ljava/util/Set;)V

    invoke-static {v2}, ''' + _NV + '''->req(Lcom/metrolist/innertubex/extraction/strategy/ClientSelectionRequest;)V
''', 'director req')
_yt_one(_p,
'''    :goto_a
    iget-object v5, v2, Lcom/metrolist/innertubex/extraction/strategy/ClientSelectionResult;->rejected:Ljava/util/List;
''',
'''    :goto_a
    invoke-static {v2}, ''' + _NV + '''->order(Lcom/metrolist/innertubex/extraction/strategy/ClientSelectionResult;)Lcom/metrolist/innertubex/extraction/strategy/ClientSelectionResult;

    move-result-object v2

    iget-object v5, v2, Lcom/metrolist/innertubex/extraction/strategy/ClientSelectionResult;->rejected:Ljava/util/List;
''', 'director order')

_p = smali('com/metrolist/music/utils/InnerTubeXPlayer')
# (b)
_yt_one(_p,
'''    iget-object v5, v1, Lcom/metrolist/innertubex/extraction/ExtractedStream;->clientName:Ljava/lang/String;
''',
'''    iget-object v5, v1, Lcom/metrolist/innertubex/extraction/ExtractedStream;->clientName:Ljava/lang/String;

    iget-object v6, v1, Lcom/metrolist/innertubex/extraction/ExtractedStream;->profileId:Ljava/lang/String;

    invoke-static {v6, v5}, ''' + _NV + '''->ok(Ljava/lang/String;Ljava/lang/String;)V
''', 'extractOnce ok')
# (c)
_yt_one(_p,
'''.method public static markStreamClientFailed$app$default(Ljava/lang/String;Ljava/lang/String;)V
    .locals 3
''',
'''.method public static markStreamClientFailed$app$default(Ljava/lang/String;Ljava/lang/String;)V
    .locals 3

    invoke-static {p0, p1}, ''' + _NV + '''->fail(Ljava/lang/String;Ljava/lang/String;)V
''', 'markStreamClientFailed fail')
# (d)
_yt_one(_p,
'''    sget-object v0, Lcom/metrolist/music/utils/InnerTubeXPlayer;->RESCUE_PROFILES:Ljava/util/List;

    .line 236
''',
'''    invoke-static {}, ''' + _NV + '''->rescue()Ljava/util/List;

    move-result-object v0

    .line 236
''', 'rescue profiles')
