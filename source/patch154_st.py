# NovarioN 1.23 r3 (worker st) — item 5 "Waktu habis": 'stream extraction took longer than 25 s' / 'No stream within 25 s'
# on slow phones (Samsung A12). exec'd from patch137.py (globals of patch105.py: rd/wr/smali/LOG).
# Logic: java/com/novarion/app/nv/Nv154St.java (+ Nv154StPure). Every hook falls back to Metrolist's original call on
# any error inside Nv154St. Nothing removed: rescue (direct clients, Nv151Yt extras) and the alternative-song path stay.
# (m) InnerTubeXPlayer.extractForPlayback: AwaitKt.withTimeoutOrNull(25 s, failure$data$1, cont)
#     -> Nv154St.main(block, videoId v4, hints v7, excludedClients v12, cont v9)  [same return contract]
#     = 36 s budget (fits the 45 s ExtractionGate after Nv152Aq's <=3.8 s) + carry-over: the extraction keeps running
#       after the budget so the next attempt for the same song joins the warm work instead of starting cold again.
#     The const-wide v13 line stays (v13/v14 keep their old values for the verifier).
# (a) InnerTubeXPlayer.playAlternative: fixed 25 s -> Nv154St.altMs() = rest of the 45 s gate, 8..25 s.
# (s) the two exception texts no longer claim "25 s" (internal text, not shown as UI copy; UI shows 'Waktu habis').

def _st_one(path, old, new, tag):
    s = rd(path)
    n = s.count(old)
    if n != 1:
        raise Exception('154-st %s anchor count %d' % (tag, n))
    wr(path, s.replace(old, new, 1))
    LOG.append('OK 154-st ' + tag)

_ST = 'Lcom/novarion/app/nv/Nv154St;'
_p = smali('com/metrolist/music/utils/InnerTubeXPlayer')

# (m)
_st_one(_p,
'''    invoke-static {v13, v14, v0, v9}, Lkotlinx/coroutines/AwaitKt;->withTimeoutOrNull(JLkotlin/jvm/functions/Function2;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;
''',
'''    invoke-static {v0, v4, v7, v12, v9}, ''' + _ST + '''->main(Lkotlin/jvm/functions/Function2;Ljava/lang/String;Ljava/lang/Object;Ljava/util/Set;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;
''', 'extractForPlayback main budget+carry-over')

# (a)
_st_one(_p,
'''    const-wide/16 v8, 0x61a8

    invoke-static {v8, v9, v5, v6}, Lkotlinx/coroutines/AwaitKt;->withTimeoutOrNull(JLkotlin/jvm/functions/Function2;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;
''',
'''    invoke-static {}, ''' + _ST + '''->altMs()J

    move-result-wide v8

    invoke-static {v8, v9, v5, v6}, Lkotlinx/coroutines/AwaitKt;->withTimeoutOrNull(JLkotlin/jvm/functions/Function2;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;
''', 'playAlternative budget')

# (s)
_st_one(_p, '''    const-string v12, "No stream within 25 s"
''', '''    const-string v12, "No stream within the time budget"
''', 'msg no-stream')
_st_one(_p, '''    const-string v1, "stream extraction took longer than 25 s"
''', '''    const-string v1, "stream extraction took longer than the time budget"
''', 'msg timeout')
