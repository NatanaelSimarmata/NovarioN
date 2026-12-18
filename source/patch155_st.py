# NovarioN 1.23 r4 (worker st) — 'Waktu habis' for made-for-kids songs (CQrDAtkTezQ "I Want a Hamburger"), also on TECNO.
# exec'd from patch137.py after patch154_st.py (globals of patch105.py: rd/wr/smali/LOG).
# Logic: java/com/novarion/app/nv/Nv155St.java (+ Nv155StPure). Evidence: qa155/st/*.out, NOTES-155-st.md.
# (c) YouTubeClient.<clinit>: the ANDROID_PRODUCER constant (catalog slot "ANDROID_PRODUCER": EXPERIMENTAL, PROBE_ONLY,
#     DIRECT, no PoToken, no signature timestamp; only used as a Nv151Yt rescue extra, where it returned LOGIN_REQUIRED)
#     becomes the IOS_PRODUCER identity (client 92, 0.147.945, yt-dlp 2026.12.06 'ios_producer'), which returns direct,
#     cipher-free, n-free audio for kids AND normal videos (VM-verified, HTTP 206). Manifest id stays "ANDROID_PRODUCER".
#     Constructor mask 0x1ffdec0 -> 0x1ffdf00: deviceMake (0x40) + deviceModel (0x80) now taken from v11/v12,
#     androidSdkVersion (0x100) -> default null. Platform bit 0x200 stays set (= null).
# (m) InnerTubeXPlayer.extractForPlayback: Nv154St.main -> Nv155St.main (same signature/return contract; Nv155St falls
#     back to Nv154St.main on any error / video requests / when the fast client is excluded for the song).

def _st5_one(path, old, new, tag):
    s = rd(path)
    n = s.count(old)
    if n != 1:
        raise Exception('155-st %s anchor count %d' % (tag, n))
    wr(path, s.replace(old, new, 1))
    LOG.append('OK 155-st ' + tag)

# (c) IOS_PRODUCER identity in the ANDROID_PRODUCER slot
_yc = smali('com/metrolist/innertubex/models/YouTubeClient')
_st5_one(_yc, '    const v20, 0x1ffdec0\n', '    const v20, 0x1ffdf00\n', 'ios_producer mask')
_st5_one(_yc, '    const-string v5, "ANDROID_PRODUCER"\n', '    const-string v5, "IOS_PRODUCER"\n', 'ios_producer name')
_st5_one(_yc, '    const-string v6, "0.111.1"\n', '    const-string v6, "0.147.945"\n', 'ios_producer version')
_st5_one(_yc, '    const-string v7, "91"\n', '    const-string v7, "92"\n', 'ios_producer id')
_st5_one(_yc, '    const-string v8, "com.google.android.apps.youtube.producer/0.111.1 (Linux; U; Android 11) gzip"\n',
         '    const-string v8, "com.google.ios.youtubeproducer/0.147.945 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)"\n', 'ios_producer ua')
_s = rd(_yc)
_i = _s.index('    const-string v5, "IOS_PRODUCER"\n')
_j = _s.index('Lcom/metrolist/innertubex/models/YouTubeClient;->ANDROID_PRODUCER:Lcom/metrolist/innertubex/models/YouTubeClient;', _i)
_blk = _s[_i:_j]
for _o, _n in [('    const-string v9, "Android"\n', '    const-string v9, "iPhone"\n'),
               ('    const-string v10, "11"\n', '    const-string v10, "18.3.2.22D82"\n    const-string v11, "Apple"\n'),
               ('    const/4 v12, 0x0\n', '    const-string v12, "iPhone16,2"\n'),
               ('    const-string v17, "Android Producer probe"\n', '    const-string v17, "iOS Producer (NovarioN direct)"\n')]:
    if _blk.count(_o) != 1:
        raise Exception('155-st ios_producer block anchor %r' % _o)
    _blk = _blk.replace(_o, _n, 1)
wr(_yc, _s[:_i] + _blk + _s[_j:])
LOG.append('OK 155-st ios_producer os/device')

# (m) race main extraction with the direct IOS_PRODUCER path
_p5 = smali('com/metrolist/music/utils/InnerTubeXPlayer')
_st5_one(_p5,
'''    invoke-static {v0, v4, v7, v12, v9}, Lcom/novarion/app/nv/Nv154St;->main(Lkotlin/jvm/functions/Function2;Ljava/lang/String;Ljava/lang/Object;Ljava/util/Set;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;
''',
'''    invoke-static {v0, v4, v7, v12, v9}, Lcom/novarion/app/nv/Nv155St;->main(Lkotlin/jvm/functions/Function2;Ljava/lang/String;Ljava/lang/Object;Ljava/util/Set;Lkotlin/coroutines/Continuation;)Ljava/lang/Object;
''', 'extractForPlayback race direct path')
