


def _st_one(path, old, new, tag):
    s = rd(path)
    n = s.count(old)
    if n != 1:
        raise Exception('154-st %s anchor count %d' % (tag, n))
    wr(path, s.replace(old, new, 1))
    LOG.append('OK 154-st ' + tag)

_ST = 'Lcom/novarion/app/nv/Nv154St;'
_p = smali('com/metrolist/music/utils/InnerTubeXPlayer')


_st_one(_p,
'''    invoke-static {v13, v14, v0, v9}, Lkotlinx/coroutines/AwaitKt;->withTimeoutOrNull(JLkotlin/jvm/functions/Function2;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;
''',
'''    invoke-static {v0, v4, v7, v12, v9}, ''' + _ST + '''->main(Lkotlin/jvm/functions/Function2;Ljava/lang/String;Ljava/lang/Object;Ljava/util/Set;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;
''', 'extractForPlayback main budget+carry-over')


_st_one(_p,
'''    const-wide/16 v8, 0x61a8

    invoke-static {v8, v9, v5, v6}, Lkotlinx/coroutines/AwaitKt;->withTimeoutOrNull(JLkotlin/jvm/functions/Function2;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;
''',
'''    invoke-static {}, ''' + _ST + '''->altMs()J

    move-result-wide v8

    invoke-static {v8, v9, v5, v6}, Lkotlinx/coroutines/AwaitKt;->withTimeoutOrNull(JLkotlin/jvm/functions/Function2;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;
''', 'playAlternative budget')


_st_one(_p, '''    const-string v12, "No stream within 25 s"
''', '''    const-string v12, "No stream within the time budget"
''', 'msg no-stream')
_st_one(_p, '''    const-string v1, "stream extraction took longer than 25 s"
''', '''    const-string v1, "stream extraction took longer than the time budget"
''', 'msg timeout')
