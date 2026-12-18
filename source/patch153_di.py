


_ms153 = smali('com/metrolist/music/playback/MusicService')
_a153 = '    invoke-super {v2}, Lcom/metrolist/music/playback/Hilt_MusicService;->onCreate()V\n'
rep(_ms153, _a153,
    _a153 + '\n    invoke-static {v2}, Lcom/novarion/app/nv/Nv153Di;->onService(Landroid/content/Context;)V\n',
    tag='153-di MusicService.onCreate -> Nv153Di.onService')
assert rd(_ms153).count('Lcom/novarion/app/nv/Nv153Di;->onService(Landroid/content/Context;)V') == 1
LOG.append('OK 153-di guard onService once')
